package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.MediaBookmarkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaBookmarkDao {

    @Query("SELECT * FROM media_bookmarks WHERE mediaId = :mediaId ORDER BY positionMs ASC")
    fun observeForMedia(mediaId: Long): Flow<List<MediaBookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: MediaBookmarkEntity): Long

    @Query("UPDATE media_bookmarks SET label = :label WHERE id = :id")
    suspend fun rename(id: Long, label: String)

    @Query("DELETE FROM media_bookmarks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM media_bookmarks WHERE mediaId = :mediaId")
    suspend fun deleteForMedia(mediaId: Long)
}
