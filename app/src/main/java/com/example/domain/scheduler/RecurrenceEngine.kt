package com.example.domain.scheduler

import com.example.domain.model.RecurrenceType
import com.example.domain.model.RoutineActivity
import com.example.domain.time.DateTimeUtils
import java.util.TimeZone

object RecurrenceEngine {

    fun occursOn(activity: RoutineActivity, targetEpochDay: Long): Boolean {
        if (!activity.isActive) return false
        if (targetEpochDay < activity.startEpochDay) return false
        val endDay = activity.recurrence.endEpochDay
        if (endDay != null && targetEpochDay > endDay) return false

        return when (activity.recurrence.type) {
            RecurrenceType.ONCE -> targetEpochDay == activity.startEpochDay
            RecurrenceType.DAILY -> true
            RecurrenceType.WEEKDAYS -> DateTimeUtils.dayOfWeekIso(targetEpochDay) in 1..5
            RecurrenceType.WEEKENDS -> DateTimeUtils.dayOfWeekIso(targetEpochDay) in 6..7
            RecurrenceType.WEEKLY -> {
                val targetDow = DateTimeUtils.dayOfWeekIso(targetEpochDay)
                val configuredDays = activity.recurrence.daysOfWeek
                if (configuredDays.isEmpty()) {
                    targetDow == DateTimeUtils.dayOfWeekIso(activity.startEpochDay)
                } else {
                    targetDow in configuredDays
                }
            }
            RecurrenceType.CUSTOM_INTERVAL -> {
                val interval = activity.recurrence.intervalDays.coerceAtLeast(1).toLong()
                (targetEpochDay - activity.startEpochDay) % interval == 0L
            }
            RecurrenceType.MONTHLY -> {
                val startCivil = DateTimeUtils.fromEpochDay(activity.startEpochDay)
                val targetCivil = DateTimeUtils.fromEpochDay(targetEpochDay)
                val daysInTargetMonth = DateTimeUtils.daysInMonth(targetCivil.year, targetCivil.month)
                val expectedDay = startCivil.day.coerceAtMost(daysInTargetMonth)
                targetCivil.day == expectedDay
            }
        }
    }

    /**
     * Computes the next future trigger timestamp in epoch millis for [activity],
     * subtracting [offsetMinutesBefore] (for pre-activity reminders).
     * Returns null if there are no future occurrences within the next 400 days.
     */
    fun nextTriggerMillis(
        activity: RoutineActivity,
        afterMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        offsetMinutesBefore: Int = 0
    ): Long? {
        if (!activity.isActive) return null
        val today = DateTimeUtils.todayEpochDay(afterMillis, timeZone)
        val searchStart = maxOf(activity.startEpochDay, today - 1L)
        val maxSearchDays = if (activity.recurrence.type == RecurrenceType.ONCE) 2 else 400

        for (offset in 0..maxSearchDays) {
            val day = searchStart + offset
            if (!occursOn(activity, day)) continue
            val eventMillis = DateTimeUtils.epochMillisAt(day, activity.startMinute, timeZone)
            val triggerMillis = eventMillis - offsetMinutesBefore * 60_000L
            if (triggerMillis > afterMillis) {
                return triggerMillis
            }
            if (activity.recurrence.type == RecurrenceType.ONCE && day >= activity.startEpochDay) {
                break
            }
        }
        return null
    }
}
