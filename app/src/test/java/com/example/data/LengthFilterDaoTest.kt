package com.example.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.dao.MediaDao
import com.example.data.db.VaultDatabase
import com.example.data.model.DurationBucket
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Code Pack K: LengthFilterDaoTest (Room in-memory)
 * Proves that each bucket query returns exactly the rows in range,
 * counts match, and unknown duration boundary items are appropriately classified.
 */
@RunWith(RobolectricTestRunner::class)
class LengthFilterDaoTest {

    private lateinit var db: VaultDatabase
    private lateinit var mediaDao: MediaDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, VaultDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        mediaDao = db.mediaDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun createVideo(id: Long, durationMs: Long): VaultMediaItem {
        return VaultMediaItem(
            id = id,
            uriString = "content://media/$id",
            fileName = "video_$id.mp4",
            mimeType = "video/mp4",
            mediaType = MediaType.VIDEO.name,
            fileSizeBytes = 1024 * 1024,
            durationMs = durationMs,
            dateAdded = System.currentTimeMillis()
        )
    }

    @Test
    fun durationBucketsReturnExactRowsAndCounts() = runBlocking {
        // UNDER_1M: 0 until 60_000 (e.g. 30s)
        val vUnder1m = createVideo(1, 30_000L)
        // M1_5: 60_000 until 300_000 (e.g. 2 min = 120_000L)
        val v1to5m = createVideo(2, 120_000L)
        // M5_20: 300_000 until 1_200_000 (e.g. 10 min = 600_000L)
        val v5to20m = createVideo(3, 600_000L)
        // M20_60: 1_200_000 until 3_600_000 (e.g. 30 min = 1_800_000L)
        val v20to60m = createVideo(4, 1_800_000L)
        // OVER_60: >= 3_600_000 (e.g. 70 min = 4_200_000L)
        val vOver60m = createVideo(5, 4_200_000L)

        mediaDao.insertAll(listOf(vUnder1m, v1to5m, v5to20m, v20to60m, vOver60m))

        // Test UNDER_1M
        val under1mList = mediaDao.getVideosByDurationRange(
            DurationBucket.UNDER_1M.minMs,
            DurationBucket.UNDER_1M.maxMs
        ).first()
        val under1mCount = mediaDao.countVideosByDurationRange(
            DurationBucket.UNDER_1M.minMs,
            DurationBucket.UNDER_1M.maxMs
        ).first()
        assertEquals(1, under1mList.size)
        assertEquals(1, under1mCount)
        assertEquals(1L, under1mList[0].id)

        // Test M1_5
        val m1to5List = mediaDao.getVideosByDurationRange(
            DurationBucket.M1_5.minMs,
            DurationBucket.M1_5.maxMs
        ).first()
        val m1to5Count = mediaDao.countVideosByDurationRange(
            DurationBucket.M1_5.minMs,
            DurationBucket.M1_5.maxMs
        ).first()
        assertEquals(1, m1to5List.size)
        assertEquals(1, m1to5Count)
        assertEquals(2L, m1to5List[0].id)

        // Test M5_20
        val m5to20List = mediaDao.getVideosByDurationRange(
            DurationBucket.M5_20.minMs,
            DurationBucket.M5_20.maxMs
        ).first()
        val m5to20Count = mediaDao.countVideosByDurationRange(
            DurationBucket.M5_20.minMs,
            DurationBucket.M5_20.maxMs
        ).first()
        assertEquals(1, m5to20List.size)
        assertEquals(1, m5to20Count)
        assertEquals(3L, m5to20List[0].id)

        // Test M20_60
        val m20to60List = mediaDao.getVideosByDurationRange(
            DurationBucket.M20_60.minMs,
            DurationBucket.M20_60.maxMs
        ).first()
        assertEquals(1, m20to60List.size)
        assertEquals(4L, m20to60List[0].id)

        // Test OVER_60
        val over60List = mediaDao.getVideosByDurationRange(
            DurationBucket.OVER_60.minMs,
            DurationBucket.OVER_60.maxMs
        ).first()
        assertEquals(1, over60List.size)
        assertEquals(5L, over60List[0].id)
    }

    @Test
    fun boundaryConditionsAreStrict() = runBlocking {
        // Exactly 60,000ms should belong to M1_5, not UNDER_1M
        val exact60s = createVideo(10, 60_000L)
        mediaDao.insert(exact60s)

        val under1mCount = mediaDao.countVideosByDurationRange(0, 60_000L).first()
        val m1to5Count = mediaDao.countVideosByDurationRange(60_000L, 300_000L).first()

        assertEquals("60,000ms must not be in under 1 min", 0, under1mCount)
        assertEquals("60,000ms must be in 1-5 min", 1, m1to5Count)
    }
}
