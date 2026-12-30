package com.nexus.personal.feature.goals

import com.nexus.personal.data.repository.GoalRepository
import com.nexus.personal.data.repository.MonthlyObjectiveRepository
import com.nexus.personal.domain.planning.Goal
import com.nexus.personal.domain.planning.GoalMeasurementType
import com.nexus.personal.domain.planning.GoalMilestone
import com.nexus.personal.domain.planning.GoalProgressLog
import com.nexus.personal.domain.planning.GoalProgressMethod
import com.nexus.personal.domain.planning.GoalStatus
import com.nexus.personal.domain.planning.MonthlyObjective
import com.nexus.personal.domain.planning.PlanningValidators
import com.nexus.personal.domain.planning.ValidationResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class GoalsControllerAndValidatorTest {

    private val fixedClock = Clock.fixed(Instant.parse("2026-12-30T10:00:00Z"), ZoneOffset.UTC)

    @Test
    fun validateGoal_catchesInvalidDatesTargetsAndMissingUnit() {
        val result = PlanningValidators.validateGoal(
            title = "  ",
            description = "",
            category = "",
            startDateText = "2026-12-31",
            endDateText = "2026-01-01",
            measurementType = GoalMeasurementType.NUMERIC,
            unit = "",
            baselineText = "10",
            targetText = "10",
            progressMethod = GoalProgressMethod.MANUAL_VALUE
        )
        assertTrue(result is ValidationResult.Invalid)
        val errors = (result as ValidationResult.Invalid).errors
        assertTrue(errors.containsKey("title"))
        assertTrue(errors.containsKey("category"))
        assertTrue(errors.containsKey("endDate"))
        assertTrue(errors.containsKey("unit"))
        assertTrue(errors.containsKey("target"))
    }

    @Test
    fun validateMonthlyObjective_enforcesMonthAndUnitWithTarget() {
        val invalid = PlanningValidators.validateMonthlyObjective(
            title = "Read chapters",
            description = "",
            yearText = "2026",
            monthText = "13",
            measurableTargetText = "5",
            unit = "",
            notes = ""
        )
        assertTrue(invalid is ValidationResult.Invalid)
        val errors = (invalid as ValidationResult.Invalid).errors
        assertTrue(errors.containsKey("month"))
        assertTrue(errors.containsKey("unit"))
    }

    @Test
    fun endToEndFlow_createGoal_addObjective_edit_progress_pauseArchive_undo() = runTest(UnconfinedTestDispatcher()) {
        val goalRepo = FakeGoalRepository()
        val objRepo = FakeObjectiveRepository()
        val controller = GoalsController(goalRepo, objRepo, backgroundScope, fixedClock)

        val collector = backgroundScope.launch { controller.uiState.collect {} }

        // 1. Create annual goal (no fake progress!)
        val createErrors = controller.saveGoal(
            existing = null,
            title = "Read 12 books",
            description = "Learn steadily",
            category = "Learning",
            startDateText = "2026-01-01",
            endDateText = "2026-12-31",
            measurementType = GoalMeasurementType.NUMERIC,
            unit = "books",
            baselineText = "0",
            targetText = "12",
            progressMethod = GoalProgressMethod.MANUAL_VALUE
        )
        assertTrue(createErrors.isEmpty())
        advanceUntilIdle()

        val createdGoal = controller.uiState.value.allGoals.single()
        assertNull(createdGoal.currentValue)
        controller.selectGoal(createdGoal.id)
        advanceUntilIdle()

        // 2. Add monthly objective directly (no quarterly milestone required)
        val objErrors = controller.saveMonthlyObjective(
            annualGoalId = createdGoal.id,
            existing = null,
            title = "Finish book 1",
            description = "",
            yearText = "2026",
            monthText = "12",
            measurableTargetText = "1",
            unit = "book",
            notes = ""
        )
        assertTrue(objErrors.isEmpty())
        advanceUntilIdle()
        val createdObj = controller.uiState.value.selectedObjectives.single()

        // 3. Edit objective
        controller.saveMonthlyObjective(
            annualGoalId = createdGoal.id,
            existing = createdObj,
            title = "Finish book 1 & notes",
            description = "",
            yearText = "2026",
            monthText = "12",
            measurableTargetText = "1",
            unit = "book",
            notes = "Keep concise summary"
        )
        advanceUntilIdle()
        assertEquals("Finish book 1 & notes", controller.uiState.value.selectedObjectives.single().title)

        // 4. Record manual progress
        val progressErrors = controller.recordGoalProgress(createdGoal.id, "2026-12-30", "3", "First quarter done")
        assertTrue(progressErrors.isEmpty())
        advanceUntilIdle()
        assertEquals(3.0, controller.uiState.value.selectedGoal?.currentValue ?: 0.0, 0.0)
        assertEquals(0.25f, controller.uiState.value.selectedGoalProgress, 0.0001f)
        assertEquals(1, controller.uiState.value.selectedProgressLogs.size)

        // 5. Pause then archive, verifying history preserved
        controller.changeGoalStatus(controller.uiState.value.selectedGoal!!, GoalStatus.PAUSED)
        advanceUntilIdle()
        assertEquals(GoalStatus.PAUSED, controller.uiState.value.selectedGoal?.status)

        controller.changeGoalStatus(controller.uiState.value.selectedGoal!!, GoalStatus.ARCHIVED)
        advanceUntilIdle()
        assertEquals(GoalStatus.ARCHIVED, controller.uiState.value.selectedGoal?.status)
        assertNotNull(controller.uiState.value.selectedGoal?.archivedAt)
        assertEquals(1, controller.uiState.value.selectedObjectives.size)
        assertEquals(1, controller.uiState.value.selectedProgressLogs.size)

        // 6. Undo status change restores PAUSED
        controller.undoLastStatusChange()
        advanceUntilIdle()
        assertEquals(GoalStatus.PAUSED, controller.uiState.value.selectedGoal?.status)
        assertNull(controller.uiState.value.selectedGoal?.archivedAt)

        collector.cancel()
    }
}

private class FakeGoalRepository : GoalRepository {
    private val goals = MutableStateFlow<List<Goal>>(emptyList())
    private val milestones = MutableStateFlow<List<GoalMilestone>>(emptyList())
    private val logs = MutableStateFlow<List<GoalProgressLog>>(emptyList())

    override fun observeActiveGoals(): Flow<List<Goal>> =
        goals.map { it.filter { g -> g.status != GoalStatus.ARCHIVED } }

    override fun observeAllGoals(): Flow<List<Goal>> = goals

    override fun observeMilestones(goalId: String): Flow<List<GoalMilestone>> =
        milestones.map { it.filter { m -> m.goalId == goalId } }

    override fun observeProgressLogs(goalId: String): Flow<List<GoalProgressLog>> =
        logs.map { it.filter { l -> l.goalId == goalId } }

    override suspend fun getGoal(id: String): Goal? = goals.value.firstOrNull { it.id == id }

    override suspend fun saveGoal(goal: Goal) {
        goals.value = goals.value.filterNot { it.id == goal.id } + goal
    }

    override suspend fun setGoalStatus(id: String, status: GoalStatus, now: Instant) {
        goals.value = goals.value.map {
            if (it.id == id) {
                it.copy(status = status, archivedAt = if (status == GoalStatus.ARCHIVED) now else null, updatedAt = now)
            } else {
                it
            }
        }
    }

    override suspend fun archiveGoal(id: String, now: Instant) =
        setGoalStatus(id, GoalStatus.ARCHIVED, now)

    override suspend fun recordProgress(
        goalId: String,
        recordedDate: LocalDate,
        value: Double,
        note: String,
        now: Instant
    ): GoalProgressLog {
        val log = GoalProgressLog(goalId = goalId, recordedDate = recordedDate, value = value, note = note, createdAt = now)
        logs.value = listOf(log) + logs.value
        goals.value = goals.value.map {
            if (it.id == goalId) it.copy(currentValue = value, updatedAt = now) else it
        }
        return log
    }

    override suspend fun saveMilestone(milestone: GoalMilestone) {
        milestones.value = milestones.value.filterNot { it.id == milestone.id } + milestone
    }

    override suspend fun deleteMilestone(id: String) {
        milestones.value = milestones.value.filterNot { it.id == id }
    }
}

private class FakeObjectiveRepository : MonthlyObjectiveRepository {
    private val objectives = MutableStateFlow<List<MonthlyObjective>>(emptyList())

    override fun observeForMonth(year: Int, month: Int): Flow<List<MonthlyObjective>> =
        objectives.map { it.filter { o -> o.year == year && o.month == month } }

    override fun observeForGoal(goalId: String): Flow<List<MonthlyObjective>> =
        objectives.map { it.filter { o -> o.annualGoalId == goalId } }

    override suspend fun getObjective(id: String): MonthlyObjective? =
        objectives.value.firstOrNull { it.id == id }

    override suspend fun saveObjective(objective: MonthlyObjective) {
        objectives.value = objectives.value.filterNot { it.id == objective.id } + objective
    }

    override suspend fun archiveObjective(id: String, now: Instant) {
        objectives.value = objectives.value.map {
            if (it.id == id) it.copy(archivedAt = now, updatedAt = now) else it
        }
    }
}
