package com.nexus.personal.data.repository

import com.nexus.personal.data.local.dao.GoalDao
import com.nexus.personal.data.local.dao.GoalProgressLogDao
import com.nexus.personal.data.local.dao.HabitDao
import com.nexus.personal.data.local.dao.MilestoneDao
import com.nexus.personal.data.local.dao.MonthlyObjectiveDao
import com.nexus.personal.data.local.dao.TaskDao
import com.nexus.personal.data.local.dao.WeeklyAvailabilityDao
import com.nexus.personal.data.local.entity.toDomain
import com.nexus.personal.data.local.entity.toEntity
import com.nexus.personal.domain.planning.Goal
import com.nexus.personal.domain.planning.GoalMilestone
import com.nexus.personal.domain.planning.GoalProgressLog
import com.nexus.personal.domain.planning.GoalStatus
import com.nexus.personal.domain.planning.Habit
import com.nexus.personal.domain.planning.HabitLog
import com.nexus.personal.domain.planning.HabitLogState
import com.nexus.personal.domain.planning.MonthlyObjective
import com.nexus.personal.domain.planning.TaskItem
import com.nexus.personal.domain.planning.TaskStatus
import com.nexus.personal.domain.planning.WeeklyAvailability
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate

class RoomGoalRepository(
    private val goalDao: GoalDao,
    private val milestoneDao: MilestoneDao,
    private val progressLogDao: GoalProgressLogDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : GoalRepository {
    override fun observeActiveGoals(): Flow<List<Goal>> =
        goalDao.observeNonArchived().map { list -> list.map { it.toDomain() } }

    override fun observeAllGoals(): Flow<List<Goal>> =
        goalDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeMilestones(goalId: String): Flow<List<GoalMilestone>> =
        milestoneDao.observeForGoal(goalId).map { list -> list.map { it.toDomain() } }

    override fun observeProgressLogs(goalId: String): Flow<List<GoalProgressLog>> =
        progressLogDao.observeForGoal(goalId).map { list -> list.map { it.toDomain() } }

    override suspend fun getGoal(id: String): Goal? = withContext(ioDispatcher) {
        goalDao.getById(id)?.toDomain()
    }

    override suspend fun saveGoal(goal: Goal) = withContext(ioDispatcher) {
        goalDao.upsert(goal.toEntity())
    }

    override suspend fun setGoalStatus(id: String, status: GoalStatus, now: Instant) =
        withContext(ioDispatcher) {
            val archivedAt = if (status == GoalStatus.ARCHIVED) now else null
            goalDao.updateStatus(
                id = id,
                status = status,
                archivedAt = archivedAt,
                updatedAt = now
            )
        }

    override suspend fun archiveGoal(id: String, now: Instant) = withContext(ioDispatcher) {
        goalDao.archive(id = id, archivedAt = now, updatedAt = now)
    }

    override suspend fun recordProgress(
        goalId: String,
        recordedDate: LocalDate,
        value: Double,
        note: String,
        now: Instant
    ): GoalProgressLog = withContext(ioDispatcher) {
        val log = GoalProgressLog(
            goalId = goalId,
            recordedDate = recordedDate,
            value = value,
            note = note.trim(),
            createdAt = now
        )
        progressLogDao.insert(log.toEntity())
        goalDao.updateCurrentValue(id = goalId, currentValue = value, updatedAt = now)
        log
    }

    override suspend fun saveMilestone(milestone: GoalMilestone) = withContext(ioDispatcher) {
        milestoneDao.upsert(milestone.toEntity())
    }

    override suspend fun deleteMilestone(id: String) = withContext(ioDispatcher) {
        milestoneDao.deleteById(id)
    }
}

class RoomMonthlyObjectiveRepository(
    private val objectiveDao: MonthlyObjectiveDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : MonthlyObjectiveRepository {
    override fun observeForMonth(year: Int, month: Int): Flow<List<MonthlyObjective>> =
        objectiveDao.observeForMonth(year, month).map { list -> list.map { it.toDomain() } }

    override fun observeForGoal(goalId: String): Flow<List<MonthlyObjective>> =
        objectiveDao.observeForGoal(goalId).map { list -> list.map { it.toDomain() } }

    override suspend fun getObjective(id: String): MonthlyObjective? = withContext(ioDispatcher) {
        objectiveDao.getById(id)?.toDomain()
    }

    override suspend fun saveObjective(objective: MonthlyObjective) = withContext(ioDispatcher) {
        objectiveDao.upsert(objective.toEntity())
    }

    override suspend fun archiveObjective(id: String, now: Instant) = withContext(ioDispatcher) {
        objectiveDao.archive(id = id, archivedAt = now, updatedAt = now)
    }
}

class RoomTaskRepository(
    private val taskDao: TaskDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : TaskRepository {
    override fun observeTasksForDate(date: LocalDate): Flow<List<TaskItem>> =
        taskDao.observeForDate(date).map { list -> list.map { it.toDomain() } }

    override fun observeTasksForObjective(objectiveId: String): Flow<List<TaskItem>> =
        taskDao.observeForObjective(objectiveId).map { list -> list.map { it.toDomain() } }

    override fun observeActiveTasks(): Flow<List<TaskItem>> =
        taskDao.observeActive().map { list -> list.map { it.toDomain() } }

    override suspend fun getTask(id: String): TaskItem? = withContext(ioDispatcher) {
        taskDao.getById(id)?.toDomain()
    }

    override suspend fun saveTask(task: TaskItem) = withContext(ioDispatcher) {
        taskDao.upsert(task.toEntity())
    }

    override suspend fun setTaskCompleted(id: String, completed: Boolean, now: Instant) =
        withContext(ioDispatcher) {
            taskDao.updateCompletion(
                id = id,
                status = if (completed) TaskStatus.COMPLETED else TaskStatus.PENDING,
                completedAt = if (completed) now else null,
                updatedAt = now
            )
        }

    override suspend fun archiveTask(id: String, now: Instant) = withContext(ioDispatcher) {
        taskDao.updateCompletion(
            id = id,
            status = TaskStatus.ARCHIVED,
            completedAt = null,
            updatedAt = now
        )
    }
}

class RoomHabitRepository(
    private val habitDao: HabitDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : HabitRepository {
    override fun observeActiveHabits(): Flow<List<Habit>> =
        habitDao.observeNonArchived().map { list -> list.map { it.toDomain() } }

    override fun observeLogsForDate(date: LocalDate): Flow<List<HabitLog>> =
        habitDao.observeLogsForDate(date).map { list -> list.map { it.toDomain() } }

    override fun observeLogsForRange(
        habitId: String,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<HabitLog>> =
        habitDao.observeLogsForRange(habitId, startDate, endDate).map { list ->
            list.map { it.toDomain() }
        }

    override fun observeAllLogsForRange(
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<HabitLog>> =
        habitDao.observeAllLogsForRange(startDate, endDate).map { list ->
            list.map { it.toDomain() }
        }

    override suspend fun saveHabit(habit: Habit) = withContext(ioDispatcher) {
        habitDao.upsertHabit(habit.toEntity())
    }

    override suspend fun archiveHabit(id: String, now: Instant) = withContext(ioDispatcher) {
        habitDao.archiveHabit(id = id, archivedAt = now, updatedAt = now)
    }

    override suspend fun recordHabitLog(
        habitId: String,
        logDate: LocalDate,
        state: HabitLogState,
        amount: Double?,
        note: String,
        now: Instant
    ): HabitLog = withContext(ioDispatcher) {
        val existing = habitDao.getLogForDate(habitId, logDate)
        val updated = if (existing != null) {
            existing.toDomain().copy(
                state = state,
                amount = amount,
                note = note
            )
        } else {
            HabitLog(
                habitId = habitId,
                logDate = logDate,
                state = state,
                amount = amount,
                note = note,
                createdAt = now
            )
        }
        habitDao.upsertLog(updated.toEntity())
        updated
    }
}

class RoomAvailabilityRepository(
    private val availabilityDao: WeeklyAvailabilityDao,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : AvailabilityRepository {
    override fun observeWeek(weekStartDate: LocalDate): Flow<WeeklyAvailability?> =
        availabilityDao.observeForWeek(weekStartDate).map { it?.toDomain() }

    override suspend fun getWeek(weekStartDate: LocalDate): WeeklyAvailability? =
        withContext(ioDispatcher) {
            availabilityDao.getForWeek(weekStartDate)?.toDomain()
        }

    override suspend fun saveWeek(availability: WeeklyAvailability) = withContext(ioDispatcher) {
        availabilityDao.upsert(availability.toEntity())
    }

    override suspend fun copyPreviousWeekOrTemplate(
        targetWeekStart: LocalDate,
        now: Instant
    ): WeeklyAvailability? = withContext(ioDispatcher) {
        val source = availabilityDao.getLatestBefore(targetWeekStart)
            ?: availabilityDao.getTemplate()
            ?: return@withContext null
        val copied = source.toDomain().copyForWeek(
            newWeekStartDate = targetWeekStart,
            now = now
        )
        availabilityDao.upsert(copied.toEntity())
        copied
    }
}
