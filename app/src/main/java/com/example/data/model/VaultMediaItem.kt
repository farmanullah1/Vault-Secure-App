package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * VaultMediaItem represents an indexed media item in the private vault.
 * Indexed in place from sources `new` / `new2` or imported into vault folders.
 * Features Room indices on durationMs, mediaType, isTrash, folderName, and sourceId
 * per Spec Section 44 and Spec Section 53.
 */
@Entity(
    tableName = "vault_media",
    indices = [
        Index(value = ["durationMs"]),
        Index(value = ["mediaType"]),
        Index(value = ["isTrash"]),
        Index(value = ["folderName"]),
        Index(value = ["sourceId"]),
        Index(value = ["directoryId"]),
        Index(value = ["lastViewedAt"]),
        Index(value = ["contentSha256"]),
        Index(value = ["uriString"], unique = true)
    ]
)
data class VaultMediaItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val uriString: String,              // Secure vault SAF URI or vblob://
    val originalPathOrUri: String = "", // Original source path or URI mapping
    val originalDirectory: String = "", // Original directory name (e.g. Camera, WhatsApp, Downloads)
    val fileName: String,
    val mimeType: String,
    val mediaType: String,              // "PHOTO", "VIDEO", "AUDIO", "OTHER", "DOCUMENT", "NOTE"
    val fileSizeBytes: Long,
    val durationMs: Long = 0L,          // Indexed for fast video-by-length queries
    val dateAdded: Long = System.currentTimeMillis(),
    val width: Int = 0,
    val height: Int = 0,
    val isFavorite: Boolean = false,
    val relativePath: String = "",
    val folderName: String = "Default",
    val noteContent: String = "",
    val isTrash: Boolean = false,
    val trashTimestamp: Long = 0L,
    val lastPlayedPositionMs: Long = 0L,
    val sourceId: String = "new",        // Links item to source "new", "new2", etc.
    val partialHash: String? = null,    // SHA-256 cache of head (1MB) + tail (1MB) + file size
    val tagsCsv: String = "",           // Comma-separated user-assigned custom tags
    val isEncryptedInternal: Boolean = false, // True when stored as AES-256-GCM vblob:// in private storage
    val directoryId: Long? = null,      // Links item to vault_directories virtual folder tree
    val lastViewedAt: Long = 0L,
    val lastPlayedAt: Long = 0L,
    val contentSha256: String? = null
) {
    fun parsedUserTags(): List<String> =
        tagsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    fun unsealedNoteText(): String = com.example.security.MasterVaultCipher.unsealText(noteContent)
}
