package com.example.ui.screens.pdf

import androidx.compose.runtime.Composable
import com.example.data.model.VaultMediaItem
import com.example.data.prefs.MiniAppStateStore

@Composable
internal fun PdfViewerDialogsHost(
    item: VaultMediaItem?,
    docKey: Long,
    currentPage: Int,
    currentPageIndex: Int,
    pageCount: Int,
    currentPageSizePt: Pair<Int, Int>,
    bookmarkedPages: Set<Int>,
    pageNotes: Map<Int, String>,
    miniAppStore: MiniAppStateStore,
    showBookmarksSheet: Boolean,
    showJumpDialog: Boolean,
    showPageNoteDialog: Boolean,
    showShareWarning: Boolean,
    showPropertiesDialog: Boolean,
    showSaveRedactionDialog: Boolean,
    showSignatureDialog: Boolean,
    showTextStampDialog: Boolean,
    editingStamp: PdfTextStamp?,
    editedPageCount: Int,
    totalMarksCount: Int,
    isSavingRedaction: Boolean,
    onJumpToPage: (Int) -> Unit,
    onUpdateBookmarks: (Set<Int>) -> Unit,
    onUpdateNotes: (Map<Int, String>, String) -> Unit,
    onConfirmShare: () -> Unit,
    onConfirmSaveRedaction: (Boolean) -> Unit,
    onPlaceSignature: (PdfInkStroke) -> Unit,
    onPlaceTextStamp: (PdfTextStamp) -> Unit,
    onUpdateEditingStamp: (PdfTextStamp) -> Unit,
    onDeleteEditingStamp: () -> Unit,
    onDismissBookmarks: () -> Unit,
    onDismissJump: () -> Unit,
    onDismissNote: () -> Unit,
    onDismissShare: () -> Unit,
    onDismissProperties: () -> Unit,
    onDismissSaveRedaction: () -> Unit,
    onDismissSignature: () -> Unit,
    onDismissTextStamp: () -> Unit,
    onDismissEditingStamp: () -> Unit
) {
    if (showBookmarksSheet) {
        PdfBookmarksSheet(
            bookmarkedPages = bookmarkedPages,
            pageNotes = pageNotes,
            onSelectPage = { pageIdx ->
                onDismissBookmarks()
                onJumpToPage(pageIdx)
            },
            onRemoveBookmark = { pageIdx ->
                val next = bookmarkedPages - pageIdx
                miniAppStore.saveDocumentBookmarks(docKey, next)
                onUpdateBookmarks(next)
            },
            onDismiss = onDismissBookmarks
        )
    }

    if (showJumpDialog && pageCount > 0) {
        PdfJumpPageDialog(
            currentPage = currentPage,
            pageCount = pageCount,
            bookmarkedPages = bookmarkedPages,
            pageNotes = pageNotes,
            onDismiss = onDismissJump,
            onJumpToPage = { idx ->
                onDismissJump()
                onJumpToPage(idx)
            }
        )
    }

    if (showPageNoteDialog) {
        PdfPageNoteDialog(
            currentPage = currentPage,
            initialNote = pageNotes[currentPageIndex].orEmpty(),
            onDismiss = onDismissNote,
            onSave = { noteDraft ->
                miniAppStore.savePdfPageNote(docKey, currentPageIndex, noteDraft)
                onUpdateNotes(miniAppStore.getPdfPageNotes(docKey), noteDraft)
                onDismissNote()
            }
        )
    }

    if (showShareWarning && item != null) {
        PdfShareWarningDialog(
            item = item,
            onConfirmShare = onConfirmShare,
            onDismiss = onDismissShare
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
            onDismiss = onDismissProperties
        )
    }

    if (showSaveRedactionDialog && item != null) {
        PdfRedactionSaveDialog(
            editedPageCount = editedPageCount,
            totalMarksCount = totalMarksCount,
            isSaving = isSavingRedaction,
            onConfirmSave = onConfirmSaveRedaction,
            onDismiss = onDismissSaveRedaction
        )
    }

    if (showSignatureDialog) {
        SignatureCaptureDialog(
            onPlaceSignature = onPlaceSignature,
            onDismiss = onDismissSignature
        )
    }

    if (showTextStampDialog) {
        TextStampDialog(
            onPlaceStamp = onPlaceTextStamp,
            onDismiss = onDismissTextStamp
        )
    }

    if (editingStamp != null) {
        PdfStampEditDialog(
            stamp = editingStamp,
            onSave = onUpdateEditingStamp,
            onDelete = onDeleteEditingStamp,
            onDismiss = onDismissEditingStamp
        )
    }
}
