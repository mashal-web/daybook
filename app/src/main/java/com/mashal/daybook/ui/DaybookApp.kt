package com.mashal.daybook.ui

import android.content.Context
import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import com.mashal.daybook.notifications.NotificationSettingsScreen
import com.mashal.daybook.notifications.DaybookNotifications
import com.mashal.daybook.notifications.DaybookIntegration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mashal.daybook.DaybookApplication
import com.mashal.daybook.database.FocusSessionEntity
import com.mashal.daybook.ui.theme.DaybookTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect
import org.json.JSONArray
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

private val Ink = Color(0xFF080B18)
private val Navy = Color(0xFF10162B)
private val Panel = Color(0xFF171E35)
private val Raised = Color(0xFF202844)
private val Violet = Color(0xFF9B82FF)
private val VioletBright = Color(0xFFB7A5FF)
private val Muted = Color(0xFF9BA5C3)
private val Mint = Color(0xFF7EE0C2)
private val Coral = Color(0xFFFFA58B)

private data class Destination(val route: String, val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
private val destinations = listOf(
    Destination("home", "Home", Icons.Outlined.Home),
    Destination("explore", "Explore", Icons.Outlined.Explore),
    Destination("add", "Add", Icons.Outlined.Add),
    Destination("stats", "Stats", Icons.Outlined.Insights),
    Destination("profile", "Profile", Icons.Outlined.Person)
)
private data class DayItem(val title: String, val time: String, val kind: String, val done: Boolean = false)
private data class HubItem(val title: String, val detail: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val tint: Color, val action: () -> Unit)

@Composable
fun DaybookApp() {
    val nav = rememberNavController()
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val profile = remember { context.getSharedPreferences("daybook_profile_v1", Context.MODE_PRIVATE) }
    val systemDark = isSystemInDarkTheme()
    var themeMode by remember { mutableStateOf(profile.getString("theme_mode", if (profile.contains("dark_theme")) { if (profile.getBoolean("dark_theme", true)) "dark" else "light" } else "system") ?: "system") }
    val dark = when (themeMode) { "dark" -> true; "light" -> false; else -> systemDark }
    val current by nav.currentBackStackEntryAsState()
    val route = current?.destination?.route ?: "home"

    LaunchedEffect(Unit) {
        val uri = (context as? Activity)?.intent?.data
        when (uri?.host) {
            "task", "task-reminder" -> nav.navigate("tasks")
            "calendar-reminder" -> nav.navigate("planner")
            "focus" -> nav.navigate("focus")
            "prayer" -> nav.navigate("personal/prayer")
        }
    }

    DaybookTheme(darkTheme = dark) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(
                    containerColor = Color(0xFF10162A),
                    tonalElevation = 0.dp,
                    modifier = Modifier.border(1.dp, Color.White.copy(alpha = .06f))
                ) {
                    destinations.forEach { item ->
                        val selected = route == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                nav.navigate(item.route) {
                                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                if (item.route == "add") {
                                    Box(Modifier.size(46.dp).shadow(10.dp, CircleShape).clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(VioletBright, Color(0xFF7655E8)))),
                                        contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Add, "Add", tint = Color.White, modifier = Modifier.size(26.dp))
                                    }
                                } else Icon(item.icon, item.label, tint = if (selected) VioletBright else Muted)
                            },
                            label = { Text(item.label, fontSize = 10.sp, color = if (selected) VioletBright else Muted) },
                            colors = NavigationBarItemDefaults.colors(indicatorColor = Violet.copy(alpha = .14f))
                        )
                    }
                }
            }
        ) { padding ->
            NavHost(nav, "home", Modifier.fillMaxSize().padding(padding)) {
                composable("home") {
                    HomeDashboard(
                        onNotifications = { nav.navigate("notifications") },
                        onAdd = { nav.navigate("add") },
                        onTasks = { nav.navigate("tasks") },
                        onPlanner = { nav.navigate("planner") },
                        onFocus = { nav.navigate("focus") },
                        onExplore = { nav.navigate("explore") },
                        onStats = { nav.navigate("stats") },
                        onProfile = { nav.navigate("profile") }
                    )
                }
                composable("explore") {
                    ExploreHub(
                        { nav.navigate("planner") }, { nav.navigate("tasks") },
                        { nav.navigate("focus") }, { nav.navigate("personal") }
                    )
                }
                composable("add") {
                    AddHub(
                        { nav.navigate("tasks") }, { nav.navigate("planner") },
                        { nav.navigate("personal") }, { nav.navigate("personal") },
                        { nav.navigate("budget") }, { nav.navigate("budget") },
                        { nav.navigate("focus") }
                    )
                }
                composable("stats") { StatsScreen({ nav.navigate("budget") }, { nav.navigate("tasks") }) }
                composable("profile") {
                    ProfileHub(
                        profile.getString("display_name", "").orEmpty(), when (themeMode) { "system" -> "System default"; "dark" -> "Dark"; else -> "Light" },
                        {
                            themeMode = when (themeMode) { "system" -> "dark"; "dark" -> "light"; else -> "system" }
                            profile.edit().putString("theme_mode", themeMode).apply()
                        },
                        { nav.navigate("personal") }, { nav.navigate("backup") },
                        { nav.navigate("workspace") }, { nav.navigate("notifications") },
                        { name -> profile.edit().putString("display_name", name).apply() }
                    )
                }
                composable("planner") { PlannerScreen() }
                composable("tasks") { TasksScreen() }
                composable("workspace") { WorkspaceScreen() }
                composable("personal") { PersonalSystemsScreen() }
                composable("personal/{tab}") { entry -> PersonalSystemsScreen(entry.arguments?.getString("tab") ?: "habits") }
                composable("budget") { BudgetScreen(Modifier.fillMaxSize()) }
                composable("backup") { BackupAssistantScreen() }
                composable("notifications") { NotificationSettingsScreen() }
                composable("focus") { FocusSessionScreen { nav.popBackStack() } }
            }
        }
    }

}

@Composable
private fun HomeDashboard(
    onNotifications: () -> Unit, onAdd: () -> Unit, onTasks: () -> Unit,
    onPlanner: () -> Unit, onFocus: () -> Unit, onExplore: () -> Unit,
    onStats: () -> Unit, onProfile: () -> Unit
) {
    val context = LocalContext.current
    val profile = remember { context.getSharedPreferences("daybook_profile_v1", Context.MODE_PRIVATE) }
    val data = remember { context.getSharedPreferences("daybook_local_data", Context.MODE_PRIVATE) }
    var displayName by remember { mutableStateOf(profile.getString("display_name", "").orEmpty()) }
    var tasks by remember { mutableStateOf(loadTaskSnapshot(context)) }
    var events by remember { mutableStateOf(loadEventSnapshot(context)) }
    DisposableEffect(data, profile) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "tasks_v1") tasks = loadTaskSnapshot(context)
            if (key == "planner_events_v1") events = loadEventSnapshot(context)
            if (key == "display_name") displayName = profile.getString("display_name", "").orEmpty()
        }
        data.registerOnSharedPreferenceChangeListener(listener)
        profile.registerOnSharedPreferenceChangeListener(listener)
        onDispose {
            data.unregisterOnSharedPreferenceChangeListener(listener)
            profile.unregisterOnSharedPreferenceChangeListener(listener)
        }
    }
    val firstName = displayName.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Welcome back"
    }
    val completed = tasks.count { it.second }
    val today = LocalDate.now()
    val zone = remember { java.time.ZoneId.systemDefault() }
    val dayStart = remember(today, zone) { today.atStartOfDay(zone).toInstant().toEpochMilli() }
    val dayEnd = remember(today, zone) { today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() }
    val focusMinutes by produceState(0L, dayStart, dayEnd) {
        val db = (context.applicationContext as DaybookApplication).container.database
        db.focusSessions().observeTotalDurationInRange(dayStart, dayEnd).collect { seconds ->
            value = seconds / 60
        }
    }
    val timeline = remember(tasks, events) {
        events.map { DayItem(it.first, if (it.second.isBlank()) "All day" else it.second, "Event") } +
            tasks.map { DayItem(it.first, "Task", "Task", it.second) }
    }
    val progress = if (tasks.isEmpty()) 0f else completed.toFloat() / tasks.size.toFloat()
    val animated by animateFloatAsState(progress, label = "task-progress")

    LazyColumn(
        Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Ink, Navy, Ink))),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(21.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Violet, Color(0xFF443B85)))),
                    contentAlignment = Alignment.Center) {
                    Text(if (firstName.isBlank()) "D" else firstName.take(1).uppercase(), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(greeting, color = Muted, fontSize = 11.sp)
                    Text(if (firstName.isBlank()) "Your day, in focus" else firstName, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = onNotifications) { Icon(Icons.Outlined.NotificationsNone, "Notifications", tint = Color.White) }
                IconButton(onClick = onProfile) { Icon(Icons.Outlined.AccountCircle, "Profile", tint = Muted) }
            }
        }
        item { HeroCard(firstName, onFocus) }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Focus time", if (focusMinutes == 0L) "—" else formatMinutes(focusMinutes), "Today", Icons.Outlined.Timer, VioletBright, Modifier.weight(1f))
                MetricCard("Tasks done", completed.toString() + "/" + tasks.size, "Completed", Icons.Outlined.TaskAlt, Mint, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Events", events.size.toString(), "Scheduled today", Icons.Outlined.Event, Coral, Modifier.weight(1f))
                MetricCard("Open tasks", (tasks.size - completed).toString(), "Still to do", Icons.Outlined.Checklist, Color(0xFF8FC7FF), Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Today's plan", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)), color = Muted, fontSize = 11.sp)
                }
                TextButton(onClick = onPlanner) { Text("See calendar", color = VioletBright) }
            }
            if (timeline.isEmpty()) {
                EmptyPanel("Your timeline is clear", "Add a class, event or task to shape today.", Icons.Outlined.CalendarMonth, onPlanner)
            } else {
                Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(22.dp)).background(Panel).padding(15.dp),
                    verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    timeline.take(7).forEachIndexed { index, item -> TimelineItem(item, index == timeline.take(7).lastIndex) }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Daily goal", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("Based on your saved tasks", color = Muted, fontSize = 11.sp)
                }
                TextButton(onClick = onStats) { Text("Details", color = VioletBright) }
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Panel).padding(18.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                ProgressRing(animated, if (tasks.isEmpty()) "—" else (progress * 100).toInt().toString() + "%", Modifier.size(88.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (tasks.isEmpty()) "No task goal yet" else completed.toString() + " of " + tasks.size + " tasks complete",
                        color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(if (tasks.isEmpty()) "Create tasks to see real completion progress." else "Keep moving at your own pace.",
                        color = Muted, fontSize = 11.sp)
                }
            }
        }
        item {
            Text("Recommended for you", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            LazyRow(Modifier.padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(11.dp)) {
                item { RecommendationCard("Focus sprint", "A quiet block for one priority", Icons.Outlined.Bolt, VioletBright, onFocus) }
                item { RecommendationCard("Plan your week", "Put important time on the calendar", Icons.Outlined.CalendarMonth, Mint, onPlanner) }
                item { RecommendationCard("Clear your tasks", "Review what's still open", Icons.Outlined.TaskAlt, Coral, onTasks) }
                item { RecommendationCard("Explore tools", "Find a better way to work", Icons.Outlined.AutoAwesome, Color(0xFF8FC7FF), onExplore) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onTasks, modifier = Modifier.weight(1f), colors = ButtonDefaults.outlinedButtonColors(contentColor = VioletBright)) {
                    Icon(Icons.Outlined.Checklist, null); Spacer(Modifier.width(6.dp)); Text("Tasks")
                }
                Button(onClick = onAdd, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7658E8))) {
                    Icon(Icons.Outlined.Add, null); Spacer(Modifier.width(6.dp)); Text("Add new")
                }
            }
        }
    }
}

private fun loadTaskSnapshot(context: Context): List<Pair<String, Boolean>> = runCatching {
    val raw = context.getSharedPreferences("daybook_local_data", Context.MODE_PRIVATE).getString("tasks_v1", "[]") ?: "[]"
    val json = JSONArray(raw)
    List(json.length()) { i -> json.getJSONObject(i).optString("title", "Untitled task") to json.getJSONObject(i).optBoolean("completed", false) }
}.getOrDefault(emptyList())

private fun loadEventSnapshot(context: Context): List<Pair<String, String>> = runCatching {
    val raw = context.getSharedPreferences("daybook_local_data", Context.MODE_PRIVATE).getString("planner_events_v1", "[]") ?: "[]"
    val json = JSONArray(raw)
    val today = LocalDate.now().toString()
    buildList {
        for (i in 0 until json.length()) {
            val item = json.getJSONObject(i)
            if (item.optString("date") == today) add(item.optString("title", "Untitled event") to item.optString("startTime"))
        }
    }
}.getOrDefault(emptyList())

private fun formatMinutes(minutes: Long): String =
    if (minutes >= 60) (minutes / 60).toString() + "h " + (minutes % 60) + "m" else minutes.toString() + "m"

@Composable
private fun HeroCard(name: String, onFocus: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(214.dp).clip(RoundedCornerShape(28.dp))
        .background(Brush.linearGradient(listOf(Color(0xFF30265F), Color(0xFF5B45A9), Color(0xFF29214D))))) {
        Canvas(Modifier.fillMaxSize()) {
            val center = androidx.compose.ui.geometry.Offset(size.width * .84f, size.height * .48f)
            drawCircle(Color(0xFFB9A8FF).copy(alpha = .08f), size.minDimension * .43f, center)
            drawCircle(Color(0xFFB9A8FF).copy(alpha = .12f), size.minDimension * .32f, center, style = Stroke(2.dp.toPx()))
            drawCircle(Color(0xFFB9A8FF).copy(alpha = .24f), size.minDimension * .22f, center, style = Stroke(1.5.dp.toPx()))
            drawCircle(Color(0xFFDFD5FF).copy(alpha = .7f), 4.dp.toPx(), center)
        }
        Column(Modifier.fillMaxWidth(.74f).align(Alignment.CenterStart).padding(20.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
            Surface(color = Color.White.copy(alpha = .12f), shape = CircleShape) {
                Text("YOUR DAYBOOK", Modifier.padding(horizontal = 11.dp, vertical = 6.dp), color = Color(0xFFD8CEFF),
                    fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            }
            Text("Make room for\nwhat matters.", color = Color.White, fontSize = 26.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
            Text(if (name.isBlank()) "A clearer day starts with one small step." else "A new page is yours, " + name + ".",
                color = Color.White.copy(alpha = .76f), fontSize = 11.sp, lineHeight = 16.sp)
            Button(onClick = onFocus, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(containerColor = VioletBright, contentColor = Color(0xFF1A1437))) {
                Icon(Icons.Outlined.PlayArrow, null, modifier = Modifier.size(17.dp)); Spacer(Modifier.width(5.dp))
                Text("Start focusing", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, detail: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector, accent: Color, modifier: Modifier) {
    Row(modifier.clip(RoundedCornerShape(19.dp)).background(Panel).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Box(Modifier.size(35.dp).clip(RoundedCornerShape(11.dp)).background(accent.copy(alpha = .13f)),
            contentAlignment = Alignment.Center) { Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp)) }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Muted, fontSize = 10.sp, maxLines = 1)
            Text(value, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(detail, color = Muted.copy(alpha = .8f), fontSize = 9.sp, maxLines = 1)
        }
    }
}

@Composable
private fun TimelineItem(item: DayItem, last: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(if (item.done) Mint else VioletBright))
            if (!last) Box(Modifier.width(1.dp).height(30.dp).background(Color(0xFF3B4260)))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(item.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                    modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(item.time, color = Muted, fontSize = 10.sp)
            }
            Text(if (item.done) "Completed" else item.kind, color = if (item.done) Mint else VioletBright, fontSize = 10.sp)
        }
    }
}

@Composable
private fun ProgressRing(progress: Float, label: String, modifier: Modifier = Modifier) {
    Box(modifier.semantics { contentDescription = "Task completion " + label }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawArc(Color.White.copy(alpha = .09f), -90f, 360f, false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
            if (progress > 0f) drawArc(VioletBright, -90f, 360f * progress.coerceIn(0f, 1f), false, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
        }
        Text(label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
    }
}

@Composable
private fun RecommendationCard(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, accent: Color, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Panel, shape = RoundedCornerShape(20.dp),
        modifier = Modifier.width(188.dp).height(116.dp).border(1.dp, Color.White.copy(alpha = .06f), RoundedCornerShape(20.dp))) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(21.dp))
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(subtitle, color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
        }
    }
}

@Composable
private fun EmptyPanel(title: String, message: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(onClick = onClick, color = Panel, shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            Icon(icon, null, tint = VioletBright, modifier = Modifier.size(28.dp))
            Column(Modifier.weight(1f)) {
                Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(message, color = Muted, fontSize = 11.sp)
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = Muted)
        }
    }
}

@Composable
private fun ExploreHub(onPlanner: () -> Unit, onTasks: () -> Unit, onFocus: () -> Unit, onPersonal: () -> Unit) {
    val entries = listOf(
        HubItem("Activities", "Plan your calendar and everyday tasks", Icons.Outlined.DirectionsRun, Mint, onPlanner),
        HubItem("Study techniques", "Use structured focus sessions", Icons.Outlined.MenuBook, VioletBright, onFocus),
        HubItem("Productivity", "Turn priorities into manageable actions", Icons.Outlined.Bolt, Coral, onTasks),
        HubItem("Focus sessions", "Work in a dedicated distraction-free block", Icons.Outlined.Timer, VioletBright, onFocus),
        HubItem("Personal development", "Build habits and routines", Icons.Outlined.SelfImprovement, Color(0xFF8FC7FF), onPersonal)
    )
    LazyColumn(Modifier.fillMaxSize().background(Ink).testTag("explore-list"), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item { ScreenHeading("Explore", "Tools and ideas for a more intentional day.") }
        items(entries) { HubCard(it) }
    }
}

@Composable
private fun AddHub(onTask: () -> Unit, onEvent: () -> Unit, onHabit: () -> Unit, onRoutine: () -> Unit,
    onExpense: () -> Unit, onIncome: () -> Unit, onFocus: () -> Unit) {
    val entries = listOf(
        HubItem("Task", "Capture something you need to do", Icons.Outlined.Checklist, VioletBright, onTask),
        HubItem("Event", "Add a class, appointment or calendar item", Icons.Outlined.Event, Mint, onEvent),
        HubItem("Habit", "Create a habit to track consistently", Icons.Outlined.Repeat, Coral, onHabit),
        HubItem("Routine", "Organize a repeatable daily routine", Icons.Outlined.Schedule, Color(0xFF8FC7FF), onRoutine),
        HubItem("Expense", "Record money going out", Icons.Outlined.ArrowDownward, Coral, onExpense),
        HubItem("Income", "Record money coming in", Icons.Outlined.ArrowUpward, Mint, onIncome),
        HubItem("Focus session", "Start a dedicated work session", Icons.Outlined.Timer, VioletBright, onFocus)
    )
    LazyColumn(Modifier.fillMaxSize().background(Ink).testTag("add-hub-list"), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { ScreenHeading("Add to Daybook", "Choose a record to create.") }
        items(entries) { HubCard(it) }
    }
}

@Composable
private fun HubCard(item: HubItem) {
    Surface(onClick = item.action, color = Panel, shape = RoundedCornerShape(19.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, Color.White.copy(alpha = .05f), RoundedCornerShape(19.dp))) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(43.dp).clip(RoundedCornerShape(14.dp)).background(item.tint.copy(alpha = .13f)), contentAlignment = Alignment.Center) {
                Icon(item.icon, null, tint = item.tint)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.title, color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(item.detail, color = Muted, fontSize = 11.sp)
            }
            Icon(Icons.Outlined.ChevronRight, null, tint = Muted)
        }
    }
}

@Composable
private fun StatsScreen(onBudget: () -> Unit, onTasks: () -> Unit) {
    val context = LocalContext.current
    var tasks by remember { mutableStateOf(loadTaskSnapshot(context)) }
    var events by remember { mutableStateOf(loadEventSnapshot(context)) }
    val data = remember { context.getSharedPreferences("daybook_local_data", Context.MODE_PRIVATE) }
    DisposableEffect(data) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "tasks_v1") tasks = loadTaskSnapshot(context)
            if (key == "planner_events_v1") events = loadEventSnapshot(context)
        }
        data.registerOnSharedPreferenceChangeListener(listener)
        onDispose { data.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val focus by produceState(0L) {
        val db = (context.applicationContext as DaybookApplication).container.database
        db.focusSessions().observeAll().collect { value = it.sumOf { session -> session.durationSeconds } / 60 }
    }
    val completed = tasks.count { it.second }
    LazyColumn(Modifier.fillMaxSize().background(Ink), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        item { ScreenHeading("Your statistics", "Only saved Daybook records are counted.") }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricCard("Focus time", formatMinutes(focus), "Recorded sessions", Icons.Outlined.Timer, VioletBright, Modifier.weight(1f))
                MetricCard("Tasks", completed.toString() + "/" + tasks.size, "Completed", Icons.Outlined.TaskAlt, Mint, Modifier.weight(1f))
            }
        }
        item {
            StatsPanel("Task completion", if (tasks.isEmpty()) "No tasks recorded yet." else completed.toString() + " completed · " + (tasks.size - completed) + " remaining") {
                if (tasks.isNotEmpty()) ProgressRing(completed.toFloat() / tasks.size.toFloat(), (completed * 100 / tasks.size).toString() + "%", Modifier.size(70.dp))
            }
        }
        item { StatsPanel("Calendar activity", if (events.isEmpty()) "No events scheduled today." else events.size.toString() + " events scheduled today.") { Icon(Icons.Outlined.Event, null, tint = Mint, modifier = Modifier.size(26.dp)) } }
        item { StatsPanel("Focus history", if (focus == 0L) "No focus sessions recorded yet." else "Total recorded focus: " + formatMinutes(focus)) { Icon(Icons.Outlined.Timer, null, tint = VioletBright, modifier = Modifier.size(26.dp)) } }
        item { StatsPanel("Study progress", "Study records appear here when course progress is saved.") { Icon(Icons.Outlined.School, null, tint = Color(0xFF8FC7FF), modifier = Modifier.size(26.dp)) } }
        item {
            Surface(onClick = onBudget, color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.AccountBalanceWallet, null, tint = Coral); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) { Text("Budget summaries", color = Color.White, fontWeight = FontWeight.SemiBold); Text("Open saved accounts and transactions", color = Muted, fontSize = 11.sp) }
                    Icon(Icons.Outlined.ChevronRight, null, tint = Muted)
                }
            }
        }
        item { OutlinedButton(onClick = onTasks, modifier = Modifier.fillMaxWidth()) { Text("Review tasks") } }
    }
}

@Composable
private fun StatsPanel(title: String, summary: String, trailing: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
            Text(summary, color = Muted, fontSize = 11.sp)
        }
        trailing()
    }
}

@Composable
private fun ProfileHub(
    name: String, themeLabel: String, onTheme: () -> Unit, onPersonal: () -> Unit,
    onBackup: () -> Unit, onWorkspace: () -> Unit, onNotifications: () -> Unit,
    onSaveName: (String) -> Unit
) {
    var editName by remember { mutableStateOf(false) }
    var draft by remember(name) { mutableStateOf(name) }
    LazyColumn(Modifier.fillMaxSize().background(Ink), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        item {
            ScreenHeading("Profile", "Your account and Daybook preferences.")
            Surface(color = Panel, shape = RoundedCornerShape(22.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(54.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Violet, Color(0xFF5141A2)))), contentAlignment = Alignment.Center) {
                        Text(name.firstOrNull()?.uppercase() ?: "D", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                    Column(Modifier.weight(1f)) {
                        Text(name.ifBlank { "Daybook user" }, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        Text("Personal workspace", color = Muted, fontSize = 11.sp)
                    }
                    IconButton(onClick = { draft = name; editName = true }) { Icon(Icons.Outlined.Edit, "Edit profile", tint = VioletBright) }
                }
            }
        }
        item { ProfileAction("Appearance", themeLabel + " · tap to cycle", Icons.Outlined.DarkMode, onTheme) }
        item { ProfileAction("Notifications", "In-app notification status", Icons.Outlined.Notifications, onNotifications) }
        item { ProfileAction("Prayer settings", "Prayer times, calculation and reminders", Icons.Outlined.AccessTime, onPersonal) }
        item { ProfileAction("Preferences", "Language, week and personal defaults", Icons.Outlined.Tune, onPersonal) }
        item { ProfileAction("Projects and courses", "Manage your workspace", Icons.Outlined.FolderOpen, onWorkspace) }
        item { ProfileAction("Backup and restore", "Protect or restore your records", Icons.Outlined.Backup, onBackup) }
    }
    if (editName) AlertDialog(
        onDismissRequest = { editName = false }, containerColor = Raised,
        title = { Text("Edit profile", color = Color.White) },
        text = { OutlinedTextField(draft, { draft = it.take(60) }, label = { Text("Display name") }, singleLine = true) },
        confirmButton = { TextButton(onClick = { onSaveName(draft.trim()); editName = false }, enabled = draft.isNotBlank()) { Text("Save", color = VioletBright) } },
        dismissButton = { TextButton(onClick = { editName = false }) { Text("Cancel", color = Muted) } }
    )
}

@Composable
private fun ProfileAction(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, action: () -> Unit) {
    Surface(onClick = action, color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            Icon(icon, null, tint = VioletBright)
            Column(Modifier.weight(1f)) { Text(title, color = Color.White, fontWeight = FontWeight.SemiBold); Text(subtitle, color = Muted, fontSize = 11.sp) }
            Icon(Icons.Outlined.ChevronRight, null, tint = Muted)
        }
    }
}

@Composable
private fun ScreenHeading(title: String, subtitle: String) {
    Column(Modifier.padding(bottom = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text(subtitle, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun FocusSessionScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activeFocus = remember { context.getSharedPreferences("daybook_active_focus_v1", Context.MODE_PRIVATE) }
    val wasRunning = activeFocus.getBoolean("running", false)
    val savedAt = activeFocus.getLong("last_tick_at", System.currentTimeMillis())
    var running by remember { mutableStateOf(wasRunning) }
    var elapsed by remember { mutableLongStateOf(activeFocus.getLong("elapsed_seconds", 0L) +
        if (wasRunning) ((System.currentTimeMillis() - savedAt) / 1000L).coerceAtLeast(0L) else 0L) }
    var note by remember { mutableStateOf(activeFocus.getString("note", "").orEmpty()) }
    var startedAt by remember { mutableLongStateOf(activeFocus.getLong("started_at", 0L)) }
    var saved by remember { mutableStateOf(false) }
    LaunchedEffect(running, note) {
        while (running) {
            delay(1000)
            elapsed += 1
            activeFocus.edit().putBoolean("running", true).putLong("elapsed_seconds", elapsed)
                .putLong("last_tick_at", System.currentTimeMillis()).putString("note", note).apply()
        }
    }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Ink, Navy))).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("FOCUS SESSION", color = VioletBright, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.8.sp)
        Spacer(Modifier.height(24.dp))
        ProgressRing(0f, formatClock(elapsed), Modifier.size(190.dp))
        Spacer(Modifier.height(18.dp))
        Text(if (running) "Stay with one thing." else "Ready when you are.", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text("Your time is recorded only when you save the session.", color = Muted, fontSize = 11.sp)
        Spacer(Modifier.height(22.dp))
        OutlinedTextField(note, { value -> note = value.take(120); activeFocus.edit().putString("note", value.take(120)).apply() }, label = { Text("What are you focusing on?") },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), singleLine = true)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!running) {
                Button(onClick = {
                    if (elapsed == 0L) startedAt = System.currentTimeMillis()
                    activeFocus.edit().putBoolean("running", true).putLong("started_at", startedAt)
                        .putLong("elapsed_seconds", elapsed).putLong("last_tick_at", System.currentTimeMillis())
                        .putString("note", note).apply()
                    running = true
                },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7658E8))) {
                    Icon(Icons.Outlined.PlayArrow, null); Text("Start")
                }
            } else {
                Button(onClick = {
                    running = false
                    activeFocus.edit().putBoolean("running", false).putLong("elapsed_seconds", elapsed)
                        .putString("note", note).apply()
                }, colors = ButtonDefaults.buttonColors(containerColor = Raised)) {
                    Icon(Icons.Outlined.Pause, null); Text("Pause")
                }
            }
            OutlinedButton(enabled = elapsed > 0L && !running, onClick = {
                val duration = elapsed
                val started = if (startedAt > 0L) startedAt else System.currentTimeMillis() - duration * 1000
                scope.launch {
                    runCatching {
                        val db = (context.applicationContext as DaybookApplication).container.database
                        db.focusSessions().insert(FocusSessionEntity(UUID.randomUUID().toString(), started,
                            System.currentTimeMillis(), duration, note.trim()))
                    }.onSuccess {
                            DaybookNotifications.post(context, DaybookNotifications.CHANNEL_FOCUS, System.currentTimeMillis().toInt(), "Focus session saved", "Recorded " + (duration / 60) + " minutes of focus.")
                            DaybookIntegration.requestReconciliation(context)
                            activeFocus.edit().clear().apply()
                            elapsed = 0L; startedAt = 0L; note = ""; saved = true
                        }
                }
            }) { Icon(Icons.Outlined.Save, null); Text("Save") }
        }
        TextButton(onClick = onBack) { Text("Back", color = VioletBright) }
    }
    if (saved) AlertDialog(onDismissRequest = { saved = false }, containerColor = Raised,
        title = { Text("Session saved", color = Color.White) },
        text = { Text("Your focus time has been added to your history.", color = Muted) },
        confirmButton = { TextButton(onClick = { saved = false }) { Text("Done", color = VioletBright) } })
}

private fun formatClock(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) h.toString() + ":" + m.toString().padStart(2, '0') + ":" + s.toString().padStart(2, '0')
    else m.toString().padStart(2, '0') + ":" + s.toString().padStart(2, '0')
}