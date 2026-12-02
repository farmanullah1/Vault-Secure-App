package com.example

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.VaultDatabase
import com.example.data.fargallery.FarGallerySyncRepository
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.repository.VaultDirectoryRepository
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class Phase5FarGallerySyncTest {

    private lateinit var context: Context
    private lateinit var db: VaultDatabase
    private lateinit var syncRepo: FarGallerySyncRepository
    private lateinit var dirRepo: VaultDirectoryRepository
    private lateinit var tempSourceDir: File

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dirRepo = VaultDirectoryRepository(
            db.directoryDao(),
            db.mediaDao(),
            db.albumDao(),
            db.mediaAlbumRefDao()
        )
        syncRepo = FarGallerySyncRepository(
            context = context,
            farGalleryDao = db.farGalleryDao(),
            mediaDao = db.mediaDao(),
            albumDao = db.albumDao(),
            mediaAlbumRefDao = db.mediaAlbumRefDao(),
            operationJournalDao = db.operationJournalDao(),
            directoryRepository = dirRepo,
            thumbnailGenerator = ThumbnailGenerator(context)
        )
        tempSourceDir = File(context.cacheDir, "far_gallery_test_src_${System.nanoTime()}").apply {
            mkdirs()
        }
    }

    @After
    fun tearDown() {
        db.close()
        tempSourceDir.deleteRecursively()
        VaultBlobUri.getVaultDir(context).listFiles()?.forEach { it.delete() }
    }

    @Test
    fun safFolderSync_copyAndEncrypt_idempotent_dedupe_and_deletionIndependent() = runBlocking {
        val photoBytes = ByteArray(4096) { (it * 7 + 13).toByte() }
        val videoBytes = ByteArray(8192) { (it * 3 + 5).toByte() }
        val docBytes = "Notes ignored when autoImportDocuments=false".toByteArray()

        val photoFile = File(tempSourceDir, "vacation_sunset.jpg").apply { writeBytes(photoBytes) }
        val videoFile = File(tempSourceDir, "beach_clip.mp4").apply { writeBytes(videoBytes) }
        File(tempSourceDir, "readme.txt").apply { writeBytes(docBytes) }

        val conn = syncRepo.connectSafFolder(Uri.fromFile(tempSourceDir), takePersistable = false)
        assertEquals(FarGalleryConnectionEntity.STATUS_CONNECTED, conn.status)
        assertEquals(FarGalleryConnectionEntity.METHOD_SAF_FOLDER, conn.connectionMethod)

        // When requireAuthBeforeProcessing=true and vault is locked, background sync refuses processing
        val lockedAttempt = syncRepo.syncConnection(conn.id, isVaultUnlocked = false)
        assertTrue(lockedAttempt.requiresAuth)
        assertEquals(0, lockedAttempt.importedCount)

        // Unlocked sync copies & encrypts eligible photo + video (skips txt since autoImportDocuments=false)
        val firstSync = syncRepo.syncConnection(conn.id, isVaultUnlocked = true)
        assertEquals(2, firstSync.importedCount)
        assertEquals(0, firstSync.failedCount)

        // Original files in external folder must remain untouched
        assertTrue(photoFile.exists())
        assertTrue(videoFile.exists())
        assertArrayEquals(photoBytes, photoFile.readBytes())
        assertArrayEquals(videoBytes, videoFile.readBytes())

        // Verify shared single encrypted record appears in /Far Gallery folder + Far Gallery album
        val mediaItems = db.mediaDao().getAllMedia().first()
        assertEquals(2, mediaItems.size)
        val farDir = db.directoryDao().getByFullPath(FarGallerySyncRepository.FAR_GALLERY_VIRTUAL_PATH)
        assertNotNull(farDir)
        assertNotNull(db.albumDao().getAlbum(FarGallerySyncRepository.FAR_GALLERY_FOLDER))

        mediaItems.forEach { item ->
            assertTrue(item.isEncryptedInternal)
            assertTrue(VaultBlobUri.isVaultBlob(item.uriString))
            assertEquals(FarGallerySyncRepository.FAR_GALLERY_FOLDER, item.folderName)
            assertEquals(FarGallerySyncRepository.FAR_GALLERY_SOURCE_ID, item.sourceId)
            assertEquals(farDir!!.id, item.directoryId)
            val refs = db.mediaAlbumRefDao().getAlbumNamesForMedia(item.id)
            assertTrue(refs.contains(FarGallerySyncRepository.FAR_GALLERY_FOLDER))
        }

        val importedPhoto = mediaItems.first { it.fileName == "vacation_sunset.jpg" }
        val decryptedBytes = MasterVaultCipher.decryptToBytes(
            VaultBlobUri.resolveFile(context, importedPhoto.uriString)!!
        )
        assertArrayEquals(photoBytes, decryptedBytes)

        // Re-sync must be idempotent (0 new imports)
        val secondSync = syncRepo.syncConnection(conn.id, isVaultUnlocked = true)
        assertEquals(0, secondSync.importedCount)
        assertEquals(2, secondSync.skippedExistingCount)

        // Identical bytes under a new filename must trigger SHA-256 duplicate skip
        File(tempSourceDir, "vacation_sunset_copy.jpg").writeBytes(photoBytes)
        val thirdSync = syncRepo.syncConnection(conn.id, isVaultUnlocked = true)
        assertEquals(0, thirdSync.importedCount)
        assertEquals(1, thirdSync.skippedDuplicateCount)
        assertEquals(2, db.mediaDao().getAllMedia().first().size)

        // Deleting original SAF source files leaves encrypted vault copies completely intact
        assertTrue(photoFile.delete())
        val stillDecrypted = MasterVaultCipher.decryptToBytes(
            VaultBlobUri.resolveFile(context, importedPhoto.uriString)!!
        )
        assertArrayEquals(photoBytes, stillDecrypted)

        // Disconnect retains imported vault media while marking connection DISCONNECTED
        syncRepo.disconnect(conn.id)
        val afterDisconnect = db.farGalleryDao().getConnectionById(conn.id)
        assertEquals(FarGalleryConnectionEntity.STATUS_DISCONNECTED, afterDisconnect?.status)
        assertEquals(2, db.mediaDao().getAllMedia().first().size)
    }

    @Test
    fun missingFolder_marksPermissionLost_andShareImportRecordsHistory() = runBlocking {
        val missingDir = File(context.cacheDir, "does_not_exist_${System.nanoTime()}")
        val conn = syncRepo.connectSafFolder(Uri.fromFile(missingDir), takePersistable = false)

        val res = syncRepo.syncConnection(conn.id, isVaultUnlocked = true)
        assertTrue(res.permissionLost)
        val updated = db.farGalleryDao().getConnectionById(conn.id)
        assertEquals(FarGalleryConnectionEntity.STATUS_PERMISSION_LOST, updated?.status)

        syncRepo.enableShareFallbackMode()
        syncRepo.recordShareImportForFarGallery(
            mediaId = 999L,
            fileName = "shared_far.jpg",
            sizeBytes = 2048L,
            sha256 = "abc123"
        )
        val importedCount = db.farGalleryDao().countImportedForConnection(conn.id)
        assertTrue(importedCount >= 1)
    }

    @Test
    fun migration_17_to_18_addsColumnsWithoutDataLoss() {
        val sqliteHelper = FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(context)
                .name("test_mig_17_18_${System.nanoTime()}.db")
                .callback(object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(17) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS far_gallery_connections (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                displayName TEXT NOT NULL,
                                connectionMethod TEXT NOT NULL,
                                treeUri TEXT NOT NULL,
                                targetAlbumName TEXT NOT NULL,
                                targetDirectoryPath TEXT NOT NULL,
                                status TEXT NOT NULL,
                                autoImportPhotos INTEGER NOT NULL,
                                autoImportVideos INTEGER NOT NULL,
                                skipDuplicates INTEGER NOT NULL,
                                preserveFilenames INTEGER NOT NULL,
                                manualOnly INTEGER NOT NULL,
                                syncOnWifiOnly INTEGER NOT NULL,
                                syncWhileChargingOnly INTEGER NOT NULL,
                                stripExifOnImport INTEGER NOT NULL,
                                lastSyncAt INTEGER NOT NULL,
                                lastSyncedCount INTEGER NOT NULL,
                                lastError TEXT NOT NULL,
                                createdAt INTEGER NOT NULL,
                                updatedAt INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            """
                            INSERT INTO far_gallery_connections (
                                id, displayName, connectionMethod, treeUri, targetAlbumName,
                                targetDirectoryPath, status, autoImportPhotos, autoImportVideos,
                                skipDuplicates, preserveFilenames, manualOnly, syncOnWifiOnly,
                                syncWhileChargingOnly, stripExifOnImport, lastSyncAt, lastSyncedCount,
                                lastError, createdAt, updatedAt
                            ) VALUES (
                                1, 'Far Gallery', 'SAF_FOLDER', 'content://test/tree', 'Far Gallery',
                                '/Far Gallery', 'CONNECTED', 1, 1, 1, 1, 0, 0, 0, 0, 100, 3, '', 10, 20
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val writable = sqliteHelper.writableDatabase
        VaultDatabase.MIGRATION_17_18.migrate(writable)
        writable.query(
            "SELECT displayName, autoImportAudio, autoImportDocuments, preserveMetadata, requireAuthBeforeProcessing, notifyOnSyncResult FROM far_gallery_connections WHERE id = 1"
        ).use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Far Gallery", cursor.getString(0))
            assertEquals(0, cursor.getInt(1))
            assertEquals(0, cursor.getInt(2))
            assertEquals(1, cursor.getInt(3))
            assertEquals(1, cursor.getInt(4))
            assertEquals(1, cursor.getInt(5))
        }
        sqliteHelper.close()
    }
}
