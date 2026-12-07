package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.IntruderEventEntity
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalVaultColors
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultModalBottomSheet
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.formatRelativeTime

/**
 * Security Alert Sheet shown to the real owner after successful unlock if wrong attempts occurred.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityAlertSheet(
    unseenEvents: List<IntruderEventEntity>,
    onDismiss: () -> Unit,
    onViewLog: () -> Unit,
    onDeletePhotos: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
) {
    if (unseenEvents.isEmpty()) return

    val colors = LocalVaultColors.current
    val latestEvent = unseenEvents.first()
    val attemptCount = unseenEvents.size
    val relativeTime = remember(latestEvent.timestamp) { formatRelativeTime(latestEvent.timestamp) }

    VaultModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.postAuthSheetBackground,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.dialogPadding, vertical = Dimens.space3)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.space3)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(colors.dangerContainer, CircleShape)
                        .border(Dimens.border1, VColor.Danger.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.WarningAmber,
                        contentDescription = "Alert",
                        tint = VColor.Danger,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column {
                    Text(
                        text = if (attemptCount == 1) "1 wrong unlock attempt noticed" else "$attemptCount wrong unlock attempts noticed",
                        color = VColor.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "$relativeTime • Via ${latestEvent.entryPoint}",
                        color = VColor.TextSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(Dimens.space4))

            val photos = unseenEvents.mapNotNull { it.photoUri }.take(3)
            if (photos.isNotEmpty()) {
                Text(
                    text = "Captured Snapshots (${photos.size})",
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(Dimens.space2))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.itemGapLarge),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(photos, key = { it }) { photoUri ->
                        Box(
                            modifier = Modifier
                                .size(width = 84.dp, height = 112.dp)
                                .clip(Dimens.shapeThumbnail)
                                .background(VColor.Surface2)
                                .border(Dimens.border1, VColor.Outline, Dimens.shapeThumbnail)
                        ) {
                            AsyncImage(
                                model = photoUri,
                                contentDescription = "Intruder photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.matchParentSize()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(Dimens.space4))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.space2)
            ) {
                val onAccent = onAccentSolid()
                Button(
                    onClick = {
                        onDismiss()
                        onViewLog()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccent),
                    shape = Dimens.shapeButton,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.buttonSecondaryHeight)
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        tint = onAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Review Log", color = onAccent, style = MaterialTheme.typography.labelLarge)
                }

                OutlinedButton(
                    onClick = onDeletePhotos,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VColor.Danger),
                    border = BorderStroke(1.dp, VColor.Danger.copy(alpha = 0.5f)),
                    shape = Dimens.shapeButton,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = Dimens.buttonSecondaryHeight)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear", style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(Dimens.space2))

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = VColor.Surface3),
                shape = Dimens.shapeButton,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = Dimens.buttonSecondaryHeight)
            ) {
                Text("Dismiss", color = VColor.TextSecondary, style = MaterialTheme.typography.labelLarge)
            }

            Spacer(modifier = Modifier.height(Dimens.space3))
        }
    }
}
