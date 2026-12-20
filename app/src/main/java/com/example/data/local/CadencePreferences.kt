package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.SleepSchedule
import com.example.domain.model.ThemeMode
import com.example.domain.model.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.cadenceDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "cadence_preferences"
)

class CadencePreferences(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_24_HOUR = booleanPreferencesKey("use_24_hour")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DAILY_GOAL_COUNT = intPreferencesKey("daily_goal_count")
        val WEEKLY_GOAL_COUNT = intPreferencesKey("weekly_goal_count")
        val DEFAULT_REMINDER_MIN = intPreferencesKey("default_reminder_min")
        val DEFAULT_SNOOZE_MIN = intPreferencesKey("default_snooze_min")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val VIBRATE_DEFAULT = booleanPreferencesKey("vibrate_default")

        val SLEEP_ENABLED = booleanPreferencesKey("sleep_enabled")
        val SLEEP_BEDTIME_MIN = intPreferencesKey("sleep_bedtime_min")
        val SLEEP_WAKEUP_MIN = intPreferencesKey("sleep_wakeup_min")
        val SLEEP_BEDTIME_REMINDER_MIN = intPreferencesKey("sleep_bedtime_reminder_min")
        val SLEEP_WAKE_ALARM_ENABLED = booleanPreferencesKey("sleep_wake_alarm_enabled")
        val SLEEP_VIBRATE = booleanPreferencesKey("sleep_vibrate")
        val SLEEP_SNOOZE_MIN = intPreferencesKey("sleep_snooze_min")
        val SLEEP_SOUND_URI = stringPreferencesKey("sleep_sound_uri")
        val SLEEP_SOUND_TITLE = stringPreferencesKey("sleep_sound_title")
    }

    val preferencesFlow: Flow<UserPreferences> = context.cadenceDataStore.data.map { prefs ->
        mapPreferences(prefs)
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.cadenceDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setUse24HourTime(use24Hour: Boolean) {
        context.cadenceDataStore.edit { it[Keys.USE_24_HOUR] = use24Hour }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.cadenceDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setGoals(daily: Int, weekly: Int) {
        context.cadenceDataStore.edit {
            it[Keys.DAILY_GOAL_COUNT] = daily.coerceIn(1, 50)
            it[Keys.WEEKLY_GOAL_COUNT] = weekly.coerceIn(1, 350)
        }
    }

    suspend fun setNotificationSettings(
        notificationsEnabled: Boolean,
        defaultReminderMinutes: Int,
        defaultSnoozeMinutes: Int,
        vibrateByDefault: Boolean
    ) {
        context.cadenceDataStore.edit {
            it[Keys.NOTIFICATIONS_ENABLED] = notificationsEnabled
            it[Keys.DEFAULT_REMINDER_MIN] = defaultReminderMinutes.coerceIn(0, 120)
            it[Keys.DEFAULT_SNOOZE_MIN] = defaultSnoozeMinutes.coerceIn(1, 60)
            it[Keys.VIBRATE_DEFAULT] = vibrateByDefault
        }
    }

    suspend fun setSleepSchedule(schedule: SleepSchedule) {
        context.cadenceDataStore.edit {
            it[Keys.SLEEP_ENABLED] = schedule.enabled
            it[Keys.SLEEP_BEDTIME_MIN] = schedule.bedtimeMinute.coerceIn(0, 1439)
            it[Keys.SLEEP_WAKEUP_MIN] = schedule.wakeUpMinute.coerceIn(0, 1439)
            it[Keys.SLEEP_BEDTIME_REMINDER_MIN] = schedule.bedtimeReminderMinutesBefore.coerceIn(0, 120)
            it[Keys.SLEEP_WAKE_ALARM_ENABLED] = schedule.wakeUpAlarmEnabled
            it[Keys.SLEEP_VIBRATE] = schedule.vibrate
            it[Keys.SLEEP_SNOOZE_MIN] = schedule.snoozeMinutes.coerceIn(1, 60)
            if (schedule.alarmSoundUri != null) {
                it[Keys.SLEEP_SOUND_URI] = schedule.alarmSoundUri
            } else {
                it.remove(Keys.SLEEP_SOUND_URI)
            }
            it[Keys.SLEEP_SOUND_TITLE] = schedule.alarmSoundTitle
        }
    }

    suspend fun restoreFromPreferences(prefs: UserPreferences) {
        context.cadenceDataStore.edit {
            it[Keys.THEME_MODE] = prefs.themeMode.name
            it[Keys.USE_24_HOUR] = prefs.use24HourTime
            it[Keys.ONBOARDING_COMPLETED] = prefs.onboardingCompleted
            it[Keys.DAILY_GOAL_COUNT] = prefs.dailyGoalCount
            it[Keys.WEEKLY_GOAL_COUNT] = prefs.weeklyGoalCount
            it[Keys.DEFAULT_REMINDER_MIN] = prefs.defaultReminderMinutes
            it[Keys.DEFAULT_SNOOZE_MIN] = prefs.defaultSnoozeMinutes
            it[Keys.NOTIFICATIONS_ENABLED] = prefs.notificationsEnabled
            it[Keys.VIBRATE_DEFAULT] = prefs.vibrateByDefault

            val s = prefs.sleepSchedule
            it[Keys.SLEEP_ENABLED] = s.enabled
            it[Keys.SLEEP_BEDTIME_MIN] = s.bedtimeMinute
            it[Keys.SLEEP_WAKEUP_MIN] = s.wakeUpMinute
            it[Keys.SLEEP_BEDTIME_REMINDER_MIN] = s.bedtimeReminderMinutesBefore
            it[Keys.SLEEP_WAKE_ALARM_ENABLED] = s.wakeUpAlarmEnabled
            it[Keys.SLEEP_VIBRATE] = s.vibrate
            it[Keys.SLEEP_SNOOZE_MIN] = s.snoozeMinutes
            if (s.alarmSoundUri != null) it[Keys.SLEEP_SOUND_URI] = s.alarmSoundUri
            else it.remove(Keys.SLEEP_SOUND_URI)
            it[Keys.SLEEP_SOUND_TITLE] = s.alarmSoundTitle
        }
    }

    suspend fun resetAll() {
        context.cadenceDataStore.edit { it.clear() }
    }

    private fun mapPreferences(prefs: Preferences): UserPreferences {
        val theme = prefs[Keys.THEME_MODE]?.let {
            runCatching { ThemeMode.valueOf(it) }.getOrNull()
        } ?: ThemeMode.DARK

        val sleep = SleepSchedule(
            enabled = prefs[Keys.SLEEP_ENABLED] ?: true,
            bedtimeMinute = prefs[Keys.SLEEP_BEDTIME_MIN] ?: (22 * 60 + 30),
            wakeUpMinute = prefs[Keys.SLEEP_WAKEUP_MIN] ?: (6 * 60 + 30),
            bedtimeReminderMinutesBefore = prefs[Keys.SLEEP_BEDTIME_REMINDER_MIN] ?: 30,
            wakeUpAlarmEnabled = prefs[Keys.SLEEP_WAKE_ALARM_ENABLED] ?: false,
            vibrate = prefs[Keys.SLEEP_VIBRATE] ?: true,
            snoozeMinutes = prefs[Keys.SLEEP_SNOOZE_MIN] ?: 10,
            alarmSoundUri = prefs[Keys.SLEEP_SOUND_URI],
            alarmSoundTitle = prefs[Keys.SLEEP_SOUND_TITLE] ?: "Default Alarm"
        )

        return UserPreferences(
            themeMode = theme,
            use24HourTime = prefs[Keys.USE_24_HOUR] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            dailyGoalCount = prefs[Keys.DAILY_GOAL_COUNT] ?: 4,
            weeklyGoalCount = prefs[Keys.WEEKLY_GOAL_COUNT] ?: 20,
            defaultReminderMinutes = prefs[Keys.DEFAULT_REMINDER_MIN] ?: 10,
            defaultSnoozeMinutes = prefs[Keys.DEFAULT_SNOOZE_MIN] ?: 10,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            vibrateByDefault = prefs[Keys.VIBRATE_DEFAULT] ?: true,
            sleepSchedule = sleep
        )
    }
}
