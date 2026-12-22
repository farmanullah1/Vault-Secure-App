package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.example.ui.screens.pdf.SerializedPdfController
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.thumbs.ThumbnailGenerator
import com.example.ui.thumbs.ThumbnailImage
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize

@Composable
internal fun PdfOrganizePane(
    sourcePdf: VaultMediaItem?,
    controller: SerializedPdfController?,
    pages: List<PdfPageSpec>,
    isLoadingDoc: Boolean,
    canUndo: Boolean,
    hasChanges: Boolean,
    thumbCache: MutableMap<Int, Bitmap>,
    onPickSource: () -> Unit,
    onRotateAt: (Int) -> Unit,
    onMoveLeft: (Int) -> Unit,
    onMoveRight: (Int) -> Unit,
    onDuplicateAt: (Int) -> Unit,
    onRemoveAt: (Int) -> Unit,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mono = LocalMonoFontFamily.current

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (sourcePdf == null) {
            PdfStudioEmptyPane(
                icon = Icons.Default.GridView,
                title = stringResource(R.string.pdf_studio_organize_empty_title),
                subtitle = stringResource(R.string.pdf_studio_organize_empty_desc),
                actionLabel = stringResource(R.string.pdf_studio_pick_pdf),
                onAction = onPickSource,
                actionTag = "pdf_studio_pick_organize_pdf"
            )
            return@Column
        }

        GlassPanel(radius = Dimens.RadiusCard, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = sourcePdf.fileName,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isLoadingDoc) "Loading pages…" else "${pages.size} page(s) in output",
                            fontFamily = mono,
                            style = MaterialTheme.typography.labelSmall,
                            color = VColor.AccentB
                        )
                    }
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier
                            .sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                            .testTag("pdf_studio_undo_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Undo last change",
                            tint = if (canUndo) VColor.TextPrimary else VColor.TextTertiary.copy(alpha = 0.4f)
                        )
                    }
                    IconButton(
                        onClick = onReset,
                        enabled = hasChanges,
                        modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                    ) {
                        Icon(
                            Icons.Default.RestartAlt,
                            contentDescription = "Reset pages",
                            tint = if (hasChanges) VColor.Warning else VColor.TextTertiary.copy(alpha = 0.4f)
                        )
                    }
                    IconButton(
                        onClick = onPickSource,
                        modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = "Change PDF", tint = VColor.AccentB)
                    }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val columnCount = when {
                maxWidth >= 720.dp -> 4
                maxWidth >= 480.dp -> 3
                else -> 2
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(columnCount),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                itemsIndexed(pages, key = { _, spec -> spec.uid }) { index, spec ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = VColor.Surface1,
                        border = BorderStroke(1.dp, if (spec.rotationDegrees != 0) VColor.AccentSolid else VColor.Outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(0.76f)
                                    .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                            ) {
                                PdfStudioPageThumbnail(
                                    controller = controller,
                                    pageIndex = spec.sourcePageIndex,
                                    rotationDegrees = spec.rotationDegrees,
                                    thumbCache = thumbCache,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    color = VColor.Bg.copy(alpha = 0.82f),
                                    shape = RoundedCornerShape(bottomEnd = 8.dp),
                                    modifier = Modifier.align(Alignment.TopStart)
                                ) {
                                    Text(
                                        text = buildString {
                                            append("${index + 1}")
                                            if (spec.rotationDegrees != 0) append(" • ${spec.rotationDegrees}°")
                                        },
                                        fontFamily = mono,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = VColor.TextPrimary,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { Haptics.tick(); onMoveLeft(index) },
                                    enabled = index > 0,
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Move page earlier",
                                        tint = if (index > 0) VColor.TextPrimary else VColor.TextTertiary.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { Haptics.tick(); onRotateAt(index) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.RotateRight,
                                        contentDescription = "Rotate page 90 degrees",
                                        tint = VColor.AccentSolid,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { Haptics.tick(); onMoveRight(index) },
                                    enabled = index < pages.lastIndex,
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = "Move page later",
                                        tint = if (index < pages.lastIndex) VColor.TextPrimary else VColor.TextTertiary.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                IconButton(
                                    onClick = { Haptics.tick(); onDuplicateAt(index) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                                ) {
                                    Icon(
                                        Icons.Default.ContentCopy,
                                        contentDescription = "Duplicate page",
                                        tint = VColor.TextSecondary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { Haptics.tick(); onRemoveAt(index) },
                                    enabled = pages.size > 1,
                                    modifier = Modifier
                                        .weight(1f)
                                        .sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Remove page",
                                        tint = if (pages.size > 1) VColor.Danger else VColor.TextTertiary.copy(alpha = 0.35f),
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
}
