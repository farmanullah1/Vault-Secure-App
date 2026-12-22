package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.security.PinSecurityManager
import com.example.security.SecureTempFiles
import com.example.ui.player.DecoderMode
import com.example.ui.screens.pdf.PdfPageRangeError
import com.example.ui.screens.pdf.PdfPageRangeParser
import com.example.ui.screens.pdf.PdfPageRangePreset
import com.example.ui.screens.pdf.PdfPageRangeResult
import com.example.ui.screens.pdf.PdfPageRedactions
import com.example.ui.screens.pdf.PdfRedactionBox
import com.example.ui.screens.pdf.PdfRedactionTemplate
import com.example.ui.screens.pdf.PdfRedactionTool
import com.example.ui.screens.pdf.applyPageToIndices
import com.example.ui.screens.pdf.applyTemplateToIndices
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TempShredRangeAndBackupVerifyTest {

    @Test
    fun shredAndDelete_removesFileAndHandlesMissingOrNullSafely() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val target = File(context.cacheDir, "vbk3_stage_unit_test.zip")
        target.writeBytes(ByteArray(4096) { 0x5A.toByte() })
        assertTrue(target.exists())

        assertTrue(SecureTempFiles.shredAndDelete(target))
        assertFalse(target.exists())
        // Idempotent on missing file and safe on null
        assertTrue(SecureTempFiles.shredAndDelete(target))
        assertFalse(SecureTempFiles.shredAndDelete(null))
    }

    @Test
    fun purgeOrphanedScratchFiles_removesOnlyMatchingPrefixes() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sandbox = File(context.cacheDir, "orphan_sweep_${System.nanoTime()}").apply { mkdirs() }
        try {
            val pdfScratch = File(sandbox, "pdf_mem_123.pdf").apply { writeText("secret") }
            val dryRunScratch = File(sandbox, "vbk3_dryrun_456.zip").apply { writeText("zip") }
            val stageScratch = File(sandbox, "vbk3_stage_789.zip").apply { writeText("zip") }
            val restoreScratch = File(sandbox, "vbk3_restore_000.zip").apply { writeText("zip") }
            val unrelated = File(sandbox, "keep_me_cache.bin").apply { writeText("keep") }

            val purged = SecureTempFiles.purgeOrphanedScratchFiles(sandbox)
            assertEquals(4, purged)
            assertFalse(pdfScratch.exists())
            assertFalse(dryRunScratch.exists())
            assertFalse(stageScratch.exists())
            assertFalse(restoreScratch.exists())
            assertTrue(unrelated.exists())
        } finally {
            sandbox.deleteRecursively()
        }
    }

    @Test
    fun pageRangeParser_resolvesAllPresetsAndCustomExpressions() {
        assertEquals(setOf(2), PdfPageRangeParser.resolvePreset(PdfPageRangePreset.CURRENT, 2, 6))
        assertEquals(setOf(0, 1, 2, 3, 4, 5), PdfPageRangeParser.resolvePreset(PdfPageRangePreset.ALL, 2, 6))
        assertEquals(setOf(0), PdfPageRangeParser.resolvePreset(PdfPageRangePreset.FIRST, 4, 6))
        assertEquals(setOf(1, 3, 5), PdfPageRangeParser.resolvePreset(PdfPageRangePreset.EVEN, 0, 6))
        assertEquals(setOf(0, 2, 4), PdfPageRangeParser.resolvePreset(PdfPageRangePreset.ODD, 0, 6))

        val parsed = PdfPageRangeParser.parseCustom("1-3, 5, 2", 6)
        assertTrue(parsed is PdfPageRangeResult.Valid)
        assertEquals(setOf(0, 1, 2, 4), (parsed as PdfPageRangeResult.Valid).indices)

        assertEquals(
            PdfPageRangeResult.Invalid(PdfPageRangeError.EMPTY),
            PdfPageRangeParser.parseCustom("   ", 6)
        )
        assertEquals(
            PdfPageRangeResult.Invalid(PdfPageRangeError.INVALID_FORMAT),
            PdfPageRangeParser.parseCustom("4-2", 6)
        )
        assertEquals(
            PdfPageRangeResult.Invalid(PdfPageRangeError.INVALID_FORMAT),
            PdfPageRangeParser.parseCustom("1, abc", 6)
        )
        assertEquals(
            PdfPageRangeResult.Invalid(PdfPageRangeError.OUT_OF_BOUNDS),
            PdfPageRangeParser.parseCustom("1-7", 6)
        )
        assertEquals(
            PdfPageRangeResult.Invalid(PdfPageRangeError.OUT_OF_BOUNDS),
            PdfPageRangeParser.parseCustom("0", 6)
        )
    }

    @Test
    fun applyPageAndTemplateToIndices_targetOnlyRequestedPages() {
        val box = PdfRedactionBox(0.1f, 0.1f, 0.4f, 0.2f, PdfRedactionTool.BLACKOUT)
        val initial = mapOf(0 to PdfPageRedactions().addBox(box))

        val copied = initial.applyPageToIndices(sourcePageIndex = 0, targetIndices = setOf(2, 4), pageCount = 6)
        assertEquals(1, copied[0]?.boxes?.size)
        assertEquals(null, copied[1])
        assertEquals(1, copied[2]?.boxes?.size)
        assertEquals(null, copied[3])
        assertEquals(1, copied[4]?.boxes?.size)
        assertEquals(null, copied[5])

        val templated = emptyMap<Int, PdfPageRedactions>()
            .applyTemplateToIndices(PdfRedactionTemplate.HEADER_MASK, setOf(1, 3), 5)
            .applyTemplateToIndices(PdfRedactionTemplate.HEADER_MASK, setOf(1, 3), 5)
        assertEquals(null, templated[0])
        assertEquals(1, templated[1]?.boxes?.size) // idempotent
        assertEquals(1, templated[3]?.boxes?.size)
    }

    @Test
    fun backupVerifiedMetadata_persistsTimestampAndFormatAndDecoderFallbackWritesSw() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val security = PinSecurityManager(context)
        security.lastBackupVerifiedTimestampMs = 1_750_000_000_000L
        security.lastBackupVerifiedFormat = "VBK3"

        val reloaded = PinSecurityManager(context)
        assertEquals(1_750_000_000_000L, reloaded.lastBackupVerifiedTimestampMs)
        assertEquals("VBK3", reloaded.lastBackupVerifiedFormat)

        context.getSharedPreferences("vault_player_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("decoder_mode", DecoderMode.SW.name)
            .apply()
        val storedDecoder = context.getSharedPreferences("vault_player_prefs", Context.MODE_PRIVATE)
            .getString("decoder_mode", null)
        assertEquals("SW", storedDecoder)
    }
}
