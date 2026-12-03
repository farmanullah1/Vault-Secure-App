package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.ErrorLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ErrorLogDao {

    @Query("SELECT * FROM error_logs ORDER BY lastOccurredAt DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int = 500): Flow<List<ErrorLogEntity>>

    @Query("SELECT * FROM error_logs ORDER BY lastOccurredAt DESC, id DESC LIMIT :limit")
    suspend fun getRecentSync(limit: Int = 500): List<ErrorLogEntity>

    @Query(
        "SELECT * FROM error_logs " +
            "WHERE fingerprint = :fingerprint AND lastOccurredAt >= :sinceMs AND status != 'RESOLVED' " +
            "ORDER BY lastOccurredAt DESC LIMIT 1"
    )
    suspend fun findRecentUnresolvedByFingerprint(fingerprint: String, sinceMs: Long): ErrorLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: ErrorLogEntity): Long

    @Query(
        "UPDATE error_logs SET lastOccurredAt = :lastOccurredAt, occurrenceCount = :occurrenceCount, " +
            "encryptedContext = :encryptedContext, encryptedReproSteps = :encryptedReproSteps WHERE id = :id"
    )
    suspend fun updateOccurrence(
        id: Long,
        lastOccurredAt: Long,
        occurrenceCount: Int,
        encryptedContext: String,
        encryptedReproSteps: String
    )

    @Query("UPDATE error_logs SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("UPDATE error_logs SET encryptedUserNotes = :encryptedUserNotes WHERE id = :id")
    suspend fun updateUserNotes(id: Long, encryptedUserNotes: String)

    @Query("DELETE FROM error_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM error_logs WHERE status = :status")
    suspend fun deleteByStatus(status: String)

    @Query("DELETE FROM error_logs")
    suspend fun clearAll()

    @Query(
        "DELETE FROM error_logs WHERE id NOT IN (" +
            "SELECT id FROM error_logs ORDER BY lastOccurredAt DESC, id DESC LIMIT :maxKeep" +
            ")"
    )
    suspend fun pruneExcess(maxKeep: Int = 500)
}
