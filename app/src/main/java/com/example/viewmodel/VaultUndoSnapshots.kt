package com.example.viewmodel

import com.example.data.model.VaultMediaItem

/**
 * Pure snapshot helpers for reversible Undo actions (folder moves and tag updates).
 * Grouping restoration batches by previous value minimizes repository calls while
 * preserving each item's exact prior state.
 */
object VaultUndoSnapshots {

    fun parseTagsCsv(tagsCsv: String): List<String> =
        tagsCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    fun captureFolders(allMedia: List<VaultMediaItem>, targetIds: Collection<Long>): Map<Long, String> {
        if (targetIds.isEmpty()) return emptyMap()
        val idSet = targetIds.toSet()
        return allMedia
            .asSequence()
            .filter { it.id in idSet }
            .associate { it.id to it.folderName }
    }

    fun groupByFolder(previousFolders: Map<Long, String>): Map<String, List<Long>> =
        previousFolders.entries
            .groupBy({ it.value }, { it.key })

    fun captureTags(allMedia: List<VaultMediaItem>, targetIds: Collection<Long>): Map<Long, List<String>> {
        if (targetIds.isEmpty()) return emptyMap()
        val idSet = targetIds.toSet()
        return allMedia
            .asSequence()
            .filter { it.id in idSet }
            .associate { it.id to parseTagsCsv(it.tagsCsv) }
    }

    fun groupByTags(previousTags: Map<Long, List<String>>): Map<List<String>, List<Long>> =
        previousTags.entries
            .groupBy({ it.value }, { it.key })
}
