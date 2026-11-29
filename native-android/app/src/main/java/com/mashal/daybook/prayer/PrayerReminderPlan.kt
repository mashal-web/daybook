package com.mashal.daybook.prayer

import java.time.Instant
import java.time.ZoneId

/**
 * Pure scheduling calculation shared by the Android alarm scheduler and JVM tests.
 * The alarm scheduler remains responsible for enabling/disabling notifications.
 */
object PrayerReminderPlan {
    fun upcoming(
        settings: PrayerSettings,
        nowMillis: Long
    ): List<CalculatedPrayerTime> {
        val zone = ZoneId.of(settings.location.timeZone)
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        return (0..1).flatMap { offset ->
            runCatching {
                PrayerCalculator.calculate(today.plusDays(offset.toLong()), settings)
            }.getOrDefault(emptyList())
        }.asSequence()
            .filterNot { it.isSunrise }
            .filter { it.epochMillis > nowMillis }
            .sortedBy { it.epochMillis }
            .toList()
    }
}
