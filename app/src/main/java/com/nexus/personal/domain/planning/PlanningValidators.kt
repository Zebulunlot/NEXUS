package com.nexus.personal.domain.planning

import java.time.LocalDate
import java.time.format.DateTimeParseException

sealed interface ValidationResult<out T> {
    data class Valid<T>(val value: T) : ValidationResult<T>
    data class Invalid(val errors: Map<String, String>) : ValidationResult<Nothing>
}

data class ValidatedGoalInput(
    val title: String,
    val description: String,
    val category: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val measurementType: GoalMeasurementType,
    val unit: String,
    val baseline: Double,
    val target: Double,
    val progressMethod: GoalProgressMethod
)

data class ValidatedObjectiveInput(
    val title: String,
    val description: String,
    val year: Int,
    val month: Int,
    val measurableTarget: Double?,
    val unit: String?,
    val notes: String
)

data class ValidatedProgressInput(
    val recordedDate: LocalDate,
    val value: Double,
    val note: String
)

data class ValidatedMilestoneInput(
    val title: String,
    val dueDate: LocalDate?,
    val quarterLabel: String?,
    val outcomeNote: String
)

object PlanningValidators {

    fun validateGoal(
        title: String,
        description: String,
        category: String,
        startDateText: String,
        endDateText: String,
        measurementType: GoalMeasurementType,
        unit: String,
        baselineText: String,
        targetText: String,
        progressMethod: GoalProgressMethod
    ): ValidationResult<ValidatedGoalInput> {
        val errors = linkedMapOf<String, String>()

        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) errors["title"] = "Goal title is required."

        val cleanCategory = category.trim()
        if (cleanCategory.isEmpty()) errors["category"] = "Choose or enter a life category."

        val startDate = parseDate(startDateText)
        if (startDate == null) errors["startDate"] = "Use YYYY-MM-DD format."

        val endDate = parseDate(endDateText)
        if (endDate == null) errors["endDate"] = "Use YYYY-MM-DD format."

        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            errors["endDate"] = "End date cannot be before start date."
        }

        val cleanUnit = unit.trim()
        val baseline = when (measurementType) {
            GoalMeasurementType.BINARY -> 0.0
            GoalMeasurementType.PERCENTAGE -> parseFiniteDouble(baselineText.ifBlank { "0" })
            GoalMeasurementType.NUMERIC,
            GoalMeasurementType.MILESTONE_COUNT -> parseFiniteDouble(baselineText.ifBlank { "0" })
        }
        val target = when (measurementType) {
            GoalMeasurementType.BINARY -> 1.0
            GoalMeasurementType.PERCENTAGE -> parseFiniteDouble(targetText.ifBlank { "100" })
            GoalMeasurementType.NUMERIC,
            GoalMeasurementType.MILESTONE_COUNT -> parseFiniteDouble(targetText)
        }

        if (baseline == null) errors["baseline"] = "Enter a valid number."
        if (target == null) errors["target"] = "Enter a valid target number."

        if (measurementType == GoalMeasurementType.NUMERIC && cleanUnit.isEmpty()) {
            errors["unit"] = "Specify a unit (e.g., books, km, sessions)."
        }

        if (measurementType == GoalMeasurementType.PERCENTAGE) {
            if (baseline != null && (baseline < 0.0 || baseline > 100.0)) {
                errors["baseline"] = "Percentage baseline must be 0 to 100."
            }
            if (target != null && (target < 0.0 || target > 100.0)) {
                errors["target"] = "Percentage target must be 0 to 100."
            }
        }

        if (measurementType != GoalMeasurementType.BINARY &&
            baseline != null && target != null && baseline == target
        ) {
            errors["target"] = "Target must differ from baseline."
        }

        return if (errors.isNotEmpty() || startDate == null || endDate == null || baseline == null || target == null) {
            ValidationResult.Invalid(errors)
        } else {
            ValidationResult.Valid(
                ValidatedGoalInput(
                    title = cleanTitle,
                    description = description.trim(),
                    category = cleanCategory,
                    startDate = startDate,
                    endDate = endDate,
                    measurementType = measurementType,
                    unit = if (measurementType == GoalMeasurementType.PERCENTAGE) "%" else cleanUnit,
                    baseline = baseline,
                    target = target,
                    progressMethod = progressMethod
                )
            )
        }
    }

    fun validateMonthlyObjective(
        title: String,
        description: String,
        yearText: String,
        monthText: String,
        measurableTargetText: String,
        unit: String,
        notes: String
    ): ValidationResult<ValidatedObjectiveInput> {
        val errors = linkedMapOf<String, String>()

        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) errors["title"] = "Objective title is required."

        val year = yearText.trim().toIntOrNull()
        if (year == null || year !in 2000..2100) errors["year"] = "Enter a valid year (2000–2100)."

        val month = monthText.trim().toIntOrNull()
        if (month == null || month !in 1..12) errors["month"] = "Month must be 1 to 12."

        val targetRaw = measurableTargetText.trim()
        val parsedTarget = if (targetRaw.isEmpty()) {
            null
        } else {
            parseFiniteDouble(targetRaw).also {
                if (it == null || it <= 0.0) {
                    errors["target"] = "Target must be a positive number."
                }
            }
        }

        val cleanUnit = unit.trim().ifEmpty { null }
        if (parsedTarget != null && cleanUnit == null) {
            errors["unit"] = "Add a unit when setting a numeric target."
        }

        return if (errors.isNotEmpty() || year == null || month == null) {
            ValidationResult.Invalid(errors)
        } else {
            ValidationResult.Valid(
                ValidatedObjectiveInput(
                    title = cleanTitle,
                    description = description.trim(),
                    year = year,
                    month = month,
                    measurableTarget = parsedTarget,
                    unit = cleanUnit,
                    notes = notes.trim()
                )
            )
        }
    }

    fun validateProgressEntry(
        dateText: String,
        valueText: String,
        note: String
    ): ValidationResult<ValidatedProgressInput> {
        val errors = linkedMapOf<String, String>()
        val date = parseDate(dateText)
        if (date == null) errors["date"] = "Use YYYY-MM-DD format."

        val value = parseFiniteDouble(valueText)
        if (value == null) errors["value"] = "Enter a valid number."

        return if (errors.isNotEmpty() || date == null || value == null) {
            ValidationResult.Invalid(errors)
        } else {
            ValidationResult.Valid(
                ValidatedProgressInput(
                    recordedDate = date,
                    value = value,
                    note = note.trim()
                )
            )
        }
    }

    fun validateMilestone(
        title: String,
        dueDateText: String,
        quarterLabel: String,
        outcomeNote: String
    ): ValidationResult<ValidatedMilestoneInput> {
        val errors = linkedMapOf<String, String>()
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) errors["title"] = "Milestone title is required."

        val dueRaw = dueDateText.trim()
        val parsedDue = if (dueRaw.isEmpty()) {
            null
        } else {
            parseDate(dueRaw).also {
                if (it == null) errors["dueDate"] = "Use YYYY-MM-DD format."
            }
        }

        return if (errors.isNotEmpty()) {
            ValidationResult.Invalid(errors)
        } else {
            ValidationResult.Valid(
                ValidatedMilestoneInput(
                    title = cleanTitle,
                    dueDate = parsedDue,
                    quarterLabel = quarterLabel.trim().ifEmpty { null },
                    outcomeNote = outcomeNote.trim()
                )
            )
        }
    }

    private fun parseDate(raw: String): LocalDate? = try {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) null else LocalDate.parse(trimmed)
    } catch (_: DateTimeParseException) {
        null
    }

    private fun parseFiniteDouble(raw: String): Double? {
        val parsed = raw.trim().toDoubleOrNull() ?: return null
        return if (parsed.isFinite()) parsed else null
    }
}
