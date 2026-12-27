package com.example.ui.screens.pdfstudio

import android.content.Context
import androidx.compose.runtime.Composable
import com.example.core.DiagLog
import com.example.data.model.VaultMediaItem
import com.example.security.VaultCustomizationState
import com.example.security.VaultCustomizationRules
import com.example.ui.components.TransientMessenger
import com.example.ui.screens.pdf.PdfPageRangeResult
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
internal fun PdfStudioDialogsHost(
    context: Context,
    scope: CoroutineScope,
    viewModel: VaultViewModel,
    messenger: TransientMessenger,
    customization: VaultCustomizationState,
    activeMode: PdfStudioMode,
    availablePdfs: List<VaultMediaItem>,
    availablePhotos: List<VaultMediaItem>,
    availableFolders: List<String>,
    mergeIds: List<Long>,
    onMergeIdsChange: (List<Long>) -> Unit,
    splitSourceId: Long?,
    onSplitSourceSelected: (Long?) -> Unit,
    organizeSourceId: Long?,
    onOrganizeSourceSelected: (Long?) -> Unit,
    photoIds: List<Long>,
    onPhotoIdsChange: (List<Long>) -> Unit,
    mergePdfs: List<VaultMediaItem>,
    splitPdf: VaultMediaItem?,
    splitRangeResult: PdfPageRangeResult,
    splitOutputMode: PdfSplitOutputMode,
    organizePdf: VaultMediaItem?,
    organizePages: List<PdfPageSpec>,
    selectedPhotos: List<VaultMediaItem>,
    photoConfig: PdfPhotoBundleConfig,
    firstSourceName: String?,
    initialFolder: String,
    showPicker: Boolean,
    onDismissPicker: () -> Unit,
    showExportDialog: Boolean,
    onDismissExportDialog: () -> Unit,
    exportProgress: PdfComposeProgress?,
    onSetExportProgress: (PdfComposeProgress?) -> Unit,
    exportJob: Job?,
    onSetExportJob: (Job?) -> Unit,
    onSetInlineError: (String?) -> Unit,
    onSetLastSavedSummary: (Pair<String, Long?>?) -> Unit
) {
    if (showPicker) {
        val isPhotoMode = activeMode == PdfStudioMode.PHOTOS_TO_PDF
        val isMulti = activeMode == PdfStudioMode.MERGE || isPhotoMode
        val initIds = when (activeMode) {
            PdfStudioMode.MERGE -> mergeIds.toSet()
            PdfStudioMode.SPLIT -> setOfNotNull(splitSourceId)
            PdfStudioMode.ORGANIZE -> setOfNotNull(organizeSourceId)
            PdfStudioMode.PHOTOS_TO_PDF -> photoIds.toSet()
        }
        PdfStudioMediaPickerDialog(
            title = if (isPhotoMode) "Select Vault Photos" else if (isMulti) "Select PDFs to Merge" else "Select Source PDF",
            items = if (isPhotoMode) availablePhotos else availablePdfs,
            multiSelect = isMulti,
            initiallySelectedIds = initIds,
            showPhotoThumbnails = isPhotoMode,
            thumbnailGenerator = viewModel.repository.thumbnailGenerator,
            onConfirm = { ids ->
                onDismissPicker()
                onSetInlineError(null)
                when (activeMode) {
                    PdfStudioMode.MERGE -> {
                        val kept = mergeIds.filter { it in ids }
                        val added = ids.filter { it !in kept }
                        onMergeIdsChange(kept + added)
                    }
                    PdfStudioMode.SPLIT -> onSplitSourceSelected(ids.firstOrNull())
                    PdfStudioMode.ORGANIZE -> onOrganizeSourceSelected(ids.firstOrNull())
                    PdfStudioMode.PHOTOS_TO_PDF -> {
                        val kept = photoIds.filter { it in ids }
                        val added = ids.filter { it !in kept }
                        onPhotoIdsChange(kept + added)
                    }
                }
            },
            onDismiss = onDismissPicker
        )
    }

    if (showExportDialog) {
        val allowReplace = activeMode == PdfStudioMode.ORGANIZE ||
            (activeMode == PdfStudioMode.SPLIT && splitOutputMode == PdfSplitOutputMode.SINGLE_FILE)
        val baseSuggested = PdfStudioHelpers.defaultOutputName(activeMode, firstSourceName)
        PdfStudioExportDialog(
            mode = activeMode,
            suggestedFileName = VaultCustomizationRules.formatExportName(
                customization.exportFilePrefix,
                baseSuggested.removeSuffix(".pdf"),
                "pdf"
            ),
            availableFolders = availableFolders,
            initialFolder = initialFolder,
            allowReplaceOriginal = allowReplace,
            splitOutputMode = splitOutputMode,
            defaultWatermarkText = customization.watermarkCustomText,
            onConfirm = { outputName, folder, replaceOrig, watermark ->
                onDismissExportDialog()
                onSetInlineError(null)
                onSetExportProgress(PdfComposeProgress(0, 1, "Preparing encrypted stream…"))
                val modeSnapshot = activeMode
                onSetExportJob(scope.launch {
                    try {
                        val result = executePdfStudioExport(
                            context = context,
                            repository = viewModel.repository,
                            mode = modeSnapshot,
                            outputName = outputName,
                            folder = folder,
                            replaceOriginal = replaceOrig,
                            watermark = watermark,
                            mergePdfs = mergePdfs,
                            splitPdf = splitPdf,
                            splitRangeResult = splitRangeResult,
                            splitOutputMode = splitOutputMode,
                            organizePdf = organizePdf,
                            organizePages = organizePages,
                            selectedPhotos = selectedPhotos,
                            photoConfig = photoConfig,
                            onProgress = onSetExportProgress
                        )
                        onSetLastSavedSummary(result.summaryText to result.openMediaId)
                        messenger.show(result.toastMessage)
                    } catch (ce: CancellationException) {
                        messenger.show("PDF export canceled")
                        throw ce
                    } catch (e: Exception) {
                        DiagLog.e("PdfStudio", "Export failed mode=$modeSnapshot", e)
                        onSetInlineError("Export failed: ${e.localizedMessage ?: "Unexpected PDF error"}")
                    } finally {
                        onSetExportProgress(null)
                        onSetExportJob(null)
                    }
                })
            },
            onDismiss = onDismissExportDialog
        )
    }

    exportProgress?.let { progress ->
        PdfStudioProgressDialog(
            progress = progress,
            onCancel = {
                exportJob?.cancel()
                onSetExportProgress(null)
            }
        )
    }
}
