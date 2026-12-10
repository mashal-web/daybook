package com.mashal.daybook.database

import com.mashal.daybook.data.RoomFocusSessionRepository
import com.mashal.daybook.data.RoomHabitRepository
import com.mashal.daybook.data.RoomAttendanceRepository
import com.mashal.daybook.data.RoomSleepRepository
import com.mashal.daybook.data.RoomStudyRepository
import com.mashal.daybook.data.RoomWaterRepository
import com.mashal.daybook.data.RoomWellbeingRepository
import com.mashal.daybook.data.tasks.RoomTaskRepository
import com.mashal.daybook.data.tasks.Task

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
    fun habitStudyAttendanceAndWellbeingRecordsPersist() = runBlocking {
        database.habits().upsert(HabitEntity("habit-1", "Read", createdAt = 1L, updatedAt = 1L))
        val habit = HabitCompletionEntity("habit-day-1", "habit-1", "2026-12-10", 2L)
        database.habitCompletions().upsert(habit)
        assertEquals(listOf(habit), database.habitCompletions().observeForHabit("habit-1").first())

        database.courses().upsert(CourseEntity("course-1", "Mathematics", createdAt = 1L, updatedAt = 1L))
        val attendance = AttendanceRecordEntity("attendance-1", "course-1", "2026-12-10", true)
        database.attendance().upsert(attendance)
        assertEquals(listOf(attendance), database.attendance().observeForCourse("course-1").first())

        val sleep = SleepRecordEntity("sleep-1", 10L, 20L, "Asia/Karachi")
        database.sleepRecords().upsert(sleep)
        assertEquals(listOf(sleep), database.sleepRecords().observeAll().first())

        val checkin = WellbeingCheckInEntity("checkin-1", 30L, 4, 3)
        database.wellbeing().upsert(checkin)
        assertEquals(listOf(checkin), database.wellbeing().observeAll().first())
        database.waterIntake().upsert(WaterIntakeEntity("water-1", "2026-12-10", 500, 40L))
        assertEquals(500, database.waterIntake().findForDate("2026-12-10")?.amountMl)
    }

    @Test
    fun repositoryRecordsCompletionAndUndoHistory() = runBlocking {
        val repository = RoomTaskRepository(database)
        val task = Task("repository-task", "Persist task", "", false, "normal", null)
        repository.save(task)
        repository.save(task.copy(completed = true))
        repository.save(task.copy(completed = false))
        val history = database.taskCompletionHistory().observeForTask(task.id).first()
        assertEquals(2, history.size)
        assertEquals(setOf(true, false), history.map { it.completed }.toSet())
    }

    @Test
    fun featureRepositoriesValidateAndPersistUserEnteredRecords() = runBlocking {
        val date = java.time.LocalDate.parse("2026-12-10")
        val focus = RoomFocusSessionRepository(database.focusSessions())
        val savedFocus = focus.record("focus-repo-1", 1_000L, 61_000L, "Math")
        assertEquals(60L, savedFocus.durationSeconds)
        assertEquals(1, focus.observeAll().first().size)

        val habits = RoomHabitRepository(database.habitCompletions())
        database.habits().upsert(HabitEntity("repo-habit", "Read", createdAt = 1L, updatedAt = 1L))
        habits.setCompleted("repo-habit", date, true, 100L)
        habits.setCompleted("repo-habit", date, true, 101L)
        assertEquals(1, database.habitCompletions().observeForHabit("repo-habit").first().size)

        database.courses().upsert(CourseEntity("repo-course", "Physics", createdAt = 1L, updatedAt = 1L))
        val attendance = RoomAttendanceRepository(database.attendance())
        attendance.mark("repo-course", date, true)
        assertEquals(true, database.attendance().observeForCourse("repo-course").first().single().attended)

        val studies = RoomStudyRepository(database.studySessions())
        val study = studies.record("repo-course", null, "Revision", 1_000L, 3_601_000L)
        assertEquals(3600L, study.durationSeconds)

        val sleep = RoomSleepRepository(database.sleepRecords())
        val sleepRecord = sleep.record(1_000L, 28_801_000L, "Asia/Karachi")
        assertEquals(480L, (sleepRecord.sleepEndedAt - sleepRecord.sleepStartedAt) / 60_000L)

        val wellbeing = RoomWellbeingRepository(database.wellbeing())
        wellbeing.checkIn(200L, 4, 3)
        assertEquals(1, database.wellbeing().observeAll().first().size)

        val water = RoomWaterRepository(database.waterIntake())
        assertEquals(250, water.add(date, 250))
        assertEquals(750, water.add(date, 500))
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
    @Test
    fun widgetQueriesAreDateBoundedAndWaterAddRollsBackOnOverflow() = runBlocking {
        val start = 1_800_000_000_000L
        val end = start + 86_400_000L
        val undated = TaskEntity("widget-undated", "No due date", createdAt = 1L, updatedAt = 1L)
        val today = TaskEntity("widget-today", "Due today", dueAt = start + 1L, createdAt = 2L, updatedAt = 2L)
        val tomorrow = TaskEntity("widget-tomorrow", "Due tomorrow", dueAt = end + 1L, createdAt = 3L, updatedAt = 3L)
        database.tasks().upsert(undated)
        database.tasks().upsert(today)
        database.tasks().upsert(tomorrow)
        assertEquals(setOf(undated.id, today.id), database.tasks().tasksForWidget(start, end).map { it.id }.toSet())

        val date = "2026-12-10"
        assertEquals(300, database.waterIntake().addToDate(date, 100, 1L).let { database.waterIntake().addToDate(date, 200, 2L) })
        database.waterIntake().upsert(WaterIntakeEntity("water:$date", date, Int.MAX_VALUE, 3L))
        try {
            database.waterIntake().addToDate(date, 1, 4L)
            throw AssertionError("Overflow should be rejected")
        } catch (_: ArithmeticException) {
            assertEquals(Int.MAX_VALUE, database.waterIntake().findForDate(date)?.amountMl)
        }
    }

}
