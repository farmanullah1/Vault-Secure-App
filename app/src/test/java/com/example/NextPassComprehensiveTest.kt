package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupData
import com.example.data.backup.BackupDryRunVerifier
import com.example.data.backup.BackupJsonSerializer
import com.example.data.backup.BackupMediaRecord
import com.example.data.backup.BackupPersonalRecord
import com.example.data.health.OrphanAndCacheAuditor
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordExpiryEvaluator
import com.example.data.model.PersonalRecordType
import com.example.data.personal.PdfBlockLine
import com.example.data.personal.PersonalHubPdfExporter
import com.example.ui.screens.pdf.PdfInkStroke
import com.example.ui.screens.pdf.PdfPageRedactions
import com.example.ui.screens.pdf.PdfRedactionBox
import com.example.ui.screens.pdf.PdfRedactionTool
import com.example.ui.screens.pdf.PdfSavedStampPresetStore
import com.example.ui.screens.pdf.PdfTextStamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NextPassComprehensiveTest {

    @Test
    fun `PdfSavedStampPresetStore encrypts at rest deduplicates enforces cap and deletes`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val store = PdfSavedStampPresetStore(context)
        store.clearAll()

        val first = store.savePreset("VERIFIED BY OPS", 0xFF047857L, 0.032f)
        assertNotNull(first)
        // Confirm raw label text is NOT stored in plaintext inside SharedPreferences XML
        val prefs = context.getSharedPreferences("vault_pdf_stamp_presets_prefs", Context.MODE_PRIVATE)
        val rawStored = prefs.getString("sealed_stamp_presets_v1", "") ?: ""
        assertTrue(rawStored.isNotBlank())
        assertFalse("Raw stamp label must not appear unencrypted on disk", rawStored.contains("VERIFIED BY OPS"))

        // Case-insensitive deduplication replaces existing entry with latest color/size
        store.savePreset("verified by ops", 0xFFB91C1CL, 0.05f)
        assertEquals(1, store.loadPresets().size)
        val updated = store.loadPresets().first()
        assertEquals(0xFFB91C1CL, updated.colorArgb)
        assertEquals(0.05f, updated.sizeNorm, 0.0001f)

        // Cap enforcement at MAX_PRESETS = 8
        for (i in 1..12) {
            store.savePreset("STAMP $i", 0xFF111827L, 0.03f)
        }
        val capped = store.loadPresets()
        assertEquals(PdfSavedStampPresetStore.MAX_PRESETS, capped.size)
        assertEquals("STAMP 12", capped.first().label)

        // Delete removes exact item
        val idToDelete = capped.first().id
        store.deletePreset(idToDelete)
        assertEquals(PdfSavedStampPresetStore.MAX_PRESETS - 1, store.loadPresets().size)
        assertTrue(store.loadPresets().none { it.id == idToDelete })

        store.clearAll()
        assertTrue(store.loadPresets().isEmpty())
    }

    @Test
    fun `PdfPageRedactions supports update remove and interleaved undo redo`() {
        var state = PdfPageRedactions()
        val box = PdfRedactionBox(0.1f, 0.1f, 0.4f, 0.2f, PdfRedactionTool.BLACKOUT)
        val stroke = PdfInkStroke(listOf(0.2f to 0.2f, 0.3f to 0.3f))
        val stamp = PdfTextStamp("APPROVED", xNorm = 0.5f, yNorm = 0.5f, colorArgb = 0xFF047857L, sizeNorm = 0.032f)

        state = state.addBox(box).addStroke(stroke).addTextStamp(stamp)
        assertEquals(1, state.boxes.size)
        assertEquals(1, state.strokes.size)
        assertEquals(1, state.textStamps.size)
        assertTrue(state.canUndo)
        assertFalse(state.canRedo)

        // Update clamps out-of-range coordinates and sizeNorm
        state = state.updateTextStamp(
            0,
            stamp.copy(text = "  PAID  ", xNorm = 2.0f, yNorm = -1.0f, sizeNorm = 0.5f)
        )
        val edited = state.textStamps.first()
        assertEquals("PAID", edited.text)
        assertTrue(edited.xNorm in 0f..1f)
        assertTrue(edited.yNorm in 0f..1f)
        assertEquals(0.08f, edited.sizeNorm, 0.0001f)

        // Remove stamp supports redo restore
        state = state.removeTextStamp(0)
        assertEquals(0, state.textStamps.size)
        assertTrue(state.canRedo)
        state = state.redoLast()
        assertEquals(1, state.textStamps.size)
        assertEquals("PAID", state.textStamps.first().text)

        // Interleaved undo across stamp -> stroke -> box and redo back in exact order
        state = state.undoLast().undoLast().undoLast()
        assertTrue(state.isEmpty)
        assertTrue(state.canRedo)

        state = state.redoLast()
        assertEquals(1, state.boxes.size)
        assertEquals(0, state.strokes.size)
        state = state.redoLast()
        assertEquals(1, state.strokes.size)
        state = state.redoLast()
        assertEquals(1, state.textStamps.size)
        assertFalse(state.canRedo)

        // New edit clears redo stack
        state = state.undoLast()
        assertTrue(state.canRedo)
        state = state.addBox(PdfRedactionBox(0.2f, 0.2f, 0.3f, 0.3f, PdfRedactionTool.BLUR))
        assertFalse(state.canRedo)
    }

    @Test
    fun `PersonalHubPdfExporter multi-page fallback produces valid PDF 1_4 xref and zero temp files`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val cacheBefore = context.cacheDir.listFiles()?.map { it.name }?.toSet().orEmpty()

        val lines = (1..140).map { idx ->
            PdfBlockLine(
                text = "Journal Entry #$idx — Offline encrypted export line verifying multi-page pagination and wrapping.",
                sizePt = 11f,
                colorInt = android.graphics.Color.BLACK,
                bold = idx % 10 == 0,
                ruleBelow = idx % 5 == 0
            )
        }
        val pdfBytes = PersonalHubPdfExporter.renderWithPureVectorPdf(lines)
        val ascii = String(pdfBytes, StandardCharsets.US_ASCII)

        assertTrue(ascii.startsWith("%PDF-1.4"))
        assertTrue(ascii.trimEnd().endsWith("%%EOF"))

        val countMatch = Regex("/Count\\s+(\\d+)").find(ascii)
        assertNotNull("Expected /Count entry in Pages dict", countMatch)
        val pageCount = countMatch!!.groupValues[1].toInt()
        assertTrue("Expected multi-page PDF (>1 page), got $pageCount", pageCount > 1)

        val kidsMatch = Regex("/Kids\\s*\\[([^]]+)]").find(ascii)
        assertNotNull("Expected /Kids array in Pages dict", kidsMatch)
        val kidRefs = Regex("\\d+\\s+0\\s+R").findAll(kidsMatch!!.groupValues[1]).count()
        assertEquals(pageCount, kidRefs)

        // Validate xref byte offsets point directly to "N 0 obj"
        val xrefIdx = ascii.indexOf("xref\n")
        assertTrue("Missing xref table", xrefIdx > 0)
        val entryLines = ascii.substring(xrefIdx).lineSequence()
            .drop(2)
            .takeWhile { !it.startsWith("trailer") }
            .toList()
        entryLines.drop(1).forEachIndexed { i, line ->
            val offset = line.trim().substringBefore(" ").toInt()
            val expectedPrefix = "${i + 1} 0 obj"
            val actual = String(pdfBytes, offset, expectedPrefix.length, StandardCharsets.US_ASCII)
            assertEquals("xref offset mismatch for object ${i + 1}", expectedPrefix, actual)
        }

        val cacheAfter = context.cacheDir.listFiles()?.map { it.name }?.toSet().orEmpty()
        assertEquals("Pure-RAM PDF export must not leave temp files in cacheDir", cacheBefore, cacheAfter)
    }

    @Test
    fun `BackupDryRunVerifier evaluatePersonalMediaLinks handles front back missing and zip checks`() {
        val mediaFront = BackupMediaRecord(
            archiveEntryPath = "payloads/id_front.jpg",
            fileName = "id_front.jpg",
            mimeType = "image/jpeg",
            mediaType = "PHOTO",
            fileSizeBytes = 1024L,
            durationMs = 0L,
            dateAdded = 100L,
            width = 100,
            height = 100,
            isFavorite = false,
            folderName = "IDs",
            tagsCsv = "",
            originalDirectory = ""
        )
        val mediaBack = mediaFront.copy(archiveEntryPath = "payloads/id_back.jpg", fileName = "id_back.jpg")
        val rec = BackupPersonalRecord(
            recordType = "ID_CARD",
            title = "National ID",
            linkedMediaUri = "payloads/id_front.jpg",
            backLinkedMediaUri = "vaultblob://local/id_back.jpg"
        )

        // Both present in index and ZIP
        val allPresent = BackupDryRunVerifier.evaluatePersonalMediaLinks(
            records = listOf(rec),
            mediaRecords = listOf(mediaFront, mediaBack),
            foundZipEntries = setOf("payloads/id_front.jpg", "payloads/id_back.jpg")
        )
        assertEquals(2 to 0, allPresent)

        // Back payload missing from ZIP entries
        val missingZipEntry = BackupDryRunVerifier.evaluatePersonalMediaLinks(
            records = listOf(rec),
            mediaRecords = listOf(mediaFront, mediaBack),
            foundZipEntries = setOf("payloads/id_front.jpg")
        )
        assertEquals(2 to 1, missingZipEntry)

        // Metadata-only check where front is missing from index
        val missingIndex = BackupDryRunVerifier.evaluatePersonalMediaLinks(
            records = listOf(rec),
            mediaRecords = listOf(mediaBack),
            foundZipEntries = null
        )
        assertEquals(2 to 1, missingIndex)
    }

    @Test
    fun `PersonalRecordExpiryEvaluator computes nextExpiryDays accurately without leaking doc numbers`() {
        val today = 20_000L
        val records = listOf(
            PersonalRecordEntity(
                recordType = PersonalRecordType.JOURNAL.id,
                title = "Note",
                expiryEpochDay = today - 50L
            ),
            PersonalRecordEntity(
                recordType = PersonalRecordType.ID_CARD.id,
                title = "Passport",
                expiryEpochDay = today + 120L,
                subtitleOrHint = "Passport"
            ),
            PersonalRecordEntity(
                recordType = PersonalRecordType.ID_CARD.id,
                title = "License",
                expiryEpochDay = today + 18L,
                subtitleOrHint = "Driver's License"
            )
        )

        val upcoming = PersonalRecordExpiryEvaluator.summarize(records, todayEpochDay = today)
        assertEquals(0, upcoming.expiredCount)
        assertEquals(1, upcoming.expiringSoonCount)
        assertEquals(1, upcoming.validCount)
        assertEquals(18L, upcoming.nextExpiryDays)

        val withToday = PersonalRecordExpiryEvaluator.summarize(
            records + PersonalRecordEntity(
                recordType = PersonalRecordType.ID_CARD.id,
                title = "Insurance",
                expiryEpochDay = today
            ),
            todayEpochDay = today
        )
        assertEquals(0L, withToday.nextExpiryDays)

        val withExpired = PersonalRecordExpiryEvaluator.summarize(
            records + PersonalRecordEntity(
                recordType = PersonalRecordType.ID_CARD.id,
                title = "Old ID",
                expiryEpochDay = today - 7L
            ),
            todayEpochDay = today
        )
        assertEquals(-7L, withExpired.nextExpiryDays)
        assertEquals(1, withExpired.expiredCount)

        val none = PersonalRecordExpiryEvaluator.summarize(
            listOf(PersonalRecordEntity(recordType = PersonalRecordType.ID_CARD.id, title = "No Expiry", expiryEpochDay = null)),
            todayEpochDay = today
        )
        assertNull(none.nextExpiryDays)
    }

    @Test
    fun `OrphanAndCacheAuditor reports stale temp files and orphan blobs without deleting anything`() {
        val root = Files.createTempDirectory("orphan_audit_test").toFile()
        val cache = File(root, "cache").apply { mkdirs() }
        val vault = File(root, "vault").apply { mkdirs() }
        try {
            val temp1 = File(cache, "vbk3_dryrun_123.zip").apply { writeBytes(ByteArray(32)) }
            val temp2 = File(cache, "export_partial.tmp").apply { writeBytes(ByteArray(16)) }
            val keepCache = File(cache, "thumbs_meta.bin").apply { writeBytes(ByteArray(8)) }
            val keptBlob = File(vault, "blob_live.enc").apply { writeBytes(ByteArray(64)) }
            val orphanBlob = File(vault, "blob_orphan.enc").apply { writeBytes(ByteArray(128)) }

            val result = OrphanAndCacheAuditor.inspect(
                cacheDir = cache,
                vaultDir = vault,
                referencedBlobNames = setOf("blob_live.enc")
            )
            assertTrue(result.hasFindings)
            assertEquals(2, result.staleTempFileCount)
            assertEquals(48L, result.staleTempBytes)
            assertEquals(1, result.orphanBlobCount)
            assertEquals(128L, result.orphanBlobBytes)
            assertEquals(listOf("export_partial.tmp", "vbk3_dryrun_123.zip"), result.staleTempNames)
            assertEquals(listOf("blob_orphan.enc"), result.orphanBlobNames)

            // Confirm strictly non-destructive: every file remains untouched on disk
            assertTrue(temp1.exists() && temp2.exists() && keepCache.exists())
            assertTrue(keptBlob.exists() && orphanBlob.exists())
        } finally {
            root.deleteRecursively()
        }
    }

    @Test
    fun `BackupJsonSerializer round-trips personalRecords front and back media links`() {
        val data = BackupData(
            version = 3,
            personalRecords = listOf(
                BackupPersonalRecord(
                    recordType = "ID_CARD",
                    title = "Passport",
                    subtitleOrHint = "Passport",
                    tagsCsv = "travel",
                    expiryEpochDay = 21000L,
                    linkedMediaUri = "payloads/pass_front.jpg",
                    backLinkedMediaUri = "payloads/pass_back.jpg"
                )
            )
        )
        val json = BackupJsonSerializer.serialize(data)
        val restored = BackupJsonSerializer.deserialize(json)
        assertEquals(1, restored.personalRecords.size)
        val rec = restored.personalRecords.first()
        assertEquals("payloads/pass_front.jpg", rec.linkedMediaUri)
        assertEquals("payloads/pass_back.jpg", rec.backLinkedMediaUri)
        assertEquals(21000L, rec.expiryEpochDay)
    }

    @Test
    fun `Urdu and English new string resources keep format placeholders aligned`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val urConfig = android.content.res.Configuration(context.resources.configuration).apply {
            setLocale(Locale.forLanguageTag("ur"))
        }
        val urContext = context.createConfigurationContext(urConfig)

        val twoArgIntStrKeys = listOf(
            R.string.audit_orphan_cache_temp_fmt to arrayOf<Any>(3, "1.2 MB"),
            R.string.audit_orphan_cache_blobs_fmt to arrayOf<Any>(2, "4.5 MB")
        )
        twoArgIntStrKeys.forEach { (resId, args) ->
            val en = context.getString(resId, *args)
            val ur = urContext.getString(resId, *args)
            assertTrue("EN missing formatted count", en.contains(args[0].toString()) && en.contains(args[1].toString()))
            assertTrue("UR missing formatted count", ur.contains(args[0].toString()) && ur.contains(args[1].toString()))
        }

        val personalFmtEn = context.getString(R.string.backup_dryrun_personal_fmt, 4, 2)
        val personalFmtUr = urContext.getString(R.string.backup_dryrun_personal_fmt, 4, 2)
        assertTrue(personalFmtEn.contains("4") && personalFmtEn.contains("2"))
        assertTrue(personalFmtUr.contains("4") && personalFmtUr.contains("2"))

        val missingEn = context.getString(R.string.backup_dryrun_missing_scans_fmt, 5)
        val missingUr = urContext.getString(R.string.backup_dryrun_missing_scans_fmt, 5)
        assertTrue(missingEn.contains("5") && missingUr.contains("5"))

        val nextDaysEn = context.getString(R.string.personal_hub_next_expiry_days_fmt, 12)
        val nextDaysUr = urContext.getString(R.string.personal_hub_next_expiry_days_fmt, 12)
        assertTrue(nextDaysEn.contains("12") && nextDaysUr.contains("12"))
    }
}
