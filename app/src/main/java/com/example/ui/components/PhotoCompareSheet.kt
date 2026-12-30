package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ViewColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.health.MediaDetailFormatter
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.util.formatFileSize
import kotlin.math.roundToInt

/**
 * Interactive Split Slider & Side-by-Side Photo Compare sheet for Duplicates
 * and Photo Viewer workflows. RTL-aware drag handling with resolution/size delta pills.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoCompareSheet(
    leftItem: VaultMediaItem,
    rightItem: VaultMediaItem,
    onTrashItem: (VaultMediaItem) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var splitFraction by remember { mutableFloatStateOf(0.5f) }
    var isSideBySide by remember { mutableStateOf(false) }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    val deltaBytes = rightItem.fileSizeBytes - leftItem.fileSizeBytes
    val deltaLabel = when {
        deltaBytes > 0L -> "+${formatFileSize(deltaBytes)}"
        deltaBytes < 0L -> "-${formatFileSize(-deltaBytes)}"
        else -> stringResource(R.string.compare_same_size)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = VColor.Surface1,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .navigationBarsPadding()
                .padding(horizontal = Dimens.EdgeMargin)
                .padding(bottom = 20.dp)
                .testTag("photo_compare_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.compare_sheet_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = VColor.TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = !isSideBySide,
                        onClick = { isSideBySide = false },
                        label = { Text(stringResource(R.string.compare_mode_split)) },
                        leadingIcon = { Icon(Icons.Default.Compare, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    )
                    FilterChip(
                        selected = isSideBySide,
                        onClick = { isSideBySide = true },
                        label = { Text(stringResource(R.string.compare_mode_side)) },
                        leadingIcon = { Icon(Icons.Default.ViewColumn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.heightIn(min = Dimens.Touch)
                    )
                }
            }

            if (isSideBySide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(260.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompareImagePane(item = leftItem, badge = "A", modifier = Modifier.weight(1f).fillMaxHeight())
                    CompareImagePane(item = rightItem, badge = "B", modifier = Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(VColor.Bg)
                        .border(0.75.dp, VColor.Outline, RoundedCornerShape(16.dp))
                ) {
                    val widthPx = with(LocalDensity.current) { maxWidth.toPx().coerceAtLeast(1f) }
                    // Base layer: Right (B)
                    AsyncImage(
                        model = rightItem.uriString,
                        contentDescription = rightItem.fileName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Clipped overlay: Left (A)
                    AsyncImage(
                        model = leftItem.uriString,
                        contentDescription = leftItem.fileName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                val dividerX = size.width * splitFraction
                                clipRect(left = 0f, top = 0f, right = dividerX, bottom = size.height) {
                                    this@drawWithContent.drawContent()
                                }
                            }
                    )
                    // Badges
                    CompareBadge("A", modifier = Modifier.align(Alignment.TopStart).padding(10.dp))
                    CompareBadge("B", modifier = Modifier.align(Alignment.TopEnd).padding(10.dp))

                    // Vertical divider line & draggable handle (48.dp touch target)
                    val offsetX = (widthPx * splitFraction).roundToInt()
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .offset { IntOffset(offsetX - with(this) { 24.dp.roundToPx() }, 0) }
                            .width(48.dp)
                            .pointerInput(widthPx, isRtl) {
                                detectHorizontalDragGestures { _, dragAmount ->
                                    val signed = if (isRtl) -dragAmount else dragAmount
                                    splitFraction = (splitFraction + signed / widthPx).coerceIn(0.08f, 0.92f)
                                }
                            }
                            .testTag("photo_compare_slider_handle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(VColor.TextPrimary.copy(alpha = 0.85f))
                        )
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(VColor.AccentSolid)
                                .border(2.dp, VColor.Bg, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Compare, contentDescription = stringResource(R.string.compare_drag_cd), tint = VColor.Bg, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Metadata comparison strip
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CompareMetaCard(badge = "A", item = leftItem, delta = null, modifier = Modifier.weight(1f))
                CompareMetaCard(badge = "B", item = rightItem, delta = deltaLabel, modifier = Modifier.weight(1f))
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        onTrashItem(leftItem)
                        onDismiss()
                    },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VColor.Danger),
                    modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch).testTag("compare_trash_left_btn")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.compare_trash_a), maxLines = 1)
                }
                Button(
                    onClick = {
                        onTrashItem(rightItem)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.Danger.copy(alpha = 0.16f), contentColor = VColor.Danger),
                    modifier = Modifier.weight(1f).heightIn(min = Dimens.Touch).testTag("compare_trash_right_btn")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.compare_trash_b), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun CompareImagePane(item: VaultMediaItem, badge: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(VColor.Bg)
            .border(0.75.dp, VColor.Outline, RoundedCornerShape(14.dp))
    ) {
        AsyncImage(
            model = item.uriString,
            contentDescription = item.fileName,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
        CompareBadge(badge, modifier = Modifier.align(Alignment.TopStart).padding(8.dp))
    }
}

@Composable
private fun CompareBadge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(VColor.Surface1.copy(alpha = 0.85f))
            .border(0.75.dp, VColor.Outline, CircleShape)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = VColor.TextPrimary)
    }
}

@Composable
private fun CompareMetaCard(item: VaultMediaItem, badge: String, delta: String?, modifier: Modifier = Modifier) {
    val mp = MediaDetailFormatter.megapixelsLabel(item.width, item.height)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(VColor.Surface2)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = "$badge • ${item.fileName}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = VColor.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = listOfNotNull(formatFileSize(item.fileSizeBytes), mp, delta).joinToString(" • "),
            style = MaterialTheme.typography.labelSmall,
            color = VColor.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
