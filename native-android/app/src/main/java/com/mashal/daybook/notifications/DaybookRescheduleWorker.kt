package com.mashal.daybook.notifications
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.mashal.daybook.DaybookApplication
import com.mashal.daybook.prayer.PrayerReminderScheduler
import com.mashal.daybook.prayer.PrayerSettingsStore
import com.mashal.daybook.ui.CalendarReminderScheduler
import com.mashal.daybook.ui.PlannerStorage
import com.mashal.daybook.widgets.DaybookHomeWidget
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.flow.first
class DaybookRescheduleWorker(c:Context,p:WorkerParameters):CoroutineWorker(c,p){
 override suspend fun doWork():Result=runCatching{
  val app=applicationContext.applicationContext as DaybookApplication
  TaskReminderScheduler.scheduleAll(applicationContext,app.container.database.tasks().observeAll().first())
  PrayerReminderScheduler.schedule(applicationContext,PrayerSettingsStore.load(applicationContext))
  CalendarReminderScheduler.scheduleAll(applicationContext,PlannerStorage.load(applicationContext))
  DaybookHomeWidget().updateAll(applicationContext)
  Result.success()
 }.getOrElse{Result.retry()}
}
