package com.mashal.daybook.data.migration

import android.content.Context
import androidx.room.withTransaction
import com.mashal.daybook.database.DaybookDatabase
import com.mashal.daybook.database.LegacyImportEntity
import com.mashal.daybook.settings.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * First-stage, lossless migration boundary. It snapshots every existing SharedPreferences
 * entry into Room and leaves the original XML files untouched. Typed conversion is deliberately
 * separate: unknown/invalid legacy payloads must never be guessed or silently discarded.
 */
class LegacyPreferencesMigration(
    private val context: Context,
    private val database: DaybookDatabase,
    private val settings: SettingsRepository
) {
    suspend fun snapshot(): MigrationReport = withContext(Dispatchers.IO) {
        val prefsDirectory = File(context.applicationInfo.dataDir, "shared_prefs")
        val files = prefsDirectory.listFiles { file -> file.isFile && file.extension == "xml" }.orEmpty()
        val capturedAt = System.currentTimeMillis()
        val rows = files.flatMap { file ->
            val name = file.nameWithoutExtension
            context.getSharedPreferences(name, Context.MODE_PRIVATE).all.map { (key, value) ->
                LegacyImportEntity(
                    id = "$name:$key",
                    sourceFile = name,
                    sourceKey = key,
                    rawValueJson = encode(value),
                    capturedAt = capturedAt
                )
            }
        }
        database.withTransaction {
            database.legacyImports().insertAll(rows)
        }
        // Preserve existing profile settings while making them available through DataStore.
        val profile = context.getSharedPreferences("daybook_profile_v1", Context.MODE_PRIVATE)
        profile.getString("display_name", null)?.let { settings.setDisplayName(it) }
        if (profile.contains("dark_theme")) settings.setDarkTheme(profile.getBoolean("dark_theme", false))
        settings.markLegacyMigration("shared-preferences-snapshot-v1")
        MigrationReport(files.size, rows.size, database.legacyImports().count())
    }

    private fun encode(value: Any?): String = when (value) {
        null -> "null"
        is String -> JSONObject.quote(value)
        is Boolean, is Int, is Long, is Float, is Double -> value.toString()
        is Set<*> -> JSONArray(value.toList()).toString()
        else -> JSONObject.quote(value.toString())
    }
}

data class MigrationReport(
    val sourceFiles: Int,
    val capturedEntries: Int,
    val storedEntries: Int
)
