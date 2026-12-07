package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.viewmodel.FarGalleryTransferUiState

/**
 * Lock-gated confirmation and live AES-256-GCM + SHA-256 read-back verification sheet
 * for incoming Far-Gallery companion protocol v1 transfers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FarGalleryTransferSheet(
    state: FarGalleryTransferUiState,
    defaultStripExif: Boolean = true,
    onConfirm: (stripExifPhotos: Boolean) -> Unit,
    onCancel: () -> Unit
) {
    var stripExifPhotos by remember(state.transferId) { mutableStateOf(defaultStripExif) }

    VaultModalBottomSheet(
        onDismissRequest = {
            if (!state.isTransferring) onCancel()
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp)
                .padding(bottom = 20.dp)
                .testTag("far_gallery_transfer_sheet"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = VColor.AccentContainer,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (state.isTransferring) Icons.Default.VerifiedUser else Icons.Default.EnhancedEncryption,
                        contentDescription = "Far-Gallery Transfer",
                        tint = VColor.AccentSolid,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (state.isTransferring) "Encrypting & Verifying" else "Incoming Far-Gallery Transfer",
                        style = MaterialTheme.typography.titleLarge,
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${state.totalCount} item(s) • Protocol v${state.protocolVersion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VColor.Surface2,
                border = BorderStroke(1.dp, VColor.Outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderSpecial,
                        contentDescription = null,
                        tint = VColor.AccentB,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Destination: /Far-Gallery",
                            style = MaterialTheme.typography.labelLarge,
                            color = VColor.TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (state.transferId.isNotBlank()) {
                            Text(
                                text = "Transfer ID: ${state.transferId.take(24)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = LocalMonoFontFamily.current,
                                color = VColor.TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = state.isTransferring,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "fg_transfer_phase"
            ) { transferring ->
                if (transferring) {
                    val safeTotal = state.totalCount.coerceAtLeast(1)
                    val progressFraction = (state.currentIndex.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.currentFileName.ifBlank { "Preparing stream..." },
                                style = MaterialTheme.typography.bodyMedium,
                                color = VColor.TextPrimary,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${state.currentIndex}/$safeTotal",
                                style = MaterialTheme.typography.labelLarge,
                                fontFamily = LocalMonoFontFamily.current,
                                color = VColor.AccentSolid
                            )
                        }
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            color = VColor.AccentSolid,
                            trackColor = VColor.Surface3,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .testTag("fg_transfer_progress_bar")
                        )
                        Text(
                            text = state.stageLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextSecondary
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = "Strip EXIF GPS & Camera Data",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = VColor.TextPrimary,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Scrubs JPEG metadata strictly in RAM with zero temporary files",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VColor.TextSecondary
                                )
                            }
                            Switch(
                                checked = stripExifPhotos,
                                onCheckedChange = { stripExifPhotos = it },
                                colors = VaultThemeDefaults.switchColors(),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("fg_strip_exif_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onCancel,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Dimens.Touch)
                                    .testTag("fg_transfer_cancel_button")
                            ) {
                                Text("Cancel", color = VColor.TextSecondary)
                            }
                            Button(
                                onClick = { onConfirm(stripExifPhotos) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VColor.AccentSolid,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = Dimens.Touch)
                                    .testTag("fg_transfer_confirm_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EnhancedEncryption,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Encrypt & Verify", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
