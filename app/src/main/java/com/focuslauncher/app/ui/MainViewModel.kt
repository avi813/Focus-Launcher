package com.focuslauncher.app.ui

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.focuslauncher.app.data.AppInfo
import com.focuslauncher.app.data.AppRepository
import com.focuslauncher.app.data.FocusRepository
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.data.LockType
import com.focuslauncher.app.data.ScreenTimeReport
import com.focuslauncher.app.data.SecurityManager
import com.focuslauncher.app.data.ThemeMode
import com.focuslauncher.app.data.UsageStatsHelper
import com.focuslauncher.app.service.FocusGuardAccessibilityService
import com.focuslauncher.app.util.PermissionHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class ClockDisplayState(
    val hour: String = "00",
    val minute: String = "00",
    val dayOfWeek: String = "",
    val dayNumber: String = "",
    val monthName: String = ""
)

@Immutable
data class PermissionStatus(
    val isDefaultLauncher: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isAccessibilityRunning: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val isBatteryUnrestricted: Boolean = false,
    val hasNotificationPermission: Boolean = false
) {
    val isAccessibilityReady: Boolean
        get() = isAccessibilityEnabled && isAccessibilityRunning
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    val focusRepository = FocusRepository(appContext)
    val appRepository = AppRepository(appContext)
    val usageStatsHelper = UsageStatsHelper(appContext)

    val settings: StateFlow<LauncherSettings> = focusRepository.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = LauncherSettings()
    )

    val installedApps: StateFlow<List<AppInfo>> = appRepository.installedApps

    private val _clockState = MutableStateFlow(buildClockState())
    val clockState: StateFlow<ClockDisplayState> = _clockState.asStateFlow()

    private val _focusRemainingMillis = MutableStateFlow(0L)
    val focusRemainingMillis: StateFlow<Long> = _focusRemainingMillis.asStateFlow()

    private val _permissionStatus = MutableStateFlow(PermissionStatus())
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    private val _screenTimeReport = MutableStateFlow(ScreenTimeReport())
    val screenTimeReport: StateFlow<ScreenTimeReport> = _screenTimeReport.asStateFlow()

    private var focusTickerJob: Job? = null

    private val timeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            _clockState.value = buildClockState()
        }
    }

    init {
        refreshPermissions()

        val timeFilter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(
            appContext,
            timeReceiver,
            timeFilter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )

        // Focus countdown coroutine runs ONLY while a focus session is active (survives app restart via DataStore)
        viewModelScope.launch {
            settings
                .map { it.focusSession }
                .distinctUntilChanged()
                .collect { session ->
                    focusTickerJob?.cancel()
                    focusTickerJob = null
                    if (session.isRunning && session.phaseEndTimeMillis > 0L) {
                        focusTickerJob = viewModelScope.launch {
                            while (isActive) {
                                val remaining = (session.phaseEndTimeMillis - System.currentTimeMillis())
                                    .coerceAtLeast(0L)
                                _focusRemainingMillis.value = remaining
                                if (remaining <= 0L) {
                                    if (!session.isBreakPhase && session.breakMinutes > 0) {
                                        focusRepository.startFocusSession(
                                            workMinutes = session.workMinutes,
                                            breakMinutes = session.breakMinutes,
                                            isBreak = true
                                        )
                                    } else {
                                        focusRepository.stopFocusSession()
                                    }
                                    break
                                }
                                delay(1_000L)
                            }
                        }
                    } else {
                        _focusRemainingMillis.value = session.workMinutes * 60_000L
                    }
                }
        }
    }

    private fun buildClockState(): ClockDisplayState {
        val now = Date()
        val locale = Locale.getDefault()
        return ClockDisplayState(
            hour = SimpleDateFormat("HH", locale).format(now),
            minute = SimpleDateFormat("mm", locale).format(now),
            dayOfWeek = SimpleDateFormat("EEEE", locale).format(now),
            dayNumber = SimpleDateFormat("d", locale).format(now),
            monthName = SimpleDateFormat("MMMM", locale).format(now)
        )
    }

    fun refreshClock() {
        _clockState.value = buildClockState()
    }

    fun refreshPermissions() {
        _permissionStatus.value = PermissionStatus(
            isDefaultLauncher = PermissionHelper.isDefaultLauncher(appContext),
            isAccessibilityEnabled = PermissionHelper.isAccessibilityServiceEnabled(appContext),
            isAccessibilityRunning = FocusGuardAccessibilityService.isRunning.value,
            hasUsageAccess = usageStatsHelper.hasUsageAccess(),
            isBatteryUnrestricted = PermissionHelper.isIgnoringBatteryOptimizations(appContext),
            hasNotificationPermission = PermissionHelper.hasNotificationPermission(appContext)
        )
    }

    fun refreshScreenTime() {
        viewModelScope.launch {
            _screenTimeReport.value = usageStatsHelper.buildScreenTimeReport { pkg ->
                appRepository.getAppLabel(pkg)
            }
        }
    }

    fun launchApp(packageName: String) {
        appRepository.launchApp(packageName)
    }

    fun setOnboardingCompleted(completed: Boolean) = viewModelScope.launch {
        focusRepository.setOnboardingCompleted(completed)
    }

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch {
        focusRepository.setThemeMode(mode)
    }

    fun setDynamicColor(enabled: Boolean) = viewModelScope.launch {
        focusRepository.setDynamicColor(enabled)
    }

    fun setAccentColor(argb: Int, label: String) = viewModelScope.launch {
        focusRepository.setAccentColor(argb, label)
    }

    fun setShowHiddenApps(enabled: Boolean) = viewModelScope.launch {
        focusRepository.setShowHiddenApps(enabled)
    }

    fun setLiteMode(enabled: Boolean) = viewModelScope.launch {
        focusRepository.setLiteMode(enabled)
    }

    fun toggleFavorite(packageName: String) = viewModelScope.launch {
        val defaults = AppRepository.resolveDefaultFavorites(installedApps.value).map { it.packageName }
        focusRepository.toggleFavorite(packageName, fallbackSeed = defaults)
    }

    fun toggleHidden(packageName: String) = viewModelScope.launch {
        focusRepository.toggleHidden(packageName)
    }

    fun toggleLocked(packageName: String) = viewModelScope.launch {
        focusRepository.toggleLocked(packageName)
    }

    fun toggleDistracting(packageName: String) = viewModelScope.launch {
        focusRepository.toggleDistracting(packageName)
    }

    fun setDailyLimit(packageName: String, minutes: Int?) = viewModelScope.launch {
        focusRepository.setDailyLimit(packageName, minutes)
    }

    fun addTask(title: String, isPriority: Boolean = false) = viewModelScope.launch {
        focusRepository.addTask(title, isPriority)
    }

    fun toggleTaskDone(taskId: String) = viewModelScope.launch {
        focusRepository.toggleTaskDone(taskId)
    }

    fun toggleTaskPriority(taskId: String) = viewModelScope.launch {
        focusRepository.toggleTaskPriority(taskId)
    }

    fun deleteTask(taskId: String) = viewModelScope.launch {
        focusRepository.deleteTask(taskId)
    }

    fun saveNote(id: String?, title: String, body: String) = viewModelScope.launch {
        focusRepository.saveNote(id, title, body)
    }

    fun deleteNote(noteId: String) = viewModelScope.launch {
        focusRepository.deleteNote(noteId)
    }

    fun startFocusSession(workMinutes: Int, breakMinutes: Int) = viewModelScope.launch {
        focusRepository.startFocusSession(workMinutes, breakMinutes, isBreak = false)
    }

    fun stopFocusSession() = viewModelScope.launch {
        focusRepository.stopFocusSession()
    }

    fun addSchedule(name: String, startMinute: Int, endMinute: Int, days: Set<Int>) = viewModelScope.launch {
        focusRepository.addSchedule(name, startMinute, endMinute, days)
    }

    fun toggleSchedule(scheduleId: String) = viewModelScope.launch {
        focusRepository.toggleSchedule(scheduleId)
    }

    fun deleteSchedule(scheduleId: String) = viewModelScope.launch {
        focusRepository.deleteSchedule(scheduleId)
    }

    fun setLockSystemSettings(enabled: Boolean) = viewModelScope.launch {
        focusRepository.setLockSystemSettings(enabled)
    }

    fun setLockLauncherSettings(enabled: Boolean) = viewModelScope.launch {
        focusRepository.setLockLauncherSettings(enabled)
    }

    fun setBiometricEnabled(enabled: Boolean) = viewModelScope.launch {
        focusRepository.setBiometricEnabled(enabled)
    }

    fun setupPassword(
        secret: String,
        lockType: LockType = LockType.PASSWORD,
        onRecoveryGenerated: (String) -> Unit
    ) = viewModelScope.launch {
        val code = focusRepository.setPasswordAndRecovery(secret, lockType)
        onRecoveryGenerated(code)
    }

    fun changePassword(newSecret: String, lockType: LockType = LockType.PASSWORD) = viewModelScope.launch {
        focusRepository.updatePasswordOnly(newSecret, lockType)
    }

    fun regenerateRecoveryCode(onGenerated: (String) -> Unit) = viewModelScope.launch {
        val code = focusRepository.regenerateRecoveryCode()
        onGenerated(code)
    }

    fun verifySettingsSecret(candidate: String, useRecovery: Boolean): Boolean {
        val s = settings.value
        if (!s.hasPasswordSet) return true
        return if (useRecovery) {
            SecurityManager.verifySecret(
                SecurityManager.normalizeRecoveryCode(candidate),
                s.recoveryHash,
                s.recoverySalt
            )
        } else {
            SecurityManager.verifySecret(candidate, s.passwordHash, s.passwordSalt)
        }
    }

    override fun onCleared() {
        focusTickerJob?.cancel()
        runCatching { appContext.unregisterReceiver(timeReceiver) }
        appRepository.unregister()
        super.onCleared()
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(application) as T
        }
    }
}
