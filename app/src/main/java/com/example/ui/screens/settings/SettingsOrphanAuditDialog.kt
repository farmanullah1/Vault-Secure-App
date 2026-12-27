package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.health.OrphanAndCacheAuditResult
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.formatFileSize

private const val MAX_SAMPLE_FILENAMES = 5

/**
 * Read-only dialog displaying orphan blob and stale cache audit counts, up to
 * 5 sorted sample filenames per category, and an optional shortcut to Diagnostics
 * when findings are present. Never deletes or modifies any files on disk.
 */
@Composable
fun SettingsOrphanAuditDialog(
    report: OrphanAndCacheAuditResult,
    onOpenDiagnostics: () -> Unit,
    onDismiss: () -> Unit
) {
    val mono = LocalMonoFontFamily.current
    val tempSamples = report.staleTempNames.take(MAX_SAMPLE_FILENAMES)
    val blobSamples = report.orphanBlobNames.take(MAX_SAMPLE_FILENAMES)
    val remainingTemp = (report.staleTempNames.size - tempSamples.size).coerceAtLeast(0)
    val remainingBlobs = (report.orphanBlobNames.size - blobSamples.size).coerceAtLeast(0)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            Text(
                stringResource(R.string.audit_orphan_cache_title),
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .testTag("orphan_audit_dialog_body"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(R.string.audit_orphan_cache_readonly_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.Success
                )
                Text(
                    stringResource(
                        R.string.audit_orphan_cache_temp_fmt,
                        report.staleTempFileCount,
                        formatFileSize(report.staleTempBytes)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextPrimary
                )
                if (tempSamples.isNotEmpty()) {
                    AuditSampleListCard(
                        header = stringResource(R.string.audit_orphan_cache_samples_temp),
                        samples = tempSamples,
                        extraCount = remainingTemp,
                        monoFont = mono
                    )
                }
                Text(
                    stringResource(
                        R.string.audit_orphan_cache_blobs_fmt,
                        report.orphanBlobCount,
                        formatFileSize(report.orphanBlobBytes)
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextPrimary
                )
                if (blobSamples.isNotEmpty()) {
                    AuditSampleListCard(
                        header = stringResource(R.string.audit_orphan_cache_samples_blobs),
                        samples = blobSamples,
                        extraCount = remainingBlobs,
                        monoFont = mono
                    )
                }
                if (!report.hasFindings) {
                    Text(
                        stringResource(R.string.audit_orphan_cache_clean),
                        style = MaterialTheme.typography.labelMedium,
                        color = VColor.Success
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = onAccentSolid()
                ),
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("orphan_audit_done_button")
            ) {
                Text(stringResource(R.string.done))
            }
        },
        dismissButton = if (report.hasFindings) {
            {
                TextButton(
                    onClick = onOpenDiagnostics,
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("orphan_audit_open_diagnostics_button")
                ) {
                    Text(
                        stringResource(R.string.audit_orphan_cache_open_diagnostics),
                        color = VColor.AccentSolid
                    )
                }
            }
        } else {
            null
        }
    )
}

@Composable
private fun AuditSampleListCard(
    header: String,
    samples: List<String>,
    extraCount: Int,
    monoFont: androidx.compose.ui.text.font.FontFamily
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = VColor.Surface2,
        border = BorderStroke(1.dp, VColor.Outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = header,
                style = MaterialTheme.typography.labelSmall,
                color = VColor.TextSecondary,
                fontWeight = FontWeight.SemiBold
            )
            samples.forEach { name ->
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = monoFont),
                    color = VColor.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (extraCount > 0) {
                Text(
                    text = stringResource(R.string.audit_orphan_cache_more_fmt, extraCount),
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.TextTertiary
                )
            }
        }
    }
}
