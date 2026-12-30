package com.nexus.personal.domain.planning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

class PlanningDomainTest {

    private val now = Instant.parse("2026-12-30T10:00:00Z")

    @Test
    fun goalProgress_manualValue_clampsAndComputesRatio() {
        val goal = Goal(
            id = "g1",
            title = "Read books",
            category = "Learning",
            startDate = LocalDate.of(2026, 1, 1),
            endDate = LocalDate.of(2026, 12, 31),
            baseline = 0.0,
            target = 12.0,
            currentValue = 3.0,
            progressMethod = GoalProgressMethod.MANUAL_VALUE,
            createdAt = now,
            updatedAt = now
        )
        assertEquals(0.25f, GoalProgressCalculator.normalizedProgress(goal), 0.0001f)

        val overTarget = goal.copy(currentValue = 20.0)
        assertEquals(1.0f, GoalProgressCalculator.normalizedProgress(overTarget), 0.0001f)

        val unset = goal.copy(currentValue = null)
        assertEquals(0.0f, GoalProgressCalculator.normalizedProgress(unset), 0.0001f)
    }

    @Test
    fun goalProgress_milestoneRatio_excludesSkippedMilestones() {
        val goal = Goal(
            id = "g2",
            title = "Ship personal tool",
            category = "Craft",
            startDate = LocalDate.of(2026, 1, 1),
            endDate = LocalDate.of(2026, 12, 31),
            progressMethod = GoalProgressMethod.MILESTONE_RATIO,
            createdAt = now,
            updatedAt = now
        )
        val milestones = listOf(
            GoalMilestone("m1", "g2", "Foundation", status = MilestoneStatus.COMPLETED, createdAt = now, updatedAt = now),
            GoalMilestone("m2", "g2", "UI Shell", status = MilestoneStatus.IN_PROGRESS, createdAt = now, updatedAt = now),
            GoalMilestone("m3", "g2", "Optional Q1 step", status = MilestoneStatus.SKIPPED, createdAt = now, updatedAt = now)
        )
        assertEquals(0.5f, GoalProgressCalculator.normalizedProgress(goal, milestones), 0.0001f)
    }

    @Test
    fun weeklyAvailability_copyForWeek_copiesMinutesAndClearsTemplateFlag() {
        val template = WeeklyAvailability(
            id = "tpl",
            weekStartDate = LocalDate.of(2026, 12, 28), // Monday
            mondayMinutes = 90,
            tuesdayMinutes = 60,
            wednesdayMinutes = 60,
            thursdayMinutes = 90,
            fridayMinutes = 45,
            saturdayMinutes = 120,
            sundayMinutes = 0,
            preferredWindowStartMinutes = 19 * 60,
            preferredWindowEndMinutes = 21 * 60,
            isTemplate = true,
            createdAt = now,
            updatedAt = now
        )
        val nextMonday = LocalDate.of(2027, 1, 4)
        val copied = template.copyForWeek(nextMonday, now.plusSeconds(3600))

        assertEquals(nextMonday, copied.weekStartDate)
        assertEquals(465, copied.totalMinutes)
        assertEquals(90, copied.minutesFor(DayOfWeek.MONDAY))
        assertFalse(copied.isTemplate)
    }

    @Test(expected = IllegalArgumentException::class)
    fun weeklyAvailability_rejectsNonMondayWeekStart() {
        WeeklyAvailability(
            weekStartDate = LocalDate.of(2026, 12, 30), // Wednesday
            createdAt = now,
            updatedAt = now
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun monthlyObjective_rejectsInvalidMonth() {
        MonthlyObjective(
            annualGoalId = "g1",
            year = 2026,
            month = 13,
            title = "Invalid",
            createdAt = now,
            updatedAt = now
        )
    }
}
