package com.mashal.daybook.ui

import java.time.Duration
import java.time.LocalTime

internal object SleepCalculator {
    fun durationMinutes(bedTime: String, wakeTime: String): Int? {
        val bed = runCatching { LocalTime.parse(bedTime.trim()) }.getOrNull() ?: return null
        val wake = runCatching { LocalTime.parse(wakeTime.trim()) }.getOrNull() ?: return null
        var minutes = Duration.between(bed, wake).toMinutes().toInt()
        if (minutes <= 0) minutes += 24 * 60
        return minutes.takeIf { it in 60..1080 }
    }
}
