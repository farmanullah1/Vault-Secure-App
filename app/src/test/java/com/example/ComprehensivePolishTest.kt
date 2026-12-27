package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupData
import com.example.data.backup.BackupPersonalRecord
import com.example.data.backup.BackupPersonalRecordsSerializer
import com.example.data.db.VaultDatabase
import com.example.data.model.MediaType
import com.example.data.model.PersonalRecordEntity
import com.example.data.model.PersonalRecordPayload
import com.example.data.model.PersonalRecordType
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.VaultMediaItem
import com.example.data.model.WalletCategory
import com.example.data.prefs.MiniAppStateStore
import com.example.data.repository.VaultRepository
import com.example.security.PinSecurityManager
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.screens.pdf.PdfAnnotationPlacement
import com.example.ui.screens.pdf.PdfAnnotationRenderer
import com.example.ui.screens.pdf.PdfPageRedactions
import com.example.ui.screens.pdf.PdfRedactionBox
import com.example.ui.screens.pdf.PdfRedactionTool
import com.example.ui.screens.pdf.PdfSavedSignatureStore
import com.example.ui.screens.pdf.PdfTextStamp
import com.example.ui.screens.vault.GlobalSearchEngine
import com.example.ui.screens.vault.GlobalSearchScope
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ComprehensivePolishTest {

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
    fun backupPersonalRecordsSerializer_roundTripsLinkedMediaUriAndLegacyMissing() {
        val withUri = BackupPersonalRecord(
            recordType = PersonalRecordType.ID_CARD.id,
            title = "National ID Front",
            subtitleOrHint = "PK",
            tagsCsv = "id,gov",
            expiryEpochDay = 21000L,
            isPinned = true,
            isFavorite = false,
            payloadJson = PersonalRecordPayload(holderName = "Ayesha").toJsonString(),
            linkedMediaUri = "file:///vault/enc_id_front.bin",
            createdAt = 100L,
            updatedAt = 200L
        )
        val withoutUri = BackupPersonalRecord(
            recordType = PersonalRecordType.JOURNAL.id,
            title = "Legacy Entry",
            subtitleOrHint = "",
            tagsCsv = "",
            expiryEpochDay = null,
            isPinned = false,
            isFavorite = true,
            payloadJson = PersonalRecordPayload(journalBody = "Old backup").toJsonString(),
            linkedMediaUri = null,
            createdAt = 300L,
            updatedAt = 400L
        )

        val encoded = BackupPersonalRecordsSerializer.encode(listOf(withUri, withoutUri))
        assertEquals("file:///vault/enc_id_front.bin", encoded.getJSONObject(0).getString("linkedMediaUri"))
        assertFalse(encoded.getJSONObject(1).has("linkedMediaUri"))

        val decoded = BackupPersonalRecordsSerializer.decode(encoded)
        assertEquals(2, decoded.size)
        assertEquals("file:///vault/enc_id_front.bin", decoded[0].linkedMediaUri)
        assertNull(decoded[1].linkedMediaUri)
    }

    @Test
    fun backupMetadataRestorer_resolvesLinkedMediaUriToMediaId() = runBlocking {
        val media = VaultMediaItem(
            id = 42L,
            uriString = "file:///vault/enc_passport.bin",
            originalPathOrUri = "content://media/external/images/99",
            fileName = "passport_scan.jpg",
            folderName = "Docs",
            mediaType = MediaType.PHOTO.name,
            mimeType = "image/jpeg",
            fileSizeBytes = 2048L,
            dateAdded = 1000L
        )
        val backupData = BackupData(
            version = 2,
            personalRecords = listOf(
                BackupPersonalRecord(
                    recordType = PersonalRecordType.ID_CARD.id,
                    title = "Passport",
                    subtitleOrHint = "PK",
                    tagsCsv = "travel",
                    expiryEpochDay = 22000L,
                    isPinned = true,
                    isFavorite = true,
                    payloadJson = PersonalRecordPayload(holderName = "Zain", issuer = "Gov").toJsonString(),
                    linkedMediaUri = "file:///vault/enc_passport.bin",
                    createdAt = 100L,
                    updatedAt = 200L
                ),
                BackupPersonalRecord(
                    recordType = PersonalRecordType.CONTACT.id,
                    title = "Backup Contact",
                    subtitleOrHint = "Friend",
                    tagsCsv = "",
                    expiryEpochDay = null,
                    isPinned = false,
                    isFavorite = false,
                    payloadJson = PersonalRecordPayload(phones = listOf("12345")).toJsonString(),
                    linkedMediaUri = "content://media/external/images/99",
                    createdAt = 110L,
                    updatedAt = 210L
                )
            )
        )

        VaultBackupMetadataRestorer.applyRestoredMetadata(
            database = db,
            repository = repository,
            miniAppStateStore = miniAppStateStore,
            data = backupData,
            currentMedia = listOf(media),
            applySettings = {}
        )

        val restored = db.personalRecordDao().getAllRecordsSnapshot()
        assertEquals(2, restored.size)
        assertEquals(42L, restored.first { it.title == "Passport" }.linkedMediaId)
        assertEquals(42L, restored.first { it.title == "Backup Contact" }.linkedMediaId)
    }

    @Test
    fun globalSearchEngine_handlesPersonalScopeDeepRamToggleNoIdLeakAndDecoyIsolation() {
        val journal = PersonalRecordEntity.createSealed(
            id = 1L,
            recordType = PersonalRecordType.JOURNAL,
            title = "Quiet Reflection",
            subtitleOrHint = "Calm",
            tagsCsv = "evening,gratitude",
            payload = PersonalRecordPayload(journalBody = "Visited sapphire lake near valley")
        )
        val idCard = PersonalRecordEntity.createSealed(
            id = 2L,
            recordType = PersonalRecordType.ID_CARD,
            title = "National Identity",
            subtitleOrHint = "Ministry ID",
            tagsCsv = "official",
            payload = PersonalRecordPayload(
                holderName = "Farhan Ali",
                documentNumber = "35202-9988776-1",
                issuer = "NADRA",
                notes = "Renew at civic center"
            )
        )
        val wallet = SecretWalletEntry.createSealed(
            id = 3L,
            title = "Bank Portal",
            category = WalletCategory.LOGIN,
            usernameOrHint = "farhan@bank",
            payload = SecretWalletPayload(
                primarySecret = "SuperSecretPass!",
                websiteOrIssuer = "bank.invalid",
                notes = "Recovery phrase hidden inside cedar desk"
            )
        )

        // Meta search matches title/tags under ALL & PERSONAL even with RAM deep search off
        val metaHit = GlobalSearchEngine.filter(
            query = "gratitude",
            scope = GlobalSearchScope.PERSONAL,
            allMedia = emptyList(),
            notePlaintextCache = emptyMap(),
            allFolders = emptyList(),
            allUserTags = emptyList(),
            walletEntries = listOf(wallet),
            browserBookmarks = emptyList(),
            isDecoyActive = false,
            personalRecords = listOf(journal, idCard),
            searchBodiesInRam = false
        )
        assertEquals(1, metaHit.personal.size)
        assertEquals("Quiet Reflection", metaHit.personal.first().first.title)

        // Body-only text is NOT matched when searchBodiesInRam = false
        val bodyOff = GlobalSearchEngine.filter(
            query = "sapphire",
            scope = GlobalSearchScope.ALL,
            allMedia = emptyList(),
            notePlaintextCache = emptyMap(),
            allFolders = emptyList(),
            allUserTags = emptyList(),
            walletEntries = listOf(wallet),
            browserBookmarks = emptyList(),
            isDecoyActive = false,
            personalRecords = listOf(journal, idCard),
            searchBodiesInRam = false
        )
        assertTrue(bodyOff.personal.isEmpty())

        // Body-only text IS matched when searchBodiesInRam = true
        val bodyOn = GlobalSearchEngine.filter(
            query = "sapphire",
            scope = GlobalSearchScope.ALL,
            allMedia = emptyList(),
            notePlaintextCache = emptyMap(),
            allFolders = emptyList(),
            allUserTags = emptyList(),
            walletEntries = listOf(wallet),
            browserBookmarks = emptyList(),
            isDecoyActive = false,
            personalRecords = listOf(journal, idCard),
            searchBodiesInRam = true
        )
        assertEquals(1, bodyOn.personal.size)
        assertTrue(bodyOn.personal.first().second.contains("sapphire", ignoreCase = true))

        // Secret Wallet payload.notes matched ONLY when searchBodiesInRam = true
        val walletOff = GlobalSearchEngine.filter(
            query = "cedar desk",
            scope = GlobalSearchScope.WALLET,
            allMedia = emptyList(),
            notePlaintextCache = emptyMap(),
            allFolders = emptyList(),
            allUserTags = emptyList(),
            walletEntries = listOf(wallet),
            browserBookmarks = emptyList(),
            isDecoyActive = false,
            personalRecords = listOf(journal, idCard),
            searchBodiesInRam = false
        )
        assertTrue(walletOff.wallet.isEmpty())

        val walletOn = GlobalSearchEngine.filter(
            query = "cedar desk",
            scope = GlobalSearchScope.WALLET,
            allMedia = emptyList(),
            notePlaintextCache = emptyMap(),
            allFolders = emptyList(),
            allUserTags = emptyList(),
            walletEntries = listOf(wallet),
            browserBookmarks = emptyList(),
            isDecoyActive = false,
            personalRecords = listOf(journal, idCard),
            searchBodiesInRam = true
        )
        assertEquals(1, walletOn.wallet.size)

        // ID card document number is never leaked in search snippet (nor matched)
        val idSearch = GlobalSearchEngine.filter(
            query = "civic center",
            scope = GlobalSearchScope.PERSONAL,
            allMedia = emptyList(),
            notePlaintextCache = emptyMap(),
            allFolders = emptyList(),
            allUserTags = emptyList(),
            walletEntries = listOf(wallet),
            browserBookmarks = emptyList(),
            isDecoyActive = false,
            personalRecords = listOf(journal, idCard),
            searchBodiesInRam = true
        )
        assertEquals(1, idSearch.personal.size)
        assertFalse(idSearch.personal.first().second.contains("35202"))
        assertEquals("Ministry ID", idSearch.personal.first().second)

        // Decoy mode hides both Personal Hub and Secret Wallet
        val decoyResult = GlobalSearchEngine.filter(
            query = "sapphire",
            scope = GlobalSearchScope.ALL,
            allMedia = emptyList(),
            notePlaintextCache = emptyMap(),
            allFolders = emptyList(),
            allUserTags = emptyList(),
            walletEntries = listOf(wallet),
            browserBookmarks = emptyList(),
            isDecoyActive = true,
            personalRecords = listOf(journal, idCard),
            searchBodiesInRam = true
        )
        assertTrue(decoyResult.personal.isEmpty())
        assertTrue(decoyResult.wallet.isEmpty())
    }

    @Test
    fun pdfSavedSignatureStore_encryptsAtRestRoundTripsAndClears() {
        val store = PdfSavedSignatureStore(context)
        store.clearSignature()
        assertFalse(store.hasSavedSignature())

        val rawPoints = listOf(0.1f to 0.2f, 0.5f to 0.8f, 0.9f to 0.3f)
        store.saveSignature(rawPoints)
        assertTrue(store.hasSavedSignature())

        // Verify raw SharedPreferences does NOT contain plaintext JSON coordinates
        val prefs = context.getSharedPreferences("vault_pdf_signature_prefs", Context.MODE_PRIVATE)
        val stored = prefs.getString("sealed_saved_sig_v1", "").orEmpty()
        assertTrue(stored.isNotBlank())
        assertFalse(stored.contains("\"x\""))
        assertFalse(stored.contains("0.5"))

        val loaded = store.loadSignature()
        assertEquals(3, loaded.size)
        assertEquals(0.1f, loaded[0].first, 0.001f)
        assertEquals(0.2f, loaded[0].second, 0.001f)
        assertEquals(0.9f, loaded[2].first, 0.001f)
        assertEquals(0.3f, loaded[2].second, 0.001f)

        store.clearSignature()
        assertFalse(store.hasSavedSignature())
        assertTrue(store.loadSignature().isEmpty())
    }

    @Test
    fun pdfAnnotationPlacements_andInterleavedLifoUndoOrder() {
        val pad = listOf(0f to 0f, 1f to 1f)
        PdfAnnotationPlacement.entries.forEach { placement ->
            val stroke = PdfAnnotationRenderer.placeSignatureAt(pad, placement)
            assertNotNull(stroke)
            assertEquals(placement.sigLeft, stroke!!.points[0].first, 0.0001f)
            assertEquals(placement.sigTop, stroke.points[0].second, 0.0001f)
        }

        val box = PdfRedactionBox(0.1f, 0.1f, 0.4f, 0.2f, PdfRedactionTool.BLACKOUT)
        val stamp = PdfTextStamp("APPROVED", xNorm = 0.2f, yNorm = 0.5f, colorArgb = 0xFF047857L, sizeNorm = 0.034f)
        val stroke = PdfAnnotationRenderer.placeSignatureAt(pad, PdfAnnotationPlacement.BOTTOM_RIGHT)!!

        val edited = PdfPageRedactions()
            .addBox(box)
            .addTextStamp(stamp)
            .addStroke(stroke)

        assertEquals(1, edited.boxes.size)
        assertEquals(1, edited.textStamps.size)
        assertEquals(1, edited.strokes.size)

        // Undo 1 removes STROKE (most recent)
        val u1 = edited.undoLast()
        assertEquals(1, u1.boxes.size)
        assertEquals(1, u1.textStamps.size)
        assertEquals(0, u1.strokes.size)

        // Undo 2 removes TEXT_STAMP
        val u2 = u1.undoLast()
        assertEquals(1, u2.boxes.size)
        assertEquals(0, u2.textStamps.size)
        assertEquals(0, u2.strokes.size)

        // Undo 3 removes BOX
        val u3 = u2.undoLast()
        assertTrue(u3.isEmpty)
    }
}
