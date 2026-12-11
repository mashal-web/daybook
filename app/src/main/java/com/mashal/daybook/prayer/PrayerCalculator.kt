package com.mashal.daybook.prayer

import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

data class CalculatedPrayerTime(
    val name: String,
    val epochMillis: Long,
    val isSunrise: Boolean = false
)

object PrayerCalculator {
    fun calculate(date: LocalDate, settings: PrayerSettings): List<CalculatedPrayerTime> {
        val location = settings.location
        val coordinates = Coordinates(location.latitude, location.longitude)
        val parameters = settings.calculationMethod.parameters.copy(
            madhab = settings.madhab,
            prayerAdjustments = settings.adjustments()
        )
        val times = PrayerTimes(
            coordinates,
            DateComponents(date.year, date.monthValue, date.dayOfMonth),
            parameters
        )
        return listOf(
            CalculatedPrayerTime("Fajr", times.fajr.toEpochMilliseconds()),
            CalculatedPrayerTime("Sunrise", times.sunrise.toEpochMilliseconds(), true),
            CalculatedPrayerTime("Dhuhr", times.dhuhr.toEpochMilliseconds()),
            CalculatedPrayerTime("Asr", times.asr.toEpochMilliseconds()),
            CalculatedPrayerTime("Maghrib", times.maghrib.toEpochMilliseconds()),
            CalculatedPrayerTime("Isha", times.isha.toEpochMilliseconds())
        )
    }

    fun format(epochMillis: Long, timeZone: String): String =
        DateTimeFormatter.ofPattern("h:mm a")
            .withZone(ZoneId.of(timeZone))
            .format(Instant.ofEpochMilli(epochMillis))

    fun nextPrayer(
        times: List<CalculatedPrayerTime>,
        nowMillis: Long
    ): CalculatedPrayerTime? = times
        .filterNot { it.isSunrise }
        .firstOrNull { it.epochMillis > nowMillis }
}
