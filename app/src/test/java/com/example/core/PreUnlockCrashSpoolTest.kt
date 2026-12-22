package com.example.core

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.VaultDatabase
import com.example.data.repository.ErrorLogRepository
import com.example.security.MasterVaultCipher
import com.example.security.SecurityTestHooks
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.security.KeyStoreException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PreUnlockCrashSpoolTest {

    private lateinit var context: Context
    private lateinit var spoolDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        spoolDir = File(context.filesDir, "error_spool")
        spoolDir.deleteRecursively()
        SecurityTestHooks.resetForTest()
        PreUnlockCrashSpool.clearInMemoryQueue()
        ErrorBreadcrumbTracker.clear()
    }

    @After
    fun tearDown() {
        SecurityTestHooks.resetForTest()
        PreUnlockCrashSpool.clearInMemoryQueue()
        ErrorBreadcrumbTracker.clear()
        spoolDir.deleteRecursively()
    }

    @Test
    fun `when sealing fails zero spool files are written to disk and bounded memory queue holds records`() {
        val spool = PreUnlockCrashSpool(context)
        val failingProvider = SecurityTestHooks.KeystoreProvider {
            throw KeyStoreException("Keystore unavailable")
        }

        SecurityTestHooks.withKeystoreOverrideForTest(
            simulateReleaseBuild = true,
            provider = failingProvider
        ) {
            val writtenFile = spool.writeSpoolRecord(
                threadName = "main",
                throwable = IllegalStateException("Secret content://media/42 pin=1234"),
                isFatal = true
            )
            assertNull("Must not write plaintext spool file on seal failure", writtenFile)
            val diskFiles = spoolDir.listFiles()?.toList().orEmpty()
            assertTrue("Zero .spool files may exist when sealText fails", diskFiles.isEmpty())
            assertEquals(1, spool.pendingCount())
        }

        val drained = spool.drainPending()
        assertEquals(1, drained.size)
        val rec = drained.first()
        assertFalse(rec.errorMessage.contains("content://"))
        assertFalse(rec.errorMessage.contains("1234"))
        assertEquals(0, spool.pendingCount())
    }

    @Test
    fun `in-memory queue is bounded at 25 and sealed spool files never expose plaintext on disk`() {
        val spool = PreUnlockCrashSpool(context)
        val failingProvider = SecurityTestHooks.KeystoreProvider {
            throw KeyStoreException("Keystore unavailable")
        }

        SecurityTestHooks.withKeystoreOverrideForTest(
            simulateReleaseBuild = true,
            provider = failingProvider
        ) {
            for (i in 1..30) {
                spool.writeSpoolRecord(
                    threadName = "worker",
                    throwable = RuntimeException("Crash #$i"),
                    isFatal = true
                )
            }
            assertEquals(PreUnlockCrashSpool.MAX_PENDING_SPOOLS, spool.pendingCount())
            assertTrue(spoolDir.listFiles()?.isEmpty() ?: true)
        }

        val drainedMem = spool.drainPending()
        assertEquals(PreUnlockCrashSpool.MAX_PENDING_SPOOLS, drainedMem.size)
        assertTrue(drainedMem.first().errorMessage.contains("Crash #6"))
        assertTrue(drainedMem.last().errorMessage.contains("Crash #30"))

        // When Keystore is available, disk spool must contain ONLY sealed v1n: ciphertext
        val file = spool.writeSpoolRecord(
            threadName = "main",
            throwable = IllegalArgumentException("UniqueMarkerText_9988"),
            isFatal = false
        )
        assertNotNull(file)
        val rawOnDisk = file!!.readText(Charsets.UTF_8)
        assertTrue(MasterVaultCipher.isSealedText(rawOnDisk))
        assertFalse(rawOnDisk.contains("UniqueMarkerText_9988"))
        assertFalse(rawOnDisk.contains("{"))
    }

    @Test
    fun `rogue plaintext spool files are rejected and deleted without ingest`() {
        spoolDir.mkdirs()
        val rogueFile = File(spoolDir, "rogue_plaintext.spool")
        rogueFile.writeText("""{"title":"PlaintextLeak","errorMessage":"secret"}""", Charsets.UTF_8)

        val spool = PreUnlockCrashSpool(context)
        val drained = spool.drainPending()
        assertTrue("Unsealed plaintext spool files must never be parsed", drained.isEmpty())
        assertFalse("Unsealed plaintext file must be deleted", rogueFile.exists())
    }

    @Test
    fun `oom fast path safely records OutOfMemoryError without regex expansion and ingests on unlock`() = runBlocking {
        val spool = PreUnlockCrashSpool(context)
        val failingProvider = SecurityTestHooks.KeystoreProvider {
            throw KeyStoreException("Keystore unavailable")
        }

        SecurityTestHooks.withKeystoreOverrideForTest(
            simulateReleaseBuild = true,
            provider = failingProvider
        ) {
            val oom = OutOfMemoryError("Failed allocating 64MB while reading content://private/1")
            val result = spool.writeSpoolRecord(threadName = "RenderThread", throwable = oom, isFatal = true)
            assertNull(result)
            assertEquals(1, spool.pendingCount())
        }

        val db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = ErrorLogRepository(context, db.errorLogDao(), spool)
            val ingested = repo.ingestPendingSpools()
            assertEquals(1, ingested)
            val saved = repo.observeLogs().first().single()
            assertEquals("Uncaught OutOfMemoryError", saved.title)
            assertEquals(ErrorCause.DEVICE, saved.cause)
            assertFalse(saved.errorMessage.contains("content://"))
            assertTrue(saved.contextSummary.contains("oomFastPath=true"))
        } finally {
            db.close()
        }
    }
}
