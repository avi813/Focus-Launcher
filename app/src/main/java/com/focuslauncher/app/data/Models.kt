package com.focuslauncher.app.data

import android.content.pm.ApplicationInfo
import androidx.compose.runtime.Immutable

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    PURE_BLACK
}

enum class LockType {
    PASSWORD,
    PATTERN
}

@Immutable
data class AccentPreset(
    val name: String,
    val argb: Int
)

object AccentPresets {
    val VIOLET = AccentPreset("Violet", 0xFFAD8DFD.toInt())
    val CORAL = AccentPreset("Coral", 0xFFF77C56.toInt())
    val LIME = AccentPreset("Lime", 0xFF87B73A.toInt())
    val OCEAN = AccentPreset("Ocean", 0xFF36ACFF.toInt())
    val ROSE = AccentPreset("Rose", 0xFFF57597.toInt())
    val MINT = AccentPreset("Mint", 0xFF00C495.toInt())

    val ALL: List<AccentPreset> = listOf(VIOLET, CORAL, LIME, OCEAN, ROSE, MINT)
}

@Immutable
data class AppInfo(
    val packageName: String,
    val label: String,
    val isSystemApp: Boolean,
    val category: Int = ApplicationInfo.CATEGORY_UNDEFINED,
    val sectionLetter: String = label.firstOrNull()?.uppercaseChar()?.let {
        if (it in 'A'..'Z') it.toString() else "#"
    } ?: "#"
)

@Immutable
data class TaskItem(
    val id: String,
    val title: String,
    val isDone: Boolean = false,
    val isPriority: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
data class NoteItem(
    val id: String,
    val title: String,
    val body: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
data class BlockSchedule(
    val id: String,
    val name: String,
    val startMinuteOfDay: Int,
    val endMinuteOfDay: Int,
    val daysOfWeek: Set<Int>,
    val enabled: Boolean = true
)

@Immutable
data class FocusSessionState(
    val isRunning: Boolean = false,
    val isBreakPhase: Boolean = false,
    val workMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val phaseEndTimeMillis: Long = 0L,
    val totalPhaseDurationMillis: Long = 25L * 60_000L
)

@Immutable
data class AppUsageSummary(
    val packageName: String,
    val label: String,
    val foregroundMillis: Long
)

@Immutable
data class DailyUsagePoint(
    val dayLabel: String,
    val totalMillis: Long
)

@Immutable
data class ScreenTimeReport(
    val hasPermission: Boolean = false,
    val todayTotalMillis: Long = 0L,
    val topAppsToday: List<AppUsageSummary> = emptyList(),
    val last7Days: List<DailyUsagePoint> = emptyList()
)

@Immutable
data class LauncherSettings(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val dynamicColor: Boolean = false,
    val accentColorArgb: Int = AccentPresets.VIOLET.argb,
    val accentLabel: String = AccentPresets.VIOLET.name,
    val showHiddenApps: Boolean = false,
    val favoritesCustomized: Boolean = false,
    val liteMode: Boolean = false,
    val liteModeAutoDetected: Boolean = false,
    val favoritePackages: List<String> = emptyList(),
    val hiddenPackages: Set<String> = emptySet(),
    val lockedPackages: Set<String> = emptySet(),
    val distractingPackages: Set<String> = emptySet(),
    val dailyLimitsMinutes: Map<String, Int> = emptyMap(),
    val tasks: List<TaskItem> = emptyList(),
    val notes: List<NoteItem> = emptyList(),
    val schedules: List<BlockSchedule> = emptyList(),
    val focusSession: FocusSessionState = FocusSessionState(),
    val lockSystemSettings: Boolean = false,
    val lockLauncherSettings: Boolean = false,
    val biometricEnabled: Boolean = false,
    val lockType: LockType = LockType.PASSWORD,
    val hasPasswordSet: Boolean = false,
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val recoveryHash: String = "",
    val recoverySalt: String = "",
    val failedAttempts: Int = 0,
    val lockoutUntilMillis: Long = 0L
)

enum class GuardBlockReason {
    FOCUS_MODE,
    SCHEDULED_BLOCK,
    DAILY_LIMIT_REACHED,
    APP_LOCKED,
    MINDFUL_PAUSE
}

@Immutable
data class GuardDecision(
    val packageName: String,
    val appLabel: String,
    val appCategory: Int = ApplicationInfo.CATEGORY_UNDEFINED,
    val reason: GuardBlockReason,
    val detail: String
)
