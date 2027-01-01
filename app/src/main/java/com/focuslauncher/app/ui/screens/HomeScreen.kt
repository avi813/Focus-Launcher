package com.focuslauncher.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.focuslauncher.app.data.AppInfo
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.data.TaskItem
import com.focuslauncher.app.ui.PermissionStatus
import com.focuslauncher.app.ui.components.AppIconView
import com.focuslauncher.app.ui.components.AppIcons
import com.focuslauncher.app.ui.components.formatCountdown
import com.focuslauncher.app.ui.theme.LocalLiteMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeScreen(
    settings: LauncherSettings,
    installedApps: List<AppInfo>,
    nowMillis: Long,
    permissionStatus: PermissionStatus,
    getCachedIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (String) -> Unit,
    onToggleTaskDone: (String) -> Unit,
    onQuickToggleFocus: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenFocus: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenScreenTime: () -> Unit,
    onOpenSettings: () -> Unit,
    onFixAccessibility: () -> Unit
) {
    val liteMode = LocalLiteMode.current

    val timeString = remember(nowMillis / 15_000L) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateString = remember(nowMillis / 60_000L) {
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date(nowMillis))
    }

    val top3Tasks: List<TaskItem> = remember(settings.tasks) {
        settings.tasks
            .filterNot { it.isDone }
            .sortedWith(compareByDescending<TaskItem> { it.isPriority }.thenByDescending { it.createdAt })
            .take(3)
    }

    val favoriteApps: List<AppInfo> = remember(settings.favoritePackages, installedApps) {
        val byPkg = installedApps.associateBy { it.packageName }
        settings.favoritePackages.mapNotNull { byPkg[it] }.take(6)
    }

    val session = settings.focusSession
    val remainingFocusMillis = if (session.isRunning) {
        (session.phaseEndTimeMillis - nowMillis).coerceAtLeast(0L)
    } else {
        0L
    }
    val focusProgress = if (session.isRunning && session.totalPhaseDurationMillis > 0L) {
        1f - (remainingFocusMillis.toFloat() / session.totalPhaseDurationMillis.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 18.dp,
                bottom = 104.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Accessibility disabled warning (critical on MIUI/HyperOS)
            if (!permissionStatus.isAccessibilityEnabled) {
                item(key = "a11y_warning") {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Warning,
                                contentDescription = "Warning",
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "App Guard service is off",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Text(
                                    text = "MIUI/HyperOS may have stopped it. Re-enable for App Lock & Focus blocking.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                            TextButton(onClick = onFixAccessibility) {
                                Text("Fix", color = MaterialTheme.colorScheme.onErrorContainer)
                            }
                        }
                    }
                }
            }

            // Clock & Date header
            item(key = "clock_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp)
                ) {
                    Text(
                        text = timeString,
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = dateString,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Focus Mode hero card
            item(key = "focus_hero") {
                Card(
                    onClick = onOpenFocus,
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = if (session.isRunning) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = AppIcons.Timer,
                                    contentDescription = null,
                                    tint = if (session.isRunning) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = when {
                                            session.isRunning && session.isBreakPhase -> "Break time"
                                            session.isRunning -> "Focus Mode active"
                                            else -> "Focus Timer"
                                        },
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = if (session.isRunning) {
                                            "${formatCountdown(remainingFocusMillis)} remaining"
                                        } else {
                                            "${session.workMinutes}m focus • ${session.breakMinutes}m break"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            if (session.isRunning) {
                                FilledTonalButton(onClick = onQuickToggleFocus) {
                                    Icon(AppIcons.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Stop")
                                }
                            } else {
                                Button(onClick = onQuickToggleFocus) {
                                    Icon(AppIcons.Play, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Start")
                                }
                            }
                        }

                        if (session.isRunning) {
                            if (liteMode) {
                                LinearProgressIndicator(
                                    progress = { focusProgress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                LinearWavyProgressIndicator(
                                    progress = { focusProgress },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            // Today's Top 3 Tasks
            item(key = "top_tasks") {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Today's Top 3",
                                style = MaterialTheme.typography.titleMedium
                            )
                            TextButton(onClick = onOpenTasks) {
                                Text("All tasks")
                            }
                        }

                        if (top3Tasks.isEmpty()) {
                            Text(
                                text = "No pending tasks. Tap 'All tasks' to plan your day.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenTasks)
                                    .padding(vertical = 6.dp)
                            )
                        } else {
                            top3Tasks.forEach { task ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onToggleTaskDone(task.id) }
                                        .padding(vertical = 6.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (task.isDone) AppIcons.CheckCircle else AppIcons.RadioUnchecked,
                                        contentDescription = "Toggle task",
                                        tint = if (task.isPriority) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Favourite Apps (up to 6)
            item(key = "favorites_section") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Favourites",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${favoriteApps.size}/6",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (favoriteApps.isEmpty()) {
                        Surface(
                            onClick = onOpenDrawer,
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Long-press any app in the App Drawer to pin up to 6 favourites here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    } else {
                        val rows = favoriteApps.chunked(2)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { rowApps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowApps.forEach { app ->
                                        Surface(
                                            onClick = { onLaunchApp(app.packageName) },
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                AppIconView(
                                                    packageName = app.packageName,
                                                    label = app.label,
                                                    getCached = getCachedIcon,
                                                    loadIcon = loadIcon,
                                                    size = 34.dp
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = app.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (rowApps.size == 1) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Material 3 Expressive HorizontalFloatingToolbar at bottom (safe for both gesture & 3-button nav)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp)
        ) {
            HorizontalFloatingToolbar(
                expanded = true,
                colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
                content = {
                    IconButton(onClick = onOpenDrawer) {
                        Icon(AppIcons.Apps, contentDescription = "App Drawer")
                    }
                    IconButton(onClick = onOpenFocus) {
                        Icon(AppIcons.Timer, contentDescription = "Focus Mode")
                    }
                    IconButton(onClick = onOpenTasks) {
                        Icon(AppIcons.Tasks, contentDescription = "Tasks and Notes")
                    }
                    IconButton(onClick = onOpenScreenTime) {
                        Icon(AppIcons.Chart, contentDescription = "Screen Time")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(AppIcons.Settings, contentDescription = "Settings")
                    }
                }
            )
        }
    }
}
