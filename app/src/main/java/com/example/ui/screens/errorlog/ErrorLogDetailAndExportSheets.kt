package com.example.ui.screens.errorlog

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ErrorSeverity
import com.example.core.ErrorStatus
import com.example.core.LogPrivacyScrubber
import com.example.data.model.ErrorLogRecord
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ErrorLogDetailSheet(
    entry: ErrorLogRecord,
    onUpdateStatus: (ErrorStatus) -> Unit,
    onSaveNotes: (String) -> Unit,
    onDelete: () -> Unit,
    onCopyScrubbedSummary: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("d MMM yyyy, HH:mm:ss", Locale.getDefault()) }
    val mono = LocalMonoFontFamily.current
    val clipboard = LocalClipboardManager.current
    var showStackTrace by remember(entry.id) { mutableStateOf(entry.severity == ErrorSeverity.FATAL) }
    var notesDraft by remember(entry.id, entry.userNotes) { mutableStateOf(entry.userNotes) }

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.EdgeMargin)
                .padding(bottom = 28.dp)
                .testTag("error_log_detail_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SeverityBadge(entry.severity)
                        CauseBadge(entry.cause)
                        StatusBadge(entry.status)
                        if (entry.occurrenceCount > 1) {
                            MetaPill(text = stringResource(R.string.error_log_occurrences_pill, entry.occurrenceCount), tint = VColor.AccentB)
                        }
                    }
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = if (entry.occurrenceCount > 1) {
                            stringResource(
                                R.string.error_log_first_last_fmt,
                                dateFmt.format(Date(entry.timestamp)),
                                dateFmt.format(Date(entry.lastOccurredAt))
                            )
                        } else {
                            stringResource(R.string.error_log_captured_fmt, dateFmt.format(Date(entry.timestamp)))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary,
                        fontFamily = mono
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(Dimens.Touch)) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.error_log_close_details), tint = VColor.TextSecondary)
                }
            }

            // Device & Runtime Environment
            Surface(
                shape = RoundedCornerShape(Dimens.RadiusCard),
                color = VColor.Surface2,
                border = BorderStroke(Dimens.Border, VColor.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.error_log_env_snapshot),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextTertiary,
                        letterSpacing = 0.8.sp
                    )
                    EnvLine(stringResource(R.string.error_log_env_app_version), "${entry.appVersionName} (${entry.appVersionCode})")
                    EnvLine(stringResource(R.string.error_log_env_device_model), entry.deviceModel.ifBlank { stringResource(R.string.error_log_env_unknown) })
                    EnvLine(stringResource(R.string.error_log_env_android_os), "${entry.osVersion} (API ${entry.osApiLevel})")
                    EnvLine(stringResource(R.string.error_log_env_likely_cause), entry.cause.label)
                }
            }

            // Error Message
            Surface(
                shape = RoundedCornerShape(Dimens.RadiusCard),
                color = VColor.Surface2,
                border = BorderStroke(Dimens.Border, VColor.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.error_log_details_heading),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextTertiary,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = entry.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = VColor.TextPrimary
                    )
                    if (entry.contextSummary.isNotBlank()) {
                        HorizontalDivider(color = VColor.Outline)
                        Text(
                            text = entry.contextSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary,
                            fontFamily = mono
                        )
                    }
                }
            }

            // Status Switcher
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.error_log_status_heading),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextTertiary,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ErrorStatus.entries.forEach { st ->
                        val selected = entry.status == st
                        FilterChip(
                            selected = selected,
                            onClick = {
                                Haptics.tick()
                                onUpdateStatus(st)
                            },
                            label = { Text(st.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) },
                            colors = VaultThemeDefaults.filterChipColors(
                                selectedContainerColor = statusColor(st),
                                selectedLabelColor = com.example.ui.theme.contrastingOnColor(statusColor(st))
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = VColor.OutlineStrong,
                                selectedBorderColor = statusColor(st)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("error_status_chip_${st.name.lowercase()}")
                        )
                    }
                }
            }

            // Automatic Breadcrumbs / Steps to Reproduce
            Surface(
                shape = RoundedCornerShape(Dimens.RadiusCard),
                color = VColor.Surface2,
                border = BorderStroke(Dimens.Border, VColor.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(R.string.error_log_repro_heading),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextTertiary,
                        letterSpacing = 0.8.sp
                    )
                    if (entry.reproSteps.isEmpty()) {
                        Text(
                            text = stringResource(R.string.error_log_repro_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary
                        )
                    } else {
                        entry.reproSteps.forEachIndexed { idx, step ->
                            Text(
                                text = "${idx + 1}. $step",
                                style = MaterialTheme.typography.bodySmall,
                                color = VColor.TextSecondary,
                                fontFamily = mono
                            )
                        }
                    }
                }
            }

            // Optional User Reproduction Notes
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = notesDraft,
                    onValueChange = { notesDraft = it },
                    label = { Text(stringResource(R.string.error_log_notes_label)) },
                    placeholder = { Text(stringResource(R.string.error_log_notes_placeholder)) },
                    minLines = 2,
                    maxLines = 4,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("error_repro_notes_input")
                )
                if (notesDraft != entry.userNotes) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Button(
                            onClick = {
                                Haptics.tick()
                                onSaveNotes(notesDraft)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VColor.AccentSolid,
                                contentColor = onAccentSolid()
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("error_save_notes_button")
                        ) {
                            Text(
                                stringResource(R.string.error_log_save_notes),
                                color = onAccentSolid(),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Stack Trace (Expandable)
            if (entry.stackTrace.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(Dimens.RadiusCard),
                    color = VColor.Surface2,
                    border = BorderStroke(Dimens.Border, VColor.Outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.error_log_stack_heading),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = VColor.TextTertiary,
                                letterSpacing = 0.8.sp
                            )
                            TextButton(
                                onClick = { showStackTrace = !showStackTrace },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("error_toggle_stacktrace_button")
                            ) {
                                Text(
                                    if (showStackTrace) stringResource(R.string.error_log_hide)
                                    else stringResource(R.string.error_log_show),
                                    color = VColor.AccentSolid
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (showStackTrace) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = VColor.AccentSolid,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        AnimatedVisibility(visible = showStackTrace) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(VColor.Bg)
                                    .horizontalScroll(rememberScrollState())
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = entry.stackTrace,
                                    color = VColor.TextSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 16.sp,
                                    fontFamily = mono
                                )
                            }
                        }
                    }
                }
            }

            // Action Row: Copy Scrubbed & Delete Entry
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val copiedToast = stringResource(R.string.error_log_copied_toast)
                OutlinedButton(
                    onClick = {
                        Haptics.tick()
                        val summaryText = buildString {
                            appendLine("[${entry.severity.label}] ${entry.title}")
                            appendLine("Cause: ${entry.cause.label} | Status: ${entry.status.label}")
                            appendLine("App: ${entry.appVersionName} (${entry.appVersionCode}) | ${entry.deviceModel} | Android ${entry.osVersion} (API ${entry.osApiLevel})")
                            appendLine("Message: ${entry.errorMessage}")
                            if (entry.stackTrace.isNotBlank()) {
                                appendLine("Trace:\n${entry.stackTrace.take(1500)}")
                            }
                        }
                        val scrubbedCopy = LogPrivacyScrubber.scrub(summaryText, 4000)
                        clipboard.setText(AnnotatedString(scrubbedCopy))
                        onCopyScrubbedSummary(copiedToast)
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, VColor.OutlineStrong),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("error_copy_summary_button")
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.error_log_copy_scrubbed), color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = {
                        Haptics.heavy()
                        onDelete()
                    },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, VColor.Danger.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("error_delete_entry_button")
                ) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = VColor.Danger, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.error_log_delete_entry), color = VColor.Danger, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
