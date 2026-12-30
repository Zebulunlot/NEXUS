package com.nexus.personal.domain.planning

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

// --- Enums (pure Kotlin; persisted via explicit Room TypeConverters) ---

enum class GoalStatus {
    ACTIVE,
    PAUSED,
    COMPLETED,
    ABANDONED,
    ARCHIVED
}

enum class GoalMeasurementType {
    /** Non-monetary numeric target (e.g., pages, sessions, hours, kg). Never use for PKR money. */
    NUMERIC,
    PERCENTAGE,
    BINARY,
    MILESTONE_COUNT
}

enum class GoalProgressMethod {
    MANUAL_VALUE,
    MILESTONE_RATIO,
    OBJECTIVE_AVERAGE,
    BINARY_STATUS
}

enum class MilestoneStatus {
    PLANNED,
    IN_PROGRESS,
    COMPLETED,
    SKIPPED
}

enum class ObjectiveStatus {
    ACTIVE,
    COMPLETED,
    CARRIED_OVER,
    ARCHIVED
}

enum class TaskPriority {
    LOW,
    MEDIUM,
    HIGH
}

enum class TaskStatus {
    PENDING,
    IN_PROGRESS,
    COMPLETED,
    SKIPPED,
    ARCHIVED
}

enum class TaskSource {
    MANUAL,
    AI_PROPOSED_APPROVED
}

enum class HabitFrequency {
    DAILY,
    WEEKDAYS,
    WEEKLY_TARGET,
    CUSTOM_DAYS
}

enum class HabitStatus {
    ACTIVE,
    PAUSED,
    ARCHIVED
}

enum class HabitLogState {
    COMPLETED,
    PARTIAL,
    SKIPPED,
    MISSED
}

// --- Pure Domain Models (no Room or Compose dependencies) ---

data class Goal(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val category: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val status: GoalStatus = GoalStatus.ACTIVE,
    val measurementType: GoalMeasurementType = GoalMeasurementType.NUMERIC,
    val unit: String = "",
    val baseline: Double = 0.0,
    val target: Double = 100.0,
    val currentValue: Double? = null,
    val progressMethod: GoalProgressMethod = GoalProgressMethod.MANUAL_VALUE,
    val createdAt: Instant,
    val updatedAt: Instant,
    val archivedAt: Instant? = null
)

data class GoalMilestone(
    val id: String = UUID.randomUUID().toString(),
    val goalId: String,
    val title: String,
    val dueDate: LocalDate? = null,
    val quarterLabel: String? = null, // Optional; never required
    val status: MilestoneStatus = MilestoneStatus.PLANNED,
    val outcomeNote: String = "",
    val createdAt: Instant,
    val updatedAt: Instant
)

data class GoalProgressLog(
    val id: String = UUID.randomUUID().toString(),
    val goalId: String,
    val recordedDate: LocalDate,
    val value: Double,
    val note: String = "",
    val createdAt: Instant
)

data class MonthlyObjective(
    val id: String = UUID.randomUUID().toString(),
    val annualGoalId: String,
    val year: Int,
    val month: Int,
    val title: String,
    val description: String = "",
    val measurableTarget: Double? = null,
    val unit: String? = null,
    val currentValue: Double? = null,
    val status: ObjectiveStatus = ObjectiveStatus.ACTIVE,
    val notes: String = "",
    val createdAt: Instant,
    val updatedAt: Instant,
    val archivedAt: Instant? = null
) {
    init {
        require(month in 1..12) { "month must be in 1..12, got $month" }
    }

    val yearMonth: YearMonth
        get() = YearMonth.of(year, month)
}

data class TaskItem(
    val id: String = UUID.randomUUID().toString(),
    val objectiveId: String? = null,
    val goalId: String? = null,
    val title: String,
    val description: String = "",
    val dueDate: LocalDate? = null,
    val scheduledStart: Instant? = null,
    val estimatedDurationMinutes: Int? = null,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val status: TaskStatus = TaskStatus.PENDING,
    val source: TaskSource = TaskSource.MANUAL,
    val completedAt: Instant? = null,
    val createdAt: Instant,
    val updatedAt: Instant
)

data class Habit(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String = "",
    val frequency: HabitFrequency = HabitFrequency.DAILY,
    val frequencyDetail: String = "",
    val goalId: String? = null,
    val startDate: LocalDate,
    val endDate: LocalDate? = null,
    val reminderEnabled: Boolean = false,
    val reminderMinutesOfDay: Int? = null,
    val status: HabitStatus = HabitStatus.ACTIVE,
    val createdAt: Instant,
    val updatedAt: Instant,
    val archivedAt: Instant? = null
)

data class HabitLog(
    val id: String = UUID.randomUUID().toString(),
    val habitId: String,
    val logDate: LocalDate,
    val state: HabitLogState,
    val amount: Double? = null,
    val note: String = "",
    val createdAt: Instant
)

data class WeeklyAvailability(
    val id: String = UUID.randomUUID().toString(),
    val weekStartDate: LocalDate,
    val mondayMinutes: Int = 0,
    val tuesdayMinutes: Int = 0,
    val wednesdayMinutes: Int = 0,
    val thursdayMinutes: Int = 0,
    val fridayMinutes: Int = 0,
    val saturdayMinutes: Int = 0,
    val sundayMinutes: Int = 0,
    val preferredWindowStartMinutes: Int? = null,
    val preferredWindowEndMinutes: Int? = null,
    val isTemplate: Boolean = false,
    val createdAt: Instant,
    val updatedAt: Instant
) {
    init {
        require(weekStartDate.dayOfWeek == DayOfWeek.MONDAY) {
            "weekStartDate must be a Monday, got ${weekStartDate.dayOfWeek} ($weekStartDate)"
        }
        val allDays = listOf(
            mondayMinutes, tuesdayMinutes, wednesdayMinutes,
            thursdayMinutes, fridayMinutes, saturdayMinutes, sundayMinutes
        )
        require(allDays.all { it in 0..1440 }) {
            "Daily available minutes must be between 0 and 1440"
        }
    }

    val totalMinutes: Int
        get() = mondayMinutes + tuesdayMinutes + wednesdayMinutes +
            thursdayMinutes + fridayMinutes + saturdayMinutes + sundayMinutes

    fun minutesFor(day: DayOfWeek): Int = when (day) {
        DayOfWeek.MONDAY -> mondayMinutes
        DayOfWeek.TUESDAY -> tuesdayMinutes
        DayOfWeek.WEDNESDAY -> wednesdayMinutes
        DayOfWeek.THURSDAY -> thursdayMinutes
        DayOfWeek.FRIDAY -> fridayMinutes
        DayOfWeek.SATURDAY -> saturdayMinutes
        DayOfWeek.SUNDAY -> sundayMinutes
    }

    /** Creates a new week schedule copying daily minutes and window from this week/template. */
    fun copyForWeek(
        newWeekStartDate: LocalDate,
        now: Instant,
        newId: String = UUID.randomUUID().toString()
    ): WeeklyAvailability = copy(
        id = newId,
        weekStartDate = newWeekStartDate,
        isTemplate = false,
        createdAt = now,
        updatedAt = now
    )
}

/**
 * Pure deterministic helper for non-monetary goal progress calculations.
 */
object GoalProgressCalculator {
    fun normalizedProgress(
        goal: Goal,
        milestones: List<GoalMilestone> = emptyList()
    ): Float {
        if (goal.status == GoalStatus.COMPLETED) return 1f
        return when (goal.progressMethod) {
            GoalProgressMethod.BINARY_STATUS -> if (goal.status == GoalStatus.COMPLETED) 1f else 0f
            GoalProgressMethod.MILESTONE_RATIO -> {
                val activeMilestones = milestones.filter { it.status != MilestoneStatus.SKIPPED }
                if (activeMilestones.isEmpty()) 0f
                else activeMilestones.count { it.status == MilestoneStatus.COMPLETED }.toFloat() /
                    activeMilestones.size.toFloat()
            }
            GoalProgressMethod.MANUAL_VALUE,
            GoalProgressMethod.OBJECTIVE_AVERAGE -> {
                val current = goal.currentValue ?: return 0f
                val span = goal.target - goal.baseline
                if (span == 0.0) {
                    if (current >= goal.target) 1f else 0f
                } else {
                    ((current - goal.baseline) / span).toFloat().coerceIn(0f, 1f)
                }
            }
        }
    }
}
