package com.example.ui.screens.wallet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SecretWalletEntry
import com.example.security.SecretWalletCrypto
import com.example.security.WalletHealthReport
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecretWalletHealthSheet(
    report: WalletHealthReport,
    isDecoy: Boolean,
    onRotatePassword: (entry: SecretWalletEntry, newSecret: String) -> Unit,
    onEditEntry: (SecretWalletEntry) -> Unit,
    onDismiss: () -> Unit
) {
    val mono = LocalMonoFontFamily.current
    val scoreColor = when {
        report.scorePercent >= 85 -> VColor.Success
        report.scorePercent >= 60 -> VColor.Warning
        else -> VColor.Danger
    }

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp)
                .padding(bottom = 24.dp)
                .testTag("wallet_health_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(
                        progress = { (report.scorePercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.size(60.dp),
                        color = scoreColor,
                        trackColor = VColor.Surface3,
                        strokeWidth = 6.dp
                    )
                    Text(
                        text = "${report.scorePercent}",
                        fontFamily = mono,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = scoreColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Password Health Dashboard",
                        style = MaterialTheme.typography.titleLarge,
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${report.totalChecked} credential(s) audited • ${report.weakEntries.size} weak • ${report.reusedClusters.size} reused • ${report.missingTotpLogins.size} no 2FA",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
            }

            if (report.issueCount == 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VColor.Success.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, VColor.Success.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VColor.Success)
                        Text(
                            text = "All audited credentials use strong, unique secrets and 2FA protection.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VColor.TextPrimary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    if (report.weakEntries.isNotEmpty()) {
                        item {
                            Text(
                                text = "WEAK PASSWORDS (${report.weakEntries.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.Danger,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(report.weakEntries, key = { "weak_${it.id}" }) { entry ->
                            HealthActionCard(
                                title = entry.title,
                                subtitle = entry.usernameOrHint.ifBlank { "Short or predictable password" },
                                badgeColor = VColor.Danger,
                                actionLabel = "Generate & Rotate",
                                icon = Icons.Default.AutoFixHigh,
                                enabled = !isDecoy,
                                onAction = {
                                    val fresh = SecretWalletCrypto.generatePassword(length = 18, includeSymbols = true)
                                    onRotatePassword(entry, fresh)
                                },
                                onInspect = { onEditEntry(entry) }
                            )
                        }
                    }

                    if (report.reusedClusters.isNotEmpty()) {
                        item {
                            Text(
                                text = "REUSED PASSWORD CLUSTERS (${report.reusedClusters.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.Warning,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(report.reusedClusters, key = { it.fingerprintHash }) { cluster ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = VColor.Surface2,
                                border = BorderStroke(1.dp, VColor.Warning.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.WarningAmber, contentDescription = null, tint = VColor.Warning, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "${cluster.entries.size} accounts share the same secret",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = VColor.TextPrimary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    cluster.entries.drop(1).forEach { dupEntry ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = dupEntry.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = VColor.TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            TextButton(
                                                onClick = {
                                                    val fresh = SecretWalletCrypto.generatePassword(length = 18, includeSymbols = true)
                                                    onRotatePassword(dupEntry, fresh)
                                                },
                                                enabled = !isDecoy,
                                                modifier = Modifier.heightIn(min = Dimens.Touch)
                                            ) {
                                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Rotate", color = VColor.AccentSolid)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (report.missingTotpLogins.isNotEmpty()) {
                        item {
                            Text(
                                text = "LOGINS WITHOUT 2FA (${report.missingTotpLogins.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.AccentB,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        items(report.missingTotpLogins, key = { "totp_${it.id}" }) { entry ->
                            HealthActionCard(
                                title = entry.title,
                                subtitle = entry.usernameOrHint.ifBlank { "No authenticator secret stored" },
                                badgeColor = VColor.AccentB,
                                actionLabel = "Add 2FA",
                                icon = Icons.Default.QrCode2,
                                enabled = !isDecoy,
                                onAction = { onEditEntry(entry) },
                                onInspect = { onEditEntry(entry) }
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.Touch)
            ) {
                Text("Done", color = VColor.TextPrimary)
            }
        }
    }
}

@Composable
private fun HealthActionCard(
    title: String,
    subtitle: String,
    badgeColor: Color,
    actionLabel: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onAction: () -> Unit,
    onInspect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VColor.Surface2,
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onInspect)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = badgeColor, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = onAction,
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(containerColor = badgeColor, contentColor = Color.White),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(actionLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
