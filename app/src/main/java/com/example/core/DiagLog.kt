package com.example.core

import java.text.SimpleDateFormat
import java.util.ArrayDeque
import java.util.Date
import java.util.Locale

sealed interface AppError {
    val userMessage: String
    data class Storage(val offline: Boolean, override val userMessage: String) : AppError
    data class Permission(override val userMessage: String) : AppError
    data class Media(val canTrySoftware: Boolean, override val userMessage: String) : AppError
    data class Database(override val userMessage: String) : AppError
    data class Unknown(override val userMessage: String = "Something went wrong") : AppError
}

sealed interface Outcome<out T> {
    data class Ok<T>(val value: T) : Outcome<T>
    data class Fail(val error: AppError, val cause: Throwable? = null) : Outcome<Nothing>
}

inline fun <T> runOutcome(map: (Throwable) -> AppError = { AppError.Unknown() }, block: () -> T): Outcome<T> =
    try {
        Outcome.Ok(block())
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Throwable) {
        Outcome.Fail(map(e), e)
    }

/**
 * Local ring-buffer log. NEVER pass names, URIs, paths or PINs. Use ids and counts only.
 * Conforms to Master Spec 04 §X-B.
 */
object DiagLog {
    enum class Level { DEBUG, INFO, WARN, ERROR }
    private const val MAX = 500
    private val lines = ArrayDeque<String>(MAX)
    private val fmt = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)
    @Volatile var minLevel = Level.INFO

    @Volatile
    var persistentHook: ((level: Level, tag: String, msg: String, t: Throwable?) -> Unit)? = null

    @Synchronized
    fun log(level: Level, tag: String, msg: String) {
        if (level < minLevel) return
        if (lines.size == MAX) lines.removeFirst()
        lines.addLast("${fmt.format(Date())} ${level.name.first()}/$tag: ${scrub(msg)}")
    }

    fun i(tag: String, msg: String) = log(Level.INFO, tag, msg)

    fun w(tag: String, msg: String) {
        log(Level.WARN, tag, msg)
        if (tag != "ErrorLog") {
            persistentHook?.invoke(Level.WARN, tag, msg, null)
        }
    }

    fun e(tag: String, msg: String, t: Throwable? = null, notifyPersistentHook: Boolean = true) {
        log(Level.ERROR, tag, msg + (t?.let { " [${it.javaClass.simpleName}]" } ?: ""))
        if (notifyPersistentHook && tag != "crash" && tag != "ErrorLog") {
            persistentHook?.invoke(Level.ERROR, tag, msg, t)
        }
    }

    /** Defensive scrub: strips URIs, paths, URLs, emails, keys, PINs, and tokens. */
    fun scrub(s: String): String = LogPrivacyScrubber.scrub(s)

    @Synchronized fun snapshot(): List<String> = lines.toList()
    @Synchronized fun text(): String = lines.joinToString("\n")
    @Synchronized fun clear() = lines.clear()
}
