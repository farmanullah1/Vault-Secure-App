package com.example.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

internal object VaultDatabaseMigrations {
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
}
