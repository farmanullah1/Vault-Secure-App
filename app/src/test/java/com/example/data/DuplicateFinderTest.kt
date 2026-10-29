package com.example.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.dao.MediaDao
import com.example.data.db.VaultDatabase
import com.example.data.duplicate.DuplicateFinder
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import java.io.FileOutputStream

/**
 * Robolectric unit tests for DuplicateFinder per Master Spec 04 §X-E & §X-U (DuplicateFinderTest):
 * - Same-size different content -> not a duplicate group
 * - Identical content -> grouped into DuplicateGroup
 * - Large file head + tail partial hashing skips middle
 * - Cache: updates partialHash in database
 * - Resolution: moving duplicates to trash preserves original copy and enables undo
 */
@RunWith(RobolectricTestRunner::class)
class DuplicateFinderTest {

    private lateinit var context: Context
    private lateinit var db: VaultDatabase
    private lateinit var mediaDao: MediaDao
    private lateinit var finder: DuplicateFinder
    private lateinit var testDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        testDir = File(context.cacheDir, "test_duplicates").apply {
            if (exists()) deleteRecursively()
            mkdirs()
        }

        db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        mediaDao = db.mediaDao()
        finder = DuplicateFinder(context.contentResolver, mediaDao)
    }

    @After
    fun tearDown() {
        db.close()
        testDir.deleteRecursively()
    }

    private fun createTestFile(name: String, content: ByteArray): File {
        val file = File(testDir, name)
        FileOutputStream(file).use { it.write(content) }
        return file
    }

    @Test
    fun differentSizesAreNeverReportedAsDuplicates() = runBlocking {
        val file1 = createTestFile("file1.mp4", ByteArray(1024) { 1 })
        val file2 = createTestFile("file2.mp4", ByteArray(2048) { 1 })

        mediaDao.insert(
            VaultMediaItem(
                id = 1L,
                uriString = file1.absolutePath,
                fileName = "file1.mp4",
                mimeType = "video/mp4",
                mediaType = MediaType.VIDEO.name,
                fileSizeBytes = file1.length(),
                dateAdded = 1000L
            )
        )
        mediaDao.insert(
            VaultMediaItem(
                id = 2L,
                uriString = file2.absolutePath,
                fileName = "file2.mp4",
                mimeType = "video/mp4",
                mediaType = MediaType.VIDEO.name,
                fileSizeBytes = file2.length(),
                dateAdded = 2000L
            )
        )

        val collisions = mediaDao.getSizeCollisions()
        assertTrue("No size collisions expected", collisions.isEmpty())

        val groups = finder.find { _, _ -> }
        assertTrue("No duplicate groups expected", groups.isEmpty())
    }

    @Test
    fun sameSizeDifferentContentProducesDifferentHashes() = runBlocking {
        // Both 4 KB, but different bytes
        val file1 = createTestFile("diff1.jpg", ByteArray(4096) { 0xAA.toByte() })
        val file2 = createTestFile("diff2.jpg", ByteArray(4096) { 0xBB.toByte() })

        val item1 = VaultMediaItem(
            id = 10L,
            uriString = file1.absolutePath,
            fileName = "diff1.jpg",
            mimeType = "image/jpeg",
            mediaType = MediaType.PHOTO.name,
            fileSizeBytes = file1.length(),
            dateAdded = 1000L
        )
        val item2 = VaultMediaItem(
            id = 11L,
            uriString = file2.absolutePath,
            fileName = "diff2.jpg",
            mimeType = "image/jpeg",
            mediaType = MediaType.PHOTO.name,
            fileSizeBytes = file2.length(),
            dateAdded = 2000L
        )

        mediaDao.insert(item1)
        mediaDao.insert(item2)

        val hash1 = finder.computePartialHash(item1)
        val hash2 = finder.computePartialHash(item2)

        assertNotEquals("Different content must produce different hashes", hash1, hash2)

        val groups = finder.find { _, _ -> }
        assertTrue("Different content must not form a duplicate group", groups.isEmpty())
    }

    @Test
    fun identicalContentFormsDuplicateGroupAndCachesHash() = runBlocking {
        val bytes = ByteArray(8192) { (it % 128).toByte() }
        val file1 = createTestFile("original.mp4", bytes)
        val file2 = createTestFile("copy.mp4", bytes)

        val item1 = VaultMediaItem(
            id = 21L,
            uriString = file1.absolutePath,
            fileName = "original.mp4",
            mimeType = "video/mp4",
            mediaType = MediaType.VIDEO.name,
            fileSizeBytes = file1.length(),
            dateAdded = 1000L
        )
        val item2 = VaultMediaItem(
            id = 22L,
            uriString = file2.absolutePath,
            fileName = "copy.mp4",
            mimeType = "video/mp4",
            mediaType = MediaType.VIDEO.name,
            fileSizeBytes = file2.length(),
            dateAdded = 2000L
        )

        mediaDao.insert(item1)
        mediaDao.insert(item2)

        val groups = finder.find { _, _ -> }
        assertEquals(1, groups.size)

        val group = groups[0]
        assertEquals(2, group.count)
        assertEquals(file1.length(), group.sizeBytes)
        assertEquals(file1.length(), group.potentialReclaimBytes)

        // Verify hash caching
        val cached1 = mediaDao.getMediaById(21L)
        val cached2 = mediaDao.getMediaById(22L)
        assertNotNull(cached1?.partialHash)
        assertNotNull(cached2?.partialHash)
        assertEquals(cached1?.partialHash, cached2?.partialHash)
    }

    @Test
    fun largeFileTailHashingDifferentiatesFilesWithSameHead() = runBlocking {
        // Create 2.5 MB files: same first 1 MB, different tail
        val size = (2.5 * 1024 * 1024).toInt()
        val bytes1 = ByteArray(size) { 0 }
        val bytes2 = ByteArray(size) { 0 }

        // Both have 'A' in first 1MB
        for (i in 0 until (1024 * 1024)) {
            bytes1[i] = 'A'.code.toByte()
            bytes2[i] = 'A'.code.toByte()
        }
        // Different bytes in tail (last 512 KB)
        for (i in (size - 512 * 1024) until size) {
            bytes1[i] = 'X'.code.toByte()
            bytes2[i] = 'Y'.code.toByte()
        }

        val file1 = createTestFile("large1.bin", bytes1)
        val file2 = createTestFile("large2.bin", bytes2)

        val item1 = VaultMediaItem(
            id = 31L,
            uriString = file1.absolutePath,
            fileName = "large1.bin",
            mimeType = "application/octet-stream",
            mediaType = MediaType.OTHER.name,
            fileSizeBytes = file1.length()
        )
        val item2 = VaultMediaItem(
            id = 32L,
            uriString = file2.absolutePath,
            fileName = "large2.bin",
            mimeType = "application/octet-stream",
            mediaType = MediaType.OTHER.name,
            fileSizeBytes = file2.length()
        )

        mediaDao.insert(item1)
        mediaDao.insert(item2)

        val hash1 = finder.computePartialHash(item1)
        val hash2 = finder.computePartialHash(item2)

        assertNotEquals("Files with different tails must produce different partial hashes", hash1, hash2)

        val groups = finder.find { _, _ -> }
        assertTrue("Different tails must not be grouped", groups.isEmpty())
    }

    @Test
    fun movingDuplicatesToTrashLeavesOriginalSafeAndSupportsUndo() = runBlocking {
        val bytes = ByteArray(2048) { 42 }
        val file1 = createTestFile("original.png", bytes)
        val file2 = createTestFile("duplicate.png", bytes)

        mediaDao.insert(
            VaultMediaItem(
                id = 41L,
                uriString = file1.absolutePath,
                fileName = "original.png",
                mimeType = "image/png",
                mediaType = MediaType.PHOTO.name,
                fileSizeBytes = file1.length(),
                dateAdded = 1000L
            )
        )
        mediaDao.insert(
            VaultMediaItem(
                id = 42L,
                uriString = file2.absolutePath,
                fileName = "duplicate.png",
                mimeType = "image/png",
                mediaType = MediaType.PHOTO.name,
                fileSizeBytes = file2.length(),
                dateAdded = 2000L
            )
        )

        // Move duplicate (id=42) to trash
        val duplicateId = 42L
        mediaDao.moveToTrashBatch(listOf(duplicateId), System.currentTimeMillis())

        val original = mediaDao.getMediaById(41L)
        val duplicate = mediaDao.getMediaById(42L)

        assertNotNull(original)
        assertNotNull(duplicate)
        assertEquals("Original item must NOT be in trash", false, original!!.isTrash)
        assertEquals("Duplicate item must be marked as trash", true, duplicate!!.isTrash)

        // Undo restoration
        mediaDao.restoreFromTrashBatch(listOf(duplicateId))
        val restoredDuplicate = mediaDao.getMediaById(42L)
        assertEquals("Restored duplicate must NOT be in trash", false, restoredDuplicate!!.isTrash)
    }
}
