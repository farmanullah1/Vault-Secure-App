package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.VaultDatabase
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.data.repository.FileConflictPolicy
import com.example.data.repository.FileOperationRepository
import com.example.data.repository.VaultDirectoryRepository
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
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
import java.io.File

@RunWith(RobolectricTestRunner::class)
class Phase2StorageMigrationTest {

    private lateinit var context: Context
    private val dbFilesToClean = mutableListOf<File>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        dbFilesToClean.forEach { file ->
            file.delete()
            File("${file.absolutePath}-wal").delete()
            File("${file.absolutePath}-shm").delete()
        }
        VaultBlobUri.getVaultDir(context).listFiles()?.forEach { it.delete() }
    }

    @Test
    fun migration16To17_preservesExistingDataAndBackfillsDirectoriesAndAlbumRefs() = runBlocking {
        val dbFile = File(context.filesDir, "test_v16_migration_${System.nanoTime()}.db")
        dbFilesToClean.add(dbFile)

        // Create a raw v16 SQLite schema matching VaultDatabase v16
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        sqlite.execSQL(
            """
            CREATE TABLE vault_media (
                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                uriString TEXT NOT NULL,
                originalPathOrUri TEXT NOT NULL DEFAULT '',
                originalDirectory TEXT NOT NULL DEFAULT '',
                fileName TEXT NOT NULL,
                mimeType TEXT NOT NULL,
                mediaType TEXT NOT NULL,
                fileSizeBytes INTEGER NOT NULL,
                durationMs INTEGER NOT NULL DEFAULT 0,
                dateAdded INTEGER NOT NULL DEFAULT 0,
                width INTEGER NOT NULL DEFAULT 0,
                height INTEGER NOT NULL DEFAULT 0,
                isFavorite INTEGER NOT NULL DEFAULT 0,
                relativePath TEXT NOT NULL DEFAULT '',
                folderName TEXT NOT NULL DEFAULT 'Default',
                noteContent TEXT NOT NULL DEFAULT '',
                isTrash INTEGER NOT NULL DEFAULT 0,
                trashTimestamp INTEGER NOT NULL DEFAULT 0,
                lastPlayedPositionMs INTEGER NOT NULL DEFAULT 0,
                sourceId TEXT NOT NULL DEFAULT 'new',
                partialHash TEXT,
                tagsCsv TEXT NOT NULL DEFAULT '',
                isEncryptedInternal INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        sqlite.execSQL("CREATE INDEX index_vault_media_durationMs ON vault_media(durationMs)")
        sqlite.execSQL("CREATE INDEX index_vault_media_mediaType ON vault_media(mediaType)")
        sqlite.execSQL("CREATE INDEX index_vault_media_isTrash ON vault_media(isTrash)")
        sqlite.execSQL("CREATE INDEX index_vault_media_folderName ON vault_media(folderName)")
        sqlite.execSQL("CREATE INDEX index_vault_media_sourceId ON vault_media(sourceId)")
        sqlite.execSQL("CREATE UNIQUE INDEX index_vault_media_uriString ON vault_media(uriString)")

        sqlite.execSQL(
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
                pinIterations INTEGER NOT NULL DEFAULT 210000
            )
            """.trimIndent()
        )
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `intruder_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `attemptNumber` INTEGER NOT NULL, `entryPoint` TEXT NOT NULL, `photoUri` TEXT, `seen` INTEGER NOT NULL, `deviceLockedState` INTEGER NOT NULL)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `operation_journal` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `operationId` TEXT NOT NULL, `operationType` TEXT NOT NULL, `sourceUri` TEXT NOT NULL, `destinationUri` TEXT, `fileSizeBytes` INTEGER NOT NULL, `bytesTransferred` INTEGER NOT NULL, `startTimeMs` INTEGER NOT NULL, `stage` TEXT NOT NULL, `sanitizedError` TEXT)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `vault_sources` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `label` TEXT NOT NULL, `treeUri` TEXT NOT NULL, `folderName` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `hideState` TEXT NOT NULL, `state` TEXT NOT NULL, `lastScanAt` INTEGER NOT NULL, `itemCount` INTEGER NOT NULL, `totalBytes` INTEGER NOT NULL)")
        sqlite.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_vault_sources_label` ON `vault_sources` (`label`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_vault_sources_enabled` ON `vault_sources` (`enabled`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `playback_memory` (`mediaId` INTEGER NOT NULL, `positionMs` INTEGER NOT NULL, `durationMs` INTEGER NOT NULL, `finished` INTEGER NOT NULL, `speed` REAL NOT NULL, `aspectMode` INTEGER NOT NULL, `audioTrackId` TEXT, `subtitleTrackId` TEXT, `subtitleOffsetMs` INTEGER NOT NULL, `loopMode` INTEGER NOT NULL, `lastPdfPage` INTEGER NOT NULL, `pdfPageCount` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`mediaId`))")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_playback_memory_updatedAt` ON `playback_memory` (`updatedAt`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `secret_wallet` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `category` TEXT NOT NULL, `usernameOrHint` TEXT NOT NULL, `encryptedPayload` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `saved_filter_views` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `tabScope` TEXT NOT NULL, `sourceId` TEXT, `folderName` TEXT, `tagFilter` TEXT NOT NULL, `favoritesOnly` INTEGER NOT NULL, `sortOption` TEXT NOT NULL, `durationBucket` TEXT NOT NULL, `gridColumns` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `browser_bookmarks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `url` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `security_audit_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `category` TEXT NOT NULL, `severity` TEXT NOT NULL, `title` TEXT NOT NULL, `detail` TEXT NOT NULL)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_security_audit_events_timestamp` ON `security_audit_events` (`timestamp`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_security_audit_events_category` ON `security_audit_events` (`category`)")
        sqlite.execSQL("CREATE TABLE IF NOT EXISTS `media_bookmarks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `mediaId` INTEGER NOT NULL, `positionMs` INTEGER NOT NULL, `label` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_media_bookmarks_mediaId` ON `media_bookmarks` (`mediaId`)")
        sqlite.execSQL("CREATE INDEX IF NOT EXISTS `index_media_bookmarks_positionMs` ON `media_bookmarks` (`positionMs`)")
        sqlite.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `vault_media_fts` USING FTS4(`fileName` TEXT NOT NULL, `folderName` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, content=`vault_media`)")

        sqlite.execSQL("INSERT INTO vault_albums (folderName, isPinned) VALUES ('Trips/2026', 1)")
        sqlite.execSQL(
            """
            INSERT INTO vault_media (id, uriString, fileName, mimeType, mediaType, fileSizeBytes, dateAdded, folderName, isEncryptedInternal)
            VALUES (10, 'vblob://legacy_10.jpg', 'sunset.jpg', 'image/jpeg', 'PHOTO', 4096, 1700000000000, 'Trips/2026', 1)
            """.trimIndent()
        )
        sqlite.version = 16
        sqlite.close()

        val roomDb = Room.databaseBuilder(context, VaultDatabase::class.java, dbFile.absolutePath)
            .addMigrations(
                VaultDatabase.MIGRATION_16_17,
                VaultDatabase.MIGRATION_17_18,
                VaultDatabase.MIGRATION_18_19,
                VaultDatabase.MIGRATION_19_20,
                VaultDatabase.MIGRATION_20_21
            )
            .allowMainThreadQueries()
            .build()

        val migratedItem = roomDb.mediaDao().getMediaById(10L)
        assertNotNull(migratedItem)
        assertEquals("sunset.jpg", migratedItem!!.fileName)
        assertNotNull(migratedItem.directoryId)

        val trips2026Dir = roomDb.directoryDao().getByFullPath("/Trips/2026")
        assertNotNull(trips2026Dir)
        assertEquals(trips2026Dir!!.id, migratedItem.directoryId)

        val albumsForItem = roomDb.mediaAlbumRefDao().getAlbumNamesForMedia(10L)
        assertTrue(albumsForItem.contains("Trips/2026"))

        val farGalleryDir = roomDb.directoryDao().getByFullPath("/Far-Gallery")
        assertNotNull(farGalleryDir)

        roomDb.close()
    }

    @Test
    fun directoryAndFileOperations_copyMoveRenameAndMultiAlbumRefsWorkWithoutDuplication() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()

        try {
            val dirRepo = VaultDirectoryRepository(
                directoryDao = db.directoryDao(),
                mediaDao = db.mediaDao(),
                albumDao = db.albumDao(),
                mediaAlbumRefDao = db.mediaAlbumRefDao()
            )
            val fileOps = FileOperationRepository(
                context = context,
                mediaDao = db.mediaDao(),
                mediaAlbumRefDao = db.mediaAlbumRefDao(),
                directoryRepository = dirRepo,
                transferHistoryDao = db.transferHistoryDao(),
                operationJournalDao = db.operationJournalDao()
            )

            dirRepo.ensureRootAndStandardDirectories()
            val workDir = dirRepo.createDirectory(null, "Work")
            val archiveDir = dirRepo.createDirectory(workDir.id, "Archive")

            // Create real encrypted vblob:// file
            val payload = "Confidential contract bytes v1".toByteArray()
            val blobFile = VaultBlobUri.createNewBlobFile(context, "txt")
            val len = MasterVaultCipher.encryptBytes(payload, blobFile)
            val itemId = db.mediaDao().insert(
                VaultMediaItem(
                    uriString = VaultBlobUri.toUriString(blobFile.name),
                    fileName = "contract.txt",
                    mimeType = "text/plain",
                    mediaType = MediaType.DOCUMENT.name,
                    fileSizeBytes = len,
                    folderName = "Work",
                    directoryId = workDir.id,
                    isEncryptedInternal = true
                )
            )
            val item = db.mediaDao().getMediaById(itemId)!!

            // Link to multiple albums with zero file duplication
            fileOps.linkItemsToAlbum(listOf(itemId), "Work")
            fileOps.linkItemsToAlbum(listOf(itemId), "Important")
            val refs = db.mediaAlbumRefDao().getAlbumNamesForMedia(itemId).sorted()
            assertEquals(listOf("Important", "Work"), refs)

            // Copy encrypted item to Archive -> creates independent encrypted blob & caches SHA-256
            val copyResult = fileOps.copyItemsToDirectory(listOf(item), archiveDir, FileConflictPolicy.KEEP_BOTH)
            assertEquals(1, copyResult.succeeded)
            val copiedItem = db.mediaDao().getMediaById(copyResult.createdIds.first())!!
            assertNotEquals(item.uriString, copiedItem.uriString)
            assertEquals(archiveDir.id, copiedItem.directoryId)
            assertNotNull(copiedItem.contentSha256)
            val copiedBytes = MasterVaultCipher.decryptToBytes(VaultBlobUri.resolveFile(context, copiedItem.uriString)!!)
            assertTrue(payload.contentEquals(copiedBytes))

            // Rename directory Work -> Clients and verify descendant path + item folderName update
            assertTrue(dirRepo.renameDirectory(workDir.id, "Clients"))
            val updatedArchive = dirRepo.allDirectories.first().find { it.id == archiveDir.id }!!
            assertEquals("/Clients/Archive", updatedArchive.fullPath)
            val refreshedCopied = db.mediaDao().getMediaById(copiedItem.id)!!
            assertEquals("Clients/Archive", refreshedCopied.folderName)

            // Move item into Archive with KEEP_BOTH collision resolution (already has contract.txt)
            val updatedOrig = db.mediaDao().getMediaById(itemId)!!
            val moveResult = fileOps.moveItemsToDirectory(listOf(updatedOrig), updatedArchive, FileConflictPolicy.KEEP_BOTH)
            assertEquals(1, moveResult.succeeded)
            val movedOrig = db.mediaDao().getMediaById(itemId)!!
            assertEquals("contract (1).txt", movedOrig.fileName)
            assertEquals(updatedArchive.id, movedOrig.directoryId)

            // Compute recursive directory stats
            val allDirs = db.directoryDao().getAllOnce()
            val allItems = db.mediaDao().getAllMedia().first()
            val stats = VaultDirectoryRepository.computeDirectoryStats(allDirs, allItems)
            assertEquals(2, stats[workDir.id]!!.recursiveItemCount)
            assertFalse(db.transferHistoryDao().observeRecent(10).first().isEmpty())
        } finally {
            db.close()
        }
    }
}
