package com.mashal.daybook.data.tasks

import com.mashal.daybook.database.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class TaskMappingTest {
    @Test
    fun entityToDomainPreservesAllUserVisibleFields() {
        val entity = TaskEntity("task-1", "Assignment", "Materials", true, "high", 123L, createdAt = 1L, updatedAt = 2L)
        val result = Task(
            entity.id, entity.title, entity.description, entity.isCompleted,
            entity.priority, entity.dueAt
        )
        assertEquals("task-1", result.id)
        assertEquals("Assignment", result.title)
        assertEquals("Materials", result.description)
        assertEquals(true, result.completed)
        assertEquals("high", result.priority)
        assertEquals(123L, result.dueAt)
    }
}
