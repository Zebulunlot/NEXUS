package com.nexus.personal.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.nexus.personal.domain.planning.GoalMeasurementType
import com.nexus.personal.domain.planning.GoalProgressMethod
import com.nexus.personal.domain.planning.GoalStatus
import com.nexus.personal.domain.planning.HabitFrequency
import com.nexus.personal.domain.planning.HabitLogState
import com.nexus.personal.domain.planning.HabitStatus
import com.nexus.personal.domain.planning.MilestoneStatus
import com.nexus.personal.domain.planning.ObjectiveStatus
import com.nexus.personal.domain.planning.TaskPriority
import com.nexus.personal.domain.planning.TaskSource
import com.nexus.personal.domain.planning.TaskStatus
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "goals",
    indices = [
        Index(value = ["status"]),
        Index(value = ["start_date", "end_date"])
    ]
)
data class GoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val category: String,
    @ColumnInfo(name = "start_date") val startDate: LocalDate,
    @ColumnInfo(name = "end_date") val endDate: LocalDate,
    val status: GoalStatus,
    @ColumnInfo(name = "measurement_type") val measurementType: GoalMeasurementType,
    val unit: String,
    val baseline: Double,
    val target: Double,
    @ColumnInfo(name = "current_value") val currentValue: Double?,
    @ColumnInfo(name = "progress_method") val progressMethod: GoalProgressMethod,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant,
    @ColumnInfo(name = "archived_at") val archivedAt: Instant?
)

@Entity(
    tableName = "goal_milestones",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.RESTRICT // Prevent accidental cascade deletion of milestone history
        )
    ],
    indices = [
        Index(value = ["goal_id"]),
        Index(value = ["due_date"])
    ]
)
data class MilestoneEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "goal_id") val goalId: String,
    val title: String,
    @ColumnInfo(name = "due_date") val dueDate: LocalDate?,
    @ColumnInfo(name = "quarter_label") val quarterLabel: String?,
    val status: MilestoneStatus,
    @ColumnInfo(name = "outcome_note") val outcomeNote: String,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant
)

@Entity(
    tableName = "goal_progress_logs",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.RESTRICT // Preserve manual progress history
        )
    ],
    indices = [
        Index(value = ["goal_id"]),
        Index(value = ["recorded_date"])
    ]
)
data class GoalProgressLogEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "goal_id") val goalId: String,
    @ColumnInfo(name = "recorded_date") val recordedDate: LocalDate,
    val value: Double,
    val note: String,
    @ColumnInfo(name = "created_at") val createdAt: Instant
)

@Entity(
    tableName = "monthly_objectives",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["annual_goal_id"],
            onDelete = ForeignKey.RESTRICT // Archive annual goals rather than wiping linked objectives
        )
    ],
    indices = [
        Index(value = ["annual_goal_id"]),
        Index(value = ["year", "month"]),
        Index(value = ["status"])
    ]
)
data class MonthlyObjectiveEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "annual_goal_id") val annualGoalId: String,
    val year: Int,
    val month: Int,
    val title: String,
    val description: String,
    @ColumnInfo(name = "measurable_target") val measurableTarget: Double?,
    val unit: String?,
    @ColumnInfo(name = "current_value") val currentValue: Double?,
    val status: ObjectiveStatus,
    val notes: String,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant,
    @ColumnInfo(name = "archived_at") val archivedAt: Instant?
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = MonthlyObjectiveEntity::class,
            parentColumns = ["id"],
            childColumns = ["objective_id"],
            onDelete = ForeignKey.SET_NULL // Preserve task history if an objective link is cleared
        ),
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["objective_id"]),
        Index(value = ["goal_id"]),
        Index(value = ["due_date"]),
        Index(value = ["status"])
    ]
)
data class TaskEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "objective_id") val objectiveId: String?,
    @ColumnInfo(name = "goal_id") val goalId: String?,
    val title: String,
    val description: String,
    @ColumnInfo(name = "due_date") val dueDate: LocalDate?,
    @ColumnInfo(name = "scheduled_start") val scheduledStart: Instant?,
    @ColumnInfo(name = "estimated_duration_minutes") val estimatedDurationMinutes: Int?,
    val priority: TaskPriority,
    val status: TaskStatus,
    val source: TaskSource,
    @ColumnInfo(name = "completed_at") val completedAt: Instant?,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant
)

@Entity(
    tableName = "habits",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goal_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["goal_id"]),
        Index(value = ["status"])
    ]
)
data class HabitEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val frequency: HabitFrequency,
    @ColumnInfo(name = "frequency_detail") val frequencyDetail: String,
    @ColumnInfo(name = "goal_id") val goalId: String?,
    @ColumnInfo(name = "start_date") val startDate: LocalDate,
    @ColumnInfo(name = "end_date") val endDate: LocalDate?,
    @ColumnInfo(name = "reminder_enabled") val reminderEnabled: Boolean,
    @ColumnInfo(name = "reminder_minutes_of_day") val reminderMinutesOfDay: Int?,
    val status: HabitStatus,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant,
    @ColumnInfo(name = "archived_at") val archivedAt: Instant?
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.RESTRICT // Never silently delete habit check-in history
        )
    ],
    indices = [
        Index(value = ["habit_id"]),
        Index(value = ["log_date"]),
        Index(value = ["habit_id", "log_date"], unique = true) // One log entry per habit per day
    ]
)
data class HabitLogEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "habit_id") val habitId: String,
    @ColumnInfo(name = "log_date") val logDate: LocalDate,
    val state: HabitLogState,
    val amount: Double?,
    val note: String,
    @ColumnInfo(name = "created_at") val createdAt: Instant
)

@Entity(
    tableName = "weekly_availability",
    indices = [
        Index(value = ["week_start_date"], unique = true),
        Index(value = ["is_template"])
    ]
)
data class WeeklyAvailabilityEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "week_start_date") val weekStartDate: LocalDate,
    @ColumnInfo(name = "monday_minutes") val mondayMinutes: Int,
    @ColumnInfo(name = "tuesday_minutes") val tuesdayMinutes: Int,
    @ColumnInfo(name = "wednesday_minutes") val wednesdayMinutes: Int,
    @ColumnInfo(name = "thursday_minutes") val thursdayMinutes: Int,
    @ColumnInfo(name = "friday_minutes") val fridayMinutes: Int,
    @ColumnInfo(name = "saturday_minutes") val saturdayMinutes: Int,
    @ColumnInfo(name = "sunday_minutes") val sundayMinutes: Int,
    @ColumnInfo(name = "preferred_window_start_minutes") val preferredWindowStartMinutes: Int?,
    @ColumnInfo(name = "preferred_window_end_minutes") val preferredWindowEndMinutes: Int?,
    @ColumnInfo(name = "is_template") val isTemplate: Boolean,
    @ColumnInfo(name = "created_at") val createdAt: Instant,
    @ColumnInfo(name = "updated_at") val updatedAt: Instant
)
