package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.SecretWalletEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface SecretWalletDao {
    @Query("SELECT * FROM secret_wallet ORDER BY isFavorite DESC, updatedAt DESC")
    fun getAllEntries(): Flow<List<SecretWalletEntry>>

    @Query("SELECT * FROM secret_wallet WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SecretWalletEntry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SecretWalletEntry): Long

    @Query("UPDATE secret_wallet SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun updateFavorite(id: Long, isFavorite: Boolean)

    @Delete
    suspend fun delete(entry: SecretWalletEntry)

    @Query("DELETE FROM secret_wallet")
    suspend fun clearAll()
}
