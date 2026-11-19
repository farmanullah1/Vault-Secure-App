package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DiagLog
import com.example.data.health.ErrorCategory
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.WalletCategory
import com.example.security.PasswordStrength
import com.example.security.SecretWalletCrypto
import com.example.ui.components.VaultErrorBanner
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.WindowWidthSizeClass
import com.example.ui.theme.rememberWindowClass
import com.example.ui.util.Haptics
import com.example.viewmodel.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecretWalletScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val entries by viewModel.walletEntries.collectAsState()
    val isDecoy by viewModel.isDecoyActive.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()
    val windowClass = rememberWindowClass()
    val isExpanded = windowClass == WindowWidthSizeClass.Expanded

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<WalletCategory?>(null) }
    var selectedEntryId by remember { mutableStateOf<Long?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<SecretWalletEntry?>(null) }

    val filteredEntries = remember(entries, searchQuery, selectedCategory) {
        entries.filter { entry ->
            val catOk = selectedCategory == null || entry.category == selectedCategory?.id
            val qOk = searchQuery.isBlank() ||
                entry.title.contains(searchQuery, ignoreCase = true) ||
                entry.usernameOrHint.contains(searchQuery, ignoreCase = true)
            catOk && qOk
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

                // Search & Category filter row
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search passwords, cards, Wi-Fi...", color = VColor.TextTertiary) },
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
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${entries.size})") },
                        colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface1),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedCategory == null,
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
                                Icon(categoryIcon(cat), contentDescription = null, modifier = Modifier.size(16.dp))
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
                                "Store encrypted passwords, payment cards, Wi-Fi passphrases, and recovery keys offline with AES-256-GCM sealing.",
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
                    // Adaptive Split List-Detail layout for Tablets & Unfolded Foldables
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
                                    onClick = { selectedEntryId = entry.id },
                                    onToggleFavorite = { viewModel.toggleWalletFavorite(entry) }
                                )
                            }
                        }
                        Surface(
                            color = VColor.Surface1,
                            shape = RoundedCornerShape(20.dp),
                            border = androidx.compose.foundation.BorderStroke(Dimens.Border, VColor.Outline),
                            modifier = Modifier.weight(0.55f).fillMaxHeight()
                        ) {
                            if (selectedEntry != null) {
                                WalletDetailPane(
                                    entry = selectedEntry,
                                    onCopy = { label, value ->
                                        viewModel.messenger.show("Copied $label to clipboard")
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
                                onClick = { selectedEntryId = entry.id },
                                onToggleFavorite = { viewModel.toggleWalletFavorite(entry) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Compact detail modal bottom sheet
    if (!isExpanded && selectedEntryId != null) {
        val sheetEntry = entries.find { it.id == selectedEntryId }
        if (sheetEntry != null) {
            VaultModalBottomSheet(onDismissRequest = { selectedEntryId = null }) {
                WalletDetailPane(
                    entry = sheetEntry,
                    onCopy = { label, _ ->
                        viewModel.messenger.show("Copied $label to clipboard")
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

    if (showEditorSheet) {
        WalletEditorDialog(
            initialEntry = editingEntry,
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

@Composable
private fun WalletEntryCard(
    entry: SecretWalletEntry,
    isSelected: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val category = WalletCategory.fromId(entry.category)
    val accent = when (category) {
        WalletCategory.LOGIN -> VColor.AccentB
        WalletCategory.CARD -> VColor.Photos
        WalletCategory.WIFI -> VColor.Audio
        WalletCategory.SECRET_NOTE -> VColor.Videos
    }
    Surface(
        color = if (isSelected) VColor.Surface2 else VColor.Surface1,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(
            width = if (isSelected) 1.5.dp else Dimens.Border,
            color = if (isSelected) VColor.AccentB else VColor.Outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("wallet_card_${entry.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(categoryIcon(category), contentDescription = category.label, tint = accent)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    entry.usernameOrHint.ifBlank { category.label },
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier.size(Dimens.Touch)
            ) {
                Icon(
                    if (entry.isFavorite) Icons.Filled.Star else Icons.Filled.StarOutline,
                    contentDescription = "Favorite",
                    tint = if (entry.isFavorite) VColor.Warning else VColor.TextTertiary
                )
            }
        }
    }
}

@Composable
private fun WalletDetailPane(
    entry: SecretWalletEntry,
    onCopy: (String, String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unsealResult = remember(entry.encryptedPayload) {
        runCatching { entry.unsealPayload() }
            .onFailure { DiagLog.e("SecretWallet", "Failed unsealing wallet entry id=${entry.id}", it) }
    }
    val payload = unsealResult.getOrElse { SecretWalletPayload() }
    val unsealFailed = unsealResult.isFailure
    val category = WalletCategory.fromId(entry.category)
    val clipboard = LocalClipboardManager.current
    var revealPrimary by remember(entry.id) { mutableStateOf(false) }
    var revealSecondary by remember(entry.id) { mutableStateOf(false) }
    val monoFont = LocalMonoFontFamily.current

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (unsealFailed) {
            Surface(
                color = VColor.Danger.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, VColor.Danger.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "This credential could not be decrypted cleanly. Try editing or restoring from a backup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.Danger,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(VColor.AccentB.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(categoryIcon(category), contentDescription = null, tint = VColor.AccentB)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.titleLarge, color = VColor.TextPrimary)
                Text(category.label, style = MaterialTheme.typography.labelSmall, color = VColor.AccentB)
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = VColor.TextPrimary)
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = VColor.Danger)
            }
        }

        HorizontalDivider(color = VColor.Outline)

        if (entry.usernameOrHint.isNotBlank()) {
            SecretFieldRow(
                label = when (category) {
                    WalletCategory.LOGIN -> "Username / Email"
                    WalletCategory.CARD -> "Cardholder"
                    WalletCategory.WIFI -> "Network SSID"
                    WalletCategory.SECRET_NOTE -> "Account / Label"
                },
                value = entry.usernameOrHint,
                revealed = true,
                monoFont = monoFont,
                onToggleReveal = null,
                onCopy = {
                    clipboard.setText(AnnotatedString(entry.usernameOrHint))
                    onCopy("identifier", entry.usernameOrHint)
                }
            )
        }

        if (payload.primarySecret.isNotBlank()) {
            SecretFieldRow(
                label = when (category) {
                    WalletCategory.LOGIN -> "Password"
                    WalletCategory.CARD -> "Card / ID Number"
                    WalletCategory.WIFI -> "Passphrase"
                    WalletCategory.SECRET_NOTE -> "Recovery Key / Secret"
                },
                value = payload.primarySecret,
                revealed = revealPrimary,
                monoFont = monoFont,
                onToggleReveal = { revealPrimary = !revealPrimary },
                onCopy = {
                    clipboard.setText(AnnotatedString(payload.primarySecret))
                    onCopy("secret", payload.primarySecret)
                }
            )
            if (category == WalletCategory.LOGIN || category == WalletCategory.WIFI) {
                val strength = SecretWalletCrypto.evaluateStrength(payload.primarySecret)
                Text(
                    "Strength: ${strength.label}",
                    style = MaterialTheme.typography.labelSmall,
                    color = when (strength) {
                        PasswordStrength.ULTRA, PasswordStrength.STRONG -> VColor.Success
                        PasswordStrength.FAIR -> VColor.Warning
                        PasswordStrength.WEAK -> VColor.Danger
                    }
                )
            }
        }

        if (payload.secondarySecret.isNotBlank()) {
            SecretFieldRow(
                label = if (category == WalletCategory.CARD) "CVV / PIN" else "Secondary PIN / Code",
                value = payload.secondarySecret,
                revealed = revealSecondary,
                monoFont = monoFont,
                onToggleReveal = { revealSecondary = !revealSecondary },
                onCopy = {
                    clipboard.setText(AnnotatedString(payload.secondarySecret))
                    onCopy("PIN/CVV", payload.secondarySecret)
                }
            )
        }

        if (payload.expiryOrMeta.isNotBlank()) {
            SecretFieldRow(
                label = if (category == WalletCategory.CARD) "Expiry Date" else "Security / Extra",
                value = payload.expiryOrMeta,
                revealed = true,
                monoFont = monoFont,
                onToggleReveal = null,
                onCopy = {
                    clipboard.setText(AnnotatedString(payload.expiryOrMeta))
                    onCopy("details", payload.expiryOrMeta)
                }
            )
        }

        if (payload.websiteOrIssuer.isNotBlank()) {
            SecretFieldRow(
                label = if (category == WalletCategory.CARD) "Issuer / Bank" else "Website / Host",
                value = payload.websiteOrIssuer,
                revealed = true,
                monoFont = monoFont,
                onToggleReveal = null,
                onCopy = {
                    clipboard.setText(AnnotatedString(payload.websiteOrIssuer))
                    onCopy("host", payload.websiteOrIssuer)
                }
            )
        }

        if (payload.notes.isNotBlank()) {
            Surface(
                color = VColor.Surface2,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Notes", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text(payload.notes, style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                }
            }
        }
    }
}

@Composable
private fun SecretFieldRow(
    label: String,
    value: String,
    revealed: Boolean,
    monoFont: FontFamily,
    onToggleReveal: (() -> Unit)?,
    onCopy: () -> Unit
) {
    Surface(
        color = VColor.Surface2,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (revealed) value else "•".repeat(value.length.coerceIn(6, 16)),
                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = monoFont),
                    color = VColor.TextPrimary
                )
            }
            if (onToggleReveal != null) {
                IconButton(onClick = onToggleReveal, modifier = Modifier.size(Dimens.Touch)) {
                    Icon(
                        if (revealed) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        contentDescription = if (revealed) "Hide" else "Reveal",
                        tint = VColor.TextSecondary
                    )
                }
            }
            IconButton(onClick = onCopy, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy $label", tint = VColor.AccentB)
            }
        }
    }
}

@Composable
private fun WalletEditorDialog(
    initialEntry: SecretWalletEntry?,
    onDismiss: () -> Unit,
    onSave: (String, WalletCategory, String, SecretWalletPayload, Boolean) -> Unit
) {
    val initialPayload = remember(initialEntry) {
        runCatching { initialEntry?.unsealPayload() }
            .onFailure { DiagLog.e("SecretWallet", "Editor failed unsealing entry", it) }
            .getOrNull() ?: SecretWalletPayload()
    }
    var title by remember { mutableStateOf(initialEntry?.title ?: "") }
    var category by remember { mutableStateOf(WalletCategory.fromId(initialEntry?.category)) }
    var username by remember { mutableStateOf(initialEntry?.usernameOrHint ?: "") }
    var primarySecret by remember { mutableStateOf(initialPayload.primarySecret) }
    var secondarySecret by remember { mutableStateOf(initialPayload.secondarySecret) }
    var expiryMeta by remember { mutableStateOf(initialPayload.expiryOrMeta) }
    var websiteIssuer by remember { mutableStateOf(initialPayload.websiteOrIssuer) }
    var notes by remember { mutableStateOf(initialPayload.notes) }
    var isFav by remember { mutableStateOf(initialEntry?.isFavorite ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            Text(
                if (initialEntry == null) "Add Secret Entry" else "Edit Secret Entry",
                color = VColor.TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WalletCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = category == cat,
                                borderColor = VColor.Outline,
                                selectedBorderColor = VColor.AccentSolid
                            ),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (e.g., ProtonMail, Visa)") },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.fillMaxWidth().testTag("wallet_editor_title")
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username / SSID / Cardholder") },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = primarySecret,
                    onValueChange = { primarySecret = it },
                    label = { Text("Password / Card # / Recovery Phrase") },
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                primarySecret = SecretWalletCrypto.generatePassword(length = 18, includeSymbols = true)
                            },
                            modifier = Modifier
                                .size(Dimens.Touch)
                                .testTag("wallet_generate_password")
                        ) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = "Generate Strong Password", tint = VColor.AccentB)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = secondarySecret,
                    onValueChange = { secondarySecret = it },
                    label = { Text("CVV / PIN (optional)") },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = expiryMeta,
                        onValueChange = { expiryMeta = it },
                        label = { Text("Expiry / Type") },
                        singleLine = true,
                        colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = websiteIssuer,
                        onValueChange = { websiteIssuer = it },
                        label = { Text("URL / Issuer") },
                        singleLine = true,
                        colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Encrypted notes") },
                    minLines = 2,
                    maxLines = 4,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { isFav = !isFav }
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Mark as Favorite",
                        style = MaterialTheme.typography.bodyMedium,
                        color = VColor.TextPrimary
                    )
                    Switch(
                        checked = isFav,
                        onCheckedChange = { isFav = it },
                        colors = VaultThemeDefaults.switchColors()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title,
                        category,
                        username,
                        SecretWalletPayload(primarySecret, secondarySecret, expiryMeta, websiteIssuer, notes),
                        isFav
                    )
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = Color.White,
                    disabledContainerColor = VColor.Surface3,
                    disabledContentColor = VColor.TextTertiary
                ),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Seal & Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) { Text("Cancel", color = VColor.TextSecondary) }
        }
    )
}

private fun categoryIcon(category: WalletCategory): ImageVector = when (category) {
    WalletCategory.LOGIN -> Icons.Filled.Key
    WalletCategory.CARD -> Icons.Filled.CreditCard
    WalletCategory.WIFI -> Icons.Filled.WifiPassword
    WalletCategory.SECRET_NOTE -> Icons.Filled.Shield
}
