package com.example.data.model

import androidx.room.Entity
import androidx.room.Fts4

/**
 * FTS4 index for non-sensitive media metadata only (fileName, folderName, tagsCsv).
 * Sensitive note bodies are envelope-encrypted at rest in vault_media.noteContent
 * and intentionally excluded from SQLite FTS triggers.
 */
@Fts4(contentEntity = VaultMediaItem::class)
@Entity(tableName = "vault_media_fts")
data class VaultMediaFts(
    val fileName: String,
    val folderName: String,
    val tagsCsv: String
)
