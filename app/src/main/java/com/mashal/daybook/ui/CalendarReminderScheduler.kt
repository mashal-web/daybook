package com.mashal.daybook.ui

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.mashal.daybook.MainActivity
import com.mashal.daybook.notifications.DaybookNotifications
import java.time.ZoneId

private const val CALENDAR_CHANNEL_ID = "calendar_events"

internal object CalendarReminderScheduler {
    private const val PREFS = "daybook_calendar_reminders_v1"
    private const val KEY_SCHEDULED_IDS = "scheduled_event_ids"

    private fun scheduledIds(context: Context): MutableSet<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(KEY_SCHEDULED_IDS, emptySet()).orEmpty().toMutableSet()

    private fun saveScheduledIds(context: Context, ids: Set<String>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putStringSet(KEY_SCHEDULED_IDS, ids).apply()
    }

    fun schedule(context: Context, event: PlannerEvent) {
        cancel(context, event.id)
        val trigger = CalendarEventRules.reminderEpochMillis(event, ZoneId.systemDefault())
        if (trigger == null || trigger <= System.currentTimeMillis()) return

        val intent = Intent(context, CalendarReminderReceiver::class.java)
            .setData(Uri.parse("daybook://calendar-reminder/" + Uri.encode(event.id)))
            .putExtra("event_id", event.id)
            .putExtra("event_title", event.title)
            .putExtra("event_date", event.date)
            .putExtra("event_time", event.startTime)
        val pending = PendingIntent.getBroadcast(
            context, event.id.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger, pending)
        saveScheduledIds(context, scheduledIds(context).apply { add(event.id) })
    }

    fun cancel(context: Context, eventId: String) {
        val intent = Intent(context, CalendarReminderReceiver::class.java)
            .setData(Uri.parse("daybook://calendar-reminder/" + Uri.encode(eventId)))
        val pending = PendingIntent.getBroadcast(
            context, eventId.hashCode(), intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
            pending.cancel()
        }
        saveScheduledIds(context, scheduledIds(context).apply { remove(eventId) })
    }

    fun scheduleAll(context: Context, events: List<PlannerEvent>) {
        // Remove alarms from events deleted by backup restore or other bulk replacement.
        scheduledIds(context).toList().forEach { cancel(context, it) }
        events.forEach { schedule(context, it) }
    }
}

class CalendarReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("event_title") ?: return
        val date = intent.getStringExtra("event_date").orEmpty()
        val time = intent.getStringExtra("event_time").orEmpty()
        val whenText = if (time.isBlank()) date else "$date · $time"
        val id = intent.getStringExtra("event_id")?.hashCode() ?: title.hashCode()
        DaybookNotifications.post(context, DaybookNotifications.CHANNEL_CALENDAR, id,
            title, "Upcoming event · $whenText", "daybook://calendar-reminder")
    }
}
