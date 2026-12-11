package com.mashal.daybook.ui

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

internal object CalendarDateUtils {
    fun monthGridDates(month: YearMonth): List<LocalDate> {
        val first = month.atDay(1)
        val start = first.minusDays((first.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        return (0L until 42L).map(start::plusDays)
    }

    fun weekDates(date: LocalDate): List<LocalDate> {
        val start = date.minusDays((date.dayOfWeek.value - DayOfWeek.MONDAY.value).toLong())
        return (0L until 7L).map(start::plusDays)
    }
}
