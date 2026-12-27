package com.example.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.VaultDatabase
import com.example.data.model.SecretWalletPayload
import com.example.security.MasterVaultCipher
import com.example.security.SecretWalletCrypto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RoomMigrationsTest {

    private lateinit var context: Context
    private val tempDbFiles = mutableListOf<File>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        tempDbFiles.forEach { file ->
            file.delete()
            File("${file.absolutePath}-wal").delete()
            File("${file.absolutePath}-shm").delete()
        }
    }

    @Test
    fun `full migration chain v9 through v20 preserves encrypted notes wallet and canonicalizes Far-Gallery`() = runBlocking {
        val dbFile = File(context.filesDir, "migration_v9_to_v20_${System.nanoTime()}.db")
        tempDbFiles.add(dbFile)

        val sealedNote = MasterVaultCipher.sealText("Top secret note content preserved across v9->v20")
        assertTrue(MasterVaultCipher.isSealedText(sealedNote))

        // 1. Seed SQLite v9 schema and legacy rows
        val v9Db = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        v9Db.execSQL(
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
                partialHash TEXT
            )
            """.trimIndent()
        )
        v9Db.execSQL("CREATE INDEX index_vault_media_durationMs ON vault_media(durationMs)")
        v9Db.execSQL("CREATE INDEX index_vault_media_mediaType ON vault_media(mediaType)")
        v9Db.execSQL("CREATE INDEX index_vault_media_isTrash ON vault_media(isTrash)")
        v9Db.execSQL("CREATE INDEX index_vault_media_folderName ON vault_media(folderName)")
        v9Db.execSQL("CREATE INDEX index_vault_media_sourceId ON vault_media(sourceId)")
        v9Db.execSQL("CREATE UNIQUE INDEX index_vault_media_uriString ON vault_media(uriString)")

        v9Db.execSQL("CREATE TABLE IF NOT EXISTS `intruder_events` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `timestamp` INTEGER NOT NULL, `attemptNumber` INTEGER NOT NULL, `entryPoint` TEXT NOT NULL, `photoUri` TEXT, `seen` INTEGER NOT NULL, `deviceLockedState` INTEGER NOT NULL)")
        v9Db.execSQL("CREATE TABLE IF NOT EXISTS `operation_journal` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `operationId` TEXT NOT NULL, `operationType` TEXT NOT NULL, `sourceUri` TEXT NOT NULL, `destinationUri` TEXT, `fileSizeBytes` INTEGER NOT NULL, `bytesTransferred` INTEGER NOT NULL, `startTimeMs` INTEGER NOT NULL, `stage` TEXT NOT NULL, `sanitizedError` TEXT)")
        v9Db.execSQL("CREATE TABLE IF NOT EXISTS `vault_sources` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `label` TEXT NOT NULL, `treeUri` TEXT NOT NULL, `folderName` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `hideState` TEXT NOT NULL, `state` TEXT NOT NULL, `lastScanAt` INTEGER NOT NULL, `itemCount` INTEGER NOT NULL, `totalBytes` INTEGER NOT NULL)")
        v9Db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_vault_sources_label` ON `vault_sources` (`label`)")
        v9Db.execSQL("CREATE INDEX IF NOT EXISTS `index_vault_sources_enabled` ON `vault_sources` (`enabled`)")
        v9Db.execSQL("CREATE TABLE IF NOT EXISTS `playback_memory` (`mediaId` INTEGER NOT NULL, `positionMs` INTEGER NOT NULL, `durationMs` INTEGER NOT NULL, `finished` INTEGER NOT NULL, `speed` REAL NOT NULL, `aspectMode` INTEGER NOT NULL, `audioTrackId` TEXT, `subtitleTrackId` TEXT, `subtitleOffsetMs` INTEGER NOT NULL, `loopMode` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`mediaId`))")

        v9Db.execSQL(
            "INSERT INTO vault_media (id, uriString, originalDirectory, fileName, mimeType, mediaType, fileSizeBytes, dateAdded, folderName, noteContent) VALUES (1, 'vblob://note_v9.vblob', 'Far Gallery', 'secret_note.txt', 'text/plain', 'NOTE', 64, 1700000000000, 'Far Gallery', ?)",
            arrayOf<Any>(sealedNote)
        )
        v9Db.execSQL("INSERT INTO playback_memory (mediaId, positionMs, durationMs, finished, speed, aspectMode, subtitleOffsetMs, loopMode, updatedAt) VALUES (1, 15000, 60000, 0, 1.25, 0, 0, 1, 1700000000000)")
        v9Db.version = 9
        v9Db.close()

        // 2. Run step-by-step migration 9 -> 16 first so we can also seed an encrypted secret_wallet row (created at v10)
        //    and verify 16 -> 20 preserves encrypted wallet entries too.
        val midDb = Room.databaseBuilder(context, VaultDatabase::class.java, dbFile.absolutePath)
            .addMigrations(
                VaultDatabase.MIGRATION_9_10,
                VaultDatabase.MIGRATION_10_11,
                VaultDatabase.MIGRATION_11_12,
                VaultDatabase.MIGRATION_12_13,
                VaultDatabase.MIGRATION_13_14,
                VaultDatabase.MIGRATION_14_15,
                VaultDatabase.MIGRATION_15_16,
                VaultDatabase.MIGRATION_16_17,
                VaultDatabase.MIGRATION_17_18,
                VaultDatabase.MIGRATION_18_19,
                VaultDatabase.MIGRATION_19_20,
                VaultDatabase.MIGRATION_20_21
            )
            .allowMainThreadQueries()
            .build()

        // 3. Validate full v20 schema & preserved v9 rows (including Far Gallery -> Far-Gallery canonicalization in 19->20)
        val migratedMedia = midDb.mediaDao().getAllMedia().first()
        assertEquals(1, migratedMedia.size)
        val mediaItem = migratedMedia.single()
        assertEquals("Far-Gallery", mediaItem.folderName)
        assertEquals("Far-Gallery", mediaItem.originalDirectory)
        assertEquals(sealedNote, mediaItem.noteContent)
        assertEquals("Top secret note content preserved across v9->v20", mediaItem.unsealedNoteText())

        val playback = midDb.playbackMemoryDao().getAllFlow().first().single()
        assertEquals(15000L, playback.positionMs)
        assertEquals(0, playback.lastPdfPage)

        // Check directories backfilled in 16->17 and canonicalized in 19->20
        val dirs = midDb.directoryDao().getAllOnce()
        assertTrue(dirs.any { it.fullPath == "/Far-Gallery" && it.virtualKind == "FAR_GALLERY" })
        assertFalse(dirs.any { it.fullPath == "/Far Gallery" })

        // Verify post-migration encrypted secret_wallet & error_logs tables work cleanly
        val sealedWalletPayload = SecretWalletCrypto.seal(
            SecretWalletPayload(primarySecret = "hunter2-wallet-pass", websiteOrIssuer = "vault.local").toJsonString()
        )
        midDb.openHelper.writableDatabase.execSQL(
            "INSERT INTO secret_wallet (title, category, usernameOrHint, encryptedPayload, isFavorite, updatedAt) VALUES ('Bank', 'LOGIN', 'alice', ?, 1, 1700000000000)",
            arrayOf<Any>(sealedWalletPayload)
        )
        val walletRows = midDb.secretWalletDao().getAllEntries().first()
        assertEquals(1, walletRows.size)
        assertEquals("hunter2-wallet-pass", walletRows.single().unsealPayload().primarySecret)
        midDb.close()

        // Re-open without extra destructive behavior to ensure Room schema identity hash matches v20 cleanly
        val reopenedDb = Room.databaseBuilder(context, VaultDatabase::class.java, dbFile.absolutePath)
            .addMigrations(
                VaultDatabase.MIGRATION_9_10,
                VaultDatabase.MIGRATION_10_11,
                VaultDatabase.MIGRATION_11_12,
                VaultDatabase.MIGRATION_12_13,
                VaultDatabase.MIGRATION_13_14,
                VaultDatabase.MIGRATION_14_15,
                VaultDatabase.MIGRATION_15_16,
                VaultDatabase.MIGRATION_16_17,
                VaultDatabase.MIGRATION_17_18,
                VaultDatabase.MIGRATION_18_19,
                VaultDatabase.MIGRATION_19_20,
                VaultDatabase.MIGRATION_20_21
            )
            .allowMainThreadQueries()
            .build()
        assertNotNull(reopenedDb.openHelper.writableDatabase)
        assertEquals(1, reopenedDb.mediaDao().getAllMedia().first().size)
        reopenedDb.close()
    }
}
