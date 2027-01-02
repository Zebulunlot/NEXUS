package com.nexus.personal.feature.assistant

import com.nexus.personal.ai.AiAction
import com.nexus.personal.ai.AiChatMessage
import com.nexus.personal.ai.AiConfig
import com.nexus.personal.ai.AiContextBuilder
import com.nexus.personal.ai.AiProvider
import com.nexus.personal.ai.AiRequest
import com.nexus.personal.ai.AiResult
import com.nexus.personal.ai.AiSecretStore
import com.nexus.personal.ai.AiSettingsStore
import com.nexus.personal.ai.PlanProposalValidator
import com.nexus.personal.ai.ProposalParseResult
import com.nexus.personal.ai.ProposedTaskDto
import com.nexus.personal.ai.ValidatedPlanProposal
import com.nexus.personal.data.repository.AvailabilityRepository
import com.nexus.personal.data.repository.FinanceRepository
import com.nexus.personal.data.repository.GoalRepository
import com.nexus.personal.data.repository.HabitRepository
import com.nexus.personal.data.repository.MonthlyObjectiveRepository
import com.nexus.personal.data.repository.TaskRepository
import com.nexus.personal.domain.finance.FinanceCalculator
import com.nexus.personal.domain.planning.ExecutionCalculator
import com.nexus.personal.domain.planning.TaskItem
import com.nexus.personal.domain.planning.TaskPriority
import com.nexus.personal.domain.planning.TaskSource
import com.nexus.personal.domain.planning.TaskStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.YearMonth

data class AssistantUiState(
    val messages: List<AiChatMessage> = emptyList(),
    val isLoading: Boolean = false,
    val errorState: AiResult? = null,
    val lastAction: AiAction? = null,
    val lastPrompt: String = "",
    val lastContextCategories: List<String> = emptyList(),
    val pendingProposal: ValidatedPlanProposal? = null,
    val selectedTaskIds: Set<String> = emptySet(),
    val hasApiKey: Boolean = false,
    val allowFinanceContext: Boolean = false,
    val modelName: String = AiConfig.DEFAULT_MODEL_NAME,
    val feedbackMessage: String? = null
)

class AssistantController(
    private val aiProvider: AiProvider,
    private val secretStore: AiSecretStore,
    private val settingsStore: AiSettingsStore,
    private val goalRepository: GoalRepository,
    private val objectiveRepository: MonthlyObjectiveRepository,
    private val taskRepository: TaskRepository,
    private val habitRepository: HabitRepository,
    private val availabilityRepository: AvailabilityRepository,
    private val financeRepository: FinanceRepository,
    private val scope: CoroutineScope,
    private val clock: Clock = Clock.systemDefaultZone()
) {
    private val _uiState = MutableStateFlow(
        AssistantUiState(
            hasApiKey = secretStore.hasApiKey(),
            allowFinanceContext = settingsStore.loadConfig().allowFinanceContext,
            modelName = settingsStore.loadConfig().modelName
        )
    )
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null

    fun refreshConfigStatus() {
        val config = settingsStore.loadConfig()
        _uiState.update {
            it.copy(
                hasApiKey = secretStore.hasApiKey(),
                allowFinanceContext = config.allowFinanceContext,
                modelName = config.modelName
            )
        }
    }

    fun getConfig(): AiConfig = settingsStore.loadConfig()

    fun saveAiConfig(endpointUrl: String, modelName: String, allowFinanceContext: Boolean) {
        val updated = settingsStore.loadConfig().copy(
            endpointUrl = endpointUrl.trim().ifEmpty { AiConfig.DEFAULT_ENDPOINT_URL },
            modelName = modelName.trim().ifEmpty { AiConfig.DEFAULT_MODEL_NAME },
            allowFinanceContext = allowFinanceContext
        )
        settingsStore.saveConfig(updated)
        refreshConfigStatus()
    }

    fun saveApiKey(rawKey: String) {
        secretStore.saveApiKey(rawKey)
        refreshConfigStatus()
    }

    fun clearApiKey() {
        secretStore.clearApiKey()
        refreshConfigStatus()
    }

    fun clearConversation() {
        cancelInFlight()
        _uiState.update {
            it.copy(
                messages = emptyList(),
                pendingProposal = null,
                selectedTaskIds = emptySet(),
                errorState = null,
                feedbackMessage = "Conversation history cleared."
            )
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    fun cancelInFlight() {
        activeJob?.cancel()
        activeJob = null
        _uiState.update {
            if (it.isLoading) it.copy(isLoading = false, errorState = AiResult.Cancelled) else it
        }
    }

    fun runAction(
        action: AiAction,
        userPrompt: String = action.description,
        financeConfirmedAtPointOfUse: Boolean = false
    ) {
        val config = settingsStore.loadConfig()
        if (!secretStore.hasApiKey()) {
            _uiState.update { it.copy(errorState = AiResult.MissingApiKey, hasApiKey = false) }
            return
        }
        if (action.requiresFinanceOptIn && (!config.allowFinanceContext || !financeConfirmedAtPointOfUse)) {
            _uiState.update {
                it.copy(
                    feedbackMessage = "Enable finance AI context in Settings and confirm before sharing spending aggregates."
                )
            }
            return
        }

        activeJob?.cancel()
        _uiState.update {
            it.copy(
                isLoading = true,
                errorState = null,
                lastAction = action,
                lastPrompt = userPrompt,
                messages = it.messages + AiChatMessage(
                    fromUser = true,
                    action = action,
                    text = userPrompt,
                    createdAt = clock.instant()
                )
            )
        }

        activeJob = scope.launch {
            val today = LocalDate.now(clock)
            val weekStart = ExecutionCalculator.mondayOf(today)
            val goals = goalRepository.observeActiveGoals().first()
            val month = YearMonth.from(today)
            val objectives = objectiveRepository.observeForMonth(month.year, month.monthValue).first()
            val tasks = taskRepository.observeActiveTasks().first()
            val availability = availabilityRepository.getWeek(weekStart)
            val habits = habitRepository.observeActiveHabits().first()
            val weekLogs = habitRepository.observeAllLogsForRange(weekStart, weekStart.plusDays(6)).first()
            val consistency = habits.map {
                ExecutionCalculator.computeConsistency(it.id, weekLogs, weekStart, weekStart.plusDays(6))
            }

            // Strictly load finance aggregates ONLY when action requires it AND user opted in + confirmed
            val cashFlow = if (action.requiresFinanceOptIn && config.allowFinanceContext && financeConfirmedAtPointOfUse) {
                val tx = financeRepository.observeTransactions().first()
                FinanceCalculator.computePeriodCashFlow(tx, month.atDay(1), month.atEndOfMonth())
            } else null

            val categorySpend = if (action.requiresFinanceOptIn && config.allowFinanceContext && financeConfirmedAtPointOfUse) {
                val cats = financeRepository.observeCategories().first()
                val tx = financeRepository.observeTransactions().first()
                FinanceCalculator.computeCategorySpend(cats, tx, month.atDay(1), month.atEndOfMonth())
            } else emptyList()

            val contextBundle = AiContextBuilder.build(
                action = action,
                today = today,
                goals = goals,
                objectives = objectives,
                tasks = tasks,
                availability = availability,
                habitConsistency = consistency,
                allowFinanceSetting = config.allowFinanceContext,
                financeConfirmedAtPointOfUse = financeConfirmedAtPointOfUse,
                cashFlowSummary = cashFlow,
                categorySpend = categorySpend
            )

            val request = AiRequest(
                action = action,
                systemPrompt = if (action.expectsPlanProposal) {
                    AiContextBuilder.PLANNING_SYSTEM_PROMPT
                } else {
                    AiContextBuilder.REVIEW_SYSTEM_PROMPT
                },
                userPrompt = userPrompt,
                contextPayload = contextBundle.payload,
                expectsJsonProposal = action.expectsPlanProposal
            )

            when (val result = aiProvider.generate(request, config)) {
                is AiResult.Success -> {
                    if (action.expectsPlanProposal) {
                        when (
                            val parsed = PlanProposalValidator.parseAndValidate(
                                rawModelText = result.rawText,
                                validGoalIds = goals.map { it.id }.toSet(),
                                validObjectiveIds = objectives.map { it.id }.toSet(),
                                existingTasks = tasks,
                                availability = availability
                            )
                        ) {
                            is ProposalParseResult.Valid -> {
                                val validated = parsed.validated
                                _uiState.update {
                                    it.copy(
                                        isLoading = false,
                                        lastContextCategories = contextBundle.includedCategories,
                                        pendingProposal = validated,
                                        selectedTaskIds = validated.proposal.proposedTasks.map { t -> t.tempId }.toSet(),
                                        messages = it.messages + AiChatMessage(
                                            fromUser = false,
                                            action = action,
                                            text = validated.proposal.summary.ifBlank {
                                                "Draft plan ready for review (${validated.proposal.proposedTasks.size} tasks). Nothing has been saved yet."
                                            },
                                            createdAt = clock.instant()
                                        )
                                    )
                                }
                            }
                            is ProposalParseResult.Invalid -> {
                                _uiState.update {
                                    it.copy(
                                        isLoading = false,
                                        lastContextCategories = contextBundle.includedCategories,
                                        errorState = AiResult.InvalidResponse(parsed.errors.joinToString(" "))
                                    )
                                }
                            }
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                lastContextCategories = contextBundle.includedCategories,
                                messages = it.messages + AiChatMessage(
                                    fromUser = false,
                                    action = action,
                                    text = result.rawText.trim(),
                                    createdAt = clock.instant()
                                )
                            )
                        }
                    }
                }
                else -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            lastContextCategories = contextBundle.includedCategories,
                            errorState = result
                        )
                    }
                }
            }
        }
    }

    fun retryLast() {
        val action = _uiState.value.lastAction ?: return
        val prompt = _uiState.value.lastPrompt
        runAction(action, prompt, financeConfirmedAtPointOfUse = action.requiresFinanceOptIn)
    }

    fun toggleProposalTaskSelection(tempId: String) {
        _uiState.update { state ->
            val next = state.selectedTaskIds.toMutableSet()
            if (!next.add(tempId)) next.remove(tempId)
            state.copy(selectedTaskIds = next)
        }
    }

    fun updateProposedTask(tempId: String, title: String, date: LocalDate, durationMinutes: Int, priority: TaskPriority) {
        _uiState.update { state ->
            val pending = state.pendingProposal ?: return@update state
            val updatedList = pending.proposal.proposedTasks.map { task ->
                if (task.tempId == tempId) {
                    task.copy(title = title.trim(), date = date, durationMinutes = durationMinutes, priority = priority)
                } else task
            }
            state.copy(
                pendingProposal = pending.copy(proposal = pending.proposal.copy(proposedTasks = updatedList))
            )
        }
    }

    fun approveProposal(selectedOnly: Boolean) {
        val pending = _uiState.value.pendingProposal ?: return
        val toSave = if (selectedOnly) {
            pending.proposal.proposedTasks.filter { it.tempId in _uiState.value.selectedTaskIds }
        } else {
            pending.proposal.proposedTasks
        }
        if (toSave.isEmpty()) {
            _uiState.update { it.copy(feedbackMessage = "Select at least one proposed task to approve.") }
            return
        }
        val now = clock.instant()
        scope.launch {
            toSave.forEach { dto ->
                taskRepository.saveTask(
                    TaskItem(
                        title = dto.title,
                        description = dto.description,
                        dueDate = dto.date,
                        estimatedDurationMinutes = dto.durationMinutes,
                        priority = dto.priority,
                        goalId = dto.goalId,
                        objectiveId = dto.objectiveId,
                        status = TaskStatus.PENDING,
                        source = TaskSource.AI_PROPOSED_APPROVED,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
            _uiState.update {
                it.copy(
                    pendingProposal = null,
                    selectedTaskIds = emptySet(),
                    feedbackMessage = "Saved ${toSave.size} approved task(s) to Today."
                )
            }
        }
    }

    fun rejectProposal() {
        _uiState.update {
            it.copy(
                pendingProposal = null,
                selectedTaskIds = emptySet(),
                feedbackMessage = "Draft discarded. No tasks were saved."
            )
        }
    }
}
