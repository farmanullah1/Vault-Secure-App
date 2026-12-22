package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.ErrorCause
import com.example.core.ErrorSeverity
import com.example.core.ErrorStatus
import com.example.data.background.ProactiveHealthWatcher
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.ErrorLogRecord
import com.example.data.repository.ErrorLogRepository
import com.example.ui.screens.pdf.PdfInkStroke
import com.example.ui.screens.pdf.PdfPageRedactions
import com.example.ui.screens.pdf.PdfRedactionBox
import com.example.ui.screens.pdf.PdfRedactionTemplate
import com.example.ui.screens.pdf.PdfRedactionTool
import com.example.ui.screens.pdf.applyPageToAllPages
import com.example.ui.screens.pdf.applyTemplateToAllPages
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BatchRedactionAndErrorLogGroupingTest {

    private lateinit var context: Context
    private lateinit var db: VaultDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("error_log_settings", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun pdfRedactionTemplates_applyIdempotentlyAndCopyAcrossPages() {
        val page0 = PdfPageRedactions()
            .applyTemplate(PdfRedactionTemplate.HEADER_MASK)
            .applyTemplate(PdfRedactionTemplate.HEADER_MASK)
            .addStroke(PdfInkStroke(listOf(0.1f to 0.2f, 0.3f to 0.4f)))

        assertEquals(1, page0.boxes.size)
        assertEquals(1, page0.strokes.size)

        val copied = mapOf(0 to page0).applyPageToAllPages(sourcePageIndex = 0, pageCount = 3)
        assertEquals(3, copied.size)
        assertEquals(page0.boxes, copied[1]!!.boxes)
        assertEquals(page0.strokes, copied[2]!!.strokes)
        assertNotSame(copied[0]!!.boxes, copied[1]!!.boxes)

        val withFooter = copied.applyTemplateToAllPages(PdfRedactionTemplate.FOOTER_MASK, pageCount = 3)
        assertTrue((0 until 3).all { withFooter[it]!!.boxes.size == 2 })

        // Applying the same template again does not duplicate boxes
        val withFooterAgain = withFooter.applyTemplateToAllPages(PdfRedactionTemplate.FOOTER_MASK, pageCount = 3)
        assertTrue((0 until 3).all { withFooterAgain[it]!!.boxes.size == 2 })
    }

    @Test
    fun errorLogRepository_persistsRetentionAndDedupSettingsAndSanitizesInvalidValues() = runBlocking {
        val repo = ErrorLogRepository(context, db.errorLogDao())
        assertEquals(ErrorLogRepository.MAX_RETAINED_ENTRIES, repo.retentionLimit)
        assertEquals(ErrorLogRepository.DEFAULT_DEDUP_WINDOW_MINUTES, repo.dedupWindowMinutes)

        repo.retentionLimit = 100
        repo.dedupWindowMinutes = 60
        assertEquals(100, repo.retentionLimit)
        assertEquals(60, repo.dedupWindowMinutes)

        repo.retentionLimit = 42 // invalid preset resets to default
        repo.dedupWindowMinutes = 999
        assertEquals(ErrorLogRepository.MAX_RETAINED_ENTRIES, repo.retentionLimit)
        assertEquals(ErrorLogRepository.DEFAULT_DEDUP_WINDOW_MINUTES, repo.dedupWindowMinutes)

        // Confirm configurable dedup window applies over 45m gap when set to 60m
        repo.dedupWindowMinutes = 60
        val t0 = 1_760_000_000_000L
        repo.recordError(
            title = "Disk Alert",
            message = "Low quota",
            severity = ErrorSeverity.WARNING,
            timestampMs = t0
        )
        repo.recordError(
            title = "Disk Alert",
            message = "Low quota",
            severity = ErrorSeverity.WARNING,
            timestampMs = t0 + (45 * 60_000L)
        )
        val logs = repo.observeLogs().first()
        assertEquals(1, logs.size)
        assertEquals(2, logs.first().occurrenceCount)
    }

    @Test
    fun groupByFingerprint_mergesCountsUsesSortRankAndKeepsOpenStatus() {
        val records = listOf(
            ErrorLogRecord(
                id = 1L,
                timestamp = 100L,
                lastOccurredAt = 120L,
                occurrenceCount = 2,
                severity = ErrorSeverity.FATAL,
                cause = ErrorCause.APP,
                status = ErrorStatus.OPEN,
                isFatal = true,
                fingerprint = "fp-1",
                appVersionName = "1.0",
                appVersionCode = 1,
                deviceModel = "Test",
                osVersion = "16",
                osApiLevel = 36,
                title = "Crash",
                errorMessage = "boom",
                stackTrace = "",
                contextSummary = "",
                reproSteps = emptyList(),
                userNotes = ""
            ),
            ErrorLogRecord(
                id = 2L,
                timestamp = 200L,
                lastOccurredAt = 500L,
                occurrenceCount = 3,
                severity = ErrorSeverity.WARNING,
                cause = ErrorCause.APP,
                status = ErrorStatus.RESOLVED,
                isFatal = false,
                fingerprint = "fp-1",
                appVersionName = "1.0",
                appVersionCode = 1,
                deviceModel = "Test",
                osVersion = "16",
                osApiLevel = 36,
                title = "Crash",
                errorMessage = "boom",
                stackTrace = "",
                contextSummary = "",
                reproSteps = emptyList(),
                userNotes = ""
            ),
            ErrorLogRecord(
                id = 3L,
                timestamp = 300L,
                lastOccurredAt = 350L,
                occurrenceCount = 1,
                severity = ErrorSeverity.INFO,
                cause = ErrorCause.DEVICE,
                status = ErrorStatus.RESOLVED,
                isFatal = false,
                fingerprint = "fp-2",
                appVersionName = "1.0",
                appVersionCode = 1,
                deviceModel = "Test",
                osVersion = "16",
                osApiLevel = 36,
                title = "Other",
                errorMessage = "note",
                stackTrace = "",
                contextSummary = "",
                reproSteps = emptyList(),
                userNotes = ""
            )
        )

        val grouped = ErrorLogRepository.groupByFingerprint(records)
        assertEquals(2, grouped.size)
        val fp1 = grouped.first { it.fingerprint == "fp-1" }
        assertEquals(100L, fp1.timestamp)
        assertEquals(500L, fp1.lastOccurredAt)
        assertEquals(5, fp1.occurrenceCount)
        assertEquals(ErrorSeverity.FATAL, fp1.severity)
        assertEquals(ErrorStatus.OPEN, fp1.status)
        assertTrue(fp1.isFatal)
    }

    @Test
    fun proactiveHealthWatcher_emitsDecoderTriageWarningWithoutSelfCounting() = runBlocking {
        val repo = ErrorLogRepository(context, db.errorLogDao())
        val t0 = 1_760_000_000_000L

        repo.recordError(
            title = "VideoDecoder Alert",
            message = "Decoder failure (ERROR_CODE_DECODING_FAILED)",
            severity = ErrorSeverity.ERROR,
            category = ErrorCategory.MEDIA,
            contextSummary = "source=diag_log | tag=VideoDecoder",
            timestampMs = t0
        )
        repo.recordError(
            title = "VideoDecoder Alert",
            message = "Decoder failure (ERROR_CODE_DECODING_FAILED)",
            severity = ErrorSeverity.ERROR,
            category = ErrorCategory.MEDIA,
            contextSummary = "source=diag_log | tag=VideoDecoder",
            timestampMs = t0 + 60_000L
        )

        val watcher = ProactiveHealthWatcher(
            context = context,
            mediaDao = db.mediaDao(),
            errorLogRepository = repo,
            readStorageStats = { (10L * 1024L * 1024L * 1024L) to (20L * 1024L * 1024L * 1024L) }
        )

        val first = watcher.runChecks(nowMillis = t0 + 120_000L)
        assertEquals(2, first.recurringDecoderFailures)

        // Running again must not double-count the watchdog's own triage warning row
        val second = watcher.runChecks(nowMillis = t0 + 180_000L)
        assertEquals(2, second.recurringDecoderFailures)

        val logs = repo.observeLogs().first()
        assertEquals(2, logs.size)
        val triage = logs.first { it.title == "Recurring media decoder failures" }
        assertTrue(triage.contextSummary.contains("kind=decoder_triage"))
        assertTrue(triage.errorMessage.contains("Software (SW)"))
    }
}
