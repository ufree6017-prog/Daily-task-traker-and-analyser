package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

object DateUtils {
  private const val MILLIS_PER_DAY = 86_400_000L

  fun todayEpochDay(): Long = calendarToEpochDay(Calendar.getInstance())

  fun calendarToEpochDay(calendar: Calendar): Long {
    val noon = (calendar.clone() as Calendar).apply {
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val offset = noon.timeZone.getOffset(noon.timeInMillis)
    return (noon.timeInMillis + offset) / MILLIS_PER_DAY
  }

  fun epochDayToCalendar(epochDay: Long): Calendar {
    // Extract UTC Y/M/D from the epoch day cleanly using GMT
    val gmt = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
      timeInMillis = epochDay * MILLIS_PER_DAY + (MILLIS_PER_DAY / 2)
    }
    return Calendar.getInstance().apply {
      set(Calendar.YEAR, gmt.get(Calendar.YEAR))
      set(Calendar.MONTH, gmt.get(Calendar.MONTH))
      set(Calendar.DAY_OF_MONTH, gmt.get(Calendar.DAY_OF_MONTH))
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
  }

  fun weekRange(anchorEpochDay: Long): Pair<Long, Long> {
    val cal = epochDayToCalendar(anchorEpochDay)
    cal.firstDayOfWeek = Calendar.MONDAY
    val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
    val diffFromMonday =
      if (dayOfWeek == Calendar.SUNDAY) 6 else dayOfWeek - Calendar.MONDAY
    val start = anchorEpochDay - diffFromMonday
    val end = start + 6
    return start to end
  }

  fun monthRange(anchorEpochDay: Long): Pair<Long, Long> {
    val cal = epochDayToCalendar(anchorEpochDay)
    val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    val start = calendarToEpochDay(cal)
    cal.set(Calendar.DAY_OF_MONTH, maxDay)
    val end = calendarToEpochDay(cal)
    return start to end
  }

  fun shiftMonth(anchorEpochDay: Long, deltaMonths: Int): Long {
    val cal = epochDayToCalendar(anchorEpochDay)
    cal.set(Calendar.DAY_OF_MONTH, 1)
    cal.add(Calendar.MONTH, deltaMonths)
    return calendarToEpochDay(cal)
  }

  fun formatDayLabel(epochDay: Long, today: Long = todayEpochDay()): String {
    return when (epochDay) {
      today -> "Today"
      today - 1 -> "Yesterday"
      today + 1 -> "Tomorrow"
      else -> {
        val fmt = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
        fmt.format(epochDayToCalendar(epochDay).time)
      }
    }
  }

  fun formatShortDayName(epochDay: Long): String {
    val fmt = SimpleDateFormat("EEE", Locale.getDefault())
    return fmt.format(epochDayToCalendar(epochDay).time)
  }

  fun formatWeekRange(startEpochDay: Long, endEpochDay: Long): String {
    val startFmt = SimpleDateFormat("MMM d", Locale.getDefault())
    val endFmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
    return "${startFmt.format(epochDayToCalendar(startEpochDay).time)} – ${endFmt.format(epochDayToCalendar(endEpochDay).time)}"
  }

  fun formatMonthTitle(anchorEpochDay: Long): String {
    val fmt = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
    return fmt.format(epochDayToCalendar(anchorEpochDay).time)
  }

  fun formatFullDate(epochDay: Long): String {
    val fmt = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault())
    return fmt.format(epochDayToCalendar(epochDay).time)
  }

  fun formatMinutes(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val hrs = safe / 60
    val mins = safe % 60
    return when {
      hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
      hrs > 0 -> "${hrs}h"
      else -> "${mins}m"
    }
  }

  fun daysBetweenInclusive(startEpochDay: Long, endEpochDay: Long): List<Long> {
    if (endEpochDay < startEpochDay) return emptyList()
    return (startEpochDay..endEpochDay).toList()
  }
}
