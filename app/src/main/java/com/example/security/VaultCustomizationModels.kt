package com.example.security

import android.content.SharedPreferences

enum class CardBorderStyle(val id: String) {
    HAIRLINE("hairline"),
    SUBTLE_GLOW("subtle_glow"),
    BORDERLESS("borderless");

    companion object {
        fun fromId(id: String?): CardBorderStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) } ?: HAIRLINE
    }
}

enum class NavBarStyle(val id: String) {
    STANDARD_M3("standard_m3"),
    FLOATING_PILL("floating_pill"),
    COMPACT_STRIP("compact_strip");

    companion object {
        fun fromId(id: String?): NavBarStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) } ?: FLOATING_PILL
    }
}

enum class ThumbnailAspectRatio(val id: String, val ratio: Float) {
    SQUARE_1_1("square_1_1", 1.0f),
    PORTRAIT_3_4("portrait_3_4", 0.75f),
    LANDSCAPE_4_3("landscape_4_3", 1.33f);

    companion object {
        fun fromId(id: String?): ThumbnailAspectRatio =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) } ?: SQUARE_1_1
    }
}

enum class DefaultVaultSort(val id: String) {
    NEWEST("newest"),
    OLDEST("oldest"),
    NAME_AZ("name_az"),
    LARGEST("largest");

    companion object {
        fun fromId(id: String?): DefaultVaultSort =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) } ?: NEWEST
    }
}

enum class AlbumViewStyle(val id: String) {
    GRID("grid"),
    LIST("list");

    companion object {
        fun fromId(id: String?): AlbumViewStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) } ?: GRID
    }
}

enum class KeypadVisualStyle(val id: String) {
    CLASSIC_GRID("classic_grid"),
    MINIMAL_CIRCLES("minimal_circles"),
    GLASS_TILES("glass_tiles"),
    FLAT_BORDERS("flat_borders");

    companion object {
        fun fromId(id: String?): KeypadVisualStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) } ?: MINIMAL_CIRCLES
    }
}

enum class PinDotMaskStyle(val id: String) {
    FILLED_DOTS("filled_dots"),
    RINGS("rings"),
    HIDDEN_COUNT("hidden_count");

    companion object {
        fun fromId(id: String?): PinDotMaskStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) } ?: FILLED_DOTS
    }
}

enum class SlideshowTransition(val id: String) {
    CROSSFADE("crossfade"),
    SLIDE("slide"),
    INSTANT("instant");

    companion object {
        fun fromId(id: String?): SlideshowTransition =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) } ?: CROSSFADE
    }
}

enum class ImageFitMode(val id: String) {
    FIT_SCREEN("fit_screen"),
    FILL_CROP("fill_crop");

    companion object {
        fun fromId(id: String?): ImageFitMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) } ?: FIT_SCREEN
    }
}

enum class VideoAspectMode(val id: String) {
    FIT("fit"),
    ZOOM("zoom"),
    STRETCH("stretch");

    companion object {
        fun fromId(id: String?): VideoAspectMode =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) || it.name.equals(id, ignoreCase = true) } ?: FIT
    }
}

object HomeSectionKeys {
    const val SUMMARY = "summary"
    const val QUICK_ACTIONS = "quick_actions"
    const val PRIVACY_SUITE = "privacy_suite"
    const val CHECKLIST = "checklist"
    const val RECENT_IMPORTS = "recent_imports"
    const val ACTIVITY_SNAPSHOT = "activity_snapshot"

    val DEFAULT_ORDER = listOf(
        SUMMARY,
        QUICK_ACTIONS,
        PRIVACY_SUITE,
        CHECKLIST,
        RECENT_IMPORTS,
        ACTIVITY_SNAPSHOT
    )

    fun sanitizeOrder(raw: List<String>): List<String> {
        val valid = raw.filter { it in DEFAULT_ORDER }.distinct()
        val missing = DEFAULT_ORDER.filter { it !in valid }
        return valid + missing
    }

    fun sanitizeHidden(raw: Set<String>): Set<String> =
        raw.filter { it in DEFAULT_ORDER }.toSet()
}

data class VaultCustomizationExtras(
    // Visual & surface atmosphere
    val accentSaturation: Float = 0.78f,
    val glassIntensity: Float = 0.65f,
    val cardBorderStyle: CardBorderStyle = CardBorderStyle.HAIRLINE,
    val gradientMeshHeaderEnabled: Boolean = true,
    val reduceMotionEnabled: Boolean = false,
    // Home dashboard & layout controls
    val homeSectionOrder: List<String> = HomeSectionKeys.DEFAULT_ORDER,
    val hiddenHomeSections: Set<String> = emptySet(),
    val navBarStyle: NavBarStyle = NavBarStyle.FLOATING_PILL,
    val showBottomBarLabels: Boolean = true,
    val showMediaBadges: Boolean = true,
    val showFileExtensions: Boolean = true,
    val compactHomeHero: Boolean = false,
    val thumbnailAspectRatio: ThumbnailAspectRatio = ThumbnailAspectRatio.SQUARE_1_1,
    val defaultSortOrder: DefaultVaultSort = DefaultVaultSort.NEWEST,
    val defaultAlbumView: AlbumViewStyle = AlbumViewStyle.GRID,
    // Lock screen keypad & decoy personalization (excluded from exported presets)
    val keypadStyle: KeypadVisualStyle = KeypadVisualStyle.MINIMAL_CIRCLES,
    val pinDotMaskStyle: PinDotMaskStyle = PinDotMaskStyle.FILLED_DOTS,
    val showKeypadHints: Boolean = true,
    val pinAutoSubmit: Boolean = true,
    val wrongPinShakeLevel: Int = 2, // 0 = Off, 1 = Soft, 2 = Strong
    val customLockSubtitle: String = "",
    val decoyWelcomeGreeting: String = "",
    // Photo viewer defaults
    val slideshowIntervalSec: Int = 5,
    val slideshowTransition: SlideshowTransition = SlideshowTransition.CROSSFADE,
    val defaultImageFit: ImageFitMode = ImageFitMode.FIT_SCREEN,
    val viewerBarsAutoHideSec: Int = 4, // 0 = Never
    val tapEdgeToNavigate: Boolean = true,
    val keepScreenAwakeViewer: Boolean = true,
    // Video & audio player defaults
    val defaultPlaybackSpeed: Float = 1.0f,
    val doubleTapSkipSec: Int = 10,
    val defaultVideoAspect: VideoAspectMode = VideoAspectMode.FIT,
    val swipeBrightnessVolumeEnabled: Boolean = true,
    val autoPlayNextItem: Boolean = true,
    val playerControlsHideSec: Int = 3 // 0 = Never
) {
    fun sanitized(): VaultCustomizationExtras = copy(
        accentSaturation = accentSaturation.coerceIn(0.35f, 1.0f),
        glassIntensity = glassIntensity.coerceIn(0f, 1.0f),
        homeSectionOrder = HomeSectionKeys.sanitizeOrder(homeSectionOrder),
        hiddenHomeSections = HomeSectionKeys.sanitizeHidden(hiddenHomeSections),
        wrongPinShakeLevel = wrongPinShakeLevel.coerceIn(0, 2),
        customLockSubtitle = customLockSubtitle.trim().take(64),
        decoyWelcomeGreeting = decoyWelcomeGreeting.trim().take(48),
        slideshowIntervalSec = ALLOWED_SLIDESHOW_SEC.minByOrNull { kotlin.math.abs(it - slideshowIntervalSec) } ?: 5,
        viewerBarsAutoHideSec = ALLOWED_VIEWER_HIDE_SEC.minByOrNull { kotlin.math.abs(it - viewerBarsAutoHideSec) } ?: 4,
        defaultPlaybackSpeed = ALLOWED_SPEEDS.minByOrNull { kotlin.math.abs(it - defaultPlaybackSpeed) } ?: 1.0f,
        doubleTapSkipSec = ALLOWED_SKIP_SEC.minByOrNull { kotlin.math.abs(it - doubleTapSkipSec) } ?: 10,
        playerControlsHideSec = ALLOWED_PLAYER_HIDE_SEC.minByOrNull { kotlin.math.abs(it - playerControlsHideSec) } ?: 3
    )

    companion object {
        val ALLOWED_SLIDESHOW_SEC = listOf(2, 3, 5, 8, 12)
        val ALLOWED_VIEWER_HIDE_SEC = listOf(0, 2, 4, 6)
        val ALLOWED_SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        val ALLOWED_SKIP_SEC = listOf(5, 10, 15, 30)
        val ALLOWED_PLAYER_HIDE_SEC = listOf(0, 3, 5, 8)
    }
}

internal object VaultCustomizationExtrasPrefs {
    private const val K_SAT = "ext_accent_sat"
    private const val K_GLASS = "ext_glass_intensity"
    private const val K_BORDER = "ext_card_border"
    private const val K_MESH = "ext_gradient_mesh"
    private const val K_REDUCE_MOTION = "ext_reduce_motion"
    private const val K_HOME_ORDER = "ext_home_section_order"
    private const val K_HOME_HIDDEN = "ext_home_section_hidden"
    private const val K_NAV_STYLE = "ext_nav_bar_style"
    private const val K_NAV_LABELS = "ext_show_nav_labels"
    private const val K_MEDIA_BADGES = "ext_show_media_badges"
    private const val K_FILE_EXT = "ext_show_file_ext"
    private const val K_COMPACT_HERO = "ext_compact_hero"
    private const val K_THUMB_RATIO = "ext_thumb_ratio"
    private const val K_SORT = "ext_default_sort"
    private const val K_ALBUM_VIEW = "ext_default_album_view"
    private const val K_KEYPAD = "ext_keypad_style"
    private const val K_PIN_MASK = "ext_pin_mask_style"
    private const val K_KEYPAD_HINTS = "ext_keypad_hints"
    private const val K_AUTO_SUBMIT = "ext_pin_auto_submit"
    private const val K_SHAKE_LEVEL = "ext_wrong_pin_shake"
    private const val K_LOCK_SUB = "ext_lock_subtitle"
    private const val K_DECOY_GREET = "ext_decoy_greeting"
    private const val K_SLIDE_SEC = "ext_slideshow_sec"
    private const val K_SLIDE_TRANS = "ext_slideshow_trans"
    private const val K_IMG_FIT = "ext_image_fit"
    private const val K_VIEWER_HIDE = "ext_viewer_hide_sec"
    private const val K_TAP_EDGE = "ext_tap_edge"
    private const val K_KEEP_AWAKE = "ext_keep_awake"
    private const val K_SPEED = "ext_default_speed"
    private const val K_SKIP = "ext_double_tap_skip"
    private const val K_VIDEO_ASPECT = "ext_video_aspect"
    private const val K_SWIPE_BV = "ext_swipe_bv"
    private const val K_AUTOPLAY = "ext_autoplay_next"
    private const val K_PLAYER_HIDE = "ext_player_hide_sec"

    fun read(sp: SharedPreferences): VaultCustomizationExtras = VaultCustomizationExtras(
        accentSaturation = sp.getFloat(K_SAT, 0.78f),
        glassIntensity = sp.getFloat(K_GLASS, 0.65f),
        cardBorderStyle = CardBorderStyle.fromId(sp.getString(K_BORDER, null)),
        gradientMeshHeaderEnabled = sp.getBoolean(K_MESH, true),
        reduceMotionEnabled = sp.getBoolean(K_REDUCE_MOTION, false),
        homeSectionOrder = sp.getString(K_HOME_ORDER, null)
            ?.split(",")?.filter { it.isNotBlank() }.orEmpty(),
        hiddenHomeSections = sp.getStringSet(K_HOME_HIDDEN, emptySet()).orEmpty().toSet(),
        navBarStyle = NavBarStyle.fromId(sp.getString(K_NAV_STYLE, null)),
        showBottomBarLabels = sp.getBoolean(K_NAV_LABELS, true),
        showMediaBadges = sp.getBoolean(K_MEDIA_BADGES, true),
        showFileExtensions = sp.getBoolean(K_FILE_EXT, true),
        compactHomeHero = sp.getBoolean(K_COMPACT_HERO, false),
        thumbnailAspectRatio = ThumbnailAspectRatio.fromId(sp.getString(K_THUMB_RATIO, null)),
        defaultSortOrder = DefaultVaultSort.fromId(sp.getString(K_SORT, null)),
        defaultAlbumView = AlbumViewStyle.fromId(sp.getString(K_ALBUM_VIEW, null)),
        keypadStyle = KeypadVisualStyle.fromId(sp.getString(K_KEYPAD, null)),
        pinDotMaskStyle = PinDotMaskStyle.fromId(sp.getString(K_PIN_MASK, null)),
        showKeypadHints = sp.getBoolean(K_KEYPAD_HINTS, true),
        pinAutoSubmit = sp.getBoolean(K_AUTO_SUBMIT, true),
        wrongPinShakeLevel = sp.getInt(K_SHAKE_LEVEL, 2),
        customLockSubtitle = sp.getString(K_LOCK_SUB, "") ?: "",
        decoyWelcomeGreeting = sp.getString(K_DECOY_GREET, "") ?: "",
        slideshowIntervalSec = sp.getInt(K_SLIDE_SEC, 5),
        slideshowTransition = SlideshowTransition.fromId(sp.getString(K_SLIDE_TRANS, null)),
        defaultImageFit = ImageFitMode.fromId(sp.getString(K_IMG_FIT, null)),
        viewerBarsAutoHideSec = sp.getInt(K_VIEWER_HIDE, 4),
        tapEdgeToNavigate = sp.getBoolean(K_TAP_EDGE, true),
        keepScreenAwakeViewer = sp.getBoolean(K_KEEP_AWAKE, true),
        defaultPlaybackSpeed = sp.getFloat(K_SPEED, 1.0f),
        doubleTapSkipSec = sp.getInt(K_SKIP, 10),
        defaultVideoAspect = VideoAspectMode.fromId(sp.getString(K_VIDEO_ASPECT, null)),
        swipeBrightnessVolumeEnabled = sp.getBoolean(K_SWIPE_BV, true),
        autoPlayNextItem = sp.getBoolean(K_AUTOPLAY, true),
        playerControlsHideSec = sp.getInt(K_PLAYER_HIDE, 3)
    ).sanitized()

    fun write(editor: SharedPreferences.Editor, e: VaultCustomizationExtras) {
        val s = e.sanitized()
        editor.putFloat(K_SAT, s.accentSaturation)
        editor.putFloat(K_GLASS, s.glassIntensity)
        editor.putString(K_BORDER, s.cardBorderStyle.id)
        editor.putBoolean(K_MESH, s.gradientMeshHeaderEnabled)
        editor.putBoolean(K_REDUCE_MOTION, s.reduceMotionEnabled)
        editor.putString(K_HOME_ORDER, s.homeSectionOrder.joinToString(","))
        editor.putStringSet(K_HOME_HIDDEN, s.hiddenHomeSections)
        editor.putString(K_NAV_STYLE, s.navBarStyle.id)
        editor.putBoolean(K_NAV_LABELS, s.showBottomBarLabels)
        editor.putBoolean(K_MEDIA_BADGES, s.showMediaBadges)
        editor.putBoolean(K_FILE_EXT, s.showFileExtensions)
        editor.putBoolean(K_COMPACT_HERO, s.compactHomeHero)
        editor.putString(K_THUMB_RATIO, s.thumbnailAspectRatio.id)
        editor.putString(K_SORT, s.defaultSortOrder.id)
        editor.putString(K_ALBUM_VIEW, s.defaultAlbumView.id)
        editor.putString(K_KEYPAD, s.keypadStyle.id)
        editor.putString(K_PIN_MASK, s.pinDotMaskStyle.id)
        editor.putBoolean(K_KEYPAD_HINTS, s.showKeypadHints)
        editor.putBoolean(K_AUTO_SUBMIT, s.pinAutoSubmit)
        editor.putInt(K_SHAKE_LEVEL, s.wrongPinShakeLevel)
        editor.putString(K_LOCK_SUB, s.customLockSubtitle)
        editor.putString(K_DECOY_GREET, s.decoyWelcomeGreeting)
        editor.putInt(K_SLIDE_SEC, s.slideshowIntervalSec)
        editor.putString(K_SLIDE_TRANS, s.slideshowTransition.id)
        editor.putString(K_IMG_FIT, s.defaultImageFit.id)
        editor.putInt(K_VIEWER_HIDE, s.viewerBarsAutoHideSec)
        editor.putBoolean(K_TAP_EDGE, s.tapEdgeToNavigate)
        editor.putBoolean(K_KEEP_AWAKE, s.keepScreenAwakeViewer)
        editor.putFloat(K_SPEED, s.defaultPlaybackSpeed)
        editor.putInt(K_SKIP, s.doubleTapSkipSec)
        editor.putString(K_VIDEO_ASPECT, s.defaultVideoAspect.id)
        editor.putBoolean(K_SWIPE_BV, s.swipeBrightnessVolumeEnabled)
        editor.putBoolean(K_AUTOPLAY, s.autoPlayNextItem)
        editor.putInt(K_PLAYER_HIDE, s.playerControlsHideSec)
    }
}
