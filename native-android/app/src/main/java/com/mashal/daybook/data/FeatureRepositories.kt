package com.mashal.daybook.data

import com.mashal.daybook.database.AttendanceDao
import com.mashal.daybook.database.AttendanceRecordEntity
import com.mashal.daybook.database.FocusSessionDao
import com.mashal.daybook.database.FocusSessionEntity
import com.mashal.daybook.database.HabitCompletionDao
import com.mashal.daybook.database.HabitCompletionEntity
import com.mashal.daybook.database.SleepRecordDao
import com.mashal.daybook.database.SleepRecordEntity
import com.mashal.daybook.database.StudySessionDao
import com.mashal.daybook.database.StudySessionEntity
import com.mashal.daybook.database.WaterIntakeDao
import com.mashal.daybook.database.WaterIntakeEntity
import com.mashal.daybook.database.WellbeingDao
import com.mashal.daybook.database.WellbeingCheckInEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class RoomHabitRepository(private val dao: HabitCompletionDao) {
    fun observeHistory(habitId: String): Flow<List<HabitCompletionEntity>> = dao.observeForHabit(habitId)

    suspend fun setCompleted(habitId: String, date: LocalDate, completed: Boolean, completedAt: Long = System.currentTimeMillis()) {
        require(habitId.isNotBlank())
        if (completed) dao.upsert(HabitCompletionEntity("habit:$habitId:$date", habitId, date.toString(), completedAt))
        else dao.deleteForDate(habitId, date.toString())
    }
}

class RoomStudyRepository(private val dao: StudySessionDao) {
    fun observeAll(): Flow<List<StudySessionEntity>> = dao.observeAll()
    fun observeForCourse(courseId: String): Flow<List<StudySessionEntity>> = dao.observeForCourse(courseId)

    suspend fun record(
        courseId: String?,
        focusSessionId: String?,
        title: String,
        startedAt: Long,
        endedAt: Long,
        note: String = ""
    ): StudySessionEntity {
        require(title.isNotBlank() && title.length <= 120)
        require(endedAt > startedAt) { "A study session must end after it starts." }
        require(note.length <= 500)
        val row = StudySessionEntity(
            id = focusSessionId?.let { "study:$it" } ?: UUID.randomUUID().toString(),
            courseId = courseId,
            focusSessionId = focusSessionId,
            title = title.trim(),
            startedAt = startedAt,
            endedAt = endedAt,
            durationSeconds = (endedAt - startedAt) / 1000L,
            note = note.trim()
        )
        dao.upsert(row)
        return row
    }

    suspend fun delete(id: String) = dao.delete(id)
}

class RoomAttendanceRepository(private val dao: AttendanceDao) {
    fun observe(courseId: String): Flow<List<AttendanceRecordEntity>> = dao.observeForCourse(courseId)

    suspend fun mark(courseId: String, date: LocalDate, attended: Boolean, note: String = "") {
        require(courseId.isNotBlank() && note.length <= 300)
        dao.upsert(AttendanceRecordEntity("attendance:$courseId:$date", courseId, date.toString(), attended, note.trim()))
    }
}

class RoomSleepRepository(private val dao: SleepRecordDao) {
    fun observe(): Flow<List<SleepRecordEntity>> = dao.observeAll()

    suspend fun record(startedAt: Long, endedAt: Long, timezone: String, note: String = ""): SleepRecordEntity {
        require(endedAt > startedAt) { "Sleep end must be after sleep start." }
        require((endedAt - startedAt) <= 24L * 60L * 60L * 1000L) { "Sleep records cannot exceed 24 hours." }
        ZoneId.of(timezone)
        require(note.length <= 500)
        val value = SleepRecordEntity(UUID.randomUUID().toString(), startedAt, endedAt, timezone, note.trim())
        dao.upsert(value)
        return value
    }
}

class RoomWellbeingRepository(private val dao: WellbeingDao) {
    fun observe(): Flow<List<WellbeingCheckInEntity>> = dao.observeAll()

    suspend fun checkIn(recordedAt: Long, mood: Int, energy: Int, note: String = "") {
        require(mood in 1..5 && energy in 1..5) { "Mood and energy must be rated from 1 to 5." }
        require(note.length <= 500)
        dao.upsert(WellbeingCheckInEntity(UUID.randomUUID().toString(), recordedAt, mood, energy, note.trim()))
    }
}

class RoomWaterRepository(private val dao: WaterIntakeDao) {
    suspend fun add(date: LocalDate, amountMl: Int, updatedAt: Long = System.currentTimeMillis()): Int {
        require(amountMl > 0) { "Water amount must be positive." }
        val previous = dao.findForDate(date.toString())
        val total = Math.addExact(previous?.amountMl ?: 0, amountMl)
        dao.upsert(WaterIntakeEntity(previous?.id ?: "water:$date", date.toString(), total, updatedAt))
        return total
    }

    suspend fun set(date: LocalDate, amountMl: Int, updatedAt: Long = System.currentTimeMillis()) {
        require(amountMl >= 0)
        val previous = dao.findForDate(date.toString())
        dao.upsert(WaterIntakeEntity(previous?.id ?: "water:$date", date.toString(), amountMl, updatedAt))
    }
}

class RoomFocusSessionRepository(private val dao: FocusSessionDao) {
    fun observeAll(): Flow<List<FocusSessionEntity>> = dao.observeAll()
    suspend fun record(id: String, startedAt: Long, endedAt: Long, note: String = "", projectId: String? = null): FocusSessionEntity {
        require(id.isNotBlank() && endedAt > startedAt) { "A focus session must have a valid start and end." }
        require(note.length <= 500)
        val row = FocusSessionEntity(id, startedAt, endedAt, (endedAt - startedAt) / 1000L, note.trim(), projectId)
        dao.insert(row)
        return row
    }
}
