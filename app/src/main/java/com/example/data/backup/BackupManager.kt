package com.example.data.backup

import android.content.ContentResolver
import android.net.Uri
import com.example.core.AppError
import com.example.core.DiagLog
import com.example.core.Outcome
import com.example.core.runOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

data class BackupData(
    val version: Int = 1,
    val createdAt: Long = System.currentTimeMillis(),
    val favorites: List<String> = emptyList(),
    val folders: List<String> = emptyList(),
    val playbackPositions: List<PlaybackPositionRecord> = emptyList(),
    val settings: Map<String, Any> = emptyMap()
)

data class PlaybackPositionRecord(
    val id: Long,
    val positionMs: Long,
    val durationMs: Long
)

data class ImportSummary(
    val favoriteCount: Int,
    val folderCount: Int,
    val playbackRecordCount: Int,
    val settingsCount: Int
)

/**
 * BackupManager conforming to Master Spec 04 §X-F & Spec 05 §F0.
 * Exports and imports vault library metadata (favorites, folders, resume points, and non-sensitive settings).
 * Encoded as GZIP JSON using Android's built-in org.json without external serialization libraries.
 * Strictly avoids media files, passwords, PINs, salts, or encryption secrets.
 */
class BackupManager(
    private val resolver: ContentResolver
) {

    suspend fun exportBackup(dest: Uri, data: BackupData): Outcome<Unit> = withContext(Dispatchers.IO) {
        runOutcome({ AppError.Storage(false, "Couldn't save the backup") }) {
            val root = JSONObject().apply {
                put("version", 1)
                put("createdAt", data.createdAt)

                val favsArray = JSONArray()
                data.favorites.forEach { favsArray.put(it) }
                put("favorites", favsArray)

                val foldersArray = JSONArray()
                data.folders.forEach { foldersArray.put(it) }
                put("folders", foldersArray)

                val playArray = JSONArray()
                data.playbackPositions.forEach { pos ->
                    val obj = JSONObject().apply {
                        put("id", pos.id)
                        put("pos", pos.positionMs)
                        put("dur", pos.durationMs)
                    }
                    playArray.put(obj)
                }
                put("playbackPositions", playArray)

                val settingsObj = JSONObject()
                // Defensive filter: never allow security, pin, hash, or salt keys into the backup
                data.settings.forEach { (k, v) ->
                    val lower = k.lowercase()
                    if (!lower.contains("pin") && !lower.contains("hash") && !lower.contains("salt") && !lower.contains("secret")) {
                        settingsObj.put(k, v)
                    }
                }
                put("settings", settingsObj)
            }

            val jsonBytes = root.toString().toByteArray(Charsets.UTF_8)
            resolver.openOutputStream(dest, "wt")?.use { rawOut ->
                GZIPOutputStream(rawOut).use { gzipOut ->
                    gzipOut.write(jsonBytes)
                }
            } ?: error("Failed to open output stream for destination: $dest")

            DiagLog.i("backup", "Exported backup with ${data.favorites.size} favs, ${data.folders.size} folders")
        }
    }

    suspend fun importBackup(src: Uri): Outcome<BackupData> = withContext(Dispatchers.IO) {
        runOutcome({ AppError.Unknown("This isn't a valid backup file") }) {
            val rawBytes = resolver.openInputStream(src)?.use { rawIn ->
                GZIPInputStream(rawIn).use { gzipIn ->
                    gzipIn.readBytes()
                }
            } ?: error("Failed to open input stream for backup: $src")

            val jsonString = rawBytes.decodeToString()
            val root = JSONObject(jsonString)

            val version = root.optInt("version", 1)
            require(version == 1) { "Unsupported backup version: $version" }

            val createdAt = root.optLong("createdAt", System.currentTimeMillis())

            val favorites = mutableListOf<String>()
            val favsArray = root.optJSONArray("favorites")
            if (favsArray != null) {
                for (i in 0 until favsArray.length()) {
                    favorites.add(favsArray.getString(i))
                }
            }

            val folders = mutableListOf<String>()
            val foldersArray = root.optJSONArray("folders")
            if (foldersArray != null) {
                for (i in 0 until foldersArray.length()) {
                    folders.add(foldersArray.getString(i))
                }
            }

            val playbackPositions = mutableListOf<PlaybackPositionRecord>()
            val playArray = root.optJSONArray("playbackPositions")
            if (playArray != null) {
                for (i in 0 until playArray.length()) {
                    val item = playArray.getJSONObject(i)
                    playbackPositions.add(
                        PlaybackPositionRecord(
                            id = item.getLong("id"),
                            positionMs = item.getLong("pos"),
                            durationMs = item.optLong("dur", 0L)
                        )
                    )
                }
            }

            val settings = mutableMapOf<String, Any>()
            val settingsObj = root.optJSONObject("settings")
            if (settingsObj != null) {
                val keys = settingsObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val lower = k.lowercase()
                    if (!lower.contains("pin") && !lower.contains("hash") && !lower.contains("salt") && !lower.contains("secret")) {
                        settings.put(k, settingsObj.get(k))
                    }
                }
            }

            val parsed = BackupData(
                version = version,
                createdAt = createdAt,
                favorites = favorites,
                folders = folders,
                playbackPositions = playbackPositions,
                settings = settings
            )

            DiagLog.i("backup", "Imported backup created at $createdAt with ${favorites.size} favs")
            parsed
        }
    }
}
