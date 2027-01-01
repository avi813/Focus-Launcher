package com.focuslauncher.app.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.focuslauncher.app.data.BlockSchedule
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.service.GuardEngine
import com.focuslauncher.app.ui.components.AppIcons
import com.focuslauncher.app.ui.components.formatCountdown
import com.focuslauncher.app.ui.theme.LocalLiteMode
import java.util.Calendar

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FocusScreen(
    settings: LauncherSettings,
    nowMillis: Long,
    onStartFocus: (Int, Int) -> Unit,
    onStopFocus: () -> Unit,
    onAddSchedule: (String, Int, Int, Set<Int>) -> Unit,
    onToggleSchedule: (String) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onBack: () -> Unit
) {
    val liteMode = LocalLiteMode.current
    val session = settings.focusSession

    var selectedPreset by remember { mutableIntStateOf(0) } // 0=25/5, 1=50/10, 2=Custom
    var customWorkText by remember { mutableStateOf(session.workMinutes.toString()) }
    var customBreakText by remember { mutableStateOf(session.breakMinutes.toString()) }
    var showAddScheduleDialog by remember { mutableStateOf(false) }

    val remainingMillis = if (session.isRunning) {
        (session.phaseEndTimeMillis - nowMillis).coerceAtLeast(0L)
    } else {
        val workMin = when (selectedPreset) {
            0 -> 25
            1 -> 50
            else -> customWorkText.toIntOrNull()?.coerceIn(1, 180) ?: 25
        }
        workMin * 60_000L
    }

    val progress = if (session.isRunning && session.totalPhaseDurationMillis > 0L) {
        1f - (remainingMillis.toFloat() / session.totalPhaseDurationMillis.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(AppIcons.Back, contentDescription = "Back")
            }
            Text("Focus & Schedules", style = MaterialTheme.typography.headlineSmall)
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Focus Timer Card
            item(key = "timer_card") {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (liteMode) {
                                CircularProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.size(196.dp),
                                    strokeWidth = 10.dp
                                )
                            } else {
                                CircularWavyProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.size(196.dp)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formatCountdown(remainingMillis),
                                    style = MaterialTheme.typography.displayMedium
                                )
                                Text(
                                    text = when {
                                        session.isRunning && session.isBreakPhase -> "Break"
                                        session.isRunning -> "Focusing"
                                        else -> "Ready"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // Preset Connected ToggleButtons
                        if (!session.isRunning) {
                            val presets = listOf("25 / 5", "50 / 10", "Custom")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                            ) {
                                presets.forEachIndexed { idx, label ->
                                    val shapes = when (idx) {
                                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                        presets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                    }
                                    ToggleButton(
                                        checked = selectedPreset == idx,
                                        onCheckedChange = { selectedPreset = idx },
                                        shapes = shapes,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(label)
                                    }
                                }
                            }

                            if (selectedPreset == 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    OutlinedTextField(
                                        value = customWorkText,
                                        onValueChange = { customWorkText = it.filter(Char::isDigit).take(3) },
                                        label = { Text("Focus (min)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = customBreakText,
                                        onValueChange = { customBreakText = it.filter(Char::isDigit).take(2) },
                                        label = { Text("Break (min)") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "${settings.distractingPackages.size} distracting app(s) will be blocked during focus.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (session.isRunning) {
                            FilledTonalButton(
                                onClick = onStopFocus,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(AppIcons.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("End Focus Session")
                            }
                        } else {
                            Button(
                                onClick = {
                                    val (w, b) = when (selectedPreset) {
                                        0 -> 25 to 5
                                        1 -> 50 to 10
                                        else -> (customWorkText.toIntOrNull()?.coerceIn(1, 180) ?: 25) to
                                            (customBreakText.toIntOrNull()?.coerceIn(0, 60) ?: 5)
                                    }
                                    onStartFocus(w, b)
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(AppIcons.Play, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Start Focus Session")
                            }
                        }
                    }
                }
            }

            // Scheduled Blocking Header
            item(key = "schedules_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Scheduled Blocking", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Automatically block distracting apps during set hours",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(onClick = { showAddScheduleDialog = true }) {
                        Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add")
                    }
                }
            }

            if (settings.schedules.isEmpty()) {
                item(key = "empty_schedules") {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No schedules yet. Tap Add to create Study Hours, Sleep Block, or Work Hours.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(
                    items = settings.schedules,
                    key = { it.id }
                ) { schedule ->
                    ScheduleRow(
                        schedule = schedule,
                        onToggle = { onToggleSchedule(schedule.id) },
                        onDelete = { onDeleteSchedule(schedule.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showAddScheduleDialog) {
        AddScheduleDialog(
            onSave = { name, startMin, endMin, days ->
                onAddSchedule(name, startMin, endMin, days)
                showAddScheduleDialog = false
            },
            onDismiss = { showAddScheduleDialog = false }
        )
    }
}

@Composable
private fun ScheduleRow(
    schedule: BlockSchedule,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    val dayNames = mapOf(
        Calendar.MONDAY to "Mon",
        Calendar.TUESDAY to "Tue",
        Calendar.WEDNESDAY to "Wed",
        Calendar.THURSDAY to "Thu",
        Calendar.FRIDAY to "Fri",
        Calendar.SATURDAY to "Sat",
        Calendar.SUNDAY to "Sun"
    )
    val daysSummary = listOf(
        Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
        Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
    ).filter { schedule.daysOfWeek.contains(it) }.joinToString(", ") { dayNames[it].orEmpty() }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(schedule.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${GuardEngine.formatMinute(schedule.startMinuteOfDay)} – ${GuardEngine.formatMinute(schedule.endMinuteOfDay)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = daysSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = schedule.enabled, onCheckedChange = { onToggle() })
            IconButton(onClick = onDelete) {
                Icon(AppIcons.Delete, contentDescription = "Delete schedule")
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
    var startHour by remember { mutableStateOf("18") }
    var startMin by remember { mutableStateOf("00") }
    var endHour by remember { mutableStateOf("21") }
    var endMin by remember { mutableStateOf("00") }
    var selectedDays by remember {
        mutableStateOf(
            setOf(
                Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                Calendar.THURSDAY, Calendar.FRIDAY
            )
        )
    }

    val dayItems = listOf(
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
                    label = { Text("Schedule name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Start time (24h)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startHour,
                        onValueChange = { startHour = it.filter(Char::isDigit).take(2) },
                        label = { Text("HH") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = startMin,
                        onValueChange = { startMin = it.filter(Char::isDigit).take(2) },
                        label = { Text("MM") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("End time (24h)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = endHour,
                        onValueChange = { endHour = it.filter(Char::isDigit).take(2) },
                        label = { Text("HH") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endMin,
                        onValueChange = { endMin = it.filter(Char::isDigit).take(2) },
                        label = { Text("MM") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Days", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    dayItems.forEach { (dayConst, shortLabel) ->
                        val active = selectedDays.contains(dayConst)
                        FilterChip(
                            selected = active,
                            onClick = {
                                selectedDays = if (active) selectedDays - dayConst else selectedDays + dayConst
                            },
                            label = { Text(shortLabel) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val sH = (startHour.toIntOrNull() ?: 18).coerceIn(0, 23)
                    val sM = (startMin.toIntOrNull() ?: 0).coerceIn(0, 59)
                    val eH = (endHour.toIntOrNull() ?: 21).coerceIn(0, 23)
                    val eM = (endMin.toIntOrNull() ?: 0).coerceIn(0, 59)
                    onSave(name.ifBlank { "Focus Block" }, sH * 60 + sM, eH * 60 + eM, selectedDays)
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
