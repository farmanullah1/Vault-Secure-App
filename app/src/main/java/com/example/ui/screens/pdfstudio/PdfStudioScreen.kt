package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DiagLog
import com.example.data.files.FileFormatHelper
import com.example.data.files.FileKind
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.components.VaultScreenScaffold
import com.example.ui.screens.pdf.PdfOpenResult
import com.example.ui.screens.pdf.PdfPageRangeParser
import com.example.ui.screens.pdf.PdfPageRangePreset
import com.example.ui.screens.pdf.PdfPageRangeResult
import com.example.ui.screens.pdf.SerializedPdfController
import com.example.ui.screens.pdf.openSerializedPdfController
import com.example.security.LocalVaultCustomization
import com.example.security.VaultCustomizationRules
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.viewmodel.Screen
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@Composable
fun PdfStudioScreen(
    viewModel: VaultViewModel,
    initialModeKey: String = "MERGE",
    preselectedIds: List<Long> = emptyList(),
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messenger = LocalTransientMessenger.current
    val customization = LocalVaultCustomization.current
    val allMedia by viewModel.allMedia.collectAsState()

    val availablePdfs = remember(allMedia) {
        allMedia.filter { FileFormatHelper.classify(it) == FileKind.PDF }
    }
    val availablePhotos = remember(allMedia) {
        allMedia.filter { it.mediaType == MediaType.PHOTO.name }
    }
    val availableFolders = remember(allMedia) {
        allMedia.map { it.folderName }.filter { it.isNotBlank() }.distinct().sorted()
    }

    var activeMode by remember(initialModeKey) {
        mutableStateOf(PdfStudioMode.fromKey(initialModeKey))
    }

    // Independent per-mode state preserved across mode switches
    var mergeIds by remember {
        mutableStateOf(
            if (PdfStudioMode.fromKey(initialModeKey) == PdfStudioMode.MERGE) preselectedIds.distinct()
            else emptyList()
        )
    }
    var splitSourceId by remember {
        mutableStateOf(
            if (PdfStudioMode.fromKey(initialModeKey) == PdfStudioMode.SPLIT) preselectedIds.firstOrNull()
            else null
        )
    }
    var organizeSourceId by remember {
        mutableStateOf(
            if (PdfStudioMode.fromKey(initialModeKey) == PdfStudioMode.ORGANIZE) preselectedIds.firstOrNull()
            else null
        )
    }
    var photoIds by remember {
        mutableStateOf(
            if (PdfStudioMode.fromKey(initialModeKey) == PdfStudioMode.PHOTOS_TO_PDF) preselectedIds.distinct()
            else emptyList()
        )
    }

    val mediaById = remember(allMedia) { allMedia.associateBy { it.id } }
    val mergePdfs = remember(mergeIds, mediaById) { mergeIds.mapNotNull { mediaById[it] } }
    val splitPdf = remember(splitSourceId, mediaById) { splitSourceId?.let { mediaById[it] } }
    val organizePdf = remember(organizeSourceId, mediaById) { organizeSourceId?.let { mediaById[it] } }
    val selectedPhotos = remember(photoIds, mediaById) { photoIds.mapNotNull { mediaById[it] } }

    // Async PDF page count probing for Merge mode
    val probedPageCounts = remember { mutableStateMapOf<Long, Int?>() }
    LaunchedEffect(mergeIds) {
        mergeIds.forEach { id ->
            if (!probedPageCounts.containsKey(id)) {
                val item = mediaById[id] ?: return@forEach
                probedPageCounts[id] = PdfStudioEngine.probePageCount(context, item)
            }
        }
    }

    // Active single-PDF controller for Split or Organize previews
    val previewSource = when (activeMode) {
        PdfStudioMode.SPLIT -> splitPdf
        PdfStudioMode.ORGANIZE -> organizePdf
        else -> null
    }
    var previewController by remember { mutableStateOf<SerializedPdfController?>(null) }
    var previewPageCount by remember { mutableIntStateOf(0) }
    var isLoadingPreview by remember { mutableStateOf(false) }
    val thumbCache = remember(previewSource?.id) { mutableStateMapOf<Int, Bitmap>() }

    // Split state
    var selectedPreset by remember { mutableStateOf<PdfPageRangePreset?>(PdfPageRangePreset.ALL) }
    var customRangeText by remember(splitSourceId) { mutableStateOf("") }
    var splitOutputMode by remember { mutableStateOf(PdfSplitOutputMode.SINGLE_FILE) }

    // Organize state + Undo stack
    var organizePages by remember(organizeSourceId) { mutableStateOf<List<PdfPageSpec>>(emptyList()) }
    var organizeUndoStack by remember(organizeSourceId) { mutableStateOf<List<List<PdfPageSpec>>>(emptyList()) }
    var originalOrganizePages by remember(organizeSourceId) { mutableStateOf<List<PdfPageSpec>>(emptyList()) }

    // Photo->PDF config
    var photoConfig by remember { mutableStateOf(PdfPhotoBundleConfig()) }

    // Dialog / Export / Completion state
    var showPicker by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableStateOf<PdfComposeProgress?>(null) }
    var exportJob by remember { mutableStateOf<Job?>(null) }
    var lastSavedSummary by remember { mutableStateOf<Pair<String, Long?>?>(null) }
    var inlineError by remember { mutableStateOf<String?>(null) }

    DisposableEffect(previewSource?.id, previewSource?.uriString) {
        val target = previewSource
        if (target == null) {
            previewController = null
            previewPageCount = 0
            isLoadingPreview = false
            return@DisposableEffect onDispose {}
        }
        isLoadingPreview = true
        inlineError = null
        val job = scope.launch {
            when (val res = openSerializedPdfController(context, target)) {
                is PdfOpenResult.Ready -> {
                    previewController = res.controller
                    previewPageCount = res.controller.pageCount
                    isLoadingPreview = false
                    if (activeMode == PdfStudioMode.ORGANIZE && organizePages.isEmpty()) {
                        val initial = PdfStudioHelpers.buildPageSpecs(target.id, res.controller.pageCount)
                        originalOrganizePages = initial
                        organizePages = initial
                    }
                    if (activeMode == PdfStudioMode.SPLIT && customRangeText.isBlank()) {
                        customRangeText = if (res.controller.pageCount > 1) "1-${res.controller.pageCount}" else "1"
                        selectedPreset = PdfPageRangePreset.ALL
                    }
                }
                is PdfOpenResult.Failed -> {
                    isLoadingPreview = false
                    inlineError = "Could not open '${target.fileName}': ${res.message}"
                }
            }
        }
        onDispose {
            job.cancel()
            thumbCache.clear()
            previewController?.closeAsync()
            previewController = null
        }
    }

    val splitRangeResult = remember(customRangeText, selectedPreset, previewPageCount) {
        if (previewPageCount <= 0) {
            PdfPageRangeResult.Invalid(com.example.ui.screens.pdf.PdfPageRangeError.EMPTY)
        } else if (customRangeText.isNotBlank()) {
            PdfPageRangeParser.parseCustom(customRangeText, previewPageCount)
        } else if (selectedPreset != null) {
            PdfPageRangeResult.Valid(PdfPageRangeParser.resolvePreset(selectedPreset!!, 0, previewPageCount))
        } else {
            PdfPageRangeResult.Invalid(com.example.ui.screens.pdf.PdfPageRangeError.EMPTY)
        }
    }

    fun pushOrganizeEdit(next: List<PdfPageSpec>) {
        if (next == organizePages) return
        organizeUndoStack = (organizeUndoStack + listOf(organizePages)).takeLast(30)
        organizePages = next
    }

    val canExport = when (activeMode) {
        PdfStudioMode.MERGE -> mergePdfs.size >= 2
        PdfStudioMode.SPLIT -> splitPdf != null && splitRangeResult is PdfPageRangeResult.Valid
        PdfStudioMode.ORGANIZE -> organizePdf != null && organizePages.isNotEmpty()
        PdfStudioMode.PHOTOS_TO_PDF -> selectedPhotos.isNotEmpty()
    } && exportProgress == null

    val exportActionLabel = when (activeMode) {
        PdfStudioMode.MERGE -> "Merge ${mergePdfs.size} PDFs"
        PdfStudioMode.SPLIT -> {
            val count = (splitRangeResult as? PdfPageRangeResult.Valid)?.indices?.size ?: 0
            if (splitOutputMode == PdfSplitOutputMode.PER_PAGE) "Split into $count PDFs"
            else "Extract $count Page(s)"
        }
        PdfStudioMode.ORGANIZE -> "Save ${organizePages.size} Page(s)"
        PdfStudioMode.PHOTOS_TO_PDF -> "Build PDF (${selectedPhotos.size})"
    }

    val firstSourceName = when (activeMode) {
        PdfStudioMode.MERGE -> mergePdfs.firstOrNull()?.fileName
        PdfStudioMode.SPLIT -> splitPdf?.fileName
        PdfStudioMode.ORGANIZE -> organizePdf?.fileName
        PdfStudioMode.PHOTOS_TO_PDF -> selectedPhotos.firstOrNull()?.fileName
    }
    val initialFolder = customization.exportDefaultFolder.ifBlank {
        when (activeMode) {
            PdfStudioMode.MERGE -> mergePdfs.firstOrNull()?.folderName
            PdfStudioMode.SPLIT -> splitPdf?.folderName
            PdfStudioMode.ORGANIZE -> organizePdf?.folderName
            PdfStudioMode.PHOTOS_TO_PDF -> selectedPhotos.firstOrNull()?.folderName
        }.orEmpty().ifBlank { "Default" }
    }

    BackHandler {
        when {
            exportProgress != null -> {
                exportJob?.cancel()
                exportProgress = null
            }
            showExportDialog -> showExportDialog = false
            showPicker -> showPicker = false
            else -> onBack()
        }
    }

    VaultScreenScaffold(
        title = stringResource(R.string.pdf_studio_title),
        subtitle = stringResource(R.string.pdf_studio_subtitle),
        onBack = onBack,
        bottomBar = {
            PdfStudioBottomDock(
                exportActionLabel = exportActionLabel,
                canExport = canExport,
                onExportClick = { showExportDialog = true }
            )
        }
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 900.dp)
                    .fillMaxSize()
                    .padding(horizontal = Dimens.EdgeMargin)
                    .testTag("pdf_studio_screen"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PdfStudioModeSelectorBar(
                    activeMode = activeMode,
                    onSelectMode = { mode ->
                        activeMode = mode
                        inlineError = null
                    }
                )

                PdfStudioStatusBanners(
                    inlineError = inlineError,
                    lastSavedSummary = lastSavedSummary,
                    onDismissError = { inlineError = null },
                    onOpenSavedPdf = { openId -> viewModel.navigateTo(Screen.PdfViewer(openId)) },
                    onDismissSaved = { lastSavedSummary = null }
                )

                AnimatedContent(
                    targetState = activeMode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "pdf_studio_mode_content",
                    modifier = Modifier.weight(1f)
                ) { mode ->
                    when (mode) {
                        PdfStudioMode.MERGE -> PdfMergePane(
                            selectedPdfs = mergePdfs,
                            pageCounts = probedPageCounts,
                            onAddPdfs = { showPicker = true },
                            onMoveUp = { idx -> mergeIds = PdfStudioHelpers.moveItem(mergeIds, idx, idx - 1) },
                            onMoveDown = { idx -> mergeIds = PdfStudioHelpers.moveItem(mergeIds, idx, idx + 1) },
                            onRemove = { idx -> mergeIds = mergeIds.filterIndexed { i, _ -> i != idx } }
                        )
                        PdfStudioMode.SPLIT -> PdfSplitPane(
                            sourcePdf = splitPdf,
                            controller = previewController,
                            pageCount = previewPageCount,
                            isLoadingDoc = isLoadingPreview,
                            thumbCache = thumbCache,
                            selectedPreset = selectedPreset,
                            customRangeText = customRangeText,
                            rangeResult = splitRangeResult,
                            outputMode = splitOutputMode,
                            onPickSource = { showPicker = true },
                            onSelectPreset = { preset ->
                                selectedPreset = preset
                                val set = PdfPageRangeParser.resolvePreset(preset, 0, previewPageCount)
                                customRangeText = set.sorted().joinToString(", ") { (it + 1).toString() }
                            },
                            onCustomRangeChange = {
                                customRangeText = it
                                selectedPreset = null
                            },
                            onOutputModeChange = { splitOutputMode = it }
                        )
                        PdfStudioMode.ORGANIZE -> PdfOrganizePane(
                            sourcePdf = organizePdf,
                            controller = previewController,
                            pages = organizePages,
                            isLoadingDoc = isLoadingPreview,
                            canUndo = organizeUndoStack.isNotEmpty(),
                            hasChanges = organizePages != originalOrganizePages,
                            thumbCache = thumbCache,
                            onPickSource = { showPicker = true },
                            onRotateAt = { idx -> pushOrganizeEdit(PdfStudioHelpers.rotatePageAt(organizePages, idx)) },
                            onMoveLeft = { idx -> pushOrganizeEdit(PdfStudioHelpers.moveItem(organizePages, idx, idx - 1)) },
                            onMoveRight = { idx -> pushOrganizeEdit(PdfStudioHelpers.moveItem(organizePages, idx, idx + 1)) },
                            onDuplicateAt = { idx -> pushOrganizeEdit(PdfStudioHelpers.duplicatePageAt(organizePages, idx)) },
                            onRemoveAt = { idx -> pushOrganizeEdit(PdfStudioHelpers.removePageAt(organizePages, idx)) },
                            onUndo = {
                                val prev = organizeUndoStack.lastOrNull() ?: return@PdfOrganizePane
                                organizeUndoStack = organizeUndoStack.dropLast(1)
                                organizePages = prev
                            },
                            onReset = {
                                pushOrganizeEdit(originalOrganizePages)
                            }
                        )
                        PdfStudioMode.PHOTOS_TO_PDF -> PdfPhotosToPdfPane(
                            selectedPhotos = selectedPhotos,
                            config = photoConfig,
                            thumbnailGenerator = viewModel.repository.thumbnailGenerator,
                            onAddPhotos = { showPicker = true },
                            onMoveUp = { idx -> photoIds = PdfStudioHelpers.moveItem(photoIds, idx, idx - 1) },
                            onMoveDown = { idx -> photoIds = PdfStudioHelpers.moveItem(photoIds, idx, idx + 1) },
                            onRemove = { idx -> photoIds = photoIds.filterIndexed { i, _ -> i != idx } },
                            onConfigChange = { photoConfig = it }
                        )
                    }
                }
            }
        }
    }

    PdfStudioDialogsHost(
        context = context,
        scope = scope,
        viewModel = viewModel,
        messenger = messenger,
        customization = customization,
        activeMode = activeMode,
        availablePdfs = availablePdfs,
        availablePhotos = availablePhotos,
        availableFolders = availableFolders,
        mergeIds = mergeIds,
        onMergeIdsChange = { mergeIds = it },
        splitSourceId = splitSourceId,
        onSplitSourceSelected = { id ->
            splitSourceId = id
            customRangeText = ""
            selectedPreset = PdfPageRangePreset.ALL
        },
        organizeSourceId = organizeSourceId,
        onOrganizeSourceSelected = { id ->
            organizeSourceId = id
            organizePages = emptyList()
            organizeUndoStack = emptyList()
            originalOrganizePages = emptyList()
        },
        photoIds = photoIds,
        onPhotoIdsChange = { photoIds = it },
        mergePdfs = mergePdfs,
        splitPdf = splitPdf,
        splitRangeResult = splitRangeResult,
        splitOutputMode = splitOutputMode,
        organizePdf = organizePdf,
        organizePages = organizePages,
        selectedPhotos = selectedPhotos,
        photoConfig = photoConfig,
        firstSourceName = firstSourceName,
        initialFolder = initialFolder,
        showPicker = showPicker,
        onDismissPicker = { showPicker = false },
        showExportDialog = showExportDialog,
        onDismissExportDialog = { showExportDialog = false },
        exportProgress = exportProgress,
        onSetExportProgress = { exportProgress = it },
        exportJob = exportJob,
        onSetExportJob = { exportJob = it },
        onSetInlineError = { inlineError = it },
        onSetLastSavedSummary = { lastSavedSummary = it }
    )
}
