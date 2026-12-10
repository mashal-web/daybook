package com.mashal.daybook.widgets

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.*
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.glance.unit.dp
import androidx.glance.unit.sp
import com.mashal.daybook.DaybookApplication
import com.mashal.daybook.MainActivity
import com.mashal.daybook.prayer.PrayerCalculator
import com.mashal.daybook.prayer.PrayerSettingsStore
import kotlinx.coroutines.flow.first
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class DaybookHomeWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as DaybookApplication
        val tasks = runCatching { app.container.database.tasks().observeAll().first() }.getOrDefault(emptyList())
        val today = LocalDate.now()
        val startOfDay = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pending = tasks.filter { !it.isCompleted && (it.dueAt == null ||
            Instant.ofEpochMilli(it.dueAt).atZone(ZoneId.systemDefault()).toLocalDate() == today) }
        val completed = tasks.count { it.isCompleted && it.updatedAt >= startOfDay }
        val events = runCatching {
            val raw = context.getSharedPreferences("daybook_local_data", Context.MODE_PRIVATE)
                .getString("planner_events_v1", "[]") ?: "[]"
            val array = org.json.JSONArray(raw)
            (0 until array.length()).map { array.getJSONObject(it) }
                .filter { it.optString("date") == today.toString() }
                .sortedBy { it.optString("startTime") }
                .take(3)
                .map { it.optString("title") + if (it.optString("startTime").isBlank()) "" else " · " + it.optString("startTime") }
        }.getOrDefault(emptyList())
        val focusMinutes = runCatching {
            app.container.database.focusSessions().observeAll().first()
                .filter { it.startedAt >= startOfDay }.sumOf { it.durationSeconds } / 60
        }.getOrDefault(0L)
        val settings = PrayerSettingsStore.load(context)
        val zone = ZoneId.of(settings.location.timeZone)
        val now = System.currentTimeMillis()
        val nextPrayer = PrayerCalculator.nextPrayer(PrayerCalculator.calculate(today, settings), now)
            ?: PrayerCalculator.nextPrayer(PrayerCalculator.calculate(today.plusDays(1), settings), now)

        provideContent {
            Column(
                modifier = GlanceModifier.fillMaxSize()
                    .background(ColorProvider(android.graphics.Color.rgb(13, 18, 38)))
                    .padding(16.dp)
                    .clickable(actionStartActivity<MainActivity>()),
                verticalAlignment = Alignment.Vertical.Top
            ) {
                Text("DAYBOOK · " + today.format(DateTimeFormatter.ofPattern("EEE, d MMM")),
                    style = TextStyle(color = ColorProvider(android.graphics.Color.rgb(185, 166, 255)), fontSize = 12.sp))
                Spacer(GlanceModifier.height(8.dp))
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                    Text("Today's progress", style = TextStyle(color = ColorProvider(android.graphics.Color.WHITE), fontSize = 16.sp))
                    Spacer(GlanceModifier.defaultWeight())
                    Text("$completed / ${completed + pending.size}",
                        style = TextStyle(color = ColorProvider(android.graphics.Color.rgb(126, 224, 194)), fontSize = 14.sp))
                }
                Text(if (pending.isEmpty()) "No tasks due today" else pending.take(3).joinToString(" • ") { it.title },
                    style = TextStyle(color = ColorProvider(android.graphics.Color.LTGRAY), fontSize = 12.sp))
                Spacer(GlanceModifier.height(8.dp))
                Text("TODAY'S TIMETABLE", style = TextStyle(color = ColorProvider(android.graphics.Color.rgb(185, 166, 255)), fontSize = 11.sp))
                Text(if (events.isEmpty()) "No events scheduled" else events.joinToString(" · "),
                    style = TextStyle(color = ColorProvider(android.graphics.Color.WHITE), fontSize = 12.sp))
                Spacer(GlanceModifier.height(8.dp))
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.Vertical.CenterVertically) {
                    Column {
                        Text("NEXT PRAYER", style = TextStyle(color = ColorProvider(android.graphics.Color.rgb(185, 166, 255)), fontSize = 10.sp))
                        Text(nextPrayer?.let { it.name + " · " + PrayerCalculator.format(it.epochMillis, zone.id) } ?: "Unavailable",
                            style = TextStyle(color = ColorProvider(android.graphics.Color.WHITE), fontSize = 13.sp))
                    }
                    Spacer(GlanceModifier.defaultWeight())
                    Column(horizontalAlignment = Alignment.Horizontal.End) {
                        Text("FOCUS TODAY", style = TextStyle(color = ColorProvider(android.graphics.Color.rgb(185, 166, 255)), fontSize = 10.sp))
                        Text("$focusMinutes min", style = TextStyle(color = ColorProvider(android.graphics.Color.WHITE), fontSize = 13.sp))
                    }
                }
            }
        }
    }
}

class DaybookHomeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DaybookHomeWidget()
}
