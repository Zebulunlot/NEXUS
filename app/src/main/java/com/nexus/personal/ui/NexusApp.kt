package com.nexus.personal.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.nexus.personal.feature.assistant.AssistantController
import com.nexus.personal.feature.assistant.AssistantFeatureScreen
import com.nexus.personal.feature.finance.FinanceController
import com.nexus.personal.feature.finance.FinanceFeatureScreen
import com.nexus.personal.feature.goals.GoalsController
import com.nexus.personal.feature.goals.GoalsFeatureScreen
import com.nexus.personal.feature.today.TodayController
import com.nexus.personal.feature.today.TodayFeatureScreen
import com.nexus.personal.ui.components.NexusBottomBar
import com.nexus.personal.ui.components.NexusConfirmationDialog
import com.nexus.personal.ui.components.NexusIcons
import com.nexus.personal.ui.components.NexusNavItem
import com.nexus.personal.ui.screens.AssistantScreen
import com.nexus.personal.ui.screens.FinanceScreen
import com.nexus.personal.ui.screens.GoalsScreen
import com.nexus.personal.ui.screens.HomeScreen
import com.nexus.personal.ui.screens.SettingsScreen
import com.nexus.personal.ui.screens.TodayScreen
import com.nexus.personal.ui.theme.NexusTheme
import com.nexus.personal.ui.theme.ThemeMode

enum class NexusTab(val id: String, val label: String) {
    Home("home", "Home"),
    Goals("goals", "Goals"),
    Today("today", "Today"),
    Finance("finance", "Finance"),
    Assistant("assistant", "Assistant")
}

private data class InfoDialogState(
    val title: String,
    val body: String
)

@Composable
fun NexusApp(
    goalsController: GoalsController? = null,
    todayController: TodayController? = null,
    financeController: FinanceController? = null,
    assistantController: AssistantController? = null,
    initialTab: NexusTab = NexusTab.Home,
    initialThemeMode: ThemeMode = ThemeMode.Dark,
    initialShowIllustrativeData: Boolean = true,
    initialShowSettings: Boolean = false
) {
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var themeMode by rememberSaveable { mutableStateOf(initialThemeMode) }
    var dynamicColor by rememberSaveable { mutableStateOf(false) }
    var showIllustrativeData by rememberSaveable { mutableStateOf(initialShowIllustrativeData) }
    var showSettings by rememberSaveable { mutableStateOf(initialShowSettings) }
    var infoDialog by remember { mutableStateOf<InfoDialogState?>(null) }

    val navItems = remember {
        listOf(
            NexusNavItem(NexusTab.Home.id, NexusTab.Home.label, NexusIcons.Home),
            NexusNavItem(NexusTab.Goals.id, NexusTab.Goals.label, NexusIcons.Goals),
            NexusNavItem(NexusTab.Today.id, NexusTab.Today.label, NexusIcons.Today),
            NexusNavItem(NexusTab.Finance.id, NexusTab.Finance.label, NexusIcons.Finance),
            NexusNavItem(NexusTab.Assistant.id, NexusTab.Assistant.label, NexusIcons.Assistant)
        )
    }

    BackHandler(enabled = showSettings) {
        showSettings = false
    }

    val onRequestActionInfo: (String, String) -> Unit = { title, body ->
        infoDialog = InfoDialogState(title, body)
    }

    NexusTheme(
        themeMode = themeMode,
        dynamicColor = dynamicColor
    ) {
        if (showSettings) {
            SettingsScreen(
                themeMode = themeMode,
                onThemeModeChange = { themeMode = it },
                dynamicColor = dynamicColor,
                onDynamicColorChange = { dynamicColor = it },
                showIllustrativeData = showIllustrativeData,
                onShowIllustrativeDataChange = { showIllustrativeData = it },
                onBack = { showSettings = false },
                assistantController = assistantController
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(
                        targetState = selectedTab,
                        animationSpec = tween(durationMillis = 180),
                        label = "nexus_tab_transition"
                    ) { tab ->
                        when (tab) {
                            NexusTab.Home -> HomeScreen(
                                showIllustrativeData = showIllustrativeData,
                                onOpenSettings = { showSettings = true },
                                onGoToToday = { selectedTab = NexusTab.Today },
                                onGoToGoals = { selectedTab = NexusTab.Goals },
                                onGoToFinance = { selectedTab = NexusTab.Finance }
                            )
                            NexusTab.Goals -> if (goalsController != null) {
                                GoalsFeatureScreen(
                                    controller = goalsController,
                                    onOpenSettings = { showSettings = true }
                                )
                            } else {
                                GoalsScreen(
                                    showIllustrativeData = showIllustrativeData,
                                    onOpenSettings = { showSettings = true },
                                    onRequestActionInfo = onRequestActionInfo
                                )
                            }
                            NexusTab.Today -> if (todayController != null) {
                                TodayFeatureScreen(
                                    controller = todayController,
                                    onOpenSettings = { showSettings = true }
                                )
                            } else {
                                TodayScreen(
                                    showIllustrativeData = showIllustrativeData,
                                    onOpenSettings = { showSettings = true },
                                    onRequestActionInfo = onRequestActionInfo
                                )
                            }
                            NexusTab.Finance -> if (financeController != null) {
                                FinanceFeatureScreen(
                                    controller = financeController,
                                    onOpenSettings = { showSettings = true }
                                )
                            } else {
                                FinanceScreen(
                                    showIllustrativeData = showIllustrativeData,
                                    onOpenSettings = { showSettings = true },
                                    onRequestActionInfo = onRequestActionInfo
                                )
                            }
                            NexusTab.Assistant -> if (assistantController != null) {
                                AssistantFeatureScreen(
                                    controller = assistantController,
                                    onOpenSettings = { showSettings = true }
                                )
                            } else {
                                AssistantScreen(
                                    showIllustrativeData = showIllustrativeData,
                                    onOpenSettings = { showSettings = true },
                                    onRequestActionInfo = onRequestActionInfo
                                )
                            }
                        }
                    }
                }

                NexusBottomBar(
                    items = navItems,
                    selectedId = selectedTab.id,
                    onSelect = { id ->
                        NexusTab.entries.firstOrNull { it.id == id }?.let { selectedTab = it }
                    }
                )
            }
        }

        infoDialog?.let { dialog ->
            NexusConfirmationDialog(
                title = dialog.title,
                body = dialog.body,
                confirmLabel = "Got it",
                dismissLabel = "Close",
                onConfirm = { infoDialog = null },
                onDismiss = { infoDialog = null }
            )
        }
    }
}
