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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.focuslauncher.app.data.AppInfo
import com.focuslauncher.app.data.LockType
import com.focuslauncher.app.service.FocusGuardAccessibilityService
import com.focuslauncher.app.ui.MainViewModel
import com.focuslauncher.app.ui.PermissionStatus
import com.focuslauncher.app.ui.components.PasswordGateDialog
import com.focuslauncher.app.ui.components.formatCountdown
import com.focuslauncher.app.ui.screens.AppActionBottomSheet
import com.focuslauncher.app.ui.screens.AppDrawerScreen
import com.focuslauncher.app.ui.screens.ColorSelectorScreen
import com.focuslauncher.app.ui.screens.FocusHomeScreen
import com.focuslauncher.app.ui.screens.FocusScreen
import com.focuslauncher.app.ui.screens.LongPressMenuSheet
import com.focuslauncher.app.ui.screens.PermissionsScreen
import com.focuslauncher.app.ui.screens.ScreenTimeScreen
import com.focuslauncher.app.ui.screens.SecurityScreen
import com.focuslauncher.app.ui.screens.SettingsScreen
import com.focuslauncher.app.ui.screens.TasksNotesScreen
import com.focuslauncher.app.ui.theme.FocusLauncherTheme
import com.focuslauncher.app.ui.theme.LocalReducedMotion
import com.focuslauncher.app.ui.theme.MotionTokens
import com.focuslauncher.app.util.PermissionHelper
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class LauncherRoute {
    HOME,
    TASKS_NOTES,
    FOCUS,
    SCREEN_TIME,
    SETTINGS,
    SECURITY,
    COLOR_SELECTOR,
    PERMISSIONS,
    ONBOARDING
}

private data class SecurityGateRequest(
    val title: String,
    val subtitle: String,
    val onAuthorized: () -> Unit
)

private enum class DrawerAnchor {
    OPEN,
    CLOSED
}

private enum class HomeGestureMode {
    UNDECIDED,
    DRAG_DRAWER,
    SWIPE_DOWN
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
    var securityGate by remember { mutableStateOf<SecurityGateRequest?>(null) }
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

    fun requireSecurityAuth(title: String, subtitle: String, onAuthorized: () -> Unit) {
        if (!settings.hasPasswordSet) {
            onAuthorized()
            return
        }
        gateError = null
        securityGate = SecurityGateRequest(
            title = title,
            subtitle = subtitle,
            onAuthorized = onAuthorized
        )
    }

    fun requestOpenSettings() {
        showLongPressMenu = false
        currentRoute = LauncherRoute.SETTINGS
    }

    fun requestOpenSecurity() {
        showLongPressMenu = false
        if (settings.hasPasswordSet) {
            val kind = if (settings.lockType == LockType.PATTERN) "pattern" else "password"
            requireSecurityAuth(
                title = "App Lock & Security",
                subtitle = "Enter your $kind to view or change security settings."
            ) {
                currentRoute = LauncherRoute.SECURITY
            }
        } else {
            currentRoute = LauncherRoute.SECURITY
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
                LauncherRoute.SECURITY -> LauncherRoute.SETTINGS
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
                        onOpenSecurity = { requestOpenSecurity() },
                        onOpenPermissions = { openPermissionsFrom(LauncherRoute.HOME) },
                        onRequireAuth = ::requireSecurityAuth,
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
                        onOpenColorSelector = {
                            colorReturnRoute = LauncherRoute.SETTINGS
                            currentRoute = LauncherRoute.COLOR_SELECTOR
                        },
                        onSetThemeMode = viewModel::setThemeMode,
                        onSetDynamicColor = viewModel::setDynamicColor,
                        onSetShowHiddenApps = viewModel::setShowHiddenApps,
                        onSetLiteMode = viewModel::setLiteMode,
                        onOpenSecurity = { requestOpenSecurity() },
                        onBack = { currentRoute = LauncherRoute.HOME }
                    )
                }

                LauncherRoute.SECURITY -> {
                    SecurityScreen(
                        settings = settings,
                        permissionStatus = permissionStatus,
                        onSetLockSystemSettings = viewModel::setLockSystemSettings,
                        onSetupLock = viewModel::setupPassword,
                        onChangeLock = viewModel::changePassword,
                        onRegenerateRecovery = viewModel::regenerateRecoveryCode,
                        onOpenPermissions = { openPermissionsFrom(LauncherRoute.SECURITY) },
                        onBack = { currentRoute = LauncherRoute.SETTINGS }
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

        securityGate?.let { request ->
            PasswordGateDialog(
                title = request.title,
                subtitle = request.subtitle,
                errorMessage = gateError,
                lockType = settings.lockType,
                onVerify = { secret, useRecovery ->
                    if (viewModel.verifySettingsSecret(secret, useRecovery)) {
                        val action = request.onAuthorized
                        securityGate = null
                        gateError = null
                        action()
                    } else {
                        gateError = when {
                            useRecovery -> "Incorrect recovery code."
                            settings.lockType == LockType.PATTERN -> "Incorrect pattern."
                            else -> "Incorrect password."
                        }
                    }
                },
                onDismiss = {
                    securityGate = null
                    gateError = null
                }
            )
        }
    }
}

/**
 * Main window layer stack:
 * - Layer 1: FocusHomeScreen with ONE unified gesture handler (tap, long press, swipe up, swipe down)
 * - Layer 2: AppDrawerScreen with nestedScroll handoff + header drag
 * - Layer 3 (Top Overlay Layer inside main window):
 *     * LongPressMenuSheet (home long-press quick menu)
 *     * AppActionBottomSheet (drawer app long-press menu)
 *     * Accessibility notification-shade prompt banner (when swipe-down finds service off)
 */
@Composable
private fun HomeWithDrawerHost(
    viewModel: MainViewModel,
    settings: com.focuslauncher.app.data.LauncherSettings,
    permissionStatus: PermissionStatus,
    installedApps: List<AppInfo>,
    clockState: com.focuslauncher.app.ui.ClockDisplayState,
    focusRemainingMillis: Long,
    homeTrigger: Int,
    showLongPressMenu: Boolean,
    onShowLongPressMenuChange: (Boolean) -> Unit,
    onOpenFocus: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenPermissions: () -> Unit,
    onRequireAuth: (String, String, () -> Unit) -> Unit,
    onOpenColorSelector: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    var drawerQuery by remember { mutableStateOf("") }
    var showFocusPermissionPrompt by remember { mutableStateOf(false) }
    var showNotificationShadePrompt by remember { mutableStateOf(false) }

    // Top-layer App Drawer Long-Press Menu state
    var activeMenuApp by remember { mutableStateOf<AppInfo?>(null) }
    var isAppMenuVisible by remember { mutableStateOf(false) }
    var limitDialogApp by remember { mutableStateOf<AppInfo?>(null) }
    var missingRequirementDialog by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    val drawerListState = rememberLazyListState()

    val drawerState = remember {
        AnchoredDraggableState(initialValue = DrawerAnchor.CLOSED)
    }

    val drawerAnimSpec = remember(reducedMotion) {
        if (reducedMotion) MotionTokens.FadeTween else MotionTokens.SheetSpring
    }

    val headerFlingBehavior = AnchoredDraggableDefaults.flingBehavior(
        state = drawerState,
        positionalThreshold = { distance -> distance * 0.24f },
        animationSpec = drawerAnimSpec
    )

    fun closeDrawerAndReset() {
        isAppMenuVisible = false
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
        showNotificationShadePrompt = false
        scope.launch {
            drawerState.animateTo(DrawerAnchor.OPEN, animationSpec = drawerAnimSpec)
        }
    }

    LaunchedEffect(drawerState.currentValue) {
        if (drawerState.currentValue == DrawerAnchor.CLOSED) {
            isAppMenuVisible = false
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
            if (drawerQuery.isNotEmpty()) drawerQuery = ""
            if (drawerListState.firstVisibleItemIndex > 0 || drawerListState.firstVisibleItemScrollOffset > 0) {
                drawerListState.scrollToItem(0)
            }
        }
    }

    LaunchedEffect(homeTrigger) {
        if (homeTrigger > 0) {
            isAppMenuVisible = false
            showNotificationShadePrompt = false
            if (drawerState.currentValue != DrawerAnchor.CLOSED) {
                closeDrawerAndReset()
            }
        }
    }

    BackHandler(enabled = drawerState.currentValue != DrawerAnchor.CLOSED && !isAppMenuVisible) {
        closeDrawerAndReset()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
        val swipeDownTriggerPx = with(density) { 48.dp.toPx() }

        LaunchedEffect(heightPx) {
            drawerState.updateAnchors(
                DraggableAnchors {
                    DrawerAnchor.OPEN at 0f
                    DrawerAnchor.CLOSED at heightPx
                }
            )
        }

        // Smooth nested scroll handoff between drawer LazyColumn and closing the drawer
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

        val currentHeightPx by rememberUpdatedState(heightPx)
        val currentDrawerAnimSpec by rememberUpdatedState(drawerAnimSpec)
        val currentShowLongPressMenu by rememberUpdatedState(showLongPressMenu)
        val currentIsAppMenuVisible by rememberUpdatedState(isAppMenuVisible)

        // Single unified Home gesture handler: tap (delegated to children), long press, swipe up (drawer), swipe down (notifications).
        // Keyed on Unit so opening a menu mid-gesture never cancels the active pointer stream before finger-up is consumed.
        val homeGestureModifier = Modifier.pointerInput(Unit) {
            val touchSlop = viewConfiguration.touchSlop
            val longPressTimeout = viewConfiguration.longPressTimeoutMillis

            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                if (currentShowLongPressMenu || currentIsAppMenuVisible || drawerState.currentValue != DrawerAnchor.CLOSED) {
                    return@awaitEachGesture
                }

                val pointerId = down.id
                val startPos = down.position
                val velocityTracker = VelocityTracker()
                velocityTracker.addPosition(down.uptimeMillis, down.position)

                var mode = HomeGestureMode.UNDECIDED
                var swipeDownFired = false
                var longPressFired = false

                // Phase 1: Decide between Tap (child handles), Long Press, Swipe Up, or Swipe Down
                try {
                    withTimeout(longPressTimeout) {
                        while (mode == HomeGestureMode.UNDECIDED) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break

                            if (change.changedToUpIgnoreConsumed()) {
                                // Normal tap — child clickable handles it cleanly
                                return@withTimeout
                            }

                            val totalDx = change.position.x - startPos.x
                            val totalDy = change.position.y - startPos.y

                            if (abs(totalDy) > touchSlop && abs(totalDy) > abs(totalDx)) {
                                if (totalDy < 0f) {
                                    mode = HomeGestureMode.DRAG_DRAWER
                                    val deltaY = change.positionChange().y
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    drawerState.dispatchRawDelta(deltaY)
                                    change.consume()
                                } else {
                                    mode = HomeGestureMode.SWIPE_DOWN
                                    change.consume()
                                    if (!swipeDownFired && totalDy >= swipeDownTriggerPx) {
                                        swipeDownFired = true
                                        if (!FocusGuardAccessibilityService.expandNotifications()) {
                                            showNotificationShadePrompt = true
                                        }
                                    }
                                }
                            } else if (abs(totalDx) > touchSlop) {
                                // Horizontal gesture — cancel long press and exit
                                return@withTimeout
                            }
                        }
                    }
                } catch (_: PointerEventTimeoutCancellationException) {
                    // Pointer stayed still for longPressTimeoutMillis -> trigger Home Long-Press Menu
                    longPressFired = true
                    showNotificationShadePrompt = false
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onShowLongPressMenuChange(true)
                }

                // Consume remaining events on Initial pass (before children) until finger lifts after long press
                if (longPressFired) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        change.consume()
                        if (change.changedToUpIgnoreConsumed()) break
                    }
                    return@awaitEachGesture
                }

                // Phase 2A: Continue 1:1 finger-following drawer drag + spring settle (Initial pass prevents child clicks)
                if (mode == HomeGestureMode.DRAG_DRAWER) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        if (change.changedToUpIgnoreConsumed()) {
                            change.consume()
                            break
                        }
                        val dy = change.positionChange().y
                        if (dy != 0f) {
                            velocityTracker.addPosition(change.uptimeMillis, change.position)
                            drawerState.dispatchRawDelta(dy)
                            change.consume()
                        }
                    }
                    val vy = velocityTracker.calculateVelocity().y
                    val currentOffset = drawerState.offset
                    val h = currentHeightPx.coerceAtLeast(1f)
                    val progress = if (currentOffset.isNaN()) 0f else 1f - (currentOffset / h)
                    val shouldOpen = vy < -450f || (vy <= 450f && progress > 0.24f)
                    scope.launch {
                        drawerState.animateTo(
                            targetValue = if (shouldOpen) DrawerAnchor.OPEN else DrawerAnchor.CLOSED,
                            animationSpec = currentDrawerAnimSpec
                        )
                    }
                }

                // Phase 2B: Continue tracking swipe-down on Initial pass until trigger threshold or release
                if (mode == HomeGestureMode.SWIPE_DOWN) {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        change.consume()
                        val totalDy = change.position.y - startPos.y
                        if (!swipeDownFired && totalDy >= swipeDownTriggerPx) {
                            swipeDownFired = true
                            if (!FocusGuardAccessibilityService.expandNotifications()) {
                                showNotificationShadePrompt = true
                            }
                        }
                        if (change.changedToUpIgnoreConsumed()) break
                    }
                }
            }
        }

        Box(modifier = Modifier.fillMaxSize()) {
            // Layer 1: FocusHomeScreen with ONE unified gesture handler
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(homeGestureModifier)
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
                    onOpenDrawer = { openDrawer() }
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

            // Layer 2: App Drawer Sheet (pure graphicsLayer translationY + nestedScroll handoff)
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
                    installedApps = installedApps,
                    query = drawerQuery,
                    onQueryChange = { drawerQuery = it },
                    listState = drawerListState,
                    onLaunchApp = { pkg ->
                        viewModel.launchApp(pkg)
                        closeDrawerAndReset()
                    },
                    onLongPressApp = { app ->
                        keyboardController?.hide()
                        focusManager.clearFocus(force = true)
                        activeMenuApp = app
                        isAppMenuVisible = true
                    },
                    onClose = { closeDrawerAndReset() },
                    headerDragModifier = Modifier.anchoredDraggable(
                        state = drawerState,
                        orientation = Orientation.Vertical,
                        enabled = !isAppMenuVisible && !showLongPressMenu,
                        flingBehavior = headerFlingBehavior
                    )
                )
            }

            // Layer 3A (Top Overlay Layer): Home Long-Press Floating Quick Menu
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

            // Layer 3B (Top Overlay Layer): App Drawer Long-Press Action Menu
            activeMenuApp?.let { app ->
                AppActionBottomSheet(
                    visible = isAppMenuVisible,
                    app = app,
                    isFav = app.packageName in settings.favoritePackages,
                    isLocked = app.packageName in settings.lockedPackages,
                    isDistracting = app.packageName in settings.distractingPackages,
                    isHidden = app.packageName in settings.hiddenPackages,
                    limitMin = settings.dailyLimitsMinutes[app.packageName],
                    onToggleFavorite = { viewModel.toggleFavorite(app.packageName) },
                    onToggleLocked = {
                        val isLocked = app.packageName in settings.lockedPackages
                        if (!settings.hasPasswordSet) {
                            isAppMenuVisible = false
                            missingRequirementDialog =
                                "Set an App Lock password or pattern in App Lock & Security first." to {
                                    closeDrawerAndReset()
                                    onOpenSecurity()
                                }
                        } else {
                            val kind = if (settings.lockType == LockType.PATTERN) "pattern" else "password"
                            val verb = if (isLocked) "Unlock" else "Lock"
                            isAppMenuVisible = false
                            onRequireAuth(
                                "$verb ${app.label}",
                                "Enter your $kind to ${verb.lowercase()} ${app.label}."
                            ) {
                                viewModel.toggleLocked(app.packageName)
                                if (!isLocked && !permissionStatus.isAccessibilityReady) {
                                    missingRequirementDialog =
                                        "App Lock needs Focus Guard Accessibility permission to work. Open Permissions to enable it." to {
                                            closeDrawerAndReset()
                                            onOpenPermissions()
                                        }
                                }
                            }
                        }
                    },
                    onToggleDistracting = {
                        val isDistracting = app.packageName in settings.distractingPackages
                        viewModel.toggleDistracting(app.packageName)
                        if (!isDistracting && !permissionStatus.isAccessibilityReady) {
                            isAppMenuVisible = false
                            missingRequirementDialog =
                                "Focus blocking and the 5-second pause need Focus Guard Accessibility permission." to {
                                    closeDrawerAndReset()
                                    onOpenPermissions()
                                }
                        }
                    },
                    onDailyLimit = {
                        if (!settings.hasPasswordSet) {
                            isAppMenuVisible = false
                            missingRequirementDialog =
                                "Set an App Lock password or pattern in App Lock & Security first to manage daily time limits." to {
                                    closeDrawerAndReset()
                                    onOpenSecurity()
                                }
                        } else if (!permissionStatus.hasUsageAccess || !permissionStatus.isAccessibilityReady) {
                            isAppMenuVisible = false
                            missingRequirementDialog =
                                "Daily time limits require both Usage Access and Focus Guard Accessibility permissions." to {
                                    closeDrawerAndReset()
                                    onOpenPermissions()
                                }
                        } else {
                            val kind = if (settings.lockType == LockType.PATTERN) "pattern" else "password"
                            isAppMenuVisible = false
                            onRequireAuth(
                                "Daily limit · ${app.label}",
                                "Enter your $kind to change the daily time limit for ${app.label}."
                            ) {
                                limitDialogApp = app
                            }
                        }
                    },
                    onToggleHidden = { viewModel.toggleHidden(app.packageName) },
                    onAppInfo = {
                        isAppMenuVisible = false
                        PermissionHelper.openAppInfo(context, app.packageName)
                    },
                    onUninstall = {
                        isAppMenuVisible = false
                        PermissionHelper.openUninstallApp(context, app.packageName)
                    },
                    onRequestDismiss = { isAppMenuVisible = false },
                    onDismissFinished = {
                        if (!isAppMenuVisible) {
                            activeMenuApp = null
                        }
                    }
                )
            }

            // Layer 3C (Top Overlay Layer): In-window Accessibility prompt for swipe-down notification shade
            AnimatedVisibility(
                visible = showNotificationShadePrompt,
                enter = fadeIn(MotionTokens.FadeTween) + slideInVertically { -it },
                exit = fadeOut(MotionTokens.FadeTween) + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Notification shade requires Accessibility",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Turn on Focus Guard Accessibility so swiping down on Home opens your notifications.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(onClick = { showNotificationShadePrompt = false }) {
                                Text("Dismiss")
                            }
                            Button(
                                onClick = {
                                    showNotificationShadePrompt = false
                                    onOpenPermissions()
                                },
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Enable Accessibility")
                            }
                        }
                    }
                }
            }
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

    limitDialogApp?.let { app ->
        val existing = settings.dailyLimitsMinutes[app.packageName]?.toString() ?: ""
        var minutesText by remember(app.packageName) { mutableStateOf(existing) }

        AlertDialog(
            onDismissRequest = { limitDialogApp = null },
            title = { Text("Daily limit · ${app.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Block this app after how many minutes per day? Blocks even while the app is open.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { minutesText = it.filter(Char::isDigit).take(3) },
                        label = { Text("Minutes per day (e.g. 30)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = minutesText.toIntOrNull()
                        viewModel.setDailyLimit(app.packageName, if (parsed != null && parsed > 0) parsed else null)
                        limitDialogApp = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                Row {
                    if (existing.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                viewModel.setDailyLimit(app.packageName, null)
                                limitDialogApp = null
                            }
                        ) {
                            Text("Remove")
                        }
                    }
                    TextButton(onClick = { limitDialogApp = null }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    missingRequirementDialog?.let { (message, action) ->
        AlertDialog(
            onDismissRequest = { missingRequirementDialog = null },
            title = { Text("Setup needed") },
            text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = {
                        missingRequirementDialog = null
                        action()
                    }
                ) {
                    Text("Open Setup")
                }
            },
            dismissButton = {
                TextButton(onClick = { missingRequirementDialog = null }) {
                    Text("Later")
                }
            }
        )
    }
}
