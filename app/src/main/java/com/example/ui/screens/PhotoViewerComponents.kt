package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.DiagLog
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Motion
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.util.formatFileSize
import com.example.ui.util.formatRelativeTime
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ZoomableImage(
    model: Any?,
    onZoomChange: (Boolean) -> Unit,
    onScaleChange: (Float) -> Unit = {},
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    mediaId: Long = -1L
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var loadFailed by remember(model) { mutableStateOf(false) }
    var retryNonce by remember { mutableIntStateOf(0) }
    val animScale by animateFloatAsState(scale, Motion.spring(), label = "zoom")

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { tap ->
                        if (scale > 1.05f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.8f
                            offset = (Offset(size.width / 2f, size.height / 2f) - tap) * 1.8f
                        }
                        onZoomChange(scale > 1.05f)
                        onScaleChange(scale)
                    }
                )
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val ev = awaitPointerEvent()
                        val zoom = ev.calculateZoom()
                        val pan = ev.calculatePan()
                        val newScale = (scale * zoom).coerceIn(1f, 8f)
                        if (newScale > 1f || scale > 1f) {
                            scale = newScale
                            val maxX = (size.width * (scale - 1f)) / 2f
                            val maxY = (size.height * (scale - 1f)) / 2f
                            offset = Offset(
                                (offset.x + pan.x * scale).coerceIn(-maxX, maxX),
                                (offset.y + pan.y * scale).coerceIn(-maxY, maxY)
                            )
                            ev.changes.forEach { it.consume() }
                            onZoomChange(scale > 1.05f)
                            onScaleChange(scale)
                        }
                    } while (ev.changes.any { it.pressed })

                    if (scale <= 1.02f) {
                        scale = 1f
                        offset = Offset.Zero
                        onZoomChange(false)
                        onScaleChange(1f)
                    }
                }
            }
    ) {
        key(retryNonce) {
            AsyncImage(
                model = model,
                contentDescription = stringResource(R.string.photo_protected_cd),
                contentScale = contentScale,
                onLoading = { loadFailed = false },
                onSuccess = { loadFailed = false },
                onError = {
                    loadFailed = true
                    DiagLog.w("PhotoViewer", "Image load failed id=$mediaId")
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = animScale
                        scaleY = animScale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
        }

        if (loadFailed) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(VColor.Surface1.copy(alpha = 0.9f))
                    .border(1.dp, VColor.Outline, RoundedCornerShape(20.dp))
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.BrokenImage, contentDescription = null, tint = VColor.Danger, modifier = Modifier.size(36.dp))
                Text(
                    stringResource(R.string.photo_load_error_title),
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    stringResource(R.string.photo_load_error_sub),
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = { loadFailed = false; retryNonce++ },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = com.example.ui.theme.onAccentSolid()),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("photo_retry_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.photo_action_retry))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PhotoDetailsBottomSheet(
    item: VaultMediaItem,
    linkedAlbums: List<String> = emptyList(),
    onSanitizeExif: (VaultMediaItem) -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var exifSummary by remember(item.id, item.uriString, item.fileSizeBytes) {
        mutableStateOf<com.example.security.ExifSummary?>(null)
    }
    androidx.compose.runtime.LaunchedEffect(item.id, item.uriString, item.fileSizeBytes) {
        exifSummary = com.example.security.ExifSanitizer.inspectVaultPhoto(context, item.uriString)
    }

    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    val mpLabel = remember(item.width, item.height) {
        com.example.data.health.MediaDetailFormatter.megapixelsLabel(item.width, item.height)
    }
    val ratioLabel = remember(item.width, item.height) {
        com.example.data.health.MediaDetailFormatter.aspectRatioLabel(item.width, item.height)
    }
    val orientKey = remember(item.width, item.height) {
        com.example.data.health.MediaDetailFormatter.orientationKey(item.width, item.height)
    }
    val shortHash = remember(item.contentSha256) {
        com.example.data.health.MediaDetailFormatter.shortFingerprint(item.contentSha256)
    }

    VaultModalBottomSheet(onDismissRequest = onDismiss, containerColor = VColor.Surface1) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .testTag("photo_details_sheet")
        ) {
            Text(
                androidx.compose.ui.res.stringResource(com.example.R.string.media_details_title),
                color = VColor.TextPrimary,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                com.example.ui.components.InlineMetaChip(
                    label = if (item.isEncryptedInternal) "AES-256" else item.sourceId.ifBlank { "SAF" },
                    tint = if (item.isEncryptedInternal) VColor.Success else VColor.TextSecondary
                )
                mpLabel?.let {
                    com.example.ui.components.InlineMetaChip(label = it, tint = VColor.AccentSolid)
                }
                ratioLabel?.let {
                    com.example.ui.components.InlineMetaChip(label = it, tint = VColor.AccentB)
                }
                com.example.ui.components.InlineMetaChip(
                    label = formatFileSize(item.fileSizeBytes),
                    tint = VColor.TextSecondary
                )
            }
            Spacer(Modifier.height(12.dp))
            PhotoDetailRow(androidx.compose.ui.res.stringResource(com.example.R.string.media_detail_filename), item.fileName)
            PhotoDetailRow(androidx.compose.ui.res.stringResource(com.example.R.string.media_detail_format), item.mimeType.ifBlank { "image/*" })
            if (item.width > 0 && item.height > 0) {
                val orientLabel = when (orientKey) {
                    "landscape" -> androidx.compose.ui.res.stringResource(com.example.R.string.media_orient_landscape)
                    "portrait" -> androidx.compose.ui.res.stringResource(com.example.R.string.media_orient_portrait)
                    else -> androidx.compose.ui.res.stringResource(com.example.R.string.media_orient_square)
                }
                PhotoDetailRow(
                    androidx.compose.ui.res.stringResource(com.example.R.string.media_detail_dimensions),
                    "${item.width} × ${item.height} px · $orientLabel"
                )
            }
            val dateFormatted = SimpleDateFormat("MMM d, yyyy HH:mm", Locale.getDefault()).format(Date(item.dateAdded))
            val relTime = formatRelativeTime(item.dateAdded)
            PhotoDetailRow(androidx.compose.ui.res.stringResource(com.example.R.string.media_detail_added), "$dateFormatted ($relTime)")
            if (item.originalDirectory.isNotBlank()) {
                PhotoDetailRow(androidx.compose.ui.res.stringResource(com.example.R.string.media_detail_origin), item.originalDirectory)
            }
            val allAlbumLabels = (listOf(item.folderName) + linkedAlbums).filter { it.isNotBlank() }.distinct()
            PhotoDetailRow(androidx.compose.ui.res.stringResource(com.example.R.string.media_detail_albums), allAlbumLabels.joinToString(", "))
            PhotoDetailRow(
                androidx.compose.ui.res.stringResource(com.example.R.string.media_detail_storage),
                if (item.isEncryptedInternal) androidx.compose.ui.res.stringResource(com.example.R.string.media_storage_sealed) else item.sourceId
            )
            if (shortHash != null && item.contentSha256 != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            com.example.ui.util.Haptics.tick()
                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(item.contentSha256))
                            android.widget.Toast.makeText(
                                context,
                                context.getString(com.example.R.string.media_hash_copied),
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        }
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        androidx.compose.ui.res.stringResource(com.example.R.string.media_detail_sha256),
                        color = VColor.TextSecondary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "$shortHash  ⧉",
                        color = VColor.AccentSolid,
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = com.example.ui.theme.LocalMonoFontFamily.current),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            androidx.compose.material3.Surface(
                shape = RoundedCornerShape(14.dp),
                color = VColor.Surface2,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (exifSummary?.hasGps == true) VColor.Danger.copy(alpha = 0.45f) else VColor.Outline
                ),
                modifier = Modifier.fillMaxWidth().testTag("exif_privacy_preview_card")
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val summary = exifSummary
                    if (summary == null) {
                        Text(stringResource(R.string.photo_exif_inspecting), color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall)
                    } else {
                        val gpsLabel = if (summary.hasGps && summary.latitude != null && summary.longitude != null) {
                            String.format(Locale.US, "GPS %.5f, %.5f", summary.latitude, summary.longitude)
                        } else {
                            stringResource(R.string.photo_exif_no_gps)
                        }
                        PhotoDetailRow(stringResource(R.string.photo_exif_gps_label), gpsLabel)
                        summary.cameraMakeModel?.let { PhotoDetailRow(stringResource(R.string.photo_exif_camera_label), it) }
                        summary.dateTime?.let { PhotoDetailRow(stringResource(R.string.photo_exif_captured_label), it) }
                        summary.software?.let { PhotoDetailRow(stringResource(R.string.photo_exif_software_label), it) }
                        if (!item.mimeType.contains("jpeg", ignoreCase = true) && !item.mimeType.contains("jpg", ignoreCase = true)) {
                            Text(
                                stringResource(R.string.photo_exif_non_jpeg_note),
                                color = VColor.TextTertiary,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    onDismiss()
                    onSanitizeExif(item)
                },
                colors = ButtonDefaults.buttonColors(containerColor = VColor.Surface3),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("strip_exif_button")
            ) {
                Icon(Icons.Default.LocationOff, contentDescription = null, tint = VColor.AccentB)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.photo_strip_exif_action), color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
internal fun PhotoShareWarningDialog(
    onConfirmShare: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.photo_share_warning_title), color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = { Text(stringResource(R.string.photo_share_warning_body), color = VColor.TextSecondary) },
        confirmButton = {
            TextButton(
                onClick = onConfirmShare,
                modifier = Modifier.heightIn(min = 48.dp).testTag("share_warning_confirm")
            ) {
                Text(stringResource(R.string.fm_action_continue), color = VColor.AccentA)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp).testTag("share_warning_cancel")
            ) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        },
        containerColor = VColor.Surface2,
        modifier = Modifier.testTag("share_warning_dialog")
    )
}

@Composable
private fun PhotoDetailRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = VColor.TextSecondary, style = MaterialTheme.typography.bodyMedium)
        Text(value, color = VColor.TextPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}
