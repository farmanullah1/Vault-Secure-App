package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.ErrorSeverity
import com.example.data.background.ProactiveHealthWatcher
import com.example.data.db.VaultDatabase
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordExpirySummary
import com.example.data.model.PersonalRecordPayload
import com.example.data.model.PersonalRecordType
import com.example.data.personal.PersonalVCardCodec
import com.example.data.repository.ErrorLogRepository
import com.example.security.AuditStatus
import com.example.security.AuditTarget
import com.example.security.SecurityAuditEvaluator
import com.example.ui.screens.pdf.PdfAnnotationRenderer
import com.example.ui.screens.pdf.PdfPageRedactions
import com.example.ui.screens.pdf.PdfTextStamp
import com.example.ui.screens.pdf.applyPageToIndices
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NextGenUpgradeTest {

    private lateinit var context: Context
    private lateinit var db: VaultDatabase

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun vcardCodec_parsesFoldedMultiCardAndRoundTripsContactsOnly() {
        val raw = buildString {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("FN:Amina\\, PhD")
            appendLine("ORG:Offline Lab;Security Division")
            appendLine("TITLE:Lead Advisor")
            appendLine("TEL;TYPE=CELL:+92 300 1112233")
            appendLine("TEL;TYPE=HOME:+92 300 1112233")
            appendLine("EMAIL;TYPE=WORK:amina@example.invalid")
            appendLine("ADR;TYPE=HOME:;;12 Privacy Lane;Lahore;;54000;PK")
            appendLine("NOTE:Line one\\nLine two with ")
            appendLine(" continuation fold\\; end")
            appendLine("END:VCARD")
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:4.0")
            appendLine("N:Qureshi;Tariq;;;")
            appendLine("TEL:+92 333 4445566")
            appendLine("END:VCARD")
        }

        val parsed = PersonalVCardCodec.parseVCards(raw)
        assertEquals(2, parsed.size)

        val first = parsed[0]
        assertEquals("Amina, PhD", first.fullName)
        assertEquals("Offline Lab", first.organization)
        assertEquals("Lead Advisor", first.relationship)
        assertEquals(listOf("+92 300 1112233"), first.phones)
        assertEquals(listOf("amina@example.invalid"), first.emails)
        assertTrue(first.address.contains("12 Privacy Lane"))
        assertEquals("Line one\nLine two with continuation fold; end", first.notes)

        val second = parsed[1]
        assertEquals("Tariq Qureshi", second.fullName)
        assertEquals(listOf("+92 333 4445566"), second.phones)

        val contactEntity = PersonalRecordEntity.createSealed(
            recordType = PersonalRecordType.CONTACT,
            title = first.fullName,
            subtitleOrHint = first.relationship,
            payload = PersonalRecordPayload(
                organization = first.organization,
                phones = first.phones,
                emails = first.emails,
                address = first.address,
                notes = first.notes
            )
        )
        val journalEntity = PersonalRecordEntity.createSealed(
            recordType = PersonalRecordType.JOURNAL,
            title = "Private Journal Entry",
            payload = PersonalRecordPayload(journalBody = "Do not export")
        )

        val exported = PersonalVCardCodec.exportVCards(listOf(contactEntity, journalEntity))
        assertTrue(exported.contains("BEGIN:VCARD"))
        assertFalse(exported.contains("Private Journal Entry"))

        val roundTripped = PersonalVCardCodec.parseVCards(exported)
        assertEquals(1, roundTripped.size)
        assertEquals("Amina, PhD", roundTripped[0].fullName)
        assertEquals("Line one\nLine two with continuation fold; end", roundTripped[0].notes)
    }

    @Test
    fun securityAuditEvaluator_scoresHealthyAndRiskPosturesAccurately() {
        val now = 1_760_000_000_000L
        val healthy = SecurityAuditEvaluator.evaluate(
            SecurityAuditEvaluator.SnapshotInput(
                isPinSet = true,
                isDecoyPinSet = true,
                isBiometricEnabled = true,
                isFlagSecureEnabled = true,
                isSensitiveReauthEnabled = true,
                isRecoveryVerified = true,
                lastBackupTimestampMs = now - 2L * 24 * 60 * 60 * 1000L,
                backupReminderDays = 7,
                walletIssueCount = 0,
                idExpirySummary = PersonalRecordExpirySummary(expiredCount = 0, expiringSoonCount = 0),
                nowMs = now
            )
        )
        assertEquals(100, healthy.scorePercent)
        assertEquals(0, healthy.issueCount)
        assertEquals(healthy.checks.size, healthy.healthyCount)

        val weak = SecurityAuditEvaluator.evaluate(
            SecurityAuditEvaluator.SnapshotInput(
                isPinSet = false,
                isDecoyPinSet = false,
                isBiometricEnabled = false,
                isFlagSecureEnabled = false,
                isSensitiveReauthEnabled = false,
                isRecoveryVerified = false,
                lastBackupTimestampMs = 0L,
                backupReminderDays = 7,
                walletIssueCount = 3,
                idExpirySummary = PersonalRecordExpirySummary(expiredCount = 2, expiringSoonCount = 1),
                nowMs = now
            )
        )
        assertTrue(weak.scorePercent < 20)
        assertEquals(AuditStatus.RISK, weak.checks.first { it.id == "pin" }.status)
        assertEquals(AuditStatus.RISK, weak.checks.first { it.id == "screen_privacy" }.status)
        assertEquals(AuditStatus.RISK, weak.checks.first { it.id == "backup" }.status)
        assertEquals(AuditTarget.SETTINGS_BACKUP, weak.checks.first { it.id == "backup" }.target)
        assertEquals(AuditStatus.RISK, weak.checks.first { it.id == "ids" }.status)
        assertEquals(AuditTarget.PERSONAL_HUB_IDS, weak.checks.first { it.id == "ids" }.target)
        assertEquals(AuditStatus.WARN, weak.checks.first { it.id == "wallet" }.status)
        assertEquals(AuditTarget.SECRET_WALLET, weak.checks.first { it.id == "wallet" }.target)
    }

    @Test
    fun pdfAnnotationRenderer_placesSignatureStrokeAndCopiesTextStamps() {
        assertNull(PdfAnnotationRenderer.placeSignatureStroke(emptyList()))
        assertNull(PdfAnnotationRenderer.placeSignatureStroke(listOf(0.5f to 0.5f)))

        val stroke = PdfAnnotationRenderer.placeSignatureStroke(
            rawPoints = listOf(-0.2f to 0.0f, 0.5f to 0.5f, 1.4f to 1.0f),
            targetLeft = 0.60f,
            targetTop = 0.80f,
            targetWidth = 0.30f,
            targetHeight = 0.12f
        )
        assertNotNull(stroke)
        assertEquals(3, stroke!!.points.size)
        assertEquals(0.60f, stroke.points[0].first, 0.0001f)
        assertEquals(0.80f, stroke.points[0].second, 0.0001f)
        assertEquals(0.75f, stroke.points[1].first, 0.0001f)
        assertEquals(0.86f, stroke.points[1].second, 0.0001f)
        assertEquals(0.90f, stroke.points[2].first, 0.0001f)
        assertEquals(0.92f, stroke.points[2].second, 0.0001f)

        val stamp = PdfTextStamp(text = "CONFIDENTIAL")
        val initial = PdfPageRedactions().addTextStamp(stamp)
        assertFalse(initial.isEmpty)
        assertEquals(1, initial.textStamps.size)

        val copied = mapOf(0 to initial).applyPageToIndices(
            sourcePageIndex = 0,
            targetIndices = setOf(1, 2),
            pageCount = 3
        )
        assertEquals(listOf(stamp), copied[1]?.textStamps)
        assertEquals(listOf(stamp), copied[2]?.textStamps)

        val undone = initial.undoLast()
        assertTrue(undone.isEmpty)
    }

    @Test
    fun proactiveHealthWatcher_recordsScrubbedBackupReminderWhenOverdue() = runBlocking {
        val repo = ErrorLogRepository(context, db.errorLogDao())
        val watcher = ProactiveHealthWatcher(
            context = context,
            mediaDao = db.mediaDao(),
            errorLogRepository = repo,
            isBackupOverdueCheck = { true },
            readStorageStats = { (20L * 1024L * 1024L * 1024L) to (64L * 1024L * 1024L * 1024L) }
        )

        val result = watcher.runChecks(nowMillis = 1_760_000_000_000L)
        assertTrue(result.backupOverdue)
        assertFalse(result.lowStorageDetected)

        val logs = repo.observeLogs().first()
        val backupLog = logs.firstOrNull { it.title == "Encrypted backup reminder" }
        assertNotNull(backupLog)
        assertEquals(ErrorSeverity.INFO, backupLog!!.severity)
        assertFalse(backupLog.errorMessage.contains("/data/"))
        assertFalse(backupLog.errorMessage.contains("/storage/"))
    }
}
