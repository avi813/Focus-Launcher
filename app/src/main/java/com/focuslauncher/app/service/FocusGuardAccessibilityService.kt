package com.focuslauncher.app.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.CountDownTimer
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.focuslauncher.app.data.FocusRepository
import com.focuslauncher.app.data.GuardBlockReason
import com.focuslauncher.app.data.GuardDecision
import com.focuslauncher.app.data.SecurityManager
import com.focuslauncher.app.data.UsageStatsHelper
import com.focuslauncher.app.ui.theme.ExpressiveColorEngine
import com.focuslauncher.app.ui.theme.OverlayPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Event-driven AccessibilityService that enforces App Lock, Focus Mode, Daily Limits,
 * Scheduled Blocking, and the 5-Second Mindful Pause across the entire device
 * (including launches from recents, notifications, or other apps).
 *
 * Dynamically themes all overlays with the user's chosen Material 3 Expressive accent color.
 * Privacy guarantee: only reads event.packageName on TYPE_WINDOW_STATE_CHANGED.
 */
class FocusGuardAccessibilityService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var repository: FocusRepository
    private lateinit var usageStatsHelper: UsageStatsHelper
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var overlayView: View? = null
    private var activeOverlayPackage: String? = null
    private var pauseTimer: CountDownTimer? = null
    private var lockoutTimer: CountDownTimer? = null

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                GuardEngine.onScreenOff()
                dismissOverlay()
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        repository = FocusRepository(applicationContext)
        usageStatsHelper = UsageStatsHelper(applicationContext)

        _isRunning.value = true

        serviceScope.launch {
            repository.settingsFlow.collect { settings ->
                GuardEngine.latestSettings = settings
            }
        }

        GuardEngine.onBiometricUnlocked = { unlockedPkg ->
            serviceScope.launch {
                if (activeOverlayPackage == unlockedPkg) {
                    repository.resetFailedAttempts()
                    dismissOverlay()
                }
            }
        }

        val screenFilter = IntentFilter(Intent.ACTION_SCREEN_OFF)
        ContextCompat.registerReceiver(
            this,
            screenOffReceiver,
            screenFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return

        if (pkg == packageName) {
            if (activeOverlayPackage != null && event.className?.toString()?.contains("BiometricBridgeActivity") != true) {
                dismissOverlay()
            }
            return
        }

        if (overlayView != null && activeOverlayPackage == pkg) return

        val label = resolveAppLabel(pkg)
        val decision = GuardEngine.evaluate(
            context = applicationContext,
            packageName = pkg,
            appLabel = label,
            usageStatsHelper = usageStatsHelper
        )

        if (decision != null) {
            showOverlay(decision)
        } else if (overlayView != null) {
            dismissOverlay()
        }
    }

    override fun onInterrupt() {
        dismissOverlay()
    }

    override fun onDestroy() {
        _isRunning.value = false
        GuardEngine.onBiometricUnlocked = null
        dismissOverlay()
        runCatching { unregisterReceiver(screenOffReceiver) }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun resolveAppLabel(packageName: String): String {
        return runCatching {
            val ai = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(packageName, 0)
            }
            packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault(packageName)
    }

    private fun currentPalette(): OverlayPalette {
        val s = GuardEngine.latestSettings
        return ExpressiveColorEngine.resolveOverlayPalette(s.accentColorArgb, s.themeMode)
    }

    private fun showOverlay(decision: GuardDecision) {
        dismissOverlay()
        activeOverlayPackage = decision.packageName
        val palette = currentPalette()

        val view = when (decision.reason) {
            GuardBlockReason.APP_LOCKED -> buildAppLockView(decision, palette)
            GuardBlockReason.MINDFUL_PAUSE -> buildMindfulPauseView(decision, palette)
            GuardBlockReason.FOCUS_MODE,
            GuardBlockReason.SCHEDULED_BLOCK,
            GuardBlockReason.DAILY_LIMIT_REACHED -> buildHardBlockView(decision, palette)
        }

        val flags = if (decision.reason == GuardBlockReason.APP_LOCKED) {
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        } else {
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }

        runCatching {
            windowManager.addView(view, params)
            overlayView = view
        }
    }

    private fun dismissOverlay() {
        pauseTimer?.cancel()
        pauseTimer = null
        lockoutTimer?.cancel()
        lockoutTimer = null
        overlayView?.let { v ->
            runCatching { windowManager.removeView(v) }
        }
        overlayView = null
        activeOverlayPackage = null
    }

    private fun returnHome() {
        dismissOverlay()
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun roundedBackground(colorInt: Int, radiusDp: Int): GradientDrawable {
        return GradientDrawable().apply {
            setColor(colorInt)
            cornerRadius = dp(radiusDp).toFloat()
        }
    }

    private fun createContainer(palette: OverlayPalette): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(palette.scrimColor)
            setPadding(dp(24), dp(48), dp(24), dp(48))
        }
    }

    private fun createCard(palette: OverlayPalette): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = roundedBackground(palette.cardColor, 34)
            setPadding(dp(24), dp(28), dp(24), dp(24))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
    }

    private fun buildHardBlockView(decision: GuardDecision, palette: OverlayPalette): View {
        val root = createContainer(palette)
        val card = createCard(palette)

        val badgeText = when (decision.reason) {
            GuardBlockReason.FOCUS_MODE -> "FOCUS MODE"
            GuardBlockReason.SCHEDULED_BLOCK -> "SCHEDULED BLOCK"
            GuardBlockReason.DAILY_LIMIT_REACHED -> "DAILY LIMIT REACHED"
            else -> "BLOCKED"
        }

        val badge = TextView(this).apply {
            text = badgeText
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(palette.onPrimaryContainerColor)
            background = roundedBackground(palette.primaryContainerColor, 50)
            setPadding(dp(16), dp(7), dp(16), dp(7))
        }

        val title = TextView(this).apply {
            text = "${decision.appLabel} is paused"
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(palette.textPrimaryColor)
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, dp(10))
        }

        val subtitle = TextView(this).apply {
            text = decision.detail
            textSize = 15f
            setTextColor(palette.textSecondaryColor)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(26))
        }

        val homeBtn = Button(this).apply {
            text = "Return to Focus Launcher"
            isAllCaps = false
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(palette.onPrimaryColor)
            background = roundedBackground(palette.primaryColor, 26)
            setPadding(dp(20), dp(15), dp(20), dp(15))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener { returnHome() }
        }

        card.addView(badge)
        card.addView(title)
        card.addView(subtitle)
        card.addView(homeBtn)
        root.addView(card)
        return root
    }

    private fun buildMindfulPauseView(decision: GuardDecision, palette: OverlayPalette): View {
        val root = createContainer(palette)
        val card = createCard(palette)

        val badge = TextView(this).apply {
            text = "MINDFUL PAUSE"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(palette.onTertiaryContainerColor)
            background = roundedBackground(palette.tertiaryContainerColor, 50)
            setPadding(dp(16), dp(7), dp(16), dp(7))
        }

        val title = TextView(this).apply {
            text = "Do you really need\n${decision.appLabel}?"
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(palette.textPrimaryColor)
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, dp(8))
        }

        val countdownText = TextView(this).apply {
            text = "5"
            textSize = 52f
            setTypeface(null, Typeface.BOLD)
            setTextColor(palette.primaryColor)
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(20))
        }

        val goHomeBtn = Button(this).apply {
            text = "No, go back home"
            isAllCaps = false
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(palette.onPrimaryColor)
            background = roundedBackground(palette.primaryColor, 26)
            setPadding(dp(20), dp(15), dp(20), dp(15))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener { returnHome() }
        }

        val continueBtn = Button(this).apply {
            text = "Wait 5s..."
            isAllCaps = false
            isEnabled = false
            alpha = 0.45f
            textSize = 15f
            setTextColor(palette.textPrimaryColor)
            background = roundedBackground(palette.secondaryButtonColor, 24)
            setPadding(dp(20), dp(13), dp(20), dp(13))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(12) }
            setOnClickListener {
                GuardEngine.grantPauseGrace(decision.packageName)
                dismissOverlay()
            }
        }

        pauseTimer = object : CountDownTimer(5_000L, 1_000L) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = ((millisUntilFinished + 999L) / 1000L).coerceAtLeast(1L)
                countdownText.text = sec.toString()
                continueBtn.text = "Wait ${sec}s..."
            }

            override fun onFinish() {
                countdownText.text = "✓"
                continueBtn.isEnabled = true
                continueBtn.alpha = 1f
                continueBtn.text = "Open ${decision.appLabel} anyway"
            }
        }.start()

        card.addView(badge)
        card.addView(title)
        card.addView(countdownText)
        card.addView(goHomeBtn)
        card.addView(continueBtn)
        root.addView(card)
        return root
    }

    private fun buildAppLockView(decision: GuardDecision, palette: OverlayPalette): View {
        val root = createContainer(palette)
        val card = createCard(palette)
        var recoveryMode = false

        val badge = TextView(this).apply {
            text = "APP LOCK"
            textSize = 12f
            setTypeface(null, Typeface.BOLD)
            setTextColor(palette.onPrimaryContainerColor)
            background = roundedBackground(palette.primaryContainerColor, 50)
            setPadding(dp(16), dp(7), dp(16), dp(7))
        }

        val title = TextView(this).apply {
            text = "Unlock ${decision.appLabel}"
            textSize = 25f
            setTypeface(null, Typeface.BOLD)
            setTextColor(palette.textPrimaryColor)
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, dp(6))
        }

        val statusText = TextView(this).apply {
            text = "Enter your Focus Launcher password"
            textSize = 14f
            setTextColor(palette.textSecondaryColor)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dp(18))
        }

        val input = EditText(this).apply {
            hint = "Password"
            setHintTextColor(palette.textSecondaryColor)
            setTextColor(palette.textPrimaryColor)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            background = roundedBackground(palette.inputSurfaceColor, 20)
            setPadding(dp(18), dp(15), dp(18), dp(15))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val unlockBtn = Button(this).apply {
            text = "Unlock"
            isAllCaps = false
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(palette.onPrimaryColor)
            background = roundedBackground(palette.primaryColor, 26)
            setPadding(dp(20), dp(15), dp(20), dp(15))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(14) }
        }

        fun applyLockoutState(untilMillis: Long) {
            lockoutTimer?.cancel()
            val remaining = untilMillis - System.currentTimeMillis()
            if (remaining <= 0L) {
                unlockBtn.isEnabled = true
                unlockBtn.alpha = 1f
                return
            }
            unlockBtn.isEnabled = false
            unlockBtn.alpha = 0.45f
            lockoutTimer = object : CountDownTimer(remaining, 1_000L) {
                override fun onTick(millisUntilFinished: Long) {
                    val sec = ((millisUntilFinished + 999L) / 1000L).coerceAtLeast(1L)
                    statusText.setTextColor(Color.parseColor("#FFB4AB"))
                    statusText.text = "Too many wrong attempts. Try again in ${sec}s."
                }

                override fun onFinish() {
                    unlockBtn.isEnabled = true
                    unlockBtn.alpha = 1f
                    statusText.setTextColor(palette.textSecondaryColor)
                    statusText.text = if (recoveryMode) "Enter your recovery code" else "Enter your Focus Launcher password"
                }
            }.start()
        }

        applyLockoutState(GuardEngine.latestSettings.lockoutUntilMillis)

        unlockBtn.setOnClickListener {
            val settings = GuardEngine.latestSettings
            if (System.currentTimeMillis() < settings.lockoutUntilMillis) {
                applyLockoutState(settings.lockoutUntilMillis)
                return@setOnClickListener
            }

            val entered = input.text?.toString().orEmpty()
            val valid = if (recoveryMode) {
                SecurityManager.verifySecret(
                    SecurityManager.normalizeRecoveryCode(entered),
                    settings.recoveryHash,
                    settings.recoverySalt
                )
            } else {
                SecurityManager.verifySecret(
                    entered,
                    settings.passwordHash,
                    settings.passwordSalt
                )
            }

            if (valid) {
                GuardEngine.markUnlockedForSession(decision.packageName)
                serviceScope.launch { repository.resetFailedAttempts() }
                dismissOverlay()
            } else {
                input.setText("")
                serviceScope.launch {
                    val lockoutUntil = repository.recordFailedAttempt()
                    if (lockoutUntil > System.currentTimeMillis()) {
                        applyLockoutState(lockoutUntil)
                    } else {
                        statusText.setTextColor(Color.parseColor("#FFB4AB"))
                        statusText.text = if (recoveryMode) "Incorrect recovery code." else "Incorrect password."
                    }
                }
            }
        }

        val recoveryToggleBtn = Button(this).apply {
            text = "Use recovery code"
            isAllCaps = false
            textSize = 14f
            setTextColor(palette.primaryColor)
            setBackgroundColor(Color.TRANSPARENT)
            setOnClickListener {
                recoveryMode = !recoveryMode
                input.setText("")
                if (recoveryMode) {
                    input.hint = "XXXX-XXXX-XXXX"
                    input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                    statusText.text = "Enter your one-time recovery code"
                    text = "Use password instead"
                } else {
                    input.hint = "Password"
                    input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                    statusText.text = "Enter your Focus Launcher password"
                    text = "Use recovery code"
                }
            }
        }

        val homeBtn = Button(this).apply {
            text = "Go Home"
            isAllCaps = false
            textSize = 14f
            setTextColor(palette.textPrimaryColor)
            background = roundedBackground(palette.secondaryButtonColor, 20)
            setPadding(dp(16), dp(11), dp(16), dp(11))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
            setOnClickListener { returnHome() }
        }

        card.addView(badge)
        card.addView(title)
        card.addView(statusText)
        card.addView(input)
        card.addView(unlockBtn)

        if (GuardEngine.latestSettings.biometricEnabled) {
            val bioBtn = Button(this).apply {
                text = "Unlock with Biometrics"
                isAllCaps = false
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(palette.onPrimaryContainerColor)
                background = roundedBackground(palette.primaryContainerColor, 24)
                setPadding(dp(16), dp(13), dp(16), dp(13))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = dp(10) }
                setOnClickListener {
                    startActivity(
                        BiometricBridgeActivity.createIntent(
                            this@FocusGuardAccessibilityService,
                            decision.packageName,
                            decision.appLabel
                        )
                    )
                }
            }
            card.addView(bioBtn)
        }

        card.addView(recoveryToggleBtn)
        card.addView(homeBtn)
        root.addView(card)
        return root
    }

    companion object {
        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    }
}
