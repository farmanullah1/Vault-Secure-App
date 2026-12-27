package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.PersonalRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PersonalRecordDao {

    @Query("SELECT * FROM personal_records ORDER BY isPinned DESC, isFavorite DESC, updatedAt DESC")
    fun getAllRecords(): Flow<List<PersonalRecordEntity>>

    @Query("SELECT * FROM personal_records ORDER BY isPinned DESC, isFavorite DESC, updatedAt DESC")
    suspend fun getAllRecordsSnapshot(): List<PersonalRecordEntity>

    @Query("SELECT * FROM personal_records WHERE recordType = :recordType ORDER BY isPinned DESC, isFavorite DESC, updatedAt DESC")
    fun getRecordsByType(recordType: String): Flow<List<PersonalRecordEntity>>

    @Query("SELECT * FROM personal_records WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): PersonalRecordEntity?

    @Query("SELECT COUNT(*) FROM personal_records WHERE recordType = 'ID_CARD' AND expiryEpochDay IS NOT NULL AND expiryEpochDay <= :cutoffEpochDay")
    suspend fun countIdCardsExpiringOnOrBefore(cutoffEpochDay: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: PersonalRecordEntity): Long

    @Update
    suspend fun update(record: PersonalRecordEntity)

    @Delete
    suspend fun delete(record: PersonalRecordEntity)

    @Query("DELETE FROM personal_records WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM personal_records")
    suspend fun clearAll()
}
