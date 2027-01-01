package com.example.ui.screens.notes

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PushPin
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
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NoteViewerTopBar(
    wordCount: Int,
    charCount: Int,
    isDirty: Boolean,
    showFindBar: Boolean,
    showPreview: Boolean,
    isExpanded: Boolean,
    showMoreMenu: Boolean,
    hasOutlineOrBookmarks: Boolean,
    onBackClick: () -> Unit,
    onToggleFindBar: () -> Unit,
    onTogglePreview: () -> Unit,
    onSaveClick: () -> Unit,
    onOpenMoreMenu: () -> Unit,
    onDismissMoreMenu: () -> Unit,
    onOpenOutline: () -> Unit,
    onCopyNote: () -> Unit,
    onShareNote: () -> Unit,
    onOpenDetails: () -> Unit,
    onDeleteNote: () -> Unit,
    isPinned: Boolean = false,
    onTogglePin: (() -> Unit)? = null
) {
    val unsavedSuffix = if (isDirty) stringResource(R.string.note_status_unsaved_suffix) else ""
    Column {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = VColor.Bg.copy(alpha = 0.94f)),
            title = {
                Column {
                    Text(
                        stringResource(R.string.note_viewer_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.note_stats_fmt, wordCount, charCount) + unsavedSuffix,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDirty) VColor.Warning else VColor.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            navigationIcon = {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.size(Dimens.Touch).testTag("note_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = VColor.TextPrimary
                    )
                }
            },
            actions = {
                if (onTogglePin != null) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(Dimens.Touch).testTag("note_pin_toggle")
                    ) {
                        Icon(
                            Icons.Default.PushPin,
                            contentDescription = stringResource(if (isPinned) R.string.w4_note_unpin_cd else R.string.w4_note_pin_cd),
                            tint = if (isPinned) VColor.AccentSolid else VColor.TextSecondary
                        )
                    }
                }
                IconButton(
                    onClick = onToggleFindBar,
                    modifier = Modifier.size(Dimens.Touch).testTag("note_find_toggle")
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = stringResource(R.string.note_find_cd),
                        tint = if (showFindBar) VColor.AccentB else VColor.TextPrimary
                    )
                }
                if (!isExpanded) {
                    IconButton(
                        onClick = onTogglePreview,
                        modifier = Modifier.size(Dimens.Touch).testTag("note_preview_toggle")
                    ) {
                        Icon(
                            if (showPreview) Icons.Default.Edit else Icons.Default.Visibility,
                            contentDescription = stringResource(
                                if (showPreview) R.string.note_mode_edit_cd else R.string.note_mode_preview_cd
                            ),
                            tint = VColor.AccentB
                        )
                    }
                }
                if (isDirty) {
                    IconButton(
                        onClick = onSaveClick,
                        modifier = Modifier.size(Dimens.Touch).testTag("note_save_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = stringResource(R.string.save), tint = VColor.Success)
                    }
                }
                Box {
                    IconButton(
                        onClick = onOpenMoreMenu,
                        modifier = Modifier.size(Dimens.Touch).testTag("note_more_menu")
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.note_more_cd), tint = VColor.TextPrimary)
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = onDismissMoreMenu,
                        modifier = Modifier.background(VColor.Surface2)
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.note_menu_outline)) },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Bookmarks,
                                    contentDescription = null,
                                    tint = if (hasOutlineOrBookmarks) VColor.AccentB else VColor.TextPrimary
                                )
                            },
                            onClick = { onDismissMoreMenu(); onOpenOutline() },
                            modifier = Modifier.testTag("note_bookmarks_button")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.note_menu_copy)) },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                            onClick = { onDismissMoreMenu(); onCopyNote() },
                            modifier = Modifier.testTag("note_copy_button")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.note_menu_share)) },
                            leadingIcon = { Icon(Icons.Default.Share, contentDescription = null) },
                            onClick = { onDismissMoreMenu(); onShareNote() },
                            modifier = Modifier.testTag("note_share_button")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.media_details_title)) },
                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                            onClick = { onDismissMoreMenu(); onOpenDetails() },
                            modifier = Modifier.testTag("note_details_button")
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.note_menu_delete), color = VColor.Danger) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = VColor.Danger) },
                            onClick = { onDismissMoreMenu(); onDeleteNote() },
                            modifier = Modifier.testTag("note_delete_button")
                        )
                    }
                }
            }
        )
        HorizontalDivider(color = VColor.Outline.copy(alpha = 0.6f), thickness = 0.5.dp)
    }
}

@Composable
internal fun NoteFormatToolbar(
    currentLineIdx: Int,
    isLineBookmarked: Boolean,
    onToggleLineBookmark: () -> Unit,
    onInsertSnippet: (prefix: String, suffix: String, linePrefix: Boolean) -> Unit,
    onOpenTemplates: (() -> Unit)? = null
) {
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
        if (onOpenTemplates != null) {
            NoteFormatChip(
                label = stringResource(R.string.w4_note_templates_chip),
                onClick = onOpenTemplates
            )
        }
        NoteFormatChip(
            label = if (isLineBookmarked) {
                stringResource(R.string.note_chip_bookmarked_line_fmt, currentLineIdx + 1)
            } else {
                stringResource(R.string.note_chip_bookmark_line)
            },
            onClick = onToggleLineBookmark
        )
        NoteFormatChip("H1") { onInsertSnippet("# ", "", true) }
        NoteFormatChip("H2") { onInsertSnippet("## ", "", true) }
        NoteFormatChip(stringResource(R.string.note_chip_bold)) { onInsertSnippet("**", "**", false) }
        NoteFormatChip(stringResource(R.string.note_chip_highlight)) { onInsertSnippet("==", "==", false) }
        NoteFormatChip(stringResource(R.string.note_chip_checklist)) { onInsertSnippet("- [ ] ", "", true) }
        NoteFormatChip(stringResource(R.string.note_chip_bullet)) { onInsertSnippet("- ", "", true) }
        NoteFormatChip(stringResource(R.string.note_chip_divider)) { onInsertSnippet("---\n", "", true) }
    }
}
