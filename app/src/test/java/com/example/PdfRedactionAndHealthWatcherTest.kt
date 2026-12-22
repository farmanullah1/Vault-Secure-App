package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.ErrorCause
import com.example.core.ErrorSeverity
import com.example.data.background.ProactiveHealthWatcher
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.data.repository.EncryptedPdfRedactionSaver
import com.example.data.repository.ErrorLogRepository
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import com.example.ui.screens.pdf.PdfInkStroke
import com.example.ui.screens.pdf.PdfPageRedactions
import com.example.ui.screens.pdf.PdfRedactionBox
import com.example.ui.screens.pdf.PdfRedactionEngine
import com.example.ui.screens.pdf.PdfRedactionTool
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PdfRedactionAndHealthWatcherTest {

    private lateinit var context: Context
    private lateinit var db: VaultDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        VaultBlobUri.getVaultDir(context).deleteRecursively()
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    @After
    fun tearDown() {
        db.close()
        VaultBlobUri.getVaultDir(context).deleteRecursively()
        context.cacheDir.listFiles()?.forEach { it.deleteRecursively() }
    }

    @Test
    fun pdfRedactionEngine_appliesBlackoutPixelateBlurInkAndSupportsLifoUndo() {
        var pageState = PdfPageRedactions()
            .addBox(PdfRedactionBox(0.1f, 0.1f, 0.3f, 0.3f, PdfRedactionTool.BLACKOUT))
            .addStroke(PdfInkStroke(points = listOf(0.5f to 0.5f, 0.8f to 0.5f)))
            .addBox(PdfRedactionBox(0.1f, 0.6f, 0.4f, 0.9f, PdfRedactionTool.PIXELATE))
            .addBox(PdfRedactionBox(0.55f, 0.6f, 0.9f, 0.9f, PdfRedactionTool.BLUR))

        assertEquals(3, pageState.boxes.size)
        assertEquals(1, pageState.strokes.size)

        pageState = pageState.undoLast()
        assertEquals(2, pageState.boxes.size)
        pageState = pageState.undoLast()
        assertEquals(1, pageState.boxes.size)
        pageState = pageState.undoLast()
        assertEquals(0, pageState.strokes.size)

        val src = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.WHITE)
        }

        val boxes = listOf(
            PdfRedactionBox(0.1f, 0.1f, 0.35f, 0.35f, PdfRedactionTool.BLACKOUT),
            PdfRedactionBox(0.1f, 0.6f, 0.45f, 0.9f, PdfRedactionTool.PIXELATE),
            PdfRedactionBox(0.55f, 0.6f, 0.9f, 0.9f, PdfRedactionTool.BLUR),
            PdfRedactionBox(0.8f, 0.1f, 0.8f, 0.2f, PdfRedactionTool.BLACKOUT) // degenerate zero-width box ignored safely
        )
        val strokes = listOf(
            PdfInkStroke(
                points = listOf(0.5f to 0.2f, 0.9f to 0.2f),
                colorArgb = Color.BLUE.toLong(),
                widthNorm = 0.04f
            )
        )

        val out = PdfRedactionEngine.applyPageRedactionsToBitmap(src, boxes, strokes)
        assertFalse(out.isRecycled)
        assertEquals(200, out.width)
        assertEquals(200, out.height)
        assertTrue(out !== src)

        src.recycle()
        out.recycle()
    }

    @Test
    fun encryptedPdfRedactionSaver_createsEncryptedVblobZeroesInputAndLeavesZeroPlaintextPdf() = runBlocking {
        val originalItem = VaultMediaItem(
            id = 1L,
            uriString = "vblob://orig_doc",
            fileName = "Statement_2026.pdf",
            mimeType = "application/pdf",
            mediaType = MediaType.DOCUMENT.name,
            fileSizeBytes = 128L,
            folderName = "Finance",
            tagsCsv = "bank",
            isEncryptedInternal = true
        )
        db.mediaDao().insert(originalItem)

        val fakePdfPayload = "%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\n%%EOF".toByteArray()
        val expectedLength = fakePdfPayload.size.toLong()
        val thumbGen = ThumbnailGenerator(context)

        val newId = EncryptedPdfRedactionSaver.saveRedactedPdf(
            context = context,
            mediaDao = db.mediaDao(),
            thumbnailGenerator = thumbGen,
            shredAndDeleteOldItem = {},
            originalItem = originalItem,
            pdfBytes = fakePdfPayload,
            replaceOriginal = false
        )

        assertTrue(newId > 1L)
        assertTrue(fakePdfPayload.all { it == 0.toByte() })

        val saved = db.mediaDao().getMediaById(newId)
        assertNotNull(saved)
        assertTrue(saved!!.fileName.startsWith("Statement_2026_redacted_"))
        assertTrue(saved.fileName.endsWith(".pdf"))
        assertTrue(saved.isEncryptedInternal)
        assertTrue(VaultBlobUri.isVaultBlob(saved.uriString))
        assertTrue(saved.tagsCsv.contains("redacted"))

        val blobFile = VaultBlobUri.resolveFile(context, saved.uriString)
        assertNotNull(blobFile)
        assertTrue(blobFile!!.exists())
        val rawDiskString = blobFile.readBytes().toString(Charsets.ISO_8859_1)
        assertFalse(rawDiskString.contains("%PDF-1.4"))

        val header = MasterVaultCipher.readHeader(blobFile)
        assertNotNull(header)
        assertEquals(expectedLength, header!!.plaintextLength)

        val allDiskFiles = (context.filesDir.walkTopDown() + context.cacheDir.walkTopDown())
            .filter { it.isFile }
            .toList()
        val vaultDir = VaultBlobUri.getVaultDir(context)
        val unencryptedTempPdfs = allDiskFiles.filter { file ->
            file.extension.equals("pdf", ignoreCase = true) &&
                file.parentFile != vaultDir
        }
        assertTrue(unencryptedTempPdfs.isEmpty())

        // Verify replaceOriginal mode updates the existing record and triggers shred callback
        val shreddedUris = mutableListOf<String>()
        val replacePayload = "%PDF-1.4\n%%REPLACED\n%%EOF".toByteArray()
        val replacedId = EncryptedPdfRedactionSaver.saveRedactedPdf(
            context = context,
            mediaDao = db.mediaDao(),
            thumbnailGenerator = thumbGen,
            shredAndDeleteOldItem = { shreddedUris += it.uriString },
            originalItem = saved,
            pdfBytes = replacePayload,
            replaceOriginal = true
        )
        assertEquals(saved.id, replacedId)
        assertEquals(listOf(saved.uriString), shreddedUris)
        assertTrue(replacePayload.all { it == 0.toByte() })
    }

    @Test
    fun proactiveHealthWatcher_logsDeduplicatedLowStorageAndDamagedBlobAlerts() = runBlocking {
        val repo = ErrorLogRepository(context, db.errorLogDao())
        val watcher = ProactiveHealthWatcher(
            context = context,
            mediaDao = db.mediaDao(),
            errorLogRepository = repo,
            readStorageStats = { (320L * 1024L * 1024L) to (10L * 1024L * 1024L * 1024L) }
        )

        // Healthy encrypted blob + missing broken blob reference
        val validBlob = VaultBlobUri.createNewBlobFile(context, "jpg")
        MasterVaultCipher.encryptBytes(byteArrayOf(1, 2, 3, 4), validBlob)

        db.mediaDao().insert(
            VaultMediaItem(
                uriString = VaultBlobUri.toUriString(validBlob.name),
                fileName = "ok.jpg",
                mimeType = "image/jpeg",
                mediaType = MediaType.PHOTO.name,
                fileSizeBytes = 4L,
                isEncryptedInternal = true
            )
        )
        db.mediaDao().insert(
            VaultMediaItem(
                uriString = "vblob://missing_corrupted_blob.vblob",
                fileName = "broken.jpg",
                mimeType = "image/jpeg",
                mediaType = MediaType.PHOTO.name,
                fileSizeBytes = 100L,
                isEncryptedInternal = true
            )
        )

        val firstRun = watcher.runChecks(nowMillis = 1_760_000_000_000L)
        assertTrue(firstRun.lowStorageDetected)
        assertEquals(2, firstRun.sampledBlobs)
        assertEquals(1, firstRun.damagedBlobs)

        val secondRun = watcher.runChecks(nowMillis = 1_760_000_060_000L)
        assertTrue(secondRun.lowStorageDetected)
        assertEquals(1, secondRun.damagedBlobs)

        val alerts = repo.observeLogs().first()
        assertEquals(2, alerts.size)
        val storageAlert = alerts.first { it.title == "Low offline vault storage" }
        val integrityAlert = alerts.first { it.title == "Encrypted blob integrity warning" }

        assertEquals(ErrorSeverity.WARNING, storageAlert.severity)
        assertTrue(storageAlert.contextSummary.contains("category=${ErrorCategory.STORAGE.name}"))
        assertEquals(ErrorCause.DEVICE, storageAlert.cause)
        assertEquals(2, storageAlert.occurrenceCount)
        assertTrue(storageAlert.contextSummary.contains(ProactiveHealthWatcher.WATCHDOG_SOURCE_TAG))

        assertEquals(ErrorSeverity.WARNING, integrityAlert.severity)
        assertEquals(ErrorCause.APP, integrityAlert.cause)
        assertEquals(2, integrityAlert.occurrenceCount)
    }
}
