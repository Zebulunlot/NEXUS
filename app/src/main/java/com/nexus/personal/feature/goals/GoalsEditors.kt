package com.nexus.personal.feature.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nexus.personal.domain.planning.Goal
import com.nexus.personal.domain.planning.GoalMeasurementType
import com.nexus.personal.domain.planning.GoalMilestone
import com.nexus.personal.domain.planning.GoalProgressMethod
import com.nexus.personal.domain.planning.MonthlyObjective
import com.nexus.personal.ui.components.NexusPrimaryButton
import com.nexus.personal.ui.components.NexusTextActionButton
import com.nexus.personal.ui.theme.NexusBorder
import com.nexus.personal.ui.theme.NexusRadius
import com.nexus.personal.ui.theme.NexusSpacing
import com.nexus.personal.ui.theme.NexusTheme
import java.time.LocalDate

private val SuggestedCategories = listOf("Finance", "Craft", "Health", "Learning", "Family", "Personal")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GoalEditorDialog(
    existing: Goal?,
    defaultStartDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Map<String, String>
) {
    val colors = NexusTheme.colors
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(existing?.description.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(existing?.category ?: "Personal") }
    var startDate by rememberSaveable { mutableStateOf((existing?.startDate ?: defaultStartDate).toString()) }
    var endDate by rememberSaveable { mutableStateOf((existing?.endDate ?: defaultStartDate.plusYears(1).minusDays(1)).toString()) }
    var measurementType by rememberSaveable { mutableStateOf(existing?.measurementType ?: GoalMeasurementType.NUMERIC) }
    var unit by rememberSaveable { mutableStateOf(existing?.unit.orEmpty()) }
    var baseline by rememberSaveable { mutableStateOf(existing?.baseline?.toCleanString() ?: "0") }
    var target by rememberSaveable { mutableStateOf(existing?.target?.toCleanString() ?: "100") }
    var progressMethod by rememberSaveable { mutableStateOf(existing?.progressMethod ?: GoalProgressMethod.MANUAL_VALUE) }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(NexusRadius.lg),
        title = {
            Text(
                text = if (existing == null) "New annual goal" else "Edit goal",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(NexusSpacing.sm)
            ) {
                NexusFormField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Title",
                    error = errors["title"]
                )
                NexusFormField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Why this matters (optional)",
                    singleLine = false
                )
                NexusFormField(
                    value = category,
                    onValueChange = { category = it },
                    label = "Life category",
                    error = errors["category"]
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SuggestedCategories.forEach { suggestion ->
                        SelectableChip(
                            label = suggestion,
                            selected = category.equals(suggestion, ignoreCase = true),
                            onClick = { category = suggestion }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
                    NexusFormField(
                        value = startDate,
                        onValueChange = { startDate = it },
                        label = "Start (YYYY-MM-DD)",
                        error = errors["startDate"],
                        modifier = Modifier.weight(1f)
                    )
                    NexusFormField(
                        value = endDate,
                        onValueChange = { endDate = it },
                        label = "End (YYYY-MM-DD)",
                        error = errors["endDate"],
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Measurement type",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GoalMeasurementType.entries.forEach { type ->
                        SelectableChip(
                            label = type.displayLabel(),
                            selected = measurementType == type,
                            onClick = { measurementType = type }
                        )
                    }
                }

                if (measurementType != GoalMeasurementType.BINARY) {
                    if (measurementType == GoalMeasurementType.NUMERIC) {
                        NexusFormField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = "Unit (e.g., books, km, hours)",
                            error = errors["unit"]
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
                        NexusFormField(
                            value = baseline,
                            onValueChange = { baseline = it },
                            label = "Baseline",
                            error = errors["baseline"],
                            modifier = Modifier.weight(1f)
                        )
                        NexusFormField(
                            value = target,
                            onValueChange = { target = it },
                            label = "Target",
                            error = errors["target"],
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text(
                    text = "Progress method",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        GoalProgressMethod.MANUAL_VALUE,
                        GoalProgressMethod.MILESTONE_RATIO,
                        GoalProgressMethod.BINARY_STATUS
                    ).forEach { method ->
                        SelectableChip(
                            label = method.displayLabel(),
                            selected = progressMethod == method,
                            onClick = { progressMethod = method }
                        )
                    }
                }
            }
        },
        confirmButton = {
            NexusPrimaryButton(
                text = if (existing == null) "Create" else "Save",
                onClick = {
                    val resultErrors = onSave(
                        title, description, category, startDate, endDate,
                        measurementType, unit, baseline, target, progressMethod
                    )
                    if (resultErrors.isEmpty()) onDismiss() else errors = resultErrors
                }
            )
        },
        dismissButton = {
            NexusTextActionButton(text = "Cancel", onClick = onDismiss)
        }
    )
}

@Composable
fun ObjectiveEditorDialog(
    existing: MonthlyObjective?,
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        yearText: String,
        monthText: String,
        measurableTargetText: String,
        unit: String,
        notes: String
    ) -> Map<String, String>
) {
    val colors = NexusTheme.colors
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(existing?.description.orEmpty()) }
    var year by rememberSaveable { mutableStateOf((existing?.year ?: defaultDate.year).toString()) }
    var month by rememberSaveable { mutableStateOf((existing?.month ?: defaultDate.monthValue).toString()) }
    var target by rememberSaveable { mutableStateOf(existing?.measurableTarget?.toCleanString().orEmpty()) }
    var unit by rememberSaveable { mutableStateOf(existing?.unit.orEmpty()) }
    var notes by rememberSaveable { mutableStateOf(existing?.notes.orEmpty()) }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(NexusRadius.lg),
        title = {
            Text(
                text = if (existing == null) "Add monthly objective" else "Edit objective",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(NexusSpacing.sm)
            ) {
                NexusFormField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Objective title",
                    error = errors["title"]
                )
                Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
                    NexusFormField(
                        value = year,
                        onValueChange = { year = it },
                        label = "Year",
                        error = errors["year"],
                        modifier = Modifier.weight(1f)
                    )
                    NexusFormField(
                        value = month,
                        onValueChange = { month = it },
                        label = "Month (1–12)",
                        error = errors["month"],
                        modifier = Modifier.weight(1f)
                    )
                }
                NexusFormField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Description (optional)",
                    singleLine = false
                )
                Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
                    NexusFormField(
                        value = target,
                        onValueChange = { target = it },
                        label = "Target (optional)",
                        error = errors["target"],
                        modifier = Modifier.weight(1f)
                    )
                    NexusFormField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = "Unit (optional)",
                        error = errors["unit"],
                        modifier = Modifier.weight(1f)
                    )
                }
                NexusFormField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes (optional)",
                    singleLine = false
                )
            }
        },
        confirmButton = {
            NexusPrimaryButton(
                text = if (existing == null) "Add" else "Save",
                onClick = {
                    val resultErrors = onSave(title, description, year, month, target, unit, notes)
                    if (resultErrors.isEmpty()) onDismiss() else errors = resultErrors
                }
            )
        },
        dismissButton = {
            NexusTextActionButton(text = "Cancel", onClick = onDismiss)
        }
    )
}

@Composable
fun ProgressEntryDialog(
    unitLabel: String,
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (dateText: String, valueText: String, note: String) -> Map<String, String>
) {
    val colors = NexusTheme.colors
    var date by rememberSaveable { mutableStateOf(defaultDate.toString()) }
    var value by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(NexusRadius.lg),
        title = {
            Text(
                text = "Record progress",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(NexusSpacing.sm)) {
                NexusFormField(
                    value = date,
                    onValueChange = { date = it },
                    label = "Date (YYYY-MM-DD)",
                    error = errors["date"]
                )
                NexusFormField(
                    value = value,
                    onValueChange = { value = it },
                    label = if (unitLabel.isNotBlank()) "Current value ($unitLabel)" else "Current value",
                    error = errors["value"]
                )
                NexusFormField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Note (optional)",
                    singleLine = false
                )
            }
        },
        confirmButton = {
            NexusPrimaryButton(
                text = "Record",
                onClick = {
                    val resultErrors = onSave(date, value, note)
                    if (resultErrors.isEmpty()) onDismiss() else errors = resultErrors
                }
            )
        },
        dismissButton = {
            NexusTextActionButton(text = "Cancel", onClick = onDismiss)
        }
    )
}

@Composable
fun MilestoneEditorDialog(
    existing: GoalMilestone?,
    onDismiss: () -> Unit,
    onSave: (title: String, dueDateText: String, quarterLabel: String, outcomeNote: String) -> Map<String, String>
) {
    val colors = NexusTheme.colors
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var dueDate by rememberSaveable { mutableStateOf(existing?.dueDate?.toString().orEmpty()) }
    var quarter by rememberSaveable { mutableStateOf(existing?.quarterLabel.orEmpty()) }
    var note by rememberSaveable { mutableStateOf(existing?.outcomeNote.orEmpty()) }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(NexusRadius.lg),
        title = {
            Text(
                text = if (existing == null) "Add optional milestone" else "Edit milestone",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(NexusSpacing.sm)) {
                NexusFormField(
                    value = title,
                    onValueChange = { title = it },
                    label = "Milestone title",
                    error = errors["title"]
                )
                NexusFormField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = "Due date (optional, YYYY-MM-DD)",
                    error = errors["dueDate"]
                )
                NexusFormField(
                    value = quarter,
                    onValueChange = { quarter = it },
                    label = "Quarter tag (optional, e.g., Q1)"
                )
                NexusFormField(
                    value = note,
                    onValueChange = { note = it },
                    label = "Outcome note (optional)",
                    singleLine = false
                )
            }
        },
        confirmButton = {
            NexusPrimaryButton(
                text = if (existing == null) "Add" else "Save",
                onClick = {
                    val resultErrors = onSave(title, dueDate, quarter, note)
                    if (resultErrors.isEmpty()) onDismiss() else errors = resultErrors
                }
            )
        },
        dismissButton = {
            NexusTextActionButton(text = "Cancel", onClick = onDismiss)
        }
    )
}

@Composable
internal fun SelectableChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexusTheme.colors
    Row(
        modifier = modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(NexusRadius.pill))
            .background(if (selected) colors.accentSubtle else colors.surfaceSubtle)
            .border(
                width = NexusBorder.hairline,
                color = if (selected) colors.accentBorder else colors.hairline,
                shape = RoundedCornerShape(NexusRadius.pill)
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = NexusSpacing.sm, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.accent else colors.textSecondary
        )
    }
}

@Composable
private fun NexusFormField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    singleLine: Boolean = true
) {
    val colors = NexusTheme.colors
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
            isError = error != null,
            singleLine = singleLine,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(NexusRadius.sm),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = colors.accent,
                unfocusedBorderColor = colors.hairlineStrong,
                focusedTextColor = colors.textPrimary,
                unfocusedTextColor = colors.textPrimary,
                focusedLabelColor = colors.accent,
                unfocusedLabelColor = colors.textSecondary,
                errorBorderColor = colors.destructive,
                errorLabelColor = colors.destructive
            )
        )
        if (error != null) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = error,
                style = MaterialTheme.typography.labelSmall,
                color = colors.destructive
            )
        }
    }
}

fun GoalMeasurementType.displayLabel(): String = when (this) {
    GoalMeasurementType.NUMERIC -> "Numeric"
    GoalMeasurementType.PERCENTAGE -> "Percent"
    GoalMeasurementType.BINARY -> "Yes / No"
    GoalMeasurementType.MILESTONE_COUNT -> "Milestones"
}

fun GoalProgressMethod.displayLabel(): String = when (this) {
    GoalProgressMethod.MANUAL_VALUE -> "Manual"
    GoalProgressMethod.MILESTONE_RATIO -> "Milestones"
    GoalProgressMethod.OBJECTIVE_AVERAGE -> "Objectives"
    GoalProgressMethod.BINARY_STATUS -> "Status"
}

fun Double.toCleanString(): String =
    if (this % 1.0 == 0.0) this.toLong().toString() else this.toString()
