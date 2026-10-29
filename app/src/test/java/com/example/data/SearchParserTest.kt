package com.example.data

import com.example.data.model.MediaType
import com.example.data.search.SearchParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * SearchParserTest per Master Spec 04 §X-U:
 * Proves that:
 * - Natural syntax like ">10m <30s fav video beach" is accurately separated into duration limits, type, flags, and keyword
 * - "%" and "_" are escaped for SQLite LIKE queries
 */
class SearchParserTest {

    @Test
    fun parseComplexDurationFlagsAndKeywords() {
        val query = SearchParser.parse(">10m <30s fav video beach")

        assertEquals("beach", query.text)
        assertEquals(10 * 60_000L, query.minMs)
        assertEquals(30 * 1000L, query.maxMs)
        assertTrue("onlyFav should be true", query.onlyFav)
        assertEquals(MediaType.VIDEO, query.type)
    }

    @Test
    fun parseUnwatchedAndAudioKeywords() {
        val query = SearchParser.parse("unwatched music podcast episode 4")

        assertEquals("podcast episode 4", query.text)
        assertTrue("onlyUnwatched should be true", query.onlyUnwatched)
        assertEquals(MediaType.AUDIO, query.type)
    }

    @Test
    fun sqlLikeCharactersAreEscaped() {
        val raw = "100%_guaranteed\\test"
        val escaped = SearchParser.escapeSqlLike(raw)

        assertEquals("100\\%\\_guaranteed\\\\test", escaped)
    }
}
