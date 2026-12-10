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
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        scope.launch {
            if (container.settings.migrationVersion.first() != "shared-preferences-snapshot-v2") {
                runCatching { container.legacyMigration.snapshot() }
            }
        }
    }
}
