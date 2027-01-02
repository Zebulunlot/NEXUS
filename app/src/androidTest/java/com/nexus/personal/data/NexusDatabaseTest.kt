package com.nexus.personal.data

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.nexus.personal.data.local.NexusDatabase
import com.nexus.personal.data.local.NexusMigrations
import com.nexus.personal.data.local.entity.toEntity
import com.nexus.personal.data.repository.RoomAvailabilityRepository
import com.nexus.personal.data.repository.RoomGoalRepository
import com.nexus.personal.data.repository.RoomHabitRepository
import com.nexus.personal.data.repository.RoomTaskRepository
import com.nexus.personal.domain.planning.Goal
import com.nexus.personal.domain.planning.GoalMilestone
import com.nexus.personal.domain.planning.GoalStatus
import com.nexus.personal.domain.planning.Habit
import com.nexus.personal.domain.planning.HabitLog
import com.nexus.personal.domain.planning.HabitLogState
import com.nexus.personal.domain.planning.MonthlyObjective
import com.nexus.personal.domain.planning.TaskItem
import com.nexus.personal.domain.planning.TaskSource
import com.nexus.personal.domain.planning.TaskStatus
import com.nexus.personal.domain.planning.WeeklyAvailability
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class NexusDatabaseTest {

    @get:Rule
    val migrationHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        NexusDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    private lateinit var db: NexusDatabase
    private val now = Instant.parse("2026-12-30T12:00:00Z")

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, NexusDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun goal_crudAndArchive_preservesRecordInHistory() = runTest {
        val repo = RoomGoalRepository(db.goalDao(), db.milestoneDao(), db.goalProgressLogDao())
        val goal = Goal(
            id = "goal-1",
            title = "Build reading habit",
            category = "Learning",
            startDate = LocalDate.of(2026, 1, 1),
            endDate = LocalDate.of(2026, 12, 31),
            target = 12.0,
            currentValue = 3.0,
            createdAt = now,
            updatedAt = now
        )
        repo.saveGoal(goal)
        assertEquals(1, repo.observeActiveGoals().first().size)

        val updated = goal.copy(currentValue = 4.0, updatedAt = now.plusSeconds(60))
        repo.saveGoal(updated)
        assertEquals(4.0, repo.getGoal("goal-1")?.currentValue ?: 0.0, 0.0)

        repo.archiveGoal("goal-1", now.plusSeconds(120))
        assertTrue(repo.observeActiveGoals().first().isEmpty())
        val archived = repo.getGoal("goal-1")
        assertNotNull(archived)
        assertEquals(GoalStatus.ARCHIVED, archived?.status)
        assertNotNull(archived?.archivedAt)
    }

    @Test(expected = SQLiteConstraintException::class)
    fun deletingGoalWithMilestone_isRestrictedToProtectHistory() = runTest {
        val goal = Goal(
            id = "goal-restrict",
            title = "Protected Goal",
            category = "Craft",
            startDate = LocalDate.of(2026, 1, 1),
            endDate = LocalDate.of(2026, 12, 31),
            createdAt = now,
            updatedAt = now
        )
        val milestone = GoalMilestone(
            id = "ms-1",
            goalId = goal.id,
            title = "Milestone 1",
            createdAt = now,
            updatedAt = now
        )
        db.goalDao().upsert(goal.toEntity())
        db.milestoneDao().upsert(milestone.toEntity())

        // Raw delete should fail due to ON DELETE RESTRICT
        db.openHelper.writableDatabase.execSQL("DELETE FROM goals WHERE id = 'goal-restrict'")
    }

    @Test
    fun objectiveAndTask_relationshipsAndCompletionTimestampsWork() = runTest {
        val goal = Goal(
            id = "g-rel",
            title = "Ship Nexus",
            category = "Craft",
            startDate = LocalDate.of(2026, 1, 1),
            endDate = LocalDate.of(2026, 12, 31),
            createdAt = now,
            updatedAt = now
        )
        val objective = MonthlyObjective(
            id = "obj-1",
            annualGoalId = goal.id,
            year = 2026,
            month = 12,
            title = "Finish Phase 02",
            createdAt = now,
            updatedAt = now
        )
        db.goalDao().upsert(goal.toEntity())
        db.monthlyObjectiveDao().upsert(objective.toEntity())

        val taskRepo = RoomTaskRepository(db.taskDao())
        val task = TaskItem(
            id = "t-1",
            objectiveId = objective.id,
            goalId = goal.id,
            title = "Verify schema export",
            dueDate = LocalDate.of(2026, 12, 30),
            estimatedDurationMinutes = 30,
            source = TaskSource.MANUAL,
            createdAt = now,
            updatedAt = now
        )
        taskRepo.saveTask(task)
        assertEquals(1, taskRepo.observeTasksForObjective(objective.id).first().size)

        taskRepo.setTaskCompleted(task.id, completed = true, now = now.plusSeconds(300))
        val done = taskRepo.getTask(task.id)
        assertEquals(TaskStatus.COMPLETED, done?.status)
        assertNotNull(done?.completedAt)

        taskRepo.setTaskCompleted(task.id, completed = false, now = now.plusSeconds(600))
        val reopened = taskRepo.getTask(task.id)
        assertEquals(TaskStatus.PENDING, reopened?.status)
        assertNull(reopened?.completedAt)
    }

    @Test
    fun habitLog_preventsDuplicateEntriesForSameHabitAndDate() = runTest {
        val habitRepo = RoomHabitRepository(db.habitDao())
        val habit = Habit(
            id = "h-1",
            title = "Morning walk",
            startDate = LocalDate.of(2026, 12, 1),
            createdAt = now,
            updatedAt = now
        )
        habitRepo.saveHabit(habit)

        val date = LocalDate.of(2026, 12, 30)
        val firstRow = db.habitDao().insertLogIgnoreDuplicate(
            HabitLog(
                id = "log-1",
                habitId = habit.id,
                logDate = date,
                state = HabitLogState.PARTIAL,
                createdAt = now
            ).toEntity()
        )
        val duplicateRow = db.habitDao().insertLogIgnoreDuplicate(
            HabitLog(
                id = "log-2",
                habitId = habit.id,
                logDate = date,
                state = HabitLogState.COMPLETED,
                createdAt = now.plusSeconds(10)
            ).toEntity()
        )
        assertTrue(firstRow != -1L)
        assertEquals(-1L, duplicateRow)

        // Repository updates the single day's log in place rather than inserting a duplicate
        habitRepo.recordHabitLog(
            habitId = habit.id,
            logDate = date,
            state = HabitLogState.COMPLETED,
            note = "Updated note",
            now = now.plusSeconds(60)
        )
        val logs = habitRepo.observeLogsForRange(habit.id, date, date).first()
        assertEquals(1, logs.size)
        assertEquals(HabitLogState.COMPLETED, logs.first().state)
        assertEquals("Updated note", logs.first().note)
    }

    @Test
    fun weeklyAvailability_copyPreviousWeekOrTemplate() = runTest {
        val repo = RoomAvailabilityRepository(db.weeklyAvailabilityDao())
        val prevWeek = WeeklyAvailability(
            id = "wk-prev",
            weekStartDate = LocalDate.of(2026, 12, 21), // Monday
            mondayMinutes = 60,
            tuesdayMinutes = 60,
            wednesdayMinutes = 45,
            thursdayMinutes = 60,
            fridayMinutes = 30,
            saturdayMinutes = 90,
            sundayMinutes = 0,
            createdAt = now,
            updatedAt = now
        )
        repo.saveWeek(prevWeek)

        val targetWeekStart = LocalDate.of(2026, 12, 28) // Monday
        val copied = repo.copyPreviousWeekOrTemplate(targetWeekStart, now.plusSeconds(60))
        assertNotNull(copied)
        assertEquals(targetWeekStart, copied?.weekStartDate)
        assertEquals(prevWeek.totalMinutes, copied?.totalMinutes)
    }

    @Test
    fun migrate1To2_preservesExistingGoalsAndAddsProgressLogsTable() {
        val testDbName = "migration-test-nexus"
        migrationHelper.createDatabase(testDbName, 1).apply {
            execSQL(
                """
                INSERT INTO goals (
                    id, title, description, category, start_date, end_date,
                    status, measurement_type, unit, baseline, target, current_value,
                    progress_method, created_at, updated_at, archived_at
                ) VALUES (
                    'g-mig-1', 'Existing goal', 'Preserved', 'Learning', '2026-01-01', '2026-12-31',
                    'ACTIVE', 'NUMERIC', 'books', 0.0, 12.0, NULL,
                    'MANUAL_VALUE', 1735560000000, 1735560000000, NULL
                )
                """.trimIndent()
            )
            close()
        }

        val migrated = migrationHelper.runMigrationsAndValidate(
            testDbName,
            2,
            true,
            NexusMigrations.MIGRATION_1_2
        )
        migrated.query("SELECT title FROM goals WHERE id = 'g-mig-1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Existing goal", cursor.getString(0))
        }
        migrated.close()
    }

    @Test
    fun migrate2To3_preservesPlanningDataAndAddsFinanceTables() {
        val testDbName = "migration-test-nexus-v3"
        migrationHelper.createDatabase(testDbName, 2).apply {
            execSQL(
                """
                INSERT INTO goals (
                    id, title, description, category, start_date, end_date,
                    status, measurement_type, unit, baseline, target, current_value,
                    progress_method, created_at, updated_at, archived_at
                ) VALUES (
                    'g-v2-1', 'Preserved v2 goal', '', 'Finance', '2026-01-01', '2026-12-31',
                    'ACTIVE', 'NUMERIC', 'books', 0.0, 12.0, 3.0,
                    'MANUAL_VALUE', 1735560000000, 1735560000000, NULL
                )
                """.trimIndent()
            )
            close()
        }

        val migrated = migrationHelper.runMigrationsAndValidate(
            testDbName,
            3,
            true,
            NexusMigrations.MIGRATION_2_3
        )
        migrated.query("SELECT title FROM goals WHERE id = 'g-v2-1'").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Preserved v2 goal", cursor.getString(0))
        }
        migrated.close()
    }
}
