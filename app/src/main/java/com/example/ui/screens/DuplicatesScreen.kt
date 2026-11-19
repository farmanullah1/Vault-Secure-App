package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.duplicate.DuplicateFinder
import com.example.ui.components.VaultScreenScaffold
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.SecondaryButton
import com.example.ui.theme.VColor
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.formatFileSize
import com.example.viewmodel.VaultViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DuplicatesScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val groups by viewModel.duplicateGroups.collectAsState()
    val isScanning by viewModel.isScanningDuplicates.collectAsState()
    val progress by viewModel.duplicateScanProgress.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()

    var pendingTrashIds by remember { mutableStateOf<List<Long>?>(null) }
    var showAutoResolveConfirm by remember { mutableStateOf(false) }

    // Map of group index to chosen item ID to KEEP
    val selectedKeepIds = remember { mutableStateMapOf<Int, Long>() }

    // Initialize or reconcile selection map whenever groups change
    remember(groups) {
        groups?.forEachIndexed { index, group ->
            if (!selectedKeepIds.containsKey(index) && group.items.isNotEmpty()) {
                selectedKeepIds[index] = group.items.first().id
            }
        }
    }

    val totalSavingsBytes = remember(groups) {
        groups?.sumOf { it.potentialReclaimBytes } ?: 0L
    }

    VaultScreenScaffold(
        title = "Duplicate Files",
        subtitle = if (groups != null) "${groups!!.size} set(s) • ${formatFileSize(totalSavingsBytes)} reclaimable" else "Head & tail file hash check",
        onBack = onBack,
        errorBanner = errorBanner,
        onRetryError = viewModel::retryLastError,
        onDismissError = viewModel::dismissError,
        topActions = {
            if (!isScanning) {
                IconButton(
                    onClick = { viewModel.scanDuplicates() },
                    modifier = Modifier
                        .size(Dimens.Touch)
                        .testTag("rescan_duplicates_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Rescan",
                        tint = VColor.AccentSolid
                    )
                }
            }
        }
    ) {
        Box(
            modifier = modifier.fillMaxSize()
        ) {
            when {
                // 1. Scanning In-Progress
                isScanning -> {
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
                            text = "Scanning for Duplicates...",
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
                                "Checking collision ${progress.first} of ${progress.second} size candidates"
                            } else {
                                "Reading vault metadata and hash index..."
                            },
                            color = VColor.TextSecondary,
                            style = MaterialTheme.typography.bodySmall
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        SecondaryButton(
                            text = "Cancel",
                            onClick = { viewModel.cancelDuplicateScan() },
                            modifier = Modifier.testTag("cancel_scan_button")
                        )
                    }
                }

                // 2. Not Scanned Yet (Initial State)
                groups == null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(VColor.Surface2),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = VColor.AccentB,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = "Find Duplicate Files",
                            color = VColor.TextPrimary,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Scans photos, videos, audio, and documents in your vault for exact identical copies. Fast 2-stage verification via size and head/tail hash check.",
                            color = VColor.TextSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(horizontal = 16.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        PrimaryButton(
                            text = "Start Duplicate Scan",
                            onClick = { viewModel.scanDuplicates() },
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .testTag("start_duplicate_scan_button")
                        )
                    }
                }

                // 3. Scan Finished, No Duplicates Found
                groups!!.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(VColor.Success.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = VColor.Success,
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Text(
                            text = "No Duplicates Found",
                            color = VColor.TextPrimary,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Every file in your vault is unique. No redundant storage was detected.",
                            color = VColor.TextSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        SecondaryButton(
                            text = "Scan Again",
                            onClick = { viewModel.scanDuplicates() }
                        )
                    }
                }

                // 4. Duplicate Groups Found
                else -> {
                    val groupList = groups!!
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("duplicates_list"),
                        contentPadding = PaddingValues(
                            start = Dimens.EdgeMargin,
                            end = Dimens.EdgeMargin,
                            top = 12.dp,
                            bottom = 32.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Summary Banner
                        item {
                            GlassPanel(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(Dimens.Border, VColor.Accent, RoundedCornerShape(Dimens.RadiusCard)),
                                radius = Dimens.RadiusCard
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "${groupList.size} Duplicate Set${if (groupList.size > 1) "s" else ""}",
                                                color = VColor.TextPrimary,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "Reclaimable space: ${formatFileSize(totalSavingsBytes)}",
                                                color = VColor.AccentSolid,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        Button(
                                            onClick = { showAutoResolveConfirm = true },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = VColor.AccentSolid,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .heightIn(min = Dimens.Touch)
                                                .testTag("auto_resolve_all_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Clean All", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    }
                                }
                            }
                        }

                        // Duplicate Group Cards
                        items(groupList.size, key = { index -> groupList[index].ids.joinToString("_") }) { index ->
                            val group = groupList[index]
                            val keepId = selectedKeepIds[index] ?: group.items.firstOrNull()?.id ?: -1L
                            val duplicatesToTrash = group.items.filter { it.id != keepId }.map { it.id }

                            DuplicateGroupCard(
                                group = group,
                                keepItemId = keepId,
                                onSelectKeep = { selectedKeepIds[index] = it },
                                onKeepOldest = {
                                    group.items.minByOrNull { it.dateAdded }?.let { oldest ->
                                        selectedKeepIds[index] = oldest.id
                                    }
                                },
                                onKeepNewest = {
                                    group.items.maxByOrNull { it.dateAdded }?.let { newest ->
                                        selectedKeepIds[index] = newest.id
                                    }
                                },
                                onTrashDuplicates = {
                                    if (duplicatesToTrash.isNotEmpty()) {
                                        pendingTrashIds = duplicatesToTrash
                                    }
                                },
                                viewModel = viewModel
                            )
                        }
                    }
                }
            }
        }
    }

    // Confirmation dialog for moving duplicates to trash
    pendingTrashIds?.let { ids ->
        AlertDialog(
            onDismissRequest = { pendingTrashIds = null },
            title = {
                Text(
                    text = "Move ${ids.size} duplicate(s) to Trash?",
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "The selected duplicates will be safely moved to the Vault Recycle Bin. The original copy remains in your vault. You can undo this action immediately or restore items later.",
                    color = VColor.TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.moveDuplicatesToTrash(ids)
                        pendingTrashIds = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.Danger,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Move to Trash", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { pendingTrashIds = null },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Cancel", color = VColor.TextPrimary)
                }
            },
            containerColor = VColor.Surface1
        )
    }

    // Confirmation dialog for Auto-resolve all
    if (showAutoResolveConfirm) {
        val totalToTrash = groups?.sumOf { (it.items.size - 1).coerceAtLeast(0) } ?: 0
        AlertDialog(
            onDismissRequest = { showAutoResolveConfirm = false },
            title = {
                Text(
                    text = "Auto-resolve All Groups?",
                    color = VColor.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "This will keep the oldest original copy in each duplicate set and move $totalToTrash redundant copies to Trash. Recoverable space: ${formatFileSize(totalSavingsBytes)}.",
                    color = VColor.TextSecondary,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.autoResolveAllKeepOldest()
                        showAutoResolveConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Clean All Duplicates", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAutoResolveConfirm = false },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Cancel", color = VColor.TextPrimary)
                }
            },
            containerColor = VColor.Surface1
        )
    }
}

@Composable
private fun DuplicateGroupCard(
    group: DuplicateFinder.DuplicateGroup,
    keepItemId: Long,
    onSelectKeep: (Long) -> Unit,
    onKeepOldest: () -> Unit,
    onKeepNewest: () -> Unit,
    onTrashDuplicates: () -> Unit,
    viewModel: VaultViewModel,
    modifier: Modifier = Modifier
) {
    val dateFormat = remember { SimpleDateFormat("MMM dd, yyyy HH:mm", Locale.US) }
    val duplicatesCount = (group.items.size - 1).coerceAtLeast(0)

    GlassPanel(
        modifier = modifier
            .fillMaxWidth()
            .border(Dimens.Border, VColor.Outline, RoundedCornerShape(Dimens.RadiusCard)),
        radius = Dimens.RadiusCard
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Group Title & Size info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Identical files · ${group.items.size} copies",
                        color = VColor.TextPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${formatFileSize(group.sizeBytes)} each · Reclaim ${formatFileSize(group.potentialReclaimBytes)}",
                        color = VColor.TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                // Quick buttons: Keep Oldest / Keep Newest
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onKeepOldest,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, VColor.OutlineStrong),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Text("Oldest", color = VColor.AccentSolid, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onKeepNewest,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, VColor.OutlineStrong),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Text("Newest", color = VColor.AccentSolid, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Item Rows
            group.items.forEachIndexed { itemIndex, item ->
                val isKeep = (item.id == keepItemId)
                val isOldest = (itemIndex == 0) // items are sorted by dateAdded

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.Touch)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isKeep) VColor.Surface2 else Color.Transparent)
                        .clickable { onSelectKeep(item.id) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isKeep,
                        onClick = { onSelectKeep(item.id) },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = VColor.AccentSolid,
                            unselectedColor = VColor.OutlineStrong
                        ),
                        modifier = Modifier.size(Dimens.Touch)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Media Thumbnail
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(VColor.Surface3)
                    ) {
                        ThumbnailImage(
                            item = item,
                            thumbnailGenerator = viewModel.thumbnailGenerator,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Item Info
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.fileName,
                                color = VColor.TextPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isKeep) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )

                            if (isKeep) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(VColor.AccentSolid.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (isOldest) "KEEP (OLDEST)" else "KEEP",
                                        color = VColor.AccentSolid,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = dateFormat.format(Date(item.dateAdded)),
                                color = VColor.TextSecondary,
                                style = MaterialTheme.typography.labelSmall
                            )
                            if (item.sourceId.isNotBlank()) {
                                Text(
                                    text = " · ${item.sourceId}",
                                    color = VColor.TextSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            if (item.folderName.isNotBlank() && item.folderName != "Default") {
                                Text(
                                    text = " · ${item.folderName}",
                                    color = VColor.TextSecondary,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Trash duplicates button for this group
            Button(
                onClick = onTrashDuplicates,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.Surface2,
                    contentColor = VColor.Danger
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.Touch),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = VColor.Danger,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Move $duplicatesCount duplicate${if (duplicatesCount > 1) "s" else ""} to Trash",
                    color = VColor.Danger,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
