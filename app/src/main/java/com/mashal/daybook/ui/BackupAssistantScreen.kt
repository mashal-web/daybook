package com.mashal.daybook.ui

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.mashal.daybook.DaybookApplication
import com.mashal.daybook.notifications.DaybookIntegration
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal object DaybookBackup {
    private const val FORMAT = "daybook-backup"
    private const val VERSION = 5
    private val currentPreferenceFiles = listOf(
        "daybook_local_data", "daybook_personal_v1", "daybook_profile_v1", "daybook_budget_v1",
        "daybook_prayer_v1", "daybook_notification_preferences", "daybook_task_reminders",
        "daybook_calendar_reminders_v1", "daybook_active_focus_v1"
    )
    private val legacyPreferenceFiles = mapOf(
        1 to listOf("daybook_local_data", "daybook_personal_v1"),
        2 to listOf("daybook_local_data", "daybook_personal_v1", "daybook_profile_v1"),
        3 to listOf("daybook_local_data", "daybook_personal_v1", "daybook_profile_v1", "daybook_budget_v1"),
        4 to listOf("daybook_local_data", "daybook_personal_v1", "daybook_profile_v1", "daybook_budget_v1", "daybook_prayer_v1")
    )
    // Parents precede children on insert; the reverse order is used for deletion.
    private val tableOrder = listOf(
        "tasks", "projects", "courses", "habits", "routines", "focus_sessions",
        "accounts", "categories", "savings_goals", "calendar_events", "assessments",
        "academic_records", "task_completion_history", "budget_transactions",
        "habit_completions", "study_sessions", "attendance_records", "sleep_records",
        "wellbeing_checkins", "water_intake", "legacy_imports"
    )

    private fun room(context: Context) =
        (context.applicationContext as DaybookApplication).container.database

    private fun database(context: Context): SupportSQLiteDatabase =
        room(context).openHelper.writableDatabase

    suspend fun export(context: Context): String = room(context).withTransaction {
        val preferences = JSONObject()
        currentPreferenceFiles.forEach { file ->
            val values = JSONObject()
            context.getSharedPreferences(file, Context.MODE_PRIVATE).all.forEach { (key, value) ->
                when (value) {
                    is String, is Boolean, is Int, is Long -> values.put(key, value)
                    is Float -> values.put(key, value.toDouble())
                    is Set<*> -> {
                        require(value.all { it is String }) { "Unsupported preference value in $file." }
                        values.put(key, JSONArray().apply { value.forEach { put(it as String) } })
                    }
                    else -> error("Unsupported preference value in $file.")
                }
            }
            preferences.put(file, values)
        }
        val db = database(context)
        val tables = JSONObject()
        tableOrder.forEach { table ->
            val rows = JSONArray()
            db.query("SELECT * FROM $table").use { cursor ->
                val columns = cursor.columnNames
                while (cursor.moveToNext()) {
                    val row = JSONObject()
                    columns.forEachIndexed { index, column ->
                        when (cursor.getType(index)) {
                            Cursor.FIELD_TYPE_NULL -> row.put(column, JSONObject.NULL)
                            Cursor.FIELD_TYPE_INTEGER -> row.put(column, cursor.getLong(index))
                            Cursor.FIELD_TYPE_FLOAT -> row.put(column, cursor.getDouble(index))
                            Cursor.FIELD_TYPE_STRING -> row.put(column, cursor.getString(index))
                            Cursor.FIELD_TYPE_BLOB -> error("Binary database fields are not supported in $table.")
                        }
                    }
                    rows.put(row)
                }
            }
            tables.put(table, rows)
        }
        JSONObject().put("format", FORMAT).put("version", VERSION)
            .put("createdAt", Instant.now().toString())
            .put("preferences", preferences).put("database", tables).toString(2)
    }

    private fun decodePreferences(root: JSONObject, version: Int): Map<String, Map<String, Any?>> {
        val all = root.getJSONObject("preferences")
        val files = legacyPreferenceFiles[version] ?: currentPreferenceFiles.filter { all.has(it) }
        require(all.has("daybook_local_data") && all.has("daybook_personal_v1")) {
            "Backup is missing required Daybook preference data."
        }
        return files.associateWith { file ->
            val values = all.optJSONObject(file) ?: error("Backup is missing the $file data section.")
            values.keys().asSequence().associateWith { key ->
                when (val value = values.get(key)) {
                    JSONObject.NULL -> null
                    is String, is Boolean, is Int, is Long -> value
                    is Double -> value.toFloat()
                    is JSONArray -> buildSet {
                        for (i in 0 until value.length()) add(value.getString(i))
                    }
                    else -> error("Unsupported value for $key in $file.")
                }
            }
        }
    }

    private fun tableColumns(db: SupportSQLiteDatabase, table: String): Set<String> {
        val columns = linkedSetOf<String>()
        db.query("PRAGMA table_info($table)").use { cursor ->
            val nameIndex = cursor.getColumnIndexOrThrow("name")
            while (cursor.moveToNext()) columns += cursor.getString(nameIndex)
        }
        require(columns.isNotEmpty()) { "Database table $table is not available in this app version." }
        return columns
    }

    private fun validateDatabase(db: SupportSQLiteDatabase, root: JSONObject) {
        val data = root.getJSONObject("database")
        require(data.keys().asSequence().all { it in tableOrder }) { "Backup contains an unknown database table." }
        tableOrder.forEach { table ->
            val rows = data.optJSONArray(table) ?: error("Backup is missing database table $table.")
            val expected = tableColumns(db, table)
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                require(row.keys().asSequence().toSet() == expected) {
                    "Invalid column set in table $table, row $index."
                }
                row.keys().forEach { key ->
                    val value = row.get(key)
                    require(value === JSONObject.NULL || value is String || value is Number || value is Boolean) {
                        "Unsupported value in table $table, column $key."
                    }
                }
            }
        }
    }

    private suspend fun restoreDatabase(context: Context, root: JSONObject) {
        val roomDb = room(context)
        roomDb.withTransaction {
            val db = roomDb.openHelper.writableDatabase
            val tables = root.getJSONObject("database")
            tableOrder.asReversed().forEach { table -> db.delete(table, null, null) }
            tableOrder.forEach { table ->
                val rows = tables.getJSONArray(table)
                for (index in 0 until rows.length()) {
                    val row = rows.getJSONObject(index)
                    val values = ContentValues()
                    row.keys().forEach { key ->
                        when (val value = row.get(key)) {
                            JSONObject.NULL -> values.putNull(key)
                            is String -> values.put(key, value)
                            is Boolean -> values.put(key, if (value) 1 else 0)
                            is Int -> values.put(key, value)
                            is Long -> values.put(key, value)
                            is Double -> values.put(key, value)
                            else -> error("Unsupported value in $table.$key")
                        }
                    }
                    check(db.insert(table, SQLiteDatabase.CONFLICT_ABORT, values) >= 0) {
                        "Could not restore row $index in table $table."
                    }
                }
            }
        }
    }

    suspend fun restore(context: Context, raw: String) {
        val root = JSONObject(raw)
        require(root.optString("format") == FORMAT) { "This file is not a Daybook backup." }
        val version = root.optInt("version", -1)
        require(version in 1..VERSION) { "This backup version is not supported." }
        val decodedPreferences = decodePreferences(root, version)
        val legacyPayload = if (version < 5) {
            val local = decodedPreferences["daybook_local_data"].orEmpty()
            val personal = decodedPreferences["daybook_personal_v1"].orEmpty()
            val tasksRaw = local["tasks_v1"] as? String
            val eventsRaw = local["planner_events_v1"] as? String
            val focusRaw = personal["focus_history"] as? String
            (context.applicationContext as DaybookApplication).container.legacyMigration
                .validateLegacyBackupPayload(tasksRaw, eventsRaw, focusRaw)
            Triple(tasksRaw, eventsRaw, focusRaw)
        } else null
        if (version >= 5) {
            validateDatabase(database(context), root)
            restoreDatabase(context, root)
        }
        // SQLite and SharedPreferences cannot share one cross-store transaction.
        decodedPreferences.forEach { (file, values) ->
            val editor = context.getSharedPreferences(file, Context.MODE_PRIVATE).edit().clear()
            values.forEach { (key, value) ->
                when (value) {
                    null -> editor.remove(key)
                    is String -> editor.putString(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Float -> editor.putFloat(key, value)
                    is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                }
            }
            check(editor.commit()) { "Could not restore preference store $file." }
        }
        legacyPayload?.let { (tasksRaw, eventsRaw, focusRaw) ->
            (context.applicationContext as DaybookApplication).container.legacyMigration
                .restoreLegacyBackup(tasksRaw, eventsRaw, focusRaw)
        }
    }
}

@Composable
fun BackupAssistantScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("Your data stays on this device unless you export a backup.") }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var pendingRestore by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                val json = withContext(Dispatchers.IO) { DaybookBackup.export(context) }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use {
                        it.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open the selected file.")
                }
            }.onSuccess { status = "Complete Daybook backup exported." }
                .onFailure { status = "Export failed: ${it.message ?: "unknown error"}" }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                        ?: error("Could not read the selected file.")
                }
            }.onSuccess { pendingRestore = it; showRestoreConfirm = true }
                .onFailure { status = "Could not read backup: ${it.message ?: "unknown error"}" }
        }
    }

    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Backup & restore", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Export or restore your local Daybook database and preferences. Nothing is uploaded automatically.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("On-device backup", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
                Text("Includes Room records, planner and budget preferences, profile, prayer settings and notification preferences. Restore replaces the included local records after validation.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { exportLauncher.launch("daybook-backup.json") }, modifier = Modifier.fillMaxWidth()) {
                    androidx.compose.material3.Icon(Icons.Outlined.CloudUpload, contentDescription = null); Text("  Export complete backup")
                }
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/json", "*/*")) },
                    modifier = Modifier.fillMaxWidth()) {
                    androidx.compose.material3.Icon(Icons.Outlined.CloudDownload, contentDescription = null); Text("  Choose backup to restore")
                }
                Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (showRestoreConfirm) AlertDialog(
        onDismissRequest = { showRestoreConfirm = false; pendingRestore = null },
        title = { Text("Replace Daybook data?") },
        text = { Text("This will replace the local records and settings included in the selected backup. Export your current data first if you may need it.") },
        confirmButton = {
            Button(onClick = {
                val raw = pendingRestore
                showRestoreConfirm = false
                scope.launch {
                    runCatching {
                        require(!raw.isNullOrBlank()) { "Backup file is empty." }
                        withContext(Dispatchers.IO) { DaybookBackup.restore(context, raw) }
                    }.onSuccess {
                        DaybookIntegration.requestReconciliation(context)
                        status = "Backup restored. Daybook is restarting its current screen."
                        (context as? Activity)?.recreate()
                    }.onFailure { status = "Restore failed: ${it.message ?: "unknown error"}" }
                    pendingRestore = null
                }
            }) { Text("Restore and replace") }
        },
        dismissButton = { TextButton(onClick = { showRestoreConfirm = false; pendingRestore = null }) { Text("Cancel") } }
    )
}