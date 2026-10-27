package com.example.ui

import com.example.ui.components.ScrollStore
import com.example.ui.thumbs.ThumbMode
import com.example.ui.thumbs.ThumbPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for ScrollStore and ThumbPolicy per Spec Section 6.4 and Phase R4.
 */
class ScrollStoreTest {

    private lateinit var scrollStore: ScrollStore

    @Before
    fun setUp() {
        scrollStore = ScrollStore()
    }

    @Test
    fun defaultMemo_returnsZeroAndNull() {
        val memo = scrollStore.get("videos")
        assertEquals(0, memo.index)
        assertEquals(0, memo.offset)
        assertNull(memo.lastOpenedId)
    }

    @Test
    fun save_storesIndexAndOffset() {
        scrollStore.save("videos", 42, 120)
        val memo = scrollStore.get("videos")
        assertEquals(42, memo.index)
        assertEquals(120, memo.offset)
        assertNull(memo.lastOpenedId)
    }

    @Test
    fun markOpened_preservesScrollAndSetsMediaId() {
        scrollStore.save("photos", 10, 50)
        scrollStore.markOpened("photos", 9999L)
        val memo = scrollStore.get("photos")
        assertEquals(10, memo.index)
        assertEquals(50, memo.offset)
        assertEquals(9999L, memo.lastOpenedId)
    }

    @Test
    fun reset_removesSingleKey() {
        scrollStore.save("videos", 15, 30)
        scrollStore.save("photos", 5, 10)

        scrollStore.reset("videos")

        val videosMemo = scrollStore.get("videos")
        assertEquals(0, videosMemo.index)
        assertEquals(0, videosMemo.offset)

        val photosMemo = scrollStore.get("photos")
        assertEquals(5, photosMemo.index)
        assertEquals(10, photosMemo.offset)
    }

    @Test
    fun clearAll_purgesEntireStore() {
        scrollStore.save("videos", 15, 30)
        scrollStore.save("photos", 5, 10)
        scrollStore.markOpened("audio", 123L)

        scrollStore.clearAll()

        assertEquals(0, scrollStore.get("videos").index)
        assertEquals(0, scrollStore.get("photos").index)
        assertNull(scrollStore.get("audio").lastOpenedId)
    }

    @Test
    fun thumbPolicy_verifiesModesAndOverrides() {
        val defaultPolicy = ThumbPolicy()
        assertEquals(ThumbMode.SHOW, defaultPolicy.globalMode)
        assertEquals(ThumbMode.SHOW, defaultPolicy.modeFor("VIDEO"))
        assertEquals(ThumbMode.SHOW, defaultPolicy.modeFor("PHOTO"))

        val customPolicy = ThumbPolicy(
            globalMode = ThumbMode.BLUR,
            videosMode = ThumbMode.HIDE
        )
        assertEquals(ThumbMode.HIDE, customPolicy.modeFor("VIDEO"))
        assertEquals(ThumbMode.BLUR, customPolicy.modeFor("PHOTO"))
    }
}
