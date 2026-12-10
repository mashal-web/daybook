package com.mashal.daybook

import android.app.Application
import com.mashal.daybook.core.DaybookContainer\nimport com.mashal.daybook.notifications.DaybookIntegration\nimport com.mashal.daybook.notifications.DaybookNotifications
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DaybookApplication : Application() {
    val container: DaybookContainer by lazy { DaybookContainer(this) }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()\n        DaybookNotifications.createChannels(this)\n        DaybookIntegration.scheduleReconciliation(this)
        scope.launch {
            if (container.settings.migrationVersion.first() != "shared-preferences-snapshot-v2") {
                runCatching { container.legacyMigration.snapshot() }
            }
        }
    }
}
