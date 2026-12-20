package com.example.domain.time

import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * Pure Kotlin + java.util.Calendar date/time utilities compatible with Android API 24+.
 * Avoids java.time dependencies while accurately handling local TimeZones, DST, and leap years.
 */
object DateTimeUtils {

    const val MINUTES_PER_DAY = 1440

    data class CivilDate(val year: Int, val month: Int, val day: Int)

    /**
     * Converts Gregorian civil date (year, month 1..12, day 1..31) to days since 1970-01-01.
     * Uses Howard Hinnant's civil-from/to-days algorithm.
     */
    fun toEpochDay(year: Int, month: Int, day: Int): Long {
        val y = year.toLong() - if (month <= 2) 1L else 0L
        val era = (if (y >= 0) y else y - 399L) / 400L
        val yoe = y - era * 400L
        val m = month.toLong()
        val doy = (153L * (m + if (m > 2) -3L else 9L) + 2L) / 5L + day.toLong() - 1L
        val doe = yoe * 365L + yoe / 4L - yoe / 100L + doy
        return era * 146097L + doe - 719468L
    }

    /**
     * Converts days since 1970-01-01 to Gregorian CivilDate.
     */
    fun fromEpochDay(epochDay: Long): CivilDate {
        val z = epochDay + 719468L
        val era = (if (z >= 0) z else z - 146096L) / 146097L
        val doe = z - era * 146097L
        val yoe = (doe - doe / 1460L + doe / 36524L - doe / 146096L) / 365L
        val y = yoe + era * 400L
        val doy = doe - (365L * yoe + yoe / 4L - yoe / 100L)
        val mp = (5L * doy + 2L) / 153L
        val d = doy - (153L * mp + 2L) / 5L + 1L
        val m = mp + if (mp < 10) 3L else -9L
        val finalYear = y + if (m <= 2) 1L else 0L
        return CivilDate(finalYear.toInt(), m.toInt(), d.toInt())
    }

    fun todayEpochDay(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        return toEpochDay(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun currentMinuteOfDay(
        nowMillis: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault()
    ): Int {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun epochMillisAt(
        epochDay: Long,
        minuteOfDay: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long {
        val civil = fromEpochDay(epochDay)
        val safeMinute = minuteOfDay.coerceIn(0, MINUTES_PER_DAY - 1)
        val cal = Calendar.getInstance(timeZone).apply {
            set(Calendar.YEAR, civil.year)
            set(Calendar.MONTH, civil.month - 1)
            set(Calendar.DAY_OF_MONTH, civil.day)
            set(Calendar.HOUR_OF_DAY, safeMinute / 60)
            set(Calendar.MINUTE, safeMinute % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    /**
     * ISO day of week: 1 = Monday, 7 = Sunday.
     */
    fun dayOfWeekIso(epochDay: Long): Int {
        return (((epochDay + 3L) % 7L + 7L) % 7L).toInt() + 1
    }

    fun startOfWeekMonday(epochDay: Long): Long {
        return epochDay - (dayOfWeekIso(epochDay) - 1)
    }

    fun daysInMonth(year: Int, month: Int): Int {
        val nextMonthYear = if (month == 12) year + 1 else year
        val nextMonth = if (month == 12) 1 else month + 1
        return (toEpochDay(nextMonthYear, nextMonth, 1) - toEpochDay(year, month, 1)).toInt()
    }

    fun dayOfWeekShort(isoDay: Int): String = when (isoDay) {
        1 -> "Mon"
        2 -> "Tue"
        3 -> "Wed"
        4 -> "Thu"
        5 -> "Fri"
        6 -> "Sat"
        7 -> "Sun"
        else -> ""
    }

    fun dayOfWeekLetter(isoDay: Int): String = when (isoDay) {
        1 -> "M"
        2 -> "T"
        3 -> "W"
        4 -> "T"
        5 -> "F"
        6 -> "S"
        7 -> "S"
        else -> ""
    }

    fun dayOfWeekFull(isoDay: Int): String = when (isoDay) {
        1 -> "Monday"
        2 -> "Tuesday"
        3 -> "Wednesday"
        4 -> "Thursday"
        5 -> "Friday"
        6 -> "Saturday"
        7 -> "Sunday"
        else -> ""
    }

    fun monthName(month: Int, short: Boolean = false): String {
        val full = when (month) {
            1 -> "January"
            2 -> "February"
            3 -> "March"
            4 -> "April"
            5 -> "May"
            6 -> "June"
            7 -> "July"
            8 -> "August"
            9 -> "September"
            10 -> "October"
            11 -> "November"
            12 -> "December"
            else -> ""
        }
        return if (short && full.length > 3) full.take(3) else full
    }

    fun formatDateFull(epochDay: Long): String {
        val c = fromEpochDay(epochDay)
        val dow = dayOfWeekFull(dayOfWeekIso(epochDay))
        return "$dow, ${monthName(c.month, short = true)} ${c.day}"
    }

    fun formatDateCompact(epochDay: Long): String {
        val c = fromEpochDay(epochDay)
        return "${monthName(c.month, short = true)} ${c.day}, ${c.year}"
    }

    fun formatTime(minuteOfDay: Int, use24Hour: Boolean = false): String {
        val clamped = ((minuteOfDay % MINUTES_PER_DAY) + MINUTES_PER_DAY) % MINUTES_PER_DAY
        val h = clamped / 60
        val m = clamped % 60
        return if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", h, m)
        } else {
            val period = if (h < 12) "AM" else "PM"
            val hour12 = when {
                h == 0 -> 12
                h > 12 -> h - 12
                else -> h
            }
            String.format(Locale.US, "%d:%02d %s", hour12, m, period)
        }
    }

    fun formatTimeRange(startMinute: Int, endMinute: Int, use24Hour: Boolean = false): String {
        return "${formatTime(startMinute, use24Hour)} – ${formatTime(endMinute, use24Hour)}"
    }

    fun formatDurationMinutes(minutes: Int): String {
        val safe = abs(minutes)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun sleepDurationMinutes(bedtimeMinute: Int, wakeUpMinute: Int): Int {
        val diff = (wakeUpMinute - bedtimeMinute + MINUTES_PER_DAY) % MINUTES_PER_DAY
        return if (diff == 0) MINUTES_PER_DAY else diff
    }

    fun formatCountdown(diffMillis: Long): String {
        if (diffMillis <= 0L) return "Starting now"
        val totalSeconds = diffMillis / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return when {
            hours >= 24 -> {
                val days = hours / 24
                val remH = hours % 24
                "${days}d ${remH}h"
            }
            hours > 0 -> String.format(Locale.US, "%dh %02dm", hours, minutes)
            minutes > 0 -> String.format(Locale.US, "%dm %02ds", minutes, seconds)
            else -> String.format(Locale.US, "%ds", seconds)
        }
    }
}
