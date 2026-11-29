package com.mashal.daybook.prayer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mashal.daybook.ui.CalendarReminderScheduler
import com.mashal.daybook.ui.PlannerStorage
import java.util.TimeZone

class PrayerTimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                var settings = PrayerSettingsStore.load(context)
                if (intent.action == Intent.ACTION_TIMEZONE_CHANGED && settings.locationId == "device") {
                    settings = settings.copy(customTimeZone = TimeZone.getDefault().id)
                    PrayerSettingsStore.save(context, settings)
                }
                PrayerReminderScheduler.schedule(context, settings)
                runCatching { CalendarReminderScheduler.scheduleAll(context, PlannerStorage.load(context)) }
            }
        }
    }
}
