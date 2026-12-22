package com.example.ui.screens.errorlog

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.ui.res.stringResource
import com.example.R
import com.example.core.ErrorStatus
import com.example.data.background.ProactiveHealthWatcher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.LogPrivacyScrubber
import com.example.data.health.ErrorCategory
import com.example.ui.components.VaultScreenScaffold
import com.example.ui.player.DecoderMode
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import com.example.viewmodel.ErrorLogExportFormat
import com.example.viewmodel.ErrorLogExportScope
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ErrorLogScreen(
    viewModel: VaultViewModel,
    onOpenDiagnostics: () -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val errorLog = viewModel.errorLog

    val allLogs by errorLog.allLogs.collectAsState()
    val filteredLogs by errorLog.filteredLogs.collectAsState()
    val summary by errorLog.summary.collectAsState()
    val searchQuery by errorLog.searchQuery.collectAsState()
    val selectedSeverity by errorLog.selectedSeverity.collectAsState()
    val selectedCause by errorLog.selectedCause.collectAsState()
    val selectedStatus by errorLog.selectedStatus.collectAsState()
    val selectedEntry by errorLog.selectedEntry.collectAsState()
    val retentionLimit by errorLog.retentionLimit.collectAsState()
    val dedupWindowMinutes by errorLog.dedupWindowMinutes.collectAsState()
    val groupByFingerprint by errorLog.groupByFingerprint.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()

    var showExportSheet by remember { mutableStateOf(false) }
    var showClearDialog by remember { mutableStateOf(false) }
    var showRetentionDialog by remember { mutableStateOf(false) }
    var exportFormat by remember { mutableStateOf(ErrorLogExportFormat.JSON) }
    var exportScope by remember { mutableStateOf(ErrorLogExportScope.FILTERED) }
    var pendingSaveContent by remember { mutableStateOf("") }

    val writeExportToUri: (android.net.Uri?) -> Unit = { uri ->
        if (uri != null) {
            val contentToWrite = pendingSaveContent
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(contentToWrite.toByteArray(Charsets.UTF_8))
                        } ?: error("Output stream unavailable")
                    }
                }
                if (res.isSuccess) {
                    showExportSheet = false
                    viewModel.messenger.show("Scrubbed error log exported")
                } else {
                    viewModel.reportError(
                        title = "Error Log Export Failed",
                        message = res.exceptionOrNull()?.message ?: "Could not save exported error log.",
                        category = ErrorCategory.BACKUP,
                        throwable = res.exceptionOrNull()
                    )
                }
            }
        }
    }

    val createJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = writeExportToUri
    )
    val createTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
        onResult = writeExportToUri
    )

    val hasActiveFilters = searchQuery.isNotBlank() ||
        selectedSeverity != null ||
        selectedCause != null ||
        selectedStatus != null

    VaultScreenScaffold(
        title = stringResource(R.string.error_log_title),
        subtitle = stringResource(R.string.error_log_subtitle),
        onBack = onBack,
        errorBanner = errorBanner,
        onRetryError = viewModel::retryLastError,
        onDismissError = viewModel::dismissError,
        topActions = {
            IconButton(
                onClick = {
                    Haptics.tick()
                    showRetentionDialog = true
                },
                modifier = Modifier
                    .size(Dimens.Touch)
                    .testTag("error_log_retention_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Tune,
                    contentDescription = stringResource(R.string.error_log_retention_title),
                    tint = VColor.TextSecondary
                )
            }
            IconButton(
                onClick = {
                    Haptics.tick()
                    onOpenDiagnostics()
                },
                modifier = Modifier
                    .size(Dimens.Touch)
                    .testTag("error_log_diagnostics_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Storage,
                    contentDescription = stringResource(R.string.error_log_open_diagnostics),
                    tint = VColor.AccentSolid
                )
            }
            IconButton(
                onClick = {
                    Haptics.tick()
                    showExportSheet = true
                },
                enabled = allLogs.isNotEmpty(),
                modifier = Modifier
                    .size(Dimens.Touch)
                    .testTag("error_log_export_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FileDownload,
                    contentDescription = stringResource(R.string.error_log_export_desc),
                    tint = if (allLogs.isNotEmpty()) VColor.AccentSolid else VColor.TextTertiary
                )
            }
            IconButton(
                onClick = {
                    Haptics.tick()
                    showClearDialog = true
                },
                enabled = allLogs.isNotEmpty(),
                modifier = Modifier
                    .size(Dimens.Touch)
                    .testTag("error_log_clear_button")
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteSweep,
                    contentDescription = stringResource(R.string.error_log_clear_desc),
                    tint = if (allLogs.isNotEmpty()) VColor.Danger else VColor.TextTertiary
                )
            }
        }
    ) {
        val hasOpenHealthAlert = remember(allLogs) {
            allLogs.any {
                it.status == ErrorStatus.OPEN &&
                    it.contextSummary.contains(ProactiveHealthWatcher.WATCHDOG_SOURCE_TAG)
            }
        }
        val hasOpenDecoderTriage = remember(allLogs) {
            allLogs.any {
                it.status == ErrorStatus.OPEN && (
                    it.contextSummary.contains("kind=decoder_triage") ||
                        it.contextSummary.contains("VideoDecoder", ignoreCase = true)
                    )
            }
        }
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(
                    start = Dimens.EdgeMargin,
                    end = Dimens.EdgeMargin,
                    top = 12.dp,
                    bottom = 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    ErrorLogSummaryHeader(summary = summary)
                }

                if (hasOpenHealthAlert || hasOpenDecoderTriage) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("error_log_health_shortcut_card")
                        ) {
                            androidx.compose.foundation.layout.Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp)
                            ) {
                                if (hasOpenDecoderTriage) {
                                    val swAppliedMsg = stringResource(R.string.error_log_sw_decoder_applied)
                                    Text(
                                        text = stringResource(R.string.error_log_decoder_hint),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VColor.Warning,
                                        modifier = Modifier.testTag("error_log_decoder_hint_text")
                                    )
                                    Button(
                                        onClick = {
                                            Haptics.tick()
                                            context.getSharedPreferences("vault_player_prefs", Context.MODE_PRIVATE)
                                                .edit()
                                                .putString("decoder_mode", DecoderMode.SW.name)
                                                .apply()
                                            viewModel.messenger.show(swAppliedMsg)
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = VColor.AccentSolid,
                                            contentColor = onAccentSolid()
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("error_log_use_sw_decoder_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.error_log_use_sw_decoder),
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        Haptics.tick()
                                        onOpenDiagnostics()
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VColor.AccentSolid),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("error_log_health_shortcut_button")
                                ) {
                                    Text(
                                        text = stringResource(R.string.error_log_health_shortcut_cta),
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = errorLog::setSearchQuery,
                        placeholder = { Text(stringResource(R.string.error_log_search_placeholder)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { errorLog.setSearchQuery("") },
                                    modifier = Modifier.size(Dimens.Touch)
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.error_log_clear_search))
                                }
                            }
                        },
                        singleLine = true,
                        colors = VaultThemeDefaults.outlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("error_log_search_input")
                    )
                }

                item {
                    ErrorLogFilterStrip(
                        selectedSeverity = selectedSeverity,
                        selectedCause = selectedCause,
                        selectedStatus = selectedStatus,
                        groupByFingerprint = groupByFingerprint,
                        hasActiveFilters = hasActiveFilters,
                        onSelectSeverity = errorLog::selectSeverity,
                        onSelectCause = errorLog::selectCause,
                        onSelectStatus = errorLog::selectStatus,
                        onToggleGroupByFingerprint = errorLog::toggleGroupByFingerprint,
                        onResetFilters = errorLog::resetFilters
                    )
                }

                if (filteredLogs.isEmpty()) {
                    item {
                        ErrorLogEmptyState(
                            hasAnyLogs = allLogs.isNotEmpty(),
                            onResetFilters = errorLog::resetFilters
                        )
                    }
                } else {
                    items(filteredLogs, key = { it.id }) { entry ->
                        ErrorLogEntryCard(
                            entry = entry,
                            onClick = {
                                Haptics.tick()
                                errorLog.selectEntry(entry.id)
                            }
                        )
                    }
                }
            }
        }
    }

    selectedEntry?.let { entry ->
        ErrorLogDetailSheet(
            entry = entry,
            onUpdateStatus = { st -> errorLog.updateStatus(entry.id, st) },
            onSaveNotes = { notes -> errorLog.saveUserNotes(entry.id, notes) },
            onDelete = { errorLog.deleteEntry(entry.id) },
            onCopyScrubbedSummary = { msg -> viewModel.messenger.show(msg) },
            onDismiss = { errorLog.selectEntry(null) }
        )
    }

    if (showExportSheet) {
        val previewText = remember(exportFormat, exportScope, allLogs, filteredLogs) {
            errorLog.buildExportContent(exportFormat, exportScope)
        }
        val cleanOk = remember(previewText) { LogPrivacyScrubber.isCleanForExport(previewText) }
        ErrorLogExportPreviewSheet(
            format = exportFormat,
            exportScope = exportScope,
            filteredCount = filteredLogs.size,
            totalCount = allLogs.size,
            previewText = previewText,
            isCleanPayload = cleanOk,
            onSelectFormat = { exportFormat = it },
            onSelectScope = { exportScope = it },
            onSaveToDevice = {
                pendingSaveContent = previewText
                val fileName = "sim-service-error-log-${System.currentTimeMillis()}.${exportFormat.extension}"
                if (exportFormat == ErrorLogExportFormat.JSON) {
                    createJsonLauncher.launch(fileName)
                } else {
                    createTxtLauncher.launch(fileName)
                }
            },
            onShareSecurely = {
                errorLog.prepareShareExport(exportFormat, exportScope) { uri, mime ->
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = mime
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_SUBJECT, "SIM Service Scrubbed Error Log")
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching {
                        context.startActivity(Intent.createChooser(shareIntent, "Share scrubbed error log"))
                    }.onFailure { err ->
                        viewModel.reportError(
                            title = "Share Unavailable",
                            message = err.message ?: "No compatible app available to share this log.",
                            category = ErrorCategory.GENERAL,
                            throwable = err
                        )
                    }
                }
            },
            onDismiss = { showExportSheet = false }
        )
    }

    if (showClearDialog) {
        ClearErrorLogsDialog(
            resolvedCount = summary.resolvedCount,
            totalCount = summary.totalCount,
            onClearResolved = {
                showClearDialog = false
                errorLog.clearResolved()
            },
            onClearAll = {
                showClearDialog = false
                errorLog.clearAll()
            },
            onDismiss = { showClearDialog = false }
        )
    }

    if (showRetentionDialog) {
        ErrorLogRetentionDialog(
            retentionLimit = retentionLimit,
            dedupWindowMinutes = dedupWindowMinutes,
            onSelectRetentionLimit = errorLog::setRetentionLimit,
            onSelectDedupMinutes = errorLog::setDedupWindowMinutes,
            onDismiss = { showRetentionDialog = false }
        )
    }
}
