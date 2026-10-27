package com.example.data.model

/**
 * Single source of truth for video length buckets per Code Pack E1 and Spec Section 6.1 (R-18).
 */
enum class DurationBucket(val label: String, val minMs: Long, val maxMs: Long) {
    ALL("All", 0, Long.MAX_VALUE),
    UNDER_1M("< 1 min", 0, 60_000),
    M1_5("1–5 min", 60_000, 300_000),
    M5_20("5–20 min", 300_000, 1_200_000),
    M20_60("20–60 min", 1_200_000, 3_600_000),
    OVER_60("> 60 min", 3_600_000, Long.MAX_VALUE),
    UNKNOWN("Unknown", -1, -1);

    companion object {
        fun of(durationMs: Long?): DurationBucket = when {
            durationMs == null || durationMs <= 0 -> UNKNOWN
            durationMs < 60_000 -> UNDER_1M
            durationMs < 300_000 -> M1_5
            durationMs < 1_200_000 -> M5_20
            durationMs < 3_600_000 -> M20_60
            else -> OVER_60
        }
    }
}
