package com.example.ui.player

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.ui.theme.VColor
import com.example.ui.util.a11ySeek

/**
 * Player seek bar with buffered bar, A-B markers, drag preview, and accessible 48dp touch area per Code Pack G7.
 */
@Composable
fun PlayerSeekBar(
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    a: Long = -1L,
    b: Long = -1L,
    bookmarks: List<Long> = emptyList(),
    onSeekStart: () -> Unit = {},
    onSeek: (Long) -> Unit = {},
    onSeekEnd: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFrac by remember { mutableFloatStateOf(0f) }
    val frac = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
    val shown = if (dragging) dragFrac else frac
    val thick by animateDpAsState(if (dragging) 10.dp else 4.dp, label = "thick")

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .a11ySeek(positionMs, durationMs, onSeekEnd)
            .pointerInput(durationMs) {
                detectTapGestures { offset ->
                    if (durationMs > 0) {
                        val f = (offset.x / size.width).coerceIn(0f, 1f)
                        onSeekEnd((f * durationMs).toLong())
                    }
                }
            }
            .pointerInput(durationMs) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        dragFrac = (offset.x / size.width).coerceIn(0f, 1f)
                        onSeekStart()
                    },
                    onHorizontalDrag = { change, _ ->
                        dragFrac = (change.position.x / size.width).coerceIn(0f, 1f)
                        if (durationMs > 0) onSeek((dragFrac * durationMs).toLong())
                    },
                    onDragEnd = {
                        dragging = false
                        if (durationMs > 0) onSeekEnd((dragFrac * durationMs).toLong())
                    },
                    onDragCancel = { dragging = false }
                )
            },
        contentAlignment = Alignment.CenterStart
    ) {
        // Track background
        Box(
            Modifier
                .fillMaxWidth()
                .height(thick)
                .clip(RoundedCornerShape(50))
                .background(Color(0x33FFFFFF))
        )
        // Buffered progress
        if (durationMs > 0) {
            val bufFrac = (bufferedMs.toFloat() / durationMs).coerceIn(0f, 1f)
            Box(
                Modifier
                    .fillMaxWidth(bufFrac)
                    .height(thick)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x55FFFFFF))
            )
        }
        // A-B section highlight with glowing gradient
        if (a >= 0 && b > a && durationMs > 0) {
            val aFrac = (a.toFloat() / durationMs).coerceIn(0f, 1f)
            val bFrac = (b.toFloat() / durationMs).coerceIn(0f, 1f)
            val leftOffset = maxWidth * aFrac
            val segWidth = maxWidth * (bFrac - aFrac)
            Box(
                Modifier
                    .offset(x = leftOffset)
                    .width(segWidth)
                    .height(thick)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        androidx.compose.ui.graphics.Brush.horizontalGradient(
                            listOf(VColor.AccentA.copy(alpha = 0.7f), VColor.AccentB.copy(alpha = 0.7f))
                        )
                    )
            )
            // Pin A marker
            Box(
                Modifier
                    .offset(x = (maxWidth * aFrac - 4.dp).coerceAtLeast(0.dp))
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(VColor.AccentA)
            )
            // Pin B marker
            Box(
                Modifier
                    .offset(x = (maxWidth * bFrac - 4.dp).coerceAtLeast(0.dp))
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(VColor.AccentB)
            )
        }

        // Bookmark dots
        if (durationMs > 0 && bookmarks.isNotEmpty()) {
            bookmarks.forEach { bm ->
                val bmFrac = (bm.toFloat() / durationMs).coerceIn(0f, 1f)
                Box(
                    Modifier
                        .offset(x = (maxWidth * bmFrac - 3.dp).coerceAtLeast(0.dp))
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(VColor.Warning)
                )
            }
        }

        // Played progress
        Box(
            Modifier
                .fillMaxWidth(shown)
                .height(thick)
                .clip(RoundedCornerShape(50))
                .background(Color.White)
        )
        // Scrubber thumb
        val thumbOffset = (maxWidth * shown - 7.dp).coerceAtLeast(0.dp)
        Box(
            Modifier
                .offset(x = thumbOffset)
                .size(if (dragging) 20.dp else 14.dp)
                .clip(CircleShape)
                .background(Color.White)
        )
    }
}
