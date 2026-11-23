package com.example.ui.screens.pdf

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.DiagLog
import com.example.ui.theme.Dimens
import com.example.ui.theme.VColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class PdfColorFilterMode(val label: String) {
    NORMAL("Original"),
    NIGHT_INVERT("Dark"),
    WARM_SEPIA("Sepia");

    fun next(): PdfColorFilterMode = when (this) {
        NORMAL -> NIGHT_INVERT
        NIGHT_INVERT -> WARM_SEPIA
        WARM_SEPIA -> NORMAL
    }
}

fun pdfColorFilterFor(mode: PdfColorFilterMode): ColorFilter? = when (mode) {
    PdfColorFilterMode.NORMAL -> null
    PdfColorFilterMode.NIGHT_INVERT -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    PdfColorFilterMode.WARM_SEPIA -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.96f, 0f, 0f, 0f, 8f,
                0f, 0.90f, 0f, 0f, 4f,
                0f, 0f, 0.74f, 0f, -4f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
}

@Composable
internal fun PdfPageCard(
    pageIndex: Int,
    renderer: PdfRenderer,
    cachedBitmap: Bitmap?,
    filterMode: PdfColorFilterMode,
    onBitmapRendered: (Bitmap) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var pageError by remember { mutableStateOf(false) }
    var pageRetryNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(pageIndex, renderer, cachedBitmap, pageRetryNonce) {
        if (cachedBitmap == null) {
            pageError = false
            val rendered: Bitmap? = withContext(Dispatchers.IO) {
                try {
                    synchronized(renderer) {
                        val page = renderer.openPage(pageIndex)
                        val width = (page.width * 2).coerceAtLeast(1)
                        val height = (page.height * 2).coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(AndroidColor.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        page.close()
                        bitmap
                    }
                } catch (e: Exception) {
                    DiagLog.e("PdfViewer", "Failed rendering page=$pageIndex", e)
                    null
                }
            }
            if (rendered != null) {
                onBitmapRendered(rendered)
            } else {
                pageError = true
            }
        }
    }

    val pageSurfaceColor = when (filterMode) {
        PdfColorFilterMode.NORMAL -> Color.White
        PdfColorFilterMode.NIGHT_INVERT -> Color(0xFF141416)
        PdfColorFilterMode.WARM_SEPIA -> Color(0xFFF4ECD8)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.RadiusCard))
            .background(pageSurfaceColor)
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 4f)
                    if (scale > 1f) {
                        offset += pan
                    } else {
                        offset = Offset.Zero
                    }
                }
            }
            .testTag("pdf_page_$pageIndex")
    ) {
        val safeBmp = cachedBitmap?.takeIf { !it.isRecycled }
        if (safeBmp != null) {
            Image(
                bitmap = safeBmp.asImageBitmap(),
                contentDescription = "PDF Page ${pageIndex + 1}",
                colorFilter = pdfColorFilterFor(filterMode),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(safeBmp.width.toFloat() / safeBmp.height.toFloat())
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
        } else if (pageError) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .background(VColor.Surface2)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = VColor.Warning,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Page ${pageIndex + 1} could not be rendered",
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { pageRetryNonce++ },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Retry Page")
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .background(VColor.Surface2),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    color = VColor.AccentA,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
    }
}
