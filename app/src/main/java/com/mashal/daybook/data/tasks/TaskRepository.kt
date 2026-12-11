package com.mashal.daybook.data.tasks

import androidx.room.withTransaction
import com.mashal.daybook.database.DaybookDatabase
import com.mashal.daybook.database.TaskCompletionEntity
import com.mashal.daybook.database.TaskEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class Task(
    val id: String,
    val title: String,
    val description: String,
    val completed: Boolean,
    val priority: String,
    val dueAt: Long?
)

interface TaskRepository {
    fun observeTasks(): Flow<List<Task>>
    suspend fun save(task: Task)
    suspend fun delete(id: String)
}

class RoomTaskRepository(private val database: DaybookDatabase) : TaskRepository {
    private val dao get() = database.tasks()
    override fun observeTasks(): Flow<List<Task>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun save(task: Task) {
        val now = System.currentTimeMillis()
        database.withTransaction {
            val previous = dao.findById(task.id)
            val created = previous?.createdAt ?: now
            dao.upsert(task.toEntity(created, now))
            if (previous != null && previous.isCompleted != task.completed) {
                database.taskCompletionHistory().insert(TaskCompletionEntity(
                    id = java.util.UUID.randomUUID().toString(),
                    taskId = task.id,
                    completedAt = now,
                    completed = task.completed
                ))
            }
        }
    }

    override suspend fun delete(id: String) = dao.delete(id)
}

private fun TaskEntity.toDomain() = Task(id, title, description, isCompleted, priority, dueAt)

private fun Task.toEntity(createdAt: Long, updatedAt: Long) = TaskEntity(
    id = id,
    title = title.trim(),
    description = description,
    isCompleted = completed,
    priority = priority,
    dueAt = dueAt,
    createdAt = createdAt,
    updatedAt = updatedAt
)
