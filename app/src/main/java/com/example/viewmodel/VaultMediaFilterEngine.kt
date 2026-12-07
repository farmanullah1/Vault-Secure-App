package com.example.viewmodel

import com.example.data.model.DurationBucket
import com.example.data.model.MediaType
import com.example.data.model.SmartTagEngine
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultMediaAlbumCrossRef
import com.example.data.model.VaultMediaItem
import com.example.data.search.SearchParser

internal fun filterAndSortVaultMedia(
    allList: List<VaultMediaItem>,
    trashList: List<VaultMediaItem>,
    ftsMatched: Set<Long>?,
    tab: VaultTab,
    query: String,
    sort: SortOption,
    favsOnly: Boolean,
    folder: String?,
    filterChip: String,
    sourceId: String?,
    durationBucket: DurationBucket,
    subView: GallerySubView,
    noteCache: Map<Long, String>,
    albumMetadata: Map<String, VaultAlbumEntity>,
    albumRefs: List<VaultMediaAlbumCrossRef>
): List<VaultMediaItem> {
    val refsByMedia = albumRefs.groupBy({ it.mediaId }, { it.albumFolderName })
    val hiddenAlbums = albumMetadata.values
        .filter { it.isHiddenInMainGallery }
        .map { it.folderName.lowercase() }
        .toSet()

    fun matchesAlbumPrefix(folderCandidate: String, target: String): Boolean {
        return folderCandidate.equals(target, ignoreCase = true) ||
            folderCandidate.startsWith("$target/", ignoreCase = true)
    }

    fun belongsToAlbum(item: VaultMediaItem, targetFolder: String): Boolean {
        if (matchesAlbumPrefix(item.folderName, targetFolder)) return true
        return refsByMedia[item.id]?.any { matchesAlbumPrefix(it, targetFolder) } == true
    }

    fun isInHiddenAlbum(item: VaultMediaItem): Boolean {
        if (hiddenAlbums.isEmpty()) return false
        if (hiddenAlbums.any { h -> matchesAlbumPrefix(item.folderName, h) }) return true
        return refsByMedia[item.id]?.any { ref -> hiddenAlbums.any { h -> matchesAlbumPrefix(ref, h) } } == true
    }

    val sourceList = if (tab == VaultTab.TRASH) trashList else allList
    val baseFiltered = if (sourceId != null && tab != VaultTab.TRASH) {
        sourceList.filter { it.sourceId.equals(sourceId, ignoreCase = true) }
    } else sourceList

    val hiddenRespecting = if (tab != VaultTab.TRASH && tab != VaultTab.ALBUMS && folder == null) {
        when (subView) {
            GallerySubView.HIDDEN_ALBUMS -> baseFiltered.filter { isInHiddenAlbum(it) }
            else -> baseFiltered.filter { item ->
                val allItemAlbums = buildSet {
                    if (item.folderName.isNotBlank()) add(item.folderName)
                    refsByMedia[item.id]?.forEach { add(it) }
                }
                val isHiddenOnly = allItemAlbums.isNotEmpty() &&
                    allItemAlbums.all { alb -> hiddenAlbums.any { h -> matchesAlbumPrefix(alb, h) } }
                !isHiddenOnly
            }
        }
    } else baseFiltered

    val typeFiltered = when (tab) {
        VaultTab.ALL -> hiddenRespecting
        VaultTab.PHOTOS -> hiddenRespecting.filter { it.mediaType == MediaType.PHOTO.name }
        VaultTab.VIDEOS -> hiddenRespecting.filter { it.mediaType == MediaType.VIDEO.name }
        VaultTab.AUDIO -> hiddenRespecting.filter { it.mediaType == MediaType.AUDIO.name }
        VaultTab.DOCS_NOTES -> hiddenRespecting.filter { it.mediaType == MediaType.DOCUMENT.name || it.mediaType == MediaType.NOTE.name }
        VaultTab.ALBUMS -> if (folder != null) hiddenRespecting.filter { belongsToAlbum(it, folder) } else hiddenRespecting
        VaultTab.TRASH -> trashList
        else -> emptyList()
    }

    val subViewFiltered = if (tab != VaultTab.TRASH && tab != VaultTab.ALBUMS) {
        when (subView) {
            GallerySubView.ALL, GallerySubView.HIDDEN_ALBUMS -> typeFiltered
            GallerySubView.RECENTLY_ADDED -> typeFiltered
            GallerySubView.RECENTLY_VIEWED -> typeFiltered.filter { it.lastViewedAt > 0L }
            GallerySubView.RECENTLY_PLAYED -> typeFiltered.filter { it.lastPlayedAt > 0L }
            GallerySubView.CONTINUE_PLAYING -> typeFiltered.filter {
                it.lastPlayedPositionMs > 0L && (it.mediaType == MediaType.VIDEO.name || it.mediaType == MediaType.AUDIO.name)
            }
            GallerySubView.FAVORITES -> typeFiltered.filter { it.isFavorite }
            GallerySubView.FAR_GALLERY -> typeFiltered.filter {
                belongsToAlbum(it, "Far-Gallery") ||
                    belongsToAlbum(it, "Far Gallery") ||
                    it.sourceId.equals("far_gallery", ignoreCase = true)
            }
        }
    } else typeFiltered

    val bucketFiltered = if (tab == VaultTab.VIDEOS && durationBucket != DurationBucket.ALL) {
        subViewFiltered.filter { item ->
            if (durationBucket == DurationBucket.UNKNOWN) item.durationMs <= 0
            else item.durationMs >= durationBucket.minMs && item.durationMs < durationBucket.maxMs
        }
    } else subViewFiltered

    val folderFiltered = if (folder != null && tab != VaultTab.ALBUMS && tab != VaultTab.TRASH) {
        bucketFiltered.filter { belongsToAlbum(it, folder) }
    } else bucketFiltered

    val favFiltered = if (favsOnly) folderFiltered.filter { it.isFavorite } else folderFiltered

    val chipFiltered = when {
        filterChip == "FAVORITES" -> favFiltered.filter { it.isFavorite }
        filterChip == "LARGE" -> favFiltered.filter { it.fileSizeBytes > 50L * 1024 * 1024 }
        filterChip.startsWith("TAG:") -> {
            val tag = filterChip.removePrefix("TAG:")
            favFiltered.filter { SmartTagEngine.matchesFilter(it, tag) }
        }
        else -> favFiltered
    }

    val searched = if (query.isBlank()) {
        chipFiltered
    } else {
        val parsed = SearchParser.parse(query)
        chipFiltered.filter { item ->
            val noteText = noteCache[item.id] ?: item.unsealedNoteText()
            val matchesText = parsed.text.isBlank() ||
                (ftsMatched != null && item.id in ftsMatched) ||
                item.fileName.contains(parsed.text, ignoreCase = true) ||
                noteText.contains(parsed.text, ignoreCase = true) ||
                item.folderName.contains(parsed.text, ignoreCase = true) ||
                item.tagsCsv.contains(parsed.text, ignoreCase = true) ||
                SmartTagEngine.matchesFilter(item, parsed.text)
            val matchesMin = parsed.minMs == null || item.durationMs >= parsed.minMs
            val matchesMax = parsed.maxMs == null || item.durationMs <= parsed.maxMs
            val matchesFav = !parsed.onlyFav || item.isFavorite
            val matchesType = parsed.type == null || item.mediaType.equals(parsed.type.name, ignoreCase = true)
            matchesText && matchesMin && matchesMax && matchesFav && matchesType
        }
    }

    if (tab != VaultTab.TRASH) {
        when (subView) {
            GallerySubView.RECENTLY_ADDED -> return searched.sortedByDescending { it.dateAdded }
            GallerySubView.RECENTLY_VIEWED -> return searched.sortedByDescending { it.lastViewedAt }
            GallerySubView.RECENTLY_PLAYED -> return searched.sortedByDescending { it.lastPlayedAt }
            GallerySubView.CONTINUE_PLAYING -> return searched.sortedByDescending { maxOf(it.lastPlayedAt, it.dateAdded) }
            else -> Unit
        }
    }

    return when (sort) {
        SortOption.DATE_DESC -> searched.sortedByDescending { it.dateAdded }
        SortOption.DATE_ASC -> searched.sortedBy { it.dateAdded }
        SortOption.NAME_ASC -> searched.sortedBy { it.fileName.lowercase() }
        SortOption.SIZE_DESC -> searched.sortedByDescending { it.fileSizeBytes }
        SortOption.DURATION_DESC -> searched.sortedByDescending { it.durationMs }
        SortOption.DURATION_ASC -> searched.sortedBy { it.durationMs }
    }
}
