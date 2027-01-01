package com.focuslauncher.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslauncher.app.data.AppInfo
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.ui.PermissionStatus
import com.focuslauncher.app.ui.components.AppIcons
import com.focuslauncher.app.ui.components.ShapedAppIcon
import com.focuslauncher.app.ui.components.pressSquish
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.ui.theme.LocalReducedMotion
import com.focuslauncher.app.ui.theme.MotionTokens
import com.focuslauncher.app.ui.theme.NoFontPaddingStyle
import com.focuslauncher.app.ui.theme.RobotoFlexFonts
import com.focuslauncher.app.util.PermissionHelper
import kotlinx.coroutines.launch

@Immutable
private data class DrawerRowItem(
    val app: AppInfo,
    val letterLabel: String?,
    val shape: Shape,
    val topSpacing: Dp
)

private enum class ActionSheetAnchor {
    OPEN,
    CLOSED
}

/**
 * Material 3 Expressive App Drawer:
 * - LazyColumn with ONE item per app row, stable key + contentType, default Android fling
 * - Clean header: "Apps" + close chevron only (hidden-apps toggle lives in Settings)
 * - Custom finger-following spring AppActionBottomSheet matching Task 2 specification
 * - Bottom search bar with ZERO auto-focus
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    settings: LauncherSettings,
    permissionStatus: PermissionStatus,
    installedApps: List<AppInfo>,
    query: String,
    onQueryChange: (String) -> Unit,
    listState: LazyListState,
    openProgressProvider: () -> Float,
    onLaunchApp: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleHidden: (String) -> Unit,
    onToggleLocked: (String) -> Unit,
    onToggleDistracting: (String) -> Unit,
    onSetDailyLimit: (String, Int?) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeMenuApp by remember { mutableStateOf<AppInfo?>(null) }
    var isMenuVisible by remember { mutableStateOf(false) }
    var limitDialogApp by remember { mutableStateOf<AppInfo?>(null) }
    var missingRequirementDialog by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    val filteredApps = remember(installedApps, settings.hiddenPackages, settings.showHiddenApps, query) {
        val trimmed = query.trim().lowercase()
        installedApps.filter { app ->
            val hiddenAllowed = settings.showHiddenApps || trimmed.isNotEmpty() || app.packageName !in settings.hiddenPackages
            val queryMatch = trimmed.isEmpty() || app.label.lowercase().contains(trimmed)
            hiddenAllowed && queryMatch
        }
    }

    // Flatten into ONE item per app row with pre-computed segmented shapes and letter labels
    val drawerRows = remember(filteredApps) {
        val groups = filteredApps
            .groupBy { it.sectionLetter }
            .entries
            .sortedBy { if (it.key == "#") "ZZZ" else it.key }

        buildList(filteredApps.size) {
            groups.forEachIndexed { groupIdx, (letter, apps) ->
                apps.forEachIndexed { idx, app ->
                    add(
                        DrawerRowItem(
                            app = app,
                            letterLabel = if (idx == 0) letter else null,
                            shape = ExpressiveShapes.segmentedItemShape(idx, apps.size),
                            topSpacing = when {
                                groupIdx == 0 && idx == 0 -> 0.dp
                                idx == 0 -> 12.dp
                                else -> 3.dp
                            }
                        )
                    )
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Surface(
            shape = ExpressiveShapes.DrawerSheetShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
            ) {
                // Drag handle pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }

                // Header: "Apps" + close chevron button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Apps",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    val closeInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .pressSquish(closeInteraction)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .clickable(
                                interactionSource = closeInteraction,
                                indication = null,
                                onClick = onClose
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.ChevronDown,
                            contentDescription = "Close apps",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Flat LazyColumn: ONE item per app row, stable key + contentType, default Android fling
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 14.dp)
                ) {
                    if (drawerRows.isEmpty()) {
                        item(key = "empty_state", contentType = "empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No matching apps",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(
                            items = drawerRows,
                            key = { it.app.packageName },
                            contentType = { "app_row" }
                        ) { rowItem ->
                            val app = rowItem.app
                            val isFav = app.packageName in settings.favoritePackages
                            val isLocked = app.packageName in settings.lockedPackages
                            val isDistracting = app.packageName in settings.distractingPackages
                            val isHidden = app.packageName in settings.hiddenPackages
                            val limitMin = settings.dailyLimitsMinutes[app.packageName]

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = rowItem.topSpacing),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.width(26.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    if (rowItem.letterLabel != null) {
                                        Text(
                                            text = rowItem.letterLabel,
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                fontWeight = FontWeight.ExtraBold
                                            ),
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(start = 4.dp)
                                        )
                                    }
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    DrawerAppRow(
                                        app = app,
                                        shape = rowItem.shape,
                                        isFav = isFav,
                                        isLocked = isLocked,
                                        isDistracting = isDistracting,
                                        isHidden = isHidden,
                                        limitMinutes = limitMin,
                                        onClick = { onLaunchApp(app.packageName) },
                                        onLongClick = {
                                            activeMenuApp = app
                                            isMenuVisible = true
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom Search Bar — NEVER auto-focused (user taps to open keyboard)
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .height(54.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = "Search apps",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = onQueryChange,
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                                keyboardActions = KeyboardActions(
                                    onGo = {
                                        filteredApps.firstOrNull()?.let { onLaunchApp(it.packageName) }
                                    }
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (query.isNotEmpty()) {
                            IconButton(
                                onClick = { onQueryChange("") },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Task 2: Slide-up spring App Long-Press Menu with animated open & animated close
        activeMenuApp?.let { app ->
            AppActionBottomSheet(
                visible = isMenuVisible,
                app = app,
                isFav = app.packageName in settings.favoritePackages,
                isLocked = app.packageName in settings.lockedPackages,
                isDistracting = app.packageName in settings.distractingPackages,
                isHidden = app.packageName in settings.hiddenPackages,
                limitMin = settings.dailyLimitsMinutes[app.packageName],
                onToggleFavorite = { onToggleFavorite(app.packageName) },
                onToggleLocked = {
                    val isLocked = app.packageName in settings.lockedPackages
                    if (!isLocked && !settings.hasPasswordSet) {
                        isMenuVisible = false
                        missingRequirementDialog =
                            "Set an App Lock password in Settings first before locking apps." to onOpenSettings
                    } else if (!isLocked && !permissionStatus.isAccessibilityReady) {
                        onToggleLocked(app.packageName)
                        isMenuVisible = false
                        missingRequirementDialog =
                            "App Lock needs Focus Guard Accessibility permission to work. Open Permissions to enable it." to onOpenPermissions
                    } else {
                        onToggleLocked(app.packageName)
                    }
                },
                onToggleDistracting = {
                    val isDistracting = app.packageName in settings.distractingPackages
                    onToggleDistracting(app.packageName)
                    if (!isDistracting && !permissionStatus.isAccessibilityReady) {
                        isMenuVisible = false
                        missingRequirementDialog =
                            "Focus blocking and the 5-second pause need Focus Guard Accessibility permission." to onOpenPermissions
                    }
                },
                onDailyLimit = {
                    val hasLimit = settings.dailyLimitsMinutes[app.packageName] != null
                    if (hasLimit) {
                        onSetDailyLimit(app.packageName, null)
                    } else if (!permissionStatus.hasUsageAccess || !permissionStatus.isAccessibilityReady) {
                        isMenuVisible = false
                        missingRequirementDialog =
                            "Daily time limits require both Usage Access and Focus Guard Accessibility permissions." to onOpenPermissions
                    } else {
                        isMenuVisible = false
                        limitDialogApp = app
                    }
                },
                onToggleHidden = { onToggleHidden(app.packageName) },
                onAppInfo = {
                    isMenuVisible = false
                    PermissionHelper.openAppInfo(context, app.packageName)
                },
                onUninstall = {
                    isMenuVisible = false
                    PermissionHelper.openUninstallApp(context, app.packageName)
                },
                onRequestDismiss = { isMenuVisible = false },
                onDismissFinished = {
                    if (!isMenuVisible) {
                        activeMenuApp = null
                    }
                }
            )
        }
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
                        onSetDailyLimit(app.packageName, if (parsed != null && parsed > 0) parsed else null)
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
                                onSetDailyLimit(app.packageName, null)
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

/**
 * Task 2: Slide-up bottom sheet with spring(0.85f, 300f), near-black surface,
 * finger-following drag with velocity preservation, interruptible & reversible mid-animation,
 * and matching animated close.
 */
@Composable
private fun AppActionBottomSheet(
    visible: Boolean,
    app: AppInfo,
    isFav: Boolean,
    isLocked: Boolean,
    isDistracting: Boolean,
    isHidden: Boolean,
    limitMin: Int?,
    onToggleFavorite: () -> Unit,
    onToggleLocked: () -> Unit,
    onToggleDistracting: () -> Unit,
    onDailyLimit: () -> Unit,
    onToggleHidden: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onRequestDismiss: () -> Unit,
    onDismissFinished: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val sheetState = remember(app.packageName) {
        AnchoredDraggableState(initialValue = ActionSheetAnchor.CLOSED)
    }
    var hasOpenedOnce by remember(app.packageName) { mutableStateOf(false) }

    val flingBehavior = AnchoredDraggableDefaults.flingBehavior(
        state = sheetState,
        positionalThreshold = { distance -> distance * 0.28f },
        animationSpec = MotionTokens.SheetSpring
    )

    BackHandler(enabled = visible) {
        onRequestDismiss()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val sheetTravelPx = with(density) { 560.dp.toPx() }.coerceAtMost(constraints.maxHeight.toFloat())

        LaunchedEffect(sheetTravelPx) {
            sheetState.updateAnchors(
                DraggableAnchors {
                    ActionSheetAnchor.OPEN at 0f
                    ActionSheetAnchor.CLOSED at sheetTravelPx
                }
            )
        }

        LaunchedEffect(visible, sheetTravelPx) {
            if (visible) {
                hasOpenedOnce = true
                sheetState.animateTo(
                    targetValue = ActionSheetAnchor.OPEN,
                    animationSpec = if (reducedMotion) MotionTokens.FadeTween else MotionTokens.SheetSpring
                )
            } else if (hasOpenedOnce) {
                sheetState.animateTo(
                    targetValue = ActionSheetAnchor.CLOSED,
                    animationSpec = if (reducedMotion) MotionTokens.FadeTween else MotionTokens.SheetSpring
                )
                onDismissFinished()
            }
        }

        // If user swiped the sheet all the way down, notify parent
        LaunchedEffect(sheetState.currentValue) {
            if (hasOpenedOnce && sheetState.currentValue == ActionSheetAnchor.CLOSED) {
                if (visible) onRequestDismiss()
                onDismissFinished()
            }
        }

        val scrimFade by animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = MotionTokens.FadeTween,
            label = "appMenuScrimFade"
        )

        // Dimmed backdrop scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val raw = sheetState.offset
                    val dragFraction = if (raw.isNaN() || sheetTravelPx <= 0f) {
                        scrimFade
                    } else {
                        (1f - (raw / sheetTravelPx)).coerceIn(0f, 1f)
                    }
                    alpha = dragFraction
                }
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onRequestDismiss
                )
        )

        // Near-black slide-up sheet
        Surface(
            shape = ExpressiveShapes.BottomSheetTopShape,
            color = Color(0xFF0E0C12),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .graphicsLayer {
                    val raw = sheetState.offset
                    translationY = if (raw.isNaN()) sheetTravelPx else raw.coerceAtLeast(0f)
                }
                .anchoredDraggable(
                    state = sheetState,
                    orientation = Orientation.Vertical,
                    flingBehavior = flingBehavior
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 14.dp)
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }

                // App name on top
                Text(
                    text = app.label,
                    style = TextStyle(
                        fontFamily = RobotoFlexFonts.Title22W750,
                        fontSize = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        platformStyle = NoFontPaddingStyle
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(bottom = 14.dp)
                )

                // Thin divider
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // 7 action rows, 4dp between rows
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppActionMenuRow(
                        icon = AppIcons.StarOutlined,
                        label = if (isFav) "Remove from favourites" else "Add to favourites (max 6)",
                        isActive = isFav,
                        onClick = onToggleFavorite
                    )
                    AppActionMenuRow(
                        icon = AppIcons.LockOutlined,
                        label = if (isLocked) "Unlock app" else "Lock with password",
                        isActive = isLocked,
                        onClick = onToggleLocked
                    )
                    AppActionMenuRow(
                        icon = AppIcons.ShieldOutlined,
                        label = if (isDistracting) "Unmark distracting" else "Mark as distracting",
                        isActive = isDistracting,
                        onClick = onToggleDistracting
                    )
                    AppActionMenuRow(
                        icon = AppIcons.TimerOutlined,
                        label = if (limitMin != null) "Remove daily limit (${limitMin}m)" else "Daily time limit",
                        isActive = limitMin != null,
                        onClick = onDailyLimit
                    )
                    AppActionMenuRow(
                        icon = AppIcons.EyeOffOutlined,
                        label = if (isHidden) "Show in drawer" else "Hide from drawer",
                        isActive = isHidden,
                        onClick = onToggleHidden
                    )
                    AppActionMenuRow(
                        icon = AppIcons.InfoOutlined,
                        label = "App info",
                        isActive = false,
                        onClick = onAppInfo
                    )
                    if (!app.isSystemApp) {
                        AppActionMenuRow(
                            icon = AppIcons.DeleteOutlined,
                            label = "Uninstall",
                            isActive = false,
                            isDestructive = true,
                            onClick = onUninstall
                        )
                    }
                }
            }
        }
    }
}

/**
 * Single row in the App Long-Press Menu:
 * - 48dp circle with 24dp outlined icon, 18dp gap, 18sp label
 * - OFF state: primary at 12% alpha circle, primary icon
 * - ON state: solid primary circle, onPrimary icon, animated with 300ms FastOutSlowInEasing
 */
@Composable
private fun AppActionMenuRow(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    isDestructive: Boolean = false,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val targetCircleBg = when {
        isDestructive -> colors.error.copy(alpha = 0.14f)
        isActive -> colors.primary
        else -> colors.primary.copy(alpha = 0.12f)
    }
    val targetIconTint = when {
        isDestructive -> colors.error
        isActive -> colors.onPrimary
        else -> colors.primary
    }

    val circleBg by animateColorAsState(
        targetValue = targetCircleBg,
        animationSpec = MotionTokens.ColorTween,
        label = "actionRowCircleBg"
    )
    val iconTint by animateColorAsState(
        targetValue = targetIconTint,
        animationSpec = MotionTokens.ColorTween,
        label = "actionRowIconTint"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(circleBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = label,
            style = TextStyle(
                fontFamily = RobotoFlexFonts.Body18W500,
                fontSize = 18.sp,
                color = if (isDestructive) colors.error else colors.onSurface,
                platformStyle = NoFontPaddingStyle
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DrawerAppRow(
    app: AppInfo,
    shape: Shape,
    isFav: Boolean,
    isLocked: Boolean,
    isDistracting: Boolean,
    isHidden: Boolean,
    limitMinutes: Int?,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val badgeText = when {
        isHidden -> "Hidden"
        limitMinutes != null -> "Limit ${limitMinutes}m"
        isLocked -> "Locked"
        isFav -> "Favourite"
        isDistracting -> "Paused"
        else -> null
    }

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ShapedAppIcon(
                packageName = app.packageName,
                label = app.label,
                category = app.category,
                badgeSize = 42.dp
            )

            Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            if (badgeText != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
