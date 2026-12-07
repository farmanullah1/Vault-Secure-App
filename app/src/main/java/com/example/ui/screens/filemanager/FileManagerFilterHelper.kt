package com.example.ui.screens.filemanager

import com.example.data.files.FileFormatHelper
import com.example.data.model.MediaType
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaItem
import com.example.viewmodel.FileManagerCategory
import com.example.viewmodel.SortOption

internal fun buildFileManagerBreadcrumbs(
    directories: List<VaultDirectoryEntity>,
    currentDir: VaultDirectoryEntity?
): List<VaultDirectoryEntity> {
    if (currentDir == null) return emptyList()
    val map = directories.associateBy { it.id }
    val trail = mutableListOf<VaultDirectoryEntity>()
    var cursor: VaultDirectoryEntity? = currentDir
    while (cursor != null && trail.size < 16) {
        trail.add(cursor)
        cursor = cursor.parentId?.let { map[it] }
    }
    return trail.reversed()
}

internal fun computeFileManagerRawItems(
    allMedia: List<VaultMediaItem>,
    trashMedia: List<VaultMediaItem>,
    directories: List<VaultDirectoryEntity>,
    currentDir: VaultDirectoryEntity?,
    activeCategory: FileManagerCategory?
): List<VaultMediaItem> {
    return when {
        activeCategory != null -> when (activeCategory) {
            FileManagerCategory.DOCS -> allMedia.filter { FileFormatHelper.isDocumentCategory(it) }
            FileManagerCategory.IMAGES -> allMedia.filter { it.mediaType == MediaType.PHOTO.name }
            FileManagerCategory.VIDEOS -> allMedia.filter { it.mediaType == MediaType.VIDEO.name }
            FileManagerCategory.AUDIO -> allMedia.filter { it.mediaType == MediaType.AUDIO.name }
            FileManagerCategory.ARCHIVES -> allMedia.filter { FileFormatHelper.isArchiveCategory(it) }
            FileManagerCategory.APKS -> allMedia.filter { FileFormatHelper.isApkCategory(it) }
            FileManagerCategory.LARGE_FILES -> FileFormatHelper.computeLargeFiles(allMedia)
            FileManagerCategory.HIDDEN_FILES -> {
                val hiddenIds = directories.filter { it.isHidden }.map { it.id }.toSet()
                allMedia.filter { it.directoryId in hiddenIds || it.fileName.startsWith(".") }
            }
            FileManagerCategory.RECENTLY_DELETED -> trashMedia
            FileManagerCategory.EXTERNAL_SOURCES -> allMedia.filter { !it.isEncryptedInternal || it.sourceId != "new" }
            FileManagerCategory.FAR_GALLERY -> allMedia.filter {
                it.sourceId.equals("far_gallery", true) ||
                    it.folderName.equals("Far-Gallery", true) ||
                    it.folderName.startsWith("Far-Gallery/", true) ||
                    it.folderName.equals("Far Gallery", true) ||
                    it.folderName.startsWith("Far Gallery/", true)
            }
        }
        currentDir != null -> {
            allMedia.filter { item ->
                val effectiveDir = item.directoryId ?: VaultDirectoryEntity.ROOT_ID
                effectiveDir == currentDir.id ||
                    (currentDir.id != VaultDirectoryEntity.ROOT_ID &&
                        item.folderName.equals(currentDir.fullPath.trimStart('/'), ignoreCase = true))
            }
        }
        else -> emptyList()
    }
}

internal fun computeVisibleFileManagerItems(
    rawItems: List<VaultMediaItem>,
    dirSearchQuery: String,
    sortOption: SortOption
): List<VaultMediaItem> {
    val searched = if (dirSearchQuery.isBlank()) rawItems
    else rawItems.filter {
        it.fileName.contains(dirSearchQuery, ignoreCase = true) ||
            it.mimeType.contains(dirSearchQuery, ignoreCase = true)
    }
    return when (sortOption) {
        SortOption.DATE_DESC -> searched.sortedByDescending { it.dateAdded }
        SortOption.DATE_ASC -> searched.sortedBy { it.dateAdded }
        SortOption.NAME_ASC -> searched.sortedBy { it.fileName.lowercase() }
        SortOption.SIZE_DESC -> searched.sortedByDescending { it.fileSizeBytes }
        else -> searched.sortedByDescending { it.dateAdded }
    }
}
