package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics

/**
 * Swipe-right to toggle Favorite, swipe-left to move to Trash (disabled cleanly
 * during multi-select mode). Uses SwipeToDismissBox which automatically mirrors for RTL.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableVaultRow(
    enabled: Boolean,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onMoveToTrash: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!enabled) {
        Box(modifier = modifier) { content() }
        return
    }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    Haptics.tick()
                    onToggleFavorite()
                    false // Snap back cleanly after toggling favorite
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    Haptics.tick()
                    onMoveToTrash()
                    false // Let reactive list removal animate it out cleanly
                }
                SwipeToDismissBoxValue.Settled -> false
            }
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val dir = dismissState.dismissDirection
            val bgColor by animateColorAsState(
                targetValue = when (dir) {
                    SwipeToDismissBoxValue.StartToEnd -> VColor.AccentSolid.copy(alpha = 0.22f)
                    SwipeToDismissBoxValue.EndToStart -> VColor.Danger.copy(alpha = 0.22f)
                    SwipeToDismissBoxValue.Settled -> Color.Transparent
                },
                label = "swipe_bg"
            )
            val align = if (dir == SwipeToDismissBoxValue.StartToEnd) Alignment.CenterStart else Alignment.CenterEnd
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = align
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (dir == SwipeToDismissBoxValue.StartToEnd) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Default.FavoriteBorder else Icons.Default.Favorite,
                            contentDescription = stringResource(R.string.photo_favorite_cd),
                            tint = VColor.AccentSolid,
                            modifier = Modifier.size(22.dp)
                        )
                    } else if (dir == SwipeToDismissBoxValue.EndToStart) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = VColor.Danger,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        },
        content = { content() }
    )
}
