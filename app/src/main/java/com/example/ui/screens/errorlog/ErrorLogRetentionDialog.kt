package com.example.ui.screens.errorlog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.ErrorLogRepository
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ErrorLogRetentionDialog(
    retentionLimit: Int,
    dedupWindowMinutes: Int,
    onSelectRetentionLimit: (Int) -> Unit,
    onSelectDedupMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = {
            Text(
                text = stringResource(R.string.error_log_retention_title),
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.error_log_retention_limit, retentionLimit),
                    style = MaterialTheme.typography.labelLarge,
                    color = VColor.TextPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ErrorLogRepository.ALLOWED_RETENTION_LIMITS.forEach { limit ->
                        FilterChip(
                            selected = retentionLimit == limit,
                            onClick = {
                                Haptics.tick()
                                onSelectRetentionLimit(limit)
                            },
                            label = { Text("$limit") },
                            colors = VaultThemeDefaults.filterChipColors(),
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .testTag("error_retention_$limit")
                        )
                    }
                }

                Text(
                    text = stringResource(
                        R.string.error_log_dedup_window,
                        ErrorLogRepository.formatDedupLabel(dedupWindowMinutes)
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = VColor.TextPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ErrorLogRepository.ALLOWED_DEDUP_MINUTES.forEach { minutes ->
                        FilterChip(
                            selected = dedupWindowMinutes == minutes,
                            onClick = {
                                Haptics.tick()
                                onSelectDedupMinutes(minutes)
                            },
                            label = { Text(ErrorLogRepository.formatDedupLabel(minutes)) },
                            colors = VaultThemeDefaults.filterChipColors(),
                            modifier = Modifier
                                .heightIn(min = Dimens.Touch)
                                .testTag("error_dedup_$minutes")
                        )
                    }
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
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.done))
            }
        }
    )
}
