package com.example.ui.screens.wallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.SecretWalletEntry
import com.example.data.model.WalletCategory
import com.example.security.WalletHealthReport
import com.example.ui.theme.Dimens
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults

@Composable
internal fun SecretWalletClipboardBanner(
    clipboardCountdown: Int,
    onClearNow: () -> Unit
) {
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
                onClick = onClearNow,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.wallet_clear_now), color = VColor.AccentSolid, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun SecretWalletHealthBanner(
    healthReport: WalletHealthReport,
    filterNeedsAttention: Boolean,
    onToggleFilterNeedsAttention: () -> Unit,
    onOpenAuditSheet: () -> Unit
) {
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
            .clickable(onClick = onOpenAuditSheet)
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
                        onClick = onToggleFilterNeedsAttention,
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
                    onClick = onOpenAuditSheet,
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(stringResource(R.string.wallet_audit), color = VColor.AccentB, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
internal fun SecretWalletFilterHeader(
    searchQuery: String,
    entries: List<SecretWalletEntry>,
    selectedCategory: WalletCategory?,
    filterNeedsAttention: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSelectAll: () -> Unit,
    onToggleCategory: (WalletCategory) -> Unit
) {
    OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = { Text(stringResource(R.string.wallet_search_hint), color = VColor.TextTertiary) },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = VColor.TextSecondary) },
        trailingIcon = {
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = { onSearchQueryChange("") },
                    modifier = Modifier.size(Dimens.Touch)
                ) {
                    Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.wallet_clear_now), tint = VColor.TextSecondary)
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
            onClick = onSelectAll,
            label = { Text(stringResource(R.string.wallet_all_count_fmt, entries.size)) },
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
                onClick = { onToggleCategory(cat) },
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
}

@Composable
internal fun SecretWalletEmptyState(
    hasAnyEntries: Boolean,
    isDecoy: Boolean,
    onAddFirstCredential: () -> Unit
) {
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
            com.example.ui.components.VaultArtworkImage(
                resId = R.drawable.img_empty_wallet_minimal_1798633858200,
                contentDescription = stringResource(R.string.wallet_empty_cd),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(164.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(0.75.dp, VColor.Outline.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
            )
            Spacer(Modifier.height(16.dp))
            Text(
                if (!hasAnyEntries) "Your Secret Wallet is empty" else "No matching credentials",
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
            if (!isDecoy && !hasAnyEntries) {
                Spacer(Modifier.height(18.dp))
                PrimaryButton(
                    text = "Add First Credential",
                    onClick = onAddFirstCredential
                )
            }
        }
    }
}
