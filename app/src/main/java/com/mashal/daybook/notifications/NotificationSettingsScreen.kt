package com.mashal.daybook.notifications
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
@Composable fun NotificationSettingsScreen(){
 val context=LocalContext.current
 val values=remember{mutableStateListOf(*DaybookNotifications.channels.map{it to DaybookNotifications.isEnabled(context,it)}.toTypedArray())}
 val request=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()){ }
 Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
  Text("Notification preferences",style=MaterialTheme.typography.headlineMedium)
  Text("Reminders use inexact alarms. Android or battery restrictions may delay delivery.",color=MaterialTheme.colorScheme.onSurfaceVariant)
  values.forEachIndexed{index,pair->Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Column(Modifier.weight(1f)){Text(pair.first.replaceFirstChar{it.uppercase()},style=MaterialTheme.typography.titleMedium);Text("Allow this notification category",color=MaterialTheme.colorScheme.onSurfaceVariant)};Switch(checked=pair.second,onCheckedChange={enabled->DaybookNotifications.setEnabled(context,pair.first,enabled);DaybookIntegration.requestReconciliation(context);values[index]=pair.first to enabled})}}
  if(Build.VERSION.SDK_INT>=33&&!DaybookNotifications.canPost(context))Button(onClick={request.launch(Manifest.permission.POST_NOTIFICATIONS)}){Text("Allow notifications")}
 }
}
