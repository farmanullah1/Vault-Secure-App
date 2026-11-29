package com.example.ui.screens.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EnhancedEncryption
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize
import com.example.viewmodel.VaultViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifiedSourceCleanupSheet(
    viewModel: VaultViewModel,
    onDismiss: () -> Unit
) {
    val cleanable by viewModel.cleanableSources.collectAsState()
    val isScanning by viewModel.isScanningCleanable.collectAsState()
    val pendingMediaStoreDelete by viewModel.pendingMediaStoreDeleteRequest.collectAsState()

    val selectedIds = remember { mutableStateListOf<Long>() }

    LaunchedEffect(Unit) {
        viewModel.scanCleanableOriginalSources()
    }

    LaunchedEffect(cleanable) {
        val validIds = cleanable.map { it.item.id }.toSet()
        selectedIds.removeAll { it !in validIds }
        if (selectedIds.isEmpty() && cleanable.isNotEmpty()) {
            selectedIds.addAll(cleanable.map { it.item.id })
        }
    }

    val deleteSenderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val pendingIds = pendingMediaStoreDelete?.second.orEmpty()
        viewModel.onMediaStoreDeleteConfirmed(result.resultCode == Activity.RESULT_OK, pendingIds)
    }

    LaunchedEffect(pendingMediaStoreDelete) {
        pendingMediaStoreDelete?.let { (pi, _) ->
            runCatching {
                deleteSenderLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
            }.onFailure {
                viewModel.onMediaStoreDeleteConfirmed(false, emptyList())
            }
        }
    }

    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 360.dp, max = 640.dp)
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .testTag("verified_source_cleanup_sheet")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Verified Original Cleanup",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                    Text(
                        text = "Deletes leftover unencrypted gallery/SAF copies only after AES-256 header verification",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextSecondary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(Dimens.Touch)) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = VColor.TextSecondary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isScanning) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(color = VColor.AccentSolid)
                        Text("Verifying AES-256-GCM blobs & scanning original URIs...", color = VColor.TextSecondary, fontSize = 13.sp)
                    }
                }
            } else if (cleanable.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = VColor.Surface2),
                    border = BorderStroke(1.dp, VColor.Success.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = VColor.Success, modifier = Modifier.size(28.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("No Leftover Originals Found", color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
                            Text(
                                "All verified encrypted vault files have no leftover original source pointers on device storage.",
                                style = MaterialTheme.typography.bodySmall,
                                color = VColor.TextSecondary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedButton(
                    onClick = { viewModel.scanCleanableOriginalSources() },
                    modifier = Modifier.fillMaxWidth().heightIn(min = Dimens.Touch),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Rescan Storage", color = VColor.AccentSolid)
                }
            } else {
                Text(
                    text = "${cleanable.size} encrypted item(s) still have an unencrypted original copy on disk:",
                    style = MaterialTheme.typography.labelMedium,
                    color = VColor.Warning,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 12.dp)
                ) {
                    items(cleanable, key = { it.item.id }) { candidate ->
                        val isSelected = candidate.item.id in selectedIds
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    Haptics.tick()
                                    if (isSelected) selectedIds.remove(candidate.item.id)
                                    else selectedIds.add(candidate.item.id)
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = VColor.Surface2)
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { checked ->
                                        if (checked) {
                                            if (candidate.item.id !in selectedIds) selectedIds.add(candidate.item.id)
                                        } else {
                                            selectedIds.remove(candidate.item.id)
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = VColor.AccentSolid)
                                )
                                Icon(Icons.Default.EnhancedEncryption, contentDescription = null, tint = VColor.Success, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = candidate.item.fileName,
                                        color = VColor.TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "AES-256 verified (${formatFileSize(candidate.item.fileSizeBytes)}) • ${if (candidate.isMediaStoreUri) "System Gallery" else "SAF Document"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VColor.TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Default.CheckCircle, contentDescription = "Verified", tint = VColor.Success, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val chosen = cleanable.filter { it.item.id in selectedIds }
                Button(
                    onClick = {
                        Haptics.heavy()
                        viewModel.cleanVerifiedOriginalSources(chosen)
                    },
                    enabled = chosen.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.Touch)
                        .testTag("clean_verified_originals_button")
                ) {
                    Icon(Icons.Default.CleaningServices, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Remove ${chosen.size} Unencrypted Original(s)",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
