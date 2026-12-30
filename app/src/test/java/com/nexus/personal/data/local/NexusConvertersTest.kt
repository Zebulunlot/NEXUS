package com.nexus.personal.data.local

import com.nexus.personal.domain.planning.GoalMeasurementType
import com.nexus.personal.domain.planning.GoalProgressMethod
import com.nexus.personal.domain.planning.GoalStatus
import com.nexus.personal.domain.planning.HabitFrequency
import com.nexus.personal.domain.planning.HabitLogState
import com.nexus.personal.domain.planning.HabitStatus
import com.nexus.personal.domain.planning.MilestoneStatus
import com.nexus.personal.domain.planning.ObjectiveStatus
import com.nexus.personal.domain.planning.TaskPriority
import com.nexus.personal.domain.planning.TaskSource
import com.nexus.personal.domain.planning.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.TimeZone

class NexusConvertersTest {

    private val converters = NexusConverters()

    @Test
    fun localDate_roundTripsAndIgnoresDefaultTimezoneChanges() {
        val original = TimeZone.getDefault()
        try {
            val date = LocalDate.of(2026, 12, 31)
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Karachi"))
            val stored = converters.fromLocalDate(date)
            assertEquals("2026-12-31", stored)

            // Read back in a drastically different timezone across year/date line
            TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
            assertEquals(date, converters.toLocalDate(stored))
        } finally {
            TimeZone.setDefault(original)
        }
    }

    @Test
    fun instant_roundTripsAcrossTimezoneBoundaries() {
        // 2026-12-31 23:30 UTC is already 2027-01-01 04:30 in PKT (UTC+5)
        val utcInstant = ZonedDateTime.of(2026, 12, 31, 23, 30, 0, 0, ZoneId.of("UTC")).toInstant()
        val storedMillis = converters.fromInstant(utcInstant)
        val restored = converters.toInstant(storedMillis)

        assertEquals(utcInstant, restored)
        assertEquals(
            LocalDate.of(2027, 1, 1),
            restored!!.atZone(ZoneId.of("Asia/Karachi")).toLocalDate()
        )
        assertEquals(
            LocalDate.of(2026, 12, 31),
            restored.atZone(ZoneId.of("UTC")).toLocalDate()
        )
    }

    @Test
    fun nullDatesAndInstants_convertToNull() {
        assertNull(converters.fromLocalDate(null))
        assertNull(converters.toLocalDate(null))
        assertNull(converters.fromInstant(null))
        assertNull(converters.toInstant(null))
    }

    @Test
    fun planningEnums_roundTripCleanly() {
        GoalStatus.entries.forEach { assertEquals(it, converters.toGoalStatus(converters.fromGoalStatus(it))) }
        GoalMeasurementType.entries.forEach { assertEquals(it, converters.toGoalMeasurementType(converters.fromGoalMeasurementType(it))) }
        GoalProgressMethod.entries.forEach { assertEquals(it, converters.toGoalProgressMethod(converters.fromGoalProgressMethod(it))) }
        MilestoneStatus.entries.forEach { assertEquals(it, converters.toMilestoneStatus(converters.fromMilestoneStatus(it))) }
        ObjectiveStatus.entries.forEach { assertEquals(it, converters.toObjectiveStatus(converters.fromObjectiveStatus(it))) }
        TaskPriority.entries.forEach { assertEquals(it, converters.toTaskPriority(converters.fromTaskPriority(it))) }
        TaskStatus.entries.forEach { assertEquals(it, converters.toTaskStatus(converters.fromTaskStatus(it))) }
        TaskSource.entries.forEach { assertEquals(it, converters.toTaskSource(converters.fromTaskSource(it))) }
        HabitFrequency.entries.forEach { assertEquals(it, converters.toHabitFrequency(converters.fromHabitFrequency(it))) }
        HabitStatus.entries.forEach { assertEquals(it, converters.toHabitStatus(converters.fromHabitStatus(it))) }
        HabitLogState.entries.forEach { assertEquals(it, converters.toHabitLogState(converters.fromHabitLogState(it))) }
    }

    @Test(expected = IllegalArgumentException::class)
    fun unknownEnumName_throwsInsteadOfCorruptingSilently() {
        converters.toTaskStatus("UNKNOWN_LEGACY_STATUS")
    }
}
