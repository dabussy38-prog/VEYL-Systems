package com.example.domain.model

enum class ThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

enum class RecurrenceType {
    ONCE,
    DAILY,
    WEEKDAYS,
    WEEKENDS,
    WEEKLY,
    CUSTOM_INTERVAL,
    MONTHLY
}

data class RecurrenceRule(
    val type: RecurrenceType = RecurrenceType.ONCE,
    val daysOfWeek: Set<Int> = emptySet(), // 1=Mon..7=Sun
    val intervalDays: Int = 1,
    val endEpochDay: Long? = null
) {
    fun describe(): String = when (type) {
        RecurrenceType.ONCE -> "One-time"
        RecurrenceType.DAILY -> "Every day"
        RecurrenceType.WEEKDAYS -> "Weekdays (Mon–Fri)"
        RecurrenceType.WEEKENDS -> "Weekends (Sat–Sun)"
        RecurrenceType.WEEKLY -> {
            if (daysOfWeek.isEmpty()) "Weekly"
            else daysOfWeek.sorted().joinToString(", ") {
                com.example.domain.time.DateTimeUtils.dayOfWeekShort(it)
            }
        }
        RecurrenceType.CUSTOM_INTERVAL -> "Every $intervalDays days"
        RecurrenceType.MONTHLY -> "Monthly"
    }
}

enum class ScheduleFlexibility {
    FIXED,
    FLEXIBLE
}

data class ActivityCategory(
    val id: Long = 0L,
    val name: String,
    val colorArgb: Long,
    val isDefault: Boolean = false
)

object PresetColors {
    val palette: List<Pair<String, Long>> = listOf(
        "Violet" to 0xFF8B5CF6,
        "Blue" to 0xFF3B82F6,
        "Cyan" to 0xFF06B6D4,
        "Mint" to 0xFF10B981,
        "Amber" to 0xFFF59E0B,
        "Rose" to 0xFFF43F5E,
        "Indigo" to 0xFF6366F1,
        "Teal" to 0xFF14B8A6
    )

    val defaultCategories: List<ActivityCategory> = listOf(
        ActivityCategory(name = "Focus", colorArgb = 0xFF8B5CF6, isDefault = true),
        ActivityCategory(name = "Work", colorArgb = 0xFF3B82F6, isDefault = true),
        ActivityCategory(name = "Study", colorArgb = 0xFF06B6D4, isDefault = true),
        ActivityCategory(name = "Health", colorArgb = 0xFF10B981, isDefault = true),
        ActivityCategory(name = "Personal", colorArgb = 0xFFF59E0B, isDefault = true),
        ActivityCategory(name = "Rest", colorArgb = 0xFFF43F5E, isDefault = true)
    )
}

data class RoutineActivity(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val notes: String = "",
    val categoryName: String = "Focus",
    val colorArgb: Long = 0xFF8B5CF6,
    val startEpochDay: Long,
    val startMinute: Int,
    val endMinute: Int,
    val recurrence: RecurrenceRule = RecurrenceRule(),
    val flexibility: ScheduleFlexibility = ScheduleFlexibility.FLEXIBLE,
    val alarmEnabled: Boolean = false,
    val alarmSoundUri: String? = null,
    val alarmSoundTitle: String = "Default Alarm",
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 10,
    val reminderMinutesBefore: Int = 10,
    val isActive: Boolean = true,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val durationMinutes: Int
        get() = (endMinute - startMinute).coerceAtLeast(1)
}

data class ActivityInstance(
    val activity: RoutineActivity,
    val epochDay: Long,
    val isCompleted: Boolean,
    val completedAtMillis: Long? = null
)

enum class TaskPriority(val label: String, val weight: Int) {
    LOW("Low", 1),
    MEDIUM("Medium", 2),
    HIGH("High", 3),
    URGENT("Urgent", 4)
}

data class Subtask(
    val id: Long = 0L,
    val taskId: Long = 0L,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0
)

data class TaskItem(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val categoryName: String = "Study",
    val colorArgb: Long = 0xFF3B82F6,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val dueEpochDay: Long? = null,
    val dueMinute: Int? = null,
    val reminderMinutesBefore: Int = 0,
    val isCompleted: Boolean = false,
    val completedAtMillis: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val subtasks: List<Subtask> = emptyList()
)

data class CompletionRecord(
    val id: Long = 0L,
    val activityId: Long,
    val epochDay: Long,
    val completedAtMillis: Long
)

data class SleepSchedule(
    val enabled: Boolean = true,
    val bedtimeMinute: Int = 22 * 60 + 30, // 10:30 PM
    val wakeUpMinute: Int = 6 * 60 + 30, // 6:30 AM
    val bedtimeReminderMinutesBefore: Int = 30,
    val wakeUpAlarmEnabled: Boolean = false,
    val vibrate: Boolean = true,
    val snoozeMinutes: Int = 10,
    val alarmSoundUri: String? = null,
    val alarmSoundTitle: String = "Default Alarm"
)

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val use24HourTime: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val dailyGoalCount: Int = 4,
    val weeklyGoalCount: Int = 20,
    val defaultReminderMinutes: Int = 10,
    val defaultSnoozeMinutes: Int = 10,
    val notificationsEnabled: Boolean = true,
    val vibrateByDefault: Boolean = true,
    val sleepSchedule: SleepSchedule = SleepSchedule()
)

data class ScheduleConflict(
    val existingActivity: RoutineActivity,
    val overlapStartMinute: Int,
    val overlapEndMinute: Int
)

data class TimeSlotSuggestion(
    val startMinute: Int,
    val endMinute: Int
)

data class DayStatPoint(
    val epochDay: Long,
    val label: String,
    val plannedCount: Int,
    val completedCount: Int
) {
    val rate: Float
        get() = if (plannedCount <= 0) 0f else (completedCount.toFloat() / plannedCount).coerceIn(0f, 1f)
}

data class WeeklyStats(
    val dailyPoints: List<DayStatPoint>,
    val totalPlanned: Int,
    val totalCompleted: Int,
    val currentStreakDays: Int,
    val completedTasksThisWeek: Int,
    val categoryBreakdown: Map<String, Int>
) {
    val completionPercent: Int
        get() = if (totalPlanned <= 0) 0 else ((totalCompleted * 100f) / totalPlanned).toInt().coerceIn(0, 100)
}
