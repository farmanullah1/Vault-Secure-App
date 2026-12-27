package com.example.ui.screens.security

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.AuditStatus
import com.example.security.AuditTarget
import com.example.security.SecurityAuditCheck
import com.example.security.SecurityAuditEvaluator
import com.example.security.WalletHealthAnalyzer
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.tabular
import com.example.ui.util.Haptics
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultTab
import com.example.viewmodel.VaultViewModel

@Composable
fun SecurityAuditScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val walletEntries by viewModel.walletEntries.collectAsState()
    val expirySummary by viewModel.personalRecords.expirySummary.collectAsState()
    val lastBackupTs by viewModel.lastBackupTimestampMs.collectAsState()
    val backupIntervalDays by viewModel.backupReminderIntervalDays.collectAsState()
    val securityManager = viewModel.securityManager

    val report = remember(
        walletEntries,
        expirySummary,
        lastBackupTs,
        backupIntervalDays,
        securityManager.isBiometricEnabled,
        securityManager.isFlagSecureEnabled,
        securityManager.isDecoyPinSetup,
        securityManager.isSensitiveActionReauthRequired,
        securityManager.isRecoveryVerified
    ) {
        val walletHealth = WalletHealthAnalyzer.analyze(walletEntries)
        SecurityAuditEvaluator.evaluate(
            SecurityAuditEvaluator.SnapshotInput(
                isPinSet = securityManager.isPinSetup,
                isDecoyPinSet = securityManager.isDecoyPinSetup,
                isBiometricEnabled = securityManager.isBiometricEnabled,
                isFlagSecureEnabled = securityManager.isFlagSecureEnabled,
                isSensitiveReauthEnabled = securityManager.isSensitiveActionReauthRequired,
                isRecoveryVerified = securityManager.isRecoveryVerified,
                lastBackupTimestampMs = lastBackupTs,
                backupReminderDays = backupIntervalDays,
                walletIssueCount = walletHealth.issueCount,
                idExpirySummary = expirySummary
            )
        )
    }

    val scoreColor = when {
        report.scorePercent >= 80 -> VColor.Success
        report.scorePercent >= 55 -> VColor.Warning
        else -> VColor.Danger
    }
    val gradeText = when {
        report.scorePercent >= 80 -> stringResource(R.string.security_audit_grade_strong)
        report.scorePercent >= 55 -> stringResource(R.string.security_audit_grade_good)
        else -> stringResource(R.string.security_audit_grade_needs_work)
    }

    VaultAmbientBackground(tintColor = scoreColor, modifier = Modifier.fillMaxSize()) {
        Scaffold(containerColor = Color.Transparent) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .testTag("security_audit_screen"),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { Haptics.tick(); onBack() },
                            modifier = Modifier.testTag("security_audit_back")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.personal_hub_back),
                                tint = VColor.TextPrimary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.security_audit_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = VColor.TextPrimary,
                                modifier = Modifier.semantics { heading() }
                            )
                            Text(
                                text = stringResource(R.string.security_audit_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.TextSecondary
                            )
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            GlassPanel(
                                radius = Dimens.RadiusCard,
                                glowTint = scoreColor,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("security_audit_score_card")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier.size(92.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        val track = VColor.Outline.copy(alpha = 0.35f)
                                        val sweep = (report.scorePercent / 100f) * 360f
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            drawArc(
                                                color = track,
                                                startAngle = -90f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                            drawArc(
                                                color = scoreColor,
                                                startAngle = -90f,
                                                sweepAngle = sweep,
                                                useCenter = false,
                                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                                            )
                                        }
                                        Text(
                                            text = "${report.scorePercent}",
                                            style = MaterialTheme.typography.headlineMedium.tabular(LocalMonoFontFamily.current),
                                            fontWeight = FontWeight.Bold,
                                            color = scoreColor
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Shield, contentDescription = null, tint = scoreColor, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = stringResource(R.string.security_audit_score_label),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = VColor.TextSecondary
                                            )
                                        }
                                        Text(
                                            text = gradeText,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = VColor.TextPrimary
                                        )
                                        Text(
                                            text = "${report.healthyCount}/${report.checks.size} • " + stringResource(
                                                if (report.checks.firstOrNull { it.id == "backup" }?.status == AuditStatus.OK)
                                                    R.string.security_audit_backup_snapshot_ok
                                                else
                                                    R.string.security_audit_backup_snapshot_overdue
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = VColor.TextSecondary
                                        )
                                    }
                                }
                            }
                        }

                        items(report.checks, key = { it.id }) { check ->
                            SecurityAuditCheckRow(
                                check = check,
                                onReview = {
                                    Haptics.tick()
                                    when (check.target) {
                                        AuditTarget.PERSONAL_HUB_IDS -> viewModel.navigateTo(Screen.PersonalHub("ID_CARD"))
                                        AuditTarget.SECRET_WALLET -> viewModel.navigateTo(Screen.SecretWallet)
                                        AuditTarget.DIAGNOSTICS -> viewModel.navigateTo(Screen.Diagnostics)
                                        AuditTarget.SETTINGS_SECURITY,
                                        AuditTarget.SETTINGS_BACKUP,
                                        AuditTarget.SETTINGS_APPEARANCE -> {
                                            viewModel.selectTab(VaultTab.SETTINGS)
                                            onBack()
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityAuditCheckRow(
    check: SecurityAuditCheck,
    onReview: () -> Unit
) {
    val tint = when (check.status) {
        AuditStatus.OK -> VColor.Success
        AuditStatus.WARN -> VColor.Warning
        AuditStatus.RISK -> VColor.Danger
    }
    val icon = when (check.status) {
        AuditStatus.OK -> Icons.Default.CheckCircle
        AuditStatus.WARN -> Icons.Default.Schedule
        AuditStatus.RISK -> Icons.Default.ErrorOutline
    }
    val titleRes = when (check.titleResKey) {
        "pin" -> R.string.security_audit_check_pin
        "decoy" -> R.string.security_audit_check_decoy
        "biometric" -> R.string.security_audit_check_biometric
        "screen_privacy" -> R.string.security_audit_check_screen_privacy
        "backup" -> R.string.security_audit_check_backup
        "disguise" -> R.string.security_audit_check_disguise
        "ids" -> R.string.security_audit_check_ids
        "wallet" -> R.string.security_audit_check_wallet
        else -> R.string.security_audit_check_reauth
    }
    val statusLabel = stringResource(
        when (check.status) {
            AuditStatus.OK -> R.string.security_audit_status_ok
            AuditStatus.WARN -> R.string.security_audit_status_warn
            AuditStatus.RISK -> R.string.security_audit_status_risk
        }
    )

    GlassPanel(
        radius = Dimens.RadiusCard,
        glowTint = tint,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { stateDescription = statusLabel }
            .testTag("security_audit_check_${check.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = VColor.TextPrimary
                )
                Text(
                    text = check.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
            }
            if (check.status != AuditStatus.OK) {
                Spacer(modifier = Modifier.width(8.dp))
                OutlinedButton(
                    onClick = onReview,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(stringResource(R.string.security_audit_fix), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
