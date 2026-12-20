package com.example.data.repository

import com.example.alarm.AlarmScheduler
import com.example.data.local.CadenceDatabase
import com.example.data.local.CadencePreferences
import com.example.data.local.CompletionRecordEntity
import com.example.data.local.toDomain
import com.example.data.local.toEntity
import com.example.domain.model.ActivityCategory
import com.example.domain.model.CompletionRecord
import com.example.domain.model.RoutineActivity
import com.example.domain.scheduler.FlexibleRescheduleMove
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class RoutineRepository(
    private val database: CadenceDatabase,
    private val preferences: CadencePreferences,
    private val alarmScheduler: AlarmScheduler
) {
    private val routineDao = database.routineDao()
    private val completionDao = database.completionDao()
    private val categoryDao = database.categoryDao()

    val activitiesFlow: Flow<List<RoutineActivity>> =
        routineDao.observeAllActivities().map { list -> list.map { it.toDomain() } }

    val completionsFlow: Flow<List<CompletionRecord>> =
        completionDao.observeAllCompletions().map { list -> list.map { it.toDomain() } }

    val categoriesFlow: Flow<List<ActivityCategory>> =
        categoryDao.observeCategories().map { list -> list.map { it.toDomain() } }

    suspend fun saveActivity(activity: RoutineActivity): Long = withContext(Dispatchers.IO) {
        val savedId = if (activity.id == 0L) {
            routineDao.insertActivity(activity.toEntity())
        } else {
            routineDao.updateActivity(activity.toEntity())
            activity.id
        }
        val saved = activity.copy(id = savedId)
        val prefs = preferences.getSnapshot()
        if (prefs.notificationsEnabled || saved.alarmEnabled) {
            alarmScheduler.scheduleActivity(saved)
        } else {
            alarmScheduler.cancelActivity(savedId)
        }
        savedId
    }

    suspend fun saveWithFlexibleAdjustments(
        primary: RoutineActivity,
        flexibleMoves: List<FlexibleRescheduleMove>
    ): Long = withContext(Dispatchers.IO) {
        val id = saveActivity(primary)
        for (move in flexibleMoves) {
            val updated = move.activity.copy(
                startMinute = move.suggestedStartMinute,
                endMinute = move.suggestedEndMinute
            )
            saveActivity(updated)
        }
        id
    }

    suspend fun duplicateActivity(activity: RoutineActivity): Long = withContext(Dispatchers.IO) {
        val copy = activity.copy(
            id = 0L,
            title = "${activity.title} (Copy)",
            createdAtMillis = System.currentTimeMillis()
        )
        saveActivity(copy)
    }

    suspend fun deleteActivity(activityId: Long) = withContext(Dispatchers.IO) {
        alarmScheduler.cancelActivity(activityId)
        completionDao.deleteCompletionsForActivity(activityId)
        routineDao.deleteActivityById(activityId)
    }

    suspend fun toggleCompletion(activityId: Long, epochDay: Long) = withContext(Dispatchers.IO) {
        val existing = completionDao.getCompletion(activityId, epochDay)
        if (existing != null) {
            completionDao.deleteCompletion(activityId, epochDay)
        } else {
            completionDao.insertCompletion(
                CompletionRecordEntity(
                    activityId = activityId,
                    epochDay = epochDay,
                    completedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun addCustomCategory(name: String, colorArgb: Long): Long = withContext(Dispatchers.IO) {
        val trimmed = name.trim()
        require(trimmed.isNotEmpty()) { "Category name cannot be blank" }
        categoryDao.insertCategory(
            ActivityCategory(name = trimmed, colorArgb = colorArgb, isDefault = false).toEntity()
        )
    }

    suspend fun deleteCustomCategory(categoryId: Long) = withContext(Dispatchers.IO) {
        categoryDao.deleteCustomCategory(categoryId)
    }
}
