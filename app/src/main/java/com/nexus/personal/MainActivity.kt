package com.nexus.personal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.nexus.personal.ai.AndroidKeystoreSecretStore
import com.nexus.personal.ai.HttpsOpenAiCompatibleProvider
import com.nexus.personal.ai.SharedPrefsAiSettingsStore
import com.nexus.personal.data.di.PlanningContainer
import com.nexus.personal.feature.assistant.AssistantController
import com.nexus.personal.feature.finance.FinanceController
import com.nexus.personal.feature.goals.GoalsController
import com.nexus.personal.feature.today.TodayController
import com.nexus.personal.ui.NexusApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = PlanningContainer(applicationContext)
        val secretStore = AndroidKeystoreSecretStore(applicationContext)
        val settingsStore = SharedPrefsAiSettingsStore(applicationContext)
        val aiProvider = HttpsOpenAiCompatibleProvider(secretStore)

        val goalsController = GoalsController(
            goalRepository = container.goalRepository,
            objectiveRepository = container.objectiveRepository,
            scope = lifecycleScope
        )
        val todayController = TodayController(
            taskRepository = container.taskRepository,
            habitRepository = container.habitRepository,
            availabilityRepository = container.availabilityRepository,
            goalRepository = container.goalRepository,
            scope = lifecycleScope
        )
        val financeController = FinanceController(
            repository = container.financeRepository,
            scope = lifecycleScope
        )
        val assistantController = AssistantController(
            aiProvider = aiProvider,
            secretStore = secretStore,
            settingsStore = settingsStore,
            goalRepository = container.goalRepository,
            objectiveRepository = container.objectiveRepository,
            taskRepository = container.taskRepository,
            habitRepository = container.habitRepository,
            availabilityRepository = container.availabilityRepository,
            financeRepository = container.financeRepository,
            scope = lifecycleScope
        )
        setContent {
            NexusApp(
                goalsController = goalsController,
                todayController = todayController,
                financeController = financeController,
                assistantController = assistantController
            )
        }
    }
}
