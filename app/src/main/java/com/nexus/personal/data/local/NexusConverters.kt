package com.nexus.personal.data.local

import androidx.room.TypeConverter
import com.nexus.personal.domain.finance.AccountType
import com.nexus.personal.domain.finance.CategoryType
import com.nexus.personal.domain.finance.DebtDirection
import com.nexus.personal.domain.finance.DebtStatus
import com.nexus.personal.domain.finance.TransactionType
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
import java.time.Instant
import java.time.LocalDate

/**
 * Explicit Room TypeConverters for dates, UTC instants, and planning enums.
 *
 * - [LocalDate] is stored as ISO-8601 string (`yyyy-MM-dd`), making calendar dates
 *   independent of device timezone changes and DST shifts.
 * - [Instant] is stored as UTC epoch milliseconds ([Long]).
 * - Enums are stored by explicit `.name` and parsed strictly via `valueOf(...)` so
 *   invalid persisted values fail loudly instead of silently coercing.
 */
class NexusConverters {

    @TypeConverter
    fun fromLocalDate(value: LocalDate?): String? = value?.toString()

    @TypeConverter
    fun toLocalDate(value: String?): LocalDate? = value?.let(LocalDate::parse)

    @TypeConverter
    fun fromInstant(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun toInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun fromGoalStatus(value: GoalStatus?): String? = value?.name

    @TypeConverter
    fun toGoalStatus(value: String?): GoalStatus? = value?.let(GoalStatus::valueOf)

    @TypeConverter
    fun fromGoalMeasurementType(value: GoalMeasurementType?): String? = value?.name

    @TypeConverter
    fun toGoalMeasurementType(value: String?): GoalMeasurementType? =
        value?.let(GoalMeasurementType::valueOf)

    @TypeConverter
    fun fromGoalProgressMethod(value: GoalProgressMethod?): String? = value?.name

    @TypeConverter
    fun toGoalProgressMethod(value: String?): GoalProgressMethod? =
        value?.let(GoalProgressMethod::valueOf)

    @TypeConverter
    fun fromMilestoneStatus(value: MilestoneStatus?): String? = value?.name

    @TypeConverter
    fun toMilestoneStatus(value: String?): MilestoneStatus? = value?.let(MilestoneStatus::valueOf)

    @TypeConverter
    fun fromObjectiveStatus(value: ObjectiveStatus?): String? = value?.name

    @TypeConverter
    fun toObjectiveStatus(value: String?): ObjectiveStatus? = value?.let(ObjectiveStatus::valueOf)

    @TypeConverter
    fun fromTaskPriority(value: TaskPriority?): String? = value?.name

    @TypeConverter
    fun toTaskPriority(value: String?): TaskPriority? = value?.let(TaskPriority::valueOf)

    @TypeConverter
    fun fromTaskStatus(value: TaskStatus?): String? = value?.name

    @TypeConverter
    fun toTaskStatus(value: String?): TaskStatus? = value?.let(TaskStatus::valueOf)

    @TypeConverter
    fun fromTaskSource(value: TaskSource?): String? = value?.name

    @TypeConverter
    fun toTaskSource(value: String?): TaskSource? = value?.let(TaskSource::valueOf)

    @TypeConverter
    fun fromHabitFrequency(value: HabitFrequency?): String? = value?.name

    @TypeConverter
    fun toHabitFrequency(value: String?): HabitFrequency? = value?.let(HabitFrequency::valueOf)

    @TypeConverter
    fun fromHabitStatus(value: HabitStatus?): String? = value?.name

    @TypeConverter
    fun toHabitStatus(value: String?): HabitStatus? = value?.let(HabitStatus::valueOf)

    @TypeConverter
    fun fromHabitLogState(value: HabitLogState?): String? = value?.name

    @TypeConverter
    fun toHabitLogState(value: String?): HabitLogState? = value?.let(HabitLogState::valueOf)

    @TypeConverter
    fun fromAccountType(value: AccountType?): String? = value?.name

    @TypeConverter
    fun toAccountType(value: String?): AccountType? = value?.let(AccountType::valueOf)

    @TypeConverter
    fun fromCategoryType(value: CategoryType?): String? = value?.name

    @TypeConverter
    fun toCategoryType(value: String?): CategoryType? = value?.let(CategoryType::valueOf)

    @TypeConverter
    fun fromTransactionType(value: TransactionType?): String? = value?.name

    @TypeConverter
    fun toTransactionType(value: String?): TransactionType? = value?.let(TransactionType::valueOf)

    @TypeConverter
    fun fromDebtDirection(value: DebtDirection?): String? = value?.name

    @TypeConverter
    fun toDebtDirection(value: String?): DebtDirection? = value?.let(DebtDirection::valueOf)

    @TypeConverter
    fun fromDebtStatus(value: DebtStatus?): String? = value?.name

    @TypeConverter
    fun toDebtStatus(value: String?): DebtStatus? = value?.let(DebtStatus::valueOf)
}
