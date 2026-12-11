package com.mashal.daybook.core

import android.content.Context
import androidx.room.Room
import com.mashal.daybook.database.DaybookDatabase
import com.mashal.daybook.data.migration.LegacyPreferencesMigration
import com.mashal.daybook.settings.SettingsRepository

/** Small manual DI container; avoids a service-locator dependency or reflection framework. */
class DaybookContainer(context: Context) {
    val database: DaybookDatabase = Room.databaseBuilder(
        context.applicationContext,
        DaybookDatabase::class.java,
        "daybook.db"
    ).addMigrations(DaybookDatabase.MIGRATION_1_2, DaybookDatabase.MIGRATION_2_3).build()

    val settings = SettingsRepository(context.applicationContext)
    val legacyMigration = LegacyPreferencesMigration(
        context.applicationContext,
        database,
        settings
    )
}
