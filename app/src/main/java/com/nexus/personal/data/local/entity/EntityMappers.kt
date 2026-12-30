package com.nexus.personal.data.local.entity

import com.nexus.personal.domain.planning.Goal
import com.nexus.personal.domain.planning.GoalMilestone
import com.nexus.personal.domain.planning.GoalProgressLog
import com.nexus.personal.domain.planning.Habit
import com.nexus.personal.domain.planning.HabitLog
import com.nexus.personal.domain.planning.MonthlyObjective
import com.nexus.personal.domain.planning.TaskItem
import com.nexus.personal.domain.planning.WeeklyAvailability

fun GoalEntity.toDomain(): Goal = Goal(
    id = id,
    title = title,
    description = description,
    category = category,
    startDate = startDate,
    endDate = endDate,
    status = status,
    measurementType = measurementType,
    unit = unit,
    baseline = baseline,
    target = target,
    currentValue = currentValue,
    progressMethod = progressMethod,
    createdAt = createdAt,
    updatedAt = updatedAt,
    archivedAt = archivedAt
)

fun Goal.toEntity(): GoalEntity = GoalEntity(
    id = id,
    title = title,
    description = description,
    category = category,
    startDate = startDate,
    endDate = endDate,
    status = status,
    measurementType = measurementType,
    unit = unit,
    baseline = baseline,
    target = target,
    currentValue = currentValue,
    progressMethod = progressMethod,
    createdAt = createdAt,
    updatedAt = updatedAt,
    archivedAt = archivedAt
)

fun MilestoneEntity.toDomain(): GoalMilestone = GoalMilestone(
    id = id,
    goalId = goalId,
    title = title,
    dueDate = dueDate,
    quarterLabel = quarterLabel,
    status = status,
    outcomeNote = outcomeNote,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun GoalMilestone.toEntity(): MilestoneEntity = MilestoneEntity(
    id = id,
    goalId = goalId,
    title = title,
    dueDate = dueDate,
    quarterLabel = quarterLabel,
    status = status,
    outcomeNote = outcomeNote,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun GoalProgressLogEntity.toDomain(): GoalProgressLog = GoalProgressLog(
    id = id,
    goalId = goalId,
    recordedDate = recordedDate,
    value = value,
    note = note,
    createdAt = createdAt
)

fun GoalProgressLog.toEntity(): GoalProgressLogEntity = GoalProgressLogEntity(
    id = id,
    goalId = goalId,
    recordedDate = recordedDate,
    value = value,
    note = note,
    createdAt = createdAt
)

fun MonthlyObjectiveEntity.toDomain(): MonthlyObjective = MonthlyObjective(
    id = id,
    annualGoalId = annualGoalId,
    year = year,
    month = month,
    title = title,
    description = description,
    measurableTarget = measurableTarget,
    unit = unit,
    currentValue = currentValue,
    status = status,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
    archivedAt = archivedAt
)

fun MonthlyObjective.toEntity(): MonthlyObjectiveEntity = MonthlyObjectiveEntity(
    id = id,
    annualGoalId = annualGoalId,
    year = year,
    month = month,
    title = title,
    description = description,
    measurableTarget = measurableTarget,
    unit = unit,
    currentValue = currentValue,
    status = status,
    notes = notes,
    createdAt = createdAt,
    updatedAt = updatedAt,
    archivedAt = archivedAt
)

fun TaskEntity.toDomain(): TaskItem = TaskItem(
    id = id,
    objectiveId = objectiveId,
    goalId = goalId,
    title = title,
    description = description,
    dueDate = dueDate,
    scheduledStart = scheduledStart,
    estimatedDurationMinutes = estimatedDurationMinutes,
    priority = priority,
    status = status,
    source = source,
    completedAt = completedAt,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun TaskItem.toEntity(): TaskEntity = TaskEntity(
    id = id,
    objectiveId = objectiveId,
    goalId = goalId,
    title = title,
    description = description,
    dueDate = dueDate,
    scheduledStart = scheduledStart,
    estimatedDurationMinutes = estimatedDurationMinutes,
    priority = priority,
    status = status,
    source = source,
    completedAt = completedAt,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun HabitEntity.toDomain(): Habit = Habit(
    id = id,
    title = title,
    description = description,
    frequency = frequency,
    frequencyDetail = frequencyDetail,
    goalId = goalId,
    startDate = startDate,
    endDate = endDate,
    reminderEnabled = reminderEnabled,
    reminderMinutesOfDay = reminderMinutesOfDay,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt,
    archivedAt = archivedAt
)

fun Habit.toEntity(): HabitEntity = HabitEntity(
    id = id,
    title = title,
    description = description,
    frequency = frequency,
    frequencyDetail = frequencyDetail,
    goalId = goalId,
    startDate = startDate,
    endDate = endDate,
    reminderEnabled = reminderEnabled,
    reminderMinutesOfDay = reminderMinutesOfDay,
    status = status,
    createdAt = createdAt,
    updatedAt = updatedAt,
    archivedAt = archivedAt
)

fun HabitLogEntity.toDomain(): HabitLog = HabitLog(
    id = id,
    habitId = habitId,
    logDate = logDate,
    state = state,
    amount = amount,
    note = note,
    createdAt = createdAt
)

fun HabitLog.toEntity(): HabitLogEntity = HabitLogEntity(
    id = id,
    habitId = habitId,
    logDate = logDate,
    state = state,
    amount = amount,
    note = note,
    createdAt = createdAt
)

fun WeeklyAvailabilityEntity.toDomain(): WeeklyAvailability = WeeklyAvailability(
    id = id,
    weekStartDate = weekStartDate,
    mondayMinutes = mondayMinutes,
    tuesdayMinutes = tuesdayMinutes,
    wednesdayMinutes = wednesdayMinutes,
    thursdayMinutes = thursdayMinutes,
    fridayMinutes = fridayMinutes,
    saturdayMinutes = saturdayMinutes,
    sundayMinutes = sundayMinutes,
    preferredWindowStartMinutes = preferredWindowStartMinutes,
    preferredWindowEndMinutes = preferredWindowEndMinutes,
    isTemplate = isTemplate,
    createdAt = createdAt,
    updatedAt = updatedAt
)

fun WeeklyAvailability.toEntity(): WeeklyAvailabilityEntity = WeeklyAvailabilityEntity(
    id = id,
    weekStartDate = weekStartDate,
    mondayMinutes = mondayMinutes,
    tuesdayMinutes = tuesdayMinutes,
    wednesdayMinutes = wednesdayMinutes,
    thursdayMinutes = thursdayMinutes,
    fridayMinutes = fridayMinutes,
    saturdayMinutes = saturdayMinutes,
    sundayMinutes = sundayMinutes,
    preferredWindowStartMinutes = preferredWindowStartMinutes,
    preferredWindowEndMinutes = preferredWindowEndMinutes,
    isTemplate = isTemplate,
    createdAt = createdAt,
    updatedAt = updatedAt
)
