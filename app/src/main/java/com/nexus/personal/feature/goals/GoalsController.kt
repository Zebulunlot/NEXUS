package com.nexus.personal.feature.goals

import com.nexus.personal.data.repository.GoalRepository
import com.nexus.personal.data.repository.MonthlyObjectiveRepository
import com.nexus.personal.domain.planning.Goal
import com.nexus.personal.domain.planning.GoalMeasurementType
import com.nexus.personal.domain.planning.GoalMilestone
import com.nexus.personal.domain.planning.GoalProgressCalculator
import com.nexus.personal.domain.planning.GoalProgressLog
import com.nexus.personal.domain.planning.GoalProgressMethod
import com.nexus.personal.domain.planning.GoalStatus
import com.nexus.personal.domain.planning.MilestoneStatus
import com.nexus.personal.domain.planning.MonthlyObjective
import com.nexus.personal.domain.planning.ObjectiveStatus
import com.nexus.personal.domain.planning.PlanningValidators
import com.nexus.personal.domain.planning.ValidationResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

enum class GoalsFilter(val label: String) {
    ACTIVE("Active"),
    PAUSED("Paused"),
    COMPLETED("Completed"),
    ABANDONED("Abandoned"),
    ARCHIVED("Archived"),
    ALL("All")
}

data class GoalsUiState(
    val allGoals: List<Goal> = emptyList(),
    val filteredGoals: List<Goal> = emptyList(),
    val groupedByCategory: Map<String, List<Goal>> = emptyMap(),
    val filter: GoalsFilter = GoalsFilter.ACTIVE,
    val selectedGoalId: String? = null,
    val selectedGoal: Goal? = null,
    val selectedObjectives: List<MonthlyObjective> = emptyList(),
    val selectedMilestones: List<GoalMilestone> = emptyList(),
    val selectedProgressLogs: List<GoalProgressLog> = emptyList(),
    val selectedGoalProgress: Float = 0f,
    val feedbackMessage: String? = null,
    val undoStatusChange: UndoGoalStatus? = null
)

data class UndoGoalStatus(
    val goalId: String,
    val previousStatus: GoalStatus,
    val label: String
)

/**
 * Presentation controller for Phase 03 Goals & Monthly Objectives.
 * Kept Android-lifecycle-agnostic so it can be unit tested directly on the JVM.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GoalsController(
    private val goalRepository: GoalRepository,
    private val objectiveRepository: MonthlyObjectiveRepository,
    private val scope: CoroutineScope,
    private val clock: Clock = Clock.systemUTC()
) {
    private val _filter = MutableStateFlow(GoalsFilter.ACTIVE)
    private val _selectedGoalId = MutableStateFlow<String?>(null)
    private val _feedback = MutableStateFlow<String?>(null)
    private val _undo = MutableStateFlow<UndoGoalStatus?>(null)

    private val selectedObjectivesFlow = _selectedGoalId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else objectiveRepository.observeForGoal(id)
    }
    private val selectedMilestonesFlow = _selectedGoalId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else goalRepository.observeMilestones(id)
    }
    private val selectedLogsFlow = _selectedGoalId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else goalRepository.observeProgressLogs(id)
    }

    val uiState: StateFlow<GoalsUiState> = combine(
        combine(
            goalRepository.observeAllGoals(),
            _filter,
            _selectedGoalId
        ) { goals, filter, selectedId -> Triple(goals, filter, selectedId) },
        selectedObjectivesFlow,
        selectedMilestonesFlow,
        selectedLogsFlow,
        combine(_feedback, _undo) { msg, undo -> msg to undo }
    ) { (goals, filter, selectedId), objectives, milestones, logs, (feedback, undo) ->
        val filtered = when (filter) {
            GoalsFilter.ACTIVE -> goals.filter { it.status == GoalStatus.ACTIVE }
            GoalsFilter.PAUSED -> goals.filter { it.status == GoalStatus.PAUSED }
            GoalsFilter.COMPLETED -> goals.filter { it.status == GoalStatus.COMPLETED }
            GoalsFilter.ABANDONED -> goals.filter { it.status == GoalStatus.ABANDONED }
            GoalsFilter.ARCHIVED -> goals.filter { it.status == GoalStatus.ARCHIVED }
            GoalsFilter.ALL -> goals
        }
        val selectedGoal = goals.firstOrNull { it.id == selectedId }
        val progress = if (selectedGoal != null) {
            GoalProgressCalculator.normalizedProgress(selectedGoal, milestones)
        } else {
            0f
        }
        GoalsUiState(
            allGoals = goals,
            filteredGoals = filtered,
            groupedByCategory = filtered.groupBy { it.category.ifBlank { "Uncategorized" } }
                .toSortedMap(String.CASE_INSENSITIVE_ORDER),
            filter = filter,
            selectedGoalId = selectedId,
            selectedGoal = selectedGoal,
            selectedObjectives = objectives.sortedWith(
                compareByDescending<MonthlyObjective> { it.year }.thenByDescending { it.month }
            ),
            selectedMilestones = milestones,
            selectedProgressLogs = logs,
            selectedGoalProgress = progress,
            feedbackMessage = feedback,
            undoStatusChange = undo
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GoalsUiState()
    )

    fun setFilter(filter: GoalsFilter) {
        _filter.value = filter
    }

    fun selectGoal(goalId: String?) {
        _selectedGoalId.value = goalId
    }

    fun clearFeedback() {
        _feedback.value = null
        _undo.value = null
    }

    fun saveGoal(
        existing: Goal?,
        title: String,
        description: String,
        category: String,
        startDateText: String,
        endDateText: String,
        measurementType: GoalMeasurementType,
        unit: String,
        baselineText: String,
        targetText: String,
        progressMethod: GoalProgressMethod
    ): Map<String, String> {
        val result = PlanningValidators.validateGoal(
            title = title,
            description = description,
            category = category,
            startDateText = startDateText,
            endDateText = endDateText,
            measurementType = measurementType,
            unit = unit,
            baselineText = baselineText,
            targetText = targetText,
            progressMethod = progressMethod
        )
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val input = result.value
                val now = clock.instant()
                val goal = existing?.copy(
                    title = input.title,
                    description = input.description,
                    category = input.category,
                    startDate = input.startDate,
                    endDate = input.endDate,
                    measurementType = input.measurementType,
                    unit = input.unit,
                    baseline = input.baseline,
                    target = input.target,
                    progressMethod = input.progressMethod,
                    updatedAt = now
                ) ?: Goal(
                    title = input.title,
                    description = input.description,
                    category = input.category,
                    startDate = input.startDate,
                    endDate = input.endDate,
                    status = GoalStatus.ACTIVE,
                    measurementType = input.measurementType,
                    unit = input.unit,
                    baseline = input.baseline,
                    target = input.target,
                    currentValue = null, // Never seed fake progress
                    progressMethod = input.progressMethod,
                    createdAt = now,
                    updatedAt = now
                )
                scope.launch {
                    goalRepository.saveGoal(goal)
                    _feedback.value = if (existing == null) "Goal created." else "Goal updated."
                }
                emptyMap()
            }
        }
    }

    fun changeGoalStatus(goal: Goal, newStatus: GoalStatus) {
        val previous = goal.status
        if (previous == newStatus) return
        val now = clock.instant()
        scope.launch {
            goalRepository.setGoalStatus(goal.id, newStatus, now)
            _undo.value = UndoGoalStatus(
                goalId = goal.id,
                previousStatus = previous,
                label = "Goal marked ${newStatus.name.lowercase()}."
            )
            _feedback.value = "Goal marked ${newStatus.name.lowercase()}."
        }
    }

    fun undoLastStatusChange() {
        val undo = _undo.value ?: return
        val now = clock.instant()
        scope.launch {
            goalRepository.setGoalStatus(undo.goalId, undo.previousStatus, now)
            _undo.value = null
            _feedback.value = "Restored previous status."
        }
    }

    fun saveMonthlyObjective(
        annualGoalId: String,
        existing: MonthlyObjective?,
        title: String,
        description: String,
        yearText: String,
        monthText: String,
        measurableTargetText: String,
        unit: String,
        notes: String
    ): Map<String, String> {
        val result = PlanningValidators.validateMonthlyObjective(
            title = title,
            description = description,
            yearText = yearText,
            monthText = monthText,
            measurableTargetText = measurableTargetText,
            unit = unit,
            notes = notes
        )
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val input = result.value
                val now = clock.instant()
                val objective = existing?.copy(
                    title = input.title,
                    description = input.description,
                    year = input.year,
                    month = input.month,
                    measurableTarget = input.measurableTarget,
                    unit = input.unit,
                    notes = input.notes,
                    updatedAt = now
                ) ?: MonthlyObjective(
                    annualGoalId = annualGoalId,
                    year = input.year,
                    month = input.month,
                    title = input.title,
                    description = input.description,
                    measurableTarget = input.measurableTarget,
                    unit = input.unit,
                    currentValue = null,
                    status = ObjectiveStatus.ACTIVE,
                    notes = input.notes,
                    createdAt = now,
                    updatedAt = now
                )
                scope.launch {
                    objectiveRepository.saveObjective(objective)
                    _feedback.value = if (existing == null) "Monthly objective added." else "Objective updated."
                }
                emptyMap()
            }
        }
    }

    fun setObjectiveStatus(objective: MonthlyObjective, status: ObjectiveStatus) {
        val now = clock.instant()
        scope.launch {
            val updated = objective.copy(
                status = status,
                archivedAt = if (status == ObjectiveStatus.ARCHIVED) now else null,
                updatedAt = now
            )
            objectiveRepository.saveObjective(updated)
            _feedback.value = "Objective marked ${status.name.lowercase().replace('_', ' ')}."
        }
    }

    fun recordGoalProgress(
        goalId: String,
        dateText: String,
        valueText: String,
        note: String
    ): Map<String, String> {
        val result = PlanningValidators.validateProgressEntry(dateText, valueText, note)
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val input = result.value
                val now = clock.instant()
                scope.launch {
                    goalRepository.recordProgress(
                        goalId = goalId,
                        recordedDate = input.recordedDate,
                        value = input.value,
                        note = input.note,
                        now = now
                    )
                    _feedback.value = "Progress recorded."
                }
                emptyMap()
            }
        }
    }

    fun saveMilestone(
        goalId: String,
        existing: GoalMilestone?,
        title: String,
        dueDateText: String,
        quarterLabel: String,
        outcomeNote: String
    ): Map<String, String> {
        val result = PlanningValidators.validateMilestone(title, dueDateText, quarterLabel, outcomeNote)
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val input = result.value
                val now = clock.instant()
                val milestone = existing?.copy(
                    title = input.title,
                    dueDate = input.dueDate,
                    quarterLabel = input.quarterLabel,
                    outcomeNote = input.outcomeNote,
                    updatedAt = now
                ) ?: GoalMilestone(
                    goalId = goalId,
                    title = input.title,
                    dueDate = input.dueDate,
                    quarterLabel = input.quarterLabel,
                    status = MilestoneStatus.PLANNED,
                    outcomeNote = input.outcomeNote,
                    createdAt = now,
                    updatedAt = now
                )
                scope.launch {
                    goalRepository.saveMilestone(milestone)
                    _feedback.value = if (existing == null) "Milestone added." else "Milestone updated."
                }
                emptyMap()
            }
        }
    }

    fun toggleMilestoneCompleted(milestone: GoalMilestone) {
        val next = if (milestone.status == MilestoneStatus.COMPLETED) {
            MilestoneStatus.PLANNED
        } else {
            MilestoneStatus.COMPLETED
        }
        val now = clock.instant()
        scope.launch {
            goalRepository.saveMilestone(milestone.copy(status = next, updatedAt = now))
        }
    }

    fun todayDate(): LocalDate = LocalDate.now(clock)
    fun currentInstant(): Instant = clock.instant()
}
