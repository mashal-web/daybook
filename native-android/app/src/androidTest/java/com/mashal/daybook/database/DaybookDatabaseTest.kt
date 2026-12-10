package com.mashal.daybook.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DaybookDatabaseTest {
    private lateinit var database: DaybookDatabase

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, DaybookDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun taskCompletionHistoryPersistsTransitionsAndCascadesWithTask() = runBlocking {
        val task = TaskEntity(id = "history-task", title = "History", createdAt = 1L, updatedAt = 1L)
        database.tasks().upsert(task)
        val completion = TaskCompletionEntity("history-1", task.id, 2L, true)
        database.taskCompletionHistory().insert(completion)
        assertEquals(listOf(completion), database.taskCompletionHistory().observeForTask(task.id).first())
        database.tasks().delete(task.id)
        assertEquals(emptyList<TaskCompletionEntity>(), database.taskCompletionHistory().observeForTask(task.id).first())
    }

    @Test
    fun taskRecordsCanBeInsertedObservedAndUpdated() = runBlocking {
        val task = TaskEntity(
            id = "room-task-1",
            title = "Room test",
            description = "Preserve record",
            isCompleted = false,
            priority = "high",
            dueAt = 1_800_000_000_000L,
            createdAt = 100L,
            updatedAt = 100L
        )
        database.tasks().upsert(task)
        assertEquals(task, database.tasks().findById(task.id))
        assertEquals(listOf(task), database.tasks().observeAll().first())

        val completed = task.copy(isCompleted = true, updatedAt = 200L)
        database.tasks().upsert(completed)
        assertEquals(completed, database.tasks().findById(task.id))
    }
}
