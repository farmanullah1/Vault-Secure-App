package com.example.ui.screens.browser

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DownloadForOffline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.formatFileSize

data class BrowserTabState(
    val id: Long,
    val title: String,
    val url: String
)

data class PendingBrowserDownload(
    val url: String,
    val fileName: String,
    val mimeType: String,
    val contentLength: Long
)

data class ReaderArticleState(
    val title: String,
    val url: String,
    val paragraphs: List<String>
)

enum class ReaderThemeMode(val label: String, val bg: Color, val fg: Color, val muted: Color) {
    DARK("Night", Color(0xFF121318), Color(0xFFECEEF4), Color(0xFF9EA5B5)),
    SEPIA("Sepia", Color(0xFFF4ECD8), Color(0xFF3E3222), Color(0xFF74624B)),
    LIGHT("Paper", Color(0xFFFAFAFC), Color(0xFF1A1C22), Color(0xFF5D6472))
}

@Composable
fun BrowserFindInPageBar(
    query: String,
    activeMatchOrdinal: Int,
    numberOfMatches: Int,
    onQueryChange: (String) -> Unit,
    onFindPrev: () -> Unit,
    onFindNext: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = VColor.Surface1,
        tonalElevation = 3.dp,
        border = BorderStroke(1.dp, VColor.Outline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("browser_find_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = { Text(stringResource(R.string.browser_find_in_page), color = VColor.TextTertiary, fontSize = 13.sp) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onFindNext() }),
                shape = RoundedCornerShape(10.dp),
                colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                modifier = Modifier
                    .weight(1f)
                    .testTag("browser_find_input")
            )
            val counterText = if (query.isBlank()) "" else if (numberOfMatches <= 0) "0/0" else "${activeMatchOrdinal + 1}/$numberOfMatches"
            if (counterText.isNotEmpty()) {
                Text(
                    text = counterText,
                    style = MaterialTheme.typography.labelSmall,
                    color = VColor.TextSecondary,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            IconButton(
                onClick = onFindPrev,
                enabled = numberOfMatches > 0,
                modifier = Modifier
                    .size(Dimens.Touch)
                    .testTag("browser_find_prev")
            ) {
                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.browser_prev_match_cd), tint = VColor.TextPrimary)
            }
            IconButton(
                onClick = onFindNext,
                enabled = numberOfMatches > 0,
                modifier = Modifier
                    .size(Dimens.Touch)
                    .testTag("browser_find_next")
            ) {
                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = stringResource(R.string.browser_next_match_cd), tint = VColor.TextPrimary)
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(Dimens.Touch)
                    .testTag("browser_find_close")
            ) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.browser_close_find_cd), tint = VColor.TextSecondary)
            }
        }
    }
}

@Composable
fun BrowserReaderModeDialog(
    article: ReaderArticleState,
    onSaveArticle: () -> Unit,
    onDismiss: () -> Unit
) {
    var readerTheme by remember { mutableStateOf(ReaderThemeMode.DARK) }
    var fontSizeSp by remember { mutableIntStateOf(17) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = readerTheme.bg,
            modifier = Modifier
                .fillMaxSize()
                .testTag("browser_reader_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(Dimens.Touch)
                            .testTag("browser_reader_close")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.browser_exit_reader_cd), tint = readerTheme.fg)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        ReaderThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = readerTheme == mode,
                                onClick = { readerTheme = mode },
                                label = { Text(mode.label, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = VColor.AccentSolid,
                                    selectedLabelColor = com.example.ui.theme.onAccentSolid(),
                                    containerColor = readerTheme.fg.copy(alpha = 0.08f),
                                    labelColor = readerTheme.fg
                                ),
                                modifier = Modifier.heightIn(min = 36.dp)
                            )
                        }
                        TextButton(
                            onClick = { fontSizeSp = (fontSizeSp - 2).coerceAtLeast(13) },
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        ) {
                            Text("A-", color = readerTheme.fg, fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = { fontSizeSp = (fontSizeSp + 2).coerceAtMost(26) },
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        ) {
                            Text("A+", color = readerTheme.fg, fontWeight = FontWeight.Bold)
                        }
                    }
                    IconButton(
                        onClick = onSaveArticle,
                        modifier = Modifier
                            .size(Dimens.Touch)
                            .testTag("browser_reader_save")
                    ) {
                        Icon(Icons.Filled.DownloadForOffline, contentDescription = stringResource(R.string.browser_save_article_cd), tint = VColor.AccentSolid)
                    }
                }
                HorizontalDivider(color = readerTheme.fg.copy(alpha = 0.12f))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = article.title.ifBlank { "Article Reader" },
                        color = readerTheme.fg,
                        fontSize = (fontSizeSp + 6).sp,
                        lineHeight = (fontSizeSp + 12).sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif
                    )
                    Text(
                        text = article.url,
                        color = readerTheme.muted,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    HorizontalDivider(color = readerTheme.fg.copy(alpha = 0.12f))
                    if (article.paragraphs.isEmpty()) {
                        Text(
                            text = "No readable article body was found on this page.",
                            color = readerTheme.muted,
                            fontSize = fontSizeSp.sp
                        )
                    } else {
                        article.paragraphs.forEach { para ->
                            Text(
                                text = para,
                                color = readerTheme.fg,
                                fontSize = fontSizeSp.sp,
                                lineHeight = (fontSizeSp * 1.55f).sp,
                                fontFamily = FontFamily.Serif
                            )
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun BrowserDownloadConfirmDialog(
    dlReq: PendingBrowserDownload,
    allFolders: List<String>,
    preferEncrypted: Boolean,
    onConfirm: (fileName: String, folder: String, encryptInternal: Boolean, scrubExif: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var dlFileName by remember(dlReq) { mutableStateOf(dlReq.fileName) }
    var dlFolder by remember(dlReq) { mutableStateOf("Browser") }
    var dlEncrypt by remember(dlReq) { mutableStateOf(preferEncrypted) }
    val isImage = dlReq.mimeType.startsWith("image/", ignoreCase = true)
    var dlScrubExif by remember(dlReq) { mutableStateOf(isImage) }
    val folderChoices = remember(allFolders) {
        (listOf("Browser", "Default") + allFolders).distinct()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        titleContentColor = VColor.TextPrimary,
        textContentColor = VColor.TextSecondary,
        title = { Text(stringResource(R.string.browser_download_title), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (dlReq.contentLength > 0L) {
                    Text(
                        text = "Size: ${formatFileSize(dlReq.contentLength)} • ${dlReq.mimeType}",
                        style = MaterialTheme.typography.labelSmall,
                        color = VColor.TextSecondary
                    )
                }
                OutlinedTextField(
                    value = dlFileName,
                    onValueChange = { dlFileName = it },
                    label = { Text(stringResource(R.string.browser_file_name_label)) },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("browser_download_filename_input")
                )
                Text("Destination Album", style = MaterialTheme.typography.labelMedium, color = VColor.TextPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    folderChoices.forEach { folder ->
                        FilterChip(
                            selected = dlFolder == folder,
                            onClick = { dlFolder = folder },
                            label = { Text(folder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = VaultThemeDefaults.filterChipColors(containerColor = VColor.Surface2),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("AES-256-GCM Encrypted Blob", style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                        Text("Stream straight into encrypted storage", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                    }
                    Switch(
                        checked = dlEncrypt,
                        onCheckedChange = { dlEncrypt = it },
                        colors = VaultThemeDefaults.switchColors()
                    )
                }
                if (isImage) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Strip EXIF Location", style = MaterialTheme.typography.bodyMedium, color = VColor.TextPrimary)
                            Text("Remove camera & GPS metadata", style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                        }
                        Switch(
                            checked = dlScrubExif,
                            onCheckedChange = { dlScrubExif = it },
                            colors = VaultThemeDefaults.switchColors()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalName = dlFileName.trim().ifBlank { dlReq.fileName }
                    onConfirm(finalName, dlFolder, dlEncrypt, dlScrubExif)
                },
                colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = com.example.ui.theme.onAccentSolid()),
                modifier = Modifier
                    .heightIn(min = Dimens.Touch)
                    .testTag("browser_download_confirm_button")
            ) {
                Text("Download")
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
