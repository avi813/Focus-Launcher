package com.focuslauncher.app.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.focuslauncher.app.data.BlockSchedule
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.ui.PermissionStatus
import com.focuslauncher.app.ui.components.AppIcons
import com.focuslauncher.app.ui.components.ExpressiveScreenHeader
import com.focuslauncher.app.ui.components.formatCountdown
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.ui.theme.LocalReducedMotion
import java.util.Calendar

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FocusScreen(
    settings: LauncherSettings,
    permissionStatus: PermissionStatus,
    focusRemainingMillis: Long,
    onStartFocus: (Int, Int) -> Unit,
    onStopFocus: () -> Unit,
    onAddSchedule: (String, Int, Int, Set<Int>) -> Unit,
    onToggleSchedule: (String) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onOpenPermissions: () -> Unit,
    onBack: () -> Unit
) {
    val session = settings.focusSession
    val reducedMotion = LocalReducedMotion.current
    var selectedPresetIndex by remember { mutableIntStateOf(0) }
    var customWork by remember { mutableStateOf("45") }
    var customBreak by remember { mutableStateOf("10") }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var pendingPermissionPrompt by remember { mutableStateOf<String?>(null) }

    val progress = if (session.isRunning && session.totalPhaseDurationMillis > 0L) {
        (1f - focusRemainingMillis.toFloat() / session.totalPhaseDurationMillis.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        ExpressiveScreenHeader(
            title = "Focus",
            onBack = onBack
        )

        if (!permissionStatus.isAccessibilityReady) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Accessibility permission missing",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "The timer will run, but distracting apps won't be blocked until Focus Guard Accessibility is enabled.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Button(
                        onClick = onOpenPermissions,
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text("Fix")
                    }
                }
            }
        }

        // Hero Timer Card
        Surface(
            shape = ExpressiveShapes.FocusHeroCardShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (session.isRunning && !reducedMotion) {
                        CircularWavyProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.size(188.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = when {
                                session.isRunning && session.isBreakPhase -> "Break phase"
                                session.isRunning -> "Deep focus"
                                else -> "Ready to focus"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                        Text(
                            text = if (session.isRunning) {
                                formatCountdown(focusRemainingMillis)
                            } else {
                                when (selectedPresetIndex) {
                                    0 -> "25:00"
                                    1 -> "50:00"
                                    else -> "${customWork.toIntOrNull()?.coerceIn(1, 180) ?: 25}:00"
                                }
                            },
                            style = MaterialTheme.typography.displayMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Text(
                    text = "${settings.distractingPackages.size} distracting app(s) blocked during focus",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                )

                if (session.isRunning) {
                    Button(
                        onClick = onStopFocus,
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(AppIcons.Stop, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("End Focus Session")
                    }
                } else {
                    val presets = listOf("25 / 5", "50 / 10", "Custom")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                    ) {
                        presets.forEachIndexed { index, label ->
                            val shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                presets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            }
                            ToggleButton(
                                checked = selectedPresetIndex == index,
                                onCheckedChange = { if (it) selectedPresetIndex = index },
                                shapes = shapes,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(label, maxLines = 1)
                            }
                        }
                    }

                    if (selectedPresetIndex == 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = customWork,
                                onValueChange = { customWork = it.filter(Char::isDigit).take(3) },
                                label = { Text("Focus (min)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = customBreak,
                                onValueChange = { customBreak = it.filter(Char::isDigit).take(2) },
                                label = { Text("Break (min)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val (w, b) = when (selectedPresetIndex) {
                                0 -> 25 to 5
                                1 -> 50 to 10
                                else -> (customWork.toIntOrNull()?.coerceIn(1, 180) ?: 25) to
                                    (customBreak.toIntOrNull()?.coerceIn(0, 60) ?: 5)
                            }
                            onStartFocus(w, b)
                            if (!permissionStatus.isAccessibilityReady && settings.distractingPackages.isNotEmpty()) {
                                pendingPermissionPrompt =
                                    "Your focus timer has started, but Focus Guard Accessibility is missing. Enable it so distracting apps are blocked."
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    ) {
                        Icon(AppIcons.Play, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text("Start Focus Session")
                    }
                }
            }
        }

        // Scheduled Blocking Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Scheduled blocking", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = { showScheduleDialog = true }) {
                Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(4.dp))
                Text("Add")
            }
        }

        if (settings.schedules.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Add study or sleep hours to block distracting apps automatically.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(18.dp)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                settings.schedules.forEachIndexed { idx, schedule ->
                    ScheduleRowCard(
                        schedule = schedule,
                        shape = ExpressiveShapes.segmentedItemShape(idx, settings.schedules.size),
                        onToggle = {
                            onToggleSchedule(schedule.id)
                            if (!schedule.enabled && !permissionStatus.isAccessibilityReady) {
                                pendingPermissionPrompt =
                                    "Schedule enabled, but Focus Guard Accessibility is missing. Enable it so scheduled blocking works."
                            }
                        },
                        onDelete = { onDeleteSchedule(schedule.id) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }

    if (showScheduleDialog) {
        AddScheduleDialog(
            onSave = { name, start, end, days ->
                onAddSchedule(name, start, end, days)
                showScheduleDialog = false
                if (!permissionStatus.isAccessibilityReady) {
                    pendingPermissionPrompt =
                        "Schedule saved. Enable Focus Guard Accessibility in Permissions so it can block distracting apps."
                }
            },
            onDismiss = { showScheduleDialog = false }
        )
    }

    pendingPermissionPrompt?.let { message ->
        AlertDialog(
            onDismissRequest = { pendingPermissionPrompt = null },
            title = { Text("Permission needed") },
            text = { Text(message) },
            confirmButton = {
                Button(
                    onClick = {
                        pendingPermissionPrompt = null
                        onOpenPermissions()
                    }
                ) {
                    Text("Open Permissions")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPermissionPrompt = null }) {
                    Text("Later")
                }
            }
        )
    }
}

@Composable
private fun ScheduleRowCard(
    schedule: BlockSchedule,
    shape: androidx.compose.ui.graphics.Shape,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val startStr = String.format("%02d:%02d", schedule.startMinuteOfDay / 60, schedule.startMinuteOfDay % 60)
    val endStr = String.format("%02d:%02d", schedule.endMinuteOfDay / 60, schedule.endMinuteOfDay % 60)
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(schedule.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    "$startStr – $endStr",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = schedule.enabled, onCheckedChange = { onToggle() })
                IconButton(onClick = onDelete) {
                    Icon(
                        AppIcons.Delete,
                        contentDescription = "Delete schedule",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun AddScheduleDialog(
    onSave: (String, Int, Int, Set<Int>) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("Study Hours") }
    var startHour by remember { mutableStateOf("9") }
    var endHour by remember { mutableStateOf("17") }
    var selectedDays by remember {
        mutableStateOf(
            setOf(
                Calendar.MONDAY,
                Calendar.TUESDAY,
                Calendar.WEDNESDAY,
                Calendar.THURSDAY,
                Calendar.FRIDAY
            )
        )
    }

    val days = listOf(
        Calendar.MONDAY to "M",
        Calendar.TUESDAY to "T",
        Calendar.WEDNESDAY to "W",
        Calendar.THURSDAY to "T",
        Calendar.FRIDAY to "F",
        Calendar.SATURDAY to "S",
        Calendar.SUNDAY to "S"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Block Schedule") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Label") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = startHour,
                        onValueChange = { startHour = it.filter(Char::isDigit).take(2) },
                        label = { Text("Start hr (0-23)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endHour,
                        onValueChange = { endHour = it.filter(Char::isDigit).take(2) },
                        label = { Text("End hr (0-23)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    days.forEach { (dayConst, label) ->
                        val active = dayConst in selectedDays
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedDays = if (active) selectedDays - dayConst else selectedDays + dayConst
                            },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sH = (startHour.toIntOrNull() ?: 9).coerceIn(0, 23)
                    val eH = (endHour.toIntOrNull() ?: 17).coerceIn(0, 23)
                    if (name.isNotBlank() && selectedDays.isNotEmpty()) {
                        onSave(name.trim(), sH * 60, eH * 60, selectedDays)
                    }
                },
                enabled = name.isNotBlank() && selectedDays.isNotEmpty()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
