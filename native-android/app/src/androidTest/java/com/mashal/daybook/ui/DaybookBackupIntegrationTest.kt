package com.mashal.daybook.ui

import androidx.test.core.app.ApplicationProvider
import com.mashal.daybook.DaybookApplication
import com.mashal.daybook.database.TaskEntity
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DaybookBackupIntegrationTest {
    @Test
    fun versionFiveBackupRestoresRoomRows() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<DaybookApplication>()
        val db = app.container.database
        val task = TaskEntity("backup-integration-test", "Backup round trip", createdAt = 10L, updatedAt = 10L)
        db.tasks().upsert(task)
        val exported = DaybookBackup.export(app)
        db.tasks().delete(task.id)
        assertEquals(null, db.tasks().findById(task.id))
        DaybookBackup.restore(app, exported)
        assertEquals(task, db.tasks().findById(task.id))
        db.tasks().delete(task.id)
    }

    @Test
    fun invalidBackupIsRejectedBeforeAnyDatabaseChange() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<DaybookApplication>()
        val db = app.container.database
        val task = TaskEntity("backup-invalid-test", "Must survive", createdAt = 11L, updatedAt = 11L)
        db.tasks().upsert(task)
        assertThrows(IllegalArgumentException::class.java) {
            kotlinx.coroutines.runBlocking { DaybookBackup.restore(app, """{"format":"not-daybook","version":5}""") }
        }
        assertEquals(task, db.tasks().findById(task.id))
        db.tasks().delete(task.id)
    }
    @Test
    fun versionFourBackupImportsLegacyPreferencesIntoRoom() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<DaybookApplication>()
        val db = app.container.database
        val existing = TaskEntity("pre-legacy-restore", "Current task", createdAt = 1L, updatedAt = 1L)
        db.tasks().upsert(existing)
        val oldTasks = JSONArray().put(JSONObject()
            .put("id", "legacy-backup-task")
            .put("title", "Task from version four")
            .put("notes", "Restored from preferences")
            .put("completed", false)
            .put("dueDate", ""))
        val preferences = JSONObject()
            .put("daybook_local_data", JSONObject()
                .put("tasks_v1", oldTasks.toString())
                .put("planner_events_v1", "[]"))
            .put("daybook_personal_v1", JSONObject())
            .put("daybook_profile_v1", JSONObject())
            .put("daybook_budget_v1", JSONObject())
            .put("daybook_prayer_v1", JSONObject())
        val backup = JSONObject()
            .put("format", "daybook-backup")
            .put("version", 4)
            .put("preferences", preferences)
            .toString()

        DaybookBackup.restore(app, backup)

        assertEquals(null, db.tasks().findById(existing.id))
        assertEquals("Task from version four", db.tasks().findById("legacy-backup-task")?.title)
        db.tasks().delete("legacy-backup-task")
    }

    @Test
    fun invalidVersionFiveDatabaseIsRejectedBeforeReplacement() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<DaybookApplication>()
        val db = app.container.database
        val task = TaskEntity("backup-schema-validation", "Must remain", createdAt = 12L, updatedAt = 12L)
        db.tasks().upsert(task)
        val malformed = JSONObject(DaybookBackup.export(app))
        malformed.getJSONObject("database").remove("tasks")
        assertThrows(IllegalStateException::class.java) {
            kotlinx.coroutines.runBlocking { DaybookBackup.restore(app, malformed.toString()) }
        }
        assertEquals(task, db.tasks().findById(task.id))
        db.tasks().delete(task.id)
    }

}
