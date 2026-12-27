package com.example.ui.screens.errorlog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.ErrorCause
import com.example.core.ErrorSeverity
import com.example.core.ErrorStatus
import com.example.data.model.ErrorLogRecord
import androidx.compose.ui.res.stringResource
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.viewmodel.ErrorLogSummary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun ErrorLogSummaryHeader(summary: ErrorLogSummary) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("error_log_summary_card"),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = BorderStroke(Dimens.Border, VColor.Outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = VColor.Success,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "100% Offline • Encrypted & Auto-Scrubbed",
                    style = MaterialTheme.typography.labelMedium,
                    color = VColor.Success,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryStatTile("Total", summary.totalCount, VColor.AccentSolid, Modifier.weight(1f))
                SummaryStatTile("Open", summary.openCount, VColor.Warning, Modifier.weight(1f))
                SummaryStatTile("Fatal/Err", summary.fatalOrErrorCount, VColor.Danger, Modifier.weight(1f))
                SummaryStatTile("Resolved", summary.resolvedCount, VColor.Success, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun SummaryStatTile(label: String, count: Int, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = VColor.Surface2,
        border = BorderStroke(Dimens.Border, VColor.Outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tint,
                fontFamily = LocalMonoFontFamily.current
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = VColor.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun ErrorLogFilterStrip(
    selectedSeverity: ErrorSeverity?,
    selectedCause: ErrorCause?,
    selectedStatus: ErrorStatus?,
    groupByFingerprint: Boolean = false,
    hasActiveFilters: Boolean,
    onSelectSeverity: (ErrorSeverity?) -> Unit,
    onSelectCause: (ErrorCause?) -> Unit,
    onSelectStatus: (ErrorStatus?) -> Unit,
    onToggleGroupByFingerprint: () -> Unit = {},
    onResetFilters: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.err_severity_label), style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
            ErrorSeverity.entries.forEach { sev ->
                val selected = selectedSeverity == sev
                FilterChip(
                    selected = selected,
                    onClick = { onSelectSeverity(sev) },
                    label = { Text(sev.label, fontSize = 12.sp) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selected, borderColor = VColor.Outline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("filter_severity_${sev.name.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.err_cause_label), style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
            ErrorCause.entries.forEach { cause ->
                val selected = selectedCause == cause
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCause(cause) },
                    label = { Text(cause.label, fontSize = 12.sp) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selected, borderColor = VColor.Outline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("filter_cause_${cause.name.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.err_status_label), style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
            ErrorStatus.entries.forEach { st ->
                val selected = selectedStatus == st
                FilterChip(
                    selected = selected,
                    onClick = { onSelectStatus(st) },
                    label = { Text(st.label, fontSize = 12.sp) },
                    colors = VaultThemeDefaults.filterChipColors(),
                    border = FilterChipDefaults.filterChipBorder(enabled = true, selected = selected, borderColor = VColor.Outline),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("filter_status_${st.name.lowercase()}")
                )
            }
            FilterChip(
                selected = groupByFingerprint,
                onClick = onToggleGroupByFingerprint,
                label = { Text(stringResource(R.string.error_log_group_by_issue), fontSize = 12.sp) },
                colors = VaultThemeDefaults.filterChipColors(),
                border = FilterChipDefaults.filterChipBorder(enabled = true, selected = groupByFingerprint, borderColor = VColor.Outline),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("filter_group_by_fingerprint")
            )
            if (hasActiveFilters) {
                TextButton(
                    onClick = onResetFilters,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("error_reset_filters_button")
                ) {
                    Text(stringResource(R.string.reset_filters), color = VColor.AccentSolid, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ErrorLogEntryCard(
    entry: ErrorLogRecord,
    onClick: () -> Unit
) {
    val fmt = remember { SimpleDateFormat("MMM d, HH:mm:ss", Locale.getDefault()) }
    val mono = LocalMonoFontFamily.current

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("error_log_card_${entry.id}"),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = BorderStroke(
            Dimens.Border,
            if (entry.severity == ErrorSeverity.FATAL && entry.status != ErrorStatus.RESOLVED) {
                VColor.Danger.copy(alpha = 0.65f)
            } else {
                VColor.Outline
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    SeverityBadge(entry.severity)
                    CauseBadge(entry.cause)
                    StatusBadge(entry.status)
                    if (entry.occurrenceCount > 1) {
                        MetaPill("x${entry.occurrenceCount}", VColor.AccentB)
                    }
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = fmt.format(Date(entry.lastOccurredAt)),
                    fontSize = 11.sp,
                    color = VColor.TextTertiary,
                    fontFamily = mono
                )
            }

            Text(
                text = entry.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = VColor.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = entry.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "v${entry.appVersionName} (${entry.appVersionCode}) • ${entry.deviceModel} • Android ${entry.osVersion}",
                    fontSize = 11.sp,
                    color = VColor.TextTertiary,
                    fontFamily = mono,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (entry.reproSteps.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${entry.reproSteps.size} steps",
                        fontSize = 11.sp,
                        color = VColor.AccentSolid,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@Composable
internal fun ErrorLogEmptyState(
    hasAnyLogs: Boolean,
    onResetFilters: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("error_log_empty_state"),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hasAnyLogs) {
                Icon(
                    imageVector = Icons.Default.BugReport,
                    contentDescription = null,
                    tint = VColor.TextTertiary,
                    modifier = Modifier.size(36.dp)
                )
            } else {
                com.example.ui.components.VaultArtworkImage(
                    resId = R.drawable.img_security_core_minimal_1798368356715,
                    contentDescription = stringResource(R.string.err_shield_healthy_cd),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 132.dp, height = 99.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(0.75.dp, VColor.Success.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                )
            }
            Text(
                text = if (hasAnyLogs) "No matching error logs" else "No errors or crashes logged",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = VColor.TextPrimary
            )
            Text(
                text = if (hasAnyLogs) {
                    "Try clearing or adjusting your search and filter chips."
                } else {
                    "Fatal crashes and non-fatal issues are captured offline here with automatic privacy scrubbing."
                },
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextSecondary
            )
            if (hasAnyLogs) {
                Spacer(Modifier.height(4.dp))
                OutlinedButton(
                    onClick = onResetFilters,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(stringResource(R.string.reset_filters), color = VColor.AccentSolid, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
