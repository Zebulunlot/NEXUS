package com.nexus.personal.ai

import com.nexus.personal.domain.planning.TaskPriority
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

enum class AiAction(
    val label: String,
    val description: String,
    val expectsPlanProposal: Boolean,
    val requiresFinanceOptIn: Boolean = false
) {
    CHAT(
        label = "Chat",
        description = "Ask using only your selected context.",
        expectsPlanProposal = false
    ),
    GENERATE_MONTHLY_PLAN(
        label = "Generate monthly plan",
        description = "Turn monthly objectives into weekly milestones and dated tasks.",
        expectsPlanProposal = true
    ),
    GENERATE_WEEKLY_PLAN(
        label = "Generate this week's plan",
        description = "Build dated daily tasks inside your entered weekly availability.",
        expectsPlanProposal = true
    ),
    BUILD_TODAY_LIST(
        label = "Build today's task list",
        description = "Prioritize today's tasks within today's available minutes.",
        expectsPlanProposal = true
    ),
    ADJUST_THIS_WEEK(
        label = "Adjust this week",
        description = "Re-balance incomplete tasks around updated availability while keeping completed work.",
        expectsPlanProposal = true
    ),
    REVIEW_MY_WEEK(
        label = "Review my week",
        description = "Summarize progress, skipped tasks, and habit consistency.",
        expectsPlanProposal = false
    ),
    EXPLAIN_GOAL_PROGRESS(
        label = "Explain goal progress",
        description = "Break down recorded progress and objective alignment.",
        expectsPlanProposal = false
    ),
    REVIEW_SPENDING(
        label = "Review spending",
        description = "Read-only summary of monthly PKR aggregates (separate opt-in required).",
        expectsPlanProposal = false,
        requiresFinanceOptIn = true
    )
}

data class AiConfig(
    val endpointUrl: String = DEFAULT_ENDPOINT_URL,
    val modelName: String = DEFAULT_MODEL_NAME,
    val allowFinanceContext: Boolean = false,
    val connectTimeoutMs: Int = 15_000,
    val readTimeoutMs: Int = 30_000,
    val maxRetries: Int = 2,
    val maxRequestChars: Int = 24_000
) {
    companion object {
        const val DEFAULT_ENDPOINT_URL = "https://api.openai.com/v1/chat/completions"
        const val DEFAULT_MODEL_NAME = "gpt-4o-mini"
    }
}

data class AiRequest(
    val action: AiAction,
    val systemPrompt: String,
    val userPrompt: String,
    val contextPayload: String,
    val expectsJsonProposal: Boolean,
    val maxOutputTokens: Int = 1_400
)

sealed interface AiResult {
    data class Success(val rawText: String, val modelUsed: String) : AiResult
    data object MissingApiKey : AiResult
    data class Offline(val message: String = "No network connection.") : AiResult
    data class Timeout(val message: String = "The AI request timed out.") : AiResult
    data class QuotaExceeded(val message: String = "Provider quota or rate limit reached.") : AiResult
    data class Unauthorized(val message: String = "API key was rejected by the provider.") : AiResult
    data class InvalidResponse(val message: String) : AiResult
    data class HttpError(val code: Int, val message: String) : AiResult
    data object Cancelled : AiResult
}

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val fromUser: Boolean,
    val action: AiAction,
    val text: String,
    val createdAt: Instant
)

// --- Versioned Plan Proposal DTOs (stored separately from accepted tasks until approved) ---

data class ProposedTaskDto(
    val tempId: String = UUID.randomUUID().toString(),
    val title: String,
    val description: String,
    val date: LocalDate,
    val durationMinutes: Int,
    val priority: TaskPriority,
    val goalId: String?,
    val objectiveId: String?,
    val preferredWindow: String? = null,
    val dependencyNote: String? = null
)

data class PlanProposalDto(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val summary: String,
    val proposedTasks: List<ProposedTaskDto>
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class ValidatedPlanProposal(
    val proposal: PlanProposalDto,
    val warnings: List<String>,
    val rejectedReasons: List<String>,
    val overCapacityDates: Map<LocalDate, Pair<Int, Int>> // date -> (proposedMinutes, availableMinutes)
) {
    val hasCapacityOverflow: Boolean
        get() = overCapacityDates.isNotEmpty()
}

sealed interface ProposalParseResult {
    data class Valid(val validated: ValidatedPlanProposal) : ProposalParseResult
    data class Invalid(val errors: List<String>) : ProposalParseResult
}

data class AiContextBundle(
    val action: AiAction,
    val payload: String,
    val includedCategories: List<String>,
    val includesFinanceData: Boolean
)
