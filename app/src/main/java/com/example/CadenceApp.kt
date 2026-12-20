package com.example

import android.app.Application
import com.example.alarm.AlarmScheduler
import com.example.alarm.AndroidAlarmScheduler
import com.example.alarm.NotificationHelper
import com.example.data.local.CadenceDatabase
import com.example.data.local.CadencePreferences
import com.example.data.repository.BackupRepository
import com.example.data.repository.RoutineRepository
import com.example.data.repository.TaskRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class CadenceApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: CadenceDatabase by lazy { CadenceDatabase.getInstance(this) }
    val preferences: CadencePreferences by lazy { CadencePreferences(this) }
    val alarmScheduler: AlarmScheduler by lazy {
        AndroidAlarmScheduler(this, database, preferences)
    }
    val routineRepository: RoutineRepository by lazy {
        RoutineRepository(database, preferences, alarmScheduler)
    }
    val taskRepository: TaskRepository by lazy {
        TaskRepository(database, preferences, alarmScheduler)
    }
    val backupRepository: BackupRepository by lazy {
        BackupRepository(this, database, preferences, alarmScheduler)
    }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannels(this)
        appScope.launch {
            CadenceDatabase.seedDefaultCategories(database.categoryDao())
            alarmScheduler.rescheduleAll()
        }
    }
}
