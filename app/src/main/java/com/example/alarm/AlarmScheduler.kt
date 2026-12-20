package com.example.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.MainActivity
import com.example.data.local.CadenceDatabase
import com.example.data.local.CadencePreferences
import com.example.data.local.toDomain
import com.example.domain.model.RoutineActivity
import com.example.domain.model.SleepSchedule
import com.example.domain.model.TaskItem
import com.example.domain.scheduler.RecurrenceEngine
import com.example.domain.time.DateTimeUtils
import java.util.TimeZone

object AlarmContracts {
    const val ACTION_TRIGGER_ALARM = "com.example.cadence.ACTION_TRIGGER_ALARM"
    const val ACTION_TRIGGER_REMINDER = "com.example.cadence.ACTION_TRIGGER_REMINDER"
    const val ACTION_SNOOZE_ALARM = "com.example.cadence.ACTION_SNOOZE_ALARM"
    const val ACTION_DISMISS_ALARM = "com.example.cadence.ACTION_DISMISS_ALARM"
    const val ACTION_STOP_ALARM_SERVICE = "com.example.cadence.ACTION_STOP_ALARM_SERVICE"
    const val ACTION_COMPLETE_FROM_NOTIFICATION = "com.example.cadence.ACTION_COMPLETE_FROM_NOTIFICATION"

    const val EXTRA_ITEM_ID = "extra_item_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_SUBTITLE = "extra_subtitle"
    const val EXTRA_SNOOZE_MINUTES = "extra_snooze_minutes"
    const val EXTRA_SOUND_URI = "extra_sound_uri"
    const val EXTRA_VIBRATE = "extra_vibrate"
    const val EXTRA_IS_SLEEP = "extra_is_sleep"
    const val EXTRA_IS_TASK = "extra_is_task"
    const val EXTRA_EPOCH_DAY = "extra_epoch_day"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_CHANNEL_ID = "extra_channel_id"

    const val ALARM_FOREGROUND_NOTIFICATION_ID = 9001
    const val SLEEP_WAKE_ALARM_ID = -1001L
    const val SLEEP_BEDTIME_REMINDER_ID = -1002L
}

interface AlarmScheduler {
    fun scheduleActivity(activity: RoutineActivity, nowMillis: Long = System.currentTimeMillis(), timeZone: TimeZone = TimeZone.getDefault())
    fun cancelActivity(activityId: Long)
    fun scheduleTaskReminder(task: TaskItem, nowMillis: Long = System.currentTimeMillis(), timeZone: TimeZone = TimeZone.getDefault())
    fun cancelTaskReminder(taskId: Long)
    fun scheduleSleep(schedule: SleepSchedule, notificationsEnabled: Boolean, nowMillis: Long = System.currentTimeMillis(), timeZone: TimeZone = TimeZone.getDefault())
    fun cancelSleep()
    fun scheduleSnooze(
        itemId: Long,
        title: String,
        subtitle: String,
        snoozeMinutes: Int,
        soundUri: String?,
        vibrate: Boolean,
        isSleep: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    )
    suspend fun rescheduleAll(nowMillis: Long = System.currentTimeMillis(), timeZone: TimeZone = TimeZone.getDefault())
}

class AndroidAlarmScheduler(
    private val context: Context,
    private val database: CadenceDatabase,
    private val preferences: CadencePreferences
) : AlarmScheduler {

    private val alarmManager: AlarmManager?
        get() = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    override fun scheduleActivity(activity: RoutineActivity, nowMillis: Long, timeZone: TimeZone) {
        cancelActivity(activity.id)
        if (!activity.isActive || activity.id <= 0L) return

        if (activity.alarmEnabled) {
            val triggerMillis = RecurrenceEngine.nextTriggerMillis(
                activity = activity,
                afterMillis = nowMillis,
                timeZone = timeZone,
                offsetMinutesBefore = 0
            )
            if (triggerMillis != null) {
                val intent = Intent(context, AlarmReceiver::class.java).apply {
                    action = AlarmContracts.ACTION_TRIGGER_ALARM
                    putExtra(AlarmContracts.EXTRA_ITEM_ID, activity.id)
                    putExtra(AlarmContracts.EXTRA_TITLE, activity.title)
                    putExtra(AlarmContracts.EXTRA_SUBTITLE, "${activity.categoryName} • Routine Alarm")
                    putExtra(AlarmContracts.EXTRA_SNOOZE_MINUTES, activity.snoozeMinutes)
                    putExtra(AlarmContracts.EXTRA_SOUND_URI, activity.alarmSoundUri)
                    putExtra(AlarmContracts.EXTRA_VIBRATE, activity.vibrate)
                    putExtra(AlarmContracts.EXTRA_IS_SLEEP, false)
                }
                scheduleExactOrFallback(
                    requestCode = activityAlarmRequestCode(activity.id),
                    triggerAtMillis = triggerMillis,
                    intent = intent,
                    isAlarmClock = true
                )
            }
        }

        if (activity.reminderMinutesBefore > 0) {
            val reminderMillis = RecurrenceEngine.nextTriggerMillis(
                activity = activity,
                afterMillis = nowMillis,
                timeZone = timeZone,
                offsetMinutesBefore = activity.reminderMinutesBefore
            )
            if (reminderMillis != null) {
                val targetDay = DateTimeUtils.todayEpochDay(
                    reminderMillis + activity.reminderMinutesBefore * 60_000L,
                    timeZone
                )
                val intent = Intent(context, AlarmReceiver::class.java).apply {
                    action = AlarmContracts.ACTION_TRIGGER_REMINDER
                    putExtra(AlarmContracts.EXTRA_ITEM_ID, activity.id)
                    putExtra(AlarmContracts.EXTRA_TITLE, "Upcoming: ${activity.title}")
                    putExtra(
                        AlarmContracts.EXTRA_SUBTITLE,
                        "Starts in ${activity.reminderMinutesBefore} min • ${activity.categoryName}"
                    )
                    putExtra(AlarmContracts.EXTRA_IS_TASK, false)
                    putExtra(AlarmContracts.EXTRA_EPOCH_DAY, targetDay)
                    putExtra(AlarmContracts.EXTRA_CHANNEL_ID, NotificationHelper.CHANNEL_REMINDERS)
                }
                scheduleExactOrFallback(
                    requestCode = activityReminderRequestCode(activity.id),
                    triggerAtMillis = reminderMillis,
                    intent = intent,
                    isAlarmClock = false
                )
            }
        }
    }

    override fun cancelActivity(activityId: Long) {
        cancelRequest(activityAlarmRequestCode(activityId), AlarmContracts.ACTION_TRIGGER_ALARM)
        cancelRequest(activityReminderRequestCode(activityId), AlarmContracts.ACTION_TRIGGER_REMINDER)
    }

    override fun scheduleTaskReminder(task: TaskItem, nowMillis: Long, timeZone: TimeZone) {
        cancelTaskReminder(task.id)
        if (task.isCompleted || task.id <= 0L || task.dueEpochDay == null || task.reminderMinutesBefore <= 0) return

        val dueMinute = task.dueMinute ?: (18 * 60)
        val dueMillis = DateTimeUtils.epochMillisAt(task.dueEpochDay, dueMinute, timeZone)
        val triggerMillis = dueMillis - task.reminderMinutesBefore * 60_000L
        if (triggerMillis <= nowMillis) return

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmContracts.ACTION_TRIGGER_REMINDER
            putExtra(AlarmContracts.EXTRA_ITEM_ID, task.id)
            putExtra(AlarmContracts.EXTRA_TITLE, "Task due soon: ${task.title}")
            putExtra(
                AlarmContracts.EXTRA_SUBTITLE,
                "${task.priority.label} priority • ${task.categoryName}"
            )
            putExtra(AlarmContracts.EXTRA_IS_TASK, true)
            putExtra(AlarmContracts.EXTRA_EPOCH_DAY, task.dueEpochDay)
            putExtra(AlarmContracts.EXTRA_CHANNEL_ID, NotificationHelper.CHANNEL_REMINDERS)
        }
        scheduleExactOrFallback(
            requestCode = taskReminderRequestCode(task.id),
            triggerAtMillis = triggerMillis,
            intent = intent,
            isAlarmClock = false
        )
    }

    override fun cancelTaskReminder(taskId: Long) {
        cancelRequest(taskReminderRequestCode(taskId), AlarmContracts.ACTION_TRIGGER_REMINDER)
    }

    override fun scheduleSleep(
        schedule: SleepSchedule,
        notificationsEnabled: Boolean,
        nowMillis: Long,
        timeZone: TimeZone
    ) {
        cancelSleep()
        if (!schedule.enabled) return

        val today = DateTimeUtils.todayEpochDay(nowMillis, timeZone)

        if (schedule.wakeUpAlarmEnabled) {
            val todayWake = DateTimeUtils.epochMillisAt(today, schedule.wakeUpMinute, timeZone)
            val triggerWake = if (todayWake > nowMillis) {
                todayWake
            } else {
                DateTimeUtils.epochMillisAt(today + 1L, schedule.wakeUpMinute, timeZone)
            }
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmContracts.ACTION_TRIGGER_ALARM
                putExtra(AlarmContracts.EXTRA_ITEM_ID, AlarmContracts.SLEEP_WAKE_ALARM_ID)
                putExtra(AlarmContracts.EXTRA_TITLE, "Wake Up")
                putExtra(AlarmContracts.EXTRA_SUBTITLE, "Good morning • Planned sleep complete")
                putExtra(AlarmContracts.EXTRA_SNOOZE_MINUTES, schedule.snoozeMinutes)
                putExtra(AlarmContracts.EXTRA_SOUND_URI, schedule.alarmSoundUri)
                putExtra(AlarmContracts.EXTRA_VIBRATE, schedule.vibrate)
                putExtra(AlarmContracts.EXTRA_IS_SLEEP, true)
            }
            scheduleExactOrFallback(
                requestCode = SLEEP_WAKE_REQUEST_CODE,
                triggerAtMillis = triggerWake,
                intent = intent,
                isAlarmClock = true
            )
        }

        if (notificationsEnabled && schedule.bedtimeReminderMinutesBefore > 0) {
            val todayBedReminder = DateTimeUtils.epochMillisAt(today, schedule.bedtimeMinute, timeZone) -
                schedule.bedtimeReminderMinutesBefore * 60_000L
            val triggerBed = if (todayBedReminder > nowMillis) {
                todayBedReminder
            } else {
                DateTimeUtils.epochMillisAt(today + 1L, schedule.bedtimeMinute, timeZone) -
                    schedule.bedtimeReminderMinutesBefore * 60_000L
            }
            val intent = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmContracts.ACTION_TRIGGER_REMINDER
                putExtra(AlarmContracts.EXTRA_ITEM_ID, AlarmContracts.SLEEP_BEDTIME_REMINDER_ID)
                putExtra(AlarmContracts.EXTRA_TITLE, "Bedtime wind-down")
                putExtra(
                    AlarmContracts.EXTRA_SUBTITLE,
                    "Preferred bedtime in ${schedule.bedtimeReminderMinutesBefore} min"
                )
                putExtra(AlarmContracts.EXTRA_IS_TASK, false)
                putExtra(AlarmContracts.EXTRA_CHANNEL_ID, NotificationHelper.CHANNEL_SLEEP)
            }
            scheduleExactOrFallback(
                requestCode = SLEEP_BED_REQUEST_CODE,
                triggerAtMillis = triggerBed,
                intent = intent,
                isAlarmClock = false
            )
        }
    }

    override fun cancelSleep() {
        cancelRequest(SLEEP_WAKE_REQUEST_CODE, AlarmContracts.ACTION_TRIGGER_ALARM)
        cancelRequest(SLEEP_BED_REQUEST_CODE, AlarmContracts.ACTION_TRIGGER_REMINDER)
    }

    override fun scheduleSnooze(
        itemId: Long,
        title: String,
        subtitle: String,
        snoozeMinutes: Int,
        soundUri: String?,
        vibrate: Boolean,
        isSleep: Boolean,
        nowMillis: Long
    ) {
        val triggerAt = nowMillis + snoozeMinutes.coerceIn(1, 60) * 60_000L
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmContracts.ACTION_TRIGGER_ALARM
            putExtra(AlarmContracts.EXTRA_ITEM_ID, itemId)
            putExtra(AlarmContracts.EXTRA_TITLE, title)
            putExtra(AlarmContracts.EXTRA_SUBTITLE, "Snoozed • $subtitle")
            putExtra(AlarmContracts.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(AlarmContracts.EXTRA_SOUND_URI, soundUri)
            putExtra(AlarmContracts.EXTRA_VIBRATE, vibrate)
            putExtra(AlarmContracts.EXTRA_IS_SLEEP, isSleep)
        }
        scheduleExactOrFallback(
            requestCode = snoozeRequestCode(itemId),
            triggerAtMillis = triggerAt,
            intent = intent,
            isAlarmClock = true
        )
    }

    override suspend fun rescheduleAll(nowMillis: Long, timeZone: TimeZone) {
        val prefs = preferences.getSnapshot()
        val activities = database.routineDao().getAllActivitiesOnce().map { it.toDomain() }
        val tasks = database.taskDao().getTasksWithSubtasksOnce().map { it.task.toDomain(it.subtasks) }

        activities.forEach { activity ->
            if (prefs.notificationsEnabled || activity.alarmEnabled) {
                scheduleActivity(activity, nowMillis, timeZone)
            } else {
                cancelActivity(activity.id)
            }
        }
        tasks.forEach { task ->
            if (prefs.notificationsEnabled) {
                scheduleTaskReminder(task, nowMillis, timeZone)
            } else {
                cancelTaskReminder(task.id)
            }
        }
        scheduleSleep(prefs.sleepSchedule, prefs.notificationsEnabled, nowMillis, timeZone)
    }

    private fun scheduleExactOrFallback(
        requestCode: Int,
        triggerAtMillis: Long,
        intent: Intent,
        isAlarmClock: Boolean
    ) {
        val manager = alarmManager ?: return
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val canExact = NotificationHelper.canScheduleExactAlarms(context)
        try {
            if (isAlarmClock && canExact) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    requestCode + 10_000_000,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                manager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                    pending
                )
            } else if (canExact) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
                } else {
                    manager.setExact(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
                } else {
                    manager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
                }
            }
        } catch (_: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            } else {
                manager.set(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
            }
        }
    }

    private fun cancelRequest(requestCode: Int, action: String) {
        val manager = alarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java).apply { this.action = action }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pending != null) {
            manager.cancel(pending)
            pending.cancel()
        }
    }

    companion object {
        private const val SLEEP_WAKE_REQUEST_CODE = 4_000_001
        private const val SLEEP_BED_REQUEST_CODE = 4_000_002

        fun activityAlarmRequestCode(activityId: Long): Int = 1_000_000 + (activityId.toInt() and 0xFFFFF)
        fun activityReminderRequestCode(activityId: Long): Int = 2_000_000 + (activityId.toInt() and 0xFFFFF)
        fun taskReminderRequestCode(taskId: Long): Int = 3_000_000 + (taskId.toInt() and 0xFFFFF)
        fun snoozeRequestCode(itemId: Long): Int = 5_000_000 + ((itemId.toInt() and 0xFFFFF))
    }
}
