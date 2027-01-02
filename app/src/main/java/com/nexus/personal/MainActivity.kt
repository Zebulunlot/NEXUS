package com.nexus.personal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import com.nexus.personal.data.di.PlanningContainer
import com.nexus.personal.feature.finance.FinanceController
import com.nexus.personal.feature.goals.GoalsController
import com.nexus.personal.ui.NexusApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = PlanningContainer(applicationContext)
        val goalsController = GoalsController(
            goalRepository = container.goalRepository,
            objectiveRepository = container.objectiveRepository,
            scope = lifecycleScope
        )
        val financeController = FinanceController(
            repository = container.financeRepository,
            scope = lifecycleScope
        )
        setContent {
            NexusApp(
                goalsController = goalsController,
                financeController = financeController
            )
        }
    }
}
