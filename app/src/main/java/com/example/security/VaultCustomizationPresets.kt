package com.example.security

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Non-sensitive customization snapshot safe for saving, sharing, exporting, and importing offline.
 * Explicitly excludes PINs, decoy greetings, lock subtitles, cover titles, unlock triggers,
 * folder privacy overrides, and recent search queries.
 */
data class VaultPresetSnapshot(
    val customAccentHueEnabled: Boolean = false,
    val customAccentHueDegrees: Float = 210f,
    val accentSaturation: Float = 0.78f,
    val cornerProfile: CornerProfile = CornerProfile.BALANCED,
    val densityProfile: DensityProfile = DensityProfile.BALANCED,
    val glassIntensity: Float = 0.65f,
    val cardBorderStyle: CardBorderStyle = CardBorderStyle.HAIRLINE,
    val gradientMeshHeaderEnabled: Boolean = true,
    val reduceMotionEnabled: Boolean = false,
    val navBarStyle: NavBarStyle = NavBarStyle.FLOATING_PILL,
    val showBottomBarLabels: Boolean = true,
    val showMediaBadges: Boolean = true,
    val showFileExtensions: Boolean = true,
    val compactHomeHero: Boolean = false,
    val galleryGridColumns: Int = 0,
    val showGridCaptions: Boolean = true,
    val thumbnailAspectRatio: ThumbnailAspectRatio = ThumbnailAspectRatio.SQUARE_1_1,
    val defaultSortOrder: DefaultVaultSort = DefaultVaultSort.NEWEST,
    val defaultAlbumView: AlbumViewStyle = AlbumViewStyle.GRID,
    val keypadStyle: KeypadVisualStyle = KeypadVisualStyle.MINIMAL_CIRCLES,
    val pinDotMaskStyle: PinDotMaskStyle = PinDotMaskStyle.FILLED_DOTS,
    val showKeypadHints: Boolean = true,
    val slideshowIntervalSec: Int = 5,
    val slideshowTransition: SlideshowTransition = SlideshowTransition.CROSSFADE,
    val defaultImageFit: ImageFitMode = ImageFitMode.FIT_SCREEN,
    val viewerBarsAutoHideSec: Int = 4,
    val tapEdgeToNavigate: Boolean = true,
    val keepScreenAwakeViewer: Boolean = true,
    val defaultPlaybackSpeed: Float = 1.0f,
    val doubleTapSkipSec: Int = 10,
    val defaultVideoAspect: VideoAspectMode = VideoAspectMode.FIT,
    val swipeBrightnessVolumeEnabled: Boolean = true,
    val autoPlayNextItem: Boolean = true,
    val playerControlsHideSec: Int = 3,
    val homeSectionOrder: List<String> = HomeSectionKeys.DEFAULT_ORDER,
    val hiddenHomeSections: Set<String> = emptySet(),
    val bottomTabOrder: List<String> = VaultCustomizationDefaults.DEFAULT_BOTTOM_TABS,
    val hiddenBottomTabs: Set<String> = emptySet(),
    val landingTabKey: String = "ALL",
    val quickActionOrder: List<String> = VaultCustomizationDefaults.DEFAULT_QUICK_ACTIONS,
    val hiddenQuickActions: Set<String> = emptySet(),
    val wave2: VaultCustomizationWave2 = VaultCustomizationWave2()
)

data class SavedVaultPreset(
    val id: String,
    val name: String,
    val createdAtMs: Long,
    val snapshot: VaultPresetSnapshot,
    val isBuiltIn: Boolean = false
)

object VaultCustomizationPresets {
    const val SCHEMA_VERSION = 1
    const val MAX_JSON_BYTES = 32_768
    const val MAX_USER_PRESETS = 12

    val BUILT_IN: List<SavedVaultPreset> = listOf(
        SavedVaultPreset(
            id = "builtin_obsidian",
            name = "Obsidian Vault",
            createdAtMs = 0L,
            isBuiltIn = true,
            snapshot = VaultPresetSnapshot(
                customAccentHueEnabled = false,
                cornerProfile = CornerProfile.BALANCED,
                densityProfile = DensityProfile.BALANCED,
                glassIntensity = 0.72f,
                cardBorderStyle = CardBorderStyle.HAIRLINE,
                gradientMeshHeaderEnabled = true,
                navBarStyle = NavBarStyle.FLOATING_PILL,
                keypadStyle = KeypadVisualStyle.GLASS_TILES,
                pinDotMaskStyle = PinDotMaskStyle.FILLED_DOTS
            )
        ),
        SavedVaultPreset(
            id = "builtin_minimal_paper",
            name = "Minimal Paper",
            createdAtMs = 0L,
            isBuiltIn = true,
            snapshot = VaultPresetSnapshot(
                customAccentHueEnabled = true,
                customAccentHueDegrees = 215f,
                accentSaturation = 0.45f,
                cornerProfile = CornerProfile.SOFT,
                densityProfile = DensityProfile.SPACIOUS,
                glassIntensity = 0.25f,
                cardBorderStyle = CardBorderStyle.HAIRLINE,
                gradientMeshHeaderEnabled = false,
                navBarStyle = NavBarStyle.STANDARD_M3,
                keypadStyle = KeypadVisualStyle.MINIMAL_CIRCLES,
                pinDotMaskStyle = PinDotMaskStyle.RINGS
            )
        ),
        SavedVaultPreset(
            id = "builtin_cyber_neon",
            name = "Cyber Neon",
            createdAtMs = 0L,
            isBuiltIn = true,
            snapshot = VaultPresetSnapshot(
                customAccentHueEnabled = true,
                customAccentHueDegrees = 188f,
                accentSaturation = 0.92f,
                cornerProfile = CornerProfile.SHARP,
                densityProfile = DensityProfile.COMPACT,
                glassIntensity = 0.85f,
                cardBorderStyle = CardBorderStyle.SUBTLE_GLOW,
                gradientMeshHeaderEnabled = true,
                navBarStyle = NavBarStyle.FLOATING_PILL,
                keypadStyle = KeypadVisualStyle.GLASS_TILES,
                pinDotMaskStyle = PinDotMaskStyle.RINGS
            )
        ),
        SavedVaultPreset(
            id = "builtin_warm_study",
            name = "Warm Study",
            createdAtMs = 0L,
            isBuiltIn = true,
            snapshot = VaultPresetSnapshot(
                customAccentHueEnabled = true,
                customAccentHueDegrees = 32f,
                accentSaturation = 0.65f,
                cornerProfile = CornerProfile.SOFT,
                densityProfile = DensityProfile.BALANCED,
                glassIntensity = 0.45f,
                cardBorderStyle = CardBorderStyle.HAIRLINE,
                gradientMeshHeaderEnabled = true,
                navBarStyle = NavBarStyle.STANDARD_M3,
                thumbnailAspectRatio = ThumbnailAspectRatio.PORTRAIT_3_4,
                keypadStyle = KeypadVisualStyle.CLASSIC_GRID
            )
        ),
        SavedVaultPreset(
            id = "builtin_stealth_mono",
            name = "Stealth Mono",
            createdAtMs = 0L,
            isBuiltIn = true,
            snapshot = VaultPresetSnapshot(
                customAccentHueEnabled = true,
                customAccentHueDegrees = 215f,
                accentSaturation = 0.35f,
                cornerProfile = CornerProfile.SHARP,
                densityProfile = DensityProfile.COMPACT,
                glassIntensity = 0.15f,
                cardBorderStyle = CardBorderStyle.BORDERLESS,
                gradientMeshHeaderEnabled = false,
                reduceMotionEnabled = true,
                navBarStyle = NavBarStyle.COMPACT_STRIP,
                showBottomBarLabels = false,
                showMediaBadges = false,
                compactHomeHero = true,
                keypadStyle = KeypadVisualStyle.FLAT_BORDERS,
                pinDotMaskStyle = PinDotMaskStyle.HIDDEN_COUNT,
                showKeypadHints = false
            )
        )
    )

    fun snapshotFrom(state: VaultCustomizationState): VaultPresetSnapshot {
        val e = state.extras.sanitized()
        return VaultPresetSnapshot(
            customAccentHueEnabled = state.customAccentHueEnabled,
            customAccentHueDegrees = state.customAccentHueDegrees.coerceIn(0f, 360f),
            accentSaturation = e.accentSaturation,
            cornerProfile = state.cornerProfile,
            densityProfile = state.densityProfile,
            glassIntensity = e.glassIntensity,
            cardBorderStyle = e.cardBorderStyle,
            gradientMeshHeaderEnabled = e.gradientMeshHeaderEnabled,
            reduceMotionEnabled = e.reduceMotionEnabled,
            navBarStyle = e.navBarStyle,
            showBottomBarLabels = e.showBottomBarLabels,
            showMediaBadges = e.showMediaBadges,
            showFileExtensions = e.showFileExtensions,
            compactHomeHero = e.compactHomeHero,
            galleryGridColumns = if (state.galleryGridColumns in 2..4) state.galleryGridColumns else 0,
            showGridCaptions = state.showGridCaptions,
            thumbnailAspectRatio = e.thumbnailAspectRatio,
            defaultSortOrder = e.defaultSortOrder,
            defaultAlbumView = e.defaultAlbumView,
            keypadStyle = e.keypadStyle,
            pinDotMaskStyle = e.pinDotMaskStyle,
            showKeypadHints = e.showKeypadHints,
            slideshowIntervalSec = e.slideshowIntervalSec,
            slideshowTransition = e.slideshowTransition,
            defaultImageFit = e.defaultImageFit,
            viewerBarsAutoHideSec = e.viewerBarsAutoHideSec,
            tapEdgeToNavigate = e.tapEdgeToNavigate,
            keepScreenAwakeViewer = e.keepScreenAwakeViewer,
            defaultPlaybackSpeed = e.defaultPlaybackSpeed,
            doubleTapSkipSec = e.doubleTapSkipSec,
            defaultVideoAspect = e.defaultVideoAspect,
            swipeBrightnessVolumeEnabled = e.swipeBrightnessVolumeEnabled,
            autoPlayNextItem = e.autoPlayNextItem,
            playerControlsHideSec = e.playerControlsHideSec,
            homeSectionOrder = e.homeSectionOrder,
            hiddenHomeSections = e.hiddenHomeSections,
            bottomTabOrder = state.bottomTabOrder,
            hiddenBottomTabs = state.hiddenBottomTabs,
            landingTabKey = state.landingTabKey,
            quickActionOrder = state.quickActionOrder,
            hiddenQuickActions = state.hiddenQuickActions,
            wave2 = state.wave2.copy(decoyTheme = DecoyThemeConfig()).sanitized()
        )
    }

    fun applyTo(current: VaultCustomizationState, snapshot: VaultPresetSnapshot): VaultCustomizationState {
        val cleanHiddenTabs = VaultCustomizationRules.sanitizeHiddenBottomTabs(snapshot.hiddenBottomTabs)
        val cleanTabOrder = VaultCustomizationRules.sanitizeBottomTabOrder(snapshot.bottomTabOrder)
        val cleanExtras = current.extras.copy(
            accentSaturation = snapshot.accentSaturation,
            glassIntensity = snapshot.glassIntensity,
            cardBorderStyle = snapshot.cardBorderStyle,
            gradientMeshHeaderEnabled = snapshot.gradientMeshHeaderEnabled,
            reduceMotionEnabled = snapshot.reduceMotionEnabled,
            navBarStyle = snapshot.navBarStyle,
            showBottomBarLabels = snapshot.showBottomBarLabels,
            showMediaBadges = snapshot.showMediaBadges,
            showFileExtensions = snapshot.showFileExtensions,
            compactHomeHero = snapshot.compactHomeHero,
            thumbnailAspectRatio = snapshot.thumbnailAspectRatio,
            defaultSortOrder = snapshot.defaultSortOrder,
            defaultAlbumView = snapshot.defaultAlbumView,
            keypadStyle = snapshot.keypadStyle,
            pinDotMaskStyle = snapshot.pinDotMaskStyle,
            showKeypadHints = snapshot.showKeypadHints,
            slideshowIntervalSec = snapshot.slideshowIntervalSec,
            slideshowTransition = snapshot.slideshowTransition,
            defaultImageFit = snapshot.defaultImageFit,
            viewerBarsAutoHideSec = snapshot.viewerBarsAutoHideSec,
            tapEdgeToNavigate = snapshot.tapEdgeToNavigate,
            keepScreenAwakeViewer = snapshot.keepScreenAwakeViewer,
            defaultPlaybackSpeed = snapshot.defaultPlaybackSpeed,
            doubleTapSkipSec = snapshot.doubleTapSkipSec,
            defaultVideoAspect = snapshot.defaultVideoAspect,
            swipeBrightnessVolumeEnabled = snapshot.swipeBrightnessVolumeEnabled,
            autoPlayNextItem = snapshot.autoPlayNextItem,
            playerControlsHideSec = snapshot.playerControlsHideSec,
            homeSectionOrder = snapshot.homeSectionOrder,
            hiddenHomeSections = snapshot.hiddenHomeSections
            // Explicitly preserve sensitive/device-specific fields:
            // pinAutoSubmit, wrongPinShakeLevel, customLockSubtitle, decoyWelcomeGreeting
        ).sanitized()

        return current.copy(
            customAccentHueEnabled = snapshot.customAccentHueEnabled,
            customAccentHueDegrees = snapshot.customAccentHueDegrees.coerceIn(0f, 360f),
            cornerProfile = snapshot.cornerProfile,
            densityProfile = snapshot.densityProfile,
            galleryGridColumns = if (snapshot.galleryGridColumns in 2..4) snapshot.galleryGridColumns else 0,
            showGridCaptions = snapshot.showGridCaptions,
            bottomTabOrder = cleanTabOrder,
            hiddenBottomTabs = cleanHiddenTabs,
            landingTabKey = VaultCustomizationRules.sanitizeLandingTab(snapshot.landingTabKey, cleanHiddenTabs),
            quickActionOrder = VaultCustomizationRules.sanitizeQuickActionOrder(snapshot.quickActionOrder),
            hiddenQuickActions = snapshot.hiddenQuickActions.filter {
                it in VaultCustomizationDefaults.DEFAULT_QUICK_ACTIONS
            }.toSet(),
            extras = cleanExtras,
            wave2 = snapshot.wave2.copy(decoyTheme = current.wave2.decoyTheme).sanitized()
            // Explicitly preserve coverTitleOverrides, clockUnlockTapCount, coverLongPressMs,
            // folderThumbOverrides, recentSearchQueries, lastPrimaryTabKey, isSimpleMode, decoyTheme
        )
    }

    fun exportPresetJson(name: String, state: VaultCustomizationState): String {
        val cleanName = name.trim().ifBlank { "Custom Theme" }.take(32)
        val obj = JSONObject()
        obj.put("schemaVersion", SCHEMA_VERSION)
        obj.put("app", "SIM Service")
        obj.put("name", cleanName)
        obj.put("createdAtMs", System.currentTimeMillis())
        obj.put("snapshot", snapshotToJson(snapshotFrom(state)))
        return obj.toString(2)
    }

    fun importPresetJson(rawJson: String): Result<SavedVaultPreset> {
        return runCatching {
            val bytes = rawJson.toByteArray(Charsets.UTF_8)
            require(bytes.isNotEmpty()) { "Empty preset file" }
            require(bytes.size <= MAX_JSON_BYTES) { "Preset file is too large" }
            val root = JSONObject(rawJson)
            val version = root.optInt("schemaVersion", 0)
            require(version == SCHEMA_VERSION) { "Unsupported preset version" }
            val snapObj = root.optJSONObject("snapshot") ?: error("Missing preset snapshot")
            val name = root.optString("name", "").trim().ifBlank { "Imported Preset" }.take(32)
            val createdAt = root.optLong("createdAtMs", System.currentTimeMillis()).coerceAtLeast(0L)
            SavedVaultPreset(
                id = "user_${UUID.randomUUID().toString().take(12)}",
                name = name,
                createdAtMs = createdAt,
                snapshot = jsonToSnapshot(snapObj),
                isBuiltIn = false
            )
        }
    }

    internal fun encodeUserPresets(presets: List<SavedVaultPreset>): String {
        val arr = JSONArray()
        presets.filter { !it.isBuiltIn }.take(MAX_USER_PRESETS).forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name.take(32))
                    .put("createdAtMs", p.createdAtMs)
                    .put("snapshot", snapshotToJson(p.snapshot))
            )
        }
        return arr.toString()
    }

    internal fun decodeUserPresets(raw: String?): List<SavedVaultPreset> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length().coerceAtMost(MAX_USER_PRESETS)) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val snapObj = obj.optJSONObject("snapshot") ?: continue
                    val name = obj.optString("name", "").trim().ifBlank { "Preset ${i + 1}" }.take(32)
                    val id = obj.optString("id", "").ifBlank { "user_$i" }
                    add(
                        SavedVaultPreset(
                            id = id,
                            name = name,
                            createdAtMs = obj.optLong("createdAtMs", 0L),
                            snapshot = jsonToSnapshot(snapObj),
                            isBuiltIn = false
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun snapshotToJson(s: VaultPresetSnapshot): JSONObject = JSONObject()
        .put("customAccentHueEnabled", s.customAccentHueEnabled)
        .put("customAccentHueDegrees", s.customAccentHueDegrees.toDouble())
        .put("accentSaturation", s.accentSaturation.toDouble())
        .put("cornerProfile", s.cornerProfile.name)
        .put("densityProfile", s.densityProfile.name)
        .put("glassIntensity", s.glassIntensity.toDouble())
        .put("cardBorderStyle", s.cardBorderStyle.id)
        .put("gradientMeshHeaderEnabled", s.gradientMeshHeaderEnabled)
        .put("reduceMotionEnabled", s.reduceMotionEnabled)
        .put("navBarStyle", s.navBarStyle.id)
        .put("showBottomBarLabels", s.showBottomBarLabels)
        .put("showMediaBadges", s.showMediaBadges)
        .put("showFileExtensions", s.showFileExtensions)
        .put("compactHomeHero", s.compactHomeHero)
        .put("galleryGridColumns", s.galleryGridColumns)
        .put("showGridCaptions", s.showGridCaptions)
        .put("thumbnailAspectRatio", s.thumbnailAspectRatio.id)
        .put("defaultSortOrder", s.defaultSortOrder.id)
        .put("defaultAlbumView", s.defaultAlbumView.id)
        .put("keypadStyle", s.keypadStyle.id)
        .put("pinDotMaskStyle", s.pinDotMaskStyle.id)
        .put("showKeypadHints", s.showKeypadHints)
        .put("slideshowIntervalSec", s.slideshowIntervalSec)
        .put("slideshowTransition", s.slideshowTransition.id)
        .put("defaultImageFit", s.defaultImageFit.id)
        .put("viewerBarsAutoHideSec", s.viewerBarsAutoHideSec)
        .put("tapEdgeToNavigate", s.tapEdgeToNavigate)
        .put("keepScreenAwakeViewer", s.keepScreenAwakeViewer)
        .put("defaultPlaybackSpeed", s.defaultPlaybackSpeed.toDouble())
        .put("doubleTapSkipSec", s.doubleTapSkipSec)
        .put("defaultVideoAspect", s.defaultVideoAspect.id)
        .put("swipeBrightnessVolumeEnabled", s.swipeBrightnessVolumeEnabled)
        .put("autoPlayNextItem", s.autoPlayNextItem)
        .put("playerControlsHideSec", s.playerControlsHideSec)
        .put("homeSectionOrder", JSONArray(s.homeSectionOrder))
        .put("hiddenHomeSections", JSONArray(s.hiddenHomeSections.toList()))
        .put("bottomTabOrder", JSONArray(s.bottomTabOrder))
        .put("hiddenBottomTabs", JSONArray(s.hiddenBottomTabs.toList()))
        .put("landingTabKey", s.landingTabKey)
        .put("quickActionOrder", JSONArray(s.quickActionOrder))
        .put("hiddenQuickActions", JSONArray(s.hiddenQuickActions.toList()))
        .put("wave2", VaultCustomizationWave2Prefs.toSafeJson(s.wave2))

    private fun jsonToSnapshot(o: JSONObject): VaultPresetSnapshot {
        val rawHomeOrder = o.optJSONArray("homeSectionOrder")?.toStringList().orEmpty()
        val rawHomeHidden = o.optJSONArray("hiddenHomeSections")?.toStringList()?.toSet().orEmpty()
        val rawTabOrder = o.optJSONArray("bottomTabOrder")?.toStringList().orEmpty()
        val rawTabHidden = o.optJSONArray("hiddenBottomTabs")?.toStringList()?.toSet().orEmpty()
        val rawQaOrder = o.optJSONArray("quickActionOrder")?.toStringList().orEmpty()
        val rawQaHidden = o.optJSONArray("hiddenQuickActions")?.toStringList()?.toSet().orEmpty()
        val cleanHiddenTabs = VaultCustomizationRules.sanitizeHiddenBottomTabs(rawTabHidden)
        val gridCols = o.optInt("galleryGridColumns", 0).let { if (it in 2..4) it else 0 }
        val ext = VaultCustomizationExtras(
            accentSaturation = o.optDouble("accentSaturation", 0.78).toFloat(),
            glassIntensity = o.optDouble("glassIntensity", 0.65).toFloat(),
            cardBorderStyle = CardBorderStyle.fromId(o.optString("cardBorderStyle", null)),
            gradientMeshHeaderEnabled = o.optBoolean("gradientMeshHeaderEnabled", true),
            reduceMotionEnabled = o.optBoolean("reduceMotionEnabled", false),
            homeSectionOrder = rawHomeOrder,
            hiddenHomeSections = rawHomeHidden,
            navBarStyle = NavBarStyle.fromId(o.optString("navBarStyle", null)),
            showBottomBarLabels = o.optBoolean("showBottomBarLabels", true),
            showMediaBadges = o.optBoolean("showMediaBadges", true),
            showFileExtensions = o.optBoolean("showFileExtensions", true),
            compactHomeHero = o.optBoolean("compactHomeHero", false),
            thumbnailAspectRatio = ThumbnailAspectRatio.fromId(o.optString("thumbnailAspectRatio", null)),
            defaultSortOrder = DefaultVaultSort.fromId(o.optString("defaultSortOrder", null)),
            defaultAlbumView = AlbumViewStyle.fromId(o.optString("defaultAlbumView", null)),
            keypadStyle = KeypadVisualStyle.fromId(o.optString("keypadStyle", null)),
            pinDotMaskStyle = PinDotMaskStyle.fromId(o.optString("pinDotMaskStyle", null)),
            showKeypadHints = o.optBoolean("showKeypadHints", true),
            slideshowIntervalSec = o.optInt("slideshowIntervalSec", 5),
            slideshowTransition = SlideshowTransition.fromId(o.optString("slideshowTransition", null)),
            defaultImageFit = ImageFitMode.fromId(o.optString("defaultImageFit", null)),
            viewerBarsAutoHideSec = o.optInt("viewerBarsAutoHideSec", 4),
            tapEdgeToNavigate = o.optBoolean("tapEdgeToNavigate", true),
            keepScreenAwakeViewer = o.optBoolean("keepScreenAwakeViewer", true),
            defaultPlaybackSpeed = o.optDouble("defaultPlaybackSpeed", 1.0).toFloat(),
            doubleTapSkipSec = o.optInt("doubleTapSkipSec", 10),
            defaultVideoAspect = VideoAspectMode.fromId(o.optString("defaultVideoAspect", null)),
            swipeBrightnessVolumeEnabled = o.optBoolean("swipeBrightnessVolumeEnabled", true),
            autoPlayNextItem = o.optBoolean("autoPlayNextItem", true),
            playerControlsHideSec = o.optInt("playerControlsHideSec", 3)
        ).sanitized()

        return VaultPresetSnapshot(
            customAccentHueEnabled = o.optBoolean("customAccentHueEnabled", false),
            customAccentHueDegrees = o.optDouble("customAccentHueDegrees", 210.0).toFloat().coerceIn(0f, 360f),
            accentSaturation = ext.accentSaturation,
            cornerProfile = CornerProfile.entries.firstOrNull {
                it.name.equals(o.optString("cornerProfile", ""), ignoreCase = true)
            } ?: CornerProfile.BALANCED,
            densityProfile = DensityProfile.entries.firstOrNull {
                it.name.equals(o.optString("densityProfile", ""), ignoreCase = true)
            } ?: DensityProfile.BALANCED,
            glassIntensity = ext.glassIntensity,
            cardBorderStyle = ext.cardBorderStyle,
            gradientMeshHeaderEnabled = ext.gradientMeshHeaderEnabled,
            reduceMotionEnabled = ext.reduceMotionEnabled,
            navBarStyle = ext.navBarStyle,
            showBottomBarLabels = ext.showBottomBarLabels,
            showMediaBadges = ext.showMediaBadges,
            showFileExtensions = ext.showFileExtensions,
            compactHomeHero = ext.compactHomeHero,
            galleryGridColumns = gridCols,
            showGridCaptions = o.optBoolean("showGridCaptions", true),
            thumbnailAspectRatio = ext.thumbnailAspectRatio,
            defaultSortOrder = ext.defaultSortOrder,
            defaultAlbumView = ext.defaultAlbumView,
            keypadStyle = ext.keypadStyle,
            pinDotMaskStyle = ext.pinDotMaskStyle,
            showKeypadHints = ext.showKeypadHints,
            slideshowIntervalSec = ext.slideshowIntervalSec,
            slideshowTransition = ext.slideshowTransition,
            defaultImageFit = ext.defaultImageFit,
            viewerBarsAutoHideSec = ext.viewerBarsAutoHideSec,
            tapEdgeToNavigate = ext.tapEdgeToNavigate,
            keepScreenAwakeViewer = ext.keepScreenAwakeViewer,
            defaultPlaybackSpeed = ext.defaultPlaybackSpeed,
            doubleTapSkipSec = ext.doubleTapSkipSec,
            defaultVideoAspect = ext.defaultVideoAspect,
            swipeBrightnessVolumeEnabled = ext.swipeBrightnessVolumeEnabled,
            autoPlayNextItem = ext.autoPlayNextItem,
            playerControlsHideSec = ext.playerControlsHideSec,
            homeSectionOrder = ext.homeSectionOrder,
            hiddenHomeSections = ext.hiddenHomeSections,
            bottomTabOrder = VaultCustomizationRules.sanitizeBottomTabOrder(rawTabOrder),
            hiddenBottomTabs = cleanHiddenTabs,
            landingTabKey = VaultCustomizationRules.sanitizeLandingTab(o.optString("landingTabKey", "ALL"), cleanHiddenTabs),
            quickActionOrder = VaultCustomizationRules.sanitizeQuickActionOrder(rawQaOrder),
            hiddenQuickActions = rawQaHidden.filter { it in VaultCustomizationDefaults.DEFAULT_QUICK_ACTIONS }.toSet(),
            wave2 = VaultCustomizationWave2Prefs.fromSafeJson(o.optJSONObject("wave2"))
        )
    }

    private fun JSONArray.toStringList(): List<String> = buildList {
        for (i in 0 until length()) {
            val v = optString(i, "")
            if (v.isNotBlank()) add(v)
        }
    }
}
