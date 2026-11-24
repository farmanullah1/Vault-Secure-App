package com.example.security

import android.app.PendingIntent
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.example.data.model.VaultMediaItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class SourceCleanupCandidate(
    val item: VaultMediaItem,
    val originalUri: Uri,
    val verifiedEncrypted: Boolean,
    val isMediaStoreUri: Boolean
)

/**
 * Verifies encrypted internal vblob:// header integrity before allowing users to
 * safely remove original unencrypted source copies using zero-permission SAF deletion
 * or Android 11+ MediaStore.createDeleteRequest system confirmation.
 */
object VerifiedSourceCleaner {

    suspend fun findCleanableSources(
        context: Context,
        items: List<VaultMediaItem>
    ): List<SourceCleanupCandidate> = withContext(Dispatchers.IO) {
        val out = mutableListOf<SourceCleanupCandidate>()
        for (item in items) {
            if (!item.isEncryptedInternal || !VaultBlobUri.isVaultBlob(item.uriString)) continue
            val origStr = item.originalPathOrUri.trim()
            if (origStr.isBlank() || VaultBlobUri.isVaultBlob(origStr) || origStr.startsWith("note://")) continue
            val origUri = runCatching { Uri.parse(origStr) }.getOrNull() ?: continue
            if (origUri.scheme != "content") continue

            val blobFile = VaultBlobUri.resolveFile(context, item.uriString) ?: continue
            val header = MasterVaultCipher.readHeader(blobFile) ?: continue
            if (!blobFile.exists() || header.plaintextLength <= 0L) continue

            val stillExists = runCatching {
                context.contentResolver.openAssetFileDescriptor(origUri, "r")?.use { true } ?: false
            }.getOrDefault(false)
            if (!stillExists) continue

            val isMediaStore = origUri.authority?.contains("media", ignoreCase = true) == true
            out.add(
                SourceCleanupCandidate(
                    item = item,
                    originalUri = origUri,
                    verifiedEncrypted = true,
                    isMediaStoreUri = isMediaStore
                )
            )
        }
        out
    }

    /**
     * Deletes document-provider URIs silently if granted via SAF, and returns any MediaStore URIs
     * that require system confirmation via MediaStore.createDeleteRequest (API 30+).
     */
    suspend fun deleteDirectSafAndCollectMediaStoreUris(
        context: Context,
        candidates: List<SourceCleanupCandidate>
    ): Pair<List<Long>, List<Uri>> = withContext(Dispatchers.IO) {
        val clearedItemIds = mutableListOf<Long>()
        val needsSystemConfirm = mutableListOf<Uri>()

        for (candidate in candidates) {
            if (!candidate.verifiedEncrypted) continue
            if (candidate.isMediaStoreUri && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                needsSystemConfirm.add(candidate.originalUri)
            } else {
                val deleted = runCatching {
                    DocumentsContract.deleteDocument(context.contentResolver, candidate.originalUri)
                }.getOrDefault(false) || runCatching {
                    DocumentFile.fromSingleUri(context, candidate.originalUri)?.delete() == true
                }.getOrDefault(false)

                if (deleted) {
                    clearedItemIds.add(candidate.item.id)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && candidate.isMediaStoreUri) {
                    needsSystemConfirm.add(candidate.originalUri)
                }
            }
        }
        clearedItemIds to needsSystemConfirm
    }

    fun buildMediaStoreDeletePendingIntent(context: Context, uris: List<Uri>): PendingIntent? {
        if (uris.isEmpty() || Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return runCatching {
            MediaStore.createDeleteRequest(context.contentResolver, uris)
        }.getOrNull()
    }
}
