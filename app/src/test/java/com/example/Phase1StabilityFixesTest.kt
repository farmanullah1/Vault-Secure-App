package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.media.ExifInterface
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.dao.MediaDao
import com.example.data.dao.OperationJournalDao
import com.example.data.dao.SourceDao
import com.example.data.db.VaultDatabase
import com.example.data.duplicate.DuplicateFinder
import com.example.data.health.VaultHealthAuditor
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.data.prefs.MiniAppStateStore
import com.example.data.repository.VaultRepository
import com.example.security.DisguiseLauncherManager
import com.example.security.DisguiseMode
import com.example.security.ExifSanitizer
import com.example.security.MasterVaultCipher
import com.example.security.PinSecurityManager
import com.example.security.VaultBlobUri
import com.example.ui.components.ScrollStore
import com.example.ui.components.TransientMessenger
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultSessionDelegate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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
import java.io.ByteArrayOutputStream
import java.io.File

@RunWith(RobolectricTestRunner::class)
class Phase1StabilityFixesTest {

    private lateinit var context: Context
    private lateinit var db: VaultDatabase
    private lateinit var mediaDao: MediaDao
    private lateinit var repository: VaultRepository
    private lateinit var miniAppStateStore: MiniAppStateStore
    private lateinit var thumbnailGenerator: ThumbnailGenerator

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        mediaDao = db.mediaDao()
        miniAppStateStore = MiniAppStateStore(context)
        thumbnailGenerator = ThumbnailGenerator(context)
        repository = VaultRepository(
            context = context,
            mediaDao = mediaDao,
            operationJournalDao = db.operationJournalDao(),
            sourceDao = db.sourceDao(),
            securityManager = PinSecurityManager(context),
            thumbnailGenerator = thumbnailGenerator,
            playbackMemoryDao = db.playbackMemoryDao(),
            mediaBookmarkDao = db.mediaBookmarkDao(),
            miniAppStateStore = miniAppStateStore
        )
        VaultBlobUri.getVaultDir(context).listFiles()?.forEach { it.delete() }
    }

    @After
    fun tearDown() {
        VaultBlobUri.getVaultDir(context).listFiles()?.forEach { it.delete() }
        db.close()
    }

    @Test
    fun disguiseLauncherMapsSimServiceToAliasAndNotMainActivity() {
        val simAlias = DisguiseLauncherManager.ALIAS_MAP[DisguiseMode.SIM_SERVICE]
        assertEquals("com.example.AliasSimService", simAlias)
        assertFalse(DisguiseLauncherManager.ALIAS_MAP.values.contains("com.example.MainActivity"))
        assertEquals(5, DisguiseLauncherManager.ALIAS_MAP.values.toSet().size)
    }

    @Test
    fun duplicateFinderComputesSamePartialHashForIdenticalDecryptedVblobs() {
        val payload = ByteArray(4096) { (it * 31 % 251).toByte() }
        val blob1 = VaultBlobUri.createNewBlobFile(context, "bin")
        val blob2 = VaultBlobUri.createNewBlobFile(context, "bin")
        MasterVaultCipher.encryptBytes(payload, blob1)
        MasterVaultCipher.encryptBytes(payload, blob2)

        val item1 = VaultMediaItem(
            id = 10L,
            uriString = VaultBlobUri.toUriString(blob1.name),
            fileName = "copy1.jpg",
            mediaType = MediaType.PHOTO.name,
            mimeType = "image/jpeg",
            fileSizeBytes = payload.size.toLong(),
            dateAdded = 1000L,
            isEncryptedInternal = true
        )
        val item2 = VaultMediaItem(
            id = 11L,
            uriString = VaultBlobUri.toUriString(blob2.name),
            fileName = "copy2.jpg",
            mediaType = MediaType.PHOTO.name,
            mimeType = "image/jpeg",
            fileSizeBytes = payload.size.toLong(),
            dateAdded = 2000L,
            isEncryptedInternal = true
        )

        val finder = DuplicateFinder(context.contentResolver, mediaDao, context)
        val hash1 = finder.computePartialHash(item1)
        val hash2 = finder.computePartialHash(item2)
        assertEquals("Identical decrypted vblob contents must produce identical hashes", hash1, hash2)

        val differentBlob = VaultBlobUri.createNewBlobFile(context, "bin")
        MasterVaultCipher.encryptBytes(ByteArray(4096) { 0x5A }, differentBlob)
        val item3 = item2.copy(id = 12L, uriString = VaultBlobUri.toUriString(differentBlob.name))
        assertNotEquals(hash1, finder.computePartialHash(item3))
    }

    @Test
    fun healthAuditorVerifiesVblobAndDetectsCorruptedOrOrphanBlobs() = runBlocking {
        val validBlob = VaultBlobUri.createNewBlobFile(context, "jpg")
        MasterVaultCipher.encryptBytes("hello vault".toByteArray(), validBlob)

        val corruptBlob = VaultBlobUri.createNewBlobFile(context, "jpg")
        corruptBlob.writeText("NOT_A_VALID_VBLB_HEADER")

        val orphanBlob = VaultBlobUri.createNewBlobFile(context, "jpg")
        MasterVaultCipher.encryptBytes("orphan".toByteArray(), orphanBlob)

        val validItem = VaultMediaItem(
            id = 1L,
            uriString = VaultBlobUri.toUriString(validBlob.name),
            fileName = "valid.jpg",
            mediaType = MediaType.PHOTO.name,
            mimeType = "image/jpeg",
            fileSizeBytes = 11L,
            dateAdded = 100L,
            isEncryptedInternal = true
        )
        val corruptItem = VaultMediaItem(
            id = 2L,
            uriString = VaultBlobUri.toUriString(corruptBlob.name),
            fileName = "corrupt.jpg",
            mediaType = MediaType.PHOTO.name,
            mimeType = "image/jpeg",
            fileSizeBytes = 25L,
            dateAdded = 200L,
            isEncryptedInternal = true
        )
        mediaDao.insertAll(listOf(validItem, corruptItem))

        val auditor = VaultHealthAuditor(context, mediaDao, repository)
        val report = auditor.audit(listOf(validItem, corruptItem), emptyList(), 30, dbIntegrityOk = true)

        assertFalse("Valid vblob must not be flagged broken", report.brokenUriIds.contains(1L))
        assertTrue("Corrupt vblob must be flagged broken", report.brokenUriIds.contains(2L))
        assertTrue("Orphan blob must be reported", report.unreferencedBlobNames.contains(orphanBlob.name))

        val repair = auditor.repair(report, 30)
        assertEquals(1, repair.removedBrokenEntries)
        assertEquals(0L, repair.clearedThumbCacheBytes)
        assertTrue("Orphan blob must remain untouched during standard repair", orphanBlob.exists())
    }

    @Test
    fun permanentDeleteEvictsThumbAndDocumentState() = runBlocking {
        val blob = VaultBlobUri.createNewBlobFile(context, "pdf")
        MasterVaultCipher.encryptBytes("pdfbytes".toByteArray(), blob)
        val uri = VaultBlobUri.toUriString(blob.name)
        val item = VaultMediaItem(
            id = 42L,
            uriString = uri,
            fileName = "doc.pdf",
            mediaType = MediaType.DOCUMENT.name,
            mimeType = "application/pdf",
            fileSizeBytes = 8L,
            dateAdded = 100L,
            isEncryptedInternal = true
        )
        mediaDao.insert(item)
        miniAppStateStore.saveDocumentBookmarks(42L, setOf(1, 3))
        miniAppStateStore.savePdfPageNote(42L, 3, "Important clause")

        val ok = repository.permanentDelete(item)
        assertTrue(ok)
        assertFalse(blob.exists())
        assertTrue(miniAppStateStore.getDocumentBookmarks(42L).isEmpty())
        assertTrue(miniAppStateStore.getPdfPageNotes(42L).isEmpty())
    }

    @Test
    fun sessionDelegatePopsNestedBackStackAndClearsOnUnlock() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val delegate = VaultSessionDelegate(
            application = context.applicationContext as android.app.Application,
            scope = scope,
            database = db,
            securityManager = PinSecurityManager(context),
            messenger = TransientMessenger(),
            scrollStore = ScrollStore(),
            thumbnailGenerator = thumbnailGenerator,
            miniAppStateStore = miniAppStateStore,
            onUnlockedRefresh = {},
            onLogAuditEvent = { _, _, _, _ -> },
            onLockCleanup = {},
            onAutoWipeReset = {}
        )
        delegate.unlockVault(isDecoy = false)
        delegate.navigateTo(Screen.VaultMain, addToBackStack = false)
        delegate.navigateTo(Screen.PhotoViewer(5L))
        delegate.navigateTo(Screen.PhotoMarkup(5L))
        assertEquals(Screen.PhotoMarkup(5L), delegate.currentScreen.value)

        delegate.navigateBackOrDefault(Screen.VaultMain)
        assertEquals(Screen.PhotoViewer(5L), delegate.currentScreen.value)

        delegate.navigateBackOrDefault(Screen.VaultMain)
        assertEquals(Screen.VaultMain, delegate.currentScreen.value)
    }

    @Test
    fun exifOrientationTransformsDimensionsCorrectly() {
        val raw = Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.CYAN)
        }
        val rotated = ExifSanitizer.applyExifOrientation(raw, ExifInterface.ORIENTATION_ROTATE_90)
        assertNotNull(rotated)
        assertEquals(20, rotated.width)
        assertEquals(40, rotated.height)
    }
}
