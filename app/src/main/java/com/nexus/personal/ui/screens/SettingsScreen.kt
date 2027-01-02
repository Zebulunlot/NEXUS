package com.nexus.personal.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.nexus.personal.feature.assistant.AssistantController
import com.nexus.personal.ui.components.NexusHairlineDivider
import com.nexus.personal.ui.components.NexusListRow
import com.nexus.personal.ui.components.NexusPrimaryButton
import com.nexus.personal.ui.components.NexusSecondaryButton
import com.nexus.personal.ui.components.NexusSectionHeader
import com.nexus.personal.ui.components.NexusTopBar
import com.nexus.personal.ui.theme.NexusBorder
import com.nexus.personal.ui.theme.NexusRadius
import com.nexus.personal.ui.theme.NexusSpacing
import com.nexus.personal.ui.theme.NexusTheme
import com.nexus.personal.ui.theme.ThemeMode

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    dynamicColor: Boolean,
    onDynamicColorChange: (Boolean) -> Unit,
    showIllustrativeData: Boolean,
    onShowIllustrativeDataChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    assistantController: AssistantController? = null,
    modifier: Modifier = Modifier
) {
    val colors = NexusTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding()
    ) {
        NexusTopBar(
            title = "Settings",
            subtitle = "Appearance & prototype controls",
            showBack = true,
            onBackClick = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = NexusSpacing.screenHorizontal,
                end = NexusSpacing.screenHorizontal,
                top = NexusSpacing.sm,
                bottom = NexusSpacing.xl
            ),
            verticalArrangement = Arrangement.spacedBy(NexusSpacing.lg)
        ) {
            item {
                Column {
                    NexusSectionHeader(title = "Appearance")
                    Spacer(modifier = Modifier.height(NexusSpacing.xs))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(NexusRadius.sm))
                            .background(colors.surfaceSubtle)
                            .border(NexusBorder.hairline, colors.hairline, RoundedCornerShape(NexusRadius.sm))
                            .padding(NexusSpacing.xxs),
                        horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xxs)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val isSelected = mode == themeMode
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = NexusSpacing.minTouchTarget)
                                    .clip(RoundedCornerShape(NexusRadius.xs))
                                    .background(if (isSelected) colors.surface else colors.surfaceSubtle)
                                    .border(
                                        width = if (isSelected) NexusBorder.hairline else 0.dp,
                                        color = if (isSelected) colors.hairlineStrong else colors.surfaceSubtle,
                                        shape = RoundedCornerShape(NexusRadius.xs)
                                    )
                                    .clickable(role = Role.RadioButton) { onThemeModeChange(mode) }
                                    .semantics(mergeDescendants = true) { selected = isSelected },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) colors.accent else colors.textSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(NexusSpacing.sm))
                    SettingsSwitchRow(
                        title = "Material You dynamic color",
                        subtitle = "Optional on Android 12+. Off by default to keep the calm green palette.",
                        checked = dynamicColor,
                        onCheckedChange = onDynamicColorChange
                    )
                }
            }

            item {
                Column {
                    NexusSectionHeader(title = "Phase 01 visual shell")
                    Spacer(modifier = Modifier.height(NexusSpacing.xs))
                    SettingsSwitchRow(
                        title = "Show illustrative preview data",
                        subtitle = "Toggle off to inspect every destination's empty state. Not persisted.",
                        checked = showIllustrativeData,
                        onCheckedChange = onShowIllustrativeDataChange
                    )
                }
            }

            if (assistantController != null) {
                item {
                    val aiState by assistantController.uiState.collectAsState()
                    val initialCfg = remember { assistantController.getConfig() }
                    var apiKeyInput by remember { mutableStateOf("") }
                    var endpointInput by remember { mutableStateOf(initialCfg.endpointUrl) }
                    var modelInput by remember { mutableStateOf(initialCfg.modelName) }

                    Column(verticalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
                        NexusSectionHeader(title = "Cloud AI Assistant")
                        Text(
                            text = "API key status: ${if (aiState.hasApiKey) "Stored (Android Keystore AES-GCM)" else "Not set"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            label = { Text("User-supplied API key") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(NexusRadius.sm),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.accent,
                                unfocusedBorderColor = colors.hairlineStrong,
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary
                            )
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(NexusSpacing.xs)) {
                            NexusPrimaryButton(
                                text = "Save key",
                                enabled = apiKeyInput.isNotBlank(),
                                onClick = {
                                    assistantController.saveApiKey(apiKeyInput)
                                    apiKeyInput = ""
                                }
                            )
                            if (aiState.hasApiKey) {
                                NexusSecondaryButton(
                                    text = "Clear key",
                                    onClick = { assistantController.clearApiKey() }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = endpointInput,
                            onValueChange = { endpointInput = it },
                            label = { Text("HTTPS endpoint URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(NexusRadius.sm)
                        )
                        OutlinedTextField(
                            value = modelInput,
                            onValueChange = { modelInput = it },
                            label = { Text("Model name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(NexusRadius.sm)
                        )
                        NexusSecondaryButton(
                            text = "Save endpoint & model",
                            onClick = {
                                assistantController.saveAiConfig(
                                    endpointUrl = endpointInput,
                                    modelName = modelInput,
                                    allowFinanceContext = aiState.allowFinanceContext
                                )
                            }
                        )
                        SettingsSwitchRow(
                            title = "Allow read-only finance context",
                            subtitle = "OFF by default. Even when enabled, sharing requires confirmation at the point of use.",
                            checked = aiState.allowFinanceContext,
                            onCheckedChange = { allow ->
                                assistantController.saveAiConfig(
                                    endpointUrl = endpointInput,
                                    modelName = modelInput,
                                    allowFinanceContext = allow
                                )
                            }
                        )
                        NexusSecondaryButton(
                            text = "Clear AI conversation history",
                            onClick = { assistantController.clearConversation() }
                        )
                        Text(
                            text = "Security note: Direct mobile-to-provider calls do not offer the same secret isolation as a private backend proxy.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textTertiary
                        )
                    }
                }
            }

            item {
                Column {
                    NexusSectionHeader(title = "Privacy & local-first status")
                    NexusHairlineDivider()
                    NexusListRow(
                        title = "AI finance sharing",
                        subtitle = "Off by default. Planning calls never include finance records."
                    )
                    NexusListRow(
                        title = "Local database",
                        subtitle = "Room SQLite v3 (not yet SQLCipher file-encrypted; relies on OS FBE)."
                    )
                    NexusListRow(
                        title = "OS Auto Backup",
                        subtitle = "Disabled (allowBackup=false). Encrypted user-controlled backups planned for Phase 08."
                    )
                    NexusListRow(
                        title = "Analytics & ads",
                        subtitle = "None. Zero telemetry SDKs.",
                        showDivider = false
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = NexusTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .semantics(mergeDescendants = true) {}
            .padding(vertical = NexusSpacing.sm),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = NexusSpacing.md)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onAccent,
                checkedTrackColor = colors.accent,
                uncheckedThumbColor = colors.textSecondary,
                uncheckedTrackColor = colors.surfaceSubtle,
                uncheckedBorderColor = colors.hairlineStrong
            )
        )
    }
    NexusHairlineDivider()
}
