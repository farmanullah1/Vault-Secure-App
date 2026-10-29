package com.example.data.search

import com.example.data.model.MediaType

data class SearchQuery(
    val text: String,
    val minMs: Long? = null,
    val maxMs: Long? = null,
    val onlyFav: Boolean = false,
    val onlyUnwatched: Boolean = false,
    val type: MediaType? = null
)

/**
 * Offline smart search query parser conforming to Master Spec 04 §X-P.
 * Supports natural queries like:
 * - ">10m <30s fav video beach"
 * - "unwatched music interview"
 * - "%" and "_" SQL character escaping
 */
object SearchParser {
    private val dur = Regex("([<>])\\s*(\\d+)\\s*(s|m|h)", RegexOption.IGNORE_CASE)

    fun parse(raw: String): SearchQuery {
        var s = raw.trim()
        var min: Long? = null
        var max: Long? = null

        dur.findAll(s).forEach { m ->
            val n = m.groupValues[2].toLong() * when (m.groupValues[3].lowercase()) {
                "s" -> 1000L
                "m" -> 60_000L
                else -> 3_600_000L
            }
            if (m.groupValues[1] == ">") min = n else max = n
        }
        s = dur.replace(s, " ")

        val words = s.split(Regex("\\s+")).filter { it.isNotBlank() }.toMutableList()
        val fav = words.removeAll { it.equals("fav", true) || it.equals("favorite", true) }
        val unw = words.removeAll { it.equals("unwatched", true) }

        var type: MediaType? = null
        words.removeAll { w ->
            when (w.lowercase()) {
                "video", "videos" -> {
                    type = MediaType.VIDEO
                    true
                }
                "photo", "photos" -> {
                    type = MediaType.PHOTO
                    true
                }
                "audio", "music" -> {
                    type = MediaType.AUDIO
                    true
                }
                else -> false
            }
        }

        val cleanedText = words.joinToString(" ")
        return SearchQuery(cleanedText, min, max, fav, unw, type)
    }

    /**
     * Escapes SQL LIKE wildcards (% and _) to avoid unintended pattern matches.
     */
    fun escapeSqlLike(text: String): String {
        return text.replace("\\", "\\\\")
            .replace("%", "\\%")
            .replace("_", "\\_")
    }
}
