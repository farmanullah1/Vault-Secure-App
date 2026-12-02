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
    val notePlaintext: String = "",
    val directoryPath: String = "",
    val contentSha256: String? = null
)

data class BackupDirectoryRecord(
    val fullPath: String,
    val name: String,
    val parentFullPath: String = "/",
    val isHidden: Boolean = false,
    val isSystemVirtual: Boolean = false,
    val virtualKind: String = "",
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false
)

data class BackupAlbumMetadataRecord(
    val folderName: String,
    val parentFolderName: String = "",
    val iconKey: String = "folder",
    val accentHex: Long = 0xFF10B981L,
    val isPinned: Boolean = false,
    val description: String = "",
    val isHiddenInMainGallery: Boolean = false,
    val sortOrder: Int = 0
)

data class BackupAlbumRefRecord(
    val mediaFileName: String,
    val mediaSizeBytes: Long,
    val albumFolderName: String,
    val addedAt: Long = 0L
)

data class BackupFarGalleryConnectionRecord(
    val displayName: String,
    val connectionMethod: String,
    val targetAlbumName: String,
    val targetDirectoryPath: String,
    val status: String,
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
    val lastSyncedCount: Int = 0
)

data class BackupFarGallerySyncItemRecord(
    val remoteKey: String,
    val fileName: String,
    val fileSizeBytes: Long,
    val sourceLastModified: Long,
    val contentSha256: String,
    val syncState: String,
    val syncedAt: Long
)

data class BackupPdfStateRecord(
    val mediaFileName: String,
    val mediaSizeBytes: Long,
    val lastPdfPage: Int = 0,
    val pdfPageCount: Int = 0,
    val bookmarks: List<Int> = emptyList(),
    val pageNotes: Map<Int, String> = emptyMap()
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
    val vaultDirectories: List<BackupDirectoryRecord> = emptyList(),
    val albumMetadata: List<BackupAlbumMetadataRecord> = emptyList(),
    val mediaAlbumRefs: List<BackupAlbumRefRecord> = emptyList(),
    val farGalleryConnections: List<BackupFarGalleryConnectionRecord> = emptyList(),
    val farGallerySyncItems: List<BackupFarGallerySyncItemRecord> = emptyList(),
    val pdfStates: List<BackupPdfStateRecord> = emptyList(),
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
    val mediaCount: Int = 0,
    val directoryCount: Int = 0,
    val albumRefCount: Int = 0,
    val farGallerySyncCount: Int = 0,
    val pdfAnnotationCount: Int = 0
)
