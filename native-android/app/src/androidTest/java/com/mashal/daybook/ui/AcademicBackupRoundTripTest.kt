package com.mashal.daybook.ui

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AcademicBackupRoundTripTest {
    @Test
    fun academicAndSleepRecordsSurviveBackupRestore() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val original = DaybookBackup.export(context)
        val personal = context.getSharedPreferences("daybook_personal_v1", Context.MODE_PRIVATE)
        try {
            val semester = AcademicSemester("phase5-semester", "Phase 5 Semester", "2026-09-01", "2027-01-31")
            val course = AcademicCourse("phase5-course", semester.id, "Engineering Mathematics",
                "MTH-101", "Instructor", 3, 3.75, "First-year course")
            val records = AcademicSnapshot(
                semesters = listOf(semester),
                courses = listOf(course),
                timetable = listOf(AcademicClass("phase5-slot", course.id, 1, "08:00", "09:30", "Room 4")),
                attendance = listOf(AttendanceRecord("phase5-attendance", course.id, "2026-11-29", "PRESENT")),
                assessments = listOf(AcademicAssessment("phase5-assessment", course.id,
                    "Quiz 1", "Quiz", "2026-12-01", 18.0, 20.0, 10.0))
            )
            AcademicStorage.save(context, records)
            personal.edit().putString("sleep_history",
                """[{"date":"2026-11-29","bedTime":"22:00","wakeTime":"06:00","minutes":480}]""").commit()

            val backup = DaybookBackup.export(context)
            context.getSharedPreferences("daybook_local_data", Context.MODE_PRIVATE).edit().clear().commit()
            personal.edit().clear().commit()
            DaybookBackup.restore(context, backup)

            assertEquals(records, AcademicStorage.load(context))
            assertTrue(personal.getString("sleep_history", "").orEmpty().contains("\"minutes\":480"))
        } finally {
            DaybookBackup.restore(context, original)
        }
    }

    @Test
    fun legacyCoursesMigrateWithoutDeletingOriginalRecords() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val original = DaybookBackup.export(context)
        val preferences = context.getSharedPreferences("daybook_local_data", Context.MODE_PRIVATE)
        try {
            preferences.edit()
                .remove("academic_courses_v2")
                .remove("academic_semesters_v1")
                .remove("academic_timetable_v1")
                .remove("academic_attendance_v1")
                .remove("academic_assessments_v1")
                .putString("courses_v1",
                    """[{"id":"legacy-course-1","name":"Engineering Drawing","code":"ED-101","instructor":"Teacher","credits":"2","notes":"Imported"}]""")
                .commit()

            val migrated = AcademicStorage.load(context)
            assertEquals("Imported courses", migrated.semesters.single().name)
            assertEquals("legacy-course-1", migrated.courses.single().id)
            assertEquals(2, migrated.courses.single().credits)
            assertTrue(preferences.getString("courses_v1", "").orEmpty().contains("legacy-course-1"))
        } finally {
            DaybookBackup.restore(context, original)
        }
    }
}
