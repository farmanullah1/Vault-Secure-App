package com.example.ui.screens.diagnostics

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.health.SecurityPostureCalculator
import com.example.data.health.StorageBreakdown
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.contrastingOnColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Extracted from DiagnosticsScreen to keep it well under 500 lines and hold
 * localized Safe Mode banner, Error Log shortcut, and privacy-safe summary export.
 */
@Composable
internal fun DiagnosticsSafeModeCard(
    onExitSafeMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Warning.copy(alpha = 0.15f)),
        border = BorderStroke(1.dp, VColor.Warning)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = VColor.Warning)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.diagnostics_safe_mode_title),
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.diagnostics_safe_mode_desc),
                color = VColor.TextSecondary,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onExitSafeMode,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.Warning,
                    contentColor = contrastingOnColor(VColor.Warning)
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = stringResource(R.string.diagnostics_exit_safe_mode),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
internal fun DiagnosticsErrorLogShortcutCard(
    openCount: Int,
    fatalOrErrorCount: Int,
    totalCount: Int,
    onOpenErrorLog: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("diagnostics_error_log_card"),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = BorderStroke(Dimens.Border, VColor.Outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.cardPadding),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.BugReport,
                    contentDescription = null,
                    tint = if (fatalOrErrorCount > 0) VColor.Danger else VColor.AccentSolid,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = stringResource(R.string.diagnostics_error_log_title),
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = stringResource(R.string.diagnostics_error_log_counts_fmt, openCount, fatalOrErrorCount, totalCount),
                        color = VColor.TextSecondary,
                        fontSize = 12.sp
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    Haptics.tick()
                    onOpenErrorLog()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = onAccentSolid()
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("diagnostics_open_error_log_button")
            ) {
                Text(
                    text = stringResource(R.string.diagnostics_open_log),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
        }
    }
}

/**
 * Builds a strictly redacted plain-text vault health summary report with ZERO
 * filenames, PINs, wallet secrets, or file paths.
 */
object DiagnosticsSummaryExporter {
    fun buildSummaryReport(
        appVersion: String,
        pinLength: Int,
        autoLockSeconds: Int,
        isBackupOverdue: Boolean,
        safeModeActive: Boolean,
        healthIssueCount: Int,
        openErrorCount: Int,
        indexedItemCount: Int,
        breakdown: StorageBreakdown,
        isDecoy: Boolean,
        timestampMs: Long = System.currentTimeMillis()
    ): String {
        val posture = SecurityPostureCalculator.evaluate(
            pinLength = pinLength,
            autoLockSeconds = autoLockSeconds,
            isBackupOverdue = isBackupOverdue,
            safeModeActive = safeModeActive,
            healthIssueCount = healthIssueCount,
            openErrorCount = openErrorCount,
            isDecoy = isDecoy
        )
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss 'UTC'", Locale.US).format(Date(timestampMs))
        return buildString {
            appendLine("SIM Service — Privacy-Safe Vault Summary")
            appendLine("Generated: $ts")
            appendLine("App Version: $appVersion")
            appendLine("Session Mode: ${if (isDecoy) "Isolated" else "Standard"}")
            appendLine("Security Posture Score: ${posture.scorePercent}%")
            appendLine("Safe Mode Active: ${if (safeModeActive) "Yes" else "No"}")
            appendLine("Health Issues Flagged: $healthIssueCount")
            if (!isDecoy) {
                appendLine("Open Diagnostic Errors: $openErrorCount")
                appendLine("Backup Overdue: ${if (isBackupOverdue) "Yes" else "No"}")
            }
            appendLine("Indexed Item Count: $indexedItemCount")
            appendLine("Vault Storage Total: ${formatFileSize(breakdown.totalVaultBytes)}")
            appendLine("  Photos: ${formatFileSize(breakdown.photosBytes)}")
            appendLine("  Videos: ${formatFileSize(breakdown.videosBytes)}")
            appendLine("  Audio: ${formatFileSize(breakdown.audioBytes)}")
            appendLine("  Docs & Notes: ${formatFileSize(breakdown.docsNotesBytes)}")
            appendLine("  Recycle Bin: ${formatFileSize(breakdown.trashBytes)}")
            appendLine("Device Free Space: ${formatFileSize(breakdown.deviceFreeBytes)}")
            appendLine("Note: No filenames, paths, PINs, or private contents are included.")
        }
    }
}
