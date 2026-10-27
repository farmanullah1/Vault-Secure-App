package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Represents a media source folder on storage (e.g. "new", "new2")
 * Conforms to Master Spec v6 Section 44 and Requirement R-05.
 */
@Entity(
    tableName = "vault_sources",
    indices = [
        Index(value = ["label"], unique = true),
        Index(value = ["enabled"])
    ]
)
data class SourceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val label: String,                // "new", "new2", etc.
    val treeUri: String = "",         // Storage Access Framework DocumentTree URI
    val folderName: String,           // "new", "new2"
    val enabled: Boolean = true,
    val hideState: String = HIDE_STATE_ABSENT, // PRESENT, ABSENT, UNKNOWN (.nomedia)
    val state: String = STATE_OK,              // OK, ACCESS_NEEDED, MISSING, READ_ONLY
    val lastScanAt: Long = 0L,
    val itemCount: Int = 0,
    val totalBytes: Long = 0L
) {
    companion object {
        const val HIDE_STATE_PRESENT = "PRESENT"
        const val HIDE_STATE_ABSENT = "ABSENT"
        const val HIDE_STATE_UNKNOWN = "UNKNOWN"

        const val STATE_OK = "OK"
        const val STATE_ACCESS_NEEDED = "ACCESS_NEEDED"
        const val STATE_MISSING = "MISSING"
        const val STATE_READ_ONLY = "READ_ONLY"

        const val DEFAULT_SOURCE_NEW = "new"
        const val DEFAULT_SOURCE_NEW2 = "new2"
    }
}
