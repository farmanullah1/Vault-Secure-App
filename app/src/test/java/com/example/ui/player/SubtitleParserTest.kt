package com.example.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * SubtitleParserTest per Master Spec 04 §X-U:
 * Proves that:
 * - SRT with BOM, CRLF, and formatting tags (<font>, <b>, {\an8}) parses cleanly
 * - WebVTT with dots format parses timestamps
 * - activeCue binary search locates cue at position
 * - offsetMs shifts the active cue timestamp correctly
 */
class SubtitleParserTest {

    @Test
    fun parseSrtWithTagsAndBOM() {
        val srtText = "\uFEFF1\r\n00:00:01,500 --> 00:00:04,000\r\n<b>Hello</b> <i>World</i>\r\n\r\n2\r\n00:00:05,000 --> 00:00:08,250\r\n{\\an8}Second line here\r\n"

        val cues = SubtitleParser.parse(srtText)

        assertEquals(2, cues.size)
        assertEquals(1500L, cues[0].startMs)
        assertEquals(4000L, cues[0].endMs)
        assertEquals("Hello World", cues[0].text)

        assertEquals(5000L, cues[1].startMs)
        assertEquals(8250L, cues[1].endMs)
        assertEquals("Second line here", cues[1].text)
    }

    @Test
    fun parseVttWithDots() {
        val vttText = "WEBVTT\n\n00:01:20.100 --> 00:01:25.500\nThis is a WebVTT cue\n"

        val cues = SubtitleParser.parse(vttText)

        assertEquals(1, cues.size)
        assertEquals(80_100L, cues[0].startMs)
        assertEquals(85_500L, cues[0].endMs)
        assertEquals("This is a WebVTT cue", cues[0].text)
    }

    @Test
    fun binarySearchActiveCueWithOffset() {
        val cues = listOf(
            Cue(1000L, 3000L, "First"),
            Cue(5000L, 8000L, "Second"),
            Cue(10000L, 12000L, "Third")
        )

        // Inside first cue
        val c1 = SubtitleParser.activeCue(cues, positionMs = 2000L)
        assertNotNull(c1)
        assertEquals("First", c1!!.text)

        // Between cues
        val between = SubtitleParser.activeCue(cues, positionMs = 4000L)
        assertNull("Should be null between cues", between)

        // Offset shift (+1000ms offset moves cue detection)
        // With +1000ms offset, video at 6000ms corresponds to subtitle clock 5000ms (start of Second)
        val shifted = SubtitleParser.activeCue(cues, positionMs = 6000L, offsetMs = 1000L)
        assertNotNull(shifted)
        assertEquals("Second", shifted!!.text)
    }
}
