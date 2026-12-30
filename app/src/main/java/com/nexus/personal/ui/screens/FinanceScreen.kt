package com.nexus.personal.ui.screens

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.nexus.personal.ui.components.NexusBreakdownSegment
import com.nexus.personal.ui.components.NexusCategoryMarker
import com.nexus.personal.ui.components.NexusChartContainer
import com.nexus.personal.ui.components.NexusEmptyState
import com.nexus.personal.ui.components.NexusHairlineDivider
import com.nexus.personal.ui.components.NexusIcons
import com.nexus.personal.ui.components.NexusIllustrativeBadge
import com.nexus.personal.ui.components.NexusListRow
import com.nexus.personal.ui.components.NexusMetricDisplay
import com.nexus.personal.ui.components.NexusSectionHeader
import com.nexus.personal.ui.components.NexusTopBar
import com.nexus.personal.ui.preview.IllustrativePreviewData
import com.nexus.personal.ui.preview.IllustrativePreviewData.LedgerKind
import com.nexus.personal.ui.theme.NexusBorder
import com.nexus.personal.ui.theme.NexusRadius
import com.nexus.personal.ui.theme.NexusSpacing
import com.nexus.personal.ui.theme.NexusTextStyles
import com.nexus.personal.ui.theme.NexusTheme

@Composable
fun FinanceScreen(
    showIllustrativeData: Boolean,
    onOpenSettings: () -> Unit,
    onRequestActionInfo: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexusTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        NexusTopBar(
            title = "Finance",
            subtitle = "PKR · Exact integer paisa ledger",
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
                        icon = NexusIcons.Finance,
                        title = "No finance records yet",
                        description = "All PKR balances will be stored locally as integer paisa (Long) and computed deterministically in app code. Transfers and debt principal stay separate from income/expense.",
                        actionLabel = "Add account (Phase 05)",
                        onActionClick = {
                            onRequestActionInfo(
                                "Finance ledger arrives in Phase 05",
                                "This Phase 01 screen is a visual prototype only. No financial figures are stored as real records."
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
                NexusIllustrativeBadge(label = "Illustrative PKR figures · Not real records")
            }

            // Primary cash-flow summary — legible exact tabular numbers
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(NexusRadius.md))
                        .background(colors.surface)
                        .border(NexusBorder.hairline, colors.hairline, RoundedCornerShape(NexusRadius.md))
                        .padding(NexusSpacing.md)
                ) {
                    NexusMetricDisplay(
                        label = "Operating net cash flow (example)",
                        value = "+PKR 131,550.00",
                        caption = "Income minus expense only. Transfers and debt principal are excluded.",
                        valueColor = colors.positive,
                        large = true
                    )
                    Spacer(modifier = Modifier.height(NexusSpacing.md))
                    NexusHairlineDivider()
                    Spacer(modifier = Modifier.height(NexusSpacing.md))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NexusSpacing.md)
                    ) {
                        NexusMetricDisplay(
                            label = "Income",
                            value = "PKR 150,000",
                            valueColor = colors.positive,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(
                            modifier = Modifier
                                .width(NexusBorder.hairline)
                                .height(42.dp)
                                .background(colors.hairline)
                                .align(Alignment.CenterVertically)
                        )
                        NexusMetricDisplay(
                            label = "Expenses",
                            value = "PKR 18,450",
                            valueColor = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Clean, labeled deterministic breakdown bar (no decorative charts)
            item {
                NexusChartContainer(
                    title = "Cash movement breakdown",
                    subtitle = "Example month",
                    segments = listOf(
                        NexusBreakdownSegment(
                            label = "Income",
                            formattedValue = "PKR 150,000",
                            ratio = 1.0f,
                            color = colors.positive
                        ),
                        NexusBreakdownSegment(
                            label = "Expenses",
                            formattedValue = "PKR 18,450",
                            ratio = 0.123f,
                            color = colors.destructive
                        ),
                        NexusBreakdownSegment(
                            label = "Internal transfers",
                            formattedValue = "PKR 25,000",
                            ratio = 0.167f,
                            color = colors.transfer
                        ),
                        NexusBreakdownSegment(
                            label = "Debt principal",
                            formattedValue = "PKR 10,000",
                            ratio = 0.067f,
                            color = colors.debt
                        )
                    ),
                    footnote = "Internal transfers and debt principal are displayed separately and never mixed into income or expense totals."
                )
            }

            // Ledger rows distinguishing all 4 accounting kinds
            item {
                Column {
                    NexusSectionHeader(
                        title = "Recent ledger entries",
                        actionLabel = "Record",
                        onActionClick = {
                            onRequestActionInfo(
                                "Prototype action",
                                "Recording real PKR income, expense, transfer, and debt principal entries will be implemented in Phase 05."
                            )
                        }
                    )
                    NexusHairlineDivider()
                    IllustrativePreviewData.ledgerEntries.forEach { entry ->
                        val markerColor = when (entry.kind) {
                            LedgerKind.Income -> colors.positive
                            LedgerKind.Expense -> colors.destructive
                            LedgerKind.Transfer -> colors.transfer
                            LedgerKind.DebtPrincipal -> colors.debt
                        }
                        val amountColor = when (entry.kind) {
                            LedgerKind.Income -> colors.positive
                            LedgerKind.Expense -> colors.textPrimary
                            LedgerKind.Transfer -> colors.transfer
                            LedgerKind.DebtPrincipal -> colors.debt
                        }
                        NexusListRow(
                            title = entry.title,
                            subtitle = entry.detail,
                            leading = { NexusCategoryMarker(color = markerColor) },
                            trailing = {
                                Text(
                                    text = entry.amountDisplay,
                                    style = NexusTextStyles.amount,
                                    color = amountColor,
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
