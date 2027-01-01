package com.focuslauncher.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focuslauncher.app.ui.components.AppIcons
import com.focuslauncher.app.ui.components.pressSquish
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.ui.theme.LocalReducedMotion
import com.focuslauncher.app.ui.theme.MotionTokens

private enum class QuickMenuAnchor {
    OPEN,
    CLOSED
}

/**
 * Floating long-press quick menu:
 * - Driven by AnchoredDraggableState with spring(0.85f, 300f)
 * - Follows finger 1:1, preserves swipe velocity on release, interruptible & reversible mid-animation
 * - Matching animated open AND animated close (never disappears instantly)
 * - Pure graphicsLayer translation & alpha
 */
@Composable
fun LongPressMenuSheet(
    visible: Boolean,
    pendingTaskCount: Int,
    focusSubtitle: String,
    onOpenFocus: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenStats: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenColorSelector: () -> Unit,
    onDismiss: () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val density = LocalDensity.current

    val sheetState = remember {
        AnchoredDraggableState(initialValue = QuickMenuAnchor.CLOSED)
    }
    var hasOpened by remember { mutableStateOf(false) }

    val flingBehavior = AnchoredDraggableDefaults.flingBehavior(
        state = sheetState,
        positionalThreshold = { distance -> distance * 0.28f },
        animationSpec = MotionTokens.SheetSpring
    )

    BackHandler(enabled = visible) {
        onDismiss()
    }

    val scrimFade by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = MotionTokens.FadeTween,
        label = "quickMenuScrimFade"
    )

    // Keep unmounted once completely closed and hidden
    if (!visible && !hasOpened && sheetState.currentValue == QuickMenuAnchor.CLOSED) {
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val travelPx = with(density) { 420.dp.toPx() }.coerceAtMost(constraints.maxHeight.toFloat())

        LaunchedEffect(travelPx) {
            sheetState.updateAnchors(
                DraggableAnchors {
                    QuickMenuAnchor.OPEN at 0f
                    QuickMenuAnchor.CLOSED at travelPx
                }
            )
        }

        LaunchedEffect(visible, travelPx) {
            if (visible) {
                hasOpened = true
                sheetState.animateTo(
                    targetValue = QuickMenuAnchor.OPEN,
                    animationSpec = if (reducedMotion) MotionTokens.FadeTween else MotionTokens.SheetSpring
                )
            } else if (hasOpened) {
                sheetState.animateTo(
                    targetValue = QuickMenuAnchor.CLOSED,
                    animationSpec = if (reducedMotion) MotionTokens.FadeTween else MotionTokens.SheetSpring
                )
                hasOpened = false
            }
        }

        LaunchedEffect(sheetState.currentValue) {
            if (hasOpened && visible && sheetState.currentValue == QuickMenuAnchor.CLOSED) {
                onDismiss()
            }
        }

        val isInteractive = visible || sheetState.currentValue != QuickMenuAnchor.CLOSED
        if (!isInteractive) return@BoxWithConstraints

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val raw = sheetState.offset
                    val dragFraction = if (raw.isNaN() || travelPx <= 0f) {
                        scrimFade
                    } else {
                        (1f - (raw / travelPx)).coerceIn(0f, 1f)
                    }
                    alpha = dragFraction
                }
                .background(Color.Black.copy(alpha = 0.56f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        Surface(
            shape = ExpressiveShapes.LongPressSheetShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .graphicsLayer {
                    val raw = sheetState.offset
                    val y = if (raw.isNaN()) travelPx else raw.coerceAtLeast(0f)
                    translationY = y
                    alpha = (1f - (y / travelPx.coerceAtLeast(1f)) * 0.4f).coerceIn(0f, 1f)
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
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Drag handle
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                }

                // Row 1: Focus + Tasks
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickMenuTile(
                        title = "Focus",
                        subtitle = focusSubtitle,
                        icon = AppIcons.Timer,
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        shape = ExpressiveShapes.TileTopLeftShape,
                        onClick = onOpenFocus,
                        modifier = Modifier.weight(1f)
                    )
                    QuickMenuTile(
                        title = "Tasks",
                        subtitle = if (pendingTaskCount == 0) "All clear" else "$pendingTaskCount for today",
                        icon = AppIcons.Tasks,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        shape = ExpressiveShapes.TileTopRightShape,
                        onClick = onOpenTasks,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Row 2: Stats + Apps
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickMenuTile(
                        title = "Stats",
                        subtitle = "Screen time",
                        icon = AppIcons.Chart,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        shape = ExpressiveShapes.TileBottomLeftShape,
                        onClick = onOpenStats,
                        modifier = Modifier.weight(1f)
                    )
                    QuickMenuTile(
                        title = "Apps",
                        subtitle = "Open drawer",
                        icon = AppIcons.AppsGrid,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        shape = ExpressiveShapes.TileBottomRightShape,
                        onClick = onOpenApps,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Bottom row: Settings pill + Colour button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val settingsInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onOpenSettings,
                        interactionSource = settingsInteraction,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .pressSquish(settingsInteraction)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val colorInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onOpenColorSelector,
                        interactionSource = colorInteraction,
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(54.dp)
                            .pressSquish(colorInteraction)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = AppIcons.Palette,
                                contentDescription = "Choose colour",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickMenuTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = shape,
        color = containerColor,
        modifier = modifier
            .height(114.dp)
            .pressSquish(interaction, pressedScale = 0.94f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(26.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = contentColor,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = contentColor.copy(alpha = 0.80f),
                    maxLines = 1
                )
            }
        }
    }
}
