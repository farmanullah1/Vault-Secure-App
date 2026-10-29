package com.example.data

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.storage.StorageState
import com.example.data.storage.StorageWatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * StorageWatcherTest per Master Spec 04 §X-03 / §X-C.
 * Proves that:
 * - Empty roots list returns StorageState.OK
 * - Non-existent/unreadable tree URIs return StorageState.OFFLINE
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class StorageWatcherTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun emptyRootsDefaultToOk() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val watcher = StorageWatcher(
            context = context,
            scope = scope,
            ioDispatcher = testDispatcher,
            roots = { emptyList() }
        )

        watcher.refresh()
        scope.advanceUntilIdle()

        assertEquals(StorageState.OK, watcher.state.value)
    }

    @Test
    fun unreadableRootsBecomeOffline() = runTest {
        val testDispatcher = StandardTestDispatcher(testScheduler)
        val scope = TestScope(testDispatcher)
        val dummyUri = Uri.parse("content://non.existent.provider/tree/1234")
        val watcher = StorageWatcher(
            context = context,
            scope = scope,
            ioDispatcher = testDispatcher,
            roots = { listOf(dummyUri) }
        )

        watcher.refresh()
        scope.advanceUntilIdle()

        assertEquals(StorageState.OFFLINE, watcher.state.value)
    }
}
