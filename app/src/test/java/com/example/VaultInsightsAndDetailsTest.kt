package com.example

import com.example.data.duplicate.DuplicateFinder
import com.example.data.health.AlbumInsights
import com.example.data.health.DuplicateInsights
import com.example.data.health.MediaDetailFormatter
import com.example.data.health.PostureStatus
import com.example.data.health.SecurityPostureCalculator
import com.example.data.health.StorageBreakdown
import com.example.data.health.StorageInsights
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VaultInsightsAndDetailsTest {

    @Test
    fun storageInsights_computesSharesAverageAndLargest() {
        val breakdown = StorageBreakdown(
            photosBytes = 600L,
            videosBytes = 300L,
            audioBytes = 50L,
            docsNotesBytes = 50L,
            trashBytes = 0L,
            deviceFreeBytes = 9000L
        )
        val summary = StorageInsights.summarize(breakdown, totalItems = 10)
        assertEquals(1000L, summary.totalVaultBytes)
        assertEquals(100L, summary.avgItemBytes)
        assertEquals("photos", summary.largestCategoryKey)
        assertEquals(10, summary.vaultShareOfDevicePercent)
        assertEquals(60, summary.shares.first { it.key == "photos" }.percent)
        assertEquals(30, summary.shares.first { it.key == "videos" }.percent)
    }

    @Test
    fun mediaDetailFormatter_handlesMegapixelsAspectOrientationAndHash() {
        assertEquals("12.2 MP", MediaDetailFormatter.megapixelsLabel(4032, 3024))
        assertEquals("4:3", MediaDetailFormatter.aspectRatioLabel(4032, 3024))
        assertEquals("16:9", MediaDetailFormatter.aspectRatioLabel(1920, 1080))
        assertEquals("landscape", MediaDetailFormatter.orientationKey(1920, 1080))
        assertEquals("portrait", MediaDetailFormatter.orientationKey(1080, 1920))
        assertEquals("square", MediaDetailFormatter.orientationKey(1000, 1000))
        assertNull(MediaDetailFormatter.megapixelsLabel(0, 0))
        assertEquals("abcdef…567890", MediaDetailFormatter.shortFingerprint("abcdef1234567890"))
        assertNull(MediaDetailFormatter.shortFingerprint("short"))
    }

    @Test
    fun albumInsights_countsMixEncryptionLinkedAndSpan() {
        val items = listOf(
            VaultMediaItem(id = 1L, uriString = "vblob://1", fileName = "a.jpg", mimeType = "image/jpeg", mediaType = MediaType.PHOTO.name, fileSizeBytes = 100L, isEncryptedInternal = true, dateAdded = 1000L),
            VaultMediaItem(id = 2L, uriString = "vblob://2", fileName = "b.mp4", mimeType = "video/mp4", mediaType = MediaType.VIDEO.name, fileSizeBytes = 200L, isEncryptedInternal = true, dateAdded = 3000L),
            VaultMediaItem(id = 3L, uriString = "content://3", fileName = "c.pdf", mimeType = "application/pdf", mediaType = MediaType.DOCUMENT.name, fileSizeBytes = 50L, isEncryptedInternal = false, dateAdded = 2000L)
        )
        val summary = AlbumInsights.summarize(items, linkedItemIds = setOf(2L))
        assertEquals(3, summary.totalItems)
        assertEquals(350L, summary.totalBytes)
        assertEquals(1, summary.photoCount)
        assertEquals(1, summary.videoCount)
        assertEquals(1, summary.docNoteCount)
        assertEquals(2, summary.encryptedCount)
        assertEquals(67, summary.encryptedPercent)
        assertEquals(1, summary.linkedCount)
        assertEquals(1000L, summary.oldestTimestampMs)
        assertEquals(3000L, summary.newestTimestampMs)
    }

    @Test
    fun securityPosture_isolatesDecoyAndFlagsIssues() {
        val mainHealthy = SecurityPostureCalculator.evaluate(
            pinLength = 6,
            autoLockSeconds = 30,
            isBackupOverdue = false,
            safeModeActive = false,
            healthIssueCount = 0,
            openErrorCount = 0,
            isDecoy = false
        )
        assertEquals(100, mainHealthy.scorePercent)
        assertTrue(mainHealthy.checks.any { it.id == "backup_freshness" })
        assertTrue(mainHealthy.checks.any { it.id == "error_log" })

        val decoyReport = SecurityPostureCalculator.evaluate(
            pinLength = 4,
            autoLockSeconds = 60,
            isBackupOverdue = true,
            safeModeActive = false,
            healthIssueCount = 1,
            openErrorCount = 5,
            isDecoy = true
        )
        assertTrue(decoyReport.checks.none { it.id == "backup_freshness" })
        assertTrue(decoyReport.checks.none { it.id == "error_log" })
        assertEquals(PostureStatus.WARN, decoyReport.checks.first { it.id == "health_integrity" }.status)
    }

    @Test
    fun duplicateInsights_computesReclaimablePercentage() {
        val item1 = VaultMediaItem(id = 1L, uriString = "vblob://1", fileName = "x.jpg", mimeType = "image/jpeg", mediaType = MediaType.PHOTO.name, fileSizeBytes = 1000L)
        val item2 = item1.copy(id = 2L, uriString = "vblob://2")
        val item3 = item1.copy(id = 3L, uriString = "vblob://3")
        val group = DuplicateFinder.DuplicateGroup(ids = listOf(1L, 2L, 3L), sizeBytes = 1000L, items = listOf(item1, item2, item3))
        val summary = DuplicateInsights.summarize(listOf(group))
        assertEquals(1000L, summary.keptBytes)
        assertEquals(2000L, summary.reclaimableBytes)
        assertEquals(2, summary.totalDuplicateCopies)
        assertEquals(67, summary.savingsPercent)
    }

    @Test
    fun newInsightStrings_resolveCleanly() {
        val ctx = RuntimeEnvironment.getApplication()
        assertEquals("Storage Details", ctx.getString(R.string.storage_details_toggle))
        assertEquals("Album Insights", ctx.getString(R.string.album_insights_toggle))
        assertEquals("Security Posture", ctx.getString(R.string.posture_card_title))
        assertEquals("Media Details", ctx.getString(R.string.media_details_title))
    }
}
