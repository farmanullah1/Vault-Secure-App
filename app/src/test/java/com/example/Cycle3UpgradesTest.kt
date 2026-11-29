package com.example

import androidx.compose.ui.geometry.Rect
import com.example.core.DefaultDispatcherProvider
import com.example.data.backup.BackupData
import com.example.data.backup.BackupDryRunVerifier
import com.example.data.backup.BackupFormat
import com.example.data.backup.BackupManager
import com.example.data.backup.BackupMediaRecord
import com.example.data.model.PlaybackMemoryEntity
import com.example.security.BackupReminderPolicy
import com.example.security.BrowserAdBlocker
import com.example.security.BrowserSessionTracker
import com.example.security.ExifSummary
import com.example.security.MasterVaultCipher
import com.example.ui.player.AudioMiniPlayerState
import com.example.ui.screens.markup.RedactionArea
import com.example.ui.screens.markup.RedactionTool
import com.example.ui.screens.markup.remapRedactionAreasForCrop
import com.example.ui.screens.markup.rotateRedactionAreas90Cw
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.spec.SecretKeySpec

class Cycle3UpgradesTest {

    private fun buildV3ArchiveBytes(
        passphrase: String,
        includeBlobEntry: Boolean = true
    ): ByteArray {
        val rawZip = ByteArrayOutputStream().use { zipBos ->
            ZipOutputStream(zipBos).use { zos ->
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write("{\"version\":3}".toByteArray())
                zos.closeEntry()
                if (includeBlobEntry) {
                    zos.putNextEntry(ZipEntry("blobs/photo_1.enc"))
                    zos.write("encrypted-payload-bytes".toByteArray())
                    zos.closeEntry()
                }
            }
            zipBos.toByteArray()
        }

        val dekBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val dek = SecretKeySpec(dekBytes, "AES")
        val out = ByteArrayOutputStream()
        BackupManager.sealV3Header(passphrase.toCharArray(), dek, out, iterations = 10_000)
        MasterVaultCipher.writeChunkedStream(
            input = ByteArrayInputStream(rawZip),
            output = out,
            key = dek,
            aadTag = BackupManager.MAGIC_V3
        )
        return out.toByteArray()
    }

    private fun sampleBackupData(): BackupData = BackupData(
        version = 3,
        createdAt = 1730000000L,
        favorites = listOf("fav1"),
        folders = listOf("Work", "Docs"),
        mediaRecords = listOf(
            BackupMediaRecord(
                archiveEntryPath = "blobs/photo_1.enc",
                fileName = "photo_1.jpg",
                mimeType = "image/jpeg",
                mediaType = "IMAGE",
                fileSizeBytes = 1024L,
                durationMs = 0L,
                dateAdded = 1730000000L,
                width = 800,
                height = 600,
                isFavorite = true,
                folderName = "Work",
                tagsCsv = "work",
                originalDirectory = "Vault"
            ),
            BackupMediaRecord(
                archiveEntryPath = "",
                fileName = "Secret Note",
                mimeType = "text/plain",
                mediaType = "NOTE",
                fileSizeBytes = 32L,
                durationMs = 0L,
                dateAdded = 1730000000L,
                width = 0,
                height = 0,
                isFavorite = false,
                folderName = "Docs",
                tagsCsv = "",
                originalDirectory = "Notes",
                notePlaintext = "hello"
            )
        )
    )

    @Test
    fun `dispatcher provider exposes standard background dispatchers`() {
        assertEquals(Dispatchers.IO, DefaultDispatcherProvider.io)
        assertEquals(Dispatchers.Default, DefaultDispatcherProvider.default)
        assertEquals(Dispatchers.Unconfined, DefaultDispatcherProvider.unconfined)
    }

    @Test
    fun `backup reminder policy handles off state overdue boundaries and clock skew`() {
        val dayMs = 24L * 60L * 60L * 1000L
        val now = 1_800_000_000_000L

        assertFalse(BackupReminderPolicy.isBackupOverdue(0L, BackupReminderPolicy.INTERVAL_OFF, now))
        assertTrue(BackupReminderPolicy.isBackupOverdue(0L, BackupReminderPolicy.INTERVAL_WEEKLY, now))
        assertNull(BackupReminderPolicy.daysSinceLastBackup(0L, now))

        // Clock skew: last backup timestamp slightly ahead of current clock should clamp to 0 days
        assertEquals(0, BackupReminderPolicy.daysSinceLastBackup(now + 5_000L, now))
        assertFalse(BackupReminderPolicy.isBackupOverdue(now - 6 * dayMs, BackupReminderPolicy.INTERVAL_WEEKLY, now))
        assertTrue(BackupReminderPolicy.isBackupOverdue(now - 7 * dayMs, BackupReminderPolicy.INTERVAL_WEEKLY, now))

        assertEquals("Reminders disabled", BackupReminderPolicy.reminderSummary(now, BackupReminderPolicy.INTERVAL_OFF, now))
        assertEquals("Backed up today", BackupReminderPolicy.reminderSummary(now - 1000L, BackupReminderPolicy.INTERVAL_WEEKLY, now))
        assertTrue(BackupReminderPolicy.reminderSummary(now - 10 * dayMs, BackupReminderPolicy.INTERVAL_WEEKLY, now).contains("overdue"))
    }

    @Test
    fun `dry run verifier validates v3 archive without touching state and warns on missing blobs`() {
        val v3Bytes = buildV3ArchiveBytes("strong-pass-123", includeBlobEntry = true)
        val report = BackupDryRunVerifier.verifyStreamDryRun(
            input = ByteArrayInputStream(v3Bytes),
            passphrase = "strong-pass-123".toCharArray(),
            manifestParser = { sampleBackupData() }
        )
        assertEquals(BackupFormat.V3_PORTABLE_VAULTPACK, report.format)
        assertTrue(report.headerValid)
        assertEquals(1, report.chunksVerified)
        assertEquals(2, report.archiveZipEntries)
        assertEquals(1, report.mediaCount)
        assertEquals(1, report.noteCount)
        assertTrue(report.warnings.isEmpty())

        val missingBlobBytes = buildV3ArchiveBytes("strong-pass-123", includeBlobEntry = false)
        val warnReport = BackupDryRunVerifier.verifyStreamDryRun(
            input = ByteArrayInputStream(missingBlobBytes),
            passphrase = "strong-pass-123".toCharArray(),
            manifestParser = { sampleBackupData() }
        )
        assertEquals(1, warnReport.warnings.size)
        assertTrue(warnReport.warnings.first().contains("missing"))
    }

    @Test
    fun `dry run verifier rejects wrong passphrase and tampered v3 frame`() {
        val v3Bytes = buildV3ArchiveBytes("correct-pass")

        assertThrows(AEADBadTagException::class.java) {
            BackupDryRunVerifier.verifyStreamDryRun(
                input = ByteArrayInputStream(v3Bytes),
                passphrase = "wrong-pass".toCharArray(),
                manifestParser = { sampleBackupData() }
            )
        }

        // Flip byte near tail of encrypted chunk frame
        val tampered = v3Bytes.copyOf()
        tampered[tampered.size - 18] = (tampered[tampered.size - 18].toInt() xor 0x55).toByte()
        assertThrows(AEADBadTagException::class.java) {
            BackupDryRunVerifier.verifyStreamDryRun(
                input = ByteArrayInputStream(tampered),
                passphrase = "correct-pass".toCharArray(),
                manifestParser = { sampleBackupData() }
            )
        }
    }

    @Test
    fun `dry run verifier validates encrypted v2 metadata archive`() {
        val v2Bytes = BackupManager.sealWithPassphrase("{\"version\":2}".toByteArray(), "meta-pass".toCharArray(), iterations = 10_000)
        val report = BackupDryRunVerifier.verifyStreamDryRun(
            input = ByteArrayInputStream(v2Bytes),
            passphrase = "meta-pass".toCharArray(),
            manifestParser = { sampleBackupData() }
        )
        assertEquals(BackupFormat.V2_ENCRYPTED_METADATA, report.format)
        assertTrue(report.headerValid)
        assertTrue(report.warnings.isNotEmpty())
    }

    @Test
    fun `browser ad blocker upgrades cleartext http unless disabled or allowed once`() {
        assertTrue(BrowserAdBlocker.isCleartextHttp("HTTP://example.com/news"))
        assertFalse(BrowserAdBlocker.isCleartextHttp("https://example.com/news"))

        val (upgraded, didUpgrade) = BrowserAdBlocker.upgradeToHttpsIfNeeded("http://example.com/test", httpsOnlyEnabled = true)
        assertEquals("https://example.com/test", upgraded)
        assertTrue(didUpgrade)

        val (keptAllowed, allowedFlag) = BrowserAdBlocker.upgradeToHttpsIfNeeded(
            "http://legacy.example.com/page",
            httpsOnlyEnabled = true,
            allowOnceHosts = setOf("legacy.example.com")
        )
        assertEquals("http://legacy.example.com/page", keptAllowed)
        assertFalse(allowedFlag)

        val (disabledResult, disabledFlag) = BrowserAdBlocker.upgradeToHttpsIfNeeded("http://example.com", httpsOnlyEnabled = false)
        assertEquals("http://example.com", disabledResult)
        assertFalse(disabledFlag)
    }

    @Test
    fun `browser session tracker aggregates sorted tracker hits upgrades and resets cleanly`() {
        val tracker = BrowserSessionTracker()
        tracker.recordBlockedUrl("https://pixel.facebook.com/tr")
        tracker.recordBlockedUrl("https://www.google-analytics.com/g/collect")
        tracker.recordBlockedUrl("https://www.google-analytics.com/analytics.js")
        tracker.recordHttpsUpgrade("http://plain.example.com/a", "https://plain.example.com/a")

        val snap = tracker.snapshot(httpsOnlyEnabled = true)
        assertEquals(3, snap.blockedTotal)
        assertEquals(1, snap.upgradedCount)
        assertEquals("www.google-analytics.com", snap.blockedByHost.first().host)
        assertEquals(2, snap.blockedByHost.first().count)
        assertEquals("http://plain.example.com/a", tracker.findUpgradedOriginHttp("https://plain.example.com/other"))

        tracker.reset()
        val afterReset = tracker.snapshot(httpsOnlyEnabled = false)
        assertEquals(0, afterReset.blockedTotal)
        assertEquals(0, afterReset.upgradedCount)
        assertTrue(afterReset.blockedByHost.isEmpty())
        assertNull(tracker.findUpgradedOriginHttp("https://plain.example.com/other"))
    }

    @Test
    fun `pdf playback memory audio mini state exif summary and redaction transforms hold`() {
        val pdfMem = PlaybackMemoryEntity(
            mediaId = 77L,
            positionMs = 0L,
            durationMs = 0L,
            finished = false,
            lastPdfPage = 5,
            pdfPageCount = 24
        )
        assertEquals(5, pdfMem.lastPdfPage)
        assertEquals(24, pdfMem.pdfPageCount)

        val miniState = AudioMiniPlayerState(positionMs = 30_000L, durationMs = 120_000L)
        assertEquals(0.25f, miniState.progressFraction, 0.001f)
        assertEquals(0f, AudioMiniPlayerState(positionMs = 500L, durationMs = 0L).progressFraction, 0.001f)

        val exif = ExifSummary(
            hasGps = true,
            latitude = 37.422,
            longitude = -122.084,
            cameraMakeModel = "Pixel",
            dateTime = "2026:11:28 12:00:00",
            software = null
        )
        assertNotNull(exif.latitude)
        assertTrue(exif.hasGps)

        val areas = listOf(
            RedactionArea(0.25f, 0.25f, 0.75f, 0.75f, RedactionTool.PIXEL_BLUR, strength = 0.6f)
        )
        val rotated = rotateRedactionAreas90Cw(areas)
        assertEquals(1, rotated.size)
        assertEquals(0.6f, rotated.first().strength, 0.001f)

        val cropped = remapRedactionAreasForCrop(areas, Rect(0.25f, 0.25f, 0.75f, 0.75f))
        assertEquals(1, cropped.size)
        assertEquals(0f, cropped.first().normalizedLeft, 0.001f)
        assertEquals(1f, cropped.first().normalizedRight, 0.001f)
    }
}
