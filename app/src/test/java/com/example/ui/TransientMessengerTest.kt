package com.example.ui

import com.example.ui.components.Popup
import com.example.ui.components.TransientMessenger
import com.example.ui.theme.Motion
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Proves TransientMessenger timing and replacement behavior per Spec Code Pack K:
 * - standard message stays visible for 3500ms
 * - action message stays visible for 4000ms
 * - a new message instantly replaces the previous message
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TransientMessengerTest {

    @Test
    fun standardMessageDuration3500ms() = runTest {
        val messenger = TransientMessenger()
        var current: Popup? = null

        val job = launch {
            messenger.events.collectLatest { p ->
                current = p
                delay(if (p.actionLabel != null) Motion.POPUP_ACTION_MS else Motion.POPUP_MS)
                current = null
            }
        }
        testScheduler.runCurrent() // Start collector

        messenger.show("Test message")
        testScheduler.runCurrent()
        assertNotNull("Message should be visible initially", current)
        assertEquals("Test message", current?.text)

        testScheduler.advanceTimeBy(3499)
        testScheduler.runCurrent()
        assertNotNull("Message should still be visible at 3499ms", current)

        testScheduler.advanceTimeBy(1)
        testScheduler.runCurrent()
        assertNull("Message should be gone at 3500ms", current)

        job.cancel()
    }

    @Test
    fun actionMessageDuration4000ms() = runTest {
        val messenger = TransientMessenger()
        var current: Popup? = null

        val job = launch {
            messenger.events.collectLatest { p ->
                current = p
                delay(if (p.actionLabel != null) Motion.POPUP_ACTION_MS else Motion.POPUP_MS)
                current = null
            }
        }
        testScheduler.runCurrent() // Start collector

        messenger.show("File deleted", "Undo") {}
        testScheduler.runCurrent()
        assertNotNull(current)
        assertEquals("Undo", current?.actionLabel)

        testScheduler.advanceTimeBy(3999)
        testScheduler.runCurrent()
        assertNotNull("Action message should still be visible at 3999ms", current)

        testScheduler.advanceTimeBy(1)
        testScheduler.runCurrent()
        assertNull("Action message should be gone at 4000ms", current)

        job.cancel()
    }

    @Test
    fun newMessageReplacesOldMessageImmediately() = runTest {
        val messenger = TransientMessenger()
        var current: Popup? = null

        val job = launch {
            messenger.events.collectLatest { p ->
                current = p
                delay(if (p.actionLabel != null) Motion.POPUP_ACTION_MS else Motion.POPUP_MS)
                current = null
            }
        }
        testScheduler.runCurrent() // Start collector

        messenger.show("First message")
        testScheduler.runCurrent()
        assertEquals("First message", current?.text)

        testScheduler.advanceTimeBy(500)
        messenger.show("Second message")
        testScheduler.runCurrent()
        assertEquals("Second message should preempt first message immediately", "Second message", current?.text)

        job.cancel()
    }
}
