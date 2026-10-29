package com.example.ui.player

data class LrcLine(
    val timeMs: Long,
    val text: String
)

/**
 * LRC lyrics parser conforming to Master Spec 04 §X-J.
 * Handles multiple timestamp tags per line, missing hundredths, and time-based ordering.
 */
object LrcParser {
    private val tag = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")

    fun parse(text: String): List<LrcLine> = text.lineSequence().flatMap { line ->
        val tags = tag.findAll(line).toList()
        val body = line.replace(tag, "").trim()
        tags.map { m ->
            val min = m.groupValues[1].toLong() * 60_000L
            val sec = m.groupValues[2].toLong() * 1000L
            val frac = (m.groupValues[3].padEnd(3, '0').take(3).ifEmpty { "0" }).toLong()
            LrcLine(min + sec + frac, body)
        }
    }.filter { it.text.isNotBlank() }.sortedBy { it.timeMs }.toList()

    fun indexAt(lines: List<LrcLine>, pos: Long): Int = lines.indexOfLast { it.timeMs <= pos }
}
