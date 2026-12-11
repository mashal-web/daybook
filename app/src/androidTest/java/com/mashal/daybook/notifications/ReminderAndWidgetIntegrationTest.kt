package com.mashal.daybook.notifications

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.mashal.daybook.database.TaskEntity

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import java.util.UUID
import org.junit.Test

class ReminderAndWidgetIntegrationTest {
    @Test
    fun taskAlarmCanBeScheduledAndCancelledWithoutExactAlarmAccess() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val task = TaskEntity("alarm-integration-test-" + UUID.randomUUID(), "Test due task",
            dueAt = System.currentTimeMillis() + 120_000L, createdAt = 1L, updatedAt = 1L)
        DaybookNotifications.setEnabled(context, DaybookNotifications.CHANNEL_TASKS, true)
        TaskReminderScheduler.scheduleAll(context, listOf(task))
        val intent = Intent(context, TaskReminderReceiver::class.java)
            .setData(Uri.parse("daybook://task-reminder/" + Uri.encode(task.id)))
        val scheduled = PendingIntent.getBroadcast(context, task.id.hashCode(), intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        assertNotNull(scheduled)
        TaskReminderScheduler.cancel(context, task.id)
        TaskReminderScheduler.markFired(context, task.id)
        TaskReminderScheduler.scheduleAll(context, listOf(task))
        val notRepeated = PendingIntent.getBroadcast(context, task.id.hashCode(), intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        assertNull(notRepeated)
        TaskReminderScheduler.scheduleAll(context, emptyList())
        val cancelled = PendingIntent.getBroadcast(context, task.id.hashCode(), intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
        assertNull(cancelled)
    }

    @Test
    fun glanceWidgetRefreshRequestDoesNotCrashWhenNoWidgetIsPinned() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        DaybookIntegration.refreshWidgets(context)
    }
}
