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
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

internal object CalendarReminderScheduler {
    private const val CHANNEL_ID = "calendar_events"

    fun schedule(context: Context, event: PlannerEvent) {
        cancel(context, event.id)
        val minutes = event.reminderMinutes ?: return
        if (minutes <= 0) return
        val date = runCatching { LocalDate.parse(event.date) }.getOrNull() ?: return
        val base = if (event.startTime.isBlank()) date.atTime(9, 0)
            else date.atTime(runCatching { LocalTime.parse(event.startTime) }.getOrNull() ?: return)
        val trigger = base.minusMinutes(minutes.toLong()).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (trigger <= System.currentTimeMillis()) return

        val intent = Intent(context, CalendarReminderReceiver::class.java)
            .setData(Uri.parse("daybook://calendar-reminder/\u0024{Uri.encode(event.id)}"))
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
    }

    fun cancel(context: Context, eventId: String) {
        val intent = Intent(context, CalendarReminderReceiver::class.java)
            .setData(Uri.parse("daybook://calendar-reminder/\u0024{Uri.encode(eventId)}"))
        val pending = PendingIntent.getBroadcast(
            context, eventId.hashCode(), intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
        pending.cancel()
    }

    fun scheduleAll(context: Context, events: List<PlannerEvent>) {
        events.forEach { schedule(context, it) }
    }
}

class CalendarReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("event_title") ?: return
        val date = intent.getStringExtra("event_date").orEmpty()
        val time = intent.getStringExtra("event_time").orEmpty()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Calendar reminders", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val openApp = PendingIntent.getActivity(
            context, 310, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val whenText = if (time.isBlank()) date else "$date · $time"
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle(title)
            .setContentText("Upcoming event · $whenText")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        manager.notify(intent.getStringExtra("event_id")?.hashCode() ?: title.hashCode(), notification)
    }
}
