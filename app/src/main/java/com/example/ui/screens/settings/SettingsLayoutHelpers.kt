package com.example.ui.screens.settings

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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SimCard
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics

enum class SettingsHubCategory(val label: String) {
    APPEARANCE("Appearance"),
    SECURITY("Security & Lock"),
    DISGUISE("Disguise & Cover"),
    INTRUDER("Intruder Log"),
    PLAYBACK("Playback Privacy"),
    STORAGE("Storage & Backup")
}

data class SettingsFilterFlags(
    val queryNormalized: String,
    val matchAppearanceTheme: Boolean,
    val matchAppearanceContrast: Boolean,
    val matchAppearanceCover: Boolean,
    val matchAppearanceFont: Boolean,
    val matchAppearancePalette: Boolean,
    val showAppearanceHub: Boolean,
    val matchAutoLock: Boolean,
    val matchChangePin: Boolean,
    val matchDecoyPin: Boolean,
    val matchBiometric: Boolean,
    val matchFlagSecure: Boolean,
    val matchWatermark: Boolean,
    val matchAutoWipe: Boolean,
    val matchScreenOff: Boolean,
    val matchFlip: Boolean,
    val matchShake: Boolean,
    val matchClipboard: Boolean,
    val matchReauth: Boolean,
    val matchShuffle: Boolean,
    val matchHaptic: Boolean,
    val showSecurityHub: Boolean,
    val matchDisguisePicker: Boolean,
    val matchDirectPin: Boolean,
    val matchGoStraight: Boolean,
    val matchHelplines: Boolean,
    val matchShortcuts: Boolean,
    val showDisguiseHub: Boolean,
    val matchIntruder: Boolean,
    val matchHeadphone: Boolean,
    val matchVolume: Boolean,
    val matchResumeBanner: Boolean,
    val matchPauseLock: Boolean,
    val matchAutoResume: Boolean,
    val matchRepeat: Boolean,
    val showPlaybackHub: Boolean,
    val matchFolder: Boolean,
    val matchTools: Boolean,
    val matchPermissions: Boolean,
    val matchBackup: Boolean,
    val matchPrivacyReset: Boolean,
    val showStorageHub: Boolean
) {
    val anyHubMatches: Boolean
        get() = showAppearanceHub || showSecurityHub || showDisguiseHub || matchIntruder || showPlaybackHub || showStorageHub
}

fun evaluateSettingsFilter(searchQuery: String, isDecoyActive: Boolean): SettingsFilterFlags {
    val q = searchQuery.trim().lowercase()
    fun matches(vararg keywords: String): Boolean = q.isEmpty() || keywords.any { it.contains(q, ignoreCase = true) }

    val matchAppearanceTheme = matches("theme", "dark", "light", "system", "mode", "polarity", "appearance", "scheduled", "sunset", "bedtime", "sepia", "midnight", "dusk", "amoled")
    val matchAppearanceContrast = matches("contrast", "daylight", "sunlight", "readability", "high contrast", "ambient", "tint", "gradient")
    val matchAppearanceCover = matches("cover", "disguise theme", "stealth", "sync vault", "polarity")
    val matchAppearanceFont = matches("font", "typography", "text", "editorial", "geometric", "compact", "size", "scale", "large", "comfort")
    val matchAppearancePalette = matches("palette", "accent", "color", "emerald", "cyan", "violet", "amber", "mono")
    val showAppearanceHub = matchAppearanceTheme || matchAppearanceContrast || matchAppearanceCover || matchAppearanceFont || matchAppearancePalette

    val matchAutoLock = matches("auto-lock", "lock", "timeout", "pin")
    val matchChangePin = matches("pin", "password", "passcode", "master")
    val matchDecoyPin = !isDecoyActive && matches("decoy", "duress", "pin", "safe")
    val matchBiometric = matches("biometric", "fingerprint", "face", "unlock")
    val matchFlagSecure = matches("flag_secure", "screen privacy", "screenshot", "recents", "curtain", "blur", "switcher")
    val matchWatermark = matches("watermark", "leak", "stamp")
    val matchAutoWipe = matches("wipe", "auto-wipe", "inactivity", "erase")
    val matchScreenOff = matches("screen-off", "power", "lock")
    val matchFlip = matches("flip", "panic", "lock")
    val matchShake = matches("shake", "panic", "emergency", "lock", "sensitivity")
    val matchClipboard = matches("clipboard", "copy", "auto-clear", "secret", "timer")
    val matchReauth = matches("re-auth", "pin", "export", "delete", "sensitive")
    val matchShuffle = matches("shuffle", "keypad", "smudge")
    val matchHaptic = matches("haptic", "vibration", "tactile")
    val showSecurityHub = matchAutoLock || matchChangePin || matchDecoyPin || matchBiometric ||
        matchFlagSecure || matchWatermark || matchAutoWipe || matchScreenOff || matchFlip ||
        matchShake || matchClipboard || matchReauth || matchShuffle || matchHaptic

    val matchDisguisePicker = matches("disguise", "cover", "sim", "calculator", "notes", "weather", "clock")
    val matchDirectPin = matches("direct pin", "intercept", "launch")
    val matchGoStraight = matches("straight", "vault", "panel", "skip")
    val matchHelplines = matches("helpline", "jazz", "zong", "carrier", "phone")
    val matchShortcuts = matches("shortcut", "widget", "home screen", "launcher")
    val showDisguiseHub = matchDisguisePicker || matchDirectPin || matchGoStraight || matchHelplines || matchShortcuts

    val matchIntruder = !isDecoyActive && matches("intruder", "camera", "selfie", "photo", "break-in", "log", "threshold", "retention", "biometric")

    val matchHeadphone = matches("headphone", "earphone", "disconnect", "unplug", "pause")
    val matchVolume = matches("volume", "mute", "speaker", "disconnect")
    val matchResumeBanner = matches("resume", "banner", "disconnect")
    val matchPauseLock = matches("pause", "music", "audio", "lock", "video")
    val matchAutoResume = matches("auto-resume", "unlock", "playback")
    val matchRepeat = matches("repeat", "loop", "queue", "playback")
    val showPlaybackHub = matchHeadphone || matchVolume || matchResumeBanner || matchPauseLock || matchAutoResume || matchRepeat

    val matchFolder = matches("folder", "nomedia", "storage", "saf", "encrypt", "aes", "gcm", "blob", "legacy")
    val matchTools = matches("checklist", "duplicate", "sync", "rescan", "diagnostic", "logs", "maintenance", "cache", "trash")
    val matchPermissions = matches("permission", "notification", "biometric", "wizard")
    val matchBackup = !isDecoyActive && matches("backup", "export", "restore", "metadata", "passphrase", "vbk", "verify", "dry", "reminder", "schedule")
    val matchPrivacyReset = matches("privacy", "disclosure", "encryption", "reset", "wipe")
    val showStorageHub = matchFolder || matchTools || matchPermissions || matchBackup || matchPrivacyReset

    return SettingsFilterFlags(
        queryNormalized = q,
        matchAppearanceTheme = matchAppearanceTheme,
        matchAppearanceContrast = matchAppearanceContrast,
        matchAppearanceCover = matchAppearanceCover,
        matchAppearanceFont = matchAppearanceFont,
        matchAppearancePalette = matchAppearancePalette,
        showAppearanceHub = showAppearanceHub,
        matchAutoLock = matchAutoLock,
        matchChangePin = matchChangePin,
        matchDecoyPin = matchDecoyPin,
        matchBiometric = matchBiometric,
        matchFlagSecure = matchFlagSecure,
        matchWatermark = matchWatermark,
        matchAutoWipe = matchAutoWipe,
        matchScreenOff = matchScreenOff,
        matchFlip = matchFlip,
        matchShake = matchShake,
        matchClipboard = matchClipboard,
        matchReauth = matchReauth,
        matchShuffle = matchShuffle,
        matchHaptic = matchHaptic,
        showSecurityHub = showSecurityHub,
        matchDisguisePicker = matchDisguisePicker,
        matchDirectPin = matchDirectPin,
        matchGoStraight = matchGoStraight,
        matchHelplines = matchHelplines,
        matchShortcuts = matchShortcuts,
        showDisguiseHub = showDisguiseHub,
        matchIntruder = matchIntruder,
        matchHeadphone = matchHeadphone,
        matchVolume = matchVolume,
        matchResumeBanner = matchResumeBanner,
        matchPauseLock = matchPauseLock,
        matchAutoResume = matchAutoResume,
        matchRepeat = matchRepeat,
        showPlaybackHub = showPlaybackHub,
        matchFolder = matchFolder,
        matchTools = matchTools,
        matchPermissions = matchPermissions,
        matchBackup = matchBackup,
        matchPrivacyReset = matchPrivacyReset,
        showStorageHub = showStorageHub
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
            placeholder = { Text("Filter settings...", color = VColor.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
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
            items(visibleCategories.size) { idx ->
                val cat = visibleCategories[idx]
                val isSel = selectedCategory == cat && isQueryEmpty
                val catIcon = when (cat) {
                    SettingsHubCategory.APPEARANCE -> Icons.Default.Palette
                    SettingsHubCategory.SECURITY -> Icons.Default.Lock
                    SettingsHubCategory.DISGUISE -> Icons.Default.SimCard
                    SettingsHubCategory.INTRUDER -> Icons.Default.Shield
                    SettingsHubCategory.PLAYBACK -> Icons.Default.PlayCircle
                    SettingsHubCategory.STORAGE -> Icons.Default.Storage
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
                        Icon(catIcon, contentDescription = null, tint = if (isSel) VColor.AccentSolid else VColor.TextSecondary, modifier = Modifier.size(20.dp))
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            color = VColor.TextPrimary
                        )
                    }
                }
            }
        }
    }
}
