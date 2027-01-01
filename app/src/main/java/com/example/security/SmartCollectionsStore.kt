package com.example.security

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class SavedSearchFilter(
    val id: String,
    val name: String,
    val query: String
)

/**
 * Offline store for user-saved search filters with strict real/decoy isolation.
 * Real vault filters never appear in decoy mode and vice versa.
 */
object SmartCollectionsStore {
    private const val PREFS_NAME = "smart_collections_prefs"
    private const val KEY_REAL_FILTERS = "saved_filters_real"
    private const val KEY_DECOY_FILTERS = "saved_filters_decoy"
    private const val MAX_FILTERS = 12
    private const val MAX_NAME_LEN = 24
    private const val MAX_QUERY_LEN = 120

    private var prefs: SharedPreferences? = null

    private val _realFilters = MutableStateFlow<List<SavedSearchFilter>>(emptyList())
    val realFilters: StateFlow<List<SavedSearchFilter>> = _realFilters.asStateFlow()

    private val _decoyFilters = MutableStateFlow<List<SavedSearchFilter>>(emptyList())
    val decoyFilters: StateFlow<List<SavedSearchFilter>> = _decoyFilters.asStateFlow()

    fun install(context: Context) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        _realFilters.value = readList(sp, KEY_REAL_FILTERS)
        _decoyFilters.value = readList(sp, KEY_DECOY_FILTERS)
    }

    fun filtersFlow(isDecoy: Boolean): StateFlow<List<SavedSearchFilter>> =
        if (isDecoy) decoyFilters else realFilters

    fun saveFilter(name: String, query: String, isDecoy: Boolean): SavedSearchFilter? {
        val cleanName = name.trim().take(MAX_NAME_LEN)
        val cleanQuery = query.trim().take(MAX_QUERY_LEN)
        if (cleanName.isEmpty() || cleanQuery.isEmpty()) return null

        val targetFlow = if (isDecoy) _decoyFilters else _realFilters
        val current = targetFlow.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.query.equals(cleanQuery, ignoreCase = true) }
        val entry = SavedSearchFilter(
            id = if (existingIdx >= 0) current[existingIdx].id else UUID.randomUUID().toString(),
            name = cleanName,
            query = cleanQuery
        )
        if (existingIdx >= 0) current.removeAt(existingIdx)
        current.add(0, entry)
        val trimmed = current.take(MAX_FILTERS)
        targetFlow.value = trimmed
        persist(if (isDecoy) KEY_DECOY_FILTERS else KEY_REAL_FILTERS, trimmed)
        return entry
    }

    fun removeFilter(id: String, isDecoy: Boolean) {
        val targetFlow = if (isDecoy) _decoyFilters else _realFilters
        val next = targetFlow.value.filterNot { it.id == id }
        targetFlow.value = next
        persist(if (isDecoy) KEY_DECOY_FILTERS else KEY_REAL_FILTERS, next)
    }

    fun clearAll(isDecoy: Boolean) {
        val targetFlow = if (isDecoy) _decoyFilters else _realFilters
        targetFlow.value = emptyList()
        persist(if (isDecoy) KEY_DECOY_FILTERS else KEY_REAL_FILTERS, emptyList())
    }

    private fun persist(key: String, list: List<SavedSearchFilter>) {
        val arr = JSONArray()
        list.forEach { item ->
            arr.put(
                JSONObject()
                    .put("id", item.id)
                    .put("name", item.name)
                    .put("query", item.query)
            )
        }
        prefs?.edit()?.putString(key, arr.toString())?.apply()
    }

    private fun readList(sp: SharedPreferences, key: String): List<SavedSearchFilter> {
        val raw = sp.getString(key, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val name = obj.optString("name").trim().take(MAX_NAME_LEN)
                    val query = obj.optString("query").trim().take(MAX_QUERY_LEN)
                    if (name.isNotEmpty() && query.isNotEmpty()) {
                        add(SavedSearchFilter(id = id, name = name, query = query))
                    }
                }
            }.take(MAX_FILTERS)
        }.getOrDefault(emptyList())
    }
}
