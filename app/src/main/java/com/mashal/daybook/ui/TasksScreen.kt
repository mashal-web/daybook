package com.mashal.daybook.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import com.mashal.daybook.DaybookApplication
import com.mashal.daybook.data.tasks.RoomTaskRepository
import com.mashal.daybook.data.tasks.Task
import com.mashal.daybook.notifications.DaybookIntegration
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

private val taskPriorities = listOf("low", "normal", "high", "urgent")

@Composable
fun TasksScreen() {
    val context = LocalContext.current
    val application = context.applicationContext as DaybookApplication
    val repository = remember {
        RoomTaskRepository(application.container.database)
    }
    val tasks by repository.observeTasks().collectAsState(initial = emptyList())
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(tasks) { DaybookIntegration.requestReconciliation(context) }
    val scope = rememberCoroutineScope()
    var editingTask by remember { mutableStateOf<Task?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var showCompleted by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var selectedPriority by remember { mutableStateOf("all") }
    var storageError by remember { mutableStateOf<String?>(null) }

    val visibleTasks = remember(tasks, showCompleted, search, selectedPriority) {
        tasks.filter { task ->
            task.completed == showCompleted &&
                (search.isBlank() || task.title.contains(search, ignoreCase = true) ||
                    task.description.contains(search, ignoreCase = true)) &&
                (selectedPriority == "all" || task.priority == selectedPriority)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingTask = null; showEditor = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Outlined.Add, contentDescription = "Add task") }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Tasks", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "${tasks.count { !it.completed }} remaining · ${tasks.count { it.completed }} completed",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedTextField(
                value = search, onValueChange = { search = it },
                modifier = Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Search tasks") }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !showCompleted, onClick = { showCompleted = false }, label = { Text("To do") })
                FilterChip(selected = showCompleted, onClick = { showCompleted = true }, label = { Text("Completed") })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("all", "urgent", "high", "normal", "low").forEach { priority ->
                    FilterChip(
                        selected = selectedPriority == priority,
                        onClick = { selectedPriority = priority },
                        label = { Text(if (priority == "all") "All priorities" else priority.replaceFirstChar(Char::uppercase)) }
                    )
                }
            }
            if (storageError != null) {
                Text(storageError.orEmpty(), color = MaterialTheme.colorScheme.error)
            }
            if (visibleTasks.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(if (showCompleted) "No completed tasks yet" else "No matching tasks",
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text("Your tasks are stored locally on this device.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(visibleTasks, key = { it.id }) { task ->
                        Card(shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    scope.launch {
                                        runCatching { repository.save(task.copy(completed = !task.completed)) }
                                            .onFailure { storageError = it.message ?: "Task could not be updated." }
                                    }
                                }) {
                                    Icon(
                                        if (task.completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = if (task.completed) "Mark as not completed" else "Complete task",
                                        tint = if (task.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(task.title, fontWeight = FontWeight.SemiBold,
                                        textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                                        color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                                    Text(task.priority.replaceFirstChar(Char::uppercase),
                                        style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    task.dueAt?.let {
                                        Text("Due " + Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate(),
                                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (task.description.isNotBlank()) Text(task.description,
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { editingTask = task; showEditor = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit task")
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        runCatching { repository.delete(task.id) }
                                            .onFailure { storageError = it.message ?: "Task could not be deleted." }
                                    }
                                }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", tint = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        TaskEditorDialog(
            task = editingTask,
            onDismiss = { showEditor = false },
            onSave = { title, notes, dueDate, priority ->
                val dueAt = dueDate.takeIf { it.isNotBlank() }?.let {
                    LocalDate.parse(it).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
                val old = editingTask
                val value = Task(
                    id = old?.id ?: java.util.UUID.randomUUID().toString(),
                    title = title, description = notes, completed = old?.completed ?: false,
                    priority = priority, dueAt = dueAt
                )
                scope.launch {
                    runCatching { repository.save(value) }
                        .onSuccess { showEditor = false }
                        .onFailure { storageError = it.message ?: "Task could not be saved." }
                }
            }
        )
    }
}

@Composable
private fun TaskEditorDialog(
    task: Task?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var title by remember(task?.id) { mutableStateOf(task?.title.orEmpty()) }
    var notes by remember(task?.id) { mutableStateOf(task?.description.orEmpty()) }
    var dueDate by remember(task?.id) {
        mutableStateOf(task?.dueAt?.let { Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toString() }.orEmpty())
    }
    var priority by remember(task?.id) { mutableStateOf(task?.priority ?: "normal") }
    val validDueDate = DaybookValidation.isValidOptionalDate(dueDate)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (task == null) "New task" else "Edit task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Task title") },
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") },
                    modifier = Modifier.fillMaxWidth(), minLines = 2)
                OutlinedTextField(dueDate, { dueDate = it }, label = { Text("Due date (optional)") },
                    placeholder = { Text("YYYY-MM-DD") }, isError = !validDueDate,
                    singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Priority", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    taskPriorities.forEach { value ->
                        FilterChip(selected = priority == value, onClick = { priority = value },
                            label = { Text(value.replaceFirstChar(Char::uppercase)) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(title.trim(), notes.trim(), dueDate.trim(), priority) },
                enabled = title.isNotBlank() && validDueDate) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
