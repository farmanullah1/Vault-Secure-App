package com.example.ui.screens.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics

enum class SettingsHubCategory(
    @param:StringRes val labelRes: Int,
    val label: String
) {
    SECURITY(R.string.settings_cat_security, "Security"),
    GALLERY(R.string.settings_cat_gallery, "Gallery"),
    FILE_MANAGER(R.string.settings_cat_file_manager, "File Manager"),
    FAR_GALLERY(R.string.settings_cat_far_gallery, "Far-Gallery Integration"),
    STORAGE(R.string.settings_cat_storage, "Storage"),
    BACKUP(R.string.settings_cat_backup, "Backup"),
    APPEARANCE(R.string.settings_cat_appearance, "Appearance"),
    PLAYBACK(R.string.settings_cat_playback, "Playback"),
    BROWSER(R.string.settings_cat_browser, "Browser"),
    PRIVACY(R.string.settings_cat_privacy, "Privacy"),
    LANGUAGE(R.string.settings_cat_language, "Language"),
    ABOUT(R.string.settings_cat_about, "About")
}

data class SettingsFilterFlags(
    val queryNormalized: String,
    // Security (includes Lock + Disguise)
    val matchAutoLock: Boolean,
    val matchChangePin: Boolean,
    val matchDecoyPin: Boolean,
    val matchBiometric: Boolean,
    val matchScreenOff: Boolean,
    val matchFlip: Boolean,
    val matchShake: Boolean,
    val matchReauth: Boolean,
    val matchShuffle: Boolean,
    val matchHaptic: Boolean,
    val matchAutoWipe: Boolean,
    val matchDisguisePicker: Boolean,
    val matchDirectPin: Boolean,
    val matchGoStraight: Boolean,
    val matchHelplines: Boolean,
    val matchShortcuts: Boolean,
    val showSecurityHub: Boolean,
    // Gallery
    val showGalleryHub: Boolean,
    // File Manager
    val showFileManagerHub: Boolean,
    // Far Gallery Integration
    val showFarGalleryHub: Boolean,
    // Storage
    val matchFolder: Boolean,
    val matchTools: Boolean,
    val matchPermissions: Boolean,
    val showStorageHub: Boolean,
    // Backup
    val showBackupHub: Boolean,
    // Appearance
    val matchAppearanceTheme: Boolean,
    val matchAppearanceContrast: Boolean,
    val matchAppearanceCover: Boolean,
    val matchAppearanceFont: Boolean,
    val matchAppearancePalette: Boolean,
    val showAppearanceHub: Boolean,
    // Playback
    val matchHeadphone: Boolean,
    val matchVolume: Boolean,
    val matchResumeBanner: Boolean,
    val matchPauseLock: Boolean,
    val matchAutoResume: Boolean,
    val matchRepeat: Boolean,
    val showPlaybackHub: Boolean,
    // Browser
    val showBrowserHub: Boolean,
    // Privacy (screen privacy, curtain, watermark, reduce motion/blur, clipboard, intruder, audit timeline)
    val matchFlagSecure: Boolean,
    val matchWatermark: Boolean,
    val matchReduceEffects: Boolean,
    val matchClipboard: Boolean,
    val matchIntruder: Boolean,
    val matchAuditTimeline: Boolean,
    val showPrivacyHub: Boolean,
    // Language
    val showLanguageHub: Boolean,
    // About
    val matchPrivacyDisclosure: Boolean,
    val matchDiagnostics: Boolean,
    val matchSafeReset: Boolean,
    val showAboutHub: Boolean
) {
    val anyHubMatches: Boolean
        get() = showSecurityHub || showGalleryHub || showFileManagerHub || showFarGalleryHub ||
            showStorageHub || showBackupHub || showAppearanceHub || showPlaybackHub ||
            showBrowserHub || showPrivacyHub || showLanguageHub || showAboutHub
}

fun evaluateSettingsFilter(searchQuery: String, isDecoyActive: Boolean): SettingsFilterFlags {
    val q = searchQuery.trim().lowercase()
    fun matches(vararg keywords: String): Boolean = q.isEmpty() || keywords.any { it.contains(q, ignoreCase = true) }

    // Security & Disguise
    val matchAutoLock = matches("auto-lock", "lock", "timeout", "pin", "security")
    val matchChangePin = matches("pin", "password", "passcode", "master", "security")
    val matchDecoyPin = !isDecoyActive && matches("decoy", "duress", "pin", "safe", "security")
    val matchBiometric = matches("biometric", "fingerprint", "face", "unlock", "security")
    val matchScreenOff = matches("screen-off", "power", "lock", "security")
    val matchFlip = matches("flip", "panic", "lock", "security")
    val matchShake = matches("shake", "panic", "emergency", "lock", "sensitivity", "security")
    val matchReauth = matches("re-auth", "pin", "export", "delete", "sensitive", "security")
    val matchShuffle = matches("shuffle", "keypad", "smudge", "security")
    val matchHaptic = matches("haptic", "vibration", "tactile", "security")
    val matchAutoWipe = matches("wipe", "auto-wipe", "inactivity", "erase", "security")
    val matchDisguisePicker = matches("disguise", "cover", "sim", "calculator", "notes", "weather", "clock", "security")
    val matchDirectPin = matches("direct pin", "intercept", "launch", "disguise")
    val matchGoStraight = matches("straight", "vault", "panel", "skip", "disguise")
    val matchHelplines = matches("helpline", "jazz", "zong", "carrier", "phone", "disguise")
    val matchShortcuts = matches("shortcut", "widget", "home screen", "launcher", "disguise")
    val showSecurityHub = matchAutoLock || matchChangePin || matchDecoyPin || matchBiometric ||
        matchScreenOff || matchFlip || matchShake || matchReauth || matchShuffle || matchHaptic ||
        matchAutoWipe || matchDisguisePicker || matchDirectPin || matchGoStraight ||
        matchHelplines || matchShortcuts

    // Gallery
    val showGalleryHub = matches(
        "gallery", "grid", "columns", "masonry", "filename", "caption", "timeline",
        "day", "month", "year", "sort", "length", "duration", "blur", "hide", "folder privacy", "thumbnail"
    )

    // File Manager
    val showFileManagerHub = matches(
        "file manager", "files", "directory", "directories", "folder", "hidden",
        "list", "grid", "sort", "zip", "archive"
    )

    // Far-Gallery Integration
    val showFarGalleryHub = !isDecoyActive && matches(
        "far-gallery", "far gallery", "integration", "saf", "share import", "sync", "duplicate", "sha256", "exif"
    )

    // Storage
    val matchFolder = matches("folder", "nomedia", "storage", "saf", "encrypt", "aes", "gcm", "blob", "legacy", "trash", "recycle", "analyzer")
    val matchTools = matches("checklist", "duplicate", "sync", "rescan", "maintenance", "cache", "cleanup", "original", "storage")
    val matchPermissions = matches("permission", "notification", "biometric", "wizard", "storage")
    val showStorageHub = matchFolder || matchTools || matchPermissions

    // Backup
    val showBackupHub = !isDecoyActive && matches(
        "backup", "export", "restore", "metadata", "passphrase", "vbk", "vbk2", "vbk3",
        "vaultpack", "verify", "dry", "reminder", "schedule"
    )

    // Appearance
    val matchAppearanceTheme = matches("theme", "dark", "light", "system", "mode", "polarity", "appearance", "scheduled", "sunset", "bedtime", "sepia", "midnight", "dusk", "amoled", "glass")
    val matchAppearanceContrast = matches("contrast", "daylight", "sunlight", "readability", "high contrast", "ambient", "tint", "gradient", "appearance")
    val matchAppearanceCover = matches("cover", "disguise theme", "stealth", "sync vault", "polarity", "appearance", "title", "branding", "weather")
    val matchAppearanceFont = matches("font", "typography", "text", "editorial", "geometric", "compact", "size", "scale", "large", "comfort", "appearance", "density", "spacious")
    val matchAppearancePalette = matches("palette", "accent", "color", "hue", "corner", "radius", "sharp", "soft", "emerald", "cyan", "violet", "amber", "mono", "appearance")
    val showAppearanceHub = matchAppearanceTheme || matchAppearanceContrast || matchAppearanceCover ||
        matchAppearanceFont || matchAppearancePalette ||
        matches("greeting", "coach", "tips", "appearance", "tab", "bottom bar", "landing", "quick action", "order", "reset")

    // Playback
    val matchHeadphone = matches("headphone", "earphone", "disconnect", "unplug", "pause", "playback")
    val matchVolume = matches("volume", "mute", "speaker", "disconnect", "playback")
    val matchResumeBanner = matches("resume", "banner", "disconnect", "playback")
    val matchPauseLock = matches("pause", "music", "audio", "lock", "video", "playback")
    val matchAutoResume = matches("auto-resume", "unlock", "playback")
    val matchRepeat = matches("repeat", "loop", "queue", "playback")
    val showPlaybackHub = matchHeadphone || matchVolume || matchResumeBanner ||
        matchPauseLock || matchAutoResume || matchRepeat

    // Browser
    val showBrowserHub = matches(
        "browser", "private browser", "adblock", "tracker", "https", "tabs", "incognito", "bookmark"
    )

    // Privacy
    val matchFlagSecure = matches("flag_secure", "screen privacy", "screenshot", "recents", "curtain", "blur", "switcher", "privacy")
    val matchWatermark = matches("watermark", "leak", "stamp", "privacy", "opacity", "angle", "timestamp", "export", "prefix", "folder")
    val matchReduceEffects = matches("reduce motion", "reduce blur", "glass", "animation", "battery", "privacy")
    val matchClipboard = matches("clipboard", "copy", "auto-clear", "secret", "timer", "privacy")
    val matchIntruder = !isDecoyActive && matches("intruder", "camera", "selfie", "photo", "break-in", "log", "threshold", "retention", "biometric", "privacy")
    val matchAuditTimeline = !isDecoyActive && matches("audit", "timeline", "history", "security log", "privacy")
    val showPrivacyHub = matchFlagSecure || matchWatermark || matchReduceEffects ||
        matchClipboard || matchIntruder || matchAuditTimeline

    // Language
    val showLanguageHub = matches(
        "language", "urdu", "english", "rtl", "ltr", "locale", "translation", "اردو", "زبان"
    )

    // About
    val matchPrivacyDisclosure = matches("about", "version", "privacy", "disclosure", "encryption", "zero-network", "architecture")
    val matchDiagnostics = !isDecoyActive && matches("about", "diagnostic", "logs", "bug", "health", "version", "error", "crash", "stack")
    val matchSafeReset = matches("about", "reset", "wipe", "safe reset")
    val showAboutHub = matchPrivacyDisclosure || matchDiagnostics || matchSafeReset

    return SettingsFilterFlags(
        queryNormalized = q,
        matchAutoLock = matchAutoLock,
        matchChangePin = matchChangePin,
        matchDecoyPin = matchDecoyPin,
        matchBiometric = matchBiometric,
        matchScreenOff = matchScreenOff,
        matchFlip = matchFlip,
        matchShake = matchShake,
        matchReauth = matchReauth,
        matchShuffle = matchShuffle,
        matchHaptic = matchHaptic,
        matchAutoWipe = matchAutoWipe,
        matchDisguisePicker = matchDisguisePicker,
        matchDirectPin = matchDirectPin,
        matchGoStraight = matchGoStraight,
        matchHelplines = matchHelplines,
        matchShortcuts = matchShortcuts,
        showSecurityHub = showSecurityHub,
        showGalleryHub = showGalleryHub,
        showFileManagerHub = showFileManagerHub,
        showFarGalleryHub = showFarGalleryHub,
        matchFolder = matchFolder,
        matchTools = matchTools,
        matchPermissions = matchPermissions,
        showStorageHub = showStorageHub,
        showBackupHub = showBackupHub,
        matchAppearanceTheme = matchAppearanceTheme,
        matchAppearanceContrast = matchAppearanceContrast,
        matchAppearanceCover = matchAppearanceCover,
        matchAppearanceFont = matchAppearanceFont,
        matchAppearancePalette = matchAppearancePalette,
        showAppearanceHub = showAppearanceHub,
        matchHeadphone = matchHeadphone,
        matchVolume = matchVolume,
        matchResumeBanner = matchResumeBanner,
        matchPauseLock = matchPauseLock,
        matchAutoResume = matchAutoResume,
        matchRepeat = matchRepeat,
        showPlaybackHub = showPlaybackHub,
        showBrowserHub = showBrowserHub,
        matchFlagSecure = matchFlagSecure,
        matchWatermark = matchWatermark,
        matchReduceEffects = matchReduceEffects,
        matchClipboard = matchClipboard,
        matchIntruder = matchIntruder,
        matchAuditTimeline = matchAuditTimeline,
        showPrivacyHub = showPrivacyHub,
        showLanguageHub = showLanguageHub,
        matchPrivacyDisclosure = matchPrivacyDisclosure,
        matchDiagnostics = matchDiagnostics,
        matchSafeReset = matchSafeReset,
        showAboutHub = showAboutHub
    )
}

@Composable
fun SettingsCategoryRail(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    visibleCategories: List<SettingsHubCategory>,
    selectedCategory: SettingsHubCategory,
    isQueryEmpty: Boolean,
    onSelectCategory: (SettingsHubCategory) -> Unit
) {
    Column(
        modifier = Modifier
            .width(260.dp)
            .fillMaxHeight(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_search_input"),
            placeholder = {
                Text(
                    stringResource(R.string.settings_search_placeholder),
                    color = VColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = VColor.TextSecondary) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }, modifier = Modifier.size(Dimens.Touch)) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search", tint = VColor.TextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1)
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(visibleCategories.size, key = { visibleCategories[it].name }) { idx ->
                val cat = visibleCategories[idx]
                val isSel = selectedCategory == cat && isQueryEmpty
                val catIcon = when (cat) {
                    SettingsHubCategory.SECURITY -> Icons.Default.Lock
                    SettingsHubCategory.GALLERY -> Icons.Default.PhotoLibrary
                    SettingsHubCategory.FILE_MANAGER -> Icons.Default.FolderCopy
                    SettingsHubCategory.FAR_GALLERY -> Icons.Default.CloudSync
                    SettingsHubCategory.STORAGE -> Icons.Default.Storage
                    SettingsHubCategory.BACKUP -> Icons.Default.Restore
                    SettingsHubCategory.APPEARANCE -> Icons.Default.Palette
                    SettingsHubCategory.PLAYBACK -> Icons.Default.PlayCircle
                    SettingsHubCategory.BROWSER -> Icons.Default.Public
                    SettingsHubCategory.PRIVACY -> Icons.Default.Shield
                    SettingsHubCategory.LANGUAGE -> Icons.Default.Language
                    SettingsHubCategory.ABOUT -> Icons.Default.Info
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSel) VColor.AccentContainer else VColor.Surface1,
                    border = BorderStroke(1.dp, if (isSel) VColor.AccentSolid else VColor.Outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            Haptics.tick()
                            onSelectCategory(cat)
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            catIcon,
                            contentDescription = null,
                            tint = if (isSel) VColor.AccentSolid else VColor.TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(cat.labelRes),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = VColor.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
