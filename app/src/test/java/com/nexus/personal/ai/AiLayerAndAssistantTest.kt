package com.nexus.personal.ai

import com.nexus.personal.domain.finance.CashFlowSummary
import com.nexus.personal.domain.planning.Goal
import com.nexus.personal.domain.planning.MonthlyObjective
import com.nexus.personal.domain.planning.TaskItem
import com.nexus.personal.domain.planning.WeeklyAvailability
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class AiLayerAndAssistantTest {

    private val now = Instant.parse("2027-01-02T10:00:00Z")
    private val monday = LocalDate.of(2027, 1, 4)

    private val goal = Goal(
        id = "g-1",
        title = "Ship personal tool",
        category = "Craft",
        startDate = LocalDate.of(2027, 1, 1),
        endDate = LocalDate.of(2027, 12, 31),
        createdAt = now,
        updatedAt = now
    )

    private val objective = MonthlyObjective(
        id = "obj-1",
        annualGoalId = goal.id,
        year = 2027,
        month = 1,
        title = "Complete AI assistant",
        createdAt = now,
        updatedAt = now
    )

    private val availability = WeeklyAvailability(
        weekStartDate = monday,
        mondayMinutes = 60,
        tuesdayMinutes = 60,
        wednesdayMinutes = 60,
        thursdayMinutes = 60,
        fridayMinutes = 45,
        saturdayMinutes = 90,
        sundayMinutes = 0,
        createdAt = now,
        updatedAt = now
    )

    @Test
    fun parseAndValidate_validJson_acceptsCleanlyAndDetectsCapacityOverflow() {
        val json = """
            {
              "schemaVersion": 1,
              "summary": "Balanced week",
              "tasks": [
                {"title": "Review API adapter", "description": "Check timeouts", "date": "2027-01-04", "durationMinutes": 45, "priority": "HIGH", "goalId": "g-1", "objectiveId": "obj-1"},
                {"title": "Extra Monday work", "description": "Overflow test", "date": "2027-01-04", "durationMinutes": 30, "priority": "LOW", "goalId": "g-1", "objectiveId": "obj-1"}
              ]
            }
        """.trimIndent()

        val result = PlanProposalValidator.parseAndValidate(
            rawModelText = json,
            validGoalIds = setOf(goal.id),
            validObjectiveIds = setOf(objective.id),
            existingTasks = emptyList(),
            availability = availability
        )
        assertTrue(result is ProposalParseResult.Valid)
        val validated = (result as ProposalParseResult.Valid).validated
        assertEquals(2, validated.proposal.proposedTasks.size)
        // 45 + 30 = 75 min > 60 min Monday availability
        assertTrue(validated.hasCapacityOverflow)
        assertEquals(75 to 60, validated.overCapacityDates[monday])
    }

    @Test
    fun parseAndValidate_rejectsMalformedJsonUnknownIdsDuplicatesAndBadDuration() {
        val malformed = PlanProposalValidator.parseAndValidate(
            rawModelText = "not json at all",
            validGoalIds = setOf(goal.id),
            validObjectiveIds = setOf(objective.id),
            existingTasks = emptyList(),
            availability = availability
        )
        assertTrue(malformed is ProposalParseResult.Invalid)

        val mixed = """
            {
              "schemaVersion": 1,
              "summary": "Mixed test",
              "tasks": [
                {"title": "Valid task", "description": "", "date": "2027-01-04", "durationMinutes": 30, "priority": "MEDIUM", "goalId": "g-1", "objectiveId": "obj-1"},
                {"title": "Valid task", "description": "dup", "date": "2027-01-04", "durationMinutes": 30, "priority": "MEDIUM", "goalId": "g-1", "objectiveId": "obj-1"},
                {"title": "Bad goal", "description": "", "date": "2027-01-05", "durationMinutes": 20, "priority": "LOW", "goalId": "unknown-goal", "objectiveId": "obj-1"},
                {"title": "Bad date", "description": "", "date": "05-01-2027", "durationMinutes": 20, "priority": "LOW", "goalId": "g-1", "objectiveId": "obj-1"},
                {"title": "Zero duration", "description": "", "date": "2027-01-05", "durationMinutes": 0, "priority": "LOW", "goalId": "g-1", "objectiveId": "obj-1"}
              ]
            }
        """.trimIndent()

        val result = PlanProposalValidator.parseAndValidate(
            rawModelText = mixed,
            validGoalIds = setOf(goal.id),
            validObjectiveIds = setOf(objective.id),
            existingTasks = emptyList(),
            availability = availability
        )
        assertTrue(result is ProposalParseResult.Valid)
        val validated = (result as ProposalParseResult.Valid).validated
        assertEquals(1, validated.proposal.proposedTasks.size)
        assertEquals(4, validated.rejectedReasons.size)
    }

    @Test
    fun contextBuilder_excludesFinanceFromPlanningEvenWhenOptedIn() {
        val cf = CashFlowSummary(
            startDate = LocalDate.of(2027, 1, 1),
            endDate = LocalDate.of(2027, 1, 31),
            incomePaisa = 15_000_000L,
            grossExpensePaisa = 2_000_000L,
            refundsPaisa = 0L,
            netExpensePaisa = 2_000_000L,
            netCashFlowPaisa = 13_000_000L,
            transferVolumePaisa = 0L,
            debtInflowPaisa = 0L,
            debtOutflowPaisa = 0L
        )
        val planningBundle = AiContextBuilder.build(
            action = AiAction.GENERATE_WEEKLY_PLAN,
            today = monday,
            goals = listOf(goal),
            objectives = listOf(objective),
            tasks = emptyList<TaskItem>(),
            availability = availability,
            habitConsistency = emptyList(),
            allowFinanceSetting = true,
            financeConfirmedAtPointOfUse = true,
            cashFlowSummary = cf
        )
        assertFalse(planningBundle.includesFinanceData)
        assertFalse(planningBundle.payload.contains("PKR"))
        assertFalse(planningBundle.payload.contains("150,000"))
    }

    @Test
    fun contextBuilder_enforcesBothSettingAndPointOfUseForFinanceSpendingReview() {
        val cf = CashFlowSummary(
            startDate = LocalDate.of(2027, 1, 1),
            endDate = LocalDate.of(2027, 1, 31),
            incomePaisa = 10_000_000L,
            grossExpensePaisa = 3_000_000L,
            refundsPaisa = 0L,
            netExpensePaisa = 3_000_000L,
            netCashFlowPaisa = 7_000_000L,
            transferVolumePaisa = 0L,
            debtInflowPaisa = 0L,
            debtOutflowPaisa = 0L
        )
        // Setting OFF -> excluded
        val deniedBySetting = AiContextBuilder.build(
            action = AiAction.REVIEW_SPENDING,
            today = monday,
            goals = emptyList(),
            objectives = emptyList(),
            tasks = emptyList(),
            availability = null,
            habitConsistency = emptyList(),
            allowFinanceSetting = false,
            financeConfirmedAtPointOfUse = true,
            cashFlowSummary = cf
        )
        assertFalse(deniedBySetting.includesFinanceData)
        assertEquals("", deniedBySetting.payload)

        // Setting ON but not confirmed at point of use -> excluded
        val deniedByConfirm = AiContextBuilder.build(
            action = AiAction.REVIEW_SPENDING,
            today = monday,
            goals = emptyList(),
            objectives = emptyList(),
            tasks = emptyList(),
            availability = null,
            habitConsistency = emptyList(),
            allowFinanceSetting = true,
            financeConfirmedAtPointOfUse = false,
            cashFlowSummary = cf
        )
        assertFalse(deniedByConfirm.includesFinanceData)
        assertEquals("", deniedByConfirm.payload)

        // BOTH ON and confirmed -> read-only aggregates included
        val allowed = AiContextBuilder.build(
            action = AiAction.REVIEW_SPENDING,
            today = monday,
            goals = emptyList(),
            objectives = emptyList(),
            tasks = emptyList(),
            availability = null,
            habitConsistency = emptyList(),
            allowFinanceSetting = true,
            financeConfirmedAtPointOfUse = true,
            cashFlowSummary = cf
        )
        assertTrue(allowed.includesFinanceData)
        assertTrue(allowed.payload.contains("PKR 100,000"))
    }
}
