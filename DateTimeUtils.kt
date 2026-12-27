package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * API-24-compatible date & time utilities (avoids java.time desugaring issues).
 */
object DateTimeUtils {
    private const val MS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
        }
        return utc.timeInMillis / MS_PER_DAY
    }

    fun currentTimeMinutes(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    const val SUNDAY_DAY_OF_WEEK = 7

    /** Returns 1 = Monday ... 7 = Sunday */
    fun dayOfWeekFromCalendar(calendar: Calendar): Int = when (calendar.get(Calendar.DAY_OF_WEEK)) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> SUNDAY_DAY_OF_WEEK
        else -> 1
    }

    /** Returns 1 = Monday ... 7 = Sunday */
    fun todayDayOfWeek(): Int = dayOfWeekFromCalendar(Calendar.getInstance())

    fun isSunday(dayOfWeek: Int): Boolean = dayOfWeek == SUNDAY_DAY_OF_WEEK

    fun isSunday(calendar: Calendar): Boolean =
        calendar.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY

    fun isTodaySunday(): Boolean = isSunday(todayDayOfWeek())

    fun greetingForNow(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 4..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    fun formatTodayHeader(): String {
        val fmt = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault())
        return fmt.format(Calendar.getInstance().time)
    }

    fun epochDayToUtcMillis(epochDay: Long): Long = epochDay * MS_PER_DAY

    fun utcMillisToEpochDay(utcMillis: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val clean = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
        }
        return clean.timeInMillis / MS_PER_DAY
    }

    fun formatEpochDay(epochDay: Long, pattern: String = "MMM d"): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MS_PER_DAY
        }
        val fmt = SimpleDateFormat(pattern, Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(cal.time)
    }

    fun formatRelativeDueDay(dueEpochDay: Long, today: Long = todayEpochDay()): String {
        val diff = dueEpochDay - today
        return when {
            diff < -1 -> "${-diff}d overdue"
            diff == -1L -> "Yesterday"
            diff == 0L -> "Today"
            diff == 1L -> "Tomorrow"
            diff in 2..6 -> formatEpochDay(dueEpochDay, "EEE, MMM d")
            else -> formatEpochDay(dueEpochDay, "MMM d")
        }
    }

    fun formatMinutes(minutes: Int): String {
        val clamped = minutes.coerceIn(0, 23 * 60 + 59)
        val hour24 = clamped / 60
        val min = clamped % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(Locale.getDefault(), "%d:%02d %s", hour12, min, amPm)
    }

    fun formatDuration(startMinutes: Int, endMinutes: Int): String {
        val diff = (endMinutes - startMinutes).coerceAtLeast(0)
        val hrs = diff / 60
        val mins = diff % 60
        return when {
            hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
            hrs > 0 -> "${hrs}h"
            else -> "${mins}m"
        }
    }

    fun dayShortLabel(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "Mon"
        2 -> "Tue"
        3 -> "Wed"
        4 -> "Thu"
        5 -> "Fri"
        6 -> "Sat"
        7 -> "Sun"
        else -> "Day"
    }

    fun daySingleLetter(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "M"
        2 -> "T"
        3 -> "W"
        4 -> "T"
        5 -> "F"
        6 -> "S"
        7 -> "S"
        else -> "?"
    }

    fun dayFullLabel(dayOfWeek: Int): String = when (dayOfWeek) {
        1 -> "Monday"
        2 -> "Tuesday"
        3 -> "Wednesday"
        4 -> "Thursday"
        5 -> "Friday"
        6 -> "Saturday"
        7 -> "Sunday"
        else -> "Day"
    }
}
