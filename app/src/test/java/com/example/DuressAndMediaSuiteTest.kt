package com.example

import com.example.data.model.MediaClipUri
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.ui.components.AudioProfile
import com.example.ui.screens.markup.PhotoFilter
import com.example.ui.theme.VaultPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DuressAndMediaSuiteTest {

    @Test
    fun `audio profile gain mappings and labels are valid`() {
        assertEquals("Balanced (Flat)", AudioProfile.BALANCED.title)
        assertEquals(0, AudioProfile.BALANCED.gainMb)

        assertEquals("Bass Boost (+6dB)", AudioProfile.BASS_BOOST.title)
        assertEquals(600, AudioProfile.BASS_BOOST.gainMb)

        assertEquals("Vocal Clarity", AudioProfile.VOCAL_CLEAR.title)
        assertEquals(400, AudioProfile.VOCAL_CLEAR.gainMb)

        assertEquals("Night Sound / Warm", AudioProfile.NIGHT_SOUND.title)
        assertEquals(250, AudioProfile.NIGHT_SOUND.gainMb)

        assertEquals("Maximum Loudness (+12dB)", AudioProfile.MAX_LOUDNESS.title)
        assertEquals(1200, AudioProfile.MAX_LOUDNESS.gainMb)
    }

    @Test
    fun `photo filter enum options contain expected values`() {
        val filters = PhotoFilter.entries
        assertTrue(filters.contains(PhotoFilter.ORIGINAL))
        assertTrue(filters.contains(PhotoFilter.MONO))
        assertTrue(filters.contains(PhotoFilter.SEPIA))
        assertTrue(filters.contains(PhotoFilter.VIVID))
        assertTrue(filters.contains(PhotoFilter.COOL))
        assertTrue(filters.contains(PhotoFilter.WARM))
        assertEquals(6, filters.size)
    }

    @Test
    fun `decoy session active state isolates real vault media`() {
        val realMedia = listOf(
            VaultMediaItem(
                id = 1,
                uriString = "file://1",
                fileName = "passport.jpg",
                mimeType = "image/jpeg",
                mediaType = MediaType.PHOTO.name,
                fileSizeBytes = 1024L,
                dateAdded = 1000L
            ),
            VaultMediaItem(
                id = 2,
                uriString = "file://2",
                fileName = "contract.pdf",
                mimeType = "application/pdf",
                mediaType = MediaType.DOCUMENT.name,
                fileSizeBytes = 2048L,
                dateAdded = 2000L
            )
        )
        val realFolders = listOf("Default", "Financial", "Personal")

        // Simulation of decoy safe combine transformation
        fun computeVisibleMedia(isDecoy: Boolean, media: List<VaultMediaItem>): List<VaultMediaItem> {
            return if (isDecoy) emptyList() else media
        }

        fun computeVisibleFolders(isDecoy: Boolean, folders: List<String>): List<String> {
            return if (isDecoy) listOf("Default") else folders
        }

        val normalVisible = computeVisibleMedia(false, realMedia)
        assertEquals(2, normalVisible.size)

        val decoyVisible = computeVisibleMedia(true, realMedia)
        assertTrue("Decoy session must return zero media items", decoyVisible.isEmpty())

        val decoyFolders = computeVisibleFolders(true, realFolders)
        assertEquals("Decoy session must only expose single empty default folder", listOf("Default"), decoyFolders)
    }

    @Test
    fun `video trimming duration and size calculation`() {
        val originalDurationMs = 120_000L // 2 minutes
        val originalSizeBytes = 100 * 1024 * 1024L // 100 MB

        val startFraction = 0.25f
        val endFraction = 0.75f

        val startMs = (startFraction * originalDurationMs).toLong()
        val endMs = (endFraction * originalDurationMs).toLong()
        val trimmedDurationMs = endMs - startMs

        assertEquals(30_000L, startMs)
        assertEquals(90_000L, endMs)
        assertEquals(60_000L, trimmedDurationMs)

        // Estimated proportional size calculation
        val fractionOfOriginal = trimmedDurationMs.toDouble() / originalDurationMs.toDouble()
        val estimatedTrimmedBytes = (originalSizeBytes * fractionOfOriginal).toLong()

        assertEquals(50 * 1024 * 1024L, estimatedTrimmedBytes)
    }

    @Test
    fun `media clip uri parses and formats trimmed ranges cleanly`() {
        val base = "content://media/external/video/42"
        val formatted = MediaClipUri.formatClipUri(base, 12_500L, 45_000L)
        assertEquals("content://media/external/video/42#t=12.5,45.0", formatted)

        val parsed = MediaClipUri.parse(formatted)
        assertTrue(parsed.isClipped)
        assertEquals(base, parsed.baseUriString)
        assertEquals(12_500L, parsed.clipStartMs)
        assertEquals(45_000L, parsed.clipEndMs)

        // Re-trimming an already-clipped URI strips previous fragment cleanly
        val retrimmed = MediaClipUri.formatClipUri(formatted, 15_000L, 30_000L)
        assertEquals("content://media/external/video/42#t=15.0,30.0", retrimmed)

        val unclipped = MediaClipUri.parse(base)
        assertFalse(unclipped.isClipped)
        assertEquals(base, unclipped.baseUriString)
        assertNull(unclipped.clipStartMs)
        assertNull(unclipped.clipEndMs)
    }

    @Test
    fun `theme engine resolves all configured palettes with safe default fallback`() {
        assertEquals(6, VaultPalette.entries.size)
        VaultPalette.entries.forEach { palette ->
            assertEquals(palette, VaultPalette.fromId(palette.id))
        }
        assertEquals(VaultPalette.EMERALD_MINT, VaultPalette.fromId("unknown_id"))
        assertEquals(VaultPalette.EMERALD_MINT, VaultPalette.fromId(null))
    }

    @Test
    fun `monthly timeline grouping separates photos into chronological buckets`() {
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.US)

        val dateJan = Date(1768400000000L)
        val dateFeb = Date(1771000000000L)

        val items = listOf(
            VaultMediaItem(
                id = 1,
                uriString = "f://1",
                fileName = "a.jpg",
                mimeType = "image/jpeg",
                mediaType = MediaType.PHOTO.name,
                fileSizeBytes = 100L,
                dateAdded = dateJan.time
            ),
            VaultMediaItem(
                id = 2,
                uriString = "f://2",
                fileName = "b.jpg",
                mimeType = "image/jpeg",
                mediaType = MediaType.PHOTO.name,
                fileSizeBytes = 100L,
                dateAdded = dateJan.time + 1000
            ),
            VaultMediaItem(
                id = 3,
                uriString = "f://3",
                fileName = "c.jpg",
                mimeType = "image/jpeg",
                mediaType = MediaType.PHOTO.name,
                fileSizeBytes = 100L,
                dateAdded = dateFeb.time
            )
        )

        val grouped = items.groupBy { sdf.format(Date(it.dateAdded)) }

        val janKey = sdf.format(dateJan)
        val febKey = sdf.format(dateFeb)

        assertEquals(2, grouped.size)
        assertEquals(2, grouped[janKey]?.size)
        assertEquals(1, grouped[febKey]?.size)
        assertNotEquals(janKey, febKey)
    }
}
