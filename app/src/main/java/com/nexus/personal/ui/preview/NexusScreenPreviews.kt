package com.nexus.personal.ui.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.nexus.personal.ui.NexusApp
import com.nexus.personal.ui.NexusTab
import com.nexus.personal.ui.theme.ThemeMode

// --- Home ---

@Preview(name = "Home · Dark · Populated", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun HomeDarkPopulatedPreview() {
    NexusApp(initialTab = NexusTab.Home, initialThemeMode = ThemeMode.Dark, initialShowIllustrativeData = true)
}

@Preview(name = "Home · Light · Populated", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun HomeLightPopulatedPreview() {
    NexusApp(initialTab = NexusTab.Home, initialThemeMode = ThemeMode.Light, initialShowIllustrativeData = true)
}

@Preview(name = "Home · Dark · Empty", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun HomeDarkEmptySmallPreview() {
    NexusApp(initialTab = NexusTab.Home, initialThemeMode = ThemeMode.Dark, initialShowIllustrativeData = false)
}

// --- Goals ---

@Preview(name = "Goals · Dark · Populated", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun GoalsDarkPopulatedPreview() {
    NexusApp(initialTab = NexusTab.Goals, initialThemeMode = ThemeMode.Dark, initialShowIllustrativeData = true)
}

@Preview(name = "Goals · Light · Empty", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun GoalsLightEmptyPreview() {
    NexusApp(initialTab = NexusTab.Goals, initialThemeMode = ThemeMode.Light, initialShowIllustrativeData = false)
}

// --- Today ---

@Preview(name = "Today · Dark · Populated", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun TodayDarkPopulatedPreview() {
    NexusApp(initialTab = NexusTab.Today, initialThemeMode = ThemeMode.Dark, initialShowIllustrativeData = true)
}

@Preview(name = "Today · Light · Populated · Large Text", showBackground = true, widthDp = 360, heightDp = 760, fontScale = 1.4f)
@Composable
private fun TodayLightLargeTextPreview() {
    NexusApp(initialTab = NexusTab.Today, initialThemeMode = ThemeMode.Light, initialShowIllustrativeData = true)
}

@Preview(name = "Today · Dark · Empty", showBackground = true, widthDp = 360, heightDp = 640)
@Composable
private fun TodayDarkEmptyPreview() {
    NexusApp(initialTab = NexusTab.Today, initialThemeMode = ThemeMode.Dark, initialShowIllustrativeData = false)
}

// --- Finance ---

@Preview(name = "Finance · Dark · Populated", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun FinanceDarkPopulatedPreview() {
    NexusApp(initialTab = NexusTab.Finance, initialThemeMode = ThemeMode.Dark, initialShowIllustrativeData = true)
}

@Preview(name = "Finance · Light · Populated", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun FinanceLightSmallPreview() {
    NexusApp(initialTab = NexusTab.Finance, initialThemeMode = ThemeMode.Light, initialShowIllustrativeData = true)
}

@Preview(name = "Finance · Dark · Empty", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun FinanceDarkEmptyPreview() {
    NexusApp(initialTab = NexusTab.Finance, initialThemeMode = ThemeMode.Dark, initialShowIllustrativeData = false)
}

// --- Assistant ---

@Preview(name = "Assistant · Dark · Populated", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun AssistantDarkPopulatedPreview() {
    NexusApp(initialTab = NexusTab.Assistant, initialThemeMode = ThemeMode.Dark, initialShowIllustrativeData = true)
}

@Preview(name = "Assistant · Light · Empty", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun AssistantLightEmptyPreview() {
    NexusApp(initialTab = NexusTab.Assistant, initialThemeMode = ThemeMode.Light, initialShowIllustrativeData = false)
}

// --- Settings ---

@Preview(name = "Settings · Dark", showBackground = true, widthDp = 412, heightDp = 915)
@Composable
private fun SettingsDarkPreview() {
    NexusApp(initialThemeMode = ThemeMode.Dark, initialShowSettings = true)
}

@Preview(name = "Settings · Light", showBackground = true, widthDp = 360, heightDp = 760)
@Composable
private fun SettingsLightPreview() {
    NexusApp(initialThemeMode = ThemeMode.Light, initialShowSettings = true)
}
