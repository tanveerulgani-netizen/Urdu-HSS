package com.example.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class BellSlot(
    val id: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val romanNumeral: String?,
    val label: String,
    val timeRangeLabel: String,
    val isBreakOrAssembly: Boolean,
)

sealed interface LivePeriodStatus {
    /** 12:00 AM to 10:24 AM */
    data object YetToStart : LivePeriodStatus

    /** Active slot between 10:25 AM and 4:30 PM inclusive */
    data class ActiveSlot(
        val slot: BellSlot,
        val progressFraction: Float,
    ) : LivePeriodStatus

    /** After 4:30 PM — intentionally show nothing */
    data object Hidden : LivePeriodStatus

    /** Sunday holiday — 0 periods and no live bell indicator */
    data object Holiday : LivePeriodStatus
}

object SchoolBellSchedule {
    val dailySlots: List<BellSlot> = listOf(
        BellSlot(
            id = "morning_assembly",
            startMinutes = 10 * 60 + 25,
            endMinutes = 10 * 60 + 34,
            romanNumeral = null,
            label = "Morning Assembly",
            timeRangeLabel = "10:25 AM – 10:34 AM",
            isBreakOrAssembly = true,
        ),
        BellSlot(
            id = "period_1",
            startMinutes = 10 * 60 + 35,
            endMinutes = 11 * 60 + 30,
            romanNumeral = "I",
            label = "1st Period",
            timeRangeLabel = "10:35 AM – 11:30 AM",
            isBreakOrAssembly = false,
        ),
        BellSlot(
            id = "period_2",
            startMinutes = 11 * 60 + 31,
            endMinutes = 12 * 60 + 20,
            romanNumeral = "II",
            label = "2nd Period",
            timeRangeLabel = "11:31 AM – 12:20 PM",
            isBreakOrAssembly = false,
        ),
        BellSlot(
            id = "period_3",
            startMinutes = 12 * 60 + 21,
            endMinutes = 13 * 60 + 10,
            romanNumeral = "III",
            label = "3rd Period",
            timeRangeLabel = "12:21 PM – 01:10 PM",
            isBreakOrAssembly = false,
        ),
        BellSlot(
            id = "lunch_break",
            startMinutes = 13 * 60 + 11,
            endMinutes = 14 * 60,
            romanNumeral = null,
            label = "LUNCH BREAK",
            timeRangeLabel = "01:11 PM – 02:00 PM",
            isBreakOrAssembly = true,
        ),
        BellSlot(
            id = "period_4",
            startMinutes = 14 * 60 + 1,
            endMinutes = 14 * 60 + 50,
            romanNumeral = "IV",
            label = "4th Period",
            timeRangeLabel = "02:01 PM – 02:50 PM",
            isBreakOrAssembly = false,
        ),
        BellSlot(
            id = "period_5",
            startMinutes = 14 * 60 + 51,
            endMinutes = 15 * 60 + 40,
            romanNumeral = "V",
            label = "5th Period",
            timeRangeLabel = "02:51 PM – 03:40 PM",
            isBreakOrAssembly = false,
        ),
        BellSlot(
            id = "period_6",
            startMinutes = 15 * 60 + 41,
            endMinutes = 16 * 60 + 25,
            romanNumeral = "VI",
            label = "6th Period",
            timeRangeLabel = "03:41 PM – 04:25 PM",
            isBreakOrAssembly = false,
        ),
        BellSlot(
            id = "closing_assembly",
            startMinutes = 16 * 60 + 26,
            endMinutes = 16 * 60 + 30,
            romanNumeral = null,
            label = "Assembly",
            timeRangeLabel = "04:26 PM – 04:30 PM",
            isBreakOrAssembly = true,
        ),
    )

    private const val SCHOOL_START_MINUTE = 10 * 60 + 25 // 10:25 AM
    private const val SCHOOL_END_MINUTE = 16 * 60 + 30   // 04:30 PM

    fun statusForCalendar(calendar: Calendar): LivePeriodStatus {
        if (DateTimeUtils.isSunday(calendar)) {
            return LivePeriodStatus.Holiday
        }
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        val minute = calendar.get(Calendar.MINUTE)
        val second = calendar.get(Calendar.SECOND)
        val totalMinutes = hour * 60 + minute
        val totalSeconds = totalMinutes * 60 + second

        if (totalMinutes < SCHOOL_START_MINUTE) {
            return LivePeriodStatus.YetToStart
        }
        if (totalMinutes > SCHOOL_END_MINUTE) {
            return LivePeriodStatus.Hidden
        }

        val slot = dailySlots.firstOrNull { totalMinutes in it.startMinutes..it.endMinutes }
            ?: return LivePeriodStatus.Hidden

        val slotStartSec = slot.startMinutes * 60
        val slotEndSec = (slot.endMinutes + 1) * 60
        val progress = ((totalSeconds - slotStartSec).toFloat() / (slotEndSec - slotStartSec).coerceAtLeast(1))
            .coerceIn(0f, 1f)

        return LivePeriodStatus.ActiveSlot(slot = slot, progressFraction = progress)
    }

    /** Returns the next upcoming instructional period (I–VI) today, or null on Sunday or after Period VI ends. */
    fun nextUpcomingPeriodSlot(calendar: Calendar): BellSlot? {
        if (DateTimeUtils.isSunday(calendar)) return null
        val totalMinutes = calendar.get(Calendar.HOUR_OF_DAY) * 60 + calendar.get(Calendar.MINUTE)
        return dailySlots.firstOrNull { slot ->
            slot.romanNumeral != null && slot.startMinutes > totalMinutes
        }
    }

    /** Returns bell slots for the given day (1=Mon..7=Sun); empty on Sunday holiday. */
    fun slotsForDay(dayOfWeek: Int): List<BellSlot> =
        if (DateTimeUtils.isSunday(dayOfWeek)) emptyList() else dailySlots

    /** Returns the first instructional period of the day (Period I). */
    fun firstPeriodSlot(): BellSlot = dailySlots.first { it.romanNumeral == "I" }

    fun slotForRoman(roman: String): BellSlot? =
        dailySlots.firstOrNull { it.romanNumeral.equals(roman.trim(), ignoreCase = true) }

    fun formatLiveDate(calendar: Calendar): String {
        val fmt = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())
        return fmt.format(calendar.time)
    }

    fun formatLiveClockHms(calendar: Calendar): String {
        val fmt = SimpleDateFormat("hh:mm:ss", Locale.getDefault())
        return fmt.format(calendar.time)
    }

    fun formatLiveAmPm(calendar: Calendar): String {
        val fmt = SimpleDateFormat("a", Locale.getDefault())
        return fmt.format(calendar.time).uppercase(Locale.getDefault())
    }
}
