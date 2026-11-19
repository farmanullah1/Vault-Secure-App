package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_filter_views")
data class SavedFilterViewEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val tabScope: String = "ALL",
    val sourceId: String? = null,
    val folderName: String? = null,
    val tagFilter: String = "ALL",
    val favoritesOnly: Boolean = false,
    val sortOption: String = "DATE_DESC",
    val durationBucket: String = "ALL",
    val gridColumns: Int = 3,
    val createdAt: Long = System.currentTimeMillis()
)
