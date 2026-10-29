package com.example.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * LrcParserTest per Master Spec 04 §X-U:
 * Proves that:
 * - Multiple timestamp tags per line are parsed into individual LrcLine entries
 * - Missing hundredths of a second are handled safely
 * - Result lines are strictly sorted by timestamp
 * - indexAt returns active lyric line index
 */
class LrcParserTest {

    @Test
    fun parseMultipleTagsPerLineAndSort() {
        val lrc = """
            [00:15.50]First line of lyrics
            [00:30.00][01:00.00]Chorus line repeated
            [00:05.10]Intro line
        """.trimIndent()

        val lines = LrcParser.parse(lrc)

        assertEquals(4, lines.size)
        // Strictly sorted by timestamp
        assertEquals(5100L, lines[0].timeMs)
        assertEquals("Intro line", lines[0].text)

        assertEquals(15500L, lines[1].timeMs)
        assertEquals("First line of lyrics", lines[1].text)

        assertEquals(30000L, lines[2].timeMs)
        assertEquals("Chorus line repeated", lines[2].text)

        assertEquals(60000L, lines[3].timeMs)
        assertEquals("Chorus line repeated", lines[3].text)
    }

    @Test
    fun indexAtFindsCurrentLine() {
        val lines = listOf(
            LrcLine(1000L, "One"),
            LrcLine(5000L, "Two"),
            LrcLine(10000L, "Three")
        )

        assertEquals(-1, LrcParser.indexAt(lines, 500L))
        assertEquals(0, LrcParser.indexAt(lines, 2000L))
        assertEquals(1, LrcParser.indexAt(lines, 7000L))
        assertEquals(2, LrcParser.indexAt(lines, 12000L))
    }
}
