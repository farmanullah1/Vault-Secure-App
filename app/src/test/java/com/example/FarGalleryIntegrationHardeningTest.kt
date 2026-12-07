package com.example

import android.app.Activity
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.graphics.Color
import android.media.ExifInterface
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.FarGallerySyncItemEntity
import com.example.data.prefs.MiniAppStateStore
import com.example.data.repository.VaultRepository
import com.example.integration.FarGalleryIntegrationContract
import com.example.security.ExifSanitizer
import com.example.security.MasterVaultCipher
import com.example.security.PinSecurityManager
import com.example.security.VaultBlobUri
import com.example.ui.components.TransientMessenger
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.viewmodel.VaultMediaLibraryDelegate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FarGalleryIntegrationHardeningTest {

    private lateinit var context: Context
    private lateinit var db: VaultDatabase
    private lateinit var testMediaDir: File
    private lateinit var provider: InMemoryBlobProvider
    private val dbFilesToClean = mutableListOf<File>()
    private val scopesToCancel = mutableListOf<CoroutineScope>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        testMediaDir = File(context.filesDir, "fg_test_sources_${System.nanoTime()}").apply { mkdirs() }
        provider = Robolectric.setupContentProvider(InMemoryBlobProvider::class.java, PROVIDER_AUTHORITY).apply {
            backingDir = testMediaDir
        }
        clearCacheDirTempFiles()
        VaultBlobUri.getVaultDir(context).listFiles()?.forEach { it.delete() }
    }

    @After
    fun tearDown() {
        scopesToCancel.forEach { it.cancel() }
        db.close()
        testMediaDir.deleteRecursively()
        dbFilesToClean.forEach { file ->
            file.delete()
            File("${file.absolutePath}-wal").delete()
            File("${file.absolutePath}-shm").delete()
        }
        clearCacheDirTempFiles()
        VaultBlobUri.getVaultDir(context).listFiles()?.forEach { it.delete() }
    }

    private fun clearCacheDirTempFiles() {
        context.cacheDir.listFiles()?.forEach { file ->
            if (file.name.startsWith("fg_exif_") || file.name.startsWith("share_exif_")) {
                file.delete()
            }
        }
    }

    private fun createDelegate(isDecoy: Boolean = false): VaultMediaLibraryDelegate {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        scopesToCancel += scope
        val securityManager = PinSecurityManager(context)
        val thumbGen = ThumbnailGenerator(context)
        val miniAppStore = MiniAppStateStore(context)
        val repo = VaultRepository(
            context = context,
            mediaDao = db.mediaDao(),
            operationJournalDao = db.operationJournalDao(),
            sourceDao = db.sourceDao(),
            securityManager = securityManager,
            thumbnailGenerator = thumbGen,
            playbackMemoryDao = db.playbackMemoryDao(),
            mediaBookmarkDao = db.mediaBookmarkDao(),
            miniAppStateStore = miniAppStore,
            directoryDao = db.directoryDao(),
            albumDao = db.albumDao(),
            mediaAlbumRefDao = db.mediaAlbumRefDao(),
            transferHistoryDao = db.transferHistoryDao()
        )
        return VaultMediaLibraryDelegate(
            context = context,
            scope = scope,
            database = db,
            repository = repo,
            securityManager = securityManager,
            messenger = TransientMessenger(),
            isDecoyActive = MutableStateFlow(isDecoy),
            reportError = { _, _, _: ErrorCategory, _, _ -> }
        )
    }

    private fun createJpegWithSensitiveExif(
        fileName: String,
        color: Int = Color.rgb(42, 128, 220),
        orientation: Int = ExifInterface.ORIENTATION_ROTATE_90
    ): ByteArray {
        val rawFile = File(testMediaDir, "tmp_$fileName")
        val bmp = Bitmap.createBitmap(32, 24, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(color)
        rawFile.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 95, it) }
        bmp.recycle()

        val exif = ExifInterface(rawFile.absolutePath)
        exif.setAttribute(ExifInterface.TAG_MAKE, "PixelTest")
        exif.setAttribute(ExifInterface.TAG_MODEL, "Pixel 99 Pro")
        exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2026:11:01 14:32:10")
        exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE, "37/1,46/1,2976/100")
        exif.setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "N")
        exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE, "122/1,25/1,1000/100")
        exif.setAttribute(ExifInterface.TAG_GPS_LONGITUDE_REF, "W")
        exif.setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
        exif.saveAttributes()

        val bytes = rawFile.readBytes()
        rawFile.delete()
        return bytes
    }

    @Test
    fun contractParser_acceptsValidV1AndFailsClosedOnInvalidProtocolInputs() {
        val uri1 = Uri.parse("content://$PROVIDER_AUTHORITY/photo_1.jpg")
        val uri2 = Uri.parse("content://$PROVIDER_AUTHORITY/photo_2.jpg")
        val validIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/jpeg"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, arrayListOf(uri1, uri2))
            putExtra(FarGalleryIntegrationContract.EXTRA_PROTOCOL_VERSION, 1)
            putExtra(FarGalleryIntegrationContract.EXTRA_TRANSFER_ID, "tx-1001")
            putExtra(FarGalleryIntegrationContract.EXTRA_SOURCE_APP, FarGalleryIntegrationContract.SOURCE_APP_VALUE)
            putExtra(FarGalleryIntegrationContract.EXTRA_DESTINATION_FOLDER, "Far-Gallery")
            putExtra(FarGalleryIntegrationContract.EXTRA_IMPORT_MODE, FarGalleryIntegrationContract.IMPORT_MODE_VALUE)
            putExtra(FarGalleryIntegrationContract.EXTRA_SOURCE_ACTION, FarGalleryIntegrationContract.SOURCE_ACTION_VALUE)
            putStringArrayListExtra(FarGalleryIntegrationContract.EXTRA_ITEM_IDS, arrayListOf("fg-a", "fg-b"))
        }

        val parsed = FarGalleryIntegrationContract.parseIncomingIntent(validIntent)
        assertTrue(parsed.isProtocolIntent)
        assertTrue(parsed.isValid)
        assertEquals(1, parsed.protocolVersion)
        assertEquals("tx-1001", parsed.transferId)
        assertEquals("Far-Gallery", parsed.destinationFolder)
        assertEquals(listOf("fg-a", "fg-b"), parsed.itemIds)
        assertEquals(listOf(uri1, uri2), parsed.uris)

        val badVersion = FarGalleryIntegrationContract.parseIncomingIntent(
            Intent(validIntent).apply { putExtra(FarGalleryIntegrationContract.EXTRA_PROTOCOL_VERSION, 2) }
        )
        assertTrue(badVersion.isProtocolIntent)
        assertFalse(badVersion.isValid)
        assertEquals(FarGalleryIntegrationContract.STATUS_UNSUPPORTED, badVersion.errorStatus)
        assertEquals(FarGalleryIntegrationContract.ERROR_UNSUPPORTED_PROTOCOL_VERSION, badVersion.errorCode)

        val badSource = FarGalleryIntegrationContract.parseIncomingIntent(
            Intent(validIntent).apply { putExtra(FarGalleryIntegrationContract.EXTRA_SOURCE_APP, "com.evil.spoof") }
        )
        assertFalse(badSource.isValid)
        assertEquals(FarGalleryIntegrationContract.ERROR_UNEXPECTED_SOURCE_APP, badSource.errorCode)

        val spaceDestination = FarGalleryIntegrationContract.parseIncomingIntent(
            Intent(validIntent).apply { putExtra(FarGalleryIntegrationContract.EXTRA_DESTINATION_FOLDER, "Far Gallery") }
        )
        assertFalse(spaceDestination.isValid)
        assertEquals(FarGalleryIntegrationContract.ERROR_INVALID_DESTINATION, spaceDestination.errorCode)

        val badMode = FarGalleryIntegrationContract.parseIncomingIntent(
            Intent(validIntent).apply { putExtra(FarGalleryIntegrationContract.EXTRA_IMPORT_MODE, "COPY_ONLY") }
        )
        assertFalse(badMode.isValid)
        assertEquals(FarGalleryIntegrationContract.ERROR_INVALID_IMPORT_MODE, badMode.errorCode)

        val emptyUris = FarGalleryIntegrationContract.parseIncomingIntent(
            Intent(validIntent).apply { removeExtra(Intent.EXTRA_STREAM) }
        )
        assertFalse(emptyUris.isValid)
        assertEquals(FarGalleryIntegrationContract.STATUS_INVALID_URI, emptyUris.errorStatus)
        assertEquals(FarGalleryIntegrationContract.ERROR_EMPTY_TRANSFER, emptyUris.errorCode)

        val plainShare = FarGalleryIntegrationContract.parseIncomingIntent(
            Intent(Intent.ACTION_SEND).apply {
                type = "image/jpeg"
                putExtra(Intent.EXTRA_STREAM, uri1)
            }
        )
        assertFalse(plainShare.isProtocolIntent)
    }

    @Test
    fun inMemoryExifScrubber_stripsSensitiveMetadataPreservesOrientationAndCreatesZeroTempFiles() {
        val rawJpeg = createJpegWithSensitiveExif("exif_in_ram.jpg", orientation = ExifInterface.ORIENTATION_ROTATE_90)
        val beforeSummary = ExifSanitizer.inspectBytes(rawJpeg)
        assertTrue(beforeSummary.hasGps)
        assertEquals("PixelTest Pixel 99 Pro", beforeSummary.cameraMakeModel)
        assertNotNull(beforeSummary.dateTime)

        val cacheBefore = context.cacheDir.listFiles()?.map { it.name }.orEmpty().toSet()
        val scrubbed = ExifSanitizer.sanitizeJpegBytesInMemory(rawJpeg)
        val cacheAfter = context.cacheDir.listFiles()?.map { it.name }.orEmpty().toSet()
        assertEquals(cacheBefore, cacheAfter)

        val afterSummary = ExifSanitizer.inspectBytes(scrubbed)
        assertFalse(afterSummary.hasGps)
        assertNull(afterSummary.cameraMakeModel)
        assertNull(afterSummary.dateTime)
        assertEquals(ExifInterface.ORIENTATION_ROTATE_90, ExifSanitizer.readOrientation(scrubbed))

        val (w, h) = ExifSanitizer.readImageBounds(scrubbed)
        assertEquals(32, w)
        assertEquals(24, h)
    }

    @Test
    fun migration19To20_addsTransferIdAndUnifiesLegacyFarGalleryIntoHyphenatedDestination() {
        val dbName = "test_mig_19_20_${System.nanoTime()}.db"
        val dbFile = context.getDatabasePath(dbName)
        dbFilesToClean += dbFile

        val sqliteHelper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(19) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE vault_directories (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                parentId INTEGER,
                                name TEXT NOT NULL,
                                fullPath TEXT NOT NULL,
                                isHidden INTEGER NOT NULL DEFAULT 0,
                                isSystemVirtual INTEGER NOT NULL DEFAULT 0,
                                virtualKind TEXT NOT NULL DEFAULT 'STANDARD',
                                createdAt INTEGER NOT NULL DEFAULT 0,
                                updatedAt INTEGER NOT NULL DEFAULT 0
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE vault_media (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                uriString TEXT NOT NULL,
                                originalDirectory TEXT NOT NULL DEFAULT '',
                                fileName TEXT NOT NULL,
                                folderName TEXT NOT NULL DEFAULT 'Default',
                                directoryId INTEGER
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE vault_albums (
                                folderName TEXT NOT NULL PRIMARY KEY,
                                iconKey TEXT NOT NULL DEFAULT 'folder',
                                accentHex INTEGER NOT NULL DEFAULT 4279286145,
                                isPinned INTEGER NOT NULL DEFAULT 0,
                                updatedAt INTEGER NOT NULL DEFAULT 0,
                                parentFolderName TEXT NOT NULL DEFAULT '',
                                isLocked INTEGER NOT NULL DEFAULT 0,
                                pinHashHex TEXT NOT NULL DEFAULT '',
                                pinSaltHex TEXT NOT NULL DEFAULT '',
                                pinIterations INTEGER NOT NULL DEFAULT 210000,
                                description TEXT NOT NULL DEFAULT '',
                                isHiddenInMainGallery INTEGER NOT NULL DEFAULT 0,
                                coverMediaUri TEXT,
                                sortOrder INTEGER NOT NULL DEFAULT 0
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE media_album_refs (
                                mediaId INTEGER NOT NULL,
                                albumFolderName TEXT NOT NULL,
                                addedAt INTEGER NOT NULL DEFAULT 0,
                                PRIMARY KEY(mediaId, albumFolderName)
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE far_gallery_connections (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                displayName TEXT NOT NULL,
                                targetAlbumName TEXT NOT NULL,
                                targetDirectoryPath TEXT NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            CREATE TABLE far_gallery_sync_items (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                connectionId INTEGER NOT NULL,
                                remoteKey TEXT NOT NULL,
                                fileName TEXT NOT NULL,
                                fileSizeBytes INTEGER NOT NULL,
                                sourceLastModified INTEGER NOT NULL,
                                contentSha256 TEXT NOT NULL,
                                localMediaId INTEGER,
                                syncState TEXT NOT NULL,
                                syncedAt INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )

                        db.execSQL("INSERT INTO vault_directories (id, parentId, name, fullPath, isSystemVirtual, virtualKind) VALUES (1, NULL, 'Internal Vault', '/', 1, 'ROOT')")
                        db.execSQL("INSERT INTO vault_directories (id, parentId, name, fullPath, isSystemVirtual, virtualKind) VALUES (9, 1, 'Far Gallery', '/Far Gallery', 1, 'FAR_GALLERY')")
                        db.execSQL("INSERT INTO vault_directories (id, parentId, name, fullPath, isSystemVirtual, virtualKind) VALUES (10, 9, 'Trips', '/Far Gallery/Trips', 0, 'STANDARD')")
                        db.execSQL("INSERT INTO vault_albums (folderName, isPinned, description) VALUES ('Far Gallery', 1, 'Old Space Album')")
                        db.execSQL("INSERT INTO vault_media (id, uriString, originalDirectory, fileName, folderName, directoryId) VALUES (42, 'vblob://a.jpg', 'Far Gallery', 'a.jpg', 'Far Gallery', 9)")
                        db.execSQL("INSERT INTO vault_media (id, uriString, originalDirectory, fileName, folderName, directoryId) VALUES (43, 'vblob://b.jpg', 'Far Gallery', 'b.jpg', 'Far Gallery/Trips', 10)")
                        db.execSQL("INSERT INTO media_album_refs (mediaId, albumFolderName, addedAt) VALUES (42, 'Far Gallery', 1234)")
                        db.execSQL("INSERT INTO far_gallery_connections (id, displayName, targetAlbumName, targetDirectoryPath) VALUES (1, 'Far Gallery (Share Import)', 'Far Gallery', '/Far Gallery')")
                        db.execSQL("INSERT INTO far_gallery_sync_items (id, connectionId, remoteKey, fileName, fileSizeBytes, sourceLastModified, contentSha256, localMediaId, syncState, syncedAt) VALUES (1, 1, 'rk_1', 'a.jpg', 100, 50, 'abc', 42, 'IMPORTED', 99)")
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        val writable = sqliteHelper.writableDatabase
        VaultDatabase.MIGRATION_19_20.migrate(writable)

        writable.query("SELECT transferId FROM far_gallery_sync_items WHERE id = 1").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("", c.getString(0))
        }
        writable.query("SELECT fullPath, name FROM vault_directories WHERE id = 9").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("/Far-Gallery", c.getString(0))
            assertEquals("Far-Gallery", c.getString(1))
        }
        writable.query("SELECT fullPath FROM vault_directories WHERE id = 10").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("/Far-Gallery/Trips", c.getString(0))
        }
        writable.query("SELECT folderName, originalDirectory FROM vault_media WHERE id = 42").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Far-Gallery", c.getString(0))
            assertEquals("Far-Gallery", c.getString(1))
        }
        writable.query("SELECT folderName FROM vault_media WHERE id = 43").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Far-Gallery/Trips", c.getString(0))
        }
        writable.query("SELECT COUNT(*) FROM vault_albums WHERE folderName = 'Far Gallery'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals(0, c.getInt(0))
        }
        writable.query("SELECT description FROM vault_albums WHERE folderName = 'Far-Gallery'").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Old Space Album", c.getString(0))
        }
        writable.query("SELECT albumFolderName FROM media_album_refs WHERE mediaId = 42").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Far-Gallery", c.getString(0))
        }
        writable.query("SELECT displayName, targetAlbumName, targetDirectoryPath FROM far_gallery_connections WHERE id = 1").use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("Far-Gallery (Share Import)", c.getString(0))
            assertEquals("Far-Gallery", c.getString(1))
            assertEquals("/Far-Gallery", c.getString(2))
        }
        sqliteHelper.close()
    }

    @Test
    fun protocolTransfer_endToEndVerifyDeduplicateCancelAndDecoyBlock() = runBlocking {
        // 1. Decoy mode fails closed with STATUS_DECOY_BLOCKED and zero imported items
        val decoyDelegate = createDelegate(isDecoy = true)
        val uri1 = provider.registerBlob("sunset_trip.jpg", "image/jpeg", createJpegWithSensitiveExif("sunset_trip.jpg"))
        val decoyIntent = buildProtocolIntent(
            transferId = "tx-decoy",
            uris = listOf(uri1),
            itemIds = listOf("fg-decoy-1")
        )
        decoyDelegate.queueFarGalleryProtocolTransfer(FarGalleryIntegrationContract.parseIncomingIntent(decoyIntent))
        decoyDelegate.commitFarGalleryTransfer(stripExifPhotos = true)
        val decoyOutcome = decoyDelegate.farGalleryTransferOutcome.value!!
        assertEquals(Activity.RESULT_OK, decoyOutcome.resultCode)
        assertEquals(FarGalleryIntegrationContract.STATUS_DECOY_BLOCKED, decoyOutcome.results.single().status)
        assertEquals(FarGalleryIntegrationContract.ERROR_DECOY_SESSION, decoyOutcome.results.single().errorCode)
        assertTrue(db.mediaDao().getAllMedia().first().isEmpty())

        // 2. Real session cancel returns RESULT_CANCELED with AUTH_REQUIRED + real itemIds
        val realDelegate = createDelegate(isDecoy = false)
        realDelegate.queueFarGalleryProtocolTransfer(FarGalleryIntegrationContract.parseIncomingIntent(decoyIntent))
        assertNotNull(realDelegate.farGalleryTransferUiState.value)
        realDelegate.rejectFarGalleryTransfer(isDecoy = false)
        val cancelOutcome = realDelegate.farGalleryTransferOutcome.value!!
        assertEquals(Activity.RESULT_CANCELED, cancelOutcome.resultCode)
        assertEquals("fg-decoy-1", cancelOutcome.results.single().itemId)
        assertEquals(FarGalleryIntegrationContract.STATUS_AUTH_REQUIRED, cancelOutcome.results.single().status)
        assertEquals(FarGalleryIntegrationContract.ERROR_USER_CANCELLED, cancelOutcome.results.single().errorCode)
        realDelegate.consumeFarGalleryTransferOutcome()

        // 3. Valid batch with 1 EXIF JPEG + 1 rejected file:// URI
        val fileSchemeUri = Uri.fromFile(File(testMediaDir, "forbidden.jpg"))
        val batchIntent = buildProtocolIntent(
            transferId = "tx-batch-01",
            uris = listOf(uri1, fileSchemeUri),
            itemIds = listOf("fg-item-100", "fg-item-200")
        )
        realDelegate.queueFarGalleryProtocolTransfer(FarGalleryIntegrationContract.parseIncomingIntent(batchIntent))
        val deferred = CompletableDeferred<Unit>()
        realDelegate.commitFarGalleryTransfer(stripExifPhotos = true) { deferred.complete(Unit) }
        deferred.await()

        val outcome = realDelegate.farGalleryTransferOutcome.value!!
        assertEquals(Activity.RESULT_OK, outcome.resultCode)
        assertEquals("tx-batch-01", outcome.transferId)
        assertEquals(2, outcome.results.size)

        val r0 = outcome.results[0]
        assertEquals("fg-item-100", r0.itemId)
        assertEquals("Unexpected r0 errorCode=${r0.errorCode}", FarGalleryIntegrationContract.STATUS_VERIFIED, r0.status)
        assertEquals(64, r0.sha256?.length)
        assertTrue(r0.sizeBytes > 0L)

        val r1 = outcome.results[1]
        assertEquals("fg-item-200", r1.itemId)
        assertEquals(FarGalleryIntegrationContract.STATUS_INVALID_URI, r1.status)
        assertEquals(FarGalleryIntegrationContract.ERROR_NON_CONTENT_URI, r1.errorCode)

        // Verify stored item, album link, decrypted RAM-scrubbed JPEG EXIF, and zero temp files
        val storedItems = db.mediaDao().getAllMedia().first()
        assertEquals(1, storedItems.size)
        val stored = storedItems.single()
        assertEquals("sunset_trip.jpg", stored.fileName)
        assertEquals("Far-Gallery", stored.folderName)
        assertTrue(db.mediaAlbumRefDao().getAlbumNamesForMedia(stored.id).contains("Far-Gallery"))
        val blobFile = VaultBlobUri.resolveFile(context, stored.uriString)!!
        val decrypted = MasterVaultCipher.decryptToBytes(blobFile)
        val shaVerify = MessageDigest.getInstance("SHA-256").digest(decrypted).joinToString("") { "%02x".format(it) }
        assertEquals(r0.sha256, shaVerify)
        assertFalse(ExifSanitizer.inspectBytes(decrypted).hasGps)
        assertEquals(ExifInterface.ORIENTATION_ROTATE_90, ExifSanitizer.readOrientation(decrypted))
        assertTrue(context.cacheDir.listFiles()?.none { it.name.startsWith("fg_exif_") } == true)
        assertFalse(db.transferHistoryDao().observeRecent(10).first().isEmpty())

        // 4. Re-sending same transferId+itemId returns STATUS_DUPLICATE_REUSED without creating extra blob
        val blobsBefore = VaultBlobUri.getVaultDir(context).listFiles()?.size ?: 0
        realDelegate.consumeFarGalleryTransferOutcome()
        val replayIntent = buildProtocolIntent(
            transferId = "tx-batch-01",
            uris = listOf(uri1),
            itemIds = listOf("fg-item-100")
        )
        realDelegate.queueFarGalleryProtocolTransfer(FarGalleryIntegrationContract.parseIncomingIntent(replayIntent))
        val replayDeferred = CompletableDeferred<Unit>()
        realDelegate.commitFarGalleryTransfer(stripExifPhotos = true) { replayDeferred.complete(Unit) }
        replayDeferred.await()

        val replayOutcome = realDelegate.farGalleryTransferOutcome.value!!
        assertEquals(FarGalleryIntegrationContract.STATUS_DUPLICATE_REUSED, replayOutcome.results.single().status)
        assertEquals(r0.sha256, replayOutcome.results.single().sha256)
        assertEquals(blobsBefore, VaultBlobUri.getVaultDir(context).listFiles()?.size ?: 0)
        assertEquals(1, db.mediaDao().getAllMedia().first().size)

        // 5. Sending identical bytes under a new transferId hits SHA-256 dedupe, returns STATUS_DUPLICATE_REUSED, and leaves 0 orphan blobs
        val duplicateBytesUri = provider.registerBlob("sunset_trip_dup.jpg", "image/jpeg", createJpegWithSensitiveExif("sunset_trip.jpg"))
        realDelegate.consumeFarGalleryTransferOutcome()
        val dedupeIntent = buildProtocolIntent(
            transferId = "tx-batch-02",
            uris = listOf(duplicateBytesUri),
            itemIds = listOf("fg-item-999")
        )
        realDelegate.queueFarGalleryProtocolTransfer(FarGalleryIntegrationContract.parseIncomingIntent(dedupeIntent))
        val dedupeDeferred = CompletableDeferred<Unit>()
        realDelegate.commitFarGalleryTransfer(stripExifPhotos = true) { dedupeDeferred.complete(Unit) }
        dedupeDeferred.await()

        val dedupeOutcome = realDelegate.farGalleryTransferOutcome.value!!
        assertEquals(FarGalleryIntegrationContract.STATUS_DUPLICATE_REUSED, dedupeOutcome.results.single().status)
        assertEquals(blobsBefore, VaultBlobUri.getVaultDir(context).listFiles()?.size ?: 0)
        assertEquals(1, db.mediaDao().getAllMedia().first().size)
        val loggedDup = db.farGalleryDao().getSyncItemByTransferAndKey("tx-batch-02", "fg_tx://tx-batch-02/fg-item-999")
        assertEquals(FarGallerySyncItemEntity.STATE_SKIPPED_DUPLICATE, loggedDup?.syncState)
    }

    private fun buildProtocolIntent(
        transferId: String,
        uris: List<Uri>,
        itemIds: List<String>
    ): Intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
        type = "image/jpeg"
        putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        putExtra(FarGalleryIntegrationContract.EXTRA_PROTOCOL_VERSION, FarGalleryIntegrationContract.PROTOCOL_VERSION)
        putExtra(FarGalleryIntegrationContract.EXTRA_TRANSFER_ID, transferId)
        putExtra(FarGalleryIntegrationContract.EXTRA_SOURCE_APP, FarGalleryIntegrationContract.SOURCE_APP_VALUE)
        putExtra(FarGalleryIntegrationContract.EXTRA_DESTINATION_FOLDER, FarGalleryIntegrationContract.DESTINATION_FOLDER_VALUE)
        putExtra(FarGalleryIntegrationContract.EXTRA_IMPORT_MODE, FarGalleryIntegrationContract.IMPORT_MODE_VALUE)
        putExtra(FarGalleryIntegrationContract.EXTRA_SOURCE_ACTION, FarGalleryIntegrationContract.SOURCE_ACTION_VALUE)
        putStringArrayListExtra(FarGalleryIntegrationContract.EXTRA_ITEM_IDS, ArrayList(itemIds))
    }

    class InMemoryBlobProvider : ContentProvider() {
        var backingDir: File? = null
        private data class Entry(val name: String, val mime: String, val file: File)
        private val entries = mutableMapOf<String, Entry>()

        fun registerBlob(name: String, mime: String, bytes: ByteArray): Uri {
            val dir = requireNotNull(backingDir)
            val file = File(dir, "prov_${entries.size}_$name").apply { writeBytes(bytes) }
            val path = "/$name"
            entries[path] = Entry(name, mime, file)
            return Uri.parse("content://$PROVIDER_AUTHORITY$path")
        }

        override fun onCreate(): Boolean = true

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?
        ): Cursor? {
            val entry = entries[uri.path] ?: return null
            val cursor = MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE))
            cursor.addRow(arrayOf<Any>(entry.name, entry.file.length()))
            return cursor
        }

        override fun getType(uri: Uri): String? = entries[uri.path]?.mime

        override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
            val entry = entries[uri.path] ?: return null
            return ParcelFileDescriptor.open(entry.file, ParcelFileDescriptor.MODE_READ_ONLY)
        }

        override fun insert(uri: Uri, values: ContentValues?): Uri? = null
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
    }

    companion object {
        private const val PROVIDER_AUTHORITY = "com.example.test.fargallery.provider"
    }
}
