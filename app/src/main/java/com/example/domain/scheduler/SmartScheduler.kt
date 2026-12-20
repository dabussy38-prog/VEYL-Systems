package com.example.domain.scheduler

import com.example.domain.model.RoutineActivity
import com.example.domain.model.ScheduleConflict
import com.example.domain.model.ScheduleFlexibility
import com.example.domain.model.TimeSlotSuggestion
import com.example.domain.time.DateTimeUtils

data class FlexibleRescheduleMove(
    val activity: RoutineActivity,
    val suggestedStartMinute: Int,
    val suggestedEndMinute: Int
)

data class ConflictResolutionPlan(
    val conflicts: List<ScheduleConflict>,
    val blockedByFixed: Boolean,
    val suggestedSlotsForCandidate: List<TimeSlotSuggestion>,
    val flexibleMoves: List<FlexibleRescheduleMove>
)

object SmartScheduler {

    fun detectConflicts(
        candidate: RoutineActivity,
        existingActivities: List<RoutineActivity>,
        targetEpochDay: Long
    ): List<ScheduleConflict> {
        if (!candidate.isActive) return emptyList()
        return existingActivities
            .asSequence()
            .filter { it.isActive && it.id != candidate.id }
            .filter { RecurrenceEngine.occursOn(it, targetEpochDay) }
            .filter { overlaps(candidate.startMinute, candidate.endMinute, it.startMinute, it.endMinute) }
            .map { existing ->
                ScheduleConflict(
                    existingActivity = existing,
                    overlapStartMinute = maxOf(candidate.startMinute, existing.startMinute),
                    overlapEndMinute = minOf(candidate.endMinute, existing.endMinute)
                )
            }
            .sortedBy { it.overlapStartMinute }
            .toList()
    }

    fun overlaps(startA: Int, endA: Int, startB: Int, endB: Int): Boolean {
        return startA < endB && endA > startB
    }

    fun suggestAvailableSlots(
        durationMinutes: Int,
        targetEpochDay: Long,
        existingActivities: List<RoutineActivity>,
        excludeActivityIds: Set<Long> = emptySet(),
        preferredWindowStart: Int = 6 * 60,
        preferredWindowEnd: Int = 23 * 60,
        extraBusyIntervals: List<Pair<Int, Int>> = emptyList(),
        maxSuggestions: Int = 5
    ): List<TimeSlotSuggestion> {
        val duration = durationMinutes.coerceIn(5, DateTimeUtils.MINUTES_PER_DAY)
        val rawBusy = existingActivities
            .asSequence()
            .filter { it.isActive && it.id !in excludeActivityIds }
            .filter { RecurrenceEngine.occursOn(it, targetEpochDay) }
            .map { it.startMinute to it.endMinute }
            .plus(extraBusyIntervals)
            .filter { it.second > it.first }
            .sortedBy { it.first }
            .toList()

        val preferred = findGaps(
            busy = rawBusy,
            windowStart = preferredWindowStart,
            windowEnd = preferredWindowEnd,
            duration = duration,
            limit = maxSuggestions
        )
        if (preferred.isNotEmpty()) return preferred

        return findGaps(
            busy = rawBusy,
            windowStart = 0,
            windowEnd = DateTimeUtils.MINUTES_PER_DAY,
            duration = duration,
            limit = maxSuggestions
        )
    }

    private fun findGaps(
        busy: List<Pair<Int, Int>>,
        windowStart: Int,
        windowEnd: Int,
        duration: Int,
        limit: Int
    ): List<TimeSlotSuggestion> {
        val merged = mutableListOf<Pair<Int, Int>>()
        for ((s, e) in busy) {
            val cs = s.coerceIn(windowStart, windowEnd)
            val ce = e.coerceIn(windowStart, windowEnd)
            if (ce <= cs) continue
            if (merged.isEmpty() || cs > merged.last().second) {
                merged.add(cs to ce)
            } else {
                val last = merged.removeAt(merged.lastIndex)
                merged.add(last.first to maxOf(last.second, ce))
            }
        }

        val suggestions = mutableListOf<TimeSlotSuggestion>()
        var cursor = windowStart
        for ((busyStart, busyEnd) in merged) {
            if (busyStart - cursor >= duration) {
                suggestions.add(TimeSlotSuggestion(cursor, cursor + duration))
                if (suggestions.size >= limit) return suggestions
            }
            cursor = maxOf(cursor, busyEnd)
        }
        if (windowEnd - cursor >= duration && suggestions.size < limit) {
            suggestions.add(TimeSlotSuggestion(cursor, cursor + duration))
        }
        return suggestions
    }

    /**
     * Evaluates conflicts for [candidate] on [targetEpochDay].
     * Never silently moves any FIXED activity. Only proposes moving FLEXIBLE activities
     * if no FIXED activity blocks [candidate], and returns free slots for [candidate] either way.
     */
    fun buildConflictResolutionPlan(
        candidate: RoutineActivity,
        existingActivities: List<RoutineActivity>,
        targetEpochDay: Long
    ): ConflictResolutionPlan {
        val conflicts = detectConflicts(candidate, existingActivities, targetEpochDay)
        if (conflicts.isEmpty()) {
            return ConflictResolutionPlan(
                conflicts = emptyList(),
                blockedByFixed = false,
                suggestedSlotsForCandidate = emptyList(),
                flexibleMoves = emptyList()
            )
        }

        val hasFixedConflict = conflicts.any { it.existingActivity.flexibility == ScheduleFlexibility.FIXED }
        val slotsForCandidate = suggestAvailableSlots(
            durationMinutes = candidate.durationMinutes,
            targetEpochDay = targetEpochDay,
            existingActivities = existingActivities,
            excludeActivityIds = setOf(candidate.id)
        )

        if (hasFixedConflict) {
            return ConflictResolutionPlan(
                conflicts = conflicts,
                blockedByFixed = true,
                suggestedSlotsForCandidate = slotsForCandidate,
                flexibleMoves = emptyList()
            )
        }

        // All conflicting activities are FLEXIBLE; compute safe new slots for them without touching FIXED ones
        val conflictingIds = conflicts.map { it.existingActivity.id }.toSet()
        val extraBusy = mutableListOf(candidate.startMinute to candidate.endMinute)
        val moves = mutableListOf<FlexibleRescheduleMove>()

        for (conflict in conflicts) {
            val flexActivity = conflict.existingActivity
            val slot = suggestAvailableSlots(
                durationMinutes = flexActivity.durationMinutes,
                targetEpochDay = targetEpochDay,
                existingActivities = existingActivities,
                excludeActivityIds = conflictingIds + candidate.id,
                extraBusyIntervals = extraBusy,
                maxSuggestions = 1
            ).firstOrNull()
            if (slot != null) {
                moves.add(
                    FlexibleRescheduleMove(
                        activity = flexActivity,
                        suggestedStartMinute = slot.startMinute,
                        suggestedEndMinute = slot.endMinute
                    )
                )
                extraBusy.add(slot.startMinute to slot.endMinute)
            }
        }

        return ConflictResolutionPlan(
            conflicts = conflicts,
            blockedByFixed = false,
            suggestedSlotsForCandidate = slotsForCandidate,
            flexibleMoves = moves
        )
    }
}
