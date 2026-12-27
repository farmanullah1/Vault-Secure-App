package com.example.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal object VaultDatabaseMajorMigrations {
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

    val MIGRATION_19_20 = object : Migration(19, 20) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE far_gallery_sync_items ADD COLUMN transferId TEXT NOT NULL DEFAULT ''")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_far_gallery_sync_items_transferId ON far_gallery_sync_items(transferId)")

            // Unify legacy "Far Gallery" directory into canonical "/Far-Gallery"
            var oldDirId: Long? = null
            var newDirId: Long? = null
            db.query("SELECT id FROM vault_directories WHERE fullPath = '/Far Gallery' LIMIT 1").use { c ->
                if (c.moveToFirst()) oldDirId = c.getLong(0)
            }
            db.query("SELECT id FROM vault_directories WHERE fullPath = '/Far-Gallery' LIMIT 1").use { c ->
                if (c.moveToFirst()) newDirId = c.getLong(0)
            }

            val oldId = oldDirId
            if (oldId != null && newDirId == null) {
                db.execSQL(
                    "UPDATE vault_directories SET name = 'Far-Gallery', fullPath = '/Far-Gallery', virtualKind = 'FAR_GALLERY', isSystemVirtual = 1 WHERE id = ?",
                    arrayOf<Any>(oldId)
                )
                newDirId = oldId
            } else {
                val targetId = newDirId
                if (oldId != null && targetId != null && oldId != targetId) {
                    db.execSQL(
                        "UPDATE vault_media SET directoryId = ? WHERE directoryId = ?",
                        arrayOf<Any>(targetId, oldId)
                    )
                    db.execSQL(
                        "UPDATE vault_directories SET parentId = ? WHERE parentId = ?",
                        arrayOf<Any>(targetId, oldId)
                    )
                    db.execSQL("DELETE FROM vault_directories WHERE id = ?", arrayOf<Any>(oldId))
                }
            }

            // Update child directory paths under /Far Gallery/... if any exist
            val childDirs = mutableListOf<Pair<Long, String>>()
            db.query("SELECT id, fullPath FROM vault_directories WHERE fullPath LIKE '/Far Gallery/%'").use { c ->
                while (c.moveToNext()) {
                    childDirs.add(c.getLong(0) to c.getString(1))
                }
            }
            for ((cid, path) in childDirs) {
                val migratedPath = "/Far-Gallery" + path.removePrefix("/Far Gallery")
                if (newDirId == null || !migratedPath.equals("/Far-Gallery", ignoreCase = true)) {
                    db.execSQL(
                        "UPDATE vault_directories SET fullPath = ? WHERE id = ?",
                        arrayOf<Any>(migratedPath, cid)
                    )
                }
            }

            // Unify media folder names, original directories, albums, cross-refs, and connections
            db.execSQL("UPDATE vault_media SET folderName = 'Far-Gallery' WHERE folderName = 'Far Gallery'")
            db.execSQL("UPDATE vault_media SET folderName = 'Far-Gallery/' || SUBSTR(folderName, 13) WHERE folderName LIKE 'Far Gallery/%'")
            db.execSQL("UPDATE vault_media SET originalDirectory = 'Far-Gallery' WHERE originalDirectory = 'Far Gallery'")

            var hasCanonicalAlbum = false
            db.query("SELECT 1 FROM vault_albums WHERE folderName = 'Far-Gallery' LIMIT 1").use { c ->
                hasCanonicalAlbum = c.moveToFirst()
            }
            if (!hasCanonicalAlbum) {
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO vault_albums (
                        folderName, iconKey, accentHex, isPinned, updatedAt,
                        parentFolderName, isLocked, pinHashHex, pinSaltHex, pinIterations,
                        description, isHiddenInMainGallery, coverMediaUri, sortOrder
                    )
                    SELECT
                        'Far-Gallery', iconKey, accentHex, isPinned, updatedAt,
                        parentFolderName, isLocked, pinHashHex, pinSaltHex, pinIterations,
                        description, isHiddenInMainGallery, coverMediaUri, sortOrder
                    FROM vault_albums WHERE folderName = 'Far Gallery'
                    """.trimIndent()
                )
            }
            db.execSQL("DELETE FROM vault_albums WHERE folderName = 'Far Gallery'")

            db.execSQL(
                """
                INSERT OR IGNORE INTO media_album_refs (mediaId, albumFolderName, addedAt)
                SELECT mediaId, 'Far-Gallery', addedAt FROM media_album_refs WHERE albumFolderName = 'Far Gallery'
                """.trimIndent()
            )
            db.execSQL("DELETE FROM media_album_refs WHERE albumFolderName = 'Far Gallery'")

            db.execSQL("UPDATE far_gallery_connections SET targetAlbumName = 'Far-Gallery' WHERE targetAlbumName = 'Far Gallery'")
            db.execSQL("UPDATE far_gallery_connections SET targetDirectoryPath = '/Far-Gallery' WHERE targetDirectoryPath = '/Far Gallery'")
            db.execSQL("UPDATE far_gallery_connections SET displayName = 'Far-Gallery' || SUBSTR(displayName, 12) WHERE displayName LIKE 'Far Gallery%'")
        }
    }

    val MIGRATION_20_21 = object : Migration(20, 21) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS personal_records (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    recordType TEXT NOT NULL,
                    title TEXT NOT NULL,
                    subtitleOrHint TEXT NOT NULL,
                    tagsCsv TEXT NOT NULL,
                    expiryEpochDay INTEGER,
                    linkedMediaId INTEGER,
                    isPinned INTEGER NOT NULL,
                    isFavorite INTEGER NOT NULL,
                    sealedPayload TEXT NOT NULL,
                    createdAt INTEGER NOT NULL,
                    updatedAt INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_personal_records_recordType ON personal_records(recordType)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_personal_records_expiryEpochDay ON personal_records(expiryEpochDay)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_personal_records_updatedAt ON personal_records(updatedAt)")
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
                val foundId = existingId
                if (foundId != null) {
                    dirIdsByPath[currentPath] = foundId
                    parentId = foundId
                } else {
                    val virtualKind = when (currentPath) {
                        "/Far-Gallery", "/Far Gallery" -> "FAR_GALLERY"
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

        listOf("Default", "Downloads", "Documents", "Camera", "Scans", "Browser", "Shared", "Far-Gallery")
            .forEach { ensurePath(it) }

        db.query("SELECT folderName FROM vault_albums").use { c ->
            while (c.moveToNext()) {
                val folder = c.getString(0).orEmpty()
                if (folder.isNotBlank()) ensurePath(folder)
            }
        }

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
}
