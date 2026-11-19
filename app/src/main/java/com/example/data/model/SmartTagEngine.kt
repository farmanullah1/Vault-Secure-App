package com.example.data.model

import java.util.concurrent.TimeUnit

object SmartTagEngine {

    const val TAG_FAVORITE = "Starred"
    const val TAG_REDACTED = "Redacted"
    const val TAG_LONG_MEDIA = "Long (>20m)"
    const val TAG_VOICE_NOTE = "Voice Note"
    const val TAG_PDF = "PDF"
    const val TAG_NOTE = "Note"

    const val TAG_TODAY = "Today"
    const val TAG_THIS_WEEK = "This Week"
    const val TAG_THIS_MONTH = "This Month"
    const val TAG_ARCHIVE = "Archive"

    const val TAG_4K = "4K UHD"
    const val TAG_1080P = "1080p FHD"
    const val TAG_720P = "720p HD"

    fun extractSmartTags(item: VaultMediaItem, nowMillis: Long = System.currentTimeMillis()): List<String> {
        val tags = mutableListOf<String>()

        // 1. Starred status
        if (item.isFavorite) {
            tags.add(TAG_FAVORITE)
        }

        // 2. Redacted privacy flag
        if (item.fileName.contains("redacted", ignoreCase = true)) {
            tags.add(TAG_REDACTED)
        }

        // 3. Media Type & Format
        when (item.mediaType) {
            MediaType.NOTE.name -> tags.add(TAG_NOTE)
            MediaType.DOCUMENT.name -> {
                if (item.fileName.endsWith(".pdf", ignoreCase = true) || item.mimeType == "application/pdf") {
                    tags.add(TAG_PDF)
                }
            }
            MediaType.AUDIO.name -> {
                if (item.fileName.contains("voice", ignoreCase = true) || item.fileName.endsWith(".m4a", ignoreCase = true)) {
                    tags.add(TAG_VOICE_NOTE)
                }
            }
            MediaType.VIDEO.name -> {
                if (item.durationMs >= 20 * 60 * 1000L) {
                    tags.add(TAG_LONG_MEDIA)
                }
                // Resolution estimations based on size/filename
                val nameLower = item.fileName.lowercase()
                if (nameLower.contains("4k") || nameLower.contains("2160") || item.fileSizeBytes > 150 * 1024 * 1024L) {
                    tags.add(TAG_4K)
                } else if (nameLower.contains("1080") || item.fileSizeBytes > 35 * 1024 * 1024L) {
                    tags.add(TAG_1080P)
                } else if (nameLower.contains("720") || item.fileSizeBytes > 10 * 1024 * 1024L) {
                    tags.add(TAG_720P)
                }
            }
        }

        // 4. Timeline Category
        val ageMs = nowMillis - item.dateAdded
        if (ageMs in 0..TimeUnit.DAYS.toMillis(1)) {
            tags.add(TAG_TODAY)
        } else if (ageMs in 0..TimeUnit.DAYS.toMillis(7)) {
            tags.add(TAG_THIS_WEEK)
        } else if (ageMs in 0..TimeUnit.DAYS.toMillis(30)) {
            tags.add(TAG_THIS_MONTH)
        } else if (ageMs > TimeUnit.DAYS.toMillis(365L)) {
            tags.add(TAG_ARCHIVE)
        }

        // 5. User-assigned custom tags
        item.parsedUserTags().forEach { userTag ->
            tags.add(userTag)
        }

        return tags.distinct()
    }

    fun getAllAvailableFilters(): List<String> {
        return listOf(
            TAG_FAVORITE,
            TAG_REDACTED,
            TAG_LONG_MEDIA,
            TAG_VOICE_NOTE,
            TAG_PDF,
            TAG_4K,
            TAG_1080P,
            TAG_TODAY,
            TAG_THIS_WEEK,
            TAG_THIS_MONTH,
            TAG_ARCHIVE
        )
    }

    fun matchesFilter(item: VaultMediaItem, filter: String, nowMillis: Long = System.currentTimeMillis()): Boolean {
        return extractSmartTags(item, nowMillis).any { it.equals(filter, ignoreCase = true) }
    }
}
