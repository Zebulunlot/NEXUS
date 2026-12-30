package com.nexus.personal.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nexus.personal.ui.components.NexusCategoryMarker
import com.nexus.personal.ui.components.NexusEmptyState
import com.nexus.personal.ui.components.NexusHairlineDivider
import com.nexus.personal.ui.components.NexusIcons
import com.nexus.personal.ui.components.NexusIllustrativeBadge
import com.nexus.personal.ui.components.NexusLinearProgress
import com.nexus.personal.ui.components.NexusSectionHeader
import com.nexus.personal.ui.components.NexusTopBar
import com.nexus.personal.ui.preview.IllustrativePreviewData
import com.nexus.personal.ui.theme.NexusSpacing
import com.nexus.personal.ui.theme.NexusTextStyles
import com.nexus.personal.ui.theme.NexusTheme

@Composable
fun GoalsScreen(
    showIllustrativeData: Boolean,
    onOpenSettings: () -> Unit,
    onRequestActionInfo: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexusTheme.colors
    var showOptionalQuarters by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        NexusTopBar(
            title = "Goals",
            subtitle = "Annual direction · Monthly focus",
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
                        icon = NexusIcons.Goals,
                        title = "No goals chosen yet",
                        description = "Choose a few annual goals and monthly objectives directly. Quarterly planning is always optional.",
                        actionLabel = "Add goal (Phase 03)",
                        onActionClick = {
                            onRequestActionInfo(
                                "Goals arrive in Phase 03",
                                "This Phase 01 build is a navigable visual shell with no database yet. Goal creation will be wired once Room persistence is added."
                            )
                        }
                    )
                }
            }
            return@Column
        }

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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NexusIllustrativeBadge(label = "Illustrative preview")
                }
            }

            // Optional quarterly planning toggle (never forced!)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = NexusSpacing.minTouchTarget)
                        .clickable(role = Role.Switch) {
                            showOptionalQuarters = !showOptionalQuarters
                        }
                        .semantics(mergeDescendants = true) {},
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show optional quarter tags",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Quarterly planning is optional — annual to monthly works directly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Switch(
                        checked = showOptionalQuarters,
                        onCheckedChange = { showOptionalQuarters = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onAccent,
                            checkedTrackColor = colors.accent,
                            uncheckedThumbColor = colors.textSecondary,
                            uncheckedTrackColor = colors.surfaceSubtle,
                            uncheckedBorderColor = colors.hairlineStrong
                        )
                    )
                }
                NexusHairlineDivider(modifier = Modifier.padding(top = NexusSpacing.xs))
            }

            item {
                Column {
                    NexusSectionHeader(
                        title = "Annual goals",
                        actionLabel = "Add",
                        onActionClick = {
                            onRequestActionInfo(
                                "Prototype action",
                                "Adding and editing annual goals will be enabled in Phase 03 after local persistence is implemented."
                            )
                        }
                    )
                    NexusHairlineDivider()
                    IllustrativePreviewData.annualGoals.forEach { goal ->
                        GoalRow(
                            goal = goal,
                            showQuarter = showOptionalQuarters
                        )
                    }
                }
            }

            item {
                Column {
                    NexusSectionHeader(
                        title = "Monthly objectives",
                        actionLabel = "Propose tasks",
                        onActionClick = {
                            onRequestActionInfo(
                                "AI planning arrives in Phase 07",
                                "You will be able to send selected monthly objectives to the Assistant and preview proposed weekly/daily tasks before approving them."
                            )
                        }
                    )
                    NexusHairlineDivider()
                    IllustrativePreviewData.monthlyObjectives.forEach { goal ->
                        GoalRow(
                            goal = goal,
                            showQuarter = showOptionalQuarters
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalRow(
    goal: IllustrativePreviewData.PreviewGoal,
    showQuarter: Boolean
) {
    val colors = NexusTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .padding(vertical = NexusSpacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = goal.horizon,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textTertiary,
                modifier = Modifier.weight(1f)
            )
            if (showQuarter && goal.quarterOptional != null) {
                NexusCategoryMarker(
                    color = colors.accent,
                    label = goal.quarterOptional
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = goal.title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary
        )
        Spacer(modifier = Modifier.height(NexusSpacing.xs))
        NexusLinearProgress(
            progress = goal.progress,
            description = "${goal.title}, ${(goal.progress * 100).toInt()} percent"
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = goal.statusNote,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
            Text(
                text = "${(goal.progress * 100).toInt()}%",
                style = NexusTextStyles.amountSmall,
                color = colors.textSecondary
            )
        }
    }
    NexusHairlineDivider()
}
