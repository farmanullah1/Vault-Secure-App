package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.VaultAlbumEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AlbumDao {
    @Query("SELECT * FROM vault_albums ORDER BY isPinned DESC, folderName ASC")
    fun getAllAlbums(): Flow<List<VaultAlbumEntity>>

    @Query("SELECT * FROM vault_albums ORDER BY isPinned DESC, folderName ASC")
    suspend fun getAllAlbumsOnce(): List<VaultAlbumEntity>

    @Query("SELECT * FROM vault_albums WHERE parentFolderName = :parent ORDER BY isPinned DESC, folderName ASC")
    fun getChildAlbums(parent: String): Flow<List<VaultAlbumEntity>>

    @Query("SELECT * FROM vault_albums WHERE folderName = :folderName LIMIT 1")
    suspend fun getAlbum(folderName: String): VaultAlbumEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(album: VaultAlbumEntity)

    @Query("UPDATE vault_albums SET isPinned = :pinned, updatedAt = :updatedAt WHERE folderName = :folderName")
    suspend fun setPinned(folderName: String, pinned: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query(
        """
        UPDATE vault_albums
        SET isLocked = :isLocked, pinHashHex = :pinHashHex, pinSaltHex = :pinSaltHex,
            pinIterations = :pinIterations, updatedAt = :updatedAt
        WHERE folderName = :folderName
        """
    )
    suspend fun setAlbumLock(
        folderName: String,
        isLocked: Boolean,
        pinHashHex: String,
        pinSaltHex: String,
        pinIterations: Int,
        updatedAt: Long = System.currentTimeMillis()
    )

    @Query("DELETE FROM vault_albums WHERE folderName = :folderName")
    suspend fun delete(folderName: String)

    @Query(
        """
        UPDATE vault_albums
        SET description = :description, isHiddenInMainGallery = :isHiddenInMainGallery,
            coverMediaUri = :coverMediaUri, sortOrder = :sortOrder, updatedAt = :updatedAt
        WHERE folderName = :folderName
        """
    )
    suspend fun updateAlbumDetails(
        folderName: String,
        description: String,
        isHiddenInMainGallery: Boolean,
        coverMediaUri: String?,
        sortOrder: Int,
        updatedAt: Long = System.currentTimeMillis()
    )
}
