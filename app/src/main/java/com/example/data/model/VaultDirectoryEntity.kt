package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "vault_directories",
    indices = [
        Index(value = ["parentId"]),
        Index(value = ["fullPath"], unique = true)
    ]
)
data class VaultDirectoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val parentId: Long? = null,
    val name: String,
    val fullPath: String,
    val isHidden: Boolean = false,
    val isSystemVirtual: Boolean = false,
    val virtualKind: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val ROOT_ID = 1L
        const val ROOT_PATH = "/"
        const val KIND_ROOT = "ROOT"
        const val KIND_FAR_GALLERY = "FAR_GALLERY"
        const val KIND_DOWNLOADS = "DOWNLOADS"
        const val KIND_DOCUMENTS = "DOCUMENTS"
        const val KIND_SHARED = "SHARED"
        const val KIND_CAMERA = "CAMERA"
        const val KIND_SCANS = "SCANS"
        const val KIND_BROWSER = "BROWSER"
    }
}
