package com.example.ui.player

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class LoopControllerTest {

    private var repeatModeSet = -1
    private var seekPositionSet = -1L
    private var playCalled = false

    private val fakePlayer = Proxy.newProxyInstance(
        Player::class.java.classLoader,
        arrayOf(Player::class.java)
    ) { _, method, args ->
        when (method.name) {
            "setRepeatMode" -> {
                repeatModeSet = args[0] as Int
                null
            }
            "seekTo" -> {
                seekPositionSet = args[0] as Long
                null
            }
            "play" -> {
                playCalled = true
                null
            }
            else -> null
        }
    } as Player

    @Test
    fun loopModeApply_setsCorrectExoPlayerRepeatMode() {
        val controller = LoopController(fakePlayer)

        controller.mode = LoopMode.ONE
        controller.apply()
        assertEquals(Player.REPEAT_MODE_ONE, repeatModeSet)

        controller.mode = LoopMode.ALL
        controller.apply()
        assertEquals(Player.REPEAT_MODE_ALL, repeatModeSet)

        controller.mode = LoopMode.OFF
        controller.apply()
        assertEquals(Player.REPEAT_MODE_OFF, repeatModeSet)
    }

    @Test
    fun abLoop_onTick_seeksToA_whenPositionExceedsB() {
        val controller = LoopController(fakePlayer)
        controller.mode = LoopMode.AB
        controller.a = 5_000L
        controller.b = 15_000L

        // Tick at 10s: should not seek
        seekPositionSet = -1L
        controller.onTick(10_000L)
        assertEquals(-1L, seekPositionSet)

        // Tick at 15s (reaches B): should seek to A (5s)
        controller.onTick(15_000L)
        assertEquals(5_000L, seekPositionSet)
    }

    @Test
    fun countedLoop_repeatsUntilTotalThenStops() {
        val controller = LoopController(fakePlayer)
        controller.mode = LoopMode.COUNTED
        controller.total = 3

        assertEquals("Play 1/3", controller.badge())

        // 1st play ends: repeats (total 2/3)
        val repeat1 = controller.onEnded()
        assertTrue(repeat1)
        assertEquals(2, controller.playsDone)
        assertEquals(0L, seekPositionSet)
        assertTrue(playCalled)

        // 2nd play ends: repeats (total 3/3)
        val repeat2 = controller.onEnded()
        assertTrue(repeat2)
        assertEquals(3, controller.playsDone)

        // 3rd play ends: does not repeat, finishes
        val repeat3 = controller.onEnded()
        assertFalse(repeat3)
        assertEquals(1, controller.playsDone) // resets
    }
}
