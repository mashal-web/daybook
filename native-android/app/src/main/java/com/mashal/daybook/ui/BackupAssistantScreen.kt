package com.mashal.daybook.ui

import android.app.Activity
import android.content.Context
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import com.mashal.daybook.budget.BudgetCsv
import com.mashal.daybook.budget.BudgetStorage
import java.time.Instant

internal object DaybookBackup {
    private val preferenceFiles = listOf("daybook_local_data", "daybook_personal_v1", "daybook_profile_v1", "daybook_budget_v1", "daybook_prayer_v1")
    private val versionOnePreferenceFiles = listOf("daybook_local_data", "daybook_personal_v1")
    private val versionTwoPreferenceFiles = listOf("daybook_local_data", "daybook_personal_v1", "daybook_profile_v1")
    private val versionThreePreferenceFiles = listOf("daybook_local_data", "daybook_personal_v1", "daybook_profile_v1", "daybook_budget_v1")
    private const val FORMAT = "daybook-backup"
    private const val VERSION = 4

    fun export(context: Context): String {
        val root = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("createdAt", Instant.now().toString())
        val all = JSONObject()
        preferenceFiles.forEach { file ->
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
            all.put(file, values)
        }
        return root.put("preferences", all).toString(2)
    }

    fun restore(context: Context, raw: String) {
        val root = JSONObject(raw)
        require(root.optString("format") == FORMAT) { "This file is not a Daybook backup." }
        val backupVersion = root.optInt("version", -1)
        require(backupVersion >= 1 && backupVersion <= VERSION) { "This backup version is not supported." }
        val all = root.getJSONObject("preferences")
        val storesToRestore = when (backupVersion) {
            1 -> versionOnePreferenceFiles
            2 -> versionTwoPreferenceFiles
            3 -> versionThreePreferenceFiles
            else -> preferenceFiles
        }

        // Decode and validate every store before changing any local data.
        val decoded = storesToRestore.associateWith { file ->
            val values = all.optJSONObject(file)
                ?: error("Backup is missing the $file data section.")
            values.keys().asSequence().associateWith { key ->
                when (val value = values.get(key)) {
                    is String -> value
                    is Boolean -> value
                    is Int -> value
                    is Long -> value
                    is Double -> value.toFloat()
                    is JSONArray -> buildSet {
                        for (i in 0 until value.length()) add(value.getString(i))
                    }
                    else -> error("Unsupported value for $key in $file.")
                }
            }
        }

        // Keep a typed snapshot so a failed commit cannot leave a partially restored workspace.
        val preferences = storesToRestore.associateWith { file ->
            context.getSharedPreferences(file, Context.MODE_PRIVATE)
        }
        val before = preferences.mapValues { (_, store) -> store.all.toMap() }

        fun writeStore(file: String, values: Map<String, Any?>) {
            val editor = preferences.getValue(file).edit().clear()
            values.forEach { (key, value) ->
                when (value) {
                    is String -> editor.putString(key, value)
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Float -> editor.putFloat(key, value)
                    is Set<*> -> {
                        require(value.all { it is String }) { "Unsupported set value in $file." }
                        editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                    }
                    null -> editor.putString(key, null)
                    else -> error("Unsupported preference value in $file.")
                }
            }
            check(editor.commit()) { "Could not restore $file." }
        }

        try {
            decoded.forEach { (file, values) -> writeStore(file, values) }
        } catch (failure: Throwable) {
            // SharedPreferences spans multiple files, so roll back every touched file on failure.
            val rollbackFailures = mutableListOf<Throwable>()
            before.forEach { (file, values) ->
                runCatching { writeStore(file, values) }.onFailure(rollbackFailures::add)
            }
            rollbackFailures.forEach(failure::addSuppressed)
            throw failure
        }
    }
}

@Composable
fun BackupAssistantScreen() {
    val context = LocalContext.current
    val status = remember { mutableStateOf("Your data stays on this device unless you export a backup.") }
    val showRestoreConfirm = remember { mutableStateOf(false) }
    val pendingRestore = remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(DaybookBackup.export(context).toByteArray(Charsets.UTF_8))
                } ?: error("Could not open the selected file.")
            }.onSuccess {
                status.value = "Backup exported successfully."
            }.onFailure {
                status.value = "Backup export failed: ${it.message ?: "unknown error"}"
            }
        }
    }
    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val csv = BudgetCsv.export(
                    BudgetStorage.loadTransactions(context),
                    BudgetStorage.loadCategories(context),
                    BudgetStorage.loadAccounts(context)
                )
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(csv.toByteArray(Charsets.UTF_8))
                } ?: error("Could not open the selected CSV file.")
            }.onSuccess {
                status.value = "Budget CSV exported successfully."
            }.onFailure {
                status.value = "Budget CSV export failed: ${it.message ?: "unknown error"}"
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read the selected file.")
            }.onSuccess { raw ->
                pendingRestore.value = raw
                showRestoreConfirm.value = true
            }.onFailure {
                status.value = "Could not read backup: ${it.message ?: "unknown error"}"
            }
        }
    }

    Column(
        Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Backup & assistant", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Protect your records and review any assistant suggestions before they change your workspace.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)

        Card(shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    androidx.compose.material3.Icon(Icons.Outlined.Security, contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary)
                    Text("Manual backup", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                }
                Text("Export tasks, planner events, projects, semesters, courses, class timetables, attendance, assessments, habits, routines, focus sessions, sleep logs, wellbeing notes, prayer settings, budget transactions, categories, profile and theme preferences to a JSON file. Restore replaces the included Daybook records on this device.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = { exportLauncher.launch("daybook-backup.json") }, modifier = Modifier.fillMaxWidth()) {
                    androidx.compose.material3.Icon(Icons.Outlined.CloudUpload, contentDescription = null)
                    Text("  Export backup")
                }
                OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/json", "*/*")) },
                    modifier = Modifier.fillMaxWidth()) {
                    androidx.compose.material3.Icon(Icons.Outlined.CloudDownload, contentDescription = null)
                    Text("  Choose backup to restore")
                }
                OutlinedButton(onClick = { csvExportLauncher.launch("daybook-budget.csv") },
                    modifier = Modifier.fillMaxWidth()) {
                    Text("  Export budget transactions (CSV)")
                }
                Text(status.value, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Card(shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AI assistant", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                Text("Approval-first design", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                Text("The AI provider is not connected in this build. No requests are sent to an external service. When connected, suggestions will appear here for review; nothing will be added, edited or deleted until you approve it.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Assistant integration is pending provider setup and secure API configuration.",
                    style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    if (showRestoreConfirm.value) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm.value = false; pendingRestore.value = null },
            title = { Text("Replace Daybook data?") },
            text = { Text("Restoring this backup will replace the current Daybook records covered by the backup. Export your current data first if you may need it.") },
            confirmButton = {
                Button(onClick = {
                    val raw = pendingRestore.value
                    runCatching {
                        require(!raw.isNullOrBlank()) { "Backup file is empty." }
                        DaybookBackup.restore(context, raw)
                    }.onSuccess {
                        status.value = "Backup restored successfully."
                        (context as? Activity)?.recreate()
                    }.onFailure {
                        status.value = "Restore failed: ${it.message ?: "unknown error"}"
                    }
                    showRestoreConfirm.value = false
                    pendingRestore.value = null
                }) { Text("Restore and replace") }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm.value = false; pendingRestore.value = null }) { Text("Cancel") }
            }
        )
    }
}
