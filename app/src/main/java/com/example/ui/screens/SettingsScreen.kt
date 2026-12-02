package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.security.PinSecurityManager
import com.example.security.VaultBlobUri
import com.example.ui.screens.settings.EmptySearchCard
import com.example.ui.screens.settings.SettingsAboutHubSection
import com.example.ui.screens.settings.SettingsAppearanceHubSection
import com.example.ui.screens.settings.SettingsBackupHubSection
import com.example.ui.screens.settings.SettingsBrowserHubSection
import com.example.ui.screens.settings.SettingsCategoryRail
import com.example.ui.screens.settings.SettingsFarGalleryHubSection
import com.example.ui.screens.settings.SettingsFileManagerHubSection
import com.example.ui.screens.settings.SettingsGalleryHubSection
import com.example.ui.screens.settings.SettingsHubCategory
import com.example.ui.screens.settings.SettingsLanguageHubSection
import com.example.ui.screens.settings.SettingsModalHost
import com.example.ui.screens.settings.SettingsModalState
import com.example.ui.screens.settings.SettingsPlaybackHubSection
import com.example.ui.screens.settings.SettingsPrivacyHubSection
import com.example.ui.screens.settings.SettingsSecurityHubSection
import com.example.ui.screens.settings.SettingsStorageHubSection
import com.example.ui.screens.settings.evaluateSettingsFilter
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.launch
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
    val backupProgress by viewModel.backupProgress.collectAsState()
    val privacyCurtainEnabled by viewModel.privacyCurtainEnabled.collectAsState()

    val unencryptedCount = remember(allMedia) {
        allMedia.count { !it.isEncryptedInternal && !VaultBlobUri.isVaultBlob(it.uriString) }
    }

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(SettingsHubCategory.SECURITY) }
    val expandedState = remember {
        mutableStateMapOf(
            SettingsHubCategory.SECURITY to true
        )
    }

    fun isExpanded(cat: SettingsHubCategory): Boolean = expandedState[cat] == true
    fun toggleExpanded(cat: SettingsHubCategory) {
        expandedState[cat] = !isExpanded(cat)
    }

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

    var pendingExportPassphrase by remember { mutableStateOf<String?>(null) }
    var pendingExportIncludeWallet by remember { mutableStateOf(true) }
    var pendingExportPortablePack by remember { mutableStateOf(false) }
    var pendingImportPassphraseUri by remember { mutableStateOf<Uri?>(null) }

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

    var intruderPhotoEnabled by remember { mutableStateOf(securityManager.isIntruderPhotoEnabled) }
    var intruderThreshold by remember { mutableIntStateOf(securityManager.intruderThreshold) }
    var captureOnBiometricFailure by remember { mutableStateOf(securityManager.isCaptureOnBiometricFailureEnabled) }
    var intruderRetention by remember { mutableIntStateOf(securityManager.intruderRetentionCount) }
    var isTestingCapture by remember { mutableStateOf(false) }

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

    val cameraPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        intruderPhotoEnabled = isGranted
        securityManager.isIntruderPhotoEnabled = isGranted
        viewModel.messenger.show(if (isGranted) "Intruder photo enabled" else "Camera permission denied; attempts logged without photo", isError = !isGranted)
    }

    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        hasNotificationPermission = isGranted
        viewModel.messenger.show(if (isGranted) "Notification permission granted" else "Permission denied", isError = !isGranted)
    }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            viewModel.setVaultFolder(uri)
            viewModel.messenger.show("Vault folder configured")
        }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/octet-stream")) { uri ->
        if (uri != null) {
            val pass = pendingExportPassphrase
            val includeWallet = pendingExportIncludeWallet
            val portablePack = pendingExportPortablePack
            pendingExportPassphrase = null
            pendingExportPortablePack = false
            if (!pass.isNullOrBlank()) {
                if (portablePack) viewModel.exportPortableVaultPack(uri, pass, includeWallet)
                else viewModel.exportPassphraseBackup(uri, pass, includeWallet)
            } else {
                viewModel.exportMetadataBackup(uri)
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                if (viewModel.inspectBackupNeedsPassphrase(uri)) pendingImportPassphraseUri = uri
                else viewModel.importMetadataBackup(uri)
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
    fun getAutoLockLabel(seconds: Int): String = autoLockOptions.firstOrNull { it.first == seconds }?.second ?: "$seconds seconds"

    val filters = remember(searchQuery, isDecoyActive) { evaluateSettingsFilter(searchQuery, isDecoyActive) }

    fun launchBackupExport(passphrase: String?, includeWallet: Boolean, portablePack: Boolean) {
        pendingExportPassphrase = passphrase
        pendingExportIncludeWallet = includeWallet
        pendingExportPortablePack = portablePack
        val ts = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        exportBackupLauncher.launch(
            when {
                !passphrase.isNullOrBlank() && portablePack -> "vault_pack_$ts.vaultpack"
                !passphrase.isNullOrBlank() -> "vault_backup_$ts.vbk"
                else -> "vault_backup_$ts.bak"
            }
        )
    }

    @Composable
    fun renderCategory(cat: SettingsHubCategory, forceExpanded: Boolean) {
        when (cat) {
            SettingsHubCategory.SECURITY -> SettingsSecurityHubSection(
                context = context,
                securityManager = securityManager,
                isDecoyActive = isDecoyActive,
                currentAutoLockLabel = getAutoLockLabel(currentAutoLock),
                biometricEnabled = biometricEnabled,
                onBiometricChange = { biometricEnabled = it },
                lockOnScreenOff = lockOnScreenOff,
                onLockOnScreenOffChange = { lockOnScreenOff = it },
                flipToLockEnabled = flipToLockEnabled,
                onFlipToLockChange = { flipToLockEnabled = it },
                shakeToLock = shakeToLock,
                onShakeToLockChange = { shakeToLock = it },
                shakeSensitivityLevel = shakeSensitivityLevel,
                shuffleKeypadEnabled = shuffleKeypadEnabled,
                onShuffleKeypadChange = { shuffleKeypadEnabled = it },
                hapticEnabled = hapticEnabled,
                onHapticChange = { hapticEnabled = it },
                sensitiveActionReauth = sensitiveActionReauth,
                onSensitiveActionReauthChange = { sensitiveActionReauth = it },
                autoWipeDays = autoWipeDays,
                currentDisguise = currentDisguise,
                directPinLaunch = directPinLaunch,
                onDirectPinLaunchChange = { directPinLaunch = it },
                goStraightToVault = goStraightToVault,
                onGoStraightToVaultChange = { goStraightToVault = it },
                shortcutSyncEnabled = shortcutSyncEnabled,
                onShortcutSyncChange = { shortcutSyncEnabled = it },
                filters = filters,
                expanded = forceExpanded || isExpanded(SettingsHubCategory.SECURITY),
                onToggleExpand = { toggleExpanded(SettingsHubCategory.SECURITY) },
                onShowAutoLockDialog = { showAutoLockDialog = true },
                onShowPinChangeDialog = { showPinChangeDialog = true },
                onShowDecoyPinDialog = { showDecoyPinDialog = true },
                onShowShakeSensitivityDialog = { showShakeSensitivityDialog = true },
                onShowAutoWipeDialog = { showAutoWipeDialog = true },
                onShowDisguiseDialog = { showDisguiseDialog = true },
                onShowHelplineDialog = { showHelplineDialog = true },
                onShowMessage = { viewModel.messenger.show(it) }
            )

            SettingsHubCategory.GALLERY -> SettingsGalleryHubSection(
                viewModel = viewModel,
                filters = filters,
                expanded = forceExpanded || isExpanded(SettingsHubCategory.GALLERY),
                onToggleExpand = { toggleExpanded(SettingsHubCategory.GALLERY) }
            )

            SettingsHubCategory.FILE_MANAGER -> SettingsFileManagerHubSection(
                viewModel = viewModel,
                filters = filters,
                expanded = forceExpanded || isExpanded(SettingsHubCategory.FILE_MANAGER),
                onToggleExpand = { toggleExpanded(SettingsHubCategory.FILE_MANAGER) }
            )

            SettingsHubCategory.FAR_GALLERY -> if (!isDecoyActive) {
                SettingsFarGalleryHubSection(
                    viewModel = viewModel,
                    filters = filters,
                    expanded = forceExpanded || isExpanded(SettingsHubCategory.FAR_GALLERY),
                    onToggleExpand = { toggleExpanded(SettingsHubCategory.FAR_GALLERY) }
                )
            }

            SettingsHubCategory.STORAGE -> SettingsStorageHubSection(
                viewModel = viewModel,
                hasNoMedia = hasNoMedia,
                trashRetentionDays = trashRetentionDays,
                preferEncryptedInternalVault = preferEncryptedInternalVault,
                unencryptedCount = unencryptedCount,
                migrationProgress = migrationProgress,
                isDecoyActive = isDecoyActive,
                hasNotificationPermission = hasNotificationPermission,
                filters = filters,
                expanded = forceExpanded || isExpanded(SettingsHubCategory.STORAGE),
                onToggleExpand = { toggleExpanded(SettingsHubCategory.STORAGE) },
                onLaunchFolderPicker = { folderPicker.launch(null) },
                onShowTrashRetentionDialog = { showTrashRetentionDialog = true },
                onRequestNotificationPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            )

            SettingsHubCategory.BACKUP -> if (!isDecoyActive) {
                SettingsBackupHubSection(
                    viewModel = viewModel,
                    hasNotificationPermission = hasNotificationPermission,
                    filters = filters,
                    expanded = forceExpanded || isExpanded(SettingsHubCategory.BACKUP),
                    onToggleExpand = { toggleExpanded(SettingsHubCategory.BACKUP) },
                    onRequestNotificationPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onStartEncryptedExport = ::launchBackupExport,
                    onLaunchImportBackup = { importBackupLauncher.launch(arrayOf("*/*")) }
                )
            }

            SettingsHubCategory.APPEARANCE -> SettingsAppearanceHubSection(
                viewModel = viewModel,
                themeMode = themeMode,
                highContrastDaylight = highContrastDaylight,
                coverThemePolicy = coverThemePolicy,
                typographyStyle = typographyStyle,
                activePalette = activePalette,
                darkSurfaceStyle = darkSurfaceStyle,
                lightSurfaceStyle = lightSurfaceStyle,
                textScalePreset = textScalePreset,
                scheduleStartMinutes = scheduleStartMinutes,
                scheduleEndMinutes = scheduleEndMinutes,
                ambientTintEnabled = ambientTintEnabled,
                oledExtraDimPercent = oledExtraDimPercent,
                perCoverPolicies = perCoverPolicies,
                disguiseIconStyleId = disguiseIconStyleId,
                dashboardGreeting = dashboardGreeting,
                filters = filters,
                expanded = forceExpanded || isExpanded(SettingsHubCategory.APPEARANCE),
                onToggleExpand = { toggleExpanded(SettingsHubCategory.APPEARANCE) },
                onShowGreetingDialog = { showGreetingDialog = true }
            )

            SettingsHubCategory.PLAYBACK -> SettingsPlaybackHubSection(
                securityManager = securityManager,
                defaultLoopMode = defaultLoopMode,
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
                filters = filters,
                expanded = forceExpanded || isExpanded(SettingsHubCategory.PLAYBACK),
                onToggleExpand = { toggleExpanded(SettingsHubCategory.PLAYBACK) },
                onShowLoopDialog = { showLoopDialog = true }
            )

            SettingsHubCategory.BROWSER -> SettingsBrowserHubSection(
                viewModel = viewModel,
                filters = filters,
                expanded = forceExpanded || isExpanded(SettingsHubCategory.BROWSER),
                onToggleExpand = { toggleExpanded(SettingsHubCategory.BROWSER) }
            )

            SettingsHubCategory.PRIVACY -> SettingsPrivacyHubSection(
                context = context,
                lifecycleOwner = lifecycleOwner,
                viewModel = viewModel,
                securityManager = securityManager,
                isDecoyActive = isDecoyActive,
                privacyCurtainEnabled = privacyCurtainEnabled,
                onPrivacyCurtainChange = viewModel::setPrivacyCurtainEnabled,
                flagSecureEnabled = flagSecureEnabled,
                onFlagSecureChange = { flagSecureEnabled = it },
                watermarkEnabled = watermarkEnabled,
                onWatermarkChange = { watermarkEnabled = it },
                clipboardClearSeconds = clipboardClearSeconds,
                unseenIntruderCount = unseenIntruderCount,
                intruderPhotoEnabled = intruderPhotoEnabled,
                onIntruderPhotoChange = { intruderPhotoEnabled = it },
                intruderThreshold = intruderThreshold,
                captureOnBiometricFailure = captureOnBiometricFailure,
                onCaptureBiometricChange = { captureOnBiometricFailure = it },
                intruderRetention = intruderRetention,
                isTestingCapture = isTestingCapture,
                onTestingCaptureChange = { isTestingCapture = it },
                filters = filters,
                expanded = forceExpanded || isExpanded(SettingsHubCategory.PRIVACY),
                onToggleExpand = { toggleExpanded(SettingsHubCategory.PRIVACY) },
                onShowClipboardClearDialog = { showClipboardClearDialog = true },
                onRequestCameraPermission = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                onShowThresholdDialog = { showThresholdDialog = true },
                onShowRetentionDialog = { showRetentionDialog = true }
            )

            SettingsHubCategory.LANGUAGE -> SettingsLanguageHubSection(
                viewModel = viewModel,
                filters = filters,
                expanded = forceExpanded || isExpanded(SettingsHubCategory.LANGUAGE),
                onToggleExpand = { toggleExpanded(SettingsHubCategory.LANGUAGE) }
            )

            SettingsHubCategory.ABOUT -> SettingsAboutHubSection(
                viewModel = viewModel,
                isDecoyActive = isDecoyActive,
                filters = filters,
                expanded = forceExpanded || isExpanded(SettingsHubCategory.ABOUT),
                onToggleExpand = { toggleExpanded(SettingsHubCategory.ABOUT) },
                onShowPrivacyDisclosure = { showAboutPrivacyDialog = true },
                onShowSafeReset = { showSafeResetDialog = true }
            )
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (maxWidth >= 600.dp) {
            val visibleCategories = remember(isDecoyActive) {
                if (isDecoyActive) {
                    SettingsHubCategory.entries.filter {
                        it != SettingsHubCategory.FAR_GALLERY && it != SettingsHubCategory.BACKUP
                    }
                } else {
                    SettingsHubCategory.entries
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SettingsCategoryRail(
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    visibleCategories = visibleCategories,
                    selectedCategory = selectedCategory,
                    isQueryEmpty = filters.queryNormalized.isEmpty(),
                    onSelectCategory = { cat -> searchQuery = ""; selectedCategory = cat }
                )
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (filters.queryNormalized.isNotEmpty()) {
                        if (!filters.anyHubMatches) item { EmptySearchCard(onClear = { searchQuery = "" }) }
                        else {
                            if (filters.showSecurityHub) item { renderCategory(SettingsHubCategory.SECURITY, true) }
                            if (filters.showGalleryHub) item { renderCategory(SettingsHubCategory.GALLERY, true) }
                            if (filters.showFileManagerHub) item { renderCategory(SettingsHubCategory.FILE_MANAGER, true) }
                            if (filters.showFarGalleryHub) item { renderCategory(SettingsHubCategory.FAR_GALLERY, true) }
                            if (filters.showStorageHub) item { renderCategory(SettingsHubCategory.STORAGE, true) }
                            if (filters.showBackupHub) item { renderCategory(SettingsHubCategory.BACKUP, true) }
                            if (filters.showAppearanceHub) item { renderCategory(SettingsHubCategory.APPEARANCE, true) }
                            if (filters.showPlaybackHub) item { renderCategory(SettingsHubCategory.PLAYBACK, true) }
                            if (filters.showBrowserHub) item { renderCategory(SettingsHubCategory.BROWSER, true) }
                            if (filters.showPrivacyHub) item { renderCategory(SettingsHubCategory.PRIVACY, true) }
                            if (filters.showLanguageHub) item { renderCategory(SettingsHubCategory.LANGUAGE, true) }
                            if (filters.showAboutHub) item { renderCategory(SettingsHubCategory.ABOUT, true) }
                        }
                    } else {
                        item { renderCategory(selectedCategory, true) }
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
                                stringResource(R.string.settings_search_placeholder),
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
                if (!filters.anyHubMatches) item { EmptySearchCard(onClear = { searchQuery = "" }) }
                if (filters.showSecurityHub) item { renderCategory(SettingsHubCategory.SECURITY, false) }
                if (filters.showGalleryHub) item { renderCategory(SettingsHubCategory.GALLERY, false) }
                if (filters.showFileManagerHub) item { renderCategory(SettingsHubCategory.FILE_MANAGER, false) }
                if (filters.showFarGalleryHub) item { renderCategory(SettingsHubCategory.FAR_GALLERY, false) }
                if (filters.showStorageHub) item { renderCategory(SettingsHubCategory.STORAGE, false) }
                if (filters.showBackupHub) item { renderCategory(SettingsHubCategory.BACKUP, false) }
                if (filters.showAppearanceHub) item { renderCategory(SettingsHubCategory.APPEARANCE, false) }
                if (filters.showPlaybackHub) item { renderCategory(SettingsHubCategory.PLAYBACK, false) }
                if (filters.showBrowserHub) item { renderCategory(SettingsHubCategory.BROWSER, false) }
                if (filters.showPrivacyHub) item { renderCategory(SettingsHubCategory.PRIVACY, false) }
                if (filters.showLanguageHub) item { renderCategory(SettingsHubCategory.LANGUAGE, false) }
                if (filters.showAboutHub) item { renderCategory(SettingsHubCategory.ABOUT, false) }
                item { Spacer(modifier = Modifier.height(84.dp)) }
            }
        }
    }

    SettingsModalHost(
        context = context,
        viewModel = viewModel,
        securityManager = securityManager,
        state = SettingsModalState(
            pendingImportPassphraseUri = pendingImportPassphraseUri,
            onDismissImportPassphrase = { pendingImportPassphraseUri = null },
            backupProgress = backupProgress,
            showAutoLockDialog = showAutoLockDialog,
            onDismissAutoLock = { showAutoLockDialog = false },
            currentAutoLock = currentAutoLock,
            onUpdateAutoLock = { currentAutoLock = it },
            autoLockOptions = autoLockOptions,
            getAutoLockLabel = ::getAutoLockLabel,
            showPinChangeDialog = showPinChangeDialog,
            onDismissPinChange = { showPinChangeDialog = false },
            showDecoyPinDialog = showDecoyPinDialog,
            onDismissDecoyPin = { showDecoyPinDialog = false },
            showAboutPrivacyDialog = showAboutPrivacyDialog,
            onDismissAboutPrivacy = { showAboutPrivacyDialog = false },
            showSafeResetDialog = showSafeResetDialog,
            onDismissSafeReset = { showSafeResetDialog = false },
            showHelplineDialog = showHelplineDialog,
            onDismissHelpline = { showHelplineDialog = false },
            showDisguiseDialog = showDisguiseDialog,
            onDismissDisguise = { showDisguiseDialog = false },
            currentDisguise = currentDisguise,
            experimentalCoversEnabled = experimentalCoversEnabled,
            onUpdateDisguiseState = { mode, exp -> currentDisguise = mode; experimentalCoversEnabled = exp },
            showThresholdDialog = showThresholdDialog,
            onDismissThreshold = { showThresholdDialog = false },
            intruderThreshold = intruderThreshold,
            onUpdateThreshold = { intruderThreshold = it },
            showRetentionDialog = showRetentionDialog,
            onDismissRetention = { showRetentionDialog = false },
            intruderRetention = intruderRetention,
            onUpdateRetention = { intruderRetention = it },
            showLoopDialog = showLoopDialog,
            onDismissLoop = { showLoopDialog = false },
            defaultLoopMode = defaultLoopMode,
            onUpdateLoopMode = { defaultLoopMode = it },
            showAutoWipeDialog = showAutoWipeDialog,
            onDismissAutoWipe = { showAutoWipeDialog = false },
            autoWipeDays = autoWipeDays,
            onUpdateAutoWipe = { autoWipeDays = it },
            showGreetingDialog = showGreetingDialog,
            onDismissGreeting = { showGreetingDialog = false },
            dashboardGreeting = dashboardGreeting,
            showTrashRetentionDialog = showTrashRetentionDialog,
            onDismissTrashRetention = { showTrashRetentionDialog = false },
            trashRetentionDays = trashRetentionDays,
            showClipboardClearDialog = showClipboardClearDialog,
            onDismissClipboardClear = { showClipboardClearDialog = false },
            clipboardClearSeconds = clipboardClearSeconds,
            onUpdateClipboardClear = { clipboardClearSeconds = it },
            showShakeSensitivityDialog = showShakeSensitivityDialog,
            onDismissShakeSensitivity = { showShakeSensitivityDialog = false },
            shakeSensitivityLevel = shakeSensitivityLevel,
            onUpdateShakeSensitivity = { shakeSensitivityLevel = it }
        )
    )
}
