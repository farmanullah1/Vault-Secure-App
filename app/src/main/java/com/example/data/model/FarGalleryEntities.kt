package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "far_gallery_connections")
data class FarGalleryConnectionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val displayName: String = "Far-Gallery",
    val connectionMethod: String = METHOD_SAF_FOLDER,
    val treeUri: String = "",
    val targetAlbumName: String = "Far-Gallery",
    val targetDirectoryPath: String = "/Far-Gallery",
    val status: String = STATUS_DISCONNECTED,
    val autoImportPhotos: Boolean = true,
    val autoImportVideos: Boolean = true,
    val autoImportAudio: Boolean = false,
    val autoImportDocuments: Boolean = false,
    val skipDuplicates: Boolean = true,
    val preserveFilenames: Boolean = true,
    val preserveMetadata: Boolean = true,
    val requireAuthBeforeProcessing: Boolean = true,
    val notifyOnSyncResult: Boolean = true,
    val manualOnly: Boolean = false,
    val syncOnWifiOnly: Boolean = false,
    val syncWhileChargingOnly: Boolean = false,
    val stripExifOnImport: Boolean = false,
    val lastSyncAt: Long = 0L,
    val lastSyncedCount: Int = 0,
    val lastError: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val METHOD_SAF_FOLDER = "SAF_FOLDER"
        const val METHOD_ANDROID_SHARE = "ANDROID_SHARE"

        const val STATUS_CONNECTED = "CONNECTED"
        const val STATUS_PAUSED = "PAUSED"
        const val STATUS_PERMISSION_LOST = "PERMISSION_LOST"
        const val STATUS_DISCONNECTED = "DISCONNECTED"
        const val STATUS_SYNCING = "SYNCING"
        const val STATUS_ERROR = "ERROR"
    }
}

@Entity(
    tableName = "far_gallery_sync_items",
    indices = [
        Index(value = ["connectionId"]),
        Index(value = ["connectionId", "remoteKey"], unique = true),
        Index(value = ["contentSha256"]),
        Index(value = ["localMediaId"]),
        Index(value = ["transferId"])
    ]
)
data class FarGallerySyncItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val connectionId: Long,
    val remoteKey: String,
    val fileName: String,
    val fileSizeBytes: Long,
    val sourceLastModified: Long,
    val contentSha256: String,
    val localMediaId: Long? = null,
    val syncState: String = STATE_IMPORTED,
    val errorMessage: String = "",
    val syncedAt: Long = System.currentTimeMillis(),
    val transferId: String = ""
) {
    companion object {
        const val STATE_IMPORTED = "IMPORTED"
        const val STATE_SKIPPED_DUPLICATE = "SKIPPED_DUPLICATE"
        const val STATE_FAILED = "FAILED"
        const val STATE_PENDING = "PENDING"
    }
}
