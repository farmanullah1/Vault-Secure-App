package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.VaultDirectoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DirectoryDao {

    @Query("SELECT * FROM vault_directories ORDER BY isSystemVirtual DESC, name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<VaultDirectoryEntity>>

    @Query("SELECT * FROM vault_directories ORDER BY fullPath ASC")
    suspend fun getAllOnce(): List<VaultDirectoryEntity>

    @Query("SELECT * FROM vault_directories WHERE parentId = :parentId ORDER BY isSystemVirtual DESC, name COLLATE NOCASE ASC")
    fun observeChildren(parentId: Long): Flow<List<VaultDirectoryEntity>>

    @Query("SELECT * FROM vault_directories WHERE parentId = :parentId ORDER BY name COLLATE NOCASE ASC")
    suspend fun getChildrenOnce(parentId: Long): List<VaultDirectoryEntity>

    @Query("SELECT * FROM vault_directories WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): VaultDirectoryEntity?

    @Query("SELECT * FROM vault_directories WHERE fullPath = :fullPath LIMIT 1")
    suspend fun getByFullPath(fullPath: String): VaultDirectoryEntity?

    @Query("SELECT * FROM vault_directories WHERE virtualKind = :virtualKind LIMIT 1")
    suspend fun getByVirtualKind(virtualKind: String): VaultDirectoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: VaultDirectoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VaultDirectoryEntity): Long

    @Update
    suspend fun update(entity: VaultDirectoryEntity)

    @Query("UPDATE vault_directories SET isHidden = :hidden, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setHidden(id: Long, hidden: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE vault_directories SET name = :name, fullPath = :fullPath, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renamePath(id: Long, name: String, fullPath: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE vault_directories SET parentId = :parentId, name = :name, fullPath = :fullPath, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateHierarchyPath(id: Long, parentId: Long?, name: String, fullPath: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM vault_directories WHERE id = :id AND isSystemVirtual = 0")
    suspend fun deleteNonSystem(id: Long)
}
