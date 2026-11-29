package com.example.data.backup

import org.json.JSONArray
import org.json.JSONObject

internal object BackupJsonSerializer {

    fun serialize(data: BackupData): String {
        val root = JSONObject().apply {
            put("version", data.version)
            put("createdAt", data.createdAt)

            put("favorites", JSONArray().apply { data.favorites.forEach { put(it) } })
            put("folders", JSONArray().apply { data.folders.forEach { put(it) } })

            put("playbackPositions", JSONArray().apply {
                data.playbackPositions.forEach { pos ->
                    put(JSONObject().apply {
                        put("id", pos.id)
                        put("pos", pos.positionMs)
                        put("dur", pos.durationMs)
                    })
                }
            })

            put("settings", JSONObject().apply {
                data.settings.forEach { (k, v) ->
                    val lower = k.lowercase()
                    if (!lower.contains("pin") && !lower.contains("hash") && !lower.contains("salt") && !lower.contains("secret")) {
                        put(k, v)
                    }
                }
            })

            if (data.walletRecords.isNotEmpty()) {
                put("walletRecords", JSONArray().apply {
                    data.walletRecords.forEach { w ->
                        put(JSONObject().apply {
                            put("title", w.title)
                            put("category", w.category)
                            put("usernameOrHint", w.usernameOrHint)
                            put("primarySecret", w.primarySecret)
                            put("secondarySecret", w.secondarySecret)
                            put("expiryOrMeta", w.expiryOrMeta)
                            put("websiteOrIssuer", w.websiteOrIssuer)
                            put("notes", w.notes)
                            put("totpSecret", w.totpSecret)
                            put("isFavorite", w.isFavorite)
                        })
                    }
                })
            }

            if (data.browserBookmarks.isNotEmpty()) {
                put("browserBookmarks", JSONArray().apply {
                    data.browserBookmarks.forEach { b ->
                        put(JSONObject().apply {
                            put("title", b.title)
                            put("url", b.url)
                        })
                    }
                })
            }

            if (data.mediaRecords.isNotEmpty()) {
                put("mediaRecords", JSONArray().apply {
                    data.mediaRecords.forEach { m ->
                        put(JSONObject().apply {
                            put("archiveEntryPath", m.archiveEntryPath)
                            put("fileName", m.fileName)
                            put("mimeType", m.mimeType)
                            put("mediaType", m.mediaType)
                            put("fileSizeBytes", m.fileSizeBytes)
                            put("durationMs", m.durationMs)
                            put("dateAdded", m.dateAdded)
                            put("width", m.width)
                            put("height", m.height)
                            put("isFavorite", m.isFavorite)
                            put("folderName", m.folderName)
                            put("tagsCsv", m.tagsCsv)
                            put("originalDirectory", m.originalDirectory)
                            if (m.notePlaintext.isNotEmpty()) put("notePlaintext", m.notePlaintext)
                        })
                    }
                })
            }

            if (!data.miniAppStateJson.isNullOrBlank()) {
                put("miniAppStateJson", data.miniAppStateJson)
            }
        }
        return root.toString()
    }

    fun deserialize(jsonString: String): BackupData {
        val root = JSONObject(jsonString)
        val version = root.optInt("version", 1)
        require(version in 1..3) { "Unsupported backup version: $version" }
        val createdAt = root.optLong("createdAt", System.currentTimeMillis())

        val favorites = mutableListOf<String>()
        root.optJSONArray("favorites")?.let { arr ->
            for (i in 0 until arr.length()) favorites.add(arr.getString(i))
        }

        val folders = mutableListOf<String>()
        root.optJSONArray("folders")?.let { arr ->
            for (i in 0 until arr.length()) folders.add(arr.getString(i))
        }

        val playbackPositions = mutableListOf<PlaybackPositionRecord>()
        root.optJSONArray("playbackPositions")?.let { arr ->
            for (i in 0 until arr.length()) {
                val item = arr.getJSONObject(i)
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
        root.optJSONObject("settings")?.let { settingsObj ->
            val keys = settingsObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val lower = k.lowercase()
                if (!lower.contains("pin") && !lower.contains("hash") && !lower.contains("salt") && !lower.contains("secret")) {
                    settings[k] = settingsObj.get(k)
                }
            }
        }

        val walletRecords = mutableListOf<BackupWalletRecord>()
        root.optJSONArray("walletRecords")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                walletRecords.add(
                    BackupWalletRecord(
                        title = obj.optString("title", ""),
                        category = obj.optString("category", "LOGIN"),
                        usernameOrHint = obj.optString("usernameOrHint", ""),
                        primarySecret = obj.optString("primarySecret", ""),
                        secondarySecret = obj.optString("secondarySecret", ""),
                        expiryOrMeta = obj.optString("expiryOrMeta", ""),
                        websiteOrIssuer = obj.optString("websiteOrIssuer", ""),
                        notes = obj.optString("notes", ""),
                        totpSecret = obj.optString("totpSecret", ""),
                        isFavorite = obj.optBoolean("isFavorite", false)
                    )
                )
            }
        }

        val browserBookmarks = mutableListOf<BackupBookmarkRecord>()
        root.optJSONArray("browserBookmarks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                browserBookmarks.add(
                    BackupBookmarkRecord(
                        title = obj.optString("title", ""),
                        url = obj.optString("url", "")
                    )
                )
            }
        }

        val mediaRecords = mutableListOf<BackupMediaRecord>()
        root.optJSONArray("mediaRecords")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                mediaRecords.add(
                    BackupMediaRecord(
                        archiveEntryPath = obj.optString("archiveEntryPath", ""),
                        fileName = obj.optString("fileName", "restored_item"),
                        mimeType = obj.optString("mimeType", "application/octet-stream"),
                        mediaType = obj.optString("mediaType", "OTHER"),
                        fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
                        durationMs = obj.optLong("durationMs", 0L),
                        dateAdded = obj.optLong("dateAdded", System.currentTimeMillis()),
                        width = obj.optInt("width", 0),
                        height = obj.optInt("height", 0),
                        isFavorite = obj.optBoolean("isFavorite", false),
                        folderName = obj.optString("folderName", "Default"),
                        tagsCsv = obj.optString("tagsCsv", ""),
                        originalDirectory = obj.optString("originalDirectory", "Restored Backup"),
                        notePlaintext = obj.optString("notePlaintext", "")
                    )
                )
            }
        }

        val miniAppState = root.optString("miniAppStateJson", "").ifBlank { null }

        return BackupData(
            version = version,
            createdAt = createdAt,
            favorites = favorites,
            folders = folders,
            playbackPositions = playbackPositions,
            settings = settings,
            walletRecords = walletRecords,
            browserBookmarks = browserBookmarks,
            mediaRecords = mediaRecords,
            miniAppStateJson = miniAppState
        )
    }
}
