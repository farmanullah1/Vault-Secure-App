package com.example.security

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

enum class NavBadgeStyle(val id: String) {
    COUNT("count"), DOT("dot"), NONE("none");
    companion object {
        fun fromId(id: String?): NavBadgeStyle =
            entries.firstOrNull { it.id.equals(id, true) || it.name.equals(id, true) } ?: COUNT
    }
}

enum class HomeHeroStyle(val id: String) {
    FULL("full"), COMPACT_STRIP("compact_strip"), MINIMAL_GREETING("minimal_greeting");
    companion object {
        fun fromId(id: String?): HomeHeroStyle =
            entries.firstOrNull { it.id.equals(id, true) || it.name.equals(id, true) } ?: FULL
    }
}

enum class NoteEditorFont(val id: String) {
    INTER("inter"), SERIF("serif"), MONO("mono"), NASKH("naskh");
    companion object {
        fun fromId(id: String?): NoteEditorFont =
            entries.firstOrNull { it.id.equals(id, true) || it.name.equals(id, true) } ?: INTER
    }
}

enum class NotePaperStyle(val id: String) {
    PLAIN("plain"), LINED("lined"), SEPIA("sepia"), DARK_CARBON("dark_carbon");
    companion object {
        fun fromId(id: String?): NotePaperStyle =
            entries.firstOrNull { it.id.equals(id, true) || it.name.equals(id, true) } ?: PLAIN
    }
}

enum class AudioStageStyle(val id: String) {
    VINYL_DISC("vinyl_disc"), CLEAN_CARD("clean_card"), MINIMAL_BAR("minimal_bar");
    companion object {
        fun fromId(id: String?): AudioStageStyle =
            entries.firstOrNull { it.id.equals(id, true) || it.name.equals(id, true) } ?: VINYL_DISC
    }
}

enum class CalculatorSkin(val id: String) {
    CLASSIC("classic"), MINIMAL_DARK("minimal_dark"), PASTEL_SCI("pastel_sci"), RETRO_LEDGER("retro_ledger");
    companion object {
        fun fromId(id: String?): CalculatorSkin =
            entries.firstOrNull { it.id.equals(id, true) || it.name.equals(id, true) } ?: CLASSIC
    }
}

enum class NotesCoverSkin(val id: String) {
    PAPER("paper"), DARK("dark"), CHECKLIST("checklist");
    companion object {
        fun fromId(id: String?): NotesCoverSkin =
            entries.firstOrNull { it.id.equals(id, true) || it.name.equals(id, true) } ?: PAPER
    }
}

enum class WeatherCoverSkin(val id: String) {
    SKY_GLASS("sky_glass"), MINIMALIST("minimalist");
    companion object {
        fun fromId(id: String?): WeatherCoverSkin =
            entries.firstOrNull { it.id.equals(id, true) || it.name.equals(id, true) } ?: SKY_GLASS
    }
}

enum class ClockCoverSkin(val id: String) {
    ANALOG("analog"), DIGITAL_OLED("digital_oled"), FLIP_DESK("flip_desk");
    companion object {
        fun fromId(id: String?): ClockCoverSkin =
            entries.firstOrNull { it.id.equals(id, true) || it.name.equals(id, true) } ?: ANALOG
    }
}

enum class GestureAction(val id: String) {
    NONE("none"), LOCK_COVER("lock_cover"), PAUSE_AND_LOCK("pause_and_lock"),
    OPEN_DECOY("open_decoy"), OPEN_SEARCH("open_search");
    companion object {
        fun fromId(id: String?): GestureAction =
            entries.firstOrNull { it.id.equals(id, true) || it.name.equals(id, true) } ?: NONE
    }
}

enum class WcagLevel { AAA, AA, LOW }

object ColorHexUtils {
    private val HEX_REGEX = Regex("^#?[0-9A-Fa-f]{6}$")

    fun normalizeHexOrNull(raw: String?): String? {
        val clean = raw?.trim() ?: return null
        if (clean.isEmpty() || !HEX_REGEX.matches(clean)) return null
        return "#" + clean.removePrefix("#").uppercase()
    }

    fun parseHexColorOrNull(raw: String?): Color? {
        val norm = normalizeHexOrNull(raw) ?: return null
        return runCatching {
            Color(android.graphics.Color.parseColor(norm))
        }.getOrNull()
    }

    fun colorToHex(color: Color): String {
        val r = (color.red * 255f).toInt().coerceIn(0, 255)
        val g = (color.green * 255f).toInt().coerceIn(0, 255)
        val b = (color.blue * 255f).toInt().coerceIn(0, 255)
        return String.format(java.util.Locale.US, "#%02X%02X%02X", r, g, b)
    }

    fun contrastRatio(fg: Color, bg: Color): Float {
        val l1 = fg.luminance()
        val l2 = bg.luminance()
        return (max(l1, l2) + 0.05f) / (min(l1, l2) + 0.05f)
    }

    fun wcagLevel(fg: Color, bg: Color): WcagLevel {
        val r = contrastRatio(fg, bg)
        return when {
            r >= 7.0f -> WcagLevel.AAA
            r >= 4.5f -> WcagLevel.AA
            else -> WcagLevel.LOW
        }
    }
}

data class ColorOverridesConfig(
    val primaryHex: String? = null,
    val secondaryHex: String? = null,
    val bgHex: String? = null,
    val surfaceHex: String? = null,
    val textHex: String? = null,
    val photosHex: String? = null,
    val videosHex: String? = null,
    val audioHex: String? = null,
    val filesHex: String? = null,
    val notesHex: String? = null,
    val amoledPureBlackOverride: Boolean = false
) {
    fun sanitized(): ColorOverridesConfig = copy(
        primaryHex = ColorHexUtils.normalizeHexOrNull(primaryHex),
        secondaryHex = ColorHexUtils.normalizeHexOrNull(secondaryHex),
        bgHex = ColorHexUtils.normalizeHexOrNull(bgHex),
        surfaceHex = ColorHexUtils.normalizeHexOrNull(surfaceHex),
        textHex = ColorHexUtils.normalizeHexOrNull(textHex),
        photosHex = ColorHexUtils.normalizeHexOrNull(photosHex),
        videosHex = ColorHexUtils.normalizeHexOrNull(videosHex),
        audioHex = ColorHexUtils.normalizeHexOrNull(audioHex),
        filesHex = ColorHexUtils.normalizeHexOrNull(filesHex),
        notesHex = ColorHexUtils.normalizeHexOrNull(notesHex)
    )

    val activeOverrideCount: Int
        get() = listOf(
            primaryHex, secondaryHex, bgHex, surfaceHex, textHex,
            photosHex, videosHex, audioHex, filesHex, notesHex
        ).count { it != null } + if (amoledPureBlackOverride) 1 else 0
}

data class TabAppearanceConfig(
    val customLabels: Map<String, String> = emptyMap(),
    val customIcons: Map<String, String> = emptyMap(),
    val navBadgeStyle: NavBadgeStyle = NavBadgeStyle.COUNT,
    val showTopCustomizeButton: Boolean = true
) {
    fun sanitized(): TabAppearanceConfig = copy(
        customLabels = customLabels
            .filterKeys { it in VaultCustomizationDefaults.DEFAULT_BOTTOM_TABS }
            .mapValues { it.value.trim().take(14) }
            .filterValues { it.isNotEmpty() },
        customIcons = customIcons
            .filterKeys { it in VaultCustomizationDefaults.DEFAULT_BOTTOM_TABS }
            .filterValues { it in ALLOWED_TAB_ICONS }
    )

    companion object {
        val ALLOWED_TAB_ICONS = listOf(
            "home", "dashboard", "shield", "gallery", "collections",
            "folder_open", "folder", "star", "lock", "settings", "tune"
        )
    }
}

data class ScreenLayoutsConfig(
    val homeHeroStyle: HomeHeroStyle = HomeHeroStyle.FULL,
    val homeGreetingTemplate: String = "",
    val showEdgeScrubBar: Boolean = true,
    val noteEditorFont: NoteEditorFont = NoteEditorFont.INTER,
    val noteLineSpacing: Float = 1.35f,
    val notePaperStyle: NotePaperStyle = NotePaperStyle.PLAIN,
    val noteAutoPreviewMarkdown: Boolean = false,
    val audioStageStyle: AudioStageStyle = AudioStageStyle.VINYL_DISC,
    val audioShowVisualizer: Boolean = true,
    val audioTintUsesCategory: Boolean = false,
    val homeFocusMode: Boolean = false
) {
    fun sanitized(): ScreenLayoutsConfig = copy(
        homeGreetingTemplate = homeGreetingTemplate.trim().take(36),
        noteLineSpacing = noteLineSpacing.coerceIn(1.1f, 2.0f)
    )
}

data class DisguiseSkinsConfig(
    val calculatorSkin: CalculatorSkin = CalculatorSkin.CLASSIC,
    val notesCoverSkin: NotesCoverSkin = NotesCoverSkin.PAPER,
    val weatherCoverSkin: WeatherCoverSkin = WeatherCoverSkin.SKY_GLASS,
    val clockCoverSkin: ClockCoverSkin = ClockCoverSkin.ANALOG,
    val doubleTapTopBarAction: GestureAction = GestureAction.NONE
)

data class SettingsHubConfig(
    val flatListLayout: Boolean = false,
    val showSettingsSearch: Boolean = true,
    val pinnedCardIds: Set<String> = emptySet()
) {
    fun sanitized(): SettingsHubConfig = copy(
        pinnedCardIds = pinnedCardIds.filter { it in ALLOWED_PIN_IDS }.toSet()
    )

    companion object {
        const val PIN_PRESETS = "presets"
        const val PIN_COLOR_STUDIO = "color_studio"
        const val PIN_TABS_ICONS = "tabs_icons"
        const val PIN_SCREEN_LAYOUTS = "screen_layouts"
        const val PIN_DISGUISE_SKINS = "disguise_skins"
        val ALLOWED_PIN_IDS = listOf(
            PIN_PRESETS, PIN_COLOR_STUDIO, PIN_TABS_ICONS, PIN_SCREEN_LAYOUTS, PIN_DISGUISE_SKINS
        )
    }
}

/**
 * Strictly device-local decoy visual overlay. Never exported or imported in preset JSON.
 */
data class DecoyThemeConfig(
    val separateThemeEnabled: Boolean = false,
    val decoyAccentHueDegrees: Float = 155f,
    val decoyForceDark: Boolean? = null
) {
    fun sanitized(): DecoyThemeConfig = copy(
        decoyAccentHueDegrees = decoyAccentHueDegrees.coerceIn(0f, 360f)
    )
}

data class VaultCustomizationWave2(
    val colors: ColorOverridesConfig = ColorOverridesConfig(),
    val tabs: TabAppearanceConfig = TabAppearanceConfig(),
    val screens: ScreenLayoutsConfig = ScreenLayoutsConfig(),
    val disguise: DisguiseSkinsConfig = DisguiseSkinsConfig(),
    val settingsHub: SettingsHubConfig = SettingsHubConfig(),
    val decoyTheme: DecoyThemeConfig = DecoyThemeConfig()
) {
    fun sanitized(): VaultCustomizationWave2 = copy(
        colors = colors.sanitized(),
        tabs = tabs.sanitized(),
        screens = screens.sanitized(),
        settingsHub = settingsHub.sanitized(),
        decoyTheme = decoyTheme.sanitized()
    )
}
