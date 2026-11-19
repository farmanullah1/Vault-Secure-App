package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vault_albums")
data class VaultAlbumEntity(
    @PrimaryKey
    val folderName: String,
    val iconKey: String = "folder",
    val accentHex: Long = 0xFF10B981L,
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)
