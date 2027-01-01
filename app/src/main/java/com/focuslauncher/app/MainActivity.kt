package com.focuslauncher.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focuslauncher.app.ui.MainViewModel
import com.focuslauncher.app.ui.PermissionStatus
import com.focuslauncher.app.ui.components.PasswordGateDialog
import com.focuslauncher.app.ui.components.formatCountdown
import com.focuslauncher.app.ui.screens.AppDrawerScreen
import com.focuslauncher.app.ui.screens.ColorSelectorScreen
import com.focuslauncher.app.ui.screens.FocusHomeScreen
import com.focuslauncher.app.ui.screens.FocusScreen
import com.focuslauncher.app.ui.screens.LongPressMenuSheet
import com.focuslauncher.app.ui.screens.PermissionsScreen
import com.focuslauncher.app.ui.screens.ScreenTimeScreen
import com.focuslauncher.app.ui.screens.SettingsScreen
import com.focuslauncher.app.ui.screens.TasksNotesScreen
import com.focuslauncher.app.ui.theme.FocusLauncherTheme
import com.focuslauncher.app.ui.theme.LocalReducedMotion
import com.focuslauncher.app.ui.theme.MotionTokens
import kotlinx.coroutines.launch

enum class LauncherRoute {
    HOME,
    TASKS_NOTES,
    FOCUS,
    SCREEN_TIME,
    SETTINGS,
    COLOR_SELECTOR,
    PERMISSIONS,
    ONBOARDING
}

private enum class DrawerAnchor {
    OPEN,
    CLOSED
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory(application)
    }

    private val homeTrigger = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        super.onCreate(savedInstanceState)

        setContent {
            FocusLauncherApp(
                viewModel = viewModel,
                homeTrigger = homeTrigger.value
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) {
            homeTrigger.value++
        }
    }
}

@Composable
private fun FocusLauncherApp(
    viewModel: MainViewModel,
    homeTrigger: Int
) {
    val settings by viewModel.settings.collectAsState()
    val installedApps by viewModel.installedApps.collectAsState()
    val clockState by viewModel.clockState.collectAsState()
    val focusRemainingMillis by viewModel.focusRemainingMillis.collectAsState()
    val permissionStatus by viewModel.permissionStatus.collectAsState()
    val screenTimeReport by viewModel.screenTimeReport.collectAsState()

    var currentRoute by remember { mutableStateOf(LauncherRoute.HOME) }
    var colorReturnRoute by remember { mutableStateOf(LauncherRoute.HOME) }
    var permissionsReturnRoute by remember { mutableStateOf(LauncherRoute.SETTINGS) }
    var showLongPressMenu by remember { mutableStateOf(false) }
    var showSettingsGate by remember { mutableStateOf(false) }
    var gateError by remember { mutableStateOf<String?>(null) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
                viewModel.refreshClock()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(settings.onboardingCompleted) {
        if (!settings.onboardingCompleted && currentRoute == LauncherRoute.HOME) {
            currentRoute = LauncherRoute.ONBOARDING
        }
    }

    LaunchedEffect(homeTrigger) {
        if (homeTrigger > 0 && settings.onboardingCompleted) {
            showLongPressMenu = false
            currentRoute = LauncherRoute.HOME
        }
    }

    fun requestOpenSettings() {
        showLongPressMenu = false
        if (settings.lockLauncherSettings && settings.hasPasswordSet) {
            gateError = null
            showSettingsGate = true
        } else {
            currentRoute = LauncherRoute.SETTINGS
        }
    }

    fun openPermissionsFrom(source: LauncherRoute) {
        showLongPressMenu = false
        permissionsReturnRoute = source
        currentRoute = LauncherRoute.PERMISSIONS
    }

    FocusLauncherTheme(
        themeMode = settings.themeMode,
        dynamicColor = settings.dynamicColor,
        accentColorArgb = settings.accentColorArgb,
        liteMode = settings.liteMode
    ) {
        val reducedMotion = LocalReducedMotion.current

        BackHandler(enabled = currentRoute != LauncherRoute.HOME && currentRoute != LauncherRoute.ONBOARDING) {
            currentRoute = when (currentRoute) {
                LauncherRoute.COLOR_SELECTOR -> colorReturnRoute
                LauncherRoute.PERMISSIONS -> permissionsReturnRoute
                else -> LauncherRoute.HOME
            }
        }

        // Screen changes: spring(0.85f, 300f) slide + 300ms FastOutSlowInEasing fade
        AnimatedContent(
            targetState = currentRoute,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(tween(0)) togetherWith fadeOut(tween(0))
                } else if (targetState == LauncherRoute.HOME) {
                    (fadeIn(MotionTokens.FadeTween) +
                        slideInHorizontally(MotionTokens.ScreenSlideSpring) { -it / 10 }) togetherWith
                        (fadeOut(MotionTokens.FadeTween) +
                            slideOutHorizontally(MotionTokens.ScreenSlideSpring) { it / 8 })
                } else {
                    (fadeIn(MotionTokens.FadeTween) +
                        slideInHorizontally(MotionTokens.ScreenSlideSpring) { it / 8 }) togetherWith
                        (fadeOut(MotionTokens.FadeTween) +
                            slideOutHorizontally(MotionTokens.ScreenSlideSpring) { -it / 10 })
                }
            },
            label = "routeTransition"
        ) { route ->
            when (route) {
                LauncherRoute.ONBOARDING -> {
                    PermissionsScreen(
                        permissionStatus = permissionStatus,
                        isOnboarding = true,
                        onRefreshPermissions = { viewModel.refreshPermissions() },
                        onBack = {
                            viewModel.setOnboardingCompleted(true)
                            currentRoute = LauncherRoute.HOME
                        },
                        onFinishOnboarding = {
                            viewModel.setOnboardingCompleted(true)
                            currentRoute = LauncherRoute.HOME
                        }
                    )
                }

                LauncherRoute.PERMISSIONS -> {
                    PermissionsScreen(
                        permissionStatus = permissionStatus,
                        isOnboarding = false,
                        onRefreshPermissions = { viewModel.refreshPermissions() },
                        onBack = { currentRoute = permissionsReturnRoute }
                    )
                }

                LauncherRoute.HOME -> {
                    HomeWithDrawerHost(
                        viewModel = viewModel,
                        settings = settings,
                        permissionStatus = permissionStatus,
                        installedApps = installedApps,
                        clockState = clockState,
                        focusRemainingMillis = focusRemainingMillis,
                        homeTrigger = homeTrigger,
                        showLongPressMenu = showLongPressMenu,
                        onShowLongPressMenuChange = { showLongPressMenu = it },
                        onOpenFocus = {
                            showLongPressMenu = false
                            currentRoute = LauncherRoute.FOCUS
                        },
                        onOpenTasks = {
                            showLongPressMenu = false
                            currentRoute = LauncherRoute.TASKS_NOTES
                        },
                        onOpenStats = {
                            showLongPressMenu = false
                            currentRoute = LauncherRoute.SCREEN_TIME
                        },
                        onOpenSettings = { requestOpenSettings() },
                        onOpenPermissions = { openPermissionsFrom(LauncherRoute.HOME) },
                        onOpenColorSelector = {
                            showLongPressMenu = false
                            colorReturnRoute = LauncherRoute.HOME
                            currentRoute = LauncherRoute.COLOR_SELECTOR
                        }
                    )
                }

                LauncherRoute.TASKS_NOTES -> {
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

                LauncherRoute.FOCUS -> {
                    FocusScreen(
                        settings = settings,
                        permissionStatus = permissionStatus,
                        focusRemainingMillis = focusRemainingMillis,
                        onStartFocus = viewModel::startFocusSession,
                        onStopFocus = viewModel::stopFocusSession,
                        onAddSchedule = viewModel::addSchedule,
                        onToggleSchedule = viewModel::toggleSchedule,
                        onDeleteSchedule = viewModel::deleteSchedule,
                        onOpenPermissions = { openPermissionsFrom(LauncherRoute.FOCUS) },
                        onBack = { currentRoute = LauncherRoute.HOME }
                    )
                }

                LauncherRoute.SCREEN_TIME -> {
                    ScreenTimeScreen(
                        report = screenTimeReport,
                        onRefresh = viewModel::refreshScreenTime,
                        onOpenPermissions = { openPermissionsFrom(LauncherRoute.SCREEN_TIME) },
                        onBack = { currentRoute = LauncherRoute.HOME }
                    )
                }

                LauncherRoute.SETTINGS -> {
                    SettingsScreen(
                        settings = settings,
                        permissionStatus = permissionStatus,
                        onOpenColorSelector = {
                            colorReturnRoute = LauncherRoute.SETTINGS
                            currentRoute = LauncherRoute.COLOR_SELECTOR
                        },
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetDynamicColor = viewModel::setDynamicColor,
                        onSetShowHiddenApps = viewModel::setShowHiddenApps,
                        onSetLiteMode = viewModel::setLiteMode,
                        onSetLockSystemSettings = viewModel::setLockSystemSettings,
                        onSetLockLauncherSettings = viewModel::setLockLauncherSettings,
                        onSetBiometricEnabled = viewModel::setBiometricEnabled,
                        onSetupPassword = viewModel::setupPassword,
                        onChangePassword = viewModel::changePassword,
                        onRegenerateRecovery = viewModel::regenerateRecoveryCode,
                        onOpenPermissions = { openPermissionsFrom(LauncherRoute.SETTINGS) },
                        onBack = { currentRoute = LauncherRoute.HOME }
                    )
                }

                LauncherRoute.COLOR_SELECTOR -> {
                    ColorSelectorScreen(
                        settings = settings,
                        clockState = clockState,
                        onSelectAccent = viewModel::setAccentColor,
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetDynamicColor = viewModel::setDynamicColor,
                        onBack = { currentRoute = colorReturnRoute }
                    )
                }
            }
        }

        if (showSettingsGate) {
            PasswordGateDialog(
                title = "Unlock Launcher Settings",
                subtitle = "Enter your Focus Launcher password to access settings.",
                errorMessage = gateError,
                onVerify = { secret, useRecovery ->
                    if (viewModel.verifySettingsSecret(secret, useRecovery)) {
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
}

/**
 * Keeps FocusHomeScreen and AppDrawerScreen BOTH composed inside one Box, driven by
 * AnchoredDraggableState with spring(0.85f, 300f). Drag offsets are read ONLY inside
 * graphicsLayer lambdas (zero recompositions during drag) for locked 60 fps on POCO C55.
 */
@Composable
private fun HomeWithDrawerHost(
    viewModel: MainViewModel,
    settings: com.focuslauncher.app.data.LauncherSettings,
    permissionStatus: PermissionStatus,
    installedApps: List<com.focuslauncher.app.data.AppInfo>,
    clockState: com.focuslauncher.app.ui.ClockDisplayState,
    focusRemainingMillis: Long,
    homeTrigger: Int,
    showLongPressMenu: Boolean,
    onShowLongPressMenuChange: (Boolean) -> Unit,
    onOpenFocus: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenColorSelector: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current

    var drawerQuery by remember { mutableStateOf("") }
    var showFocusPermissionPrompt by remember { mutableStateOf(false) }
    val drawerListState = rememberLazyListState()

    val drawerState = remember {
        AnchoredDraggableState(initialValue = DrawerAnchor.CLOSED)
    }

    val drawerAnimSpec = remember(reducedMotion) {
        if (reducedMotion) MotionTokens.FadeTween else MotionTokens.SheetSpring
    }

    val flingBehavior = AnchoredDraggableDefaults.flingBehavior(
        state = drawerState,
        positionalThreshold = { distance -> distance * 0.24f },
        animationSpec = drawerAnimSpec
    )

    fun closeDrawerAndReset() {
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
        drawerQuery = ""
        scope.launch {
            drawerState.animateTo(DrawerAnchor.CLOSED, animationSpec = drawerAnimSpec)
            drawerListState.scrollToItem(0)
        }
    }

    fun openDrawer() {
        onShowLongPressMenuChange(false)
        scope.launch {
            drawerState.animateTo(DrawerAnchor.OPEN, animationSpec = drawerAnimSpec)
        }
    }

    LaunchedEffect(drawerState.currentValue) {
        if (drawerState.currentValue == DrawerAnchor.CLOSED) {
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
            if (drawerQuery.isNotEmpty()) drawerQuery = ""
            if (drawerListState.firstVisibleItemIndex > 0 || drawerListState.firstVisibleItemScrollOffset > 0) {
                drawerListState.scrollToItem(0)
            }
        }
    }

    LaunchedEffect(homeTrigger) {
        if (homeTrigger > 0 && drawerState.currentValue != DrawerAnchor.CLOSED) {
            closeDrawerAndReset()
        }
    }

    BackHandler(enabled = drawerState.currentValue != DrawerAnchor.CLOSED) {
        closeDrawerAndReset()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        LaunchedEffect(heightPx) {
            drawerState.updateAnchors(
                DraggableAnchors {
                    DrawerAnchor.OPEN at 0f
                    DrawerAnchor.CLOSED at heightPx
                }
            )
        }

        // Smooth, jerk-free nested scroll handoff between LazyColumn and drawer close
        val drawerNestedScroll = remember(drawerState, heightPx, drawerAnimSpec) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val delta = available.y
                    val current = drawerState.offset
                    if (!current.isNaN() && delta < 0f && current > 0f && source == NestedScrollSource.UserInput) {
                        val consumed = drawerState.dispatchRawDelta(delta)
                        return Offset(0f, consumed)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource
                ): Offset {
                    val delta = available.y
                    if (delta > 0f && source == NestedScrollSource.UserInput) {
                        val consumedDelta = drawerState.dispatchRawDelta(delta)
                        return Offset(0f, consumedDelta)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    val current = drawerState.offset
                    if (!current.isNaN() && current > 0f && current < heightPx) {
                        val shouldClose = available.y > 450f || (available.y >= -450f && current > heightPx * 0.24f)
                        drawerState.animateTo(
                            targetValue = if (shouldClose) DrawerAnchor.CLOSED else DrawerAnchor.OPEN,
                            animationSpec = drawerAnimSpec
                        )
                        return available
                    }
                    return Velocity.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    val current = drawerState.offset
                    if (!current.isNaN() && current > 0f && current < heightPx) {
                        val shouldClose = available.y > 450f || (available.y >= -450f && current > heightPx * 0.24f)
                        drawerState.animateTo(
                            targetValue = if (shouldClose) DrawerAnchor.CLOSED else DrawerAnchor.OPEN,
                            animationSpec = drawerAnimSpec
                        )
                        return available
                    }
                    return Velocity.Zero
                }
            }
        }

        fun openProgress(): Float {
            val offset = drawerState.offset
            if (offset.isNaN()) return if (drawerState.currentValue == DrawerAnchor.OPEN) 1f else 0f
            return (1f - (offset / heightPx)).coerceIn(0f, 1f)
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .anchoredDraggable(
                    state = drawerState,
                    orientation = Orientation.Vertical,
                    enabled = !showLongPressMenu,
                    flingBehavior = flingBehavior
                )
        ) {
            // Layer 1: Rewritten FocusHomeScreen (pure graphicsLayer scale/alpha during drawer drag)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = openProgress()
                        val scale = 1f - 0.08f * p
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - 0.55f * p
                    }
            ) {
                FocusHomeScreen(
                    settings = settings,
                    installedApps = installedApps,
                    clockState = clockState,
                    focusRemainingMillis = focusRemainingMillis,
                    onLaunchApp = viewModel::launchApp,
                    onToggleTask = viewModel::toggleTaskDone,
                    onToggleQuickFocus = {
                        if (settings.focusSession.isRunning) {
                            viewModel.stopFocusSession()
                        } else {
                            viewModel.startFocusSession(
                                settings.focusSession.workMinutes,
                                settings.focusSession.breakMinutes
                            )
                            if (!permissionStatus.isAccessibilityReady && settings.distractingPackages.isNotEmpty()) {
                                showFocusPermissionPrompt = true
                            }
                        }
                    },
                    onOpenFocus = onOpenFocus,
                    onOpenTasks = onOpenTasks,
                    onOpenDrawer = { openDrawer() },
                    onLongPressEmptySpace = { onShowLongPressMenuChange(true) }
                )
            }

            // Bottom edge bleed so spring overshoot never exposes a gap
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(64.dp)
                    .graphicsLayer {
                        val p = openProgress()
                        alpha = if (p > 0.85f) 1f else 0f
                    }
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
            )

            // Layer 2: App Drawer Sheet (pure graphicsLayer translationY)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(drawerNestedScroll)
                    .graphicsLayer {
                        val rawOffset = drawerState.offset
                        val y = if (rawOffset.isNaN()) {
                            if (drawerState.currentValue == DrawerAnchor.OPEN) 0f else heightPx
                        } else {
                            rawOffset
                        }
                        translationY = y
                    }
            ) {
                AppDrawerScreen(
                    settings = settings,
                    permissionStatus = permissionStatus,
                    installedApps = installedApps,
                    query = drawerQuery,
                    onQueryChange = { drawerQuery = it },
                    listState = drawerListState,
                    openProgressProvider = ::openProgress,
                    onLaunchApp = { pkg ->
                        viewModel.launchApp(pkg)
                        closeDrawerAndReset()
                    },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onToggleHidden = viewModel::toggleHidden,
                    onToggleLocked = viewModel::toggleLocked,
                    onToggleDistracting = viewModel::toggleDistracting,
                    onSetDailyLimit = viewModel::setDailyLimit,
                    onOpenPermissions = {
                        closeDrawerAndReset()
                        onOpenPermissions()
                    },
                    onOpenSettings = {
                        closeDrawerAndReset()
                        onOpenSettings()
                    },
                    onClose = { closeDrawerAndReset() }
                )
            }

            // Layer 3: Long-Press Floating Quick Menu (kept mounted for matching animated close)
            val pendingTasks = remember(settings.tasks) { settings.tasks.count { !it.isDone } }
            val focusSub = if (settings.focusSession.isRunning) {
                "${formatCountdown(focusRemainingMillis)} left"
            } else {
                "Start a session"
            }
            LongPressMenuSheet(
                visible = showLongPressMenu,
                pendingTaskCount = pendingTasks,
                focusSubtitle = focusSub,
                onOpenFocus = onOpenFocus,
                onOpenTasks = onOpenTasks,
                onOpenStats = onOpenStats,
                onOpenApps = { openDrawer() },
                onOpenSettings = onOpenSettings,
                onOpenColorSelector = onOpenColorSelector,
                onDismiss = { onShowLongPressMenuChange(false) }
            )
        }
    }

    if (showFocusPermissionPrompt) {
        AlertDialog(
            onDismissRequest = { showFocusPermissionPrompt = false },
            title = { Text("Enable Focus Guard") },
            text = {
                Text("Your focus timer started, but Accessibility permission is missing. Enable it in Permissions so distracting apps are blocked.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showFocusPermissionPrompt = false
                        onOpenPermissions()
                    }
                ) {
                    Text("Open Permissions")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFocusPermissionPrompt = false }) {
                    Text("Later")
                }
            }
        )
    }
}
