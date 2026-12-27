package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupCryptoHeader
import com.example.data.backup.BackupFormat
import com.example.data.health.OrphanAndCacheAuditor
import com.example.ui.screens.pdf.PdfInkStroke
import com.example.ui.screens.pdf.PdfPageRedactions
import com.example.ui.screens.pdf.PdfRedactionBox
import com.example.ui.screens.pdf.PdfRedactionTemplate
import com.example.ui.screens.pdf.PdfRedactionTool
import com.example.ui.screens.pdf.applyPageToAllPages
import com.example.ui.screens.pdf.applyTemplateToAllPages
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.file.Files
import java.util.Locale
import javax.crypto.AEADBadTagException
import javax.crypto.spec.SecretKeySpec

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppWideQualityAndHardeningTest {

    @Test
    fun backupCryptoHeader_detectsFormatsAndEncryptionFlags() {
        assertEquals(BackupFormat.V1_LEGACY_GZIP, BackupCryptoHeader.detectFormat(byteArrayOf()))
        assertEquals(BackupFormat.V1_LEGACY_GZIP, BackupCryptoHeader.detectFormat(byteArrayOf(0x1F, 0x8B.toByte())))
        assertEquals(BackupFormat.V2_ENCRYPTED_METADATA, BackupCryptoHeader.detectFormat(BackupCryptoHeader.MAGIC_V2))
        assertEquals(BackupFormat.V3_PORTABLE_VAULTPACK, BackupCryptoHeader.detectFormat(BackupCryptoHeader.MAGIC_V3))

        assertFalse(BackupCryptoHeader.isEncryptedArchiveHeader(byteArrayOf(0x56, 0x42)))
        assertFalse(BackupCryptoHeader.isEncryptedArchiveHeader(BackupCryptoHeader.MAGIC_V2))
        assertTrue(BackupCryptoHeader.isEncryptedArchiveHeader(BackupCryptoHeader.MAGIC_V2 + ByteArray(BackupCryptoHeader.HEADER_BYTES)))
        assertFalse(BackupCryptoHeader.isEncryptedArchiveHeader(BackupCryptoHeader.MAGIC_V3))
        assertTrue(BackupCryptoHeader.isEncryptedArchiveHeader(BackupCryptoHeader.MAGIC_V3 + ByteArray(BackupCryptoHeader.V3_FIXED_HEADER_BYTES)))
    }

    @Test
    fun backupCryptoHeader_v2RoundTripRejectsWrongPassphraseAndTampering() {
        val payload = """{"version":2,"favorites":["a","b"]}""".toByteArray(Charsets.UTF_8)
        val sealed = BackupCryptoHeader.sealWithPassphrase(payload, "CorrectHorse#1".toCharArray(), iterations = 10_000)

        val unsealed = BackupCryptoHeader.unsealWithPassphrase(sealed, "CorrectHorse#1".toCharArray())
        assertArrayEquals(payload, unsealed)

        assertThrows(AEADBadTagException::class.java) {
            BackupCryptoHeader.unsealWithPassphrase(sealed, "WrongHorse#2".toCharArray())
        }

        val tampered = sealed.copyOf()
        tampered[tampered.lastIndex] = (tampered.last().toInt() xor 0xFF).toByte()
        assertThrows(AEADBadTagException::class.java) {
            BackupCryptoHeader.unsealWithPassphrase(tampered, "CorrectHorse#1".toCharArray())
        }

        assertThrows(IllegalArgumentException::class.java) {
            BackupCryptoHeader.sealWithPassphrase(payload, charArrayOf(), iterations = 10_000)
        }
    }

    @Test
    fun backupCryptoHeader_v3RoundTripAndRejectsTruncatedOrCorruptHeaders() {
        val rawDek = ByteArray(32) { (it * 7 + 3).toByte() }
        val dek = SecretKeySpec(rawDek, "AES")
        val baos = ByteArrayOutputStream()
        BackupCryptoHeader.sealV3Header("PackSecret#99".toCharArray(), dek, baos, iterations = 10_000)
        val headerBytes = baos.toByteArray()

        val unwrapped = BackupCryptoHeader.unsealV3Header(ByteArrayInputStream(headerBytes), "PackSecret#99".toCharArray())
        assertArrayEquals(rawDek, unwrapped.encoded)

        assertThrows(AEADBadTagException::class.java) {
            BackupCryptoHeader.unsealV3Header(ByteArrayInputStream(headerBytes), "WrongSecret!".toCharArray())
        }

        assertThrows(IllegalArgumentException::class.java) {
            BackupCryptoHeader.unsealV3Header(ByteArrayInputStream(headerBytes.copyOf(16)), "PackSecret#99".toCharArray())
        }

        // Corrupt wrapped key length to an out-of-range value
        val corruptLen = headerBytes.copyOf()
        val bb = ByteBuffer.wrap(corruptLen)
        bb.putInt(36, 9999)
        assertThrows(IllegalArgumentException::class.java) {
            BackupCryptoHeader.unsealV3Header(ByteArrayInputStream(corruptLen), "PackSecret#99".toCharArray())
        }
    }

    @Test
    fun pdfRedactionModels_templatesAndMultiPageCopyPreserveUndoRedoOrder() {
        val initialBox = PdfRedactionBox(0.1f, 0.2f, 0.4f, 0.5f, PdfRedactionTool.PIXELATE)
        val initialStroke = PdfInkStroke(listOf(0.2f to 0.3f, 0.6f to 0.7f))

        val page0 = PdfPageRedactions()
            .addBox(initialBox)
            .addStroke(initialStroke)
            .applyTemplate(PdfRedactionTemplate.HEADER_MASK)
            .applyTemplate(PdfRedactionTemplate.HEADER_MASK) // idempotent duplicate check

        assertEquals(2, page0.boxes.size)
        assertEquals(1, page0.strokes.size)

        val spread = mapOf(0 to page0).applyPageToAllPages(sourcePageIndex = 0, pageCount = 3)
        assertEquals(3, spread.size)
        assertEquals(2, spread[1]?.boxes?.size)
        assertEquals(1, spread[2]?.strokes?.size)

        // Undo/redo on copied page must cleanly reverse template box -> stroke -> initial box
        val afterUndo1 = spread[1]!!.undoLast()
        assertEquals(1, afterUndo1.boxes.size)
        assertEquals(1, afterUndo1.strokes.size)
        val afterUndo2 = afterUndo1.undoLast()
        assertEquals(1, afterUndo2.boxes.size)
        assertEquals(0, afterUndo2.strokes.size)
        val afterRedo = afterUndo2.redoLast()
        assertEquals(1, afterRedo.strokes.size)

        val withFooter = spread.applyTemplateToAllPages(PdfRedactionTemplate.FOOTER_MASK, pageCount = 3)
        assertTrue(withFooter.values.all { page -> page.boxes.containsAll(PdfRedactionTemplate.FOOTER_MASK.boxes) })
    }

    @Test
    fun orphanAndCacheAuditor_handlesNullMissingNestedAndCaseInsensitiveFilesWithoutDeletion() {
        val emptyAudit = OrphanAndCacheAuditor.inspect(null, null, emptySet())
        assertFalse(emptyAudit.hasFindings)

        val missing = File("/nonexistent_sim_vault_dir_check_${System.nanoTime()}")
        val missingAudit = OrphanAndCacheAuditor.inspect(missing, missing, emptySet())
        assertFalse(missingAudit.hasFindings)

        val root = Files.createTempDirectory("audit_edge_").toFile()
        try {
            val cacheDir = File(root, "cache").apply { mkdirs() }
            val nested = File(cacheDir, "sub/deep").apply { mkdirs() }
            val vaultDir = File(root, "vault").apply { mkdirs() }

            val fTmp = File(nested, "SCRATCH.TMP").apply { writeBytes(ByteArray(12)) }
            val fZip = File(cacheDir, "stage.ZIP").apply { writeBytes(ByteArray(24)) }
            val fPart = File(nested, "dl.PART").apply { writeBytes(ByteArray(8)) }
            val fKeepCache = File(cacheDir, "normal_cache.dat").apply { writeBytes(ByteArray(10)) }

            val refBlob = File(vaultDir, "active_1.vblob").apply { writeBytes(ByteArray(100)) }
            val orphanA = File(vaultDir, "z_orphan.vblob").apply { writeBytes(ByteArray(50)) }
            val orphanB = File(vaultDir, "a_orphan.vblob").apply { writeBytes(ByteArray(30)) }

            val report = OrphanAndCacheAuditor.inspect(cacheDir, vaultDir, setOf(refBlob.name))
            assertTrue(report.hasFindings)
            assertEquals(3, report.staleTempFileCount)
            assertEquals(44L, report.staleTempBytes)
            assertEquals(listOf("SCRATCH.TMP", "dl.PART", "stage.ZIP"), report.staleTempNames)

            assertEquals(2, report.orphanBlobCount)
            assertEquals(80L, report.orphanBlobBytes)
            assertEquals(listOf("a_orphan.vblob", "z_orphan.vblob"), report.orphanBlobNames)

            // Non-destructive guarantee: every single file still exists intact
            assertTrue(fTmp.exists() && fZip.exists() && fPart.exists() && fKeepCache.exists())
            assertTrue(refBlob.exists() && orphanA.exists() && orphanB.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun localizedStrings_englishAndUrduFormatSafely() {
        val baseContext: Context = ApplicationProvider.getApplicationContext()
        val urConfig = Configuration(baseContext.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("ur"))
        }
        val urContext = baseContext.createConfigurationContext(urConfig)

        listOf(baseContext, urContext).forEach { ctx ->
            assertTrue(ctx.getString(R.string.audit_orphan_cache_more_fmt, 4).contains("4"))
            assertTrue(ctx.getString(R.string.audit_orphan_cache_open_diagnostics).isNotBlank())
            assertTrue(ctx.getString(R.string.vault_dlg_batch_trash_title_fmt, 7).contains("7"))
            assertTrue(ctx.getString(R.string.vault_dlg_single_purge_body_fmt, "secret.pdf").contains("secret.pdf"))
            assertTrue(ctx.getString(R.string.fm_dlg_dir_path_items_fmt, "/Docs", 12).contains("/Docs"))
            assertTrue(ctx.getString(R.string.fm_dlg_conflicts_title_fmt, 3).contains("3"))
            assertTrue(ctx.getString(R.string.sec_dlg_unlock_album_fmt, "Receipts").contains("Receipts"))
            assertTrue(ctx.getString(R.string.sec_dlg_exif_inspecting_fmt, 5).contains("5"))
            assertTrue(ctx.getString(R.string.browser_shield_title).isNotBlank())
            assertTrue(ctx.getString(R.string.browser_shield_http_proceed).isNotBlank())
        }
    }
}
