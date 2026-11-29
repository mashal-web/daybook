package com.mashal.daybook.prayer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class PrayerReminderPlanTest {
    @Test
    fun returnsUpcomingPrayerTimesInChronologicalOrderWithoutSunrise() {
        val settings = PrayerSettings()
        val date = LocalDate.of(2026, 11, 29)
        val firstFajr = PrayerCalculator.calculate(date, settings).first { it.name == "Fajr" }
        val actual = PrayerReminderPlan.upcoming(settings, firstFajr.epochMillis - 1L).take(5)

        assertEquals(listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"), actual.map { it.name })
        assertTrue(actual.none { it.isSunrise })
        assertTrue(actual.all { it.epochMillis > firstFajr.epochMillis - 1L })
        assertTrue(actual.zipWithNext().all { (a, b) -> a.epochMillis < b.epochMillis })
    }

    @Test
    fun advancesToNextDayFajrAfterTodaysIsha() {
        val settings = PrayerSettings()
        val date = LocalDate.of(2026, 11, 29)
        val todaysIsha = PrayerCalculator.calculate(date, settings).first { it.name == "Isha" }
        val expectedFajr = PrayerCalculator.calculate(date.plusDays(1), settings).first { it.name == "Fajr" }

        val actual = PrayerReminderPlan.upcoming(settings, todaysIsha.epochMillis + 1L)

        assertEquals("Fajr", actual.first().name)
        assertEquals(expectedFajr.epochMillis, actual.first().epochMillis)
    }

    @Test
    fun doesNotSchedulePrayerAtOrBeforeCurrentInstant() {
        val settings = PrayerSettings()
        val date = LocalDate.of(2026, 11, 29)
        val dhuhr = PrayerCalculator.calculate(date, settings).first { it.name == "Dhuhr" }

        val actual = PrayerReminderPlan.upcoming(settings, dhuhr.epochMillis)

        assertTrue(actual.none { it.epochMillis <= dhuhr.epochMillis })
        assertEquals("Asr", actual.first().name)
    }

    @Test
    fun determinesCurrentDateUsingSelectedLocationTimezone() {
        val settings = PrayerSettings(
            locationId = "device",
            customLatitude = 24.8607,
            customLongitude = 67.0011,
            customTimeZone = "Asia/Karachi"
        )
        val now = Instant.parse("2026-11-29T20:00:00Z").toEpochMilli()
        val expectedFajr = PrayerCalculator.calculate(LocalDate.of(2026, 11, 30), settings)
            .first { it.name == "Fajr" }

        val actual = PrayerReminderPlan.upcoming(settings, now)

        assertEquals(expectedFajr.epochMillis, actual.first().epochMillis)
    }
}
