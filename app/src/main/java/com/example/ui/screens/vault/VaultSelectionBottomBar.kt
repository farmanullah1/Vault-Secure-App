package com.example.ui.screens.vault

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DriveFileMove
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.AddLink
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics

@Composable
internal fun VaultSelectionBottomBar(
    hasSelectedPhotos: Boolean,
    selectedCount: Int = 0,
    selectedTotalBytes: Long = 0L,
    onTag: () -> Unit,
    onMoveAlbum: () -> Unit,
    onLinkAlbum: () -> Unit = {},
    onFavorite: () -> Unit,
    onScrubExif: () -> Unit,
    onBatchStudio: (() -> Unit)? = null,
    onSetExpiry: (() -> Unit)? = null,
    onExport: () -> Unit,
    onTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp)
            .testTag("gallery_batch_action_bar")
    ) {
        GlassPanel(radius = 24.dp, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (selectedCount > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = androidx.compose.ui.res.stringResource(
                                com.example.R.string.batch_selected_summary_fmt,
                                selectedCount,
                                com.example.ui.util.formatFileSize(selectedTotalBytes)
                            ),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = VColor.TextPrimary
                        )
                        Text(
                            text = androidx.compose.ui.res.stringResource(com.example.R.string.batch_undo_hint),
                            fontSize = 11.sp,
                            color = VColor.TextSecondary
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BatchBarButton(
                        icon = Icons.AutoMirrored.Filled.Label,
                        label = androidx.compose.ui.res.stringResource(com.example.R.string.batch_action_tag),
                        tint = VColor.AccentSolid,
                        tag = "batch_bar_tag_button",
                        onClick = onTag
                    )
                    BatchBarButton(
                        icon = Icons.AutoMirrored.Filled.DriveFileMove,
                        label = androidx.compose.ui.res.stringResource(com.example.R.string.batch_action_move),
                        tint = VColor.AccentSolid,
                        tag = "batch_bar_move_button",
                        onClick = onMoveAlbum
                    )
                    BatchBarButton(
                        icon = Icons.Default.AddLink,
                        label = androidx.compose.ui.res.stringResource(com.example.R.string.batch_action_link),
                        tint = VColor.AccentB,
                        tag = "selection_link_button",
                        onClick = onLinkAlbum
                    )
                    BatchBarButton(
                        icon = Icons.Default.Favorite,
                        label = androidx.compose.ui.res.stringResource(com.example.R.string.batch_action_favorite),
                        tint = VColor.AccentB,
                        tag = "batch_bar_favorite_button",
                        onClick = onFavorite
                    )
                    if (hasSelectedPhotos) {
                        BatchBarButton(
                            icon = Icons.Default.LocationOff,
                            label = androidx.compose.ui.res.stringResource(com.example.R.string.batch_action_exif),
                            tint = VColor.AccentSolid,
                            tag = "batch_bar_exif_button",
                            onClick = onScrubExif
                        )
                        if (onBatchStudio != null) {
                            BatchBarButton(
                                icon = Icons.Default.AutoAwesome,
                                label = androidx.compose.ui.res.stringResource(com.example.R.string.batch_action_studio),
                                tint = VColor.AccentB,
                                tag = "batch_bar_studio_button",
                                onClick = onBatchStudio
                            )
                        }
                    }
                    if (onSetExpiry != null) {
                        BatchBarButton(
                            icon = Icons.Default.Timer,
                            label = androidx.compose.ui.res.stringResource(com.example.R.string.batch_action_timer),
                            tint = VColor.Warning,
                            tag = "batch_bar_timer_button",
                            onClick = onSetExpiry
                        )
                    }
                    BatchBarButton(
                        icon = Icons.Default.FileDownload,
                        label = androidx.compose.ui.res.stringResource(com.example.R.string.batch_action_export),
                        tint = VColor.TextPrimary,
                        tag = "batch_bar_export_button",
                        onClick = onExport
                    )
                    BatchBarButton(
                        icon = Icons.Default.Delete,
                        label = androidx.compose.ui.res.stringResource(com.example.R.string.batch_action_trash),
                        tint = VColor.Danger,
                        tag = "batch_bar_trash_button",
                        onClick = onTrash
                    )
                }
            }
        }
    }
}

@Composable
private fun BatchBarButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .widthIn(min = 56.dp)
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable {
                Haptics.tick()
                onClick()
            }
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(tag)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(3.dp))
        Text(label, fontSize = 11.sp, color = tint, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}
