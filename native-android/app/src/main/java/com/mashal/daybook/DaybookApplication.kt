package com.mashal.daybook

import android.app.Application
import com.mashal.daybook.core.DaybookContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class DaybookApplication : Application() {
    val container: DaybookContainer by lazy { DaybookContainer(this) }
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        applicationScope.launch {
            val migrated = container.settings.migrationVersion.first()
            if (migrated != "shared-preferences-snapshot-v1") {
                // Snapshot is idempotent and non-destructive. Failure leaves the source intact.
                runCatching { container.legacyMigration.snapshot() }
            }
        }
    }
}
