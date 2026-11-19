package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.BrandingWatermark
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeMute
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.security.BiometricHelper
import com.example.security.DisguiseMode
import com.example.security.PinSecurityManager
import com.example.ui.components.PinChangeDialog
import com.example.ui.screens.settings.AppearanceStudioContent
import com.example.ui.screens.settings.AutoLockDialog
import com.example.ui.screens.settings.DisguisePickerDialog
import com.example.ui.screens.settings.HelplineDialog
import com.example.ui.screens.settings.PrivacyDisclosureDialog
import com.example.ui.screens.settings.RadioOptionDialog
import com.example.ui.screens.settings.SafeResetDialog
import com.example.ui.screens.settings.SettingsActionRow
import com.example.ui.screens.settings.SettingsCategoryHub
import com.example.ui.screens.settings.SettingsNavigationButton
import com.example.ui.screens.settings.SettingsSwitchRow
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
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

    var searchQuery by remember { mutableStateOf("") }
    val q = searchQuery.trim().lowercase()
    fun matches(vararg keywords: String): Boolean = q.isEmpty() || keywords.any { it.contains(q, ignoreCase = true) }

    // Collapsible hub state (Appearance open by default; searching auto-expands matching hubs)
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
        if (isGranted) {
            intruderPhotoEnabled = true
            securityManager.isIntruderPhotoEnabled = true
            viewModel.messenger.show("Intruder photo enabled")
        } else {
            intruderPhotoEnabled = false
            securityManager.isIntruderPhotoEnabled = false
            viewModel.messenger.show("Camera permission denied; attempts logged without photo", isError = true)
        }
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
        contract = ActivityResultContracts.CreateDocument("application/gzip")
    ) { uri -> if (uri != null) viewModel.exportMetadataBackup(uri) }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) viewModel.importMetadataBackup(uri) }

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

    // Visibility predicates per hub for search filtering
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
    val matchShake = matches("shake", "panic", "emergency", "lock")
    val matchReauth = matches("re-auth", "pin", "export", "delete", "sensitive")
    val matchShuffle = matches("shuffle", "keypad", "smudge")
    val matchHaptic = matches("haptic", "vibration", "tactile")
    val showSecurityHub = matchAutoLock || matchChangePin || matchDecoyPin || matchBiometric ||
        matchFlagSecure || matchWatermark || matchAutoWipe || matchScreenOff || matchFlip ||
        matchShake || matchReauth || matchShuffle || matchHaptic

    val matchDisguisePicker = matches("disguise", "cover", "sim", "calculator", "notes", "weather", "clock")
    val matchDirectPin = matches("direct pin", "intercept", "launch")
    val matchGoStraight = matches("straight", "vault", "panel", "skip")
    val matchHelplines = matches("helpline", "jazz", "zong", "carrier", "phone")
    val showDisguiseHub = matchDisguisePicker || matchDirectPin || matchGoStraight || matchHelplines

    val matchIntruder = !isDecoyActive && matches("intruder", "camera", "selfie", "photo", "break-in", "log", "threshold", "retention", "biometric")

    val matchHeadphone = matches("headphone", "earphone", "disconnect", "unplug", "pause")
    val matchVolume = matches("volume", "mute", "speaker", "disconnect")
    val matchResumeBanner = matches("resume", "banner", "disconnect")
    val matchPauseLock = matches("pause", "music", "audio", "lock", "video")
    val matchAutoResume = matches("auto-resume", "unlock", "playback")
    val matchRepeat = matches("repeat", "loop", "queue", "playback")
    val showPlaybackHub = matchHeadphone || matchVolume || matchResumeBanner || matchPauseLock || matchAutoResume || matchRepeat

    val matchFolder = matches("folder", "nomedia", "storage", "saf")
    val matchTools = matches("checklist", "duplicate", "sync", "rescan", "diagnostic", "logs")
    val matchPermissions = matches("permission", "notification", "biometric", "wizard")
    val matchBackup = !isDecoyActive && matches("backup", "export", "restore", "metadata")
    val matchPrivacyReset = matches("privacy", "disclosure", "encryption", "reset", "wipe")
    val showStorageHub = matchFolder || matchTools || matchPermissions || matchBackup || matchPrivacyReset

    val anyHubMatches = showAppearanceHub || showSecurityHub || showDisguiseHub || matchIntruder || showPlaybackHub || showStorageHub

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = Dimens.EdgeMargin),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        // Search Header
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_search_input"),
                placeholder = {
                    Text(
                        "Search settings (theme, font, PIN, decoy, volume...)",
                        color = VColor.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = VColor.TextSecondary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.size(Dimens.Touch)
                        ) {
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
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(Dimens.RadiusCard),
                    colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                    border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = VColor.TextTertiary, modifier = Modifier.size(32.dp))
                        Text("No matching settings", style = MaterialTheme.typography.titleMedium, color = VColor.TextPrimary)
                        Text("Try searching for theme, font, PIN, decoy, or headphones.", style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                        TextButton(
                            onClick = { searchQuery = "" },
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        ) {
                            Text("Clear Search", color = VColor.AccentSolid)
                        }
                    }
                }
            }
        }

        // Hub 1: Appearance & Typography Studio
        if (showAppearanceHub) {
            item {
                SettingsCategoryHub(
                    title = "Appearance & Typography",
                    summary = "${themeMode.label} • ${typographyStyle.label} • ${activePalette.displayName}",
                    icon = Icons.Default.Palette,
                    expanded = expandAppearance || q.isNotEmpty(),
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
                        icon = Icons.Default.RestartAlt,
                        buttonLabel = "Show",
                        onClick = {
                            viewModel.resetCoachTips()
                            viewModel.messenger.show("Contextual tips restored")
                        }
                    )
                }
            }
        }

        // Hub 2: Security & Lock
        if (showSecurityHub) {
            item {
                val decoyStatus = if (!isDecoyActive && securityManager.isDecoyPinSetup) " • Decoy Safe Armed" else ""
                SettingsCategoryHub(
                    title = "Security & Lock",
                    summary = "Locks: ${getAutoLockLabel(currentAutoLock)}${if (biometricEnabled) " • Biometrics Ready" else ""}$decoyStatus",
                    icon = Icons.Default.Lock,
                    expanded = expandSecurity || q.isNotEmpty(),
                    onToggleExpand = { expandSecurity = !expandSecurity },
                    testTag = "settings_hub_security"
                ) {
                    if (matchAutoLock) {
                        SettingsActionRow(
                            title = "Auto-Lock Timeout",
                            subtitle = "Choose how quickly the vault locks when you leave",
                            icon = Icons.Default.LockClock,
                            trailingText = getAutoLockLabel(currentAutoLock),
                            trailingTag = "auto_lock_label",
                            onClick = { showAutoLockDialog = true }
                        )
                    }
                    if (matchChangePin) {
                        SettingsActionRow(
                            title = "Change Master PIN",
                            subtitle = "Update your primary 4–8 digit unlock code",
                            icon = Icons.Default.LockReset,
                            buttonLabel = "Update",
                            onClick = { showPinChangeDialog = true }
                        )
                    }
                    if (matchDecoyPin) {
                        SettingsActionRow(
                            title = "Decoy PIN Safe",
                            subtitle = if (securityManager.isDecoyPinSetup) "Active • Opens an empty plausible safe" else "Set a secondary code that opens an empty vault",
                            icon = Icons.Default.VisibilityOff,
                            buttonLabel = if (securityManager.isDecoyPinSetup) "Manage" else "Set Up",
                            onClick = { showDecoyPinDialog = true }
                        )
                    }
                    if (matchBiometric) {
                        SettingsSwitchRow(
                            title = "Biometric Unlock",
                            subtitle = "Use fingerprint or face recognition to unlock",
                            checked = biometricEnabled,
                            onCheckedChange = {
                                biometricEnabled = it
                                securityManager.isBiometricEnabled = it
                            },
                            icon = Icons.Default.Fingerprint
                        )
                    }
                    if (matchFlagSecure) {
                        SettingsSwitchRow(
                            title = "Screen Privacy Protection",
                            subtitle = "Blocks screenshots and blurs recent app previews",
                            checked = flagSecureEnabled,
                            onCheckedChange = {
                                flagSecureEnabled = it
                                securityManager.isFlagSecureEnabled = it
                            },
                            icon = Icons.Default.Security
                        )
                    }
                    if (matchWatermark) {
                        SettingsSwitchRow(
                            title = "Anti-Leak Watermark",
                            subtitle = "Subtle overlay stamp when viewing protected photos and videos",
                            checked = watermarkEnabled,
                            onCheckedChange = {
                                watermarkEnabled = it
                                securityManager.isWatermarkEnabled = it
                                viewModel.messenger.show(if (it) "Watermark overlay enabled" else "Watermark overlay disabled")
                            },
                            icon = Icons.Default.BrandingWatermark
                        )
                    }
                    if (matchScreenOff) {
                        SettingsSwitchRow(
                            title = "Lock on Screen Off",
                            subtitle = "Automatically return to cover when power button turns off screen",
                            checked = lockOnScreenOff,
                            onCheckedChange = {
                                lockOnScreenOff = it
                                securityManager.isLockOnScreenOffEnabled = it
                            },
                            icon = Icons.Default.Lock
                        )
                    }
                    if (matchFlip) {
                        SettingsSwitchRow(
                            title = "Flip-to-Lock Panic",
                            subtitle = "Instantly lock the vault when phone is placed face down",
                            checked = flipToLockEnabled,
                            onCheckedChange = {
                                flipToLockEnabled = it
                                securityManager.isFlipToLockEnabled = it
                            },
                            icon = Icons.Default.ScreenRotation
                        )
                    }
                    if (matchShake) {
                        SettingsSwitchRow(
                            title = "Emergency Shake-to-Lock",
                            subtitle = "Rapid device shake immediately locks and returns to cover",
                            checked = shakeToLock,
                            onCheckedChange = {
                                shakeToLock = it
                                securityManager.isShakeToLockEnabled = it
                            },
                            icon = Icons.Default.Vibration
                        )
                    }
                    if (matchShuffle) {
                        SettingsSwitchRow(
                            title = "Shuffle Keypad Digits",
                            subtitle = "Randomizes PIN pad numbers to prevent shoulder surfing",
                            checked = shuffleKeypadEnabled,
                            onCheckedChange = {
                                shuffleKeypadEnabled = it
                                securityManager.isShuffleKeypadEnabled = it
                            },
                            icon = Icons.Default.Shuffle
                        )
                    }
                    if (matchHaptic) {
                        SettingsSwitchRow(
                            title = "Haptic Tactile Feedback",
                            subtitle = "Subtle vibration on keypad presses and vault actions",
                            checked = hapticEnabled,
                            onCheckedChange = {
                                hapticEnabled = it
                                securityManager.isHapticEnabled = it
                            },
                            icon = Icons.Default.Vibration
                        )
                    }
                    if (matchReauth) {
                        SettingsSwitchRow(
                            title = "Re-Verify PIN on Export or Purge",
                            subtitle = "Requires PIN confirmation before permanent deletion or export",
                            checked = sensitiveActionReauth,
                            onCheckedChange = {
                                sensitiveActionReauth = it
                                securityManager.isSensitiveActionReauthRequired = it
                            },
                            icon = Icons.Default.Security
                        )
                    }
                    if (matchAutoWipe) {
                        SettingsActionRow(
                            title = "Inactivity Auto-Wipe Guard",
                            subtitle = when (autoWipeDays) {
                                30 -> "Clears vault index after 30 days unopened"
                                60 -> "Clears vault index after 60 days unopened"
                                90 -> "Clears vault index after 90 days unopened"
                                else -> "Disabled (never auto-erases)"
                            },
                            icon = Icons.Default.DeleteSweep,
                            iconTint = if (autoWipeDays > 0) VColor.Danger else VColor.AccentSolid,
                            buttonLabel = if (autoWipeDays > 0) "${autoWipeDays}d" else "Configure",
                            onClick = { showAutoWipeDialog = true }
                        )
                    }
                }
            }
        }

        // Hub 3: Disguise & Cover
        if (showDisguiseHub) {
            item {
                val disguiseLabel = when (currentDisguise) {
                    DisguiseMode.CALCULATOR -> "Calculator"
                    DisguiseMode.NOTES -> "My Notes"
                    DisguiseMode.WEATHER -> "Weather"
                    DisguiseMode.CLOCK -> "Desk Clock"
                    else -> "SIM Service"
                }
                SettingsCategoryHub(
                    title = "Disguise & Cover",
                    summary = "$disguiseLabel • ${if (directPinLaunch) "Direct PIN" else "Stealth Cover"}",
                    icon = when (currentDisguise) {
                        DisguiseMode.CALCULATOR -> Icons.Default.Calculate
                        DisguiseMode.NOTES -> Icons.Default.EditNote
                        DisguiseMode.WEATHER -> Icons.Default.Cloud
                        DisguiseMode.CLOCK -> Icons.Default.AccessTime
                        else -> Icons.Default.SimCard
                    },
                    expanded = expandDisguise || q.isNotEmpty(),
                    onToggleExpand = { expandDisguise = !expandDisguise },
                    testTag = "settings_hub_disguise"
                ) {
                    if (matchDisguisePicker) {
                        SettingsActionRow(
                            title = "Cover Disguise Style",
                            subtitle = when (currentDisguise) {
                                DisguiseMode.CALCULATOR -> "Working math calculator cover"
                                DisguiseMode.NOTES -> "Daily checklist and note pad cover"
                                DisguiseMode.WEATHER -> "Realistic local weather forecast cover"
                                DisguiseMode.CLOCK -> "Bedside digital clock and alarm cover"
                                else -> "Carrier service utility cover"
                            },
                            icon = Icons.Default.SimCard,
                            buttonLabel = "Switch",
                            onClick = { showDisguiseDialog = true }
                        )
                    }
                    if (matchDirectPin) {
                        SettingsSwitchRow(
                            title = "Direct PIN Screen on Launch",
                            subtitle = "Skip cover disguise and open PIN keypad immediately",
                            checked = directPinLaunch,
                            onCheckedChange = {
                                directPinLaunch = it
                                securityManager.isDirectPinLaunchEnabled = it
                            },
                            icon = Icons.Default.Password
                        )
                    }
                    if (matchGoStraight) {
                        SettingsSwitchRow(
                            title = "Go Straight to Vault",
                            subtitle = "Open library directly after carrier unlock authentication",
                            checked = goStraightToVault,
                            onCheckedChange = {
                                goStraightToVault = it
                                securityManager.goStraightToVault = it
                            },
                            icon = Icons.Default.Visibility
                        )
                    }
                    if (matchHelplines) {
                        SettingsActionRow(
                            title = "Carrier Disguise Helplines",
                            subtitle = "Jazz: ${securityManager.jazzHelpline} • Zong: ${securityManager.zongHelpline}",
                            icon = Icons.Default.Phone,
                            buttonLabel = "Edit",
                            onClick = { showHelplineDialog = true }
                        )
                    }
                }
            }
        }

        // Hub 4: Intruder Protection (hidden in Decoy session)
        if (matchIntruder) {
            item {
                val intruderCount = securityManager.getIntruderLogs().size
                SettingsCategoryHub(
                    title = "Intruder Protection",
                    summary = if (intruderPhotoEnabled) "Camera Armed ($intruderThreshold attempts) • $intruderCount logs"
                    else if (intruderCount > 0) "$intruderCount failed attempt(s) logged"
                    else "Passcode attempt logging active",
                    icon = Icons.Default.Shield,
                    accentColor = if (unseenIntruderCount > 0) VColor.Danger else VColor.AccentSolid,
                    expanded = expandIntruder || q.isNotEmpty(),
                    onToggleExpand = { expandIntruder = !expandIntruder },
                    testTag = "settings_hub_intruder"
                ) {
                    SettingsSwitchRow(
                        title = "Intruder Front-Camera Capture",
                        subtitle = "Take a front-camera photo on failed unlock attempts",
                        checked = intruderPhotoEnabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    intruderPhotoEnabled = true
                                    securityManager.isIntruderPhotoEnabled = true
                                } else {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                }
                            } else {
                                intruderPhotoEnabled = false
                                securityManager.isIntruderPhotoEnabled = false
                            }
                        },
                        icon = Icons.Default.CameraAlt
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(VColor.Surface2)
                            .padding(12.dp)
                    ) {
                        Text(
                            text = "Privacy Notice: Android displays the green camera dot whenever the camera is accessed. No sound or indicator is bypassed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary
                        )
                    }

                    SettingsActionRow(
                        title = "Capture Trigger Threshold",
                        subtitle = "Number of wrong attempts before taking a photo",
                        icon = Icons.Default.Warning,
                        trailingText = "After $intruderThreshold attempt(s)",
                        onClick = { showThresholdDialog = true }
                    )

                    SettingsSwitchRow(
                        title = "Capture on Biometric Mismatch",
                        subtitle = "Also take a photo when fingerprint scan fails repeatedly",
                        checked = captureOnBiometricFailure,
                        onCheckedChange = {
                            captureOnBiometricFailure = it
                            securityManager.isCaptureOnBiometricFailureEnabled = it
                        },
                        icon = Icons.Default.Fingerprint
                    )

                    SettingsActionRow(
                        title = "Photo Retention Limit",
                        subtitle = "Automatically prunes oldest captures beyond limit",
                        icon = Icons.Default.DeleteSweep,
                        trailingText = if (intruderRetention == 0) "Unlimited" else "Latest $intruderRetention",
                        onClick = { showRetentionDialog = true }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                Haptics.tick()
                                isTestingCapture = true
                                viewModel.intruderCaptureManager.testCapture(lifecycleOwner) { success, msg ->
                                    isTestingCapture = false
                                    viewModel.messenger.show(
                                        if (success) "Sample photo captured" else "Capture failed: $msg",
                                        isError = !success
                                    )
                                }
                            },
                            enabled = !isTestingCapture,
                            colors = ButtonDefaults.buttonColors(containerColor = VColor.Surface2),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isTestingCapture) "Capturing..." else "Test Camera", color = VColor.TextPrimary, style = MaterialTheme.typography.labelMedium)
                        }

                        Button(
                            onClick = {
                                Haptics.tick()
                                viewModel.navigateTo(Screen.IntruderLogs)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (unseenIntruderCount > 0) VColor.Danger else VColor.Surface2
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(
                                Icons.Default.Shield,
                                contentDescription = null,
                                tint = if (unseenIntruderCount > 0) Color.White else VColor.AccentSolid,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (unseenIntruderCount > 0) "Logs ($unseenIntruderCount New)" else "View Logs",
                                color = if (unseenIntruderCount > 0) Color.White else VColor.TextPrimary,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        // Hub 5: Playback & Media Privacy
        if (showPlaybackHub) {
            item {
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
                    expanded = expandPlayback || q.isNotEmpty(),
                    onToggleExpand = { expandPlayback = !expandPlayback },
                    testTag = "settings_hub_playback"
                ) {
                    if (matchHeadphone) {
                        SettingsSwitchRow(
                            title = "Pause on Headphone Disconnect",
                            subtitle = "Immediately pause playback if earphones are unplugged",
                            checked = stopOnHeadphoneDisconnect,
                            onCheckedChange = {
                                stopOnHeadphoneDisconnect = it
                                securityManager.isStopOnHeadphoneDisconnectEnabled = it
                            },
                            icon = Icons.Default.Headphones
                        )
                    }
                    if (matchVolume) {
                        SettingsSwitchRow(
                            title = "Mute Media Volume on Unplug",
                            subtitle = "Silences device speaker output when headphones disconnect",
                            checked = setVolumeZeroOnDisconnect,
                            onCheckedChange = {
                                setVolumeZeroOnDisconnect = it
                                securityManager.isSetVolumeZeroOnDisconnectEnabled = it
                            },
                            icon = Icons.Default.VolumeMute
                        )
                    }
                    if (matchResumeBanner) {
                        SettingsSwitchRow(
                            title = "Show Quick Resume Banner",
                            subtitle = "Displays an on-screen resume prompt after accidental unplug",
                            checked = showResumeBanner,
                            onCheckedChange = {
                                showResumeBanner = it
                                securityManager.isShowResumeBannerEnabled = it
                            },
                            icon = Icons.Default.PlayCircle
                        )
                    }
                    if (matchPauseLock) {
                        SettingsSwitchRow(
                            title = "Pause Music When Screen Locks",
                            subtitle = "Off by default so audio plays in pocket; enable for strict silence",
                            checked = pauseAudioOnLock,
                            onCheckedChange = {
                                pauseAudioOnLock = it
                                securityManager.isPauseAudioOnLockEnabled = it
                            },
                            icon = Icons.Default.Lock
                        )
                    }
                    if (matchAutoResume) {
                        SettingsSwitchRow(
                            title = "Auto-Resume After Unlock",
                            subtitle = "Continue paused playback immediately after unlocking the safe",
                            checked = autoResumeAfterUnlock,
                            onCheckedChange = {
                                autoResumeAfterUnlock = it
                                securityManager.isAutoResumeAfterUnlockEnabled = it
                            },
                            icon = Icons.Default.PlayCircle
                        )
                    }
                    if (matchRepeat) {
                        SettingsActionRow(
                            title = "Default Repeat Mode",
                            subtitle = "Initial loop behavior for video and audio players",
                            icon = Icons.Default.Repeat,
                            trailingText = loopName,
                            onClick = { showLoopDialog = true }
                        )
                    }
                }
            }
        }

        // Hub 6: Storage, Backup & Reset
        if (showStorageHub) {
            item {
                SettingsCategoryHub(
                    title = "Storage, Backup & Reset",
                    summary = if (hasNoMedia) ".nomedia Guard Active" else "Action needed: .nomedia missing",
                    icon = Icons.Default.Storage,
                    accentColor = if (hasNoMedia) VColor.Files else VColor.Warning,
                    expanded = expandStorage || q.isNotEmpty(),
                    onToggleExpand = { expandStorage = !expandStorage },
                    testTag = "settings_hub_storage"
                ) {
                    if (matchFolder) {
                        val folderUri = viewModel.repository.getVaultFolderUri()
                        SettingsActionRow(
                            title = "Vault Storage Folder",
                            subtitle = folderUri?.lastPathSegment ?: "Using internal app private storage",
                            icon = Icons.Default.Folder,
                            buttonLabel = if (folderUri != null) "Change" else "Choose",
                            onClick = { folderPicker.launch(null) }
                        )
                        SettingsActionRow(
                            title = "Recycle Bin Retention Window",
                            subtitle = "Deleted items auto-purge permanently after $trashRetentionDays days",
                            icon = Icons.Default.DeleteSweep,
                            trailingText = "$trashRetentionDays days",
                            onClick = { showTrashRetentionDialog = true }
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    imageVector = if (hasNoMedia) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (hasNoMedia) VColor.Success else VColor.Danger,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (hasNoMedia) ".nomedia Marker Active (Hidden from Gallery)" else ".nomedia Marker Missing",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (hasNoMedia) VColor.Success else VColor.Danger
                                )
                            }
                            if (!hasNoMedia) {
                                TextButton(
                                    onClick = { viewModel.ensureNoMedia() },
                                    modifier = Modifier.heightIn(min = Dimens.Touch)
                                ) {
                                    Text("Fix Now", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (matchTools) {
                        SettingsNavigationButton(
                            label = "Gallery Visibility Checklist",
                            icon = Icons.Default.FactCheck,
                            onClick = { viewModel.navigateTo(Screen.GalleryChecklist) },
                            modifier = Modifier.testTag("open_checklist_button")
                        )
                        SettingsNavigationButton(
                            label = "Find & Remove Duplicates",
                            icon = Icons.Default.ContentCopy,
                            onClick = { viewModel.navigateTo(Screen.Duplicates) },
                            modifier = Modifier.testTag("open_duplicates_button")
                        )
                        SettingsNavigationButton(
                            label = "Rescan & Sync Vault Files",
                            icon = Icons.Default.Sync,
                            onClick = {
                                viewModel.syncFolder()
                                viewModel.messenger.show("Vault synced with storage")
                            },
                            modifier = Modifier.testTag("sync_folder_button")
                        )
                        if (!isDecoyActive) {
                            SettingsNavigationButton(
                                label = "System Diagnostics & Logs",
                                icon = Icons.Default.BugReport,
                                onClick = { viewModel.navigateTo(Screen.Diagnostics) },
                                modifier = Modifier.testTag("open_diagnostics_button")
                            )
                        }
                    }

                    if (matchPermissions) {
                        SettingsActionRow(
                            title = "Notifications & Permissions",
                            subtitle = if (hasNotificationPermission) "Background audio & scan status enabled" else "Notification permission not granted",
                            icon = Icons.Default.Info,
                            buttonLabel = if (hasNotificationPermission) "Wizard" else "Grant",
                            onClick = {
                                if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.navigateTo(Screen.FirstTimePermissions)
                                }
                            }
                        )
                        SettingsActionRow(
                            title = "Biometric Hardware Status",
                            subtitle = if (BiometricHelper.isBiometricAvailable(context)) "Enrolled and ready for unlock" else "Not enrolled in device security settings",
                            icon = Icons.Default.Fingerprint,
                            trailingText = if (BiometricHelper.isBiometricAvailable(context)) "Ready" else "Off",
                            valueColor = if (BiometricHelper.isBiometricAvailable(context)) VColor.Success else VColor.TextTertiary,
                            onClick = { viewModel.navigateTo(Screen.FirstTimePermissions) }
                        )
                    }

                    if (matchBackup) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("backup_card"),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
                            border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Safe Metadata Backup", style = MaterialTheme.typography.titleMedium, color = VColor.TextPrimary)
                                Text(
                                    "Saves albums, favorites, theme appearance, and playback progress. PINs and salts are strictly excluded.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VColor.TextSecondary
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            Haptics.tick()
                                            val ts = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                            exportBackupLauncher.launch("vault_backup_$ts.bak")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = VColor.Surface3),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("export_backup_button")
                                    ) {
                                        Text("Export", color = VColor.TextPrimary, style = MaterialTheme.typography.labelLarge)
                                    }
                                    Button(
                                        onClick = {
                                            Haptics.tick()
                                            importBackupLauncher.launch(arrayOf("*/*"))
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("restore_backup_button")
                                    ) {
                                        Text("Restore", color = Color.White, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }

                    if (matchPrivacyReset) {
                        SettingsActionRow(
                            title = "Privacy & Storage Disclosure",
                            subtitle = "How .nomedia hiding and zero-network isolation work",
                            icon = Icons.Default.Info,
                            buttonLabel = "Read",
                            onClick = { showAboutPrivacyDialog = true }
                        )

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = VColor.Danger.copy(alpha = 0.08f)),
                            border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Danger.copy(alpha = 0.35f)))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Safe Reset App", style = MaterialTheme.typography.titleMedium, color = VColor.Danger)
                                Text(
                                    "Clears master PIN and database index. Media files in your storage folder remain untouched.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VColor.TextSecondary
                                )
                                Button(
                                    onClick = {
                                        Haptics.heavy()
                                        showSafeResetDialog = true
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("safe_reset_button")
                                ) {
                                    Icon(Icons.Default.RestartAlt, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Reset Master PIN & App Data", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(84.dp)) }
    }

    // Dialogs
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
        androidx.compose.material3.AlertDialog(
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
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Save", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showGreetingDialog = false },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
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
}
