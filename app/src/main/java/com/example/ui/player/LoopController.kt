package com.example.ui.player

import androidx.media3.common.Player

/**
 * Loop Mode and Loop Controller per v5 Appendix C.7 and Code Pack G.
 */
enum class LoopMode(val label: String, val shortLabel: String) {
    OFF("Loop Off", "Off"),
    ONE("Loop Current Video", "1"),
    ALL("Loop Entire Queue", "All"),
    AB("A-B Section Repeat", "A-B"),
    COUNTED("Repeat Counted", "Nx")
}

class LoopController(private val player: Player) {
    var mode: LoopMode = LoopMode.OFF
    var a: Long = -1L
    var b: Long = -1L
    var total: Int = 3
    var playsDone: Int = 1
        private set

    fun apply() {
        player.repeatMode = when (mode) {
            LoopMode.ONE -> Player.REPEAT_MODE_ONE
            LoopMode.ALL -> Player.REPEAT_MODE_ALL
            else -> Player.REPEAT_MODE_OFF
        }
    }

    /** Call from position ticker while playing */
    fun onTick(pos: Long) {
        if (mode == LoopMode.AB && a >= 0 && b > a && pos >= b) {
            player.seekTo(a)
        }
    }

    /** Call from onPlaybackStateChanged(STATE_ENDED). Returns true if replaying. */
    fun onEnded(): Boolean {
        return when (mode) {
            LoopMode.COUNTED -> {
                if (playsDone < total) {
                    playsDone++
                    player.seekTo(0)
                    player.play()
                    true
                } else {
                    playsDone = 1
                    false
                }
            }
            else -> false
        }
    }

    fun resetCount() {
        playsDone = 1
    }

    fun badge(): String? = if (mode == LoopMode.COUNTED) "Play $playsDone/$total" else null
}
