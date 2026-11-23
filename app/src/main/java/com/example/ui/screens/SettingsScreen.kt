package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.security.DisguiseMode
import com.example.security.PinSecurityManager
import com.example.security.VaultBlobUri
import com.example.ui.components.PinChangeDialog
import com.example.ui.screens.settings.AppearanceStudioContent
import com.example.ui.screens.settings.AutoLockDialog
import com.example.ui.screens.settings.DisguisePickerDialog
import com.example.ui.screens.settings.HelplineDialog
import com.example.ui.screens.settings.PassphraseImportDialog
import com.example.ui.screens.settings.PrivacyDisclosureDialog
import com.example.ui.screens.settings.RadioOptionDialog
import com.example.ui.screens.settings.SafeResetDialog
import com.example.ui.screens.settings.SettingsActionRow
import com.example.ui.screens.settings.SettingsCategoryHub
import com.example.ui.screens.settings.SettingsDisguiseSectionContent
import com.example.ui.screens.settings.SettingsIntruderSectionContent
import com.example.ui.screens.settings.SettingsPlaybackSectionContent
import com.example.ui.screens.settings.SettingsSecuritySectionContent
import com.example.ui.screens.settings.SettingsStorageAndBackupContent
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SettingsHubCategory(val label: String) {
    APPEARANCE("Appearance"),
    SECURITY("Security & Lock"),
    DISGUISE("Disguise & Cover"),
    INTRUDER("Intruder Log"),
    PLAYBACK("Playback Privacy"),
    STORAGE("Storage & Backup")
}

@Composable
fun SettingsScreen(
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val securityManager = viewModel.securityManager

    val hasNoMedia by viewModel.hasNoMedia.collectAsState()
    val unseenIntruderCount by viewModel.unseenIntruderCount.collectAsState()
    val activePalette by viewModel.activePalette.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val coverThemePolicy by viewModel.coverThemePolicy.collectAsState()
    val typographyStyle by viewModel.typographyStyle.collectAsState()
    val highContrastDaylight by viewModel.highContrastDaylight.collectAsState()
    val darkSurfaceStyle by viewModel.darkSurfaceStyle.collectAsState()
    val lightSurfaceStyle by viewModel.lightSurfaceStyle.collectAsState()
    val textScalePreset by viewModel.textScalePreset.collectAsState()
    val scheduleStartMinutes by viewModel.scheduleStartMinutes.collectAsState()
    val scheduleEndMinutes by viewModel.scheduleEndMinutes.collectAsState()
    val ambientTintEnabled by viewModel.ambientTintEnabled.collectAsState()
    val oledExtraDimPercent by viewModel.oledExtraDimPercent.collectAsState()
    val perCoverPolicies by viewModel.perCoverPolicies.collectAsState()
    val disguiseIconStyleId by viewModel.disguiseIconStyleId.collectAsState()
    val dashboardGreeting by viewModel.dashboardGreeting.collectAsState()
    val trashRetentionDays by viewModel.trashRetentionDays.collectAsState()
    val isDecoyActive by viewModel.isDecoyActive.collectAsState()
    val preferEncryptedInternalVault by viewModel.preferEncryptedInternalVault.collectAsState()
    val migrationProgress by viewModel.encryptedMigrationProgress.collectAsState()
    val allMedia by viewModel.allMedia.collectAsState()

    val unencryptedCount = remember(allMedia) {
        allMedia.count { !it.isEncryptedInternal && !VaultBlobUri.isVaultBlob(it.uriString) }
    }

    var searchQuery by remember { mutableStateOf("") }
    val q = searchQuery.trim().lowercase()
    fun matches(vararg keywords: String): Boolean = q.isEmpty() || keywords.any { it.contains(q, ignoreCase = true) }

    var selectedCategory by remember { mutableStateOf(SettingsHubCategory.APPEARANCE) }
    var expandAppearance by remember { mutableStateOf(true) }
    var expandSecurity by remember { mutableStateOf(false) }
    var expandDisguise by remember { mutableStateOf(false) }
    var expandIntruder by remember { mutableStateOf(false) }
    var expandPlayback by remember { mutableStateOf(false) }
    var expandStorage by remember { mutableStateOf(false) }

    // Modal state
    var showSafeResetDialog by remember { mutableStateOf(false) }
    var showHelplineDialog by remember { mutableStateOf(false) }
    var showAboutPrivacyDialog by remember { mutableStateOf(false) }
    var showAutoLockDialog by remember { mutableStateOf(false) }
    var showPinChangeDialog by remember { mutableStateOf(false) }
    var showDecoyPinDialog by remember { mutableStateOf(false) }
    var showDisguiseDialog by remember { mutableStateOf(false) }
    var showThresholdDialog by remember { mutableStateOf(false) }
    var showRetentionDialog by remember { mutableStateOf(false) }
    var showLoopDialog by remember { mutableStateOf(false) }
    var showAutoWipeDialog by remember { mutableStateOf(false) }
    var showGreetingDialog by remember { mutableStateOf(false) }
    var showTrashRetentionDialog by remember { mutableStateOf(false) }
    var showClipboardClearDialog by remember { mutableStateOf(false) }
    var showShakeSensitivityDialog by remember { mutableStateOf(false) }

    // Pending Backup Passphrase State
    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingExportIncludeWallet by remember { mutableStateOf(true) }
    var pendingExportPortablePack by remember { mutableStateOf(false) }
    var pendingImportPassphraseUri by remember { mutableStateOf<Uri?>(null) }
    val backupProgress by viewModel.backupProgress.collectAsState()

    // Persisted security/behavior toggles
    var biometricEnabled by remember { mutableStateOf(securityManager.isBiometricEnabled) }
    var flagSecureEnabled by remember { mutableStateOf(securityManager.isFlagSecureEnabled) }
    var goStraightToVault by remember { mutableStateOf(securityManager.goStraightToVault) }
    var hapticEnabled by remember { mutableStateOf(securityManager.isHapticEnabled) }
    var shuffleKeypadEnabled by remember { mutableStateOf(securityManager.isShuffleKeypadEnabled) }
    var currentAutoLock by remember { mutableIntStateOf(securityManager.autoLockSeconds) }
    var experimentalCoversEnabled by remember { mutableStateOf(securityManager.isExperimentalCoversEnabled) }
    var currentDisguise by remember { mutableStateOf(securityManager.disguiseMode) }
    var flipToLockEnabled by remember { mutableStateOf(securityManager.isFlipToLockEnabled) }
    var lockOnScreenOff by remember { mutableStateOf(securityManager.isLockOnScreenOffEnabled) }
    var directPinLaunch by remember { mutableStateOf(securityManager.isDirectPinLaunchEnabled) }
    var shakeToLock by remember { mutableStateOf(securityManager.isShakeToLockEnabled) }
    var shakeSensitivityLevel by remember { mutableIntStateOf(securityManager.shakeSensitivityLevel) }
    var clipboardClearSeconds by remember { mutableIntStateOf(securityManager.clipboardClearSeconds) }
    var shortcutSyncEnabled by remember { mutableStateOf(securityManager.isDisguiseShortcutSyncEnabled) }
    var sensitiveActionReauth by remember { mutableStateOf(securityManager.isSensitiveActionReauthRequired) }
    var watermarkEnabled by remember { mutableStateOf(securityManager.isWatermarkEnabled) }
    var autoWipeDays by remember { mutableIntStateOf(securityManager.autoWipeDays) }

    // Intruder Camera state
    var intruderPhotoEnabled by remember { mutableStateOf(securityManager.isIntruderPhotoEnabled) }
    var intruderThreshold by remember { mutableIntStateOf(securityManager.intruderThreshold) }
    var captureOnBiometricFailure by remember { mutableStateOf(securityManager.isCaptureOnBiometricFailureEnabled) }
    var intruderRetention by remember { mutableIntStateOf(securityManager.intruderRetentionCount) }
    var isTestingCapture by remember { mutableStateOf(false) }

    // Playback Privacy state
    var stopOnHeadphoneDisconnect by remember { mutableStateOf(securityManager.isStopOnHeadphoneDisconnectEnabled) }
    var setVolumeZeroOnDisconnect by remember { mutableStateOf(securityManager.isSetVolumeZeroOnDisconnectEnabled) }
    var showResumeBanner by remember { mutableStateOf(securityManager.isShowResumeBannerEnabled) }
    var pauseAudioOnLock by remember { mutableStateOf(securityManager.isPauseAudioOnLockEnabled) }
    var autoResumeAfterUnlock by remember { mutableStateOf(securityManager.isAutoResumeAfterUnlockEnabled) }
    var defaultLoopMode by remember { mutableIntStateOf(securityManager.defaultLoopMode) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        intruderPhotoEnabled = isGranted
        securityManager.isIntruderPhotoEnabled = isGranted
        viewModel.messenger.show(
            if (isGranted) "Intruder photo enabled" else "Camera permission denied; attempts logged without photo",
            isError = !isGranted
        )
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        viewModel.messenger.show(if (isGranted) "Notification permission granted" else "Permission denied", isError = !isGranted)
    }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.setVaultFolder(uri)
            viewModel.messenger.show("Vault folder configured")
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null) {
            val pass = pendingExportPassphrase
            val includeWallet = pendingExportIncludeWallet
            val portablePack = pendingExportPortablePack
            pendingExportPassphrase = null
            pendingExportPortablePack = false
            if (!pass.isNullOrBlank()) {
                if (portablePack) {
                    viewModel.exportPortableVaultPack(uri, pass, includeWallet)
                } else {
                    viewModel.exportPassphraseBackup(uri, pass, includeWallet)
                }
            } else {
                viewModel.exportMetadataBackup(uri)
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val needsPass = viewModel.inspectBackupNeedsPassphrase(uri)
                if (needsPass) {
                    pendingImportPassphraseUri = uri
                } else {
                    viewModel.importMetadataBackup(uri)
                }
            }
        }
    }

    val autoLockOptions = listOf(
        PinSecurityManager.AUTO_LOCK_IMMEDIATE to stringResource(R.string.auto_lock_immediate),
        PinSecurityManager.AUTO_LOCK_1_MIN to stringResource(R.string.auto_lock_1_min),
        PinSecurityManager.AUTO_LOCK_2_MIN to stringResource(R.string.auto_lock_2_min),
        PinSecurityManager.AUTO_LOCK_5_MIN to stringResource(R.string.auto_lock_5_min),
        PinSecurityManager.AUTO_LOCK_30_MIN to stringResource(R.string.auto_lock_30_min),
        PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE to stringResource(R.string.auto_lock_until_closed)
    )

    fun getAutoLockLabel(seconds: Int): String = when (seconds) {
        PinSecurityManager.AUTO_LOCK_IMMEDIATE -> context.getString(R.string.auto_lock_immediate)
        PinSecurityManager.AUTO_LOCK_1_MIN -> context.getString(R.string.auto_lock_1_min)
        PinSecurityManager.AUTO_LOCK_2_MIN -> context.getString(R.string.auto_lock_2_min)
        PinSecurityManager.AUTO_LOCK_5_MIN -> context.getString(R.string.auto_lock_5_min)
        PinSecurityManager.AUTO_LOCK_30_MIN -> context.getString(R.string.auto_lock_30_min)
        PinSecurityManager.AUTO_LOCK_ON_APP_CLOSE -> context.getString(R.string.auto_lock_until_closed)
        else -> "$seconds seconds"
    }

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
    val matchFlagSecure = matches("flag_secure", "screen privacy", "screenshot", "recents")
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
    val matchBackup = !isDecoyActive && matches("backup", "export", "restore", "metadata", "passphrase", "vbk")
    val matchPrivacyReset = matches("privacy", "disclosure", "encryption", "reset", "wipe")
    val showStorageHub = matchFolder || matchTools || matchPermissions || matchBackup || matchPrivacyReset

    val anyHubMatches = showAppearanceHub || showSecurityHub || showDisguiseHub || matchIntruder || showPlaybackHub || showStorageHub

    @Composable
    fun renderAppearanceHub(forceExpanded: Boolean) {
        SettingsCategoryHub(
            title = "Appearance & Typography",
            summary = "${themeMode.label} • ${typographyStyle.label} • ${activePalette.displayName}",
            icon = Icons.Default.Palette,
            expanded = forceExpanded || expandAppearance || q.isNotEmpty(),
            onToggleExpand = { expandAppearance = !expandAppearance },
            testTag = "settings_hub_appearance"
        ) {
            AppearanceStudioContent(
                themeMode = themeMode,
                onSelectThemeMode = viewModel::selectThemeMode,
                highContrastDaylight = highContrastDaylight,
                onToggleHighContrast = viewModel::setHighContrastDaylight,
                coverPolicy = coverThemePolicy,
                onSelectCoverPolicy = viewModel::selectCoverThemePolicy,
                typographyStyle = typographyStyle,
                onSelectTypographyStyle = viewModel::selectTypographyStyle,
                activePalette = activePalette,
                onSelectPalette = viewModel::selectPalette,
                darkSurfaceStyle = darkSurfaceStyle,
                onSelectDarkSurfaceStyle = viewModel::selectDarkSurfaceStyle,
                lightSurfaceStyle = lightSurfaceStyle,
                onSelectLightSurfaceStyle = viewModel::selectLightSurfaceStyle,
                textScalePreset = textScalePreset,
                onSelectTextScalePreset = viewModel::selectTextScalePreset,
                scheduleStartMinutes = scheduleStartMinutes,
                scheduleEndMinutes = scheduleEndMinutes,
                onSelectScheduleWindow = viewModel::setDarkScheduleWindow,
                ambientTintEnabled = ambientTintEnabled,
                onToggleAmbientTint = viewModel::setAmbientTintEnabled,
                oledExtraDimPercent = oledExtraDimPercent,
                onOledExtraDimChange = viewModel::setOledExtraDimPercent,
                perCoverPolicies = perCoverPolicies,
                onSetPerCoverPolicy = viewModel::setPerCoverPolicy,
                disguiseIconStyleId = disguiseIconStyleId,
                onSelectDisguiseIconStyle = viewModel::selectDisguiseIconStyle,
                showThemePolarity = matchAppearanceTheme,
                showHighContrast = matchAppearanceContrast,
                showCoverPolicy = matchAppearanceCover,
                showTypography = matchAppearanceFont,
                showPalette = matchAppearancePalette
            )
            SettingsActionRow(
                title = "Dashboard Greeting Title",
                subtitle = "Shown on your Home header: \"$dashboardGreeting\"",
                icon = Icons.Default.EditNote,
                buttonLabel = "Rename",
                onClick = { showGreetingDialog = true }
            )
            SettingsActionRow(
                title = "Reset Helpful Coach Tips",
                subtitle = "Bring back dismissed contextual feature cards",
                icon = Icons.Default.Close,
                buttonLabel = "Show",
                onClick = {
                    viewModel.resetCoachTips()
                    viewModel.messenger.show("Contextual tips restored")
                }
            )
        }
    }

    @Composable
    fun renderSecurityHub(forceExpanded: Boolean) {
        val decoyStatus = if (!isDecoyActive && securityManager.isDecoyPinSetup) " • Decoy Safe Armed" else ""
        SettingsCategoryHub(
            title = "Security & Lock",
            summary = "Locks: ${getAutoLockLabel(currentAutoLock)}${if (biometricEnabled) " • Biometrics Ready" else ""}$decoyStatus",
            icon = Icons.Default.Lock,
            expanded = forceExpanded || expandSecurity || q.isNotEmpty(),
            onToggleExpand = { expandSecurity = !expandSecurity },
            testTag = "settings_hub_security"
        ) {
            SettingsSecuritySectionContent(
                securityManager = securityManager,
                isDecoyActive = isDecoyActive,
                currentAutoLockLabel = getAutoLockLabel(currentAutoLock),
                biometricEnabled = biometricEnabled,
                onBiometricChange = { biometricEnabled = it },
                flagSecureEnabled = flagSecureEnabled,
                onFlagSecureChange = { flagSecureEnabled = it },
                watermarkEnabled = watermarkEnabled,
                onWatermarkChange = { watermarkEnabled = it },
                lockOnScreenOff = lockOnScreenOff,
                onLockOnScreenOffChange = { lockOnScreenOff = it },
                flipToLockEnabled = flipToLockEnabled,
                onFlipToLockChange = { flipToLockEnabled = it },
                shakeToLock = shakeToLock,
                onShakeToLockChange = { shakeToLock = it },
                shakeSensitivityLevel = shakeSensitivityLevel,
                clipboardClearSeconds = clipboardClearSeconds,
                shuffleKeypadEnabled = shuffleKeypadEnabled,
                onShuffleKeypadChange = { shuffleKeypadEnabled = it },
                hapticEnabled = hapticEnabled,
                onHapticChange = { hapticEnabled = it },
                sensitiveActionReauth = sensitiveActionReauth,
                onSensitiveActionReauthChange = { sensitiveActionReauth = it },
                autoWipeDays = autoWipeDays,
                matchAutoLock = matchAutoLock,
                matchChangePin = matchChangePin,
                matchDecoyPin = matchDecoyPin,
                matchBiometric = matchBiometric,
                matchFlagSecure = matchFlagSecure,
                matchWatermark = matchWatermark,
                matchScreenOff = matchScreenOff,
                matchFlip = matchFlip,
                matchShake = matchShake,
                matchClipboard = matchClipboard,
                matchShuffle = matchShuffle,
                matchHaptic = matchHaptic,
                matchReauth = matchReauth,
                matchAutoWipe = matchAutoWipe,
                onShowAutoLockDialog = { showAutoLockDialog = true },
                onShowPinChangeDialog = { showPinChangeDialog = true },
                onShowDecoyPinDialog = { showDecoyPinDialog = true },
                onShowShakeSensitivityDialog = { showShakeSensitivityDialog = true },
                onShowClipboardClearDialog = { showClipboardClearDialog = true },
                onShowAutoWipeDialog = { showAutoWipeDialog = true },
                onShowMessage = { viewModel.messenger.show(it) }
            )
        }
    }

    @Composable
    fun renderDisguiseHub(forceExpanded: Boolean) {
        val disguiseLabel = when (currentDisguise) {
            DisguiseMode.CALCULATOR -> "Calculator"
            DisguiseMode.NOTES -> "My Notes"
            DisguiseMode.WEATHER -> "Weather"
            DisguiseMode.CLOCK -> "Desk Clock"
            else -> "SIM Service"
        }
        val disguiseIcon: ImageVector = when (currentDisguise) {
            DisguiseMode.CALCULATOR -> Icons.Default.Calculate
            DisguiseMode.NOTES -> Icons.Default.EditNote
            DisguiseMode.WEATHER -> Icons.Default.Cloud
            DisguiseMode.CLOCK -> Icons.Default.AccessTime
            else -> Icons.Default.SimCard
        }
        SettingsCategoryHub(
            title = "Disguise & Cover",
            summary = "$disguiseLabel • ${if (directPinLaunch) "Direct PIN" else "Stealth Cover"}",
            icon = disguiseIcon,
            expanded = forceExpanded || expandDisguise || q.isNotEmpty(),
            onToggleExpand = { expandDisguise = !expandDisguise },
            testTag = "settings_hub_disguise"
        ) {
            SettingsDisguiseSectionContent(
                context = context,
                securityManager = securityManager,
                currentDisguise = currentDisguise,
                directPinLaunch = directPinLaunch,
                onDirectPinLaunchChange = { directPinLaunch = it },
                goStraightToVault = goStraightToVault,
                onGoStraightToVaultChange = { goStraightToVault = it },
                shortcutSyncEnabled = shortcutSyncEnabled,
                onShortcutSyncChange = { shortcutSyncEnabled = it },
                matchDisguisePicker = matchDisguisePicker,
                matchDirectPin = matchDirectPin,
                matchGoStraight = matchGoStraight,
                matchHelplines = matchHelplines,
                matchShortcuts = matchShortcuts,
                onShowDisguiseDialog = { showDisguiseDialog = true },
                onShowHelplineDialog = { showHelplineDialog = true },
                onShowMessage = { viewModel.messenger.show(it) }
            )
        }
    }

    @Composable
    fun renderIntruderHub(forceExpanded: Boolean) {
        val intruderCount = securityManager.getIntruderLogs().size
        SettingsCategoryHub(
            title = "Intruder Protection",
            summary = if (intruderPhotoEnabled) "Camera Armed ($intruderThreshold attempts) • $intruderCount logs"
            else if (intruderCount > 0) "$intruderCount failed attempt(s) logged"
            else "Passcode attempt logging active",
            icon = Icons.Default.Shield,
            accentColor = if (unseenIntruderCount > 0) VColor.Danger else VColor.AccentSolid,
            expanded = forceExpanded || expandIntruder || q.isNotEmpty(),
            onToggleExpand = { expandIntruder = !expandIntruder },
            testTag = "settings_hub_intruder"
        ) {
            SettingsIntruderSectionContent(
                context = context,
                lifecycleOwner = lifecycleOwner,
                viewModel = viewModel,
                unseenIntruderCount = unseenIntruderCount,
                intruderPhotoEnabled = intruderPhotoEnabled,
                onIntruderPhotoChange = { intruderPhotoEnabled = it },
                intruderThreshold = intruderThreshold,
                captureOnBiometricFailure = captureOnBiometricFailure,
                onCaptureBiometricChange = { captureOnBiometricFailure = it },
                intruderRetention = intruderRetention,
                isTestingCapture = isTestingCapture,
                onTestingCaptureChange = { isTestingCapture = it },
                onRequestCameraPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                onShowThresholdDialog = { showThresholdDialog = true },
                onShowRetentionDialog = { showRetentionDialog = true }
            )
        }
    }

    @Composable
    fun renderPlaybackHub(forceExpanded: Boolean) {
        val loopName = when (defaultLoopMode) {
            1 -> "Loop One"
            2 -> "Loop All"
            else -> "Repeat Off"
        }
        SettingsCategoryHub(
            title = "Playback & Media Privacy",
            summary = "$loopName • ${if (stopOnHeadphoneDisconnect) "Headphone Guard On" else "Headphone Guard Off"}",
            icon = Icons.Default.PlayCircle,
            accentColor = VColor.Videos,
            expanded = forceExpanded || expandPlayback || q.isNotEmpty(),
            onToggleExpand = { expandPlayback = !expandPlayback },
            testTag = "settings_hub_playback"
        ) {
            SettingsPlaybackSectionContent(
                securityManager = securityManager,
                loopName = loopName,
                stopOnHeadphoneDisconnect = stopOnHeadphoneDisconnect,
                onStopHeadphoneChange = { stopOnHeadphoneDisconnect = it },
                setVolumeZeroOnDisconnect = setVolumeZeroOnDisconnect,
                onSetVolumeZeroChange = { setVolumeZeroOnDisconnect = it },
                showResumeBanner = showResumeBanner,
                onShowResumeBannerChange = { showResumeBanner = it },
                pauseAudioOnLock = pauseAudioOnLock,
                onPauseAudioOnLockChange = { pauseAudioOnLock = it },
                autoResumeAfterUnlock = autoResumeAfterUnlock,
                onAutoResumeChange = { autoResumeAfterUnlock = it },
                matchHeadphone = matchHeadphone,
                matchVolume = matchVolume,
                matchResumeBanner = matchResumeBanner,
                matchPauseLock = matchPauseLock,
                matchAutoResume = matchAutoResume,
                matchRepeat = matchRepeat,
                onShowLoopDialog = { showLoopDialog = true }
            )
        }
    }

    @Composable
    fun renderStorageHub(forceExpanded: Boolean) {
        val summaryText = buildString {
            append(if (preferEncryptedInternalVault) "AES-256 Vault Active" else "SAF Folder Mode")
            append(" • ")
            append(if (hasNoMedia) ".nomedia Guard Active" else ".nomedia Missing")
        }
        SettingsCategoryHub(
            title = "Storage, Encryption & Backup",
            summary = summaryText,
            icon = Icons.Default.Storage,
            accentColor = if (hasNoMedia) VColor.Files else VColor.Warning,
            expanded = forceExpanded || expandStorage || q.isNotEmpty(),
            onToggleExpand = { expandStorage = !expandStorage },
            testTag = "settings_hub_storage"
        ) {
            SettingsStorageAndBackupContent(
                viewModel = viewModel,
                hasNoMedia = hasNoMedia,
                trashRetentionDays = trashRetentionDays,
                preferEncryptedInternalVault = preferEncryptedInternalVault,
                unencryptedCount = unencryptedCount,
                migrationProgress = migrationProgress,
                isDecoyActive = isDecoyActive,
                hasNotificationPermission = hasNotificationPermission,
                matchFolder = matchFolder,
                matchTools = matchTools,
                matchPermissions = matchPermissions,
                matchBackup = matchBackup,
                matchPrivacyReset = matchPrivacyReset,
                onLaunchFolderPicker = { folderPicker.launch(null) },
                onShowTrashRetentionDialog = { showTrashRetentionDialog = true },
                onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                onStartEncryptedExport = { passphrase, includeWallet, portablePack ->
                    pendingExportPassphrase = passphrase
                    pendingExportIncludeWallet = includeWallet
                    pendingExportPortablePack = portablePack
                    val ts = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                    val targetFileName = when {
                        !passphrase.isNullOrBlank() && portablePack -> "vault_pack_$ts.vaultpack"
                        !passphrase.isNullOrBlank() -> "vault_backup_$ts.vbk"
                        else -> "vault_backup_$ts.bak"
                    }
                    exportBackupLauncher.launch(targetFileName)
                },
                onLaunchImportBackup = { importBackupLauncher.launch(arrayOf("*/*")) },
                onShowPrivacyDisclosure = { showAboutPrivacyDialog = true },
                onShowSafeReset = { showSafeResetDialog = true }
            )
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isTwoPane = maxWidth >= 600.dp

        if (isTwoPane) {
            val visibleCategories = remember(isDecoyActive) {
                if (isDecoyActive) SettingsHubCategory.entries.filter { it != SettingsHubCategory.INTRUDER }
                else SettingsHubCategory.entries
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .width(260.dp)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_search_input"),
                        placeholder = { Text("Filter settings...", color = VColor.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = VColor.TextSecondary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(Dimens.Touch)) {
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
                            val isSel = selectedCategory == cat && q.isEmpty()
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
                                        searchQuery = ""
                                        selectedCategory = cat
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

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (q.isNotEmpty()) {
                        if (!anyHubMatches) {
                            item { EmptySearchCard(onClear = { searchQuery = "" }) }
                        } else {
                            if (showAppearanceHub) item { renderAppearanceHub(true) }
                            if (showSecurityHub) item { renderSecurityHub(true) }
                            if (showDisguiseHub) item { renderDisguiseHub(true) }
                            if (matchIntruder) item { renderIntruderHub(true) }
                            if (showPlaybackHub) item { renderPlaybackHub(true) }
                            if (showStorageHub) item { renderStorageHub(true) }
                        }
                    } else {
                        item {
                            when (selectedCategory) {
                                SettingsHubCategory.APPEARANCE -> renderAppearanceHub(true)
                                SettingsHubCategory.SECURITY -> renderSecurityHub(true)
                                SettingsHubCategory.DISGUISE -> renderDisguiseHub(true)
                                SettingsHubCategory.INTRUDER -> if (!isDecoyActive) renderIntruderHub(true)
                                SettingsHubCategory.PLAYBACK -> renderPlaybackHub(true)
                                SettingsHubCategory.STORAGE -> renderStorageHub(true)
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(84.dp)) }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Dimens.EdgeMargin),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Spacer(modifier = Modifier.height(4.dp)) }
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_search_input"),
                        placeholder = {
                            Text(
                                "Search settings (theme, font, PIN, backup, AES...)",
                                color = VColor.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = VColor.TextSecondary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(Dimens.Touch)) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search", tint = VColor.TextSecondary)
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1)
                    )
                }

                if (!anyHubMatches) {
                    item { EmptySearchCard(onClear = { searchQuery = "" }) }
                }
                if (showAppearanceHub) item { renderAppearanceHub(false) }
                if (showSecurityHub) item { renderSecurityHub(false) }
                if (showDisguiseHub) item { renderDisguiseHub(false) }
                if (matchIntruder) item { renderIntruderHub(false) }
                if (showPlaybackHub) item { renderPlaybackHub(false) }
                if (showStorageHub) item { renderStorageHub(false) }
                item { Spacer(modifier = Modifier.height(84.dp)) }
            }
        }
    }

    // Dialogs
    pendingImportPassphraseUri?.let { uri ->
        PassphraseImportDialog(
            pendingUri = uri,
            onDismiss = { pendingImportPassphraseUri = null },
            onConfirmRestore = { srcUri, passphrase ->
                pendingImportPassphraseUri = null
                viewModel.importPassphraseBackup(srcUri, passphrase)
            }
        )
    }

    backupProgress?.let { prog ->
        if (prog.isActive) {
            AlertDialog(
                onDismissRequest = {},
                containerColor = VColor.Surface1,
                title = {
                    Text(
                        if (prog.isExport) "Exporting Portable .vaultpack" else "Restoring Portable .vaultpack",
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (prog.total > 0) "${prog.current} / ${prog.total} • ${prog.currentFileName}" else prog.currentFileName,
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        androidx.compose.material3.LinearProgressIndicator(
                            progress = {
                                if (prog.total > 0) (prog.current.toFloat() / prog.total.toFloat()).coerceIn(0f, 1f) else 0f
                            },
                            modifier = Modifier.fillMaxWidth(),
                            color = VColor.AccentSolid
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.cancelBackupTransfer() },
                        modifier = Modifier.heightIn(min = Dimens.Touch).testTag("cancel_backup_transfer_button")
                    ) {
                        Text("Cancel", color = VColor.Danger, fontWeight = FontWeight.SemiBold)
                    }
                }
            )
        }
    }

    if (showAutoLockDialog) {
        AutoLockDialog(
            options = autoLockOptions,
            selectedSeconds = currentAutoLock,
            onSelect = { seconds ->
                currentAutoLock = seconds
                securityManager.autoLockSeconds = seconds
                showAutoLockDialog = false
                viewModel.messenger.show("Auto-lock updated: ${getAutoLockLabel(seconds)}")
            },
            onDismiss = { showAutoLockDialog = false }
        )
    }

    if (showPinChangeDialog) {
        PinChangeDialog(
            securityManager = securityManager,
            isDecoyMode = false,
            onSuccess = {
                showPinChangeDialog = false
                viewModel.messenger.show("Master PIN updated successfully")
            },
            onDismiss = { showPinChangeDialog = false }
        )
    }

    if (showDecoyPinDialog) {
        PinChangeDialog(
            securityManager = securityManager,
            isDecoyMode = true,
            onSuccess = {
                showDecoyPinDialog = false
                viewModel.messenger.show("Decoy PIN configured successfully")
            },
            onDismiss = { showDecoyPinDialog = false }
        )
    }

    if (showAboutPrivacyDialog) {
        PrivacyDisclosureDialog(onDismiss = { showAboutPrivacyDialog = false })
    }

    if (showSafeResetDialog) {
        SafeResetDialog(
            onConfirmReset = {
                showSafeResetDialog = false
                viewModel.safeResetApp()
                viewModel.messenger.show("App reset completed. Files intact on storage.")
            },
            onDismiss = { showSafeResetDialog = false }
        )
    }

    if (showHelplineDialog) {
        HelplineDialog(
            initialJazz = securityManager.jazzHelpline,
            initialZong = securityManager.zongHelpline,
            onSave = { jazz, zong ->
                securityManager.jazzHelpline = jazz
                securityManager.zongHelpline = zong
                showHelplineDialog = false
                viewModel.messenger.show("Helplines updated")
            },
            onDismiss = { showHelplineDialog = false }
        )
    }

    if (showDisguiseDialog) {
        DisguisePickerDialog(
            context = context,
            securityManager = securityManager,
            currentDisguise = currentDisguise,
            experimentalCoversEnabled = experimentalCoversEnabled,
            onToggleExperimental = { enabled ->
                experimentalCoversEnabled = enabled
                securityManager.isExperimentalCoversEnabled = enabled
                if (!enabled) {
                    currentDisguise = DisguiseMode.SIM_SERVICE
                    securityManager.disguiseMode = DisguiseMode.SIM_SERVICE
                    com.example.security.DisguiseLauncherManager.applyDisguise(context, DisguiseMode.SIM_SERVICE)
                }
            },
            onSelectDisguise = { mode, label ->
                currentDisguise = mode
                securityManager.disguiseMode = mode
                showDisguiseDialog = false
                viewModel.messenger.show("Cover disguise set to $label")
            },
            onDismiss = { showDisguiseDialog = false }
        )
    }

    if (showThresholdDialog) {
        RadioOptionDialog(
            title = "Capture Trigger Threshold",
            options = listOf(
                1 to "After 1 wrong attempt (Default)",
                2 to "After 2 wrong attempts",
                3 to "After 3 wrong attempts"
            ),
            selectedValue = intruderThreshold,
            onSelect = { count ->
                intruderThreshold = count
                securityManager.intruderThreshold = count
                showThresholdDialog = false
            },
            onDismiss = { showThresholdDialog = false }
        )
    }

    if (showRetentionDialog) {
        RadioOptionDialog(
            title = "Photo Retention Limit",
            options = listOf(
                25 to "Keep latest 25 captures",
                50 to "Keep latest 50 captures (Default)",
                100 to "Keep latest 100 captures",
                0 to "Unlimited (no auto-purge)"
            ),
            selectedValue = intruderRetention,
            onSelect = { count ->
                intruderRetention = count
                securityManager.intruderRetentionCount = count
                showRetentionDialog = false
            },
            onDismiss = { showRetentionDialog = false }
        )
    }

    if (showLoopDialog) {
        RadioOptionDialog(
            title = "Default Repeat Mode",
            options = listOf(
                0 to "Repeat Off (Default)",
                1 to "Loop One (Single Item Repeat)",
                2 to "Loop All (Repeat Entire Queue)"
            ),
            selectedValue = defaultLoopMode,
            onSelect = { mode ->
                defaultLoopMode = mode
                securityManager.defaultLoopMode = mode
                showLoopDialog = false
            },
            onDismiss = { showLoopDialog = false }
        )
    }

    if (showAutoWipeDialog) {
        RadioOptionDialog(
            title = "Inactivity Auto-Wipe Guard",
            description = "Automatically clears master PIN and media index if the vault stays locked for an extended duration.",
            options = listOf(
                0 to "Disabled (Standard)",
                30 to "30 Days of Inactivity",
                60 to "60 Days of Inactivity",
                90 to "90 Days of Inactivity"
            ),
            selectedValue = autoWipeDays,
            onSelect = { days ->
                autoWipeDays = days
                securityManager.autoWipeDays = days
                showAutoWipeDialog = false
                viewModel.messenger.show(if (days > 0) "Auto-wipe set to $days days" else "Auto-wipe disabled")
            },
            onDismiss = { showAutoWipeDialog = false }
        )
    }

    if (showGreetingDialog) {
        var greetingDraft by remember(dashboardGreeting) { mutableStateOf(dashboardGreeting) }
        AlertDialog(
            onDismissRequest = { showGreetingDialog = false },
            containerColor = VColor.Surface1,
            title = { Text("Dashboard Greeting", color = VColor.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = greetingDraft,
                    onValueChange = { greetingDraft = it },
                    label = { Text("Header Title (e.g., My Private Safe)") },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.fillMaxWidth().testTag("greeting_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.setDashboardGreeting(greetingDraft)
                        showGreetingDialog = false
                        viewModel.messenger.show("Dashboard greeting updated")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Save", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showGreetingDialog = false }, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                    Text("Cancel", color = VColor.TextSecondary)
                }
            }
        )
    }

    if (showTrashRetentionDialog) {
        RadioOptionDialog(
            title = "Recycle Bin Retention Window",
            description = "Choose how long trashed items stay recoverable before automatic permanent deletion.",
            options = listOf(
                7 to "7 Days (Quick Purge)",
                14 to "14 Days",
                30 to "30 Days (Recommended)"
            ),
            selectedValue = trashRetentionDays,
            onSelect = { days ->
                viewModel.setTrashRetentionDays(days)
                showTrashRetentionDialog = false
                viewModel.messenger.show("Recycle bin retention set to $days days")
            },
            onDismiss = { showTrashRetentionDialog = false }
        )
    }

    if (showClipboardClearDialog) {
        RadioOptionDialog(
            title = "Clipboard Auto-Clear Timer",
            description = "Automatically wipes sensitive passwords, 2FA codes, and notes copied inside the vault.",
            options = listOf(
                15 to "15 Seconds (Strict)",
                30 to "30 Seconds (Default)",
                60 to "1 Minute",
                120 to "2 Minutes",
                0 to "Disabled (Never auto-clear)"
            ),
            selectedValue = clipboardClearSeconds,
            onSelect = { secs ->
                clipboardClearSeconds = secs
                securityManager.clipboardClearSeconds = secs
                showClipboardClearDialog = false
                viewModel.messenger.show(if (secs > 0) "Clipboard clears after ${secs}s" else "Clipboard auto-clear disabled")
            },
            onDismiss = { showClipboardClearDialog = false }
        )
    }

    if (showShakeSensitivityDialog) {
        RadioOptionDialog(
            title = "Shake Panic Sensitivity",
            description = "Adjust how strong a shake locks the vault and clears active secrets.",
            options = listOf(
                0 to "Gentle (9.5 m/s² — easiest trigger)",
                1 to "Balanced (12.0 m/s² — Default)",
                2 to "Firm (16.0 m/s² — avoids false triggers)"
            ),
            selectedValue = shakeSensitivityLevel,
            onSelect = { level ->
                shakeSensitivityLevel = level
                securityManager.shakeSensitivityLevel = level
                showShakeSensitivityDialog = false
                viewModel.messenger.show("Shake sensitivity updated")
            },
            onDismiss = { showShakeSensitivityDialog = false }
        )
    }
}

@Composable
private fun EmptySearchCard(onClear: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.Search, contentDescription = null, tint = VColor.TextTertiary, modifier = Modifier.size(32.dp))
            Text("No matching settings", style = MaterialTheme.typography.titleMedium, color = VColor.TextPrimary)
            Text("Try searching for theme, font, PIN, backup, or AES.", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
            TextButton(onClick = onClear, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text("Clear Search", color = VColor.AccentSolid)
            }
        }
    }
}
