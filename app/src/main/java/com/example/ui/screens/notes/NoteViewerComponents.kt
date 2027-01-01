package com.example.ui.screens.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.screens.ParsedNoteLine
import com.example.ui.screens.buildStyledInlineMarkdown
import com.example.ui.screens.parseMarkdownLines
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics

@Composable
fun NoteFindBarRow(
    findQuery: String,
    activeMatchIdx: Int,
    matchCount: Int,
    onQueryChange: (String) -> Unit,
    onPrevMatch: () -> Unit,
    onNextMatch: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        OutlinedTextField(
            value = findQuery,
            onValueChange = onQueryChange,
            placeholder = { Text(stringResource(R.string.note_find_placeholder), color = VColor.TextTertiary) },
            singleLine = true,
            colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
            trailingIcon = {
                if (findQuery.isNotEmpty()) {
                    val label = if (matchCount == 0) "0" else "${activeMatchIdx + 1}/$matchCount"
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
        IconButton(onClick = onPrevMatch, enabled = matchCount > 0, modifier = Modifier.size(Dimens.Touch)) {
            Icon(Icons.Default.KeyboardArrowUp, contentDescription = stringResource(R.string.note_prev_match_cd), tint = VColor.TextPrimary)
        }
        IconButton(onClick = onNextMatch, enabled = matchCount > 0, modifier = Modifier.size(Dimens.Touch)) {
            Icon(Icons.Default.KeyboardArrowDown, contentDescription = stringResource(R.string.note_next_match_cd), tint = VColor.TextPrimary)
        }
        IconButton(onClick = onClose, modifier = Modifier.size(Dimens.Touch)) {
            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.note_close_find_cd), tint = VColor.TextSecondary)
        }
    }
}

@Composable
fun NoteFormatChip(label: String, onClick: () -> Unit) {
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
fun NoteEditorPane(
    contentField: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    modifier: Modifier = Modifier
) {
    val noteCfg = com.example.security.LocalVaultCustomization.current.wave2.screens
    val editorFont = when (noteCfg.noteEditorFont) {
        com.example.security.NoteEditorFont.INTER -> com.example.ui.theme.InterFontFamily
        com.example.security.NoteEditorFont.SERIF -> com.example.ui.theme.PlayfairFontFamily
        com.example.security.NoteEditorFont.MONO -> com.example.ui.theme.JetBrainsMonoFontFamily
        com.example.security.NoteEditorFont.NASKH -> com.example.ui.theme.NotoNaskhArabicFontFamily
    }
    val paperBg = when (noteCfg.notePaperStyle) {
        com.example.security.NotePaperStyle.PLAIN -> Color.Transparent
        com.example.security.NotePaperStyle.LINED -> VColor.Surface1.copy(alpha = 0.45f)
        com.example.security.NotePaperStyle.SEPIA -> Color(0x28D4A373)
        com.example.security.NotePaperStyle.DARK_CARBON -> Color(0x4005070B)
    }
    val lineHeightSp = (16f * noteCfg.noteLineSpacing).sp
    OutlinedTextField(
        value = contentField,
        onValueChange = onValueChange,
        placeholder = {
            Text(
                stringResource(R.string.note_editor_placeholder),
                color = VColor.TextTertiary
            )
        },
        textStyle = TextStyle(
            color = VColor.TextPrimary,
            fontFamily = editorFont,
            fontSize = 16.sp,
            lineHeight = lineHeightSp
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Color.Transparent,
            unfocusedBorderColor = Color.Transparent,
            focusedContainerColor = paperBg,
            unfocusedContainerColor = paperBg,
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
fun NoteMarkdownPreviewPane(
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
                stringResource(R.string.note_preview_empty),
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
                        Text("•", color = VColor.Notes, style = MaterialTheme.typography.bodyLarge)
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteOutlineBookmarksSheet(
    noteText: String,
    currentLineIdx: Int,
    headings: List<ParsedNoteLine>,
    bookmarkedLines: Set<Int>,
    onToggleCurrentLineBookmark: () -> Unit,
    onJumpToLine: (Int) -> Unit,
    onRemoveBookmark: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val rawLines = remember(noteText) { noteText.lines() }
    VaultModalBottomSheet(onDismissRequest = onDismiss) {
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
                Text(stringResource(R.string.note_outline_bookmarks_title), style = MaterialTheme.typography.titleLarge, color = VColor.TextPrimary)
                TextButton(onClick = onToggleCurrentLineBookmark, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                    Text(
                        stringResource(
                            if (currentLineIdx in bookmarkedLines) R.string.note_unbookmark_line_fmt
                            else R.string.note_add_bookmark_line_fmt,
                            currentLineIdx + 1
                        ),
                        color = VColor.AccentSolid
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                if (headings.isNotEmpty()) {
                    item { Text(stringResource(R.string.note_headings_outline_label), style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary) }
                    items(headings, key = { "h_${it.lineIndex}" }) { heading ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VColor.Surface2,
                            border = BorderStroke(1.dp, VColor.Outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onJumpToLine(heading.lineIndex); onDismiss() }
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
                                Text(stringResource(R.string.note_ln_fmt, heading.lineIndex + 1), style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary)
                            }
                        }
                    }
                }

                if (bookmarkedLines.isNotEmpty()) {
                    item { Text(stringResource(R.string.note_bookmarked_lines_label), style = MaterialTheme.typography.labelSmall, color = VColor.TextTertiary) }
                    items(bookmarkedLines.sorted(), key = { "b_$it" }) { lineIdx ->
                        val preview = rawLines.getOrNull(lineIdx).orEmpty().ifBlank { stringResource(R.string.note_empty_line) }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = VColor.Surface2,
                            border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onJumpToLine(lineIdx); onDismiss() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Bookmark, contentDescription = null, tint = VColor.Warning, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.note_line_fmt, lineIdx + 1), style = MaterialTheme.typography.labelSmall, color = VColor.AccentSolid)
                                    Text(preview, maxLines = 1, overflow = TextOverflow.Ellipsis, color = VColor.TextPrimary)
                                }
                                IconButton(onClick = { onRemoveBookmark(lineIdx) }, modifier = Modifier.size(Dimens.Touch)) {
                                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.note_remove_bookmark_cd), tint = VColor.TextSecondary)
                                }
                            }
                        }
                    }
                }

                if (headings.isEmpty() && bookmarkedLines.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(R.string.note_outline_empty_hint),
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
