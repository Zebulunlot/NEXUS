package com.nexus.personal.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nexus.personal.ui.components.NexusEmptyState
import com.nexus.personal.ui.components.NexusHairlineDivider
import com.nexus.personal.ui.components.NexusIcons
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
fun AssistantScreen(
    showIllustrativeData: Boolean,
    onOpenSettings: () -> Unit,
    onRequestActionInfo: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NexusTheme.colors
    var draftPrompt by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        NexusTopBar(
            title = "Assistant",
            subtitle = "User-initiated · Preview before approval",
            onSettingsClick = onOpenSettings
        )

        // Privacy status strip (finance sharing OFF by default)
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
            Icon(
                imageVector = NexusIcons.Lock,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(NexusIconSize.sm)
            )
            Spacer(modifier = Modifier.width(NexusSpacing.xs))
            Text(
                text = "AI offline in Phase 01 · Finance sharing off by default",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textSecondary
            )
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = NexusSpacing.screenHorizontal,
                end = NexusSpacing.screenHorizontal,
                top = NexusSpacing.md,
                bottom = NexusSpacing.md
            ),
            verticalArrangement = Arrangement.spacedBy(NexusSpacing.lg)
        ) {
            // Dedicated action entry points (always accessible alongside chat)
            item {
                Column {
                    NexusSectionHeader(title = "Quick actions")
                    Spacer(modifier = Modifier.height(NexusSpacing.xs))
                    NexusHairlineDivider()
                    IllustrativePreviewData.assistantPrompts.forEach { (title, description) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable(role = Role.Button) {
                                    onRequestActionInfo(
                                        "$title (Phase 07)",
                                        "Cloud AI calls are intentionally not implemented in Phase 01. When connected, this action will build a request-specific context preview for your approval."
                                    )
                                }
                                .semantics(mergeDescendants = true) {}
                                .padding(vertical = NexusSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary
                                )
                                Text(
                                    text = description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(NexusSpacing.sm))
                            Icon(
                                imageVector = NexusIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.textTertiary,
                                modifier = Modifier.size(NexusIconSize.md)
                            )
                        }
                        NexusHairlineDivider()
                    }
                }
            }

            // Conversation preview OR calm empty state
            item {
                Column {
                    NexusSectionHeader(title = "Conversation")
                    Spacer(modifier = Modifier.height(NexusSpacing.xs))
                    if (!showIllustrativeData) {
                        NexusEmptyState(
                            icon = NexusIcons.Assistant,
                            title = "No messages yet",
                            description = "Start a request when you want weekly/daily task proposals or review help. Nothing is sent automatically."
                        )
                    } else {
                        IllustrativePreviewData.assistantSampleConversation.forEach { message ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = NexusSpacing.xs),
                                shape = RoundedCornerShape(NexusRadius.md),
                                color = if (message.fromUser) colors.accentSubtle else colors.surface,
                                border = BorderStroke(
                                    width = NexusBorder.hairline,
                                    color = if (message.fromUser) colors.accentBorder else colors.hairline
                                )
                            ) {
                                Column(modifier = Modifier.padding(NexusSpacing.md)) {
                                    Text(
                                        text = if (message.fromUser) "You · Example" else "Assistant · Prototype",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (message.fromUser) colors.accent else colors.textTertiary
                                    )
                                    Spacer(modifier = Modifier.height(NexusSpacing.xxs))
                                    Text(
                                        text = message.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // One-hand reachable composer dock above the bottom navigation bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.background)
        ) {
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
                    placeholder = {
                        Text(
                            text = "Ask or draft a plan…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textTertiary
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(NexusRadius.sm),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.hairlineStrong,
                        focusedContainerColor = colors.surface,
                        unfocusedContainerColor = colors.surface,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
                NexusPrimaryButton(
                    text = "Send",
                    enabled = draftPrompt.isNotBlank(),
                    onClick = {
                        onRequestActionInfo(
                            "Assistant not connected yet",
                            "No network calls are made in Phase 01. Your draft stays local and was not sent anywhere."
                        )
                    }
                )
            }
        }
    }
}
