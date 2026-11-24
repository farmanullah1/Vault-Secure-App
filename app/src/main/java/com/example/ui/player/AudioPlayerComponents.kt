package com.example.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.util.Haptics
import com.example.ui.util.formatDuration

@Composable
fun AudioVinylArtwork(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "vinyl")
    val vinylAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(20000, easing = LinearEasing)),
        label = "vinyl_rotate"
    )

    Box(
        modifier = modifier
            .fillMaxWidth(0.76f)
            .aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            VColor.Audio.copy(alpha = if (isPlaying) 0.30f else 0.14f),
                            VColor.AccentB.copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize(0.86f)
                .clip(CircleShape)
                .border(1.5.dp, VColor.OutlineStrong.copy(alpha = 0.55f), CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF2C2D30), Color(0xFF141517), Color(0xFF0A0A0C))
                    )
                )
                .rotate(if (isPlaying) vinylAngle else 0f),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .fillMaxSize(0.68f)
                    .clip(CircleShape)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier
                        .size(108.dp)
                        .clip(CircleShape)
                        .background(VColor.Audio.copy(alpha = 0.90f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.Black),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = VColor.AccentB, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AudioQuickPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        color = if (active) VColor.Audio.copy(alpha = 0.16f) else VColor.Surface2,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (active) VColor.Audio else VColor.Outline),
        modifier = modifier
            .sizeIn(minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(icon, contentDescription = null, tint = if (active) VColor.Audio else VColor.TextSecondary, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) VColor.Audio else VColor.TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioQueueSheet(
    queueList: List<VaultMediaItem>,
    currentIndex: Int,
    onResetOrder: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onUpdateQueue: (List<VaultMediaItem>, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val currentItem = queueList.getOrNull(currentIndex)
    VaultModalBottomSheet(onDismissRequest = onDismiss, containerColor = VColor.Surface1) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Playing Queue (${queueList.size})", style = MaterialTheme.typography.titleLarge, color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
                TextButton(onClick = onResetOrder, modifier = Modifier.heightIn(min = Dimens.Touch)) {
                    Text("Reset Order", color = VColor.AccentSolid)
                }
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(queueList, key = { _, item -> item.id }) { idx, track ->
                    val isCurrent = idx == currentIndex
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) VColor.AccentContainer else VColor.Surface2,
                        border = BorderStroke(1.dp, if (isCurrent) VColor.AccentSolid else VColor.Outline),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                            onSelectIndex(idx)
                            onDismiss()
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${idx + 1}.", color = if (isCurrent) VColor.AccentSolid else VColor.TextTertiary, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.fileName, color = VColor.TextPrimary, fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(formatDuration(track.durationMs), style = MaterialTheme.typography.labelSmall, color = VColor.TextSecondary)
                            }
                            if (idx > 0) {
                                IconButton(
                                    onClick = {
                                        val mutable = queueList.toMutableList()
                                        val swapped = mutable[idx]; mutable[idx] = mutable[idx - 1]; mutable[idx - 1] = swapped
                                        onUpdateQueue(mutable, currentItem?.id)
                                    },
                                    modifier = Modifier.size(Dimens.Touch)
                                ) { Icon(Icons.Default.ArrowUpward, contentDescription = "Move up", tint = VColor.TextSecondary) }
                            }
                            if (idx < queueList.lastIndex) {
                                IconButton(
                                    onClick = {
                                        val mutable = queueList.toMutableList()
                                        val swapped = mutable[idx]; mutable[idx] = mutable[idx + 1]; mutable[idx + 1] = swapped
                                        onUpdateQueue(mutable, currentItem?.id)
                                    },
                                    modifier = Modifier.size(Dimens.Touch)
                                ) { Icon(Icons.Default.ArrowDownward, contentDescription = "Move down", tint = VColor.TextSecondary) }
                            }
                            if (queueList.size > 1) {
                                IconButton(
                                    onClick = {
                                        val remaining = queueList.toMutableList().apply { removeAt(idx) }
                                        onUpdateQueue(remaining, if (isCurrent) null else currentItem?.id)
                                    },
                                    modifier = Modifier.size(Dimens.Touch)
                                ) { Icon(Icons.Default.Close, contentDescription = "Remove from queue", tint = VColor.Danger) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudioSleepTimerSheet(
    sleepTimerActive: Boolean,
    sleepTimerRemainingSeconds: Long,
    onSelectMinutes: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val timerOptions = listOf(0, 5, 10, 15, 30, 45, 60)
    VaultModalBottomSheet(onDismissRequest = onDismiss, containerColor = VColor.Surface1) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Sleep Timer", color = VColor.TextPrimary, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Playback fades down smoothly and pauses automatically when the timer ends.", color = VColor.TextSecondary, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(4.dp))
            timerOptions.forEach { mins ->
                val isSelected = if (mins == 0) !sleepTimerActive else (sleepTimerRemainingSeconds in ((mins - 1) * 60 + 1)..(mins * 60))
                Surface(
                    color = if (isSelected) VColor.AccentSolid.copy(alpha = 0.14f) else VColor.Surface2,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (isSelected) VColor.AccentSolid else VColor.Outline),
                    modifier = Modifier.fillMaxWidth().clickable {
                        Haptics.tick()
                        onSelectMinutes(mins)
                        onDismiss()
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (mins == 0) "Off (Play continuously)" else "$mins minutes",
                            color = if (isSelected) VColor.AccentB else VColor.TextPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                        if (isSelected) {
                            Icon(Icons.Default.Check, contentDescription = "Selected", tint = VColor.AccentB, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}
