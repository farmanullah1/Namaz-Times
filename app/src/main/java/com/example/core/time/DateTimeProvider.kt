package com.example.core.time

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Single source of "now" for the app so countdowns, date boundaries and Quran resets
 * are computed from one consistent clock and can be controlled in tests.
 */
interface DateTimeProvider {
    fun now(): Instant
    fun deviceZone(): ZoneId
    fun today(): LocalDate = now().atZone(deviceZone()).toLocalDate()
}

object SystemDateTimeProvider : DateTimeProvider {
    override fun now(): Instant = Instant.now()
    override fun deviceZone(): ZoneId = ZoneId.systemDefault()
}

/** Formats an instant as a 12-hour or 24-hour wall-clock label. */
fun formatClock(instant: Instant, zone: ZoneId, use24Hour: Boolean = false): String {
    val time = instant.atZone(zone).toLocalTime()
    return formatClock(time, use24Hour)
}

fun formatClock(hour: Int, minute: Int, use24Hour: Boolean = false): String {
    if (use24Hour) {
        return String.format(java.util.Locale.US, "%02d:%02d", hour, minute)
    }
    val hour12 = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val suffix = if (hour < 12) "AM" else "PM"
    return String.format(java.util.Locale.US, "%d:%02d %s", hour12, minute, suffix)
}

fun formatClock(time: java.time.LocalTime, use24Hour: Boolean = false): String =
    formatClock(time.hour, time.minute, use24Hour)

fun formatDuration(millis: Long): String {
    val totalSeconds = (millis / 1000).coerceAtLeast(0)
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(java.util.Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun Double.safeRoundToInt(fallback: Int = 0): Int =
    if (isFinite()) kotlin.math.round(this).toInt() else fallback

fun Float.safeRoundToInt(fallback: Int = 0): Int =
    if (isFinite()) kotlin.math.round(this).toInt() else fallback
