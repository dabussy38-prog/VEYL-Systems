package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.domain.model.ActivityCategory
import com.example.domain.model.CompletionRecord
import com.example.domain.model.RecurrenceRule
import com.example.domain.model.RecurrenceType
import com.example.domain.model.RoutineActivity
import com.example.domain.model.ScheduleFlexibility
import com.example.domain.model.Subtask
import com.example.domain.model.TaskItem
import com.example.domain.model.TaskPriority

@Entity(tableName = "routine_activities")
data class RoutineActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String,
    val notes: String,
    val categoryName: String,
    val colorArgb: Long,
    val startEpochDay: Long,
    val startMinute: Int,
    val endMinute: Int,
    val recurrenceType: String,
    val recurrenceDaysCsv: String,
    val recurrenceIntervalDays: Int,
    val recurrenceEndEpochDay: Long?,
    val flexibility: String,
    val alarmEnabled: Boolean,
    val alarmSoundUri: String?,
    val alarmSoundTitle: String,
    val vibrate: Boolean,
    val snoozeMinutes: Int,
    val reminderMinutesBefore: Int,
    val isActive: Boolean,
    val createdAtMillis: Long
)

@Entity(
    tableName = "completion_records",
    indices = [Index(value = ["activityId", "epochDay"], unique = true)]
)
data class CompletionRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val activityId: Long,
    val epochDay: Long,
    val completedAtMillis: Long
)

@Entity(tableName = "tasks")
data class TaskItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String,
    val categoryName: String,
    val colorArgb: Long,
    val priority: String,
    val dueEpochDay: Long?,
    val dueMinute: Int?,
    val reminderMinutesBefore: Int,
    val isCompleted: Boolean,
    val completedAtMillis: Long?,
    val createdAtMillis: Long
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["taskId"])]
)
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val title: String,
    val isCompleted: Boolean,
    val sortOrder: Int
)

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val colorArgb: Long,
    val isDefault: Boolean
)

fun RoutineActivityEntity.toDomain(): RoutineActivity {
    val parsedType = runCatching { RecurrenceType.valueOf(recurrenceType) }.getOrDefault(RecurrenceType.ONCE)
    val days = recurrenceDaysCsv
        .split(",")
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it in 1..7 }
        .toSet()
    val parsedFlex = runCatching { ScheduleFlexibility.valueOf(flexibility) }
        .getOrDefault(ScheduleFlexibility.FLEXIBLE)
    return RoutineActivity(
        id = id,
        title = title,
        description = description,
        notes = notes,
        categoryName = categoryName,
        colorArgb = colorArgb,
        startEpochDay = startEpochDay,
        startMinute = startMinute,
        endMinute = endMinute,
        recurrence = RecurrenceRule(
            type = parsedType,
            daysOfWeek = days,
            intervalDays = recurrenceIntervalDays.coerceAtLeast(1),
            endEpochDay = recurrenceEndEpochDay
        ),
        flexibility = parsedFlex,
        alarmEnabled = alarmEnabled,
        alarmSoundUri = alarmSoundUri,
        alarmSoundTitle = alarmSoundTitle,
        vibrate = vibrate,
        snoozeMinutes = snoozeMinutes,
        reminderMinutesBefore = reminderMinutesBefore,
        isActive = isActive,
        createdAtMillis = createdAtMillis
    )
}

fun RoutineActivity.toEntity(): RoutineActivityEntity = RoutineActivityEntity(
    id = id,
    title = title,
    description = description,
    notes = notes,
    categoryName = categoryName,
    colorArgb = colorArgb,
    startEpochDay = startEpochDay,
    startMinute = startMinute,
    endMinute = endMinute,
    recurrenceType = recurrence.type.name,
    recurrenceDaysCsv = recurrence.daysOfWeek.sorted().joinToString(","),
    recurrenceIntervalDays = recurrence.intervalDays.coerceAtLeast(1),
    recurrenceEndEpochDay = recurrence.endEpochDay,
    flexibility = flexibility.name,
    alarmEnabled = alarmEnabled,
    alarmSoundUri = alarmSoundUri,
    alarmSoundTitle = alarmSoundTitle,
    vibrate = vibrate,
    snoozeMinutes = snoozeMinutes,
    reminderMinutesBefore = reminderMinutesBefore,
    isActive = isActive,
    createdAtMillis = createdAtMillis
)

fun CompletionRecordEntity.toDomain(): CompletionRecord = CompletionRecord(
    id = id,
    activityId = activityId,
    epochDay = epochDay,
    completedAtMillis = completedAtMillis
)

fun TaskItemEntity.toDomain(subtasks: List<SubtaskEntity>): TaskItem {
    val parsedPriority = runCatching { TaskPriority.valueOf(priority) }.getOrDefault(TaskPriority.MEDIUM)
    return TaskItem(
        id = id,
        title = title,
        description = description,
        categoryName = categoryName,
        colorArgb = colorArgb,
        priority = parsedPriority,
        dueEpochDay = dueEpochDay,
        dueMinute = dueMinute,
        reminderMinutesBefore = reminderMinutesBefore,
        isCompleted = isCompleted,
        completedAtMillis = completedAtMillis,
        createdAtMillis = createdAtMillis,
        subtasks = subtasks.sortedBy { it.sortOrder }.map { it.toDomain() }
    )
}

fun TaskItem.toEntity(): TaskItemEntity = TaskItemEntity(
    id = id,
    title = title,
    description = description,
    categoryName = categoryName,
    colorArgb = colorArgb,
    priority = priority.name,
    dueEpochDay = dueEpochDay,
    dueMinute = dueMinute,
    reminderMinutesBefore = reminderMinutesBefore,
    isCompleted = isCompleted,
    completedAtMillis = completedAtMillis,
    createdAtMillis = createdAtMillis
)

fun SubtaskEntity.toDomain(): Subtask = Subtask(
    id = id,
    taskId = taskId,
    title = title,
    isCompleted = isCompleted,
    sortOrder = sortOrder
)

fun Subtask.toEntity(overrideTaskId: Long = taskId): SubtaskEntity = SubtaskEntity(
    id = id,
    taskId = overrideTaskId,
    title = title,
    isCompleted = isCompleted,
    sortOrder = sortOrder
)

fun CategoryEntity.toDomain(): ActivityCategory = ActivityCategory(
    id = id,
    name = name,
    colorArgb = colorArgb,
    isDefault = isDefault
)

fun ActivityCategory.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    colorArgb = colorArgb,
    isDefault = isDefault
)
