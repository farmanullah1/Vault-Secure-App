package com.example.security

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Offline store tracking pinned vault note IDs without altering the Room v21 schema.
 * Decoy notes (negative IDs) and real notes are tracked in separate preference keys.
 */
object VaultNotePinsStore {
    private const val PREFS_NAME = "vault_note_pins_prefs"
    private const val KEY_REAL_PINS = "pinned_note_ids_real"
    private const val KEY_DECOY_PINS = "pinned_note_ids_decoy"

    private var prefs: SharedPreferences? = null

    private val _pinnedRealIds = MutableStateFlow<Set<Long>>(emptySet())
    val pinnedRealIds: StateFlow<Set<Long>> = _pinnedRealIds.asStateFlow()

    private val _pinnedDecoyIds = MutableStateFlow<Set<Long>>(emptySet())
    val pinnedDecoyIds: StateFlow<Set<Long>> = _pinnedDecoyIds.asStateFlow()

    fun install(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _pinnedRealIds.value = readIds(sp, KEY_REAL_PINS)
        _pinnedDecoyIds.value = readIds(sp, KEY_DECOY_PINS)
    }

    fun pinnedIdsFlow(isDecoy: Boolean): StateFlow<Set<Long>> =
        if (isDecoy) pinnedDecoyIds else pinnedRealIds

    fun isPinned(noteId: Long): Boolean =
        if (noteId < 0L) noteId in _pinnedDecoyIds.value else noteId in _pinnedRealIds.value

    fun togglePin(noteId: Long): Boolean {
        val isDecoy = noteId < 0L
        val targetFlow = if (isDecoy) _pinnedDecoyIds else _pinnedRealIds
        val key = if (isDecoy) KEY_DECOY_PINS else KEY_REAL_PINS
        val next = targetFlow.value.toMutableSet()
        val nowPinned = if (noteId in next) {
            next.remove(noteId)
            false
        } else {
            next.add(noteId)
            true
        }
        targetFlow.value = next
        prefs?.edit()?.putStringSet(key, next.map { it.toString() }.toSet())?.apply()
        return nowPinned
    }

    fun clearAll(isDecoy: Boolean) {
        val targetFlow = if (isDecoy) _pinnedDecoyIds else _pinnedRealIds
        val key = if (isDecoy) KEY_DECOY_PINS else KEY_REAL_PINS
        targetFlow.value = emptySet()
        prefs?.edit()?.remove(key)?.apply()
    }

    private fun readIds(sp: SharedPreferences, key: String): Set<Long> =
        sp.getStringSet(key, emptySet())
            ?.mapNotNull { it.toLongOrNull() }
            ?.toSet()
            .orEmpty()
}
