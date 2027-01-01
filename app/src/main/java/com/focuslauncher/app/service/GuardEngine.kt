package com.focuslauncher.app.service

import android.content.Context
import android.content.pm.ApplicationInfo
import android.media.AudioManager
import android.telecom.TelecomManager
import com.focuslauncher.app.data.BlockSchedule
import com.focuslauncher.app.data.GuardBlockReason
import com.focuslauncher.app.data.GuardDecision
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.data.UsageStatsHelper
import java.util.Calendar
import java.util.concurrent.ConcurrentHashMap

/**
 * Shared decision engine for App Lock, Focus Mode, Daily Limits, Scheduled Blocking,
 * and the 5-Second Mindful Pause. Strictly whitelists dialer, emergency calls, and incoming calls.
 */
object GuardEngine {

    private val STATIC_NEVER_BLOCK_PACKAGES = setOf(
        "com.android.systemui",
        "com.android.phone",
        "com.android.server.telecom",
        "com.android.incallui",
        "com.google.android.dialer",
        "com.android.dialer",
        "com.android.emergency",
        "com.miui.home",
        "com.google.android.inputmethod.latin",
        "com.android.inputmethod.latin",
        "android"
    )

    private const val SYSTEM_SETTINGS_PACKAGE = "com.android.settings"
    private const val PAUSE_GRACE_MILLIS = 10L * 60_000L

    // Unlocked packages remain unlocked while minimized / kept in the app switcher,
    // and only re-lock when the app is actually closed (ACTIVITY_DESTROYED) or screen turns off.
    private val unlockedPackages = ConcurrentHashMap.newKeySet<String>()
    private val leftForegroundAtMillis = ConcurrentHashMap<String, Long>()

    // Prevents AccessibilityService from reacting while BiometricBridgeActivity is foregrounded
    @Volatile
    var biometricInProgress: Boolean = false

    // Packages that passed the 5-second pause recently (packageName -> expiryMillis)
    private val pauseGraceUntil = ConcurrentHashMap<String, Long>()

    // In-memory latest settings snapshot synced from DataStore by the AccessibilityService
    @Volatile
    var latestSettings: LauncherSettings = LauncherSettings()

    @Volatile
    var onBiometricResult: ((packageName: String, succeeded: Boolean) -> Unit)? = null

    fun markUnlockedForCurrentUse(packageName: String) {
        unlockedPackages.add(packageName)
        leftForegroundAtMillis.remove(packageName)
    }

    /**
     * Called when the foreground app transitions between real apps or Home.
     * - Minimizing or switching to another app does NOT clear the unlock.
     * - Re-entering a previously unlocked app checks whether it was actually closed
     *   (ACTIVITY_DESTROYED) since it left the foreground; only then is it re-locked.
     */
    fun onRealForegroundAppChanged(
        previousPackageName: String?,
        newPackageName: String?,
        usageStatsHelper: UsageStatsHelper? = null
    ) {
        val now = System.currentTimeMillis()
        if (previousPackageName != null && previousPackageName != newPackageName) {
            if (unlockedPackages.contains(previousPackageName)) {
                leftForegroundAtMillis[previousPackageName] = now
            }
        }

        if (newPackageName != null && unlockedPackages.contains(newPackageName)) {
            val leftAt = leftForegroundAtMillis.remove(newPackageName)
            if (leftAt != null && usageStatsHelper != null) {
                if (usageStatsHelper.wasPackageClosedSince(newPackageName, leftAt)) {
                    unlockedPackages.remove(newPackageName)
                }
            }
        }
    }

    fun grantPauseGrace(packageName: String) {
        pauseGraceUntil[packageName] = System.currentTimeMillis() + PAUSE_GRACE_MILLIS
    }

    fun onScreenOff() {
        unlockedPackages.clear()
        leftForegroundAtMillis.clear()
        pauseGraceUntil.clear()
        biometricInProgress = false
    }

    fun isNeverBlockPackage(context: Context, packageName: String): Boolean {
        if (packageName == context.packageName) return true
        if (STATIC_NEVER_BLOCK_PACKAGES.contains(packageName)) return true
        if (packageName.contains("dialer", ignoreCase = true) ||
            packageName.contains("incallui", ignoreCase = true) ||
            packageName.contains("telecom", ignoreCase = true) ||
            packageName.contains("emergency", ignoreCase = true)
        ) {
            return true
        }
        val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
        val defaultDialer = runCatching { telecom?.defaultDialerPackage }.getOrNull()
        if (defaultDialer != null && packageName == defaultDialer) return true
        return false
    }

    fun isCallActiveOrRinging(context: Context): Boolean {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val mode = audio?.mode ?: AudioManager.MODE_NORMAL
        return mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_RINGTONE ||
            mode == AudioManager.MODE_IN_COMMUNICATION
    }

    /**
     * Computes remaining daily limit milliseconds for an app that is allowed right now,
     * factoring in [overrideUsedMillis] so live foreground usage triggers right on time
     * even when Android/MIUI delays flushing UsageEvents.
     */
    fun remainingDailyLimitMillis(
        packageName: String,
        usageStatsHelper: UsageStatsHelper,
        overrideUsedMillis: Long? = null
    ): Long? {
        val limitMinutes = latestSettings.dailyLimitsMinutes[packageName] ?: return null
        if (limitMinutes <= 0 || !usageStatsHelper.hasUsageAccess()) return null
        val limitMillis = limitMinutes * 60_000L
        val usedMillis = overrideUsedMillis ?: usageStatsHelper.getTodayForegroundMillisForPackage(packageName)
        return (limitMillis - usedMillis).coerceAtLeast(0L)
    }

    fun evaluate(
        context: Context,
        packageName: String,
        appLabel: String,
        appCategory: Int = ApplicationInfo.CATEGORY_UNDEFINED,
        usageStatsHelper: UsageStatsHelper,
        overrideUsedMillis: Long? = null
    ): GuardDecision? {
        if (packageName.isBlank()) return null
        if (isNeverBlockPackage(context, packageName)) return null
        if (isCallActiveOrRinging(context)) return null

        val settings = latestSettings
        val now = System.currentTimeMillis()
        val isDistracting = settings.distractingPackages.contains(packageName)

        // 1. Focus Mode active (work phase only) blocks distracting apps
        val focus = settings.focusSession
        if (isDistracting && focus.isRunning && !focus.isBreakPhase && focus.phaseEndTimeMillis > now) {
            val remainingMin = ((focus.phaseEndTimeMillis - now) / 60_000L) + 1L
            return GuardDecision(
                packageName = packageName,
                appLabel = appLabel,
                appCategory = appCategory,
                reason = GuardBlockReason.FOCUS_MODE,
                detail = "Focus session in progress (~${remainingMin} min left)."
            )
        }

        // 2. Scheduled Blocking active blocks distracting apps
        if (isDistracting) {
            val activeSchedule = findActiveSchedule(settings.schedules)
            if (activeSchedule != null) {
                return GuardDecision(
                    packageName = packageName,
                    appLabel = appLabel,
                    appCategory = appCategory,
                    reason = GuardBlockReason.SCHEDULED_BLOCK,
                    detail = "Blocked by schedule: ${activeSchedule.name} (${formatMinute(activeSchedule.startMinuteOfDay)}–${formatMinute(activeSchedule.endMinuteOfDay)})."
                )
            }
        }

        // 3. Daily Time Limit reached (via Usage Access + live foreground session tracking)
        val limitMinutes = settings.dailyLimitsMinutes[packageName]
        if (limitMinutes != null && limitMinutes > 0 && usageStatsHelper.hasUsageAccess()) {
            val usedMillis = overrideUsedMillis ?: usageStatsHelper.getTodayForegroundMillisForPackage(packageName)
            if (usedMillis >= limitMinutes * 60_000L) {
                val usedMinutes = (usedMillis / 60_000L).coerceAtLeast(limitMinutes.toLong())
                return GuardDecision(
                    packageName = packageName,
                    appLabel = appLabel,
                    appCategory = appCategory,
                    reason = GuardBlockReason.DAILY_LIMIT_REACHED,
                    detail = "Your ${limitMinutes}m daily limit is over (${usedMinutes}m used today)."
                )
            }
        }

        // 4. App Lock (locked apps + optional System Settings lock)
        val isLockedTarget = settings.lockedPackages.contains(packageName) ||
            (settings.lockSystemSettings && packageName == SYSTEM_SETTINGS_PACKAGE)
        if (isLockedTarget && settings.hasPasswordSet && !unlockedPackages.contains(packageName)) {
            return GuardDecision(
                packageName = packageName,
                appLabel = appLabel,
                appCategory = appCategory,
                reason = GuardBlockReason.APP_LOCKED,
                detail = "Enter your Focus Launcher password to open $appLabel."
            )
        }

        // 5. 5-Second Mindful Pause before opening distracting apps
        if (isDistracting) {
            val graceExpiry = pauseGraceUntil[packageName] ?: 0L
            if (now >= graceExpiry) {
                return GuardDecision(
                    packageName = packageName,
                    appLabel = appLabel,
                    appCategory = appCategory,
                    reason = GuardBlockReason.MINDFUL_PAUSE,
                    detail = "Take 5 seconds before opening $appLabel."
                )
            }
        }

        return null
    }

    fun findActiveSchedule(schedules: List<BlockSchedule>): BlockSchedule? {
        val cal = Calendar.getInstance()
        val today = cal.get(Calendar.DAY_OF_WEEK)
        val minuteOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        return schedules.firstOrNull { s ->
            if (!s.enabled) return@firstOrNull false
            if (!s.daysOfWeek.contains(today)) return@firstOrNull false
            if (s.startMinuteOfDay <= s.endMinuteOfDay) {
                minuteOfDay in s.startMinuteOfDay until s.endMinuteOfDay
            } else {
                minuteOfDay >= s.startMinuteOfDay || minuteOfDay < s.endMinuteOfDay
            }
        }
    }

    fun formatMinute(minuteOfDay: Int): String {
        val h = (minuteOfDay / 60).coerceIn(0, 23)
        val m = (minuteOfDay % 60).coerceIn(0, 59)
        return String.format("%02d:%02d", h, m)
    }
}
