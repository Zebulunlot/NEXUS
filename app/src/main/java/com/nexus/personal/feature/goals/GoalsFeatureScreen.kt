package com.nexus.personal.feature.goals

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.nexus.personal.domain.planning.Goal
import com.nexus.personal.domain.planning.GoalMilestone
import com.nexus.personal.domain.planning.GoalProgressCalculator
import com.nexus.personal.domain.planning.GoalStatus
import com.nexus.personal.domain.planning.MilestoneStatus
import com.nexus.personal.domain.planning.MonthlyObjective
import com.nexus.personal.domain.planning.ObjectiveStatus
import com.nexus.personal.ui.components.NexusCategoryMarker
import com.nexus.personal.ui.components.NexusConfirmationDialog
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

@Composable
fun GoalsFeatureScreen(
    controller: GoalsController,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by controller.uiState.collectAsState()
    val colors = NexusTheme.colors

    var editingGoal by remember { mutableStateOf<Goal?>(null) }
    var showGoalEditor by remember { mutableStateOf(false) }

    var editingObjective by remember { mutableStateOf<MonthlyObjective?>(null) }
    var showObjectiveEditor by remember { mutableStateOf(false) }

    var showProgressDialog by remember { mutableStateOf(false) }
    var editingMilestone by remember { mutableStateOf<GoalMilestone?>(null) }
    var showMilestoneEditor by remember { mutableStateOf(false) }

    var confirmStatusChange by remember { mutableStateOf<Pair<Goal, GoalStatus>?>(null) }

    BackHandler(enabled = state.selectedGoal != null) {
        controller.selectGoal(null)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        // Optional feedback / undo strip
        state.feedbackMessage?.let { message ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.accentSubtle)
                    .padding(horizontal = NexusSpacing.screenHorizontal, vertical = NexusSpacing.xs),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                state.undoStatusChange?.let {
                    NexusTextActionButton(
                        text = "Undo",
                        onClick = { controller.undoLastStatusChange() }
                    )
                }
                NexusTextActionButton(
                    text = "Dismiss",
                    onClick = { controller.clearFeedback() }
                )
            }
            NexusHairlineDivider()
        }

        val selectedGoal = state.selectedGoal
        if (selectedGoal == null) {
            GoalsListContent(
                state = state,
                onOpenSettings = onOpenSettings,
                onSelectFilter = controller::setFilter,
                onSelectGoal = { controller.selectGoal(it.id) },
                onCreateGoal = {
                    editingGoal = null
                    showGoalEditor = true
                }
            )
        } else {
            GoalDetailContent(
                goal = selectedGoal,
                progress = state.selectedGoalProgress,
                objectives = state.selectedObjectives,
                milestones = state.selectedMilestones,
                progressLogs = state.selectedProgressLogs,
                onBack = { controller.selectGoal(null) },
                onEditGoal = {
                    editingGoal = selectedGoal
                    showGoalEditor = true
                },
                onAddObjective = {
                    editingObjective = null
                    showObjectiveEditor = true
                },
                onEditObjective = { obj ->
                    editingObjective = obj
                    showObjectiveEditor = true
                },
                onObjectiveStatusChange = controller::setObjectiveStatus,
                onRecordProgress = { showProgressDialog = true },
                onAddMilestone = {
                    editingMilestone = null
                    showMilestoneEditor = true
                },
                onToggleMilestone = controller::toggleMilestoneCompleted,
                onRequestStatusChange = { target ->
                    if (target == GoalStatus.ARCHIVED || target == GoalStatus.ABANDONED) {
                        confirmStatusChange = selectedGoal to target
                    } else {
                        controller.changeGoalStatus(selectedGoal, target)
                    }
                }
            )
        }
    }

    if (showGoalEditor) {
        GoalEditorDialog(
            existing = editingGoal,
            defaultStartDate = controller.todayDate(),
            onDismiss = { showGoalEditor = false },
            onSave = { title, desc, category, start, end, type, unit, base, target, method ->
                controller.saveGoal(
                    existing = editingGoal,
                    title = title,
                    description = desc,
                    category = category,
                    startDateText = start,
                    endDateText = end,
                    measurementType = type,
                    unit = unit,
                    baselineText = base,
                    targetText = target,
                    progressMethod = method
                )
            }
        )
    }

    val activeGoal = state.selectedGoal
    if (showObjectiveEditor && activeGoal != null) {
        ObjectiveEditorDialog(
            existing = editingObjective,
            defaultDate = controller.todayDate(),
            onDismiss = { showObjectiveEditor = false },
            onSave = { title, desc, year, month, target, unit, notes ->
                controller.saveMonthlyObjective(
                    annualGoalId = activeGoal.id,
                    existing = editingObjective,
                    title = title,
                    description = desc,
                    yearText = year,
                    monthText = month,
                    measurableTargetText = target,
                    unit = unit,
                    notes = notes
                )
            }
        )
    }

    if (showProgressDialog && activeGoal != null) {
        ProgressEntryDialog(
            unitLabel = activeGoal.unit,
            defaultDate = controller.todayDate(),
            onDismiss = { showProgressDialog = false },
            onSave = { date, value, note ->
                controller.recordGoalProgress(activeGoal.id, date, value, note)
            }
        )
    }

    if (showMilestoneEditor && activeGoal != null) {
        MilestoneEditorDialog(
            existing = editingMilestone,
            onDismiss = { showMilestoneEditor = false },
            onSave = { title, due, quarter, note ->
                controller.saveMilestone(activeGoal.id, editingMilestone, title, due, quarter, note)
            }
        )
    }

    confirmStatusChange?.let { (goal, newStatus) ->
        val verb = if (newStatus == GoalStatus.ARCHIVED) "Archive" else "Abandon"
        NexusConfirmationDialog(
            title = "$verb this goal?",
            body = "Historical objectives, milestones, and progress logs will be preserved. You can undo or restore it later.",
            confirmLabel = verb,
            onConfirm = {
                controller.changeGoalStatus(goal, newStatus)
                confirmStatusChange = null
            },
            onDismiss = { confirmStatusChange = null }
        )
    }
}

@Composable
private fun GoalsListContent(
    state: GoalsUiState,
    onOpenSettings: () -> Unit,
    onSelectFilter: (GoalsFilter) -> Unit,
    onSelectGoal: (Goal) -> Unit,
    onCreateGoal: () -> Unit
) {
    val colors = NexusTheme.colors
    Column(modifier = Modifier.fillMaxSize()) {
        NexusTopBar(
            title = "Goals",
            subtitle = "Annual direction · Monthly objectives",
            onSettingsClick = onOpenSettings
        )

        // Status filter strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = NexusSpacing.screenHorizontal, vertical = NexusSpacing.xs),
            horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)
        ) {
            GoalsFilter.entries.forEach { filter ->
                SelectableChip(
                    label = filter.label,
                    selected = state.filter == filter,
                    onClick = { onSelectFilter(filter) }
                )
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
            if (state.allGoals.isEmpty()) {
                item {
                    NexusEmptyState(
                        icon = NexusIcons.Goals,
                        title = "Start with one annual goal",
                        description = "Annual goals set direction for the year. Monthly objectives break a goal into this month's outcomes. Daily tasks come later in Today — quarterly planning is optional.",
                        actionLabel = "Create annual goal",
                        onActionClick = onCreateGoal
                    )
                }
            } else if (state.filteredGoals.isEmpty()) {
                item {
                    NexusEmptyState(
                        icon = NexusIcons.Goals,
                        title = "No ${state.filter.label.lowercase()} goals",
                        description = "Switch filters above to see goals in other states, or create a new annual goal.",
                        actionLabel = "New goal",
                        onActionClick = onCreateGoal
                    )
                }
            } else {
                item {
                    NexusPrimaryButton(
                        text = "New annual goal",
                        onClick = onCreateGoal,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                state.groupedByCategory.forEach { (category, goals) ->
                    item(key = "cat_$category") {
                        Column {
                            NexusSectionHeader(title = category)
                            NexusHairlineDivider()
                            goals.forEach { goal ->
                                val progress = GoalProgressCalculator.normalizedProgress(goal)
                                val hasRecordedValue = goal.currentValue != null || goal.status == GoalStatus.COMPLETED
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Button) { onSelectGoal(goal) }
                                        .semantics(mergeDescendants = true) {}
                                        .padding(vertical = NexusSpacing.md)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = goal.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(NexusSpacing.xs))
                                        NexusCategoryMarker(
                                            color = statusColor(goal.status),
                                            label = goal.status.name.lowercase().replaceFirstChar { it.uppercase() }
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "${goal.startDate} to ${goal.endDate} · ${goal.progressMethod.displayLabel()}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(NexusSpacing.xs))
                                    NexusLinearProgress(
                                        progress = progress,
                                        description = "${goal.title} progress ${(progress * 100).toInt()} percent"
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (hasRecordedValue) {
                                            formatGoalProgressLabel(goal, progress)
                                        } else {
                                            "No progress recorded yet"
                                        },
                                        style = NexusTextStyles.amountSmall,
                                        color = colors.textTertiary
                                    )
                                }
                                NexusHairlineDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalDetailContent(
    goal: Goal,
    progress: Float,
    objectives: List<MonthlyObjective>,
    milestones: List<GoalMilestone>,
    progressLogs: List<com.nexus.personal.domain.planning.GoalProgressLog>,
    onBack: () -> Unit,
    onEditGoal: () -> Unit,
    onAddObjective: () -> Unit,
    onEditObjective: (MonthlyObjective) -> Unit,
    onObjectiveStatusChange: (MonthlyObjective, ObjectiveStatus) -> Unit,
    onRecordProgress: () -> Unit,
    onAddMilestone: () -> Unit,
    onToggleMilestone: (GoalMilestone) -> Unit,
    onRequestStatusChange: (GoalStatus) -> Unit
) {
    val colors = NexusTheme.colors
    Column(modifier = Modifier.fillMaxSize()) {
        NexusTopBar(
            title = "Goal detail",
            subtitle = goal.category,
            showBack = true,
            onBackClick = onBack,
            trailing = {
                NexusTextActionButton(text = "Edit", onClick = onEditGoal)
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = NexusSpacing.screenHorizontal,
                end = NexusSpacing.screenHorizontal,
                top = NexusSpacing.xs,
                bottom = NexusSpacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(NexusSpacing.lg)
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(NexusRadius.md),
                    color = colors.surface,
                    border = BorderStroke(NexusBorder.hairline, colors.hairline)
                ) {
                    Column(modifier = Modifier.padding(NexusSpacing.md)) {
                        NexusCategoryMarker(
                            color = statusColor(goal.status),
                            label = goal.status.name.lowercase().replaceFirstChar { it.uppercase() }
                        )
                        Spacer(modifier = Modifier.height(NexusSpacing.xs))
                        Text(
                            text = goal.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = colors.textPrimary
                        )
                        if (goal.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(NexusSpacing.xs))
                            Text(
                                text = goal.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(NexusSpacing.sm))
                        Text(
                            text = "${goal.startDate} → ${goal.endDate} · Method: ${goal.progressMethod.displayLabel()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary
                        )
                        Spacer(modifier = Modifier.height(NexusSpacing.sm))
                        NexusLinearProgress(progress = progress, description = "Goal progress ${(progress * 100).toInt()} percent")
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (goal.currentValue != null || goal.status == GoalStatus.COMPLETED || milestones.isNotEmpty()) {
                                formatGoalProgressLabel(goal, progress)
                            } else {
                                "No progress recorded yet. Task completion never changes this automatically."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(NexusSpacing.md))
                        Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
                            NexusPrimaryButton(
                                text = "Add monthly objective",
                                onClick = onAddObjective,
                                modifier = Modifier.weight(1f)
                            )
                            NexusSecondaryButton(
                                text = "Log progress",
                                onClick = onRecordProgress
                            )
                        }
                    }
                }
            }

            // Monthly objectives (core workflow — directly under goal)
            item {
                Column {
                    NexusSectionHeader(
                        title = "Monthly objectives",
                        actionLabel = "Add",
                        onActionClick = onAddObjective
                    )
                    NexusHairlineDivider()
                    if (objectives.isEmpty()) {
                        Text(
                            text = "No monthly objectives yet. Add one directly for this month — no quarterly plan required.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(vertical = NexusSpacing.md)
                        )
                    } else {
                        objectives.forEach { obj ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(role = Role.Button) { onEditObjective(obj) }
                                    .padding(vertical = NexusSpacing.sm)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${obj.year}-${obj.month.toString().padStart(2, '0')}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent
                                    )
                                    Text(
                                        text = obj.status.name.lowercase().replace('_', ' '),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.textTertiary
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = obj.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary
                                )
                                obj.measurableTarget?.let { t ->
                                    Text(
                                        text = "Target: ${t.toCleanString()} ${obj.unit.orEmpty()}".trim(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                                if (obj.status == ObjectiveStatus.ACTIVE) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
                                        NexusTextActionButton(
                                            text = "Complete",
                                            onClick = { onObjectiveStatusChange(obj, ObjectiveStatus.COMPLETED) }
                                        )
                                        NexusTextActionButton(
                                            text = "Archive",
                                            onClick = { onObjectiveStatusChange(obj, ObjectiveStatus.ARCHIVED) }
                                        )
                                    }
                                }
                            }
                            NexusHairlineDivider()
                        }
                    }
                }
            }

            // Optional quarterly milestones (ignorable!)
            item {
                Column {
                    NexusSectionHeader(
                        title = "Optional milestones",
                        actionLabel = "Add",
                        onActionClick = onAddMilestone
                    )
                    NexusHairlineDivider()
                    if (milestones.isEmpty()) {
                        Text(
                            text = "Optional. Skip this completely if monthly objectives are enough.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                            modifier = Modifier.padding(vertical = NexusSpacing.sm)
                        )
                    } else {
                        milestones.forEach { ms ->
                            val done = ms.status == MilestoneStatus.COMPLETED
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable(role = Role.Checkbox) { onToggleMilestone(ms) }
                                    .semantics(mergeDescendants = true) {
                                        stateDescription = if (done) "Completed" else "Planned"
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
                                    Text(
                                        text = ms.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (done) colors.textTertiary else colors.textPrimary,
                                        textDecoration = if (done) TextDecoration.LineThrough else null
                                    )
                                    val meta = listOfNotNull(ms.quarterLabel, ms.dueDate?.toString()).joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textSecondary
                                        )
                                    }
                                }
                            }
                            NexusHairlineDivider()
                        }
                    }
                }
            }

            // Manual progress history
            item {
                Column {
                    NexusSectionHeader(title = "Progress history")
                    NexusHairlineDivider()
                    if (progressLogs.isEmpty()) {
                        Text(
                            text = "No progress entries recorded yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary,
                            modifier = Modifier.padding(vertical = NexusSpacing.sm)
                        )
                    } else {
                        progressLogs.forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = NexusSpacing.xs),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.recordedDate.toString(),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textSecondary
                                    )
                                    if (entry.note.isNotBlank()) {
                                        Text(
                                            text = entry.note,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textTertiary
                                        )
                                    }
                                }
                                Text(
                                    text = "${entry.value.toCleanString()} ${goal.unit}".trim(),
                                    style = NexusTextStyles.amount,
                                    color = colors.textPrimary
                                )
                            }
                            NexusHairlineDivider()
                        }
                    }
                }
            }

            // Lifecycle actions (prefer archive over hard delete)
            item {
                Column {
                    NexusSectionHeader(title = "Status & lifecycle")
                    Spacer(modifier = Modifier.height(NexusSpacing.xs))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(NexusSpacing.xs)
                    ) {
                        if (goal.status != GoalStatus.ACTIVE) {
                            NexusSecondaryButton(text = "Resume", onClick = { onRequestStatusChange(GoalStatus.ACTIVE) })
                        }
                        if (goal.status == GoalStatus.ACTIVE) {
                            NexusSecondaryButton(text = "Pause", onClick = { onRequestStatusChange(GoalStatus.PAUSED) })
                            NexusSecondaryButton(text = "Complete", onClick = { onRequestStatusChange(GoalStatus.COMPLETED) })
                        }
                        if (goal.status != GoalStatus.ABANDONED) {
                            NexusSecondaryButton(text = "Abandon", onClick = { onRequestStatusChange(GoalStatus.ABANDONED) })
                        }
                        if (goal.status != GoalStatus.ARCHIVED) {
                            NexusSecondaryButton(text = "Archive", onClick = { onRequestStatusChange(GoalStatus.ARCHIVED) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun statusColor(status: GoalStatus) = when (status) {
    GoalStatus.ACTIVE -> NexusTheme.colors.accent
    GoalStatus.COMPLETED -> NexusTheme.colors.positive
    GoalStatus.PAUSED -> NexusTheme.colors.warning
    GoalStatus.ABANDONED -> NexusTheme.colors.destructive
    GoalStatus.ARCHIVED -> NexusTheme.colors.textTertiary
}

private fun formatGoalProgressLabel(goal: Goal, progress: Float): String {
    val pct = "${(progress * 100).toInt()}%"
    val current = goal.currentValue
    return if (current != null) {
        "${current.toCleanString()} / ${goal.target.toCleanString()} ${goal.unit} ($pct)".replace("  ", " ")
    } else {
        "$pct complete"
    }
}
