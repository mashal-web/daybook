package com.mashal.daybook.data.tasks

import com.mashal.daybook.database.TaskDao
import com.mashal.daybook.database.TaskEntity
import kotlinx.coroutines.flow.Flow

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

class RoomTaskRepository(private val dao: TaskDao) : TaskRepository {
    override fun observeTasks(): Flow<List<Task>> =
        dao.observeAll().let { source ->
            kotlinx.coroutines.flow.map(source) { rows -> rows.map(TaskEntity::toDomain) }
        }

    override suspend fun save(task: Task) {
        val now = System.currentTimeMillis()
        val previous = dao.findById(task.id)
        dao.upsert(task.toEntity(createdAt = previous?.createdAt ?: now, updatedAt = now))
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
