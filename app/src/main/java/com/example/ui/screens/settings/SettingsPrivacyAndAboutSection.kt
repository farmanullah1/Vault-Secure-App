package com.example.ui.screens.settings

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.BrandingWatermark
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.BlurOff
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Https
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.LifecycleOwner
import com.example.BuildConfig
import com.example.R
import com.example.core.LocaleHelper
import com.example.security.PinSecurityManager
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

@Composable
internal fun SettingsBrowserHubSection(
    viewModel: VaultViewModel,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    isHighlighted: Boolean = false
) {
    val store = viewModel.miniAppStateStore
    var adBlock by remember { mutableStateOf(store.isBrowserAdBlockEnabled) }
    var httpsOnly by remember { mutableStateOf(store.isBrowserHttpsOnlyEnabled) }
    var saveTabs by remember { mutableStateOf(store.isBrowserSaveTabsEnabled) }
    val bookmarks by viewModel.browserBookmarks.collectAsState()
    var savedTabCount by remember { mutableStateOf(store.getSavedBrowserTabs().size) }

    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_browser),
        summary = "${if (httpsOnly) "HTTPS-Only" else "HTTP Allowed"} • ${if (adBlock) "AdBlock On" else "AdBlock Off"} • ${bookmarks.size} bookmarks",
        icon = Icons.Default.Public,
        accentColor = VColor.AccentB,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_browser",
        isHighlighted = isHighlighted
    ) {
        SettingsSwitchRow(
            title = "Block Ads & Trackers",
            subtitle = "Filter known tracker and ad domains inside Private Browser",
            checked = adBlock,
            onCheckedChange = {
                adBlock = it
                store.isBrowserAdBlockEnabled = it
            },
            icon = Icons.Default.Shield,
            testTag = "browser_adblock_switch"
        )
        SettingsSwitchRow(
            title = "Strict HTTPS-Only Upgrades",
            subtitle = "Automatically upgrade insecure HTTP requests to HTTPS",
            checked = httpsOnly,
            onCheckedChange = {
                httpsOnly = it
                store.isBrowserHttpsOnlyEnabled = it
            },
            icon = Icons.Default.Https,
            testTag = "browser_https_only_switch"
        )
        SettingsSwitchRow(
            title = "Preserve Private Tabs Across Sessions",
            subtitle = "Reopen last private tabs when unlocking again (or wipe on lock when off)",
            checked = saveTabs,
            onCheckedChange = {
                saveTabs = it
                store.isBrowserSaveTabsEnabled = it
                if (!it) {
                    store.clearSavedBrowserTabs()
                    savedTabCount = 0
                }
            },
            icon = Icons.Default.Tab
        )
        SettingsActionRow(
            title = "Clear Saved Private Tabs",
            subtitle = if (savedTabCount > 0) "$savedTabCount tab(s) currently stored in memory index" else "No saved browser tabs",
            icon = Icons.Default.DeleteSweep,
            buttonLabel = "Wipe",
            onClick = {
                store.clearSavedBrowserTabs()
                savedTabCount = 0
                viewModel.messenger.show("Saved private browser tabs cleared")
            }
        )
        SettingsNavigationButton(
            label = stringResource(R.string.settings_open_browser),
            icon = Icons.Default.Public,
            onClick = { viewModel.navigateTo(Screen.PrivateBrowser) },
            modifier = Modifier.testTag("settings_open_browser_button")
        )
    }
}

@Composable
internal fun SettingsPrivacyHubSection(
    context: Context,
    lifecycleOwner: LifecycleOwner,
    viewModel: VaultViewModel,
    securityManager: PinSecurityManager,
    isDecoyActive: Boolean,
    privacyCurtainEnabled: Boolean,
    onPrivacyCurtainChange: (Boolean) -> Unit,
    flagSecureEnabled: Boolean,
    onFlagSecureChange: (Boolean) -> Unit,
    watermarkEnabled: Boolean,
    onWatermarkChange: (Boolean) -> Unit,
    clipboardClearSeconds: Int,
    unseenIntruderCount: Int,
    intruderPhotoEnabled: Boolean,
    onIntruderPhotoChange: (Boolean) -> Unit,
    intruderThreshold: Int,
    captureOnBiometricFailure: Boolean,
    onCaptureBiometricChange: (Boolean) -> Unit,
    intruderRetention: Int,
    isTestingCapture: Boolean,
    onTestingCaptureChange: (Boolean) -> Unit,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onShowClipboardClearDialog: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onShowThresholdDialog: () -> Unit,
    onShowRetentionDialog: () -> Unit,
    isHighlighted: Boolean = false
) {
    val reduceMotion by viewModel.reduceMotionEnabled.collectAsState()
    val reduceBlur by viewModel.reduceBlurEnabled.collectAsState()
    val securityAuditEvents by viewModel.securityAuditEvents.collectAsState()
    var showSecurityTimelineSheet by remember { mutableStateOf(false) }

    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_privacy),
        summary = "${if (flagSecureEnabled) "FLAG_SECURE" else "Capture Allowed"} • ${if (privacyCurtainEnabled) "Curtain On" else "Curtain Off"}",
        icon = Icons.Default.Shield,
        accentColor = if (unseenIntruderCount > 0 && !isDecoyActive) VColor.Danger else VColor.AccentSolid,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_privacy",
        isHighlighted = isHighlighted
    ) {
        if (filters.matchFlagSecure) {
            SettingsSwitchRow(
                title = "App-Switcher Privacy Curtain",
                subtitle = "Masks unlocked screens immediately whenever you leave or switch apps",
                checked = privacyCurtainEnabled,
                onCheckedChange = onPrivacyCurtainChange,
                icon = Icons.Default.VisibilityOff,
                testTag = "privacy_curtain_switch"
            )
            SettingsSwitchRow(
                title = "Screen Privacy Protection (FLAG_SECURE)",
                subtitle = "Blocks screenshots and blurs recent app previews",
                checked = flagSecureEnabled,
                onCheckedChange = {
                    onFlagSecureChange(it)
                    securityManager.isFlagSecureEnabled = it
                },
                icon = Icons.Default.Security
            )
        }
        if (filters.matchWatermark) {
            SettingsSwitchRow(
                title = "Anti-Leak Watermark",
                subtitle = "Subtle overlay stamp when viewing protected photos and videos",
                checked = watermarkEnabled,
                onCheckedChange = {
                    onWatermarkChange(it)
                    securityManager.isWatermarkEnabled = it
                    viewModel.messenger.show(if (it) "Watermark overlay enabled" else "Watermark overlay disabled")
                },
                icon = Icons.AutoMirrored.Filled.BrandingWatermark
            )
            WatermarkAndExportCustomizationCard()
        }
        if (filters.matchReduceEffects) {
            SettingsSwitchRow(
                title = "Reduce Motion",
                subtitle = "Minimize spring transitions and visual animations",
                checked = reduceMotion,
                onCheckedChange = viewModel::setReduceMotionEnabled,
                icon = Icons.Default.Animation
            )
            SettingsSwitchRow(
                title = "Reduce Glass Blur (Battery Saver)",
                subtitle = "Replace translucent glass surfaces with crisp opaque panels",
                checked = reduceBlur,
                onCheckedChange = viewModel::setReduceBlurEnabled,
                icon = Icons.Default.BlurOff
            )
        }
        if (filters.matchClipboard) {
            SettingsActionRow(
                title = "Clipboard Auto-Clear",
                subtitle = "Wipes copied wallet passwords, 2FA codes & notes from clipboard",
                icon = Icons.Default.Timer,
                trailingText = when (clipboardClearSeconds) {
                    0 -> "Off"
                    15 -> "15 sec"
                    30 -> "30 sec"
                    60 -> "1 min"
                    120 -> "2 min"
                    else -> "${clipboardClearSeconds}s"
                },
                onClick = onShowClipboardClearDialog
            )
        }
        if (filters.matchIntruder && !isDecoyActive) {
            SettingsIntruderSectionContent(
                context = context,
                lifecycleOwner = lifecycleOwner,
                viewModel = viewModel,
                unseenIntruderCount = unseenIntruderCount,
                intruderPhotoEnabled = intruderPhotoEnabled,
                onIntruderPhotoChange = onIntruderPhotoChange,
                intruderThreshold = intruderThreshold,
                captureOnBiometricFailure = captureOnBiometricFailure,
                onCaptureBiometricChange = onCaptureBiometricChange,
                intruderRetention = intruderRetention,
                isTestingCapture = isTestingCapture,
                onTestingCaptureChange = onTestingCaptureChange,
                onRequestCameraPermission = onRequestCameraPermission,
                onShowThresholdDialog = onShowThresholdDialog,
                onShowRetentionDialog = onShowRetentionDialog
            )
        }
        if (filters.matchAuditTimeline && !isDecoyActive) {
            SettingsActionRow(
                title = "Offline Security Timeline",
                subtitle = "${securityAuditEvents.size} recorded unlock, backup & hygiene event(s)",
                icon = Icons.Default.History,
                buttonLabel = "View",
                onClick = { showSecurityTimelineSheet = true }
            )
        }
    }

    if (showSecurityTimelineSheet) {
        SecurityTimelineSheet(
            events = securityAuditEvents,
            onClearTimeline = { viewModel.clearSecurityAuditTimeline() },
            onDismiss = { showSecurityTimelineSheet = false }
        )
    }
}

@Composable
internal fun SettingsLanguageHubSection(
    viewModel: VaultViewModel,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    isHighlighted: Boolean = false
) {
    val activeLang by viewModel.appLanguage.collectAsState()
    val isRtl = LocaleHelper.isRtl(activeLang)

    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_language),
        summary = if (isRtl) stringResource(R.string.rtl_layout_active) else stringResource(R.string.ltr_layout_active),
        icon = Icons.Default.Language,
        accentColor = VColor.AccentSolid,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_language",
        isHighlighted = isHighlighted
    ) {
        Text(
            text = stringResource(R.string.language_picker_title),
            style = MaterialTheme.typography.titleSmall,
            color = VColor.TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = stringResource(R.string.language_picker_subtitle),
            style = MaterialTheme.typography.bodySmall,
            color = VColor.TextSecondary
        )
        LocaleHelper.SUPPORTED_OPTIONS.forEach { option ->
            val selected = LocaleHelper.normalizeLanguageCode(activeLang) == option.code
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) VColor.AccentContainer else VColor.Surface2,
                border = BorderStroke(1.dp, if (selected) VColor.AccentSolid else VColor.Outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.Touch)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable {
                        Haptics.tick()
                        viewModel.setAppLanguage(option.code)
                    }
                    .testTag("language_option_${option.code}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = option.nativeName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )
                        Text(
                            text = option.englishName,
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary
                        )
                    }
                    RadioButton(
                        selected = selected,
                        onClick = {
                            Haptics.tick()
                            viewModel.setAppLanguage(option.code)
                        }
                    )
                }
            }
        }
    }
}

@Composable
internal fun SettingsAboutHubSection(
    viewModel: VaultViewModel,
    isDecoyActive: Boolean,
    filters: SettingsFilterFlags,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onShowPrivacyDisclosure: () -> Unit,
    onShowSafeReset: () -> Unit,
    isHighlighted: Boolean = false
) {
    SettingsCategoryHub(
        title = stringResource(R.string.settings_cat_about),
        summary = "${stringResource(R.string.app_name)} v${BuildConfig.VERSION_NAME} • AES-256-GCM Offline Vault",
        icon = Icons.Default.Info,
        accentColor = VColor.TextSecondary,
        expanded = expanded || filters.queryNormalized.isNotEmpty(),
        onToggleExpand = onToggleExpand,
        testTag = "settings_hub_about",
        isHighlighted = isHighlighted
    ) {
        if (filters.matchPrivacyDisclosure) {
            SettingsActionRow(
                title = "Privacy & Storage Disclosure",
                subtitle = "Version ${BuildConfig.VERSION_NAME} • Zero-network default, AES-256-GCM blobs & .nomedia protection",
                icon = Icons.Default.Info,
                buttonLabel = "Read",
                onClick = onShowPrivacyDisclosure
            )
        }
        if (filters.matchDiagnostics && !isDecoyActive) {
            SettingsNavigationButton(
                label = stringResource(R.string.settings_open_diagnostics),
                icon = Icons.Default.BugReport,
                onClick = { viewModel.navigateTo(Screen.Diagnostics) },
                modifier = Modifier.testTag("open_diagnostics_button")
            )
            SettingsNavigationButton(
                label = stringResource(R.string.settings_open_error_log),
                icon = Icons.Default.ReportProblem,
                onClick = { viewModel.navigateTo(Screen.ErrorLog) },
                modifier = Modifier.testTag("open_error_log_button")
            )
        }
        if (filters.matchSafeReset) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = VColor.Danger.copy(alpha = 0.08f)),
                border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Danger.copy(alpha = 0.35f)))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.settings_safe_reset_title), style = MaterialTheme.typography.titleMedium, color = VColor.Danger)
                    Text(
                        stringResource(R.string.settings_safe_reset_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                    Button(
                        onClick = {
                            Haptics.heavy()
                            onShowSafeReset()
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
                        Text(stringResource(R.string.settings_safe_reset_cta), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
