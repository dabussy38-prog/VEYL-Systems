package com.example.data.repository

import com.example.domain.model.ActivityInstance
import com.example.domain.model.CompletionRecord
import com.example.domain.model.DayStatPoint
import com.example.domain.model.RoutineActivity
import com.example.domain.model.TaskItem
import com.example.domain.model.WeeklyStats
import com.example.domain.scheduler.RecurrenceEngine
import com.example.domain.time.DateTimeUtils

object StatsCalculator {

    fun instancesForDay(
        activities: List<RoutineActivity>,
        completions: List<CompletionRecord>,
        epochDay: Long
    ): List<ActivityInstance> {
        val dayCompletions = completions
            .filter { it.epochDay == epochDay }
            .associateBy { it.activityId }

        return activities
            .asSequence()
            .filter { RecurrenceEngine.occursOn(it, epochDay) }
            .sortedBy { it.startMinute }
            .map { activity ->
                val record = dayCompletions[activity.id]
                ActivityInstance(
                    activity = activity,
                    epochDay = epochDay,
                    isCompleted = record != null,
                    completedAtMillis = record?.completedAtMillis
                )
            }
            .toList()
    }

    fun computeWeeklyStats(
        activities: List<RoutineActivity>,
        completions: List<CompletionRecord>,
        tasks: List<TaskItem>,
        todayEpochDay: Long
    ): WeeklyStats {
        val startOfWeek = DateTimeUtils.startOfWeekMonday(todayEpochDay)
        val completionSet = completions.map { it.activityId to it.epochDay }.toSet()

        var totalPlanned = 0
        var totalCompleted = 0
        val categoryBreakdown = linkedMapOf<String, Int>()

        val points = (0 until 7).map { offset ->
            val day = startOfWeek + offset
            val dayActivities = activities.filter { RecurrenceEngine.occursOn(it, day) }
            val completedOnDay = dayActivities.count { (it.id to day) in completionSet }
            dayActivities.forEach { act ->
                if ((act.id to day) in completionSet) {
                    categoryBreakdown[act.categoryName] = (categoryBreakdown[act.categoryName] ?: 0) + 1
                }
            }
            totalPlanned += dayActivities.size
            totalCompleted += completedOnDay
            DayStatPoint(
                epochDay = day,
                label = DateTimeUtils.dayOfWeekShort(DateTimeUtils.dayOfWeekIso(day)),
                plannedCount = dayActivities.size,
                completedCount = completedOnDay
            )
        }

        val streak = calculateStreak(activities, completionSet, todayEpochDay)

        val weekStartMillis = DateTimeUtils.epochMillisAt(startOfWeek, 0)
        val weekEndMillis = DateTimeUtils.epochMillisAt(startOfWeek + 7L, 0)
        val completedTasksWeek = tasks.count {
            it.isCompleted && (it.completedAtMillis ?: 0L) in weekStartMillis until weekEndMillis
        }

        return WeeklyStats(
            dailyPoints = points,
            totalPlanned = totalPlanned,
            totalCompleted = totalCompleted,
            currentStreakDays = streak,
            completedTasksThisWeek = completedTasksWeek,
            categoryBreakdown = categoryBreakdown
        )
    }

    private fun calculateStreak(
        activities: List<RoutineActivity>,
        completionSet: Set<Pair<Long, Long>>,
        todayEpochDay: Long
    ): Int {
        var streak = 0
        // If today has completions, start counting from today; otherwise allow streak up to yesterday
        val hasTodayCompletion = activities.any {
            RecurrenceEngine.occursOn(it, todayEpochDay) && (it.id to todayEpochDay) in completionSet
        }
        var cursor = if (hasTodayCompletion) todayEpochDay else todayEpochDay - 1L

        for (i in 0 until 365) {
            val day = cursor - i
            val dayActivities = activities.filter { RecurrenceEngine.occursOn(it, day) }
            if (dayActivities.isEmpty()) {
                // Rest day with no scheduled activities does not break streak if prior days had activity
                if (streak > 0) continue else break
            }
            val anyDone = dayActivities.any { (it.id to day) in completionSet }
            if (anyDone) {
                streak++
            } else {
                break
            }
        }
        return streak
    }
}
