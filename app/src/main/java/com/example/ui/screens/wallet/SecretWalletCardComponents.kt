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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WifiPassword
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.SecretWalletEntry
import com.example.data.model.WalletCategory
import com.example.security.TotpCodeState
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics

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
                            contentDescription = stringResource(R.string.wallet_health_attention_cd),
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
                            contentDescription = stringResource(R.string.wallet_quick_copy_2fa_cd),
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
                    contentDescription = stringResource(R.string.wallet_favorite_cd),
                    tint = if (entry.isFavorite) VColor.Warning else VColor.TextTertiary
                )
            }
        }
    }
}

@Composable
internal fun SecretFieldRow(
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
                        contentDescription = stringResource(if (revealed) R.string.wallet_hide_cd else R.string.wallet_reveal_cd),
                        tint = VColor.TextSecondary
                    )
                }
            }
            IconButton(onClick = onCopy, modifier = Modifier.size(Dimens.Touch)) {
                Icon(Icons.Filled.ContentCopy, contentDescription = stringResource(R.string.wallet_copy_fmt_cd, label), tint = VColor.AccentB)
            }
        }
    }
}

internal fun walletCategoryIcon(category: WalletCategory): ImageVector = when (category) {
    WalletCategory.LOGIN -> Icons.Filled.Key
    WalletCategory.CARD -> Icons.Filled.CreditCard
    WalletCategory.WIFI -> Icons.Filled.WifiPassword
    WalletCategory.SECRET_NOTE -> Icons.Filled.Shield
}
