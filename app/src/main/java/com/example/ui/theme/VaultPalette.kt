package com.example.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import java.util.Calendar

enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "System"),
    DARK("dark", "Dark"),
    LIGHT("light", "Light"),
    SCHEDULED("scheduled", "Scheduled");

    companion object {
        fun fromId(id: String?): ThemeMode {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: SYSTEM
        }

        fun resolveIsDark(
            mode: ThemeMode,
            systemDark: Boolean,
            scheduleStartMinutes: Int = 20 * 60,
            scheduleEndMinutes: Int = 7 * 60,
            nowMinutesOfDay: Int = currentMinutesOfDay()
        ): Boolean = when (mode) {
            SYSTEM -> systemDark
            DARK -> true
            LIGHT -> false
            SCHEDULED -> isMinuteInDarkWindow(nowMinutesOfDay, scheduleStartMinutes, scheduleEndMinutes)
        }

        fun isMinuteInDarkWindow(
            minuteOfDay: Int,
            startMinutes: Int,
            endMinutes: Int
        ): Boolean {
            val now = ((minuteOfDay % 1440) + 1440) % 1440
            val start = ((startMinutes % 1440) + 1440) % 1440
            val end = ((endMinutes % 1440) + 1440) % 1440
            return if (start == end) {
                true
            } else if (start < end) {
                now in start until end
            } else {
                now >= start || now < end
            }
        }

        fun currentMinutesOfDay(): Int {
            val cal = Calendar.getInstance()
            return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        }
    }
}

enum class DarkSurfaceStyle(val id: String, val label: String, val subtitle: String) {
    AMOLED("amoled", "AMOLED Black", "Pure pitch-black canvas for OLED screens"),
    MIDNIGHT_DUSK("midnight_dusk", "Midnight Dusk", "Soft slate-navy canvas that reduces nighttime glare");

    companion object {
        fun fromId(id: String?): DarkSurfaceStyle {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: AMOLED
        }
    }
}

enum class LightSurfaceStyle(val id: String, val label: String, val subtitle: String) {
    DAYLIGHT("daylight", "Crisp Daylight", "Clean cool-white paper for bright rooms"),
    WARM_SEPIA("warm_sepia", "Warm Sepia", "Low-glare ivory reading paper with warm ink");

    companion object {
        fun fromId(id: String?): LightSurfaceStyle {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: DAYLIGHT
        }
    }
}

enum class TextScalePreset(val id: String, val label: String, val scaleFactor: Float) {
    COMPACT("compact", "Compact", 0.90f),
    STANDARD("standard", "Standard", 1.00f),
    COMFORTABLE("comfortable", "Comfort", 1.12f),
    LARGE("large", "Large", 1.24f);

    companion object {
        fun fromId(id: String?): TextScalePreset {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: STANDARD
        }
    }
}

enum class CoverThemePolicy(val id: String, val label: String, val subtitle: String) {
    MATCH_SYSTEM("match_system", "Match System", "Covers blend with device Light/Dark theme"),
    SYNC_VAULT("sync_vault", "Sync Vault", "Covers follow your chosen vault polarity"),
    ALWAYS_DARK("always_dark", "Stealth Dark", "Covers remain pure dark regardless of mode"),
    ALWAYS_LIGHT("always_light", "Daylight Cover", "Covers remain bright light regardless of mode");

    companion object {
        fun fromId(id: String?): CoverThemePolicy {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: MATCH_SYSTEM
        }
    }
}

data class SchedulePreset(
    val id: String,
    val label: String,
    val startMinutes: Int,
    val endMinutes: Int,
    val subtitle: String
)

val DARK_SCHEDULE_PRESETS = listOf(
    SchedulePreset("sunset_sunrise", "Sunset – Sunrise", 19 * 60, 6 * 60 + 30, "7:00 PM → 6:30 AM"),
    SchedulePreset("twilight", "Twilight", 18 * 60 + 30, 6 * 60, "6:30 PM → 6:00 AM"),
    SchedulePreset("evening", "Evening", 20 * 60, 7 * 60, "8:00 PM → 7:00 AM"),
    SchedulePreset("bedtime", "Bedtime", 22 * 60, 7 * 60 + 30, "10:00 PM → 7:30 AM")
)

enum class TypographyStyle(val id: String, val label: String, val subtitle: String) {
    MODERN_GEOMETRIC("modern_geometric", "Geometric", "Plus Jakarta Sans + Inter"),
    EDITORIAL_CLASSIC("editorial_classic", "Editorial", "Playfair Display + Inter"),
    COMPACT_UTILITY("compact_utility", "Compact", "Space Grotesk + Crisp Scan"),
    MONO_TECH("mono_tech", "Mono Tech", "JetBrains Mono + Inter"),
    CLASSIC_NASKH("classic_naskh", "Classic Naskh", "Noto Naskh + Inter");

    companion object {
        fun fromId(id: String?): TypographyStyle {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: MODERN_GEOMETRIC
        }
    }
}

/**
 * Obsidian Aurora & Daylight dynamic accent palettes, including Android 12+ Material You Wallpaper Dynamic.
 * Provides contrast-tuned tokens for AMOLED Dark, Midnight Dusk, Daylight Light, and Warm Sepia surfaces.
 */
enum class VaultPalette(
    val id: String,
    val displayName: String,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val solidAccent: Color,
    val lightPrimaryAccent: Color,
    val lightSecondaryAccent: Color,
    val lightSolidAccent: Color
) {
    WALLPAPER_DYNAMIC(
        id = "wallpaper_dynamic",
        displayName = "Wallpaper (Material You)",
        primaryAccent = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFF818CF8),
        solidAccent = Color(0xFF0284C7),
        lightPrimaryAccent = Color(0xFF0284C7),
        lightSecondaryAccent = Color(0xFF4F46E5),
        lightSolidAccent = Color(0xFF0369A1)
    ),
    EMERALD_MINT(
        id = "emerald_mint",
        displayName = "Emerald Mint",
        primaryAccent = Color(0xFF10B981),
        secondaryAccent = Color(0xFF34D399),
        solidAccent = Color(0xFF059669),
        lightPrimaryAccent = Color(0xFF047857),
        lightSecondaryAccent = Color(0xFF059669),
        lightSolidAccent = Color(0xFF047857)
    ),
    AURORA_CYAN(
        id = "aurora_cyan",
        displayName = "Aurora Cyan",
        primaryAccent = Color(0xFF0284C7),
        secondaryAccent = Color(0xFF2DD4F0),
        solidAccent = Color(0xFF0EA5E9),
        lightPrimaryAccent = Color(0xFF0369A1),
        lightSecondaryAccent = Color(0xFF0284C7),
        lightSolidAccent = Color(0xFF0369A1)
    ),
    CYBER_VIOLET(
        id = "cyber_violet",
        displayName = "Cyber Violet",
        primaryAccent = Color(0xFF6366F1),
        secondaryAccent = Color(0xFF8B7BFF),
        solidAccent = Color(0xFF7C3AED),
        lightPrimaryAccent = Color(0xFF4F46E5),
        lightSecondaryAccent = Color(0xFF6D28D9),
        lightSolidAccent = Color(0xFF5B21B6)
    ),
    SUNSET_AMBER(
        id = "sunset_amber",
        displayName = "Sunset Amber",
        primaryAccent = Color(0xFFD97706),
        secondaryAccent = Color(0xFFF59E0B),
        solidAccent = Color(0xFFB45309),
        lightPrimaryAccent = Color(0xFFB45309),
        lightSecondaryAccent = Color(0xFFD97706),
        lightSolidAccent = Color(0xFFB45309)
    ),
    STEALTH_MONO(
        id = "stealth_mono",
        displayName = "Stealth Mono",
        primaryAccent = Color(0xFF64748B),
        secondaryAccent = Color(0xFFCBD5E1),
        solidAccent = Color(0xFF475569),
        lightPrimaryAccent = Color(0xFF334155),
        lightSecondaryAccent = Color(0xFF0F172A),
        lightSolidAccent = Color(0xFF1E293B)
    );

    val isWallpaperDynamic: Boolean
        get() = this == WALLPAPER_DYNAMIC

    fun resolveAccents(isDark: Boolean, highContrast: Boolean = false): Triple<Color, Color, Color> {
        return if (isDark) {
            Triple(primaryAccent, secondaryAccent, solidAccent)
        } else if (highContrast) {
            Triple(lightSolidAccent, lightPrimaryAccent, lightSolidAccent)
        } else {
            Triple(lightPrimaryAccent, lightSecondaryAccent, lightSolidAccent)
        }
    }

    val gradientBrush: Brush
        get() = Brush.linearGradient(listOf(primaryAccent, secondaryAccent))

    fun adaptiveBrush(isDark: Boolean): Brush {
        return if (isDark) {
            Brush.linearGradient(listOf(primaryAccent, secondaryAccent))
        } else {
            Brush.linearGradient(listOf(lightPrimaryAccent, lightSecondaryAccent))
        }
    }

    companion object {
        fun fromId(id: String?): VaultPalette {
            return entries.find { it.id.equals(id, ignoreCase = true) } ?: EMERALD_MINT
        }
    }
}

val LocalVaultPalette = compositionLocalOf { VaultPalette.EMERALD_MINT }
val LocalThemeMode = compositionLocalOf { ThemeMode.SYSTEM }
val LocalDarkSurfaceStyle = compositionLocalOf { DarkSurfaceStyle.AMOLED }
val LocalLightSurfaceStyle = compositionLocalOf { LightSurfaceStyle.DAYLIGHT }
val LocalTextScalePreset = compositionLocalOf { TextScalePreset.STANDARD }
val LocalCoverThemePolicy = compositionLocalOf { CoverThemePolicy.MATCH_SYSTEM }
val LocalTypographyStyle = compositionLocalOf { TypographyStyle.MODERN_GEOMETRIC }
val LocalAmbientTintEnabled = compositionLocalOf { true }
val LocalOledExtraDim = compositionLocalOf { 0f }
val LocalReduceBlur = compositionLocalOf { false }
