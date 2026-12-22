package com.example.ui.screens.pdfstudio

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.ui.screens.pdf.SerializedPdfController
import com.example.ui.theme.VColor

/**
 * Lightweight preview cell for a single PDF page inside Organize and Split workbenches.
 * Caches rendered thumbnails in [thumbCache] and applies live rotation via [graphicsLayer]
 * without re-rendering bitmaps on every tap.
 */
@Composable
internal fun PdfStudioPageThumbnail(
    controller: SerializedPdfController?,
    pageIndex: Int,
    rotationDegrees: Int,
    thumbCache: MutableMap<Int, Bitmap>,
    modifier: Modifier = Modifier
) {
    var bitmap by remember(controller, pageIndex) {
        mutableStateOf(thumbCache[pageIndex])
    }
    var isLoading by remember(controller, pageIndex) {
        mutableStateOf(bitmap == null && controller != null)
    }

    LaunchedEffect(controller, pageIndex) {
        if (controller == null) {
            bitmap = null
            isLoading = false
            return@LaunchedEffect
        }
        val cached = thumbCache[pageIndex]
        if (cached != null) {
            bitmap = cached
            isLoading = false
            return@LaunchedEffect
        }
        isLoading = true
        val rendered = controller.renderThumbnail(pageIndex)
        if (rendered != null) {
            thumbCache[pageIndex] = rendered
            bitmap = rendered
        }
        isLoading = false
    }

    Box(
        modifier = modifier.background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        when {
            bmp != null -> {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Page ${pageIndex + 1} preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = rotationDegrees.toFloat() }
                )
            }
            isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(VColor.Surface2),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = VColor.AccentSolid,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(VColor.Surface2),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = null,
                        tint = VColor.TextTertiary,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
    }
}
