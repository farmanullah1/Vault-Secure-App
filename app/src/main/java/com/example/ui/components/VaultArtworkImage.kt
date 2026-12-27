package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.ui.theme.VColor
import com.example.ui.util.LocalReduceMotion

/**
 * Loads bundled raster drawable artwork asynchronously via Coil with inexact
 * slot-sized decoding, subtle crossfade (honoring [LocalReduceMotion]), and a
 * safe [painterResource] fallback in Compose Preview / inspection mode.
 */
@Composable
fun VaultArtworkImage(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 1f
) {
    val isPreview = LocalInspectionMode.current
    val previewPainter = if (isPreview) painterResource(id = resId) else null
    val context = LocalContext.current
    val reduceMotion = LocalReduceMotion.current

    val model = remember(context, resId, reduceMotion) {
        ImageRequest.Builder(context)
            .data(resId)
            .precision(Precision.INEXACT)
            .crossfade(if (reduceMotion) 0 else 180)
            .build()
    }

    AsyncImage(
        model = if (isPreview) resId else model,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        alpha = alpha,
        modifier = modifier
    )
}

/**
 * Unified minimal glass frame for secondary empty-state and hero illustrations.
 */
@Composable
fun MinimalArtworkFrame(
    @DrawableRes resId: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    contentScale: ContentScale = ContentScale.Crop,
    alpha: Float = 0.94f
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .clip(shape)
            .border(0.75.dp, VColor.Outline.copy(alpha = 0.5f), shape)
    ) {
        VaultArtworkImage(
            resId = resId,
            contentDescription = contentDescription,
            contentScale = contentScale,
            alpha = alpha,
            modifier = Modifier.matchParentSize()
        )
    }
}
