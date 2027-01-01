package com.focuslauncher.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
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
import com.focuslauncher.app.ui.components.ShapedAppIcon
import com.focuslauncher.app.ui.components.formatCountdown
import com.focuslauncher.app.ui.components.pressSquish
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.ui.theme.LocalReducedMotion

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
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

    // Default to Phone, Messages, Camera, Notes (never alphabetical!) until user customizes
    val favoriteApps = remember(settings.favoritePackages, settings.favoritesCustomized, installedApps) {
        if (settings.favoritesCustomized) {
            val byPkg = installedApps.associateBy { it.packageName }
            settings.favoritePackages.mapNotNull { byPkg[it] }.take(6)
        } else {
            AppRepository.resolveDefaultFavorites(installedApps)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .pointerInput(Unit) {
                detectTapGestures(
                    onLongPress = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPressEmptySpace()
                    }
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        val compactWidth = maxWidth < 375.dp
        val clockSizeSp = if (compactWidth) 114.sp else 126.sp
        val clockLineHeightSp = if (compactWidth) 98.sp else 108.sp
        val dateBadgeSize = if (compactWidth) 116.dp else 128.dp

        // Tight top stack (Clock -> Focus -> Top 3), then ONE flexible Spacer above Favourites
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Stacked Clock + Scalloped Date Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val density = LocalDensity.current
                val cappedDensity = remember(density) {
                    Density(
                        density = density.density,
                        fontScale = density.fontScale.coerceAtMost(1.08f)
                    )
                }

                CompositionLocalProvider(LocalDensity provides cappedDensity) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy((-14).dp)
                    ) {
                        SlidingClockRow(
                            text = clockState.hour,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontSize = clockSizeSp,
                            lineHeight = clockLineHeightSp,
                            reducedMotion = reducedMotion
                        )
                        SlidingClockRow(
                            text = clockState.minute,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = clockSizeSp,
                            lineHeight = clockLineHeightSp,
                            reducedMotion = reducedMotion
                        )
                    }
                }

                // Scalloped Cookie9Sided Date Badge
                Box(
                    modifier = Modifier
                        .size(dateBadgeSize)
                        .clip(ExpressiveShapes.cookie9SidedShape())
                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    CompositionLocalProvider(LocalDensity provides cappedDensity) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = clockState.dayOfWeek,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1
                            )
                            Text(
                                text = clockState.dayNumber,
                                fontSize = if (compactWidth) 38.sp else 42.sp,
                                lineHeight = if (compactWidth) 40.sp else 44.sp,
                                fontWeight = FontWeight.Black,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1
                            )
                            Text(
                                text = clockState.monthName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Saturated Expressive Focus Card
            FocusHeroCard(
                session = settings.focusSession,
                remainingMillis = focusRemainingMillis,
                reducedMotion = reducedMotion,
                onCardClick = onOpenFocus,
                onTogglePlayStop = onToggleQuickFocus
            )

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Top 3 Today Segmented List
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Top 3 today",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "All tasks",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenTasks)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                if (topTasks.isEmpty()) {
                    Surface(
                        onClick = onOpenTasks,
                        shape = ExpressiveShapes.segmentedItemShape(0, 1),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Add your top 3 tasks for today",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        topTasks.forEachIndexed { index, task ->
                            HomeTaskRow(
                                task = task,
                                shape = ExpressiveShapes.segmentedItemShape(index, topTasks.size),
                                reducedMotion = reducedMotion,
                                onToggle = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleTask(task.id)
                                }
                            )
                        }
                    }
                }
            }

            // Single flexible space above favourites (eliminates big empty gaps between top cards)
            Spacer(modifier = Modifier.weight(1f))

            // 4. Favourites Row (up to 6 shaped vector icons) + Swipe Hint
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (favoriteApps.isNotEmpty()) {
                    val badgeSize = when {
                        favoriteApps.size >= 6 -> if (compactWidth) 44.dp else 48.dp
                        favoriteApps.size == 5 -> if (compactWidth) 50.dp else 54.dp
                        else -> if (compactWidth) 56.dp else 62.dp
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Top
                    ) {
                        favoriteApps.forEach { app ->
                            val interaction = remember(app.packageName) { MutableInteractionSource() }
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .pressSquish(interaction, pressedScale = 0.91f)
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        onClick = { onLaunchApp(app.packageName) }
                                    ),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ShapedAppIcon(
                                    packageName = app.packageName,
                                    label = app.label,
                                    category = app.category,
                                    badgeSize = badgeSize
                                )
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenDrawer)
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = AppIcons.ChevronUp,
                        contentDescription = "Open apps",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Swipe up for apps",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SlidingClockRow(
    text: String,
    color: androidx.compose.ui.graphics.Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    lineHeight: androidx.compose.ui.unit.TextUnit,
    reducedMotion: Boolean
) {
    if (reducedMotion) {
        Text(
            text = text,
            fontSize = fontSize,
            lineHeight = lineHeight,
            fontWeight = FontWeight.Black,
            letterSpacing = (-5).sp,
            color = color,
            maxLines = 1
        )
    } else {
        AnimatedContent(
            targetState = text,
            transitionSpec = {
                (slideInVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    initialOffsetY = { it / 2 }
                ) + fadeIn(tween(180))) togetherWith
                    (slideOutVertically(
                        animationSpec = tween(160),
                        targetOffsetY = { -it / 2 }
                    ) + fadeOut(tween(140)))
            },
            label = "clockDigits"
        ) { target ->
            Text(
                text = target,
                fontSize = fontSize,
                lineHeight = lineHeight,
                fontWeight = FontWeight.Black,
                letterSpacing = (-5).sp,
                color = color,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FocusHeroCard(
    session: FocusSessionState,
    remainingMillis: Long,
    reducedMotion: Boolean,
    onCardClick: () -> Unit,
    onTogglePlayStop: () -> Unit
) {
    val cardInteraction = remember { MutableInteractionSource() }
    val playInteraction = remember { MutableInteractionSource() }

    val buttonCorner by animateDpAsState(
        targetValue = if (session.isRunning) 20.dp else 36.dp,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "focusButtonMorph"
    )

    val displayTime = if (session.isRunning) {
        formatCountdown(remainingMillis)
    } else {
        String.format("%02d:00", session.workMinutes)
    }

    val subtitle = when {
        session.isRunning && session.isBreakPhase -> "Break phase · Apps unlocked"
        session.isRunning -> "Distracting apps paused"
        else -> "${session.workMinutes} min focus, ${session.breakMinutes} min break"
    }

    val progress = if (session.isRunning && session.totalPhaseDurationMillis > 0L) {
        (1f - remainingMillis.toFloat() / session.totalPhaseDurationMillis.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        onClick = onCardClick,
        interactionSource = cardInteraction,
        shape = ExpressiveShapes.FocusHeroCardShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .pressSquish(cardInteraction, pressedScale = 0.97f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (session.isRunning && session.isBreakPhase) "Break" else "Focus",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                    Text(
                        text = displayTime,
                        style = MaterialTheme.typography.displayMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.80f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .pressSquish(playInteraction, pressedScale = 0.91f)
                        .clip(RoundedCornerShape(buttonCorner))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable(
                            interactionSource = playInteraction,
                            indication = null,
                            onClick = onTogglePlayStop
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (session.isRunning) AppIcons.Stop else AppIcons.Play,
                        contentDescription = if (session.isRunning) "Stop focus" else "Start focus",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            if (session.isRunning) {
                LinearWavyProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.22f)
                )
            }
        }
    }
}

@Composable
private fun HomeTaskRow(
    task: TaskItem,
    shape: androidx.compose.ui.graphics.Shape,
    reducedMotion: Boolean,
    onToggle: () -> Unit
) {
    val checkBg by animateColorAsState(
        targetValue = if (task.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = if (reducedMotion) tween(0) else tween(200),
        label = "taskCheckBg"
    )
    val checkCorner by animateDpAsState(
        targetValue = if (task.isDone) 8.dp else 13.dp,
        animationSpec = if (reducedMotion) tween(0) else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "taskCheckCorner"
    )

    Surface(
        onClick = onToggle,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(checkCorner))
                    .background(checkBg)
                    .border(
                        width = 1.8.dp,
                        color = if (task.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        shape = RoundedCornerShape(checkCorner)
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

            Text(
                text = task.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (task.isDone) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
