package com.example.core

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Pure Kotlin Calendar-based local date helper compatible with Android API 24+.
 */
object DateUtil {
    private val isoFormat get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val displayFullFormat get() = SimpleDateFormat("EEEE, MMM d", Locale.US)
    private val displayShortFormat get() = SimpleDateFormat("MMM d", Locale.US)
    private val monthYearFormat get() = SimpleDateFormat("MMMM yyyy", Locale.US)
    private val dayLetterFormat get() = SimpleDateFormat("EEE", Locale.US)
    private val timeFormat get() = SimpleDateFormat("h:mm a", Locale.US)

    fun todayIso(): String = isoFormat.format(Date())

    fun parseIso(dateIso: String): Calendar {
        val cal = Calendar.getInstance()
        val parsed = runCatching { isoFormat.parse(dateIso) }.getOrNull() ?: Date()
        cal.time = parsed
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun formatIso(cal: Calendar): String = isoFormat.format(cal.time)

    fun addDays(dateIso: String, deltaDays: Int): String {
        val cal = parseIso(dateIso)
        cal.add(Calendar.DAY_OF_YEAR, deltaDays)
        return formatIso(cal)
    }

    fun formatDisplayFull(dateIso: String): String = displayFullFormat.format(parseIso(dateIso).time)

    fun formatDisplayShort(dateIso: String): String = displayShortFormat.format(parseIso(dateIso).time)

    fun formatDayShort(dateIso: String): String = dayLetterFormat.format(parseIso(dateIso).time)

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return monthYearFormat.format(cal.time)
    }

    fun formatTime(timestampMillis: Long): String = timeFormat.format(Date(timestampMillis))

    fun formatMinutesAsHours(minutes: Int): String {
        val h = minutes / 60
        val m = minutes % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }

    fun formatClockWindow(startHour: Int, startMin: Int, endHour: Int, endMin: Int): String {
        fun fmt(h: Int, m: Int): String {
            val suffix = if (h % 24 >= 12) "PM" else "AM"
            val hour12 = when (val mod = h % 12) {
                0 -> 12
                else -> mod
            }
            return if (m == 0) "$hour12 $suffix" else "$hour12:${m.toString().padStart(2, '0')} $suffix"
        }
        return "${fmt(startHour, startMin)} – ${fmt(endHour, endMin)}"
    }

    fun currentYearMonth(): Pair<Int, Int> {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun yearMonthOf(dateIso: String): Pair<Int, Int> {
        val cal = parseIso(dateIso)
        return cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): List<String> {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val max = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (1..max).map { day ->
            cal.set(Calendar.DAY_OF_MONTH, day)
            formatIso(cal)
        }
    }

    /**
     * Offset (0..6) of the first day of the given month relative to startWeekday (Calendar.MONDAY=2, SUNDAY=1, etc.)
     */
    fun firstDayOffsetInMonth(year: Int, monthZeroBased: Int, startWeekday: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val dow = cal.get(Calendar.DAY_OF_WEEK) // 1..7 (Sun..Sat)
        return (dow - startWeekday + 7) % 7
    }

    fun weekdayHeaders(startWeekday: Int): List<String> {
        val labels = listOf("S", "M", "T", "W", "T", "F", "S") // index 0=Sun..6=Sat
        val startIdx = (startWeekday - 1).coerceIn(0, 6)
        return (0..6).map { labels[(startIdx + it) % 7] }
    }

    /**
     * Maps a date ISO string to a repeating split day 1..7 based on preferred starting weekday.
     * Example: if startWeekday = Calendar.MONDAY (2), Mon=1, Tue=2, ..., Sun=7.
     */
    fun splitDayForDate(dateIso: String, startWeekday: Int = Calendar.MONDAY): Int {
        val cal = parseIso(dateIso)
        val dow = cal.get(Calendar.DAY_OF_WEEK) // 1..7
        return ((dow - startWeekday + 7) % 7) + 1
    }

    fun startOfWeekIso(dateIso: String, startWeekday: Int = Calendar.MONDAY): String {
        val offset = splitDayForDate(dateIso, startWeekday) - 1
        return addDays(dateIso, -offset)
    }

    fun weekDatesIso(dateIso: String, startWeekday: Int = Calendar.MONDAY): List<String> {
        val start = startOfWeekIso(dateIso, startWeekday)
        return (0..6).map { addDays(start, it) }
    }

    fun recentDaysIso(endDateIso: String, count: Int): List<String> =
        ((count - 1) downTo 0).map { addDays(endDateIso, -it) }

    fun daysBetweenInclusive(startIso: String, endIso: String): List<String> {
        val start = parseIso(startIso)
        val end = parseIso(endIso)
        if (start.after(end)) return listOf(endIso)
        val out = mutableListOf<String>()
        var guard = 0
        while (!start.after(end) && guard < 1500) {
            out.add(formatIso(start))
            start.add(Calendar.DAY_OF_YEAR, 1)
            guard++
        }
        return out
    }

    fun weekdayName(calConst: Int): String = when (calConst) {
        Calendar.SUNDAY -> "Sunday"
        Calendar.MONDAY -> "Monday"
        Calendar.TUESDAY -> "Tuesday"
        Calendar.WEDNESDAY -> "Wednesday"
        Calendar.THURSDAY -> "Thursday"
        Calendar.FRIDAY -> "Friday"
        Calendar.SATURDAY -> "Saturday"
        else -> "Monday"
    }
}
