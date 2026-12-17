package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAuroraHalo
import com.example.ui.util.Haptics
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun GalleryEdgeScrubBar(
    items: List<VaultMediaItem>,
    gridState: LazyGridState,
    modifier: Modifier = Modifier
) {
    if (items.size < 9) return

    val scope = rememberCoroutineScope()
    val monthFormat = remember { SimpleDateFormat("MMM yyyy", Locale.getDefault()) }
    var isDragging by remember { mutableStateOf(false) }
    var activeFraction by remember { mutableStateOf(0f) }
    var lastIndex by remember { mutableStateOf(-1) }

    val targetIndex = ((activeFraction * (items.size - 1)).roundToInt()).coerceIn(0, items.lastIndex)
    val currentLabel = remember(targetIndex, items) {
        monthFormat.format(Date(items[targetIndex].dateAdded))
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxHeight()
            .width(48.dp)
            .padding(vertical = 18.dp, horizontal = 4.dp)
            .testTag("gallery_scrub_bar")
    ) {
        val trackHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val thumbOffsetPx = (activeFraction * (trackHeightPx - 48f)).roundToInt().coerceAtLeast(0)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(items.size, trackHeightPx) {
                    detectTapGestures { offset ->
                        val frac = (offset.y / trackHeightPx).coerceIn(0f, 1f)
                        activeFraction = frac
                        val idx = (frac * (items.size - 1)).roundToInt().coerceIn(0, items.lastIndex)
                        Haptics.tick()
                        scope.launch { gridState.scrollToItem(idx) }
                    }
                }
                .pointerInput(items.size, trackHeightPx) {
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            isDragging = true
                            activeFraction = (offset.y / trackHeightPx).coerceIn(0f, 1f)
                        },
                        onDragEnd = { isDragging = false },
                        onDragCancel = { isDragging = false },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val frac = (change.position.y / trackHeightPx).coerceIn(0f, 1f)
                            activeFraction = frac
                            val idx = (frac * (items.size - 1)).roundToInt().coerceIn(0, items.lastIndex)
                            if (idx != lastIndex) {
                                lastIndex = idx
                                Haptics.tick()
                                scope.launch { gridState.scrollToItem(idx) }
                            }
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(4.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(999.dp))
                    .background(VColor.Outline.copy(alpha = if (isDragging) 0.55f else 0.22f))
            )

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset { IntOffset(0, thumbOffsetPx) }
                    .width(10.dp)
                    .height(36.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (isDragging) VColor.AccentSolid else VColor.AccentSolid.copy(alpha = 0.72f))
            )
        }

        AnimatedVisibility(
            visible = isDragging,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset { IntOffset(-132, thumbOffsetPx) }
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(VColor.Surface2)
                    .border(1.dp, VColor.AccentSolid.copy(alpha = 0.55f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = currentLabel,
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun EmptyArtworkVaultState(
    title: String,
    subtitle: String,
    @DrawableRes artworkResId: Int,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(212.dp),
                contentAlignment = Alignment.Center
            ) {
                VaultAuroraHalo(
                    modifier = Modifier.size(212.dp),
                    pulse = false
                )
                Image(
                    painter = painterResource(id = artworkResId),
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(168.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .border(1.dp, VColor.OutlineStrong.copy(alpha = 0.55f), RoundedCornerShape(26.dp))
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = VColor.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = VColor.TextSecondary,
                modifier = Modifier.padding(top = 6.dp),
                textAlign = TextAlign.Center
            )
            if (actionText != null && onAction != null) {
                Spacer(modifier = Modifier.height(22.dp))
                PrimaryButton(
                    text = actionText,
                    onClick = {
                        Haptics.tick()
                        onAction()
                    },
                    modifier = Modifier.widthIn(min = 180.dp)
                )
            }
        }
    }
}
