package com.example.ui.screens.vault

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.health.StorageBreakdown
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.model.PersonalRecordExpirySummary
import com.example.ui.screens.personal.PersonalHubHomeCard
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.VColor
import com.example.viewmodel.CameraCaptureMode
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

@Composable
internal fun HomeEmptyVaultContent(
    viewModel: VaultViewModel,
    greeting: String,
    themeMode: ThemeMode,
    autoLockSeconds: Int,
    isDecoy: Boolean,
    unseenIntruders: Int,
    isBackupOverdue: Boolean,
    storageBreakdown: StorageBreakdown,
    farGalleryConnection: FarGalleryConnectionEntity?,
    farGallerySyncing: Boolean,
    journalCount: Int,
    idCardCount: Int,
    contactCount: Int,
    personalExpirySummary: PersonalRecordExpirySummary,
    isSectionVisible: (String) -> Boolean,
    onCycleAutoLock: () -> Unit,
    onCustomizeClick: () -> Unit,
    onNavigateTab: (VaultTab) -> Unit,
    onImportClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .widthIn(max = 840.dp)
            .fillMaxSize()
            .testTag("home_screen_content"),
        contentPadding = PaddingValues(
            start = Dimens.EdgeMargin,
            end = Dimens.EdgeMargin,
            top = 12.dp,
            bottom = 96.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            val custExtras = com.example.security.LocalVaultCustomization.current.extras
            val resolvedGreeting = if (isDecoy && custExtras.decoyWelcomeGreeting.isNotBlank()) {
                custExtras.decoyWelcomeGreeting
            } else {
                greeting
            }
            HomeGreetingBanner(
                greeting = resolvedGreeting,
                statusLabel = stringResource(R.string.home_status_summary_fmt, themeMode.label, 0),
                autoLockSeconds = autoLockSeconds,
                onCycleAutoLock = onCycleAutoLock,
                onGlobalSearchClick = { viewModel.setShowGlobalSearch(true) },
                onCustomizeClick = onCustomizeClick
            )
        }
        if (isSectionVisible(DashboardSectionKeys.SECURITY_STATUS) && (isDecoy || unseenIntruders > 0 || isBackupOverdue)) {
            item {
                HomeSecurityStatusBar(
                    isDecoy = isDecoy,
                    unseenIntruders = unseenIntruders,
                    isBackupOverdue = isBackupOverdue,
                    onOpenIntruders = { viewModel.navigateTo(Screen.IntruderLogs) },
                    onOpenSettings = { onNavigateTab(VaultTab.SETTINGS) },
                    onOpenDiagnostics = { viewModel.navigateTo(Screen.Diagnostics) }
                )
            }
        }
        if (isSectionVisible(DashboardSectionKeys.QUICK_ACTIONS)) {
            item {
                HomeQuickActionsRow(
                    isDecoy = isDecoy,
                    onImport = onImportClick,
                    onCamera = { viewModel.navigateTo(Screen.PrivateCamera(CameraCaptureMode.PHOTO)) },
                    onScanner = { viewModel.navigateTo(Screen.PrivateCamera(CameraCaptureMode.SCAN_PDF)) },
                    onGallery = { viewModel.openGalleryTab() },
                    onFiles = { onNavigateTab(VaultTab.FILES) },
                    onWallet = { viewModel.navigateTo(Screen.SecretWallet) },
                    onBrowser = { viewModel.navigateTo(Screen.PrivateBrowser) },
                    onPdfStudio = { viewModel.navigateTo(Screen.PdfStudio()) }
                )
            }
        }
        if (!isDecoy) {
            item {
                PersonalHubHomeCard(
                    journalCount = journalCount,
                    idCardCount = idCardCount,
                    contactCount = contactCount,
                    expirySummary = personalExpirySummary,
                    onClick = { viewModel.navigateTo(Screen.PersonalHub()) },
                    onQuickOpenSection = { section -> viewModel.navigateTo(Screen.PersonalHub(initialSection = section)) }
                )
            }
        }
        if (!isDecoy && isSectionVisible(DashboardSectionKeys.FAR_GALLERY)) {
            item {
                FarGalleryHomeCard(
                    connection = farGalleryConnection,
                    isSyncing = farGallerySyncing,
                    onOpenFarGallery = { viewModel.navigateTo(Screen.FarGallery) },
                    onSyncNow = { viewModel.farGallery.syncNow() }
                )
            }
        }
        if (isSectionVisible(DashboardSectionKeys.STORAGE_HERO)) {
            item {
                HomeMergedStorageCard(
                    totalCount = 0,
                    photoCount = 0,
                    videoCount = 0,
                    audioCount = 0,
                    docCount = 0,
                    breakdown = storageBreakdown,
                    onOpenHealthClick = { viewModel.navigateTo(Screen.Diagnostics) }
                )
            }
        }
        item {
            FirstRunChecklistCard(
                viewModel = viewModel,
                allMedia = emptyList(),
                onImportClick = onImportClick
            )
        }
        item {
            GlassPanel(
                radius = Dimens.RadiusCard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    com.example.ui.components.VaultArtworkImage(
                        resId = R.drawable.img_empty_vault_minimal_1798279077223,
                        contentDescription = stringResource(R.string.home_empty_vault_title),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(144.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(0.75.dp, VColor.Outline.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = stringResource(R.string.home_empty_vault_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.home_empty_vault_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        text = stringResource(R.string.home_import_media),
                        onClick = onImportClick,
                        modifier = Modifier.testTag("empty_vault_import_btn")
                    )
                }
            }
        }
    }
}
