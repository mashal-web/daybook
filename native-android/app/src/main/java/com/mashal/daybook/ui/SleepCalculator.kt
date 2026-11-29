package com.mashal.daybook.ui

import java.time.Duration
import java.time.LocalTime

internal object SleepCalculator {
    fun durationMinutes(bedTime: String, wakeTime: String): Int? {
        val bed = runCatching { LocalTime.parse(bedTime.trim()) }.getOrNull() ?: return null
        val wake = runCatching { LocalTime.parse(wakeTime.trim()) }.getOrNull() ?: return null
        var end = wake
        if (!end.isAfter(bed)) end = end.plusHours(24)
        val minutes = Duration.between(bed, end).toMinutes().toInt()
        return minutes.takeIf { it in 60..1080 }
    }
}
