package com.focuslauncher.app.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.focuslauncher.app.MainActivity
import com.focuslauncher.app.data.FocusRepository
import com.focuslauncher.app.data.GuardBlockReason
import com.focuslauncher.app.data.GuardDecision
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.data.SecurityManager
import com.focuslauncher.app.data.UsageStatsHelper
import com.focuslauncher.app.ui.components.ShapedAppIcon
import com.focuslauncher.app.ui.theme.FocusLauncherTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Lifecycle, SavedState, and ViewModelStore owner for hosting ComposeView inside
 * an AccessibilityService TYPE_ACCESSIBILITY_OVERLAY window without crashing.
 */
private class OverlayLifecycleOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    private val store = ViewModelStore()

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
    override val viewModelStore: ViewModelStore get() = store

    fun onAttach() {
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun onDetach() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }
}

/**
 * Event-driven AccessibilityService that enforces App Lock, Focus Mode, Daily Limits
 * (including while an app is already open via a single delayed callback — zero polling),
 * Scheduled Blocking, and the 5-Second Mindful Pause from launcher, recents, and notifications.
 *
 * Strictly ignores own overlays, keyboards/IMEs, SystemUI, toasts, and dialogs when deciding
 * the foreground app so the lock screen never flickers.
 */
class FocusGuardAccessibilityService : AccessibilityService() {

    private lateinit var windowManager: WindowManager
    private lateinit var repository: FocusRepository
    private lateinit var usageStatsHelper: UsageStatsHelper
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())

    private var overlayHost: View? = null
    private var overlayLifecycleOwner: OverlayLifecycleOwner? = null
    private var activeOverlayPackage: String? = null
    private var activeOverlayReason: GuardBlockReason? = null

    private var currentRealForegroundPackage: String? = null
    private var foregroundSessionStartMillis: Long = 0L
    private var foregroundBaseUsedMillis: Long = 0L
    private var pendingLimitRunnable: Runnable? = null

    private val screenOffReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                cancelDailyLimitCallback()
                currentRealForegroundPackage = null
                foregroundSessionStartMillis = 0L
                foregroundBaseUsedMillis = 0L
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

        activeInstance = this
        _isRunning.value = true

        serviceScope.launch {
            repository.settingsFlow.collect { settings ->
                GuardEngine.latestSettings = settings
                // If user changed limits or started Focus Mode while an app is open, re-check
                val fg = currentRealForegroundPackage
                if (fg != null && overlayHost == null && !GuardEngine.biometricInProgress) {
                    evaluateForegroundApp(fg)
                }
            }
        }

        GuardEngine.onBiometricResult = { unlockedPkg, succeeded ->
            serviceScope.launch {
                if (succeeded && activeOverlayPackage == unlockedPkg) {
                    repository.resetFailedAttempts()
                    dismissOverlay()
                    scheduleDailyLimitIfNeeded(unlockedPkg)
                }
                // If biometric was cancelled/failed, keep the password overlay intact — zero flicker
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
        if (GuardEngine.biometricInProgress) return

        val pkg = event.packageName?.toString()?.takeIf { it.isNotBlank() } ?: return
        val className = event.className?.toString().orEmpty()

        // 1. Handle our own package carefully:
        //    - MainActivity means the user genuinely returned to Focus Launcher Home -> clear unlock & dismiss overlay
        //    - Any other window from our package (ComposeView overlay, BiometricBridgeActivity, dialogs) -> IGNORE!
        if (pkg == packageName) {
            if (className == MainActivity::class.java.name) {
                cancelDailyLimitCallback()
                val prev = currentRealForegroundPackage
                currentRealForegroundPackage = null
                foregroundSessionStartMillis = 0L
                foregroundBaseUsedMillis = 0L
                GuardEngine.onRealForegroundAppChanged(prev, null, usageStatsHelper)
                dismissOverlay()
            }
            return
        }

        // 2. Ignore keyboards / IMEs, SystemUI, toasts, dialogs, and transient system popups
        if (shouldIgnoreTransientEvent(pkg, className)) {
            return
        }

        // 3. Real third-party app foreground transition
        if (pkg != currentRealForegroundPackage) {
            cancelDailyLimitCallback()
            val prev = currentRealForegroundPackage
            currentRealForegroundPackage = pkg
            foregroundSessionStartMillis = System.currentTimeMillis()
            foregroundBaseUsedMillis = usageStatsHelper.getTodayForegroundMillisForPackage(pkg)
            GuardEngine.onRealForegroundAppChanged(prev, pkg, usageStatsHelper)
        }

        evaluateForegroundApp(pkg)
    }

    private fun effectiveTodayUsedMillis(pkg: String): Long {
        val queried = usageStatsHelper.getTodayForegroundMillisForPackage(pkg)
        if (pkg != currentRealForegroundPackage || foregroundSessionStartMillis <= 0L) {
            return queried
        }
        val elapsed = (System.currentTimeMillis() - foregroundSessionStartMillis).coerceAtLeast(0L)
        return maxOf(queried, foregroundBaseUsedMillis + elapsed)
    }

    private fun evaluateForegroundApp(pkg: String) {
        val (label, category) = resolveAppMeta(pkg)
        val decision = GuardEngine.evaluate(
            context = applicationContext,
            packageName = pkg,
            appLabel = label,
            appCategory = category,
            usageStatsHelper = usageStatsHelper,
            overrideUsedMillis = effectiveTodayUsedMillis(pkg)
        )

        if (decision != null) {
            cancelDailyLimitCallback()
            // Only one overlay at a time: never recreate if already showing for same app & reason
            if (overlayHost != null &&
                activeOverlayPackage == decision.packageName &&
                activeOverlayReason == decision.reason
            ) {
                return
            }
            showComposeOverlay(decision)
        } else {
            if (overlayHost != null && activeOverlayPackage != pkg) {
                dismissOverlay()
            }
            scheduleDailyLimitIfNeeded(pkg)
        }
    }

    /**
     * Schedules a single delayed callback when a foreground app has a daily time limit
     * so it gets blocked the moment its limit expires even while staying open — zero polling.
     */
    private fun scheduleDailyLimitIfNeeded(pkg: String) {
        cancelDailyLimitCallback()
        val remaining = GuardEngine.remainingDailyLimitMillis(
            packageName = pkg,
            usageStatsHelper = usageStatsHelper,
            overrideUsedMillis = effectiveTodayUsedMillis(pkg)
        ) ?: return
        val delayMs = remaining.coerceAtLeast(500L)
        val runnable = Runnable {
            pendingLimitRunnable = null
            if (currentRealForegroundPackage == pkg && !GuardEngine.biometricInProgress) {
                evaluateForegroundApp(pkg)
            }
        }
        pendingLimitRunnable = runnable
        mainHandler.postDelayed(runnable, delayMs)
    }

    private fun cancelDailyLimitCallback() {
        pendingLimitRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingLimitRunnable = null
    }

    private fun shouldIgnoreTransientEvent(pkg: String, className: String): Boolean {
        // SystemUI (notification shade, status bar, volume, power menu, recents overlay)
        if (pkg == "com.android.systemui" ||
            pkg == "android" ||
            pkg.contains("permissioncontroller", ignoreCase = true)
        ) {
            return true
        }

        // Ignore active/enabled IME keyboards dynamically + common keyboard packages
        if (isKeyboardPackage(pkg)) return true

        // Ignore non-activity transient overlays: Toasts, PopupWindows, InputMethods, AlertDialogs
        val lowerClass = className.lowercase()
        if (lowerClass.contains("toast") ||
            lowerClass.contains("popupwindow") ||
            lowerClass.contains("inputmethod") ||
            lowerClass.contains("softinputwindow") ||
            lowerClass.contains("volumedialog") ||
            lowerClass.contains("statusbar") ||
            lowerClass.contains("navigationbar") ||
            lowerClass.contains("dialog") ||
            lowerClass.contains("bottomsheet")
        ) {
            return true
        }

        return false
    }

    private fun isKeyboardPackage(pkg: String): Boolean {
        val lower = pkg.lowercase()
        if (lower.contains("inputmethod") ||
            lower.contains("keyboard") ||
            lower.contains("gboard") ||
            lower.contains("swiftkey") ||
            lower.contains("ime")
        ) {
            return true
        }
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
        val imePackages = runCatching { imm.enabledInputMethodList.map { it.packageName } }.getOrDefault(emptyList())
        return pkg in imePackages
    }

    override fun onInterrupt() {
        cancelDailyLimitCallback()
        dismissOverlay()
    }

    override fun onDestroy() {
        if (activeInstance === this) activeInstance = null
        _isRunning.value = false
        cancelDailyLimitCallback()
        GuardEngine.onBiometricResult = null
        dismissOverlay()
        runCatching { unregisterReceiver(screenOffReceiver) }
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun resolveAppMeta(packageName: String): Pair<String, Int> {
        return runCatching {
            val ai = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                packageManager.getApplicationInfo(packageName, 0)
            }
            packageManager.getApplicationLabel(ai).toString() to ai.category
        }.getOrDefault(packageName to ApplicationInfo.CATEGORY_UNDEFINED)
    }

    private fun showComposeOverlay(decision: GuardDecision) {
        dismissOverlay()
        activeOverlayPackage = decision.packageName
        activeOverlayReason = decision.reason

        val lifecycleOwner = OverlayLifecycleOwner()
        val settingsSnapshot = GuardEngine.latestSettings

        // Host FrameLayout intercepts hardware/gesture Back key and sends user cleanly to Home
        val host = object : FrameLayout(this) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    returnHome()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }

        val composeView = ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                FocusLauncherTheme(
                    themeMode = settingsSnapshot.themeMode,
                    dynamicColor = settingsSnapshot.dynamicColor,
                    accentColorArgb = settingsSnapshot.accentColorArgb,
                    liteMode = settingsSnapshot.liteMode
                ) {
                    GuardOverlayContent(
                        decision = decision,
                        settings = settingsSnapshot,
                        onReturnHome = { returnHome() },
                        onContinueAfterPause = {
                            GuardEngine.grantPauseGrace(decision.packageName)
                            dismissOverlay()
                            scheduleDailyLimitIfNeeded(decision.packageName)
                        },
                        onVerifySecret = { candidate, useRecovery, onResult ->
                            verifyLockSecret(decision.packageName, candidate, useRecovery, onResult)
                        },
                        onTriggerBiometric = {
                            GuardEngine.biometricInProgress = true
                            startActivity(
                                BiometricBridgeActivity.createIntent(
                                    this@FocusGuardAccessibilityService,
                                    decision.packageName,
                                    decision.appLabel
                                )
                            )
                        }
                    )
                }
            }
        }

        host.addView(
            composeView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // Attach Lifecycle, SavedState, and ViewModelStore owners BEFORE addView()
        host.setViewTreeLifecycleOwner(lifecycleOwner)
        host.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        host.setViewTreeViewModelStoreOwner(lifecycleOwner)
        lifecycleOwner.onAttach()

        // Allow focus & keyboard input inside App Lock; keep focusable so Back key works on all overlays
        val flags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH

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
            windowManager.addView(host, params)
            overlayHost = host
            overlayLifecycleOwner = lifecycleOwner
        }.onFailure {
            lifecycleOwner.onDetach()
            activeOverlayPackage = null
            activeOverlayReason = null
        }
    }

    private fun verifyLockSecret(
        targetPackage: String,
        candidate: String,
        useRecovery: Boolean,
        onResult: (errorMsg: String?, lockoutUntil: Long) -> Unit
    ) {
        val current = GuardEngine.latestSettings
        val now = System.currentTimeMillis()
        if (now < current.lockoutUntilMillis) {
            onResult(null, current.lockoutUntilMillis)
            return
        }

        val valid = if (useRecovery) {
            SecurityManager.verifySecret(
                SecurityManager.normalizeRecoveryCode(candidate),
                current.recoveryHash,
                current.recoverySalt
            )
        } else {
            SecurityManager.verifySecret(
                candidate,
                current.passwordHash,
                current.passwordSalt
            )
        }

        if (valid) {
            GuardEngine.markUnlockedForCurrentUse(targetPackage)
            serviceScope.launch { repository.resetFailedAttempts() }
            dismissOverlay()
            scheduleDailyLimitIfNeeded(targetPackage)
        } else {
            serviceScope.launch {
                val lockoutUntil = repository.recordFailedAttempt()
                if (lockoutUntil > System.currentTimeMillis()) {
                    onResult(null, lockoutUntil)
                } else {
                    onResult(
                        if (useRecovery) "Incorrect recovery code." else "Incorrect password.",
                        0L
                    )
                }
            }
        }
    }

    private fun dismissOverlay() {
        overlayHost?.let { host ->
            runCatching { windowManager.removeViewImmediate(host) }
        }
        overlayLifecycleOwner?.onDetach()
        overlayHost = null
        overlayLifecycleOwner = null
        activeOverlayPackage = null
        activeOverlayReason = null
    }

    private fun returnHome() {
        cancelDailyLimitCallback()
        val prev = currentRealForegroundPackage
        currentRealForegroundPackage = null
        foregroundSessionStartMillis = 0L
        foregroundBaseUsedMillis = 0L
        GuardEngine.onRealForegroundAppChanged(prev, null, usageStatsHelper)
        dismissOverlay()
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    companion object {
        @Volatile
        private var activeInstance: FocusGuardAccessibilityService? = null

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        /**
         * Opens the system notification shade via the active Accessibility Service.
         * Returns false if the service is not currently enabled/connected.
         */
        fun expandNotifications(): Boolean {
            val service = activeInstance ?: return false
            return runCatching {
                service.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            }.getOrDefault(false)
        }
    }
}

@Composable
private fun GuardOverlayContent(
    decision: GuardDecision,
    settings: LauncherSettings,
    onReturnHome: () -> Unit,
    onContinueAfterPause: () -> Unit,
    onVerifySecret: (String, Boolean, (String?, Long) -> Unit) -> Unit,
    onTriggerBiometric: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(34.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxWidth()
        ) {
            when (decision.reason) {
                GuardBlockReason.APP_LOCKED -> AppLockOverlayCard(
                    decision = decision,
                    settings = settings,
                    onReturnHome = onReturnHome,
                    onVerifySecret = onVerifySecret,
                    onTriggerBiometric = onTriggerBiometric
                )

                GuardBlockReason.MINDFUL_PAUSE -> MindfulPauseOverlayCard(
                    decision = decision,
                    onReturnHome = onReturnHome,
                    onContinue = onContinueAfterPause
                )

                GuardBlockReason.FOCUS_MODE,
                GuardBlockReason.SCHEDULED_BLOCK,
                GuardBlockReason.DAILY_LIMIT_REACHED -> HardBlockOverlayCard(
                    decision = decision,
                    onReturnHome = onReturnHome
                )
            }
        }
    }
}

@Composable
private fun HardBlockOverlayCard(
    decision: GuardDecision,
    onReturnHome: () -> Unit
) {
    val isDailyLimit = decision.reason == GuardBlockReason.DAILY_LIMIT_REACHED
    val badgeText = when (decision.reason) {
        GuardBlockReason.FOCUS_MODE -> "FOCUS MODE"
        GuardBlockReason.SCHEDULED_BLOCK -> "SCHEDULED BLOCK"
        GuardBlockReason.DAILY_LIMIT_REACHED -> "DAILY LIMIT OVER"
        else -> "BLOCKED"
    }
    val headlineText = if (isDailyLimit) {
        "Time's up for ${decision.appLabel}"
    } else {
        "${decision.appLabel} is paused"
    }
    val buttonText = if (isDailyLimit) "Close & Go Home" else "Return to Focus Launcher"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (isDailyLimit) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.primaryContainer
            }
        ) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                color = if (isDailyLimit) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onPrimaryContainer
                },
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        ShapedAppIcon(
            packageName = decision.packageName,
            label = decision.appLabel,
            category = decision.appCategory,
            badgeSize = 64.dp
        )

        Text(
            text = headlineText,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Text(
            text = decision.detail,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = onReturnHome,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(buttonText)
        }
    }
}

@Composable
private fun MindfulPauseOverlayCard(
    decision: GuardDecision,
    onReturnHome: () -> Unit,
    onContinue: () -> Unit
) {
    var secondsLeft by remember(decision.packageName) { mutableIntStateOf(5) }

    LaunchedEffect(decision.packageName) {
        while (secondsLeft > 0) {
            delay(1_000L)
            secondsLeft--
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.tertiaryContainer
        ) {
            Text(
                text = "MINDFUL PAUSE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        ShapedAppIcon(
            packageName = decision.packageName,
            label = decision.appLabel,
            category = decision.appCategory,
            badgeSize = 64.dp
        )

        Text(
            text = "Do you really need\n${decision.appLabel}?",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        Text(
            text = if (secondsLeft > 0) secondsLeft.toString() else "✓",
            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Black),
            color = MaterialTheme.colorScheme.primary
        )

        Button(
            onClick = onReturnHome,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("No, go back home")
        }

        OutlinedButton(
            onClick = onContinue,
            enabled = secondsLeft == 0,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
        ) {
            Text(if (secondsLeft > 0) "Wait ${secondsLeft}s..." else "Open ${decision.appLabel} anyway")
        }
    }
}

@Composable
private fun AppLockOverlayCard(
    decision: GuardDecision,
    settings: LauncherSettings,
    onReturnHome: () -> Unit,
    onVerifySecret: (String, Boolean, (String?, Long) -> Unit) -> Unit,
    onTriggerBiometric: () -> Unit
) {
    var input by remember { mutableStateOf("") }
    var useRecovery by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lockoutUntil by remember { mutableLongStateOf(settings.lockoutUntilMillis) }
    var lockoutSecondsLeft by remember { mutableIntStateOf(0) }

    LaunchedEffect(lockoutUntil) {
        while (true) {
            val rem = lockoutUntil - System.currentTimeMillis()
            if (rem <= 0L) {
                lockoutSecondsLeft = 0
                break
            }
            lockoutSecondsLeft = ((rem + 999L) / 1000L).toInt()
            delay(1_000L)
        }
    }

    fun submit() {
        if (lockoutSecondsLeft > 0 || input.isBlank()) return
        onVerifySecret(input, useRecovery) { err, nextLockout ->
            input = ""
            errorMessage = err
            if (nextLockout > 0L) lockoutUntil = nextLockout
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                text = "APP LOCK",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        ShapedAppIcon(
            packageName = decision.packageName,
            label = decision.appLabel,
            category = decision.appCategory,
            badgeSize = 64.dp
        )

        Text(
            text = "Unlock ${decision.appLabel}",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )

        val statusText = when {
            lockoutSecondsLeft > 0 -> "Too many attempts. Try again in ${lockoutSecondsLeft}s."
            !errorMessage.isNullOrBlank() -> errorMessage!!
            useRecovery -> "Enter your one-time recovery code"
            else -> "Enter your Focus Launcher password"
        }

        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium,
            color = if (lockoutSecondsLeft > 0 || !errorMessage.isNullOrBlank()) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center
        )

        OutlinedTextField(
            value = input,
            onValueChange = {
                input = it
                errorMessage = null
            },
            singleLine = true,
            enabled = lockoutSecondsLeft == 0,
            label = { Text(if (useRecovery) "XXXX-XXXX-XXXX" else "Password") },
            visualTransformation = if (useRecovery) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { submit() },
            enabled = lockoutSecondsLeft == 0 && input.isNotBlank(),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Unlock")
        }

        if (settings.biometricEnabled) {
            Button(
                onClick = onTriggerBiometric,
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text("Unlock with Biometrics")
            }
        }

        TextButton(
            onClick = {
                useRecovery = !useRecovery
                input = ""
                errorMessage = null
            }
        ) {
            Text(if (useRecovery) "Use password instead" else "Use recovery code")
        }

        OutlinedButton(
            onClick = onReturnHome,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Go Home")
        }
    }
}
