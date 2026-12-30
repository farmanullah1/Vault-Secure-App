package com.example.data.health

import com.example.data.model.IntruderEventEntity
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import java.util.Calendar
import java.util.TimeZone

data class VaultYearMonth(val year: Int, val monthOneBased: Int) {
    fun plusMonths(delta: Int): VaultYearMonth {
        val total = (year * 12 + (monthOneBased - 1)) + delta
        val nextYear = Math.floorDiv(total, 12)
        val nextMonth = Math.floorMod(total, 12) + 1
        return VaultYearMonth(nextYear, nextMonth)
    }

    fun daysInMonth(timeZone: TimeZone = TimeZone.getDefault()): Int {
        val cal = Calendar.getInstance(timeZone).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthOneBased - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 0 for Sunday .. 6 for Saturday to align calendar grid rows. */
    fun firstDayOfWeekOffset(timeZone: TimeZone = TimeZone.getDefault()): Int {
        val cal = Calendar.getInstance(timeZone).apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthOneBased - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    companion object {
        fun fromEpochMs(epochMs: Long, timeZone: TimeZone = TimeZone.getDefault()): VaultYearMonth {
            val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMs }
            return VaultYearMonth(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
        }
    }
}

data class DayActivity(
    val dayOfMonth: Int,
    val mediaCount: Int,
    val noteCount: Int,
    val securityEventCount: Int,
    val mediaIds: List<Long>
) {
    val totalCount: Int get() = mediaCount + noteCount + securityEventCount

    val intensityTier: Int
        get() = when {
            totalCount <= 0 -> 0
            totalCount == 1 -> 1
            totalCount in 2..3 -> 2
            totalCount in 4..6 -> 3
            else -> 4
        }
}

data class MonthActivitySummary(
    val yearMonth: VaultYearMonth,
    val days: Map<Int, DayActivity>,
    val totalMedia: Int,
    val totalNotes: Int,
    val totalSecurityEvents: Int,
    val activeDays: Int
)

/**
 * Pure offline aggregator turning vault media and intruder event timestamps
 * into monthly calendar heatmaps and day-feed slices.
 */
object VaultActivityHeatmap {

    fun summarizeMonth(
        yearMonth: VaultYearMonth,
        mediaItems: List<VaultMediaItem>,
        intruderEvents: List<IntruderEventEntity>,
        isDecoy: Boolean,
        timeZone: TimeZone = TimeZone.getDefault()
    ): MonthActivitySummary {
        val cal = Calendar.getInstance(timeZone)
        val mediaByDay = mutableMapOf<Int, Int>()
        val notesByDay = mutableMapOf<Int, Int>()
        val secByDay = mutableMapOf<Int, Int>()
        val idsByDay = mutableMapOf<Int, MutableList<Long>>()

        var totalMedia = 0
        var totalNotes = 0
        var totalSec = 0

        mediaItems.forEach { item ->
            if (item.isTrash || item.dateAdded <= 0L) return@forEach
            cal.timeInMillis = item.dateAdded
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH) + 1
            if (y == yearMonth.year && m == yearMonth.monthOneBased) {
                val d = cal.get(Calendar.DAY_OF_MONTH)
                if (item.mediaType == MediaType.NOTE.name) {
                    notesByDay[d] = (notesByDay[d] ?: 0) + 1
                    totalNotes++
                } else {
                    mediaByDay[d] = (mediaByDay[d] ?: 0) + 1
                    totalMedia++
                }
                idsByDay.getOrPut(d) { mutableListOf() }.add(item.id)
            }
        }

        if (!isDecoy) {
            intruderEvents.forEach { event ->
                if (event.timestamp <= 0L) return@forEach
                cal.timeInMillis = event.timestamp
                val y = cal.get(Calendar.YEAR)
                val m = cal.get(Calendar.MONTH) + 1
                if (y == yearMonth.year && m == yearMonth.monthOneBased) {
                    val d = cal.get(Calendar.DAY_OF_MONTH)
                    secByDay[d] = (secByDay[d] ?: 0) + 1
                    totalSec++
                }
            }
        }

        val allActiveDays = (mediaByDay.keys + notesByDay.keys + secByDay.keys).sorted()
        val dayMap = linkedMapOf<Int, DayActivity>()
        allActiveDays.forEach { day ->
            dayMap[day] = DayActivity(
                dayOfMonth = day,
                mediaCount = mediaByDay[day] ?: 0,
                noteCount = notesByDay[day] ?: 0,
                securityEventCount = secByDay[day] ?: 0,
                mediaIds = idsByDay[day]?.toList().orEmpty()
            )
        }

        return MonthActivitySummary(
            yearMonth = yearMonth,
            days = dayMap,
            totalMedia = totalMedia,
            totalNotes = totalNotes,
            totalSecurityEvents = totalSec,
            activeDays = dayMap.size
        )
    }

    fun mediaForDay(
        yearMonth: VaultYearMonth,
        dayOfMonth: Int,
        mediaItems: List<VaultMediaItem>,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<VaultMediaItem> {
        val cal = Calendar.getInstance(timeZone)
        return mediaItems.filter { item ->
            if (item.isTrash || item.dateAdded <= 0L) return@filter false
            cal.timeInMillis = item.dateAdded
            cal.get(Calendar.YEAR) == yearMonth.year &&
                (cal.get(Calendar.MONTH) + 1) == yearMonth.monthOneBased &&
                cal.get(Calendar.DAY_OF_MONTH) == dayOfMonth
        }.sortedByDescending { it.dateAdded }
    }

    fun securityEventsForDay(
        yearMonth: VaultYearMonth,
        dayOfMonth: Int,
        intruderEvents: List<IntruderEventEntity>,
        isDecoy: Boolean,
        timeZone: TimeZone = TimeZone.getDefault()
    ): List<IntruderEventEntity> {
        if (isDecoy) return emptyList()
        val cal = Calendar.getInstance(timeZone)
        return intruderEvents.filter { ev ->
            if (ev.timestamp <= 0L) return@filter false
            cal.timeInMillis = ev.timestamp
            cal.get(Calendar.YEAR) == yearMonth.year &&
                (cal.get(Calendar.MONTH) + 1) == yearMonth.monthOneBased &&
                cal.get(Calendar.DAY_OF_MONTH) == dayOfMonth
        }.sortedByDescending { it.timestamp }
    }
}
