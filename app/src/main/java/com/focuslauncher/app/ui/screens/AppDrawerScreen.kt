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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslauncher.app.data.AppInfo
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.ui.components.AppIcons
import com.focuslauncher.app.ui.components.ShapedAppIcon
import com.focuslauncher.app.ui.components.pressSquish
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.ui.theme.LocalReducedMotion
import com.focuslauncher.app.ui.theme.MotionTokens
import com.focuslauncher.app.ui.theme.NoFontPaddingStyle
import com.focuslauncher.app.ui.theme.RobotoFlexFonts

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
 * - Long-pressing an app calls onLongPressApp so MainActivity renders AppActionBottomSheet
 *   on the absolute top overlay layer inside the main window (no Dialog/Popup/ModalBottomSheet).
 * - Bottom search bar with ZERO auto-focus; Enter/Go launches the top match.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerScreen(
    settings: LauncherSettings,
    installedApps: List<AppInfo>,
    query: String,
    onQueryChange: (String) -> Unit,
    listState: LazyListState,
    onLaunchApp: (String) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
    onClose: () -> Unit,
    headerDragModifier: Modifier = Modifier,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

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

    Surface(
        shape = ExpressiveShapes.DrawerSheetShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Draggable header area (handle + "Apps" + close button)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(headerDragModifier)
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
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onLongPressApp(app)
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
}

/**
 * Slide-up App Long-Press Menu drawn on the top overlay layer of the main window
 * (no Dialog, Popup, or ModalBottomSheet).
 *
 * State machine guarantees:
 * - Anchors are updated before animateTo() inside the same coroutine.
 * - reachedOpen becomes true ONLY after sheetState.currentValue reaches OPEN,
 *   preventing the frame-1 flicker/immediate-dismiss bug.
 * - Backdrop scrim tap is enabled ONLY after reachedOpen is true, so lifting the
 *   finger after long-pressing an app can never accidentally dismiss the menu.
 */
@Composable
fun AppActionBottomSheet(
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

    val sheetState = remember(app.packageName) {
        AnchoredDraggableState(initialValue = ActionSheetAnchor.CLOSED)
    }
    var reachedOpen by remember(app.packageName) { mutableStateOf(false) }

    val flingBehavior = AnchoredDraggableDefaults.flingBehavior(
        state = sheetState,
        positionalThreshold = { distance -> distance * 0.28f },
        animationSpec = MotionTokens.SheetSpring
    )

    BackHandler(enabled = visible) {
        onRequestDismiss()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val sheetTravelPx = with(density) { 560.dp.toPx() }
            .coerceAtMost(constraints.maxHeight.toFloat())
            .coerceAtLeast(1f)

        val animSpec = if (reducedMotion) MotionTokens.FadeTween else MotionTokens.SheetSpring

        LaunchedEffect(visible, sheetTravelPx) {
            sheetState.updateAnchors(
                DraggableAnchors {
                    ActionSheetAnchor.OPEN at 0f
                    ActionSheetAnchor.CLOSED at sheetTravelPx
                }
            )
            if (visible) {
                sheetState.animateTo(
                    targetValue = ActionSheetAnchor.OPEN,
                    animationSpec = animSpec
                )
            } else {
                sheetState.animateTo(
                    targetValue = ActionSheetAnchor.CLOSED,
                    animationSpec = animSpec
                )
                reachedOpen = false
                onDismissFinished()
            }
        }

        // Only dismiss on swipe-down AFTER the sheet has genuinely reached OPEN
        LaunchedEffect(sheetState.currentValue) {
            when (sheetState.currentValue) {
                ActionSheetAnchor.OPEN -> {
                    reachedOpen = true
                }
                ActionSheetAnchor.CLOSED -> {
                    if (reachedOpen) {
                        reachedOpen = false
                        if (visible) {
                            onRequestDismiss()
                        }
                        onDismissFinished()
                    }
                }
            }
        }

        val scrimFade by animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = MotionTokens.FadeTween,
            label = "appMenuScrimFade"
        )

        // Dimmed backdrop scrim (clicks ignored until sheet has opened)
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
                    enabled = reachedOpen && visible,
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
