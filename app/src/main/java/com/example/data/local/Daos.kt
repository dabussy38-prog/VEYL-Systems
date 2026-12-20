package com.example.data.local

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class TaskWithSubtasks(
    @Embedded val task: TaskItemEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "taskId"
    )
    val subtasks: List<SubtaskEntity>
)

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routine_activities ORDER BY startMinute ASC, id ASC")
    fun observeAllActivities(): Flow<List<RoutineActivityEntity>>

    @Query("SELECT * FROM routine_activities ORDER BY startMinute ASC, id ASC")
    suspend fun getAllActivitiesOnce(): List<RoutineActivityEntity>

    @Query("SELECT * FROM routine_activities WHERE id = :id LIMIT 1")
    suspend fun getActivityById(id: Long): RoutineActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(entity: RoutineActivityEntity): Long

    @Update
    suspend fun updateActivity(entity: RoutineActivityEntity)

    @Query("DELETE FROM routine_activities WHERE id = :id")
    suspend fun deleteActivityById(id: Long)

    @Query("DELETE FROM routine_activities")
    suspend fun deleteAllActivities()
}

@Dao
interface CompletionDao {
    @Query("SELECT * FROM completion_records ORDER BY epochDay DESC, completedAtMillis DESC")
    fun observeAllCompletions(): Flow<List<CompletionRecordEntity>>

    @Query("SELECT * FROM completion_records ORDER BY epochDay DESC, completedAtMillis DESC")
    suspend fun getAllCompletionsOnce(): List<CompletionRecordEntity>

    @Query("SELECT * FROM completion_records WHERE activityId = :activityId AND epochDay = :epochDay LIMIT 1")
    suspend fun getCompletion(activityId: Long, epochDay: Long): CompletionRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletion(entity: CompletionRecordEntity): Long

    @Query("DELETE FROM completion_records WHERE activityId = :activityId AND epochDay = :epochDay")
    suspend fun deleteCompletion(activityId: Long, epochDay: Long)

    @Query("DELETE FROM completion_records WHERE activityId = :activityId")
    suspend fun deleteCompletionsForActivity(activityId: Long)

    @Query("DELETE FROM completion_records")
    suspend fun deleteAllCompletions()
}

@Dao
interface TaskDao {
    @Transaction
    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, dueEpochDay ASC, dueMinute ASC, id DESC")
    fun observeTasksWithSubtasks(): Flow<List<TaskWithSubtasks>>

    @Transaction
    @Query("SELECT * FROM tasks ORDER BY id ASC")
    suspend fun getTasksWithSubtasksOnce(): List<TaskWithSubtasks>

    @Transaction
    @Query("SELECT * FROM tasks WHERE id = :taskId LIMIT 1")
    suspend fun getTaskById(taskId: Long): TaskWithSubtasks?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(entity: TaskItemEntity): Long

    @Update
    suspend fun updateTask(entity: TaskItemEntity)

    @Query("DELETE FROM tasks WHERE id = :taskId")
    suspend fun deleteTaskById(taskId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubtasks(subtasks: List<SubtaskEntity>)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteSubtasksForTask(taskId: Long)

    @Query("UPDATE subtasks SET isCompleted = :completed WHERE id = :subtaskId")
    suspend fun setSubtaskCompleted(subtaskId: Long, completed: Boolean)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY isDefault DESC, name ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY isDefault DESC, name ASC")
    suspend fun getCategoriesOnce(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity): Long

    @Query("DELETE FROM categories WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustomCategory(id: Long)

    @Query("DELETE FROM categories WHERE isDefault = 0")
    suspend fun deleteAllCustomCategories()
}
