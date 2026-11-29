package com.mashal.daybook.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import java.util.UUID

private enum class CalendarViewMode { MONTH, WEEK, DAY }

internal object PlannerStorage {
    private const val PREFS = "daybook_local_data"
    private const val KEY_EVENTS = "planner_events_v1"

    fun load(context: Context): List<PlannerEvent> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_EVENTS, "[]") ?: "[]"
        val array = JSONArray(raw)
        return List(array.length()) { index ->
            val item = array.getJSONObject(index)
            PlannerEvent(
                item.getString("id"), item.getString("title"), item.getString("date"),
                item.optString("startTime"), item.optString("endTime"), item.optString("details"),
                item.optInt("reminderMinutes", -1).takeIf { it >= 0 },
                item.optString("externalUid").takeIf { it.isNotBlank() && it != "null" }
            )
        }
    }

    fun save(context: Context, events: List<PlannerEvent>) {
        val array = JSONArray()
        events.forEach { event ->
            array.put(JSONObject().apply {
                put("id", event.id); put("title", event.title); put("date", event.date)
                put("startTime", event.startTime); put("endTime", event.endTime)
                put("details", event.details); put("reminderMinutes", event.reminderMinutes ?: -1)
                put("externalUid", event.externalUid ?: JSONObject.NULL)
            })
        }
        check(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_EVENTS, array.toString()).commit()) { "Could not save calendar events." }
    }
}

@Composable
fun PlannerScreen() {
    val context = LocalContext.current
    val initialLoad = remember { runCatching { PlannerStorage.load(context) } }
    val events = remember { mutableStateListOf<PlannerEvent>().apply { initialLoad.getOrNull()?.let(::addAll) } }
    var storageError by remember { mutableStateOf(initialLoad.exceptionOrNull()?.message) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(selectedDate)) }
    var viewMode by remember { mutableStateOf(CalendarViewMode.MONTH) }
    var editingEvent by remember { mutableStateOf<PlannerEvent?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    fun persist(): Boolean {
        if (storageError != null) return false
        return runCatching { PlannerStorage.save(context, events.toList()) }
            .onFailure { storageError = it.message ?: "Calendar data could not be saved." }.isSuccess
    }

    val orderedEvents = events.sortedWith(compareBy<PlannerEvent> { it.date }.thenBy { it.startTime })
    val eventDates = remember(events.toList()) {
        events.mapNotNull { runCatching { LocalDate.parse(it.date) }.getOrNull() }.toSet()
    }
    val calendarDates = when (viewMode) {
        CalendarViewMode.MONTH -> CalendarDateUtils.monthGridDates(visibleMonth)
        CalendarViewMode.WEEK -> CalendarDateUtils.weekDates(selectedDate)
        CalendarViewMode.DAY -> emptyList()
    }
    val selectedEvents = orderedEvents.filter { it.date == selectedDate.toString() }
    val monthTitle = visibleMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))

    LaunchedEffect(Unit) { CalendarReminderScheduler.scheduleAll(context, initialLoad.getOrDefault(emptyList())) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (storageError == null) FloatingActionButton(onClick = { editingEvent = null; showEditor = true }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add event")
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Calendar", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Your schedule stays on this device and works offline.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            CalendarExchangeControls(
                events = orderedEvents,
                enabled = storageError == null
            ) { imported ->
                if (storageError != null) return@CalendarExchangeControls false
                val old = events.toList()
                val merged = old.toMutableList()
                imported.forEach { incoming ->
                    val matchIndex = incoming.externalUid?.let { uid ->
                        merged.indexOfFirst { it.externalUid == uid }
                    } ?: -1
                    if (matchIndex >= 0) {
                        val existing = merged[matchIndex]
                        merged[matchIndex] = existing.copy(
                            title = incoming.title, date = incoming.date,
                            startTime = incoming.startTime, endTime = incoming.endTime,
                            details = incoming.details
                        )
                    } else if (merged.none { it.id == incoming.id }) {
                        merged += incoming
                    }
                }
                events.clear()
                events.addAll(merged)
                if (persist()) {
                    CalendarReminderScheduler.scheduleAll(context, events.toList())
                    true
                } else {
                    events.clear()
                    events.addAll(old)
                    false
                }
            }
            if (storageError != null) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text("Calendar data is protected from overwrite.", fontWeight = FontWeight.SemiBold)
                        Text(storageError.orEmpty(), style = MaterialTheme.typography.bodySmall)
                        Text("Adding, editing and deleting are disabled. Restore a valid backup to recover.",
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CalendarViewMode.entries.forEach { mode ->
                    FilterChip(selected = viewMode == mode, onClick = { viewMode = mode },
                        label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) })
                }
            }
            if (viewMode != CalendarViewMode.DAY) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    IconButton(onClick = {
                        if (viewMode == CalendarViewMode.MONTH) {
                            visibleMonth = visibleMonth.minusMonths(1); selectedDate = visibleMonth.atDay(1)
                        } else selectedDate = selectedDate.minusWeeks(1)
                    }) { Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous period") }
                    Text(if (viewMode == CalendarViewMode.MONTH) monthTitle else {
                        val start = CalendarDateUtils.weekDates(selectedDate).first()
                        start.format(DateTimeFormatter.ofPattern("d MMM")) + " – " +
                            start.plusDays(6).format(DateTimeFormatter.ofPattern("d MMM yyyy"))
                    }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = {
                        if (viewMode == CalendarViewMode.MONTH) {
                            visibleMonth = visibleMonth.plusMonths(1); selectedDate = visibleMonth.atDay(1)
                        } else selectedDate = selectedDate.plusWeeks(1)
                    }) { Icon(Icons.Outlined.ChevronRight, contentDescription = "Next period") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    DayOfWeek.entries.forEach { day ->
                        Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault()).take(2),
                            Modifier.weight(1f), textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                LazyVerticalGrid(columns = GridCells.Fixed(7),
                    modifier = Modifier.fillMaxWidth().height(if (viewMode == CalendarViewMode.MONTH) 252.dp else 44.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp),
                    userScrollEnabled = false) {
                    items(calendarDates, key = { it.toString() }) { date ->
                        val selected = date == selectedDate
                        val inMonth = YearMonth.from(date) == visibleMonth
                        Column(Modifier.fillMaxWidth().height(39.dp), horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center) {
                            Surface(onClick = {
                                selectedDate = date
                                if (viewMode != CalendarViewMode.DAY) visibleMonth = YearMonth.from(date)
                            }, shape = CircleShape, modifier = Modifier.size(34.dp),
                                color = when {
                                    selected -> MaterialTheme.colorScheme.primary
                                    date == LocalDate.now() -> MaterialTheme.colorScheme.secondaryContainer
                                    else -> MaterialTheme.colorScheme.surface
                                }) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.labelMedium,
                                        color = when {
                                            selected -> MaterialTheme.colorScheme.onPrimary
                                            viewMode == CalendarViewMode.MONTH && !inMonth -> MaterialTheme.colorScheme.outline
                                            else -> MaterialTheme.colorScheme.onSurface
                                        })
                                }
                            }
                            if (date in eventDates) Box(Modifier.padding(top = 1.dp).size(4.dp)
                                .background(MaterialTheme.colorScheme.tertiary, CircleShape))
                            else Spacer(Modifier.height(5.dp))
                        }
                    }
                }
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween) {
                    IconButton(onClick = { selectedDate = selectedDate.minusDays(1) }) {
                        Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous day")
                    }
                    Text(selectedDate.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.getDefault())),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    IconButton(onClick = { selectedDate = selectedDate.plusDays(1) }) {
                        Icon(Icons.Outlined.ChevronRight, contentDescription = "Next day")
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Agenda", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = { selectedDate = LocalDate.now(); visibleMonth = YearMonth.now() }) { Text("Today") }
            }
            if (selectedEvents.isEmpty()) {
                Column(Modifier.fillMaxWidth().weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center) {
                    Text("No events on this day", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("Add a class, appointment, study session or personal event.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            } else {
                LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(selectedEvents, key = { it.id }) { event ->
                        Card(shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(event.title, fontWeight = FontWeight.SemiBold)
                                    val time = if (event.startTime.isBlank()) "All day" else if (event.endTime.isBlank())
                                        event.startTime else event.startTime + "–" + event.endTime
                                    Text(time, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    if (event.details.isNotBlank()) Text(event.details, style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(enabled = storageError == null, onClick = { editingEvent = event; showEditor = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit event")
                                }
                                IconButton(enabled = storageError == null, onClick = {
                                    val old = events.toList(); events.removeAll { it.id == event.id }
                                    if (!persist()) { events.clear(); events.addAll(old) } else CalendarReminderScheduler.cancel(context, event.id)
                                }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete event",
                                    tint = MaterialTheme.colorScheme.error) }
                                TextButton(onClick = {
                                    runCatching {
                                        val date = LocalDate.parse(event.date)
                                        val zone = java.time.ZoneId.systemDefault()
                                        val allDay = event.startTime.isBlank()
                                        val begin = if (allDay) date.atStartOfDay(zone).toInstant().toEpochMilli()
                                            else date.atTime(java.time.LocalTime.parse(event.startTime)).atZone(zone).toInstant().toEpochMilli()
                                        val end = if (allDay) date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                                            else date.atTime(java.time.LocalTime.parse(event.endTime)).atZone(zone).toInstant().toEpochMilli()
                                        val insert = Intent(Intent.ACTION_INSERT).setData(CalendarContract.Events.CONTENT_URI)
                                            .putExtra(CalendarContract.Events.TITLE, event.title)
                                            .putExtra(CalendarContract.Events.DESCRIPTION, event.details)
                                            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, begin)
                                            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end)
                                            .putExtra(CalendarContract.Events.ALL_DAY, allDay)
                                        context.startActivity(Intent.createChooser(insert, "Choose a calendar"))
                                    }.onFailure {
                                        Toast.makeText(context, "No compatible calendar app is available.", Toast.LENGTH_LONG).show()
                                    }
                                }) { Text("Export") }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        PlannerEventDialog(event = editingEvent, onDismiss = { showEditor = false },
            existingEvents = events.toList(),
            onSave = { title, date, start, end, details, reminderMinutes ->
                if (storageError == null) {
                    val old = events.toList()
                    val current = editingEvent
                    if (current == null) events.add(PlannerEvent(UUID.randomUUID().toString(), title, date, start, end, details, reminderMinutes))
                    else {
                        val index = events.indexOfFirst { it.id == current.id }
                        if (index >= 0) events[index] = current.copy(title = title, date = date, startTime = start, endTime = end, details = details, reminderMinutes = reminderMinutes)
                    }
                    if (persist()) {
                        selectedDate = LocalDate.parse(date); visibleMonth = YearMonth.from(selectedDate); showEditor = false
                        events.firstOrNull { it.id == (current?.id ?: events.lastOrNull()?.id) }?.let { CalendarReminderScheduler.schedule(context, it) }
                    } else { events.clear(); events.addAll(old) }
                }
            })
    }
}

@Composable
private fun PlannerEventDialog(event: PlannerEvent?, existingEvents: List<PlannerEvent>, onDismiss: () -> Unit,
    onSave: (String, String, String, String, String, Int?) -> Unit) {
    val context = LocalContext.current
    var title by remember(event?.id) { mutableStateOf(event?.title.orEmpty()) }
    var date by remember(event?.id) { mutableStateOf(event?.date ?: LocalDate.now().toString()) }
    var start by remember(event?.id) { mutableStateOf(event?.startTime.orEmpty()) }
    var end by remember(event?.id) { mutableStateOf(event?.endTime.orEmpty()) }
    var details by remember(event?.id) { mutableStateOf(event?.details.orEmpty()) }
    var reminder by remember(event?.id) { mutableIntStateOf(event?.reminderMinutes ?: 0) }
    var pendingReminder by remember { mutableIntStateOf(0) }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        reminder = if (granted) pendingReminder else 0
    }
    fun chooseReminder(minutes: Int) {
        if (minutes > 0 && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            pendingReminder = minutes
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else reminder = minutes
    }
    val candidate = runCatching { PlannerEvent(event?.id ?: "new", title, date, start, end, details, reminder.takeIf { it > 0 }) }.getOrNull()
    val conflicts = candidate?.let { CalendarEventRules.conflicts(it, existingEvents) }.orEmpty()
    val validDate = date.isNotBlank() && DaybookValidation.isValidOptionalDate(date)
    val validTimeRange = DaybookValidation.isValidTimeRange(start, end)
    AlertDialog(onDismissRequest = onDismiss, title = { Text(if (event == null) "Add event" else "Edit event") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text("Event title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(date, { date = it }, label = { Text("Date (YYYY-MM-DD)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth(), isError = date.isNotBlank() && !validDate)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(start, { start = it }, label = { Text("Start (HH:MM)") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(end, { end = it }, label = { Text("End (HH:MM)") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                if (!validTimeRange) Text("Enter both times as HH:MM, with the end after the start.",
                    color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = start.isBlank(), onClick = { start = ""; end = "" }, label = { Text("All day") })
                    FilterChip(selected = start.isNotBlank(), onClick = { if (start.isBlank()) { start = "09:00"; end = "10:00" } }, label = { Text("Timed") })
                }
                Text("Reminder", style = MaterialTheme.typography.labelLarge)
                listOf(0 to "None", 10 to "10 min", 30 to "30 min", 60 to "1 hour", 1440 to "1 day").forEach { (minutes, label) ->
                    FilterChip(selected = reminder == minutes, onClick = { chooseReminder(minutes) }, label = { Text(label) })
                }
                if (conflicts.isNotEmpty()) Text("This overlaps ${conflicts.joinToString { it.title }}. You can still save it.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(details, { details = it }, label = { Text("Notes (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = { Button(onClick = { onSave(title.trim(), date.trim(), start.trim(), end.trim(), details.trim(), reminder.takeIf { it > 0 }) },
            enabled = title.isNotBlank() && validDate && validTimeRange) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}
