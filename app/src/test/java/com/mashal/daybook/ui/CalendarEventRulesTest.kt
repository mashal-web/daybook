package com.mashal.daybook.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class CalendarEventRulesTest {
    @Test
    fun detectsPartialAndContainedOverlaps() {
        val existing = listOf(
            PlannerEvent("a", "Class", "2026-11-30", "09:00", "10:00", ""),
            PlannerEvent("b", "Lab", "2026-11-30", "13:00", "15:00", "")
        )
        val candidate = PlannerEvent("new", "Meeting", "2026-11-30", "09:30", "09:45", "")
        assertEquals(listOf("Class"), CalendarEventRules.conflicts(candidate, existing).map { it.title })
    }

    @Test
    fun adjacentEventsDoNotConflict() {
        val existing = listOf(PlannerEvent("a", "Class", "2026-11-30", "09:00", "10:00", ""))
        val candidate = PlannerEvent("b", "Next class", "2026-11-30", "10:00", "11:00", "")
        assertTrue(CalendarEventRules.conflicts(candidate, existing).isEmpty())
    }

    @Test
    fun allDayEventConflictsWithAnyEventOnSameDate() {
        val existing = listOf(PlannerEvent("a", "Appointment", "2026-11-30", "14:00", "15:00", ""))
        val allDay = PlannerEvent("b", "Holiday", "2026-11-30", "", "", "")
        assertEquals(1, CalendarEventRules.conflicts(allDay, existing).size)
    }

    @Test
    fun differentDatesNeverConflict() {
        val existing = listOf(PlannerEvent("a", "Class", "2026-11-30", "09:00", "10:00", ""))
        val candidate = PlannerEvent("b", "Class", "2026-12-01", "09:00", "10:00", "")
        assertTrue(CalendarEventRules.conflicts(candidate, existing).isEmpty())
    }

    @Test
    fun timedReminderUsesEventLocalTimeAndOffset() {
        val event = PlannerEvent("a", "Class", "2026-11-30", "10:00", "11:00", "", 30)
        val actual = CalendarEventRules.reminderEpochMillis(event, ZoneId.of("Asia/Karachi"))
        val expected = Instant.parse("2026-11-30T04:30:00Z").toEpochMilli()
        assertEquals(expected, actual)
    }

    @Test
    fun allDayReminderDefaultsToNineAmAndSupportsDayBefore() {
        val event = PlannerEvent("a", "Holiday", "2026-11-30", "", "", "", 1440)
        val actual = CalendarEventRules.reminderEpochMillis(event, ZoneId.of("Asia/Karachi"))
        val expected = Instant.parse("2026-11-29T04:00:00Z").toEpochMilli()
        assertEquals(expected, actual)
    }

    @Test
    fun missingReminderDoesNotSchedule() {
        val event = PlannerEvent("a", "Class", "2026-11-30", "10:00", "11:00", "")
        assertNull(CalendarEventRules.reminderEpochMillis(event, ZoneId.of("Asia/Karachi")))
    }
}
