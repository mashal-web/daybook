package com.mashal.daybook.ui

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.ByteArrayOutputStream
import java.time.ZoneId

@Composable
internal fun CalendarExchangeControls(
    events: List<PlannerEvent>,
    enabled: Boolean,
    onImport: (List<PlannerEvent>) -> Boolean
) {
    val context = LocalContext.current
    var pendingImport by remember { mutableStateOf<CalendarIcsImport?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        if (uri != null) writeCalendar(context, uri, events)
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val content = readCalendar(context, uri)
                CalendarIcsCodec.import(content, ZoneId.systemDefault())
            }.onSuccess { pendingImport = it }
                .onFailure { Toast.makeText(context, it.message ?: "Could not read calendar file.", Toast.LENGTH_LONG).show() }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                enabled = enabled,
                modifier = Modifier.weight(1f),
                onClick = { importLauncher.launch(arrayOf("text/calendar", "application/ics", "text/plain", "application/octet-stream")) }
            ) { Text("Import .ics") }
            Button(
                enabled = enabled && events.isNotEmpty(),
                modifier = Modifier.weight(1f),
                onClick = { exportLauncher.launch("Daybook-calendar.ics") }
            ) { Text("Export .ics") }
        }
        Text(
            "Manual Google Calendar exchange: import or export an .ics file. No account access or automatic sync.",
            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    pendingImport?.let { result ->
        val conflictCount = result.events.sumOf { incoming -> CalendarEventRules.conflicts(incoming, events).size }
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Import calendar events?") },
            text = {
                Text(buildString {
                    append("${result.events.size} supported event(s) are ready to merge.")
                    if (result.skippedUnsupported > 0) append(" ${result.skippedUnsupported} recurring, multi-day or invalid event(s) will be skipped rather than flattened.")
                    if (conflictCount > 0) append(" ${conflictCount} overlap(s) with existing events were detected; review the affected dates after import.")
                    append(" Matching external event UIDs will be updated; unrelated Daybook events will remain unchanged.")
                })
            },
            confirmButton = {
                Button(enabled = result.events.isNotEmpty(), onClick = {
                    val saved = onImport(result.events)
                    Toast.makeText(context, if (saved) "Calendar import saved." else "Calendar import could not be saved.", Toast.LENGTH_LONG).show()
                    pendingImport = null
                }) { Text("Import") }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Cancel") } }
        )
    }
}

private fun writeCalendar(context: Context, uri: Uri, events: List<PlannerEvent>) {
    runCatching {
        val text = CalendarIcsCodec.export(events, ZoneId.systemDefault())
        val stream = context.contentResolver.openOutputStream(uri) ?: error("Could not open the selected file.")
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }.onSuccess {
        Toast.makeText(context, "Calendar exported as an iCalendar file.", Toast.LENGTH_LONG).show()
    }.onFailure {
        Toast.makeText(context, it.message ?: "Calendar export failed.", Toast.LENGTH_LONG).show()
    }
}

private fun readCalendar(context: Context, uri: Uri): String {
    val stream = context.contentResolver.openInputStream(uri) ?: error("Could not open the selected file.")
    val output = ByteArrayOutputStream()
    stream.use { input ->
        val buffer = ByteArray(8192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= 2 * 1024 * 1024) { "Calendar file is larger than 2 MB." }
            output.write(buffer, 0, count)
        }
    }
    return output.toString("UTF-8")
}
