package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Playback memory for videos (and long audio) per Code Pack F1 and Spec Section 6.2.
 * Records playback position, completion status, and audio/subtitle preferences.
 */
@Entity(
    tableName = "playback_memory",
    indices = [Index(value = ["updatedAt"])]
)
data class PlaybackMemoryEntity(
    @PrimaryKey
    val mediaId: Long,
    val positionMs: Long,
    val durationMs: Long,
    val finished: Boolean,
    val speed: Float = 1f,
    val aspectMode: Int = 0,
    val audioTrackId: String? = null,
    val subtitleTrackId: String? = null,
    val subtitleOffsetMs: Long = 0,
    val loopMode: Int = 0,
    val lastPdfPage: Int = 0,
    val pdfPageCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

enum class ResumeMode {
    ASK,
    ALWAYS,
    NEVER
}

object ResumePolicy {
    const val MIN_MS = 10_000L
    const val FINISHED_FRACTION = 0.95
    const val SAVE_EVERY_MS = 5_000L

    /**
     * Returns the resume position, or null when the video must start at 0.
     * Conforms to Spec Section 6.2 (< 10s or >= 95% rules).
     */
    fun resumePosition(memory: PlaybackMemoryEntity?, durationMs: Long): Long? {
        if (memory == null || memory.finished || durationMs <= 0) return null
        if (memory.positionMs < MIN_MS) return null
        if (memory.positionMs >= durationMs * FINISHED_FRACTION) return null
        return memory.positionMs
    }

    fun shouldMarkFinished(pos: Long, dur: Long): Boolean {
        return dur > 0 && pos >= dur * FINISHED_FRACTION
    }
}
