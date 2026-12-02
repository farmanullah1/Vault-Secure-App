package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.viewmodel.PendingShareImport

/**
 * Lock-gated confirmation bottom sheet shown only after authentic PIN/biometric unlock
 * when media or text was shared into the app via Android ACTION_SEND / ACTION_SEND_MULTIPLE.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultShareImportSheet(
    pending: PendingShareImport,
    availableFolders: List<String>,
    onConfirm: (folderName: String, stripExifPhotos: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val folderOptions = remember(availableFolders) {
        (listOf("Shared", "Far Gallery", "Default") + availableFolders)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()
    }
    var selectedFolder by remember(folderOptions) { mutableStateOf("Shared") }
    var stripExifPhotos by remember { mutableStateOf(true) }

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp)
                .padding(bottom = 24.dp)
                .testTag("vault_share_import_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EnhancedEncryption,
                    contentDescription = null,
                    tint = VColor.AccentSolid,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Save Shared Content to Safe",
                        style = MaterialTheme.typography.titleLarge,
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    val summary = buildString {
                        if (pending.uris.isNotEmpty()) append("${pending.uris.size} file(s)")
                        if (pending.uris.isNotEmpty() && !pending.sharedText.isNullOrBlank()) append(" + ")
                        if (!pending.sharedText.isNullOrBlank()) append("1 note snippet")
                    }
                    Text(
                        text = "$summary queued for AES-256-GCM encryption",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
            }

            if (!pending.sharedText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VColor.Surface2,
                    border = BorderStroke(1.dp, VColor.Outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (!pending.sharedSubject.isNullOrBlank()) {
                            Text(
                                text = pending.sharedSubject,
                                style = MaterialTheme.typography.labelLarge,
                                color = VColor.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = pending.sharedText,
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Default.Folder, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(16.dp))
                    Text("Destination Album", style = MaterialTheme.typography.labelLarge, color = VColor.TextPrimary)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    folderOptions.forEach { folder ->
                        val selected = selectedFolder == folder
                        FilterChip(
                            selected = selected,
                            onClick = { selectedFolder = folder },
                            label = { Text(folder) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VColor.AccentContainer,
                                selectedLabelColor = VColor.AccentSolid
                            ),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                }
            }

            if (pending.uris.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Strip EXIF GPS Metadata",
                            style = MaterialTheme.typography.bodyMedium,
                            color = VColor.TextPrimary
                        )
                        Text(
                            text = "Removes location & camera metadata from shared JPEG photos",
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.TextSecondary
                        )
                    }
                    Switch(
                        checked = stripExifPhotos,
                        onCheckedChange = { stripExifPhotos = it },
                        colors = VaultThemeDefaults.switchColors(),
                        modifier = Modifier.testTag("share_strip_exif_switch")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                        .testTag("share_import_cancel_button")
                ) {
                    Text("Discard", color = VColor.TextSecondary)
                }
                Button(
                    onClick = { onConfirm(selectedFolder, stripExifPhotos) },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.Touch)
                        .testTag("share_import_confirm_button")
                ) {
                    Icon(Icons.Default.EnhancedEncryption, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Encrypt & Save", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
