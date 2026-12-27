package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.Motion
import com.example.ui.theme.VColor
import com.example.ui.theme.pressable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

/**
 * TransientHost (Code Pack C2 & Spec v6 §6.3).
 * Renders transient popups (3.5s normal / 4s with action) with glass styling,
 * animated slide-up, swipe-to-dismiss, and accessibility compliance.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransientHost(
    messenger: TransientMessenger,
    modifier: Modifier = Modifier,
    bottomPadding: Dp = 104.dp
) {
    var current by remember { mutableStateOf<Popup?>(null) }
    LaunchedEffect(messenger) {
        messenger.events.collectLatest { p ->
            current = p
            delay(if (p.actionLabel != null) Motion.POPUP_ACTION_MS else Motion.POPUP_MS)
            current = null
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.BottomCenter
    ) {
        AnimatedVisibility(
            visible = current != null,
            enter = fadeIn(tween(Motion.MICRO)) + slideInVertically(Motion.spring()) { it / 2 },
            exit = fadeOut(tween(Motion.MICRO)) + slideOutVertically { it / 2 },
            modifier = Modifier.padding(bottom = bottomPadding, start = Dimens.EdgeMargin, end = Dimens.EdgeMargin)
        ) {
            val p = current ?: return@AnimatedVisibility
            val dismissState = rememberSwipeToDismissBoxState(
                confirmValueChange = {
                    if (it != SwipeToDismissBoxValue.Settled) {
                        current = null
                        true
                    } else false
                }
            )
            SwipeToDismissBox(state = dismissState, backgroundContent = {}) {
                GlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                    radius = 16.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = p.text,
                            modifier = Modifier.weight(1f),
                            color = if (p.isError) VColor.Danger else VColor.TextPrimary,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2
                        )
                        if (p.actionLabel != null) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .heightIn(min = Dimens.Touch)
                                    .pressable({
                                        p.onAction?.invoke()
                                        current = null
                                    })
                                    .padding(horizontal = 12.dp)
                                    .testTag("transient_action_button")
                            ) {
                                Text(
                                    text = p.actionLabel,
                                    color = VColor.AccentB,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
