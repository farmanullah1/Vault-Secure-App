package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.VaultMediaItem
import com.example.ui.screens.pdf.PdfPageRangeError
import com.example.ui.screens.pdf.PdfPageRangePreset
import com.example.ui.screens.pdf.PdfPageRangeResult
import com.example.ui.screens.pdf.SerializedPdfController
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize

@Composable
internal fun PdfMergePane(
    selectedPdfs: List<VaultMediaItem>,
    pageCounts: Map<Long, Int?>,
    onAddPdfs: () -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onRemove: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val mono = LocalMonoFontFamily.current
    val totalKnownPages = selectedPdfs.sumOf { pageCounts[it.id] ?: 0 }
    val allCountsLoaded = selectedPdfs.isNotEmpty() && selectedPdfs.all { pageCounts.containsKey(it.id) }
    val totalSizeBytes = selectedPdfs.sumOf { it.fileSizeBytes }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (selectedPdfs.isEmpty()) {
            PdfStudioEmptyPane(
                icon = Icons.AutoMirrored.Filled.MergeType,
                title = stringResource(R.string.pdf_studio_merge_empty_title),
                subtitle = stringResource(R.string.pdf_studio_merge_empty_desc),
                actionLabel = stringResource(R.string.pdf_studio_add_pdfs),
                onAction = onAddPdfs,
                actionTag = "pdf_studio_add_merge_pdfs"
            )
        } else {
            GlassPanel(
                radius = Dimens.RadiusCard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${selectedPdfs.size} PDF(s) queued",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )
                        Text(
                            text = buildString {
                                if (totalKnownPages > 0) append("$totalKnownPages pages")
                                else if (!allCountsLoaded) append("Counting pages…")
                                else append("Pages ready")
                                append(" • ${formatFileSize(totalSizeBytes)}")
                            },
                            fontFamily = mono,
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.AccentB
                        )
                    }
                    OutlinedButton(
                        onClick = onAddPdfs,
                        modifier = Modifier
                            .heightIn(min = Dimens.Touch)
                            .testTag("pdf_studio_add_merge_pdfs")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.pdf_studio_add_more))
                    }
                }
            }

            if (selectedPdfs.size < 2) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = VColor.AccentContainer,
                    border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.pdf_studio_merge_need_two),
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(selectedPdfs, key = { _, item -> "merge_${item.id}" }) { index, item ->
                    val count = pageCounts[item.id]
                    GlassPanel(radius = 16.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(VColor.AccentContainer)
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    fontFamily = mono,
                                    fontWeight = FontWeight.Bold,
                                    color = VColor.AccentSolid,
                                    fontSize = 13.sp
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.fileName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = VColor.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        if (count != null) append("$count page(s) • ")
                                        append(formatFileSize(item.fileSizeBytes))
                                        append(" • ${item.folderName}")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VColor.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { Haptics.tick(); onMoveUp(index) },
                                enabled = index > 0,
                                modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                            ) {
                                Icon(
                                    Icons.Default.ArrowUpward,
                                    contentDescription = "Move PDF up",
                                    tint = if (index > 0) VColor.TextPrimary else VColor.TextTertiary.copy(alpha = 0.4f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { Haptics.tick(); onMoveDown(index) },
                                enabled = index < selectedPdfs.lastIndex,
                                modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                            ) {
                                Icon(
                                    Icons.Default.ArrowDownward,
                                    contentDescription = "Move PDF down",
                                    tint = if (index < selectedPdfs.lastIndex) VColor.TextPrimary else VColor.TextTertiary.copy(alpha = 0.4f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { Haptics.tick(); onRemove(index) },
                                modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Remove PDF",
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
}

@Composable
internal fun PdfStudioEmptyPane(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    actionTag: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassPanel(radius = Dimens.RadiusCard, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    com.example.ui.theme.VaultAuroraHalo(
                        pulse = false,
                        modifier = Modifier.size(156.dp)
                    )
                    com.example.ui.components.VaultArtworkImage(
                        resId = R.drawable.img_empty_pdf_studio_minimal_1798633857770,
                        contentDescription = title,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier
                            .width(172.dp)
                            .height(122.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = onAccentSolid()
                    ),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag(actionTag)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(actionLabel)
                }
            }
        }
    }
}
