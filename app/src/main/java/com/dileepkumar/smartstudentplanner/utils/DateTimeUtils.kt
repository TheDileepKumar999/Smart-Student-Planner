package com.dileepkumar.smartstudentplanner.utils

import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

object DateTimeUtils {
    private val TIME_FORMAT_24 = SimpleDateFormat("HH:mm", Locale.US)
    private val TIME_FORMAT_12 = SimpleDateFormat("hh:mm a", Locale.US)
    private val DATE_FORMAT = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val DISPLAY_DATE_FORMAT = SimpleDateFormat("EEE, dd MMM yyyy", Locale.US)
    private val SHORT_DATE_FORMAT = SimpleDateFormat("dd MMM", Locale.US)

    /**
     * Returns today's day of week matching 1 = Monday ... 7 = Sunday
     */
    fun getTodayDayOfWeek(): Int {
        val calendar = Calendar.getInstance()
        val dow = calendar.get(Calendar.DAY_OF_WEEK)
        // Calendar.SUNDAY = 1, MONDAY = 2, ... SATURDAY = 7
        return if (dow == Calendar.SUNDAY) 7 else dow - 1
    }

    /**
     * Returns tomorrow's day of week (1..7)
     */
    fun getTomorrowDayOfWeek(): Int {
        val today = getTodayDayOfWeek()
        return if (today == 7) 1 else today + 1
    }

    fun getDayName(dayOfWeek: Int): String {
        return when (dayOfWeek) {
            1 -> "Monday"
            2 -> "Tuesday"
            3 -> "Wednesday"
            4 -> "Thursday"
            5 -> "Friday"
            6 -> "Saturday"
            7 -> "Sunday"
            else -> "Unknown"
        }
    }

    fun getTodayDateString(): String {
        return DATE_FORMAT.format(Date())
    }

    fun formatDate(timestamp: Long): String {
        return DISPLAY_DATE_FORMAT.format(Date(timestamp))
    }

    fun formatShortDate(timestamp: Long): String {
        return SHORT_DATE_FORMAT.format(Date(timestamp))
    }

    fun formatTime12Hour(time24: String): String {
        return try {
            val date = TIME_FORMAT_24.parse(time24)
            if (date != null) TIME_FORMAT_12.format(date) else time24
        } catch (e: Exception) {
            time24
        }
    }

    /**
     * Checks if current time is within or before startTime
     */
    fun isTimeInPast(time24: String): Boolean {
        return try {
            val nowCal = Calendar.getInstance()
            val currentMinutes = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)

            val parts = time24.split(":")
            val targetMinutes = parts[0].toInt() * 60 + parts[1].toInt()
            currentMinutes > targetMinutes
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Returns the number of minutes from startOfDay for HH:mm
     */
    fun timeToMinutes(time24: String): Int {
        val parts = time24.split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    /**
     * Calculates days remaining from today until target timestamp
     */
    fun getDaysRemaining(targetTimestamp: Long): Long {
        val now = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val target = Calendar.getInstance().apply {
            timeInMillis = targetTimestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val diff = target - now
        return TimeUnit.MILLISECONDS.toDays(diff)
    }

    fun getStartOfTodayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun getStartOfTomorrowMillis(): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun getEndOfTomorrowMillis(): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }
}
