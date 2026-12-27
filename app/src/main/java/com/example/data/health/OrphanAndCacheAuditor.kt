package com.example.data.health

import java.io.File

data class OrphanAndCacheAuditResult(
    val staleTempFileCount: Int,
    val staleTempBytes: Long,
    val orphanBlobCount: Int,
    val orphanBlobBytes: Long,
    val staleTempNames: List<String>,
    val orphanBlobNames: List<String>
) {
    val hasFindings: Boolean get() = staleTempFileCount > 0 || orphanBlobCount > 0
}

/**
 * Pure non-destructive auditor reporting stale scratch/cache files and unreferenced
 * vault blobs. Never deletes or modifies any file on disk.
 */
object OrphanAndCacheAuditor {
    private val TEMP_PREFIXES = listOf("vbk3_dryrun_", "share_", "tmp_", "export_", "backup_")
    private val TEMP_EXTENSIONS = listOf(".tmp", ".zip", ".part", ".partial")

    fun inspect(
        cacheDir: File?,
        vaultDir: File?,
        referencedBlobNames: Set<String>
    ): OrphanAndCacheAuditResult {
        val tempFiles = cacheDir?.takeIf { it.exists() && it.isDirectory }
            ?.walkTopDown()
            ?.filter { file ->
                if (!file.isFile) return@filter false
                val lower = file.name.lowercase()
                TEMP_PREFIXES.any { lower.startsWith(it) } ||
                    TEMP_EXTENSIONS.any { lower.endsWith(it) }
            }
            ?.toList()
            .orEmpty()

        val orphanBlobs = vaultDir?.takeIf { it.exists() && it.isDirectory }
            ?.listFiles()
            ?.filter { file -> file.isFile && file.name !in referencedBlobNames }
            .orEmpty()

        return OrphanAndCacheAuditResult(
            staleTempFileCount = tempFiles.size,
            staleTempBytes = tempFiles.sumOf { it.length() },
            orphanBlobCount = orphanBlobs.size,
            orphanBlobBytes = orphanBlobs.sumOf { it.length() },
            staleTempNames = tempFiles.map { it.name }.sorted(),
            orphanBlobNames = orphanBlobs.map { it.name }.sorted()
        )
    }
}
