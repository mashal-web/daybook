package com.mashal.daybook.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Switch
import android.Manifest
import android.location.LocationManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.Madhab
import com.mashal.daybook.prayer.CalculatedPrayerTime
import com.mashal.daybook.prayer.PrayerCalculator
import com.mashal.daybook.prayer.PrayerLocations
import com.mashal.daybook.prayer.PrayerSettings
import com.mashal.daybook.prayer.PrayerSettingsStore
import com.mashal.daybook.prayer.PrayerReminderScheduler
import com.mashal.daybook.notifications.DaybookIntegration
import com.mashal.daybook.prayer.DevicePrayerLocation
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.max

@Composable
fun AutomaticPrayerPanel(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var settings by remember { mutableStateOf(PrayerSettingsStore.load(context)) }

    fun update(next: PrayerSettings) {
        settings = next
        PrayerSettingsStore.save(context, next)
        PrayerReminderScheduler.schedule(context, next)
        DaybookIntegration.requestReconciliation(context)
    }

    var locationMenu by remember { mutableStateOf(false) }
    var methodMenu by remember { mutableStateOf(false) }
    var monthlyView by remember { mutableStateOf(false) }
    var showAdjustments by remember { mutableStateOf(false) }
    var reminderMessage by remember { mutableStateOf("") }
    var locationMessage by remember { mutableStateOf("") }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) DevicePrayerLocation.request(context) { location, error ->
            if (location != null) update(settings.copy(locationId = "device", customLatitude = location.latitude, customLongitude = location.longitude, customTimeZone = location.timeZone))
            locationMessage = error ?: "Using approximate device location."
        } else locationMessage = "Location permission was denied. You can select a city manually."
    }
    val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) update(settings.copy(remindersEnabled = true))
        else reminderMessage = "Allow notifications in Android settings to receive prayer reminders."
    }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }

    val zone = remember(settings.location.timeZone) { ZoneId.of(settings.location.timeZone) }
    val today = remember(now, zone) { java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate() }
    val todayTimes = remember(settings, today) {
        runCatching { PrayerCalculator.calculate(today, settings) }
    }
    val nextPrayer = todayTimes.getOrNull()?.let { PrayerCalculator.nextPrayer(it, now) }
    val nextTime = nextPrayer?.epochMillis ?: runCatching {
        PrayerCalculator.calculate(today.plusDays(1), settings)
            .first { it.name == "Fajr" }.epochMillis
    }.getOrNull()
    val countdown = nextTime?.let { (it - now).coerceAtLeast(0L) / 1000L }
    val methods = listOf(
        CalculationMethod.KARACHI to "Karachi",
        CalculationMethod.MUSLIM_WORLD_LEAGUE to "MWL",
        CalculationMethod.EGYPTIAN to "Egyptian",
        CalculationMethod.UMM_AL_QURA to "Umm al-Qura",
        CalculationMethod.NORTH_AMERICA to "ISNA",
        CalculationMethod.MOON_SIGHTING_COMMITTEE to "Moonsighting"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("prayer-list"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Prayer times", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(today.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")),
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { locationMenu = true }) { Text(settings.location.name + " ▾") }
                    DropdownMenu(expanded = locationMenu, onDismissRequest = { locationMenu = false }) {
                        PrayerLocations.all.forEach { city ->
                            DropdownMenuItem(
                                text = { Text(city.name) },
                                onClick = {
                                    update(settings.copy(locationId = city.id))
                                    locationMenu = false
                                }
                            )
                        }
                    }
                    TextButton(onClick = { methodMenu = true }) { Text(settings.calculationMethod.name.replace('_', ' ') + " ▾") }
                    DropdownMenu(expanded = methodMenu, onDismissRequest = { methodMenu = false }) {
                        methods.forEach { (method, label) ->
                            DropdownMenuItem(text = { Text(label) }, onClick = {
                                update(settings.copy(calculationMethod = method))
                                methodMenu = false
                            })
                        }
                    }
                }
                TextButton(onClick = {
                    if (context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                        DevicePrayerLocation.request(context) { location, error ->
                            if (location != null) update(settings.copy(
                                locationId = "device",
                                customLatitude = location.latitude,
                                customLongitude = location.longitude,
                                customTimeZone = location.timeZone
                            ))
                            locationMessage = error ?: "Using approximate device location."
                        }
                    } else locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }) { Text("Use device location") }
                if (locationMessage.isNotBlank()) {
                    Text(locationMessage, style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(if (nextPrayer == null) "Next prayer" else "Next prayer · ${nextPrayer.name}",
                        color = MaterialTheme.colorScheme.onPrimaryContainer, fontWeight = FontWeight.SemiBold)
                    Text(
                        countdown?.let { "%02d:%02d:%02d".format(it / 3600, (it % 3600) / 60, it % 60) } ?: "--:--:--",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        nextTime?.let { PrayerCalculator.format(it, settings.location.timeZone) } ?: "Prayer times unavailable",
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = settings.madhab == Madhab.HANAFI, onClick = { update(settings.copy(madhab = Madhab.HANAFI)) }, label = { Text("Hanafi") })
                FilterChip(selected = settings.madhab == Madhab.SHAFI, onClick = { update(settings.copy(madhab = Madhab.SHAFI)) }, label = { Text("Shafi") })
                FilterChip(selected = !monthlyView, onClick = { monthlyView = false }, label = { Text("Today") })
                FilterChip(selected = monthlyView, onClick = { monthlyView = true }, label = { Text("30 days") })
            }
        }
        if (monthlyView) {
            items((0..29).toList()) { offset ->
                val date = today.plusDays(offset.toLong())
                val dayTimes = remember(settings, date) { runCatching { PrayerCalculator.calculate(date, settings) } }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(date.format(DateTimeFormatter.ofPattern("EEE, d MMM")), fontWeight = FontWeight.SemiBold)
                        if (dayTimes.isSuccess) {
                            val prayerLine = dayTimes.getOrThrow().filterNot { it.isSunrise }
                                .joinToString("  ·  ") { "${it.name} ${PrayerCalculator.format(it.epochMillis, settings.location.timeZone)}" }
                            Text(prayerLine, style = MaterialTheme.typography.bodySmall)
                        } else Text("Times unavailable for this date", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        } else {
            val times = todayTimes.getOrNull()
            if (times == null) {
                item { Text("Prayer times could not be calculated for this date and location.", color = MaterialTheme.colorScheme.error) }
            } else {
                items(times) { prayer ->
                    PrayerTimeRow(prayer, settings.location.timeZone)
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { showAdjustments = !showAdjustments }) {
                    Text(if (showAdjustments) "Hide time adjustments" else "Adjust calculated times")
                }
                if (showAdjustments) {
                    Text("Minute corrections are applied after the selected calculation method.", style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(
                        "Fajr" to settings.fajrAdjustment,
                        "Dhuhr" to settings.dhuhrAdjustment,
                        "Asr" to settings.asrAdjustment,
                        "Maghrib" to settings.maghribAdjustment,
                        "Isha" to settings.ishaAdjustment
                    ).forEach { (name, value) ->
                        val adjustment = when (name) {
                            "Fajr" -> settings.copy(fajrAdjustment = value)
                            "Dhuhr" -> settings.copy(dhuhrAdjustment = value)
                            "Asr" -> settings.copy(asrAdjustment = value)
                            "Maghrib" -> settings.copy(maghribAdjustment = value)
                            else -> settings.copy(ishaAdjustment = value)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(name, modifier = Modifier.padding(top = 10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(onClick = { update(adjustmentFor(settings, name, max(-30, value - 1))) }) { Text("−") }
                                Text("${value} min", modifier = Modifier.padding(top = 10.dp))
                                TextButton(onClick = { update(adjustmentFor(settings, name, minOf(30, value + 1))) }) { Text("+") }
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(Modifier.weight(1f)) {
                            Text("Prayer reminders", fontWeight = FontWeight.SemiBold)
                            Text("Notifications may be delayed by battery restrictions.", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = settings.remindersEnabled, onCheckedChange = { enabled ->
                            if (!enabled) update(settings.copy(remindersEnabled = false))
                            else if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else update(settings.copy(remindersEnabled = true))
                        })
                    }
                    if (reminderMessage.isNotBlank()) Text(reminderMessage, color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Text("Calculated offline using the selected method and city coordinates. Times may differ slightly from your local mosque timetable.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PrayerTimeRow(prayer: CalculatedPrayerTime, timeZone: String) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(prayer.name, fontWeight = FontWeight.SemiBold)
                if (prayer.isSunrise) Text("Sunrise", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(PrayerCalculator.format(prayer.epochMillis, timeZone),
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun adjustmentFor(settings: PrayerSettings, prayer: String, value: Int): PrayerSettings =
    when (prayer) {
        "Fajr" -> settings.copy(fajrAdjustment = value)
        "Dhuhr" -> settings.copy(dhuhrAdjustment = value)
        "Asr" -> settings.copy(asrAdjustment = value)
        "Maghrib" -> settings.copy(maghribAdjustment = value)
        else -> settings.copy(ishaAdjustment = value)
    }
