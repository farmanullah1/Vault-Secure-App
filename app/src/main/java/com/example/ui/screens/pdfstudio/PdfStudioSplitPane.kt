package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize

@Composable
internal fun PdfSplitPane(
    sourcePdf: VaultMediaItem?,
    controller: SerializedPdfController?,
    pageCount: Int,
    isLoadingDoc: Boolean,
    thumbCache: MutableMap<Int, Bitmap>,
    selectedPreset: PdfPageRangePreset?,
    customRangeText: String,
    rangeResult: PdfPageRangeResult,
    outputMode: PdfSplitOutputMode,
    onPickSource: () -> Unit,
    onSelectPreset: (PdfPageRangePreset) -> Unit,
    onCustomRangeChange: (String) -> Unit,
    onOutputModeChange: (PdfSplitOutputMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val mono = LocalMonoFontFamily.current

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (sourcePdf == null) {
            PdfStudioEmptyPane(
                icon = Icons.Default.PictureAsPdf,
                title = stringResource(R.string.pdf_studio_split_empty_title),
                subtitle = stringResource(R.string.pdf_studio_split_empty_desc),
                actionLabel = stringResource(R.string.pdf_studio_pick_pdf),
                onAction = onPickSource,
                actionTag = "pdf_studio_pick_split_pdf"
            )
            return@Column
        }

        GlassPanel(radius = Dimens.RadiusCard, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(12.dp))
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
                        text = if (isLoadingDoc) "Opening encrypted PDF…"
                        else "$pageCount page(s) • ${formatFileSize(sourcePdf.fileSizeBytes)}",
                        fontFamily = mono,
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextSecondary
                    )
                }
                IconButton(
                    onClick = onPickSource,
                    modifier = Modifier.sizeIn(minWidth = Dimens.Touch, minHeight = Dimens.Touch)
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = stringResource(R.string.pdf_studio_change_pdf_cd), tint = VColor.AccentB)
                }
            }
        }

        GlassPanel(radius = Dimens.RadiusCard, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.pdf_studio_range_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val presets = listOf(
                        PdfPageRangePreset.ALL to "All",
                        PdfPageRangePreset.FIRST to "First",
                        PdfPageRangePreset.ODD to "Odd",
                        PdfPageRangePreset.EVEN to "Even"
                    )
                    items(presets.size) { i ->
                        val (preset, label) = presets[i]
                        FilterChip(
                            selected = selectedPreset == preset,
                            onClick = { Haptics.tick(); onSelectPreset(preset) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VColor.AccentContainer,
                                selectedLabelColor = VColor.AccentSolid
                            ),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                }
                OutlinedTextField(
                    value = customRangeText,
                    onValueChange = onCustomRangeChange,
                    label = { Text(stringResource(R.string.pdf_studio_custom_pages_hint)) },
                    singleLine = true,
                    isError = customRangeText.isNotBlank() && rangeResult is PdfPageRangeResult.Invalid,
                    supportingText = {
                        when (rangeResult) {
                            is PdfPageRangeResult.Valid -> Text(
                                "${rangeResult.indices.size} page(s) selected out of $pageCount",
                                color = VColor.AccentB
                            )
                            is PdfPageRangeResult.Invalid -> {
                                val msg = when (rangeResult.errorKind) {
                                    PdfPageRangeError.EMPTY -> "Enter a page number or range (1–$pageCount)"
                                    PdfPageRangeError.INVALID_FORMAT -> "Use format like 1-3, 5"
                                    PdfPageRangeError.OUT_OF_BOUNDS -> "Pages must be between 1 and $pageCount"
                                }
                                Text(msg, color = VColor.Danger)
                            }
                        }
                    },
                    colors = VaultThemeDefaults.outlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pdf_studio_split_range_input")
                )

                Text(
                    text = stringResource(R.string.pdf_studio_split_output_label),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PdfSplitOutputMode.entries.forEach { mode ->
                        FilterChip(
                            selected = outputMode == mode,
                            onClick = { Haptics.tick(); onOutputModeChange(mode) },
                            label = { Text(mode.label) },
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

        if (rangeResult is PdfPageRangeResult.Valid && pageCount > 0) {
            val previewIndices = rangeResult.indices.toList().take(24)
            Text(
                text = "Preview (${rangeResult.indices.size} page${if (rangeResult.indices.size == 1) "" else "s"})",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = VColor.TextSecondary
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(previewIndices.size, key = { "split_prev_${previewIndices[it]}" }) { pos ->
                    val pageIdx = previewIndices[pos]
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.5f)),
                        color = VColor.Surface1,
                        modifier = Modifier
                            .width(86.dp)
                            .aspectRatio(0.72f)
                            .clickable(onClick = {})
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            PdfStudioPageThumbnail(
                                controller = controller,
                                pageIndex = pageIdx,
                                rotationDegrees = 0,
                                thumbCache = thumbCache,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = VColor.Bg.copy(alpha = 0.8f),
                                shape = RoundedCornerShape(topStart = 8.dp),
                                modifier = Modifier.align(Alignment.BottomEnd)
                            ) {
                                Text(
                                    text = "${pageIdx + 1}",
                                    fontFamily = mono,
                                    fontSize = 11.sp,
                                    color = VColor.TextPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
