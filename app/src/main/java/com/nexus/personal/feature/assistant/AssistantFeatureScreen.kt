package com.nexus.personal.feature.assistant

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nexus.personal.ai.AiAction
import com.nexus.personal.ai.AiResult
import com.nexus.personal.ai.ProposedTaskDto
import com.nexus.personal.ui.components.NexusConfirmationDialog
import com.nexus.personal.ui.components.NexusEmptyState
import com.nexus.personal.ui.components.NexusHairlineDivider
import com.nexus.personal.ui.components.NexusIcons
import com.nexus.personal.ui.components.NexusPrimaryButton
import com.nexus.personal.ui.components.NexusSecondaryButton
import com.nexus.personal.ui.components.NexusSectionHeader
import com.nexus.personal.ui.components.NexusTextActionButton
import com.nexus.personal.ui.components.NexusTopBar
import com.nexus.personal.ui.theme.NexusBorder
import com.nexus.personal.ui.theme.NexusIconSize
import com.nexus.personal.ui.theme.NexusRadius
import com.nexus.personal.ui.theme.NexusSpacing
import com.nexus.personal.ui.theme.NexusTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssistantFeatureScreen(
    controller: AssistantController,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by controller.uiState.collectAsState()
    val colors = NexusTheme.colors
    var draftPrompt by rememberSaveable { mutableStateOf("") }
    var confirmFinanceAction by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        NexusTopBar(
            title = "Assistant",
            subtitle = "Cloud AI · User-initiated · ${state.modelName}",
            onSettingsClick = onOpenSettings,
            trailing = {
                if (state.messages.isNotEmpty()) {
                    NexusTextActionButton("Clear", onClick = controller::clearConversation)
                }
            }
        )

        // Cloud & privacy disclosure strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NexusSpacing.screenHorizontal, vertical = NexusSpacing.xxs)
                .clip(RoundedCornerShape(NexusRadius.sm))
                .background(colors.surfaceSubtle)
                .border(NexusBorder.hairline, colors.hairline, RoundedCornerShape(NexusRadius.sm))
                .padding(horizontal = NexusSpacing.sm, vertical = NexusSpacing.xs),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(NexusIcons.Lock, contentDescription = null, tint = colors.accent, modifier = Modifier.size(NexusIconSize.sm))
            Spacer(modifier = Modifier.width(NexusSpacing.xs))
            Text(
                text = if (state.allowFinanceContext) {
                    "Sends request-specific context to cloud AI. Finance opt-in enabled (read-only)."
                } else {
                    "Sends request-specific context to cloud AI. Finance data excluded."
                },
                style = MaterialTheme.typography.labelSmall,
                color = colors.textSecondary
            )
        }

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
                NexusTextActionButton("Dismiss", onClick = controller::clearFeedback)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = NexusSpacing.screenHorizontal,
                end = NexusSpacing.screenHorizontal,
                top = NexusSpacing.sm,
                bottom = NexusSpacing.md
            ),
            verticalArrangement = Arrangement.spacedBy(NexusSpacing.md)
        ) {
            // Dedicated action chips
            item {
                Column {
                    NexusSectionHeader(title = "Dedicated actions")
                    Spacer(modifier = Modifier.height(NexusSpacing.xs))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)
                    ) {
                        AiAction.entries.filter { it != AiAction.CHAT }.forEach { action ->
                            Surface(
                                shape = RoundedCornerShape(NexusRadius.pill),
                                color = colors.surface,
                                border = BorderStroke(NexusBorder.hairline, colors.hairlineStrong),
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clickable(role = Role.Button, enabled = !state.isLoading) {
                                        if (action.requiresFinanceOptIn) {
                                            confirmFinanceAction = true
                                        } else {
                                            controller.runAction(action)
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = NexusSpacing.sm, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = action.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (action.requiresFinanceOptIn) colors.debt else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Missing API key callout
            if (!state.hasApiKey) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(NexusRadius.md),
                        color = colors.warningSubtle,
                        border = BorderStroke(NexusBorder.hairline, colors.warning)
                    ) {
                        Column(modifier = Modifier.padding(NexusSpacing.md)) {
                            Text("No API key configured", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Goals, Today, and Finance all work offline without a key. Add your own cloud AI key in Settings to enable Assistant actions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Spacer(modifier = Modifier.height(NexusSpacing.xs))
                            NexusTextActionButton("Open Settings", onClick = onOpenSettings)
                        }
                    }
                }
            }

            // Loading / cancel
            if (state.isLoading) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(NexusRadius.md),
                        color = colors.surface,
                        border = BorderStroke(NexusBorder.hairline, colors.hairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(NexusSpacing.md),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(NexusSpacing.sm)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = colors.accent)
                            Text("Contacting cloud AI provider…", style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary, modifier = Modifier.weight(1f))
                            NexusTextActionButton("Cancel", onClick = controller::cancelInFlight)
                        }
                    }
                }
            }

            // Error state with Retry
            state.errorState?.let { err ->
                val text = when (err) {
                    AiResult.MissingApiKey -> "Add your API key in Settings before calling the assistant."
                    is AiResult.Offline -> err.message
                    is AiResult.Timeout -> err.message
                    is AiResult.QuotaExceeded -> err.message
                    is AiResult.Unauthorized -> err.message
                    is AiResult.InvalidResponse -> err.message
                    is AiResult.HttpError -> err.message
                    AiResult.Cancelled -> "Request cancelled."
                    is AiResult.Success -> ""
                }
                if (text.isNotBlank()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(NexusRadius.md),
                            color = colors.destructiveSubtle,
                            border = BorderStroke(NexusBorder.hairline, colors.destructive)
                        ) {
                            Row(
                                modifier = Modifier.padding(NexusSpacing.md),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text, style = MaterialTheme.typography.bodySmall, color = colors.textPrimary, modifier = Modifier.weight(1f))
                                if (state.lastAction != null && err != AiResult.MissingApiKey) {
                                    NexusTextActionButton("Retry", onClick = controller::retryLast)
                                }
                            }
                        }
                    }
                }
            }

            // Pending AI Plan Proposal (human approval gate!)
            state.pendingProposal?.let { validated ->
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(NexusRadius.md),
                        color = colors.surfaceElevated,
                        border = BorderStroke(NexusBorder.hairline, colors.accentBorder)
                    ) {
                        Column(modifier = Modifier.padding(NexusSpacing.md), verticalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
                            NexusSectionHeader(title = "Draft plan — approval required")
                            Text(validated.proposal.summary, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)

                            if (validated.warnings.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(NexusRadius.sm))
                                        .background(colors.warningSubtle)
                                        .padding(NexusSpacing.xs)
                                ) {
                                    validated.warnings.forEach { w ->
                                        Text("⚠ $w", style = MaterialTheme.typography.labelSmall, color = colors.warning)
                                    }
                                }
                            }

                            NexusHairlineDivider()
                            validated.proposal.proposedTasks.forEach { dto: ProposedTaskDto ->
                                val selected = dto.tempId in state.selectedTaskIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(role = Role.Checkbox) { controller.toggleProposalTaskSelection(dto.tempId) }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (selected) NexusIcons.CheckCircle else NexusIcons.CircleOutline,
                                        contentDescription = null,
                                        tint = if (selected) colors.accent else colors.textTertiary,
                                        modifier = Modifier.size(NexusIconSize.md)
                                    )
                                    Spacer(modifier = Modifier.width(NexusSpacing.xs))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(dto.title, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                                        Text("${dto.date} · ${dto.durationMinutes} min · ${dto.priority.name.lowercase()}", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                                    }
                                }
                                NexusHairlineDivider()
                            }

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(NexusSpacing.xs)
                            ) {
                                NexusPrimaryButton("Accept all", onClick = { controller.approveProposal(selectedOnly = false) })
                                NexusSecondaryButton("Accept selected", onClick = { controller.approveProposal(selectedOnly = true) })
                                NexusSecondaryButton("Regenerate", onClick = controller::retryLast)
                                NexusTextActionButton("Reject draft", onClick = controller::rejectProposal)
                            }
                        }
                    }
                }
            }

            // Chat history or empty state
            if (state.messages.isEmpty() && !state.isLoading) {
                item {
                    NexusEmptyState(
                        icon = NexusIcons.Assistant,
                        title = "Ready when you are",
                        description = "Choose a planning action above or send a prompt. Proposed tasks always require your preview and approval before saving."
                    )
                }
            } else {
                state.messages.forEach { msg ->
                    item(key = msg.id) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(NexusRadius.md),
                            color = if (msg.fromUser) colors.accentSubtle else colors.surface,
                            border = BorderStroke(
                                NexusBorder.hairline,
                                if (msg.fromUser) colors.accentBorder else colors.hairline
                            )
                        ) {
                            Column(modifier = Modifier.padding(NexusSpacing.md)) {
                                Text(
                                    text = if (msg.fromUser) "You · ${msg.action.label}" else "Assistant · ${msg.action.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.fromUser) colors.accent else colors.textTertiary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            }
                        }
                    }
                }
            }
        }

        // Composer
        Column(modifier = Modifier.fillMaxWidth().background(colors.background)) {
            NexusHairlineDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = NexusSpacing.screenHorizontal, vertical = NexusSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)
            ) {
                OutlinedTextField(
                    value = draftPrompt,
                    onValueChange = { draftPrompt = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ask with selected context…", style = MaterialTheme.typography.bodyMedium, color = colors.textTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(NexusRadius.sm),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.hairlineStrong,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
                NexusPrimaryButton(
                    text = "Send",
                    enabled = draftPrompt.isNotBlank() && !state.isLoading,
                    onClick = {
                        val prompt = draftPrompt.trim()
                        draftPrompt = ""
                        controller.runAction(AiAction.CHAT, userPrompt = prompt)
                    }
                )
            }
        }
    }

    if (confirmFinanceAction) {
        NexusConfirmationDialog(
            title = "Share read-only spending summary?",
            body = "This will send only this month's PKR income, net expense, transfer total, and category totals to your configured cloud AI provider. Individual notes and bank details are not sent. The assistant cannot alter finance records.",
            confirmLabel = "Confirm & send",
            onConfirm = {
                confirmFinanceAction = false
                controller.runAction(AiAction.REVIEW_SPENDING, financeConfirmedAtPointOfUse = true)
            },
            onDismiss = { confirmFinanceAction = false }
        )
    }
}
