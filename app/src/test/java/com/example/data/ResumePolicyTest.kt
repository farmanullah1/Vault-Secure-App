package com.example.data

import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.ResumePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for ResumePolicy per Spec Section 6.2, Section 57.1 and Code Pack F1.
 */
class ResumePolicyTest {

    @Test
    fun resumePosition_returnsNullWhenUnderTenSeconds() {
        val memory = PlaybackMemoryEntity(
            mediaId = 1L,
            positionMs = 9_999L,
            durationMs = 120_000L,
            finished = false
        )
        assertNull(ResumePolicy.resumePosition(memory, 120_000L))
    }

    @Test
    fun resumePosition_returnsPositionWhenWithinValidRange() {
        val memory = PlaybackMemoryEntity(
            mediaId = 1L,
            positionMs = 15_000L,
            durationMs = 120_000L,
            finished = false
        )
        assertEquals(15_000L, ResumePolicy.resumePosition(memory, 120_000L))
    }

    @Test
    fun resumePosition_returnsNullWhenAtOrBeyondNinetyFivePercent() {
        // 95% of 100_000 is 95_000
        val memory = PlaybackMemoryEntity(
            mediaId = 1L,
            positionMs = 95_000L,
            durationMs = 100_000L,
            finished = false
        )
        assertNull(ResumePolicy.resumePosition(memory, 100_000L))
    }

    @Test
    fun resumePosition_returnsNullWhenAlreadyMarkedFinished() {
        val memory = PlaybackMemoryEntity(
            mediaId = 1L,
            positionMs = 30_000L,
            durationMs = 100_000L,
            finished = true
        )
        assertNull(ResumePolicy.resumePosition(memory, 100_000L))
    }

    @Test
    fun shouldMarkFinished_testsBoundary() {
        assertFalse(ResumePolicy.shouldMarkFinished(94_999L, 100_000L))
        assertTrue(ResumePolicy.shouldMarkFinished(95_000L, 100_000L))
        assertTrue(ResumePolicy.shouldMarkFinished(99_000L, 100_000L))
    }
}
