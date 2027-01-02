package com.nexus.personal.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import com.nexus.personal.data.local.entity.GoalEntity
import com.nexus.personal.data.local.entity.GoalProgressLogEntity
import com.nexus.personal.data.local.entity.HabitEntity
import com.nexus.personal.data.local.entity.HabitLogEntity
import com.nexus.personal.data.local.entity.MilestoneEntity
import com.nexus.personal.data.local.entity.MonthlyObjectiveEntity
import com.nexus.personal.data.local.entity.TaskEntity
import com.nexus.personal.data.local.entity.WeeklyAvailabilityEntity
import com.nexus.personal.domain.planning.GoalStatus
import com.nexus.personal.domain.planning.HabitStatus
import com.nexus.personal.domain.planning.ObjectiveStatus
import com.nexus.personal.domain.planning.TaskStatus
import kotlinx.coroutines.flow.Flow
import java.time.Instant
import java.time.LocalDate

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals WHERE status != :excludedStatus ORDER BY start_date ASC, created_at ASC")
    fun observeNonArchived(excludedStatus: GoalStatus = GoalStatus.ARCHIVED): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals ORDER BY created_at DESC")
    fun observeAll(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): GoalEntity?

    @Upsert
    suspend fun upsert(goal: GoalEntity)

    @Update
    suspend fun update(goal: GoalEntity)

    @Query("UPDATE goals SET status = :status, archived_at = :archivedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateStatus(
        id: String,
        status: GoalStatus,
        archivedAt: Instant?,
        updatedAt: Instant
    )

    @Query("UPDATE goals SET current_value = :currentValue, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateCurrentValue(
        id: String,
        currentValue: Double?,
        updatedAt: Instant
    )

    @Query("UPDATE goals SET status = :status, archived_at = :archivedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun archive(
        id: String,
        archivedAt: Instant,
        updatedAt: Instant,
        status: GoalStatus = GoalStatus.ARCHIVED
    )
}

@Dao
interface GoalProgressLogDao {
    @Query("SELECT * FROM goal_progress_logs WHERE goal_id = :goalId ORDER BY recorded_date DESC, created_at DESC")
    fun observeForGoal(goalId: String): Flow<List<GoalProgressLogEntity>>

    @Query("SELECT * FROM goal_progress_logs WHERE goal_id = :goalId ORDER BY recorded_date DESC, created_at DESC")
    suspend fun getForGoal(goalId: String): List<GoalProgressLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(log: GoalProgressLogEntity)
}

@Dao
interface MilestoneDao {
    @Query("SELECT * FROM goal_milestones WHERE goal_id = :goalId ORDER BY due_date ASC, created_at ASC")
    fun observeForGoal(goalId: String): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM goal_milestones WHERE goal_id = :goalId ORDER BY due_date ASC, created_at ASC")
    suspend fun getForGoal(goalId: String): List<MilestoneEntity>

    @Upsert
    suspend fun upsert(milestone: MilestoneEntity)

    @Query("DELETE FROM goal_milestones WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface MonthlyObjectiveDao {
    @Query("SELECT * FROM monthly_objectives WHERE year = :year AND month = :month AND status != :excludedStatus ORDER BY created_at ASC")
    fun observeForMonth(
        year: Int,
        month: Int,
        excludedStatus: ObjectiveStatus = ObjectiveStatus.ARCHIVED
    ): Flow<List<MonthlyObjectiveEntity>>

    @Query("SELECT * FROM monthly_objectives WHERE annual_goal_id = :goalId ORDER BY year DESC, month DESC")
    fun observeForGoal(goalId: String): Flow<List<MonthlyObjectiveEntity>>

    @Query("SELECT * FROM monthly_objectives WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): MonthlyObjectiveEntity?

    @Upsert
    suspend fun upsert(objective: MonthlyObjectiveEntity)

    @Query("UPDATE monthly_objectives SET status = :status, archived_at = :archivedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun archive(
        id: String,
        archivedAt: Instant,
        updatedAt: Instant,
        status: ObjectiveStatus = ObjectiveStatus.ARCHIVED
    )
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE due_date = :date AND status != :excludedStatus ORDER BY priority DESC, created_at ASC")
    fun observeForDate(
        date: LocalDate,
        excludedStatus: TaskStatus = TaskStatus.ARCHIVED
    ): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE objective_id = :objectiveId AND status != :excludedStatus ORDER BY due_date ASC, created_at ASC")
    fun observeForObjective(
        objectiveId: String,
        excludedStatus: TaskStatus = TaskStatus.ARCHIVED
    ): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE status != :excludedStatus ORDER BY due_date ASC, created_at DESC")
    fun observeActive(excludedStatus: TaskStatus = TaskStatus.ARCHIVED): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TaskEntity?

    @Upsert
    suspend fun upsert(task: TaskEntity)

    @Query("UPDATE tasks SET status = :status, completed_at = :completedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateCompletion(
        id: String,
        status: TaskStatus,
        completedAt: Instant?,
        updatedAt: Instant
    )
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits WHERE status != :excludedStatus ORDER BY created_at ASC")
    fun observeNonArchived(excludedStatus: HabitStatus = HabitStatus.ARCHIVED): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE id = :id LIMIT 1")
    suspend fun getHabitById(id: String): HabitEntity?

    @Upsert
    suspend fun upsertHabit(habit: HabitEntity)

    @Query("UPDATE habits SET status = :status, archived_at = :archivedAt, updated_at = :updatedAt WHERE id = :id")
    suspend fun archiveHabit(
        id: String,
        archivedAt: Instant,
        updatedAt: Instant,
        status: HabitStatus = HabitStatus.ARCHIVED
    )

    @Query("SELECT * FROM habit_logs WHERE habit_id = :habitId AND log_date BETWEEN :startDate AND :endDate ORDER BY log_date ASC")
    fun observeLogsForRange(
        habitId: String,
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE log_date = :date")
    fun observeLogsForDate(date: LocalDate): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE log_date BETWEEN :startDate AND :endDate ORDER BY log_date ASC")
    fun observeAllLogsForRange(startDate: LocalDate, endDate: LocalDate): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habit_id = :habitId AND log_date = :date LIMIT 1")
    suspend fun getLogForDate(habitId: String, date: LocalDate): HabitLogEntity?

    /**
     * Inserts a habit log only if no entry exists for (habit_id, log_date).
     * Returns -1L when skipped due to the UNIQUE(habit_id, log_date) constraint.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertLogIgnoreDuplicate(log: HabitLogEntity): Long

    @Upsert
    suspend fun upsertLog(log: HabitLogEntity)
}

@Dao
interface WeeklyAvailabilityDao {
    @Query("SELECT * FROM weekly_availability WHERE week_start_date = :weekStartDate LIMIT 1")
    fun observeForWeek(weekStartDate: LocalDate): Flow<WeeklyAvailabilityEntity?>

    @Query("SELECT * FROM weekly_availability WHERE week_start_date = :weekStartDate LIMIT 1")
    suspend fun getForWeek(weekStartDate: LocalDate): WeeklyAvailabilityEntity?

    @Query("SELECT * FROM weekly_availability WHERE week_start_date < :beforeWeekStart AND is_template = 0 ORDER BY week_start_date DESC LIMIT 1")
    suspend fun getLatestBefore(beforeWeekStart: LocalDate): WeeklyAvailabilityEntity?

    @Query("SELECT * FROM weekly_availability WHERE is_template = 1 ORDER BY updated_at DESC LIMIT 1")
    suspend fun getTemplate(): WeeklyAvailabilityEntity?

    @Upsert
    suspend fun upsert(availability: WeeklyAvailabilityEntity)
}
