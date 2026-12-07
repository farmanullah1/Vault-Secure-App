package com.example.data.prefs

import android.content.Context
import android.content.SharedPreferences
import com.example.core.DiagLog
import org.json.JSONArray
import org.json.JSONObject

data class SavedClockAlarm(
    val id: Int,
    val hour24: Int,
    val minute: Int,
    val label: String,
    val days: String,
    val isEnabled: Boolean
) {
    val displayTime12: String
        get() {
            val h = when {
                hour24 == 0 -> 12
                hour24 > 12 -> hour24 - 12
                else -> hour24
            }
            return String.format(java.util.Locale.US, "%02d:%02d", h, minute)
        }

    val period: String
        get() = if (hour24 < 12) "AM" else "PM"
}

data class SavedDecoyNote(
    val id: Long,
    val title: String,
    val snippet: String,
    val date: String,
    val category: String,
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

data class SavedCalcHistoryEntry(
    val id: Long,
    val expression: String,
    val result: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class SavedWeatherCity(
    val name: String,
    val region: String,
    val baseTempC: Int,
    val condition: String,
    val highC: Int,
    val lowC: Int,
    val humidityPercent: Int,
    val windKmh: Int,
    val aqi: Int,
    val uvLabel: String
)

/**
 * Session-persistent JSON-backed preferences store for all disguise cover apps,
 * media viewer queues, and document/note viewer bookmarks & notes.
 * Recovers gracefully from malformed JSON without crashing.
 */
class MiniAppStateStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("vault_miniapp_state_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_CLOCK_ALARMS = "clock_alarms_v1"
        private const val KEY_CLOCK_TIMER_PRESET_SEC = "clock_timer_preset_sec"
        private const val KEY_DECOY_NOTES = "decoy_notes_v1"
        private const val KEY_CALC_HISTORY = "calc_history_v1"
        private const val KEY_CALC_SCIENTIFIC = "calc_scientific_mode"
        private const val KEY_CALC_RADIANS = "calc_radians_mode"
        private const val KEY_WEATHER_SELECTED_CITY = "weather_selected_city"
        private const val KEY_WEATHER_USE_FAHRENHEIT = "weather_use_fahrenheit"
        private const val KEY_WEATHER_CUSTOM_CITIES = "weather_custom_cities_v1"
        private const val KEY_AUDIO_QUEUE_IDS = "audio_queue_ids_v1"
        private const val KEY_BROWSER_ADBLOCK = "browser_adblock_enabled"
        private const val KEY_BROWSER_HTTPS_ONLY = "browser_https_only_enabled"
        private const val KEY_BROWSER_TABS = "browser_tabs_v1"
        private const val KEY_BROWSER_SAVE_TABS = "browser_save_tabs_enabled"
        private const val KEY_FM_PINNED_DIRS = "fm_pinned_directory_ids_v1"
        private const val KEY_FM_FAVORITE_DIRS = "fm_favorite_directory_ids_v1"

        fun defaultAlarms(): List<SavedClockAlarm> = listOf(
            SavedClockAlarm(1, 6, 30, "Morning Routine", "Mon, Tue, Wed, Thu, Fri", true),
            SavedClockAlarm(2, 8, 15, "Weekend Workout", "Sat, Sun", false),
            SavedClockAlarm(3, 22, 45, "Nightly Wind Down", "Every day", true)
        )

        fun defaultDecoyNotes(): List<SavedDecoyNote> = listOf(
            SavedDecoyNote(
                id = 1L,
                title = "Weekly Grocery & Kitchen",
                snippet = "• Whole milk & oat milk\n• Extra virgin olive oil\n• Free-range eggs\n• Fresh spinach & avocados\n• Brown rice & whole grain bread",
                date = "Yesterday",
                category = "Personal",
                isPinned = true
            ),
            SavedDecoyNote(
                id = 2L,
                title = "Weekend Home Projects",
                snippet = "1. Organize study desk cable management\n2. Service air purifier filter\n3. Back up laptop work directory\n4. Order replacement water filter",
                date = "Oct 18",
                category = "Personal",
                isPinned = true
            ),
            SavedDecoyNote(
                id = 3L,
                title = "Meeting Highlights & Follow-up",
                snippet = "Sync with project design leads regarding mobile app responsive navigation. Confirm target SDK 36 compatibility and final release cut timeline.",
                date = "Oct 16",
                category = "Work"
            ),
            SavedDecoyNote(
                id = 4L,
                title = "Book Recommendations",
                snippet = "• Clean Architecture (Robert Martin)\n• Designing Data-Intensive Applications\n• The Pragmatic Programmer\n• Atomic Habits",
                date = "Oct 12",
                category = "Ideas"
            ),
            SavedDecoyNote(
                id = 5L,
                title = "Gym Workout Routine",
                snippet = "Mon: Chest & Triceps (Bench press, incline dumbbell, cable pushdown)\nWed: Back & Biceps (Pullups, lat pull, barbell rows)\nFri: Legs & Shoulders (Squats, lunges, OHP)",
                date = "Oct 05",
                category = "Personal"
            )
        )

        val PRESET_CITIES: List<SavedWeatherCity> = listOf(
            SavedWeatherCity("Sunnyvale", "CA", 24, "Partly Cloudy", 26, 15, 48, 14, 28, "Moderate (4)"),
            SavedWeatherCity("Karachi", "PK", 31, "Clear & Breezy", 33, 24, 62, 22, 56, "High (7)"),
            SavedWeatherCity("Lahore", "PK", 29, "Sunny Haze", 32, 20, 44, 11, 74, "High (6)"),
            SavedWeatherCity("Islamabad", "PK", 23, "Clear Sky", 25, 13, 39, 10, 32, "Moderate (4)"),
            SavedWeatherCity("London", "UK", 14, "Light Overcast", 16, 9, 71, 18, 22, "Low (2)"),
            SavedWeatherCity("Dubai", "UAE", 34, "Mostly Sunny", 36, 26, 38, 16, 44, "Very High (8)"),
            SavedWeatherCity("Tokyo", "JP", 19, "Crisp & Clear", 21, 12, 52, 13, 25, "Moderate (3)"),
            SavedWeatherCity("New York", "NY", 18, "Breezy Clouds", 20, 11, 55, 19, 31, "Moderate (4)")
        )
    }

    // --- Clock ---

    fun getClockAlarms(): List<SavedClockAlarm> {
        val raw = prefs.getString(KEY_CLOCK_ALARMS, null) ?: return defaultAlarms()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                SavedClockAlarm(
                    id = obj.optInt("id", i + 1),
                    hour24 = obj.optInt("hour24", 7).coerceIn(0, 23),
                    minute = obj.optInt("minute", 0).coerceIn(0, 59),
                    label = obj.optString("label", "Alarm"),
                    days = obj.optString("days", "Every day"),
                    isEnabled = obj.optBoolean("isEnabled", true)
                )
            }
        }.getOrElse {
            DiagLog.w("MiniAppStore", "Resetting corrupt clock alarms JSON")
            defaultAlarms()
        }
    }

    fun saveClockAlarms(alarms: List<SavedClockAlarm>) {
        val arr = JSONArray()
        alarms.forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id)
                put("hour24", a.hour24)
                put("minute", a.minute)
                put("label", a.label)
                put("days", a.days)
                put("isEnabled", a.isEnabled)
            })
        }
        prefs.edit().putString(KEY_CLOCK_ALARMS, arr.toString()).apply()
    }

    var clockTimerPresetSeconds: Int
        get() = prefs.getInt(KEY_CLOCK_TIMER_PRESET_SEC, 300).coerceIn(10, 35999)
        set(value) = prefs.edit().putInt(KEY_CLOCK_TIMER_PRESET_SEC, value.coerceIn(10, 35999)).apply()

    // --- Notes Cover ---

    fun getDecoyNotes(): List<SavedDecoyNote> {
        val raw = prefs.getString(KEY_DECOY_NOTES, null) ?: return defaultDecoyNotes()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                SavedDecoyNote(
                    id = obj.optLong("id", (i + 1).toLong()),
                    title = obj.optString("title", "Untitled"),
                    snippet = obj.optString("snippet", ""),
                    date = obj.optString("date", "Today"),
                    category = obj.optString("category", "Personal"),
                    isPinned = obj.optBoolean("isPinned", false),
                    updatedAt = obj.optLong("updatedAt", 0L)
                )
            }
        }.getOrElse {
            DiagLog.w("MiniAppStore", "Resetting corrupt decoy notes JSON")
            defaultDecoyNotes()
        }
    }

    fun saveDecoyNotes(notes: List<SavedDecoyNote>) {
        val arr = JSONArray()
        notes.forEach { n ->
            arr.put(JSONObject().apply {
                put("id", n.id)
                put("title", n.title)
                put("snippet", n.snippet)
                put("date", n.date)
                put("category", n.category)
                put("isPinned", n.isPinned)
                put("updatedAt", n.updatedAt)
            })
        }
        prefs.edit().putString(KEY_DECOY_NOTES, arr.toString()).apply()
    }

    // --- Calculator Cover ---

    fun getCalcHistory(): List<SavedCalcHistoryEntry> {
        val raw = prefs.getString(KEY_CALC_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                val expr = obj.optString("expression", "")
                val res = obj.optString("result", "")
                if (expr.isBlank() || res.isBlank()) return@mapNotNull null
                SavedCalcHistoryEntry(
                    id = obj.optLong("id", i.toLong()),
                    expression = expr,
                    result = res,
                    timestamp = obj.optLong("timestamp", 0L)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveCalcHistory(history: List<SavedCalcHistoryEntry>) {
        val arr = JSONArray()
        history.take(50).forEach { h ->
            arr.put(JSONObject().apply {
                put("id", h.id)
                put("expression", h.expression)
                put("result", h.result)
                put("timestamp", h.timestamp)
            })
        }
        prefs.edit().putString(KEY_CALC_HISTORY, arr.toString()).apply()
    }

    var isCalcScientific: Boolean
        get() = prefs.getBoolean(KEY_CALC_SCIENTIFIC, false)
        set(value) = prefs.edit().putBoolean(KEY_CALC_SCIENTIFIC, value).apply()

    var isCalcRadians: Boolean
        get() = prefs.getBoolean(KEY_CALC_RADIANS, false)
        set(value) = prefs.edit().putBoolean(KEY_CALC_RADIANS, value).apply()

    // --- Weather Cover ---

    var selectedWeatherCityName: String
        get() = prefs.getString(KEY_WEATHER_SELECTED_CITY, "Sunnyvale") ?: "Sunnyvale"
        set(value) = prefs.edit().putString(KEY_WEATHER_SELECTED_CITY, value).apply()

    var weatherUseFahrenheit: Boolean
        get() = prefs.getBoolean(KEY_WEATHER_USE_FAHRENHEIT, false)
        set(value) = prefs.edit().putBoolean(KEY_WEATHER_USE_FAHRENHEIT, value).apply()

    fun getCustomWeatherCities(): List<SavedWeatherCity> {
        val raw = prefs.getString(KEY_WEATHER_CUSTOM_CITIES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val name = o.optString("name", "").trim()
                if (name.isBlank()) return@mapNotNull null
                SavedWeatherCity(
                    name = name,
                    region = o.optString("region", "Local"),
                    baseTempC = o.optInt("baseTempC", 22),
                    condition = o.optString("condition", "Partly Cloudy"),
                    highC = o.optInt("highC", 25),
                    lowC = o.optInt("lowC", 15),
                    humidityPercent = o.optInt("humidityPercent", 50),
                    windKmh = o.optInt("windKmh", 12),
                    aqi = o.optInt("aqi", 32),
                    uvLabel = o.optString("uvLabel", "Moderate (4)")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun addCustomWeatherCity(city: SavedWeatherCity) {
        val existing = getCustomWeatherCities().filterNot { it.name.equals(city.name, ignoreCase = true) }
        val updated = (listOf(city) + existing).take(12)
        val arr = JSONArray()
        updated.forEach { c ->
            arr.put(JSONObject().apply {
                put("name", c.name)
                put("region", c.region)
                put("baseTempC", c.baseTempC)
                put("condition", c.condition)
                put("highC", c.highC)
                put("lowC", c.lowC)
                put("humidityPercent", c.humidityPercent)
                put("windKmh", c.windKmh)
                put("aqi", c.aqi)
                put("uvLabel", c.uvLabel)
            })
        }
        prefs.edit().putString(KEY_WEATHER_CUSTOM_CITIES, arr.toString()).apply()
    }

    // --- Audio Queue ---

    fun getAudioQueueIds(): List<Long> {
        val raw = prefs.getString(KEY_AUDIO_QUEUE_IDS, null) ?: return emptyList()
        return raw.split(",").mapNotNull { it.trim().toLongOrNull() }
    }

    fun saveAudioQueueIds(ids: List<Long>) {
        prefs.edit().putString(KEY_AUDIO_QUEUE_IDS, ids.joinToString(",")).apply()
    }

    // --- Note & PDF Viewer Bookmarks & Notes ---

    fun getDocumentBookmarks(mediaId: Long): Set<Int> {
        val raw = prefs.getString("doc_bookmarks_$mediaId", null) ?: return emptySet()
        return raw.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    }

    fun saveDocumentBookmarks(mediaId: Long, indices: Set<Int>) {
        prefs.edit().putString("doc_bookmarks_$mediaId", indices.sorted().joinToString(",")).apply()
    }

    fun getPdfPageNotes(mediaId: Long): Map<Int, String> {
        val raw = prefs.getString("pdf_page_notes_$mediaId", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = mutableMapOf<Int, String>()
            obj.keys().forEach { key ->
                val page = key.toIntOrNull()
                val text = obj.optString(key, "")
                if (page != null && text.isNotBlank()) {
                    result[page] = text
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    fun savePdfPageNote(mediaId: Long, pageIndex: Int, note: String) {
        val current = getPdfPageNotes(mediaId).toMutableMap()
        if (note.isBlank()) {
            current.remove(pageIndex)
        } else {
            current[pageIndex] = note.trim()
        }
        val obj = JSONObject()
        current.forEach { (k, v) -> obj.put(k.toString(), v) }
        prefs.edit().putString("pdf_page_notes_$mediaId", obj.toString()).apply()
    }

    fun clearDocumentState(mediaId: Long) {
        prefs.edit()
            .remove("doc_bookmarks_$mediaId")
            .remove("pdf_page_notes_$mediaId")
            .apply()
    }

    // --- Private Browser ---

    var isBrowserAdBlockEnabled: Boolean
        get() = prefs.getBoolean(KEY_BROWSER_ADBLOCK, true)
        set(value) = prefs.edit().putBoolean(KEY_BROWSER_ADBLOCK, value).apply()

    var isBrowserHttpsOnlyEnabled: Boolean
        get() = prefs.getBoolean(KEY_BROWSER_HTTPS_ONLY, true)
        set(value) = prefs.edit().putBoolean(KEY_BROWSER_HTTPS_ONLY, value).apply()

    var isBrowserSaveTabsEnabled: Boolean
        get() = prefs.getBoolean(KEY_BROWSER_SAVE_TABS, true)
        set(value) = prefs.edit().putBoolean(KEY_BROWSER_SAVE_TABS, value).apply()

    fun getSavedBrowserTabs(): List<Pair<String, String>> {
        if (!isBrowserSaveTabsEnabled) return emptyList()
        val raw = prefs.getString(KEY_BROWSER_TABS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val url = o.optString("url", "")
                val title = o.optString("title", "New Tab")
                if (url.startsWith("http://") || url.startsWith("https://")) title to url else null
            }
        }.getOrDefault(emptyList())
    }

    fun saveBrowserTabs(tabs: List<Pair<String, String>>) {
        if (!isBrowserSaveTabsEnabled) {
            clearSavedBrowserTabs()
            return
        }
        val arr = JSONArray()
        tabs.take(12).forEach { (title, url) ->
            arr.put(JSONObject().apply {
                put("title", title)
                put("url", url)
            })
        }
        prefs.edit().putString(KEY_BROWSER_TABS, arr.toString()).apply()
    }

    fun clearSavedBrowserTabs() {
        prefs.edit().remove(KEY_BROWSER_TABS).apply()
    }

    // --- File Manager Pinned & Favorite Directories ---

    fun getPinnedDirectoryIds(): Set<Long> {
        val raw = prefs.getString(KEY_FM_PINNED_DIRS, null) ?: return emptySet()
        return raw.split(",").mapNotNull { it.trim().toLongOrNull() }.toSet()
    }

    fun savePinnedDirectoryIds(ids: Set<Long>) {
        prefs.edit().putString(KEY_FM_PINNED_DIRS, ids.sorted().joinToString(",")).apply()
    }

    fun getFavoriteDirectoryIds(): Set<Long> {
        val raw = prefs.getString(KEY_FM_FAVORITE_DIRS, null) ?: return emptySet()
        return raw.split(",").mapNotNull { it.trim().toLongOrNull() }.toSet()
    }

    fun saveFavoriteDirectoryIds(ids: Set<Long>) {
        prefs.edit().putString(KEY_FM_FAVORITE_DIRS, ids.sorted().joinToString(",")).apply()
    }
}
