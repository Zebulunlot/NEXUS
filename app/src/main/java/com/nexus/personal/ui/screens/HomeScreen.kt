package com.nexus.personal.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.nexus.personal.ui.components.NexusCategoryMarker
import com.nexus.personal.ui.components.NexusEmptyState
import com.nexus.personal.ui.components.NexusHairlineDivider
import com.nexus.personal.ui.components.NexusIcons
import com.nexus.personal.ui.components.NexusIllustrativeBadge
import com.nexus.personal.ui.components.NexusLinearProgress
import com.nexus.personal.ui.components.NexusListRow
import com.nexus.personal.ui.components.NexusMetricDisplay
import com.nexus.personal.ui.components.NexusPrimaryButton
import com.nexus.personal.ui.components.NexusSectionHeader
import com.nexus.personal.ui.components.NexusTopBar
import com.nexus.personal.ui.preview.IllustrativePreviewData
import com.nexus.personal.ui.theme.NexusBorder
import com.nexus.personal.ui.theme.NexusRadius
import com.nexus.personal.ui.theme.NexusSpacing
import com.nexus.personal.ui.theme.NexusTextStyles
import com.nexus.personal.ui.theme.NexusTheme

@Composable
fun HomeScreen(
    showIllustrativeData: Boolean,
    onOpenSettings: () -> Unit,
    onGoToToday: () -> Unit,
    onGoToGoals: () -> Unit,
    onGoToFinance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexusTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        NexusTopBar(
            title = "Home",
            subtitle = "Wednesday, 30 December",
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
                        icon = NexusIcons.Home,
                        title = "A quiet space to begin",
                        description = "No records exist yet. When persistence is added in Phase 02, your focus, objectives, and PKR summary will appear here.",
                        actionLabel = "Explore Goals",
                        onActionClick = onGoToGoals
                    )
                }
            }
            return@Column
        }

        val nextTask = IllustrativePreviewData.tasks.first()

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
                Column {
                    NexusIllustrativeBadge(label = "Illustrative preview data")
                    Spacer(modifier = Modifier.height(NexusSpacing.sm))
                    Text(
                        text = "Stay with what matters today.",
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.textPrimary
                    )
                }
            }

            // Editorial Next Action highlight (single focused surface, not a card grid)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(NexusRadius.md),
                    color = colors.accentSubtle,
                    border = BorderStroke(NexusBorder.hairline, colors.accentBorder)
                ) {
                    Column(modifier = Modifier.padding(NexusSpacing.md)) {
                        NexusSectionHeader(title = "Up next")
                        Spacer(modifier = Modifier.height(NexusSpacing.xs))
                        Text(
                            text = nextTask.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(NexusSpacing.xxs))
                        Text(
                            text = "${nextTask.objective} · ${nextTask.durationLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(NexusSpacing.md))
                        NexusPrimaryButton(
                            text = "Open Today",
                            onClick = onGoToToday
                        )
                    }
                }
            }

            // Compact inline metrics separated by hairline rules
            item {
                Column {
                    NexusSectionHeader(
                        title = "Monthly snapshot",
                        actionLabel = "Finance",
                        onActionClick = onGoToFinance
                    )
                    Spacer(modifier = Modifier.height(NexusSpacing.xs))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(NexusRadius.md))
                            .background(colors.surface)
                            .border(NexusBorder.hairline, colors.hairline, RoundedCornerShape(NexusRadius.md))
                            .padding(NexusSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(NexusSpacing.md)
                    ) {
                        NexusMetricDisplay(
                            label = "Net cash flow*",
                            value = "+PKR 131,550",
                            caption = "Excl. transfers & debt",
                            valueColor = colors.positive,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(
                            modifier = Modifier
                                .width(NexusBorder.hairline)
                                .height(60.dp)
                                .background(colors.hairline)
                                .align(Alignment.CenterVertically)
                        )
                        NexusMetricDisplay(
                            label = "Habits today*",
                            value = "1 / 3",
                            caption = "2 remaining",
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                }
            }

            // Quiet list rows for monthly objectives
            item {
                Column {
                    NexusSectionHeader(
                        title = "Monthly objectives",
                        actionLabel = "View all",
                        onActionClick = onGoToGoals
                    )
                    Spacer(modifier = Modifier.height(NexusSpacing.xxs))
                    NexusHairlineDivider()
                    IllustrativePreviewData.monthlyObjectives.forEach { goal ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = NexusSpacing.sm)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = goal.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${(goal.progress * 100).toInt()}%",
                                    style = NexusTextStyles.amountSmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(start = NexusSpacing.sm)
                                )
                            }
                            Spacer(modifier = Modifier.height(NexusSpacing.xs))
                            NexusLinearProgress(
                                progress = goal.progress,
                                description = "${goal.title}, ${(goal.progress * 100).toInt()} percent complete"
                            )
                        }
                        NexusHairlineDivider()
                    }
                }
            }

            // Calm footer note reinforcing local-first rules
            item {
                NexusListRow(
                    title = "Local-first & private",
                    subtitle = "*Values shown above are illustrative previews only. AI finance sharing is off by default.",
                    leading = { NexusCategoryMarker(color = colors.accent) },
                    showDivider = false,
                    onClick = onOpenSettings
                )
            }
        }
    }
}
