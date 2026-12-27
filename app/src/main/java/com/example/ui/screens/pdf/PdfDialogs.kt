package com.example.ui.screens.pdf

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PdfJumpPageDialog(
    currentPage: Int,
    pageCount: Int,
    bookmarkedPages: Set<Int> = emptySet(),
    pageNotes: Map<Int, String> = emptyMap(),
    onDismiss: () -> Unit,
    onJumpToPage: (Int) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var sliderVal by remember(currentPage) { mutableFloatStateOf(currentPage.toFloat()) }
    var pageInput by remember(currentPage) { mutableStateOf(currentPage.toString()) }
    val sortedBookmarks = remember(bookmarkedPages) { bookmarkedPages.sorted() }
    val sortedNotes = remember(pageNotes) {
        pageNotes.entries.filter { it.value.isNotBlank() }.sortedBy { it.key }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.pdf_nav_title_fmt, pageCount), color = VColor.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = VColor.Surface2,
                    contentColor = VColor.AccentSolid
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.pdf_nav_tab_page), fontSize = 12.sp, maxLines = 1) },
                        modifier = Modifier.testTag("pdf_jump_tab_page")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.pdf_nav_tab_marks_fmt, sortedBookmarks.size), fontSize = 12.sp, maxLines = 1) },
                        modifier = Modifier.testTag("pdf_jump_tab_bookmarks")
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text(androidx.compose.ui.res.stringResource(com.example.R.string.pdf_nav_tab_notes_fmt, sortedNotes.size), fontSize = 12.sp, maxLines = 1) },
                        modifier = Modifier.testTag("pdf_jump_tab_notes")
                    )
                }

                when (selectedTab) {
                    0 -> {
                        OutlinedTextField(
                            value = pageInput,
                            onValueChange = { raw ->
                                val clean = raw.filter { it.isDigit() }
                                pageInput = clean
                                clean.toIntOrNull()?.let { n ->
                                    sliderVal = n.coerceIn(1, pageCount).toFloat()
                                }
                            },
                            label = { Text(stringResource(R.string.pdf_page_number_label)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = VaultThemeDefaults.outlinedTextFieldColors(),
                            modifier = Modifier.fillMaxWidth().testTag("pdf_jump_input")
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(-10, -1, 1, 10).forEach { delta ->
                                OutlinedButton(
                                    onClick = {
                                        val next = (sliderVal.roundToInt() + delta).coerceIn(1, pageCount)
                                        sliderVal = next.toFloat()
                                        pageInput = next.toString()
                                    },
                                    contentPadding = PaddingValues(horizontal = 4.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                ) {
                                    Text(if (delta > 0) "+$delta" else "$delta", fontSize = 12.sp, color = VColor.TextPrimary)
                                }
                            }
                        }
                    }
                    1 -> {
                        if (sortedBookmarks.isEmpty()) {
                            Text(androidx.compose.ui.res.stringResource(com.example.R.string.pdf_nav_no_bookmarks), color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall)
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(sortedBookmarks, key = { "jp_bm_$it" }) { idx ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = VColor.Surface2,
                                        modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(idx) }
                                    ) {
                                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Bookmark, contentDescription = null, tint = VColor.Warning, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(androidx.compose.ui.res.stringResource(com.example.R.string.pdf_page_num_fmt, idx + 1), color = VColor.TextPrimary, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        if (sortedNotes.isEmpty()) {
                            Text(androidx.compose.ui.res.stringResource(com.example.R.string.pdf_nav_no_notes), color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall)
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(sortedNotes, key = { "jp_note_${it.key}" }) { entry ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = VColor.Surface2,
                                        modifier = Modifier.fillMaxWidth().clickable { onJumpToPage(entry.key) }
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(androidx.compose.ui.res.stringResource(com.example.R.string.pdf_page_num_fmt, entry.key + 1), color = VColor.AccentSolid, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            Text(entry.value, color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (selectedTab == 0) {
                Button(
                    onClick = {
                        val target = (pageInput.toIntOrNull() ?: sliderVal.roundToInt()).coerceIn(1, pageCount)
                        onJumpToPage(target - 1)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text(androidx.compose.ui.res.stringResource(com.example.R.string.pdf_nav_go), color = Color.White)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(androidx.compose.ui.res.stringResource(com.example.R.string.pdf_nav_close), color = VColor.TextSecondary)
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
                Text(stringResource(R.string.save), color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.cancel), color = VColor.TextSecondary)
            }
        }
    )
}

@Composable
internal fun PdfPropertiesDialog(
    fileName: String,
    pageCount: Int,
    currentPage: Int,
    pageWidthPt: Int,
    pageHeightPt: Int,
    fileSizeBytes: Long,
    folderName: String,
    bookmarksCount: Int,
    notesCount: Int,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text(stringResource(R.string.pdf_properties_title), color = VColor.TextPrimary, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PdfPropRow("File Name", fileName)
                PdfPropRow("Page Count", "$pageCount page(s)")
                PdfPropRow("Current Page", "$currentPage / $pageCount")
                if (pageWidthPt > 0 && pageHeightPt > 0) {
                    PdfPropRow("Page Size", "$pageWidthPt × $pageHeightPt pt")
                }
                PdfPropRow("File Size", com.example.ui.util.formatFileSize(fileSizeBytes))
                PdfPropRow("Virtual Folder", folderName.ifBlank { "Default" })
                PdfPropRow("Bookmarks", "$bookmarksCount saved")
                PdfPropRow("Page Notes", "$notesCount recorded")
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                Text(stringResource(R.string.close), color = VColor.AccentSolid)
            }
        }
    )
}

@Composable
private fun PdfPropRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = VColor.TextTertiary)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = VColor.TextPrimary)
    }
}

