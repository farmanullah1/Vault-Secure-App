package com.example.ui.screens.markup

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid

@Composable
internal fun PhotoMarkupLoadingState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(color = VColor.AccentSolid)
        Text("Loading secure image...", color = VColor.TextSecondary, fontSize = 13.sp)
    }
}

@Composable
internal fun PhotoMarkupErrorState(
    canRetry: Boolean,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(Icons.Default.Clear, contentDescription = null, tint = VColor.Danger, modifier = Modifier.size(48.dp))
        Text("Unable to load image", color = VColor.TextPrimary, fontWeight = FontWeight.Bold)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (canRetry) {
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("markup_retry_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retry")
                }
            }
            OutlinedButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
                Text("Go Back", color = VColor.TextPrimary)
            }
        }
    }
}

internal fun rotateBitmapSafe(source: Bitmap, degrees: Float): Bitmap? = runCatching {
    val matrix = android.graphics.Matrix().apply { postRotate(degrees) }
    Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}.getOrNull()

internal fun flipBitmapSafe(source: Bitmap, horizontal: Boolean): Bitmap? = runCatching {
    val matrix = android.graphics.Matrix().apply {
        postScale(if (horizontal) -1f else 1f, if (horizontal) 1f else -1f)
    }
    Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
}.getOrNull()

internal sealed class MarkupCropResult {
    data class Success(val bitmap: Bitmap, val width: Int, val height: Int) : MarkupCropResult()
    data object TooSmall : MarkupCropResult()
    data object OutOfMemory : MarkupCropResult()
}

internal fun cropBitmapSafe(source: Bitmap, cropNormRect: Rect): MarkupCropResult {
    val cw = (cropNormRect.width * source.width).toInt()
    val ch = (cropNormRect.height * source.height).toInt()
    if (cw < 24 || ch < 24) return MarkupCropResult.TooSmall
    val pxL = (cropNormRect.left * source.width).toInt().coerceIn(0, source.width - 1)
    val pxT = (cropNormRect.top * source.height).toInt().coerceIn(0, source.height - 1)
    val pxW = cw.coerceAtMost(source.width - pxL)
    val pxH = ch.coerceAtMost(source.height - pxT)
    if (pxW <= 8 || pxH <= 8) return MarkupCropResult.TooSmall
    val cropped = runCatching {
        Bitmap.createBitmap(source, pxL, pxT, pxW, pxH)
    }.getOrNull() ?: return MarkupCropResult.OutOfMemory
    return MarkupCropResult.Success(cropped, pxW, pxH)
}
