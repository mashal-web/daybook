package com.mashal.daybook
import android.app.Application
import com.mashal.daybook.core.DaybookContainer
import com.mashal.daybook.notifications.DaybookIntegration
import com.mashal.daybook.notifications.DaybookNotifications
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
class DaybookApplication : Application() {
 val container: DaybookContainer by lazy { DaybookContainer(this) }
 private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
 override fun onCreate() {
  super.onCreate()
  DaybookNotifications.createChannels(this)
  DaybookIntegration.scheduleReconciliation(this)
  scope.launch {
   if (container.settings.migrationVersion.first() != "shared-preferences-snapshot-v2") runCatching { container.legacyMigration.snapshot() }
   runCatching { DaybookIntegration.refreshWidgets(this@DaybookApplication) }
  }
 }
}
