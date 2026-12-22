package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupArchiveSanitizer
import com.example.data.backup.BackupDateRangePreset
import com.example.data.backup.BackupDryRunVerifier
import com.example.data.backup.BackupExportFilter
import com.example.data.backup.BackupExportScopeMode
import com.example.data.backup.BackupManager
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.security.MasterVaultCipher
import com.example.security.PinSecurityManager
import com.example.ui.screens.vault.GlobalSearchEngine
import com.example.ui.screens.vault.GlobalSearchFilterBuilder
import com.example.ui.screens.vault.GlobalSearchScope
import com.example.ui.theme.NotoNaskhArabicFontFamily
import com.example.ui.theme.TypographyStyle
import com.example.ui.theme.buildVaultTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecurityBackupSearchHardeningTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun backupArchiveSanitizer_blocksTraversalAbsoluteBackslashDriveAndNull() {
        assertEquals("manifest.json", BackupArchiveSanitizer.sanitizeEntryPath("manifest.json"))
        assertEquals("blobs/42_doc.pdf", BackupArchiveSanitizer.sanitizeEntryPath("blobs/42_doc.pdf"))

        val unsafePaths = listOf(
            "",
            "../evil.txt",
            "blobs/../../secret.bin",
            "/etc/passwd",
            "\\Windows\\win.ini",
            "blobs\\..\\secret",
            "C:secret.txt",
            "blobs/file\u0000.jpg",
            "./dot"
        )
        unsafePaths.forEach { bad ->
            try {
                BackupArchiveSanitizer.sanitizeEntryPath(bad)
                fail("Expected sanitizeEntryPath to reject '$bad'")
            } catch (_: IllegalArgumentException) {
                // Expected rejection
            }
        }
    }

    @Test
    fun backupDryRunVerifier_rejectsVbk3ArchiveWithZipSlipEntry() {
        val zipBytes = ByteArrayOutputStream().apply {
            ZipOutputStream(this).use { zos ->
                zos.putNextEntry(ZipEntry("../escape.txt"))
                zos.write("malicious".toByteArray())
                zos.closeEntry()
            }
        }.toByteArray()

        val rawDek = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val dek = SecretKeySpec(rawDek, "AES")
        val pass = "StrongPassphrase!99".toCharArray()

        val vbk3Stream = ByteArrayOutputStream()
        BackupManager.sealV3Header(pass, dek, vbk3Stream, iterations = 10_000)
        MasterVaultCipher.writeChunkedStream(
            ByteArrayInputStream(zipBytes),
            vbk3Stream,
            dek,
            BackupManager.MAGIC_V3
        )

        try {
            BackupDryRunVerifier.verifyStreamDryRun(
                input = ByteArrayInputStream(vbk3Stream.toByteArray()),
                passphrase = "StrongPassphrase!99".toCharArray()
            )
            fail("Expected dry-run verifier to reject ZipSlip path inside VBK3")
        } catch (e: IllegalArgumentException) {
            assertTrue(e.message.orEmpty().contains("traversal", ignoreCase = true))
        }
    }

    @Test
    fun backupManager_strictSha256KdfRoundtripsAndRejectsWrongPassphrase() {
        val payload = "{\"version\":2,\"test\":true}".toByteArray()
        val sealed = BackupManager.sealWithPassphrase(payload, "CorrectPass#42".toCharArray(), iterations = 10_000)
        val unsealed = BackupManager.unsealWithPassphrase(sealed, "CorrectPass#42".toCharArray())
        assertEquals(payload.decodeToString(), unsealed.decodeToString())

        try {
            BackupManager.unsealWithPassphrase(sealed, "WrongPass#42".toCharArray())
            fail("Expected AEADBadTagException for wrong passphrase")
        } catch (_: AEADBadTagException) {
            // Expected AEAD authentication failure
        }
    }

    @Test
    fun backupExportFilter_supportsFullSelectedAlbumsAndDateRanges() {
        val now = 1_800_000_000_000L
        val dayMs = 24L * 60L * 60L * 1000L
        val media = listOf(
            VaultMediaItem(id = 1, uriString = "vblob://1", fileName = "a.jpg", mimeType = "image/jpeg", mediaType = MediaType.PHOTO.name, fileSizeBytes = 1000L, folderName = "Work", dateAdded = now - 2 * dayMs),
            VaultMediaItem(id = 2, uriString = "vblob://2", fileName = "b.mp4", mimeType = "video/mp4", mediaType = MediaType.VIDEO.name, fileSizeBytes = 2000L, folderName = "Family", dateAdded = now - 15 * dayMs),
            VaultMediaItem(id = 3, uriString = "vblob://3", fileName = "c.pdf", mimeType = "application/pdf", mediaType = MediaType.DOCUMENT.name, fileSizeBytes = 3000L, folderName = "Tax", dateAdded = now - 45 * dayMs)
        )

        assertEquals(3, BackupExportFilter(mode = BackupExportScopeMode.FULL_VAULT).filterMedia(media, now).size)

        val albumsFiltered = BackupExportFilter(
            mode = BackupExportScopeMode.SELECTED_ALBUMS,
            selectedAlbums = setOf("work", "Tax")
        ).filterMedia(media, now)
        assertEquals(listOf(1L, 3L), albumsFiltered.map { it.id })

        val last7Days = BackupExportFilter(
            mode = BackupExportScopeMode.DATE_RANGE,
            datePreset = BackupDateRangePreset.LAST_7_DAYS
        ).filterMedia(media, now)
        assertEquals(listOf(1L), last7Days.map { it.id })

        val last30Days = BackupExportFilter(
            mode = BackupExportScopeMode.DATE_RANGE,
            datePreset = BackupDateRangePreset.LAST_30_DAYS
        ).filterMedia(media, now)
        assertEquals(listOf(1L, 2L), last30Days.map { it.id })
    }

    @Test
    fun globalSearchFilterBuilder_parsesTogglesAndFiltersStructuredQueries() {
        val raw = """type:video tag:"tax doc" fav:true large:true after:2026-01-01 before:2026-12-31 report"""
        val parsed = GlobalSearchFilterBuilder.parse(raw)

        assertTrue(GlobalSearchFilterBuilder.TYPE_VIDEO in parsed.types)
        assertEquals(listOf("tax doc"), parsed.tags)
        assertTrue(parsed.favOnly)
        assertTrue(parsed.largeOnly)
        assertEquals("2026-01-01", parsed.afterDate)
        assertEquals("2026-12-31", parsed.beforeDate)
        assertEquals("report", parsed.freeText)

        var q = GlobalSearchFilterBuilder.toggleType("vacation", GlobalSearchFilterBuilder.TYPE_VIDEO)
        q = GlobalSearchFilterBuilder.toggleFav(q)
        q = GlobalSearchFilterBuilder.toggleLarge(q)
        assertTrue(q.contains("type:video"))
        assertTrue(q.contains("fav:true"))
        assertTrue(q.contains("large:true"))
        assertTrue(q.contains("vacation"))
        assertEquals("vacation", GlobalSearchFilterBuilder.clearStructuredFilters(q))

        val items = listOf(
            VaultMediaItem(id = 10, uriString = "vblob://10", fileName = "big_fav.mp4", mimeType = "video/mp4", mediaType = MediaType.VIDEO.name, fileSizeBytes = 15L * 1024L * 1024L, isFavorite = true, tagsCsv = "travel", dateAdded = 1_767_500_000_000L),
            VaultMediaItem(id = 11, uriString = "vblob://11", fileName = "small_fav.mp4", mimeType = "video/mp4", mediaType = MediaType.VIDEO.name, fileSizeBytes = 2L * 1024L * 1024L, isFavorite = true, tagsCsv = "travel", dateAdded = 1_767_500_000_000L),
            VaultMediaItem(id = 12, uriString = "vblob://12", fileName = "contract.pdf", mimeType = "application/pdf", mediaType = MediaType.DOCUMENT.name, fileSizeBytes = 500_000L, isFavorite = false, tagsCsv = "legal", dateAdded = 1_767_500_000_000L)
        )

        val videoMatch = GlobalSearchEngine.filter(
            query = "type:video fav:true large:true tag:travel",
            scope = GlobalSearchScope.ALL,
            allMedia = items,
            notePlaintextCache = emptyMap(),
            allFolders = emptyList(),
            allUserTags = listOf("travel", "legal"),
            walletEntries = emptyList(),
            browserBookmarks = emptyList(),
            isDecoyActive = false
        )
        assertEquals(listOf(10L), videoMatch.media.map { it.id })

        val docMatch = GlobalSearchEngine.filter(
            query = "type:doc tag:legal",
            scope = GlobalSearchScope.ALL,
            allMedia = items,
            notePlaintextCache = emptyMap(),
            allFolders = emptyList(),
            allUserTags = emptyList(),
            walletEntries = emptyList(),
            browserBookmarks = emptyList(),
            isDecoyActive = false
        )
        assertEquals(listOf(12L), docMatch.media.map { it.id })
    }

    @Test
    fun typographyAndRecoveryReadiness_supportUrduLineHeightBumpAndDrillFlag() {
        val enType = buildVaultTypography(TypographyStyle.MODERN_GEOMETRIC, scaleFactor = 1.0f, isUrduLocale = false)
        val urType = buildVaultTypography(TypographyStyle.MODERN_GEOMETRIC, scaleFactor = 1.0f, isUrduLocale = true)

        assertEquals(NotoNaskhArabicFontFamily, urType.displayLarge.fontFamily)
        assertEquals(NotoNaskhArabicFontFamily, urType.bodyLarge.fontFamily)
        assertEquals(0f, urType.displayLarge.letterSpacing.value, 0.001f)
        assertTrue(urType.bodyLarge.lineHeight.value > enType.bodyLarge.lineHeight.value)

        val sec = PinSecurityManager(context)
        sec.isRecoveryVerified = false
        assertFalse(sec.isRecoveryVerified)
        sec.isRecoveryVerified = true
        assertTrue(sec.isRecoveryVerified)
    }
}
