package com.example.ui.screens.pdf

import android.content.Context
import android.content.Intent
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import com.example.core.DiagLog
import com.example.data.model.VaultMediaItem
import com.example.security.EphemeralShareBridge
import com.example.security.MasterVaultCipher
import com.example.security.SecureTempFiles
import com.example.security.VaultBlobUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Result of attempting to open a PDF document for in-app viewing.
 */
sealed interface PdfOpenResult {
    data class Ready(val controller: SerializedPdfController) : PdfOpenResult
    data class Failed(val message: String) : PdfOpenResult
}

/**
 * Opens an encrypted vault PDF (preferring anonymous RAM-backed `memfd_create` on API 30+,
 * falling back to a shredded cache file torn down when [SerializedPdfController.closeAsync] runs)
 * or a standard content URI into a thread-safe [SerializedPdfController].
 */
suspend fun openSerializedPdfController(
    context: Context,
    item: VaultMediaItem
): PdfOpenResult = withContext(Dispatchers.IO) {
    val uriStr = item.uriString
    if (uriStr.isBlank()) {
        return@withContext PdfOpenResult.Failed("No document selected")
    }
    try {
        val opened = if (VaultBlobUri.isVaultBlob(uriStr)) {
            val blobFile = VaultBlobUri.resolveFile(context, uriStr)
            if (blobFile != null && blobFile.exists()) {
                val plainBytes = MasterVaultCipher.decryptToBytes(blobFile)
                try {
                    SecureTempFiles.openPdfDescriptorFromBytes(context.cacheDir, plainBytes)
                } finally {
                    plainBytes.fill(0)
                }
            } else {
                null
            }
        } else {
            val uri = Uri.parse(uriStr)
            context.contentResolver.openFileDescriptor(uri, "r")?.let { it to null }
        }

        if (opened == null) {
            DiagLog.w("PdfViewer", "Null file descriptor id=${item.id}")
            return@withContext PdfOpenResult.Failed("Unable to open document file descriptor")
        }

        val (descriptor, fallbackFile) = opened
        val renderer = try {
            PdfRenderer(descriptor)
        } catch (t: Throwable) {
            runCatching { descriptor.close() }
            SecureTempFiles.shredAndDelete(fallbackFile)
            throw t
        }
        PdfOpenResult.Ready(SerializedPdfController(descriptor, renderer, fallbackFile))
    } catch (e: Exception) {
        DiagLog.e("PdfViewer", "Failed opening PDF id=${item.id}", e)
        PdfOpenResult.Failed(
            "Failed to load PDF: ${e.localizedMessage ?: "File may be encrypted or corrupted"}"
        )
    }
}

/**
 * Prepares an ephemeral share intent for a vault PDF and invokes [onMessage] on failure.
 */
suspend fun shareVaultPdfDocument(
    context: Context,
    item: VaultMediaItem,
    onMessage: (String) -> Unit
) {
    val shareUri = withContext(Dispatchers.IO) {
        EphemeralShareBridge.prepareShareUri(context, item)
    }
    if (shareUri != null) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType.ifBlank { "application/pdf" }
            putExtra(Intent.EXTRA_STREAM, shareUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share Document"))
        }.onFailure {
            onMessage("No compatible app found to share PDF")
        }
    } else {
        onMessage("Unable to prepare document for sharing")
    }
}
