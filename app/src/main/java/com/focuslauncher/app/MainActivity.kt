package com.focuslauncher.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.focuslauncher.app.ui.MainViewModel
import com.focuslauncher.app.ui.components.PasswordGateDialog
import com.focuslauncher.app.ui.screens.AppDrawerScreen
import com.focuslauncher.app.ui.screens.FocusScreen
import com.focuslauncher.app.ui.screens.HomeScreen
import com.focuslauncher.app.ui.screens.OnboardingScreen
import com.focuslauncher.app.ui.screens.ScreenTimeScreen
import com.focuslauncher.app.ui.screens.SettingsScreen
import com.focuslauncher.app.ui.screens.TasksNotesScreen
import com.focuslauncher.app.ui.theme.FocusLauncherTheme
import com.focuslauncher.app.util.PermissionHelper

private enum class LauncherRoute {
    HOME,
    DRAWER,
    FOCUS,
    TASKS,
    SCREEN_TIME,
    SETTINGS,
    ONBOARDING
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
            val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
            val permissionStatus by viewModel.permissionStatus.collectAsStateWithLifecycle()
            val screenTimeReport by viewModel.screenTimeReport.collectAsStateWithLifecycle()

            FocusLauncherTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
                liteMode = settings.liteMode
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FocusLauncherApp(
                        viewModel = viewModel,
                        settings = settings,
                        installedApps = installedApps,
                        nowMillis = nowMillis,
                        permissionStatus = permissionStatus,
                        screenTimeReport = screenTimeReport,
                        onFixAccessibility = { PermissionHelper.openAccessibilitySettings(this) }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }
}

@Composable
private fun FocusLauncherApp(
    viewModel: MainViewModel,
    settings: com.focuslauncher.app.data.LauncherSettings,
    installedApps: List<com.focuslauncher.app.data.AppInfo>,
    nowMillis: Long,
    permissionStatus: com.focuslauncher.app.ui.PermissionStatus,
    screenTimeReport: com.focuslauncher.app.data.ScreenTimeReport,
    onFixAccessibility: () -> Unit
) {
    var currentRoute by remember { mutableStateOf(LauncherRoute.HOME) }
    var showSettingsGate by remember { mutableStateOf(false) }
    var gateError by remember { mutableStateOf<String?>(null) }

    val effectiveRoute = if (!settings.onboardingCompleted) {
        LauncherRoute.ONBOARDING
    } else {
        currentRoute
    }

    BackHandler(enabled = effectiveRoute != LauncherRoute.HOME && effectiveRoute != LauncherRoute.ONBOARDING) {
        currentRoute = LauncherRoute.HOME
    }

    when (effectiveRoute) {
        LauncherRoute.ONBOARDING -> {
            OnboardingScreen(
                settings = settings,
                permissionStatus = permissionStatus,
                onSetupPassword = { pw, onCode -> viewModel.setupPassword(pw, onCode) },
                onSetBiometricEnabled = viewModel::setBiometricEnabled,
                onFinishOnboarding = {
                    viewModel.setOnboardingCompleted(true)
                    currentRoute = LauncherRoute.HOME
                }
            )
        }

        LauncherRoute.HOME -> {
            HomeScreen(
                settings = settings,
                installedApps = installedApps,
                nowMillis = nowMillis,
                permissionStatus = permissionStatus,
                getCachedIcon = viewModel::getCachedIcon,
                loadIcon = viewModel::loadIcon,
                onLaunchApp = viewModel::launchApp,
                onToggleTaskDone = viewModel::toggleTaskDone,
                onQuickToggleFocus = {
                    if (settings.focusSession.isRunning) {
                        viewModel.stopFocusSession()
                    } else {
                        viewModel.startFocusSession(
                            settings.focusSession.workMinutes,
                            settings.focusSession.breakMinutes
                        )
                    }
                },
                onOpenDrawer = { currentRoute = LauncherRoute.DRAWER },
                onOpenFocus = { currentRoute = LauncherRoute.FOCUS },
                onOpenTasks = { currentRoute = LauncherRoute.TASKS },
                onOpenScreenTime = { currentRoute = LauncherRoute.SCREEN_TIME },
                onOpenSettings = {
                    if (settings.lockLauncherSettings && settings.hasPasswordSet) {
                        gateError = null
                        showSettingsGate = true
                    } else {
                        currentRoute = LauncherRoute.SETTINGS
                    }
                },
                onFixAccessibility = onFixAccessibility
            )
        }

        LauncherRoute.DRAWER -> {
            AppDrawerScreen(
                settings = settings,
                installedApps = installedApps,
                getCachedIcon = viewModel::getCachedIcon,
                loadIcon = viewModel::loadIcon,
                onLaunchApp = { pkg ->
                    viewModel.launchApp(pkg)
                    currentRoute = LauncherRoute.HOME
                },
                onToggleFavorite = viewModel::toggleFavorite,
                onToggleHidden = viewModel::toggleHidden,
                onToggleLocked = viewModel::toggleLocked,
                onToggleDistracting = viewModel::toggleDistracting,
                onSetDailyLimit = viewModel::setDailyLimit,
                onBack = { currentRoute = LauncherRoute.HOME }
            )
        }

        LauncherRoute.FOCUS -> {
            FocusScreen(
                settings = settings,
                nowMillis = nowMillis,
                onStartFocus = viewModel::startFocusSession,
                onStopFocus = viewModel::stopFocusSession,
                onAddSchedule = viewModel::addSchedule,
                onToggleSchedule = viewModel::toggleSchedule,
                onDeleteSchedule = viewModel::deleteSchedule,
                onBack = { currentRoute = LauncherRoute.HOME }
            )
        }

        LauncherRoute.TASKS -> {
            TasksNotesScreen(
                settings = settings,
                onAddTask = viewModel::addTask,
                onToggleTaskDone = viewModel::toggleTaskDone,
                onToggleTaskPriority = viewModel::toggleTaskPriority,
                onDeleteTask = viewModel::deleteTask,
                onSaveNote = viewModel::saveNote,
                onDeleteNote = viewModel::deleteNote,
                onBack = { currentRoute = LauncherRoute.HOME }
            )
        }

        LauncherRoute.SCREEN_TIME -> {
            ScreenTimeScreen(
                report = screenTimeReport,
                getCachedIcon = viewModel::getCachedIcon,
                loadIcon = viewModel::loadIcon,
                onRefresh = viewModel::refreshScreenTime,
                onBack = { currentRoute = LauncherRoute.HOME }
            )
        }

        LauncherRoute.SETTINGS -> {
            SettingsScreen(
                settings = settings,
                installedApps = installedApps,
                permissionStatus = permissionStatus,
                onSetThemeMode = viewModel::setThemeMode,
                onSetDynamicColor = viewModel::setDynamicColor,
                onSetLiteMode = viewModel::setLiteMode,
                onSetLockSystemSettings = viewModel::setLockSystemSettings,
                onSetLockLauncherSettings = viewModel::setLockLauncherSettings,
                onSetBiometricEnabled = viewModel::setBiometricEnabled,
                onChangePassword = viewModel::changePassword,
                onRegenerateRecoveryCode = viewModel::regenerateRecoveryCode,
                onUnhideApp = viewModel::toggleHidden,
                onReopenOnboarding = {
                    viewModel.setOnboardingCompleted(false)
                    currentRoute = LauncherRoute.ONBOARDING
                },
                onBack = { currentRoute = LauncherRoute.HOME }
            )
        }
    }

    if (showSettingsGate) {
        PasswordGateDialog(
            title = "Unlock Focus Launcher Settings",
            subtitle = "Enter your App Lock password to open settings.",
            errorMessage = gateError,
            onVerify = { input, useRecovery ->
                if (viewModel.verifySettingsSecret(input, useRecovery)) {
                    showSettingsGate = false
                    gateError = null
                    currentRoute = LauncherRoute.SETTINGS
                } else {
                    gateError = if (useRecovery) "Incorrect recovery code." else "Incorrect password."
                }
            },
            onDismiss = {
                showSettingsGate = false
                gateError = null
            }
        )
    }
}
