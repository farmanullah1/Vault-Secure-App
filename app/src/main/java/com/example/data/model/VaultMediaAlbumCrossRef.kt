package com.example.data.model

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "media_album_refs",
    primaryKeys = ["mediaId", "albumFolderName"],
    indices = [
        Index(value = ["mediaId"]),
        Index(value = ["albumFolderName"])
    ]
)
data class VaultMediaAlbumCrossRef(
    val mediaId: Long,
    val albumFolderName: String,
    val addedAt: Long = System.currentTimeMillis()
)
