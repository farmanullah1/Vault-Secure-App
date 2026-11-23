package com.example.ui.screens.pdf

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
internal fun PdfThumbnailScrubberStrip(
    pageCount: Int,
    currentPageIndex: Int,
    renderer: PdfRenderer,
    filterMode: PdfColorFilterMode,
    bookmarkedPages: Set<Int>,
    pageNotes: Map<Int, String>,
    onSelectPage: (Int) -> Unit
) {
    val thumbBitmaps = remember(renderer) { mutableStateMapOf<Int, Bitmap>() }
    val stripListState = rememberLazyListState()

    DisposableEffect(renderer) {
        onDispose {
            thumbBitmaps.values.forEach { runCatching { it.recycle() } }
            thumbBitmaps.clear()
        }
    }

    LaunchedEffect(currentPageIndex) {
        if (currentPageIndex in 0 until pageCount) {
            stripListState.animateScrollToItem((currentPageIndex - 1).coerceAtLeast(0))
        }
    }

    Surface(
        color = VColor.Surface1.copy(alpha = 0.96f),
        border = BorderStroke(0.5.dp, VColor.Outline),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pdf_thumbnail_scrubber")
    ) {
        LazyRow(
            state = stripListState,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(pageCount) { pageIndex ->
                val isCurrent = pageIndex == currentPageIndex
                val hasBm = pageIndex in bookmarkedPages
                val hasNote = !pageNotes[pageIndex].isNullOrBlank()
                val cachedThumb = thumbBitmaps[pageIndex]?.takeIf { !it.isRecycled }

                LaunchedEffect(pageIndex, renderer) {
                    if (thumbBitmaps[pageIndex] == null) {
                        val rendered = withContext(Dispatchers.IO) {
                            runCatching {
                                synchronized(renderer) {
                                    val page = renderer.openPage(pageIndex)
                                    val targetW = 72
                                    val targetH = ((page.height.toFloat() / page.width.coerceAtLeast(1)) * targetW)
                                        .roundToInt()
                                        .coerceIn(72, 120)
                                    val bmp = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                                    bmp.eraseColor(AndroidColor.WHITE)
                                    page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                    page.close()
                                    bmp
                                }
                            }.getOrNull()
                        }
                        if (rendered != null) {
                            // Keep bounded thumbnail cache (max 24 small bitmaps)
                            if (thumbBitmaps.size >= 24) {
                                val farKey = thumbBitmaps.keys.maxByOrNull { kotlin.math.abs(it - pageIndex) }
                                if (farKey != null && farKey != pageIndex) {
                                    thumbBitmaps.remove(farKey)?.let { runCatching { it.recycle() } }
                                }
                            }
                            thumbBitmaps[pageIndex] = rendered
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = VColor.Surface2,
                    border = BorderStroke(
                        width = if (isCurrent) 2.dp else 1.dp,
                        color = if (isCurrent) VColor.AccentSolid else VColor.Outline
                    ),
                    modifier = Modifier
                        .size(width = 50.dp, height = 68.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onSelectPage(pageIndex) }
                        .testTag("pdf_thumb_$pageIndex")
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (cachedThumb != null) {
                            Image(
                                bitmap = cachedThumb.asImageBitmap(),
                                contentDescription = "Thumbnail page ${pageIndex + 1}",
                                contentScale = ContentScale.Crop,
                                colorFilter = pdfColorFilterFor(filterMode),
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${pageIndex + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VColor.TextSecondary
                                )
                            }
                        }

                        Surface(
                            color = if (isCurrent) VColor.AccentSolid else Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 2.dp)
                        ) {
                            Text(
                                text = "${pageIndex + 1}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }

                        if (hasBm || hasNote) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(3.dp)
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(if (hasBm) VColor.Warning else VColor.AccentB)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PdfBookmarksSheet(
    bookmarkedPages: Set<Int>,
    pageNotes: Map<Int, String>,
    onSelectPage: (Int) -> Unit,
    onRemoveBookmark: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    VaultModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Bookmarks & Page Notes", style = MaterialTheme.typography.titleLarge, color = VColor.TextPrimary)

            val allEntries = remember(bookmarkedPages, pageNotes) {
                (bookmarkedPages + pageNotes.keys).toSortedSet().toList()
            }
            if (allEntries.isEmpty()) {
                Text(
                    text = "No page bookmarks or notes saved for this document yet.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VColor.TextSecondary,
                    modifier = Modifier.padding(vertical = 20.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(allEntries, key = { it }) { pageIdx ->
                        val isBm = pageIdx in bookmarkedPages
                        val noteText = pageNotes[pageIdx]
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VColor.Surface2,
                            border = BorderStroke(1.dp, if (isBm) VColor.AccentSolid.copy(alpha = 0.45f) else VColor.Outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelectPage(pageIdx) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (isBm) Icons.Default.Bookmark else Icons.Default.EditNote,
                                    contentDescription = null,
                                    tint = if (isBm) VColor.Warning else VColor.AccentSolid
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Page ${pageIdx + 1}", fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
                                    if (!noteText.isNullOrBlank()) {
                                        Text(noteText, style = MaterialTheme.typography.bodySmall, color = VColor.TextSecondary, maxLines = 2)
                                    }
                                }
                                if (isBm) {
                                    IconButton(
                                        onClick = { onRemoveBookmark(pageIdx) },
                                        modifier = Modifier.size(Dimens.Touch)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove bookmark", tint = VColor.TextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PdfJumpPageDialog(
    currentPage: Int,
    pageCount: Int,
    onDismiss: () -> Unit,
    onJumpToPage: (Int) -> Unit
) {
    var sliderVal by remember(currentPage) { mutableFloatStateOf(currentPage.toFloat()) }
    var pageInput by remember(currentPage) { mutableStateOf(currentPage.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text("Jump to Page (1–$pageCount)", color = VColor.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { raw ->
                        val clean = raw.filter { it.isDigit() }
                        pageInput = clean
                        clean.toIntOrNull()?.let { n ->
                            sliderVal = n.coerceIn(1, pageCount).toFloat()
                        }
                    },
                    label = { Text("Page number") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = VaultThemeDefaults.outlinedTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                if (pageCount > 1) {
                    Slider(
                        value = sliderVal,
                        onValueChange = {
                            sliderVal = it
                            pageInput = it.roundToInt().toString()
                        },
                        valueRange = 1f..pageCount.toFloat()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = (pageInput.toIntOrNull() ?: sliderVal.roundToInt()).coerceIn(1, pageCount)
                    onJumpToPage(target - 1)
                },
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Go", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        }
    )
}

@Composable
internal fun PdfPageNoteDialog(
    currentPage: Int,
    initialNote: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var noteDraft by remember(currentPage, initialNote) { mutableStateOf(initialNote) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text("Note on Page $currentPage", color = VColor.TextPrimary) },
        text = {
            OutlinedTextField(
                value = noteDraft,
                onValueChange = { noteDraft = it },
                placeholder = { Text("Write a note for page $currentPage...") },
                minLines = 3,
                maxLines = 6,
                colors = VaultThemeDefaults.outlinedTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = { onSave(noteDraft) },
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text("Cancel", color = VColor.TextSecondary)
            }
        }
    )
}
