package com.mashal.daybook.ui

import androidx.test.core.app.ApplicationProvider
import com.mashal.daybook.DaybookApplication
import com.mashal.daybook.database.TaskEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.json.JSONArray
import org.json.JSONObject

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
        val failure = runCatching { DaybookBackup.restore(app, """{"format":"not-daybook","version":5}""") }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
        assertEquals(task, db.tasks().findById(task.id))
        db.tasks().delete(task.id)
    }
    @Test
    fun versionFourBackupRehydratesLegacyTaskRecords() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<DaybookApplication>()
        val db = app.container.database
        val previous = TaskEntity("legacy-before-restore", "Old local task", createdAt = 1L, updatedAt = 1L)
        db.tasks().upsert(previous)
        val legacyTasks = JSONArray().put(JSONObject()
            .put("id", "legacy-restored-task")
            .put("title", "Restored legacy task")
            .put("notes", "Imported from v4 preferences")
            .put("completed", false)
            .put("dueDate", ""))
        val preferences = JSONObject()
            .put("daybook_local_data", JSONObject().put("tasks_v1", legacyTasks.toString()).put("planner_events_v1", "[]"))
            .put("daybook_personal_v1", JSONObject())
            .put("daybook_profile_v1", JSONObject())
            .put("daybook_budget_v1", JSONObject())
            .put("daybook_prayer_v1", JSONObject())
        val raw = JSONObject().put("format", "daybook-backup").put("version", 4)
            .put("preferences", preferences).toString()

        DaybookBackup.restore(app, raw)

        assertEquals(null, db.tasks().findById(previous.id))
        assertEquals("Restored legacy task", db.tasks().findById("legacy-restored-task")?.title)
        db.tasks().delete("legacy-restored-task")
    }

}
