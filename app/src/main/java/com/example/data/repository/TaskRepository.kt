package com.example.data.repository

import androidx.room.withTransaction
import com.example.alarm.AlarmScheduler
import com.example.data.local.CadenceDatabase
import com.example.data.local.CadencePreferences
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.domain.model.Subtask
import com.example.domain.model.TaskItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class TaskRepository(
    private val database: CadenceDatabase,
    private val preferences: CadencePreferences,
    private val alarmScheduler: AlarmScheduler
) {
    private val taskDao = database.taskDao()

    val tasksFlow: Flow<List<TaskItem>> = taskDao.observeTasksWithSubtasks().map { rows ->
        rows.map { it.task.toDomain(it.subtasks) }
    }

    suspend fun saveTask(task: TaskItem): Long = withContext(Dispatchers.IO) {
        val taskId = database.withTransaction {
            val id = if (task.id == 0L) {
                taskDao.insertTask(task.toEntity())
            } else {
                taskDao.updateTask(task.toEntity())
                taskDao.deleteSubtasksForTask(task.id)
                task.id
            }
            if (task.subtasks.isNotEmpty()) {
                val subtaskEntities = task.subtasks.mapIndexed { idx, sub ->
                    Subtask(
                        id = 0L,
                        taskId = id,
                        title = sub.title.trim(),
                        isCompleted = sub.isCompleted,
                        sortOrder = idx
                    ).toEntity(overrideTaskId = id)
                }
                taskDao.insertSubtasks(subtaskEntities)
            }
            id
        }

        val saved = task.copy(id = taskId)
        val prefs = preferences.getSnapshot()
        if (prefs.notificationsEnabled && !saved.isCompleted) {
            alarmScheduler.scheduleTaskReminder(saved)
        } else {
            alarmScheduler.cancelTaskReminder(taskId)
        }
        taskId
    }

    suspend fun toggleTaskCompleted(task: TaskItem) = withContext(Dispatchers.IO) {
        val nowCompleted = !task.isCompleted
        val updated = task.copy(
            isCompleted = nowCompleted,
            completedAtMillis = if (nowCompleted) System.currentTimeMillis() else null
        )
        taskDao.updateTask(updated.toEntity())
        if (nowCompleted) {
            alarmScheduler.cancelTaskReminder(task.id)
        } else {
            val prefs = preferences.getSnapshot()
            if (prefs.notificationsEnabled) {
                alarmScheduler.scheduleTaskReminder(updated)
            }
        }
    }

    suspend fun toggleSubtaskCompleted(subtaskId: Long, completed: Boolean) = withContext(Dispatchers.IO) {
        taskDao.setSubtaskCompleted(subtaskId, completed)
    }

    suspend fun deleteTask(taskId: Long) = withContext(Dispatchers.IO) {
        alarmScheduler.cancelTaskReminder(taskId)
        taskDao.deleteTaskById(taskId)
    }
}
