package com.focuslauncher.app.ui

import android.app.Application
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.focuslauncher.app.data.AppInfo
import com.focuslauncher.app.data.AppRepository
import com.focuslauncher.app.data.FocusRepository
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.data.ScreenTimeReport
import com.focuslauncher.app.data.SecurityManager
import com.focuslauncher.app.data.ThemeMode
import com.focuslauncher.app.data.UsageStatsHelper
import com.focuslauncher.app.service.FocusGuardAccessibilityService
import com.focuslauncher.app.util.PermissionHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PermissionStatus(
    val isDefaultLauncher: Boolean = false,
    val isAccessibilityEnabled: Boolean = false,
    val isAccessibilityRunning: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val isBatteryUnrestricted: Boolean = false
)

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

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _permissionStatus = MutableStateFlow(PermissionStatus())
    val permissionStatus: StateFlow<PermissionStatus> = _permissionStatus.asStateFlow()

    private val _screenTimeReport = MutableStateFlow(ScreenTimeReport())
    val screenTimeReport: StateFlow<ScreenTimeReport> = _screenTimeReport.asStateFlow()

    init {
        refreshPermissions()

        // Lightweight UI clock tick (1s when focus timer is active, 15s otherwise)
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                _nowMillis.value = now

                val session = settings.value.focusSession
                if (session.isRunning && session.phaseEndTimeMillis > 0L && now >= session.phaseEndTimeMillis) {
                    // Auto-transition from work -> break, or stop after break
                    if (!session.isBreakPhase && session.breakMinutes > 0) {
                        focusRepository.startFocusSession(
                            workMinutes = session.workMinutes,
                            breakMinutes = session.breakMinutes,
                            isBreak = true
                        )
                    } else {
                        focusRepository.stopFocusSession()
                    }
                }
                delay(if (session.isRunning) 1_000L else 15_000L)
            }
        }
    }

    fun refreshPermissions() {
        _permissionStatus.value = PermissionStatus(
            isDefaultLauncher = PermissionHelper.isDefaultLauncher(appContext),
            isAccessibilityEnabled = PermissionHelper.isAccessibilityServiceEnabled(appContext),
            isAccessibilityRunning = FocusGuardAccessibilityService.isRunning.value,
            hasUsageAccess = usageStatsHelper.hasUsageAccess(),
            isBatteryUnrestricted = PermissionHelper.isIgnoringBatteryOptimizations(appContext)
        )
    }

    fun refreshScreenTime() {
        viewModelScope.launch {
            _screenTimeReport.value = usageStatsHelper.buildScreenTimeReport { pkg ->
                appRepository.getAppLabel(pkg)
            }
        }
    }

    fun getCachedIcon(packageName: String): ImageBitmap? = appRepository.getCachedIcon(packageName)

    suspend fun loadIcon(packageName: String): ImageBitmap? = appRepository.loadIcon(packageName)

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

    fun setLiteMode(enabled: Boolean) = viewModelScope.launch {
        focusRepository.setLiteMode(enabled)
    }

    fun toggleFavorite(packageName: String) = viewModelScope.launch {
        focusRepository.toggleFavorite(packageName)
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

    fun setupPassword(password: String, onRecoveryGenerated: (String) -> Unit) = viewModelScope.launch {
        val code = focusRepository.setPasswordAndRecovery(password)
        onRecoveryGenerated(code)
    }

    fun changePassword(newPassword: String) = viewModelScope.launch {
        focusRepository.updatePasswordOnly(newPassword)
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
