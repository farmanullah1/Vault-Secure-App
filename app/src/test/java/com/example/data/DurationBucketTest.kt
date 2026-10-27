package com.example.data

import com.example.data.model.DurationBucket
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Unit tests for DurationBucket boundaries per Spec Section 6.1, Section 57.1 and Code Pack E1.
 */
class DurationBucketTest {

    @Test
    fun boundaryTest_unknownDurations() {
        assertEquals(DurationBucket.UNKNOWN, DurationBucket.of(null))
        assertEquals(DurationBucket.UNKNOWN, DurationBucket.of(0L))
        assertEquals(DurationBucket.UNKNOWN, DurationBucket.of(-500L))
    }

    @Test
    fun boundaryTest_underOneMinute() {
        assertEquals(DurationBucket.UNDER_1M, DurationBucket.of(1L))
        assertEquals(DurationBucket.UNDER_1M, DurationBucket.of(30_000L))
        assertEquals(DurationBucket.UNDER_1M, DurationBucket.of(59_999L))
    }

    @Test
    fun boundaryTest_oneToFiveMinutes() {
        assertEquals(DurationBucket.M1_5, DurationBucket.of(60_000L))
        assertEquals(DurationBucket.M1_5, DurationBucket.of(150_000L))
        assertEquals(DurationBucket.M1_5, DurationBucket.of(299_999L))
    }

    @Test
    fun boundaryTest_fiveToTwentyMinutes() {
        assertEquals(DurationBucket.M5_20, DurationBucket.of(300_000L))
        assertEquals(DurationBucket.M5_20, DurationBucket.of(600_000L))
        assertEquals(DurationBucket.M5_20, DurationBucket.of(1_199_999L))
    }

    @Test
    fun boundaryTest_twentyToSixtyMinutes() {
        assertEquals(DurationBucket.M20_60, DurationBucket.of(1_200_000L))
        assertEquals(DurationBucket.M20_60, DurationBucket.of(2_400_000L))
        assertEquals(DurationBucket.M20_60, DurationBucket.of(3_599_999L))
    }

    @Test
    fun boundaryTest_overSixtyMinutes() {
        assertEquals(DurationBucket.OVER_60, DurationBucket.of(3_600_000L))
        assertEquals(DurationBucket.OVER_60, DurationBucket.of(7_200_000L))
        assertEquals(DurationBucket.OVER_60, DurationBucket.of(Long.MAX_VALUE))
    }
}
