package com.mashal.daybook.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalendarDateUtilsTest {
    @Test fun monthGridHasSixMondayFirstWeeks() {
        val dates = CalendarDateUtils.monthGridDates(YearMonth.of(2026, 11))
        assertEquals(42, dates.size)
        assertEquals(1, dates.first().dayOfWeek.value)
        assertTrue(LocalDate.of(2026, 11, 1) in dates)
    }

    @Test fun monthGridIncludesAllDaysOfTargetMonth() {
        val month = YearMonth.of(2026, 2)
        assertEquals(28, CalendarDateUtils.monthGridDates(month).count { YearMonth.from(it) == month })
    }

    @Test fun weekDatesStartMondayAndContainSelectedDate() {
        val selected = LocalDate.of(2026, 11, 29)
        val dates = CalendarDateUtils.weekDates(selected)
        assertEquals(7, dates.size)
        assertEquals(1, dates.first().dayOfWeek.value)
        assertTrue(selected in dates)
    }
}
