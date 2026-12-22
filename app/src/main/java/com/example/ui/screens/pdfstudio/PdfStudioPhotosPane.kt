package com.example.ui.screens.pdfstudio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize

@Composable
internal fun PdfPhotosToPdfPane(
    selectedPhotos: List<VaultMediaItem>,
    config: PdfPhotoBundleConfig,
    thumbnailGenerator: ThumbnailGenerator?,
    onAddPhotos: () -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    onConfigChange: (PdfPhotoBundleConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    val mono = LocalMonoFontFamily.current

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selectedPhotos.isEmpty()) {
            PdfStudioEmptyPane(
                icon = Icons.Default.Collections,
                title = stringResource(R.string.pdf_studio_photos_empty_title),
                subtitle = stringResource(R.string.pdf_studio_photos_empty_desc),
                actionLabel = stringResource(R.string.pdf_studio_add_photos),
                onAction = onAddPhotos,
                actionTag = "pdf_studio_add_photos_btn"
            )
            return@Column
        }

        GlassPanel(radius = Dimens.RadiusCard, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${selectedPhotos.size} photo(s) → ${selectedPhotos.size} page PDF",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )
                        Text(
                            text = "${config.pageSize.label} • ${config.orientation.label} • ${config.quality.label}",
                            fontFamily = mono,
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.AccentB
                        )
                    }
                    OutlinedButton(
                        onClick = onAddPhotos,
                        modifier = Modifier
                            .heightIn(min = Dimens.Touch)
                            .testTag("pdf_studio_add_photos_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.pdf_studio_add_more))
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PdfPageSize.entries.size) { i ->
                        val sizeOpt = PdfPageSize.entries[i]
                        FilterChip(
                            selected = config.pageSize == sizeOpt,
                            onClick = { onConfigChange(config.copy(pageSize = sizeOpt)) },
                            label = { Text(sizeOpt.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VColor.AccentContainer,
                                selectedLabelColor = VColor.AccentSolid
                            ),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                    if (config.pageSize != PdfPageSize.FIT_IMAGE) {
                        items(PdfOrientation.entries.size) { i ->
                            val orient = PdfOrientation.entries[i]
                            FilterChip(
                                selected = config.orientation == orient,
                                onClick = { onConfigChange(config.copy(orientation = orient)) },
                                label = { Text(orient.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VColor.AccentContainer,
                                    selectedLabelColor = VColor.AccentSolid
                                ),
                                modifier = Modifier.heightIn(min = Dimens.Touch)
                            )
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PdfMarginPreset.entries.size) { i ->
                        val m = PdfMarginPreset.entries[i]
                        FilterChip(
                            selected = config.margin == m,
                            onClick = { onConfigChange(config.copy(margin = m)) },
                            label = { Text("Margin: ${m.label}") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VColor.AccentContainer,
                                selectedLabelColor = VColor.AccentSolid
                            ),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                    items(PdfQualityPreset.entries.size) { i ->
                        val q = PdfQualityPreset.entries[i]
                        FilterChip(
                            selected = config.quality == q,
                            onClick = { onConfigChange(config.copy(quality = q)) },
                            label = { Text(q.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VColor.AccentContainer,
                                selectedLabelColor = VColor.AccentSolid
                            ),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            itemsIndexed(selectedPhotos, key = { _, item -> "photo_${item.id}" }) { index, photo ->
                GlassPanel(radius = 14.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(VColor.Surface2)
                        ) {
                            ThumbnailImage(
                                item = photo,
                                thumbnailGenerator = thumbnailGenerator,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Page ${index + 1} • ${photo.fileName}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = VColor.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatFileSize(photo.fileSizeBytes),
                                fontFamily = mono,
                                style = MaterialTheme.typography.labelSmall,
                                color = VColor.TextSecondary
                            )
                        }
                        IconButton(
                            onClick = { Haptics.tick(); onMoveUp(index) },
                            enabled = index > 0,
                            modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                        ) {
                            Icon(
                                Icons.Default.ArrowUpward,
                                contentDescription = "Move photo up",
                                tint = if (index > 0) VColor.TextPrimary else VColor.TextTertiary.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { Haptics.tick(); onMoveDown(index) },
                            enabled = index < selectedPhotos.lastIndex,
                            modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                        ) {
                            Icon(
                                Icons.Default.ArrowDownward,
                                contentDescription = "Move photo down",
                                tint = if (index < selectedPhotos.lastIndex) VColor.TextPrimary else VColor.TextTertiary.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { Haptics.tick(); onRemove(index) },
                            modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Remove photo",
                                tint = VColor.Danger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
