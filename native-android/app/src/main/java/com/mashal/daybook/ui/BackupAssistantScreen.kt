package com.mashal.daybook.ui

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
        "daybook_calendar_reminders_v1"
    )
    private val v1Files = listOf("daybook_local_data", "daybook_personal_v1")
    private val v2Files = listOf("daybook_local_data", "daybook_personal_v1", "daybook_profile_v1")
    private val v3Files = listOf("daybook_local_data", "daybook_personal_v1", "daybook_profile_v1", "daybook_budget_v1")
    private val v4Files = listOf("daybook_local_data", "daybook_personal_v1", "daybook_profile_v1", "daybook_budget_v1", "daybook_prayer_v1")

    // Parent tables precede child tables on insert. Delete uses the reverse order.
    private val tableOrder = listOf(
        "tasks", "projects", "courses", "habits", "routines", "focus_sessions",
        "accounts", "categories", "savings_goals", "calendar_events", "assessments",
        "academic_records", "task_completion_history", "budget_transactions",
        "habit_completions", "study_sessions", "attendance_records", "sleep_records",
        "wellbeing_checkins", "water_intake", "legacy_imports"
    )

    private fun database(context: Context): SupportSQLiteDatabase =
        (context.applicationContext as DaybookApplication).container.database.openHelper.writableDatabase

    fun export(context: Context): String {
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
                            Cursor.FIELD_TYPE_BLOB -> error("Binary database fields are not supported in backup table $table.")
                        }
                    }
                    rows.put(row)
                }
            }
            tables.put(table, rows)
        }
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("createdAt", Instant.now().toString())
            .put("preferences", preferences)
            .put("database", tables)
            .toString(2)
    }

    private fun preferenceFiles(version: Int) = when (version) {
        1 -> v1Files
        2 -> v2Files
        3 -> v3Files
        4 -> v4Files
        else -> currentPreferenceFiles
    }

    private fun decodePreferences(root: JSONObject, version: Int): Map<String, Map<String, Any?>> {
        val all = root.getJSONObject("preferences")
        return preferenceFiles(version).associateWith { file ->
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

    private fun validateDatabase(db: SupportSQLiteDatabase, raw: JSONObject) {
        val data = raw.getJSONObject("database")
        tableOrder.forEach { table ->
            val rows = data.optJSONArray(table) ?: error("Backup is missing database table $table.")
            val expected = tableColumns(db, table)
            for (index in 0 until rows.length()) {
                val row = rows.getJSONObject(index)
                val actual = row.keys().asSequence().toSet()
                require(actual == expected) { "Invalid column set in table $table, row $index." }
                row.keys().forEach { key ->
                    val value = row.get(key)
                    require(value === JSONObject.NULL || value is String || value is Number || value is Boolean) {
                        "Unsupported value in table $table, column $key."
                    }
                }
            }
        }
    }

    private fun restoreDatabase(db: SupportSQLiteDatabase, raw: JSONObject) {
        val tables = raw.getJSONObject("database")
        db.beginTransaction()
        try {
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
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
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
            val taskRaw = local["tasks_v1"] as? String
            val eventsRaw = local["planner_events_v1"] as? String
            val focusRaw = personal["focus_history"] as? String
            (context.applicationContext as DaybookApplication).container.legacyMigration
                .validateLegacyBackupPayload(taskRaw, eventsRaw, focusRaw)
            Triple(taskRaw, eventsRaw, focusRaw)
        } else null
        val db = database(context)
        if (version >= 5) validateDatabase(db, root)
        // All JSON and schema validation happens before any local data is replaced.
        if (version >= 5) restoreDatabase(db, root)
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
                withContext(Dispatchers.IO) {
                    val raw = DaybookBackup.export(context)
                    context.contentResolver.openOutputStream(uri)?.use { it.write(raw.toByteArray(Charsets.UTF_8)) }
                        ?: error("Could not open the selected file.")
                }
            }.onSuccess { status = "Complete Daybook backup exported." }
                .onFailure { status = "Export failed: " + (it.message ?: "unknown error") }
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
                .onFailure { status = "Could not read backup: " + (it.message ?: "unknown error") }
        }
    }
    Column(Modifier.fillMaxSize().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Backup & restore", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Export or restore your local Daybook database and preferences. Nothing is uploaded automatically.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("On-device backup", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
                Text("Includes Room records, planner and budget preferences, profile, prayer settings and notification preferences. Restore replaces the included local records after validation.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { exportLauncher.launch("daybook-backup.json") }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.CloudUpload, contentDescription = null); Text("  Export complete backup")
                }
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/json", "*/*")) }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Outlined.CloudDownload, contentDescription = null); Text("  Choose backup to restore")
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
                pendingRestore = null
                scope.launch {
                    runCatching {
                        require(!raw.isNullOrBlank()) { "Backup file is empty." }
                        withContext(Dispatchers.IO) { DaybookBackup.restore(context, raw) }
                    }.onSuccess {
                        DaybookIntegration.requestReconciliation(context)
                        status = "Backup restored. Daybook is restarting its current screen."
                        (context as? Activity)?.recreate()
                    }.onFailure { status = "Restore failed: " + (it.message ?: "unknown error") }
                }
            }) { Text("Restore and replace") }
        },
        dismissButton = { TextButton(onClick = { showRestoreConfirm = false; pendingRestore = null }) { Text("Cancel") } }
    )
}
