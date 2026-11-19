package com.example.ui.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    val hours = minutes / 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes % 60, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt().coerceIn(0, units.size - 1)
    return String.format(Locale.US, "%.1f %s", bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
}

fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    if (timestampMs <= 0L) return "Recently"
    val diff = (nowMs - timestampMs).coerceAtLeast(0L)
    val minuteMs = 60_000L
    val hourMs = 3_600_000L
    val dayMs = 86_400_000L
    return when {
        diff < minuteMs -> "Just now"
        diff < hourMs -> "${diff / minuteMs}m ago"
        diff < dayMs -> "${diff / hourMs}h ago"
        diff < 2 * dayMs -> "Yesterday"
        diff < 7 * dayMs -> "${diff / dayMs}d ago"
        else -> {
            val nowCal = Calendar.getInstance().apply { timeInMillis = nowMs }
            val thenCal = Calendar.getInstance().apply { timeInMillis = timestampMs }
            val pattern = if (nowCal.get(Calendar.YEAR) == thenCal.get(Calendar.YEAR)) {
                "MMM d"
            } else {
                "MMM d, yyyy"
            }
            SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestampMs))
        }
    }
}

fun formatClockMinutes(totalMinutes: Int): String {
    val norm = ((totalMinutes % 1440) + 1440) % 1440
    val hour24 = norm / 60
    val minute = norm % 60
    val amPm = if (hour24 >= 12) "PM" else "AM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.US, "%d:%02d %s", hour12, minute, amPm)
}

fun countWords(text: String): Int {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return 0
    return trimmed.split(Regex("\\s+")).count { it.isNotEmpty() }
}
