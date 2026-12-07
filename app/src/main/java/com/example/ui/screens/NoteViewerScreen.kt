package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.VaultMediaItem
import com.example.security.EphemeralShareBridge
import com.example.security.MasterVaultCipher
import com.example.ui.components.VaultErrorBanner
import com.example.ui.screens.notes.NoteEditorPane
import com.example.ui.screens.notes.NoteFindBarRow
import com.example.ui.screens.notes.NoteFormatChip
import com.example.ui.screens.notes.NoteMarkdownPreviewPane
import com.example.ui.screens.notes.NoteOutlineBookmarksSheet
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.WindowWidthSizeClass
import com.example.ui.theme.rememberWindowClass
import com.example.ui.util.Haptics
import com.example.ui.util.countWords
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.launch

private fun lineStartOffset(text: String, lineIndex: Int): Int {
    val lines = text.lines()
    var offset = 0
    for (i in 0 until lineIndex.coerceAtMost(lines.size)) {
        offset += lines[i].length + 1
    }
    return offset.coerceIn(0, text.length)
}

private fun lineIndexAtOffset(text: String, offset: Int): Int {
    val clamped = offset.coerceIn(0, text.length)
    return text.substring(0, clamped).count { it == '\n' }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteViewerScreen(
    item: VaultMediaItem,
    viewModel: VaultViewModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val miniAppStore = viewModel.miniAppStateStore
    var title by remember { mutableStateOf(item.fileName.removeSuffix(".txt").removeSuffix(".md")) }
    var contentField by remember(item.id) {
        val unsealed = item.unsealedNoteText()
        mutableStateOf(TextFieldValue(unsealed, selection = TextRange(unsealed.length)))
    }
    var isDirty by remember { mutableStateOf(false) }
    var showPreview by remember { mutableStateOf(false) }
    var showFindBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }
    var activeMatchIdx by remember { mutableIntStateOf(0) }
    var showOutlineSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var bookmarkedLines by remember(item.id) { mutableStateOf(miniAppStore.getDocumentBookmarks(item.id)) }

    val errorBanner by viewModel.errorBanner.collectAsState()
    val windowClass = rememberWindowClass()
    val isExpanded = windowClass == WindowWidthSizeClass.Expanded

    fun save() {
        if (isDirty) {
            viewModel.updateNote(item.id, title, contentField.text)
            isDirty = false
        }
    }

    fun jumpToLine(lineIdx: Int) {
        val offset = lineStartOffset(contentField.text, lineIdx)
        contentField = contentField.copy(selection = TextRange(offset))
        showPreview = false
    }

    fun insertMarkdownSnippet(prefix: String, suffix: String = "", linePrefix: Boolean = false) {
        Haptics.tick()
        val text = contentField.text
        val sel = contentField.selection
        val start = sel.min.coerceIn(0, text.length)
        val end = sel.max.coerceIn(0, text.length)

        val updatedText: String
        val newCursor: Int
        if (linePrefix) {
            val needNewline = start > 0 && text[start - 1] != '\n'
            val insertion = (if (needNewline) "\n" else "") + prefix
            updatedText = text.substring(0, start) + insertion + text.substring(start)
            newCursor = start + insertion.length
        } else if (start != end) {
            val selected = text.substring(start, end)
            updatedText = text.substring(0, start) + prefix + selected + suffix + text.substring(end)
            newCursor = start + prefix.length + selected.length + suffix.length
        } else {
            updatedText = text.substring(0, start) + prefix + suffix + text.substring(end)
            newCursor = start + prefix.length
        }
        contentField = TextFieldValue(updatedText, TextRange(newCursor))
        isDirty = true
    }

    BackHandler {
        if (showOutlineSheet) showOutlineSheet = false
        else { save(); onBack() }
    }

    val wordCount = remember(contentField.text) { countWords(contentField.text) }
    val charCount = contentField.text.length
    val matchRanges = remember(contentField.text, findQuery) {
        if (findQuery.isBlank()) emptyList()
        else Regex(Regex.escape(findQuery), RegexOption.IGNORE_CASE).findAll(contentField.text).map { it.range }.toList()
    }
    LaunchedEffect(matchRanges) { activeMatchIdx = 0 }

    val parsedLines = remember(contentField.text) { parseMarkdownLines(contentField.text) }
    val headings = remember(parsedLines) {
        parsedLines.filter { it.kind == ParsedNoteLine.Kind.H1 || it.kind == ParsedNoteLine.Kind.H2 }
    }
    val currentLineIdx = remember(contentField.selection, contentField.text) {
        lineIndexAtOffset(contentField.text, contentField.selection.start)
    }

    VaultAmbientBackground(tintColor = VColor.Files, modifier = modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            modifier = Modifier.fillMaxSize().imePadding(),
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = VColor.Bg.copy(alpha = 0.94f)),
                        title = {
                            Column {
                                Text(
                                    "Encrypted Note",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = VColor.TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$wordCount words • $charCount chars" + if (isDirty) " • Unsaved" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDirty) VColor.Warning else VColor.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = { save(); onBack() },
                                modifier = Modifier.size(Dimens.Touch).testTag("note_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = VColor.TextPrimary)
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showFindBar = !showFindBar },
                                modifier = Modifier.size(Dimens.Touch).testTag("note_find_toggle")
                            ) {
                                Icon(Icons.Default.Search, contentDescription = "Find in note", tint = if (showFindBar) VColor.AccentB else VColor.TextPrimary)
                            }
                            if (!isExpanded) {
                                IconButton(
                                    onClick = { showPreview = !showPreview },
                                    modifier = Modifier.size(Dimens.Touch).testTag("note_preview_toggle")
                                ) {
                                    Icon(
                                        if (showPreview) Icons.Default.Edit else Icons.Default.Visibility,
                                        contentDescription = if (showPreview) "Edit mode" else "Preview checklists",
                                        tint = VColor.AccentB
                                    )
                                }
                            }
                            if (isDirty) {
                                IconButton(onClick = { save() }, modifier = Modifier.size(Dimens.Touch).testTag("note_save_button")) {
                                    Icon(Icons.Default.Check, contentDescription = "Save", tint = VColor.Success)
                                }
                            }
                            Box {
                                IconButton(
                                    onClick = { showMoreMenu = true },
                                    modifier = Modifier.size(Dimens.Touch).testTag("note_more_menu")
                                ) {
                                    Icon(Icons.Default.MoreVert, contentDescription = "More note options", tint = VColor.TextPrimary)
                                }
                                DropdownMenu(
                                    expanded = showMoreMenu,
                                    onDismissRequest = { showMoreMenu = false },
                                    modifier = Modifier.background(VColor.Surface2)
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Outline & Bookmarks") },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Default.Bookmarks,
                                                contentDescription = null,
                                                tint = if (bookmarkedLines.isNotEmpty() || headings.isNotEmpty()) VColor.AccentB else VColor.TextPrimary
                                            )
                                        },
                                        onClick = { showMoreMenu = false; showOutlineSheet = true },
                                        modifier = Modifier.testTag("note_bookmarks_button")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Copy Note") },
                                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            viewModel.copySensitive("Note content", contentField.text)
                                        },
                                        modifier = Modifier.testTag("note_copy_button")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Share Copy") },
                                        leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            save()
                                            scope.launch {
                                                val noteSnapshot = item.copy(
                                                    fileName = title.ifBlank { item.fileName },
                                                    noteContent = MasterVaultCipher.sealText(contentField.text)
                                                )
                                                val shared = EphemeralShareBridge.prepareShareUri(context, noteSnapshot)
                                                if (shared != null) {
                                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                                        type = shared.second
                                                        putExtra(Intent.EXTRA_STREAM, shared.first)
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    }
                                                    runCatching { context.startActivity(Intent.createChooser(intent, "Share Note")) }
                                                        .onFailure { viewModel.messenger.show("Unable to launch share chooser", isError = true) }
                                                } else {
                                                    viewModel.messenger.show("Note is empty or could not prepare share file", isError = true)
                                                }
                                            }
                                        },
                                        modifier = Modifier.testTag("note_share_button")
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Delete Note", color = VColor.Danger) },
                                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = VColor.Danger) },
                                        onClick = {
                                            showMoreMenu = false
                                            viewModel.deleteItem(item)
                                            onBack()
                                        },
                                        modifier = Modifier.testTag("note_delete_button")
                                    )
                                }
                            }
                        }
                    )
                    HorizontalDivider(color = VColor.Outline.copy(alpha = 0.6f), thickness = 0.5.dp)
                }
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = Dimens.EdgeMargin, vertical = 6.dp)
            ) {
                VaultErrorBanner(error = errorBanner, onRetry = { viewModel.retryLastError() }, onDismiss = { viewModel.dismissError() })

                AnimatedVisibility(visible = showFindBar) {
                    NoteFindBarRow(
                        findQuery = findQuery,
                        activeMatchIdx = activeMatchIdx,
                        matchCount = matchRanges.size,
                        onQueryChange = { findQuery = it },
                        onPrevMatch = {
                            if (matchRanges.isNotEmpty()) {
                                activeMatchIdx = (activeMatchIdx - 1 + matchRanges.size) % matchRanges.size
                                val r = matchRanges[activeMatchIdx]
                                contentField = contentField.copy(selection = TextRange(r.first, r.last + 1))
                            }
                        },
                        onNextMatch = {
                            if (matchRanges.isNotEmpty()) {
                                activeMatchIdx = (activeMatchIdx + 1) % matchRanges.size
                                val r = matchRanges[activeMatchIdx]
                                contentField = contentField.copy(selection = TextRange(r.first, r.last + 1))
                            }
                        },
                        onClose = { findQuery = ""; showFindBar = false }
                    )
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; isDirty = true },
                    placeholder = { Text("Note Title", color = VColor.TextTertiary) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineMedium.copy(color = VColor.TextPrimary, fontWeight = FontWeight.Bold),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedTextColor = VColor.TextPrimary,
                        unfocusedTextColor = VColor.TextPrimary,
                        cursorColor = VColor.AccentSolid,
                        focusedPlaceholderColor = VColor.TextTertiary,
                        unfocusedPlaceholderColor = VColor.TextTertiary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("note_title_input")
                )

                if (!showPreview || isExpanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(VColor.Surface2)
                            .border(Dimens.Border, VColor.Outline, RoundedCornerShape(12.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val isLineBookmarked = currentLineIdx in bookmarkedLines
                        NoteFormatChip(if (isLineBookmarked) "★ Line ${currentLineIdx + 1}" else "Bookmark Line") {
                            val next = if (isLineBookmarked) bookmarkedLines - currentLineIdx else bookmarkedLines + currentLineIdx
                            bookmarkedLines = next
                            miniAppStore.saveDocumentBookmarks(item.id, next)
                            viewModel.messenger.show(if (isLineBookmarked) "Removed bookmark" else "Bookmarked line ${currentLineIdx + 1}")
                        }
                        NoteFormatChip("H1") { insertMarkdownSnippet("# ", linePrefix = true) }
                        NoteFormatChip("H2") { insertMarkdownSnippet("## ", linePrefix = true) }
                        NoteFormatChip("Bold") { insertMarkdownSnippet("**", "**") }
                        NoteFormatChip("Highlight") { insertMarkdownSnippet("==", "==") }
                        NoteFormatChip("Checklist") { insertMarkdownSnippet("- [ ] ", linePrefix = true) }
                        NoteFormatChip("Bullet") { insertMarkdownSnippet("- ", linePrefix = true) }
                        NoteFormatChip("Divider") { insertMarkdownSnippet("---\n", linePrefix = true) }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (isExpanded) {
                    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        NoteEditorPane(
                            contentField = contentField,
                            onValueChange = { contentField = it; isDirty = true },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        NoteMarkdownPreviewPane(
                            markdown = contentField.text,
                            findQuery = findQuery,
                            onToggleChecklist = { lineIdx ->
                                contentField = contentField.copy(text = toggleChecklistLine(contentField.text, lineIdx))
                                isDirty = true
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(16.dp))
                                .background(VColor.Surface1)
                                .border(Dimens.Border, VColor.Outline, RoundedCornerShape(16.dp))
                                .padding(14.dp)
                        )
                    }
                } else if (showPreview) {
                    NoteMarkdownPreviewPane(
                        markdown = contentField.text,
                        findQuery = findQuery,
                        onToggleChecklist = { lineIdx ->
                            contentField = contentField.copy(text = toggleChecklistLine(contentField.text, lineIdx))
                            isDirty = true
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(VColor.Surface1)
                            .border(Dimens.Border, VColor.Outline, RoundedCornerShape(16.dp))
                            .padding(14.dp)
                    )
                } else {
                    NoteEditorPane(
                        contentField = contentField,
                        onValueChange = { contentField = it; isDirty = true },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    if (showOutlineSheet) {
        NoteOutlineBookmarksSheet(
            noteText = contentField.text,
            currentLineIdx = currentLineIdx,
            headings = headings,
            bookmarkedLines = bookmarkedLines,
            onToggleCurrentLineBookmark = {
                val next = if (currentLineIdx in bookmarkedLines) bookmarkedLines - currentLineIdx else bookmarkedLines + currentLineIdx
                bookmarkedLines = next
                miniAppStore.saveDocumentBookmarks(item.id, next)
            },
            onJumpToLine = ::jumpToLine,
            onRemoveBookmark = { lineIdx ->
                val next = bookmarkedLines - lineIdx
                bookmarkedLines = next
                miniAppStore.saveDocumentBookmarks(item.id, next)
            },
            onDismiss = { showOutlineSheet = false }
        )
    }
}
