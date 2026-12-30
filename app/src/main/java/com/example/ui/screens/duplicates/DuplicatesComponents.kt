package com.example.ui.screens.duplicates

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.SecondaryButton
import com.example.ui.theme.VColor
import com.example.ui.theme.contrastingOnColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.formatFileSize

@Composable
fun DuplicatesScanningPane(
    progress: Pair<Int, Int>,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(VColor.AccentSolid.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.ContentCopy,
                contentDescription = null,
                tint = VColor.AccentB,
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = stringResource(R.string.duplicates_scanning_title),
            color = VColor.TextPrimary,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        val progressFraction = if (progress.second > 0) {
            (progress.first.toFloat() / progress.second.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }

        LinearProgressIndicator(
            progress = { progressFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = VColor.AccentB,
            trackColor = VColor.Surface3
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = if (progress.second > 0) {
                stringResource(R.string.duplicates_scanning_progress, progress.first, progress.second)
            } else {
                stringResource(R.string.duplicates_scanning_index)
            },
            color = VColor.TextSecondary,
            style = MaterialTheme.typography.bodySmall
        )

        Spacer(modifier = Modifier.height(20.dp))

        SecondaryButton(
            text = stringResource(R.string.cancel),
            onClick = onCancel,
            modifier = Modifier.testTag("cancel_scan_button")
        )
    }
}

@Composable
fun DuplicatesInitialPane(
    onStartScan: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        com.example.ui.components.VaultArtworkImage(
            resId = R.drawable.img_storage_radar_minimal_1798368356675,
            contentDescription = "Duplicate hash radar illustration",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 160.dp, height = 120.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(0.75.dp, VColor.Outline.copy(alpha = 0.65f), RoundedCornerShape(18.dp))
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.duplicates_initial_title),
            color = VColor.TextPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.duplicates_initial_desc),
            color = VColor.TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(horizontal = 16.dp),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        PrimaryButton(
            text = stringResource(R.string.duplicates_start_scan),
            onClick = onStartScan,
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .testTag("start_duplicate_scan_button")
        )
    }
}

@Composable
fun DuplicatesCleanStatePane(
    onScanAgain: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        com.example.ui.components.VaultArtworkImage(
            resId = R.drawable.img_empty_duplicates_minimal_1798557785328,
            contentDescription = stringResource(R.string.cd_duplicates_clean_art),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 152.dp, height = 114.dp)
                .clip(RoundedCornerShape(18.dp))
                .border(0.75.dp, VColor.Success.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
        )

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.duplicates_none_title),
            color = VColor.TextPrimary,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = stringResource(R.string.duplicates_none_desc),
            color = VColor.TextSecondary,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        SecondaryButton(
            text = stringResource(R.string.duplicates_scan_again),
            onClick = onScanAgain
        )
    }
}

@Composable
fun DuplicatesConfirmDialogs(
    pendingTrashIds: List<Long>?,
    showAutoResolveConfirm: Boolean,
    totalAutoResolveCount: Int,
    totalSavingsBytes: Long,
    onConfirmTrash: (List<Long>) -> Unit,
    onDismissTrash: () -> Unit,
    onConfirmAutoResolve: () -> Unit,
    onDismissAutoResolve: () -> Unit
) {
    pendingTrashIds?.let { ids ->
        AlertDialog(
            onDismissRequest = onDismissTrash,
            title = {
                Text(
                    text = stringResource(R.string.duplicates_trash_dialog_title, ids.size),
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.duplicates_trash_dialog_body),
                    color = VColor.TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { onConfirmTrash(ids) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.Danger,
                        contentColor = contrastingOnColor(VColor.Danger)
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = contrastingOnColor(VColor.Danger), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.duplicates_move_to_trash), color = contrastingOnColor(VColor.Danger))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissTrash,
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(stringResource(R.string.cancel), color = VColor.TextPrimary)
                }
            },
            containerColor = VColor.Surface1
        )
    }

    if (showAutoResolveConfirm) {
        AlertDialog(
            onDismissRequest = onDismissAutoResolve,
            title = {
                Text(
                    text = stringResource(R.string.duplicates_auto_resolve_title),
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(
                        R.string.duplicates_auto_resolve_body,
                        totalAutoResolveCount,
                        formatFileSize(totalSavingsBytes)
                    ),
                    color = VColor.TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmAutoResolve,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = onAccentSolid()
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(stringResource(R.string.duplicates_clean_all_confirm), color = onAccentSolid(), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissAutoResolve,
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(stringResource(R.string.cancel), color = VColor.TextPrimary)
                }
            },
            containerColor = VColor.Surface1
        )
    }
}
