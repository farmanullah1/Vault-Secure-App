package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SecretWalletEntry
import com.example.data.model.WalletCategory
import com.example.security.SensitiveClipboardManager
import com.example.security.WalletHealthAnalyzer
import com.example.ui.components.VaultErrorBanner
import com.example.ui.screens.wallet.SecretWalletHealthSheet
import com.example.ui.screens.wallet.WalletDetailPane
import com.example.ui.screens.wallet.WalletEditorDialog
import com.example.ui.screens.wallet.WalletEntryCard
import com.example.ui.screens.wallet.walletCategoryIcon
import com.example.ui.theme.Dimens
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.WindowWidthSizeClass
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
                                    "Secret Wallet",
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
                                        contentDescription = "Password Health",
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
                                    Icon(Icons.Filled.Add, contentDescription = "New Secret", tint = VColor.AccentB)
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
                        contentColor = Color.White,
                        modifier = Modifier.testTag("wallet_fab")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Add Secret")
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
                    Surface(
                        color = VColor.AccentContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .testTag("wallet_clipboard_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Timer, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Clipboard auto-clears in ${clipboardCountdown}s",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VColor.TextPrimary
                                )
                            }
                            TextButton(
                                onClick = { SensitiveClipboardManager.clearNow(context) },
                                modifier = Modifier.heightIn(min = Dimens.Touch)
                            ) {
                                Text("Clear Now", color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Password Health Audit Pill (opens Health Dashboard sheet on tap)
                if (healthReport.issueCount > 0) {
                    Surface(
                        color = if (filterNeedsAttention) VColor.Warning.copy(alpha = 0.20f) else VColor.Surface1,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            1.dp,
                            if (filterNeedsAttention) VColor.Warning else VColor.Warning.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showHealthSheet = true }
                            .testTag("wallet_health_audit_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.HealthAndSafety, contentDescription = null, tint = VColor.Warning, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Health ${healthReport.scorePercent}% • ${healthReport.weakIds.size} weak • ${healthReport.reusedIds.size} reused",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VColor.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (healthReport.flaggedIds.isNotEmpty()) {
                                    TextButton(
                                        onClick = { filterNeedsAttention = !filterNeedsAttention },
                                        modifier = Modifier.heightIn(min = Dimens.Touch)
                                    ) {
                                        Text(
                                            text = if (filterNeedsAttention) "All" else "Filter",
                                            color = VColor.Warning,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = { showHealthSheet = true },
                                    modifier = Modifier.heightIn(min = Dimens.Touch)
                                ) {
                                    Text("Audit", color = VColor.AccentB, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Search & Category filter row
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search passwords, 2FA, cards, Wi-Fi...", color = VColor.TextTertiary) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = VColor.TextSecondary) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(Dimens.Touch)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear", tint = VColor.TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface1),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("wallet_search_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null && !filterNeedsAttention,
                        onClick = {
                            selectedCategory = null
                            filterNeedsAttention = false
                        },
                        label = { Text("All (${entries.size})") },
                        colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface1),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedCategory == null && !filterNeedsAttention,
                            borderColor = VColor.Outline,
                            selectedBorderColor = VColor.AccentSolid
                        ),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    )
                    WalletCategory.entries.forEach { cat ->
                        val count = entries.count { it.category == cat.id }
                        val isSelected = selectedCategory == cat
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = if (isSelected) null else cat },
                            label = { Text("${cat.label} ($count)") },
                            leadingIcon = {
                                Icon(walletCategoryIcon(cat), contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface1),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = VColor.Outline,
                                selectedBorderColor = VColor.AccentSolid
                            ),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                }

                if (filteredEntries.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.widthIn(max = 420.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_wallet),
                                contentDescription = "Empty Secret Wallet",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(180.dp)
                                    .clip(RoundedCornerShape(24.dp))
                                    .border(Dimens.Border, VColor.Outline, RoundedCornerShape(24.dp))
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                if (entries.isEmpty()) "Your Secret Wallet is empty" else "No matching credentials",
                                style = MaterialTheme.typography.titleMedium,
                                color = VColor.TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Store encrypted passwords, 2FA authenticator codes, payment cards, and Wi-Fi keys offline with AES-256-GCM sealing.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VColor.TextSecondary
                            )
                            if (!isDecoy && entries.isEmpty()) {
                                Spacer(Modifier.height(18.dp))
                                PrimaryButton(
                                    text = "Add First Credential",
                                    onClick = {
                                        editingEntry = null
                                        showEditorSheet = true
                                    }
                                )
                            }
                        }
                    }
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
                                WalletEntryCard(
                                    entry = entry,
                                    isSelected = selectedEntry?.id == entry.id,
                                    isFlagged = entry.id in healthReport.flaggedIds,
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
                                        .fillMaxSize()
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
                            WalletEntryCard(
                                entry = entry,
                                isSelected = false,
                                isFlagged = entry.id in healthReport.flaggedIds,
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
}
