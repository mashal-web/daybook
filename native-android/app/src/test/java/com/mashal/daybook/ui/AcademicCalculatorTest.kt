package com.mashal.daybook.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AcademicCalculatorTest {
    @Test fun calculatesCreditWeightedGpaAndSkipsUngradedCourses() {
        val courses = listOf(
            AcademicCourse("a", "s", "Structures", "", "", 3, 3.5, ""),
            AcademicCourse("b", "s", "Math", "", "", 4, 4.0, ""),
            AcademicCourse("c", "s", "Drawing", "", "", 2, null, "")
        )
        assertEquals(3.79, AcademicCalculator.gpa(courses)!!, 0.01)
        assertNull(AcademicCalculator.gpa(emptyList()))
    }

    @Test fun calculatesAttendanceWithExcusedSessionsExcluded() {
        val records = listOf(
            AttendanceRecord("1", "c", "2026-11-01", "PRESENT"),
            AttendanceRecord("2", "c", "2026-11-02", "LATE"),
            AttendanceRecord("3", "c", "2026-11-03", "ABSENT"),
            AttendanceRecord("4", "c", "2026-11-04", "EXCUSED")
        )
        assertEquals(100.0 * 2.0 / 3.0, AcademicCalculator.attendancePercent(records)!!, 0.001)
        assertNull(AcademicCalculator.attendancePercent(emptyList()))
    }

    @Test fun computesWeightedAssessmentScore() {
        val items = listOf(
            AcademicAssessment("1", "c", "Quiz", "Quiz", "", 8.0, 10.0, 20.0),
            AcademicAssessment("2", "c", "Midterm", "Midterm", "", 70.0, 100.0, 80.0)
        )
        assertEquals(72.0, AcademicCalculator.assessmentPercent(items)!!, 0.001)
    }

    @Test fun detectsOnlyOverlappingSlotsOnSameDay() {
        val existing = AcademicClass("1", "c1", 1, "09:00", "10:00", "")
        assertTrue(AcademicCalculator.hasTimetableConflict(AcademicClass("2", "c2", 1, "09:30", "10:30", ""), listOf(existing)))
        assertFalse(AcademicCalculator.hasTimetableConflict(AcademicClass("2", "c2", 2, "09:30", "10:30", ""), listOf(existing)))
        assertFalse(AcademicCalculator.hasTimetableConflict(AcademicClass("2", "c2", 1, "10:00", "11:00", ""), listOf(existing)))
    }
}
