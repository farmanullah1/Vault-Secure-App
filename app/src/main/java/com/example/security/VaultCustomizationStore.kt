package com.example.security

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.util.Haptics
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class CornerProfile(
    val label: String,
    val cardRadius: Dp,
    val buttonRadius: Dp,
    val chipRadius: Dp
) {
    SHARP("Sharp", 8.dp, 8.dp, 6.dp),
    BALANCED("Balanced", 20.dp, 16.dp, 12.dp),
    SOFT("Soft", 28.dp, 24.dp, 18.dp)
}

enum class DensityProfile(
    val label: String,
    val cardPaddingDp: Int,
    val sectionGapDp: Int,
    val rowSpacingDp: Int
) {
    COMPACT("Compact", 12, 10, 6),
    BALANCED("Balanced", 16, 16, 10),
    SPACIOUS("Spacious", 20, 20, 14)
}

enum class PanicAction(val label: String, val subtitle: String) {
    LOCK_COVER("Lock to Cover", "Immediately snap back to disguise screen"),
    PAUSE_AND_LOCK("Pause & Lock", "Silence media playback then lock vault"),
    OPEN_DECOY("Switch to Decoy", "Show decoy vault (falls back to Lock if unset)")
}

data class VaultCustomizationState(
    // Visual overrides
    val customAccentHueEnabled: Boolean = false,
    val customAccentHueDegrees: Float = 210f,
    val cornerProfile: CornerProfile = CornerProfile.BALANCED,
    val densityProfile: DensityProfile = DensityProfile.BALANCED,
    // Navigation & quick actions
    val bottomTabOrder: List<String> = VaultCustomizationDefaults.DEFAULT_BOTTOM_TABS,
    val hiddenBottomTabs: Set<String> = emptySet(),
    val landingTabKey: String = "ALL",
    val quickActionOrder: List<String> = VaultCustomizationDefaults.DEFAULT_QUICK_ACTIONS,
    val hiddenQuickActions: Set<String> = emptySet(),
    // Per-folder thumbnail privacy & grid
    val folderThumbOverrides: Map<String, String> = emptyMap(),
    val galleryGridColumns: Int = 0, // 0 = Auto, 2..4 = fixed
    val showGridCaptions: Boolean = true,
    // Disguise cover branding & trigger tuning
    val coverTitleOverrides: Map<String, String> = emptyMap(),
    val clockUnlockTapCount: Int = 4,
    val coverLongPressMs: Long = 800L,
    val weatherTempUnit: String = "C",
    // Watermark & export defaults
    val watermarkCustomText: String = "SECURE VAULT",
    val watermarkShowTimestamp: Boolean = true,
    val watermarkOpacity: Float = 0.08f,
    val watermarkAngleDeg: Float = -25f,
    val exportDefaultFolder: String = "Default",
    val exportFilePrefix: String = "VAULT_",
    // Panic gestures & haptics
    val shakePanicAction: PanicAction = PanicAction.LOCK_COVER,
    val flipPanicAction: PanicAction = PanicAction.LOCK_COVER,
    val hapticLevel: Haptics.Level = Haptics.Level.LIGHT,
    // Post-unlock ease-of-use preferences (strictly non-sensitive display keys)
    val isSimpleMode: Boolean = false,
    val resumeLastTabEnabled: Boolean = false,
    val lastPrimaryTabKey: String = "ALL",
    val autoPromptBiometric: Boolean = true,
    val confirmTrashPermanentDelete: Boolean = true,
    val recentSearchQueries: List<String> = emptyList(),
    // Extended visual, layout, lock/decoy, and media viewer customization suite
    val extras: VaultCustomizationExtras = VaultCustomizationExtras(),
    // Wave 2: hex color overrides, tab icons/labels, per-screen layouts, disguise skins, settings hub & decoy theme
    val wave2: VaultCustomizationWave2 = VaultCustomizationWave2()
)

object VaultCustomizationDefaults {
    val DEFAULT_BOTTOM_TABS = listOf("ALL", "PHOTOS", "FILES", "ALBUMS", "SETTINGS")
    val PROTECTED_BOTTOM_TABS = setOf("ALL", "SETTINGS")
    val DEFAULT_QUICK_ACTIONS = listOf(
        "qa_import", "qa_camera", "qa_scanner", "qa_pdf_studio",
        "qa_calendar", "qa_privacy_audit", "qa_gallery", "qa_files",
        "qa_wallet", "qa_browser"
    )
}

object VaultCustomizationRules {
    fun sanitizeBottomTabOrder(raw: List<String>): List<String> {
        val valid = raw.filter { it in VaultCustomizationDefaults.DEFAULT_BOTTOM_TABS }.distinct()
        val missing = VaultCustomizationDefaults.DEFAULT_BOTTOM_TABS.filter { it !in valid }
        return valid + missing
    }

    fun sanitizeHiddenBottomTabs(raw: Set<String>): Set<String> =
        raw.filter {
            it in VaultCustomizationDefaults.DEFAULT_BOTTOM_TABS &&
                it !in VaultCustomizationDefaults.PROTECTED_BOTTOM_TABS
        }.toSet()

    fun sanitizeLandingTab(raw: String, hiddenTabs: Set<String>): String {
        val cleanHidden = sanitizeHiddenBottomTabs(hiddenTabs)
        return if (raw in VaultCustomizationDefaults.DEFAULT_BOTTOM_TABS && raw !in cleanHidden) {
            raw
        } else {
            "ALL"
        }
    }

    private val RESUMABLE_PRIMARY_TABS = setOf("ALL", "PHOTOS", "FILES", "ALBUMS")

    fun sanitizePrimaryTabKey(raw: String, hiddenTabs: Set<String>): String {
        val cleanHidden = sanitizeHiddenBottomTabs(hiddenTabs)
        val normalized = if (raw == "VIDEOS") "PHOTOS" else raw
        return if (normalized in RESUMABLE_PRIMARY_TABS && normalized !in cleanHidden) {
            normalized
        } else {
            "ALL"
        }
    }

    fun resolveUnlockTabKey(state: VaultCustomizationState, isDecoy: Boolean): String {
        if (isDecoy) return "ALL"
        return if (state.resumeLastTabEnabled) {
            sanitizePrimaryTabKey(state.lastPrimaryTabKey, state.hiddenBottomTabs)
        } else {
            sanitizeLandingTab(state.landingTabKey, state.hiddenBottomTabs)
        }
    }

    fun sanitizeQuickActionOrder(raw: List<String>): List<String> {
        val valid = raw.filter { it in VaultCustomizationDefaults.DEFAULT_QUICK_ACTIONS }.distinct()
        val missing = VaultCustomizationDefaults.DEFAULT_QUICK_ACTIONS.filter { it !in valid }
        return valid + missing
    }

    fun sanitizeExportPrefix(raw: String): String =
        raw.replace(Regex("[\\\\/:*?\"<>|\\r\\n\\t]+"), "_")
            .trim()
            .take(24)

    fun resolvePanicAction(configured: PanicAction, hasDecoyPin: Boolean): PanicAction =
        if (configured == PanicAction.OPEN_DECOY && !hasDecoyPin) PanicAction.LOCK_COVER
        else configured

    fun customAccentColors(hueDegrees: Float, isDark: Boolean, saturation: Float = 0.78f): Pair<Color, Color> {
        val h = ((hueDegrees % 360f) + 360f) % 360f
        val secondaryHue = (h + 32f) % 360f
        val sat = saturation.coerceIn(0.35f, 1.0f)
        val secSat = (sat - 0.06f).coerceIn(0.30f, 1.0f)
        return if (isDark) {
            Color.hsl(h, sat, 0.62f) to Color.hsl(secondaryHue, secSat, 0.68f)
        } else {
            Color.hsl(h, sat, 0.42f) to Color.hsl(secondaryHue, secSat, 0.46f)
        }
    }

    fun formatExportName(prefix: String, baseName: String, extension: String): String {
        val safePrefix = sanitizeExportPrefix(prefix)
        val safeBase = baseName
            .replace(Regex("[\\\\/:*?\"<>|\\r\\n\\t]+"), "_")
            .trim()
            .ifBlank { "document" }
            .take(64)
        val ext = extension.trim().trimStart('.').ifBlank { "pdf" }
        val combined = if (safePrefix.isNotEmpty() && !safeBase.startsWith(safePrefix, ignoreCase = true)) {
            "$safePrefix$safeBase"
        } else {
            safeBase
        }
        return if (combined.endsWith(".$ext", ignoreCase = true)) combined else "$combined.$ext"
    }
}

val LocalVaultCustomization = staticCompositionLocalOf { VaultCustomizationState() }

/**
 * Lightweight, zero-migration SharedPreferences store powering all Vault Customization Suite
 * settings across Appearance Studio, Settings Hub, navigation chrome, watermark overlay,
 * cover branding, panic actions, and haptics.
 */
object VaultCustomizationStore {
    private const val PREFS_NAME = "vault_customization_prefs"

    private const val KEY_ACCENT_HUE_ENABLED = "accent_hue_enabled"
    private const val KEY_ACCENT_HUE = "accent_hue_degrees"
    private const val KEY_CORNER_PROFILE = "corner_profile"
    private const val KEY_DENSITY_PROFILE = "density_profile"
    private const val KEY_TAB_ORDER = "bottom_tab_order"
    private const val KEY_HIDDEN_TABS = "hidden_bottom_tabs"
    private const val KEY_LANDING_TAB = "landing_tab"
    private const val KEY_QA_ORDER = "quick_action_order"
    private const val KEY_HIDDEN_QA = "hidden_quick_actions"
    private const val KEY_FOLDER_THUMBS = "folder_thumb_overrides"
    private const val KEY_GRID_COLUMNS = "gallery_grid_columns"
    private const val KEY_SHOW_CAPTIONS = "show_grid_captions"
    private const val KEY_COVER_TITLES = "cover_title_overrides"
    private const val KEY_CLOCK_TAPS = "clock_unlock_taps"
    private const val KEY_LONG_PRESS_MS = "cover_long_press_ms"
    private const val KEY_WEATHER_UNIT = "weather_temp_unit"
    private const val KEY_WM_TEXT = "watermark_custom_text"
    private const val KEY_WM_TIMESTAMP = "watermark_show_timestamp"
    private const val KEY_WM_OPACITY = "watermark_opacity"
    private const val KEY_WM_ANGLE = "watermark_angle_deg"
    private const val KEY_EXPORT_FOLDER = "export_default_folder"
    private const val KEY_EXPORT_PREFIX = "export_file_prefix"
    private const val KEY_SHAKE_ACTION = "shake_panic_action"
    private const val KEY_FLIP_ACTION = "flip_panic_action"
    private const val KEY_HAPTIC_LEVEL = "haptic_level"
    private const val KEY_SIMPLE_MODE = "ux_simple_mode"
    private const val KEY_RESUME_LAST_TAB = "ux_resume_last_tab"
    private const val KEY_LAST_PRIMARY_TAB = "ux_last_primary_tab"
    private const val KEY_AUTO_PROMPT_BIO = "ux_auto_prompt_biometric"
    private const val KEY_CONFIRM_TRASH_DELETE = "ux_confirm_trash_delete"
    private const val KEY_RECENT_SEARCHES = "ux_recent_searches"

    private const val PRESETS_PREFS_NAME = "vault_customization_presets"
    private const val KEY_USER_PRESETS = "saved_user_presets_json"

    private var prefs: SharedPreferences? = null
    private var presetsPrefs: SharedPreferences? = null
    private val _state = MutableStateFlow(VaultCustomizationState())
    val state: StateFlow<VaultCustomizationState> = _state.asStateFlow()
    private val _savedPresets = MutableStateFlow<List<SavedVaultPreset>>(emptyList())
    val savedPresets: StateFlow<List<SavedVaultPreset>> = _savedPresets.asStateFlow()

    val current: VaultCustomizationState get() = _state.value

    fun install(context: Context) {
        val app = context.applicationContext
        val sp = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val pp = app.getSharedPreferences(PRESETS_PREFS_NAME, Context.MODE_PRIVATE)
        prefs = sp
        presetsPrefs = pp
        val loaded = readFrom(sp)
        _state.value = loaded
        _savedPresets.value = VaultCustomizationPresets.decodeUserPresets(pp.getString(KEY_USER_PRESETS, null))
        Haptics.level = loaded.hapticLevel
    }

    private fun readFrom(sp: SharedPreferences): VaultCustomizationState {
        val hiddenTabs = VaultCustomizationRules.sanitizeHiddenBottomTabs(
            sp.getStringSet(KEY_HIDDEN_TABS, emptySet()).orEmpty()
        )
        val tabOrder = VaultCustomizationRules.sanitizeBottomTabOrder(
            sp.getString(KEY_TAB_ORDER, null)?.split(",")?.filter { it.isNotBlank() }.orEmpty()
        )
        val qaOrder = VaultCustomizationRules.sanitizeQuickActionOrder(
            sp.getString(KEY_QA_ORDER, null)?.split(",")?.filter { it.isNotBlank() }.orEmpty()
        )
        val landing = VaultCustomizationRules.sanitizeLandingTab(
            sp.getString(KEY_LANDING_TAB, "ALL") ?: "ALL",
            hiddenTabs
        )
        val corner = CornerProfile.entries.firstOrNull {
            it.name == sp.getString(KEY_CORNER_PROFILE, CornerProfile.BALANCED.name)
        } ?: CornerProfile.BALANCED
        val density = DensityProfile.entries.firstOrNull {
            it.name == sp.getString(KEY_DENSITY_PROFILE, DensityProfile.BALANCED.name)
        } ?: DensityProfile.BALANCED
        val shake = PanicAction.entries.firstOrNull {
            it.name == sp.getString(KEY_SHAKE_ACTION, PanicAction.LOCK_COVER.name)
        } ?: PanicAction.LOCK_COVER
        val flip = PanicAction.entries.firstOrNull {
            it.name == sp.getString(KEY_FLIP_ACTION, PanicAction.LOCK_COVER.name)
        } ?: PanicAction.LOCK_COVER
        val haptics = Haptics.Level.entries.firstOrNull {
            it.name == sp.getString(KEY_HAPTIC_LEVEL, Haptics.Level.LIGHT.name)
        } ?: Haptics.Level.LIGHT

        return VaultCustomizationState(
            customAccentHueEnabled = sp.getBoolean(KEY_ACCENT_HUE_ENABLED, false),
            customAccentHueDegrees = sp.getFloat(KEY_ACCENT_HUE, 210f).coerceIn(0f, 360f),
            cornerProfile = corner,
            densityProfile = density,
            bottomTabOrder = tabOrder,
            hiddenBottomTabs = hiddenTabs,
            landingTabKey = landing,
            quickActionOrder = qaOrder,
            hiddenQuickActions = sp.getStringSet(KEY_HIDDEN_QA, emptySet()).orEmpty().toSet(),
            folderThumbOverrides = decodeMap(sp.getString(KEY_FOLDER_THUMBS, null)),
            galleryGridColumns = sp.getInt(KEY_GRID_COLUMNS, 0).let { if (it in 2..4) it else 0 },
            showGridCaptions = sp.getBoolean(KEY_SHOW_CAPTIONS, true),
            coverTitleOverrides = decodeMap(sp.getString(KEY_COVER_TITLES, null)),
            clockUnlockTapCount = sp.getInt(KEY_CLOCK_TAPS, 4).coerceIn(3, 6),
            coverLongPressMs = sp.getLong(KEY_LONG_PRESS_MS, 800L).coerceIn(600L, 1800L),
            weatherTempUnit = if (sp.getString(KEY_WEATHER_UNIT, "C") == "F") "F" else "C",
            watermarkCustomText = (sp.getString(KEY_WM_TEXT, "SECURE VAULT") ?: "SECURE VAULT").take(40),
            watermarkShowTimestamp = sp.getBoolean(KEY_WM_TIMESTAMP, true),
            watermarkOpacity = sp.getFloat(KEY_WM_OPACITY, 0.08f).coerceIn(0.04f, 0.35f),
            watermarkAngleDeg = sp.getFloat(KEY_WM_ANGLE, -25f).coerceIn(-45f, 45f),
            exportDefaultFolder = (sp.getString(KEY_EXPORT_FOLDER, "Default") ?: "Default").ifBlank { "Default" },
            exportFilePrefix = VaultCustomizationRules.sanitizeExportPrefix(
                sp.getString(KEY_EXPORT_PREFIX, "VAULT_") ?: "VAULT_"
            ),
            shakePanicAction = shake,
            flipPanicAction = flip,
            hapticLevel = haptics,
            isSimpleMode = sp.getBoolean(KEY_SIMPLE_MODE, false),
            resumeLastTabEnabled = sp.getBoolean(KEY_RESUME_LAST_TAB, false),
            lastPrimaryTabKey = VaultCustomizationRules.sanitizePrimaryTabKey(
                sp.getString(KEY_LAST_PRIMARY_TAB, "ALL") ?: "ALL",
                hiddenTabs
            ),
            autoPromptBiometric = sp.getBoolean(KEY_AUTO_PROMPT_BIO, true),
            confirmTrashPermanentDelete = sp.getBoolean(KEY_CONFIRM_TRASH_DELETE, true),
            recentSearchQueries = com.example.data.health.RecentSearchRules.sanitizeStored(
                sp.getString(KEY_RECENT_SEARCHES, null)
            ),
            extras = VaultCustomizationExtrasPrefs.read(sp),
            wave2 = VaultCustomizationWave2Prefs.read(sp)
        )
    }

    fun update(transform: (VaultCustomizationState) -> VaultCustomizationState) {
        val next = transform(_state.value).let { s ->
            val hiddenTabs = VaultCustomizationRules.sanitizeHiddenBottomTabs(s.hiddenBottomTabs)
            s.copy(
                customAccentHueDegrees = s.customAccentHueDegrees.coerceIn(0f, 360f),
                bottomTabOrder = VaultCustomizationRules.sanitizeBottomTabOrder(s.bottomTabOrder),
                hiddenBottomTabs = hiddenTabs,
                landingTabKey = VaultCustomizationRules.sanitizeLandingTab(s.landingTabKey, hiddenTabs),
                quickActionOrder = VaultCustomizationRules.sanitizeQuickActionOrder(s.quickActionOrder),
                galleryGridColumns = if (s.galleryGridColumns in 2..4) s.galleryGridColumns else 0,
                clockUnlockTapCount = s.clockUnlockTapCount.coerceIn(3, 6),
                coverLongPressMs = s.coverLongPressMs.coerceIn(600L, 1800L),
                weatherTempUnit = if (s.weatherTempUnit == "F") "F" else "C",
                watermarkCustomText = s.watermarkCustomText.take(40),
                watermarkOpacity = s.watermarkOpacity.coerceIn(0.04f, 0.35f),
                watermarkAngleDeg = s.watermarkAngleDeg.coerceIn(-45f, 45f),
                exportDefaultFolder = s.exportDefaultFolder.ifBlank { "Default" },
                exportFilePrefix = VaultCustomizationRules.sanitizeExportPrefix(s.exportFilePrefix),
                lastPrimaryTabKey = VaultCustomizationRules.sanitizePrimaryTabKey(s.lastPrimaryTabKey, hiddenTabs),
                extras = s.extras.sanitized(),
                wave2 = s.wave2.sanitized()
            )
        }
        _state.value = next
        Haptics.level = next.hapticLevel
        persist(next)
    }

    fun updateExtras(transform: (VaultCustomizationExtras) -> VaultCustomizationExtras) {
        update { s -> s.copy(extras = transform(s.extras).sanitized()) }
    }

    fun updateWave2(transform: (VaultCustomizationWave2) -> VaultCustomizationWave2) {
        update { s -> s.copy(wave2 = transform(s.wave2).sanitized()) }
    }

    fun saveCurrentPreset(rawName: String): SavedVaultPreset? {
        val clean = rawName.trim().take(32).ifEmpty { return null }
        val preset = SavedVaultPreset(
            id = "user_${java.util.UUID.randomUUID().toString().take(12)}",
            name = clean, createdAtMs = System.currentTimeMillis(),
            snapshot = VaultCustomizationPresets.snapshotFrom(_state.value), isBuiltIn = false
        )
        val next = (listOf(preset) + _savedPresets.value).take(VaultCustomizationPresets.MAX_USER_PRESETS)
        _savedPresets.value = next; persistPresets(next)
        return preset
    }
    fun deletePreset(id: String) {
        val next = _savedPresets.value.filterNot { it.id == id }
        if (next.size != _savedPresets.value.size) { _savedPresets.value = next; persistPresets(next) }
    }
    fun renamePreset(id: String, rawName: String): Boolean {
        val clean = rawName.trim().take(32).ifEmpty { return false }
        var changed = false
        val next = _savedPresets.value.map { if (it.id == id && !it.isBuiltIn) { changed = true; it.copy(name = clean) } else it }
        if (changed) { _savedPresets.value = next; persistPresets(next) }
        return changed
    }

    fun applyPresetSnapshot(snapshot: VaultPresetSnapshot) {
        update { current -> VaultCustomizationPresets.applyTo(current, snapshot) }
    }

    fun importPresetFromJson(rawJson: String, applyImmediately: Boolean = true): Result<SavedVaultPreset> {
        return VaultCustomizationPresets.importPresetJson(rawJson).onSuccess { preset ->
            val next = (listOf(preset) + _savedPresets.value).take(VaultCustomizationPresets.MAX_USER_PRESETS)
            _savedPresets.value = next
            persistPresets(next)
            if (applyImmediately) applyPresetSnapshot(preset.snapshot)
        }
    }

    private fun persistPresets(list: List<SavedVaultPreset>) {
        presetsPrefs?.edit()?.putString(KEY_USER_PRESETS, VaultCustomizationPresets.encodeUserPresets(list))?.apply()
    }

    fun recordLastPrimaryTab(tabKey: String) {
        val current = _state.value
        val sanitized = VaultCustomizationRules.sanitizePrimaryTabKey(tabKey, current.hiddenBottomTabs)
        if (current.lastPrimaryTabKey == sanitized) return
        val next = current.copy(lastPrimaryTabKey = sanitized)
        _state.value = next
        prefs?.edit()?.putString(KEY_LAST_PRIMARY_TAB, sanitized)?.apply()
    }

    fun recordRecentSearch(rawQuery: String, isDecoy: Boolean) {
        if (isDecoy) return
        val current = _state.value
        val updated = com.example.data.health.RecentSearchRules.record(current.recentSearchQueries, rawQuery, isDecoy = false)
        if (updated == current.recentSearchQueries) return
        _state.value = current.copy(recentSearchQueries = updated)
        prefs?.edit()?.putString(KEY_RECENT_SEARCHES, updated.joinToString("\n"))?.apply()
    }

    fun clearRecentSearches() {
        val current = _state.value
        if (current.recentSearchQueries.isEmpty()) return
        _state.value = current.copy(recentSearchQueries = emptyList())
        prefs?.edit()?.remove(KEY_RECENT_SEARCHES)?.apply()
    }

    fun resetAll() {
        val defaults = VaultCustomizationState()
        _state.value = defaults
        Haptics.level = defaults.hapticLevel
        prefs?.edit()?.clear()?.apply()
    }

    fun setFolderThumbOverride(folderName: String, modeNameOrNull: String?) {
        val key = folderName.trim()
        if (key.isEmpty()) return
        update { s ->
            val nextMap = s.folderThumbOverrides.toMutableMap()
            if (modeNameOrNull.isNullOrBlank()) nextMap.remove(key) else nextMap[key] = modeNameOrNull
            s.copy(folderThumbOverrides = nextMap)
        }
    }

    fun setCoverTitleOverride(mode: DisguiseMode, customTitle: String) {
        update { s ->
            val nextMap = s.coverTitleOverrides.toMutableMap()
            val clean = customTitle.trim().take(28)
            if (clean.isEmpty()) nextMap.remove(mode.name) else nextMap[mode.name] = clean
            s.copy(coverTitleOverrides = nextMap)
        }
    }

    private fun persist(s: VaultCustomizationState) {
        prefs?.edit()?.apply {
            putBoolean(KEY_ACCENT_HUE_ENABLED, s.customAccentHueEnabled)
            putFloat(KEY_ACCENT_HUE, s.customAccentHueDegrees)
            putString(KEY_CORNER_PROFILE, s.cornerProfile.name)
            putString(KEY_DENSITY_PROFILE, s.densityProfile.name)
            putString(KEY_TAB_ORDER, s.bottomTabOrder.joinToString(","))
            putStringSet(KEY_HIDDEN_TABS, s.hiddenBottomTabs)
            putString(KEY_LANDING_TAB, s.landingTabKey)
            putString(KEY_QA_ORDER, s.quickActionOrder.joinToString(","))
            putStringSet(KEY_HIDDEN_QA, s.hiddenQuickActions)
            putString(KEY_FOLDER_THUMBS, encodeMap(s.folderThumbOverrides))
            putInt(KEY_GRID_COLUMNS, s.galleryGridColumns)
            putBoolean(KEY_SHOW_CAPTIONS, s.showGridCaptions)
            putString(KEY_COVER_TITLES, encodeMap(s.coverTitleOverrides))
            putInt(KEY_CLOCK_TAPS, s.clockUnlockTapCount)
            putLong(KEY_LONG_PRESS_MS, s.coverLongPressMs)
            putString(KEY_WEATHER_UNIT, s.weatherTempUnit)
            putString(KEY_WM_TEXT, s.watermarkCustomText)
            putBoolean(KEY_WM_TIMESTAMP, s.watermarkShowTimestamp)
            putFloat(KEY_WM_OPACITY, s.watermarkOpacity)
            putFloat(KEY_WM_ANGLE, s.watermarkAngleDeg)
            putString(KEY_EXPORT_FOLDER, s.exportDefaultFolder)
            putString(KEY_EXPORT_PREFIX, s.exportFilePrefix)
            putString(KEY_SHAKE_ACTION, s.shakePanicAction.name)
            putString(KEY_FLIP_ACTION, s.flipPanicAction.name)
            putString(KEY_HAPTIC_LEVEL, s.hapticLevel.name)
            putBoolean(KEY_SIMPLE_MODE, s.isSimpleMode)
            putBoolean(KEY_RESUME_LAST_TAB, s.resumeLastTabEnabled)
            putString(KEY_LAST_PRIMARY_TAB, s.lastPrimaryTabKey)
            putBoolean(KEY_AUTO_PROMPT_BIO, s.autoPromptBiometric)
            putBoolean(KEY_CONFIRM_TRASH_DELETE, s.confirmTrashPermanentDelete)
            putString(KEY_RECENT_SEARCHES, s.recentSearchQueries.joinToString("\n"))
            VaultCustomizationExtrasPrefs.write(this, s.extras)
            VaultCustomizationWave2Prefs.write(this, s.wave2)
            apply()
        }
    }

    private fun encodeMap(map: Map<String, String>): String = encodePrefMap(map)
    private fun decodeMap(raw: String?): Map<String, String> = decodePrefMap(raw)
}
