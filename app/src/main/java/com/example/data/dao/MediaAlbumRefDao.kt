package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.VaultMediaAlbumCrossRef
import kotlinx.coroutines.flow.Flow

@Dao
interface MediaAlbumRefDao {

    @Query("SELECT * FROM media_album_refs")
    fun observeAllRefs(): Flow<List<VaultMediaAlbumCrossRef>>

    @Query("SELECT * FROM media_album_refs WHERE albumFolderName = :albumFolderName")
    fun observeRefsForAlbum(albumFolderName: String): Flow<List<VaultMediaAlbumCrossRef>>

    @Query("SELECT albumFolderName FROM media_album_refs WHERE mediaId = :mediaId")
    suspend fun getAlbumNamesForMedia(mediaId: Long): List<String>

    @Query("SELECT mediaId FROM media_album_refs WHERE albumFolderName = :albumFolderName")
    suspend fun getMediaIdsForAlbum(albumFolderName: String): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(ref: VaultMediaAlbumCrossRef)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(refs: List<VaultMediaAlbumCrossRef>)

    @Query("DELETE FROM media_album_refs WHERE mediaId = :mediaId AND albumFolderName = :albumFolderName")
    suspend fun deleteRef(mediaId: Long, albumFolderName: String)

    @Query("DELETE FROM media_album_refs WHERE mediaId = :mediaId")
    suspend fun deleteAllForMedia(mediaId: Long)

    @Query("DELETE FROM media_album_refs WHERE albumFolderName = :albumFolderName")
    suspend fun deleteAllForAlbum(albumFolderName: String)

    @Query("UPDATE media_album_refs SET albumFolderName = :newAlbumName WHERE albumFolderName = :oldAlbumName")
    suspend fun renameAlbum(oldAlbumName: String, newAlbumName: String)
}
