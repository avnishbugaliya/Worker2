package com.example.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object TimeUtils {
    fun formatClockTime(millis: Long): String {
        val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatDateShort(millis: Long): String {
        val target = Calendar.getInstance().apply { timeInMillis = millis }
        val today = Calendar.getInstance()
        val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }

        return when {
            sameDay(target, today) -> "Today"
            sameDay(target, tomorrow) -> "Tomorrow"
            else -> SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date(millis))
        }
    }

    fun formatDateTimeCompact(millis: Long): String {
        return "${formatDateShort(millis)} · ${formatClockTime(millis)}"
    }

    fun formatLogTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatFullTimestamp(millis: Long): String {
        val sdf = SimpleDateFormat("MMM d, yyyy · hh:mm:ss a", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatCountdownParts(targetMillis: Long, nowMillis: Long): Triple<Long, Long, Long> {
        val remainingSec = ((targetMillis - nowMillis) / 1_000L).coerceAtLeast(0L)
        val hours = remainingSec / 3_600L
        val minutes = (remainingSec % 3_600L) / 60L
        val seconds = remainingSec % 60L
        return Triple(hours, minutes, seconds)
    }

    fun formatCountdownCompact(targetMillis: Long, nowMillis: Long): String {
        val diff = targetMillis - nowMillis
        if (diff <= 0L) return "Due now"
        val (h, m, s) = formatCountdownParts(targetMillis, nowMillis)
        return when {
            h >= 24L -> {
                val days = h / 24L
                val remH = h % 24L
                "${days}d ${remH}h"
            }
            h > 0L -> "%02d:%02d:%02d".format(h, m, s)
            else -> "%02d:%02d".format(m, s)
        }
    }

    fun formatLatency(latencyMs: Long): String {
        return when {
            latencyMs <= 0L -> "—"
            latencyMs < 1_000L -> "${latencyMs}ms"
            else -> "%.2fs".format(latencyMs / 1_000.0)
        }
    }

    fun nextOccurrenceMillis(hourOfDay: Int, minute: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis <= nowMillis + 30_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return cal.timeInMillis
    }

    fun plusHoursMillis(hours: Int, nowMillis: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.HOUR_OF_DAY, hours)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    private fun sameDay(a: Calendar, b: Calendar): Boolean =
        a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
            a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}
