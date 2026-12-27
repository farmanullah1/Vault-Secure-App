package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.core.ErrorBreadcrumbTracker
import com.example.core.ErrorCause
import com.example.core.ErrorCauseClassifier
import com.example.core.ErrorSeverity
import com.example.core.ErrorStatus
import com.example.core.LogPrivacyScrubber
import com.example.core.PreUnlockCrashSpool
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.repository.ErrorLogRepository
import com.example.viewmodel.ErrorLogDelegate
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
import java.io.File
import java.net.SocketTimeoutException

@RunWith(RobolectricTestRunner::class)
@org.robolectric.annotation.Config(sdk = [36])
class ErrorLogFeatureTest {

    private lateinit var context: Context
    private val tempDbFiles = mutableListOf<File>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        PreUnlockCrashSpool.clearInMemoryQueue()
        ErrorBreadcrumbTracker.clear()
        File(context.filesDir, "error_spool").deleteRecursively()
    }

    @After
    fun tearDown() {
        PreUnlockCrashSpool.clearInMemoryQueue()
        ErrorBreadcrumbTracker.clear()
        File(context.filesDir, "error_spool").deleteRecursively()
        tempDbFiles.forEach { file ->
            file.delete()
            File("${file.absolutePath}-wal").delete()
            File("${file.absolutePath}-shm").delete()
        }
    }

    @Test
    fun privacyScrubber_redactsSensitiveUrisPathsUrlsEmailsPinsAndTokens() {
        val raw = "Failed opening content://com.android.providers/media/42 at /storage/emulated/0/DCIM/secret.jpg " +
            "from https://private.example.com/login?token=abcdef123456 user=alice@example.com pin=4829 " +
            "sealed=v1n:YWJjZGVmMTIzNDU2Nzg5MA== file='tax_return.pdf' ip=192.168.1.44"
        val scrubbed = LogPrivacyScrubber.scrub(raw)

        assertFalse(scrubbed.contains("content://"))
        assertFalse(scrubbed.contains("/storage/emulated"))
        assertFalse(scrubbed.contains("https://private.example.com"))
        assertFalse(scrubbed.contains("alice@example.com"))
        assertFalse(scrubbed.contains("4829"))
        assertFalse(scrubbed.contains("v1n:"))
        assertFalse(scrubbed.contains("tax_return.pdf"))
        assertFalse(scrubbed.contains("192.168.1.44"))
        assertTrue(LogPrivacyScrubber.isCleanForExport(scrubbed))
    }

    @Test
    fun causeClassifier_mapsNetworkThirdPartyDeviceAppAndUnknownAccurately() {
        assertEquals(
            ErrorCause.NETWORK,
            ErrorCauseClassifier.classify(
                category = ErrorCategory.BROWSER,
                title = "Page Failed to Load",
                message = "Timeout reached",
                throwableClass = SocketTimeoutException::class.java.name
            )
        )
        assertEquals(
            ErrorCause.THIRD_PARTY,
            ErrorCauseClassifier.classify(
                title = "Biometric prompt failed",
                stackTrace = "at androidx.biometric.BiometricPrompt.authenticate(BiometricPrompt.java:100)"
            )
        )
        assertEquals(
            ErrorCause.DEVICE,
            ErrorCauseClassifier.classify(
                title = "Write failed",
                message = "ENOSPC (No space left on device)"
            )
        )
        assertEquals(
            ErrorCause.APP,
            ErrorCauseClassifier.classify(
                title = "Vault index mismatch",
                stackTrace = "at com.example.data.repository.VaultRepository.sync(VaultRepository.kt:88)"
            )
        )
        assertEquals(
            ErrorCause.UNKNOWN,
            ErrorCauseClassifier.classify(
                title = "Unexpected notice",
                message = "Generic state observed"
            )
        )
    }

    @Test
    fun breadcrumbTracker_retainsMax20StepsAndDeduplicatesConsecutiveScreens() {
        ErrorBreadcrumbTracker.recordScreen("Vault Home")
        ErrorBreadcrumbTracker.recordScreen("Vault Home")
        for (i in 1..25) {
            ErrorBreadcrumbTracker.recordAction("Action $i at /storage/emulated/0/file$i.jpg")
        }
        val steps = ErrorBreadcrumbTracker.snapshotSteps()
        assertEquals(20, steps.size)
        assertTrue(steps.none { it.contains("/storage/") })
    }

    @Test
    fun crashSpoolAndRepository_ingestLifecycleFilterExportAndClearWorkEndToEnd() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            ErrorBreadcrumbTracker.recordScreen("File Manager")
            ErrorBreadcrumbTracker.recordAction("Triggered Archive Preview")

            val spool = PreUnlockCrashSpool(context)
            spool.writeSpoolRecord(
                threadName = "main",
                throwable = IllegalStateException("Corrupt frame near /storage/emulated/0/Download/item.zip"),
                isFatal = true
            )
            assertEquals(1, spool.pendingCount())

            val repo = ErrorLogRepository(context, db.errorLogDao(), spool)
            val ingested = repo.ingestPendingSpools()
            assertEquals(1, ingested)
            assertEquals(0, spool.pendingCount())

            // Record non-fatal network error twice to verify dedup occurrence counter
            val ex = SocketTimeoutException("Host unreachable at https://sync.example.org/v1")
            val firstId = repo.recordError(
                title = "Sync Timeout",
                message = "Connection timed out",
                severity = ErrorSeverity.ERROR,
                category = ErrorCategory.BROWSER,
                throwable = ex
            )
            val secondId = repo.recordError(
                title = "Sync Timeout",
                message = "Connection timed out",
                severity = ErrorSeverity.ERROR,
                category = ErrorCategory.BROWSER,
                throwable = ex
            )
            assertEquals(firstId, secondId)

            var all = repo.observeLogs().first()
            assertEquals(2, all.size)
            val fatalEntry = all.first { it.isFatal }
            assertEquals(ErrorSeverity.FATAL, fatalEntry.severity)
            assertEquals(ErrorCause.APP, fatalEntry.cause)
            assertEquals(ErrorStatus.OPEN, fatalEntry.status)
            assertFalse(fatalEntry.errorMessage.contains("/storage/"))
            assertTrue(fatalEntry.reproSteps.isNotEmpty())
            assertTrue(fatalEntry.appVersionName.isNotBlank())
            assertTrue(fatalEntry.deviceModel.isNotBlank())

            val netEntry = all.first { it.id == firstId }
            assertEquals(2, netEntry.occurrenceCount)
            assertEquals(ErrorCause.NETWORK, netEntry.cause)
            assertFalse(netEntry.stackTrace.contains("https://sync.example.org"))

            // Status & repro notes update
            repo.updateStatus(fatalEntry.id, ErrorStatus.RESOLVED)
            repo.updateUserNotes(fatalEntry.id, "Opened zip with pin=9999 from /storage/emulated/0/test.zip")

            all = repo.observeLogs().first()
            val updatedFatal = all.first { it.id == fatalEntry.id }
            assertEquals(ErrorStatus.RESOLVED, updatedFatal.status)
            assertFalse(updatedFatal.userNotes.contains("9999"))
            assertFalse(updatedFatal.userNotes.contains("/storage/"))

            // Filtering and summary
            val netOnly = ErrorLogDelegate.filterRecords(all, "", null, ErrorCause.NETWORK, null)
            assertEquals(1, netOnly.size)
            val summary = ErrorLogDelegate.computeSummary(all)
            assertEquals(2, summary.totalCount)
            assertEquals(1, summary.openCount)
            assertEquals(1, summary.resolvedCount)

            // Export JSON & TXT clean check
            val jsonExport = repo.formatAsJson(all)
            val txtExport = repo.formatAsText(all)
            assertTrue(LogPrivacyScrubber.isCleanForExport(jsonExport))
            assertTrue(LogPrivacyScrubber.isCleanForExport(txtExport))
            assertTrue(jsonExport.contains("\"likelyCause\": \"Network\""))
            assertTrue(txtExport.contains("Steps to Reproduce:"))

            // Ephemeral share file creation
            val shared = repo.prepareShareUri(jsonExport, "json", "application/json")
            assertNotNull(shared)

            // Clear resolved vs clear all
            repo.clearResolved()
            all = repo.observeLogs().first()
            assertEquals(1, all.size)
            assertEquals(ErrorCause.NETWORK, all.first().cause)

            repo.clearAll()
            assertTrue(repo.observeLogs().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun migration18To19_createsErrorLogsTableCleanly() = runBlocking {
        val dbFile = File(context.filesDir, "test_v18_to_v19_${System.nanoTime()}.db")
        tempDbFiles.add(dbFile)

        // Build clean v18 schema using an in-memory reference? Build minimal v18 tables required by VaultDatabase validation
        val sqlite = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        // Create all pre-19 tables by borrowing SQLite DDL via Room schema or direct minimal DDL
        // Reuse existing v16->17->18 migrations cleanly from version 16
        sqlite.execSQL("CREATE TABLE vault_media (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, uriString TEXT NOT NULL, originalPathOrUri TEXT NOT NULL DEFAULT '', originalDirectory TEXT NOT NULL DEFAULT '', fileName TEXT NOT NULL, mimeType TEXT NOT NULL, mediaType TEXT NOT NULL, fileSizeBytes INTEGER NOT NULL, durationMs INTEGER NOT NULL DEFAULT 0, dateAdded INTEGER NOT NULL DEFAULT 0, width INTEGER NOT NULL DEFAULT 0, height INTEGER NOT NULL DEFAULT 0, isFavorite INTEGER NOT NULL DEFAULT 0, relativePath TEXT NOT NULL DEFAULT '', folderName TEXT NOT NULL DEFAULT 'Default', noteContent TEXT NOT NULL DEFAULT '', isTrash INTEGER NOT NULL DEFAULT 0, trashTimestamp INTEGER NOT NULL DEFAULT 0, lastPlayedPositionMs INTEGER NOT NULL DEFAULT 0, sourceId TEXT NOT NULL DEFAULT 'new', partialHash TEXT, tagsCsv TEXT NOT NULL DEFAULT '', isEncryptedInternal INTEGER NOT NULL DEFAULT 0)")
        sqlite.execSQL("CREATE INDEX index_vault_media_durationMs ON vault_media(durationMs)")
        sqlite.execSQL("CREATE INDEX index_vault_media_mediaType ON vault_media(mediaType)")
        sqlite.execSQL("CREATE INDEX index_vault_media_isTrash ON vault_media(isTrash)")
        sqlite.execSQL("CREATE INDEX index_vault_media_folderName ON vault_media(folderName)")
        sqlite.execSQL("CREATE INDEX index_vault_media_sourceId ON vault_media(sourceId)")
        sqlite.execSQL("CREATE UNIQUE INDEX index_vault_media_uriString ON vault_media(uriString)")
        sqlite.execSQL("CREATE TABLE vault_albums (folderName TEXT NOT NULL PRIMARY KEY, iconKey TEXT NOT NULL DEFAULT 'folder', accentHex INTEGER NOT NULL DEFAULT 4279286145, isPinned INTEGER NOT NULL DEFAULT 0, updatedAt INTEGER NOT NULL DEFAULT 0, parentFolderName TEXT NOT NULL DEFAULT '', isLocked INTEGER NOT NULL DEFAULT 0, pinHashHex TEXT NOT NULL DEFAULT '', pinSaltHex TEXT NOT NULL DEFAULT '', pinIterations INTEGER NOT NULL DEFAULT 210000)")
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

        val repo = ErrorLogRepository(context, roomDb.errorLogDao())
        val insertedId = repo.recordError("Post-Migration Check", "Verified schema v19")
        assertTrue(insertedId > 0L)
        assertEquals(1, repo.observeLogs().first().size)
        roomDb.close()
    }
}
