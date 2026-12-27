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

data class BackupPersonalRecord(
    val recordType: String,
    val title: String,
    val subtitleOrHint: String = "",
    val tagsCsv: String = "",
    val expiryEpochDay: Long? = null,
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val payloadJson: String = "",
    val linkedMediaUri: String? = null,
    val backLinkedMediaUri: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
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
    val personalRecords: List<BackupPersonalRecord> = emptyList(),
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
    val pdfAnnotationCount: Int = 0,
    val personalRecordCount: Int = 0
)

enum class BackupExportScopeMode {
    FULL_VAULT,
    SELECTED_ALBUMS,
    DATE_RANGE
}

enum class BackupDateRangePreset(val label: String, val days: Int?) {
    ALL_TIME("All time", null),
    LAST_7_DAYS("Last 7 days", 7),
    LAST_30_DAYS("Last 30 days", 30),
    LAST_90_DAYS("Last 90 days", 90),
    LAST_365_DAYS("Last 1 year", 365)
}

data class BackupExportFilter(
    val mode: BackupExportScopeMode = BackupExportScopeMode.FULL_VAULT,
    val selectedAlbums: Set<String> = emptySet(),
    val datePreset: BackupDateRangePreset = BackupDateRangePreset.ALL_TIME,
    val customStartMs: Long? = null,
    val customEndMs: Long? = null
) {
    fun filterMedia(
        allMedia: List<com.example.data.model.VaultMediaItem>,
        nowMs: Long = System.currentTimeMillis()
    ): List<com.example.data.model.VaultMediaItem> {
        return when (mode) {
            BackupExportScopeMode.FULL_VAULT -> allMedia
            BackupExportScopeMode.SELECTED_ALBUMS -> {
                if (selectedAlbums.isEmpty()) emptyList()
                else {
                    val normalized = selectedAlbums.map { it.trim().lowercase() }.toSet()
                    allMedia.filter { it.folderName.trim().lowercase() in normalized }
                }
            }
            BackupExportScopeMode.DATE_RANGE -> {
                val startMs = customStartMs ?: datePreset.days?.let { d ->
                    nowMs - d * 24L * 60L * 60L * 1000L
                }
                val endMs = customEndMs ?: nowMs
                allMedia.filter { item ->
                    val ts = item.dateAdded
                    (startMs == null || ts >= startMs) && ts <= endMs
                }
            }
        }
    }
}

object BackupArchiveSanitizer {
    /**
     * Rejects ZipSlip traversal paths, absolute roots, backslashes, or NUL bytes inside VBK3 archives.
     */
    fun sanitizeEntryPath(entryName: String): String {
        val raw = entryName.trimEnd()
        require(raw.isNotEmpty()) { "Empty archive entry name" }
        require(!raw.startsWith("/") && !raw.startsWith("\\")) { "Absolute path rejected: $entryName" }
        require(!raw.contains("\\") && !raw.contains("\u0000")) { "Unsafe separator rejected: $entryName" }
        require(!raw.contains(":")) { "Drive/scheme prefix rejected: $entryName" }
        val segments = raw.split('/')
        require(segments.none { it == ".." || it == "." || it.isEmpty() }) {
            "Path traversal segment rejected: $entryName"
        }
        return raw
    }
}

