package com.mashal.daybook.ui

import android.content.Context
import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import com.mashal.daybook.notifications.NotificationSettingsScreen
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
import java.util.Locale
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
    val profile = remember { context.getSharedPreferences("daybook_profile_v1", Context.MODE_PRIVATE) }
    val systemDark = isSystemInDarkTheme()
    var dark by remember { mutableStateOf(profile.getBoolean("dark_theme", systemDark)) }
    val current by nav.currentBackStackEntryAsState()
    val route = current?.destination?.route ?: "home"

    LaunchedEffect(Unit) {
        val uri = (context as? Activity)?.intent?.data
        when (uri?.host) {
            "task", "task-reminder" -> nav.navigate("tasks")
            "calendar-reminder" -> nav.navigate("planner")
            "focus" -> nav.navigate("focus")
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
                        profile.getString("display_name", "").orEmpty(), dark,
                        {
                            dark = !dark
                            profile.edit().putBoolean("dark_theme", dark).apply()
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