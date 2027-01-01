package com.focuslauncher.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.focuslauncher.app.ui.components.AppIcons
import com.focuslauncher.app.ui.components.pressSquish
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.ui.theme.LocalReducedMotion
import kotlinx.coroutines.delay

/**
 * Floating long-press quick menu matching Mockup 3:
 * - Dimmed scrim + floating card springing up from bottom
 * - 2x2 asymmetric tiles popping in 45ms apart (Focus, Tasks, Stats, Apps)
 * - Bottom Settings pill + Colour selector button
 * - Dismisses via tap outside, Back, or drag down
 */
@Composable
fun LongPressMenuSheet(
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
    BackHandler(onBack = onDismiss)

    val reducedMotion = LocalReducedMotion.current
    val sheetEnter = remember { Animatable(if (reducedMotion) 1f else 0f) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            sheetEnter.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.56f * sheetEnter.value.coerceIn(0f, 1f)))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = ExpressiveShapes.LongPressSheetShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp)
                .graphicsLayer {
                    val enterY = (1f - sheetEnter.value) * 240f
                    translationY = (enterY + dragOffsetY).coerceAtLeast(-24f)
                    alpha = sheetEnter.value.coerceIn(0f, 1f)
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount ->
                            dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                        },
                        onDragEnd = {
                            if (dragOffsetY > 110f) {
                                onDismiss()
                            } else {
                                dragOffsetY = 0f
                            }
                        },
                        onDragCancel = { dragOffsetY = 0f }
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {} // Consume taps inside card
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
                        staggerIndex = 0,
                        reducedMotion = reducedMotion,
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
                        staggerIndex = 1,
                        reducedMotion = reducedMotion,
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
                        staggerIndex = 2,
                        reducedMotion = reducedMotion,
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
                        staggerIndex = 3,
                        reducedMotion = reducedMotion,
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
    staggerIndex: Int,
    reducedMotion: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val popProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }

    LaunchedEffect(Unit) {
        if (!reducedMotion) {
            delay(staggerIndex * 45L)
            popProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = shape,
        color = containerColor,
        modifier = modifier
            .height(114.dp)
            .graphicsLayer {
                val p = popProgress.value
                scaleX = 0.86f + 0.14f * p
                scaleY = 0.86f + 0.14f * p
                alpha = p.coerceIn(0f, 1f)
            }
            .pressSquish(interaction, pressedScale = 0.93f)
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
