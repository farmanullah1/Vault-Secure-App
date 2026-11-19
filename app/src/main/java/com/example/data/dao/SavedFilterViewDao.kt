package com.example.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.SavedFilterViewEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedFilterViewDao {

    @Query("SELECT * FROM saved_filter_views ORDER BY createdAt DESC")
    fun getAllViews(): Flow<List<SavedFilterViewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(view: SavedFilterViewEntity): Long

    @Delete
    suspend fun delete(view: SavedFilterViewEntity)

    @Query("DELETE FROM saved_filter_views WHERE id = :id")
    suspend fun deleteById(id: Long)
}
