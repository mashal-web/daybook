package com.mashal.daybook.ui

import androidx.test.core.app.ApplicationProvider
import com.mashal.daybook.DaybookApplication
import com.mashal.daybook.database.TaskEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        val failure = runCatching { DaybookBackup.restore(app, """{"format":"not-daybook","version":5}""") }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
        assertEquals(task, db.tasks().findById(task.id))
        db.tasks().delete(task.id)
    }
}
