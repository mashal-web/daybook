package com.mashal.daybook.notifications
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.mashal.daybook.database.TaskEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
object TaskReminderScheduler {
 private const val PREFS="daybook_task_reminders";private const val IDS="scheduled_ids"
 private fun ids(c:Context)=c.getSharedPreferences(PREFS,0).getStringSet(IDS,emptySet()).orEmpty().toMutableSet()
 fun scheduleAll(c:Context,tasks:List<TaskEntity>){
  val alarms=c.getSystemService(Context.ALARM_SERVICE) as AlarmManager
  ids(c).forEach{ id->val p=PendingIntent.getBroadcast(c,id.hashCode(),Intent(c,TaskReminderReceiver::class.java).setData(Uri.parse("daybook://task-reminder/"+Uri.encode(id))),PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE);if(p!=null){alarms.cancel(p);p.cancel()} }
  val next=mutableSetOf<String>()
  if(DaybookNotifications.isEnabled(c,DaybookNotifications.CHANNEL_TASKS)) tasks.filter{!it.isCompleted&&it.dueAt!=null}.forEach{task->
   val now=System.currentTimeMillis()
   val zone=ZoneId.systemDefault()
   val dueDate=Instant.ofEpochMilli(task.dueAt!!).atZone(zone).toLocalDate()
   if(dueDate>=LocalDate.now(zone)) {
    val nineAm=dueDate.atTime(9,0).atZone(zone).toInstant().toEpochMilli()
    val triggerAt=if(dueDate==LocalDate.now(zone)&&nineAm<=now) now+60_000L else nineAm
    val i=Intent(c,TaskReminderReceiver::class.java).setData(Uri.parse("daybook://task-reminder/"+Uri.encode(task.id))).putExtra("task_id",task.id).putExtra("task_title",task.title)
   val p=PendingIntent.getBroadcast(c,task.id.hashCode(),i,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,triggerAt,p);next.add(task.id)
   }
  }
  c.getSharedPreferences(PREFS,0).edit().putStringSet(IDS,next).apply()
 }
}
class TaskReminderReceiver:BroadcastReceiver(){override fun onReceive(c:Context,i:Intent){val id=i.getStringExtra("task_id")?:return;DaybookNotifications.post(c,DaybookNotifications.CHANNEL_TASKS,id.hashCode(),"Task due",i.getStringExtra("task_title")?:"Task due","daybook://task/$id")}}
