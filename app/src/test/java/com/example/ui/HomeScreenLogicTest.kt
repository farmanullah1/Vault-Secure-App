package com.example.ui

import com.example.data.model.MediaType
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.VaultMediaItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeScreenLogicTest {

    private val sampleItems = listOf(
        VaultMediaItem(id = 1, uriString = "uri1", fileName = "photo1.jpg", mimeType = "image/jpeg", mediaType = MediaType.PHOTO.name, fileSizeBytes = 1024),
        VaultMediaItem(id = 2, uriString = "uri2", fileName = "video1.mp4", mimeType = "video/mp4", mediaType = MediaType.VIDEO.name, fileSizeBytes = 50000, durationMs = 120_000L),
        VaultMediaItem(id = 3, uriString = "uri3", fileName = "video2.mp4", mimeType = "video/mp4", mediaType = MediaType.VIDEO.name, fileSizeBytes = 30000, durationMs = 60_000L),
        VaultMediaItem(id = 4, uriString = "uri4", fileName = "song1.mp3", mimeType = "audio/mpeg", mediaType = MediaType.AUDIO.name, fileSizeBytes = 5000),
        VaultMediaItem(id = 5, uriString = "uri5", fileName = "note1.txt", mimeType = "text/plain", mediaType = MediaType.NOTE.name, fileSizeBytes = 200)
    )

    @Test
    fun categoryCounts_correctlyCalculated() {
        val photos = sampleItems.count { it.mediaType == MediaType.PHOTO.name }
        val videos = sampleItems.count { it.mediaType == MediaType.VIDEO.name }
        val audio = sampleItems.count { it.mediaType == MediaType.AUDIO.name }
        val docs = sampleItems.count { it.mediaType == MediaType.DOCUMENT.name || it.mediaType == MediaType.NOTE.name }

        assertEquals(1, photos)
        assertEquals(2, videos)
        assertEquals(1, audio)
        assertEquals(1, docs)
    }

    @Test
    fun continueWatchingFilter_filtersUnfinishedVideosOverThreshold() {
        val memories = mapOf(
            2L to PlaybackMemoryEntity(mediaId = 2, positionMs = 45_000L, durationMs = 120_000L, finished = false, updatedAt = 1000L),
            3L to PlaybackMemoryEntity(mediaId = 3, positionMs = 58_000L, durationMs = 60_000L, finished = true, updatedAt = 2000L) // finished!
        )

        val continueWatching = sampleItems.filter { item ->
            if (item.mediaType != MediaType.VIDEO.name) return@filter false
            val mem = memories[item.id]
            mem != null && !mem.finished && mem.positionMs >= 10_000L
        }

        assertEquals(1, continueWatching.size)
        assertEquals(2L, continueWatching[0].id)
    }
}
