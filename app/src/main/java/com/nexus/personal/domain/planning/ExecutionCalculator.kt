package com.nexus.personal.domain.planning

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeParseException

data class DayCapacitySummary(
    val date: LocalDate,
    val plannedMinutes: Int,
    /** Null when the user has NOT set availability for this week. Never invent free time. */
    val availableMinutes: Int?,
    val isOverCapacity: Boolean
)

data class WeekCapacitySummary(
    val weekStartDate: LocalDate,
    val days: List<DayCapacitySummary>,
    val totalPlannedMinutes: Int,
    val totalAvailableMinutes: Int?,
    val isOverCapacity: Boolean
)

data class HabitConsistencySummary(
    val habitId: String,
    val completedDays: Int,
    val partialDays: Int,
    val totalDays: Int,
    val logByDate: Map<LocalDate, HabitLogState>
)

data class ValidatedTaskInput(
    val title: String,
    val description: String,
    val dueDate: LocalDate?,
    val estimatedDurationMinutes: Int?,
    val priority: TaskPriority,
    val goalId: String?,
    val objectiveId: String?
)

data class ValidatedHabitInput(
    val title: String,
    val description: String,
    val frequency: HabitFrequency,
    val frequencyDetail: String,
    val goalId: String?,
    val startDate: LocalDate,
    val endDate: LocalDate?,
    val reminderEnabled: Boolean,
    val reminderMinutesOfDay: Int?
)

object ExecutionCalculator {

    fun mondayOf(date: LocalDate): LocalDate = date.with(DayOfWeek.MONDAY)

    fun isHabitDueOn(habit: Habit, date: LocalDate): Boolean {
        if (habit.status != HabitStatus.ACTIVE) return false
        if (date.isBefore(habit.startDate)) return false
        if (habit.endDate != null && date.isAfter(habit.endDate)) return false

        return when (habit.frequency) {
            HabitFrequency.DAILY, HabitFrequency.WEEKLY_TARGET -> true
            HabitFrequency.WEEKDAYS -> date.dayOfWeek !in setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
            HabitFrequency.CUSTOM_DAYS -> {
                val allowed = habit.frequencyDetail
                    .split(",")
                    .mapNotNull { token ->
                        token.trim().uppercase().takeIf { it.isNotEmpty() }?.let { name ->
                            DayOfWeek.entries.firstOrNull { it.name == name }
                        }
                    }
                    .toSet()
                if (allowed.isEmpty()) true else date.dayOfWeek in allowed
            }
        }
    }

    fun computeDayCapacity(
        date: LocalDate,
        tasks: List<TaskItem>,
        availability: WeeklyAvailability?
    ): DayCapacitySummary {
        val planned = tasks
            .filter {
                it.dueDate == date &&
                    it.status != TaskStatus.ARCHIVED &&
                    it.status != TaskStatus.SKIPPED
            }
            .sumOf { it.estimatedDurationMinutes ?: 0 }
        val available = availability
            ?.takeIf { it.weekStartDate == mondayOf(date) }
            ?.minutesFor(date.dayOfWeek)
        return DayCapacitySummary(
            date = date,
            plannedMinutes = planned,
            availableMinutes = available,
            isOverCapacity = available != null && planned > available
        )
    }

    fun computeWeekCapacity(
        weekStartDate: LocalDate,
        tasks: List<TaskItem>,
        availability: WeeklyAvailability?
    ): WeekCapacitySummary {
        val monday = mondayOf(weekStartDate)
        val matchedAvailability = availability?.takeIf { it.weekStartDate == monday }
        val days = (0L..6L).map { offset ->
            computeDayCapacity(monday.plusDays(offset), tasks, matchedAvailability)
        }
        val totalPlanned = days.sumOf { it.plannedMinutes }
        val totalAvailable = matchedAvailability?.totalMinutes
        return WeekCapacitySummary(
            weekStartDate = monday,
            days = days,
            totalPlannedMinutes = totalPlanned,
            totalAvailableMinutes = totalAvailable,
            isOverCapacity = totalAvailable != null && totalPlanned > totalAvailable
        )
    }

    fun computeConsistency(
        habitId: String,
        logs: List<HabitLog>,
        startDate: LocalDate,
        endDate: LocalDate
    ): HabitConsistencySummary {
        val map = logs
            .filter { it.habitId == habitId && !it.logDate.isBefore(startDate) && !it.logDate.isAfter(endDate) }
            .associate { it.logDate to it.state }
        val totalDays = (java.time.temporal.ChronoUnit.DAYS.between(startDate, endDate).toInt() + 1).coerceAtLeast(0)
        return HabitConsistencySummary(
            habitId = habitId,
            completedDays = map.values.count { it == HabitLogState.COMPLETED },
            partialDays = map.values.count { it == HabitLogState.PARTIAL },
            totalDays = totalDays,
            logByDate = map
        )
    }
}

object ExecutionValidators {

    fun validateTask(
        title: String,
        description: String,
        dueDateText: String,
        durationMinutesText: String,
        priority: TaskPriority,
        goalId: String?,
        objectiveId: String?
    ): ValidationResult<ValidatedTaskInput> {
        val errors = linkedMapOf<String, String>()
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) errors["title"] = "Task title is required."

        val dueRaw = dueDateText.trim()
        val dueDate = if (dueRaw.isEmpty()) null else parseDate(dueRaw).also {
            if (it == null) errors["dueDate"] = "Use YYYY-MM-DD format."
        }

        val durationRaw = durationMinutesText.trim()
        val duration = if (durationRaw.isEmpty()) null else durationRaw.toIntOrNull().also {
            if (it == null || it !in 1..1440) errors["duration"] = "Enter 1 to 1440 minutes."
        }

        return if (errors.isNotEmpty()) {
            ValidationResult.Invalid(errors)
        } else {
            ValidationResult.Valid(
                ValidatedTaskInput(cleanTitle, description.trim(), dueDate, duration, priority, goalId, objectiveId)
            )
        }
    }

    fun validateHabit(
        title: String,
        description: String,
        frequency: HabitFrequency,
        frequencyDetail: String,
        goalId: String?,
        startDateText: String,
        endDateText: String,
        reminderEnabled: Boolean,
        reminderHourMinuteText: String
    ): ValidationResult<ValidatedHabitInput> {
        val errors = linkedMapOf<String, String>()
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) errors["title"] = "Habit name is required."

        val start = parseDate(startDateText)
        if (start == null) errors["startDate"] = "Use YYYY-MM-DD format."

        val endRaw = endDateText.trim()
        val end = if (endRaw.isEmpty()) null else parseDate(endRaw).also {
            if (it == null) errors["endDate"] = "Use YYYY-MM-DD format."
        }
        if (start != null && end != null && end.isBefore(start)) {
            errors["endDate"] = "End date cannot be before start date."
        }

        val reminderMinutes = if (!reminderEnabled || reminderHourMinuteText.isBlank()) {
            null
        } else {
            parseHourMinute(reminderHourMinuteText).also {
                if (it == null) errors["reminder"] = "Use HH:MM (24-hour)."
            }
        }

        return if (errors.isNotEmpty() || start == null) {
            ValidationResult.Invalid(errors)
        } else {
            ValidationResult.Valid(
                ValidatedHabitInput(
                    title = cleanTitle,
                    description = description.trim(),
                    frequency = frequency,
                    frequencyDetail = frequencyDetail.trim(),
                    goalId = goalId,
                    startDate = start,
                    endDate = end,
                    reminderEnabled = reminderEnabled,
                    reminderMinutesOfDay = reminderMinutes
                )
            )
        }
    }

    fun validateDailyMinutesMap(raw: Map<DayOfWeek, String>): ValidationResult<Map<DayOfWeek, Int>> {
        val errors = linkedMapOf<String, String>()
        val parsed = linkedMapOf<DayOfWeek, Int>()
        DayOfWeek.entries.forEach { day ->
            val text = raw[day]?.trim().orEmpty().ifEmpty { "0" }
            val value = text.toIntOrNull()
            if (value == null || value !in 0..1440) {
                errors[day.name] = "0–1440"
            } else {
                parsed[day] = value
            }
        }
        return if (errors.isNotEmpty()) ValidationResult.Invalid(errors) else ValidationResult.Valid(parsed)
    }

    private fun parseDate(raw: String): LocalDate? = try {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) null else LocalDate.parse(trimmed)
    } catch (_: DateTimeParseException) {
        null
    }

    private fun parseHourMinute(raw: String): Int? {
        val parts = raw.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }
}
