package com.example.ui.screens.pdfstudio

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.VaultMediaItem
import com.example.data.repository.VaultRepository
import com.example.ui.screens.pdf.PdfPageRangeResult
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics

internal data class PdfStudioExportResult(
    val summaryText: String,
    val openMediaId: Long?,
    val toastMessage: String
)

internal suspend fun executePdfStudioExport(
    context: Context,
    repository: VaultRepository,
    mode: PdfStudioMode,
    outputName: String,
    folder: String,
    replaceOriginal: Boolean,
    watermark: String,
    mergePdfs: List<VaultMediaItem>,
    splitPdf: VaultMediaItem?,
    splitRangeResult: PdfPageRangeResult,
    splitOutputMode: PdfSplitOutputMode,
    organizePdf: VaultMediaItem?,
    organizePages: List<PdfPageSpec>,
    selectedPhotos: List<VaultMediaItem>,
    photoConfig: PdfPhotoBundleConfig,
    onProgress: (PdfComposeProgress) -> Unit
): PdfStudioExportResult = when (mode) {
    PdfStudioMode.MERGE -> {
        val bytes = PdfStudioEngine.composeMergePdf(
            context = context,
            sources = mergePdfs,
            watermarkText = watermark,
            onProgress = onProgress
        )
        val savedId = repository.saveComposedPdf(
            pdfBytes = bytes,
            fileName = outputName,
            folderName = folder,
            extraTags = listOf("merged", "pdf-studio")
        )
        PdfStudioExportResult(
            summaryText = "Saved '$outputName' (merged ${mergePdfs.size} PDFs)",
            openMediaId = savedId,
            toastMessage = "Encrypted merged PDF saved"
        )
    }
    PdfStudioMode.SPLIT -> {
        val src = splitPdf ?: error("No source PDF selected")
        val validRange = splitRangeResult as? PdfPageRangeResult.Valid
            ?: error("Invalid page range")
        val outputs = PdfStudioEngine.splitPdf(
            context = context,
            source = src,
            selectedIndices = validRange.indices.toList(),
            outputMode = splitOutputMode,
            baseOutputName = outputName,
            watermarkText = watermark,
            onProgress = onProgress
        )
        val savedIds = outputs.mapIndexed { idx, out ->
            onProgress(PdfComposeProgress(idx + 1, outputs.size, "Encrypting ${out.fileName}"))
            repository.saveComposedPdf(
                pdfBytes = out.bytes,
                fileName = out.fileName,
                folderName = folder,
                directoryId = src.directoryId,
                extraTags = listOf("split", "pdf-studio"),
                replaceTarget = if (replaceOriginal && outputs.size == 1) src else null
            )
        }
        val summary = if (savedIds.size == 1) {
            "Saved '${outputs.first().fileName}' (${outputs.first().pageCount} page(s))"
        } else {
            "Saved ${savedIds.size} split PDFs into '$folder'"
        }
        PdfStudioExportResult(
            summaryText = summary,
            openMediaId = savedIds.firstOrNull(),
            toastMessage = "Encrypted split complete"
        )
    }
    PdfStudioMode.ORGANIZE -> {
        val src = organizePdf ?: error("No source PDF selected")
        val bytes = PdfStudioEngine.composePdfFromPages(
            context = context,
            sourcesById = mapOf(src.id to src),
            pages = organizePages,
            watermarkText = watermark,
            onProgress = onProgress
        )
        val savedId = repository.saveComposedPdf(
            pdfBytes = bytes,
            fileName = outputName,
            folderName = folder,
            directoryId = src.directoryId,
            extraTags = listOf("organized", "pdf-studio"),
            replaceTarget = if (replaceOriginal) src else null
        )
        PdfStudioExportResult(
            summaryText = "Saved '$outputName' (${organizePages.size} page(s))",
            openMediaId = savedId,
            toastMessage = if (replaceOriginal) "Original PDF updated securely" else "Saved organized PDF copy"
        )
    }
    PdfStudioMode.PHOTOS_TO_PDF -> {
        val bytes = PdfStudioEngine.composePdfFromPhotos(
            context = context,
            photos = selectedPhotos,
            config = photoConfig,
            watermarkText = watermark,
            onProgress = onProgress
        )
        val savedId = repository.saveComposedPdf(
            pdfBytes = bytes,
            fileName = outputName,
            folderName = folder,
            extraTags = listOf("photo-bundle", "pdf-studio")
        )
        PdfStudioExportResult(
            summaryText = "Created '$outputName' (${selectedPhotos.size} page(s))",
            openMediaId = savedId,
            toastMessage = "Encrypted photo PDF created"
        )
    }
}

@Composable
internal fun PdfStudioBottomDock(
    exportActionLabel: String,
    canExport: Boolean,
    onExportClick: () -> Unit
) {
    GlassPanel(
        radius = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .background(VColor.Surface1)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "100% Offline • Encrypted",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = VColor.AccentB
                )
                Text(
                    text = "Saves directly to vblob:// vault",
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Button(
                onClick = { Haptics.tick(); onExportClick() },
                enabled = canExport,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = onAccentSolid()
                ),
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("pdf_studio_export_cta")
            ) {
                Text(exportActionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
internal fun PdfStudioStatusBanners(
    inlineError: String?,
    lastSavedSummary: Pair<String, Long?>?,
    onDismissError: () -> Unit,
    onOpenSavedPdf: (Long) -> Unit,
    onDismissSaved: () -> Unit
) {
    inlineError?.let { msg ->
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = VColor.Danger.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, VColor.Danger.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(msg, style = MaterialTheme.typography.bodySmall, color = VColor.TextPrimary, modifier = Modifier.weight(1f))
                TextButton(onClick = onDismissError) { Text("Dismiss", color = VColor.Danger) }
            }
        }
    }
    lastSavedSummary?.let { (summaryText, openId) ->
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = VColor.Success.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, VColor.Success.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth().testTag("pdf_studio_saved_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VColor.Success, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = summaryText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = VColor.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (openId != null) {
                    TextButton(
                        onClick = { onOpenSavedPdf(openId) },
                        modifier = Modifier.heightIn(min = Dimens.Touch).testTag("pdf_studio_open_result_btn")
                    ) {
                        Text("Open", color = VColor.Success, fontWeight = FontWeight.Bold)
                    }
                }
                TextButton(onClick = onDismissSaved) {
                    Text("Hide", color = VColor.TextSecondary)
                }
            }
        }
    }
}

@Composable
internal fun PdfStudioModeSelectorBar(
    activeMode: PdfStudioMode,
    onSelectMode: (PdfStudioMode) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 6.dp)
    ) {
        val modeItems = listOf(
            Triple(PdfStudioMode.MERGE, Icons.AutoMirrored.Filled.MergeType, "pdf_studio_tab_merge"),
            Triple(PdfStudioMode.SPLIT, Icons.Default.ContentCut, "pdf_studio_tab_split"),
            Triple(PdfStudioMode.ORGANIZE, Icons.Default.GridView, "pdf_studio_tab_organize"),
            Triple(PdfStudioMode.PHOTOS_TO_PDF, Icons.Default.Collections, "pdf_studio_tab_photos")
        )
        items(modeItems.size) { i ->
            val (mode, icon, tag) = modeItems[i]
            val modeLabel = androidx.compose.ui.res.stringResource(
                when (mode) {
                    PdfStudioMode.MERGE -> com.example.R.string.pdf_studio_merge
                    PdfStudioMode.SPLIT -> com.example.R.string.pdf_studio_split
                    PdfStudioMode.ORGANIZE -> com.example.R.string.pdf_studio_organize
                    PdfStudioMode.PHOTOS_TO_PDF -> com.example.R.string.pdf_studio_photos_to_pdf
                }
            )
            FilterChip(
                selected = activeMode == mode,
                onClick = { Haptics.tick(); onSelectMode(mode) },
                leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                label = { Text(modeLabel, fontWeight = FontWeight.SemiBold) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = VColor.AccentContainer,
                    selectedLabelColor = VColor.AccentSolid,
                    selectedLeadingIconColor = VColor.AccentSolid
                ),
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag(tag)
            )
        }
    }
}
