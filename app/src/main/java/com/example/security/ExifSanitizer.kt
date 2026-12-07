package com.example.security

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream

data class ExifSummary(
    val hasGps: Boolean,
    val latitude: Double?,
    val longitude: Double?,
    val cameraMakeModel: String?,
    val dateTime: String?,
    val software: String?
)

/**
 * EXIF Privacy Scrubber.
 * Strips sensitive embedded geolocation coordinates (GPS latitude, longitude, altitude),
 * camera make/model serials, and device timestamps from photos before storage or external sharing.
 */
object ExifSanitizer {

    private val SENSITIVE_TAGS = listOf(
        ExifInterface.TAG_GPS_LATITUDE,
        ExifInterface.TAG_GPS_LONGITUDE,
        ExifInterface.TAG_GPS_LATITUDE_REF,
        ExifInterface.TAG_GPS_LONGITUDE_REF,
        ExifInterface.TAG_GPS_ALTITUDE,
        ExifInterface.TAG_GPS_ALTITUDE_REF,
        ExifInterface.TAG_GPS_TIMESTAMP,
        ExifInterface.TAG_GPS_DATESTAMP,
        ExifInterface.TAG_GPS_PROCESSING_METHOD,
        ExifInterface.TAG_MAKE,
        ExifInterface.TAG_MODEL,
        ExifInterface.TAG_SOFTWARE,
        ExifInterface.TAG_DATETIME,
        ExifInterface.TAG_DATETIME_ORIGINAL,
        ExifInterface.TAG_DATETIME_DIGITIZED,
        ExifInterface.TAG_SUBSEC_TIME
    )

    fun parseExifStream(stream: InputStream): ExifSummary {
        return try {
            val exif = ExifInterface(stream)
            val latLong = FloatArray(2)
            val hasGps = exif.getLatLong(latLong)
            val make = exif.getAttribute(ExifInterface.TAG_MAKE)?.trim()
            val model = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim()
            val makeModel = listOfNotNull(make, model)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(" ")
                .ifBlank { null }
            val dt = (exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME))?.trim()?.ifBlank { null }
            val soft = exif.getAttribute(ExifInterface.TAG_SOFTWARE)?.trim()?.ifBlank { null }

            ExifSummary(
                hasGps = hasGps,
                latitude = if (hasGps) latLong[0].toDouble() else null,
                longitude = if (hasGps) latLong[1].toDouble() else null,
                cameraMakeModel = makeModel,
                dateTime = dt,
                software = soft
            )
        } catch (_: Exception) {
            ExifSummary(false, null, null, null, null, null)
        }
    }

    fun inspectBytes(bytes: ByteArray): ExifSummary {
        return ByteArrayInputStream(bytes).use { parseExifStream(it) }
    }

    suspend fun inspectExif(context: Context, uri: Uri): ExifSummary = withContext(Dispatchers.IO) {
        try {
            if (uri.scheme == "file") {
                val file = uri.path?.let { File(it) }
                if (file != null && file.exists()) {
                    return@withContext FileInputStream(file).use { parseExifStream(it) }
                }
            }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                parseExifStream(stream)
            } ?: ExifSummary(false, null, null, null, null, null)
        } catch (_: Exception) {
            ExifSummary(false, null, null, null, null, null)
        }
    }

    suspend fun inspectVaultPhoto(context: Context, uriString: String): ExifSummary = withContext(Dispatchers.IO) {
        if (VaultBlobUri.isVaultBlob(uriString)) {
            val blobFile = VaultBlobUri.resolveFile(context, uriString)
                ?: return@withContext ExifSummary(false, null, null, null, null, null)
            if (!blobFile.exists()) return@withContext ExifSummary(false, null, null, null, null, null)
            return@withContext runCatching {
                val bytes = MasterVaultCipher.decryptToBytes(blobFile)
                inspectBytes(bytes)
            }.getOrElse { ExifSummary(false, null, null, null, null, null) }
        }
        inspectExif(context, Uri.parse(uriString))
    }

    suspend fun sanitizePhotoFile(file: File): Boolean = withContext(Dispatchers.IO) {
        try {
            val exif = ExifInterface(file.absolutePath)
            for (tag in SENSITIVE_TAGS) {
                exif.setAttribute(tag, null)
            }
            exif.saveAttributes()
            true
        } catch (e: Exception) {
            false
        }
    }

    suspend fun createSanitizedCopy(
        context: Context,
        sourceUri: Uri,
        targetFolder: DocumentFile,
        newFileName: String
    ): DocumentFile? = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "sanitizing_${System.currentTimeMillis()}.tmp")
        try {
            // Copy source to local temp
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(tempFile).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            // Scrub EXIF tags on temp file
            val exif = ExifInterface(tempFile.absolutePath)
            for (tag in SENSITIVE_TAGS) {
                exif.setAttribute(tag, null)
            }
            exif.saveAttributes()

            // Write back to target DocumentFile in vault
            val newDoc = targetFolder.createFile("image/jpeg", newFileName) ?: return@withContext null
            context.contentResolver.openOutputStream(newDoc.uri)?.use { out ->
                FileInputStream(tempFile).use { input ->
                    input.copyTo(out)
                }
            }
            newDoc
        } catch (e: Exception) {
            null
        } finally {
            if (tempFile.exists()) tempFile.delete()
        }
    }

    fun readOrientation(bytes: ByteArray): Int {
        return runCatching {
            ByteArrayInputStream(bytes).use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
    }

    fun decodeBytesWithExif(
        bytes: ByteArray,
        sampleSize: Int = 1,
        preferredConfig: Bitmap.Config = Bitmap.Config.ARGB_8888
    ): Bitmap? {
        if (bytes.isEmpty()) return null
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize.coerceAtLeast(1)
            inPreferredConfig = preferredConfig
        }
        val raw = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return null
        val orientation = readOrientation(bytes)
        return applyExifOrientation(raw, orientation)
    }

    fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        return try {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated != bitmap) bitmap.recycle()
            rotated
        } catch (_: OutOfMemoryError) {
            bitmap
        }
    }

    /**
     * Pure in-memory JPEG privacy scrubber. Strips APP1 (EXIF/GPS/XMP), APP13 (IPTC),
     * and COM segments without ever writing plaintext bytes to disk or cacheDir.
     * Preserves non-default EXIF orientation using a minimal 36-byte orientation-only APP1 header.
     */
    fun sanitizeJpegBytesInMemory(jpegBytes: ByteArray): ByteArray {
        if (jpegBytes.size < 4 ||
            jpegBytes[0] != 0xFF.toByte() ||
            jpegBytes[1] != 0xD8.toByte()
        ) {
            return jpegBytes
        }

        val orientation = readOrientation(jpegBytes)
        val out = java.io.ByteArrayOutputStream(jpegBytes.size)
        // Emit SOI
        out.write(0xFF)
        out.write(0xD8)

        var pos = 2
        // Keep APP0 JFIF first if present immediately after SOI so standard JFIF framing stays intact
        if (pos + 4 <= jpegBytes.size &&
            jpegBytes[pos] == 0xFF.toByte() &&
            jpegBytes[pos + 1] == 0xE0.toByte()
        ) {
            val len = ((jpegBytes[pos + 2].toInt() and 0xFF) shl 8) or (jpegBytes[pos + 3].toInt() and 0xFF)
            if (len >= 2 && pos + 2 + len <= jpegBytes.size) {
                out.write(jpegBytes, pos, 2 + len)
                pos += 2 + len
            }
        }

        // Preserve non-default orientation with a zero-PII 36-byte TIFF APP1 segment
        if (orientation in 2..8) {
            out.write(buildOrientationOnlyApp1Segment(orientation))
        }

        while (pos < jpegBytes.size) {
            // Locate 0xFF marker prefix
            if (jpegBytes[pos] != 0xFF.toByte()) {
                out.write(jpegBytes, pos, jpegBytes.size - pos)
                break
            }
            var markerPos = pos
            while (markerPos < jpegBytes.size && jpegBytes[markerPos] == 0xFF.toByte()) {
                markerPos++
            }
            if (markerPos >= jpegBytes.size) {
                out.write(jpegBytes, pos, jpegBytes.size - pos)
                break
            }
            val marker = jpegBytes[markerPos].toInt() and 0xFF
            // SOS (0xDA) or EOI (0xD9): copy remainder of scan/stream verbatim
            if (marker == 0xDA || marker == 0xD9) {
                out.write(jpegBytes, pos, jpegBytes.size - pos)
                break
            }
            // Standalone markers with no 2-byte length field
            if (marker == 0x00 || marker == 0x01 || marker in 0xD0..0xD7 || marker == 0xD8) {
                out.write(jpegBytes, pos, (markerPos + 1) - pos)
                pos = markerPos + 1
                continue
            }
            if (markerPos + 2 >= jpegBytes.size) {
                out.write(jpegBytes, pos, jpegBytes.size - pos)
                break
            }
            val segLen = ((jpegBytes[markerPos + 1].toInt() and 0xFF) shl 8) or
                (jpegBytes[markerPos + 2].toInt() and 0xFF)
            val totalSegEnd = markerPos + 1 + segLen
            if (segLen < 2 || totalSegEnd > jpegBytes.size) {
                out.write(jpegBytes, pos, jpegBytes.size - pos)
                break
            }

            val isSensitiveMetadataSegment = marker == 0xE1 || marker == 0xED || marker == 0xFE
            if (!isSensitiveMetadataSegment) {
                out.write(jpegBytes, pos, totalSegEnd - pos)
            }
            pos = totalSegEnd
        }

        return out.toByteArray()
    }

    private fun buildOrientationOnlyApp1Segment(orientation: Int): ByteArray = byteArrayOf(
        0xFF.toByte(), 0xE1.toByte(),
        0x00, 0x22,
        'E'.code.toByte(), 'x'.code.toByte(), 'i'.code.toByte(), 'f'.code.toByte(), 0x00, 0x00,
        'M'.code.toByte(), 'M'.code.toByte(), 0x00, 0x2A,
        0x00, 0x00, 0x00, 0x08,
        0x00, 0x01,
        0x01, 0x12,
        0x00, 0x03,
        0x00, 0x00, 0x00, 0x01,
        0x00, orientation.toByte(), 0x00, 0x00,
        0x00, 0x00, 0x00, 0x00
    )

    fun readImageBounds(bytes: ByteArray): Pair<Int, Int> {
        if (bytes.isEmpty()) return 0 to 0
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            bounds.outWidth.coerceAtLeast(0) to bounds.outHeight.coerceAtLeast(0)
        }.getOrDefault(0 to 0)
    }
}
