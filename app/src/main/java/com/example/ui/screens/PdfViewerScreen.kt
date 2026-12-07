package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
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
import com.example.core.DiagLog
import com.example.data.model.VaultMediaItem
import com.example.data.prefs.MiniAppStateStore
import com.example.security.EphemeralShareBridge
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.screens.pdf.PdfBookmarksSheet
import com.example.ui.screens.pdf.PdfColorFilterMode
import com.example.ui.screens.pdf.PdfDocumentContentArea
import com.example.ui.screens.pdf.PdfJumpPageDialog
import com.example.ui.screens.pdf.PdfPageNoteBanner
import com.example.ui.screens.pdf.PdfPageNoteDialog
import com.example.ui.screens.pdf.PdfPropertiesDialog
import com.example.ui.screens.pdf.PdfShareWarningDialog
import com.example.ui.screens.pdf.PdfThumbnailScrubberStrip
import com.example.ui.screens.pdf.PdfTopControlBar
import com.example.ui.screens.pdf.SerializedPdfController
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

        val loadJob = scope.launch(Dispatchers.IO) {
            try {
                val descriptor = if (VaultBlobUri.isVaultBlob(uriStr)) {
                    val blobFile = VaultBlobUri.resolveFile(context, uriStr)
                    if (blobFile != null && blobFile.exists()) {
                        val plainBytes = MasterVaultCipher.decryptToBytes(blobFile)
                        val tmp = java.io.File.createTempFile("pdf_mem_", ".pdf", context.cacheDir)
                        try {
                            tmp.writeBytes(plainBytes)
                            ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY)
                        } finally {
                            plainBytes.fill(0)
                            runCatching { tmp.delete() }
                        }
                    } else null
                } else {
                    val uri = Uri.parse(uriStr)
                    context.contentResolver.openFileDescriptor(uri, "r")
                }
                if (descriptor != null) {
                    val renderer = try {
                        PdfRenderer(descriptor)
                    } catch (t: Throwable) {
                        runCatching { descriptor.close() }
                        throw t
                    }
                    val controller = SerializedPdfController(descriptor, renderer)
                    withContext(Dispatchers.Main) {
                        pdfController = controller
                        pageCount = controller.pageCount
                        isLoading = false
                    }
                } else {
                    DiagLog.w("PdfViewer", "Null file descriptor id=${item.id}")
                    withContext(Dispatchers.Main) {
                        errorMessage = "Unable to open document file descriptor"
                        isLoading = false
                    }
                }
            } catch (e: Exception) {
                DiagLog.e("PdfViewer", "Failed opening PDF id=${item.id}", e)
                withContext(Dispatchers.Main) {
                    errorMessage = "Failed to load PDF: ${e.localizedMessage ?: "File may be encrypted or corrupted"}"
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VColor.Bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("pdf_viewer_screen")
    ) {
        // Top App Bar
        PdfTopControlBar(
            fileName = item?.fileName,
            pageCount = pageCount,
            currentPage = currentPage,
            filterMode = filterMode,
            showScrubber = showScrubber,
            isCurrentBookmarked = isCurrentBookmarked,
            hasCurrentNote = hasCurrentNote,
            canShare = item != null,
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
            onOpenPageNote = { showPageNoteDialog = true },
            onOpenBookmarksSheet = { showBookmarksSheet = true },
            onShare = { showShareWarning = true },
            onOpenProperties = { showPropertiesDialog = true },
            onOpenJumpDialog = { showJumpDialog = true }
        )

        val visibleNote = pageNotes[currentPageIndex]
        if (!visibleNote.isNullOrBlank()) {
            PdfPageNoteBanner(
                currentPage = currentPage,
                noteText = visibleNote,
                onClick = { showPageNoteDialog = true }
            )
        }

        // Content Area
        PdfDocumentContentArea(
            isLoading = isLoading,
            errorMessage = errorMessage,
            canRetry = !item?.uriString.isNullOrBlank(),
            pageCount = pageCount,
            pdfController = pdfController,
            listState = listState,
            pageBitmaps = pageBitmaps,
            filterMode = filterMode,
            onBitmapRendered = ::cachePageBitmap,
            onRetry = { retryNonce++ },
            onBack = onBack,
            modifier = Modifier.weight(1f)
        )

        // Bottom Thumbnail Scrubber Strip
        AnimatedVisibility(visible = showScrubber && pageCount > 1 && pdfController != null) {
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

    if (showBookmarksSheet) {
        PdfBookmarksSheet(
            bookmarkedPages = bookmarkedPages,
            pageNotes = pageNotes,
            onSelectPage = { pageIdx ->
                showBookmarksSheet = false
                scope.launch { listState.animateScrollToItem(pageIdx) }
            },
            onRemoveBookmark = { pageIdx ->
                val next = bookmarkedPages - pageIdx
                bookmarkedPages = next
                miniAppStore.saveDocumentBookmarks(docKey, next)
            },
            onDismiss = { showBookmarksSheet = false }
        )
    }

    if (showJumpDialog && pageCount > 0) {
        PdfJumpPageDialog(
            currentPage = currentPage,
            pageCount = pageCount,
            bookmarkedPages = bookmarkedPages,
            pageNotes = pageNotes,
            onDismiss = { showJumpDialog = false },
            onJumpToPage = { idx ->
                showJumpDialog = false
                scope.launch { listState.animateScrollToItem(idx) }
            }
        )
    }

    if (showPageNoteDialog) {
        PdfPageNoteDialog(
            currentPage = currentPage,
            initialNote = pageNotes[currentPageIndex].orEmpty(),
            onDismiss = { showPageNoteDialog = false },
            onSave = { noteDraft ->
                miniAppStore.savePdfPageNote(docKey, currentPageIndex, noteDraft)
                pageNotes = miniAppStore.getPdfPageNotes(docKey)
                showPageNoteDialog = false
                messenger.show(if (noteDraft.isBlank()) "Page note cleared" else "Saved note for page $currentPage")
            }
        )
    }

    if (showShareWarning && item != null) {
        PdfShareWarningDialog(
            item = item,
            onConfirmShare = {
                showShareWarning = false
                scope.launch {
                    val shareUri = withContext(Dispatchers.IO) {
                        EphemeralShareBridge.prepareShareUri(context, item)
                    }
                    if (shareUri != null) {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = item.mimeType.ifBlank { "application/pdf" }
                            putExtra(Intent.EXTRA_STREAM, shareUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(intent, "Share Document"))
                        }.onFailure {
                            messenger.show("No compatible app found to share PDF")
                        }
                    } else {
                        messenger.show("Unable to prepare document for sharing")
                    }
                }
            },
            onDismiss = { showShareWarning = false }
        )
    }

    if (showPropertiesDialog && item != null) {
        PdfPropertiesDialog(
            fileName = item.fileName,
            pageCount = pageCount,
            currentPage = currentPage,
            pageWidthPt = currentPageSizePt.first,
            pageHeightPt = currentPageSizePt.second,
            fileSizeBytes = item.fileSizeBytes,
            folderName = item.folderName,
            bookmarksCount = bookmarkedPages.size,
            notesCount = pageNotes.count { it.value.isNotBlank() },
            onDismiss = { showPropertiesDialog = false }
        )
    }
}
