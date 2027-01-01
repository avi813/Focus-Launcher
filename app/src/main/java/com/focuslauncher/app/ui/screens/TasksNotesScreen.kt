package com.focuslauncher.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.focuslauncher.app.data.LauncherSettings
import com.focuslauncher.app.data.NoteItem
import com.focuslauncher.app.ui.components.AppIcons
import com.focuslauncher.app.ui.components.ExpressiveScreenHeader
import com.focuslauncher.app.ui.theme.ExpressiveShapes
import com.focuslauncher.app.ui.theme.LocalReducedMotion

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TasksNotesScreen(
    settings: LauncherSettings,
    onAddTask: (String, Boolean) -> Unit,
    onToggleTaskDone: (String) -> Unit,
    onToggleTaskPriority: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onSaveNote: (String?, String, String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onBack: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    var activeTab by remember { mutableIntStateOf(0) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var editingNote by remember { mutableStateOf<NoteItem?>(null) }
    var showNewNoteDialog by remember { mutableStateOf(false) }

    val sortedTasks = remember(settings.tasks) {
        settings.tasks.sortedWith(
            compareBy<com.focuslauncher.app.data.TaskItem> { it.isDone }
                .thenByDescending { it.isPriority }
                .thenByDescending { it.createdAt }
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (activeTab == 0) showAddTaskDialog = true else showNewNoteDialog = true
                },
                shape = RoundedCornerShape(22.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(AppIcons.Add, contentDescription = if (activeTab == 0) "Add task" else "Add note")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ExpressiveScreenHeader(
                title = if (activeTab == 0) "Tasks" else "Notes",
                onBack = onBack
            )

            // Connected ToggleButton group: Tasks / Notes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                ToggleButton(
                    checked = activeTab == 0,
                    onCheckedChange = { if (it) activeTab = 0 },
                    shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Tasks (${settings.tasks.count { !it.isDone }})")
                }
                ToggleButton(
                    checked = activeTab == 1,
                    onCheckedChange = { if (it) activeTab = 1 },
                    shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Notes (${settings.notes.size})")
                }
            }

            if (activeTab == 0) {
                if (sortedTasks.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("No tasks yet", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Tap + to add tasks. Starred priority tasks stay pinned in your Top 3 on the home screen.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        itemsIndexed(sortedTasks, key = { _, t -> t.id }) { index, task ->
                            val shape = ExpressiveShapes.segmentedItemShape(index, sortedTasks.size)
                            val checkBg by animateColorAsState(
                                targetValue = if (task.isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                                animationSpec = if (reducedMotion) tween(0) else tween(200),
                                label = "taskCheck"
                            )
                            val checkCorner by animateDpAsState(
                                targetValue = if (task.isDone) 8.dp else 13.dp,
                                animationSpec = if (reducedMotion) tween(0) else spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                ),
                                label = "taskCorner"
                            )

                            Surface(
                                shape = shape,
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleTaskDone(task.id)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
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
                                                AppIcons.Check,
                                                contentDescription = "Done",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = task.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (task.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                        textDecoration = if (task.isDone) TextDecoration.LineThrough else TextDecoration.None,
                                        modifier = Modifier.weight(1f)
                                    )

                                    IconButton(onClick = { onToggleTaskPriority(task.id) }) {
                                        Icon(
                                            imageVector = if (task.isPriority) AppIcons.Star else AppIcons.StarOutline,
                                            contentDescription = "Priority",
                                            tint = if (task.isPriority) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    IconButton(onClick = { onDeleteTask(task.id) }) {
                                        Icon(
                                            imageVector = AppIcons.Delete,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                if (settings.notes.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("No notes yet", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Capture quick ideas, study checklists, or reminders offline.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 88.dp)
                    ) {
                        itemsIndexed(settings.notes, key = { _, n -> n.id }) { _, note ->
                            Surface(
                                onClick = { editingNote = note },
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.surfaceContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = note.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { onDeleteNote(note.id) }) {
                                            Icon(
                                                AppIcons.Delete,
                                                contentDescription = "Delete note",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (note.body.isNotBlank()) {
                                        Text(
                                            text = note.body,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddTaskDialog) {
        var title by remember { mutableStateOf("") }
        var isPriority by remember { mutableStateOf(true) }
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text("New Task") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Task title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Pin to Today's Top 3", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isPriority, onCheckedChange = { isPriority = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            onAddTask(title.trim(), isPriority)
                            showAddTaskDialog = false
                        }
                    },
                    enabled = title.isNotBlank()
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddTaskDialog = false }) { Text("Cancel") }
            }
        )
    }

    val activeNoteForEditor = editingNote ?: if (showNewNoteDialog) NoteItem("", "", "") else null
    if (activeNoteForEditor != null) {
        var title by remember(activeNoteForEditor.id) { mutableStateOf(activeNoteForEditor.title) }
        var body by remember(activeNoteForEditor.id) { mutableStateOf(activeNoteForEditor.body) }
        AlertDialog(
            onDismissRequest = {
                editingNote = null
                showNewNoteDialog = false
            },
            title = { Text(if (activeNoteForEditor.id.isEmpty()) "New Note" else "Edit Note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Note") },
                        minLines = 4,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank() || body.isNotBlank()) {
                            onSaveNote(activeNoteForEditor.id.ifEmpty { null }, title, body)
                            editingNote = null
                            showNewNoteDialog = false
                        }
                    },
                    enabled = title.isNotBlank() || body.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editingNote = null
                        showNewNoteDialog = false
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
