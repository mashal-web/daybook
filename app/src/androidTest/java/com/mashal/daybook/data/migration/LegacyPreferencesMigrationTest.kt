package com.mashal.daybook.data.migration

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mashal.daybook.database.DaybookDatabase
import com.mashal.daybook.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LegacyPreferencesMigrationTest {
    @Test
    fun validLegacyTasksAndEventsAreImportedWithoutChangingSourceJson() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = context.getSharedPreferences("daybook_local_data", Context.MODE_PRIVATE)
        val taskJson = """[{"id":"migration-task-01","title":"Legacy task","notes":"Keep notes","dueDate":"2026-12-06","completed":false}]"""
        val eventJson = """[{"id":"migration-event-01","title":"Lecture","date":"2026-12-06","startTime":"09:00","endTime":"10:00","details":"Room migration test","reminderMinutes":15}]"""
        val focusJson = """[{"id":"migration-focus-01","startedAt":1000,"durationMinutes":25,"label":"Revision"}]"""
        val personalPrefs = context.getSharedPreferences("daybook_personal_v1", Context.MODE_PRIVATE)
        check(personalPrefs.edit().putString("focus_history", focusJson).commit())
        check(prefs.edit().putString("tasks_v1", taskJson).putString("planner_events_v1", eventJson).commit())

        val database = Room.inMemoryDatabaseBuilder(context, DaybookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val migration = LegacyPreferencesMigration(context, database, SettingsRepository(context))
            val report = migration.snapshot()
            assertEquals(1, report.importedTasks)
            assertEquals(1, report.importedEvents)
            assertNotNull(database.tasks().findById("migration-task-01"))
            val events = database.events().observeRange(0L, Long.MAX_VALUE).first()
            assertEquals("Lecture", events.single().title)
            assertEquals(15, events.single().reminderMinutes)
            assertEquals(1, database.focusSessions().observeAll().first().size)
            assertEquals(1500L, database.focusSessions().observeAll().first().single().durationSeconds)
            assertEquals(taskJson, prefs.getString("tasks_v1", null))
            assertEquals(eventJson, prefs.getString("planner_events_v1", null))
        } finally {
            database.close()
            prefs.edit().remove("tasks_v1").remove("planner_events_v1").commit()
            personalPrefs.edit().remove("focus_history").commit()
        }
    }
}
