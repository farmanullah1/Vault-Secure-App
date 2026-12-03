package com.example.core

import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale

/**
 * Fixed-capacity in-memory trail of privacy-safe UI navigation and generic action steps
 * to populate "Steps to Reproduce" when fatal crashes or non-fatal errors occur.
 *
 * Strictly forbids raw filenames, URLs, queries, folder names, or secrets.
 */
object ErrorBreadcrumbTracker {
    private const val MAX_STEPS = 20
    private val steps = ArrayDeque<String>(MAX_STEPS)
    private val timeFmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    @Volatile
    private var lastScreenLabel: String? = null

    @Volatile
    private var activeScreenLabel: String = "Cover / Launch"

    @Synchronized
    fun recordScreen(screenLabel: String, timestampMs: Long = System.currentTimeMillis()) {
        val clean = sanitizeLabel(screenLabel)
        if (clean.isBlank()) return
        activeScreenLabel = clean
        if (clean == lastScreenLabel) return
        lastScreenLabel = clean
        appendLocked("Viewed $clean", timestampMs)
    }

    @Synchronized
    fun recordAction(actionLabel: String, timestampMs: Long = System.currentTimeMillis()) {
        val clean = sanitizeLabel(actionLabel)
        if (clean.isBlank()) return
        appendLocked(clean, timestampMs)
    }

    @Synchronized
    fun currentScreen(): String = activeScreenLabel

    @Synchronized
    fun snapshotSteps(): List<String> = steps.toList()

    @Synchronized
    fun clear() {
        steps.clear()
        lastScreenLabel = null
        activeScreenLabel = "Cover / Launch"
    }

    private fun appendLocked(entry: String, timestampMs: Long) {
        if (steps.size >= MAX_STEPS) steps.removeFirst()
        val timePrefix = timeFmt.format(Date(timestampMs))
        steps.addLast("[$timePrefix] $entry")
    }

    private fun sanitizeLabel(raw: String): String {
        return LogPrivacyScrubber.scrub(raw.trim(), maxLength = 96)
            .replace('\n', ' ')
            .replace('\r', ' ')
            .trim()
    }
}
