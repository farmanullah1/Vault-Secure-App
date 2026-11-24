package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.security.SensitiveClipboardManager
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor

/**
 * Floating live clipboard auto-wipe countdown pill rendered globally while a copied
 * credential or 2FA code is sitting on the system clipboard.
 */
@Composable
fun ClipboardGuardPill(
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val remaining by SensitiveClipboardManager.remainingClearSeconds.collectAsState()
    val total by SensitiveClipboardManager.totalClearSeconds.collectAsState()

    AnimatedVisibility(
        visible = visible && remaining > 0,
        enter = fadeIn() + slideInVertically { -it / 2 },
        exit = fadeOut() + slideOutVertically { -it / 2 },
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp, vertical = 56.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = VColor.Surface1.copy(alpha = 0.96f),
                border = BorderStroke(1.dp, VColor.AccentSolid.copy(alpha = 0.4f)),
                shadowElevation = 8.dp,
                modifier = Modifier.testTag("clipboard_guard_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                ) {
                    val progress = (remaining.toFloat() / total.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    CircularProgressIndicator(
                        progress = { progress },
                        strokeWidth = 2.5.dp,
                        color = if (remaining <= 5) VColor.Warning else VColor.AccentSolid,
                        trackColor = VColor.Surface3,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Clipboard wipes in ${remaining}s",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = LocalMonoFontFamily.current,
                        fontWeight = FontWeight.SemiBold,
                        color = VColor.TextPrimary
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    TextButton(
                        onClick = { SensitiveClipboardManager.clearNow(context) },
                        modifier = Modifier.testTag("clipboard_wipe_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CleaningServices,
                            contentDescription = "Wipe clipboard now",
                            tint = VColor.Danger,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Wipe",
                            color = VColor.Danger,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
