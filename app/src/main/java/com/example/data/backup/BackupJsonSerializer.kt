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
                            if (m.directoryPath.isNotEmpty()) put("directoryPath", m.directoryPath)
                            if (!m.contentSha256.isNullOrBlank()) put("contentSha256", m.contentSha256)
                        })
                    }
                })
            }

            if (data.vaultDirectories.isNotEmpty()) {
                put("vaultDirectories", JSONArray().apply {
                    data.vaultDirectories.forEach { d ->
                        put(JSONObject().apply {
                            put("fullPath", d.fullPath)
                            put("name", d.name)
                            put("parentFullPath", d.parentFullPath)
                            put("isHidden", d.isHidden)
                            put("isSystemVirtual", d.isSystemVirtual)
                            put("virtualKind", d.virtualKind)
                            put("isPinned", d.isPinned)
                            put("isFavorite", d.isFavorite)
                        })
                    }
                })
            }

            if (data.albumMetadata.isNotEmpty()) {
                put("albumMetadata", JSONArray().apply {
                    data.albumMetadata.forEach { a ->
                        put(JSONObject().apply {
                            put("folderName", a.folderName)
                            put("parentFolderName", a.parentFolderName)
                            put("iconKey", a.iconKey)
                            put("accentHex", a.accentHex)
                            put("isPinned", a.isPinned)
                            put("description", a.description)
                            put("isHiddenInMainGallery", a.isHiddenInMainGallery)
                            put("sortOrder", a.sortOrder)
                        })
                    }
                })
            }

            if (data.mediaAlbumRefs.isNotEmpty()) {
                put("mediaAlbumRefs", JSONArray().apply {
                    data.mediaAlbumRefs.forEach { r ->
                        put(JSONObject().apply {
                            put("mediaFileName", r.mediaFileName)
                            put("mediaSizeBytes", r.mediaSizeBytes)
                            put("albumFolderName", r.albumFolderName)
                            put("addedAt", r.addedAt)
                        })
                    }
                })
            }

            if (data.farGalleryConnections.isNotEmpty()) {
                put("farGalleryConnections", JSONArray().apply {
                    data.farGalleryConnections.forEach { c ->
                        put(JSONObject().apply {
                            put("displayName", c.displayName)
                            put("connectionMethod", c.connectionMethod)
                            put("targetAlbumName", c.targetAlbumName)
                            put("targetDirectoryPath", c.targetDirectoryPath)
                            put("status", c.status)
                            put("autoImportPhotos", c.autoImportPhotos)
                            put("autoImportVideos", c.autoImportVideos)
                            put("autoImportAudio", c.autoImportAudio)
                            put("autoImportDocuments", c.autoImportDocuments)
                            put("skipDuplicates", c.skipDuplicates)
                            put("preserveFilenames", c.preserveFilenames)
                            put("preserveMetadata", c.preserveMetadata)
                            put("requireAuthBeforeProcessing", c.requireAuthBeforeProcessing)
                            put("notifyOnSyncResult", c.notifyOnSyncResult)
                            put("manualOnly", c.manualOnly)
                            put("syncOnWifiOnly", c.syncOnWifiOnly)
                            put("syncWhileChargingOnly", c.syncWhileChargingOnly)
                            put("stripExifOnImport", c.stripExifOnImport)
                            put("lastSyncAt", c.lastSyncAt)
                            put("lastSyncedCount", c.lastSyncedCount)
                        })
                    }
                })
            }

            if (data.farGallerySyncItems.isNotEmpty()) {
                put("farGallerySyncItems", JSONArray().apply {
                    data.farGallerySyncItems.forEach { s ->
                        put(JSONObject().apply {
                            put("remoteKey", s.remoteKey)
                            put("fileName", s.fileName)
                            put("fileSizeBytes", s.fileSizeBytes)
                            put("sourceLastModified", s.sourceLastModified)
                            put("contentSha256", s.contentSha256)
                            put("syncState", s.syncState)
                            put("syncedAt", s.syncedAt)
                        })
                    }
                })
            }

            if (data.pdfStates.isNotEmpty()) {
                put("pdfStates", JSONArray().apply {
                    data.pdfStates.forEach { p ->
                        put(JSONObject().apply {
                            put("mediaFileName", p.mediaFileName)
                            put("mediaSizeBytes", p.mediaSizeBytes)
                            put("lastPdfPage", p.lastPdfPage)
                            put("pdfPageCount", p.pdfPageCount)
                            put("bookmarks", JSONArray().apply { p.bookmarks.forEach { put(it) } })
                            put("pageNotes", JSONObject().apply {
                                p.pageNotes.forEach { (page, note) -> put(page.toString(), note) }
                            })
                        })
                    }
                })
            }

            if (data.personalRecords.isNotEmpty()) {
                put("personalRecords", BackupPersonalRecordsSerializer.encode(data.personalRecords))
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
                        notePlaintext = obj.optString("notePlaintext", ""),
                        directoryPath = obj.optString("directoryPath", ""),
                        contentSha256 = obj.optString("contentSha256", "").ifBlank { null }
                    )
                )
            }
        }

        val vaultDirectories = mutableListOf<BackupDirectoryRecord>()
        root.optJSONArray("vaultDirectories")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                vaultDirectories.add(
                    BackupDirectoryRecord(
                        fullPath = obj.optString("fullPath", "/"),
                        name = obj.optString("name", "Directory"),
                        parentFullPath = obj.optString("parentFullPath", "/"),
                        isHidden = obj.optBoolean("isHidden", false),
                        isSystemVirtual = obj.optBoolean("isSystemVirtual", false),
                        virtualKind = obj.optString("virtualKind", ""),
                        isPinned = obj.optBoolean("isPinned", false),
                        isFavorite = obj.optBoolean("isFavorite", false)
                    )
                )
            }
        }

        val albumMetadata = mutableListOf<BackupAlbumMetadataRecord>()
        root.optJSONArray("albumMetadata")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                albumMetadata.add(
                    BackupAlbumMetadataRecord(
                        folderName = obj.optString("folderName", "Default"),
                        parentFolderName = obj.optString("parentFolderName", ""),
                        iconKey = obj.optString("iconKey", "folder"),
                        accentHex = obj.optLong("accentHex", 0xFF10B981L),
                        isPinned = obj.optBoolean("isPinned", false),
                        description = obj.optString("description", ""),
                        isHiddenInMainGallery = obj.optBoolean("isHiddenInMainGallery", false),
                        sortOrder = obj.optInt("sortOrder", 0)
                    )
                )
            }
        }

        val mediaAlbumRefs = mutableListOf<BackupAlbumRefRecord>()
        root.optJSONArray("mediaAlbumRefs")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                mediaAlbumRefs.add(
                    BackupAlbumRefRecord(
                        mediaFileName = obj.optString("mediaFileName", ""),
                        mediaSizeBytes = obj.optLong("mediaSizeBytes", 0L),
                        albumFolderName = obj.optString("albumFolderName", "Default"),
                        addedAt = obj.optLong("addedAt", 0L)
                    )
                )
            }
        }

        val farGalleryConnections = mutableListOf<BackupFarGalleryConnectionRecord>()
        root.optJSONArray("farGalleryConnections")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                farGalleryConnections.add(
                    BackupFarGalleryConnectionRecord(
                        displayName = obj.optString("displayName", "Far Gallery"),
                        connectionMethod = obj.optString("connectionMethod", "SAF_FOLDER"),
                        targetAlbumName = obj.optString("targetAlbumName", "Far Gallery"),
                        targetDirectoryPath = obj.optString("targetDirectoryPath", "/Far Gallery"),
                        status = obj.optString("status", "DISCONNECTED"),
                        autoImportPhotos = obj.optBoolean("autoImportPhotos", true),
                        autoImportVideos = obj.optBoolean("autoImportVideos", true),
                        autoImportAudio = obj.optBoolean("autoImportAudio", false),
                        autoImportDocuments = obj.optBoolean("autoImportDocuments", false),
                        skipDuplicates = obj.optBoolean("skipDuplicates", true),
                        preserveFilenames = obj.optBoolean("preserveFilenames", true),
                        preserveMetadata = obj.optBoolean("preserveMetadata", true),
                        requireAuthBeforeProcessing = obj.optBoolean("requireAuthBeforeProcessing", true),
                        notifyOnSyncResult = obj.optBoolean("notifyOnSyncResult", true),
                        manualOnly = obj.optBoolean("manualOnly", false),
                        syncOnWifiOnly = obj.optBoolean("syncOnWifiOnly", false),
                        syncWhileChargingOnly = obj.optBoolean("syncWhileChargingOnly", false),
                        stripExifOnImport = obj.optBoolean("stripExifOnImport", false),
                        lastSyncAt = obj.optLong("lastSyncAt", 0L),
                        lastSyncedCount = obj.optInt("lastSyncedCount", 0)
                    )
                )
            }
        }

        val farGallerySyncItems = mutableListOf<BackupFarGallerySyncItemRecord>()
        root.optJSONArray("farGallerySyncItems")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                farGallerySyncItems.add(
                    BackupFarGallerySyncItemRecord(
                        remoteKey = obj.optString("remoteKey", ""),
                        fileName = obj.optString("fileName", ""),
                        fileSizeBytes = obj.optLong("fileSizeBytes", 0L),
                        sourceLastModified = obj.optLong("sourceLastModified", 0L),
                        contentSha256 = obj.optString("contentSha256", ""),
                        syncState = obj.optString("syncState", "IMPORTED"),
                        syncedAt = obj.optLong("syncedAt", 0L)
                    )
                )
            }
        }

        val pdfStates = mutableListOf<BackupPdfStateRecord>()
        root.optJSONArray("pdfStates")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val bms = mutableListOf<Int>()
                obj.optJSONArray("bookmarks")?.let { bmArr ->
                    for (j in 0 until bmArr.length()) bms.add(bmArr.getInt(j))
                }
                val notes = mutableMapOf<Int, String>()
                obj.optJSONObject("pageNotes")?.let { noteObj ->
                    val nKeys = noteObj.keys()
                    while (nKeys.hasNext()) {
                        val k = nKeys.next()
                        val page = k.toIntOrNull()
                        val text = noteObj.optString(k, "")
                        if (page != null && text.isNotBlank()) notes[page] = text
                    }
                }
                pdfStates.add(
                    BackupPdfStateRecord(
                        mediaFileName = obj.optString("mediaFileName", ""),
                        mediaSizeBytes = obj.optLong("mediaSizeBytes", 0L),
                        lastPdfPage = obj.optInt("lastPdfPage", 0),
                        pdfPageCount = obj.optInt("pdfPageCount", 0),
                        bookmarks = bms,
                        pageNotes = notes
                    )
                )
            }
        }

        val personalRecords = BackupPersonalRecordsSerializer.decode(root.optJSONArray("personalRecords"))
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
            vaultDirectories = vaultDirectories,
            albumMetadata = albumMetadata,
            mediaAlbumRefs = mediaAlbumRefs,
            farGalleryConnections = farGalleryConnections,
            farGallerySyncItems = farGallerySyncItems,
            pdfStates = pdfStates,
            personalRecords = personalRecords,
            miniAppStateJson = miniAppState
        )
    }
}
