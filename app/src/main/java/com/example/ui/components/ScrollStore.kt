package com.example.ui.components

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow

/**
 * ScrollStore maintains scroll positions, offsets, and last-opened media identifiers
 * per list key ("photos", "videos", "audio", "folder:<id>").
 * Conforms strictly to Code Pack D (D1 & D2) and Spec Section 6.4.
 * In-memory; cleared on vault lock.
 */
data class ScrollMemo(
    val index: Int = 0,
    val offset: Int = 0,
    val lastOpenedId: Long? = null
)

class ScrollStore {
    private val map = HashMap<String, ScrollMemo>()

    fun get(key: String): ScrollMemo = map[key] ?: ScrollMemo()

    fun save(key: String, index: Int, offset: Int) {
        map[key] = (map[key] ?: ScrollMemo()).copy(index = index, offset = offset)
    }

    fun markOpened(key: String, mediaId: Long) {
        map[key] = (map[key] ?: ScrollMemo()).copy(lastOpenedId = mediaId)
    }

    fun reset(key: String) {
        map.remove(key)
    }

    fun clearAll() {
        map.clear()
    }
}

/**
 * Remembers and automatically persists LazyListState into ScrollStore on every scroll change.
 */
@Composable
fun rememberStoredLazyListState(key: String, store: ScrollStore): LazyListState {
    val memo = remember(key) { store.get(key) }
    val state = rememberLazyListState(memo.index, memo.offset)

    LaunchedEffect(state) {
        snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
            .collect { (i, o) -> store.save(key, i, o) }
    }
    return state
}

/**
 * Remembers and automatically persists LazyGridState into ScrollStore on every scroll change.
 */
@Composable
fun rememberStoredGridState(key: String, store: ScrollStore): LazyGridState {
    val memo = remember(key) { store.get(key) }
    val state = rememberLazyGridState(memo.index, memo.offset)

    LaunchedEffect(state) {
        snapshotFlow { state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset }
            .collect { (i, o) -> store.save(key, i, o) }
    }
    return state
}
