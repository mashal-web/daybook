package com.mashal.daybook.notifications
import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.mashal.daybook.MainActivity
object DaybookNotifications {
 const val CHANNEL_TASKS="tasks"; const val CHANNEL_CALENDAR="calendar"; const val CHANNEL_PRAYER="prayer"; const val CHANNEL_FOCUS="focus"
 const val PREFS="daybook_notification_preferences"
 val channels=listOf(CHANNEL_TASKS,CHANNEL_CALENDAR,CHANNEL_PRAYER,CHANNEL_FOCUS)
 fun createChannels(context:Context) {
  if(Build.VERSION.SDK_INT<26)return
  context.getSystemService(NotificationManager::class.java).createNotificationChannels(listOf(
   NotificationChannel(CHANNEL_TASKS,"Task reminders",NotificationManager.IMPORTANCE_DEFAULT),
   NotificationChannel(CHANNEL_CALENDAR,"Timetable reminders",NotificationManager.IMPORTANCE_DEFAULT),
   NotificationChannel(CHANNEL_PRAYER,"Prayer reminders",NotificationManager.IMPORTANCE_DEFAULT),
   NotificationChannel(CHANNEL_FOCUS,"Focus sessions",NotificationManager.IMPORTANCE_LOW)))
 }
 fun isEnabled(context:Context,channel:String)=context.getSharedPreferences(PREFS,0).getBoolean("enabled_$channel",true)
 fun setEnabled(context:Context,channel:String,enabled:Boolean){context.getSharedPreferences(PREFS,0).edit().putBoolean("enabled_$channel",enabled).apply()}
 fun canPost(context:Context):Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled() &&
  (Build.VERSION.SDK_INT<33 || ContextCompat.checkSelfPermission(context,Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)
 fun post(context:Context,channel:String,id:Int,title:String,message:String,deepLink:String?=null) {
  if(!isEnabled(context,channel)||!canPost(context))return
  createChannels(context)
  val open=Intent(context,MainActivity::class.java).apply { addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP); deepLink?.let{data=android.net.Uri.parse(it)} }
  val content=PendingIntent.getActivity(context,id,open,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  val dismiss=PendingIntent.getBroadcast(context,id+100000,Intent(context,DismissNotificationReceiver::class.java).putExtra("notification_id",id),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
  val note=NotificationCompat.Builder(context,channel).setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle(title).setContentText(message).setContentIntent(content).addAction(android.R.drawable.ic_menu_close_clear_cancel,"Dismiss",dismiss).setAutoCancel(true).build()
  if (Build.VERSION.SDK_INT >= 33 &&
   ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
  ) return
  if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return
  runCatching{NotificationManagerCompat.from(context).notify(id,note)}
 }
}
class DismissNotificationReceiver:BroadcastReceiver(){override fun onReceive(context:Context,intent:Intent){val id=intent.getIntExtra("notification_id",-1);if(id>=0)NotificationManagerCompat.from(context).cancel(id)}}
