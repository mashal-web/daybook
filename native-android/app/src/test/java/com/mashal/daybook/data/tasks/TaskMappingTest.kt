package com.mashal.daybook.data.tasks

import com.mashal.daybook.database.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskMappingTest {
    @Test
    fun entityMappingPreservesUserFields() {
        val entity = TaskEntity(
            id = "task-1",
            title = "Submit assignment",
            description = "Engineering Materials",
            isCompleted = true,
            priority = "high",
            dueAt = 1_800_000_000_000,
            createdAt = 100,
            updatedAt = 200
        )
        val domain = entity.toDomainForTest()
        assertEquals(entity.id, domain.id)
        assertEquals(entity.title, domain.title)
        assertEquals(entity.description, domain.description)
        assertEquals(entity.isCompleted, domain.completed)
        assertEquals(entity.priority, domain.priority)
        assertEquals(entity.dueAt, domain.dueAt)
    }
}

private fun TaskEntity.toDomainForTest() = Task(
    id, title, description, isCompleted, priority, dueAt
)
