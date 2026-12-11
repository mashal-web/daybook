package com.mashal.daybook.database

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "tasks", indices = [Index("dueAt"), Index("projectId")])
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val isCompleted: Boolean = false,
    val priority: String = "normal",
    val dueAt: Long? = null,
    val projectId: String? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "task_completion_history",
    foreignKeys = [ForeignKey(entity = TaskEntity::class, parentColumns = ["id"], childColumns = ["taskId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("taskId"), Index("completedAt")]
)
data class TaskCompletionEntity(
    @PrimaryKey val id: String,
    val taskId: String,
    val completedAt: Long,
    val completed: Boolean
)

@Entity(tableName = "calendar_events", indices = [Index("startsAt"), Index("endsAt"), Index("courseId")])
data class CalendarEventEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String = "",
    val startsAt: Long,
    val endsAt: Long,
    val timezone: String,
    val courseId: String? = null,
    val reminderMinutes: Int? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "projects", indices = [Index("status")])
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val status: String = "active",
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "courses", indices = [Index("code")])
data class CourseEntity(
    @PrimaryKey val id: String,
    val name: String,
    val code: String = "",
    val instructor: String = "",
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "habits", indices = [Index("archived")])
data class HabitEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val scheduleJson: String = "{}",
    val archived: Boolean = false,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "routines", indices = [Index("sortOrder")])
data class RoutineEntity(
    @PrimaryKey val id: String,
    val title: String,
    val timeOfDay: String = "",
    val scheduleJson: String = "{}",
    val sortOrder: Int = 0,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "focus_sessions", indices = [Index("startedAt"), Index("projectId")])
data class FocusSessionEntity(
    @PrimaryKey val id: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val durationSeconds: Long,
    val note: String = "",
    val projectId: String? = null
)

@Entity(
    tableName = "budget_transactions",
    foreignKeys = [
        ForeignKey(entity = AccountEntity::class, parentColumns = ["id"], childColumns = ["accountId"], onDelete = ForeignKey.RESTRICT),
        ForeignKey(entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("accountId"), Index("categoryId"), Index("occurredAt")]
)
data class BudgetTransactionEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val categoryId: String? = null,
    val amountMinor: Long,
    val currency: String = "PKR",
    val direction: String,
    val note: String = "",
    val occurredAt: Long,
    val createdAt: Long
)

@Entity(tableName = "accounts", indices = [Index("name", unique = true)])
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val openingBalanceMinor: Long = 0,
    val currency: String = "PKR",
    val createdAt: Long
)

@Entity(tableName = "categories", indices = [Index(value = ["name", "direction"], unique = true)])
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val direction: String,
    val createdAt: Long
)

@Entity(tableName = "savings_goals", indices = [Index("targetDate")])
data class SavingsGoalEntity(
    @PrimaryKey val id: String,
    val name: String,
    val targetAmountMinor: Long,
    val savedAmountMinor: Long = 0,
    val currency: String = "PKR",
    val targetDate: Long? = null,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(
    tableName = "assessments",
    foreignKeys = [ForeignKey(entity = CourseEntity::class, parentColumns = ["id"], childColumns = ["courseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("courseId"), Index("dueAt")]
)
data class AssessmentEntity(
    @PrimaryKey val id: String,
    val courseId: String,
    val title: String,
    val assessmentType: String = "other",
    val dueAt: Long? = null,
    val obtainedMarks: Double? = null,
    val totalMarks: Double? = null,
    val createdAt: Long,
    val updatedAt: Long
)


@Entity(
    tableName = "habit_completions",
    foreignKeys = [ForeignKey(entity = HabitEntity::class, parentColumns = ["id"], childColumns = ["habitId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("habitId"), Index(value = ["habitId", "localDate"], unique = true)]
)
data class HabitCompletionEntity(
    @PrimaryKey val id: String,
    val habitId: String,
    val localDate: String,
    val completedAt: Long
)

@Entity(
    tableName = "study_sessions",
    foreignKeys = [
        ForeignKey(entity = CourseEntity::class, parentColumns = ["id"], childColumns = ["courseId"], onDelete = ForeignKey.SET_NULL),
        ForeignKey(entity = FocusSessionEntity::class, parentColumns = ["id"], childColumns = ["focusSessionId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("courseId"), Index("startedAt"), Index(value = ["focusSessionId"], unique = true)]
)
data class StudySessionEntity(
    @PrimaryKey val id: String,
    val courseId: String?,
    val focusSessionId: String?,
    val title: String,
    val startedAt: Long,
    val endedAt: Long,
    val durationSeconds: Long,
    val note: String = ""
)

@Entity(
    tableName = "attendance_records",
    foreignKeys = [ForeignKey(entity = CourseEntity::class, parentColumns = ["id"], childColumns = ["courseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("courseId"), Index(value = ["courseId", "classDate"], unique = true)]
)
data class AttendanceRecordEntity(
    @PrimaryKey val id: String,
    val courseId: String,
    val classDate: String,
    val attended: Boolean,
    val note: String = ""
)

@Entity(tableName = "sleep_records", indices = [Index("sleepStartedAt"), Index("sleepEndedAt")])
data class SleepRecordEntity(
    @PrimaryKey val id: String,
    val sleepStartedAt: Long,
    val sleepEndedAt: Long,
    val timezone: String,
    val note: String = ""
)

@Entity(tableName = "wellbeing_checkins", indices = [Index("recordedAt")])
data class WellbeingCheckInEntity(
    @PrimaryKey val id: String,
    val recordedAt: Long,
    val mood: Int,
    val energy: Int,
    val note: String = ""
)

@Entity(tableName = "water_intake", indices = [Index(value = ["localDate"], unique = true)])
data class WaterIntakeEntity(
    @PrimaryKey val id: String,
    val localDate: String,
    val amountMl: Int,
    val updatedAt: Long
)

@Entity(tableName = "academic_records", indices = [Index("courseId"), Index("recordedAt")])
data class AcademicRecordEntity(
    @PrimaryKey val id: String,
    val courseId: String? = null,
    val label: String,
    val value: String,
    val recordedAt: Long,
    val metadataJson: String = "{}"
)

/** Non-destructive holding area for legacy SharedPreferences values until a typed importer validates them. */
@Entity(tableName = "legacy_imports", indices = [Index(value = ["sourceFile", "sourceKey"], unique = true)])
data class LegacyImportEntity(
    @PrimaryKey val id: String,
    val sourceFile: String,
    val sourceKey: String,
    val rawValueJson: String,
    val capturedAt: Long
)

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isCompleted, dueAt, createdAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>
    @Query("SELECT * FROM tasks WHERE dueAt IS NULL OR (dueAt >= :rangeStart AND dueAt < :rangeEnd) ORDER BY isCompleted, dueAt, createdAt DESC")
    suspend fun tasksForWidget(rangeStart: Long, rangeEnd: Long): List<TaskEntity>
    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): TaskEntity?
    @Upsert
    suspend fun upsert(task: TaskEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLegacy(values: List<TaskEntity>)
    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: String)
    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}

@Dao
interface TaskCompletionDao {
    @Query("SELECT * FROM task_completion_history WHERE taskId = :taskId ORDER BY completedAt DESC")
    fun observeForTask(taskId: String): Flow<List<TaskCompletionEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(value: TaskCompletionEntity)
}

@Dao
interface CalendarEventDao {
    @Query("SELECT * FROM calendar_events WHERE startsAt < :rangeEnd AND endsAt > :rangeStart ORDER BY startsAt")
    fun observeRange(rangeStart: Long, rangeEnd: Long): Flow<List<CalendarEventEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(event: CalendarEventEntity)
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLegacy(values: List<CalendarEventEntity>)
    @Query("DELETE FROM calendar_events WHERE id = :id")
    suspend fun delete(id: String)
    @Query("DELETE FROM calendar_events")
    suspend fun deleteAll()
}

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<ProjectEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: ProjectEntity)
    @Query("DELETE FROM projects WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface CourseDao {
    @Query("SELECT * FROM courses ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<CourseEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: CourseEntity)
    @Query("DELETE FROM courses WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY name COLLATE NOCASE")
    fun observeActive(): Flow<List<HabitEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: HabitEntity)
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines ORDER BY sortOrder, title COLLATE NOCASE")
    fun observeAll(): Flow<List<RoutineEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: RoutineEntity)
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<FocusSessionEntity>>
    @Query("SELECT COALESCE(SUM(durationSeconds), 0) FROM focus_sessions WHERE startedAt >= :rangeStart AND startedAt < :rangeEnd")
    suspend fun totalDurationInRange(rangeStart: Long, rangeEnd: Long): Long
    @Query("SELECT COALESCE(SUM(durationSeconds), 0) FROM focus_sessions WHERE startedAt >= :rangeStart AND startedAt < :rangeEnd")
    fun observeTotalDurationInRange(rangeStart: Long, rangeEnd: Long): Flow<Long>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(value: FocusSessionEntity)
    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAll()
}

@Dao
interface BudgetTransactionDao {
    @Query("SELECT * FROM budget_transactions ORDER BY occurredAt DESC")
    fun observeAll(): Flow<List<BudgetTransactionEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: BudgetTransactionEntity)
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY name COLLATE NOCASE")
    fun observeAll(): Flow<List<AccountEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: AccountEntity)
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY direction, name COLLATE NOCASE")
    fun observeAll(): Flow<List<CategoryEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: CategoryEntity)
}

@Dao
interface SavingsGoalDao {
    @Query("SELECT * FROM savings_goals ORDER BY targetDate")
    fun observeAll(): Flow<List<SavingsGoalEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: SavingsGoalEntity)
}

@Dao
interface AssessmentDao {
    @Query("SELECT * FROM assessments WHERE courseId = :courseId ORDER BY dueAt")
    fun observeForCourse(courseId: String): Flow<List<AssessmentEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: AssessmentEntity)
}

@Dao
interface AcademicRecordDao {
    @Query("SELECT * FROM academic_records ORDER BY recordedAt DESC")
    fun observeAll(): Flow<List<AcademicRecordEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: AcademicRecordEntity)
}


@Dao
interface HabitCompletionDao {
    @Query("SELECT * FROM habit_completions WHERE habitId = :habitId ORDER BY localDate DESC")
    fun observeForHabit(habitId: String): Flow<List<HabitCompletionEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: HabitCompletionEntity)
    @Query("DELETE FROM habit_completions WHERE habitId = :habitId AND localDate = :date")
    suspend fun deleteForDate(habitId: String, date: String)
}

@Dao
interface StudySessionDao {
    @Query("SELECT * FROM study_sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<StudySessionEntity>>
    @Query("SELECT * FROM study_sessions WHERE courseId = :courseId ORDER BY startedAt DESC")
    fun observeForCourse(courseId: String): Flow<List<StudySessionEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: StudySessionEntity)
    @Query("DELETE FROM study_sessions WHERE id = :id")
    suspend fun delete(id: String)
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_records WHERE courseId = :courseId ORDER BY classDate DESC")
    fun observeForCourse(courseId: String): Flow<List<AttendanceRecordEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: AttendanceRecordEntity)
}

@Dao
interface SleepRecordDao {
    @Query("SELECT * FROM sleep_records ORDER BY sleepStartedAt DESC")
    fun observeAll(): Flow<List<SleepRecordEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: SleepRecordEntity)
}

@Dao
interface WellbeingDao {
    @Query("SELECT * FROM wellbeing_checkins ORDER BY recordedAt DESC")
    fun observeAll(): Flow<List<WellbeingCheckInEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: WellbeingCheckInEntity)
}

@Dao
interface WaterIntakeDao {
    @Query("SELECT * FROM water_intake WHERE localDate = :date LIMIT 1")
    suspend fun findForDate(date: String): WaterIntakeEntity?
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(value: WaterIntakeEntity)

    @Transaction
    suspend fun addToDate(date: String, amountMl: Int, updatedAt: Long): Int {
        require(amountMl > 0) { "Water amount must be positive." }
        val previous = findForDate(date)
        val total = Math.addExact(previous?.amountMl ?: 0, amountMl)
        upsert(WaterIntakeEntity(previous?.id ?: "water:$date", date, total, updatedAt))
        return total
    }
}

@Dao
interface LegacyImportDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(values: List<LegacyImportEntity>)
    @Query("SELECT COUNT(*) FROM legacy_imports")
    suspend fun count(): Int
    @Query("SELECT * FROM legacy_imports ORDER BY sourceFile, sourceKey")
    suspend fun all(): List<LegacyImportEntity>
}

@Database(
    entities = [
        TaskEntity::class, TaskCompletionEntity::class, CalendarEventEntity::class, ProjectEntity::class, CourseEntity::class,
        HabitEntity::class, RoutineEntity::class, FocusSessionEntity::class,
        BudgetTransactionEntity::class, AccountEntity::class, CategoryEntity::class,
        SavingsGoalEntity::class, AssessmentEntity::class, AcademicRecordEntity::class,
        HabitCompletionEntity::class, StudySessionEntity::class, AttendanceRecordEntity::class,
        SleepRecordEntity::class, WellbeingCheckInEntity::class, WaterIntakeEntity::class,
        LegacyImportEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class DaybookDatabase : RoomDatabase() {
    abstract fun tasks(): TaskDao
    abstract fun taskCompletionHistory(): TaskCompletionDao
    abstract fun events(): CalendarEventDao
    abstract fun projects(): ProjectDao
    abstract fun courses(): CourseDao
    abstract fun habits(): HabitDao
    abstract fun routines(): RoutineDao
    abstract fun focusSessions(): FocusSessionDao
    abstract fun transactions(): BudgetTransactionDao
    abstract fun accounts(): AccountDao
    abstract fun categories(): CategoryDao
    abstract fun savingsGoals(): SavingsGoalDao
    abstract fun assessments(): AssessmentDao
    abstract fun academicRecords(): AcademicRecordDao
    abstract fun legacyImports(): LegacyImportDao
    abstract fun habitCompletions(): HabitCompletionDao
    abstract fun studySessions(): StudySessionDao
    abstract fun attendance(): AttendanceDao
    abstract fun sleepRecords(): SleepRecordDao
    abstract fun wellbeing(): WellbeingDao
    abstract fun waterIntake(): WaterIntakeDao

    companion object {
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS task_completion_history (
                    id TEXT NOT NULL PRIMARY KEY,
                    taskId TEXT NOT NULL,
                    completedAt INTEGER NOT NULL,
                    completed INTEGER NOT NULL,
                    FOREIGN KEY(taskId) REFERENCES tasks(id) ON UPDATE NO ACTION ON DELETE CASCADE
                )""")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_task_completion_history_taskId ON task_completion_history(taskId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_task_completion_history_completedAt ON task_completion_history(completedAt)")
            }
        }

        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE IF NOT EXISTS habit_completions (
                    id TEXT NOT NULL PRIMARY KEY, habitId TEXT NOT NULL, localDate TEXT NOT NULL, completedAt INTEGER NOT NULL,
                    FOREIGN KEY(habitId) REFERENCES habits(id) ON UPDATE NO ACTION ON DELETE CASCADE)""")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_habit_completions_habitId ON habit_completions(habitId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_habit_completions_habitId_localDate ON habit_completions(habitId, localDate)")
                db.execSQL("""CREATE TABLE IF NOT EXISTS study_sessions (
                    id TEXT NOT NULL PRIMARY KEY, courseId TEXT, focusSessionId TEXT, title TEXT NOT NULL,
                    startedAt INTEGER NOT NULL, endedAt INTEGER NOT NULL, durationSeconds INTEGER NOT NULL, note TEXT NOT NULL,
                    FOREIGN KEY(courseId) REFERENCES courses(id) ON UPDATE NO ACTION ON DELETE SET NULL,
                    FOREIGN KEY(focusSessionId) REFERENCES focus_sessions(id) ON UPDATE NO ACTION ON DELETE SET NULL)""")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_sessions_courseId ON study_sessions(courseId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_study_sessions_startedAt ON study_sessions(startedAt)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_study_sessions_focusSessionId ON study_sessions(focusSessionId)")
                db.execSQL("""CREATE TABLE IF NOT EXISTS attendance_records (
                    id TEXT NOT NULL PRIMARY KEY, courseId TEXT NOT NULL, classDate TEXT NOT NULL, attended INTEGER NOT NULL, note TEXT NOT NULL,
                    FOREIGN KEY(courseId) REFERENCES courses(id) ON UPDATE NO ACTION ON DELETE CASCADE)""")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_attendance_records_courseId ON attendance_records(courseId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_attendance_records_courseId_classDate ON attendance_records(courseId, classDate)")
                db.execSQL("""CREATE TABLE IF NOT EXISTS sleep_records (
                    id TEXT NOT NULL PRIMARY KEY, sleepStartedAt INTEGER NOT NULL, sleepEndedAt INTEGER NOT NULL, timezone TEXT NOT NULL, note TEXT NOT NULL)""")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sleep_records_sleepStartedAt ON sleep_records(sleepStartedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_sleep_records_sleepEndedAt ON sleep_records(sleepEndedAt)")
                db.execSQL("""CREATE TABLE IF NOT EXISTS wellbeing_checkins (
                    id TEXT NOT NULL PRIMARY KEY, recordedAt INTEGER NOT NULL, mood INTEGER NOT NULL, energy INTEGER NOT NULL, note TEXT NOT NULL)""")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_wellbeing_checkins_recordedAt ON wellbeing_checkins(recordedAt)")
                db.execSQL("""CREATE TABLE IF NOT EXISTS water_intake (
                    id TEXT NOT NULL PRIMARY KEY, localDate TEXT NOT NULL, amountMl INTEGER NOT NULL, updatedAt INTEGER NOT NULL)""")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_water_intake_localDate ON water_intake(localDate)")
            }
        }
    }

    @Transaction
    open suspend fun replaceLegacySnapshot(values: List<LegacyImportEntity>) {
        legacyImports().insertAll(values)
    }
}