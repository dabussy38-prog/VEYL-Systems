package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.alarm.AlarmScheduler
import com.example.data.local.CadenceDatabase
import com.example.data.local.CadencePreferences
import com.example.data.local.CategoryEntity
import com.example.data.local.CompletionRecordEntity
import com.example.data.local.RoutineActivityEntity
import com.example.data.local.SubtaskEntity
import com.example.data.local.TaskItemEntity
import com.example.domain.model.SleepSchedule
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class BackupRepository(
    private val context: Context,
    private val database: CadenceDatabase,
    private val preferences: CadencePreferences,
    private val alarmScheduler: AlarmScheduler
) {
    private val localSnapshotFile: File
        get() = File(context.filesDir, "cadence_local_backup.json")

    fun hasLocalSnapshot(): Boolean = localSnapshotFile.exists()

    fun localSnapshotLastModified(): Long? =
        if (localSnapshotFile.exists()) localSnapshotFile.lastModified() else null

    suspend fun exportJsonString(): String = withContext(Dispatchers.IO) {
        val prefs = preferences.getSnapshot()
        val activities = database.routineDao().getAllActivitiesOnce()
        val completions = database.completionDao().getAllCompletionsOnce()
        val tasksWithSubs = database.taskDao().getTasksWithSubtasksOnce()
        val categories = database.categoryDao().getCategoriesOnce()

        val root = JSONObject()
        root.put("schemaVersion", 1)
        root.put("exportedAtMillis", System.currentTimeMillis())

        val prefsObj = JSONObject().apply {
            put("themeMode", prefs.themeMode.name)
            put("use24HourTime", prefs.use24HourTime)
            put("onboardingCompleted", prefs.onboardingCompleted)
            put("dailyGoalCount", prefs.dailyGoalCount)
            put("weeklyGoalCount", prefs.weeklyGoalCount)
            put("defaultReminderMinutes", prefs.defaultReminderMinutes)
            put("defaultSnoozeMinutes", prefs.defaultSnoozeMinutes)
            put("notificationsEnabled", prefs.notificationsEnabled)
            put("vibrateByDefault", prefs.vibrateByDefault)
            put("sleep", JSONObject().apply {
                val s = prefs.sleepSchedule
                put("enabled", s.enabled)
                put("bedtimeMinute", s.bedtimeMinute)
                put("wakeUpMinute", s.wakeUpMinute)
                put("bedtimeReminderMinutesBefore", s.bedtimeReminderMinutesBefore)
                put("wakeUpAlarmEnabled", s.wakeUpAlarmEnabled)
                put("vibrate", s.vibrate)
                put("snoozeMinutes", s.snoozeMinutes)
                put("alarmSoundUri", s.alarmSoundUri ?: JSONObject.NULL)
                put("alarmSoundTitle", s.alarmSoundTitle)
            })
        }
        root.put("preferences", prefsObj)

        val catArray = JSONArray()
        categories.forEach { cat ->
            catArray.put(JSONObject().apply {
                put("name", cat.name)
                put("colorArgb", cat.colorArgb)
                put("isDefault", cat.isDefault)
            })
        }
        root.put("categories", catArray)

        val actArray = JSONArray()
        activities.forEach { act ->
            actArray.put(JSONObject().apply {
                put("id", act.id)
                put("title", act.title)
                put("description", act.description)
                put("notes", act.notes)
                put("categoryName", act.categoryName)
                put("colorArgb", act.colorArgb)
                put("startEpochDay", act.startEpochDay)
                put("startMinute", act.startMinute)
                put("endMinute", act.endMinute)
                put("recurrenceType", act.recurrenceType)
                put("recurrenceDaysCsv", act.recurrenceDaysCsv)
                put("recurrenceIntervalDays", act.recurrenceIntervalDays)
                put("recurrenceEndEpochDay", act.recurrenceEndEpochDay ?: JSONObject.NULL)
                put("flexibility", act.flexibility)
                put("alarmEnabled", act.alarmEnabled)
                put("alarmSoundUri", act.alarmSoundUri ?: JSONObject.NULL)
                put("alarmSoundTitle", act.alarmSoundTitle)
                put("vibrate", act.vibrate)
                put("snoozeMinutes", act.snoozeMinutes)
                put("reminderMinutesBefore", act.reminderMinutesBefore)
                put("isActive", act.isActive)
                put("createdAtMillis", act.createdAtMillis)
            })
        }
        root.put("activities", actArray)

        val compArray = JSONArray()
        completions.forEach { comp ->
            compArray.put(JSONObject().apply {
                put("activityId", comp.activityId)
                put("epochDay", comp.epochDay)
                put("completedAtMillis", comp.completedAtMillis)
            })
        }
        root.put("completions", compArray)

        val taskArray = JSONArray()
        tasksWithSubs.forEach { row ->
            val t = row.task
            val subArray = JSONArray()
            row.subtasks.sortedBy { it.sortOrder }.forEach { sub ->
                subArray.put(JSONObject().apply {
                    put("title", sub.title)
                    put("isCompleted", sub.isCompleted)
                    put("sortOrder", sub.sortOrder)
                })
            }
            taskArray.put(JSONObject().apply {
                put("title", t.title)
                put("description", t.description)
                put("categoryName", t.categoryName)
                put("colorArgb", t.colorArgb)
                put("priority", t.priority)
                put("dueEpochDay", t.dueEpochDay ?: JSONObject.NULL)
                put("dueMinute", t.dueMinute ?: JSONObject.NULL)
                put("reminderMinutesBefore", t.reminderMinutesBefore)
                put("isCompleted", t.isCompleted)
                put("completedAtMillis", t.completedAtMillis ?: JSONObject.NULL)
                put("createdAtMillis", t.createdAtMillis)
                put("subtasks", subArray)
            })
        }
        root.put("tasks", taskArray)

        root.toString(2)
    }

    suspend fun importJsonString(rawJson: String): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val root = JSONObject(rawJson)
            require(root.optInt("schemaVersion", 0) >= 1) { "Unsupported backup file format" }

            // Cancel existing alarms before replacing database contents
            database.routineDao().getAllActivitiesOnce().forEach { alarmScheduler.cancelActivity(it.id) }
            database.taskDao().getTasksWithSubtasksOnce().forEach { alarmScheduler.cancelTaskReminder(it.task.id) }
            alarmScheduler.cancelSleep()

            val actArray = root.optJSONArray("activities") ?: JSONArray()
            val compArray = root.optJSONArray("completions") ?: JSONArray()
            val taskArray = root.optJSONArray("tasks") ?: JSONArray()
            val catArray = root.optJSONArray("categories") ?: JSONArray()

            database.withTransaction {
                database.completionDao().deleteAllCompletions()
                database.routineDao().deleteAllActivities()
                database.taskDao().deleteAllTasks()
                database.categoryDao().deleteAllCustomCategories()
                CadenceDatabase.seedDefaultCategories(database.categoryDao())

                for (i in 0 until catArray.length()) {
                    val obj = catArray.getJSONObject(i)
                    if (!obj.optBoolean("isDefault", false)) {
                        database.categoryDao().insertCategory(
                            CategoryEntity(
                                name = obj.getString("name"),
                                colorArgb = obj.getLong("colorArgb"),
                                isDefault = false
                            )
                        )
                    }
                }

                val idRemap = mutableMapOf<Long, Long>()
                for (i in 0 until actArray.length()) {
                    val obj = actArray.getJSONObject(i)
                    val oldId = obj.optLong("id", 0L)
                    val entity = RoutineActivityEntity(
                        id = 0L,
                        title = obj.getString("title"),
                        description = obj.optString("description", ""),
                        notes = obj.optString("notes", ""),
                        categoryName = obj.optString("categoryName", "Focus"),
                        colorArgb = obj.optLong("colorArgb", 0xFF8B5CF6),
                        startEpochDay = obj.getLong("startEpochDay"),
                        startMinute = obj.getInt("startMinute"),
                        endMinute = obj.getInt("endMinute"),
                        recurrenceType = obj.optString("recurrenceType", "ONCE"),
                        recurrenceDaysCsv = obj.optString("recurrenceDaysCsv", ""),
                        recurrenceIntervalDays = obj.optInt("recurrenceIntervalDays", 1),
                        recurrenceEndEpochDay = if (obj.isNull("recurrenceEndEpochDay")) null else obj.getLong("recurrenceEndEpochDay"),
                        flexibility = obj.optString("flexibility", "FLEXIBLE"),
                        alarmEnabled = obj.optBoolean("alarmEnabled", false),
                        alarmSoundUri = if (obj.isNull("alarmSoundUri")) null else obj.getString("alarmSoundUri"),
                        alarmSoundTitle = obj.optString("alarmSoundTitle", "Default Alarm"),
                        vibrate = obj.optBoolean("vibrate", true),
                        snoozeMinutes = obj.optInt("snoozeMinutes", 10),
                        reminderMinutesBefore = obj.optInt("reminderMinutesBefore", 10),
                        isActive = obj.optBoolean("isActive", true),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                    val newId = database.routineDao().insertActivity(entity)
                    if (oldId != 0L) idRemap[oldId] = newId
                }

                for (i in 0 until compArray.length()) {
                    val obj = compArray.getJSONObject(i)
                    val oldActId = obj.getLong("activityId")
                    val mappedId = idRemap[oldActId] ?: continue
                    database.completionDao().insertCompletion(
                        CompletionRecordEntity(
                            activityId = mappedId,
                            epochDay = obj.getLong("epochDay"),
                            completedAtMillis = obj.optLong("completedAtMillis", System.currentTimeMillis())
                        )
                    )
                }

                for (i in 0 until taskArray.length()) {
                    val obj = taskArray.getJSONObject(i)
                    val taskEntity = TaskItemEntity(
                        id = 0L,
                        title = obj.getString("title"),
                        description = obj.optString("description", ""),
                        categoryName = obj.optString("categoryName", "Study"),
                        colorArgb = obj.optLong("colorArgb", 0xFF3B82F6),
                        priority = obj.optString("priority", "MEDIUM"),
                        dueEpochDay = if (obj.isNull("dueEpochDay")) null else obj.getLong("dueEpochDay"),
                        dueMinute = if (obj.isNull("dueMinute")) null else obj.getInt("dueMinute"),
                        reminderMinutesBefore = obj.optInt("reminderMinutesBefore", 0),
                        isCompleted = obj.optBoolean("isCompleted", false),
                        completedAtMillis = if (obj.isNull("completedAtMillis")) null else obj.getLong("completedAtMillis"),
                        createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
                    )
                    val newTaskId = database.taskDao().insertTask(taskEntity)
                    val subsArr = obj.optJSONArray("subtasks") ?: JSONArray()
                    val subEntities = mutableListOf<SubtaskEntity>()
                    for (j in 0 until subsArr.length()) {
                        val s = subsArr.getJSONObject(j)
                        subEntities.add(
                            SubtaskEntity(
                                id = 0L,
                                taskId = newTaskId,
                                title = s.getString("title"),
                                isCompleted = s.optBoolean("isCompleted", false),
                                sortOrder = s.optInt("sortOrder", j)
                            )
                        )
                    }
                    if (subEntities.isNotEmpty()) {
                        database.taskDao().insertSubtasks(subEntities)
                    }
                }
            }

            root.optJSONObject("preferences")?.let { p ->
                val sleepObj = p.optJSONObject("sleep")
                val sleep = if (sleepObj != null) {
                    SleepSchedule(
                        enabled = sleepObj.optBoolean("enabled", true),
                        bedtimeMinute = sleepObj.optInt("bedtimeMinute", 22 * 60 + 30),
                        wakeUpMinute = sleepObj.optInt("wakeUpMinute", 6 * 60 + 30),
                        bedtimeReminderMinutesBefore = sleepObj.optInt("bedtimeReminderMinutesBefore", 30),
                        wakeUpAlarmEnabled = sleepObj.optBoolean("wakeUpAlarmEnabled", false),
                        vibrate = sleepObj.optBoolean("vibrate", true),
                        snoozeMinutes = sleepObj.optInt("snoozeMinutes", 10),
                        alarmSoundUri = if (sleepObj.isNull("alarmSoundUri")) null else sleepObj.getString("alarmSoundUri"),
                        alarmSoundTitle = sleepObj.optString("alarmSoundTitle", "Default Alarm")
                    )
                } else {
                    SleepSchedule()
                }
                val theme = runCatching { ThemeMode.valueOf(p.optString("themeMode", "DARK")) }
                    .getOrDefault(ThemeMode.DARK)
                preferences.restoreFromPreferences(
                    UserPreferences(
                        themeMode = theme,
                        use24HourTime = p.optBoolean("use24HourTime", false),
                        onboardingCompleted = p.optBoolean("onboardingCompleted", true),
                        dailyGoalCount = p.optInt("dailyGoalCount", 4),
                        weeklyGoalCount = p.optInt("weeklyGoalCount", 20),
                        defaultReminderMinutes = p.optInt("defaultReminderMinutes", 10),
                        defaultSnoozeMinutes = p.optInt("defaultSnoozeMinutes", 10),
                        notificationsEnabled = p.optBoolean("notificationsEnabled", true),
                        vibrateByDefault = p.optBoolean("vibrateByDefault", true),
                        sleepSchedule = sleep
                    )
                )
            }

            alarmScheduler.rescheduleAll()
        }
    }

    suspend fun exportToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = exportJsonString()
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open destination file")
            Unit
        }
    }

    suspend fun importFromUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to read selected file")
            importJsonString(content).getOrThrow()
        }
    }

    suspend fun createLocalSnapshot(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = exportJsonString()
            localSnapshotFile.writeText(json, Charsets.UTF_8)
        }
    }

    suspend fun restoreLocalSnapshot(): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            require(localSnapshotFile.exists()) { "No local backup found" }
            val json = localSnapshotFile.readText(Charsets.UTF_8)
            importJsonString(json).getOrThrow()
        }
    }

    suspend fun resetAllData() = withContext(Dispatchers.IO) {
        database.routineDao().getAllActivitiesOnce().forEach { alarmScheduler.cancelActivity(it.id) }
        database.taskDao().getTasksWithSubtasksOnce().forEach { alarmScheduler.cancelTaskReminder(it.task.id) }
        alarmScheduler.cancelSleep()

        database.withTransaction {
            database.completionDao().deleteAllCompletions()
            database.routineDao().deleteAllActivities()
            database.taskDao().deleteAllTasks()
            database.categoryDao().deleteAllCustomCategories()
            CadenceDatabase.seedDefaultCategories(database.categoryDao())
        }
        preferences.resetAll()
    }
}
