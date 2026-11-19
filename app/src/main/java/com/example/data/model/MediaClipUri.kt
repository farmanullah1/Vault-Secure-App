package com.example.data.model

/**
 * Parses and formats non-destructive media clip URIs using standard W3C Media Fragment syntax:
 * `<baseUri>#t=<startSeconds>,<endSeconds>`.
 */
data class ParsedClipUri(
    val baseUriString: String,
    val clipStartMs: Long?,
    val clipEndMs: Long?
) {
    val isClipped: Boolean
        get() = clipStartMs != null
}

object MediaClipUri {
    private const val FRAGMENT_PREFIX = "#t="

    fun stripFragment(uriString: String): String {
        val idx = uriString.indexOf(FRAGMENT_PREFIX)
        return if (idx > 0) uriString.substring(0, idx) else uriString
    }

    fun formatClipUri(originalUriString: String, startMs: Long, endMs: Long): String {
        val base = stripFragment(originalUriString)
        val safeStart = startMs.coerceAtLeast(0L)
        val safeEnd = endMs.coerceAtLeast(safeStart)
        val startSec = safeStart / 1000.0
        val endSec = safeEnd / 1000.0
        return "$base$FRAGMENT_PREFIX$startSec,$endSec"
    }

    fun parse(uriString: String): ParsedClipUri {
        val idx = uriString.indexOf(FRAGMENT_PREFIX)
        if (idx <= 0) {
            return ParsedClipUri(baseUriString = uriString, clipStartMs = null, clipEndMs = null)
        }
        val base = uriString.substring(0, idx)
        val frag = uriString.substring(idx + FRAGMENT_PREFIX.length)
        val parts = frag.split(",")
        val startMs = parts.getOrNull(0)?.trim()?.toDoubleOrNull()?.let { (it * 1000.0).toLong().coerceAtLeast(0L) }
        val endMs = parts.getOrNull(1)?.trim()?.toDoubleOrNull()?.let { (it * 1000.0).toLong().coerceAtLeast(0L) }
        val validEnd = if (startMs != null && endMs != null && endMs > startMs) endMs else null
        return ParsedClipUri(
            baseUriString = base,
            clipStartMs = startMs,
            clipEndMs = validEnd
        )
    }
}
