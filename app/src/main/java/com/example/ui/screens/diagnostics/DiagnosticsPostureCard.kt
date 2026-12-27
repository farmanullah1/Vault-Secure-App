package com.example.ui.screens.diagnostics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.health.PostureStatus
import com.example.data.health.SecurityPostureCalculator
import com.example.ui.components.CategoryMixBar
import com.example.ui.components.ExpandableDetailSection
import com.example.ui.components.MixBarSegment
import com.example.ui.components.VaultHealthGaugeRing
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics

/**
 * Calm minimal Security Posture card with a tap-to-expand checklist derived
 * purely from existing local security prefs and diagnostic counts.
 */
@Composable
fun DiagnosticsPostureCard(
    pinLength: Int,
    autoLockSeconds: Int,
    isBackupOverdue: Boolean,
    safeModeActive: Boolean,
    healthIssueCount: Int,
    openErrorCount: Int,
    isDecoy: Boolean,
    onOpenSettings: () -> Unit,
    onOpenErrorLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val report = remember(
        pinLength,
        autoLockSeconds,
        isBackupOverdue,
        safeModeActive,
        healthIssueCount,
        openErrorCount,
        isDecoy
    ) {
        SecurityPostureCalculator.evaluate(
            pinLength = pinLength,
            autoLockSeconds = autoLockSeconds,
            isBackupOverdue = isBackupOverdue,
            safeModeActive = safeModeActive,
            healthIssueCount = healthIssueCount,
            openErrorCount = openErrorCount,
            isDecoy = isDecoy
        )
    }

    var expanded by remember { mutableStateOf(false) }

    val accent = when {
        report.scorePercent >= 85 -> VColor.Success
        report.scorePercent >= 65 -> VColor.AccentSolid
        else -> VColor.Warning
    }
    val passCount = remember(report) { report.checks.count { it.status == PostureStatus.PASS } }
    val warnCount = remember(report) { report.checks.count { it.status == PostureStatus.WARN } }
    val infoCount = remember(report) { report.checks.count { it.status == PostureStatus.INFO } }

    GlassPanel(
        radius = Dimens.RadiusCard,
        modifier = modifier
            .fillMaxWidth()
            .border(0.75.dp, VColor.Outline.copy(alpha = 0.55f), RoundedCornerShape(Dimens.RadiusCard))
            .testTag("diagnostics_posture_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VaultHealthGaugeRing(
                    scoreFraction = report.scorePercent / 100f,
                    accentColor = accent,
                    centerLabel = "${report.scorePercent}%",
                    sizeDp = 50.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = stringResource(R.string.posture_card_title),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )
                    }
                    Text(
                        text = stringResource(R.string.posture_summary_fmt, passCount, report.checks.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextSecondary
                    )
                }
            }

            CategoryMixBar(
                segments = listOf(
                    MixBarSegment(passCount.toFloat(), VColor.Success),
                    MixBarSegment(infoCount.toFloat(), VColor.AccentSolid),
                    MixBarSegment(warnCount.toFloat(), VColor.Warning)
                ),
                height = 5.dp
            )

            ExpandableDetailSection(
                label = stringResource(R.string.posture_checklist_toggle),
                expanded = expanded,
                onToggle = { expanded = !expanded },
                modifier = Modifier.testTag("diagnostics_posture_toggle")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(VColor.Surface2.copy(alpha = 0.6f))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    report.checks.forEach { check ->
                        val icon = when (check.status) {
                            PostureStatus.PASS -> Icons.Default.CheckCircle
                            PostureStatus.INFO -> Icons.Default.Info
                            PostureStatus.WARN -> Icons.Default.Warning
                        }
                        val tint = when (check.status) {
                            PostureStatus.PASS -> VColor.Success
                            PostureStatus.INFO -> VColor.AccentSolid
                            PostureStatus.WARN -> VColor.Warning
                        }
                        val titleRes = when (check.id) {
                            "pin_strength" -> R.string.posture_check_pin
                            "auto_lock" -> R.string.posture_check_autolock
                            "backup_freshness" -> R.string.posture_check_backup
                            "safe_mode" -> R.string.posture_check_safemode
                            "health_integrity" -> R.string.posture_check_health
                            else -> R.string.posture_check_errors
                        }
                        val onRowClick: (() -> Unit)? = when (check.id) {
                            "pin_strength", "auto_lock", "backup_freshness" -> onOpenSettings
                            "error_log" -> if (openErrorCount > 0) onOpenErrorLog else null
                            else -> null
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (onRowClick != null) {
                                        Modifier.clickable {
                                            Haptics.tick()
                                            onRowClick()
                                        }
                                    } else {
                                        Modifier
                                    }
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(titleRes),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = VColor.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = stringResource(
                                    when (check.status) {
                                        PostureStatus.PASS -> R.string.posture_status_pass
                                        PostureStatus.INFO -> R.string.posture_status_info
                                        PostureStatus.WARN -> R.string.posture_status_warn
                                    }
                                ),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = tint
                            )
                        }
                    }
                }
            }
        }
    }
}
