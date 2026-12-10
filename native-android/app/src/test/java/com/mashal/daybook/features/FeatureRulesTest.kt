package com.mashal.daybook.features

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.*
import org.junit.Test

class FeatureRulesTest {
    @Test fun dailyAndWeeklyRecurrenceAreBoundedAndUnique() {
        val anchor = LocalDate.parse("2026-12-01")
        assertEquals(3, FeatureRules.occurrences(anchor, RecurrenceRule(RecurrenceFrequency.DAILY, 2), anchor, anchor.plusDays(5)).size)
        val weekly = FeatureRules.occurrences(anchor, RecurrenceRule(RecurrenceFrequency.WEEKLY, weekdays=setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY)), anchor, anchor.plusDays(14))
        assertEquals(listOf(anchor, anchor.plusDays(2), anchor.plusDays(7), anchor.plusDays(9), anchor.plusDays(14)), weekly)
    }

    @Test fun monthlyRecurrenceKeepsOriginalMonthEndAnchor() {
        val anchor = LocalDate.parse("2026-01-31")
        assertEquals(listOf("2026-01-31", "2026-02-28", "2026-03-31"),
            FeatureRules.occurrences(anchor, RecurrenceRule(RecurrenceFrequency.MONTHLY), anchor, anchor.plusMonths(2)).map { it.toString() })
    }

    @Test fun streakHandlesTodayAndYesterdayGrace() {
        val dates = setOf(LocalDate.parse("2026-12-08"), LocalDate.parse("2026-12-09"))
        assertEquals(2, FeatureRules.currentStreak(dates, LocalDate.parse("2026-12-10")))
        assertEquals(2, FeatureRules.bestStreak(dates))
        assertEquals(0, FeatureRules.currentStreak(emptySet(), LocalDate.parse("2026-12-10")))
    }

    @Test fun attendanceAndGpaUseWeightedCredits() {
        assertEquals(75, FeatureRules.attendancePercent(3, 4))
        val scale = listOf(FeatureRules.GradeBand(0.0, 0.0), FeatureRules.GradeBand(50.0, 2.0), FeatureRules.GradeBand(80.0, 4.0))
        assertEquals(3.5, FeatureRules.calculateGpa(listOf(80.0 to 3.0, 50.0 to 1.0), scale), 0.0001)
    }

    @Test fun focusSummaryUsesLocalCalendarDays() {
        val zone = ZoneId.of("Asia/Karachi")
        val day = LocalDate.parse("2026-12-10")
        val inDay = day.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val outside = day.minusDays(1).atTime(23, 59).atZone(zone).toInstant().toEpochMilli()
        val result = FeatureRules.focusSummary(listOf(inDay, outside), listOf(1800L, 900L), day, day, zone)
        assertEquals(1, result.sessions)
        assertEquals(1800L, result.focusSeconds)
    }

    @Test fun sleepDurationValidatesAndHandlesOvernight() {
        val start = ZonedDateTime.parse("2026-12-09T22:30:00+05:00[Asia/Karachi]")
        val end = ZonedDateTime.parse("2026-12-10T06:30:00+05:00[Asia/Karachi]")
        assertEquals(480L, FeatureRules.sleepDurationMinutes(start, end))
    }

    @Test fun monthRangeUsesTimezoneBoundaries() {
        val range = FeatureRules.monthRange(java.time.YearMonth.of(2026, 12), ZoneId.of("Asia/Karachi"))
        assertTrue(range.second > range.first)
    }
}
