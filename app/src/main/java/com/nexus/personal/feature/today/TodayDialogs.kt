package com.nexus.personal.feature.today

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nexus.personal.domain.planning.Goal
import com.nexus.personal.domain.planning.Habit
import com.nexus.personal.domain.planning.HabitFrequency
import com.nexus.personal.domain.planning.TaskItem
import com.nexus.personal.domain.planning.TaskPriority
import com.nexus.personal.ui.components.NexusPrimaryButton
import com.nexus.personal.ui.components.NexusTextActionButton
import com.nexus.personal.ui.theme.NexusBorder
import com.nexus.personal.ui.theme.NexusRadius
import com.nexus.personal.ui.theme.NexusSpacing
import com.nexus.personal.ui.theme.NexusTheme
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TaskEditorDialog(
    existing: TaskItem?,
    goals: List<Goal>,
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, TaskPriority, String?, String?) -> Map<String, String>
) {
    val colors = NexusTheme.colors
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(existing?.description.orEmpty()) }
    var dueDate by rememberSaveable { mutableStateOf((existing?.dueDate ?: defaultDate).toString()) }
    var duration by rememberSaveable { mutableStateOf(existing?.estimatedDurationMinutes?.toString().orEmpty()) }
    var priority by rememberSaveable { mutableStateOf(existing?.priority ?: TaskPriority.MEDIUM) }
    var goalId by rememberSaveable { mutableStateOf(existing?.goalId) }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    TodayDialogShell(
        title = if (existing == null) "Add task" else "Edit task",
        confirmLabel = if (existing == null) "Add" else "Save",
        onDismiss = onDismiss,
        onConfirm = {
            val res = onSave(title, description, dueDate, duration, priority, goalId, existing?.objectiveId)
            if (res.isEmpty()) onDismiss() else errors = res
        }
    ) {
        TodayField(title, { title = it }, "Task title", error = errors["title"])
        TodayField(description, { description = it }, "Notes (optional)", singleLine = false)
        Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
            TodayField(dueDate, { dueDate = it }, "Due (YYYY-MM-DD)", error = errors["dueDate"], modifier = Modifier.weight(1f))
            TodayField(duration, { duration = it }, "Minutes", error = errors["duration"], modifier = Modifier.weight(0.75f), numeric = true)
        }
        Text("Priority", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TaskPriority.entries.forEach { p ->
                TodayChip(p.name.lowercase().replaceFirstChar { it.uppercase() }, priority == p) { priority = p }
            }
        }
        if (goals.isNotEmpty()) {
            Text("Linked goal (optional)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TodayChip("None", goalId == null) { goalId = null }
                goals.forEach { g -> TodayChip(g.title, goalId == g.id) { goalId = g.id } }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitEditorDialog(
    existing: Habit?,
    goals: List<Goal>,
    defaultDate: LocalDate,
    onDismiss: () -> Unit,
    onSave: (String, String, HabitFrequency, String, String?, String, String, Boolean, String) -> Map<String, String>
) {
    val colors = NexusTheme.colors
    var title by rememberSaveable { mutableStateOf(existing?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(existing?.description.orEmpty()) }
    var frequency by rememberSaveable { mutableStateOf(existing?.frequency ?: HabitFrequency.DAILY) }
    var detail by rememberSaveable { mutableStateOf(existing?.frequencyDetail.orEmpty()) }
    var goalId by rememberSaveable { mutableStateOf(existing?.goalId) }
    var startDate by rememberSaveable { mutableStateOf((existing?.startDate ?: defaultDate).toString()) }
    var endDate by rememberSaveable { mutableStateOf(existing?.endDate?.toString().orEmpty()) }
    var reminderEnabled by rememberSaveable { mutableStateOf(existing?.reminderEnabled ?: false) }
    var reminderTime by rememberSaveable {
        mutableStateOf(
            existing?.reminderMinutesOfDay?.let { "%02d:%02d".format(it / 60, it % 60) }.orEmpty()
        )
    }
    var errors by rememberSaveable { mutableStateOf<Map<String, String>>(emptyMap()) }

    TodayDialogShell(
        title = if (existing == null) "New habit" else "Edit habit",
        confirmLabel = if (existing == null) "Add" else "Save",
        onDismiss = onDismiss,
        onConfirm = {
            val res = onSave(title, description, frequency, detail, goalId, startDate, endDate, reminderEnabled, reminderTime)
            if (res.isEmpty()) onDismiss() else errors = res
        }
    ) {
        TodayField(title, { title = it }, "Habit name", error = errors["title"])
        TodayField(description, { description = it }, "Description (optional)", singleLine = false)
        Text("Schedule", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            HabitFrequency.entries.forEach { f ->
                TodayChip(f.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }, frequency == f) { frequency = f }
            }
        }
        if (frequency == HabitFrequency.CUSTOM_DAYS) {
            TodayField(detail, { detail = it }, "Days (e.g., MONDAY,WEDNESDAY,FRIDAY)")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
            TodayField(startDate, { startDate = it }, "Start date", error = errors["startDate"], modifier = Modifier.weight(1f))
            TodayField(endDate, { endDate = it }, "End (optional)", error = errors["endDate"], modifier = Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Reminder preference", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
            Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
        }
        if (reminderEnabled) {
            TodayField(reminderTime, { reminderTime = it }, "Time (HH:MM, 24h)", error = errors["reminder"])
        }
        if (goals.isNotEmpty()) {
            Text("Linked goal (optional)", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TodayChip("None", goalId == null) { goalId = null }
                goals.forEach { g -> TodayChip(g.title, goalId == g.id) { goalId = g.id } }
            }
        }
    }
}

@Composable
private fun TodayDialogShell(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable () -> Unit
) {
    val colors = NexusTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surfaceElevated,
        shape = RoundedCornerShape(NexusRadius.lg),
        title = { Text(title, style = MaterialTheme.typography.titleLarge, color = colors.textPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(NexusSpacing.sm)
            ) { content() }
        },
        confirmButton = { NexusPrimaryButton(text = confirmLabel, onClick = onConfirm) },
        dismissButton = { NexusTextActionButton(text = "Cancel", onClick = onDismiss) }
    )
}

@Composable
internal fun TodayChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = NexusTheme.colors
    Row(
        modifier = Modifier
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
internal fun TodayField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    singleLine: Boolean = true,
    numeric: Boolean = false
) {
    val colors = NexusTheme.colors
    Column(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label, style = MaterialTheme.typography.labelMedium) },
            isError = error != null,
            singleLine = singleLine,
            keyboardOptions = if (numeric) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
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
            Text(error, style = MaterialTheme.typography.labelSmall, color = colors.destructive)
        }
    }
}
