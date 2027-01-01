package com.focuslauncher.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.focuslauncher.app.data.AppInfo
import com.focuslauncher.app.data.AppRepository
import com.focuslauncher.app.data.FocusSessionState
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.data.TaskItem
import com.focuslauncher.app.ui.ClockDisplayState
import com.focuslauncher.app.ui.components.AppIcons
import com.focuslauncher.app.ui.components.VectorAppIcons
import com.focuslauncher.app.ui.components.formatCountdown
import com.focuslauncher.app.ui.components.pressSquish
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.ui.theme.LocalReducedMotion
import com.focuslauncher.app.ui.theme.MotionTokens
import com.focuslauncher.app.ui.theme.NoFontPaddingStyle
import com.focuslauncher.app.ui.theme.RobotoFlexFonts

/**
 * Rewritten Home Screen built to the exact 390dp proportional specification.
 * Wraps content in Density(screenWidthPx / 390f, fontScale = 1f) so every dimension,
 * gap, shape, and font size renders identically across all screen widths.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FocusHomeScreen(
    settings: LauncherSettings,
    installedApps: List<AppInfo>,
    clockState: ClockDisplayState,
    focusRemainingMillis: Long,
    onLaunchApp: (String) -> Unit,
    onToggleTask: (String) -> Unit,
    onToggleQuickFocus: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenDrawer: () -> Unit,
    onLongPressEmptySpace: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current

    val topTasks = remember(settings.tasks) {
        val pending = settings.tasks.filter { !it.isDone }
            .sortedByDescending { it.isPriority }
        val completed = settings.tasks.filter { it.isDone }
        (pending + completed).take(3)
    }

    val favoriteApps = remember(installedApps, settings.favoritePackages, settings.favoritesCustomized) {
        val byPkg = installedApps.associateBy { it.packageName }
        val explicit = settings.favoritePackages.mapNotNull { byPkg[it] }
        if (explicit.isNotEmpty() || settings.favoritesCustomized) {
            explicit.take(6)
        } else {
            AppRepository.resolveDefaultFavorites(installedApps)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val screenWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)

        CompositionLocalProvider(
            LocalDensity provides Density(screenWidthPx / 390f, fontScale = 1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onLongPress = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPressEmptySpace()
                            }
                        )
                    }
                    .padding(top = 40.dp, start = 22.dp, end = 22.dp, bottom = 12.dp)
            ) {
                // 1. Top Row: Stacked 128sp Clock + 148x148 Polar Date Badge (n=9, a=0.055)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Box(
                            modifier = Modifier.height(110.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = clockState.hour,
                                style = TextStyle(
                                    fontFamily = RobotoFlexFonts.Clock128W900,
                                    fontSize = 128.sp,
                                    letterSpacing = (-5.8).sp,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    platformStyle = NoFontPaddingStyle
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Box(
                            modifier = Modifier.height(110.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = clockState.minute,
                                style = TextStyle(
                                    fontFamily = RobotoFlexFonts.Clock128W900,
                                    fontSize = 128.sp,
                                    letterSpacing = (-5.8).sp,
                                    color = MaterialTheme.colorScheme.primary,
                                    platformStyle = NoFontPaddingStyle
                                ),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    // Date Badge: 148x148, n=9, a=.055, tertiaryContainer
                    Box(
                        modifier = Modifier
                            .size(148.dp)
                            .clip(ExpressiveShapes.DateBadgeShape)
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = clockState.dayOfWeek,
                                style = TextStyle(
                                    fontFamily = RobotoFlexFonts.Bold15W700,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    platformStyle = NoFontPaddingStyle
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = clockState.dayNumber,
                                style = TextStyle(
                                    fontFamily = RobotoFlexFonts.Display56W850,
                                    fontSize = 56.sp,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    platformStyle = NoFontPaddingStyle
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = clockState.monthName,
                                style = TextStyle(
                                    fontFamily = RobotoFlexFonts.Bold15W700,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    platformStyle = NoFontPaddingStyle
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                // 2. Gap 18 + Focus Card (corners 40/40/40/bottomStart=14)
                Spacer(modifier = Modifier.height(18.dp))
                HomeFocusCard(
                    session = settings.focusSession,
                    focusRemainingMillis = focusRemainingMillis,
                    reducedMotion = reducedMotion,
                    onToggleFocus = onToggleQuickFocus,
                    onOpenFocus = onOpenFocus
                )

                // 3. Gap 14 + Header 36 high: "Top 3 today" (19sp wght 750) + "All tasks" (14sp bold primary)
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Top 3 today",
                        style = TextStyle(
                            fontFamily = RobotoFlexFonts.Header19W750,
                            fontSize = 19.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            platformStyle = NoFontPaddingStyle
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "All tasks",
                        style = TextStyle(
                            fontFamily = RobotoFlexFonts.Bold14W700,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.primary,
                            platformStyle = NoFontPaddingStyle
                        ),
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenTasks)
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }

                // 4. Three rows, 52 high, 3 apart, side padding 18, corners 26 outer / 7 inner
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (slotIndex in 0 until 3) {
                        val task = topTasks.getOrNull(slotIndex)
                        val rowShape = ExpressiveShapes.segmentedItemShape(slotIndex, 3)
                        if (task != null) {
                            HomeTaskRow(
                                task = task,
                                shape = rowShape,
                                onToggle = { onToggleTask(task.id) }
                            )
                        } else {
                            HomeAddTaskRow(
                                shape = rowShape,
                                onClick = onOpenTasks
                            )
                        }
                    }
                }

                // 5. ONLY flexible space allowed
                Spacer(modifier = Modifier.weight(1f))

                // 6. Favourites row: SpaceBetween, items 72 wide, shape 64, icon 28, gap 5, label 12sp dim
                if (favoriteApps.isNotEmpty()) {
                    HomeFavouritesRow(
                        apps = favoriteApps,
                        onLaunchApp = onLaunchApp
                    )
                }

                // 7. Gap 8 + Swipe-up area 44 high (Chevron 20 + "Swipe up for apps" 12sp dim)
                Spacer(modifier = Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onOpenDrawer
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = AppIcons.ChevronUp,
                        contentDescription = "Swipe up for apps",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Swipe up for apps",
                        style = TextStyle(
                            fontFamily = RobotoFlexFonts.Label12W500,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            platformStyle = NoFontPaddingStyle
                        ),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeFocusCard(
    session: FocusSessionState,
    focusRemainingMillis: Long,
    reducedMotion: Boolean,
    onToggleFocus: () -> Unit,
    onOpenFocus: () -> Unit
) {
    val buttonInteraction = remember { MutableInteractionSource() }
    val progress = if (session.isRunning && session.totalPhaseDurationMillis > 0L) {
        (1f - focusRemainingMillis.toFloat() / session.totalPhaseDurationMillis.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val progressAlpha by animateFloatAsState(
        targetValue = if (session.isRunning) 1f else 0f,
        animationSpec = MotionTokens.FadeTween,
        label = "focusProgressAlpha"
    )

    val titleText = when {
        session.isRunning && session.isBreakPhase -> "Break"
        else -> "Focus"
    }
    val timerText = if (session.isRunning) {
        formatCountdown(focusRemainingMillis)
    } else {
        String.format("%02d:00", session.workMinutes)
    }
    val subtitleText = if (session.isRunning) {
        if (session.isBreakPhase) "Take a breather · tap to stop" else "Deep focus · tap to stop"
    } else {
        "${session.workMinutes} min focus, ${session.breakMinutes} min break"
    }

    Surface(
        shape = ExpressiveShapes.FocusHeroCardShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(ExpressiveShapes.FocusHeroCardShape)
            .clickable(onClick = onOpenFocus)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, top = 18.dp, end = 18.dp, bottom = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleText,
                        style = TextStyle(
                            fontFamily = RobotoFlexFonts.Bold15W700,
                            fontSize = 15.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            platformStyle = NoFontPaddingStyle
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = timerText,
                        style = TextStyle(
                            fontFamily = RobotoFlexFonts.Display56W850,
                            fontSize = 56.sp,
                            lineHeight = 60.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            platformStyle = NoFontPaddingStyle
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = subtitleText,
                        style = TextStyle(
                            fontFamily = RobotoFlexFonts.Body13W400,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f),
                            platformStyle = NoFontPaddingStyle
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Round button 84dp, primary, OUTLINED play/stop icon 36dp
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .pressSquish(buttonInteraction)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(
                            interactionSource = buttonInteraction,
                            indication = null,
                            onClick = onToggleFocus
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (session.isRunning) AppIcons.StopOutlined else AppIcons.PlayOutlined,
                        contentDescription = if (session.isRunning) "Stop focus" else "Start focus",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }

            // Always reserve 6dp gap + 12dp height for the wavy progress bar
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .graphicsLayer { alpha = progressAlpha },
                contentAlignment = Alignment.Center
            ) {
                if (session.isRunning || progressAlpha > 0.01f) {
                    LinearWavyProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.22f),
                        amplitude = { if (reducedMotion) 0f else 1f }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeTaskRow(
    task: TaskItem,
    shape: androidx.compose.ui.graphics.Shape,
    onToggle: () -> Unit
) {
    val checkFill by animateColorAsState(
        targetValue = if (task.isDone) MaterialTheme.colorScheme.primary else Color.Transparent,
        animationSpec = MotionTokens.ColorTween,
        label = "taskCheckFill"
    )
    val textColor by animateColorAsState(
        targetValue = if (task.isDone) {
            MaterialTheme.colorScheme.onSurfaceVariant
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = MotionTokens.ColorTween,
        label = "taskTextColor"
    )

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(checkFill)
                    .border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (task.isDone) {
                    Icon(
                        imageVector = AppIcons.Check,
                        contentDescription = "Done",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = task.title,
                style = TextStyle(
                    fontFamily = RobotoFlexFonts.Body16W500,
                    fontSize = 16.sp,
                    color = textColor,
                    textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                    platformStyle = NoFontPaddingStyle
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HomeAddTaskRow(
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit
) {
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = RoundedCornerShape(12.dp)
                    )
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = "Add a task",
                style = TextStyle(
                    fontFamily = RobotoFlexFonts.Body16W500,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    platformStyle = NoFontPaddingStyle
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeFavouritesRow(
    apps: List<AppInfo>,
    onLaunchApp: (String) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val itemWidth = if (apps.size <= 4) 72.dp else (346f / apps.size).dp
    val badgeSize = if (apps.size <= 4) 64.dp else 54.dp

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        apps.forEachIndexed { index, app ->
            val slot = index % 4
            val (badgeShape, bgColor, iconColor) = when (slot) {
                0 -> Triple(
                    ExpressiveShapes.FavShape1,
                    colors.primaryContainer,
                    colors.onPrimaryContainer
                )
                1 -> Triple(
                    ExpressiveShapes.FavShape2,
                    colors.tertiaryContainer,
                    colors.onTertiaryContainer
                )
                2 -> Triple(
                    ExpressiveShapes.FavShape3,
                    colors.secondaryContainer,
                    colors.onSecondaryContainer
                )
                else -> Triple(
                    ExpressiveShapes.FavShape4,
                    colors.primaryContainer,
                    colors.onPrimaryContainer
                )
            }

            val glyph = remember(app.packageName, app.label, app.category) {
                VectorAppIcons.resolve(app.packageName, app.label, app.category)
            }
            val interaction = remember { MutableInteractionSource() }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(itemWidth)
                    .pressSquish(interaction)
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = null,
                        onClick = { onLaunchApp(app.packageName) }
                    )
            ) {
                Box(
                    modifier = Modifier
                        .size(badgeSize)
                        .clip(badgeShape)
                        .background(bgColor),
                    contentAlignment = Alignment.Center
                ) {
                    if (glyph != null) {
                        Icon(
                            imageVector = glyph,
                            contentDescription = app.label,
                            tint = iconColor,
                            modifier = Modifier.size(28.dp)
                        )
                    } else {
                        Text(
                            text = app.label.take(1).uppercase(),
                            style = TextStyle(
                                fontFamily = RobotoFlexFonts.Header19W750,
                                fontSize = 22.sp,
                                color = iconColor,
                                platformStyle = NoFontPaddingStyle
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = app.label,
                    style = TextStyle(
                        fontFamily = RobotoFlexFonts.Label12W500,
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant,
                        platformStyle = NoFontPaddingStyle
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
