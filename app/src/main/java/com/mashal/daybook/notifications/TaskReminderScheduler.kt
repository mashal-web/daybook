package com.mashal.daybook.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.room.withTransaction
import com.mashal.daybook.DaybookApplication
import com.mashal.daybook.MainActivity
import com.mashal.daybook.database.TaskCompletionEntity
import com.mashal.daybook.database.TaskEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID

object TaskReminderScheduler {
    private const val PREFS = "daybook_task_reminders"
    private const val IDS = "scheduled_ids"
    private const val FIRED_DATE = "fired_date"
    private const val FIRED_IDS = "fired_ids"

    fun markFired(context: Context, taskId: String) {
        val today = LocalDate.now().toString()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previous = if (prefs.getString(FIRED_DATE, null) == today)
            prefs.getStringSet(FIRED_IDS, emptySet()).orEmpty() else emptySet()
        prefs.edit().putString(FIRED_DATE, today).putStringSet(FIRED_IDS, previous + taskId).apply()
        prefs.edit().putStringSet(IDS, ids(context).apply { remove(taskId) }).apply()
    }

    private fun ids(context: Context): MutableSet<String> =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getStringSet(IDS, emptySet()).orEmpty().toMutableSet()

    fun cancel(context: Context, taskId: String) {
        val intent = Intent(context, TaskReminderReceiver::class.java)
            .setData(Uri.parse("daybook://task-reminder/" + Uri.encode(taskId)))
        val pending = PendingIntent.getBroadcast(
            context, taskId.hashCode(), intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
            pending.cancel()
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(IDS, ids(context).apply { remove(taskId) }).apply()
    }

    fun scheduleAll(context: Context, tasks: List<TaskEntity>) {
        ids(context).toList().forEach { cancel(context, it) }
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val scheduled = mutableSetOf<String>()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val fired = if (prefs.getString(FIRED_DATE, null) == today.toString())
            prefs.getStringSet(FIRED_IDS, emptySet()).orEmpty() else emptySet()
        if (DaybookNotifications.isEnabled(context, DaybookNotifications.CHANNEL_TASKS)) {
            val now = System.currentTimeMillis()
            tasks.filter { !it.isCompleted && it.dueAt != null }.forEach { task ->
                val dueDate = Instant.ofEpochMilli(task.dueAt!!).atZone(zone).toLocalDate()
                if (dueDate >= today && !(dueDate == today && task.id in fired)) {
                    val nineAm = dueDate.atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
                    val triggerAt = if (dueDate == today && nineAm <= now) now + 60_000L else nineAm
                    val intent = Intent(context, TaskReminderReceiver::class.java)
                        .setData(Uri.parse("daybook://task-reminder/" + Uri.encode(task.id)))
                        .putExtra("task_id", task.id)
                        .putExtra("task_title", task.title)
                    val pending = PendingIntent.getBroadcast(
                        context, task.id.hashCode(), intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    // Inexact idle-aware alarm: Android may defer it under Doze or battery restrictions.
                    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
                    scheduled += task.id
                }
            }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putStringSet(IDS, scheduled).apply()
    }
}

class TaskReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra("task_id") ?: return
        TaskReminderScheduler.markFired(context, taskId)
        if (!DaybookNotifications.isEnabled(context, DaybookNotifications.CHANNEL_TASKS) ||
            !DaybookNotifications.canPost(context)) return
        DaybookNotifications.createChannels(context)
        val title = intent.getStringExtra("task_title") ?: "Task due"
        val notificationId = taskId.hashCode()
        val open = PendingIntent.getActivity(
            context, notificationId,
            Intent(context, MainActivity::class.java)
                .setData(Uri.parse("daybook://task/$taskId"))
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val complete = PendingIntent.getBroadcast(
            context, notificationId + 500_000,
            Intent(context, CompleteTaskFromNotificationReceiver::class.java).putExtra("task_id", taskId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, DaybookNotifications.CHANNEL_TASKS)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Task reminder")
            .setContentText(title)
            .setContentIntent(open)
            .addAction(android.R.drawable.checkbox_on_background, "Complete", complete)
            .setAutoCancel(true)
            .build()
        if (android.os.Build.VERSION.SDK_INT >= 33 &&
            androidx.core.content.ContextCompat.checkSelfPermission(
                context, android.Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
        runCatching { NotificationManagerCompat.from(context).notify(notificationId, notification) }
    }
}

class CompleteTaskFromNotificationReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra("task_id") ?: return
        val result = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as DaybookApplication
                val database = app.container.database
                database.withTransaction {
                    val task = database.tasks().findById(taskId)
                    if (task != null && !task.isCompleted) {
                        val now = System.currentTimeMillis()
                        database.tasks().upsert(task.copy(isCompleted = true, updatedAt = now))
                        database.taskCompletionHistory().insert(
                            TaskCompletionEntity(UUID.randomUUID().toString(), taskId, now, true)
                        )
                    }
                }
                TaskReminderScheduler.cancel(context, taskId)
                NotificationManagerCompat.from(context).cancel(taskId.hashCode())
                DaybookIntegration.requestReconciliation(context)
            } finally {
                result.finish()
            }
        }
    }
}
