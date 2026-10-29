package com.example.data

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.core.Outcome
import com.example.data.backup.BackupData
import com.example.data.backup.BackupManager
import com.example.data.backup.PlaybackPositionRecord
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.GZIPInputStream

/**
 * BackupManagerTest conforming to Master Spec 04 §X-07, §X-F, and §X-U.
 * Proves that:
 * - Library metadata (favorites, folders, playback memory) is exported as GZIP JSON.
 * - Sensitive security keys (PIN, hash, salt) are permanently stripped.
 * - Imported backup matches original metadata cleanly.
 * - Invalid backup file returns Outcome.Fail.
 */
@RunWith(RobolectricTestRunner::class)
class BackupManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var context: Context
    private lateinit var backupFile: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        backupFile = tempFolder.newFile("test_vault.vaultbackup")
    }

    @Test
    fun exportAndImportRestoresMetadataCleanly() = runBlocking {
        val resolver = context.contentResolver
        val manager = BackupManager(resolver)
        val dummyUri = Uri.fromFile(backupFile)

        val originalData = BackupData(
            version = 1,
            favorites = listOf("vacation_01.jpg", "notes_secret.txt"),
            folders = listOf("Vacation", "Receipts"),
            playbackPositions = listOf(
                PlaybackPositionRecord(id = 101L, positionMs = 45000L, durationMs = 120000L)
            ),
            settings = mapOf(
                "autoLockSeconds" to 60,
                "isHapticEnabled" to true,
                "key_pin_hash" to "MALICIOUS_HASH_INJECTION",
                "salt" to "SECRET_SALT"
            )
        )

        val exportResult = manager.exportBackup(dummyUri, originalData)
        assertTrue(exportResult is Outcome.Ok)

        // Verify that raw exported GZIP file does NOT contain sensitive strings
        val rawGzipContent = FileInputStream(backupFile).use { fileIn ->
            GZIPInputStream(fileIn).use { gzipIn ->
                gzipIn.readBytes().decodeToString()
            }
        }
        assertFalse(rawGzipContent.contains("MALICIOUS_HASH_INJECTION"))
        assertFalse(rawGzipContent.contains("SECRET_SALT"))

        // Import backup and verify restoration
        val importResult = manager.importBackup(dummyUri)
        assertTrue(importResult is Outcome.Ok)

        val importedData = (importResult as Outcome.Ok).value
        assertEquals(2, importedData.favorites.size)
        assertEquals("vacation_01.jpg", importedData.favorites[0])
        assertEquals("notes_secret.txt", importedData.favorites[1])
        assertEquals(2, importedData.folders.size)
        assertEquals(1, importedData.playbackPositions.size)
        assertEquals(45000L, importedData.playbackPositions[0].positionMs)
        assertEquals(60, importedData.settings["autoLockSeconds"])
        assertEquals(true, importedData.settings["isHapticEnabled"])
        assertFalse(importedData.settings.containsKey("key_pin_hash"))
        assertFalse(importedData.settings.containsKey("salt"))
    }

    @Test
    fun invalidFileReturnsFailure() = runBlocking {
        val resolver = context.contentResolver
        val manager = BackupManager(resolver)
        val dummyUri = Uri.fromFile(backupFile)

        // Write non-gzip corrupted garbage
        backupFile.writeText("THIS IS NOT A VALID GZIP OR JSON BACKUP FILE")

        val importResult = manager.importBackup(dummyUri)
        assertTrue(importResult is Outcome.Fail)
    }
}
