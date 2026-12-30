package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.data.model.VaultMediaItem
import com.example.data.prefs.MiniAppStateStore
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.screens.pdf.PdfColorFilterMode
import com.example.ui.screens.pdf.PdfDocumentContentArea
import com.example.ui.screens.pdf.PdfOpenResult
import com.example.ui.screens.pdf.PdfPageNoteBanner
import com.example.ui.screens.pdf.PdfPageRedactions
import com.example.ui.screens.pdf.PdfRedactionDock
import com.example.ui.screens.pdf.PdfRedactionEngine
import com.example.ui.screens.pdf.PdfRedactionTool
import com.example.ui.screens.pdf.PdfThumbnailScrubberStrip
import com.example.ui.screens.pdf.PdfTopControlBar
import com.example.ui.screens.pdf.PdfViewerDialogsHost
import com.example.ui.screens.pdf.SerializedPdfController
import com.example.ui.screens.pdf.applyPageToIndices
import com.example.ui.screens.pdf.applyTemplateToIndices
import com.example.ui.screens.pdf.openSerializedPdfController
import com.example.ui.screens.pdf.shareVaultPdfDocument
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MAX_PDF_CACHED_PAGES = 8

/**
 * Native in-app PDF document viewer with bounded LRU bitmap cache,
 * GPU Night Invert / Warm Sepia color filters, bottom thumbnail scrubber,
 * persistent page bookmarks, Go-To-Page jump dialog, and per-page notes.
 */
@Composable
fun PdfViewerScreen(
    item: VaultMediaItem?,
    initialPageIndex: Int = 0,
    onSavePageProgress: ((pageIndex: Int, pageCount: Int) -> Unit)? = null,
    onSaveRedactedPdf: ((originalItem: VaultMediaItem, pdfBytes: ByteArray, replaceOriginal: Boolean, onFailed: () -> Unit, onSaved: (Long) -> Unit) -> Unit)? = null,
    onSavedRedactedCopy: ((savedId: Long) -> Unit)? = null,
    onOpenPdfStudio: ((mediaId: Long) -> Unit)? = null,
    onRenameItem: ((VaultMediaItem, String) -> Unit)? = null,
    onUpdateTags: ((Long, List<String>) -> Unit)? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messenger = LocalTransientMessenger.current
    val miniAppStore = remember(context) { MiniAppStateStore(context) }
    val docKey = item?.id ?: 0L

    var pdfController by remember { mutableStateOf<SerializedPdfController?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var retryNonce by remember { mutableIntStateOf(0) }

    // Bounded LRU bitmap cache (max MAX_PDF_CACHED_PAGES pages in memory)
    val pageBitmaps = remember { mutableStateMapOf<Int, Bitmap>() }
    val lruOrder = remember { ArrayDeque<Int>() }

    val listState = rememberLazyListState()

    val currentPage by remember {
        derivedStateOf {
            if (pageCount == 0) 1 else (listState.firstVisibleItemIndex + 1).coerceIn(1, pageCount)
        }
    }

    var bookmarkedPages by remember(docKey) { mutableStateOf(miniAppStore.getDocumentBookmarks(docKey)) }
    var pageNotes by remember(docKey) { mutableStateOf(miniAppStore.getPdfPageNotes(docKey)) }
    var filterMode by remember { mutableStateOf(PdfColorFilterMode.NORMAL) }
    var showScrubber by remember { mutableStateOf(true) }
    var showBookmarksSheet by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var showPageNoteDialog by remember { mutableStateOf(false) }
    var showShareWarning by remember { mutableStateOf(false) }
    var showPropertiesDialog by remember { mutableStateOf(false) }
    var currentPageSizePt by remember { mutableStateOf(0 to 0) }
    var isRedactMode by remember(docKey) { mutableStateOf(false) }; var activeRedactTool by remember { mutableStateOf(PdfRedactionTool.BLACKOUT) }
    var pageEdits by remember(docKey) { mutableStateOf<Map<Int, PdfPageRedactions>>(emptyMap()) }
    var showSaveRedactionDialog by remember { mutableStateOf(false) }; var isSavingRedaction by remember { mutableStateOf(false) }
    var showSignatureDialog by remember { mutableStateOf(false) }; var showTextStampDialog by remember { mutableStateOf(false) }
    var editingStampTarget by remember(docKey) { mutableStateOf<Pair<Int, Int>?>(null) }

    LaunchedEffect(pdfController, currentPage, showPropertiesDialog) {
        val controller = pdfController
        if (showPropertiesDialog && controller != null && pageCount > 0) {
            val idx = (currentPage - 1).coerceIn(0, pageCount - 1)
            currentPageSizePt = controller.getPageDimensions(idx)
        }
    }

    fun cachePageBitmap(pageIndex: Int, bitmap: Bitmap) {
        synchronized(lruOrder) {
            lruOrder.remove(pageIndex)
            lruOrder.addLast(pageIndex)
            pageBitmaps[pageIndex] = bitmap
            while (lruOrder.size > MAX_PDF_CACHED_PAGES) {
                val evict = lruOrder.firstOrNull { kotlin.math.abs(it - (currentPage - 1)) > 2 }
                    ?: lruOrder.first()
                lruOrder.remove(evict)
                pageBitmaps.remove(evict)
            }
        }
    }

    BackHandler {
        when {
            isSavingRedaction -> Unit
            showSaveRedactionDialog -> showSaveRedactionDialog = false
            showSignatureDialog -> showSignatureDialog = false
            showTextStampDialog -> showTextStampDialog = false
            editingStampTarget != null -> editingStampTarget = null
            isRedactMode -> isRedactMode = false
            showPropertiesDialog -> showPropertiesDialog = false
            showBookmarksSheet -> showBookmarksSheet = false
            showJumpDialog -> showJumpDialog = false
            showPageNoteDialog -> showPageNoteDialog = false
            showShareWarning -> showShareWarning = false
            else -> onBack()
        }
    }

    DisposableEffect(item?.uriString, retryNonce) {
        val uriStr = item?.uriString
        if (uriStr.isNullOrBlank()) {
            errorMessage = "No document selected"
            isLoading = false
            return@DisposableEffect onDispose {}
        }

        isLoading = true
        errorMessage = null
        pageCount = 0

        val loadJob = scope.launch {
            when (val result = openSerializedPdfController(context, item)) {
                is PdfOpenResult.Ready -> {
                    pdfController = result.controller
                    pageCount = result.controller.pageCount
                    isLoading = false
                }
                is PdfOpenResult.Failed -> {
                    errorMessage = result.message
                    isLoading = false
                }
            }
        }

        onDispose {
            loadJob.cancel()
            synchronized(lruOrder) {
                lruOrder.clear()
                pageBitmaps.clear()
            }
            pdfController?.closeAsync()
            pdfController = null
        }
    }

    val currentPageIndex = (currentPage - 1).coerceAtLeast(0)
    val latestPageIndex by rememberUpdatedState(currentPageIndex)
    val latestPageCount by rememberUpdatedState(pageCount)
    val latestSaveCallback by rememberUpdatedState(onSavePageProgress)
    var restoredInitialPage by remember(docKey) { mutableStateOf(false) }

    LaunchedEffect(pageCount, initialPageIndex) {
        if (!restoredInitialPage && pageCount > 0) {
            restoredInitialPage = true
            if (initialPageIndex in 1 until pageCount) {
                listState.scrollToItem(initialPageIndex)
            }
        }
    }

    LaunchedEffect(currentPageIndex, pageCount, restoredInitialPage) {
        if (restoredInitialPage && pageCount > 0) {
            delay(400L)
            latestSaveCallback?.invoke(currentPageIndex, pageCount)
        }
    }

    DisposableEffect(docKey) {
        onDispose {
            if (latestPageCount > 0) {
                latestSaveCallback?.invoke(latestPageIndex, latestPageCount)
            }
        }
    }

    val isCurrentBookmarked = currentPageIndex in bookmarkedPages
    val hasCurrentNote = !pageNotes[currentPageIndex].isNullOrBlank()
    val currentPageEdits = pageEdits[currentPageIndex]
    val hasAnyRedactions = pageEdits.values.any { !it.isEmpty }
    val editedPageCount = pageEdits.values.count { !it.isEmpty }
    val totalMarksCount = pageEdits.values.sumOf { it.boxes.size + it.strokes.size + it.textStamps.size }
    val canRedact = item != null && onSaveRedactedPdf != null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VColor.Bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("pdf_viewer_screen")
    ) {
        PdfTopControlBar(
            fileName = item?.fileName,
            pageCount = pageCount,
            currentPage = currentPage,
            filterMode = filterMode,
            showScrubber = showScrubber,
            isCurrentBookmarked = isCurrentBookmarked,
            hasCurrentNote = hasCurrentNote,
            canShare = item != null,
            isRedactMode = isRedactMode,
            canRedact = canRedact,
            onBack = onBack,
            onCycleFilterMode = {
                Haptics.tick()
                filterMode = filterMode.next()
                messenger.show("PDF reading mode: ${filterMode.label}")
            },
            onToggleScrubber = { showScrubber = !showScrubber },
            onToggleBookmark = {
                Haptics.tick()
                val next = if (isCurrentBookmarked) bookmarkedPages - currentPageIndex else bookmarkedPages + currentPageIndex
                bookmarkedPages = next
                miniAppStore.saveDocumentBookmarks(docKey, next)
                messenger.show(if (isCurrentBookmarked) "Bookmark removed" else "Bookmarked page $currentPage")
            },
            onToggleRedactMode = {
                Haptics.tick()
                isRedactMode = !isRedactMode
            },
            onOpenPageNote = { showPageNoteDialog = true },
            onOpenBookmarksSheet = { showBookmarksSheet = true },
            onOpenPdfStudio = if (item != null && onOpenPdfStudio != null) {
                { onOpenPdfStudio(item.id) }
            } else null,
            onShare = { showShareWarning = true },
            onOpenProperties = { showPropertiesDialog = true },
            onOpenJumpDialog = { showJumpDialog = true }
        )

        val visibleNote = pageNotes[currentPageIndex]
        if (!visibleNote.isNullOrBlank()) {
            PdfPageNoteBanner(currentPage = currentPage, noteText = visibleNote) { showPageNoteDialog = true }
        }

        PdfDocumentContentArea(
            isLoading = isLoading,
            errorMessage = errorMessage,
            canRetry = !item?.uriString.isNullOrBlank(),
            pageCount = pageCount,
            pdfController = pdfController,
            listState = listState,
            pageBitmaps = pageBitmaps,
            filterMode = filterMode,
            isRedactMode = isRedactMode,
            activeTool = activeRedactTool,
            pageEdits = pageEdits,
            onAddBox = { pageIdx, box ->
                val prev = pageEdits[pageIdx] ?: PdfPageRedactions()
                pageEdits = pageEdits + (pageIdx to prev.addBox(box))
            },
            onAddStroke = { pageIdx, stroke ->
                val prev = pageEdits[pageIdx] ?: PdfPageRedactions()
                pageEdits = pageEdits + (pageIdx to prev.addStroke(stroke))
            },
            onMoveTextStamp = { pageIdx, stampIdx, nx, ny ->
                val prev = pageEdits[pageIdx] ?: return@PdfDocumentContentArea
                pageEdits = pageEdits + (pageIdx to prev.moveTextStamp(stampIdx, nx, ny))
            },
            onTapTextStamp = { pageIdx, stampIdx ->
                if (isRedactMode) editingStampTarget = pageIdx to stampIdx
            },
            onBitmapRendered = ::cachePageBitmap,
            onRetry = { retryNonce++ },
            onBack = onBack,
            modifier = Modifier.weight(1f)
        )

        AnimatedVisibility(visible = isRedactMode && pageCount > 0 && pdfController != null) {
            PdfRedactionDock(
                activeTool = activeRedactTool,
                pageCount = pageCount,
                currentPageIndex = currentPageIndex,
                canUndo = currentPageEdits?.canUndo == true,
                canRedo = currentPageEdits?.canRedo == true,
                canClearPage = currentPageEdits?.isEmpty == false,
                hasAnyEdits = hasAnyRedactions,
                isSaving = isSavingRedaction,
                onSelectTool = { activeRedactTool = it },
                onApplyTemplateToPages = { template, targetIndices ->
                    pageEdits = pageEdits.applyTemplateToIndices(template, targetIndices, pageCount)
                    messenger.show("Applied mask to ${targetIndices.size} page(s)")
                },
                onApplyPageToPages = { targetIndices ->
                    val otherTargets = targetIndices.filter { it != currentPageIndex }.toSet()
                    if (otherTargets.isEmpty()) {
                        messenger.show("Select another page range to copy marks")
                    } else {
                        pageEdits = pageEdits.applyPageToIndices(currentPageIndex, otherTargets, pageCount)
                        messenger.show("Copied page $currentPage marks to ${otherTargets.size} page(s)")
                    }
                },
                onUndo = { pageEdits[currentPageIndex]?.let { pageEdits = pageEdits + (currentPageIndex to it.undoLast()) } },
                onRedo = { pageEdits[currentPageIndex]?.let { pageEdits = pageEdits + (currentPageIndex to it.redoLast()) } },
                onClearPage = { pageEdits = pageEdits - currentPageIndex },
                onOpenSignatureDialog = { showSignatureDialog = true },
                onOpenTextStampDialog = { showTextStampDialog = true },
                onOpenSaveDialog = { showSaveRedactionDialog = true }
            )
        }

        AnimatedVisibility(visible = !isRedactMode && showScrubber && pageCount > 1 && pdfController != null) {
            pdfController?.let { controller ->
                PdfThumbnailScrubberStrip(
                    pageCount = pageCount,
                    currentPageIndex = currentPageIndex,
                    pdfController = controller,
                    filterMode = filterMode,
                    bookmarkedPages = bookmarkedPages,
                    pageNotes = pageNotes,
                    onSelectPage = { idx ->
                        scope.launch { listState.animateScrollToItem(idx) }
                    }
                )
            }
        }
    }

    val activeEditingStamp = editingStampTarget?.let { (pIdx, sIdx) ->
        pageEdits[pIdx]?.textStamps?.getOrNull(sIdx)
    }

    PdfViewerDialogsHost(
        item = item,
        docKey = docKey,
        currentPage = currentPage,
        currentPageIndex = currentPageIndex,
        pageCount = pageCount,
        currentPageSizePt = currentPageSizePt,
        bookmarkedPages = bookmarkedPages,
        pageNotes = pageNotes,
        miniAppStore = miniAppStore,
        showBookmarksSheet = showBookmarksSheet,
        showJumpDialog = showJumpDialog,
        showPageNoteDialog = showPageNoteDialog,
        showShareWarning = showShareWarning,
        showPropertiesDialog = false,
        showSaveRedactionDialog = showSaveRedactionDialog && pdfController != null && onSaveRedactedPdf != null,
        showSignatureDialog = showSignatureDialog,
        showTextStampDialog = showTextStampDialog,
        editingStamp = activeEditingStamp,
        editedPageCount = editedPageCount,
        totalMarksCount = totalMarksCount,
        isSavingRedaction = isSavingRedaction,
        onJumpToPage = { idx -> scope.launch { listState.animateScrollToItem(idx) } },
        onUpdateBookmarks = { bookmarkedPages = it },
        onUpdateNotes = { nextNotes, noteDraft ->
            pageNotes = nextNotes
            messenger.show(if (noteDraft.isBlank()) "Page note cleared" else "Saved note for page $currentPage")
        },
        onConfirmShare = {
            val target = item ?: return@PdfViewerDialogsHost
            showShareWarning = false
            scope.launch { shareVaultPdfDocument(context, target) { msg -> messenger.show(msg) } }
        },
        onConfirmSaveRedaction = { replaceOriginal ->
            val controller = pdfController ?: return@PdfViewerDialogsHost
            val target = item ?: return@PdfViewerDialogsHost
            val saver = onSaveRedactedPdf ?: return@PdfViewerDialogsHost
            showSaveRedactionDialog = false
            isSavingRedaction = true
            scope.launch {
                val bytes = runCatching { PdfRedactionEngine.exportRedactedPdfBytes(controller, pageEdits) }.getOrNull()
                if (bytes == null) {
                    isSavingRedaction = false
                    messenger.show("Failed flattening PDF pages")
                    return@launch
                }
                saver(
                    target,
                    bytes,
                    replaceOriginal,
                    { isSavingRedaction = false },
                    { savedId ->
                        isSavingRedaction = false
                        isRedactMode = false
                        pageEdits = emptyMap()
                        onSavedRedactedCopy?.invoke(savedId)
                    }
                )
            }
        },
        onPlaceSignature = { stroke ->
            val prev = pageEdits[currentPageIndex] ?: PdfPageRedactions()
            pageEdits = pageEdits + (currentPageIndex to prev.addStroke(stroke))
            showSignatureDialog = false
        },
        onPlaceTextStamp = { stamp ->
            val prev = pageEdits[currentPageIndex] ?: PdfPageRedactions()
            pageEdits = pageEdits + (currentPageIndex to prev.addTextStamp(stamp))
            showTextStampDialog = false
        },
        onUpdateEditingStamp = { updated ->
            val (pIdx, sIdx) = editingStampTarget ?: return@PdfViewerDialogsHost
            val prev = pageEdits[pIdx] ?: return@PdfViewerDialogsHost
            pageEdits = pageEdits + (pIdx to prev.updateTextStamp(sIdx, updated))
            editingStampTarget = null
        },
        onDeleteEditingStamp = {
            val (pIdx, sIdx) = editingStampTarget ?: return@PdfViewerDialogsHost
            val prev = pageEdits[pIdx] ?: return@PdfViewerDialogsHost
            pageEdits = pageEdits + (pIdx to prev.removeTextStamp(sIdx))
            editingStampTarget = null
        },
        onDismissBookmarks = { showBookmarksSheet = false },
        onDismissJump = { showJumpDialog = false },
        onDismissNote = { showPageNoteDialog = false },
        onDismissShare = { showShareWarning = false },
        onDismissProperties = { showPropertiesDialog = false },
        onDismissSaveRedaction = { showSaveRedactionDialog = false },
        onDismissSignature = { showSignatureDialog = false },
        onDismissTextStamp = { showTextStampDialog = false },
        onDismissEditingStamp = { editingStampTarget = null }
    )

    if (showPropertiesDialog && item != null) {
        com.example.ui.components.VaultMediaDetailsWithQuickActionsHost(
            item = item,
            pageCount = pageCount.takeIf { it > 0 },
            onRenameItem = onRenameItem,
            onUpdateTags = onUpdateTags,
            onDismiss = { showPropertiesDialog = false }
        )
    }
}
