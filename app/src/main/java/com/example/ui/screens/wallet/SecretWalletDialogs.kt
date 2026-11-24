package com.example.ui.screens.wallet

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WifiPassword
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DiagLog
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.WalletCategory
import com.example.security.OtpMigrationParser
import com.example.security.PasswordStrength
import com.example.security.QrCodeDecoder
import com.example.security.SecretWalletCrypto
import com.example.security.TotpCodeState
import com.example.security.TotpConfig
import com.example.security.TotpGenerator
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun WalletEntryCard(
    entry: SecretWalletEntry,
    isSelected: Boolean,
    isFlagged: Boolean,
    totpState: TotpCodeState? = null,
    onQuickCopyTotp: ((String) -> Unit)? = null,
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
        border = BorderStroke(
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
                Icon(walletCategoryIcon(category), contentDescription = category.label, tint = accent)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = VColor.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (isFlagged) {
                        Icon(
                            Icons.Filled.WarningAmber,
                            contentDescription = "Password health attention",
                            tint = VColor.Warning,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    entry.usernameOrHint.ifBlank { category.label },
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (totpState != null && onQuickCopyTotp != null) {
                Surface(
                    color = VColor.AccentSolid.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            Haptics.tick()
                            onQuickCopyTotp(totpState.code)
                        }
                        .testTag("wallet_quick_totp_${entry.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = totpState.formattedCode,
                            fontFamily = LocalMonoFontFamily.current,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (totpState.remainingSeconds <= 5) VColor.Danger else VColor.AccentB
                        )
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Quick Copy 2FA",
                            tint = VColor.AccentSolid,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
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
internal fun WalletDetailPane(
    entry: SecretWalletEntry,
    nowMillis: Long,
    isDecoy: Boolean,
    onCopy: (label: String, value: String, isSensitive: Boolean) -> Unit,
    onOpenInBrowser: (url: String, title: String, username: String, password: String) -> Unit,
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
    var revealPrimary by remember(entry.id) { mutableStateOf(false) }
    var revealSecondary by remember(entry.id) { mutableStateOf(false) }
    val monoFont = LocalMonoFontFamily.current

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (unsealFailed) {
            Surface(
                color = VColor.Danger.copy(alpha = 0.14f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VColor.Danger.copy(alpha = 0.45f)),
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
                Icon(walletCategoryIcon(category), contentDescription = null, tint = VColor.AccentB)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(entry.title, style = MaterialTheme.typography.titleLarge, color = VColor.TextPrimary)
                Text(category.label, style = MaterialTheme.typography.labelSmall, color = VColor.AccentB)
            }
            if (!isDecoy) {
                IconButton(onClick = onEdit, modifier = Modifier.size(Dimens.Touch)) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = VColor.TextPrimary)
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(Dimens.Touch)) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = VColor.Danger)
                }
            }
        }

        HorizontalDivider(color = VColor.Outline)

        if (payload.totpSecret.isNotBlank()) {
            val totpConfig = remember(payload.totpSecret) {
                TotpGenerator.parseInput(payload.totpSecret)
            }
            Surface(
                color = VColor.Surface2,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                if (totpConfig == null) {
                    Text(
                        text = "2FA Secret format invalid. Edit and verify your Base32 key.",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.Danger,
                        modifier = Modifier.padding(12.dp)
                    )
                } else {
                    val totpState = TotpGenerator.generate(totpConfig, nowMillis)
                    if (totpState == null) {
                        Text(
                            text = "2FA Secret format invalid. Edit and verify your Base32 key.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.Danger,
                            modifier = Modifier.padding(12.dp)
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "2FA Authenticator Code",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VColor.AccentSolid,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = totpState.formattedCode,
                                        fontFamily = monoFont,
                                        fontSize = 26.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = VColor.TextPrimary
                                    )
                                }
                                Text(
                                    text = "${totpState.remainingSeconds}s",
                                    fontFamily = monoFont,
                                    fontWeight = FontWeight.Bold,
                                    color = if (totpState.remainingSeconds <= 5) VColor.Danger else VColor.AccentB
                                )
                                Spacer(Modifier.width(8.dp))
                                IconButton(
                                    onClick = { onCopy("2FA Code", totpState.code, true) },
                                    modifier = Modifier.size(Dimens.Touch)
                                ) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy 2FA code", tint = VColor.AccentB)
                                }
                            }
                            LinearProgressIndicator(
                                progress = { totpState.progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp)),
                                color = if (totpState.remainingSeconds <= 5) VColor.Danger else VColor.AccentSolid,
                                trackColor = VColor.Surface3
                            )
                        }
                    }
                }
            }
        }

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
                onCopy = { onCopy("identifier", entry.usernameOrHint, false) }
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
                onCopy = { onCopy("secret", payload.primarySecret, true) }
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
                onCopy = { onCopy("PIN/CVV", payload.secondarySecret, true) }
            )
        }

        if (payload.expiryOrMeta.isNotBlank()) {
            SecretFieldRow(
                label = if (category == WalletCategory.CARD) "Expiry Date" else "Security / Extra",
                value = payload.expiryOrMeta,
                revealed = true,
                monoFont = monoFont,
                onToggleReveal = null,
                onCopy = { onCopy("details", payload.expiryOrMeta, false) }
            )
        }

        if (payload.websiteOrIssuer.isNotBlank()) {
            SecretFieldRow(
                label = if (category == WalletCategory.CARD) "Issuer / Bank" else "Website / Host",
                value = payload.websiteOrIssuer,
                revealed = true,
                monoFont = monoFont,
                onToggleReveal = null,
                onCopy = { onCopy("host", payload.websiteOrIssuer, false) }
            )

            if (category == WalletCategory.LOGIN && !isDecoy) {
                Button(
                    onClick = {
                        onOpenInBrowser(
                            payload.websiteOrIssuer,
                            entry.title,
                            entry.usernameOrHint,
                            payload.primarySecret
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.Touch)
                        .testTag("wallet_open_browser_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open & Fill in Private Browser", color = Color.White)
                }
            }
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
internal fun WalletEditorDialog(
    initialEntry: SecretWalletEntry?,
    onScanQrWithCamera: () -> Unit,
    onDetectedMigrationBatch: ((List<TotpConfig>) -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (String, WalletCategory, String, SecretWalletPayload, Boolean) -> Unit
) {
    val initialPayload = remember(initialEntry) {
        runCatching { initialEntry?.unsealPayload() }
            .onFailure { DiagLog.e("SecretWallet", "Editor failed unsealing entry", it) }
            .getOrNull() ?: SecretWalletPayload()
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf(initialEntry?.title ?: "") }
    var category by remember { mutableStateOf(WalletCategory.fromId(initialEntry?.category)) }
    var username by remember { mutableStateOf(initialEntry?.usernameOrHint ?: "") }
    var primarySecret by remember { mutableStateOf(initialPayload.primarySecret) }
    var secondarySecret by remember { mutableStateOf(initialPayload.secondarySecret) }
    var totpSecret by remember { mutableStateOf(initialPayload.totpSecret) }
    var expiryMeta by remember { mutableStateOf(initialPayload.expiryOrMeta) }
    var websiteIssuer by remember { mutableStateOf(initialPayload.websiteOrIssuer) }
    var notes by remember { mutableStateOf(initialPayload.notes) }
    var isFav by remember { mutableStateOf(initialEntry?.isFavorite ?: false) }
    var qrFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    val qrPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decodedRaw = withContext(Dispatchers.IO) {
                    runCatching {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                        var sample = 1
                        while (bounds.outWidth / sample > 1024 || bounds.outHeight / sample > 1024) sample *= 2
                        val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
                            ?: return@runCatching null
                        val decoded = QrCodeDecoder.decodeBitmap(bmp)
                        bmp.recycle()
                        decoded
                    }.getOrNull()
                }
                if (decodedRaw != null && OtpMigrationParser.isMigrationUri(decodedRaw)) {
                    val batch = OtpMigrationParser.parseUri(decodedRaw)
                    if (batch.isNotEmpty() && onDetectedMigrationBatch != null) {
                        onDetectedMigrationBatch(batch)
                    } else if (batch.isNotEmpty()) {
                        val first = batch.first()
                        totpSecret = first.toOtpAuthUri()
                        if (title.isBlank()) title = first.issuer.ifBlank { first.accountLabel }
                        if (username.isBlank()) username = first.accountLabel
                        if (websiteIssuer.isBlank()) websiteIssuer = first.issuer
                        qrFeedback = true to "Imported first account from migration QR"
                    } else {
                        qrFeedback = false to "Migration QR contained no readable TOTP tokens"
                    }
                } else {
                    val cfg = decodedRaw?.let { TotpGenerator.parseInput(it) }
                    if (decodedRaw != null && cfg != null) {
                        totpSecret = decodedRaw
                        if (title.isBlank()) title = cfg.issuer.ifBlank { cfg.accountLabel }
                        if (username.isBlank() && cfg.accountLabel.isNotBlank()) username = cfg.accountLabel
                        if (websiteIssuer.isBlank() && cfg.issuer.isNotBlank()) websiteIssuer = cfg.issuer
                        qrFeedback = true to "2FA QR imported (${cfg.issuer.ifBlank { "TOTP" }})"
                    } else {
                        qrFeedback = false to "No readable 2FA QR code found in image"
                    }
                }
            }
        }
    }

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
                    value = totpSecret,
                    onValueChange = { totpSecret = it; qrFeedback = null },
                    label = { Text("2FA Secret Key or otpauth:// (optional)") },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                qrPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .size(Dimens.Touch)
                                .testTag("wallet_import_qr_button")
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = "Import 2FA QR Image", tint = VColor.AccentSolid)
                        }
                    },
                    supportingText = qrFeedback?.let { (ok, msg) ->
                        { Text(msg, color = if (ok) VColor.AccentSolid else VColor.Danger) }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("wallet_editor_totp")
                )
                if (initialEntry == null) {
                    OutlinedButton(
                        onClick = onScanQrWithCamera,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.Touch)
                            .testTag("wallet_editor_camera_qr_button")
                    ) {
                        Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Scan 2FA QR with Live Camera", color = VColor.AccentB)
                    }
                }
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
                        SecretWalletPayload(
                            primarySecret = primarySecret,
                            secondarySecret = secondarySecret,
                            expiryOrMeta = expiryMeta,
                            websiteOrIssuer = websiteIssuer,
                            notes = notes,
                            totpSecret = totpSecret.trim()
                        ),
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

internal fun walletCategoryIcon(category: WalletCategory): ImageVector = when (category) {
    WalletCategory.LOGIN -> Icons.Filled.Key
    WalletCategory.CARD -> Icons.Filled.CreditCard
    WalletCategory.WIFI -> Icons.Filled.WifiPassword
    WalletCategory.SECRET_NOTE -> Icons.Filled.Shield
}

@Composable
fun BatchTotpMigrationDialog(
    configs: List<TotpConfig>,
    onImportSelected: (List<TotpConfig>) -> Unit,
    onDismiss: () -> Unit
) {
    val selectedIndices = remember(configs) {
        mutableStateListOf<Int>().apply { addAll(configs.indices) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Filled.QrCodeScanner, contentDescription = null, tint = VColor.AccentSolid)
                Text("2FA Batch QR Migration (${configs.size})", color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Select the authenticator accounts decoded from the migration QR code to seal into Secret Wallet:",
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
                configs.forEachIndexed { idx, cfg ->
                    val checked = idx in selectedIndices
                    Surface(
                        color = VColor.Surface2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                Haptics.tick()
                                if (checked) selectedIndices.remove(idx) else selectedIndices.add(idx)
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isOn ->
                                    if (isOn) {
                                        if (idx !in selectedIndices) selectedIndices.add(idx)
                                    } else {
                                        selectedIndices.remove(idx)
                                    }
                                },
                                colors = CheckboxDefaults.colors(checkedColor = VColor.AccentSolid)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cfg.issuer.ifBlank { cfg.accountLabel }.ifBlank { "2FA Account" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VColor.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val detail = listOfNotNull(
                                    cfg.accountLabel.takeIf { it.isNotBlank() },
                                    "${cfg.digits}-digit ${cfg.algorithm}"
                                ).joinToString(" • ")
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VColor.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            val chosen = configs.filterIndexed { i, _ -> i in selectedIndices }
            Button(
                onClick = { onImportSelected(chosen) },
                enabled = chosen.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("confirm_batch_totp_import_button")
            ) {
                Text("Import ${chosen.size} Account(s)", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        }
    )
}

