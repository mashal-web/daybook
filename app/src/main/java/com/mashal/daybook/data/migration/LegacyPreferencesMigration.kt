package com.mashal.daybook.data.migration

import android.content.Context
import androidx.room.withTransaction
import com.mashal.daybook.database.CalendarEventEntity
import com.mashal.daybook.database.DaybookDatabase
import com.mashal.daybook.database.LegacyImportEntity
import com.mashal.daybook.database.FocusSessionEntity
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
 * Lossless migration boundary. Source preference XML is never modified.
 * Known task and planner records are imported only when each collection validates
 * completely. Unknown and malformed payloads remain preserved in legacy_imports.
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
        val snapshots = files.flatMap { file ->
            val name = file.nameWithoutExtension
            context.getSharedPreferences(name, Context.MODE_PRIVATE).all.map { (key, value) ->
                LegacyImportEntity("$name:$key", name, key, encode(value), now)
            }
        }
        database.withTransaction { database.legacyImports().insertAll(snapshots) }

        val local = context.getSharedPreferences("daybook_local_data", Context.MODE_PRIVATE)
        val tasks = parseTasks(local.getString("tasks_v1", null), now)
        val events = parseEvents(local.getString("planner_events_v1", null), now)
        val focus = parseFocusSessions(context.getSharedPreferences("daybook_personal_v1", Context.MODE_PRIVATE).getString("focus_history", null))
        database.withTransaction {
            if (tasks != null) database.tasks().insertLegacy(tasks)
            if (events != null) database.events().insertLegacy(events)
            focus?.forEach { database.focusSessions().insert(it) }
        }

        val profile = context.getSharedPreferences("daybook_profile_v1", Context.MODE_PRIVATE)
        profile.getString("display_name", null)?.let { settings.setDisplayName(it) }
        if (profile.contains("dark_theme")) settings.setDarkTheme(profile.getBoolean("dark_theme", false))
        settings.markLegacyMigration("shared-preferences-snapshot-v2")

        MigrationReport(
            sourceFiles = files.size,
            capturedEntries = snapshots.size,
            storedEntries = database.legacyImports().count(),
            importedTasks = tasks?.size ?: 0,
            importedEvents = events?.size ?: 0,
            taskCollectionValid = tasks != null,
            eventCollectionValid = events != null
        )
    }

    fun validateLegacyBackupPayload(tasksRaw: String?, eventsRaw: String?, focusRaw: String?) {
        val now = System.currentTimeMillis()
        requireNotNull(parseTasks(tasksRaw, now)) { "The backup contains invalid task data." }
        requireNotNull(parseEvents(eventsRaw, now)) { "The backup contains invalid planner data." }
        requireNotNull(parseFocusSessions(focusRaw)) { "The backup contains invalid focus history." }
    }

    suspend fun restoreLegacyBackup(tasksRaw: String?, eventsRaw: String?, focusRaw: String?) = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val tasks = requireNotNull(parseTasks(tasksRaw, now)) { "The backup contains invalid task data." }
        val events = requireNotNull(parseEvents(eventsRaw, now)) { "The backup contains invalid planner data." }
        val focus = requireNotNull(parseFocusSessions(focusRaw)) { "The backup contains invalid focus history." }
        database.withTransaction {
            database.tasks().deleteAll()
            database.events().deleteAll()
            database.focusSessions().deleteAll()
            database.tasks().insertLegacy(tasks)
            database.events().insertLegacy(events)
            focus.forEach { database.focusSessions().insert(it) }
        }
        snapshot()
    }

    private fun parseTasks(raw: String?, now: Long): List<TaskEntity>? {
        if (raw == null) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                val dueAt = item.optString("dueDate").takeIf { it.isNotBlank() }?.let {
                    LocalDate.parse(it).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                }
                TaskEntity(
                    id = item.getString("id"),
                    title = item.getString("title").also { require(it.isNotBlank()) },
                    description = item.optString("notes"),
                    isCompleted = item.optBoolean("completed", false),
                    priority = "normal",
                    dueAt = dueAt,
                    createdAt = now,
                    updatedAt = now
                )
            }
        }.getOrNull()
    }

    private fun parseFocusSessions(raw: String?): List<FocusSessionEntity>? {
        if (raw == null) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                val startedAt = item.getLong("startedAt")
                val durationSeconds = item.getInt("durationMinutes").also { require(it > 0) } * 60L
                FocusSessionEntity(
                    id = item.getString("id"), startedAt = startedAt,
                    endedAt = startedAt + durationSeconds * 1000L,
                    durationSeconds = durationSeconds, note = item.optString("label")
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
                val startText = item.optString("startTime")
                val endText = item.optString("endTime")
                val zone = ZoneId.systemDefault()
                val startTime = startText.takeIf { it.isNotBlank() }?.let(LocalTime::parse)
                val endTime = endText.takeIf { it.isNotBlank() }?.let(LocalTime::parse)
                val starts = (startTime?.let(date::atTime) ?: date.atStartOfDay()).atZone(zone).toInstant()
                val ends = when {
                    startTime == null -> date.plusDays(1).atStartOfDay(zone).toInstant()
                    endTime == null -> date.atTime(startTime.plusHours(1)).atZone(zone).toInstant()
                    else -> date.atTime(endTime).atZone(zone).toInstant()
                }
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
