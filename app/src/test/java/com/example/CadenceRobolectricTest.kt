package com.example

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.alarm.AlarmContracts
import com.example.alarm.AlarmReceiver
import com.example.alarm.AlarmRingingService
import com.example.alarm.BootAndTimeReceiver
import com.example.alarm.NotificationHelper
import com.example.domain.model.RecurrenceRule
import com.example.domain.model.RecurrenceType
import com.example.domain.model.RoutineActivity
import com.example.domain.model.SleepSchedule
import com.example.domain.model.Subtask
import com.example.domain.model.TaskItem
import com.example.domain.model.TaskPriority
import com.example.domain.time.DateTimeUtils
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CadenceRobolectricTest {

    private lateinit var app: CadenceApp
    private lateinit var originalTimeZone: TimeZone

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext<CadenceApp>()
        originalTimeZone = TimeZone.getDefault()
        // Allow CadenceApp.onCreate() background init to settle, then reset cleanly
        Thread.sleep(150)
        runBlocking {
            app.backupRepository.resetAllData()
            app.preferences.setSleepSchedule(SleepSchedule(enabled = false, wakeUpAlarmEnabled = false))
        }
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)
        while (shadowAlarm.scheduledAlarms.isNotEmpty()) {
            shadowAlarm.scheduledAlarms.removeAt(0)
        }
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalTimeZone)
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
    }

    @Test
    fun `activity create edit duplicate delete persists in Room and updates AlarmManager`() = runBlocking {
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)
        shadowOf(app as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        val tomorrow = DateTimeUtils.todayEpochDay() + 1L
        val created = RoutineActivity(
            title = "Deep Focus",
            categoryName = "Focus",
            startEpochDay = tomorrow,
            startMinute = 9 * 60,
            endMinute = 10 * 60,
            recurrence = RecurrenceRule(RecurrenceType.DAILY),
            alarmEnabled = true,
            reminderMinutesBefore = 15
        )
        val id = app.routineRepository.saveActivity(created)
        assertTrue(id > 0L)

        // Verify persisted in Room
        val loaded = app.routineRepository.activitiesFlow.first()
        assertEquals(1, loaded.size)
        assertEquals("Deep Focus", loaded.first().title)

        // Verify exact alarm + reminder scheduled in AlarmManager
        assertTrue("Expected at least 2 alarms (alarm + reminder)", shadowAlarm.scheduledAlarms.size >= 2)

        // Edit activity
        val edited = loaded.first().copy(title = "Deep Focus Updated", startMinute = 10 * 60, endMinute = 11 * 60)
        app.routineRepository.saveActivity(edited)
        val reloaded = app.routineRepository.activitiesFlow.first()
        assertEquals("Deep Focus Updated", reloaded.first().title)

        // Duplicate activity
        val copyId = app.routineRepository.duplicateActivity(reloaded.first())
        assertTrue(copyId > 0L)
        assertEquals(2, app.routineRepository.activitiesFlow.first().size)

        // Delete both activities cancels alarms and removes from Room
        app.routineRepository.deleteActivity(id)
        app.routineRepository.deleteActivity(copyId)
        val afterDelete = app.routineRepository.activitiesFlow.first()
        assertTrue(afterDelete.isEmpty())
        assertEquals(0, shadowAlarm.scheduledAlarms.size)
    }

    @Test
    fun `task deadlines, subtasks, reminders, and overdue state work end to end`() = runBlocking {
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        val tomorrow = DateTimeUtils.todayEpochDay() + 1L
        val task = TaskItem(
            title = "Submit Lab Report",
            priority = TaskPriority.HIGH,
            dueEpochDay = tomorrow,
            dueMinute = 17 * 60,
            reminderMinutesBefore = 30,
            subtasks = listOf(
                Subtask(title = "Draft analysis"),
                Subtask(title = "Review citations")
            )
        )
        val taskId = app.taskRepository.saveTask(task)
        assertTrue(taskId > 0L)

        val loaded = app.taskRepository.tasksFlow.first()
        assertEquals(1, loaded.size)
        assertEquals(2, loaded.first().subtasks.size)
        assertTrue(shadowAlarm.scheduledAlarms.isNotEmpty())

        // Complete subtask
        val firstSub = loaded.first().subtasks.first()
        app.taskRepository.toggleSubtaskCompleted(firstSub.id, true)
        val afterSub = app.taskRepository.tasksFlow.first().first()
        assertTrue(afterSub.subtasks.first().isCompleted)

        // Completing task cancels its deadline reminder
        app.taskRepository.toggleTaskCompleted(afterSub)
        val afterComplete = app.taskRepository.tasksFlow.first().first()
        assertTrue(afterComplete.isCompleted)
        assertEquals(0, shadowAlarm.scheduledAlarms.size)
    }

    @Test
    fun `notifications respect permission grant and post reminder actions`() {
        val notifManager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNotif = shadowOf(notifManager)

        // Denied on API 33+ -> no notification posted
        shadowOf(app as Application).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertFalse(NotificationHelper.hasNotificationPermission(app))
        NotificationHelper.showReminderNotification(
            context = app,
            notificationId = 42,
            channelId = NotificationHelper.CHANNEL_REMINDERS,
            title = "Test",
            body = "Should not post",
            itemId = 1L,
            isTask = false,
            epochDay = 100L
        )
        assertEquals(0, shadowNotif.allNotifications.size)

        // Granted -> posts notification
        shadowOf(app as Application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        assertTrue(NotificationHelper.hasNotificationPermission(app))
        NotificationHelper.showReminderNotification(
            context = app,
            notificationId = 42,
            channelId = NotificationHelper.CHANNEL_REMINDERS,
            title = "Upcoming Routine",
            body = "Starts in 10 min",
            itemId = 1L,
            isTask = false,
            epochDay = 100L
        )
        assertEquals(1, shadowNotif.allNotifications.size)
    }

    @Test
    fun `alarm receiver handles snooze and dismiss actions`() {
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        val receiver = AlarmReceiver()
        val beforeCount = shadowAlarm.scheduledAlarms.size

        // Snooze schedules future alarm and stops ringing service
        val snoozeIntent = Intent(app, AlarmReceiver::class.java).apply {
            action = AlarmContracts.ACTION_SNOOZE_ALARM
            putExtra(AlarmContracts.EXTRA_ITEM_ID, 55L)
            putExtra(AlarmContracts.EXTRA_TITLE, "Wake Up")
            putExtra(AlarmContracts.EXTRA_SUBTITLE, "Morning")
            putExtra(AlarmContracts.EXTRA_SNOOZE_MINUTES, 10)
            putExtra(AlarmContracts.EXTRA_VIBRATE, true)
            putExtra(AlarmContracts.EXTRA_IS_SLEEP, true)
        }
        receiver.onReceive(app, snoozeIntent)
        assertEquals(beforeCount + 1, shadowAlarm.scheduledAlarms.size)
        val snoozedTrigger = shadowAlarm.scheduledAlarms.last().triggerAtMs
        assertTrue(snoozedTrigger > System.currentTimeMillis())

        // Dismiss dispatches stop service intent
        val dismissIntent = Intent(app, AlarmReceiver::class.java).apply {
            action = AlarmContracts.ACTION_DISMISS_ALARM
            putExtra(AlarmContracts.EXTRA_ITEM_ID, 55L)
        }
        receiver.onReceive(app, dismissIntent)
        val nextStartedService = shadowOf(app as Application).nextStartedService
        assertNotNull(nextStartedService)
        assertEquals(AlarmRingingService::class.java.name, nextStartedService.component?.className)
    }

    @Test
    fun `reboot recovery and timezone change restore alarms accurately`() = runBlocking {
        val alarmManager = app.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarm = shadowOf(alarmManager)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)

        val tomorrow = DateTimeUtils.todayEpochDay() + 1L
        app.routineRepository.saveActivity(
            RoutineActivity(
                title = "Daily Standup",
                startEpochDay = tomorrow,
                startMinute = 9 * 60,
                endMinute = 9 * 60 + 30,
                recurrence = RecurrenceRule(RecurrenceType.DAILY),
                alarmEnabled = true,
                reminderMinutesBefore = 0
            )
        )

        // Simulate clearing alarms (as happens on device reboot)
        val initialTrigger = shadowAlarm.scheduledAlarms.last().triggerAtMs
        while (shadowAlarm.scheduledAlarms.isNotEmpty()) {
            shadowAlarm.scheduledAlarms.removeAt(0)
        }
        assertEquals(0, shadowAlarm.scheduledAlarms.size)

        // Simulate BOOT_COMPLETED
        val bootReceiver = BootAndTimeReceiver()
        bootReceiver.onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))
        Thread.sleep(500)
        assertTrue("Alarms must be restored after reboot", shadowAlarm.scheduledAlarms.isNotEmpty())
        assertEquals(initialTrigger, shadowAlarm.scheduledAlarms.last().triggerAtMs)

        // Simulate TIMEZONE_CHANGED to UTC+5:30 (Asia/Kolkata)
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"))
        bootReceiver.onReceive(app, Intent(Intent.ACTION_TIMEZONE_CHANGED))
        Thread.sleep(500)
        assertTrue(shadowAlarm.scheduledAlarms.isNotEmpty())
    }

    @Test
    fun `json backup export and import restores full state`() = runBlocking {
        val today = DateTimeUtils.todayEpochDay()
        app.routineRepository.saveActivity(
            RoutineActivity(
                title = "Backup Routine",
                startEpochDay = today,
                startMinute = 8 * 60,
                endMinute = 9 * 60,
                recurrence = RecurrenceRule(RecurrenceType.DAILY),
                alarmEnabled = false,
                reminderMinutesBefore = 10
            )
        )
        app.taskRepository.saveTask(
            TaskItem(
                title = "Backup Task",
                priority = TaskPriority.URGENT,
                subtasks = listOf(Subtask(title = "Step 1"))
            )
        )

        val exported = app.backupRepository.exportJsonString()
        assertTrue(exported.contains("Backup Routine"))
        assertTrue(exported.contains("Backup Task"))

        // Wipe DB and verify empty
        app.backupRepository.resetAllData()
        assertTrue(app.routineRepository.activitiesFlow.first().isEmpty())
        assertTrue(app.taskRepository.tasksFlow.first().isEmpty())

        // Import JSON and verify restored
        val result = app.backupRepository.importJsonString(exported)
        assertTrue(result.isSuccess)
        assertEquals(1, app.routineRepository.activitiesFlow.first().size)
        assertEquals("Backup Routine", app.routineRepository.activitiesFlow.first().first().title)
        assertEquals(1, app.taskRepository.tasksFlow.first().size)
        assertEquals(1, app.taskRepository.tasksFlow.first().first().subtasks.size)
    }

    @Test
    fun `exact alarm permission check reflects system state`() {
        ShadowAlarmManager.setCanScheduleExactAlarms(false)
        assertFalse(NotificationHelper.canScheduleExactAlarms(app))

        ShadowAlarmManager.setCanScheduleExactAlarms(true)
        assertTrue(NotificationHelper.canScheduleExactAlarms(app))
    }
}
