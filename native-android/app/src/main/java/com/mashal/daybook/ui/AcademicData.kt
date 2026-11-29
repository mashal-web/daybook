package com.mashal.daybook.ui

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

internal data class AcademicSemester(
    val id: String,
    val name: String,
    val startDate: String,
    val endDate: String
)

internal data class AcademicCourse(
    val id: String,
    val semesterId: String,
    val name: String,
    val code: String,
    val instructor: String,
    val credits: Int,
    val gradePoint: Double?,
    val notes: String
)

internal data class AcademicClass(
    val id: String,
    val courseId: String,
    val dayOfWeek: Int,
    val startTime: String,
    val endTime: String,
    val room: String
)

internal data class AttendanceRecord(
    val id: String,
    val courseId: String,
    val date: String,
    val status: String
)

internal data class AcademicAssessment(
    val id: String,
    val courseId: String,
    val title: String,
    val type: String,
    val dueDate: String,
    val obtainedMarks: Double,
    val totalMarks: Double,
    val weightPercent: Double
)

internal data class AcademicSnapshot(
    val semesters: List<AcademicSemester> = emptyList(),
    val courses: List<AcademicCourse> = emptyList(),
    val timetable: List<AcademicClass> = emptyList(),
    val attendance: List<AttendanceRecord> = emptyList(),
    val assessments: List<AcademicAssessment> = emptyList()
)

internal object AcademicCalculator {
    fun gpa(courses: List<AcademicCourse>): Double? {
        val graded = courses.filter { it.gradePoint != null && it.credits > 0 }
        val credits = graded.sumOf { it.credits }
        if (credits == 0) return null
        return graded.sumOf { it.credits * it.gradePoint!! } / credits
    }

    // Present and late count as attended; excused sessions are excluded from the denominator.
    fun attendancePercent(records: List<AttendanceRecord>): Double? {
        val counted = records.filter { it.status != "EXCUSED" }
        if (counted.isEmpty()) return null
        val attended = counted.count { it.status == "PRESENT" || it.status == "LATE" }
        return attended * 100.0 / counted.size
    }

    fun assessmentPercent(items: List<AcademicAssessment>): Double? {
        val valid = items.filter { it.totalMarks > 0 && it.weightPercent > 0 }
        val totalWeight = valid.sumOf { it.weightPercent }
        if (totalWeight <= 0) return null
        return valid.sumOf { (it.obtainedMarks / it.totalMarks) * it.weightPercent } / totalWeight * 100.0
    }

    fun hasTimetableConflict(candidate: AcademicClass, existing: List<AcademicClass>): Boolean {
        val start = runCatching { java.time.LocalTime.parse(candidate.startTime) }.getOrNull() ?: return true
        val end = runCatching { java.time.LocalTime.parse(candidate.endTime) }.getOrNull() ?: return true
        if (!end.isAfter(start)) return true
        return existing.any { other ->
            if (other.id == candidate.id || other.dayOfWeek != candidate.dayOfWeek) false
            else {
                val otherStart = runCatching { java.time.LocalTime.parse(other.startTime) }.getOrNull()
                val otherEnd = runCatching { java.time.LocalTime.parse(other.endTime) }.getOrNull()
                otherStart != null && otherEnd != null && start.isBefore(otherEnd) && otherStart.isBefore(end)
            }
        }
    }
}

internal object AcademicStorage {
    private const val PREFS = "daybook_local_data"
    private const val SEMESTERS = "academic_semesters_v1"
    private const val COURSES = "academic_courses_v2"
    private const val TIMETABLE = "academic_timetable_v1"
    private const val ATTENDANCE = "academic_attendance_v1"
    private const val ASSESSMENTS = "academic_assessments_v1"

    fun load(context: Context): AcademicSnapshot {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!prefs.contains(COURSES)) {
            val legacy = parseLegacyCourses(prefs.getString("courses_v1", "[]") ?: "[]")
            if (legacy.isNotEmpty()) {
                val importedSemester = AcademicSemester("legacy-imported", "Imported courses", "", "")
                val migrated = AcademicSnapshot(
                    semesters = listOf(importedSemester),
                    courses = legacy.map { old ->
                        AcademicCourse(old.id, importedSemester.id, old.name, old.code, old.instructor,
                            old.credits.toIntOrNull() ?: 0, null, old.notes)
                    }
                )
                save(context, migrated)
                return migrated
            }
        }
        return AcademicSnapshot(
            semesters = readArray(prefs.getString(SEMESTERS, "[]") ?: "[]") { o ->
                AcademicSemester(o.getString("id"), o.getString("name"), o.optString("startDate"), o.optString("endDate"))
            },
            courses = readArray(prefs.getString(COURSES, "[]") ?: "[]") { o ->
                AcademicCourse(o.getString("id"), o.getString("semesterId"), o.getString("name"),
                    o.optString("code"), o.optString("instructor"), o.optInt("credits"),
                    if (o.isNull("gradePoint")) null else o.optDouble("gradePoint").takeIf { o.has("gradePoint") },
                    o.optString("notes"))
            },
            timetable = readArray(prefs.getString(TIMETABLE, "[]") ?: "[]") { o ->
                AcademicClass(o.getString("id"), o.getString("courseId"), o.getInt("dayOfWeek"),
                    o.getString("startTime"), o.getString("endTime"), o.optString("room"))
            },
            attendance = readArray(prefs.getString(ATTENDANCE, "[]") ?: "[]") { o ->
                AttendanceRecord(o.getString("id"), o.getString("courseId"), o.getString("date"), o.getString("status"))
            },
            assessments = readArray(prefs.getString(ASSESSMENTS, "[]") ?: "[]") { o ->
                AcademicAssessment(o.getString("id"), o.getString("courseId"), o.getString("title"),
                    o.optString("type"), o.optString("dueDate"), o.getDouble("obtainedMarks"),
                    o.getDouble("totalMarks"), o.getDouble("weightPercent"))
            }
        )
    }

    private data class LegacyCourse(val id: String, val name: String, val code: String,
        val instructor: String, val credits: String, val notes: String)

    private fun parseLegacyCourses(raw: String): List<LegacyCourse> = readArray(raw) { o ->
        LegacyCourse(o.getString("id"), o.getString("name"), o.optString("code"),
            o.optString("instructor"), o.optString("credits"), o.optString("notes"))
    }

    private inline fun <T> readArray(raw: String, map: (JSONObject) -> T): List<T> {
        val array = JSONArray(raw)
        return List(array.length()) { index -> map(array.getJSONObject(index)) }
    }

    fun save(context: Context, data: AcademicSnapshot) {
        require(data.semesters.map { it.id }.distinct().size == data.semesters.size) { "Duplicate semester IDs." }
        require(data.courses.map { it.id }.distinct().size == data.courses.size) { "Duplicate course IDs." }
        require(data.courses.all { course -> data.semesters.any { it.id == course.semesterId } }) { "Every course must belong to a semester." }
        require(data.timetable.all { slot -> data.courses.any { it.id == slot.courseId } }) { "A timetable entry references a missing course." }
        require(data.attendance.all { record -> data.courses.any { it.id == record.courseId } }) { "An attendance record references a missing course." }
        require(data.assessments.all { item -> data.courses.any { it.id == item.courseId } }) { "An assessment references a missing course." }

        fun array(block: JSONArray.() -> Unit) = JSONArray().apply(block).toString()
        val semesterJson = array { data.semesters.forEach { s -> put(JSONObject().put("id", s.id).put("name", s.name).put("startDate", s.startDate).put("endDate", s.endDate)) } }
        val courseJson = array { data.courses.forEach { c ->
            put(JSONObject().put("id", c.id).put("semesterId", c.semesterId).put("name", c.name)
                .put("code", c.code).put("instructor", c.instructor).put("credits", c.credits)
                .put("gradePoint", c.gradePoint ?: JSONObject.NULL).put("notes", c.notes))
        } }
        val timetableJson = array { data.timetable.forEach { s ->
            put(JSONObject().put("id", s.id).put("courseId", s.courseId).put("dayOfWeek", s.dayOfWeek)
                .put("startTime", s.startTime).put("endTime", s.endTime).put("room", s.room))
        } }
        val attendanceJson = array { data.attendance.forEach { a ->
            put(JSONObject().put("id", a.id).put("courseId", a.courseId).put("date", a.date).put("status", a.status))
        } }
        val assessmentJson = array { data.assessments.forEach { a ->
            put(JSONObject().put("id", a.id).put("courseId", a.courseId).put("title", a.title).put("type", a.type)
                .put("dueDate", a.dueDate).put("obtainedMarks", a.obtainedMarks)
                .put("totalMarks", a.totalMarks).put("weightPercent", a.weightPercent))
        } }
        val editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(SEMESTERS, semesterJson)
            .putString(COURSES, courseJson)
            .putString(TIMETABLE, timetableJson)
            .putString(ATTENDANCE, attendanceJson)
            .putString(ASSESSMENTS, assessmentJson)
        check(editor.commit()) { "Academic records could not be saved." }
    }
}

internal fun newAcademicId(): String = UUID.randomUUID().toString()
internal fun validAcademicDate(value: String): Boolean =
    value.isBlank() || runCatching { LocalDate.parse(value.trim()) }.isSuccess
