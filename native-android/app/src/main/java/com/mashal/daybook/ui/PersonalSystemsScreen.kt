package com.mashal.daybook.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.util.UUID

private data class PersonalItem(val id: String, val name: String, val done: Boolean = false)
private data class PrayerEntry(val name: String, val time: String)

private object PersonalStorage {
    private const val PREFS = "daybook_personal_v1"
    fun get(context: Context, key: String): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(key, "") ?: ""
    fun put(context: Context, key: String, value: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(key, value).apply()
    }
    fun loadItems(context: Context, key: String): List<PersonalItem> = runCatching {
        val a = JSONArray(get(context, key))
        List(a.length()) { i ->
            val o = a.getJSONObject(i)
            PersonalItem(o.getString("id"), o.getString("name"), o.optBoolean("done"))
        }
    }.getOrDefault(emptyList())
    fun saveItems(context: Context, key: String, items: List<PersonalItem>) {
        val a = JSONArray()
        items.forEach { item -> a.put(JSONObject().apply {
            put("id", item.id); put("name", item.name); put("done", item.done)
        }) }
        put(context, key, a.toString())
    }
}

private enum class PersonalTab(val label: String) {
    Habits("Habits"), Routine("Routine"), Focus("Focus"), Sleep("Sleep"), Wellbeing("Wellbeing"), Prayer("Prayer")
}

@Composable
fun PersonalSystemsScreen() {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(PersonalTab.Habits) }
    val dateKey = LocalDate.now().toString()
    val habits = remember(dateKey) {
        val saved = PersonalStorage.loadItems(context, "habits")
        val checked = PersonalStorage.loadItems(context, "habits_$dateKey").associate { it.id to it.done }
        mutableStateListOf<PersonalItem>().apply {
            addAll(saved.map { it.copy(done = checked[it.id] ?: false) })
        }
    }
    val routine = remember { mutableStateListOf<PersonalItem>().apply { addAll(PersonalStorage.loadItems(context, "routine_$dateKey")) } }
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            if (tab == PersonalTab.Habits || tab == PersonalTab.Routine) {
                FloatingActionButton(onClick = { showAdd = true }) { Icon(Icons.Outlined.Add, contentDescription = "Add item") }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Personal systems", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Text("Build steady routines and look after your energy.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("personal-tabs"),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PersonalTab.entries.forEach { item ->
                    FilterChip(selected = tab == item, onClick = { tab = item }, label = { Text(item.label) })
                }
            }
            when (tab) {
                PersonalTab.Habits -> ItemTracker(
                    title = "Daily habits", subtitle = "Track the habits you choose to build.",
                    items = habits,
                    streaks = remember(dateKey, habits.map { it.id to it.done }) {
                        habits.associate { it.id to habitStreak(context, it.id, LocalDate.now()) }
                    }, onToggle = { changed ->
                        val i = habits.indexOfFirst { it.id == changed.id }
                        if (i >= 0) habits[i] = changed
                        PersonalStorage.saveItems(context, "habits_$dateKey", habits.toList())
                    }, onDelete = { item ->
                        habits.removeAll { it.id == item.id }
                        PersonalStorage.saveItems(context, "habits", habits.map { it.copy(done = false) })
                        PersonalStorage.saveItems(context, "habits_$dateKey", habits.toList())
                    }
                )
                PersonalTab.Routine -> ItemTracker(
                    title = "Today's routine", subtitle = dateKey,
                    items = routine, onToggle = { changed ->
                        val i = routine.indexOfFirst { it.id == changed.id }
                        if (i >= 0) routine[i] = changed
                        PersonalStorage.saveItems(context, "routine_$dateKey", routine.toList())
                    }, onDelete = { item -> routine.removeAll { it.id == item.id }; PersonalStorage.saveItems(context, "routine_$dateKey", routine.toList()) }
                )
                PersonalTab.Focus -> FocusPanel(context)
                PersonalTab.Sleep -> SleepPanel(context)
                PersonalTab.Wellbeing -> WellbeingPanel(context)
                PersonalTab.Prayer -> AutomaticPrayerPanel(Modifier.weight(1f))
            }
        }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(if (tab == PersonalTab.Habits) "Add a habit" else "Add routine item") },
            text = { OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        val item = PersonalItem(UUID.randomUUID().toString(), name.trim())
                        if (tab == PersonalTab.Habits) {
                            habits.add(item)
                            PersonalStorage.saveItems(context, "habits", habits.map { it.copy(done = false) })
                            PersonalStorage.saveItems(context, "habits_$dateKey", habits.toList())
                        } else {
                            routine.add(item); PersonalStorage.saveItems(context, "routine_$dateKey", routine.toList())
                        }
                    }
                    showAdd = false
                }, enabled = name.isNotBlank()) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ItemTracker(
    title: String,
    subtitle: String,
    items: List<PersonalItem>,
    streaks: Map<String, Int> = emptyMap(),
    onToggle: (PersonalItem) -> Unit,
    onDelete: (PersonalItem) -> Unit
) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("${items.count { it.done }} of ${items.size} completed", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
        if (items.isEmpty()) {
            Text("Nothing here yet. Use + to add your first item.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(items, key = { it.id }) { item ->
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            androidx.compose.material3.Checkbox(checked = item.done, onCheckedChange = { onToggle(item.copy(done = it)) })
                            Column(Modifier.padding(top = 5.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(item.name,
                                    color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                                if (streaks.containsKey(item.id)) Text(
                                    "Current streak: ${streaks[item.id]} days",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        TextButton(onClick = { onDelete(item) }) { Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete") }
                    }
                }
            }
        }
    }
}

private data class FocusSession(val id: String, val startedAt: Long, val durationMinutes: Int, val label: String)

private fun loadFocusSessions(context: Context): List<FocusSession> = runCatching {
    val array = JSONArray(PersonalStorage.get(context, "focus_history"))
    List(array.length()) { index ->
        val item = array.getJSONObject(index)
        FocusSession(
            id = item.getString("id"),
            startedAt = item.getLong("startedAt"),
            durationMinutes = item.getInt("durationMinutes"),
            label = item.optString("label")
        )
    }.sortedByDescending { it.startedAt }
}.getOrDefault(emptyList())

private fun saveFocusSession(context: Context, session: FocusSession) {
    val sessions = loadFocusSessions(context).toMutableList()
    sessions.add(session)
    val array = JSONArray()
    sessions.sortedByDescending { it.startedAt }.take(500).forEach { item ->
        array.put(JSONObject().apply {
            put("id", item.id)
            put("startedAt", item.startedAt)
            put("durationMinutes", item.durationMinutes)
            put("label", item.label)
        })
    }
    PersonalStorage.put(context, "focus_history", array.toString())
}

@Composable
private fun FocusPanel(context: Context) {
    val preferences = remember(context) {
        context.getSharedPreferences("daybook_personal_v1", Context.MODE_PRIVATE)
    }
    var duration by remember { mutableStateOf(25f) }
    var label by remember { mutableStateOf(preferences.getString("focus_active_label", "") ?: "") }
    var running by remember { mutableStateOf(preferences.getBoolean("focus_active_running", false)) }
    var deadline by remember { mutableStateOf(preferences.getLong("focus_active_deadline", 0L)) }
    var sessionStartedAt by remember { mutableStateOf(preferences.getLong("focus_active_started", 0L)) }
    var remaining by remember {
        mutableStateOf(
            if (running && deadline > 0L) ((deadline - System.currentTimeMillis() + 999L) / 1000L).toInt().coerceAtLeast(0)
            else preferences.getInt("focus_active_remaining", 0).coerceAtLeast(0)
        )
    }
    var dailyTarget by remember {
        mutableStateOf(PersonalStorage.get(context, "focus_daily_target").toFloatOrNull() ?: 60f)
    }
    var sessions by remember { mutableStateOf(loadFocusSessions(context)) }

    fun clearActiveSession() {
        preferences.edit()
            .remove("focus_active_deadline")
            .remove("focus_active_started")
            .remove("focus_active_label")
            .remove("focus_active_duration")
            .putBoolean("focus_active_running", false)
            .putInt("focus_active_remaining", 0)
            .apply()
        deadline = 0L
        sessionStartedAt = 0L
        remaining = 0
        running = false
    }

    LaunchedEffect(running, deadline) {
        while (running) {
            val secondsLeft = ((deadline - System.currentTimeMillis() + 999L) / 1000L).toInt()
            remaining = secondsLeft.coerceAtLeast(0)
            if (secondsLeft <= 0) {
                val started = sessionStartedAt
                val completedDuration = preferences.getInt("focus_active_duration", duration.toInt())
                val completedLabel = preferences.getString("focus_active_label", label).orEmpty()
                if (started > 0L) {
                    saveFocusSession(context, FocusSession(UUID.randomUUID().toString(), started, completedDuration, completedLabel))
                    sessions = loadFocusSessions(context)
                }
                clearActiveSession()
                break
            }
            delay(1000)
        }
    }

    val today = LocalDate.now()
    val zone = java.time.ZoneId.systemDefault()
    val todayMinutes = sessions.filter {
        java.time.Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() == today
    }.sumOf { it.durationMinutes }
    val weekMinutes = sessions.filter {
        val date = java.time.Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate()
        !date.isBefore(today.minusDays(6)) && !date.isAfter(today)
    }.sumOf { it.durationMinutes }
    val qualifyingDays = sessions.groupBy {
        java.time.Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate()
    }.filterValues { entries -> entries.sumOf { it.durationMinutes } >= dailyTarget.toInt() }.keys
    var streak = 0
    var cursor = if (today in qualifyingDays) today else today.minusDays(1)
    while (cursor in qualifyingDays) {
        streak++
        cursor = cursor.minusDays(1)
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Focus timer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Your timer is saved on this device and stays accurate if you leave the app.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = label,
            onValueChange = { label = it.take(60) },
            label = { Text("What are you working on? (optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            enabled = !running && remaining == 0
        )
        Text(
            if (remaining > 0) "%02d:%02d".format(remaining / 60, remaining % 60)
            else "%02d:00".format(duration.toInt()),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.primary
        )
        Text("Session length: ${duration.toInt()} minutes")
        Slider(value = duration, onValueChange = { duration = it }, valueRange = 5f..90f, enabled = !running && remaining == 0)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                if (remaining == 0) {
                    val now = System.currentTimeMillis()
                    val minutes = duration.toInt()
                    sessionStartedAt = now
                    remaining = minutes * 60
                    deadline = now + minutes * 60_000L
                    preferences.edit()
                        .putLong("focus_active_started", now)
                        .putLong("focus_active_deadline", deadline)
                        .putInt("focus_active_duration", minutes)
                        .putString("focus_active_label", label.trim())
                        .putBoolean("focus_active_running", true)
                        .putInt("focus_active_remaining", remaining)
                        .apply()
                } else {
                    deadline = System.currentTimeMillis() + remaining * 1000L
                    preferences.edit().putLong("focus_active_deadline", deadline)
                        .putBoolean("focus_active_running", true).apply()
                }
                running = true
            }, enabled = !running) { Text(if (remaining > 0) "Resume" else "Start") }
            if (running) {
                TextButton(onClick = {
                    remaining = ((deadline - System.currentTimeMillis() + 999L) / 1000L).toInt().coerceAtLeast(0)
                    running = false
                    preferences.edit().putBoolean("focus_active_running", false)
                        .putInt("focus_active_remaining", remaining).apply()
                }) { Text("Pause") }
            }
            TextButton(onClick = { clearActiveSession() }, enabled = remaining > 0 || running) { Text("Reset") }
        }

        Text("Your focus", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InsightCard("Today", "${todayMinutes / 60}h ${todayMinutes % 60}m")
            InsightCard("7 days", "${weekMinutes / 60}h ${weekMinutes % 60}m")
        }
        Text("Daily streak target: ${dailyTarget.toInt()} minutes")
        Slider(value = dailyTarget, onValueChange = { dailyTarget = it }, onValueChangeFinished = {
            PersonalStorage.put(context, "focus_daily_target", dailyTarget.toInt().toString())
        }, valueRange = 15f..240f, steps = 14)
        Text("Current streak: $streak ${if (streak == 1) "day" else "days"}",
            color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)

        Text("Session history", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        if (sessions.isEmpty()) {
            Text("Completed sessions will appear here. A session is recorded only when the timer reaches zero.",
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            sessions.take(20).forEach { session ->
                val date = java.time.Instant.ofEpochMilli(session.startedAt).atZone(zone)
                    .format(java.time.format.DateTimeFormatter.ofPattern("d MMM, h:mm a"))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(session.label.ifBlank { "Focus session" }, fontWeight = FontWeight.Medium)
                            Text(date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${session.durationMinutes} min", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}


private fun habitStreak(context: Context, habitId: String, today: LocalDate): Int {
    fun completed(date: LocalDate): Boolean =
        PersonalStorage.loadItems(context, "habits_$date").any { it.id == habitId && it.done }
    var cursor = if (completed(today)) today else today.minusDays(1)
    var count = 0
    while (count < 366 && completed(cursor)) {
        count++
        cursor = cursor.minusDays(1)
    }
    return count
}

private data class SleepLog(val date: String, val bedTime: String, val wakeTime: String, val minutes: Int)

private fun loadSleepLogs(context: Context): List<SleepLog> = runCatching {
    val array = JSONArray(PersonalStorage.get(context, "sleep_history"))
    List(array.length()) { index ->
        val item = array.getJSONObject(index)
        SleepLog(item.getString("date"), item.getString("bedTime"), item.getString("wakeTime"), item.getInt("minutes"))
    }.sortedByDescending { it.date }
}.getOrDefault(emptyList())

private fun saveSleepLog(context: Context, log: SleepLog) {
    val values = loadSleepLogs(context).filterNot { it.date == log.date }.toMutableList()
    values.add(log)
    val array = JSONArray()
    values.sortedByDescending { it.date }.take(365).forEach { item ->
        array.put(JSONObject().put("date", item.date).put("bedTime", item.bedTime)
            .put("wakeTime", item.wakeTime).put("minutes", item.minutes))
    }
    PersonalStorage.put(context, "sleep_history", array.toString())
}

@Composable
private fun SleepPanel(context: Context) {
    val today = LocalDate.now()
    var bedTime by remember(today) { mutableStateOf(PersonalStorage.get(context, "sleep_bed_$today")) }
    var wakeTime by remember(today) { mutableStateOf(PersonalStorage.get(context, "sleep_wake_$today")) }
    var target by remember { mutableStateOf(PersonalStorage.get(context, "sleep_target_hours").toFloatOrNull() ?: 8f) }
    var logs by remember { mutableStateOf(loadSleepLogs(context)) }
    val minutes = SleepCalculator.durationMinutes(bedTime, wakeTime)
    val week = logs.filter { runCatching { !LocalDate.parse(it.date).isBefore(today.minusDays(6)) && !LocalDate.parse(it.date).isAfter(today) }.getOrDefault(false) }
    val average = week.takeIf { it.isNotEmpty() }?.map { it.minutes }?.average()

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Sleep tracking", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Record your sleep and wake times manually. Daybook does not monitor you in the background.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(bedTime, { bedTime = it }, label = { Text("Bedtime (24-hour HH:MM)") },
            placeholder = { Text("22:00") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(wakeTime, { wakeTime = it }, label = { Text("Wake time (24-hour HH:MM)") },
            placeholder = { Text("06:00") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Text("Sleep goal: ${target.toInt()} hours")
        Slider(value = target, onValueChange = { target = it }, onValueChangeFinished = {
            PersonalStorage.put(context, "sleep_target_hours", target.toInt().toString())
        }, valueRange = 5f..12f, steps = 6)
        Text(minutes?.let { "Recorded duration: ${it / 60}h ${it % 60}m" } ?: "Enter valid bedtime and wake time.",
            color = if (minutes == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold)
        Button(enabled = minutes != null, onClick = {
            val record = SleepLog(today.toString(), bedTime.trim(), wakeTime.trim(), minutes!!)
            saveSleepLog(context, record)
            PersonalStorage.put(context, "sleep_bed_$today", record.bedTime)
            PersonalStorage.put(context, "sleep_wake_$today", record.wakeTime)
            logs = loadSleepLogs(context)
        }) { Text("Save today's sleep") }
        Text("Last 7 days", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(average?.let { "Average: ${(it / 60).toInt()}h ${(it.toInt() % 60)}m" } ?: "No sleep records for this week.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        logs.take(14).forEach { log ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(13.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(log.date, fontWeight = FontWeight.Medium)
                        Text("${log.bedTime} → ${log.wakeTime}", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("${log.minutes / 60}h ${log.minutes % 60}m", color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun WellbeingPanel(context: Context) {
    var mood by remember { mutableStateOf(PersonalStorage.get(context, "mood_${LocalDate.now()}").toFloatOrNull() ?: 3f) }
    var note by remember { mutableStateOf(PersonalStorage.get(context, "wellbeing_note_${LocalDate.now()}")) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Daily check-in", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("How are you feeling today? This stays private on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Mood: ${mood.toInt()} / 5")
        Slider(value = mood, onValueChange = { mood = it }, valueRange = 1f..5f, steps = 3)
        OutlinedTextField(note, { note = it }, label = { Text("Notes (optional)") }, minLines = 4, modifier = Modifier.fillMaxWidth())
        Button(onClick = {
            PersonalStorage.put(context, "mood_${LocalDate.now()}", mood.toInt().toString())
            PersonalStorage.put(context, "wellbeing_note_${LocalDate.now()}", note)
        }) { Text("Save check-in") }
    }
}

@Composable
private fun PrayerPanel(context: Context) {
    val names = listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha")
    var values by remember {
        mutableStateOf(names.associateWith { name -> PersonalStorage.get(context, "prayer_$name").ifBlank { "--:--" } })
    }
    var editing by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Prayer schedule", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text("Enter or adjust your local prayer times. Automatic location-based calculation is not enabled yet.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        names.forEach { name ->
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(name, fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = { editing = name }) { Text(values[name] ?: "--:--") }
                }
            }
        }
    }
    editing?.let { name ->
        var time by remember(name) { mutableStateOf(values[name] ?: "") }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("$name time") },
            text = { OutlinedTextField(time, { time = it }, label = { Text("24-hour time, e.g. 05:15") }, singleLine = true) },
            confirmButton = {
                Button(onClick = {
                    val valid = Regex("^([01]?[0-9]|2[0-3]):[0-5][0-9]$").matches(time.trim())
                    if (valid) {
                        values = values + (name to time.trim())
                        PersonalStorage.put(context, "prayer_$name", time.trim())
                        editing = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }
}


@Composable
fun InsightsScreen() {
    val context = LocalContext.current
    val today = LocalDate.now().toString()
    val habits = remember(today) {
        val saved = PersonalStorage.loadItems(context, "habits")
        val checked = PersonalStorage.loadItems(context, "habits_$today").associate { it.id to it.done }
        saved.map { it.copy(done = checked[it.id] ?: false) }
    }
    val routine = remember(today) { PersonalStorage.loadItems(context, "routine_$today") }
    val focusSessions = loadFocusSessions(context)
    val focusMinutes = focusSessions.sumOf { it.durationMinutes }
    val mood = PersonalStorage.get(context, "mood_$today").ifBlank { "Not recorded" }
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("Your insights", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("A snapshot of the information you have recorded in Daybook.",
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        InsightCard("Habits completed today", "${habits.count { it.done }} / ${habits.size}")
        InsightCard("Routine items completed", "${routine.count { it.done }} / ${routine.size}")
        InsightCard("Focus time recorded", "${focusMinutes / 60}h ${focusMinutes % 60}m")
        InsightCard("Completed focus sessions", focusSessions.size.toString())
        val sleepLogs = loadSleepLogs(context)
        val sleepToday = sleepLogs.firstOrNull { it.date == today }
        InsightCard("Sleep recorded today", sleepToday?.let { "${it.minutes / 60}h ${it.minutes % 60}m" } ?: "Not recorded")
        InsightCard("Today's mood", mood)
        Text("Insights are calculated from data stored on this device. Trends will appear as you build a history.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun InsightCard(label: String, value: String) {
    Card(shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontWeight = FontWeight.Medium)
            Text(value, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}
