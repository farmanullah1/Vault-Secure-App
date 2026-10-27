package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.SourceEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for SourceEntity managing storage sources "new", "new2", etc.
 * Conforms to Master Spec v6 Section 44.
 */
@Dao
interface SourceDao {

    @Query("SELECT * FROM vault_sources ORDER BY id ASC")
    fun getAllSources(): Flow<List<SourceEntity>>

    @Query("SELECT * FROM vault_sources WHERE enabled = 1 ORDER BY id ASC")
    fun getEnabledSources(): Flow<List<SourceEntity>>

    @Query("SELECT * FROM vault_sources ORDER BY id ASC")
    suspend fun getAllSourcesSync(): List<SourceEntity>

    @Query("SELECT * FROM vault_sources WHERE id = :id LIMIT 1")
    suspend fun getSourceById(id: Long): SourceEntity?

    @Query("SELECT * FROM vault_sources WHERE label = :label LIMIT 1")
    suspend fun getSourceByLabel(label: String): SourceEntity?

    @Query("SELECT * FROM vault_sources WHERE folderName = :folderName LIMIT 1")
    suspend fun getSourceByFolderName(folderName: String): SourceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(source: SourceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sources: List<SourceEntity>)

    @Update
    suspend fun update(source: SourceEntity)

    @Delete
    suspend fun delete(source: SourceEntity)

    @Query("DELETE FROM vault_sources WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE vault_sources SET itemCount = :count, totalBytes = :bytes, lastScanAt = :timestamp WHERE label = :label")
    suspend fun updateStats(label: String, count: Int, bytes: Long, timestamp: Long)

    @Query("UPDATE vault_sources SET hideState = :hideState WHERE label = :label")
    suspend fun updateHideState(label: String, hideState: String)

    @Query("UPDATE vault_sources SET state = :state WHERE label = :label")
    suspend fun updateState(label: String, state: String)

    @Query("UPDATE vault_sources SET enabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)
}
