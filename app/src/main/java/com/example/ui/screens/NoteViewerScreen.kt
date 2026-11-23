package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.VaultMediaItem
import com.example.ui.components.VaultErrorBanner
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.WindowWidthSizeClass
import com.example.ui.theme.rememberWindowClass
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import com.example.security.EphemeralShareBridge
import com.example.ui.util.Haptics
import com.example.ui.util.countWords
import com.example.viewmodel.VaultViewModel
import kotlinx.coroutines.launch

internal data class ParsedNoteLine(
    val lineIndex: Int,
    val rawLine: String,
    val kind: Kind,
    val text: String,
    val checked: Boolean = false
) {
    enum class Kind { H1, H2, CHECKBOX, BULLET, DIVIDER, BODY }
}

internal fun parseMarkdownLines(markdown: String): List<ParsedNoteLine> {
    if (markdown.isEmpty()) return emptyList()
    return markdown.lines().mapIndexed { index, raw ->
        val trimmed = raw.trimStart()
        when {
            trimmed == "---" || trimmed == "***" ->
                ParsedNoteLine(index, raw, ParsedNoteLine.Kind.DIVIDER, "")
            trimmed.startsWith("## ") ->
                ParsedNoteLine(index, raw, ParsedNoteLine.Kind.H2, trimmed.removePrefix("## ").trim())
            trimmed.startsWith("# ") ->
                ParsedNoteLine(index, raw, ParsedNoteLine.Kind.H1, trimmed.removePrefix("# ").trim())
            trimmed.startsWith("- [x] ", ignoreCase = true) ->
                ParsedNoteLine(index, raw, ParsedNoteLine.Kind.CHECKBOX, trimmed.drop(6), checked = true)
            trimmed.startsWith("- [ ] ") ->
                ParsedNoteLine(index, raw, ParsedNoteLine.Kind.CHECKBOX, trimmed.drop(6), checked = false)
            trimmed.startsWith("- ") || trimmed.startsWith("* ") ->
                ParsedNoteLine(index, raw, ParsedNoteLine.Kind.BULLET, trimmed.drop(2))
            else ->
                ParsedNoteLine(index, raw, ParsedNoteLine.Kind.BODY, raw)
        }
    }
}

internal fun toggleChecklistLine(markdown: String, lineIndex: Int): String {
    val lines = markdown.lines().toMutableList()
    if (lineIndex !in lines.indices) return markdown
    val raw = lines[lineIndex]
    val leading = raw.takeWhile { it == ' ' || it == '\t' }
    val trimmed = raw.drop(leading.length)
    lines[lineIndex] = when {
        trimmed.startsWith("- [ ] ") -> leading + "- [x] " + trimmed.drop(6)
        trimmed.startsWith("- [x] ", ignoreCase = true) -> leading + "- [ ] " + trimmed.drop(6)
        else -> raw
    }
    return lines.joinToString("\n")
}

internal fun buildStyledInlineMarkdown(
    text: String,
    highlightBg: Color,
    searchQuery: String,
    searchHighlightBg: Color
): AnnotatedString {
    val tokenRegex = Regex("(\\*\\*.+?\\*\\*|==.+?==|`.+?`|_.+?_)")
    return buildAnnotatedString {
        var cursor = 0
        for (match in tokenRegex.findAll(text)) {
            if (match.range.first > cursor) {
                appendWithSearchHighlight(text.substring(cursor, match.range.first), searchQuery, searchHighlightBg)
            }
            val token = match.value
            when {
                token.startsWith("**") && token.endsWith("**") -> {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        appendWithSearchHighlight(token.drop(2).dropLast(2), searchQuery, searchHighlightBg)
                    }
                }
                token.startsWith("==") && token.endsWith("==") -> {
                    withStyle(SpanStyle(background = highlightBg, fontWeight = FontWeight.Medium)) {
                        appendWithSearchHighlight(token.drop(2).dropLast(2), searchQuery, searchHighlightBg)
                    }
                }
                token.startsWith("`") && token.endsWith("`") -> {
                    withStyle(SpanStyle(background = highlightBg.copy(alpha = 0.25f))) {
                        appendWithSearchHighlight(token.drop(1).dropLast(1), searchQuery, searchHighlightBg)
                    }
                }
                token.startsWith("_") && token.endsWith("_") -> {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        appendWithSearchHighlight(token.drop(1).dropLast(1), searchQuery, searchHighlightBg)
                    }
                }
                else -> appendWithSearchHighlight(token, searchQuery, searchHighlightBg)
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            appendWithSearchHighlight(text.substring(cursor), searchQuery, searchHighlightBg)
        }
    }
}

private fun AnnotatedString.Builder.appendWithSearchHighlight(
    segment: String,
    query: String,
    searchHighlightBg: Color
) {
    if (query.isBlank()) {
        append(segment)
        return
    }
    var idx = 0
    val lowerSeg = segment.lowercase()
    val lowerQ = query.lowercase()
    while (idx < segment.length) {
        val hit = lowerSeg.indexOf(lowerQ, idx)
        if (hit < 0) {
            append(segment.substring(idx))
            break
        }
        if (hit > idx) append(segment.substring(idx, hit))
        withStyle(SpanStyle(background = searchHighlightBg, fontWeight = FontWeight.Bold)) {
            append(segment.substring(hit, hit + query.length))
        }
        idx = hit + query.length
    }
}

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
        if (showOutlineSheet) {
            showOutlineSheet = false
        } else {
            save()
            onBack()
        }
    }

    val wordCount = remember(contentField.text) { countWords(contentField.text) }
    val charCount = contentField.text.length
    val matchRanges = remember(contentField.text, findQuery) {
        if (findQuery.isBlank()) emptyList()
        else Regex(Regex.escape(findQuery), RegexOption.IGNORE_CASE).findAll(contentField.text).map { it.range }.toList()
    }
    LaunchedEffect(matchRanges) {
        activeMatchIdx = 0
    }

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
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = VColor.Bg.copy(alpha = 0.94f)),
                        title = {
                            Column {
                                Text(
                                    text = "Encrypted Note",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = VColor.TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$wordCount words • $charCount chars" + if (isDirty) " • Unsaved" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDirty) VColor.Warning else VColor.TextSecondary
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(
                                onClick = {
                                    save()
                                    onBack()
                                },
                                modifier = Modifier
                                    .size(Dimens.Touch)
                                    .testTag("note_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = VColor.TextPrimary)
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = { showOutlineSheet = true },
                                modifier = Modifier
                                    .size(Dimens.Touch)
                                    .testTag("note_bookmarks_button")
                            ) {
                                Icon(
                                    Icons.Default.Bookmarks,
                                    contentDescription = "Outline and Bookmarks",
                                    tint = if (bookmarkedLines.isNotEmpty() || headings.isNotEmpty()) VColor.AccentB else VColor.TextPrimary
                                )
                            }
                            IconButton(
                                onClick = {
                                    viewModel.copySensitive("Note content", contentField.text)
                                },
                                modifier = Modifier
                                    .size(Dimens.Touch)
                                    .testTag("note_copy_button")
                            ) {
                                Icon(
                                    Icons.Default.ContentCopy,
                                    contentDescription = "Copy Note",
                                    tint = VColor.TextPrimary
                                )
                            }
                            IconButton(
                                onClick = {
                                    save()
                                    scope.launch {
                                        val noteSnapshot = item.copy(
                                            fileName = title.ifBlank { item.fileName },
                                            noteContent = com.example.security.MasterVaultCipher.sealText(contentField.text)
                                        )
                                        val shared = EphemeralShareBridge.prepareShareUri(context, noteSnapshot)
                                        if (shared != null) {
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = shared.second
                                                putExtra(Intent.EXTRA_STREAM, shared.first)
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            runCatching {
                                                context.startActivity(Intent.createChooser(intent, "Share Note"))
                                            }.onFailure {
                                                viewModel.messenger.show("Unable to launch share chooser", isError = true)
                                            }
                                        } else {
                                            viewModel.messenger.show("Note is empty or could not prepare share file", isError = true)
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(Dimens.Touch)
                                    .testTag("note_share_button")
                            ) {
                                Icon(
                                    Icons.Default.Share,
                                    contentDescription = "Share Note",
                                    tint = VColor.TextPrimary
                                )
                            }
                            IconButton(
                                onClick = { showFindBar = !showFindBar },
                                modifier = Modifier
                                    .size(Dimens.Touch)
                                    .testTag("note_find_toggle")
                            ) {
                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = "Find in note",
                                    tint = if (showFindBar) VColor.AccentB else VColor.TextPrimary
                                )
                            }
                            if (!isExpanded) {
                                IconButton(
                                    onClick = { showPreview = !showPreview },
                                    modifier = Modifier
                                        .size(Dimens.Touch)
                                        .testTag("note_preview_toggle")
                                ) {
                                    Icon(
                                        if (showPreview) Icons.Default.Edit else Icons.Default.Visibility,
                                        contentDescription = if (showPreview) "Edit mode" else "Preview checklists",
                                        tint = VColor.AccentB
                                    )
                                }
                            }
                            if (isDirty) {
                                IconButton(
                                    onClick = { save() },
                                    modifier = Modifier
                                        .size(Dimens.Touch)
                                        .testTag("note_save_button")
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = "Save", tint = VColor.Success)
                                }
                            }
                            IconButton(
                                onClick = {
                                    viewModel.deleteItem(item)
                                    onBack()
                                },
                                modifier = Modifier
                                    .size(Dimens.Touch)
                                    .testTag("note_delete_button")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = VColor.Danger)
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
                VaultErrorBanner(
                    error = errorBanner,
                    onRetry = { viewModel.retryLastError() },
                    onDismiss = { viewModel.dismissError() }
                )

                AnimatedVisibility(visible = showFindBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        OutlinedTextField(
                            value = findQuery,
                            onValueChange = { findQuery = it },
                            placeholder = { Text("Find inside note...", color = VColor.TextTertiary) },
                            singleLine = true,
                            colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                            trailingIcon = {
                                if (findQuery.isNotEmpty()) {
                                    val label = if (matchRanges.isEmpty()) "0" else "${activeMatchIdx + 1}/${matchRanges.size}"
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VColor.AccentB,
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = Dimens.Touch)
                                .testTag("note_find_input")
                        )
                        IconButton(
                            onClick = {
                                if (matchRanges.isNotEmpty()) {
                                    activeMatchIdx = (activeMatchIdx - 1 + matchRanges.size) % matchRanges.size
                                    val r = matchRanges[activeMatchIdx]
                                    contentField = contentField.copy(selection = TextRange(r.first, r.last + 1))
                                }
                            },
                            enabled = matchRanges.isNotEmpty(),
                            modifier = Modifier.size(Dimens.Touch)
                        ) {
                            Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Previous match", tint = VColor.TextPrimary)
                        }
                        IconButton(
                            onClick = {
                                if (matchRanges.isNotEmpty()) {
                                    activeMatchIdx = (activeMatchIdx + 1) % matchRanges.size
                                    val r = matchRanges[activeMatchIdx]
                                    contentField = contentField.copy(selection = TextRange(r.first, r.last + 1))
                                }
                            },
                            enabled = matchRanges.isNotEmpty(),
                            modifier = Modifier.size(Dimens.Touch)
                        ) {
                            Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Next match", tint = VColor.TextPrimary)
                        }
                        IconButton(
                            onClick = {
                                findQuery = ""
                                showFindBar = false
                            },
                            modifier = Modifier.size(Dimens.Touch)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close find bar", tint = VColor.TextSecondary)
                        }
                    }
                }

                // Title input
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        isDirty = true
                    },
                    placeholder = { Text("Note Title", color = VColor.TextTertiary) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold
                    ),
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("note_title_input")
                )

                // Rich formatting Markdown bar + Bookmark Line shortcut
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
                        FormatChip(if (isLineBookmarked) "★ Line ${currentLineIdx + 1}" else "Bookmark Line") {
                            val next = if (isLineBookmarked) bookmarkedLines - currentLineIdx else bookmarkedLines + currentLineIdx
                            bookmarkedLines = next
                            miniAppStore.saveDocumentBookmarks(item.id, next)
                            viewModel.messenger.show(if (isLineBookmarked) "Removed bookmark" else "Bookmarked line ${currentLineIdx + 1}")
                        }
                        FormatChip("H1") { insertMarkdownSnippet("# ", linePrefix = true) }
                        FormatChip("H2") { insertMarkdownSnippet("## ", linePrefix = true) }
                        FormatChip("Bold") { insertMarkdownSnippet("**", "**") }
                        FormatChip("Highlight") { insertMarkdownSnippet("==", "==") }
                        FormatChip("Checklist") { insertMarkdownSnippet("- [ ] ", linePrefix = true) }
                        FormatChip("Bullet") { insertMarkdownSnippet("- ", linePrefix = true) }
                        FormatChip("Divider") { insertMarkdownSnippet("---\n", linePrefix = true) }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                if (isExpanded) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        NoteEditorPane(
                            contentField = contentField,
                            onValueChange = {
                                contentField = it
                                isDirty = true
                            },
                            modifier = Modifier.weight(1f).fillMaxHeight()
                        )
                        NoteMarkdownPreviewPane(
                            markdown = contentField.text,
                            findQuery = findQuery,
                            onToggleChecklist = { lineIdx ->
                                val toggled = toggleChecklistLine(contentField.text, lineIdx)
                                contentField = contentField.copy(text = toggled)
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
                            val toggled = toggleChecklistLine(contentField.text, lineIdx)
                            contentField = contentField.copy(text = toggled)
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
                        onValueChange = {
                            contentField = it
                            isDirty = true
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    if (showOutlineSheet) {
        val rawLines = remember(contentField.text) { contentField.text.lines() }
        VaultModalBottomSheet(onDismissRequest = { showOutlineSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Dimens.EdgeMargin, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Outline & Bookmarks", style = MaterialTheme.typography.titleLarge, color = VColor.TextPrimary)
                    TextButton(
                        onClick = {
                            val next = if (currentLineIdx in bookmarkedLines) bookmarkedLines - currentLineIdx else bookmarkedLines + currentLineIdx
                            bookmarkedLines = next
                            miniAppStore.saveDocumentBookmarks(item.id, next)
                        },
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    ) {
                        Text(
                            if (currentLineIdx in bookmarkedLines) "Unbookmark Line ${currentLineIdx + 1}"
                            else "+ Bookmark Line ${currentLineIdx + 1}",
                            color = VColor.AccentSolid
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    if (headings.isNotEmpty()) {
                        item {
                            Text("HEADINGS OUTLINE", style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                        }
                        items(headings, key = { "h_${it.lineIndex}" }) { heading ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = VColor.Surface2,
                                border = BorderStroke(1.dp, VColor.Outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        jumpToLine(heading.lineIndex)
                                        showOutlineSheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (heading.kind == ParsedNoteLine.Kind.H1) "# ${heading.text}" else "  ## ${heading.text}",
                                        fontWeight = if (heading.kind == ParsedNoteLine.Kind.H1) FontWeight.Bold else FontWeight.Medium,
                                        color = VColor.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text("Ln ${heading.lineIndex + 1}", style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                                }
                            }
                        }
                    }

                    if (bookmarkedLines.isNotEmpty()) {
                        item {
                            Text("BOOKMARKED LINES", style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                        }
                        items(bookmarkedLines.sorted(), key = { "b_$it" }) { lineIdx ->
                            val preview = rawLines.getOrNull(lineIdx).orEmpty().ifBlank { "(Empty line)" }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = VColor.Surface2,
                                border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        jumpToLine(lineIdx)
                                        showOutlineSheet = false
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.Bookmark, contentDescription = null, tint = VColor.Warning, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Line ${lineIdx + 1}", style = MaterialTheme.typography.labelSmall, color = VColor.AccentSolid)
                                        Text(preview, maxLines = 1, overflow = TextOverflow.Ellipsis, color = VColor.TextPrimary)
                                    }
                                    IconButton(
                                        onClick = {
                                            val next = bookmarkedLines - lineIdx
                                            bookmarkedLines = next
                                            miniAppStore.saveDocumentBookmarks(item.id, next)
                                        },
                                        modifier = Modifier.size(Dimens.Touch)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove bookmark", tint = VColor.TextSecondary)
                                    }
                                }
                            }
                        }
                    }

                    if (headings.isEmpty() && bookmarkedLines.isEmpty()) {
                        item {
                            Text(
                                text = "Add '# Heading' lines in your note or tap Bookmark Line to navigate quickly here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VColor.TextSecondary,
                                modifier = Modifier.padding(vertical = 16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatChip(label: String, onClick: () -> Unit) {
    Surface(
        color = VColor.Surface1,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, VColor.Outline),
        modifier = Modifier
            .heightIn(min = Dimens.Touch)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .testTag("note_format_${label.lowercase().replace(" ", "_")}")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = VColor.TextPrimary
            )
        }
    }
}

@Composable
private fun NoteEditorPane(
    contentField: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = contentField,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                "Write notes with # Headers, **bold**, ==highlight==, or - [ ] checklists...",
                color = VColor.TextTertiary
            )
        },
        textStyle = TextStyle(
            color = VColor.TextPrimary,
            fontSize = 16.sp,
            lineHeight = 24.sp
        ),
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
        modifier = modifier.testTag("note_content_input")
    )
}

@Composable
private fun NoteMarkdownPreviewPane(
    markdown: String,
    findQuery: String,
    onToggleChecklist: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val lines = remember(markdown) { parseMarkdownLines(markdown) }
    val highlightBg = VColor.Warning.copy(alpha = 0.28f)
    val searchBg = VColor.AccentB.copy(alpha = 0.35f)

    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (lines.isEmpty()) {
            Text(
                "Nothing written yet. Switch to Edit or start typing.",
                style = MaterialTheme.typography.bodyMedium,
                color = VColor.TextTertiary
            )
        } else {
            lines.forEach { parsed ->
                when (parsed.kind) {
                    ParsedNoteLine.Kind.DIVIDER -> HorizontalDivider(color = VColor.Outline)
                    ParsedNoteLine.Kind.H1 -> Text(
                        text = buildStyledInlineMarkdown(parsed.text, highlightBg, findQuery, searchBg),
                        style = MaterialTheme.typography.headlineMedium,
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    ParsedNoteLine.Kind.H2 -> Text(
                        text = buildStyledInlineMarkdown(parsed.text, highlightBg, findQuery, searchBg),
                        style = MaterialTheme.typography.titleLarge,
                        color = VColor.AccentB,
                        fontWeight = FontWeight.SemiBold
                    )
                    ParsedNoteLine.Kind.CHECKBOX -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = Dimens.Touch)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    Haptics.tick()
                                    onToggleChecklist(parsed.lineIndex)
                                }
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                                .testTag("note_checkbox_${parsed.lineIndex}")
                        ) {
                            Checkbox(
                                checked = parsed.checked,
                                onCheckedChange = {
                                    Haptics.tick()
                                    onToggleChecklist(parsed.lineIndex)
                                },
                                colors = VaultThemeDefaults.checkboxColors()
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = buildStyledInlineMarkdown(parsed.text, highlightBg, findQuery, searchBg),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    textDecoration = if (parsed.checked) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                color = if (parsed.checked) VColor.TextTertiary else VColor.TextPrimary
                            )
                        }
                    }
                    ParsedNoteLine.Kind.BULLET -> Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("•", color = VColor.AccentB, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = buildStyledInlineMarkdown(parsed.text, highlightBg, findQuery, searchBg),
                            style = MaterialTheme.typography.bodyLarge,
                            color = VColor.TextPrimary
                        )
                    }
                    ParsedNoteLine.Kind.BODY -> Text(
                        text = buildStyledInlineMarkdown(parsed.text, highlightBg, findQuery, searchBg),
                        style = MaterialTheme.typography.bodyLarge,
                        color = VColor.TextPrimary
                    )
                }
            }
        }
    }
}
