package com.example.ui.player

import androidx.media3.common.PlaybackException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * ErrorRecoveryTest per Master Spec 04 §X-U:
 * Proves that:
 * - Offline storage state maps to storage category
 * - File not found maps to missing category without software decode fallback
 * - Decoder errors indicate hardware failure with canTrySoftware = true
 * - Malformed formats indicate format failure with canTrySoftware = true
 */
@RunWith(RobolectricTestRunner::class)
class ErrorRecoveryTest {

    @Test
    fun offlineStorageMapsCorrectly() {
        val err = PlayerErrorMapper.mapError(null, offline = true)
        assertEquals("storage", err.category)
        assertEquals("SD card not available", err.message)
        assertFalse(err.canTrySoftware)
    }

    @Test
    fun fileNotFoundMapsToMissingWithoutSoftwareFallback() {
        val ex = PlaybackException("Not found", null, PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND)
        val err = PlayerErrorMapper.mapError(ex, offline = false)

        assertEquals("missing", err.category)
        assertFalse(err.canTrySoftware)
    }

    @Test
    fun decoderErrorOffersSoftwareDecodeFallback() {
        val ex = PlaybackException("Decoder fail", null, PlaybackException.ERROR_CODE_DECODER_INIT_FAILED)
        val err = PlayerErrorMapper.mapError(ex, offline = false)

        assertEquals("decoder", err.category)
        assertTrue(err.canTrySoftware)
        assertTrue(err.canRetry)
    }

    @Test
    fun formatUnsupportedOffersSoftwareDecodeFallback() {
        val ex = PlaybackException("Format fail", null, PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED)
        val err = PlayerErrorMapper.mapError(ex, offline = false)

        assertEquals("format", err.category)
        assertTrue(err.canTrySoftware)
    }
}
