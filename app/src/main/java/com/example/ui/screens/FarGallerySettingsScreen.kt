package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.example.data.fargallery.FarGallerySyncRepository
import com.example.data.model.FarGallerySyncItemEntity
import com.example.ui.components.VaultScreenScaffold
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel

@Composable
fun FarGallerySettingsScreen(
    viewModel: VaultViewModel,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val fg = viewModel.farGallery
    val conn by fg.primaryConnection.collectAsState()
    val syncItems by fg.syncItems.collectAsState()
    val isSyncing by fg.isSyncing.collectAsState()
    val lastSummary by fg.lastSyncSummary.collectAsState()
    val allMedia by viewModel.allMedia.collectAsState()
    val errorBanner by viewModel.errorBanner.collectAsState()

    var showDisconnectDialog by remember { mutableStateOf(false) }

    val safFolderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            fg.connectSafFolder(uri)
        }
    }

    val farGalleryMedia = remember(allMedia) {
        allMedia.filter {
            it.sourceId.equals(FarGallerySyncRepository.FAR_GALLERY_SOURCE_ID, ignoreCase = true) ||
                it.folderName.equals(FarGallerySyncRepository.FAR_GALLERY_FOLDER, ignoreCase = true) ||
                it.folderName.startsWith("${FarGallerySyncRepository.FAR_GALLERY_FOLDER}/", ignoreCase = true)
        }
    }
    val importedBytes = remember(farGalleryMedia) { farGalleryMedia.sumOf { it.fileSizeBytes } }
    val failedCount = remember(syncItems) { syncItems.count { it.syncState == FarGallerySyncItemEntity.STATE_FAILED } }
    val pendingCount = remember(syncItems) { syncItems.count { it.syncState == FarGallerySyncItemEntity.STATE_PENDING } }

    VaultScreenScaffold(
        title = "Far-Gallery Integration",
        subtitle = "Copy & encrypt media into private vault",
        onBack = onBack,
        errorBanner = errorBanner,
        onRetryError = viewModel::retryLastError,
        onOpenHealth = { viewModel.navigateTo(Screen.Diagnostics) },
        onDismissError = viewModel::dismissError
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("far_gallery_settings_screen"),
            contentPadding = PaddingValues(horizontal = Dimens.EdgeMargin, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                com.example.ui.theme.GlassPanel(
                    radius = Dimens.RadiusCard,
                    glowTint = VColor.AccentB,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    com.example.ui.components.VaultArtworkImage(
                        resId = com.example.R.drawable.img_far_gallery_bridge_1797931662680,
                        contentDescription = "Encrypted Far-Gallery transfer bridge",
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(132.dp)
                    )
                }
            }

            item {
                FarGalleryStatusCard(
                    conn = conn,
                    isSyncing = isSyncing,
                    importedCount = farGalleryMedia.size,
                    importedBytes = importedBytes,
                    pendingCount = pendingCount,
                    failedCount = failedCount,
                    lastSummaryMessage = lastSummary?.message,
                    onChooseSafFolder = { safFolderPicker.launch(null) },
                    onUseShareMode = { fg.enableShareFallback() },
                    onSyncNow = { fg.syncNow(retryFailedOnly = false) },
                    onRetryFailed = { fg.syncNow(retryFailedOnly = true) },
                    onTogglePause = { fg.togglePause() },
                    onRequestDisconnect = { showDisconnectDialog = true }
                )
            }

            val activeConn = conn
            if (activeConn != null) {
                item {
                    Text(
                        text = "Sync & Privacy Rules",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(Dimens.RadiusCard),
                        color = VColor.Surface1,
                        border = BorderStroke(Dimens.Border, VColor.Outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FarGalleryToggleRow(
                                title = "Auto-import Photos",
                                subtitle = "JPG, PNG, WEBP, HEIC images",
                                checked = activeConn.autoImportPhotos,
                                testTag = "fg_toggle_photos",
                                onCheckedChange = { fg.updatePreferences(activeConn.copy(autoImportPhotos = it)) }
                            )
                            FarGalleryToggleRow(
                                title = "Auto-import Videos",
                                subtitle = "MP4, MKV, MOV, WEBM clips",
                                checked = activeConn.autoImportVideos,
                                testTag = "fg_toggle_videos",
                                onCheckedChange = { fg.updatePreferences(activeConn.copy(autoImportVideos = it)) }
                            )
                            FarGalleryToggleRow(
                                title = "Auto-import Audio",
                                subtitle = "MP3, M4A, WAV recordings",
                                checked = activeConn.autoImportAudio,
                                testTag = "fg_toggle_audio",
                                onCheckedChange = { fg.updatePreferences(activeConn.copy(autoImportAudio = it)) }
                            )
                            FarGalleryToggleRow(
                                title = "Auto-import Documents & Archives",
                                subtitle = "PDF, TXT, ZIP attachments in folder",
                                checked = activeConn.autoImportDocuments,
                                testTag = "fg_toggle_docs",
                                onCheckedChange = { fg.updatePreferences(activeConn.copy(autoImportDocuments = it)) }
                            )
                            FarGalleryToggleRow(
                                title = "Skip Duplicates (SHA-256)",
                                subtitle = "Prevent importing identical files twice",
                                checked = activeConn.skipDuplicates,
                                testTag = "fg_toggle_skip_dupes",
                                onCheckedChange = { fg.updatePreferences(activeConn.copy(skipDuplicates = it)) }
                            )
                            FarGalleryToggleRow(
                                title = "Preserve Original Filenames",
                                subtitle = "Keep sanitized source names in /Far-Gallery",
                                checked = activeConn.preserveFilenames,
                                testTag = "fg_toggle_filenames",
                                onCheckedChange = { fg.updatePreferences(activeConn.copy(preserveFilenames = it)) }
                            )
                            FarGalleryToggleRow(
                                title = "Preserve Timestamps & Metadata",
                                subtitle = "Keep original date order inside gallery timeline",
                                checked = activeConn.preserveMetadata,
                                testTag = "fg_toggle_metadata",
                                onCheckedChange = { fg.updatePreferences(activeConn.copy(preserveMetadata = it)) }
                            )
                            FarGalleryToggleRow(
                                title = "Require Unlock Before Processing",
                                subtitle = "Only decrypt & import while SIM Service is unlocked",
                                checked = activeConn.requireAuthBeforeProcessing,
                                testTag = "fg_toggle_require_auth",
                                onCheckedChange = { fg.updatePreferences(activeConn.copy(requireAuthBeforeProcessing = it)) }
                            )
                            FarGalleryToggleRow(
                                title = "Strip EXIF GPS on JPEG Import",
                                subtitle = "Remove location tags before encrypting photos",
                                checked = activeConn.stripExifOnImport,
                                testTag = "fg_toggle_strip_exif",
                                onCheckedChange = { fg.updatePreferences(activeConn.copy(stripExifOnImport = it)) }
                            )
                            FarGalleryToggleRow(
                                title = "Notify on Sync Result",
                                subtitle = "Show private summary notification after sync",
                                checked = activeConn.notifyOnSyncResult,
                                testTag = "fg_toggle_notify",
                                onCheckedChange = { fg.updatePreferences(activeConn.copy(notifyOnSyncResult = it)) }
                            )
                            FarGalleryToggleRow(
                                title = "Manual Sync Only",
                                subtitle = "Disable automatic & background scheduled syncs",
                                checked = activeConn.manualOnly,
                                testTag = "fg_toggle_manual_only",
                                onCheckedChange = { fg.updatePreferences(activeConn.copy(manualOnly = it)) }
                            )
                            FarGalleryToggleRow(
                                title = "Scheduled Sync on Wi-Fi Only",
                                subtitle = "Apply unmetered network rule to background jobs",
                                checked = activeConn.syncOnWifiOnly,
                                testTag = "fg_toggle_wifi_only",
                                onCheckedChange = { fg.updatePreferences(activeConn.copy(syncOnWifiOnly = it)) }
                            )
                            FarGalleryToggleRow(
                                title = "Scheduled Sync While Charging",
                                subtitle = "Run background jobs only when plugged in",
                                checked = activeConn.syncWhileChargingOnly,
                                testTag = "fg_toggle_charging_only",
                                onCheckedChange = { fg.updatePreferences(activeConn.copy(syncWhileChargingOnly = it)) }
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Sync History (${syncItems.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (syncItems.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VColor.Surface1,
                        border = BorderStroke(1.dp, VColor.Outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No Far-Gallery items synced yet. Connect a folder or share media into SIM Service to copy & encrypt files here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            } else {
                items(syncItems, key = { it.id }) { row ->
                    val targetMedia = remember(allMedia, row.localMediaId) {
                        row.localMediaId?.let { id -> allMedia.firstOrNull { it.id == id } }
                    }
                    val stateColor = when (row.syncState) {
                        FarGallerySyncItemEntity.STATE_IMPORTED -> VColor.Success
                        FarGallerySyncItemEntity.STATE_FAILED -> VColor.Danger
                        FarGallerySyncItemEntity.STATE_SKIPPED_DUPLICATE -> VColor.Warning
                        else -> VColor.TextSecondary
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VColor.Surface1,
                        border = BorderStroke(1.dp, VColor.Outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = targetMedia != null) {
                                targetMedia?.let { item ->
                                    when (item.mediaType) {
                                        "VIDEO" -> viewModel.navigateTo(Screen.VideoPlayer(item.id))
                                        "AUDIO" -> {
                                            viewModel.setActiveAudio(item)
                                            viewModel.navigateTo(Screen.AudioPlayer(item.id))
                                        }
                                        "NOTE" -> viewModel.navigateTo(Screen.NoteViewer(item.id))
                                        else -> viewModel.navigateTo(Screen.PhotoViewer(item.id))
                                    }
                                }
                            }
                            .testTag("fg_history_item_${row.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(stateColor.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = when (row.syncState) {
                                        FarGallerySyncItemEntity.STATE_IMPORTED -> "ENCRYPTED"
                                        FarGallerySyncItemEntity.STATE_SKIPPED_DUPLICATE -> "DUPE SKIP"
                                        FarGallerySyncItemEntity.STATE_FAILED -> "FAILED"
                                        else -> row.syncState
                                    },
                                    color = stateColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = row.fileName,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VColor.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(formatFileSize(row.fileSizeBytes))
                                        append(" • ")
                                        append(formatRelativeTime(row.syncedAt))
                                        if (row.errorMessage.isNotBlank()) {
                                            append(" • ")
                                            append(row.errorMessage)
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (row.errorMessage.isNotBlank()) VColor.Danger else VColor.TextSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(32.dp)) }
        }
    }

    if (showDisconnectDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectDialog = false },
            containerColor = VColor.Surface1,
            title = { Text("Disconnect Far-Gallery?", color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Disconnecting stops future syncs and revokes saved folder access. All already imported encrypted photos and videos stay safe inside /Far-Gallery and your Far-Gallery album.",
                    color = VColor.TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDisconnectDialog = false
                        fg.disconnect()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger, contentColor = Color.White),
                    modifier = Modifier.heightIn(min = Dimens.Touch).testTag("fg_confirm_disconnect_btn")
                ) {
                    Text("Disconnect")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDisconnectDialog = false },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Keep Connected")
                }
            }
        )
    }
}
