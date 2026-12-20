package com.example

import com.example.domain.model.RecurrenceRule
import com.example.domain.model.RecurrenceType
import com.example.domain.model.RoutineActivity
import com.example.domain.model.ScheduleFlexibility
import com.example.domain.scheduler.RecurrenceEngine
import com.example.domain.scheduler.SmartScheduler
import com.example.domain.time.DateTimeUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class RecurrenceAndSchedulerTest {

    @Test
    fun `date math converts civil dates and days of week accurately`() {
        val dec19 = DateTimeUtils.toEpochDay(2026, 12, 19)
        val civil = DateTimeUtils.fromEpochDay(dec19)
        assertEquals(2026, civil.year)
        assertEquals(12, civil.month)
        assertEquals(19, civil.day)
        // Dec 19, 2026 is Saturday = 6
        assertEquals(6, DateTimeUtils.dayOfWeekIso(dec19))
    }

    @Test
    fun `sleep duration handles overnight window accurately`() {
        // 10:30 PM (1350) to 6:30 AM (390) = 8h = 480m
        val mins = DateTimeUtils.sleepDurationMinutes(22 * 60 + 30, 6 * 60 + 30)
        assertEquals(480, mins)
        assertEquals("8h", DateTimeUtils.formatDurationMinutes(mins))
    }

    @Test
    fun `recurrence engine evaluates once, daily, weekdays, weekly, custom interval, and monthly`() {
        val monday = DateTimeUtils.toEpochDay(2026, 12, 21) // Monday
        val base = RoutineActivity(
            id = 1L,
            title = "Routine",
            startEpochDay = monday,
            startMinute = 9 * 60,
            endMinute = 10 * 60
        )

        // ONCE
        assertTrue(RecurrenceEngine.occursOn(base, monday))
        assertFalse(RecurrenceEngine.occursOn(base, monday + 1))

        // DAILY
        val daily = base.copy(recurrence = RecurrenceRule(RecurrenceType.DAILY))
        assertTrue(RecurrenceEngine.occursOn(daily, monday))
        assertTrue(RecurrenceEngine.occursOn(daily, monday + 5))

        // WEEKDAYS
        val weekdays = base.copy(recurrence = RecurrenceRule(RecurrenceType.WEEKDAYS))
        assertTrue(RecurrenceEngine.occursOn(weekdays, monday)) // Mon
        assertTrue(RecurrenceEngine.occursOn(weekdays, monday + 4)) // Fri
        assertFalse(RecurrenceEngine.occursOn(weekdays, monday + 5)) // Sat

        // WEEKLY Mon & Wed
        val weekly = base.copy(recurrence = RecurrenceRule(RecurrenceType.WEEKLY, daysOfWeek = setOf(1, 3)))
        assertTrue(RecurrenceEngine.occursOn(weekly, monday))
        assertFalse(RecurrenceEngine.occursOn(weekly, monday + 1))
        assertTrue(RecurrenceEngine.occursOn(weekly, monday + 2))

        // CUSTOM_INTERVAL every 3 days
        val every3 = base.copy(recurrence = RecurrenceRule(RecurrenceType.CUSTOM_INTERVAL, intervalDays = 3))
        assertTrue(RecurrenceEngine.occursOn(every3, monday))
        assertFalse(RecurrenceEngine.occursOn(every3, monday + 1))
        assertTrue(RecurrenceEngine.occursOn(every3, monday + 3))

        // MONTHLY clamped on short months (Jan 31 -> Feb 28 in 2026)
        val jan31 = DateTimeUtils.toEpochDay(2026, 1, 31)
        val feb28 = DateTimeUtils.toEpochDay(2026, 2, 28)
        val monthly = base.copy(startEpochDay = jan31, recurrence = RecurrenceRule(RecurrenceType.MONTHLY))
        assertTrue(RecurrenceEngine.occursOn(monthly, feb28))
    }

    @Test
    fun `smart scheduler detects conflicts, protects fixed activities, and suggests open slots`() {
        val day = DateTimeUtils.toEpochDay(2026, 12, 21)
        val fixedMorning = RoutineActivity(
            id = 1L,
            title = "Fixed Lecture",
            startEpochDay = day,
            startMinute = 9 * 60,
            endMinute = 11 * 60,
            flexibility = ScheduleFlexibility.FIXED
        )
        val flexAfternoon = RoutineActivity(
            id = 2L,
            title = "Flexible Reading",
            startEpochDay = day,
            startMinute = 13 * 60,
            endMinute = 14 * 60,
            flexibility = ScheduleFlexibility.FLEXIBLE
        )

        // Candidate overlaps Fixed Lecture -> must be blockedByFixed and never propose moving it
        val candidateOnFixed = RoutineActivity(
            id = 0L,
            title = "Deep Work",
            startEpochDay = day,
            startMinute = 10 * 60,
            endMinute = 11 * 60 + 30
        )
        val fixedPlan = SmartScheduler.buildConflictResolutionPlan(
            candidate = candidateOnFixed,
            existingActivities = listOf(fixedMorning, flexAfternoon),
            targetEpochDay = day
        )
        assertEquals(1, fixedPlan.conflicts.size)
        assertTrue(fixedPlan.blockedByFixed)
        assertTrue(fixedPlan.flexibleMoves.isEmpty())
        assertTrue(fixedPlan.suggestedSlotsForCandidate.isNotEmpty())
        // Ensure no suggested slot overlaps fixedMorning or flexAfternoon
        fixedPlan.suggestedSlotsForCandidate.forEach { slot ->
            assertFalse(SmartScheduler.overlaps(slot.startMinute, slot.endMinute, fixedMorning.startMinute, fixedMorning.endMinute))
            assertFalse(SmartScheduler.overlaps(slot.startMinute, slot.endMinute, flexAfternoon.startMinute, flexAfternoon.endMinute))
        }

        // Candidate overlaps Flexible Reading -> proposes move for Flexible Reading, not Fixed
        val candidateOnFlex = RoutineActivity(
            id = 0L,
            title = "Lab Session",
            startEpochDay = day,
            startMinute = 13 * 60 + 15,
            endMinute = 14 * 60 + 15
        )
        val flexPlan = SmartScheduler.buildConflictResolutionPlan(
            candidate = candidateOnFlex,
            existingActivities = listOf(fixedMorning, flexAfternoon),
            targetEpochDay = day
        )
        assertFalse(flexPlan.blockedByFixed)
        assertEquals(1, flexPlan.flexibleMoves.size)
        val moved = flexPlan.flexibleMoves.first()
        assertEquals(flexAfternoon.id, moved.activity.id)
        assertFalse(SmartScheduler.overlaps(moved.suggestedStartMinute, moved.suggestedEndMinute, candidateOnFlex.startMinute, candidateOnFlex.endMinute))
        assertFalse(SmartScheduler.overlaps(moved.suggestedStartMinute, moved.suggestedEndMinute, fixedMorning.startMinute, fixedMorning.endMinute))
    }

    @Test
    fun `nextTriggerMillis respects timezone shifts`() {
        val utc = TimeZone.getTimeZone("UTC")
        val ny = TimeZone.getTimeZone("America/New_York")
        val day = DateTimeUtils.toEpochDay(2026, 12, 21)
        val act = RoutineActivity(
            id = 10L,
            title = "Morning Alarm",
            startEpochDay = day,
            startMinute = 8 * 60,
            endMinute = 9 * 60,
            recurrence = RecurrenceRule(RecurrenceType.DAILY)
        )
        val beforeMillis = DateTimeUtils.epochMillisAt(day, 7 * 60, utc)
        val utcTrigger = RecurrenceEngine.nextTriggerMillis(act, beforeMillis, utc)
        val nyTrigger = RecurrenceEngine.nextTriggerMillis(act, beforeMillis, ny)

        assertNotNull(utcTrigger)
        assertNotNull(nyTrigger)
        // New York in December is UTC-5, so 8:00 AM NY occurs 5 hours after 8:00 AM UTC
        assertEquals(5 * 3600 * 1000L, nyTrigger!! - utcTrigger!!)
    }
}
