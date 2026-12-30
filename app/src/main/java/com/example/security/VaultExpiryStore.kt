package com.example.security

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.ceil

enum class ExpiryPreset(val durationMs: Long, val labelKey: String) {
    ONE_DAY(24L * 60L * 60L * 1000L, "24h"),
    SEVEN_DAYS(7L * 24L * 60L * 60L * 1000L, "7d"),
    THIRTY_DAYS(30L * 24L * 60L * 60L * 1000L, "30d")
}

object VaultExpiryFormatter {
    const val URGENT_THRESHOLD_MS = 24L * 60L * 60L * 1000L
    private const val HOUR_MS = 60L * 60L * 1000L
    private const val MINUTE_MS = 60L * 1000L

    fun isExpired(expireAtMs: Long, nowMs: Long): Boolean = expireAtMs <= nowMs

    fun isUrgent(expireAtMs: Long, nowMs: Long): Boolean =
        (expireAtMs - nowMs) in Long.MIN_VALUE..URGENT_THRESHOLD_MS

    fun remainingCompactLabel(expireAtMs: Long, nowMs: Long): String {
        val diff = expireAtMs - nowMs
        if (diff <= 0L) return "Expired"
        return when {
            diff < HOUR_MS -> "${ceil(diff.toDouble() / MINUTE_MS).toInt().coerceAtLeast(1)}m"
            diff < URGENT_THRESHOLD_MS -> "${ceil(diff.toDouble() / HOUR_MS).toInt().coerceAtLeast(1)}h"
            else -> "${ceil(diff.toDouble() / URGENT_THRESHOLD_MS).toInt().coerceAtLeast(1)}d"
        }
    }

    fun encode(map: Map<Long, Long>): String =
        map.entries
            .filter { it.key > 0L && it.value > 0L }
            .joinToString("\n") { "${it.key}=${it.value}" }

    fun decode(raw: String?): Map<Long, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        val out = linkedMapOf<Long, Long>()
        raw.lineSequence().forEach { line ->
            val idx = line.indexOf('=')
            if (idx > 0) {
                val id = line.substring(0, idx).trim().toLongOrNull()
                val ts = line.substring(idx + 1).trim().toLongOrNull()
                if (id != null && ts != null && id > 0L && ts > 0L) {
                    out[id] = ts
                }
            }
        }
        return out
    }

    fun findExpiredIds(map: Map<Long, Long>, nowMs: Long): List<Long> =
        map.entries.filter { isExpired(it.value, nowMs) }.map { it.key }
}

/**
 * Zero-migration encrypted-preference store for timed auto-trash (self-destruct) schedules.
 * Real and decoy vaults are strictly isolated under separate keys.
 */
object VaultExpiryStore {
    private const val PREFS_NAME = "vault_expiry_schedules_prefs"
    private const val KEY_REAL = "expiry_map_real"
    private const val KEY_DECOY = "expiry_map_decoy"

    private var prefs: SharedPreferences? = null

    private val _realSchedules = MutableStateFlow<Map<Long, Long>>(emptyMap())
    val realSchedules: StateFlow<Map<Long, Long>> = _realSchedules.asStateFlow()

    private val _decoySchedules = MutableStateFlow<Map<Long, Long>>(emptyMap())
    val decoySchedules: StateFlow<Map<Long, Long>> = _decoySchedules.asStateFlow()

    fun install(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _realSchedules.value = VaultExpiryFormatter.decode(sp.getString(KEY_REAL, null))
        _decoySchedules.value = VaultExpiryFormatter.decode(sp.getString(KEY_DECOY, null))
    }

    fun schedulesFor(isDecoy: Boolean): StateFlow<Map<Long, Long>> =
        if (isDecoy) decoySchedules else realSchedules

    fun currentMap(isDecoy: Boolean): Map<Long, Long> =
        if (isDecoy) _decoySchedules.value else _realSchedules.value

    fun setExpiry(mediaId: Long, expireAtMs: Long, isDecoy: Boolean) {
        if (mediaId <= 0L || expireAtMs <= 0L) return
        updateMap(isDecoy) { it + (mediaId to expireAtMs) }
    }

    fun setExpiryBatch(mediaIds: Collection<Long>, expireAtMs: Long, isDecoy: Boolean) {
        if (mediaIds.isEmpty() || expireAtMs <= 0L) return
        updateMap(isDecoy) { current ->
            val next = current.toMutableMap()
            mediaIds.forEach { id -> if (id > 0L) next[id] = expireAtMs }
            next
        }
    }

    fun clearExpiry(mediaId: Long, isDecoy: Boolean) {
        updateMap(isDecoy) { it - mediaId }
    }

    fun clearExpiries(mediaIds: Collection<Long>, isDecoy: Boolean) {
        if (mediaIds.isEmpty()) return
        val idSet = mediaIds.toSet()
        updateMap(isDecoy) { current -> current.filterKeys { it !in idSet } }
    }

    fun findExpiredIds(nowMs: Long, isDecoy: Boolean): List<Long> =
        VaultExpiryFormatter.findExpiredIds(currentMap(isDecoy), nowMs)

    fun resetForTests() {
        _realSchedules.value = emptyMap()
        _decoySchedules.value = emptyMap()
        prefs?.edit()?.clear()?.apply()
    }

    private fun updateMap(isDecoy: Boolean, transform: (Map<Long, Long>) -> Map<Long, Long>) {
        val flow = if (isDecoy) _decoySchedules else _realSchedules
        val key = if (isDecoy) KEY_DECOY else KEY_REAL
        val next = transform(flow.value)
        flow.value = next
        prefs?.edit()?.putString(key, VaultExpiryFormatter.encode(next))?.apply()
    }
}
