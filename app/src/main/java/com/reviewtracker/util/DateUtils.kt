package com.reviewtracker.util

import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

object DateUtils {
    private val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    fun formatDate(timestamp: Long): String = dateFormat.format(Date(timestamp))

    fun formatDateTime(timestamp: Long): String = dateTimeFormat.format(Date(timestamp))

    fun daysFromNow(timestamp: Long): Long {
        val diff = timestamp - System.currentTimeMillis()
        return TimeUnit.MILLISECONDS.toDays(diff)
    }

    fun daysAgo(timestamp: Long): Long {
        val diff = System.currentTimeMillis() - timestamp
        return TimeUnit.MILLISECONDS.toDays(diff)
    }

    fun getDeadlineText(deadlineTimestamp: Long): String {
        val days = daysFromNow(deadlineTimestamp)
        return when {
            days < -1 -> "Overdue by ${-days} days"
            days == -1L -> "Overdue by 1 day"
            days == 0L -> "Due today"
            days == 1L -> "Due tomorrow"
            else -> "Due in $days days"
        }
    }

    fun isOverdue(timestamp: Long): Boolean = timestamp < System.currentTimeMillis()

    fun isDueSoon(timestamp: Long, withinDays: Int = 2): Boolean {
        val days = daysFromNow(timestamp)
        return days in 0..withinDays
    }

    fun addDays(timestamp: Long, days: Int): Long {
        return timestamp + (days.toLong() * 24 * 60 * 60 * 1000)
    }

    fun startOfDay(timestamp: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timestamp
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun todayStartOfDay(): Long = startOfDay(System.currentTimeMillis())
}
