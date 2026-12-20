package com.example.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationHelper {

    const val CHANNEL_ALARMS = "cadence_alarms"
    const val CHANNEL_REMINDERS = "cadence_reminders"
    const val CHANNEL_SLEEP = "cadence_sleep"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val alarmChannel = NotificationChannel(
            CHANNEL_ALARMS,
            "Routine & Wake-Up Alarms",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "High-priority full-screen alarms for routines and wake-up schedules"
            setSound(null, null) // Sound played directly on USAGE_ALARM by AlarmRingingService
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Activity & Task Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Upcoming activity reminders and task deadline alerts"
            enableVibration(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val sleepChannel = NotificationChannel(
            CHANNEL_SLEEP,
            "Sleep & Wind-Down Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Evening bedtime preparation reminders"
            enableVibration(true)
        }

        manager.createNotificationChannels(listOf(alarmChannel, reminderChannel, sleepChannel))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            alarmManager?.canScheduleExactAlarms() ?: false
        } else {
            true
        }
    }

    fun buildAlarmNotification(
        context: Context,
        alarmId: Long,
        title: String,
        subtitle: String,
        snoozeMinutes: Int,
        soundUri: String?,
        vibrate: Boolean,
        isSleepWakeUp: Boolean
    ): Notification {
        ensureChannels(context)

        val fullScreenIntent = Intent(context, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmContracts.EXTRA_ITEM_ID, alarmId)
            putExtra(AlarmContracts.EXTRA_TITLE, title)
            putExtra(AlarmContracts.EXTRA_SUBTITLE, subtitle)
            putExtra(AlarmContracts.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(AlarmContracts.EXTRA_SOUND_URI, soundUri)
            putExtra(AlarmContracts.EXTRA_VIBRATE, vibrate)
            putExtra(AlarmContracts.EXTRA_IS_SLEEP, isSleepWakeUp)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            (alarmId.toInt() and 0xFFFF) + 70000,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmContracts.ACTION_SNOOZE_ALARM
            putExtra(AlarmContracts.EXTRA_ITEM_ID, alarmId)
            putExtra(AlarmContracts.EXTRA_TITLE, title)
            putExtra(AlarmContracts.EXTRA_SUBTITLE, subtitle)
            putExtra(AlarmContracts.EXTRA_SNOOZE_MINUTES, snoozeMinutes)
            putExtra(AlarmContracts.EXTRA_SOUND_URI, soundUri)
            putExtra(AlarmContracts.EXTRA_VIBRATE, vibrate)
            putExtra(AlarmContracts.EXTRA_IS_SLEEP, isSleepWakeUp)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context,
            (alarmId.toInt() and 0xFFFF) + 80000,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmContracts.ACTION_DISMISS_ALARM
            putExtra(AlarmContracts.EXTRA_ITEM_ID, alarmId)
        }
        val dismissPending = PendingIntent.getBroadcast(
            context,
            (alarmId.toInt() and 0xFFFF) + 90000,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_ALARMS)
            .setSmallIcon(R.drawable.ic_notification_cadence)
            .setContentTitle(title)
            .setContentText(subtitle)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .addAction(0, "Snooze ${snoozeMinutes}m", snoozePending)
            .addAction(0, "Dismiss", dismissPending)
            .build()
    }

    fun showReminderNotification(
        context: Context,
        notificationId: Int,
        channelId: String,
        title: String,
        body: String,
        itemId: Long,
        isTask: Boolean,
        epochDay: Long
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPending = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completeIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmContracts.ACTION_COMPLETE_FROM_NOTIFICATION
            putExtra(AlarmContracts.EXTRA_ITEM_ID, itemId)
            putExtra(AlarmContracts.EXTRA_IS_TASK, isTask)
            putExtra(AlarmContracts.EXTRA_EPOCH_DAY, epochDay)
            putExtra(AlarmContracts.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val completePending = PendingIntent.getBroadcast(
            context,
            notificationId + 500_000,
            completeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_cadence)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)

        if (itemId > 0L) {
            builder.addAction(0, "Mark Done", completePending)
        }

        try {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        } catch (_: SecurityException) {
            // Permission revoked mid-flight; ignore safely
        }
    }

    fun cancelNotification(context: Context, notificationId: Int) {
        NotificationManagerCompat.from(context).cancel(notificationId)
    }
}
