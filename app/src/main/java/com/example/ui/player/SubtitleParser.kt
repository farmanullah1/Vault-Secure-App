package com.example.ui.player

data class Cue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

/**
 * SRT and VTT subtitle parser conforming to Master Spec 04 §X-I.
 * Handles BOM, CRLF, styling tags (<...> and {\...}), and overlapping cues.
 */
object SubtitleParser {
    private val time = Regex("(\\d{1,2}):(\\d{2}):(\\d{2})[,.](\\d{1,3})\\s*-->\\s*(\\d{1,2}):(\\d{2}):(\\d{2})[,.](\\d{1,3})")

    fun parse(text: String): List<Cue> {
        val cues = ArrayList<Cue>()
        val blocks = text.replace("\r\n", "\n")
            .removePrefix("\uFEFF") // Strip UTF-8 BOM
            .split(Regex("\n{2,}"))

        for (b in blocks) {
            val lines = b.lines().filter { it.isNotBlank() }
            val idx = lines.indexOfFirst { time.containsMatchIn(it) }
            if (idx < 0) continue

            val m = time.find(lines[idx])?.groupValues ?: continue
            fun ms(h: String, mi: String, s: String, f: String): Long {
                return h.toLong() * 3_600_000L +
                        mi.toLong() * 60_000L +
                        s.toLong() * 1000L +
                        f.padEnd(3, '0').take(3).toLong()
            }

            val start = ms(m[1], m[2], m[3], m[4])
            val end = ms(m[5], m[6], m[7], m[8])
            val body = lines.drop(idx + 1)
                .joinToString("\n")
                .replace(Regex("<[^>]+>"), "")
                .replace(Regex("\\{\\\\[^}]*}"), "")
                .trim()

            if (body.isNotBlank()) {
                cues.add(Cue(start, end, body))
            }
        }
        return cues.sortedBy { it.startMs }
    }

    /**
     * Binary search for the active subtitle cue; offset shifts the video clock.
     */
    fun activeCue(cues: List<Cue>, positionMs: Long, offsetMs: Long = 0L): Cue? {
        val t = positionMs - offsetMs
        var lo = 0
        var hi = cues.lastIndex
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            val c = cues[mid]
            when {
                t < c.startMs -> hi = mid - 1
                t > c.endMs -> lo = mid + 1
                else -> return c
            }
        }
        return null
    }
}
