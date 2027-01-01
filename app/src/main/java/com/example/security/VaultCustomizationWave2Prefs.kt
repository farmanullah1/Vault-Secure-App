package com.example.security

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

internal fun encodePrefMap(map: Map<String, String>): String =
    map.entries.joinToString("\n") { (k, v) ->
        "${k.replace("=", " ").replace("\n", " ")}=${v.replace("\n", " ")}"
    }

internal fun decodePrefMap(raw: String?): Map<String, String> {
    if (raw.isNullOrBlank()) return emptyMap()
    val out = linkedMapOf<String, String>()
    raw.lineSequence().forEach { line ->
        val idx = line.indexOf('=')
        if (idx > 0) {
            val k = line.substring(0, idx).trim()
            val v = line.substring(idx + 1).trim()
            if (k.isNotEmpty() && v.isNotEmpty()) out[k] = v
        }
    }
    return out
}

internal object VaultCustomizationWave2Prefs {
    private const val K_PRIMARY = "w2_col_primary"
    private const val K_SECONDARY = "w2_col_secondary"
    private const val K_BG = "w2_col_bg"
    private const val K_SURFACE = "w2_col_surface"
    private const val K_TEXT = "w2_col_text"
    private const val K_PHOTOS = "w2_col_photos"
    private const val K_VIDEOS = "w2_col_videos"
    private const val K_AUDIO = "w2_col_audio"
    private const val K_FILES = "w2_col_files"
    private const val K_NOTES = "w2_col_notes"
    private const val K_AMOLED = "w2_amoled_black"
    private const val K_TAB_LABELS = "w2_tab_labels"
    private const val K_TAB_ICONS = "w2_tab_icons"
    private const val K_BADGE_STYLE = "w2_nav_badge"
    private const val K_TOP_CUSTOMIZE = "w2_top_customize"
    private const val K_HERO_STYLE = "w2_home_hero_style"
    private const val K_HOME_FOCUS = "w3_home_focus"
    private const val K_GREETING_TPL = "w2_home_greeting_tpl"
    private const val K_EDGE_SCRUB = "w2_edge_scrub"
    private const val K_NOTE_FONT = "w2_note_font"
    private const val K_NOTE_SPACING = "w2_note_spacing"
    private const val K_NOTE_PAPER = "w2_note_paper"
    private const val K_NOTE_PREVIEW = "w2_note_auto_preview"
    private const val K_AUDIO_STAGE = "w2_audio_stage"
    private const val K_AUDIO_VIZ = "w2_audio_viz"
    private const val K_AUDIO_TINT = "w2_audio_tint_cat"
    private const val K_CALC_SKIN = "w2_skin_calc"
    private const val K_NOTES_SKIN = "w2_skin_notes"
    private const val K_WEATHER_SKIN = "w2_skin_weather"
    private const val K_CLOCK_SKIN = "w2_skin_clock"
    private const val K_DT_TOP_ACTION = "w2_gesture_dt_top"
    private const val K_SET_FLAT = "w2_set_flat"
    private const val K_SET_SEARCH = "w2_set_search"
    private const val K_SET_PINNED = "w2_set_pinned"
    private const val K_DECOY_SEP = "w2_decoy_sep_theme"
    private const val K_DECOY_HUE = "w2_decoy_hue"
    private const val K_DECOY_DARK = "w2_decoy_force_dark"

    fun read(sp: SharedPreferences): VaultCustomizationWave2 {
        val decoyDarkInt = sp.getInt(K_DECOY_DARK, -1)
        return VaultCustomizationWave2(
            colors = ColorOverridesConfig(
                primaryHex = sp.getString(K_PRIMARY, null),
                secondaryHex = sp.getString(K_SECONDARY, null),
                bgHex = sp.getString(K_BG, null),
                surfaceHex = sp.getString(K_SURFACE, null),
                textHex = sp.getString(K_TEXT, null),
                photosHex = sp.getString(K_PHOTOS, null),
                videosHex = sp.getString(K_VIDEOS, null),
                audioHex = sp.getString(K_AUDIO, null),
                filesHex = sp.getString(K_FILES, null),
                notesHex = sp.getString(K_NOTES, null),
                amoledPureBlackOverride = sp.getBoolean(K_AMOLED, false)
            ),
            tabs = TabAppearanceConfig(
                customLabels = decodePrefMap(sp.getString(K_TAB_LABELS, null)),
                customIcons = decodePrefMap(sp.getString(K_TAB_ICONS, null)),
                navBadgeStyle = NavBadgeStyle.fromId(sp.getString(K_BADGE_STYLE, null)),
                showTopCustomizeButton = sp.getBoolean(K_TOP_CUSTOMIZE, true)
            ),
            screens = ScreenLayoutsConfig(
                homeHeroStyle = HomeHeroStyle.fromId(sp.getString(K_HERO_STYLE, null)),
                homeGreetingTemplate = sp.getString(K_GREETING_TPL, "") ?: "",
                showEdgeScrubBar = sp.getBoolean(K_EDGE_SCRUB, true),
                noteEditorFont = NoteEditorFont.fromId(sp.getString(K_NOTE_FONT, null)),
                noteLineSpacing = sp.getFloat(K_NOTE_SPACING, 1.35f),
                notePaperStyle = NotePaperStyle.fromId(sp.getString(K_NOTE_PAPER, null)),
                noteAutoPreviewMarkdown = sp.getBoolean(K_NOTE_PREVIEW, false),
                audioStageStyle = AudioStageStyle.fromId(sp.getString(K_AUDIO_STAGE, null)),
                audioShowVisualizer = sp.getBoolean(K_AUDIO_VIZ, true),
                audioTintUsesCategory = sp.getBoolean(K_AUDIO_TINT, false),
                homeFocusMode = sp.getBoolean(K_HOME_FOCUS, false)
            ),
            disguise = DisguiseSkinsConfig(
                calculatorSkin = CalculatorSkin.fromId(sp.getString(K_CALC_SKIN, null)),
                notesCoverSkin = NotesCoverSkin.fromId(sp.getString(K_NOTES_SKIN, null)),
                weatherCoverSkin = WeatherCoverSkin.fromId(sp.getString(K_WEATHER_SKIN, null)),
                clockCoverSkin = ClockCoverSkin.fromId(sp.getString(K_CLOCK_SKIN, null)),
                doubleTapTopBarAction = GestureAction.fromId(sp.getString(K_DT_TOP_ACTION, null))
            ),
            settingsHub = SettingsHubConfig(
                flatListLayout = sp.getBoolean(K_SET_FLAT, false),
                showSettingsSearch = sp.getBoolean(K_SET_SEARCH, true),
                pinnedCardIds = sp.getStringSet(K_SET_PINNED, emptySet()).orEmpty().toSet()
            ),
            decoyTheme = DecoyThemeConfig(
                separateThemeEnabled = sp.getBoolean(K_DECOY_SEP, false),
                decoyAccentHueDegrees = sp.getFloat(K_DECOY_HUE, 155f),
                decoyForceDark = when (decoyDarkInt) {
                    1 -> true
                    0 -> false
                    else -> null
                }
            )
        ).sanitized()
    }

    fun write(e: SharedPreferences.Editor, raw: VaultCustomizationWave2) {
        val s = raw.sanitized()
        e.putString(K_PRIMARY, s.colors.primaryHex)
        e.putString(K_SECONDARY, s.colors.secondaryHex)
        e.putString(K_BG, s.colors.bgHex)
        e.putString(K_SURFACE, s.colors.surfaceHex)
        e.putString(K_TEXT, s.colors.textHex)
        e.putString(K_PHOTOS, s.colors.photosHex)
        e.putString(K_VIDEOS, s.colors.videosHex)
        e.putString(K_AUDIO, s.colors.audioHex)
        e.putString(K_FILES, s.colors.filesHex)
        e.putString(K_NOTES, s.colors.notesHex)
        e.putBoolean(K_AMOLED, s.colors.amoledPureBlackOverride)
        e.putString(K_TAB_LABELS, encodePrefMap(s.tabs.customLabels))
        e.putString(K_TAB_ICONS, encodePrefMap(s.tabs.customIcons))
        e.putString(K_BADGE_STYLE, s.tabs.navBadgeStyle.id)
        e.putBoolean(K_TOP_CUSTOMIZE, s.tabs.showTopCustomizeButton)
        e.putString(K_HERO_STYLE, s.screens.homeHeroStyle.id)
        e.putString(K_GREETING_TPL, s.screens.homeGreetingTemplate)
        e.putBoolean(K_EDGE_SCRUB, s.screens.showEdgeScrubBar)
        e.putString(K_NOTE_FONT, s.screens.noteEditorFont.id)
        e.putFloat(K_NOTE_SPACING, s.screens.noteLineSpacing)
        e.putString(K_NOTE_PAPER, s.screens.notePaperStyle.id)
        e.putBoolean(K_NOTE_PREVIEW, s.screens.noteAutoPreviewMarkdown)
        e.putString(K_AUDIO_STAGE, s.screens.audioStageStyle.id)
        e.putBoolean(K_AUDIO_VIZ, s.screens.audioShowVisualizer)
        e.putBoolean(K_AUDIO_TINT, s.screens.audioTintUsesCategory)
        e.putBoolean(K_HOME_FOCUS, s.screens.homeFocusMode)
        e.putString(K_CALC_SKIN, s.disguise.calculatorSkin.id)
        e.putString(K_NOTES_SKIN, s.disguise.notesCoverSkin.id)
        e.putString(K_WEATHER_SKIN, s.disguise.weatherCoverSkin.id)
        e.putString(K_CLOCK_SKIN, s.disguise.clockCoverSkin.id)
        e.putString(K_DT_TOP_ACTION, s.disguise.doubleTapTopBarAction.id)
        e.putBoolean(K_SET_FLAT, s.settingsHub.flatListLayout)
        e.putBoolean(K_SET_SEARCH, s.settingsHub.showSettingsSearch)
        e.putStringSet(K_SET_PINNED, s.settingsHub.pinnedCardIds)
        e.putBoolean(K_DECOY_SEP, s.decoyTheme.separateThemeEnabled)
        e.putFloat(K_DECOY_HUE, s.decoyTheme.decoyAccentHueDegrees)
        e.putInt(K_DECOY_DARK, when (s.decoyTheme.decoyForceDark) { true -> 1; false -> 0; null -> -1 })
    }

    /** Export non-sensitive Wave 2 config (strictly omits decoyTheme). */
    fun toSafeJson(raw: VaultCustomizationWave2): JSONObject {
        val s = raw.sanitized()
        return JSONObject()
            .put("colors", JSONObject().apply {
                s.colors.primaryHex?.let { put("primaryHex", it) }
                s.colors.secondaryHex?.let { put("secondaryHex", it) }
                s.colors.bgHex?.let { put("bgHex", it) }
                s.colors.surfaceHex?.let { put("surfaceHex", it) }
                s.colors.textHex?.let { put("textHex", it) }
                s.colors.photosHex?.let { put("photosHex", it) }
                s.colors.videosHex?.let { put("videosHex", it) }
                s.colors.audioHex?.let { put("audioHex", it) }
                s.colors.filesHex?.let { put("filesHex", it) }
                s.colors.notesHex?.let { put("notesHex", it) }
                put("amoledPureBlackOverride", s.colors.amoledPureBlackOverride)
            })
            .put("tabs", JSONObject()
                .put("customLabels", JSONObject(s.tabs.customLabels))
                .put("customIcons", JSONObject(s.tabs.customIcons))
                .put("navBadgeStyle", s.tabs.navBadgeStyle.id)
                .put("showTopCustomizeButton", s.tabs.showTopCustomizeButton)
            )
            .put("screens", JSONObject()
                .put("homeHeroStyle", s.screens.homeHeroStyle.id)
                .put("homeGreetingTemplate", s.screens.homeGreetingTemplate)
                .put("showEdgeScrubBar", s.screens.showEdgeScrubBar)
                .put("noteEditorFont", s.screens.noteEditorFont.id)
                .put("noteLineSpacing", s.screens.noteLineSpacing.toDouble())
                .put("notePaperStyle", s.screens.notePaperStyle.id)
                .put("noteAutoPreviewMarkdown", s.screens.noteAutoPreviewMarkdown)
                .put("audioStageStyle", s.screens.audioStageStyle.id)
                .put("audioShowVisualizer", s.screens.audioShowVisualizer)
                .put("audioTintUsesCategory", s.screens.audioTintUsesCategory)
                .put("homeFocusMode", s.screens.homeFocusMode)
            )
            .put("disguise", JSONObject()
                .put("calculatorSkin", s.disguise.calculatorSkin.id)
                .put("notesCoverSkin", s.disguise.notesCoverSkin.id)
                .put("weatherCoverSkin", s.disguise.weatherCoverSkin.id)
                .put("clockCoverSkin", s.disguise.clockCoverSkin.id)
                .put("doubleTapTopBarAction", s.disguise.doubleTapTopBarAction.id)
            )
            .put("settingsHub", JSONObject()
                .put("flatListLayout", s.settingsHub.flatListLayout)
                .put("showSettingsSearch", s.settingsHub.showSettingsSearch)
                .put("pinnedCardIds", JSONArray(s.settingsHub.pinnedCardIds.toList()))
            )
    }

    /** Decode non-sensitive Wave 2 config from preset JSON (preserves local decoyTheme). */
    fun fromSafeJson(o: JSONObject?): VaultCustomizationWave2 {
        if (o == null) return VaultCustomizationWave2()
        val c = o.optJSONObject("colors")
        val t = o.optJSONObject("tabs")
        val sc = o.optJSONObject("screens")
        val d = o.optJSONObject("disguise")
        val h = o.optJSONObject("settingsHub")
        val pinned = buildSet {
            h?.optJSONArray("pinnedCardIds")?.let { arr ->
                for (i in 0 until arr.length()) add(arr.optString(i, ""))
            }
        }
        return VaultCustomizationWave2(
            colors = ColorOverridesConfig(
                primaryHex = c?.optString("primaryHex", "")?.ifBlank { null },
                secondaryHex = c?.optString("secondaryHex", "")?.ifBlank { null },
                bgHex = c?.optString("bgHex", "")?.ifBlank { null },
                surfaceHex = c?.optString("surfaceHex", "")?.ifBlank { null },
                textHex = c?.optString("textHex", "")?.ifBlank { null },
                photosHex = c?.optString("photosHex", "")?.ifBlank { null },
                videosHex = c?.optString("videosHex", "")?.ifBlank { null },
                audioHex = c?.optString("audioHex", "")?.ifBlank { null },
                filesHex = c?.optString("filesHex", "")?.ifBlank { null },
                notesHex = c?.optString("notesHex", "")?.ifBlank { null },
                amoledPureBlackOverride = c?.optBoolean("amoledPureBlackOverride", false) ?: false
            ),
            tabs = TabAppearanceConfig(
                customLabels = t?.optJSONObject("customLabels")?.toStringMap().orEmpty(),
                customIcons = t?.optJSONObject("customIcons")?.toStringMap().orEmpty(),
                navBadgeStyle = NavBadgeStyle.fromId(t?.optString("navBadgeStyle", null)),
                showTopCustomizeButton = t?.optBoolean("showTopCustomizeButton", true) ?: true
            ),
            screens = ScreenLayoutsConfig(
                homeHeroStyle = HomeHeroStyle.fromId(sc?.optString("homeHeroStyle", null)),
                homeGreetingTemplate = sc?.optString("homeGreetingTemplate", "") ?: "",
                showEdgeScrubBar = sc?.optBoolean("showEdgeScrubBar", true) ?: true,
                noteEditorFont = NoteEditorFont.fromId(sc?.optString("noteEditorFont", null)),
                noteLineSpacing = sc?.optDouble("noteLineSpacing", 1.35)?.toFloat() ?: 1.35f,
                notePaperStyle = NotePaperStyle.fromId(sc?.optString("notePaperStyle", null)),
                noteAutoPreviewMarkdown = sc?.optBoolean("noteAutoPreviewMarkdown", false) ?: false,
                audioStageStyle = AudioStageStyle.fromId(sc?.optString("audioStageStyle", null)),
                audioShowVisualizer = sc?.optBoolean("audioShowVisualizer", true) ?: true,
                audioTintUsesCategory = sc?.optBoolean("audioTintUsesCategory", false) ?: false,
                homeFocusMode = sc?.optBoolean("homeFocusMode", false) ?: false
            ),
            disguise = DisguiseSkinsConfig(
                calculatorSkin = CalculatorSkin.fromId(d?.optString("calculatorSkin", null)),
                notesCoverSkin = NotesCoverSkin.fromId(d?.optString("notesCoverSkin", null)),
                weatherCoverSkin = WeatherCoverSkin.fromId(d?.optString("weatherCoverSkin", null)),
                clockCoverSkin = ClockCoverSkin.fromId(d?.optString("clockCoverSkin", null)),
                doubleTapTopBarAction = GestureAction.fromId(d?.optString("doubleTapTopBarAction", null))
            ),
            settingsHub = SettingsHubConfig(
                flatListLayout = h?.optBoolean("flatListLayout", false) ?: false,
                showSettingsSearch = h?.optBoolean("showSettingsSearch", true) ?: true,
                pinnedCardIds = pinned
            )
        ).sanitized()
    }

    private fun JSONObject.toStringMap(): Map<String, String> = buildMap {
        keys().forEach { k ->
            val v = optString(k, "")
            if (v.isNotBlank()) put(k, v)
        }
    }
}
