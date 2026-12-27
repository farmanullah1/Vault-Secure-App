package com.example.ui.screens.errorlog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import com.example.viewmodel.ErrorLogExportFormat
import com.example.viewmodel.ErrorLogExportScope

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ErrorLogExportPreviewSheet(
    format: ErrorLogExportFormat,
    exportScope: ErrorLogExportScope,
    filteredCount: Int,
    totalCount: Int,
    previewText: String,
    isCleanPayload: Boolean,
    onSelectFormat: (ErrorLogExportFormat) -> Unit,
    onSelectScope: (ErrorLogExportScope) -> Unit,
    onSaveToDevice: () -> Unit,
    onShareSecurely: () -> Unit,
    onDismiss: () -> Unit
) {
    val mono = LocalMonoFontFamily.current

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.EdgeMargin)
                .padding(bottom = 28.dp)
                .testTag("error_log_export_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Export & Share Error Logs",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = "Review privacy-scrubbed payload before saving or sharing",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(Dimens.Touch)) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.err_close_export_cd), tint = VColor.TextSecondary)
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ErrorLogExportFormat.entries.forEach { fmt ->
                    val selected = format == fmt
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFormat(fmt) },
                        label = { Text(fmt.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                        colors = VaultThemeDefaults.filterChipColors(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_format_${fmt.name.lowercase()}")
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ErrorLogExportScope.entries.forEach { sc ->
                    val selected = exportScope == sc
                    val count = if (sc == ErrorLogExportScope.FILTERED) filteredCount else totalCount
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectScope(sc) },
                        label = { Text("${sc.label} ($count)", fontSize = 12.sp) },
                        colors = VaultThemeDefaults.filterChipColors(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("export_scope_${sc.name.lowercase()}")
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isCleanPayload) VColor.Success.copy(alpha = 0.12f) else VColor.Warning.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, if (isCleanPayload) VColor.Success.copy(alpha = 0.4f) else VColor.Warning.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isCleanPayload) Icons.Default.VerifiedUser else Icons.Default.Lock,
                        contentDescription = null,
                        tint = if (isCleanPayload) VColor.Success else VColor.Warning,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isCleanPayload) {
                            "Privacy check passed: URIs, file paths, URLs, emails, keys & PINs are redacted."
                        } else {
                            "Payload sanitized with strict fallback redaction rules."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextPrimary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = VColor.Bg,
                border = BorderStroke(Dimens.Border, VColor.Outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp, max = 260.dp)
            ) {
                Box(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .horizontalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    Text(
                        text = previewText.take(6000),
                        fontFamily = mono,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = VColor.TextSecondary,
                        modifier = Modifier.testTag("error_export_preview_text")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        Haptics.tick()
                        onShareSecurely()
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, VColor.OutlineStrong),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("error_share_secure_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.err_share_securely), color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = {
                        Haptics.tick()
                        onSaveToDevice()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("error_save_saf_button")
                ) {
                    Icon(Icons.Default.FileDownload, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.err_save_file), color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ClearErrorLogsDialog(
    resolvedCount: Int,
    totalCount: Int,
    onClearResolved: () -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = VColor.Warning)
                Text(stringResource(R.string.err_clear_logs_title), color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Text(
                text = "You can clear only Resolved entries ($resolvedCount) or erase all saved local error logs ($totalCount).",
                color = VColor.TextSecondary,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    Haptics.heavy()
                    onClearAll()
                },
                colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("confirm_clear_all_logs_button")
            ) {
                Text("Clear All ($totalCount)", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (resolvedCount > 0) {
                    TextButton(
                        onClick = {
                            Haptics.tick()
                            onClearResolved()
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("confirm_clear_resolved_logs_button")
                    ) {
                        Text("Resolved ($resolvedCount)", color = VColor.AccentSolid, fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
                }
            }
        },
        containerColor = VColor.Surface1
    )
}
