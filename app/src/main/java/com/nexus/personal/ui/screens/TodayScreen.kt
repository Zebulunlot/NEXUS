package com.nexus.personal.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.nexus.personal.ui.components.NexusEmptyState
import com.nexus.personal.ui.components.NexusHairlineDivider
import com.nexus.personal.ui.components.NexusIcons
import com.nexus.personal.ui.components.NexusIllustrativeBadge
import com.nexus.personal.ui.components.NexusPrimaryButton
import com.nexus.personal.ui.components.NexusSectionHeader
import com.nexus.personal.ui.components.NexusTopBar
import com.nexus.personal.ui.preview.IllustrativePreviewData
import com.nexus.personal.ui.theme.NexusBorder
import com.nexus.personal.ui.theme.NexusIconSize
import com.nexus.personal.ui.theme.NexusRadius
import com.nexus.personal.ui.theme.NexusSpacing
import com.nexus.personal.ui.theme.NexusTheme

@Composable
fun TodayScreen(
    showIllustrativeData: Boolean,
    onOpenSettings: () -> Unit,
    onRequestActionInfo: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexusTheme.colors
    // Ephemeral UI-only state for trying out checkmarks in the Phase 01 prototype
    val taskDone = remember {
        mutableStateMapOf<String, Boolean>().apply {
            IllustrativePreviewData.tasks.forEach { put(it.id, it.completed) }
        }
    }
    val habitDone = remember {
        mutableStateMapOf<String, Boolean>().apply {
            IllustrativePreviewData.habits.forEach { put(it.id, it.doneToday) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        NexusTopBar(
            title = "Today",
            subtitle = "Focus on one clear next action",
            onSettingsClick = onOpenSettings
        )

        if (!showIllustrativeData) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    horizontal = NexusSpacing.screenHorizontal,
                    vertical = NexusSpacing.md
                )
            ) {
                item {
                    NexusEmptyState(
                        icon = NexusIcons.Today,
                        title = "Today is clear",
                        description = "No tasks or habits are scheduled yet. Approved tasks from manual entry or the Assistant will appear here.",
                        actionLabel = "Add task (Phase 04)",
                        onActionClick = {
                            onRequestActionInfo(
                                "Tasks & habits arrive in Phase 04",
                                "This screen is a Phase 01 visual shell. Persistent tasks and habit check-ins will be added after the Room layer."
                            )
                        }
                    )
                }
            }
            return@Column
        }

        val tasks = IllustrativePreviewData.tasks
        val nextTask = tasks.firstOrNull { taskDone[it.id] != true } ?: tasks.first()
        val remainingTasks = tasks.filter { it.id != nextTask.id }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = NexusSpacing.screenHorizontal,
                end = NexusSpacing.screenHorizontal,
                top = NexusSpacing.xs,
                bottom = NexusSpacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(NexusSpacing.lg)
        ) {
            item {
                NexusIllustrativeBadge(label = "Illustrative preview · UI-only toggles")
            }

            // Obvious Next Action hero
            item {
                val isDone = taskDone[nextTask.id] == true
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(NexusRadius.md),
                    color = colors.surfaceElevated,
                    border = BorderStroke(
                        width = NexusBorder.hairline,
                        color = if (isDone) colors.hairline else colors.accentBorder
                    )
                ) {
                    Column(modifier = Modifier.padding(NexusSpacing.md)) {
                        NexusSectionHeader(title = if (isDone) "All tasks complete" else "Next action")
                        Spacer(modifier = Modifier.height(NexusSpacing.xs))
                        Text(
                            text = nextTask.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = if (isDone) colors.textSecondary else colors.textPrimary,
                            textDecoration = if (isDone) TextDecoration.LineThrough else null
                        )
                        Spacer(modifier = Modifier.height(NexusSpacing.xxs))
                        Text(
                            text = "${nextTask.objective} · ${nextTask.durationLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(NexusSpacing.md))
                        NexusPrimaryButton(
                            text = if (isDone) "Mark incomplete" else "Mark done",
                            onClick = { taskDone[nextTask.id] = !isDone },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Remaining tasks
            item {
                Column {
                    NexusSectionHeader(
                        title = "Also today",
                        actionLabel = "Add",
                        onActionClick = {
                            onRequestActionInfo(
                                "Prototype action",
                                "Persistent task creation will be implemented in Phase 04."
                            )
                        }
                    )
                    NexusHairlineDivider()
                    remainingTasks.forEach { task ->
                        val checked = taskDone[task.id] == true
                        CheckableRow(
                            title = task.title,
                            subtitle = "${task.objective} · ${task.durationLabel}",
                            checked = checked,
                            onToggle = { taskDone[task.id] = !checked }
                        )
                    }
                }
            }

            // Habits
            item {
                val doneCount = IllustrativePreviewData.habits.count { habitDone[it.id] == true }
                Column {
                    NexusSectionHeader(title = "Habits · $doneCount of ${IllustrativePreviewData.habits.size}")
                    NexusHairlineDivider()
                    IllustrativePreviewData.habits.forEach { habit ->
                        val checked = habitDone[habit.id] == true
                        CheckableRow(
                            title = habit.title,
                            subtitle = habit.cadence,
                            checked = checked,
                            onToggle = { habitDone[habit.id] = !checked }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckableRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit
) {
    val colors = NexusTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Checkbox, onClick = onToggle)
            .semantics(mergeDescendants = true) {
                stateDescription = if (checked) "Completed" else "Not completed"
            }
            .padding(vertical = NexusSpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (checked) NexusIcons.CheckCircle else NexusIcons.CircleOutline,
            contentDescription = null,
            tint = if (checked) colors.accent else colors.textTertiary,
            modifier = Modifier.size(NexusIconSize.lg)
        )
        Spacer(modifier = Modifier.width(NexusSpacing.sm))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (checked) colors.textTertiary else colors.textPrimary,
                textDecoration = if (checked) TextDecoration.LineThrough else null
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
    }
    NexusHairlineDivider()
}
