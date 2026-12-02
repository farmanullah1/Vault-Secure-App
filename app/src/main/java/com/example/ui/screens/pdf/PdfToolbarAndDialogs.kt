package com.example.ui.screens.pdf

import android.graphics.pdf.PdfRenderer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Info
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor

@Composable
internal fun PdfTopControlBar(
    fileName: String?,
    pageCount: Int,
    currentPage: Int,
    filterMode: PdfColorFilterMode,
    showScrubber: Boolean,
    isCurrentBookmarked: Boolean,
    hasCurrentNote: Boolean,
    canShare: Boolean,
    onBack: () -> Unit,
    onCycleFilterMode: () -> Unit,
    onToggleScrubber: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenPageNote: () -> Unit,
    onOpenBookmarksSheet: () -> Unit,
    onShare: () -> Unit,
    onOpenProperties: () -> Unit,
    onOpenJumpDialog: () -> Unit
) {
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
                text = fileName ?: "Document Viewer",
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
                onClick = onCycleFilterMode,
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
                onClick = onToggleScrubber,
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
                onClick = onToggleBookmark,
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
                onClick = onOpenPageNote,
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
                onClick = onOpenBookmarksSheet,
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

            IconButton(
                onClick = onOpenProperties,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("pdf_properties_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = "PDF properties",
                    tint = VColor.TextPrimary
                )
            }

            if (canShare) {
                IconButton(
                    onClick = onShare,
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
                    .clickable(onClick = onOpenJumpDialog)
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
}

@Composable
internal fun PdfPageNoteBanner(
    currentPage: Int,
    noteText: String,
    onClick: () -> Unit
) {
    Surface(
        color = VColor.AccentContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Default.EditNote, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(18.dp))
            Text(
                text = "Page $currentPage note: $noteText",
                style = MaterialTheme.typography.bodySmall,
                color = VColor.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun PdfDocumentContentArea(
    isLoading: Boolean,
    errorMessage: String?,
    canRetry: Boolean,
    pageCount: Int,
    pdfRenderer: PdfRenderer?,
    listState: LazyListState,
    pageBitmaps: Map<Int, android.graphics.Bitmap>,
    filterMode: PdfColorFilterMode,
    onBitmapRendered: (Int, android.graphics.Bitmap) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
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
                        text = errorMessage,
                        color = VColor.TextPrimary,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (canRetry) {
                            Button(
                                onClick = onRetry,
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
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(pageCount) { pageIndex ->
                        PdfPageCard(
                            pageIndex = pageIndex,
                            renderer = pdfRenderer,
                            cachedBitmap = pageBitmaps[pageIndex],
                            filterMode = filterMode,
                            onBitmapRendered = { bmp -> onBitmapRendered(pageIndex, bmp) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun PdfShareWarningDialog(
    item: VaultMediaItem,
    onConfirmShare: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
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
                onClick = onConfirmShare,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Share Copy", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        }
    )
}
