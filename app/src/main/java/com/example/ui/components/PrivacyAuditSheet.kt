package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.health.AuditSeverityLevel
import com.example.data.health.PrivacyAuditReport
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacyAuditSheet(
    report: PrivacyAuditReport?,
    isScanning: Boolean,
    onRunScan: () -> Unit,
    onStripGps: () -> Unit,
    onEncryptNow: () -> Unit,
    onReviewExpiring: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(Unit) {
        if (report == null && !isScanning) {
            onRunScan()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VColor.Surface1,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .align(Alignment.CenterHorizontally)
                .navigationBarsPadding()
                .padding(horizontal = Dimens.EdgeMargin)
                .padding(bottom = 20.dp)
                .testTag("privacy_audit_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(VColor.AccentContainer)
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = VColor.AccentSolid
                        )
                    } else {
                        Icon(Icons.Default.Security, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(24.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.audit_sheet_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                    val subtitle = when {
                        isScanning -> stringResource(R.string.audit_scanning_label)
                        report != null -> stringResource(R.string.audit_score_fmt, report.scorePercent, report.scannedPhotosCount)
                        else -> stringResource(R.string.audit_ready_label)
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
                }
            }

            if (report != null) {
                val gpsCount = report.gpsExposedIds.size
                AuditCheckCard(
                    icon = if (gpsCount == 0) Icons.Default.CheckCircle else Icons.Default.LocationOff,
                    title = stringResource(R.string.audit_gps_title),
                    subtitle = if (gpsCount == 0) stringResource(R.string.audit_gps_clean) else stringResource(R.string.audit_gps_found_fmt, gpsCount),
                    level = report.gpsLevel,
                    actionLabel = if (gpsCount > 0) stringResource(R.string.audit_action_strip_gps) else null,
                    actionTag = "audit_strip_gps_btn",
                    onAction = onStripGps
                )

                val unencCount = report.unencryptedIds.size
                AuditCheckCard(
                    icon = if (unencCount == 0) Icons.Default.CheckCircle else Icons.Default.Lock,
                    title = stringResource(R.string.audit_enc_title),
                    subtitle = if (unencCount == 0) stringResource(R.string.audit_enc_clean) else stringResource(R.string.audit_enc_found_fmt, unencCount),
                    level = report.encryptionLevel,
                    actionLabel = if (unencCount > 0) stringResource(R.string.audit_action_encrypt) else null,
                    actionTag = "audit_encrypt_btn",
                    onAction = {
                        onDismiss()
                        onEncryptNow()
                    }
                )

                val expCount = report.expiringIds.size
                AuditCheckCard(
                    icon = if (expCount == 0) Icons.Default.CheckCircle else Icons.Default.Timer,
                    title = stringResource(R.string.audit_expiry_title),
                    subtitle = if (expCount == 0) {
                        stringResource(R.string.audit_expiry_none)
                    } else {
                        stringResource(R.string.audit_expiry_found_fmt, expCount, report.urgentExpiringIds.size)
                    },
                    level = report.expiryLevel,
                    actionLabel = if (expCount > 0) stringResource(R.string.audit_action_review) else null,
                    actionTag = "audit_review_expiring_btn",
                    onAction = {
                        onDismiss()
                        onReviewExpiring()
                    }
                )
            }

            Spacer(modifier = Modifier.height(2.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch)
                ) {
                    Text(stringResource(R.string.action_cancel), color = VColor.TextSecondary)
                }
                Button(
                    onClick = onRunScan,
                    enabled = !isScanning,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = onAccentSolid()
                    ),
                    modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch).testTag("audit_rescan_btn")
                ) {
                    Text(stringResource(R.string.audit_rescan_btn), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun AuditCheckCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    level: AuditSeverityLevel,
    actionLabel: String?,
    actionTag: String,
    onAction: () -> Unit
) {
    val tint = when (level) {
        AuditSeverityLevel.GOOD -> VColor.Success
        AuditSeverityLevel.WARN -> VColor.Warning
        AuditSeverityLevel.INFO -> VColor.AccentSolid
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(VColor.Surface2)
            .border(0.75.dp, tint.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary)
            }
        }
        if (actionLabel != null) {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = tint.copy(alpha = 0.16f),
                    contentColor = tint
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch).testTag(actionTag)
            ) {
                Text(actionLabel, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
