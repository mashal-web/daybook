package com.mashal.daybook.prayer

import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.Madhab
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PrayerCalculatorTest {
    private val date = LocalDate.of(2026, 11, 29)

    @Test
    fun karachiDefaultsProduceOrderedDailyTimes() {
        val times = PrayerCalculator.calculate(date, PrayerSettings())
        assertEquals(listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha"), times.map { it.name })
        assertTrue(times.zipWithNext().all { (a, b) -> a.epochMillis < b.epochMillis })
    }

    @Test
    fun hanafiAndShafiChangeAsrTime() {
        val hanafi = PrayerCalculator.calculate(date, PrayerSettings(madhab = Madhab.HANAFI))
        val shafi = PrayerCalculator.calculate(date, PrayerSettings(madhab = Madhab.SHAFI))
        assertNotEquals(hanafi.first { it.name == "Asr" }.epochMillis, shafi.first { it.name == "Asr" }.epochMillis)
    }

    @Test
    fun calculationMethodCanBeChanged() {
        val karachi = PrayerCalculator.calculate(date, PrayerSettings(calculationMethod = CalculationMethod.KARACHI))
        val mwl = PrayerCalculator.calculate(date, PrayerSettings(calculationMethod = CalculationMethod.MUSLIM_WORLD_LEAGUE))
        assertNotEquals(karachi.first { it.name == "Isha" }.epochMillis, mwl.first { it.name == "Isha" }.epochMillis)
    }

    @Test
    fun locationUsesConfiguredTimeZone() {
        assertEquals("Asia/Karachi", PrayerSettings().location.timeZone)
        assertEquals("Karachi", PrayerSettings().location.name)
    }

    @Test
    fun adjustmentChangesOnlyByConfiguredMinutes() {
        val base = PrayerCalculator.calculate(date, PrayerSettings())
        val adjusted = PrayerCalculator.calculate(date, PrayerSettings(fajrAdjustment = 5))
        assertEquals(5 * 60_000L,
            adjusted.first { it.name == "Fajr" }.epochMillis - base.first { it.name == "Fajr" }.epochMillis)
        assertEquals(base.first { it.name == "Asr" }.epochMillis, adjusted.first { it.name == "Asr" }.epochMillis)
    }
}
