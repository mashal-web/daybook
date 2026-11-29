package com.mashal.daybook.prayer

import android.content.Context
import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerAdjustments
import java.time.LocalDate
import java.time.ZoneId

data class PrayerLocation(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val timeZone: String
)

object PrayerLocations {
    val all = listOf(
        PrayerLocation("karachi", "Karachi", 24.8607, 67.0011, "Asia/Karachi"),
        PrayerLocation("islamabad", "Islamabad", 33.6844, 73.0479, "Asia/Karachi"),
        PrayerLocation("lahore", "Lahore", 31.5204, 74.3587, "Asia/Karachi"),
        PrayerLocation("peshawar", "Peshawar", 34.0151, 71.5249, "Asia/Karachi"),
        PrayerLocation("quetta", "Quetta", 30.1798, 66.9750, "Asia/Karachi"),
        PrayerLocation("multan", "Multan", 30.1575, 71.5249, "Asia/Karachi")
    )
    val default = all.first()
}

data class PrayerSettings(
    val locationId: String = PrayerLocations.default.id,
    val calculationMethod: CalculationMethod = CalculationMethod.KARACHI,
    val madhab: Madhab = Madhab.HANAFI,
    val fajrAdjustment: Int = 0,
    val dhuhrAdjustment: Int = 0,
    val asrAdjustment: Int = 0,
    val maghribAdjustment: Int = 0,
    val ishaAdjustment: Int = 0,
    val remindersEnabled: Boolean = false
) {
    val location: PrayerLocation
        get() = PrayerLocations.all.firstOrNull { it.id == locationId } ?: PrayerLocations.default

    fun adjustments() = PrayerAdjustments(
        fajr = fajrAdjustment,
        dhuhr = dhuhrAdjustment,
        asr = asrAdjustment,
        maghrib = maghribAdjustment,
        isha = ishaAdjustment
    )
}

object PrayerSettingsStore {
    private const val PREFS = "daybook_prayer_v1"

    fun load(context: Context): PrayerSettings {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val method = runCatching {
            CalculationMethod.valueOf(prefs.getString("method", CalculationMethod.KARACHI.name)!!)
        }.getOrDefault(CalculationMethod.KARACHI)
        val madhab = runCatching {
            Madhab.valueOf(prefs.getString("madhab", Madhab.HANAFI.name)!!)
        }.getOrDefault(Madhab.HANAFI)
        return PrayerSettings(
            locationId = prefs.getString("location", PrayerLocations.default.id) ?: PrayerLocations.default.id,
            calculationMethod = method,
            madhab = madhab,
            fajrAdjustment = prefs.getInt("adjust_fajr", 0),
            dhuhrAdjustment = prefs.getInt("adjust_dhuhr", 0),
            asrAdjustment = prefs.getInt("adjust_asr", 0),
            maghribAdjustment = prefs.getInt("adjust_maghrib", 0),
            ishaAdjustment = prefs.getInt("adjust_isha", 0),
            remindersEnabled = prefs.getBoolean("reminders_enabled", false)
        )
    }

    fun save(context: Context, settings: PrayerSettings): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("location", settings.location.id)
            .putString("method", settings.calculationMethod.name)
            .putString("madhab", settings.madhab.name)
            .putInt("adjust_fajr", settings.fajrAdjustment)
            .putInt("adjust_dhuhr", settings.dhuhrAdjustment)
            .putInt("adjust_asr", settings.asrAdjustment)
            .putInt("adjust_maghrib", settings.maghribAdjustment)
            .putInt("adjust_isha", settings.ishaAdjustment)
            .putBoolean("reminders_enabled", settings.remindersEnabled)
            .commit()
}
