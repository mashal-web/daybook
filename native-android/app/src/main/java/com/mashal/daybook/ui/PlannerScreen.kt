package com.mashal.daybook.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeParseException
import java.util.UUID

private data class PlannerEvent(
    val id: String,
    val title: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val details: String
)

private object PlannerStorage {
    private const val PREFS = "daybook_local_data"
    private const val KEY_EVENTS = "planner_events_v1"

    fun load(context: Context): List<PlannerEvent> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_EVENTS, "[]") ?: "[]"
        return runCatching {
            val array = JSONArray(raw)
            List(array.length()) { index ->
                val item = array.getJSONObject(index)
                PlannerEvent(
                    id = item.getString("id"),
                    title = item.getString("title"),
                    date = item.getString("date"),
                    startTime = item.optString("startTime"),
                    endTime = item.optString("endTime"),
                    details = item.optString("details")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun save(context: Context, events: List<PlannerEvent>) {
        val array = JSONArray()
        events.forEach { event ->
            array.put(JSONObject().apply {
                put("id", event.id)
                put("title", event.title)
                put("date", event.date)
                put("startTime", event.startTime)
                put("endTime", event.endTime)
                put("details", event.details)
            })
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_EVENTS, array.toString()).apply()
    }
}

@Composable
fun PlannerScreen() {
    val context = LocalContext.current
    val events = remember {
        mutableStateListOf<PlannerEvent>().apply { addAll(PlannerStorage.load(context)) }
    }
    var editingEvent by remember { mutableStateOf<PlannerEvent?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    fun persist() = PlannerStorage.save(context, events.toList())

    val orderedEvents = events.sortedWith(compareBy<PlannerEvent> { it.date }.thenBy { it.startTime })

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingEvent = null; showEditor = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add event")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Planner", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Your schedule, arranged around your life",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (orderedEvents.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Nothing on your calendar", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Add a class, appointment, study session or personal event.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(orderedEvents, key = { it.id }) { event ->
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(event.title, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        buildString {
                                            append(event.date)
                                            if (event.startTime.isNotBlank()) append(" · ${event.startTime}")
                                            if (event.endTime.isNotBlank()) append("–${event.endTime}")
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (event.details.isNotBlank()) {
                                        Text(event.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                IconButton(onClick = { editingEvent = event; showEditor = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit event")
                                }
                                IconButton(onClick = { events.removeAll { it.id == event.id }; persist() }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete event", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        PlannerEventDialog(
            event = editingEvent,
            onDismiss = { showEditor = false },
            onSave = { title, date, start, end, details ->
                val current = editingEvent
                if (current == null) {
                    events.add(PlannerEvent(UUID.randomUUID().toString(), title, date, start, end, details))
                } else {
                    val index = events.indexOfFirst { it.id == current.id }
                    if (index >= 0) events[index] = current.copy(title = title, date = date, startTime = start, endTime = end, details = details)
                }
                persist()
                showEditor = false
            }
        )
    }
}

@Composable
private fun PlannerEventDialog(
    event: PlannerEvent?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var title by remember(event?.id) { mutableStateOf(event?.title.orEmpty()) }
    var date by remember(event?.id) { mutableStateOf(event?.date ?: LocalDate.now().toString()) }
    var start by remember(event?.id) { mutableStateOf(event?.startTime.orEmpty()) }
    var end by remember(event?.id) { mutableStateOf(event?.endTime.orEmpty()) }
    var details by remember(event?.id) { mutableStateOf(event?.details.orEmpty()) }
    val validDate = date.isNotBlank() && DaybookValidation.isValidOptionalDate(date)
    val validTimeRange = DaybookValidation.isValidTimeRange(start, end)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (event == null) "Add to planner" else "Edit event") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Event title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth(), isError = date.isNotBlank() && !validDate)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(start, { start = it }, label = { Text("Start (HH:MM)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(end, { end = it }, label = { Text("End (HH:MM)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                if (!validTimeRange) Text("Enter both times as HH:MM, with the end after the start.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(details, { details = it }, label = { Text("Notes (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim(), date.trim(), start.trim(), end.trim(), details.trim()) },
                enabled = title.isNotBlank() && validDate && validTimeRange
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
