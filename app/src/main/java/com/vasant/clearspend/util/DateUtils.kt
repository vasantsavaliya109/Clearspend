package com.vasant.clearspend.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class DateRangePreset(val label: String) {
    TODAY("Today"),
    THIS_WEEK("This Week"),
    THIS_MONTH("This Month"),
    LAST_MONTH("Last Month"),
    THIS_YEAR("This Year"),
    ALL_TIME("All Time"),
    CUSTOM("Custom Range")
}

object DateUtils {

    /**
     * Converts a Material 3 DatePicker UTC midnight timestamp into local timezone date,
     * preserving the local hour/minute from [preserveTimeFromMillis] (or local noon if null).
     * Fixes off-by-one-day bugs across negative/positive UTC offsets.
     */
    fun utcPickerMillisToLocalDate(utcMillis: Long, preserveTimeFromMillis: Long? = null): Long {
        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val timeCal = Calendar.getInstance().apply {
            timeInMillis = preserveTimeFromMillis ?: System.currentTimeMillis()
        }
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
            if (preserveTimeFromMillis != null) {
                set(Calendar.HOUR_OF_DAY, timeCal.get(Calendar.HOUR_OF_DAY))
                set(Calendar.MINUTE, timeCal.get(Calendar.MINUTE))
                set(Calendar.SECOND, timeCal.get(Calendar.SECOND))
            } else {
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
            }
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /**
     * Converts a local timestamp into UTC midnight for initializing Material 3 DatePicker state accurately.
     */
    fun localMillisToUtcPickerMillis(localMillis: Long): Long {
        val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
    }

    fun startOfDay(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfDay(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun startOfWeek(millis: Long, firstDayOfWeek: Int = Calendar.MONDAY): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            this.firstDayOfWeek = firstDayOfWeek
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis > millis) {
            cal.add(Calendar.DAY_OF_YEAR, -7)
        }
        return cal.timeInMillis
    }

    fun endOfWeek(millis: Long, firstDayOfWeek: Int = Calendar.MONDAY): Long {
        val start = startOfWeek(millis, firstDayOfWeek)
        val cal = Calendar.getInstance().apply {
            timeInMillis = start
            add(Calendar.DAY_OF_YEAR, 6)
        }
        return endOfDay(cal.timeInMillis)
    }

    fun startOfMonth(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfMonth(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.DAY_OF_MONTH, getActualMaximum(Calendar.DAY_OF_MONTH))
        }
        return endOfDay(cal.timeInMillis)
    }

    fun startOfYear(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.MONTH, Calendar.JANUARY)
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfYear(millis: Long): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 31)
        }
        return endOfDay(cal.timeInMillis)
    }

    fun rangeForPreset(
        preset: DateRangePreset,
        nowMillis: Long = System.currentTimeMillis(),
        customStart: Long? = null,
        customEnd: Long? = null,
        firstDayOfWeek: Int = Calendar.MONDAY
    ): Pair<Long, Long> {
        return when (preset) {
            DateRangePreset.TODAY -> startOfDay(nowMillis) to endOfDay(nowMillis)
            DateRangePreset.THIS_WEEK -> startOfWeek(nowMillis, firstDayOfWeek) to endOfWeek(nowMillis, firstDayOfWeek)
            DateRangePreset.THIS_MONTH -> startOfMonth(nowMillis) to endOfMonth(nowMillis)
            DateRangePreset.LAST_MONTH -> {
                val cal = Calendar.getInstance().apply {
                    timeInMillis = nowMillis
                    add(Calendar.MONTH, -1)
                }
                startOfMonth(cal.timeInMillis) to endOfMonth(cal.timeInMillis)
            }
            DateRangePreset.THIS_YEAR -> startOfYear(nowMillis) to endOfYear(nowMillis)
            DateRangePreset.ALL_TIME -> 0L to Long.MAX_VALUE
            DateRangePreset.CUSTOM -> {
                val s = customStart?.let { startOfDay(it) } ?: startOfMonth(nowMillis)
                val e = customEnd?.let { endOfDay(it) } ?: endOfDay(nowMillis)
                s to e
            }
        }
    }

    fun formatDate(millis: Long, pattern: String = "dd MMM yyyy"): String {
        return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(millis))
    }

    fun formatShortDate(millis: Long): String {
        return SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(millis))
    }

    fun formatTime(millis: Long): String {
        return SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(millis))
    }

    fun formatDateTime(millis: Long, datePattern: String = "dd MMM yyyy"): String {
        return "${formatDate(millis, datePattern)} • ${formatTime(millis)}"
    }

    fun formatMonthYear(year: Int, monthZeroBased: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)
    }

    fun dayKey(millis: Long): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))
    }

    fun weekKey(millis: Long): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = millis
            firstDayOfWeek = Calendar.MONDAY
        }
        return "${cal.get(Calendar.YEAR)}-W${cal.get(Calendar.WEEK_OF_YEAR).toString().padStart(2, '0')}"
    }

    fun monthKey(millis: Long): String {
        return SimpleDateFormat("yyyy-MM", Locale.US).format(Date(millis))
    }

    fun periodKeyForFrequency(frequency: String, millis: Long): String = when (frequency) {
        "DAILY" -> dayKey(millis)
        "WEEKLY" -> weekKey(millis)
        "MONTHLY" -> monthKey(millis)
        else -> dayKey(millis)
    }

    fun nextDueDate(currentDueMillis: Long, frequency: String): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = currentDueMillis }
        when (frequency) {
            "DAILY" -> cal.add(Calendar.DAY_OF_YEAR, 1)
            "WEEKLY" -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            "MONTHLY" -> cal.add(Calendar.MONTH, 1)
            else -> cal.add(Calendar.MONTH, 1)
        }
        return cal.timeInMillis
    }

    fun daysInMonth(year: Int, monthZeroBased: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun firstDayOfMonthOffset(year: Int, monthZeroBased: Int, firstDayOfWeek: Int = Calendar.MONDAY): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return (dow - firstDayOfWeek + 7) % 7
    }

    fun millisForDate(year: Int, monthZeroBased: Int, dayOfMonth: Int): Long {
        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
