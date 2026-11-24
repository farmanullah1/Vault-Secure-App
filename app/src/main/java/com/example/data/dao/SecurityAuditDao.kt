package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.SecurityAuditEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SecurityAuditDao {

    @Query("SELECT * FROM security_audit_events ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 250): Flow<List<SecurityAuditEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(event: SecurityAuditEventEntity): Long

    @Query("DELETE FROM security_audit_events WHERE timestamp < :cutoffMillis")
    suspend fun pruneOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM security_audit_events")
    suspend fun clearAll()
}
