package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DateUtils {
    private const val DAY_KEY_PATTERN = "yyyy-MM-dd"
    private const val TIME_PATTERN = "HH:mm"
    private const val FULL_TIME_PATTERN = "yyyy-MM-dd HH:mm"
    private const val MONTH_DAY_PATTERN = "M月d日"

    fun todayKey(): String = formatDayKey(System.currentTimeMillis())

    fun yesterdayKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        return formatDayKey(cal.timeInMillis)
    }

    fun formatDayKey(timestamp: Long): String {
        return SimpleDateFormat(DAY_KEY_PATTERN, Locale.getDefault()).format(Date(timestamp))
    }

    fun formatTime(timestamp: Long): String {
        return SimpleDateFormat(TIME_PATTERN, Locale.getDefault()).format(Date(timestamp))
    }

    fun formatFullDateTime(timestamp: Long): String {
        return SimpleDateFormat(FULL_TIME_PATTERN, Locale.getDefault()).format(Date(timestamp))
    }

    fun formatMonthDay(dayKey: String): String {
        val date = parseDayKey(dayKey) ?: return dayKey
        return SimpleDateFormat(MONTH_DAY_PATTERN, Locale.getDefault()).format(date)
    }

    fun formatHeaderDate(timestamp: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val weekDay = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "星期一"
            Calendar.TUESDAY -> "星期二"
            Calendar.WEDNESDAY -> "星期三"
            Calendar.THURSDAY -> "星期四"
            Calendar.FRIDAY -> "星期五"
            Calendar.SATURDAY -> "星期六"
            Calendar.SUNDAY -> "星期日"
            else -> ""
        }
        return "${month}月${day}日 · $weekDay"
    }

    fun formatShortWeekLabel(dayKey: String): String {
        val date = parseDayKey(dayKey) ?: return ""
        val cal = Calendar.getInstance().apply { time = date }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "一"
            Calendar.TUESDAY -> "二"
            Calendar.WEDNESDAY -> "三"
            Calendar.THURSDAY -> "四"
            Calendar.FRIDAY -> "五"
            Calendar.SATURDAY -> "六"
            Calendar.SUNDAY -> "日"
            else -> ""
        }
    }

    fun formatDayNumber(dayKey: String): String {
        val date = parseDayKey(dayKey) ?: return ""
        val cal = Calendar.getInstance().apply { time = date }
        return cal.get(Calendar.DAY_OF_MONTH).toString()
    }

    fun friendlyDateLabel(dayKey: String): String {
        val today = todayKey()
        val yesterday = yesterdayKey()
        val md = formatMonthDay(dayKey)
        return when (dayKey) {
            today -> "今天 · $md"
            yesterday -> "昨天 · $md"
            else -> "$md · 周${formatShortWeekLabel(dayKey)}"
        }
    }

    fun parseDayKey(dayKey: String): Date? {
        return try {
            SimpleDateFormat(DAY_KEY_PATTERN, Locale.getDefault()).parse(dayKey)
        } catch (_: Exception) {
            null
        }
    }

    fun lastSevenDayKeys(): List<String> {
        val result = mutableListOf<String>()
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -6)
        repeat(7) {
            result.add(formatDayKey(cal.timeInMillis))
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return result
    }

    fun isTodayWeekend(): Boolean {
        val dayOfWeek = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        return dayOfWeek == Calendar.SATURDAY || dayOfWeek == Calendar.SUNDAY
    }

    fun currentDayOfYear(): Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)

    fun currentHourOfDay(): Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)

    fun calculateStreak(dayKeys: Set<String>): Int {
        if (dayKeys.isEmpty()) return 0
        val cal = Calendar.getInstance()
        val today = formatDayKey(cal.timeInMillis)
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val yesterday = formatDayKey(cal.timeInMillis)

        val startCal = Calendar.getInstance()
        when {
            dayKeys.contains(today) -> { /* start from today */ }
            dayKeys.contains(yesterday) -> startCal.add(Calendar.DAY_OF_YEAR, -1)
            else -> return 0
        }

        var streak = 0
        while (dayKeys.contains(formatDayKey(startCal.timeInMillis))) {
            streak++
            startCal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }
}
