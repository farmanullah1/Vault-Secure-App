package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupData
import com.example.data.backup.BackupJsonSerializer
import com.example.data.backup.BackupPersonalRecord
import com.example.data.backup.BackupPersonalRecordsSerializer
import com.example.data.db.VaultDatabase
import com.example.data.model.MediaType
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordPayload
import com.example.data.model.PersonalRecordType
import com.example.data.model.VaultMediaItem
import com.example.data.personal.PersonalHubPdfExporter
import com.example.data.personal.PersonalJournalGrouper
import com.example.data.prefs.MiniAppStateStore
import com.example.data.repository.VaultRepository
import com.example.security.PinSecurityManager
import com.example.ui.screens.pdf.PdfAnnotationRenderer
import com.example.ui.screens.pdf.PdfPageRedactions
import com.example.ui.screens.pdf.PdfSavedSignatureStore
import com.example.ui.screens.pdf.PdfTextStamp
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.viewmodel.VaultBackupMetadataRestorer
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
import java.io.File
import java.nio.charset.StandardCharsets
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NextPolishSuiteTest {

    private lateinit var context: Context
    private lateinit var db: VaultDatabase
    private lateinit var repository: VaultRepository
    private lateinit var miniAppStateStore: MiniAppStateStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val securityManager = PinSecurityManager(context)
        repository = VaultRepository(
            context = context,
            mediaDao = db.mediaDao(),
            operationJournalDao = db.operationJournalDao(),
            sourceDao = db.sourceDao(),
            securityManager = securityManager,
            thumbnailGenerator = ThumbnailGenerator(context)
        )
        miniAppStateStore = MiniAppStateStore(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun multiSlotSignatureStore_encryptsEnforcesCapAndDeletesSlot() {
        val store = PdfSavedSignatureStore(context)
        store.clearSignature()
        assertTrue(store.loadSignatures().isEmpty())

        val pts = listOf(0.1f to 0.2f, 0.4f to 0.6f, 0.8f to 0.3f)
        repeat(7) { idx ->
            assertNotNull(store.saveNamedSignature("Sig ${idx + 1}", pts))
        }

        val loaded = store.loadSignatures()
        assertEquals(PdfSavedSignatureStore.MAX_SAVED_SLOTS, loaded.size)
        assertEquals("Sig 7", loaded.first().label)
        assertEquals("Sig 3", loaded.last().label)

        val prefs = context.getSharedPreferences("vault_pdf_signature_prefs", Context.MODE_PRIVATE)
        val rawV2 = prefs.getString("sealed_saved_sigs_v2", "").orEmpty()
        assertTrue(rawV2.isNotBlank())
        assertFalse(rawV2.contains("Sig 7"))
        assertFalse(rawV2.contains("\"points\""))

        val removeId = loaded[1].id
        store.deleteSignature(removeId)
        val afterDelete = store.loadSignatures()
        assertEquals(PdfSavedSignatureStore.MAX_SAVED_SLOTS - 1, afterDelete.size)
        assertTrue(afterDelete.none { it.id == removeId })

        store.clearSignature()
        assertFalse(store.hasSavedSignature())
    }

    @Test
    fun pdfQuickStampPresets_andMoveTextStampClampingAndUndoOrder() {
        val today = LocalDate.of(2026, 12, 25)
        val presets = PdfAnnotationRenderer.quickStampPresets(today)
        val labels = presets.map { it.label }
        assertTrue(labels.containsAll(listOf("APPROVED", "CONFIDENTIAL", "VERIFIED", "DRAFT", "COPY", "2026-12-25")))

        val lowClamp = PdfAnnotationRenderer.clampStampPosition(-0.5f, -1.0f)
        assertEquals(0.02f, lowClamp.first, 0.0001f)
        assertEquals(0.05f, lowClamp.second, 0.0001f)
        val highClamp = PdfAnnotationRenderer.clampStampPosition(1.8f, 2.2f)
        assertEquals(0.90f, highClamp.first, 0.0001f)
        assertEquals(0.96f, highClamp.second, 0.0001f)

        val edited = PdfPageRedactions()
            .addTextStamp(PdfTextStamp("DRAFT", xNorm = 0.2f, yNorm = 0.3f))
            .moveTextStamp(0, 1.5f, -0.2f)

        assertEquals(1, edited.textStamps.size)
        assertEquals(0.90f, edited.textStamps[0].xNorm, 0.0001f)
        assertEquals(0.05f, edited.textStamps[0].yNorm, 0.0001f)
        assertTrue(edited.undoLast().isEmpty)
    }

    @Test
    fun idCardFrontAndBackPayload_andBackupFullRoundTrip() = runBlocking {
        val payload = PersonalRecordPayload(
            holderName = "Sana Tariq",
            issuer = "Gov ID",
            documentNumber = "42101-1234567-2",
            backMediaId = 88L
        )
        val decodedPayload = PersonalRecordPayload.fromJsonString(payload.toJsonString())
        assertEquals(88L, decodedPayload.backMediaId)
        assertEquals("Sana Tariq", decodedPayload.holderName)

        val mediaFront = VaultMediaItem(
            id = 10L, uriString = "vblob://front_id.enc", originalPathOrUri = "content://front",
            fileName = "id_front.jpg", folderName = "Docs", mediaType = MediaType.PHOTO.name,
            mimeType = "image/jpeg", fileSizeBytes = 1024L, dateAdded = 100L
        )
        val mediaBack = VaultMediaItem(
            id = 20L, uriString = "vblob://back_id.enc", originalPathOrUri = "content://back",
            fileName = "id_back.jpg", folderName = "Docs", mediaType = MediaType.PHOTO.name,
            mimeType = "image/jpeg", fileSizeBytes = 1024L, dateAdded = 110L
        )
        val backupRec = BackupPersonalRecord(
            recordType = PersonalRecordType.ID_CARD.id,
            title = "National ID",
            subtitleOrHint = "Gov ID",
            tagsCsv = "id",
            expiryEpochDay = 25000L,
            isPinned = true,
            isFavorite = false,
            payloadJson = payload.toJsonString(),
            linkedMediaUri = mediaFront.uriString,
            backLinkedMediaUri = mediaBack.uriString
        )

        val fullJson = BackupJsonSerializer.serialize(
            BackupData(version = 3, personalRecords = listOf(backupRec))
        )
        val roundTripped = BackupJsonSerializer.deserialize(fullJson)
        assertEquals(1, roundTripped.personalRecords.size)
        assertEquals("vblob://front_id.enc", roundTripped.personalRecords[0].linkedMediaUri)
        assertEquals("vblob://back_id.enc", roundTripped.personalRecords[0].backLinkedMediaUri)

        val legacyEncoded = BackupPersonalRecordsSerializer.encode(
            listOf(backupRec.copy(backLinkedMediaUri = null))
        )
        assertFalse(legacyEncoded.getJSONObject(0).has("backLinkedMediaUri"))
        assertNull(BackupPersonalRecordsSerializer.decode(legacyEncoded)[0].backLinkedMediaUri)

        VaultBackupMetadataRestorer.applyRestoredMetadata(
            database = db,
            repository = repository,
            miniAppStateStore = miniAppStateStore,
            data = roundTripped,
            currentMedia = listOf(mediaFront, mediaBack),
            applySettings = {}
        )
        val restored = db.personalRecordDao().getAllRecordsSnapshot().single()
        assertEquals(10L, restored.linkedMediaId)
        assertEquals(20L, restored.unsealPayload().backMediaId)
    }

    @Test
    fun journalGrouper_andPdfExporter_produceValidPdfWithZeroCacheTempFiles() {
        val nov = LocalDate.of(2026, 11, 10).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val dec1 = LocalDate.of(2026, 12, 2).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val dec2 = LocalDate.of(2026, 12, 18).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        val entries = listOf(
            PersonalRecordEntity.createSealed(
                id = 1L, recordType = PersonalRecordType.JOURNAL, title = "Autumn Walk",
                subtitleOrHint = "Calm", tagsCsv = "Calm",
                payload = PersonalRecordPayload(mood = "Calm", journalBody = "Cool breeze outside."),
                createdAt = nov, updatedAt = nov
            ),
            PersonalRecordEntity.createSealed(
                id = 2L, recordType = PersonalRecordType.JOURNAL, title = "Morning Plan",
                subtitleOrHint = "Focused", tagsCsv = "Focused",
                payload = PersonalRecordPayload(mood = "Focused", journalBody = "Finish offline audit."),
                createdAt = dec1, updatedAt = dec1
            ),
            PersonalRecordEntity.createSealed(
                id = 3L, recordType = PersonalRecordType.JOURNAL, title = "Evening Notes",
                subtitleOrHint = "calm", tagsCsv = "calm",
                payload = PersonalRecordPayload(mood = "calm", journalBody = "Read two chapters."),
                createdAt = dec2, updatedAt = dec2
            )
        )
        val contacts = listOf(
            PersonalRecordEntity.createSealed(
                id = 4L, recordType = PersonalRecordType.CONTACT, title = "Dr. Amina Khan",
                subtitleOrHint = "Physician", tagsCsv = "Clinic",
                payload = PersonalRecordPayload(
                    organization = "City Hospital",
                    phones = listOf("+92-300-1112233"),
                    emails = listOf("amina@clinic.invalid"),
                    address = "Suite 12"
                )
            )
        )

        val moods = PersonalJournalGrouper.extractDistinctMoods(entries)
        assertEquals(2, moods.size)
        val groups = PersonalJournalGrouper.groupByMonth(entries, ZoneOffset.UTC)
        assertEquals(2, groups.size)
        assertEquals("2026-12", groups[0].monthKey)
        assertEquals(2, groups[0].records.size)
        assertEquals("2026-11", groups[1].monthKey)

        val beforeFiles = context.cacheDir.listFiles()?.map(File::getName)?.toSet().orEmpty()
        val journalBytes = PersonalHubPdfExporter.exportJournalPdf(entries, "Test Journal", ZoneOffset.UTC)
        val contactBytes = PersonalHubPdfExporter.exportContactsPdf(contacts, "Test Contacts")
        val afterFiles = context.cacheDir.listFiles()?.map(File::getName)?.toSet().orEmpty()

        assertTrue(journalBytes.size > 100)
        assertTrue(contactBytes.size > 100)
        assertEquals("%PDF-", String(journalBytes.copyOfRange(0, 5), StandardCharsets.US_ASCII))
        assertEquals("%PDF-", String(contactBytes.copyOfRange(0, 5), StandardCharsets.US_ASCII))
        assertEquals(beforeFiles, afterFiles)
    }

    @Test
    fun urduLocalization_resolvesNewStringsAndRtlDirection() {
        val urLocale = Locale.forLanguageTag("ur")
        val urConfig = Configuration(context.resources.configuration).apply {
            setLocale(urLocale)
            setLayoutDirection(urLocale)
        }
        val urContext = context.createConfigurationContext(urConfig)
        assertEquals(
            android.view.View.LAYOUT_DIRECTION_RTL,
            urConfig.layoutDirection
        )
        val urKeys = listOf(
            R.string.wallet_health_attention_cd,
            R.string.wallet_quick_copy_2fa_cd,
            R.string.wallet_favorite_cd,
            R.string.wallet_hide_cd,
            R.string.wallet_reveal_cd,
            R.string.pdf_annotate_sig_label_hint,
            R.string.pdf_annotate_presets_label,
            R.string.pdf_annotate_drag_handle_cd,
            R.string.personal_hub_front_scan,
            R.string.personal_hub_back_scan,
            R.string.personal_hub_export_pdf_journal,
            R.string.personal_hub_export_pdf_contacts,
            R.string.personal_hub_mood_all,
            R.string.browser_downloads_title,
            R.string.fm_menu_pdf_studio,
            R.string.settings_dlg_cover_disguise_title
        )
        urKeys.forEach { resId ->
            val enText = context.getString(resId)
            val urText = urContext.getString(resId)
            assertTrue("Missing Urdu text for $resId", urText.isNotBlank())
            assertTrue("Urdu should differ from English for $resId", urText != enText)
        }

        // Verify formatted placeholders expand cleanly in Urdu
        val copyLabelUr = urContext.getString(R.string.wallet_copy_fmt_cd, "PIN")
        assertTrue(copyLabelUr.contains("PIN"))
        val exportedUr = urContext.getString(R.string.personal_hub_pdf_exported_fmt, "out.pdf")
        assertTrue(exportedUr.contains("out.pdf"))
        val pageUr = urContext.getString(R.string.pdf_page_num_fmt, 3)
        assertTrue(pageUr.contains("3"))
    }
}
