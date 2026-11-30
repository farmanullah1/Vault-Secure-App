package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.TransferHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransferHistoryDao {

    @Query("SELECT * FROM transfer_history ORDER BY startedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 100): Flow<List<TransferHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: TransferHistoryEntity): Long

    @Query(
        """
        UPDATE transfer_history
        SET processedItems = :processedItems, failedItems = :failedItems, processedBytes = :processedBytes,
            status = :status, errorMessage = :errorMessage, finishedAt = :finishedAt
        WHERE operationId = :operationId
        """
    )
    suspend fun updateProgress(
        operationId: String,
        processedItems: Int,
        failedItems: Int,
        processedBytes: Long,
        status: String,
        errorMessage: String = "",
        finishedAt: Long = 0L
    )

    @Query("DELETE FROM transfer_history WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')")
    suspend fun clearFinished()
}
