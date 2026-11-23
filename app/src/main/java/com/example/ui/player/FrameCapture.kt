package com.example.ui.player

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.core.AppError
import com.example.core.Outcome
import com.example.core.runOutcome
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * FrameCapture conforming to Master Spec 04 §X-R.
 * Extracts keyframe-accurate JPEG snapshots from local or AES-256 encrypted vblob:// videos
 * and saves to the app-private captures directory.
 */
class FrameCapture(
    private val context: Context,
    private val captureDir: File = File(context.filesDir, "captures")
) {
    suspend fun capture(videoUri: Uri, positionMs: Long): Outcome<File> = withContext(Dispatchers.IO) {
        runOutcome({ AppError.Media(false, "Couldn't capture this frame") }) {
            val retriever = MediaMetadataRetriever()
            try {
                val uriStr = videoUri.toString()
                if (VaultBlobUri.isVaultBlob(uriStr)) {
                    val file = VaultBlobUri.resolveFile(context, uriStr)
                        ?: error("Missing encrypted video blob")
                    retriever.setDataSource(MasterVaultCipher.createMediaDataSource(file))
                } else {
                    retriever.setDataSource(context, videoUri)
                }
                val bmp = retriever.getFrameAtTime(
                    positionMs * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                ) ?: error("Failed to extract frame at $positionMs ms")

                if (!captureDir.exists()) {
                    captureDir.mkdirs()
                }

                val outFile = File(captureDir, "capture_${System.currentTimeMillis()}.jpg")
                outFile.outputStream().use { outStream ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, outStream)
                }
                bmp.recycle()
                outFile
            } finally {
                runCatching { retriever.release() }
            }
        }
    }
}
