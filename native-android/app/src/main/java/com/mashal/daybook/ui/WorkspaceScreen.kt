package com.mashal.daybook.ui

import android.content.Context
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

private data class AcademicCourse(
    val id: String,
    val name: String,
    val code: String,
    val instructor: String,
    val credits: String,
    val notes: String
)

private object WorkspaceStorage {
    private const val PREFS = "daybook_local_data"
    private const val PROJECTS = "projects_v1"
    private const val COURSES = "courses_v1"

    fun loadProjects(context: Context): List<DaybookProject> = runCatching {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(PROJECTS, "[]") ?: "[]"
        val array = JSONArray(raw)
        List(array.length()) { i ->
            val item = array.getJSONObject(i)
            DaybookProject(item.getString("id"), item.getString("name"),
                item.optString("description"), item.optString("status", "Not started"))
        }
    }.getOrDefault(emptyList())

    fun saveProjects(context: Context, values: List<DaybookProject>) {
        val array = JSONArray()
        values.forEach { value ->
            array.put(JSONObject().apply {
                put("id", value.id); put("name", value.name)
                put("description", value.description); put("status", value.status)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(PROJECTS, array.toString()).apply()
    }

    fun loadCourses(context: Context): List<AcademicCourse> = runCatching {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(COURSES, "[]") ?: "[]"
        val array = JSONArray(raw)
        List(array.length()) { i ->
            val item = array.getJSONObject(i)
            AcademicCourse(item.getString("id"), item.getString("name"),
                item.optString("code"), item.optString("instructor"),
                item.optString("credits"), item.optString("notes"))
        }
    }.getOrDefault(emptyList())

    fun saveCourses(context: Context, values: List<AcademicCourse>) {
        val array = JSONArray()
        values.forEach { value ->
            array.put(JSONObject().apply {
                put("id", value.id); put("name", value.name); put("code", value.code)
                put("instructor", value.instructor); put("credits", value.credits)
                put("notes", value.notes)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(COURSES, array.toString()).apply()
    }
}

@Composable
fun WorkspaceScreen() {
    val context = LocalContext.current
    val projects = remember {
        mutableStateListOf<DaybookProject>().apply { addAll(WorkspaceStorage.loadProjects(context)) }
    }
    val courses = remember {
        mutableStateListOf<AcademicCourse>().apply { addAll(WorkspaceStorage.loadCourses(context)) }
    }
    var showingCourses by remember { mutableStateOf(false) }
    var showingPersonal by remember { mutableStateOf(false) }
    var showingBackup by remember { mutableStateOf(false) }
    var showingBudget by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<DaybookProject?>(null) }
    var editingCourse by remember { mutableStateOf<AcademicCourse?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (!showingPersonal && !showingBackup && !showingBudget) FloatingActionButton(
                onClick = {
                    editingProject = null
                    editingCourse = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) { Icon(Icons.Outlined.Add, contentDescription = if (showingCourses) "Add course" else "Add project") }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Your workspace", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Keep projects and university courses organized in one place.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = !showingCourses && !showingPersonal && !showingBackup && !showingBudget, onClick = { showingCourses = false; showingPersonal = false; showingBackup = false; showingBudget = false },
                    label = { Text("Projects") }, leadingIcon = { Icon(Icons.Outlined.FolderOpen, null) })
                FilterChip(selected = showingCourses, onClick = { showingCourses = true; showingPersonal = false; showingBackup = false; showingBudget = false },
                    label = { Text("Academics") }, leadingIcon = { Icon(Icons.Outlined.School, null) })
                FilterChip(selected = showingPersonal, onClick = { showingPersonal = true; showingCourses = false; showingBackup = false; showingBudget = false },
                    label = { Text("Personal") })
                FilterChip(selected = showingBackup, onClick = { showingBackup = true; showingCourses = false; showingPersonal = false; showingBudget = false },
                    label = { Text("Backup & AI") })
                FilterChip(selected = showingBudget, onClick = { showingBudget = true; showingPersonal = false; showingBackup = false; showingCourses = false },
                    label = { Text("Budget") })
            }
            if (showingBudget) {
                BudgetScreen(Modifier.weight(1f))
            } else if (showingBackup) {
                BackupAssistantScreen()
            } else if (showingPersonal) {
                PersonalSystemsScreen()
            } else if (showingCourses) {
                if (courses.isEmpty()) EmptyWorkspaceState("No courses added", "Add your subjects, course codes and credit hours.")
                else LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(courses, key = { it.id }) { course ->
                        Card(shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(course.name, fontWeight = FontWeight.SemiBold)
                                    val meta = listOf(course.code, course.credits.takeIf { it.isNotBlank() }?.let { "$it credits" })
                                        .filterNotNull().filter { it.isNotBlank() }.joinToString(" · ")
                                    if (meta.isNotBlank()) Text(meta, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                    if (course.instructor.isNotBlank()) Text(course.instructor, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (course.notes.isNotBlank()) Text(course.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { editingCourse = course; showEditor = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit course")
                                }
                                IconButton(onClick = { courses.removeAll { it.id == course.id }; WorkspaceStorage.saveCourses(context, courses.toList()) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete course", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            } else {
                if (projects.isEmpty()) EmptyWorkspaceState("Your project space is clear", "Add a personal, university or engineering project to track its progress.")
                else LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(projects, key = { it.id }) { project ->
                        Card(shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(project.name, fontWeight = FontWeight.SemiBold)
                                    Text(project.status, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                    if (project.description.isNotBlank()) Text(project.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { editingProject = project; showEditor = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit project")
                                }
                                IconButton(onClick = { projects.removeAll { it.id == project.id }; WorkspaceStorage.saveProjects(context, projects.toList()) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete project", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor && showingCourses) {
        CourseEditorDialog(editingCourse, onDismiss = { showEditor = false }) { name, code, instructor, credits, notes ->
            val current = editingCourse
            if (current == null) courses.add(0, AcademicCourse(UUID.randomUUID().toString(), name, code, instructor, credits, notes))
            else {
                val index = courses.indexOfFirst { it.id == current.id }
                if (index >= 0) courses[index] = current.copy(name = name, code = code, instructor = instructor, credits = credits, notes = notes)
            }
            WorkspaceStorage.saveCourses(context, courses.toList())
            showEditor = false
        }
    } else if (showEditor) {
        ProjectEditorDialog(editingProject, onDismiss = { showEditor = false }) { name, description, status ->
            val current = editingProject
            if (current == null) projects.add(0, DaybookProject(UUID.randomUUID().toString(), name, description, status))
            else {
                val index = projects.indexOfFirst { it.id == current.id }
                if (index >= 0) projects[index] = current.copy(name = name, description = description, status = status)
            }
            WorkspaceStorage.saveProjects(context, projects.toList())
            showEditor = false
        }
    }
}

@Composable
private fun EmptyWorkspaceState(title: String, detail: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ProjectEditorDialog(
    project: DaybookProject?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit
) {
    var name by remember(project?.id) { mutableStateOf(project?.name.orEmpty()) }
    var description by remember(project?.id) { mutableStateOf(project?.description.orEmpty()) }
    var status by remember(project?.id) { mutableStateOf(project?.status ?: "Not started") }
    val statuses = listOf("Not started", "In progress", "On hold", "Completed")
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (project == null) "New project" else "Edit project") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Project name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(description, { description = it }, label = { Text("Description (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Text("Status", style = MaterialTheme.typography.labelLarge)
                statuses.forEach { option ->
                    FilterChip(selected = status == option, onClick = { status = option }, label = { Text(option) })
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(name.trim(), description.trim(), status) }, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun CourseEditorDialog(
    course: AcademicCourse?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var name by remember(course?.id) { mutableStateOf(course?.name.orEmpty()) }
    var code by remember(course?.id) { mutableStateOf(course?.code.orEmpty()) }
    var instructor by remember(course?.id) { mutableStateOf(course?.instructor.orEmpty()) }
    var credits by remember(course?.id) { mutableStateOf(course?.credits.orEmpty()) }
    var notes by remember(course?.id) { mutableStateOf(course?.notes.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (course == null) "Add course" else "Edit course") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Course name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(code, { code = it }, label = { Text("Course code (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(instructor, { instructor = it }, label = { Text("Instructor (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(credits, { credits = it.filter(Char::isDigit) }, label = { Text("Credit hours (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onSave(name.trim(), code.trim(), instructor.trim(), credits.trim(), notes.trim()) }, enabled = name.isNotBlank()) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
