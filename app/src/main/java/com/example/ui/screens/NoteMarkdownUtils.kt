package com.example.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

internal data class ParsedNoteLine(
    val lineIndex: Int,
    val rawLine: String,
    val kind: Kind,
    val text: String,
    val checked: Boolean = false
) {
    enum class Kind { H1, H2, CHECKBOX, BULLET, DIVIDER, BODY }
}

internal fun parseMarkdownLines(markdown: String): List<ParsedNoteLine> {
    if (markdown.isEmpty()) return emptyList()
    return markdown.lines().mapIndexed { index, raw ->
        val trimmed = raw.trimStart()
        when {
            trimmed == "---" || trimmed == "***" ->
                ParsedNoteLine(index, raw, ParsedNoteLine.Kind.DIVIDER, "")
            trimmed.startsWith("## ") ->
                ParsedNoteLine(index, raw, ParsedNoteLine.Kind.H2, trimmed.removePrefix("## ").trim())
            trimmed.startsWith("# ") ->
                ParsedNoteLine(index, raw, ParsedNoteLine.Kind.H1, trimmed.removePrefix("# ").trim())
            trimmed.startsWith("- [x] ", ignoreCase = true) ->
                ParsedNoteLine(index, raw, ParsedNoteLine.Kind.CHECKBOX, trimmed.drop(6), checked = true)
            trimmed.startsWith("- [ ] ") ->
                ParsedNoteLine(index, raw, ParsedNoteLine.Kind.CHECKBOX, trimmed.drop(6), checked = false)
            trimmed.startsWith("- ") || trimmed.startsWith("* ") ->
                ParsedNoteLine(index, raw, ParsedNoteLine.Kind.BULLET, trimmed.drop(2))
            else ->
                ParsedNoteLine(index, raw, ParsedNoteLine.Kind.BODY, raw)
        }
    }
}

internal fun toggleChecklistLine(markdown: String, lineIndex: Int): String {
    val lines = markdown.lines().toMutableList()
    if (lineIndex !in lines.indices) return markdown
    val raw = lines[lineIndex]
    val leading = raw.takeWhile { it == ' ' || it == '\t' }
    val trimmed = raw.drop(leading.length)
    lines[lineIndex] = when {
        trimmed.startsWith("- [ ] ") -> leading + "- [x] " + trimmed.drop(6)
        trimmed.startsWith("- [x] ", ignoreCase = true) -> leading + "- [ ] " + trimmed.drop(6)
        else -> raw
    }
    return lines.joinToString("\n")
}

internal fun buildStyledInlineMarkdown(
    text: String,
    highlightBg: Color,
    searchQuery: String,
    searchHighlightBg: Color
): AnnotatedString {
    val tokenRegex = Regex("(\\*\\*.+?\\*\\*|==.+?==|`.+?`|_.+?_)")
    return buildAnnotatedString {
        var cursor = 0
        for (match in tokenRegex.findAll(text)) {
            if (match.range.first > cursor) {
                appendWithSearchHighlight(text.substring(cursor, match.range.first), searchQuery, searchHighlightBg)
            }
            val token = match.value
            when {
                token.startsWith("**") && token.endsWith("**") -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        appendWithSearchHighlight(token.drop(2).dropLast(2), searchQuery, searchHighlightBg)
                    }
                }
                token.startsWith("==") && token.endsWith("==") -> {
                    withStyle(SpanStyle(background = highlightBg, fontWeight = FontWeight.Medium)) {
                        appendWithSearchHighlight(token.drop(2).dropLast(2), searchQuery, searchHighlightBg)
                    }
                }
                token.startsWith("`") && token.endsWith("`") -> {
                    withStyle(SpanStyle(background = highlightBg.copy(alpha = 0.25f))) {
                        appendWithSearchHighlight(token.drop(1).dropLast(1), searchQuery, searchHighlightBg)
                    }
                }
                token.startsWith("_") && token.endsWith("_") -> {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        appendWithSearchHighlight(token.drop(1).dropLast(1), searchQuery, searchHighlightBg)
                    }
                }
                else -> appendWithSearchHighlight(token, searchQuery, searchHighlightBg)
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            appendWithSearchHighlight(text.substring(cursor), searchQuery, searchHighlightBg)
        }
    }
}

private fun AnnotatedString.Builder.appendWithSearchHighlight(
    segment: String,
    query: String,
    searchHighlightBg: Color
) {
    if (query.isBlank()) {
        append(segment)
        return
    }
    var idx = 0
    val lowerSeg = segment.lowercase()
    val lowerQ = query.lowercase()
    while (idx < segment.length) {
        val hit = lowerSeg.indexOf(lowerQ, idx)
        if (hit < 0) {
            append(segment.substring(idx))
            break
        }
        if (hit > idx) append(segment.substring(idx, hit))
        withStyle(SpanStyle(background = searchHighlightBg, fontWeight = FontWeight.Bold)) {
            append(segment.substring(hit, hit + query.length))
        }
        idx = hit + query.length
    }
}
