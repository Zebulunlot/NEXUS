package com.nexus.personal.feature.today

import com.nexus.personal.data.repository.AvailabilityRepository
import com.nexus.personal.data.repository.GoalRepository
import com.nexus.personal.data.repository.HabitRepository
import com.nexus.personal.data.repository.TaskRepository
import com.nexus.personal.domain.planning.DayCapacitySummary
import com.nexus.personal.domain.planning.ExecutionCalculator
import com.nexus.personal.domain.planning.ExecutionValidators
import com.nexus.personal.domain.planning.Goal
import com.nexus.personal.domain.planning.Habit
import com.nexus.personal.domain.planning.HabitConsistencySummary
import com.nexus.personal.domain.planning.HabitFrequency
import com.nexus.personal.domain.planning.HabitLog
import com.nexus.personal.domain.planning.HabitLogState
import com.nexus.personal.domain.planning.TaskItem
import com.nexus.personal.domain.planning.TaskPriority
import com.nexus.personal.domain.planning.TaskSource
import com.nexus.personal.domain.planning.TaskStatus
import com.nexus.personal.domain.planning.ValidationResult
import com.nexus.personal.domain.planning.WeekCapacitySummary
import com.nexus.personal.domain.planning.WeeklyAvailability
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate

enum class TodaySection(val label: String) {
    TODAY("Today"),
    TASKS("Tasks"),
    HABITS("Habits"),
    AVAILABILITY("Availability")
}

enum class TaskFilter(val label: String) {
    TODAY("Today"),
    UPCOMING("Upcoming"),
    OVERDUE("Overdue"),
    COMPLETED("Completed"),
    UNSCHEDULED("Unscheduled")
}

data class TodayUiState(
    val todayDate: LocalDate = LocalDate.of(2027, 1, 2),
    val selectedSection: TodaySection = TodaySection.TODAY,
    val selectedTaskFilter: TaskFilter = TaskFilter.TODAY,
    val selectedWeekStart: LocalDate = LocalDate.of(2026, 12, 28),
    val activeGoals: List<Goal> = emptyList(),
    val todayTasks: List<TaskItem> = emptyList(),
    val overdueTasks: List<TaskItem> = emptyList(),
    val unscheduledTasks: List<TaskItem> = emptyList(),
    val filteredTasks: List<TaskItem> = emptyList(),
    val dueHabitsToday: List<Habit> = emptyList(),
    val allHabits: List<Habit> = emptyList(),
    val todayHabitLogs: Map<String, HabitLog> = emptyMap(),
    val habitConsistency: Map<String, HabitConsistencySummary> = emptyMap(),
    val weekAvailability: WeeklyAvailability? = null,
    val todayCapacity: DayCapacitySummary? = null,
    val weekCapacity: WeekCapacitySummary? = null,
    val feedbackMessage: String? = null,
    val undoTaskId: String? = null,
    val undoPreviousStatus: TaskStatus? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class TodayController(
    private val taskRepository: TaskRepository,
    private val habitRepository: HabitRepository,
    private val availabilityRepository: AvailabilityRepository,
    private val goalRepository: GoalRepository,
    private val scope: CoroutineScope,
    private val clock: Clock = Clock.systemDefaultZone()
) {
    private val _selectedSection = MutableStateFlow(TodaySection.TODAY)
    private val _selectedTaskFilter = MutableStateFlow(TaskFilter.TODAY)
    private val _selectedWeekStart = MutableStateFlow(ExecutionCalculator.mondayOf(LocalDate.now(clock)))
    private val _feedback = MutableStateFlow<String?>(null)
    private val _undoTask = MutableStateFlow<Pair<String, TaskStatus>?>(null)

    private val availabilityFlow = _selectedWeekStart.flatMapLatest { weekStart ->
        availabilityRepository.observeWeek(weekStart)
    }

    private val weeklyLogsFlow = _selectedWeekStart.flatMapLatest { weekStart ->
        val endDate = weekStart.plusDays(6)
        habitRepository.observeAllLogsForRange(weekStart, endDate)
    }

    private val rawFlow = combine(
        taskRepository.observeActiveTasks(),
        habitRepository.observeActiveHabits(),
        weeklyLogsFlow,
        availabilityFlow,
        goalRepository.observeActiveGoals()
    ) { tasks, habits, weekLogs, availability, goals ->
        RawExecutionBundle(tasks, habits, weekLogs, availability, goals)
    }

    val uiState: StateFlow<TodayUiState> = combine(
        rawFlow,
        _selectedSection,
        _selectedTaskFilter,
        _selectedWeekStart,
        combine(_feedback, _undoTask) { msg, undo -> msg to undo }
    ) { raw, section, taskFilter, weekStart, (feedback, undo) ->
        val today = LocalDate.now(clock)
        val todayTasks = raw.tasks.filter {
            it.dueDate == today && it.status != TaskStatus.ARCHIVED
        }
        val overdueTasks = raw.tasks.filter {
            val due = it.dueDate
            due != null && due.isBefore(today) &&
                (it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS)
        }
        val unscheduledTasks = raw.tasks.filter {
            it.dueDate == null &&
                (it.status == TaskStatus.PENDING || it.status == TaskStatus.IN_PROGRESS)
        }
        val filtered = when (taskFilter) {
            TaskFilter.TODAY -> todayTasks
            TaskFilter.UPCOMING -> raw.tasks.filter {
                val due = it.dueDate
                due != null && due.isAfter(today) && it.status != TaskStatus.COMPLETED && it.status != TaskStatus.ARCHIVED
            }
            TaskFilter.OVERDUE -> overdueTasks
            TaskFilter.COMPLETED -> raw.tasks.filter { it.status == TaskStatus.COMPLETED }
            TaskFilter.UNSCHEDULED -> unscheduledTasks
        }
        val dueHabits = raw.habits.filter { ExecutionCalculator.isHabitDueOn(it, today) }
        val todayLogsMap = raw.weekLogs
            .filter { it.logDate == today }
            .associateBy { it.habitId }
        val weekEnd = weekStart.plusDays(6)
        val consistencyMap = raw.habits.associate { habit ->
            habit.id to ExecutionCalculator.computeConsistency(habit.id, raw.weekLogs, weekStart, weekEnd)
        }

        val todayCap = ExecutionCalculator.computeDayCapacity(today, raw.tasks, raw.availability)
        val weekCap = ExecutionCalculator.computeWeekCapacity(weekStart, raw.tasks, raw.availability)

        TodayUiState(
            todayDate = today,
            selectedSection = section,
            selectedTaskFilter = taskFilter,
            selectedWeekStart = weekStart,
            activeGoals = raw.goals,
            todayTasks = todayTasks,
            overdueTasks = overdueTasks,
            unscheduledTasks = unscheduledTasks,
            filteredTasks = filtered,
            dueHabitsToday = dueHabits,
            allHabits = raw.habits,
            todayHabitLogs = todayLogsMap,
            habitConsistency = consistencyMap,
            weekAvailability = raw.availability,
            todayCapacity = todayCap,
            weekCapacity = weekCap,
            feedbackMessage = feedback,
            undoTaskId = undo?.first,
            undoPreviousStatus = undo?.second
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(
            todayDate = LocalDate.now(clock),
            selectedWeekStart = ExecutionCalculator.mondayOf(LocalDate.now(clock))
        )
    )

    fun setSection(section: TodaySection) {
        _selectedSection.value = section
    }

    fun setTaskFilter(filter: TaskFilter) {
        _selectedTaskFilter.value = filter
    }

    fun shiftWeek(weeks: Long) {
        _selectedWeekStart.value = _selectedWeekStart.value.plusWeeks(weeks)
    }

    fun clearFeedback() {
        _feedback.value = null
        _undoTask.value = null
    }

    fun todayDate(): LocalDate = LocalDate.now(clock)

    fun saveTask(
        existing: TaskItem?,
        title: String,
        description: String,
        dueDateText: String,
        durationMinutesText: String,
        priority: TaskPriority,
        goalId: String?,
        objectiveId: String?
    ): Map<String, String> {
        val result = ExecutionValidators.validateTask(
            title, description, dueDateText, durationMinutesText, priority, goalId, objectiveId
        )
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val input = result.value
                val now = clock.instant()
                val task = existing?.copy(
                    title = input.title,
                    description = input.description,
                    dueDate = input.dueDate,
                    estimatedDurationMinutes = input.estimatedDurationMinutes,
                    priority = input.priority,
                    goalId = input.goalId,
                    objectiveId = input.objectiveId,
                    updatedAt = now
                ) ?: TaskItem(
                    title = input.title,
                    description = input.description,
                    dueDate = input.dueDate,
                    estimatedDurationMinutes = input.estimatedDurationMinutes,
                    priority = input.priority,
                    goalId = input.goalId,
                    objectiveId = input.objectiveId,
                    status = TaskStatus.PENDING,
                    source = TaskSource.MANUAL,
                    createdAt = now,
                    updatedAt = now
                )
                scope.launch {
                    taskRepository.saveTask(task)
                    _feedback.value = if (existing == null) "Task added." else "Task updated."
                }
                emptyMap()
            }
        }
    }

    fun toggleTaskCompleted(task: TaskItem) {
        val now = clock.instant()
        val markDone = task.status != TaskStatus.COMPLETED
        scope.launch {
            taskRepository.setTaskCompleted(task.id, markDone, now)
            _undoTask.value = task.id to task.status
            _feedback.value = if (markDone) "Task completed." else "Task reopened."
        }
    }

    fun skipTask(task: TaskItem) {
        val now = clock.instant()
        scope.launch {
            taskRepository.saveTask(task.copy(status = TaskStatus.SKIPPED, updatedAt = now))
            _undoTask.value = task.id to task.status
            _feedback.value = "Task skipped."
        }
    }

    fun rescheduleTask(task: TaskItem, newDate: LocalDate) {
        val now = clock.instant()
        scope.launch {
            taskRepository.saveTask(
                task.copy(
                    dueDate = newDate,
                    status = if (task.status == TaskStatus.SKIPPED) TaskStatus.PENDING else task.status,
                    updatedAt = now
                )
            )
            _feedback.value = "Rescheduled to $newDate."
        }
    }

    fun undoLastTaskAction() {
        val (taskId, previousStatus) = _undoTask.value ?: return
        val now = clock.instant()
        scope.launch {
            val existing = taskRepository.getTask(taskId) ?: return@launch
            taskRepository.saveTask(
                existing.copy(
                    status = previousStatus,
                    completedAt = if (previousStatus == TaskStatus.COMPLETED) existing.completedAt else null,
                    updatedAt = now
                )
            )
            _undoTask.value = null
            _feedback.value = "Restored previous task state."
        }
    }

    fun saveHabit(
        existing: Habit?,
        title: String,
        description: String,
        frequency: HabitFrequency,
        frequencyDetail: String,
        goalId: String?,
        startDateText: String,
        endDateText: String,
        reminderEnabled: Boolean,
        reminderHourMinuteText: String
    ): Map<String, String> {
        val result = ExecutionValidators.validateHabit(
            title, description, frequency, frequencyDetail, goalId,
            startDateText, endDateText, reminderEnabled, reminderHourMinuteText
        )
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val input = result.value
                val now = clock.instant()
                val habit = existing?.copy(
                    title = input.title,
                    description = input.description,
                    frequency = input.frequency,
                    frequencyDetail = input.frequencyDetail,
                    goalId = input.goalId,
                    startDate = input.startDate,
                    endDate = input.endDate,
                    reminderEnabled = input.reminderEnabled,
                    reminderMinutesOfDay = input.reminderMinutesOfDay,
                    updatedAt = now
                ) ?: Habit(
                    title = input.title,
                    description = input.description,
                    frequency = input.frequency,
                    frequencyDetail = input.frequencyDetail,
                    goalId = input.goalId,
                    startDate = input.startDate,
                    endDate = input.endDate,
                    reminderEnabled = input.reminderEnabled,
                    reminderMinutesOfDay = input.reminderMinutesOfDay,
                    createdAt = now,
                    updatedAt = now
                )
                scope.launch {
                    habitRepository.saveHabit(habit)
                    _feedback.value = if (existing == null) "Habit added." else "Habit updated."
                }
                emptyMap()
            }
        }
    }

    fun toggleHabitLog(habit: Habit, date: LocalDate) {
        val now = clock.instant()
        val existing = uiState.value.todayHabitLogs[habit.id]
        val nextState = if (existing?.state == HabitLogState.COMPLETED) {
            HabitLogState.SKIPPED
        } else {
            HabitLogState.COMPLETED
        }
        scope.launch {
            habitRepository.recordHabitLog(
                habitId = habit.id,
                logDate = date,
                state = nextState,
                now = now
            )
            _feedback.value = if (nextState == HabitLogState.COMPLETED) "${habit.title} logged." else "${habit.title} marked skipped."
        }
    }

    fun saveWeeklyAvailability(
        rawMinutes: Map<DayOfWeek, String>,
        saveAsTemplate: Boolean
    ): Map<String, String> {
        val result = ExecutionValidators.validateDailyMinutesMap(rawMinutes)
        return when (result) {
            is ValidationResult.Invalid -> result.errors
            is ValidationResult.Valid -> {
                val map = result.value
                val now = clock.instant()
                val weekStart = _selectedWeekStart.value
                val existing = uiState.value.weekAvailability
                val availability = WeeklyAvailability(
                    id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                    weekStartDate = weekStart,
                    mondayMinutes = map[DayOfWeek.MONDAY] ?: 0,
                    tuesdayMinutes = map[DayOfWeek.TUESDAY] ?: 0,
                    wednesdayMinutes = map[DayOfWeek.WEDNESDAY] ?: 0,
                    thursdayMinutes = map[DayOfWeek.THURSDAY] ?: 0,
                    fridayMinutes = map[DayOfWeek.FRIDAY] ?: 0,
                    saturdayMinutes = map[DayOfWeek.SATURDAY] ?: 0,
                    sundayMinutes = map[DayOfWeek.SUNDAY] ?: 0,
                    isTemplate = saveAsTemplate,
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now
                )
                scope.launch {
                    availabilityRepository.saveWeek(availability)
                    _feedback.value = if (saveAsTemplate) "Week saved as template." else "Availability saved."
                }
                emptyMap()
            }
        }
    }

    fun copyPreviousWeekOrTemplate() {
        val now = clock.instant()
        val target = _selectedWeekStart.value
        scope.launch {
            val copied = availabilityRepository.copyPreviousWeekOrTemplate(target, now)
            _feedback.value = if (copied != null) {
                "Copied availability from previous week/template."
            } else {
                "No previous week or template saved yet."
            }
        }
    }

    private data class RawExecutionBundle(
        val tasks: List<TaskItem>,
        val habits: List<Habit>,
        val weekLogs: List<HabitLog>,
        val availability: WeeklyAvailability?,
        val goals: List<Goal>
    )
}
