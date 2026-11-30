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
    val updatedAt: Long = System.currentTimeMillis(),
    val parentFolderName: String = "",
    val isLocked: Boolean = false,
    val pinHashHex: String = "",
    val pinSaltHex: String = "",
    val pinIterations: Int = 210_000,
    val description: String = "",
    val isHiddenInMainGallery: Boolean = false,
    val coverMediaUri: String? = null,
    val sortOrder: Int = 0
) {
    fun leafName(): String = folderName.substringAfterLast('/')
}
