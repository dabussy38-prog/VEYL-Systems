package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.example.CadenceApp
import com.example.data.local.CompletionRecordEntity
import com.example.data.local.toDomain
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as? CadenceApp ?: return
        val action = intent.action ?: return

        when (action) {
            AlarmContracts.ACTION_TRIGGER_ALARM -> {
                val itemId = intent.getLongExtra(AlarmContracts.EXTRA_ITEM_ID, 0L)
                val title = intent.getStringExtra(AlarmContracts.EXTRA_TITLE) ?: "Cadence Alarm"
                val subtitle = intent.getStringExtra(AlarmContracts.EXTRA_SUBTITLE) ?: "Scheduled alarm"
                val snoozeMinutes = intent.getIntExtra(AlarmContracts.EXTRA_SNOOZE_MINUTES, 10)
                val soundUri = intent.getStringExtra(AlarmContracts.EXTRA_SOUND_URI)
                val vibrate = intent.getBooleanExtra(AlarmContracts.EXTRA_VIBRATE, true)
                val isSleep = intent.getBooleanExtra(AlarmContracts.EXTRA_IS_SLEEP, false)

                val serviceIntent = Intent(context, AlarmRingingService::class.java).apply {
                    putExtra(AlarmContracts.EXTRA_ITEM_ID, itemId)
                    putExtra(AlarmContracts.EXTRA_TITLE, title)
                    putExtra(AlarmContracts.EXTRA_SUBTITLE, subtitle)
                    putExtra(AlarmContracts.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
                    putExtra(AlarmContracts.EXTRA_SOUND_URI, soundUri)
                    putExtra(AlarmContracts.EXTRA_VIBRATE, vibrate)
                    putExtra(AlarmContracts.EXTRA_IS_SLEEP, isSleep)
                }

                try {
                    ContextCompat.startForegroundService(context, serviceIntent)
                } catch (_: Exception) {
                    // Graceful fallback if foreground service start is restricted by OEM policy
                    val fallbackNotification = NotificationHelper.buildAlarmNotification(
                        context = context,
                        alarmId = itemId,
                        title = title,
                        subtitle = subtitle,
                        snoozeMinutes = snoozeMinutes,
                        soundUri = soundUri,
                        vibrate = vibrate,
                        isSleepWakeUp = isSleep
                    )
                    if (NotificationHelper.hasNotificationPermission(context)) {
                        try {
                            androidx.core.app.NotificationManagerCompat.from(context)
                                .notify(AlarmContracts.ALARM_FOREGROUND_NOTIFICATION_ID, fallbackNotification)
                        } catch (_: SecurityException) {
                        }
                    }
                }

                // Reschedule next occurrence for recurring routines or daily sleep wake-up
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        rescheduleNextAfterTrigger(app, itemId, isSleep)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }

            AlarmContracts.ACTION_TRIGGER_REMINDER -> {
                val itemId = intent.getLongExtra(AlarmContracts.EXTRA_ITEM_ID, 0L)
                val title = intent.getStringExtra(AlarmContracts.EXTRA_TITLE) ?: "Reminder"
                val body = intent.getStringExtra(AlarmContracts.EXTRA_SUBTITLE) ?: ""
                val isTask = intent.getBooleanExtra(AlarmContracts.EXTRA_IS_TASK, false)
                val epochDay = intent.getLongExtra(AlarmContracts.EXTRA_EPOCH_DAY, 0L)
                val channelId = intent.getStringExtra(AlarmContracts.EXTRA_CHANNEL_ID)
                    ?: NotificationHelper.CHANNEL_REMINDERS
                val notifId = ((itemId.toInt() and 0xFFFF) + if (isTask) 30000 else 10000)

                NotificationHelper.showReminderNotification(
                    context = context,
                    notificationId = notifId,
                    channelId = channelId,
                    title = title,
                    body = body,
                    itemId = itemId,
                    isTask = isTask,
                    epochDay = epochDay
                )

                if (!isTask) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            rescheduleNextAfterTrigger(
                                app = app,
                                itemId = itemId,
                                isSleep = itemId == AlarmContracts.SLEEP_BEDTIME_REMINDER_ID
                            )
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }

            AlarmContracts.ACTION_SNOOZE_ALARM -> {
                stopAlarmRinging(context)
                val itemId = intent.getLongExtra(AlarmContracts.EXTRA_ITEM_ID, 0L)
                val title = intent.getStringExtra(AlarmContracts.EXTRA_TITLE) ?: "Cadence Alarm"
                val subtitle = intent.getStringExtra(AlarmContracts.EXTRA_SUBTITLE) ?: "Snoozed alarm"
                val snoozeMinutes = intent.getIntExtra(AlarmContracts.EXTRA_SNOOZE_MINUTES, 10)
                val soundUri = intent.getStringExtra(AlarmContracts.EXTRA_SOUND_URI)
                val vibrate = intent.getBooleanExtra(AlarmContracts.EXTRA_VIBRATE, true)
                val isSleep = intent.getBooleanExtra(AlarmContracts.EXTRA_IS_SLEEP, false)

                app.alarmScheduler.scheduleSnooze(
                    itemId = itemId,
                    title = title,
                    subtitle = subtitle,
                    snoozeMinutes = snoozeMinutes,
                    soundUri = soundUri,
                    vibrate = vibrate,
                    isSleep = isSleep
                )
            }

            AlarmContracts.ACTION_DISMISS_ALARM -> {
                stopAlarmRinging(context)
            }

            AlarmContracts.ACTION_COMPLETE_FROM_NOTIFICATION -> {
                val itemId = intent.getLongExtra(AlarmContracts.EXTRA_ITEM_ID, 0L)
                val isTask = intent.getBooleanExtra(AlarmContracts.EXTRA_IS_TASK, false)
                val epochDay = intent.getLongExtra(AlarmContracts.EXTRA_EPOCH_DAY, 0L)
                val notifId = intent.getIntExtra(AlarmContracts.EXTRA_NOTIFICATION_ID, -1)
                if (notifId != -1) {
                    NotificationHelper.cancelNotification(context, notifId)
                }

                if (itemId > 0L) {
                    val pendingResult = goAsync()
                    CoroutineScope(Dispatchers.IO).launch {
                        try {
                            if (isTask) {
                                val existing = app.database.taskDao().getTaskById(itemId)
                                if (existing != null && !existing.task.isCompleted) {
                                    app.database.taskDao().updateTask(
                                        existing.task.copy(
                                            isCompleted = true,
                                            completedAtMillis = System.currentTimeMillis()
                                        )
                                    )
                                    app.alarmScheduler.cancelTaskReminder(itemId)
                                }
                            } else if (epochDay > 0L) {
                                app.database.completionDao().insertCompletion(
                                    CompletionRecordEntity(
                                        activityId = itemId,
                                        epochDay = epochDay,
                                        completedAtMillis = System.currentTimeMillis()
                                    )
                                )
                            }
                        } finally {
                            pendingResult.finish()
                        }
                    }
                }
            }
        }
    }

    private fun stopAlarmRinging(context: Context) {
        val stopIntent = Intent(context, AlarmRingingService::class.java).apply {
            action = AlarmContracts.ACTION_STOP_ALARM_SERVICE
        }
        runCatching { context.startService(stopIntent) }
        NotificationHelper.cancelNotification(context, AlarmContracts.ALARM_FOREGROUND_NOTIFICATION_ID)
    }

    private suspend fun rescheduleNextAfterTrigger(app: CadenceApp, itemId: Long, isSleep: Boolean) {
        val nowPlus = System.currentTimeMillis() + 2_000L
        if (isSleep) {
            val prefs = app.preferences.getSnapshot()
            app.alarmScheduler.scheduleSleep(prefs.sleepSchedule, prefs.notificationsEnabled, nowPlus)
        } else if (itemId > 0L) {
            val entity = app.database.routineDao().getActivityById(itemId) ?: return
            app.alarmScheduler.scheduleActivity(entity.toDomain(), nowPlus)
        }
    }
}
