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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nexus.personal.ui.components.NexusHairlineDivider
import com.nexus.personal.ui.components.NexusListRow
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

            item {
                Column {
                    NexusSectionHeader(title = "Privacy & local-first status")
                    NexusHairlineDivider()
                    NexusListRow(
                        title = "AI finance sharing",
                        subtitle = "Off by default. No AI calls exist in Phase 01."
                    )
                    NexusListRow(
                        title = "Local database",
                        subtitle = "Not yet implemented. Scheduled for Phase 02."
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
