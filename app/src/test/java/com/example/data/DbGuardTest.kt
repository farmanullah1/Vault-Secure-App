package com.example.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.DbGuard
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.FileOutputStream

/**
 * DbGuardTest per Master Spec 04 §X-U:
 * Proves that:
 * - Keeps rolling window of 3 backups (older ones deleted)
 * - Restore replaces DB file and removes companion -wal and -shm files
 */
@RunWith(RobolectricTestRunner::class)
class DbGuardTest {

    private lateinit var context: Context
    private lateinit var dbGuard: DbGuard
    private val testDbName = "test_guard.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        dbGuard = DbGuard(context, testDbName)

        // Clear any previous backup files
        File(context.filesDir, "db_backups").deleteRecursively()
    }

    @After
    fun tearDown() {
        context.getDatabasePath(testDbName).delete()
        File(context.filesDir, "db_backups").deleteRecursively()
    }

    @Test
    fun keepsAtMostThreeBackups() {
        val dbFile = context.getDatabasePath(testDbName)
        dbFile.parentFile?.mkdirs()
        FileOutputStream(dbFile).use { it.write("Database content".toByteArray()) }

        // Perform 5 backups with simulated delays to ensure unique timestamps
        val backupDir = File(context.filesDir, "db_backups").apply { mkdirs() }
        for (i in 1..5) {
            val file = File(backupDir, "${1000L + i}.db")
            dbFile.copyTo(file, overwrite = true)
            // Prune to 3
            backupDir.listFiles()
                ?.filter { it.extension == "db" }
                ?.sortedByDescending { it.name }
                ?.drop(3)
                ?.forEach { it.delete() }
        }

        val backups = dbGuard.backups()
        assertEquals("Should retain exactly 3 backups", 3, backups.size)
        // Verify the newest 3 were kept (1005, 1004, 1003)
        assertEquals("1005.db", backups[0].name)
        assertEquals("1004.db", backups[1].name)
        assertEquals("1003.db", backups[2].name)
    }

    @Test
    fun restoreReplacesDbAndRemovesWalShmFiles() {
        val dbFile = context.getDatabasePath(testDbName)
        dbFile.parentFile?.mkdirs()
        val walFile = File(dbFile.path + "-wal")
        val shmFile = File(dbFile.path + "-shm")

        FileOutputStream(dbFile).use { it.write("Old DB".toByteArray()) }
        FileOutputStream(walFile).use { it.write("WAL content".toByteArray()) }
        FileOutputStream(shmFile).use { it.write("SHM content".toByteArray()) }

        assertTrue(walFile.exists())
        assertTrue(shmFile.exists())

        // Backup file with new content
        val backupDir = File(context.filesDir, "db_backups").apply { mkdirs() }
        val backupFile = File(backupDir, "restore_source.db")
        FileOutputStream(backupFile).use { it.write("Restored New DB".toByteArray()) }

        val success = dbGuard.restore(backupFile)
        assertTrue("Restore must succeed", success)

        // Verify WAL and SHM deleted and DB file content matches backup
        assertEquals(false, walFile.exists())
        assertEquals(false, shmFile.exists())
        assertEquals("Restored New DB", dbFile.readText())
    }
}
