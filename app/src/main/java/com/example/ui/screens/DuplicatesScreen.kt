package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.VaultScreenScaffold
import com.example.ui.screens.duplicates.DuplicateGroupCard
import com.example.ui.screens.duplicates.DuplicatesCleanStatePane
import com.example.ui.screens.duplicates.DuplicatesConfirmDialogs
import com.example.ui.screens.duplicates.DuplicatesInitialPane
import com.example.ui.screens.duplicates.DuplicatesScanningPane
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.formatFileSize
import com.example.viewmodel.VaultViewModel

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
    var comparePair by remember { mutableStateOf<Pair<com.example.data.model.VaultMediaItem, com.example.data.model.VaultMediaItem>?>(null) }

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
        title = androidx.compose.ui.res.stringResource(com.example.R.string.duplicates_title),
        subtitle = groups?.let {
            androidx.compose.ui.res.stringResource(
                com.example.R.string.duplicates_subtitle_count,
                it.size,
                formatFileSize(totalSavingsBytes)
            )
        } ?: androidx.compose.ui.res.stringResource(com.example.R.string.duplicates_subtitle_default),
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
                        contentDescription = androidx.compose.ui.res.stringResource(com.example.R.string.duplicates_rescan_desc),
                        tint = VColor.AccentSolid
                    )
                }
            }
        }
    ) {
        Box(
            modifier = modifier.fillMaxSize()
        ) {
            val groupList = groups
            when {
                isScanning -> DuplicatesScanningPane(
                    progress = progress,
                    onCancel = { viewModel.cancelDuplicateScan() }
                )

                groupList == null -> DuplicatesInitialPane(
                    onStartScan = { viewModel.scanDuplicates() }
                )

                groupList.isEmpty() -> DuplicatesCleanStatePane(
                    onScanAgain = { viewModel.scanDuplicates() }
                )

                // 4. Duplicate Groups Found
                else -> {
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
                                                text = androidx.compose.ui.res.stringResource(com.example.R.string.duplicates_sets_title, groupList.size),
                                                color = VColor.TextPrimary,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = androidx.compose.ui.res.stringResource(com.example.R.string.duplicates_reclaimable_label, formatFileSize(totalSavingsBytes)),
                                                color = VColor.AccentSolid,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }

                                        Button(
                                            onClick = { showAutoResolveConfirm = true },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = VColor.AccentSolid,
                                                contentColor = onAccentSolid()
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .heightIn(min = Dimens.Touch)
                                                .testTag("auto_resolve_all_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AutoAwesome,
                                                contentDescription = null,
                                                tint = onAccentSolid(),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                androidx.compose.ui.res.stringResource(com.example.R.string.duplicates_clean_all_short),
                                                color = onAccentSolid(),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                    val savingsSummary = remember(groupList) {
                                        com.example.data.health.DuplicateInsights.summarize(groupList)
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    com.example.ui.components.CategoryMixBar(
                                        segments = listOf(
                                            com.example.ui.components.MixBarSegment(
                                                weight = savingsSummary.keptBytes.toFloat().coerceAtLeast(1f),
                                                color = VColor.AccentSolid
                                            ),
                                            com.example.ui.components.MixBarSegment(
                                                weight = savingsSummary.reclaimableBytes.toFloat(),
                                                color = VColor.Danger
                                            )
                                        ),
                                        height = 6.dp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = androidx.compose.ui.res.stringResource(
                                                com.example.R.string.duplicates_kept_label_fmt,
                                                formatFileSize(savingsSummary.keptBytes)
                                            ),
                                            color = VColor.TextSecondary,
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        Text(
                                            text = androidx.compose.ui.res.stringResource(
                                                com.example.R.string.duplicates_savings_pct_fmt,
                                                savingsSummary.savingsPercent
                                            ),
                                            color = VColor.Danger,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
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
                                thumbnailGenerator = viewModel.thumbnailGenerator,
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
                                onComparePhotos = { left, right -> comparePair = left to right }
                            )
                        }
                    }
                }
            }
        }
    }

    val totalToTrash = groups?.sumOf { (it.items.size - 1).coerceAtLeast(0) } ?: 0
    DuplicatesConfirmDialogs(
        pendingTrashIds = pendingTrashIds,
        showAutoResolveConfirm = showAutoResolveConfirm,
        totalAutoResolveCount = totalToTrash,
        totalSavingsBytes = totalSavingsBytes,
        onConfirmTrash = { ids ->
            viewModel.moveDuplicatesToTrash(ids)
            pendingTrashIds = null
        },
        onDismissTrash = { pendingTrashIds = null },
        onConfirmAutoResolve = {
            viewModel.autoResolveAllKeepOldest()
            showAutoResolveConfirm = false
        },
        onDismissAutoResolve = { showAutoResolveConfirm = false }
    )

    comparePair?.let { (left, right) ->
        com.example.ui.components.PhotoCompareSheet(
            leftItem = left,
            rightItem = right,
            onTrashItem = { target ->
                viewModel.moveDuplicatesToTrash(listOf(target.id))
            },
            onDismiss = { comparePair = null }
        )
    }
}
