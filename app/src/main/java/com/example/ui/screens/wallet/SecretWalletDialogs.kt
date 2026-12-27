package com.example.ui.screens.wallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WifiPassword
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.security.PasswordStrength
import com.example.security.SecretWalletCrypto
import com.example.security.TotpCodeState
import com.example.security.TotpGenerator
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics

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
                val totpState = totpConfig?.let { TotpGenerator.generate(it, nowMillis) }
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
                    Text(androidx.compose.ui.res.stringResource(com.example.R.string.wallet_open_fill_browser), color = Color.White)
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
                    Text(androidx.compose.ui.res.stringResource(com.example.R.string.wallet_notes_label), style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text(payload.notes, style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                }
            }
        }
    }
}
