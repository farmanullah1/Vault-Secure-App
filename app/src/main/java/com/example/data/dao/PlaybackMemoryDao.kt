package com.example.data.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.data.model.PlaybackMemoryEntity
import kotlinx.coroutines.flow.Flow

/**
 * Playback memory DAO conforming to Code Pack F1.
 */
@Dao
interface PlaybackMemoryDao {

    @Query("SELECT * FROM playback_memory WHERE mediaId = :id")
    suspend fun get(id: Long): PlaybackMemoryEntity?

    @Query("SELECT * FROM playback_memory WHERE mediaId = :id")
    fun observe(id: Long): Flow<PlaybackMemoryEntity?>

    @Query("SELECT * FROM playback_memory ORDER BY updatedAt DESC")
    fun getAllFlow(): Flow<List<PlaybackMemoryEntity>>

    @Upsert
    suspend fun upsert(e: PlaybackMemoryEntity)

    @Query("UPDATE playback_memory SET finished = :f, positionMs = CASE WHEN :f = 1 THEN 0 ELSE positionMs END WHERE mediaId = :id")
    suspend fun setFinished(id: Long, f: Boolean)

    @Query("UPDATE playback_memory SET lastPdfPage = :page, pdfPageCount = :pageCount, updatedAt = :updatedAt WHERE mediaId = :id")
    suspend fun updatePdfPage(id: Long, page: Int, pageCount: Int, updatedAt: Long = System.currentTimeMillis()): Int

    @Query("SELECT * FROM playback_memory WHERE pdfPageCount > 1 AND lastPdfPage < (pdfPageCount - 1) ORDER BY updatedAt DESC LIMIT :limit")
    fun observeInProgressPdfs(limit: Int = 10): Flow<List<PlaybackMemoryEntity>>

    @Query("DELETE FROM playback_memory WHERE mediaId = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM playback_memory")
    suspend fun clearAll()
}
