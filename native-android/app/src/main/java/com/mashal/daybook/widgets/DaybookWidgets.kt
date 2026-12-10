package com.mashal.daybook.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mashal.daybook.DaybookApplication
import com.mashal.daybook.MainActivity
import com.mashal.daybook.prayer.PrayerCalculator
import com.mashal.daybook.prayer.PrayerSettingsStore
import com.mashal.daybook.ui.PlannerStorage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

enum class DaybookWidgetKind { TASKS, TIMETABLE, PRAYER, FOCUS, PROGRESS }

open class DaybookDataWidget(protected val kind: DaybookWidgetKind) : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as DaybookApplication
        val database = app.container.database
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val dayStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val dayEnd = today.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val (tasks, focusMinutes) = withContext(Dispatchers.IO) {
            val taskRows = database.tasks().observeAll().first().filter { task ->
                task.dueAt == null || (task.dueAt >= dayStart && task.dueAt < dayEnd)
            }
            val minutes = database.focusSessions().observeAll().first()
                .filter { it.startedAt >= dayStart && it.startedAt < dayEnd }
                .sumOf { it.durationSeconds } / 60
            taskRows to minutes
        }
        val pendingTasks = tasks.filterNot { it.isCompleted }.take(5)
        val done = tasks.count { it.isCompleted }
        val events = PlannerStorage.load(context).filter { it.date == today.toString() }
            .sortedBy { it.startTime }.take(5)
        val prayerSettings = PrayerSettingsStore.load(context)
        val now = System.currentTimeMillis()
        val nextPrayer = PrayerCalculator.nextPrayer(PrayerCalculator.calculate(today, prayerSettings), now)
            ?: PrayerCalculator.nextPrayer(PrayerCalculator.calculate(today.plusDays(1), prayerSettings), now)

        val heading = when (kind) {
            DaybookWidgetKind.TASKS -> "Today's tasks"
            DaybookWidgetKind.TIMETABLE -> "Today's timetable"
            DaybookWidgetKind.PRAYER -> "Next prayer"
            DaybookWidgetKind.FOCUS -> "Focus today"
            DaybookWidgetKind.PROGRESS -> "Daily progress"
        }
        val lines = when (kind) {
            DaybookWidgetKind.TASKS -> if (pendingTasks.isEmpty()) listOf("No tasks due today")
                else pendingTasks.map { "○ " + it.title }
            DaybookWidgetKind.TIMETABLE -> if (events.isEmpty()) listOf("No events scheduled")
                else events.map { event ->
                    val time = if (event.startTime.isBlank()) "All day" else event.startTime
                    "$time  ${event.title}"
                }
            DaybookWidgetKind.PRAYER -> listOf(nextPrayer?.let {
                "${it.name} · ${PrayerCalculator.format(it.epochMillis, prayerSettings.location.timeZone)}"
            } ?: "Prayer times unavailable")
            DaybookWidgetKind.FOCUS -> listOf("$focusMinutes minutes recorded today")
            DaybookWidgetKind.PROGRESS -> listOf(
                "$done of ${tasks.size} tasks complete",
                if (tasks.isEmpty()) "Add tasks to track progress" else "${done * 100 / tasks.size}% complete"
            )
        }
        provideContent { WidgetSurface(heading, lines) }
    }
}

@Composable
private fun WidgetSurface(title: String, lines: List<String>) {
    Column(
        modifier = GlanceModifier.fillMaxSize()
            .background(ColorProvider(Color(0xFF10162A)))
            .padding(14.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.Vertical.Top
    ) {
        Text(title, style = TextStyle(
            color = ColorProvider(Color(0xFFB9A6FF)),
            fontSize = 15.sp
        ))
        Spacer(GlanceModifier.height(8.dp))
        lines.forEach { line ->
            Text(line, style = TextStyle(
                color = ColorProvider(Color.White),
                fontSize = 12.sp
            ))
        }
    }
}

class TasksDaybookWidget : DaybookDataWidget(DaybookWidgetKind.TASKS)
class TimetableDaybookWidget : DaybookDataWidget(DaybookWidgetKind.TIMETABLE)
class PrayerDaybookWidget : DaybookDataWidget(DaybookWidgetKind.PRAYER)
class FocusDaybookWidget : DaybookDataWidget(DaybookWidgetKind.FOCUS)
class ProgressDaybookWidget : DaybookDataWidget(DaybookWidgetKind.PROGRESS)

class TasksWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TasksDaybookWidget()
}
class TimetableWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TimetableDaybookWidget()
}
class PrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerDaybookWidget()
}
class FocusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = FocusDaybookWidget()
}
class ProgressWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ProgressDaybookWidget()
}
