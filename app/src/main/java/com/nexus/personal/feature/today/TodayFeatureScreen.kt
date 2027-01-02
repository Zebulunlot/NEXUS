package com.nexus.personal.feature.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.nexus.personal.domain.planning.Habit
import com.nexus.personal.domain.planning.HabitLogState
import com.nexus.personal.domain.planning.TaskItem
import com.nexus.personal.domain.planning.TaskStatus
import com.nexus.personal.ui.components.NexusEmptyState
import com.nexus.personal.ui.components.NexusHairlineDivider
import com.nexus.personal.ui.components.NexusIcons
import com.nexus.personal.ui.components.NexusLinearProgress
import com.nexus.personal.ui.components.NexusPrimaryButton
import com.nexus.personal.ui.components.NexusSecondaryButton
import com.nexus.personal.ui.components.NexusSectionHeader
import com.nexus.personal.ui.components.NexusTextActionButton
import com.nexus.personal.ui.components.NexusTopBar
import com.nexus.personal.ui.theme.NexusBorder
import com.nexus.personal.ui.theme.NexusIconSize
import com.nexus.personal.ui.theme.NexusRadius
import com.nexus.personal.ui.theme.NexusSpacing
import com.nexus.personal.ui.theme.NexusTextStyles
import com.nexus.personal.ui.theme.NexusTheme
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayFeatureScreen(
    controller: TodayController,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by controller.uiState.collectAsState()
    val colors = NexusTheme.colors

    var showTaskDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<TaskItem?>(null) }
    var showHabitDialog by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        NexusTopBar(
            title = "Today",
            subtitle = "${state.todayDate.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())}, ${state.todayDate}",
            onSettingsClick = onOpenSettings,
            trailing = {
                NexusTextActionButton("Add task", onClick = { editingTask = null; showTaskDialog = true })
            }
        )

        state.feedbackMessage?.let { msg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.accentSubtle)
                    .padding(horizontal = NexusSpacing.screenHorizontal, vertical = NexusSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(msg, style = MaterialTheme.typography.labelMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                if (state.undoTaskId != null) {
                    NexusTextActionButton("Undo", onClick = controller::undoLastTaskAction)
                }
                NexusTextActionButton("Dismiss", onClick = controller::clearFeedback)
            }
            NexusHairlineDivider()
        }

        // Section tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = NexusSpacing.screenHorizontal, vertical = NexusSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)
        ) {
            TodaySection.entries.forEach { section ->
                TodayChip(section.label, state.selectedSection == section) {
                    controller.setSection(section)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = NexusSpacing.screenHorizontal,
                end = NexusSpacing.screenHorizontal,
                top = NexusSpacing.sm,
                bottom = NexusSpacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(NexusSpacing.lg)
        ) {
            when (state.selectedSection) {
                TodaySection.TODAY -> {
                    // Capacity banner (never invents free time!)
                    state.todayCapacity?.let { cap ->
                        item {
                            val availableText = cap.availableMinutes?.let { "${it} min available" } ?: "Availability not set"
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(NexusRadius.md),
                                color = if (cap.isOverCapacity) colors.warningSubtle else colors.surface,
                                border = BorderStroke(
                                    NexusBorder.hairline,
                                    if (cap.isOverCapacity) colors.warning else colors.hairline
                                )
                            ) {
                                Column(modifier = Modifier.padding(NexusSpacing.md)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(
                                            text = "${cap.plannedMinutes} min planned · $availableText",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary
                                        )
                                        if (cap.isOverCapacity) {
                                            Text("Over capacity", style = MaterialTheme.typography.labelMedium, color = colors.warning)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val doneCount = state.todayTasks.count { it.status == TaskStatus.COMPLETED }
                                    val totalCount = state.todayTasks.size
                                    val progress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()
                                    NexusLinearProgress(progress = progress, description = "$doneCount of $totalCount tasks completed")
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "$doneCount / $totalCount tasks done today. Completing tasks does not automatically change goal progress.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Today's tasks
                    item {
                        Column {
                            NexusSectionHeader(
                                title = "Today's tasks",
                                actionLabel = "Quick add",
                                onActionClick = { editingTask = null; showTaskDialog = true }
                            )
                            NexusHairlineDivider()
                            if (state.todayTasks.isEmpty()) {
                                Text(
                                    text = "No tasks scheduled for today yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(vertical = NexusSpacing.sm)
                                )
                            } else {
                                state.todayTasks.forEach { task ->
                                    TaskRow(
                                        task = task,
                                        onToggle = { controller.toggleTaskCompleted(task) },
                                        onEdit = { editingTask = task; showTaskDialog = true },
                                        onSkip = { controller.skipTask(task) },
                                        onTomorrow = { controller.rescheduleTask(task, state.todayDate.plusDays(1)) }
                                    )
                                }
                            }
                        }
                    }

                    // Overdue / Unscheduled surfaced for explicit decision
                    if (state.overdueTasks.isNotEmpty()) {
                        item {
                            Column {
                                NexusSectionHeader(title = "Overdue — needs decision (${state.overdueTasks.size})")
                                NexusHairlineDivider()
                                state.overdueTasks.forEach { task ->
                                    TaskRow(
                                        task = task,
                                        onToggle = { controller.toggleTaskCompleted(task) },
                                        onEdit = { editingTask = task; showTaskDialog = true },
                                        onSkip = { controller.skipTask(task) },
                                        onTomorrow = { controller.rescheduleTask(task, state.todayDate) },
                                        rescheduleLabel = "Move to today"
                                    )
                                }
                            }
                        }
                    }

                    // Habits due today
                    item {
                        Column {
                            NexusSectionHeader(
                                title = "Habits due today",
                                actionLabel = "Add",
                                onActionClick = { editingHabit = null; showHabitDialog = true }
                            )
                            NexusHairlineDivider()
                            if (state.dueHabitsToday.isEmpty()) {
                                Text(
                                    text = "No habits due today.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(vertical = NexusSpacing.sm)
                                )
                            } else {
                                state.dueHabitsToday.forEach { habit ->
                                    val done = state.todayHabitLogs[habit.id]?.state == HabitLogState.COMPLETED
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 52.dp)
                                            .clickable(role = Role.Checkbox) { controller.toggleHabitLog(habit, state.todayDate) }
                                            .semantics(mergeDescendants = true) {
                                                stateDescription = if (done) "Logged" else "Not logged"
                                            }
                                            .padding(vertical = NexusSpacing.xs),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (done) NexusIcons.CheckCircle else NexusIcons.CircleOutline,
                                            contentDescription = null,
                                            tint = if (done) colors.accent else colors.textTertiary,
                                            modifier = Modifier.size(NexusIconSize.lg)
                                        )
                                        Spacer(modifier = Modifier.width(NexusSpacing.sm))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(habit.title, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                                            Text(habit.frequency.name.lowercase().replace('_', ' '), style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                        }
                                    }
                                    NexusHairlineDivider()
                                }
                            }
                        }
                    }
                }

                TodaySection.TASKS -> {
                    item {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TaskFilter.entries.forEach { f ->
                                TodayChip(f.label, state.selectedTaskFilter == f) { controller.setTaskFilter(f) }
                            }
                        }
                    }
                    if (state.filteredTasks.isEmpty()) {
                        item {
                            NexusEmptyState(
                                icon = NexusIcons.Today,
                                title = "No ${state.selectedTaskFilter.label.lowercase()} tasks",
                                description = "Add tasks manually now. AI-assisted weekly/daily planning will plug into this list in Phase 06.",
                                actionLabel = "Add task",
                                onActionClick = { editingTask = null; showTaskDialog = true }
                            )
                        }
                    } else {
                        item {
                            Column {
                                NexusHairlineDivider()
                                state.filteredTasks.forEach { task ->
                                    TaskRow(
                                        task = task,
                                        onToggle = { controller.toggleTaskCompleted(task) },
                                        onEdit = { editingTask = task; showTaskDialog = true },
                                        onSkip = { controller.skipTask(task) },
                                        onTomorrow = { controller.rescheduleTask(task, state.todayDate.plusDays(1)) }
                                    )
                                }
                            }
                        }
                    }
                }

                TodaySection.HABITS -> {
                    item {
                        NexusPrimaryButton("New habit", onClick = { editingHabit = null; showHabitDialog = true })
                    }
                    if (state.allHabits.isEmpty()) {
                        item {
                            NexusEmptyState(
                                icon = NexusIcons.CheckCircle,
                                title = "No habits yet",
                                description = "Habit logs are date-based and independent from tasks. Track consistency gently without streak pressure."
                            )
                        }
                    } else {
                        item {
                            Column {
                                NexusHairlineDivider()
                                state.allHabits.forEach { habit ->
                                    val summary = state.habitConsistency[habit.id]
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable(role = Role.Button) { editingHabit = habit; showHabitDialog = true }
                                            .padding(vertical = NexusSpacing.sm)
                                    ) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(habit.title, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                            Text(
                                                text = "${summary?.completedDays ?: 0} / 7 this week",
                                                style = NexusTextStyles.amountSmall,
                                                color = colors.textSecondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        // Simple non-punitive 7-day consistency squares
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            (0L..6L).forEach { offset ->
                                                val day = state.selectedWeekStart.plusDays(offset)
                                                val logged = summary?.logByDate?.get(day) == HabitLogState.COMPLETED
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(if (logged) colors.accent else colors.surfaceSubtle)
                                                        .border(NexusBorder.hairline, if (logged) colors.accentBorder else colors.hairline, RoundedCornerShape(6.dp))
                                                        .clickable { controller.toggleHabitLog(habit, day) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = day.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (logged) colors.onAccent else colors.textTertiary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    NexusHairlineDivider()
                                }
                            }
                        }
                    }
                }

                TodaySection.AVAILABILITY -> {
                    item {
                        val existing = state.weekAvailability
                        val inputs = remember(state.selectedWeekStart, existing) {
                            mutableStateMapOf<DayOfWeek, String>().apply {
                                DayOfWeek.entries.forEach { day ->
                                    put(day, existing?.minutesFor(day)?.toString().orEmpty())
                                }
                            }
                        }
                        var errors by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

                        Column(verticalArrangement = Arrangement.spacedBy(NexusSpacing.sm)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                NexusTextActionButton("← Prev", onClick = { controller.shiftWeek(-1) })
                                Text("Week of ${state.selectedWeekStart}", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                NexusTextActionButton("Next →", onClick = { controller.shiftWeek(1) })
                            }

                            state.weekCapacity?.let { wc ->
                                val availText = wc.totalAvailableMinutes?.let { "$it min available" } ?: "Not set"
                                Text(
                                    text = "Week total: ${wc.totalPlannedMinutes} min planned · $availText",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (wc.isOverCapacity) colors.warning else colors.textSecondary
                                )
                            }

                            DayOfWeek.entries.forEach { day ->
                                val dayCap = state.weekCapacity?.days?.firstOrNull { it.date.dayOfWeek == day }
                                val capLabel = dayCap?.let {
                                    if (it.availableMinutes != null) "${it.plannedMinutes}/${it.availableMinutes} min"
                                    else "${it.plannedMinutes} min planned · not set"
                                }.orEmpty()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(NexusSpacing.sm)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(day.getDisplayName(TextStyle.FULL, Locale.getDefault()), style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                                        Text(capLabel, style = MaterialTheme.typography.bodySmall, color = if (dayCap?.isOverCapacity == true) colors.warning else colors.textTertiary)
                                    }
                                    TodayField(
                                        value = inputs[day].orEmpty(),
                                        onValueChange = { inputs[day] = it },
                                        label = "min",
                                        error = errors[day.name],
                                        numeric = true,
                                        modifier = Modifier.width(100.dp)
                                    )
                                }
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(NexusSpacing.xs)
                            ) {
                                NexusPrimaryButton("Save week", onClick = {
                                    errors = controller.saveWeeklyAvailability(inputs.toMap(), saveAsTemplate = false)
                                })
                                NexusSecondaryButton("Save as template", onClick = {
                                    errors = controller.saveWeeklyAvailability(inputs.toMap(), saveAsTemplate = true)
                                })
                                NexusSecondaryButton("Copy previous", onClick = controller::copyPreviousWeekOrTemplate)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTaskDialog) {
        TaskEditorDialog(
            existing = editingTask,
            goals = state.activeGoals,
            defaultDate = state.todayDate,
            onDismiss = { showTaskDialog = false },
            onSave = { title, desc, due, dur, prio, gId, oId ->
                controller.saveTask(editingTask, title, desc, due, dur, prio, gId, oId)
            }
        )
    }
    if (showHabitDialog) {
        HabitEditorDialog(
            existing = editingHabit,
            goals = state.activeGoals,
            defaultDate = state.todayDate,
            onDismiss = { showHabitDialog = false },
            onSave = { title, desc, freq, detail, gId, start, end, rem, remTime ->
                controller.saveHabit(editingHabit, title, desc, freq, detail, gId, start, end, rem, remTime)
            }
        )
    }
}

@Composable
private fun TaskRow(
    task: TaskItem,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onSkip: () -> Unit,
    onTomorrow: () -> Unit,
    rescheduleLabel: String = "Tomorrow"
) {
    val colors = NexusTheme.colors
    val done = task.status == TaskStatus.COMPLETED
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = NexusSpacing.xs)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(role = Role.Checkbox, onClick = onToggle)
                .semantics(mergeDescendants = true) {
                    stateDescription = if (done) "Completed" else task.status.name.lowercase()
                },
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (done) NexusIcons.CheckCircle else NexusIcons.CircleOutline,
                contentDescription = null,
                tint = if (done) colors.accent else colors.textTertiary,
                modifier = Modifier.size(NexusIconSize.lg)
            )
            Spacer(modifier = Modifier.width(NexusSpacing.sm))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (done) colors.textTertiary else colors.textPrimary,
                    textDecoration = if (done) TextDecoration.LineThrough else null
                )
                val meta = listOfNotNull(
                    task.dueDate?.toString(),
                    task.estimatedDurationMinutes?.let { "$it min" },
                    task.priority.name.lowercase()
                ).joinToString(" · ")
                Text(meta, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
            NexusTextActionButton("Edit", onClick = onEdit)
            if (!done) {
                NexusTextActionButton(rescheduleLabel, onClick = onTomorrow)
                NexusTextActionButton("Skip", onClick = onSkip)
            }
        }
    }
    NexusHairlineDivider()
}
