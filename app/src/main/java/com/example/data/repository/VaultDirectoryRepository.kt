package com.example.data.repository

import com.example.data.dao.AlbumDao
import com.example.data.dao.DirectoryDao
import com.example.data.dao.MediaAlbumRefDao
import com.example.data.dao.MediaDao
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.VaultDirectoryEntity
import com.example.data.model.VaultMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext

data class DirectoryStats(
    val directoryId: Long,
    val directItemCount: Int,
    val recursiveItemCount: Int,
    val directBytes: Long,
    val recursiveBytes: Long,
    val childDirCount: Int
)

/**
 * Manages the shared hierarchical encrypted directory tree (`vault_directories`)
 * used cleanly by Private File Manager, Gallery Albums, Shared Imports, and Far Gallery Sync
 * over the single shared `vault_media` record table.
 */
class VaultDirectoryRepository(
    private val directoryDao: DirectoryDao,
    private val mediaDao: MediaDao,
    private val albumDao: AlbumDao,
    private val mediaAlbumRefDao: MediaAlbumRefDao
) {
    val allDirectories: Flow<List<VaultDirectoryEntity>> = directoryDao.observeAll()

    fun observeDirectoryStats(allMediaFlow: Flow<List<VaultMediaItem>>): Flow<Map<Long, DirectoryStats>> {
        return combine(allDirectories, allMediaFlow) { dirs, media ->
            computeDirectoryStats(dirs, media)
        }
    }

    suspend fun ensureRootAndStandardDirectories(): VaultDirectoryEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        var root = directoryDao.getByFullPath(VaultDirectoryEntity.ROOT_PATH)
        if (root == null) {
            val rootEntity = VaultDirectoryEntity(
                id = VaultDirectoryEntity.ROOT_ID,
                parentId = null,
                name = "Internal Vault",
                fullPath = VaultDirectoryEntity.ROOT_PATH,
                isHidden = false,
                isSystemVirtual = true,
                virtualKind = VaultDirectoryEntity.KIND_ROOT,
                createdAt = now,
                updatedAt = now
            )
            directoryDao.upsert(rootEntity)
            root = directoryDao.getByFullPath(VaultDirectoryEntity.ROOT_PATH) ?: rootEntity
        }

        val defaults = listOf(
            "Default" to "",
            "Downloads" to VaultDirectoryEntity.KIND_DOWNLOADS,
            "Documents" to VaultDirectoryEntity.KIND_DOCUMENTS,
            "Camera" to VaultDirectoryEntity.KIND_CAMERA,
            "Scans" to VaultDirectoryEntity.KIND_SCANS,
            "Browser" to VaultDirectoryEntity.KIND_BROWSER,
            "Shared" to VaultDirectoryEntity.KIND_SHARED,
            "Far-Gallery" to VaultDirectoryEntity.KIND_FAR_GALLERY
        )
        for ((folder, kind) in defaults) {
            getOrCreatePath(folder, virtualKind = kind)
        }
        root
    }

    suspend fun getOrCreatePath(
        folderOrVirtualPath: String,
        virtualKind: String = ""
    ): VaultDirectoryEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val rootDir: VaultDirectoryEntity = directoryDao.getByFullPath(VaultDirectoryEntity.ROOT_PATH) ?: run {
            val rootEntity = VaultDirectoryEntity(
                id = VaultDirectoryEntity.ROOT_ID,
                parentId = null,
                name = "Internal Vault",
                fullPath = VaultDirectoryEntity.ROOT_PATH,
                isHidden = false,
                isSystemVirtual = true,
                virtualKind = VaultDirectoryEntity.KIND_ROOT,
                createdAt = now,
                updatedAt = now
            )
            directoryDao.upsert(rootEntity)
            directoryDao.getByFullPath(VaultDirectoryEntity.ROOT_PATH) ?: rootEntity
        }

        val segments = folderOrVirtualPath
            .trim()
            .trim('/')
            .split('/')
            .map { sanitizeSegment(it) }
            .filter { it.isNotBlank() }

        if (segments.isEmpty()) return@withContext rootDir

        var current: VaultDirectoryEntity = rootDir
        var accPath = ""
        segments.forEachIndexed { idx, seg ->
            accPath = "$accPath/$seg"
            val existing = directoryDao.getByFullPath(accPath)
            current = if (existing != null) {
                existing
            } else {
                val isLeaf = idx == segments.lastIndex
                val leafKind = if (isLeaf) {
                    virtualKind.ifBlank { inferVirtualKind(accPath) }
                } else {
                    inferVirtualKind(accPath)
                }
                val entity = VaultDirectoryEntity(
                    parentId = current.id,
                    name = seg,
                    fullPath = accPath,
                    isHidden = false,
                    isSystemVirtual = leafKind.isNotEmpty(),
                    virtualKind = leafKind,
                    createdAt = now,
                    updatedAt = now
                )
                val newId = directoryDao.insert(entity)
                (if (newId > 0L) directoryDao.getById(newId) else null)
                    ?: directoryDao.getByFullPath(accPath)
                    ?: entity.copy(id = newId.coerceAtLeast(0L))
            }
        }
        current
    }

    suspend fun createDirectory(parentId: Long?, name: String): VaultDirectoryEntity = withContext(Dispatchers.IO) {
        val cleanName = sanitizeSegment(name)
        require(cleanName.isNotBlank()) { "Folder name cannot be empty" }
        val root = ensureRootAndStandardDirectories()
        val parent = parentId?.let { directoryDao.getById(it) } ?: root
        val basePath = if (parent.fullPath == VaultDirectoryEntity.ROOT_PATH) "" else parent.fullPath
        val fullPath = "$basePath/$cleanName"
        val existing = directoryDao.getByFullPath(fullPath)
        if (existing != null) return@withContext existing

        val now = System.currentTimeMillis()
        val entity = VaultDirectoryEntity(
            parentId = parent.id,
            name = cleanName,
            fullPath = fullPath,
            isHidden = parent.isHidden,
            isSystemVirtual = false,
            virtualKind = "",
            createdAt = now,
            updatedAt = now
        )
        val id = directoryDao.insert(entity)
        val created = if (id > 0L) directoryDao.getById(id) else null
        created ?: directoryDao.getByFullPath(fullPath) ?: entity.copy(id = id.coerceAtLeast(0L))
    }

    suspend fun renameDirectory(directoryId: Long, newName: String): Boolean = withContext(Dispatchers.IO) {
        val dir = directoryDao.getById(directoryId) ?: return@withContext false
        if (dir.isSystemVirtual || dir.fullPath == VaultDirectoryEntity.ROOT_PATH) return@withContext false
        val cleanName = sanitizeSegment(newName)
        if (cleanName.isBlank()) return@withContext false

        val parentPath = dir.fullPath.substringBeforeLast('/', "")
        val newFullPath = if (parentPath.isBlank()) "/$cleanName" else "$parentPath/$cleanName"
        if (newFullPath == dir.fullPath) return@withContext true
        if (directoryDao.getByFullPath(newFullPath) != null) return@withContext false

        val oldPrefix = dir.fullPath
        val oldFolderKey = toFolderName(oldPrefix)
        val newFolderKey = toFolderName(newFullPath)

        val allDirs = directoryDao.getAllOnce()
        val descendants = allDirs.filter {
            it.id == dir.id || it.fullPath.startsWith("$oldPrefix/")
        }

        for (d in descendants) {
            val updatedFullPath = newFullPath + d.fullPath.removePrefix(oldPrefix)
            val updatedName = if (d.id == dir.id) cleanName else d.name
            directoryDao.renamePath(d.id, updatedName, updatedFullPath)
            mediaDao.updateFolderNameForDirectory(d.id, toFolderName(updatedFullPath))
        }

        // Keep album metadata & cross-refs synchronized
        albumDao.getAlbum(oldFolderKey)?.let { oldAlbum ->
            albumDao.upsert(oldAlbum.copy(folderName = newFolderKey, updatedAt = System.currentTimeMillis()))
            albumDao.delete(oldFolderKey)
        }
        mediaAlbumRefDao.renameAlbum(oldFolderKey, newFolderKey)
        true
    }

    suspend fun setDirectoryHidden(directoryId: Long, hidden: Boolean) = withContext(Dispatchers.IO) {
        val dir = directoryDao.getById(directoryId) ?: return@withContext
        if (dir.fullPath == VaultDirectoryEntity.ROOT_PATH) return@withContext
        directoryDao.setHidden(directoryId, hidden)
    }

    suspend fun deleteDirectory(directoryId: Long, moveContentsToRootDefault: Boolean = true): Boolean = withContext(Dispatchers.IO) {
        val dir = directoryDao.getById(directoryId) ?: return@withContext false
        if (dir.isSystemVirtual || dir.fullPath == VaultDirectoryEntity.ROOT_PATH) return@withContext false

        val allDirs = directoryDao.getAllOnce().sortedByDescending { it.fullPath.length }
        val targetTree = allDirs.filter { it.id == dir.id || it.fullPath.startsWith("${dir.fullPath}/") }
        val defaultDir = getOrCreatePath("Default")

        for (node in targetTree) {
            val items = mediaDao.getByDirectoryOnce(node.id)
            if (items.isNotEmpty()) {
                if (!moveContentsToRootDefault) return@withContext false
                mediaDao.updateDirectoryAndFolderForIds(items.map { it.id }, defaultDir.id, "Default")
            }
        }
        for (node in targetTree) {
            directoryDao.deleteNonSystem(node.id)
        }
        true
    }

    suspend fun moveDirectory(directoryId: Long, targetParentId: Long?): Boolean = withContext(Dispatchers.IO) {
        val dir = directoryDao.getById(directoryId) ?: return@withContext false
        if (dir.isSystemVirtual || dir.fullPath == VaultDirectoryEntity.ROOT_PATH) return@withContext false
        val root = ensureRootAndStandardDirectories()
        val destParent = targetParentId?.let { directoryDao.getById(it) } ?: root
        if (destParent.id == dir.id || destParent.fullPath.startsWith("${dir.fullPath}/")) {
            return@withContext false // Prevent cyclic move into self or descendant
        }
        val basePrefix = if (destParent.fullPath == VaultDirectoryEntity.ROOT_PATH) "" else destParent.fullPath
        var candidateName = dir.name
        var newRootPath = "$basePrefix/$candidateName"
        if (newRootPath == dir.fullPath) return@withContext true
        var suffix = 1
        while (directoryDao.getByFullPath(newRootPath) != null) {
            candidateName = "${dir.name} ($suffix)"
            newRootPath = "$basePrefix/$candidateName"
            suffix++
        }

        val oldPrefix = dir.fullPath
        val descendants = directoryDao.getAllOnce().filter {
            it.id == dir.id || it.fullPath.startsWith("$oldPrefix/")
        }.sortedBy { it.fullPath.length }

        for (d in descendants) {
            val updatedFullPath = newRootPath + d.fullPath.removePrefix(oldPrefix)
            val updatedName = if (d.id == dir.id) candidateName else d.name
            val updatedParent = if (d.id == dir.id) destParent.id else d.parentId
            directoryDao.updateHierarchyPath(d.id, updatedParent, updatedName, updatedFullPath)
            mediaDao.updateFolderNameForDirectory(d.id, toFolderName(updatedFullPath))
        }
        true
    }

    suspend fun copyDirectory(
        directoryId: Long,
        targetParentId: Long?,
        fileOperations: FileOperationRepository
    ): VaultDirectoryEntity? = withContext(Dispatchers.IO) {
        val dir = directoryDao.getById(directoryId) ?: return@withContext null
        val root = ensureRootAndStandardDirectories()
        val destParent = targetParentId?.let { directoryDao.getById(it) } ?: root
        if (destParent.id == dir.id || destParent.fullPath.startsWith("${dir.fullPath}/")) {
            return@withContext null
        }

        val basePrefix = if (destParent.fullPath == VaultDirectoryEntity.ROOT_PATH) "" else destParent.fullPath
        var candidateName = if (dir.parentId == destParent.id) "${dir.name} Copy" else dir.name
        var candidatePath = "$basePrefix/$candidateName"
        var counter = 1
        while (directoryDao.getByFullPath(candidatePath) != null) {
            candidateName = "${dir.name} Copy ($counter)"
            candidatePath = "$basePrefix/$candidateName"
            counter++
        }

        val oldPrefix = dir.fullPath
        val sourceTree = directoryDao.getAllOnce().filter {
            it.id == dir.id || it.fullPath.startsWith("$oldPrefix/")
        }.sortedBy { it.fullPath.length }

        var createdRoot: VaultDirectoryEntity? = null
        for (srcNode in sourceTree) {
            val relSuffix = srcNode.fullPath.removePrefix(oldPrefix)
            val destFullPath = "$candidatePath$relSuffix".trimStart('/')
            val createdDir = getOrCreatePath(destFullPath)
            if (srcNode.id == dir.id) createdRoot = createdDir
            val items = mediaDao.getByDirectoryOnce(srcNode.id)
            if (items.isNotEmpty()) {
                fileOperations.copyItemsToDirectory(items, createdDir, FileConflictPolicy.KEEP_BOTH)
            }
        }
        createdRoot
    }

    suspend fun updateAlbumDetails(
        folderName: String,
        iconKey: String,
        accentHex: Long,
        isPinned: Boolean,
        description: String,
        isHiddenInMainGallery: Boolean,
        coverMediaUri: String?
    ) = withContext(Dispatchers.IO) {
        val clean = folderName.trim()
        if (clean.isBlank()) return@withContext
        val existing = albumDao.getAlbum(clean)
        val now = System.currentTimeMillis()
        albumDao.upsert(
            (existing ?: VaultAlbumEntity(folderName = clean, parentFolderName = clean.substringBeforeLast('/', "").takeIf { clean.contains('/') }.orEmpty()))
                .copy(
                    iconKey = iconKey,
                    accentHex = accentHex,
                    isPinned = isPinned,
                    description = description.trim(),
                    isHiddenInMainGallery = isHiddenInMainGallery,
                    coverMediaUri = coverMediaUri,
                    updatedAt = now
                )
        )
    }

    suspend fun renameAlbum(oldFolderPath: String, newLeafName: String): String? = withContext(Dispatchers.IO) {
        val cleanLeaf = sanitizeSegment(newLeafName)
        if (cleanLeaf.isBlank()) return@withContext null
        val normalizedOld = oldFolderPath.trim().trim('/')
        if (normalizedOld.isBlank() || normalizedOld.equals("Default", ignoreCase = true)) return@withContext null

        val dir = directoryDao.getByFullPath("/$normalizedOld")
        if (dir != null) {
            if (dir.isSystemVirtual) return@withContext null
            val ok = renameDirectory(dir.id, cleanLeaf)
            if (!ok) return@withContext null
            val parentPrefix = normalizedOld.substringBeforeLast('/', "")
            return@withContext if (parentPrefix.isBlank()) cleanLeaf else "$parentPrefix/$cleanLeaf"
        }

        val parentPrefix = normalizedOld.substringBeforeLast('/', "")
        val newFolderPath = if (parentPrefix.isBlank()) cleanLeaf else "$parentPrefix/$cleanLeaf"
        if (newFolderPath == normalizedOld) return@withContext newFolderPath

        val targetDir = getOrCreatePath(newFolderPath)
        mediaDao.updateDirectoryAndFolderByFolderName(normalizedOld, targetDir.id, newFolderPath)
        albumDao.getAlbum(normalizedOld)?.let { oldMeta ->
            albumDao.upsert(oldMeta.copy(folderName = newFolderPath, updatedAt = System.currentTimeMillis()))
            albumDao.delete(normalizedOld)
        }
        mediaAlbumRefDao.renameAlbum(normalizedOld, newFolderPath)
        newFolderPath
    }

    suspend fun deleteAlbum(folderPath: String, moveItemsToDefault: Boolean = true): Boolean = withContext(Dispatchers.IO) {
        val clean = folderPath.trim().trim('/')
        if (clean.isBlank() || clean.equals("Default", ignoreCase = true)) return@withContext false
        val dir = directoryDao.getByFullPath("/$clean")
        if (dir != null && dir.isSystemVirtual) return@withContext false

        if (dir != null) {
            val deletedDir = deleteDirectory(dir.id, moveContentsToRootDefault = moveItemsToDefault)
            if (!deletedDir) return@withContext false
        }
        if (moveItemsToDefault) {
            val defaultDir = getOrCreatePath("Default")
            mediaDao.updateDirectoryAndFolderByFolderName(clean, defaultDir.id, "Default")
        }
        mediaAlbumRefDao.deleteAllForAlbum(clean)
        albumDao.delete(clean)
        true
    }

    suspend fun resolveUniqueFileName(directoryId: Long, desiredName: String): String = withContext(Dispatchers.IO) {
        val existingNames = mediaDao.getByDirectoryOnce(directoryId).map { it.fileName.lowercase() }.toSet()
        if (desiredName.lowercase() !in existingNames) return@withContext desiredName
        val dot = desiredName.lastIndexOf('.')
        val base = if (dot > 0) desiredName.substring(0, dot) else desiredName
        val ext = if (dot > 0) desiredName.substring(dot) else ""
        var counter = 1
        while (counter < 9999) {
            val candidate = "$base ($counter)$ext"
            if (candidate.lowercase() !in existingNames) return@withContext candidate
            counter++
        }
        "${base}_${System.currentTimeMillis()}$ext"
    }

    fun toFolderName(fullPath: String): String {
        val trimmed = fullPath.trim().trim('/')
        return trimmed.ifBlank { "Default" }
    }

    private fun sanitizeSegment(raw: String): String {
        return raw.replace(Regex("[/\\\\:*?\"<>|\\u0000-\\u001F]"), "_").trim().take(48)
    }

    private fun inferVirtualKind(fullPath: String): String = when (fullPath) {
        VaultDirectoryEntity.ROOT_PATH -> VaultDirectoryEntity.KIND_ROOT
        "/Far-Gallery", "/Far Gallery" -> VaultDirectoryEntity.KIND_FAR_GALLERY
        "/Downloads" -> VaultDirectoryEntity.KIND_DOWNLOADS
        "/Documents" -> VaultDirectoryEntity.KIND_DOCUMENTS
        "/Shared" -> VaultDirectoryEntity.KIND_SHARED
        "/Camera" -> VaultDirectoryEntity.KIND_CAMERA
        "/Scans" -> VaultDirectoryEntity.KIND_SCANS
        "/Browser" -> VaultDirectoryEntity.KIND_BROWSER
        else -> ""
    }

    companion object {
        fun computeDirectoryStats(
            dirs: List<VaultDirectoryEntity>,
            activeMedia: List<VaultMediaItem>
        ): Map<Long, DirectoryStats> {
            val byParent = dirs.groupBy { it.parentId }
            val mediaByDir = activeMedia.groupBy { it.directoryId ?: VaultDirectoryEntity.ROOT_ID }
            val result = mutableMapOf<Long, DirectoryStats>()

            fun compute(dirId: Long): DirectoryStats {
                result[dirId]?.let { return it }
                val direct = mediaByDir[dirId].orEmpty()
                val directBytes = direct.sumOf { it.fileSizeBytes }
                val children = byParent[dirId].orEmpty()
                var recCount = direct.size
                var recBytes = directBytes
                for (child in children) {
                    val cStats = compute(child.id)
                    recCount += cStats.recursiveItemCount
                    recBytes += cStats.recursiveBytes
                }
                val stats = DirectoryStats(
                    directoryId = dirId,
                    directItemCount = direct.size,
                    recursiveItemCount = recCount,
                    directBytes = directBytes,
                    recursiveBytes = recBytes,
                    childDirCount = children.size
                )
                result[dirId] = stats
                return stats
            }

            for (dir in dirs) {
                compute(dir.id)
            }
            return result
        }
    }
}
