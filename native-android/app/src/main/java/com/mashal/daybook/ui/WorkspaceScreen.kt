package com.mashal.daybook.ui

import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.School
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private data class DaybookProject(
    val id: String,
    val name: String,
    val description: String,
    val status: String
)

private object ProjectStorage {
    private const val PREFS = "daybook_local_data"
    private const val KEY = "projects_v1"

    fun load(context: Context): List<DaybookProject> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val array = JSONArray(raw)
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            DaybookProject(item.getString("id"), item.getString("name"),
                item.optString("description"), item.optString("status", "Not started"))
        }
    }

    fun save(context: Context, values: List<DaybookProject>) {
        val array = JSONArray()
        values.forEach { value -> array.put(JSONObject().apply {
            put("id", value.id); put("name", value.name)
            put("description", value.description); put("status", value.status)
        }) }
        check(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, array.toString()).commit()) { "Could not save projects." }
    }
}

@Composable
fun WorkspaceScreen() {
    val context = LocalContext.current
    val loaded = remember { runCatching { ProjectStorage.load(context) } }
    val projects = remember { mutableStateListOf<DaybookProject>().apply { loaded.getOrNull()?.let(::addAll) } }
    var storageError by remember { mutableStateOf(loaded.exceptionOrNull()?.message) }
    var showingAcademics by remember { mutableStateOf(false) }
    var showingPersonal by remember { mutableStateOf(false) }
    var showingBackup by remember { mutableStateOf(false) }
    var showingBudget by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<DaybookProject?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    fun persist(previous: List<DaybookProject>) {
        runCatching { ProjectStorage.save(context, projects.toList()) }.onFailure { error ->
            storageError = error.message ?: "Project data could not be saved."
            projects.clear()
            projects.addAll(previous)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (!showingAcademics && !showingPersonal && !showingBackup && !showingBudget && storageError == null) {
                FloatingActionButton(onClick = { editingProject = null; showEditor = true }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add project")
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Your workspace", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Keep projects, courses and personal systems organized in one place.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (storageError != null && !showingAcademics && !showingPersonal && !showingBackup && !showingBudget) {
                Text("Project records could not be loaded or saved: $storageError. Changes are disabled to protect existing data.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("workspace-tabs"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !showingAcademics && !showingPersonal && !showingBackup && !showingBudget,
                    onClick = { showingAcademics = false; showingPersonal = false; showingBackup = false; showingBudget = false },
                    label = { Text("Projects") }, leadingIcon = { Icon(Icons.Outlined.FolderOpen, null) })
                FilterChip(selected = showingAcademics,
                    onClick = { showingAcademics = true; showingPersonal = false; showingBackup = false; showingBudget = false },
                    label = { Text("Academics") }, leadingIcon = { Icon(Icons.Outlined.School, null) })
                FilterChip(selected = showingPersonal,
                    onClick = { showingPersonal = true; showingAcademics = false; showingBackup = false; showingBudget = false },
                    label = { Text("Personal") })
                FilterChip(selected = showingBackup,
                    onClick = { showingBackup = true; showingAcademics = false; showingPersonal = false; showingBudget = false },
                    label = { Text("Backup & AI") })
                FilterChip(selected = showingBudget,
                    onClick = { showingBudget = true; showingAcademics = false; showingPersonal = false; showingBackup = false },
                    label = { Text("Budget") })
            }
            when {
                showingBudget -> BudgetScreen(Modifier.weight(1f))
                showingBackup -> BackupAssistantScreen()
                showingPersonal -> PersonalSystemsScreen()
                showingAcademics -> AcademicsScreen()
                else -> {
                    if (projects.isEmpty()) {
                        Column(Modifier.fillMaxWidth().padding(vertical = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Your project space is clear", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text("Add a personal, university or engineering project to track its progress.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(projects, key = { it.id }) { project ->
                            Card(shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(project.name, fontWeight = FontWeight.SemiBold)
                                        Text(project.status, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                        if (project.description.isNotBlank()) Text(project.description,
                                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(enabled = storageError == null, onClick = { editingProject = project; showEditor = true }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit project")
                                    }
                                    IconButton(enabled = storageError == null, onClick = {
                                        val before = projects.toList()
                                        projects.removeAll { it.id == project.id }
                                        persist(before)
                                    }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete project", tint = MaterialTheme.colorScheme.error) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) ProjectEditorDialog(editingProject, onDismiss = { showEditor = false }) { name, description, status ->
        val current = editingProject
        val before = projects.toList()
        if (current == null) projects.add(0, DaybookProject(UUID.randomUUID().toString(), name, description, status))
        else {
            val index = projects.indexOfFirst { it.id == current.id }
            if (index >= 0) projects[index] = current.copy(name = name, description = description, status = status)
        }
        val previousError = storageError
        persist(before)
        if (storageError == previousError) showEditor = false
    }
}

@Composable
private fun ProjectEditorDialog(project: DaybookProject?, onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit) {
    var name by remember(project?.id) { mutableStateOf(project?.name.orEmpty()) }
    var description by remember(project?.id) { mutableStateOf(project?.description.orEmpty()) }
    var status by remember(project?.id) { mutableStateOf(project?.status ?: "Not started") }
    val statuses = listOf("Not started", "In progress", "On hold", "Completed")
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (project == null) "New project" else "Edit project") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Project name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(description, { description = it }, label = { Text("Description (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            Text("Status", style = MaterialTheme.typography.labelLarge)
            statuses.forEach { option -> FilterChip(selected = status == option, onClick = { status = option }, label = { Text(option) }) }
        } },
        confirmButton = { Button(onClick = { onSave(name.trim(), description.trim(), status) }, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}
