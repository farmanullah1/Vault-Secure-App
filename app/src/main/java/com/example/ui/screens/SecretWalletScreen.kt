package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.SecretWalletEntry
import com.example.data.model.WalletCategory
import com.example.security.SensitiveClipboardManager
import com.example.security.TotpConfig
import com.example.security.TotpGenerator
import com.example.security.WalletHealthAnalyzer
import com.example.ui.components.VaultErrorBanner
import com.example.ui.screens.wallet.BatchTotpMigrationDialog
import com.example.ui.screens.wallet.SecretWalletClipboardBanner
import com.example.ui.screens.wallet.SecretWalletEmptyState
import com.example.ui.screens.wallet.SecretWalletFilterHeader
import com.example.ui.screens.wallet.SecretWalletHealthBanner
import com.example.ui.screens.wallet.SecretWalletHealthSheet
import com.example.ui.screens.wallet.WalletDetailPane
import com.example.ui.screens.wallet.WalletEditorDialog
import com.example.ui.screens.wallet.WalletEntryCard
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.WindowWidthSizeClass
import com.example.ui.theme.onAccentSolid
import com.example.ui.theme.rememberWindowClass
import com.example.ui.util.Haptics
import com.example.viewmodel.CameraCaptureMode
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecretWalletScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val entries by viewModel.walletEntries.collectAsState()
    val isDecoy by viewModel.isDecoyActive.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()
    val clipboardCountdown by SensitiveClipboardManager.remainingClearSeconds.collectAsState()
    val windowClass = rememberWindowClass()
    val isExpanded = windowClass == WindowWidthSizeClass.Expanded

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<WalletCategory?>(null) }
    var filterNeedsAttention by remember { mutableStateOf(false) }
    var selectedEntryId by remember { mutableStateOf<Long?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<SecretWalletEntry?>(null) }
    var showHealthSheet by remember { mutableStateOf(false) }
    var batchMigrationConfigs by remember { mutableStateOf<List<TotpConfig>?>(null) }

    // 1-second ticker shared for live TOTP authenticator cards
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val healthReport = remember(entries) {
        WalletHealthAnalyzer.analyze(entries)
    }

    val totpConfigsByEntryId = remember(entries) {
        entries.mapNotNull { entry ->
            val rawTotp = runCatching { entry.unsealPayload().totpSecret }.getOrNull().orEmpty()
            val cfg = if (rawTotp.isNotBlank()) TotpGenerator.parseInput(rawTotp) else null
            if (cfg != null) entry.id to cfg else null
        }.toMap()
    }

    val filteredEntries = remember(entries, searchQuery, selectedCategory, filterNeedsAttention, healthReport) {
        entries.filter { entry ->
            val catOk = selectedCategory == null || entry.category == selectedCategory?.id
            val auditOk = !filterNeedsAttention || entry.id in healthReport.flaggedIds
            val qOk = searchQuery.isBlank() ||
                entry.title.contains(searchQuery, ignoreCase = true) ||
                entry.usernameOrHint.contains(searchQuery, ignoreCase = true)
            catOk && auditOk && qOk
        }
    }

    val selectedEntry = remember(filteredEntries, selectedEntryId) {
        filteredEntries.find { it.id == selectedEntryId } ?: if (isExpanded) filteredEntries.firstOrNull() else null
    }

    VaultAmbientBackground(tintColor = VColor.AccentA, modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = VColor.Bg.copy(alpha = 0.94f)),
                        navigationIcon = {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(Dimens.Touch)
                                    .testTag("wallet_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = VColor.TextPrimary)
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    androidx.compose.ui.res.stringResource(com.example.R.string.secret_wallet_title),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = VColor.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${entries.size} AES-256 sealed item(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VColor.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        actions = {
                            if (!isDecoy) {
                                IconButton(
                                    onClick = {
                                        Haptics.tap()
                                        viewModel.navigateTo(Screen.PrivateCamera(CameraCaptureMode.QR_2FA))
                                    },
                                    modifier = Modifier
                                        .size(Dimens.Touch)
                                        .testTag("wallet_qr_scan_button")
                                ) {
                                    Icon(Icons.Filled.QrCodeScanner, contentDescription = "Scan 2FA QR", tint = VColor.AccentB)
                                }
                                IconButton(
                                    onClick = {
                                        Haptics.tap()
                                        showHealthSheet = true
                                    },
                                    modifier = Modifier
                                        .size(Dimens.Touch)
                                        .testTag("wallet_health_button")
                                ) {
                                    Icon(
                                        Icons.Filled.HealthAndSafety,
                                        contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.wallet_health_check),
                                        tint = if (healthReport.issueCount > 0) VColor.Warning else VColor.AccentSolid
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        Haptics.tap()
                                        editingEntry = null
                                        showEditorSheet = true
                                    },
                                    modifier = Modifier
                                        .size(Dimens.Touch)
                                        .testTag("wallet_add_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.secret_wallet_add), tint = VColor.AccentB)
                                }
                            }
                        }
                    )
                    HorizontalDivider(color = VColor.Outline.copy(alpha = 0.6f), thickness = 0.5.dp)
                }
            },
            floatingActionButton = {
                if (!isDecoy) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            Haptics.tap()
                            editingEntry = null
                            showEditorSheet = true
                        },
                        containerColor = VColor.AccentSolid,
                        contentColor = onAccentSolid(),
                        modifier = Modifier.testTag("wallet_fab")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(androidx.compose.ui.res.stringResource(com.example.R.string.secret_wallet_add))
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                VaultErrorBanner(
                    error = errorBanner,
                    onRetry = { viewModel.retryLastError() },
                    onDismiss = { viewModel.dismissError() }
                )

                // Live Auto-Clear Clipboard Countdown Bar
                if (clipboardCountdown > 0) {
                    SecretWalletClipboardBanner(
                        clipboardCountdown = clipboardCountdown,
                        onClearNow = { SensitiveClipboardManager.clearNow(context) }
                    )
                }

                // Password Health Audit Pill (opens Health Dashboard sheet on tap)
                if (healthReport.issueCount > 0) {
                    SecretWalletHealthBanner(
                        healthReport = healthReport,
                        filterNeedsAttention = filterNeedsAttention,
                        onToggleFilterNeedsAttention = { filterNeedsAttention = !filterNeedsAttention },
                        onOpenAuditSheet = { showHealthSheet = true }
                    )
                }

                // Search & Category filter row
                SecretWalletFilterHeader(
                    searchQuery = searchQuery,
                    entries = entries,
                    selectedCategory = selectedCategory,
                    filterNeedsAttention = filterNeedsAttention,
                    onSearchQueryChange = { searchQuery = it },
                    onSelectAll = {
                        selectedCategory = null
                        filterNeedsAttention = false
                    },
                    onToggleCategory = { cat ->
                        selectedCategory = if (selectedCategory == cat) null else cat
                    }
                )

                if (filteredEntries.isEmpty()) {
                    SecretWalletEmptyState(
                        hasAnyEntries = entries.isNotEmpty(),
                        isDecoy = isDecoy,
                        onAddFirstCredential = {
                            editingEntry = null
                            showEditorSheet = true
                        }
                    )
                } else if (isExpanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        LazyColumn(
                            modifier = Modifier.weight(0.45f).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 84.dp)
                        ) {
                            items(filteredEntries, key = { it.id }) { entry ->
                                val totpState = totpConfigsByEntryId[entry.id]?.let { TotpGenerator.generate(it, nowMillis) }
                                WalletEntryCard(
                                    entry = entry,
                                    isSelected = selectedEntry?.id == entry.id,
                                    isFlagged = entry.id in healthReport.flaggedIds,
                                    totpState = totpState,
                                    onQuickCopyTotp = { code ->
                                        viewModel.copySensitive("${entry.title} 2FA Code", code)
                                    },
                                    onClick = { selectedEntryId = entry.id },
                                    onToggleFavorite = { viewModel.toggleWalletFavorite(entry) }
                                )
                            }
                        }
                        Surface(
                            color = VColor.Surface1,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(Dimens.Border, VColor.Outline),
                            modifier = Modifier.weight(0.55f).fillMaxHeight()
                        ) {
                            if (selectedEntry != null) {
                                WalletDetailPane(
                                    entry = selectedEntry,
                                    nowMillis = nowMillis,
                                    isDecoy = isDecoy,
                                    onCopy = { label, value, _ ->
                                        viewModel.copySensitive(label, value)
                                    },
                                    onOpenInBrowser = { url, title, user, pass ->
                                        viewModel.openUrlInPrivateBrowser(
                                            url,
                                            VaultViewModel.BrowserCredentialFill(title, user, pass, url)
                                        )
                                    },
                                    onEdit = {
                                        editingEntry = selectedEntry
                                        showEditorSheet = true
                                    },
                                    onDelete = {
                                        viewModel.deleteWalletEntry(selectedEntry)
                                        selectedEntryId = null
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(20.dp)
                                        .verticalScroll(rememberScrollState())
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredEntries, key = { it.id }) { entry ->
                            val totpState = totpConfigsByEntryId[entry.id]?.let { TotpGenerator.generate(it, nowMillis) }
                            WalletEntryCard(
                                entry = entry,
                                isSelected = false,
                                isFlagged = entry.id in healthReport.flaggedIds,
                                totpState = totpState,
                                onQuickCopyTotp = { code ->
                                    viewModel.copySensitive("${entry.title} 2FA Code", code)
                                },
                                onClick = { selectedEntryId = entry.id },
                                onToggleFavorite = { viewModel.toggleWalletFavorite(entry) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (!isExpanded && selectedEntryId != null) {
        val sheetEntry = entries.find { it.id == selectedEntryId }
        if (sheetEntry != null) {
            VaultModalBottomSheet(onDismissRequest = { selectedEntryId = null }) {
                WalletDetailPane(
                    entry = sheetEntry,
                    nowMillis = nowMillis,
                    isDecoy = isDecoy,
                    onCopy = { label, value, _ ->
                        viewModel.copySensitive(label, value)
                    },
                    onOpenInBrowser = { url, title, user, pass ->
                        selectedEntryId = null
                        viewModel.openUrlInPrivateBrowser(
                            url,
                            VaultViewModel.BrowserCredentialFill(title, user, pass, url)
                        )
                    },
                    onEdit = {
                        editingEntry = sheetEntry
                        selectedEntryId = null
                        showEditorSheet = true
                    },
                    onDelete = {
                        viewModel.deleteWalletEntry(sheetEntry)
                        selectedEntryId = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                        .verticalScroll(rememberScrollState())
                )
            }
        }
    }

    if (showHealthSheet) {
        SecretWalletHealthSheet(
            report = healthReport,
            isDecoy = isDecoy,
            onRotatePassword = { entry, newSecret ->
                viewModel.rotateWalletPassword(entry, newSecret)
            },
            onEditEntry = { entry ->
                showHealthSheet = false
                editingEntry = entry
                showEditorSheet = true
            },
            onDismiss = { showHealthSheet = false }
        )
    }

    if (showEditorSheet) {
        WalletEditorDialog(
            initialEntry = editingEntry,
            onScanQrWithCamera = {
                showEditorSheet = false
                viewModel.navigateTo(Screen.PrivateCamera(CameraCaptureMode.QR_2FA))
            },
            onDetectedMigrationBatch = { configs ->
                showEditorSheet = false
                batchMigrationConfigs = configs
            },
            onDismiss = { showEditorSheet = false },
            onSave = { title, cat, hint, payload, fav ->
                viewModel.saveWalletEntry(
                    id = editingEntry?.id ?: 0L,
                    title = title,
                    category = cat,
                    usernameOrHint = hint,
                    payload = payload,
                    isFavorite = fav
                )
                showEditorSheet = false
            }
        )
    }

    batchMigrationConfigs?.let { configs ->
        BatchTotpMigrationDialog(
            configs = configs,
            onImportSelected = { chosen ->
                batchMigrationConfigs = null
                viewModel.saveBatchTotpEntries(chosen)
            },
            onDismiss = { batchMigrationConfigs = null }
        )
    }
}
