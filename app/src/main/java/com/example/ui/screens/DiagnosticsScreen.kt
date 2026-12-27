package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DiagLog
import com.example.core.SafeMode
import com.example.data.health.ErrorCategory
import com.example.ui.components.StorageAnalyzerCard
import com.example.ui.components.VaultScreenScaffold
import com.example.ui.screens.diagnostics.DiagnosticsDatabaseCard
import com.example.ui.screens.diagnostics.DiagnosticsHealthRecoveryCard
import com.example.ui.screens.diagnostics.DiagnosticsHeroCard
import com.example.ui.screens.diagnostics.DiagnosticsLogSection
import com.example.ui.screens.diagnostics.DiagnosticsRestoreDialog
import com.example.ui.screens.diagnostics.DiagnosticsSystemStatusCard
import com.example.ui.screens.settings.SecurityTimelineSheet
import com.example.ui.screens.settings.VerifiedSourceCleanupSheet
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.contrastingOnColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Health, Storage & Diagnostics Screen.
 * - Storage breakdown chart (`StorageAnalyzerCard`)
 * - Interactive Vault Health Check & Corrupted File Recovery (`VaultHealthAuditor`)
 * - PRAGMA integrity_check runner + Rolling backup restoration
 * - Scrubbed diagnostic ring buffer + SAF export
 */
@Composable
fun DiagnosticsScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val allMedia by viewModel.allMedia.collectAsState()
    val storageBreakdown by viewModel.storageBreakdown.collectAsState()
    val healthReport by viewModel.healthReport.collectAsState()
    val isAuditingHealth by viewModel.isAuditingHealth.collectAsState()
    val lastRepairResult by viewModel.lastRepairResult.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()

    var integrityResult by remember { mutableStateOf<String?>(null) }
    var isCheckingIntegrity by remember { mutableStateOf(false) }
    var backupToRestore by remember { mutableStateOf<File?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var showSecurityTimeline by remember { mutableStateOf(false) }
    var showSourceCleanup by remember { mutableStateOf(false) }
    val securityAuditEvents by viewModel.securityAuditEvents.collectAsState()
    val errorSummary by viewModel.errorLog.summary.collectAsState()
    val isDecoyActive by viewModel.isDecoyActive.collectAsState()

    val dbFile = remember { context.getDatabasePath("sim_vault_database.db") }
    var backups by remember { mutableStateOf<List<File>>(emptyList()) }
    var usableSpaceBytes by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val listedBackups = runCatching { viewModel.dbGuard.backups() }.getOrDefault(emptyList())
            val freeBytes = runCatching { context.filesDir.usableSpace }.getOrDefault(0L)
            backups = listedBackups
            usableSpaceBytes = freeBytes
        }
        if (healthReport == null) {
            viewModel.runVaultHealthCheck()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isExporting = true
                val result = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(DiagLog.text().toByteArray(Charsets.UTF_8))
                        } ?: error("Output stream unavailable")
                    }
                }
                isExporting = false
                if (result.isSuccess) {
                    viewModel.messenger.show("Diagnostic log exported")
                } else {
                    DiagLog.e("Diag", "Export failed", result.exceptionOrNull())
                    viewModel.reportError(
                        title = "Log export failed",
                        message = result.exceptionOrNull()?.message ?: "Couldn't write diagnostic file.",
                        category = ErrorCategory.BACKUP
                    )
                }
            }
        }
    }

    VaultScreenScaffold(
        title = androidx.compose.ui.res.stringResource(com.example.R.string.diagnostics_title),
        subtitle = androidx.compose.ui.res.stringResource(com.example.R.string.diagnostics_subtitle),
        onBack = onBack,
        errorBanner = errorBanner,
        onRetryError = viewModel::retryLastError,
        onDismissError = viewModel::dismissError,
        topActions = {
            IconButton(
                onClick = {
                    exportLauncher.launch("vault-diagnostics-${System.currentTimeMillis()}.txt")
                },
                enabled = !isExporting,
                modifier = Modifier
                    .size(Dimens.Touch)
                    .testTag("export_log_top_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FileDownload,
                    contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.diagnostics_export_log_desc),
                    tint = VColor.AccentSolid
                )
            }
        }
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
            contentPadding = PaddingValues(
                start = Dimens.EdgeMargin,
                end = Dimens.EdgeMargin,
                top = 12.dp,
                bottom = 32.dp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Obsidian Aurora Diagnostics Hero Card
            item {
                DiagnosticsHeroCard(
                    issueCount = healthReport?.totalIssues ?: 0,
                    safeModeActive = SafeMode.active
                )
            }
            item {
                val backupTs by viewModel.lastBackupTimestampMs.collectAsState()
                val backupDays by viewModel.backupReminderIntervalDays.collectAsState()
                val autoLock by viewModel.autoLockSecondsFlow.collectAsState()
                com.example.ui.screens.diagnostics.DiagnosticsPostureCard(
                    pinLength = viewModel.securityManager.pinLength,
                    autoLockSeconds = autoLock,
                    isBackupOverdue = !isDecoyActive && com.example.security.BackupReminderPolicy.isBackupOverdue(backupTs, backupDays),
                    safeModeActive = SafeMode.active,
                    healthIssueCount = healthReport?.totalIssues ?: 0,
                    openErrorCount = errorSummary.openCount,
                    isDecoy = isDecoyActive,
                    onOpenSettings = { onBack() },
                    onOpenErrorLog = { viewModel.navigateTo(com.example.viewmodel.Screen.ErrorLog) }
                )
            }

            // Safe Mode Warning / Banner (if active)
            if (SafeMode.active) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(Dimens.RadiusCard),
                        colors = CardDefaults.cardColors(containerColor = VColor.Warning.copy(alpha = 0.15f)),
                        border = BorderStroke(1.dp, VColor.Warning)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = VColor.Warning)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = androidx.compose.ui.res.stringResource(com.example.R.string.diagnostics_safe_mode_title),
                                    color = VColor.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = androidx.compose.ui.res.stringResource(com.example.R.string.diagnostics_safe_mode_desc),
                                color = VColor.TextSecondary,
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { viewModel.exitSafeMode() },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VColor.Warning,
                                    contentColor = contrastingOnColor(VColor.Warning)
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                            ) {
                                Text(
                                    androidx.compose.ui.res.stringResource(com.example.R.string.diagnostics_exit_safe_mode),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Storage Breakdown Card
            item {
                StorageAnalyzerCard(breakdown = storageBreakdown)
            }

            // Security Audit Timeline & Verified Source Cleanup quick cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            Haptics.tick()
                            showSecurityTimeline = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VColor.OutlineStrong),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .testTag("diag_security_timeline_button")
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            androidx.compose.ui.res.stringResource(com.example.R.string.diagnostics_audit_count, securityAuditEvents.size),
                            color = VColor.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            Haptics.tick()
                            showSourceCleanup = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VColor.OutlineStrong),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = Dimens.Touch)
                            .testTag("diag_source_cleanup_button")
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Clean Sources",
                            color = VColor.TextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Interactive Vault Health Check & Corrupted File Recovery
            item {
                DiagnosticsHealthRecoveryCard(
                    healthReport = healthReport,
                    isAuditingHealth = isAuditingHealth,
                    lastRepairResult = lastRepairResult,
                    onRunHealthCheck = { viewModel.runVaultHealthCheck() },
                    onRepairIssues = { viewModel.repairVaultHealthIssues() },
                    onPurgeOrphanedBlobs = { viewModel.purgeUnreferencedBlobs() }
                )
            }

            // System & App Metrics
            item {
                Text(
                    text = "SYSTEM & VAULT STATUS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextTertiary,
                    letterSpacing = 1.sp
                )
            }

            item {
                DiagnosticsSystemStatusCard(
                    indexedMediaCount = allMedia.size,
                    dbFile = dbFile,
                    usableSpaceBytes = usableSpaceBytes
                )
            }

            // Database Integrity & Maintenance
            item {
                Text(
                    text = "DATABASE INTEGRITY & BACKUPS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextTertiary,
                    letterSpacing = 1.sp
                )
            }

            item {
                DiagnosticsDatabaseCard(
                    isCheckingIntegrity = isCheckingIntegrity,
                    integrityResult = integrityResult,
                    backups = backups,
                    onCheckIntegrity = {
                        scope.launch {
                            isCheckingIntegrity = true
                            val ok = withContext(Dispatchers.IO) { viewModel.checkDbIntegrity() }
                            isCheckingIntegrity = false
                            integrityResult = if (ok) "Database is OK" else "Database needs repair"
                        }
                    },
                    onSelectRestoreBackup = { backupToRestore = it }
                )
            }

            // Persistent Offline Error Log Hub Shortcut (hidden in Decoy mode)
            if (!isDecoyActive) {
                item {
                    Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("diagnostics_error_log_card"),
                    shape = RoundedCornerShape(Dimens.RadiusCard),
                    colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
                    border = BorderStroke(Dimens.Border, VColor.Outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.cardPadding),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.BugReport,
                                contentDescription = null,
                                tint = if (errorSummary.fatalOrErrorCount > 0) VColor.Danger else VColor.AccentSolid,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "Error Log & Crash History",
                                    color = VColor.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                                Text(
                                    text = "${errorSummary.openCount} open • ${errorSummary.fatalOrErrorCount} fatal/error • ${errorSummary.totalCount} total",
                                    color = VColor.TextSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                Haptics.tick()
                                viewModel.navigateTo(com.example.viewmodel.Screen.ErrorLog)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VColor.AccentSolid,
                                contentColor = onAccentSolid()
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .testTag("diagnostics_open_error_log_button")
                        ) {
                            Text("Open Log", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }
            }
            }

            // In-Memory Ring Buffer Log
            item {
                DiagnosticsLogSection(
                    onExportLog = { exportLauncher.launch("vault-log.txt") }
                )
            }
        }
        }
    }

    backupToRestore?.let { file ->
        DiagnosticsRestoreDialog(
            onConfirm = {
                val target = file
                backupToRestore = null
                scope.launch {
                    val success = withContext(Dispatchers.IO) { viewModel.restoreDbBackup(target) }
                    if (success) {
                        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { launchIntent ->
                            context.startActivity(Intent.makeRestartActivityTask(launchIntent.component))
                            Runtime.getRuntime().exit(0)
                        }
                    } else {
                        viewModel.reportError(
                            title = "Backup restore failed",
                            message = "Selected backup file could not be verified or restored.",
                            category = ErrorCategory.BACKUP
                        )
                    }
                }
            },
            onDismiss = { backupToRestore = null }
        )
    }

    if (showSecurityTimeline) {
        SecurityTimelineSheet(
            events = securityAuditEvents,
            onClearTimeline = { viewModel.clearSecurityAuditTimeline() },
            onDismiss = { showSecurityTimeline = false }
        )
    }

    if (showSourceCleanup) {
        VerifiedSourceCleanupSheet(
            viewModel = viewModel,
            onDismiss = { showSourceCleanup = false }
        )
    }
}
