package com.mashal.daybook.notifications
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import androidx.work.*
import androidx.glance.appwidget.updateAll
import com.mashal.daybook.widgets.TasksDaybookWidget
import com.mashal.daybook.widgets.TimetableDaybookWidget
import com.mashal.daybook.widgets.PrayerDaybookWidget
import com.mashal.daybook.widgets.FocusDaybookWidget
import com.mashal.daybook.widgets.ProgressDaybookWidget
import java.util.concurrent.TimeUnit
object DaybookIntegration {
 private const val WORK="daybook-reminder-widget-reconciliation"
 fun scheduleReconciliation(c:Context){val r=PeriodicWorkRequestBuilder<DaybookRescheduleWorker>(60,TimeUnit.MINUTES).setInitialDelay(2,TimeUnit.MINUTES).build();WorkManager.getInstance(c).enqueueUniquePeriodicWork(WORK,ExistingPeriodicWorkPolicy.UPDATE,r)}
 fun requestReconciliation(c:Context){
  val request=OneTimeWorkRequestBuilder<DaybookRescheduleWorker>().build()
  WorkManager.getInstance(c).enqueueUniqueWork("daybook-reminder-reconcile-now",ExistingWorkPolicy.REPLACE,request)
 }
 suspend fun refreshWidgets(c:Context){
  TasksDaybookWidget().updateAll(c)
  TimetableDaybookWidget().updateAll(c)
  PrayerDaybookWidget().updateAll(c)
  FocusDaybookWidget().updateAll(c)
  ProgressDaybookWidget().updateAll(c)
 }
 fun calendarInsertIntent(title:String,description:String,start:Long,end:Long)=Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI).apply{putExtra(CalendarContract.Events.TITLE,title);putExtra(CalendarContract.Events.DESCRIPTION,description);putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME,start);putExtra(CalendarContract.EXTRA_EVENT_END_TIME,end)}
 fun shareTextIntent(title:String,text:String)=Intent(Intent.ACTION_SEND).apply{type="text/plain";putExtra(Intent.EXTRA_SUBJECT,title);putExtra(Intent.EXTRA_TEXT,text)}
}
