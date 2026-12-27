package com.example.ui.screens.pdf

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.res.stringResource
import com.example.R
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.contrastingOnColor
import com.example.ui.theme.onAccentSolid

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
    isRedactMode: Boolean = false,
    canRedact: Boolean = false,
    onBack: () -> Unit,
    onCycleFilterMode: () -> Unit,
    onToggleScrubber: () -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleRedactMode: () -> Unit = {},
    onOpenPageNote: () -> Unit,
    onOpenBookmarksSheet: () -> Unit,
    onOpenPdfStudio: (() -> Unit)? = null,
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
                contentDescription = stringResource(R.string.pdf_menu_back_cd),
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
                text = if (pageCount > 0) "$pageCount pages • ${filterMode.localizedLabel()}" else "PDF Document",
                color = VColor.TextSecondary,
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (pageCount > 0) {
            var showMoreMenu by remember { mutableStateOf(false) }

            if (canRedact) {
                IconButton(
                    onClick = onToggleRedactMode,
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("pdf_redact_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.pdf_redact_toggle_desc),
                        tint = if (isRedactMode) VColor.AccentSolid else VColor.TextPrimary
                    )
                }
            }

            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("pdf_bookmark_toggle")
            ) {
                Icon(
                    imageVector = if (isCurrentBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    contentDescription = stringResource(R.string.pdf_menu_bookmark_cd),
                    tint = if (isCurrentBookmarked) VColor.Warning else VColor.TextPrimary
                )
            }

            GlassPanel(
                radius = Dimens.RadiusChip,
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .clip(RoundedCornerShape(Dimens.RadiusChip))
                    .clickable(onClick = onOpenJumpDialog)
                    .testTag("pdf_page_counter_pill")
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text(
                        text = "$currentPage/$pageCount",
                        color = VColor.AccentA,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }

            Box {
                IconButton(
                    onClick = { showMoreMenu = true },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag("pdf_more_menu")
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.pdf_menu_more_cd), tint = VColor.TextPrimary)
                }
                DropdownMenu(
                    expanded = showMoreMenu,
                    onDismissRequest = { showMoreMenu = false },
                    modifier = Modifier.background(VColor.Surface2)
                ) {
                    if (canRedact) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (isRedactMode) stringResource(R.string.pdf_redact_exit_mode)
                                    else stringResource(R.string.pdf_redact_enter_mode)
                                )
                            },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = { showMoreMenu = false; onToggleRedactMode() },
                            modifier = Modifier.testTag("pdf_menu_redact_button")
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.pdf_menu_filter_fmt, filterMode.localizedLabel())) },
                        leadingIcon = { Icon(Icons.Default.Contrast, contentDescription = null) },
                        onClick = { showMoreMenu = false; onCycleFilterMode() },
                        modifier = Modifier.testTag("pdf_filter_mode_button")
                    )
                    DropdownMenuItem(
                        text = { Text(if (showScrubber) "Hide Thumbnails" else "Show Thumbnails") },
                        leadingIcon = { Icon(Icons.Default.ViewCarousel, contentDescription = null) },
                        onClick = { showMoreMenu = false; onToggleScrubber() },
                        modifier = Modifier.testTag("pdf_scrubber_toggle")
                    )
                    DropdownMenuItem(
                        text = { Text(if (hasCurrentNote) "Edit Page Note" else "Add Page Note") },
                        leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null) },
                        onClick = { showMoreMenu = false; onOpenPageNote() },
                        modifier = Modifier.testTag("pdf_page_note_button")
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.pdf_menu_bookmarks_notes)) },
                        leadingIcon = { Icon(Icons.Default.Bookmarks, contentDescription = null) },
                        onClick = { showMoreMenu = false; onOpenBookmarksSheet() },
                        modifier = Modifier.testTag("pdf_bookmarks_sheet_button")
                    )
                    if (onOpenPdfStudio != null) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.pdf_studio_open_from_viewer)) },
                            leadingIcon = { Icon(Icons.Default.ViewCarousel, contentDescription = null) },
                            onClick = { showMoreMenu = false; onOpenPdfStudio() },
                            modifier = Modifier.testTag("pdf_open_studio_button")
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.pdf_menu_properties)) },
                        leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                        onClick = { showMoreMenu = false; onOpenProperties() },
                        modifier = Modifier.testTag("pdf_properties_button")
                    )
                    if (canShare) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.pdf_menu_share)) },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                            onClick = { showMoreMenu = false; onShare() },
                            modifier = Modifier.testTag("pdf_share_button")
                        )
                    }
                }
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
    pdfController: SerializedPdfController?,
    listState: LazyListState,
    pageBitmaps: Map<Int, android.graphics.Bitmap>,
    filterMode: PdfColorFilterMode,
    isRedactMode: Boolean = false,
    activeTool: PdfRedactionTool = PdfRedactionTool.BLACKOUT,
    pageEdits: Map<Int, PdfPageRedactions> = emptyMap(),
    onAddBox: (Int, PdfRedactionBox) -> Unit = { _, _ -> },
    onAddStroke: (Int, PdfInkStroke) -> Unit = { _, _ -> },
    onMoveTextStamp: (Int, Int, Float, Float) -> Unit = { _, _, _, _ -> },
    onTapTextStamp: (Int, Int) -> Unit = { _, _ -> },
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
                    Text(stringResource(R.string.pdf_rendering_doc), color = VColor.TextSecondary)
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
                        contentDescription = stringResource(R.string.pdf_load_error_cd),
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
                                    contentColor = onAccentSolid()
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pdf_retry_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.retry))
                            }
                        }
                        OutlinedButton(
                            onClick = onBack,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("pdf_error_back_button")
                        ) {
                            Text(stringResource(R.string.go_back), color = VColor.TextPrimary)
                        }
                    }
                }
            }
            pageCount > 0 && pdfController != null -> {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(pageCount, key = { "pdf_page_$it" }) { pageIndex ->
                        PdfPageCard(
                            pageIndex = pageIndex,
                            pdfController = pdfController,
                            cachedBitmap = pageBitmaps[pageIndex],
                            filterMode = filterMode,
                            isRedactMode = isRedactMode,
                            activeTool = activeTool,
                            pageRedactions = pageEdits[pageIndex],
                            onAddBox = { box -> onAddBox(pageIndex, box) },
                            onAddStroke = { stroke -> onAddStroke(pageIndex, stroke) },
                            onMoveTextStamp = { stampIdx, nx, ny -> onMoveTextStamp(pageIndex, stampIdx, nx, ny) },
                            onTapTextStamp = { stampIdx -> onTapTextStamp(pageIndex, stampIdx) },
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
        title = { Text(stringResource(R.string.pdf_share_outside_title), color = VColor.TextPrimary) },
        text = {
            Text(
                "Decrypts '${item.fileName}' into a temporary FileProvider share cache that auto-wipes when the safe locks.",
                color = VColor.TextSecondary,
                modifier = Modifier.verticalScroll(rememberScrollState())
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirmShare,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger, contentColor = contrastingOnColor(VColor.Danger)),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.pdf_share_copy))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        }
    )
}
