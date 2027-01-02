package com.nexus.personal.domain.planning

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate

class ExecutionCalculatorTest {

    private val now = Instant.parse("2027-01-02T10:00:00Z")

    @Test
    fun habitSchedule_respectsFrequencyAndActiveDateRange() {
        val weekdayHabit = Habit(
            id = "h-wd",
            title = "Deep work block",
            frequency = HabitFrequency.WEEKDAYS,
            startDate = LocalDate.of(2027, 1, 1),
            endDate = LocalDate.of(2027, 1, 31),
            createdAt = now,
            updatedAt = now
        )
        assertTrue(ExecutionCalculator.isHabitDueOn(weekdayHabit, LocalDate.of(2027, 1, 1))) // Friday
        assertFalse(ExecutionCalculator.isHabitDueOn(weekdayHabit, LocalDate.of(2027, 1, 2))) // Saturday
        assertFalse(ExecutionCalculator.isHabitDueOn(weekdayHabit, LocalDate.of(2026, 12, 31))) // Before start

        val customHabit = Habit(
            id = "h-c",
            title = "Strength training",
            frequency = HabitFrequency.CUSTOM_DAYS,
            frequencyDetail = "MONDAY, WEDNESDAY, FRIDAY",
            startDate = LocalDate.of(2027, 1, 1),
            createdAt = now,
            updatedAt = now
        )
        assertTrue(ExecutionCalculator.isHabitDueOn(customHabit, LocalDate.of(2027, 1, 4))) // Monday
        assertFalse(ExecutionCalculator.isHabitDueOn(customHabit, LocalDate.of(2027, 1, 5))) // Tuesday
    }

    @Test
    fun dayAndWeekCapacity_neverInventsAvailabilityWhenNotSet() {
        val monday = LocalDate.of(2027, 1, 4)
        val tasks = listOf(
            TaskItem(title = "Write spec", dueDate = monday, estimatedDurationMinutes = 45, createdAt = now, updatedAt = now),
            TaskItem(title = "Skipped task", dueDate = monday, estimatedDurationMinutes = 60, status = TaskStatus.SKIPPED, createdAt = now, updatedAt = now)
        )
        val unset = ExecutionCalculator.computeDayCapacity(monday, tasks, availability = null)
        assertEquals(45, unset.plannedMinutes)
        assertNull(unset.availableMinutes) // Must NOT invent free time
        assertFalse(unset.isOverCapacity)
    }

    @Test
    fun weekCapacity_flagsOverCapacityAndTracksWithinCapacity() {
        val monday = LocalDate.of(2027, 1, 4)
        val availability = WeeklyAvailability(
            weekStartDate = monday,
            mondayMinutes = 90,
            tuesdayMinutes = 60,
            wednesdayMinutes = 60,
            thursdayMinutes = 60,
            fridayMinutes = 45,
            saturdayMinutes = 120,
            sundayMinutes = 0,
            createdAt = now,
            updatedAt = now
        )
        val tasks = listOf(
            TaskItem(title = "Mon task A", dueDate = monday, estimatedDurationMinutes = 45, createdAt = now, updatedAt = now),
            TaskItem(title = "Mon task B", dueDate = monday, estimatedDurationMinutes = 30, createdAt = now, updatedAt = now),
            TaskItem(title = "Tue overload", dueDate = monday.plusDays(1), estimatedDurationMinutes = 90, createdAt = now, updatedAt = now)
        )
        val week = ExecutionCalculator.computeWeekCapacity(monday, tasks, availability)
        assertEquals(435, week.totalAvailableMinutes)
        assertEquals(165, week.totalPlannedMinutes)
        assertFalse(week.isOverCapacity) // Whole week is within 435 min

        val monCap = week.days.first { it.date == monday }
        assertFalse(monCap.isOverCapacity) // 75 <= 90

        val tueCap = week.days.first { it.date == monday.plusDays(1) }
        assertTrue(tueCap.isOverCapacity) // 90 > 60
    }

    @Test
    fun habitConsistency_countsCompletedAndPartialWithoutStreakPressure() {
        val monday = LocalDate.of(2027, 1, 4)
        val sunday = monday.plusDays(6)
        val logs = listOf(
            HabitLog(habitId = "h1", logDate = monday, state = HabitLogState.COMPLETED, createdAt = now),
            HabitLog(habitId = "h1", logDate = monday.plusDays(2), state = HabitLogState.PARTIAL, createdAt = now),
            HabitLog(habitId = "h1", logDate = monday.plusDays(4), state = HabitLogState.COMPLETED, createdAt = now)
        )
        val summary = ExecutionCalculator.computeConsistency("h1", logs, monday, sunday)
        assertEquals(2, summary.completedDays)
        assertEquals(1, summary.partialDays)
        assertEquals(7, summary.totalDays)
    }

    @Test
    fun validators_rejectInvalidDurationAndMinutesOutOfBounds() {
        val badTask = ExecutionValidators.validateTask("Test", "", "2027-01-04", "2000", TaskPriority.MEDIUM, null, null)
        assertTrue(badTask is ValidationResult.Invalid)

        val badMinutes = ExecutionValidators.validateDailyMinutesMap(
            DayOfWeek.entries.associateWith { if (it == DayOfWeek.MONDAY) "1500" else "60" }
        )
        assertTrue(badMinutes is ValidationResult.Invalid)
    }
}
