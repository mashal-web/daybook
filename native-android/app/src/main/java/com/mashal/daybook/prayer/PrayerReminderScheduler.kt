package com.mashal.daybook.prayer

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.mashal.daybook.MainActivity
import com.mashal.daybook.notifications.DaybookIntegration\nimport com.mashal.daybook.notifications.DaybookNotifications\nimport com.mashal.daybook.ui.CalendarReminderScheduler
import com.mashal.daybook.ui.PlannerStorage
import com.mashal.daybook.R
import java.time.LocalDate
import java.time.ZoneId

object PrayerReminderScheduler {
    private const val CHANNEL_ID = "prayer_times"
    private val prayerIds = listOf(101, 102, 103, 104, 105)

    fun schedule(context: Context, settings: PrayerSettings, nowMillis: Long = System.currentTimeMillis()) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (!settings.remindersEnabled) {
            prayerIds.forEach { id ->
                pendingIntent(context, id).let(alarmManager::cancel)
            }
            return
        }

        val zone = ZoneId.of(settings.location.timeZone)
        val today = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        val upcoming = (0..1).flatMap { offset ->
            runCatching { PrayerCalculator.calculate(today.plusDays(offset.toLong()), settings) }
                .getOrDefault(emptyList())
        }.filterNot { it.isSunrise }
            .filter { it.epochMillis > nowMillis }
            .sortedBy { it.epochMillis }
            .take(prayerIds.size)

        upcoming.forEachIndexed { index, prayer ->
            val intent = Intent(context, PrayerAlarmReceiver::class.java)
                .putExtra("prayer_name", prayer.name)
                .putExtra("prayer_time", prayer.epochMillis)
            val pending = PendingIntent.getBroadcast(
                context, prayerIds[index], intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, prayer.epochMillis, pending)
        }
        for (index in upcoming.size until prayerIds.size) {
            pendingIntent(context, prayerIds[index]).let(alarmManager::cancel)
        }
    }

    private fun pendingIntent(context: Context, id: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            id,
            Intent(context, PrayerAlarmReceiver::class.java),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: PendingIntent.getBroadcast(
            context,
            id,
            Intent(context, PrayerAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun showNotification(context: Context, prayerName: String, prayerTime: Long) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Prayer reminders", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val openApp = PendingIntent.getActivity(
            context, 200,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val settings = PrayerSettingsStore.load(context)
        val time = PrayerCalculator.format(prayerTime, settings.location.timeZone)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("$prayerName prayer")
            .setContentText("It is time for $prayerName · $time")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        manager.notify(prayerName.hashCode(), notification)
    }
}

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val name = intent.getStringExtra("prayer_name") ?: return
        val time = intent.getLongExtra("prayer_time", 0L)
        if (time > 0L) PrayerReminderScheduler.showNotification(context, name, time)
        PrayerReminderScheduler.schedule(context, PrayerSettingsStore.load(context))
    }
}

class PrayerBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {\n            DaybookNotifications.createChannels(context)\n            DaybookIntegration.scheduleReconciliation(context)
            PrayerReminderScheduler.schedule(context, PrayerSettingsStore.load(context))
            runCatching { CalendarReminderScheduler.scheduleAll(context, PlannerStorage.load(context)) }
        }
    }
}
