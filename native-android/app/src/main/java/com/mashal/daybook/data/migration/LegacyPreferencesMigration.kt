package com.mashal.daybook.data.migration

import android.content.Context
import androidx.room.withTransaction
import com.mashal.daybook.database.CalendarEventEntity
import com.mashal.daybook.database.DaybookDatabase
import com.mashal.daybook.database.LegacyImportEntity
import com.mashal.daybook.database.TaskEntity
import com.mashal.daybook.settings.SettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Lossless migration boundary. Original preference XML is never modified.
 * Known task and planner collections are imported only when every row validates.
 * Unknown or invalid values remain available verbatim in legacy_imports.
 */
class LegacyPreferencesMigration(
    private val context: Context,
    private val database: DaybookDatabase,
    private val settings: SettingsRepository
) {
    suspend fun snapshot(): MigrationReport = withContext(Dispatchers.IO) {
        val directory = File(context.applicationInfo.dataDir, "shared_prefs")
        val files = directory.listFiles { file -> file.isFile && file.extension == "xml" }.orEmpty()
        val now = System.currentTimeMillis()
        val rows = files.flatMap { file ->
            val name = file.nameWithoutExtension
            context.getSharedPreferences(name, Context.MODE_PRIVATE).all.map { (key, value) ->
                LegacyImportEntity("$name:$key", name, key, encode(value), now)
            }
        }
        database.withTransaction { database.legacyImports().insertAll(rows) }

        val local = context.getSharedPreferences("daybook_local_data", Context.MODE_PRIVATE)
        val tasks = parseTasks(local.getString("tasks_v1", null), now)
        val events = parseEvents(local.getString("planner_events_v1", null), now)
        database.withTransaction {
            if (tasks != null) database.tasks().insertLegacy(tasks)
            if (events != null) database.events().insertLegacy(events)
        }

        val profile = context.getSharedPreferences("daybook_profile_v1", Context.MODE_PRIVATE)
        profile.getString("display_name", null)?.let { settings.setDisplayName(it) }
        if (profile.contains("dark_theme")) settings.setDarkTheme(profile.getBoolean("dark_theme", false))
        settings.markLegacyMigration("shared-preferences-snapshot-v1")

        MigrationReport(files.size, rows.size, database.legacyImports().count(),
            tasks?.size ?: 0, events?.size ?: 0, tasks != null, events != null)
    }

    private fun parseTasks(raw: String?, now: Long): List<TaskEntity>? {
        if (raw == null) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                val due = item.optString("dueDate").takeIf { it.isNotBlank() }?.let {
                    LocalDate.parse(it).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
                TaskEntity(
                    id = item.getString("id"),
                    title = item.getString("title").also { require(it.isNotBlank()) },
                    description = item.optString("notes"),
                    isCompleted = item.optBoolean("completed", false),
                    priority = "normal",
                    dueAt = due,
                    createdAt = now,
                    updatedAt = now
                )
            }
        }.getOrNull()
    }

    private fun parseEvents(raw: String?, now: Long): List<CalendarEventEntity>? {
        if (raw == null) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                val date = LocalDate.parse(item.getString("date"))
                val start = item.optString("startTime")
                val end = item.optString("endTime")
                val zone = ZoneId.systemDefault()
                val starts = if (start.isBlank()) date.atStartOfDay(zone).toInstant()
                    else date.atTime(LocalTime.parse(start)).atZone(zone).toInstant()
                val ends = if (start.isBlank()) date.plusDays(1).atStartOfDay(zone).toInstant()
                    else date.atTime(LocalTime.parse(end.ifBlank { start })).atZone(zone).toInstant()
                require(ends.isAfter(starts))
                CalendarEventEntity(
                    id = item.getString("id"),
                    title = item.getString("title").also { require(it.isNotBlank()) },
                    description = item.optString("details"),
                    startsAt = starts.toEpochMilli(),
                    endsAt = ends.toEpochMilli(),
                    timezone = zone.id,
                    reminderMinutes = item.optInt("reminderMinutes", -1).takeIf { it >= 0 },
                    createdAt = now,
                    updatedAt = now
                )
            }
        }.getOrNull()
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
    val storedEntries: Int,
    val importedTasks: Int,
    val importedEvents: Int,
    val taskCollectionValid: Boolean,
    val eventCollectionValid: Boolean
)
