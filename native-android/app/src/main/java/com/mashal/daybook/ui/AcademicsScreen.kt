package com.mashal.daybook.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate

private enum class AcademicTab(val label: String) {
    Semesters("Semesters"), Courses("Courses"), Timetable("Timetable"),
    Attendance("Attendance"), Assessments("Assessments"), Gpa("GPA")
}

@Composable
fun AcademicsScreen() {
    val context = LocalContext.current
    val loaded = remember { runCatching { AcademicStorage.load(context) } }
    var data by remember { mutableStateOf(loaded.getOrElse { AcademicSnapshot() }) }
    var storageError by remember { mutableStateOf(loaded.exceptionOrNull()?.message) }
    var validationMessage by remember { mutableStateOf<String?>(null) }
    var tab by remember { mutableStateOf(AcademicTab.Semesters) }
    var semesterId by remember { mutableStateOf(data.semesters.firstOrNull()?.id.orEmpty()) }
    var showSemesterEditor by remember { mutableStateOf(false) }
    var editingSemester by remember { mutableStateOf<AcademicSemester?>(null) }
    var showCourseEditor by remember { mutableStateOf(false) }
    var editingCourse by remember { mutableStateOf<AcademicCourse?>(null) }
    var showClassEditor by remember { mutableStateOf(false) }
    var showAttendanceEditor by remember { mutableStateOf(false) }
    var showAssessmentEditor by remember { mutableStateOf(false) }
    var selectedCourseId by remember { mutableStateOf("") }

    fun persist(next: AcademicSnapshot): Boolean = runCatching {
        AcademicStorage.save(context, next)
    }.fold(
        { data = next; storageError = null; validationMessage = null; true },
        { storageError = it.message ?: "Academic data could not be saved."; false }
    )

    val activeSemester = data.semesters.firstOrNull { it.id == semesterId }
    val courses = data.courses.filter { it.semesterId == semesterId }
    val selectedCourse = courses.firstOrNull { it.id == selectedCourseId } ?: courses.firstOrNull()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (storageError == null && tab != AcademicTab.Gpa &&
                (tab == AcademicTab.Semesters || (activeSemester != null && courses.isNotEmpty()) || tab == AcademicTab.Courses && activeSemester != null)
            ) FloatingActionButton(onClick = {
                when (tab) {
                    AcademicTab.Semesters -> { editingSemester = null; showSemesterEditor = true }
                    AcademicTab.Courses -> { editingCourse = null; showCourseEditor = true }
                    AcademicTab.Timetable -> showClassEditor = true
                    AcademicTab.Attendance -> showAttendanceEditor = true
                    AcademicTab.Assessments -> showAssessmentEditor = true
                    AcademicTab.Gpa -> Unit
                }
            }) { Icon(Icons.Outlined.Add, contentDescription = "Add academic record") }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Academics", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Semesters, courses, class schedule and academic progress.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (storageError != null) {
                Text("Academic records could not be loaded or saved: $storageError. Editing is disabled to protect existing data.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            if (validationMessage != null) {
                Text(validationMessage!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("academic-tabs"),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AcademicTab.entries.forEach { item ->
                    FilterChip(selected = tab == item, onClick = { tab = item },
                        label = { Text(item.label) })
                }
            }

            if (tab != AcademicTab.Semesters && data.semesters.isNotEmpty()) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    data.semesters.forEach { item ->
                        FilterChip(selected = semesterId == item.id,
                            onClick = { semesterId = item.id; selectedCourseId = "" },
                            label = { Text(item.name) })
                    }
                }
            }

            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (tab) {
                    AcademicTab.Semesters -> {
                        Text("Your semesters", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        if (data.semesters.isEmpty()) EmptyAcademicState("No semesters yet", "Create a semester first, then add its courses.")
                        data.semesters.forEach { item ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(item.name, fontWeight = FontWeight.SemiBold)
                                        val dates = listOf(item.startDate, item.endDate).filter { it.isNotBlank() }.joinToString(" — ")
                                        if (dates.isNotBlank()) Text(dates, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("${data.courses.count { it.semesterId == item.id }} courses",
                                            style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    }
                                    IconButton(enabled = storageError == null, onClick = { editingSemester = item; showSemesterEditor = true }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit semester")
                                    }
                                    IconButton(
                                        enabled = storageError == null && data.courses.none { it.semesterId == item.id },
                                        onClick = {
                                            val remaining = data.semesters.filterNot { it.id == item.id }
                                            if (persist(data.copy(semesters = remaining)) && semesterId == item.id) {
                                                semesterId = remaining.firstOrNull()?.id.orEmpty()
                                            }
                                        }
                                    ) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete empty semester") }
                                }
                            }
                        }
                    }
                    AcademicTab.Courses -> {
                        Text(activeSemester?.name ?: "Select a semester", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        if (activeSemester == null) EmptyAcademicState("Create a semester", "Courses are always linked to a semester.")
                        else if (courses.isEmpty()) EmptyAcademicState("No courses in this semester", "Add a course and enter its credit hours and grade point when available.")
                        courses.forEach { course ->
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(course.name, fontWeight = FontWeight.SemiBold)
                                        Text(listOf(course.code, "${course.credits} credit hours").filter { it.isNotBlank() }.joinToString(" · "),
                                            color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                        if (course.instructor.isNotBlank()) Text(course.instructor, style = MaterialTheme.typography.bodySmall)
                                        Text(course.gradePoint?.let { "Grade point: %.2f / 4.00".format(it) } ?: "Grade point not entered",
                                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (course.notes.isNotBlank()) Text(course.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(enabled = storageError == null, onClick = { editingCourse = course; showCourseEditor = true }) {
                                        Icon(Icons.Outlined.Edit, contentDescription = "Edit course")
                                    }
                                    IconButton(enabled = storageError == null &&
                                        data.timetable.none { it.courseId == course.id } &&
                                        data.attendance.none { it.courseId == course.id } &&
                                        data.assessments.none { it.courseId == course.id },
                                        onClick = { persist(data.copy(courses = data.courses.filterNot { it.id == course.id })) }
                                    ) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete unused course") }
                                }
                            }
                        }
                    }
                    AcademicTab.Timetable -> {
                        Text("Weekly class timetable", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        if (courses.isEmpty()) EmptyAcademicState("Add courses first", "Class slots are connected to a course in the selected semester.")
                        val dayOrder = (1..7).toList()
                        dayOrder.forEach { day ->
                            val slots = data.timetable.filter { slot ->
                                slot.dayOfWeek == day && courses.any { it.id == slot.courseId }
                            }.sortedBy { it.startTime }
                            if (slots.isNotEmpty()) {
                                Text(DayOfWeek.of(day).name.lowercase().replaceFirstChar { it.uppercase() },
                                    color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                slots.forEach { slot ->
                                    val course = data.courses.firstOrNull { it.id == slot.courseId }
                                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(course?.name ?: "Unknown course", fontWeight = FontWeight.SemiBold)
                                                Text("${slot.startTime}–${slot.endTime}" + slot.room.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
                                                    style = MaterialTheme.typography.bodySmall)
                                            }
                                            IconButton(enabled = storageError == null, onClick = { persist(data.copy(timetable = data.timetable.filterNot { it.id == slot.id })) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete class slot")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (data.timetable.none { slot -> courses.any { it.id == slot.courseId } }) EmptyAcademicState("No class times saved", "Add the days, start/end times and room for each course.")
                    }
                    AcademicTab.Attendance -> {
                        Text("Attendance register", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        if (courses.isEmpty()) EmptyAcademicState("Add courses first", "Attendance is recorded per course and date.")
                        courses.forEach { course ->
                            val records = data.attendance.filter { it.courseId == course.id }
                            val percent = AcademicCalculator.attendancePercent(records)
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(course.name, fontWeight = FontWeight.SemiBold)
                                    Text(percent?.let { "Attendance: %.1f%%".format(it) } ?: "No attendance recorded",
                                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                                    Text("${records.count { it.status == "PRESENT" }} present · ${records.count { it.status == "ABSENT" }} absent · ${records.count { it.status == "LATE" }} late · ${records.count { it.status == "EXCUSED" }} excused",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                        if (courses.isNotEmpty()) Text("Present and late count as attended; excused sessions are excluded from the percentage denominator. Confirm your institution's policy.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        data.attendance.filter { record -> courses.any { it.id == record.courseId } }
                            .sortedByDescending { it.date }.forEach { record ->
                                val course = data.courses.firstOrNull { it.id == record.courseId }
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${record.date} · ${course?.name ?: "Course"} · ${record.status.lowercase()}",
                                        Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                    IconButton(enabled = storageError == null, onClick = { persist(data.copy(attendance = data.attendance.filterNot { it.id == record.id })) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete attendance record")
                                    }
                                }
                            }
                    }
                    AcademicTab.Assessments -> {
                        Text("Assessments", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        if (courses.isEmpty()) EmptyAcademicState("Add courses first", "Track quizzes, assignments, labs, midterms and finals.")
                        courses.forEach { course ->
                            val items = data.assessments.filter { it.courseId == course.id }
                            val score = AcademicCalculator.assessmentPercent(items)
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(course.name, fontWeight = FontWeight.SemiBold)
                                    Text(score?.let { "Weighted recorded score: %.1f%%".format(it) } ?: "No marked assessments",
                                        color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium)
                                    items.forEach { item ->
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Text("${item.title} · ${item.obtainedMarks}/${item.totalMarks} · ${item.weightPercent}% weight",
                                                Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                            IconButton(enabled = storageError == null, onClick = { persist(data.copy(assessments = data.assessments.filterNot { it.id == item.id })) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete assessment")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    AcademicTab.Gpa -> {
                        Text("Grade point average", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        if (activeSemester == null) EmptyAcademicState("Select a semester", "Create or select a semester to calculate its GPA.")
                        else {
                            val graded = courses.filter { it.gradePoint != null && it.credits > 0 }
                            val gpa = AcademicCalculator.gpa(courses)
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(gpa?.let { "%.2f".format(it) } ?: "—",
                                        style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold)
                                    Text("Semester GPA · 4.00 scale", fontWeight = FontWeight.SemiBold)
                                    Text("${graded.size} of ${courses.size} courses graded · ${graded.sumOf { it.credits }} graded credit hours",
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text("GPA uses the credit-hour weighted average of grade points you enter. Courses without grade points are excluded; no letter-grade conversion is assumed.",
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            courses.forEach { course ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(course.name, fontWeight = FontWeight.Medium)
                                        Text("${course.credits} credit hours", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Text(course.gradePoint?.let { "%.2f".format(it) } ?: "Not graded",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSemesterEditor) SemesterEditorDialog(editingSemester, onDismiss = { showSemesterEditor = false }) { name, start, end ->
        val item = editingSemester
        val next = if (item == null) data.copy(semesters = data.semesters + AcademicSemester(newAcademicId(), name, start, end))
        else data.copy(semesters = data.semesters.map { if (it.id == item.id) item.copy(name = name, startDate = start, endDate = end) else it })
        if (persist(next)) {
            semesterId = if (item == null) next.semesters.last().id else item.id
            showSemesterEditor = false
        }
    }
    if (showCourseEditor) CourseAcademicDialog(editingCourse, onDismiss = { showCourseEditor = false }) { name, code, instructor, credits, grade, notes ->
        val item = editingCourse
        val course = if (item == null) AcademicCourse(newAcademicId(), semesterId, name, code, instructor, credits, grade, notes)
        else item.copy(name = name, code = code, instructor = instructor, credits = credits, gradePoint = grade, notes = notes)
        val next = if (item == null) data.copy(courses = data.courses + course)
        else data.copy(courses = data.courses.map { if (it.id == item.id) course else it })
        if (persist(next)) showCourseEditor = false
    }
    if (showClassEditor) ClassEditorDialog(courses, onDismiss = { showClassEditor = false }) { courseId, day, start, end, room ->
        val slot = AcademicClass(newAcademicId(), courseId, day, start, end, room)
        val semesterCourseIds = courses.map { it.id }.toSet()
        val semesterSlots = data.timetable.filter { it.courseId in semesterCourseIds }
        if (AcademicCalculator.hasTimetableConflict(slot, semesterSlots)) {
            validationMessage = "This class overlaps another saved class in this semester or has an invalid time range."
            showClassEditor = false
        }
        else if (persist(data.copy(timetable = data.timetable + slot))) showClassEditor = false
    }
    if (showAttendanceEditor) AttendanceEditorDialog(courses, onDismiss = { showAttendanceEditor = false }) { courseId, date, status ->
        val nextRecords = data.attendance.filterNot { it.courseId == courseId && it.date == date } +
            AttendanceRecord(newAcademicId(), courseId, date, status)
        if (persist(data.copy(attendance = nextRecords))) showAttendanceEditor = false
    }
    if (showAssessmentEditor) AssessmentEditorDialog(courses, onDismiss = { showAssessmentEditor = false }) { courseId, title, type, due, obtained, total, weight ->
        val usedWeight = data.assessments.filter { it.courseId == courseId }.sumOf { it.weightPercent }
        if (usedWeight + weight > 100.0001) {
            validationMessage = "Assessment weights for this course cannot exceed 100%."
            showAssessmentEditor = false
        } else {
            val item = AcademicAssessment(newAcademicId(), courseId, title, type, due, obtained, total, weight)
            if (persist(data.copy(assessments = data.assessments + item))) showAssessmentEditor = false
        }
    }
}

@Composable
private fun EmptyAcademicState(title: String, detail: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, fontWeight = FontWeight.SemiBold)
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SemesterEditorDialog(item: AcademicSemester?, onDismiss: () -> Unit, onSave: (String, String, String) -> Unit) {
    var name by remember(item?.id) { mutableStateOf(item?.name.orEmpty()) }
    var start by remember(item?.id) { mutableStateOf(item?.startDate.orEmpty()) }
    var end by remember(item?.id) { mutableStateOf(item?.endDate.orEmpty()) }
    val valid = validAcademicDate(start) && validAcademicDate(end) &&
        (start.isBlank() || end.isBlank() || !LocalDate.parse(end).isBefore(LocalDate.parse(start)))
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (item == null) "New semester" else "Edit semester") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Semester name") }, singleLine = true)
            OutlinedTextField(start, { start = it }, label = { Text("Start date (YYYY-MM-DD, optional)") }, singleLine = true)
            OutlinedTextField(end, { end = it }, label = { Text("End date (YYYY-MM-DD, optional)") }, singleLine = true)
            if (!valid) Text("Enter valid dates and ensure the end is not before the start.", color = MaterialTheme.colorScheme.error)
        } },
        confirmButton = { Button(onClick = { onSave(name.trim(), start.trim(), end.trim()) }, enabled = name.isNotBlank() && valid) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun CourseAcademicDialog(item: AcademicCourse?, onDismiss: () -> Unit,
    onSave: (String, String, String, Int, Double?, String) -> Unit) {
    var name by remember(item?.id) { mutableStateOf(item?.name.orEmpty()) }
    var code by remember(item?.id) { mutableStateOf(item?.code.orEmpty()) }
    var instructor by remember(item?.id) { mutableStateOf(item?.instructor.orEmpty()) }
    var credits by remember(item?.id) { mutableStateOf((item?.credits ?: 3).toString()) }
    var grade by remember(item?.id) { mutableStateOf(item?.gradePoint?.toString().orEmpty()) }
    var notes by remember(item?.id) { mutableStateOf(item?.notes.orEmpty()) }
    val creditValue = credits.toIntOrNull()
    val gradeValue = grade.toDoubleOrNull()
    val valid = creditValue != null && creditValue in 1..12 && (grade.isBlank() || gradeValue != null && gradeValue in 0.0..4.0)
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (item == null) "Add course" else "Edit course") },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Course name") }, singleLine = true)
            OutlinedTextField(code, { code = it }, label = { Text("Course code") }, singleLine = true)
            OutlinedTextField(instructor, { instructor = it }, label = { Text("Instructor (optional)") }, singleLine = true)
            OutlinedTextField(credits, { credits = it.filter { c -> c.isDigit() } }, label = { Text("Credit hours (1–12)") }, singleLine = true)
            OutlinedTextField(grade, { grade = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Grade point (0.00–4.00, optional)") }, singleLine = true)
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes (optional)") }, minLines = 2)
            if (!valid) Text("Check credit hours and grade point.", color = MaterialTheme.colorScheme.error)
        } },
        confirmButton = { Button(onClick = { onSave(name.trim(), code.trim(), instructor.trim(), creditValue!!, gradeValue, notes.trim()) }, enabled = name.isNotBlank() && valid) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun CourseSelector(courses: List<AcademicCourse>, selected: String, onSelect: (String) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        courses.forEach { course ->
            FilterChip(selected = selected == course.id, onClick = { onSelect(course.id) }, label = { Text(course.code.ifBlank { course.name }) })
        }
    }
}

@Composable
private fun ClassEditorDialog(courses: List<AcademicCourse>, onDismiss: () -> Unit,
    onSave: (String, Int, String, String, String) -> Unit) {
    var courseId by remember { mutableStateOf(courses.firstOrNull()?.id.orEmpty()) }
    var day by remember { mutableStateOf(1) }
    var start by remember { mutableStateOf("09:00") }
    var end by remember { mutableStateOf("10:00") }
    var room by remember { mutableStateOf("") }
    val valid = DaybookValidation.isValidTimeRange(start, end) && start.isNotBlank()
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add class time") },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CourseSelector(courses, courseId) { courseId = it }
            Text("Day")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..7).forEach { value -> FilterChip(selected = day == value, onClick = { day = value },
                    label = { Text(DayOfWeek.of(value).name.take(3)) }) }
            }
            OutlinedTextField(start, { start = it }, label = { Text("Start time (HH:MM)") }, singleLine = true)
            OutlinedTextField(end, { end = it }, label = { Text("End time (HH:MM)") }, singleLine = true)
            OutlinedTextField(room, { room = it }, label = { Text("Room (optional)") }, singleLine = true)
            if (!valid) Text("Use 24-hour times and ensure end is after start.", color = MaterialTheme.colorScheme.error)
        } },
        confirmButton = { Button(onClick = { onSave(courseId, day, start.trim(), end.trim(), room.trim()) },
            enabled = courseId.isNotBlank() && valid) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun AttendanceEditorDialog(courses: List<AcademicCourse>, onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit) {
    var courseId by remember { mutableStateOf(courses.firstOrNull()?.id.orEmpty()) }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var status by remember { mutableStateOf("PRESENT") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Record attendance") },
        text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CourseSelector(courses, courseId) { courseId = it }
            OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("PRESENT", "ABSENT", "LATE", "EXCUSED").forEach { value ->
                    FilterChip(selected = status == value, onClick = { status = value }, label = { Text(value.lowercase().replaceFirstChar { it.uppercase() }) })
                }
            }
            if (!validAcademicDate(date) || date.isBlank()) Text("Enter a valid date.", color = MaterialTheme.colorScheme.error)
        } },
        confirmButton = { Button(onClick = { onSave(courseId, date.trim(), status) },
            enabled = courseId.isNotBlank() && date.isNotBlank() && validAcademicDate(date)) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun AssessmentEditorDialog(courses: List<AcademicCourse>, onDismiss: () -> Unit,
    onSave: (String, String, String, String, Double, Double, Double) -> Unit) {
    var courseId by remember { mutableStateOf(courses.firstOrNull()?.id.orEmpty()) }
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("Quiz") }
    var due by remember { mutableStateOf("") }
    var obtained by remember { mutableStateOf("") }
    var total by remember { mutableStateOf("100") }
    var weight by remember { mutableStateOf("10") }
    val obtainedValue = obtained.toDoubleOrNull()
    val totalValue = total.toDoubleOrNull()
    val weightValue = weight.toDoubleOrNull()
    val valid = obtainedValue != null && totalValue != null && totalValue > 0 &&
        obtainedValue >= 0 && obtainedValue <= totalValue && weightValue != null && weightValue > 0 && weightValue <= 100 &&
        validAcademicDate(due)
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Add assessment result") },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            CourseSelector(courses, courseId) { courseId = it }
            OutlinedTextField(title, { title = it }, label = { Text("Assessment title") }, singleLine = true)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Quiz", "Assignment", "Lab", "Midterm", "Final", "Other").forEach { value ->
                    FilterChip(selected = type == value, onClick = { type = value }, label = { Text(value) })
                }
            }
            OutlinedTextField(due, { due = it }, label = { Text("Due date (optional, YYYY-MM-DD)") }, singleLine = true)
            OutlinedTextField(obtained, { obtained = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Marks obtained") }, singleLine = true)
            OutlinedTextField(total, { total = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Total marks") }, singleLine = true)
            OutlinedTextField(weight, { weight = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Weight (%)") }, singleLine = true)
            if (!valid) Text("Check marks, weight (0–100] and date.", color = MaterialTheme.colorScheme.error)
        } },
        confirmButton = { Button(onClick = { onSave(courseId, title.trim(), type, due.trim(), obtainedValue!!, totalValue!!, weightValue!!) },
            enabled = courseId.isNotBlank() && title.isNotBlank() && valid) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}
