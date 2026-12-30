package com.example.ui.screens.vault

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.data.model.VaultMediaItem
import com.example.ui.components.ActivityCalendarSheet
import com.example.ui.components.PrivacyAuditSheet
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

@Composable
internal fun HomeFeatureSheetsHost(
    viewModel: VaultViewModel,
    allMedia: List<VaultMediaItem>,
    isDecoy: Boolean,
    showCalendar: Boolean,
    onDismissCalendar: () -> Unit,
    showPrivacyAudit: Boolean,
    onDismissPrivacyAudit: () -> Unit,
    onOpenMedia: (VaultMediaItem) -> Unit
) {
    if (showCalendar) {
        val intruderEvents by viewModel.allIntruderEvents.collectAsState()
        ActivityCalendarSheet(
            allMedia = allMedia,
            intruderEvents = intruderEvents,
            isDecoy = isDecoy,
            onOpenMedia = onOpenMedia,
            onOpenIntruderLogs = { viewModel.navigateTo(Screen.IntruderLogs) },
            onDismiss = onDismissCalendar
        )
    }

    if (showPrivacyAudit) {
        val report by viewModel.privacyAndStudio.privacyAuditReport.collectAsState()
        val isScanning by viewModel.privacyAndStudio.isPrivacyAuditRunning.collectAsState()
        PrivacyAuditSheet(
            report = report,
            isScanning = isScanning,
            onRunScan = { viewModel.runPrivacyAudit() },
            onStripGps = { viewModel.stripAuditGps() },
            onEncryptNow = { viewModel.privacyAndStudio.triggerEncryptAuditItems() },
            onReviewExpiring = {
                viewModel.selectTab(VaultTab.PHOTOS)
                viewModel.setShowGlobalSearch(true)
            },
            onDismiss = onDismissPrivacyAudit
        )
    }
}
