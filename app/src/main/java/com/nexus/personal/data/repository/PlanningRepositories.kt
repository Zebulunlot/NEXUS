package com.nexus.personal.data.repository

import com.nexus.personal.domain.planning.Goal
import com.nexus.personal.domain.planning.GoalMilestone
import com.nexus.personal.domain.planning.GoalProgressLog
import com.nexus.personal.domain.planning.GoalStatus
import com.nexus.personal.domain.planning.Habit
import com.nexus.personal.domain.planning.HabitLog
import com.nexus.personal.domain.planning.HabitLogState
import com.nexus.personal.domain.planning.MonthlyObjective
import com.nexus.personal.domain.planning.TaskItem
import com.nexus.personal.domain.planning.WeeklyAvailability
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

interface GoalRepository {
    fun observeActiveGoals(): Flow<List<Goal>>
    fun observeAllGoals(): Flow<List<Goal>>
    fun observeMilestones(goalId: String): Flow<List<GoalMilestone>>
    fun observeProgressLogs(goalId: String): Flow<List<GoalProgressLog>>
    suspend fun getGoal(id: String): Goal?
    suspend fun saveGoal(goal: Goal)
    suspend fun setGoalStatus(id: String, status: GoalStatus, now: Instant)
    suspend fun archiveGoal(id: String, now: Instant)
    suspend fun recordProgress(
        goalId: String,
        recordedDate: LocalDate,
        value: Double,
        note: String,
        now: Instant
    ): GoalProgressLog
    suspend fun saveMilestone(milestone: GoalMilestone)
    suspend fun deleteMilestone(id: String)
}

interface MonthlyObjectiveRepository {
    fun observeForMonth(year: Int, month: Int): Flow<List<MonthlyObjective>>
    fun observeForGoal(goalId: String): Flow<List<MonthlyObjective>>
    suspend fun getObjective(id: String): MonthlyObjective?
    suspend fun saveObjective(objective: MonthlyObjective)
    suspend fun archiveObjective(id: String, now: Instant)
}

interface TaskRepository {
    fun observeTasksForDate(date: LocalDate): Flow<List<TaskItem>>
    fun observeTasksForObjective(objectiveId: String): Flow<List<TaskItem>>
    fun observeActiveTasks(): Flow<List<TaskItem>>
    suspend fun getTask(id: String): TaskItem?
    suspend fun saveTask(task: TaskItem)
    suspend fun setTaskCompleted(id: String, completed: Boolean, now: Instant)
    suspend fun archiveTask(id: String, now: Instant)
}

interface HabitRepository {
    fun observeActiveHabits(): Flow<List<Habit>>
    fun observeLogsForDate(date: LocalDate): Flow<List<HabitLog>>
    fun observeLogsForRange(habitId: String, startDate: LocalDate, endDate: LocalDate): Flow<List<HabitLog>>
    fun observeAllLogsForRange(startDate: LocalDate, endDate: LocalDate): Flow<List<HabitLog>>
    suspend fun saveHabit(habit: Habit)
    suspend fun archiveHabit(id: String, now: Instant)

    /**
     * Records a single habit log for (habitId, logDate).
     * Updates the existing day's log in place so duplicate rows per habit/day cannot occur.
     */
    suspend fun recordHabitLog(
        habitId: String,
        logDate: LocalDate,
        state: HabitLogState,
        amount: Double? = null,
        note: String = "",
        now: Instant
    ): HabitLog
}

interface AvailabilityRepository {
    fun observeWeek(weekStartDate: LocalDate): Flow<WeeklyAvailability?>
    suspend fun getWeek(weekStartDate: LocalDate): WeeklyAvailability?
    suspend fun saveWeek(availability: WeeklyAvailability)

    /**
     * Copies availability from the most recent prior week, or falls back to the saved template.
     * Returns null if neither exists.
     */
    suspend fun copyPreviousWeekOrTemplate(targetWeekStart: LocalDate, now: Instant): WeeklyAvailability?
}
