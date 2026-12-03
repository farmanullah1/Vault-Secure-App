package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.AlbumDao
import com.example.data.dao.BrowserBookmarkDao
import com.example.data.dao.DirectoryDao
import com.example.data.dao.ErrorLogDao
import com.example.data.dao.FarGalleryDao
import com.example.data.dao.IntruderEventDao
import com.example.data.dao.MediaAlbumRefDao
import com.example.data.dao.MediaBookmarkDao
import com.example.data.dao.MediaDao
import com.example.data.dao.OperationJournalDao
import com.example.data.dao.PlaybackMemoryDao
import com.example.data.dao.SavedFilterViewDao
import com.example.data.dao.SecretWalletDao
import com.example.data.dao.SecurityAuditDao
import com.example.data.dao.SourceDao
import com.example.data.dao.TransferHistoryDao
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.ErrorLogEntity
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.FarGallerySyncItemEntity
import com.example.data.model.IntruderEventEntity
import com.example.data.model.MediaBookmarkEntity
import com.example.data.model.OperationJournalEntity
import com.example.data.model.PlaybackMemoryEntity
import com.example.data.model.SavedFilterViewEntity
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecurityAuditEventEntity
import com.example.data.model.SourceEntity
import com.example.data.model.TransferHistoryEntity
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaFts
import com.example.data.model.VaultMediaItem

@Database(
    entities = [
        VaultMediaItem::class,
        VaultMediaFts::class,
        IntruderEventEntity::class,
        OperationJournalEntity::class,
        SourceEntity::class,
        PlaybackMemoryEntity::class,
        VaultAlbumEntity::class,
        SecretWalletEntry::class,
        SavedFilterViewEntity::class,
        BrowserBookmarkEntity::class,
        SecurityAuditEventEntity::class,
        MediaBookmarkEntity::class,
        VaultDirectoryEntity::class,
        VaultMediaAlbumCrossRef::class,
        FarGalleryConnectionEntity::class,
        FarGallerySyncItemEntity::class,
        TransferHistoryEntity::class,
        ErrorLogEntity::class
    ],
    version = 19,
    exportSchema = false
)
abstract class VaultDatabase : RoomDatabase() {

    abstract fun mediaDao(): MediaDao
    abstract fun intruderEventDao(): IntruderEventDao
    abstract fun operationJournalDao(): OperationJournalDao
    abstract fun sourceDao(): SourceDao
    abstract fun playbackMemoryDao(): PlaybackMemoryDao
    abstract fun albumDao(): AlbumDao
    abstract fun secretWalletDao(): SecretWalletDao
    abstract fun savedFilterViewDao(): SavedFilterViewDao
    abstract fun browserBookmarkDao(): BrowserBookmarkDao
    abstract fun securityAuditDao(): SecurityAuditDao
    abstract fun mediaBookmarkDao(): MediaBookmarkDao
    abstract fun directoryDao(): DirectoryDao
    abstract fun mediaAlbumRefDao(): MediaAlbumRefDao
    abstract fun farGalleryDao(): FarGalleryDao
    abstract fun transferHistoryDao(): TransferHistoryDao
    abstract fun errorLogDao(): ErrorLogDao

    companion object {
        @Volatile
        private var INSTANCE: VaultDatabase? = null

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vault_media ADD COLUMN tagsCsv TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS vault_albums (
                        folderName TEXT NOT NULL PRIMARY KEY,
                        iconKey TEXT NOT NULL DEFAULT 'folder',
                        accentHex INTEGER NOT NULL DEFAULT 4279286145,
                        isPinned INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS secret_wallet (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL DEFAULT 'LOGIN',
                        usernameOrHint TEXT NOT NULL DEFAULT '',
                        encryptedPayload TEXT NOT NULL DEFAULT '',
                        isFavorite INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saved_filter_views (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        tabScope TEXT NOT NULL DEFAULT 'ALL',
                        sourceId TEXT,
                        folderName TEXT,
                        tagFilter TEXT NOT NULL DEFAULT 'ALL',
                        favoritesOnly INTEGER NOT NULL DEFAULT 0,
                        sortOption TEXT NOT NULL DEFAULT 'DATE_DESC',
                        durationBucket TEXT NOT NULL DEFAULT 'ALL',
                        gridColumns INTEGER NOT NULL DEFAULT 3,
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS browser_bookmarks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        url TEXT NOT NULL,
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vault_media ADD COLUMN isEncryptedInternal INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE vault_albums ADD COLUMN parentFolderName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE vault_albums ADD COLUMN isLocked INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE vault_albums ADD COLUMN pinHashHex TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE vault_albums ADD COLUMN pinSaltHex TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE vault_albums ADD COLUMN pinIterations INTEGER NOT NULL DEFAULT 210000")

                db.execSQL(
                    "CREATE VIRTUAL TABLE IF NOT EXISTS `vault_media_fts` USING FTS4(`fileName` TEXT NOT NULL, `folderName` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, `noteContent` TEXT NOT NULL, content=`vault_media`)"
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_vault_media_fts_BEFORE_UPDATE`
                    BEFORE UPDATE ON `vault_media` BEGIN
                        DELETE FROM `vault_media_fts` WHERE `docid`=OLD.`rowid`;
                    END
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_vault_media_fts_BEFORE_DELETE`
                    BEFORE DELETE ON `vault_media` BEGIN
                        DELETE FROM `vault_media_fts` WHERE `docid`=OLD.`rowid`;
                    END
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_vault_media_fts_AFTER_UPDATE`
                    AFTER UPDATE ON `vault_media` BEGIN
                        INSERT INTO `vault_media_fts`(`docid`, `fileName`, `folderName`, `tagsCsv`, `noteContent`)
                        VALUES (NEW.`rowid`, NEW.`fileName`, NEW.`folderName`, NEW.`tagsCsv`, NEW.`noteContent`);
                    END
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_vault_media_fts_AFTER_INSERT`
                    AFTER INSERT ON `vault_media` BEGIN
                        INSERT INTO `vault_media_fts`(`docid`, `fileName`, `folderName`, `tagsCsv`, `noteContent`)
                        VALUES (NEW.`rowid`, NEW.`fileName`, NEW.`folderName`, NEW.`tagsCsv`, NEW.`noteContent`);
                    END
                    """.trimIndent()
                )
                db.execSQL("INSERT INTO `vault_media_fts`(`vault_media_fts`) VALUES('rebuild')")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TRIGGER IF EXISTS `room_fts_content_sync_vault_media_fts_BEFORE_UPDATE`")
                db.execSQL("DROP TRIGGER IF EXISTS `room_fts_content_sync_vault_media_fts_BEFORE_DELETE`")
                db.execSQL("DROP TRIGGER IF EXISTS `room_fts_content_sync_vault_media_fts_AFTER_UPDATE`")
                db.execSQL("DROP TRIGGER IF EXISTS `room_fts_content_sync_vault_media_fts_AFTER_INSERT`")
                db.execSQL("DROP TABLE IF EXISTS `vault_media_fts`")
                db.execSQL(
                    "CREATE VIRTUAL TABLE IF NOT EXISTS `vault_media_fts` USING FTS4(`fileName` TEXT NOT NULL, `folderName` TEXT NOT NULL, `tagsCsv` TEXT NOT NULL, content=`vault_media`)"
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_vault_media_fts_BEFORE_UPDATE`
                    BEFORE UPDATE ON `vault_media` BEGIN
                        DELETE FROM `vault_media_fts` WHERE `docid`=OLD.`rowid`;
                    END
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_vault_media_fts_BEFORE_DELETE`
                    BEFORE DELETE ON `vault_media` BEGIN
                        DELETE FROM `vault_media_fts` WHERE `docid`=OLD.`rowid`;
                    END
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_vault_media_fts_AFTER_UPDATE`
                    AFTER UPDATE ON `vault_media` BEGIN
                        INSERT INTO `vault_media_fts`(`docid`, `fileName`, `folderName`, `tagsCsv`)
                        VALUES (NEW.`rowid`, NEW.`fileName`, NEW.`folderName`, NEW.`tagsCsv`);
                    END
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TRIGGER IF NOT EXISTS `room_fts_content_sync_vault_media_fts_AFTER_INSERT`
                    AFTER INSERT ON `vault_media` BEGIN
                        INSERT INTO `vault_media_fts`(`docid`, `fileName`, `folderName`, `tagsCsv`)
                        VALUES (NEW.`rowid`, NEW.`fileName`, NEW.`folderName`, NEW.`tagsCsv`);
                    END
                    """.trimIndent()
                )
                db.execSQL("INSERT INTO `vault_media_fts`(`vault_media_fts`) VALUES('rebuild')")
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS security_audit_events (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        timestamp INTEGER NOT NULL DEFAULT 0,
                        category TEXT NOT NULL DEFAULT 'UNLOCK',
                        severity TEXT NOT NULL DEFAULT 'INFO',
                        title TEXT NOT NULL,
                        detail TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_security_audit_events_timestamp ON security_audit_events(timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_security_audit_events_category ON security_audit_events(category)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS media_bookmarks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        mediaId INTEGER NOT NULL,
                        positionMs INTEGER NOT NULL,
                        label TEXT NOT NULL,
                        createdAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_bookmarks_mediaId ON media_bookmarks(mediaId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_bookmarks_positionMs ON media_bookmarks(positionMs)")
            }
        }

        val MIGRATION_15_16 = object : Migration(15, 16) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE playback_memory ADD COLUMN lastPdfPage INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE playback_memory ADD COLUMN pdfPageCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_playback_memory_updatedAt ON playback_memory(updatedAt)")
            }
        }

        val MIGRATION_16_17 = object : Migration(16, 17) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vault_media ADD COLUMN directoryId INTEGER")
                db.execSQL("ALTER TABLE vault_media ADD COLUMN lastViewedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE vault_media ADD COLUMN lastPlayedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE vault_media ADD COLUMN contentSha256 TEXT")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_vault_media_directoryId ON vault_media(directoryId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_vault_media_lastViewedAt ON vault_media(lastViewedAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_vault_media_contentSha256 ON vault_media(contentSha256)")

                db.execSQL("ALTER TABLE vault_albums ADD COLUMN description TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE vault_albums ADD COLUMN isHiddenInMainGallery INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE vault_albums ADD COLUMN coverMediaUri TEXT")
                db.execSQL("ALTER TABLE vault_albums ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS vault_directories (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        parentId INTEGER,
                        name TEXT NOT NULL,
                        fullPath TEXT NOT NULL,
                        isHidden INTEGER NOT NULL DEFAULT 0,
                        isSystemVirtual INTEGER NOT NULL DEFAULT 0,
                        virtualKind TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_vault_directories_parentId ON vault_directories(parentId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_vault_directories_fullPath ON vault_directories(fullPath)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS media_album_refs (
                        mediaId INTEGER NOT NULL,
                        albumFolderName TEXT NOT NULL,
                        addedAt INTEGER NOT NULL DEFAULT 0,
                        PRIMARY KEY(mediaId, albumFolderName)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_album_refs_mediaId ON media_album_refs(mediaId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_media_album_refs_albumFolderName ON media_album_refs(albumFolderName)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS far_gallery_connections (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        displayName TEXT NOT NULL DEFAULT 'Far Gallery',
                        connectionMethod TEXT NOT NULL DEFAULT 'SAF_FOLDER',
                        treeUri TEXT NOT NULL DEFAULT '',
                        targetAlbumName TEXT NOT NULL DEFAULT 'Far Gallery',
                        targetDirectoryPath TEXT NOT NULL DEFAULT '/Far Gallery',
                        status TEXT NOT NULL DEFAULT 'DISCONNECTED',
                        autoImportPhotos INTEGER NOT NULL DEFAULT 1,
                        autoImportVideos INTEGER NOT NULL DEFAULT 1,
                        skipDuplicates INTEGER NOT NULL DEFAULT 1,
                        preserveFilenames INTEGER NOT NULL DEFAULT 1,
                        manualOnly INTEGER NOT NULL DEFAULT 0,
                        syncOnWifiOnly INTEGER NOT NULL DEFAULT 0,
                        syncWhileChargingOnly INTEGER NOT NULL DEFAULT 0,
                        stripExifOnImport INTEGER NOT NULL DEFAULT 0,
                        lastSyncAt INTEGER NOT NULL DEFAULT 0,
                        lastSyncedCount INTEGER NOT NULL DEFAULT 0,
                        lastError TEXT NOT NULL DEFAULT '',
                        createdAt INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS far_gallery_sync_items (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        connectionId INTEGER NOT NULL,
                        remoteKey TEXT NOT NULL,
                        fileName TEXT NOT NULL,
                        fileSizeBytes INTEGER NOT NULL,
                        sourceLastModified INTEGER NOT NULL,
                        contentSha256 TEXT NOT NULL,
                        localMediaId INTEGER,
                        syncState TEXT NOT NULL DEFAULT 'IMPORTED',
                        errorMessage TEXT NOT NULL DEFAULT '',
                        syncedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_far_gallery_sync_items_connectionId ON far_gallery_sync_items(connectionId)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_far_gallery_sync_items_connectionId_remoteKey ON far_gallery_sync_items(connectionId, remoteKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_far_gallery_sync_items_contentSha256 ON far_gallery_sync_items(contentSha256)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_far_gallery_sync_items_localMediaId ON far_gallery_sync_items(localMediaId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS transfer_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        operationId TEXT NOT NULL,
                        operationType TEXT NOT NULL,
                        title TEXT NOT NULL,
                        sourceSummary TEXT NOT NULL DEFAULT '',
                        destinationSummary TEXT NOT NULL DEFAULT '',
                        conflictPolicy TEXT NOT NULL DEFAULT 'KEEP_BOTH',
                        totalItems INTEGER NOT NULL DEFAULT 1,
                        processedItems INTEGER NOT NULL DEFAULT 0,
                        failedItems INTEGER NOT NULL DEFAULT 0,
                        totalBytes INTEGER NOT NULL DEFAULT 0,
                        processedBytes INTEGER NOT NULL DEFAULT 0,
                        status TEXT NOT NULL DEFAULT 'COMPLETED',
                        errorMessage TEXT NOT NULL DEFAULT '',
                        startedAt INTEGER NOT NULL DEFAULT 0,
                        finishedAt INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_transfer_history_operationId ON transfer_history(operationId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_transfer_history_startedAt ON transfer_history(startedAt)")

                backfillDirectoriesAndAlbumRefs(db)
            }
        }

        val MIGRATION_17_18 = object : Migration(17, 18) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE far_gallery_connections ADD COLUMN autoImportAudio INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE far_gallery_connections ADD COLUMN autoImportDocuments INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE far_gallery_connections ADD COLUMN preserveMetadata INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE far_gallery_connections ADD COLUMN requireAuthBeforeProcessing INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE far_gallery_connections ADD COLUMN notifyOnSyncResult INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_18_19 = object : Migration(18, 19) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS error_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        timestamp INTEGER NOT NULL DEFAULT 0,
                        lastOccurredAt INTEGER NOT NULL DEFAULT 0,
                        occurrenceCount INTEGER NOT NULL DEFAULT 1,
                        severity TEXT NOT NULL DEFAULT 'ERROR',
                        cause TEXT NOT NULL DEFAULT 'UNKNOWN',
                        status TEXT NOT NULL DEFAULT 'OPEN',
                        isFatal INTEGER NOT NULL DEFAULT 0,
                        fingerprint TEXT NOT NULL DEFAULT '',
                        appVersionName TEXT NOT NULL DEFAULT '1.0',
                        appVersionCode INTEGER NOT NULL DEFAULT 1,
                        deviceModel TEXT NOT NULL DEFAULT '',
                        osVersion TEXT NOT NULL DEFAULT '',
                        osApiLevel INTEGER NOT NULL DEFAULT 0,
                        encryptedTitle TEXT NOT NULL DEFAULT '',
                        encryptedMessage TEXT NOT NULL DEFAULT '',
                        encryptedStackTrace TEXT NOT NULL DEFAULT '',
                        encryptedContext TEXT NOT NULL DEFAULT '',
                        encryptedReproSteps TEXT NOT NULL DEFAULT '',
                        encryptedUserNotes TEXT NOT NULL DEFAULT ''
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_error_logs_timestamp ON error_logs(timestamp)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_error_logs_lastOccurredAt ON error_logs(lastOccurredAt)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_error_logs_severity ON error_logs(severity)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_error_logs_cause ON error_logs(cause)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_error_logs_status ON error_logs(status)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_error_logs_fingerprint ON error_logs(fingerprint)")
            }
        }

        private fun backfillDirectoriesAndAlbumRefs(db: SupportSQLiteDatabase) {
            val now = System.currentTimeMillis()
            val dirIdsByPath = mutableMapOf<String, Long>()
            db.execSQL(
                "INSERT OR IGNORE INTO vault_directories (id, parentId, name, fullPath, isHidden, isSystemVirtual, virtualKind, createdAt, updatedAt) VALUES (1, NULL, 'Internal Vault', '/', 0, 1, 'ROOT', ?, ?)",
                arrayOf<Any>(now, now)
            )
            dirIdsByPath["/"] = 1L

            fun ensurePath(rawFolder: String): Long {
                val cleanParts = rawFolder.trim().trim('/').split('/').map { it.trim() }.filter { it.isNotBlank() }
                if (cleanParts.isEmpty()) return 1L
                var parentId = 1L
                var currentPath = ""
                for (part in cleanParts) {
                    currentPath = "$currentPath/$part"
                    val cached = dirIdsByPath[currentPath]
                    if (cached != null) {
                        parentId = cached
                        continue
                    }
                    var existingId: Long? = null
                    db.query("SELECT id FROM vault_directories WHERE fullPath = ? LIMIT 1", arrayOf<Any>(currentPath)).use { c ->
                        if (c.moveToFirst()) existingId = c.getLong(0)
                    }
                    if (existingId != null) {
                        dirIdsByPath[currentPath] = existingId!!
                        parentId = existingId!!
                    } else {
                        val virtualKind = when (currentPath) {
                            "/Far Gallery" -> "FAR_GALLERY"
                            "/Downloads" -> "DOWNLOADS"
                            "/Documents" -> "DOCUMENTS"
                            "/Shared" -> "SHARED"
                            "/Camera" -> "CAMERA"
                            "/Scans" -> "SCANS"
                            "/Browser" -> "BROWSER"
                            else -> ""
                        }
                        val isSys = if (virtualKind.isNotEmpty()) 1 else 0
                        val stmt = db.compileStatement(
                            "INSERT INTO vault_directories (parentId, name, fullPath, isHidden, isSystemVirtual, virtualKind, createdAt, updatedAt) VALUES (?, ?, ?, 0, ?, ?, ?, ?)"
                        )
                        stmt.bindLong(1, parentId)
                        stmt.bindString(2, part)
                        stmt.bindString(3, currentPath)
                        stmt.bindLong(4, isSys.toLong())
                        stmt.bindString(5, virtualKind)
                        stmt.bindLong(6, now)
                        stmt.bindLong(7, now)
                        val newId = stmt.executeInsert()
                        stmt.close()
                        dirIdsByPath[currentPath] = newId
                        parentId = newId
                    }
                }
                return parentId
            }

            // Ensure standard directories exist
            listOf("Default", "Downloads", "Documents", "Camera", "Scans", "Browser", "Shared", "Far Gallery")
                .forEach { ensurePath(it) }

            // Backfill directories from existing albums
            db.query("SELECT folderName FROM vault_albums").use { c ->
                while (c.moveToNext()) {
                    val folder = c.getString(0).orEmpty()
                    if (folder.isNotBlank()) ensurePath(folder)
                }
            }

            // Backfill directoryId and media_album_refs for existing vault_media rows
            val mediaUpdates = mutableListOf<Triple<Long, String, Long>>()
            db.query("SELECT id, folderName, dateAdded FROM vault_media").use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val folder = c.getString(1).orEmpty().ifBlank { "Default" }
                    val added = c.getLong(2)
                    mediaUpdates.add(Triple(id, folder, added))
                }
            }

            val refStmt = db.compileStatement(
                "INSERT OR IGNORE INTO media_album_refs (mediaId, albumFolderName, addedAt) VALUES (?, ?, ?)"
            )
            val mediaDirStmt = db.compileStatement(
                "UPDATE vault_media SET directoryId = ? WHERE id = ?"
            )
            for ((mediaId, folder, addedAt) in mediaUpdates) {
                val dirId = ensurePath(folder)
                mediaDirStmt.clearBindings()
                mediaDirStmt.bindLong(1, dirId)
                mediaDirStmt.bindLong(2, mediaId)
                mediaDirStmt.executeUpdateDelete()

                refStmt.clearBindings()
                refStmt.bindLong(1, mediaId)
                refStmt.bindString(2, folder)
                refStmt.bindLong(3, addedAt)
                refStmt.executeInsert()
            }
            refStmt.close()
            mediaDirStmt.close()
        }

        fun getInstance(context: Context): VaultDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    VaultDatabase::class.java,
                    "sim_vault_database.db"
                )
                    .addMigrations(
                        MIGRATION_9_10,
                        MIGRATION_10_11,
                        MIGRATION_11_12,
                        MIGRATION_12_13,
                        MIGRATION_13_14,
                        MIGRATION_14_15,
                        MIGRATION_15_16,
                        MIGRATION_16_17,
                        MIGRATION_17_18,
                        MIGRATION_18_19
                    )
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
