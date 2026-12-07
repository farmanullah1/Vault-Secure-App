package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.FarGallerySyncItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FarGalleryDao {

    @Query("SELECT * FROM far_gallery_connections ORDER BY id ASC")
    fun observeConnections(): Flow<List<FarGalleryConnectionEntity>>

    @Query("SELECT * FROM far_gallery_connections ORDER BY id ASC")
    suspend fun getAllConnectionsOnce(): List<FarGalleryConnectionEntity>

    @Query("SELECT * FROM far_gallery_connections ORDER BY id ASC LIMIT 1")
    fun observePrimaryConnection(): Flow<FarGalleryConnectionEntity?>

    @Query("SELECT * FROM far_gallery_connections ORDER BY id ASC LIMIT 1")
    suspend fun getPrimaryConnection(): FarGalleryConnectionEntity?

    @Query("SELECT * FROM far_gallery_connections WHERE id = :id LIMIT 1")
    suspend fun getConnectionById(id: Long): FarGalleryConnectionEntity?

    @Query("SELECT * FROM far_gallery_sync_items ORDER BY syncedAt DESC LIMIT :limit")
    suspend fun getAllSyncItemsOnce(limit: Int = 500): List<FarGallerySyncItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConnection(connection: FarGalleryConnectionEntity): Long

    @Update
    suspend fun updateConnection(connection: FarGalleryConnectionEntity)

    @Query("DELETE FROM far_gallery_connections WHERE id = :id")
    suspend fun deleteConnection(id: Long)

    @Query("SELECT * FROM far_gallery_sync_items WHERE connectionId = :connectionId ORDER BY syncedAt DESC LIMIT :limit")
    fun observeSyncItems(connectionId: Long, limit: Int = 200): Flow<List<FarGallerySyncItemEntity>>

    @Query("SELECT * FROM far_gallery_sync_items ORDER BY syncedAt DESC LIMIT :limit")
    fun observeRecentSyncItems(limit: Int = 100): Flow<List<FarGallerySyncItemEntity>>

    @Query("SELECT * FROM far_gallery_sync_items WHERE connectionId = :connectionId AND remoteKey = :remoteKey LIMIT 1")
    suspend fun getSyncItemByRemoteKey(connectionId: Long, remoteKey: String): FarGallerySyncItemEntity?

    @Query("SELECT * FROM far_gallery_sync_items WHERE transferId = :transferId AND remoteKey = :remoteKey LIMIT 1")
    suspend fun getSyncItemByTransferAndKey(transferId: String, remoteKey: String): FarGallerySyncItemEntity?

    @Query("SELECT * FROM far_gallery_sync_items WHERE connectionId = :connectionId AND contentSha256 = :sha256 AND syncState = 'IMPORTED' LIMIT 1")
    suspend fun getImportedBySha256(connectionId: Long, sha256: String): FarGallerySyncItemEntity?

    @Query("SELECT COUNT(*) FROM far_gallery_sync_items WHERE connectionId = :connectionId AND syncState = 'IMPORTED'")
    suspend fun countImportedForConnection(connectionId: Long): Int

    @Query("SELECT * FROM far_gallery_sync_items WHERE connectionId = :connectionId AND syncState = 'FAILED' ORDER BY syncedAt DESC")
    suspend fun getFailedItems(connectionId: Long): List<FarGallerySyncItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSyncItem(item: FarGallerySyncItemEntity): Long

    @Query("DELETE FROM far_gallery_sync_items WHERE connectionId = :connectionId")
    suspend fun clearSyncItemsForConnection(connectionId: Long)
}
