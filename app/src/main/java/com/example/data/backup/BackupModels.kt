package com.example.data.backup

enum class BackupFormat {
    V1_LEGACY_GZIP,
    V2_ENCRYPTED_METADATA,
    V3_PORTABLE_VAULTPACK
}

data class BackupWalletRecord(
    val title: String,
    val category: String,
    val usernameOrHint: String,
    val primarySecret: String,
    val secondarySecret: String,
    val expiryOrMeta: String,
    val websiteOrIssuer: String,
    val notes: String,
    val totpSecret: String,
    val isFavorite: Boolean
)

data class BackupBookmarkRecord(
    val title: String,
    val url: String
)

data class BackupMediaRecord(
    val archiveEntryPath: String,
    val fileName: String,
    val mimeType: String,
    val mediaType: String,
    val fileSizeBytes: Long,
    val durationMs: Long,
    val dateAdded: Long,
    val width: Int,
    val height: Int,
    val isFavorite: Boolean,
    val folderName: String,
    val tagsCsv: String,
    val originalDirectory: String,
    val notePlaintext: String = ""
)

data class BackupData(
    val version: Int = 2,
    val createdAt: Long = System.currentTimeMillis(),
    val favorites: List<String> = emptyList(),
    val folders: List<String> = emptyList(),
    val playbackPositions: List<PlaybackPositionRecord> = emptyList(),
    val settings: Map<String, Any> = emptyMap(),
    val walletRecords: List<BackupWalletRecord> = emptyList(),
    val browserBookmarks: List<BackupBookmarkRecord> = emptyList(),
    val mediaRecords: List<BackupMediaRecord> = emptyList(),
    val miniAppStateJson: String? = null
)

data class PlaybackPositionRecord(
    val id: Long,
    val positionMs: Long,
    val durationMs: Long
)

data class ImportSummary(
    val favoriteCount: Int,
    val folderCount: Int,
    val playbackRecordCount: Int,
    val settingsCount: Int,
    val walletCount: Int = 0,
    val bookmarkCount: Int = 0,
    val mediaCount: Int = 0
)
