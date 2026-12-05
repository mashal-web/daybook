package com.mashal.daybook.settings

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.daybookDataStore by preferencesDataStore(name = "daybook_settings")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val darkTheme = booleanPreferencesKey("dark_theme")
        val displayName = stringPreferencesKey("display_name")
        val migrationVersion = stringPreferencesKey("legacy_migration_version")
    }

    val darkTheme: Flow<Boolean?> = context.daybookDataStore.data.map { it[Keys.darkTheme] }
    val displayName: Flow<String> = context.daybookDataStore.data.map { it[Keys.displayName].orEmpty() }
    val migrationVersion: Flow<String?> = context.daybookDataStore.data.map { it[Keys.migrationVersion] }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.daybookDataStore.edit { it[Keys.darkTheme] = enabled }
    }

    suspend fun setDisplayName(value: String) {
        context.daybookDataStore.edit { it[Keys.displayName] = value.trim() }
    }

    suspend fun markLegacyMigration(version: String) {
        context.daybookDataStore.edit { it[Keys.migrationVersion] = version }
    }
}
