package com.mashal.daybook.prayer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.mashal.daybook.notifications.DaybookIntegration
import com.mashal.daybook.ui.CalendarReminderScheduler
import com.mashal.daybook.ui.PlannerStorage

class PrayerTimeChangeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED -> {
                PrayerReminderScheduler.schedule(context, PrayerSettingsStore.load(context))
                DaybookIntegration.requestReconciliation(context)
                runCatching { CalendarReminderScheduler.scheduleAll(context, PlannerStorage.load(context)) }
            }
        }
    }
}
