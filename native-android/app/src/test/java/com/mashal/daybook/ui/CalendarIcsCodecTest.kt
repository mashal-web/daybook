package com.mashal.daybook.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class CalendarIcsCodecTest {
    private val zone = ZoneId.of("Asia/Karachi")

    @Test
    fun exportsAndImportsTimedAndAllDayEventsWithoutLosingDetails() {
        val source = listOf(
            PlannerEvent("local-1", "Engineering, lecture", "2026-11-30", "09:00", "10:30", "Room A; bring notes\\nWeek 2"),
            PlannerEvent("local-2", "Holiday", "2026-12-01", "", "", "Public holiday")
        )
        val decoded = CalendarIcsCodec.import(
            CalendarIcsCodec.export(source, zone, LocalDateTime.of(2026, 11, 29, 12, 0)), zone
        )
        assertEquals(2, decoded.events.size)
        assertEquals("Engineering, lecture", decoded.events[0].title)
        assertEquals("Room A; bring notes\\nWeek 2", decoded.events[0].details)
        assertEquals("09:00", decoded.events[0].startTime)
        assertEquals("", decoded.events[1].startTime)
        assertEquals("2026-12-01", decoded.events[1].date)
        assertEquals(0, decoded.skippedUnsupported)
    }

    @Test
    fun importsGoogleStyleUtcTimesIntoSelectedDeviceZone() {
        val ics = """BEGIN:VCALENDAR
VERSION:2.0
BEGIN:VEVENT
UID:google-event-123
DTSTART:20261201T040000Z
DTEND:20261201T050000Z
SUMMARY:Morning class
END:VEVENT
END:VCALENDAR
"""
        val imported = CalendarIcsCodec.import(ics, zone).events.single()
        assertEquals("2026-12-01", imported.date)
        assertEquals("09:00", imported.startTime)
        assertEquals("10:00", imported.endTime)
        assertEquals("google-event-123", imported.externalUid)
    }

    @Test
    fun importsAllDayExclusiveEndDateCorrectly() {
        val ics = """BEGIN:VCALENDAR
BEGIN:VEVENT
UID:all-day-1
DTSTART;VALUE=DATE:20261201
DTEND;VALUE=DATE:20261202
SUMMARY:Holiday
END:VEVENT
END:VCALENDAR
"""
        val event = CalendarIcsCodec.import(ics, zone).events.single()
        assertEquals("2026-12-01", event.date)
        assertTrue(event.startTime.isBlank())
    }

    @Test
    fun preservesOriginalUidAndCreatesStableLocalId() {
        val ics = """BEGIN:VCALENDAR
BEGIN:VEVENT
UID:stable-uid
DTSTART;VALUE=DATE:20261201
SUMMARY:One
END:VEVENT
END:VCALENDAR
"""
        val first = CalendarIcsCodec.import(ics, zone).events.single()
        val second = CalendarIcsCodec.import(ics, zone).events.single()
        assertEquals(first.id, second.id)
        assertEquals("stable-uid", first.externalUid)
    }

    @Test
    fun skipsRecurringAndMultiDayEventsInsteadOfSilentlyFlatteningThem() {
        val ics = """BEGIN:VCALENDAR
BEGIN:VEVENT
UID:recurring
DTSTART;VALUE=DATE:20261201
DTEND;VALUE=DATE:20261202
RRULE:FREQ=WEEKLY
SUMMARY:Weekly class
END:VEVENT
BEGIN:VEVENT
UID:multi
DTSTART:20261201T090000
DTEND:20261202T100000
SUMMARY:Overnight event
END:VEVENT
END:VCALENDAR
"""
        val result = CalendarIcsCodec.import(ics, zone)
        assertTrue(result.events.isEmpty())
        assertEquals(2, result.skippedUnsupported)
    }

    @Test
    fun mergeUpdatesMatchingExternalEventsWithoutOverwritingLocalEventsOrReminders() {
        val local = PlannerEvent("local", "Personal", "2026-12-01", "08:00", "09:00", "")
        val linked = PlannerEvent("linked", "Old title", "2026-12-01", "09:00", "10:00", "", 30, "google-1")
        val update = PlannerEvent("import-id", "Updated title", "2026-12-02", "11:00", "12:00", "Changed", null, "google-1")
        val added = PlannerEvent("new-id", "New event", "2026-12-03", "", "", "", null, "google-2")
        val result = CalendarIcsCodec.merge(listOf(local, linked), listOf(update, added))
        assertEquals(1, result.updated)
        assertEquals(1, result.added)
        assertEquals(3, result.events.size)
        assertEquals("Personal", result.events.first().title)
        assertEquals("Updated title", result.events.first { it.externalUid == "google-1" }.title)
        assertEquals(30, result.events.first { it.externalUid == "google-1" }.reminderMinutes)
    }

    @Test
    fun missingUidUsesStableFallbackAndInvalidEndIsSkipped() {
        val noUid = """BEGIN:VCALENDAR
BEGIN:VEVENT
DTSTART;VALUE=DATE:20261201
SUMMARY:No UID
END:VEVENT
END:VCALENDAR
"""
        val first = CalendarIcsCodec.import(noUid, zone).events.single()
        val second = CalendarIcsCodec.import(noUid, zone).events.single()
        assertEquals(first.id, second.id)

        val invalidEnd = """BEGIN:VCALENDAR
BEGIN:VEVENT
UID:bad-end
DTSTART:20261201T090000
DTEND:NOT-A-DATE
SUMMARY:Invalid end
END:VEVENT
END:VCALENDAR
"""
        val result = CalendarIcsCodec.import(invalidEnd, zone)
        assertTrue(result.events.isEmpty())
        assertEquals(1, result.skippedUnsupported)
    }

    @Test
    fun rejectsNonCalendarInput() {
        try {
            CalendarIcsCodec.import("not a calendar", zone)
            throw AssertionError("Expected invalid calendar input to fail")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("valid iCalendar"))
        }
    }
}
