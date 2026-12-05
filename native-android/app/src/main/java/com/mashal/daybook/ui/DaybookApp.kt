package com.mashal.daybook.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import com.mashal.daybook.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.currentBackStackEntryAsState
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.mashal.daybook.ui.theme.DaybookTheme

private data class PrimaryDestination(val route: String, val label: String, val icon: ImageVector)

private val primaryDestinations = listOf(
    PrimaryDestination("home", "Home", Icons.Outlined.Home),
    PrimaryDestination("explore", "Explore", Icons.Outlined.CalendarMonth),
    PrimaryDestination("add", "Add", Icons.Outlined.Add),
    PrimaryDestination("stats", "Stats", Icons.Outlined.Insights),
    PrimaryDestination("profile", "Profile", Icons.Outlined.Person)
)

@Composable
fun DaybookApp() {
    val navController = androidx.navigation.compose.rememberNavController()
    val currentEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentEntry?.destination?.route ?: "home"
    val systemDarkTheme = isSystemInDarkTheme()
    val appContext = LocalContext.current
    val profilePreferences = remember { appContext.getSharedPreferences("daybook_profile_v1", android.content.Context.MODE_PRIVATE) }
    var darkTheme by remember { mutableStateOf(profilePreferences.getBoolean("dark_theme", systemDarkTheme)) }

    DaybookTheme(darkTheme = darkTheme) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    primaryDestinations.forEach { destination ->
                        NavigationBarItem(
                            selected = currentRoute == destination.route,
                            onClick = {
                                navController.navigate(destination.route) {
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(destination.icon, contentDescription = destination.label) },
                            label = { Text(destination.label) }
                        )
                    }
                }
            }
        ) { contentPadding ->
            androidx.navigation.compose.NavHost(
                navController = navController,
                startDestination = "home",
                modifier = Modifier.fillMaxSize().padding(contentPadding)
            ) {
                androidx.navigation.compose.composable("home") {
                    HomeScreen(
                        darkTheme = darkTheme,
                        onToggleTheme = {
                            darkTheme = !darkTheme
                            profilePreferences.edit().putBoolean("dark_theme", darkTheme).apply()
                        },
                        onOpenPlanner = { navController.navigate("planner") },
                        onOpenTasks = { navController.navigate("tasks") },
                        onOpenWorkspace = { navController.navigate("profile") }
                    )
                }
                androidx.navigation.compose.composable("explore") {
                    ExploreScreen(
                        onPlanner = { navController.navigate("planner") },
                        onTasks = { navController.navigate("tasks") },
                        onWork = { navController.navigate("profile") }
                    )
                }
                androidx.navigation.compose.composable("add") {
                    AddScreen(
                        onTask = { navController.navigate("tasks") },
                        onEvent = { navController.navigate("planner") },
                        onWork = { navController.navigate("profile") }
                    )
                }
                androidx.navigation.compose.composable("stats") { InsightsScreen() }
                androidx.navigation.compose.composable("profile") { WorkspaceScreen() }
                androidx.navigation.compose.composable("planner") { PlannerScreen() }
                androidx.navigation.compose.composable("tasks") { TasksScreen() }
            }
        }
    }
}

@Composable
private fun ExploreScreen(onPlanner: () -> Unit, onTasks: () -> Unit, onWork: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Explore", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Your tools for planning, tasks and personal work.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        listOf(
            Triple("Planner", "Calendar, weekly schedule and events", Icons.Outlined.CalendarMonth),
            Triple("Tasks", "Capture priorities and track completion", Icons.Outlined.TaskAlt),
            Triple("Work", "Projects, courses, budget and personal systems", Icons.Outlined.FolderOpen)
        ).forEach { item ->
            Card(
                onClick = when (item.first) { "Planner" -> onPlanner; "Tasks" -> onTasks; else -> onWork },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(item.third, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(item.first, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text(item.second, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddScreen(onTask: () -> Unit, onEvent: () -> Unit, onWork: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Create", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Choose what you want to add. Your records remain on this device.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button(onClick = onTask, modifier = Modifier.fillMaxWidth()) { Text("Add a task") }
        Button(onClick = onEvent, modifier = Modifier.fillMaxWidth()) { Text("Add a calendar event") }
        androidx.compose.material3.OutlinedButton(onClick = onWork, modifier = Modifier.fillMaxWidth()) {
            Text("Open projects, courses and budget")
        }
    }
}

@Composable
private fun HomeScreen(
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenPlanner: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenWorkspace: () -> Unit
) {
    val context = LocalContext.current
    val preferences = remember { context.getSharedPreferences("daybook_profile_v1", android.content.Context.MODE_PRIVATE) }
    var displayName by remember { mutableStateOf(preferences.getString("display_name", null).orEmpty()) }
    var showProfile by remember { mutableStateOf(false) }
    val today = LocalDate.now()
    val greeting = when (LocalTime.now().hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Welcome back"
    }
    val firstName = displayName.trim().split(Regex("\\s+")).firstOrNull().orEmpty()
    val dateLabel = today.format(
        DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            top = 18.dp,
            bottom = 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = "DAYBOOK  /  YOUR PERSONAL WORKSPACE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.15.sp
                    )
                    Text(
                        text = if (firstName.isBlank()) greeting else "Hey, $firstName",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.daybook_mark),
                        contentDescription = "Daybook",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Color(0xFF111318))
                            .padding(5.dp)
                    )
                    IconButton(onClick = { showProfile = true }) {
                        Icon(Icons.Outlined.Person, contentDescription = "Edit profile", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (darkTheme) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = if (darkTheme) "Switch to light theme" else "Switch to dark theme",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            WelcomeCard()
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading(
                    title = "Make space for what matters",
                    subtitle = "Your workspace, ready when you are"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SummaryCard(
                        modifier = Modifier.weight(1f),
                        title = "Tasks",
                        count = "Start",
                        supporting = "Add your first task",
                        icon = Icons.Outlined.CheckCircleOutline,
                        accent = Color(0xFF168F83),
                        tint = Color(0xFFE1F5F0)
                    )
                    SummaryCard(
                        modifier = Modifier.weight(1f),
                        title = "Events",
                        count = "Plan",
                        supporting = "Build your schedule",
                        icon = Icons.Outlined.CalendarMonth,
                        accent = Color(0xFFE1845B),
                        tint = Color(0xFFFFEEE5)
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading(
                    title = "Your day",
                    subtitle = "Shape the day around your priorities"
                )
                Card(
                    onClick = onOpenPlanner,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconTile(
                                icon = Icons.Outlined.CalendarMonth,
                                accent = Color(0xFF6257D9),
                                tint = Color(0xFFECE9FF),
                                size = 46
                            )
                            Text(
                                text = "OPEN PLANNER  →",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "Nothing planned yet",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Add classes, appointments, study sessions or personal time. Your schedule stays yours.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeading(
                    title = "Quick access",
                    subtitle = "Jump straight into your workspace"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickAccessCard(
                        modifier = Modifier.weight(1f),
                        label = "My tasks",
                        detail = "Capture a task",
                        icon = Icons.Outlined.TaskAlt,
                        accent = Color(0xFF168F83),
                        tint = Color(0xFFE1F5F0),
                        onClick = onOpenTasks
                    )
                    QuickAccessCard(
                        modifier = Modifier.weight(1f),
                        label = "Planner",
                        detail = "Organize your time",
                        icon = Icons.Outlined.CalendarMonth,
                        accent = Color(0xFF6257D9),
                        tint = Color(0xFFECE9FF),
                        onClick = onOpenPlanner
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickAccessCard(
                        modifier = Modifier.weight(1f),
                        label = "Projects & courses",
                        detail = "Manage your work",
                        icon = Icons.Outlined.FolderOpen,
                        accent = Color(0xFFB36B32),
                        tint = Color(0xFFFFEEDC),
                        onClick = onOpenWorkspace
                    )
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item {
            Text(
                text = "DAYBOOK  •  PLAN WITH PURPOSE  •  LIVE WITH INTENTION",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 8.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    if (showProfile) {
        var editedName by remember(displayName) { mutableStateOf(displayName.ifBlank { "Emir Durrani" }) }
        AlertDialog(
            onDismissRequest = { showProfile = false },
            title = { Text("Your profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Choose the name used in your Home greeting. The suggested name is only a placeholder until you save it.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = editedName, onValueChange = { editedName = it.take(60) }, label = { Text("Display name") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    displayName = editedName.trim()
                    preferences.edit().putString("display_name", displayName).apply()
                    showProfile = false
                }, enabled = editedName.isNotBlank()) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    displayName = ""
                    preferences.edit().remove("display_name").apply()
                    showProfile = false
                }) { Text("Use default greeting") }
            }
        )
    }
}

@Composable
private fun WelcomeCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF5147C8),
                        Color(0xFF7566DE),
                        Color(0xFF9A75D6)
                    )
                )
            )
            .padding(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Surface(
                color = Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(50.dp)
            ) {
                Text(
                    text = "YOUR PERSONAL SPACE",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                )
            }
            Text(
                text = "Make today\ncount.",
                color = Color.White,
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                lineHeight = 38.sp
            )
            Text(
                text = "Plan with purpose. Focus on what matters. Build a day that works for you.",
                color = Color.White.copy(alpha = 0.88f),
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = 21.sp
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(Color(0xFF8FE2C5), CircleShape)
                )
                Text(
                    text = "A fresh page is waiting",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun SectionHeading(
    title: String,
    subtitle: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SummaryCard(
    modifier: Modifier,
    title: String,
    count: String,
    supporting: String,
    icon: ImageVector,
    accent: Color,
    tint: Color
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconTile(icon = icon, accent = accent, tint = tint, size = 40)
            Text(
                text = count,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.SemiBold)
                Text(
                    supporting,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuickAccessCard(
    modifier: Modifier,
    label: String,
    detail: String,
    icon: ImageVector,
    accent: Color,
    tint: Color,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconTile(icon = icon, accent = accent, tint = tint, size = 42)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(label, fontWeight = FontWeight.Bold)
                Text(
                    detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun IconTile(
    icon: ImageVector,
    accent: Color,
    tint: Color,
    size: Int
) {
    Surface(
        color = tint,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.size(size.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun EmptyModuleScreen(
    title: String,
    subtitle: String,
    icon: ImageVector
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.size(84.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = subtitle,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
