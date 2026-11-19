package com.example.security

import android.content.Context
import android.media.ExifInterface
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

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

    suspend fun inspectExif(context: Context, uri: Uri): ExifSummary = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                val latLong = FloatArray(2)
                val hasGps = exif.getLatLong(latLong)
                val make = exif.getAttribute(ExifInterface.TAG_MAKE)
                val model = exif.getAttribute(ExifInterface.TAG_MODEL)
                val makeModel = listOfNotNull(make, model).joinToString(" ").ifBlank { null }
                val dt = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
                val soft = exif.getAttribute(ExifInterface.TAG_SOFTWARE)

                ExifSummary(
                    hasGps = hasGps,
                    latitude = if (hasGps) latLong[0].toDouble() else null,
                    longitude = if (hasGps) latLong[1].toDouble() else null,
                    cameraMakeModel = makeModel,
                    dateTime = dt,
                    software = soft
                )
            } ?: ExifSummary(false, null, null, null, null, null)
        } catch (e: Exception) {
            ExifSummary(false, null, null, null, null, null)
        }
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
}
