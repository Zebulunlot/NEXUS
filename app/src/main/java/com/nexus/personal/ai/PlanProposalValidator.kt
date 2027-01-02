package com.nexus.personal.ai

import com.nexus.personal.domain.planning.ExecutionCalculator
import com.nexus.personal.domain.planning.TaskItem
import com.nexus.personal.domain.planning.TaskPriority
import com.nexus.personal.domain.planning.TaskStatus
import com.nexus.personal.domain.planning.WeeklyAvailability
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Parses and strictly validates AI-generated [PlanProposalDto] JSON against local records
 * and manually entered weekly availability.
 */
object PlanProposalValidator {
    private const val MAX_TASKS_PER_PROPOSAL = 40
    private const val MAX_TASK_MINUTES = 480

    fun parseAndValidate(
        rawModelText: String,
        validGoalIds: Set<String>,
        validObjectiveIds: Set<String>,
        existingTasks: List<TaskItem>,
        availability: WeeklyAvailability?
    ): ProposalParseResult {
        val jsonText = extractJsonObject(rawModelText)
            ?: return ProposalParseResult.Invalid(listOf("Response did not contain a valid JSON object."))
        val root = SimpleJson.parseObject(jsonText)
            ?: return ProposalParseResult.Invalid(listOf("Response contained malformed JSON."))

        val schemaVersion = (root["schemaVersion"] as? Number)?.toInt()
        if (schemaVersion != PlanProposalDto.CURRENT_SCHEMA_VERSION) {
            return ProposalParseResult.Invalid(
                listOf("Unsupported plan schemaVersion: ${schemaVersion ?: "missing"} (expected 1).")
            )
        }

        val summary = (root["summary"] as? String)?.trim().orEmpty()
        @Suppress("UNCHECKED_CAST")
        val rawTasks = root["tasks"] as? List<Any?>
            ?: return ProposalParseResult.Invalid(listOf("Missing 'tasks' array in plan proposal."))

        if (rawTasks.isEmpty()) {
            return ProposalParseResult.Invalid(listOf("Proposal contained zero tasks."))
        }
        if (rawTasks.size > MAX_TASKS_PER_PROPOSAL) {
            return ProposalParseResult.Invalid(
                listOf("Proposal exceeds maximum of $MAX_TASKS_PER_PROPOSAL tasks (got ${rawTasks.size}).")
            )
        }

        val accepted = mutableListOf<ProposedTaskDto>()
        val rejectedReasons = mutableListOf<String>()
        val warnings = mutableListOf<String>()
        val seenKeys = mutableSetOf<String>()

        rawTasks.forEachIndexed { idx, item ->
            @Suppress("UNCHECKED_CAST")
            val obj = item as? Map<String, Any?>
            if (obj == null) {
                rejectedReasons += "Task #${idx + 1} is not a JSON object."
                return@forEachIndexed
            }

            val title = (obj["title"] as? String)?.trim().orEmpty()
            if (title.isEmpty()) {
                rejectedReasons += "Task #${idx + 1} has a blank title."
                return@forEachIndexed
            }

            val dateStr = (obj["date"] as? String)?.trim().orEmpty()
            val date = try {
                LocalDate.parse(dateStr)
            } catch (_: DateTimeParseException) {
                rejectedReasons += "'$title' has invalid date '$dateStr' (expected YYYY-MM-DD)."
                return@forEachIndexed
            }

            val duration = (obj["durationMinutes"] as? Number)?.toInt()
            if (duration == null || duration <= 0 || duration > MAX_TASK_MINUTES) {
                rejectedReasons += "'$title' has invalid duration (${duration ?: "missing"} min; must be 1–$MAX_TASK_MINUTES)."
                return@forEachIndexed
            }

            val priority = when ((obj["priority"] as? String)?.trim()?.uppercase()) {
                "LOW" -> TaskPriority.LOW
                "HIGH" -> TaskPriority.HIGH
                else -> TaskPriority.MEDIUM
            }

            val goalId = (obj["goalId"] as? String)?.trim()?.ifEmpty { null }
            val objectiveId = (obj["objectiveId"] as? String)?.trim()?.ifEmpty { null }

            if (goalId != null && goalId !in validGoalIds) {
                rejectedReasons += "'$title' references unknown goalId '$goalId'."
                return@forEachIndexed
            }
            if (objectiveId != null && objectiveId !in validObjectiveIds) {
                rejectedReasons += "'$title' references unknown objectiveId '$objectiveId'."
                return@forEachIndexed
            }

            val dupKey = "${date}|${title.lowercase()}"
            if (!seenKeys.add(dupKey)) {
                rejectedReasons += "Duplicate task skipped: '$title' on $date."
                return@forEachIndexed
            }

            accepted += ProposedTaskDto(
                title = title,
                description = (obj["description"] as? String)?.trim().orEmpty(),
                date = date,
                durationMinutes = duration,
                priority = priority,
                goalId = goalId,
                objectiveId = objectiveId,
                preferredWindow = (obj["preferredWindow"] as? String)?.trim()?.ifEmpty { null },
                dependencyNote = (obj["dependencyNote"] as? String)?.trim()?.ifEmpty { null }
            )
        }

        if (accepted.isEmpty()) {
            return ProposalParseResult.Invalid(
                rejectedReasons.ifEmpty { listOf("No valid tasks remained after validation.") }
            )
        }

        // Capacity check against manually entered availability
        val overCapacity = linkedMapOf<LocalDate, Pair<Int, Int>>()
        if (availability != null) {
            val proposedByDate = accepted.groupBy { it.date }
            proposedByDate.forEach { (date, dayProposed) ->
                if (ExecutionCalculator.mondayOf(date) == availability.weekStartDate) {
                    val existingMinutes = existingTasks
                        .filter {
                            it.dueDate == date &&
                                it.status != TaskStatus.ARCHIVED &&
                                it.status != TaskStatus.SKIPPED
                        }
                        .sumOf { it.estimatedDurationMinutes ?: 0 }
                    val proposedMinutes = dayProposed.sumOf { it.durationMinutes }
                    val total = existingMinutes + proposedMinutes
                    val available = availability.minutesFor(date.dayOfWeek)
                    if (total > available) {
                        overCapacity[date] = total to available
                        warnings += "$date exceeds capacity: ${total}m scheduled vs ${available}m available."
                    }
                }
            }
        } else {
            warnings += "No manual availability is set for this week; review daily minutes before approving."
        }

        if (rejectedReasons.isNotEmpty()) {
            warnings += "${rejectedReasons.size} invalid item(s) were filtered out."
        }

        return ProposalParseResult.Valid(
            ValidatedPlanProposal(
                proposal = PlanProposalDto(
                    schemaVersion = schemaVersion,
                    summary = summary,
                    proposedTasks = accepted
                ),
                warnings = warnings,
                rejectedReasons = rejectedReasons,
                overCapacityDates = overCapacity
            )
        )
    }

    private fun extractJsonObject(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) return trimmed
        val fenced = Regex("```(?:json)?\\s*(\\{[\\s\\S]*\\})\\s*```", RegexOption.IGNORE_CASE)
            .find(trimmed)
        if (fenced != null) return fenced.groupValues[1].trim()
        val firstBrace = trimmed.indexOf('{')
        val lastBrace = trimmed.lastIndexOf('}')
        return if (firstBrace >= 0 && lastBrace > firstBrace) {
            trimmed.substring(firstBrace, lastBrace + 1)
        } else null
    }
}
