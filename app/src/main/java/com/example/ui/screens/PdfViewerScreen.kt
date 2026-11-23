package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DiagLog
import com.example.data.model.VaultMediaItem
import com.example.data.prefs.MiniAppStateStore
import com.example.security.EphemeralShareBridge
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import com.example.ui.components.LocalTransientMessenger
import com.example.ui.screens.pdf.PdfBookmarksSheet
import com.example.ui.screens.pdf.PdfColorFilterMode
import com.example.ui.screens.pdf.PdfJumpPageDialog
import com.example.ui.screens.pdf.PdfPageCard
import com.example.ui.screens.pdf.PdfPageNoteDialog
import com.example.ui.screens.pdf.PdfThumbnailScrubberStrip
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import kotlinx.coroutines.Dispatchers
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
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val messenger = LocalTransientMessenger.current
    val miniAppStore = remember(context) { MiniAppStateStore(context) }
    val docKey = item?.id ?: 0L

    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var pdfRenderer by remember { mutableStateOf<PdfRenderer?>(null) }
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
                            tmp.delete()
                        }
                    } else null
                } else {
                    val uri = Uri.parse(uriStr)
                    context.contentResolver.openFileDescriptor(uri, "r")
                }
                if (descriptor != null) {
                    val renderer = PdfRenderer(descriptor)
                    withContext(Dispatchers.Main) {
                        pfd = descriptor
                        pdfRenderer = renderer
                        pageCount = renderer.pageCount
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
                pageBitmaps.values.forEach { runCatching { it.recycle() } }
                pageBitmaps.clear()
            }
            runCatching { pdfRenderer?.close() }
            runCatching { pfd?.close() }
            pdfRenderer = null
            pfd = null
        }
    }

    val currentPageIndex = (currentPage - 1).coerceAtLeast(0)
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("pdf_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = VColor.TextPrimary
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item?.fileName ?: "Document Viewer",
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (pageCount > 0) "$pageCount pages • ${filterMode.label}" else "PDF Document",
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (pageCount > 0) {
                IconButton(
                    onClick = {
                        Haptics.tick()
                        filterMode = filterMode.next()
                        messenger.show("PDF reading mode: ${filterMode.label}")
                    },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("pdf_filter_mode_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Contrast,
                        contentDescription = "Cycle reading filter",
                        tint = if (filterMode != PdfColorFilterMode.NORMAL) VColor.AccentSolid else VColor.TextPrimary
                    )
                }

                IconButton(
                    onClick = { showScrubber = !showScrubber },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("pdf_scrubber_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.ViewCarousel,
                        contentDescription = "Toggle thumbnail scrubber",
                        tint = if (showScrubber) VColor.AccentB else VColor.TextPrimary
                    )
                }

                IconButton(
                    onClick = {
                        Haptics.tick()
                        val next = if (isCurrentBookmarked) bookmarkedPages - currentPageIndex else bookmarkedPages + currentPageIndex
                        bookmarkedPages = next
                        miniAppStore.saveDocumentBookmarks(docKey, next)
                        messenger.show(if (isCurrentBookmarked) "Bookmark removed" else "Bookmarked page $currentPage")
                    },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("pdf_bookmark_toggle")
                ) {
                    Icon(
                        imageVector = if (isCurrentBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Bookmark current page",
                        tint = if (isCurrentBookmarked) VColor.Warning else VColor.TextPrimary
                    )
                }

                IconButton(
                    onClick = { showPageNoteDialog = true },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("pdf_page_note_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = "Add page note",
                        tint = if (hasCurrentNote) VColor.AccentSolid else VColor.TextPrimary
                    )
                }

                IconButton(
                    onClick = { showBookmarksSheet = true },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("pdf_bookmarks_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Bookmarks,
                        contentDescription = "Saved bookmarks and notes",
                        tint = VColor.TextPrimary
                    )
                }

                if (item != null) {
                    IconButton(
                        onClick = { showShareWarning = true },
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .testTag("pdf_share_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Share document",
                            tint = VColor.TextPrimary
                        )
                    }
                }

                GlassPanel(
                    radius = Dimens.RadiusChip,
                    modifier = Modifier
                        .clip(RoundedCornerShape(Dimens.RadiusChip))
                        .clickable { showJumpDialog = true }
                        .testTag("pdf_page_counter_pill")
                ) {
                    Text(
                        text = "$currentPage/$pageCount",
                        color = VColor.AccentA,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }

        val visibleNote = pageNotes[currentPageIndex]
        if (!visibleNote.isNullOrBlank()) {
            Surface(
                color = VColor.AccentContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clickable { showPageNoteDialog = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.EditNote, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Page $currentPage note: $visibleNote",
                        style = MaterialTheme.typography.bodySmall,
                        color = VColor.TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Content Area
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = VColor.AccentA)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Rendering Document...", color = VColor.TextSecondary)
                    }
                }
                errorMessage != null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "PDF load error",
                            tint = VColor.Danger,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = errorMessage ?: "Unknown error",
                            color = VColor.TextPrimary,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (!item?.uriString.isNullOrBlank()) {
                                Button(
                                    onClick = { retryNonce++ },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VColor.AccentSolid,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_retry_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry")
                                }
                            }
                            OutlinedButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pdf_error_back_button")
                            ) {
                                Text("Go Back", color = VColor.TextPrimary)
                            }
                        }
                    }
                }
                pageCount > 0 && pdfRenderer != null -> {
                    val renderer = pdfRenderer!!
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(pageCount) { pageIndex ->
                            PdfPageCard(
                                pageIndex = pageIndex,
                                renderer = renderer,
                                cachedBitmap = pageBitmaps[pageIndex],
                                filterMode = filterMode,
                                onBitmapRendered = { bmp -> cachePageBitmap(pageIndex, bmp) }
                            )
                        }
                    }
                }
            }
        }

        // Bottom Thumbnail Scrubber Strip
        AnimatedVisibility(visible = showScrubber && pageCount > 1 && pdfRenderer != null) {
            pdfRenderer?.let { renderer ->
                PdfThumbnailScrubberStrip(
                    pageCount = pageCount,
                    currentPageIndex = currentPageIndex,
                    renderer = renderer,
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
        AlertDialog(
            onDismissRequest = { showShareWarning = false },
            containerColor = VColor.Surface1,
            title = { Text("Share Outside Safe?", color = VColor.TextPrimary) },
            text = {
                Text(
                    "Decrypts '${item.fileName}' into a temporary FileProvider share cache that auto-wipes when the safe locks.",
                    color = VColor.TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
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
                                context.startActivity(Intent.createChooser(intent, "Share Document"))
                            } else {
                                messenger.show("Unable to prepare document for sharing")
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Share Copy", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showShareWarning = false },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Cancel", color = VColor.TextSecondary)
                }
            }
        )
    }
}
