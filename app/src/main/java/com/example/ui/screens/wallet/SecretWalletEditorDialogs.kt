package com.example.ui.screens.wallet

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DiagLog
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.WalletCategory
import com.example.security.OtpMigrationParser
import com.example.security.QrCodeDecoder
import com.example.security.SecretWalletCrypto
import com.example.security.TotpConfig
import com.example.security.TotpGenerator
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
                    label = { Text(stringResource(R.string.wallet_field_title)) },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.fillMaxWidth().testTag("wallet_editor_title")
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text(stringResource(R.string.wallet_field_username)) },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = primarySecret,
                    onValueChange = { primarySecret = it },
                    label = { Text(stringResource(R.string.wallet_field_secret)) },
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
                            Icon(Icons.Filled.AutoAwesome, contentDescription = stringResource(R.string.wallet_generate_pw_cd), tint = VColor.AccentB)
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
                            Icon(Icons.Filled.PhotoLibrary, contentDescription = stringResource(R.string.wallet_import_qr_cd), tint = VColor.AccentSolid)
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
                        Text(stringResource(R.string.wallet_scan_qr_live), color = VColor.AccentB)
                    }
                }
                OutlinedTextField(
                    value = secondarySecret,
                    onValueChange = { secondarySecret = it },
                    label = { Text(stringResource(R.string.wallet_field_cvv)) },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = expiryMeta,
                        onValueChange = { expiryMeta = it },
                        label = { Text(stringResource(R.string.wallet_field_expiry)) },
                        singleLine = true,
                        colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = websiteIssuer,
                        onValueChange = { websiteIssuer = it },
                        label = { Text(stringResource(R.string.wallet_field_issuer)) },
                        singleLine = true,
                        colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(stringResource(R.string.wallet_field_notes)) },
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
                    contentColor = onAccentSolid(),
                    disabledContainerColor = VColor.Surface3,
                    disabledContentColor = VColor.TextTertiary
                ),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.wallet_seal_save))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) { Text(stringResource(R.string.cancel), color = VColor.TextSecondary) }
        }
    )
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
                                colors = VaultThemeDefaults.checkboxColors()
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
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                modifier = Modifier.heightIn(min = Dimens.Touch).testTag("confirm_batch_totp_import_button")
            ) {
                Text("Import ${chosen.size} Account(s)", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        }
    )
}
