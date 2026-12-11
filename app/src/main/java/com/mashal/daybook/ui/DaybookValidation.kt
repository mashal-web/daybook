package com.mashal.daybook.ui

import java.time.LocalDate
import java.time.LocalTime

internal object DaybookValidation {
    fun isValidOptionalDate(value: String): Boolean {
        if (value.isBlank()) return true
        return runCatching { LocalDate.parse(value.trim()) }.isSuccess
    }

    fun isValidTimeRange(start: String, end: String): Boolean {
        if (start.isBlank() && end.isBlank()) return true
        if (start.isBlank() || end.isBlank()) return false
        val parsedStart = runCatching { LocalTime.parse(start.trim()) }.getOrNull() ?: return false
        val parsedEnd = runCatching { LocalTime.parse(end.trim()) }.getOrNull() ?: return false
        return parsedEnd.isAfter(parsedStart)
    }
}
