package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.CadenceApp
import com.example.data.repository.StatsCalculator
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityInstance
import com.example.domain.model.CompletionRecord
import com.example.domain.model.PresetColors
import com.example.domain.model.RoutineActivity
import com.example.domain.model.SleepSchedule
import com.example.domain.model.TaskItem
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPreferences
import com.example.domain.model.WeeklyStats
import com.example.domain.scheduler.ConflictResolutionPlan
import com.example.domain.scheduler.SmartScheduler
import com.example.domain.time.DateTimeUtils
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PlannerViewMode {
    DAILY,
    WEEKLY,
    MONTHLY
}

enum class TaskFilter {
    ALL,
    ACTIVE,
    OVERDUE,
    COMPLETED
}

data class CadenceUiState(
    val isLoading: Boolean = true,
    val nowMillis: Long = System.currentTimeMillis(),
    val todayEpochDay: Long = DateTimeUtils.todayEpochDay(),
    val selectedDateEpochDay: Long = DateTimeUtils.todayEpochDay(),
    val plannerViewMode: PlannerViewMode = PlannerViewMode.DAILY,
    val taskFilter: TaskFilter = TaskFilter.ALL,
    val selectedTaskCategory: String? = null,
    val preferences: UserPreferences = UserPreferences(),
    val activities: List<RoutineActivity> = emptyList(),
    val completions: List<CompletionRecord> = emptyList(),
    val categories: List<ActivityCategory> = PresetColors.defaultCategories,
    val todayInstances: List<ActivityInstance> = emptyList(),
    val selectedDayInstances: List<ActivityInstance> = emptyList(),
    val nextUpcomingInstance: ActivityInstance? = null,
    val nextUpcomingMillis: Long? = null,
    val tasks: List<TaskItem> = emptyList(),
    val weeklyStats: WeeklyStats = StatsCalculator.computeWeeklyStats(emptyList(), emptyList(), emptyList(), DateTimeUtils.todayEpochDay()),
    val hasLocalBackup: Boolean = false,
    val localBackupTimestamp: Long? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as CadenceApp
    private val routineRepo = app.routineRepository
    private val taskRepo = app.taskRepository
    private val backupRepo = app.backupRepository
    private val prefsRepo = app.preferences
    private val alarmScheduler = app.alarmScheduler

    private val selectedDateFlow = MutableStateFlow(DateTimeUtils.todayEpochDay())
    private val plannerViewModeFlow = MutableStateFlow(PlannerViewMode.DAILY)
    private val taskFilterFlow = MutableStateFlow(TaskFilter.ALL)
    private val selectedTaskCategoryFlow = MutableStateFlow<String?>(null)
    private val backupRefreshTick = MutableStateFlow(0)

    private val _events = MutableSharedFlow<String>()
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val tickerFlow = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }

    private data class UiControls(
        val selectedDate: Long,
        val viewMode: PlannerViewMode,
        val taskFilter: TaskFilter,
        val taskCategory: String?,
        val backupTick: Int
    )

    private val controlsFlow = combine(
        selectedDateFlow,
        plannerViewModeFlow,
        taskFilterFlow,
        selectedTaskCategoryFlow,
        backupRefreshTick
    ) { date, mode, filter, cat, tick ->
        UiControls(date, mode, filter, cat, tick)
    }

    private val dataFlow = combine(
        prefsRepo.preferencesFlow,
        routineRepo.activitiesFlow,
        routineRepo.completionsFlow,
        taskRepo.tasksFlow,
        routineRepo.categoriesFlow
    ) { prefs, activities, completions, tasks, categories ->
        DataBundle(prefs, activities, completions, tasks, categories)
    }

    private data class DataBundle(
        val prefs: UserPreferences,
        val activities: List<RoutineActivity>,
        val completions: List<CompletionRecord>,
        val tasks: List<TaskItem>,
        val categories: List<ActivityCategory>
    )

    val uiState: StateFlow<CadenceUiState> = combine(
        dataFlow,
        controlsFlow,
        tickerFlow
    ) { data, controls, nowMillis ->
        val today = DateTimeUtils.todayEpochDay(nowMillis)
        val todayInstances = StatsCalculator.instancesForDay(data.activities, data.completions, today)
        val selectedInstances = StatsCalculator.instancesForDay(
            data.activities,
            data.completions,
            controls.selectedDate
        )

        val upcoming = findNextUpcoming(todayInstances, nowMillis, today)
        val weeklyStats = StatsCalculator.computeWeeklyStats(
            activities = data.activities,
            completions = data.completions,
            tasks = data.tasks,
            todayEpochDay = today
        )

        CadenceUiState(
            isLoading = false,
            nowMillis = nowMillis,
            todayEpochDay = today,
            selectedDateEpochDay = controls.selectedDate,
            plannerViewMode = controls.viewMode,
            taskFilter = controls.taskFilter,
            selectedTaskCategory = controls.taskCategory,
            preferences = data.prefs,
            activities = data.activities,
            completions = data.completions,
            categories = data.categories.ifEmpty { PresetColors.defaultCategories },
            todayInstances = todayInstances,
            selectedDayInstances = selectedInstances,
            nextUpcomingInstance = upcoming?.first,
            nextUpcomingMillis = upcoming?.second,
            tasks = data.tasks,
            weeklyStats = weeklyStats,
            hasLocalBackup = backupRepo.hasLocalSnapshot(),
            localBackupTimestamp = backupRepo.localSnapshotLastModified()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CadenceUiState()
    )

    private fun findNextUpcoming(
        todayInstances: List<ActivityInstance>,
        nowMillis: Long,
        today: Long
    ): Pair<ActivityInstance, Long>? {
        val currentMinute = DateTimeUtils.currentMinuteOfDay(nowMillis)
        val candidate = todayInstances
            .filter { !it.isCompleted && it.activity.startMinute > currentMinute }
            .minByOrNull { it.activity.startMinute }
            ?: return null
        val triggerMillis = DateTimeUtils.epochMillisAt(today, candidate.activity.startMinute)
        return candidate to triggerMillis
    }

    fun selectPlannerDate(epochDay: Long) {
        selectedDateFlow.value = epochDay
    }

    fun setPlannerViewMode(mode: PlannerViewMode) {
        plannerViewModeFlow.value = mode
    }

    fun setTaskFilter(filter: TaskFilter) {
        taskFilterFlow.value = filter
    }

    fun setSelectedTaskCategory(category: String?) {
        selectedTaskCategoryFlow.value = category
    }

    fun evaluateConflicts(candidate: RoutineActivity, targetEpochDay: Long): ConflictResolutionPlan {
        return SmartScheduler.buildConflictResolutionPlan(
            candidate = candidate,
            existingActivities = uiState.value.activities,
            targetEpochDay = targetEpochDay
        )
    }

    fun saveActivity(activity: RoutineActivity, applyFlexibleMoves: Boolean = false) {
        viewModelScope.launch {
            runCatching {
                if (applyFlexibleMoves) {
                    val plan = evaluateConflicts(activity, activity.startEpochDay)
                    if (!plan.blockedByFixed && plan.flexibleMoves.isNotEmpty()) {
                        routineRepo.saveWithFlexibleAdjustments(activity, plan.flexibleMoves)
                    } else {
                        routineRepo.saveActivity(activity)
                    }
                } else {
                    routineRepo.saveActivity(activity)
                }
            }.onSuccess {
                _events.emit(if (activity.id == 0L) "Activity scheduled" else "Activity updated")
            }.onFailure {
                _events.emit("Could not save activity: ${it.message}")
            }
        }
    }

    fun duplicateActivity(activity: RoutineActivity) {
        viewModelScope.launch {
            runCatching { routineRepo.duplicateActivity(activity) }
                .onSuccess { _events.emit("Activity duplicated") }
                .onFailure { _events.emit("Duplicate failed: ${it.message}") }
        }
    }

    fun deleteActivity(activityId: Long) {
        viewModelScope.launch {
            runCatching { routineRepo.deleteActivity(activityId) }
                .onSuccess { _events.emit("Activity deleted") }
                .onFailure { _events.emit("Delete failed: ${it.message}") }
        }
    }

    fun toggleActivityCompleted(activityId: Long, epochDay: Long) {
        viewModelScope.launch {
            runCatching { routineRepo.toggleCompletion(activityId, epochDay) }
        }
    }

    fun addCustomCategory(name: String, colorArgb: Long) {
        viewModelScope.launch {
            runCatching { routineRepo.addCustomCategory(name, colorArgb) }
                .onSuccess { _events.emit("Category added") }
                .onFailure { _events.emit(it.message ?: "Could not add category") }
        }
    }

    fun saveTask(task: TaskItem) {
        viewModelScope.launch {
            runCatching { taskRepo.saveTask(task) }
                .onSuccess { _events.emit(if (task.id == 0L) "Task added" else "Task updated") }
                .onFailure { _events.emit("Could not save task: ${it.message}") }
        }
    }

    fun toggleTaskCompleted(task: TaskItem) {
        viewModelScope.launch {
            runCatching { taskRepo.toggleTaskCompleted(task) }
        }
    }

    fun toggleSubtaskCompleted(subtaskId: Long, completed: Boolean) {
        viewModelScope.launch {
            runCatching { taskRepo.toggleSubtaskCompleted(subtaskId, completed) }
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            runCatching { taskRepo.deleteTask(taskId) }
                .onSuccess { _events.emit("Task deleted") }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setUse24HourTime(use24Hour: Boolean) {
        viewModelScope.launch { prefsRepo.setUse24HourTime(use24Hour) }
    }

    fun setGoals(daily: Int, weekly: Int) {
        viewModelScope.launch {
            prefsRepo.setGoals(daily, weekly)
            _events.emit("Goals updated")
        }
    }

    fun setNotificationSettings(
        notificationsEnabled: Boolean,
        defaultReminderMinutes: Int,
        defaultSnoozeMinutes: Int,
        vibrateByDefault: Boolean
    ) {
        viewModelScope.launch {
            prefsRepo.setNotificationSettings(
                notificationsEnabled = notificationsEnabled,
                defaultReminderMinutes = defaultReminderMinutes,
                defaultSnoozeMinutes = defaultSnoozeMinutes,
                vibrateByDefault = vibrateByDefault
            )
            alarmScheduler.rescheduleAll()
            _events.emit("Notification settings saved")
        }
    }

    fun saveSleepSchedule(schedule: SleepSchedule) {
        viewModelScope.launch {
            prefsRepo.setSleepSchedule(schedule)
            val prefs = prefsRepo.getSnapshot()
            alarmScheduler.scheduleSleep(schedule, prefs.notificationsEnabled)
            _events.emit("Sleep schedule updated")
        }
    }

    fun completeOnboarding(
        themeMode: ThemeMode,
        sleepSchedule: SleepSchedule,
        firstActivity: RoutineActivity?
    ) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(themeMode)
            prefsRepo.setSleepSchedule(sleepSchedule)
            prefsRepo.setOnboardingCompleted(true)
            if (firstActivity != null) {
                routineRepo.saveActivity(firstActivity)
            }
            alarmScheduler.rescheduleAll()
        }
    }

    fun skipOnboarding() {
        viewModelScope.launch {
            prefsRepo.setOnboardingCompleted(true)
        }
    }

    fun createLocalBackup() {
        viewModelScope.launch {
            backupRepo.createLocalSnapshot()
                .onSuccess {
                    backupRefreshTick.value++
                    _events.emit("Local backup saved")
                }
                .onFailure { _events.emit("Backup failed: ${it.message}") }
        }
    }

    fun restoreLocalBackup() {
        viewModelScope.launch {
            backupRepo.restoreLocalSnapshot()
                .onSuccess {
                    backupRefreshTick.value++
                    _events.emit("Local backup restored")
                }
                .onFailure { _events.emit("Restore failed: ${it.message}") }
        }
    }

    fun exportToUri(uri: Uri) {
        viewModelScope.launch {
            backupRepo.exportToUri(uri)
                .onSuccess { _events.emit("Data exported successfully") }
                .onFailure { _events.emit("Export failed: ${it.message}") }
        }
    }

    fun importFromUri(uri: Uri) {
        viewModelScope.launch {
            backupRepo.importFromUri(uri)
                .onSuccess {
                    backupRefreshTick.value++
                    _events.emit("Data imported successfully")
                }
                .onFailure { _events.emit("Import failed: ${it.message}") }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            runCatching { backupRepo.resetAllData() }
                .onSuccess {
                    backupRefreshTick.value++
                    _events.emit("All application data reset")
                }
                .onFailure { _events.emit("Reset failed: ${it.message}") }
        }
    }
}
