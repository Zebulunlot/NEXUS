package com.nexus.personal.data.di

import android.content.Context
import com.nexus.personal.data.local.NexusDatabase
import com.nexus.personal.data.repository.AvailabilityRepository
import com.nexus.personal.data.repository.FinanceRepository
import com.nexus.personal.data.repository.GoalRepository
import com.nexus.personal.data.repository.HabitRepository
import com.nexus.personal.data.repository.MonthlyObjectiveRepository
import com.nexus.personal.data.repository.RoomAvailabilityRepository
import com.nexus.personal.data.repository.RoomFinanceRepository
import com.nexus.personal.data.repository.RoomGoalRepository
import com.nexus.personal.data.repository.RoomHabitRepository
import com.nexus.personal.data.repository.RoomMonthlyObjectiveRepository
import com.nexus.personal.data.repository.RoomTaskRepository
import com.nexus.personal.data.repository.TaskRepository

/**
 * Lightweight manual dependency container for the local-first single-user app.
 * Avoids pulling in Hilt/Koin prematurely while keeping repositories easy to test.
 */
class PlanningContainer(context: Context) {
    val database: NexusDatabase by lazy { NexusDatabase.create(context) }
    val goalRepository: GoalRepository by lazy {
        RoomGoalRepository(
            goalDao = database.goalDao(),
            milestoneDao = database.milestoneDao(),
            progressLogDao = database.goalProgressLogDao()
        )
    }
    val objectiveRepository: MonthlyObjectiveRepository by lazy {
        RoomMonthlyObjectiveRepository(database.monthlyObjectiveDao())
    }
    val taskRepository: TaskRepository by lazy {
        RoomTaskRepository(database.taskDao())
    }
    val habitRepository: HabitRepository by lazy {
        RoomHabitRepository(database.habitDao())
    }
    val availabilityRepository: AvailabilityRepository by lazy {
        RoomAvailabilityRepository(database.weeklyAvailabilityDao())
    }
    val financeRepository: FinanceRepository by lazy {
        RoomFinanceRepository(database)
    }
}
