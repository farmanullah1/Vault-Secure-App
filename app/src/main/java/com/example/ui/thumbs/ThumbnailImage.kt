package com.example.ui.thumbs

import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.DarkCarbon
import com.example.ui.theme.TextMuted
import com.example.ui.theme.VaultCyan
import com.example.ui.theme.VaultEmerald

/**
 * Fallback typed icon tile when thumbnails are hidden or fail to load.
 */
@Composable
fun TypeIconTile(mediaType: String, fileName: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(DarkCarbon),
        contentAlignment = Alignment.Center
    ) {
        val icon = when (mediaType) {
            "VIDEO" -> Icons.Default.Movie
            "AUDIO" -> Icons.Default.Audiotrack
            "DOCUMENT", "NOTE" -> Icons.Default.Description
            else -> Icons.Default.Image
        }
        val tint = when (mediaType) {
            "VIDEO" -> VaultCyan
            "PHOTO" -> VaultEmerald
            else -> TextMuted
        }
        Icon(
            imageVector = icon,
            contentDescription = fileName,
            tint = tint,
            modifier = Modifier.size(28.dp)
        )
    }
}

/**
 * ThumbnailImage handles video frame extraction, photo loading, blur, and hide modes
 * according to Code Pack J and Spec Section 43.6.
 */
@Composable
fun ThumbnailImage(
    item: VaultMediaItem,
    thumbnailGenerator: ThumbnailGenerator? = null,
    modifier: Modifier = Modifier
) {
    val policy = LocalThumbPolicy.current
    val mode = policy.modeFor(item.mediaType)

    if (mode == ThumbMode.HIDE) {
        TypeIconTile(item.mediaType, item.fileName, modifier)
        return
    }

    val blurModifier = if (mode == ThumbMode.BLUR && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(24.dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(blurModifier),
        contentAlignment = Alignment.Center
    ) {
        when (item.mediaType) {
            "VIDEO" -> {
                var bitmap by remember(item.uriString) { mutableStateOf<Bitmap?>(null) }
                var isLoading by remember(item.uriString) { mutableStateOf(true) }

                LaunchedEffect(item.uriString) {
                    isLoading = true
                    bitmap = thumbnailGenerator?.loadVideoThumbnail(item.uriString)
                    isLoading = false
                }

                if (bitmap != null) {
                    Image(
                        bitmap = bitmap!!.asImageBitmap(),
                        contentDescription = item.fileName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else if (isLoading) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(DarkCarbon),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = VaultCyan.copy(alpha = 0.5f),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    TypeIconTile(item.mediaType, item.fileName, Modifier.fillMaxSize())
                }
            }

            "PHOTO" -> {
                val context = LocalContext.current
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(Uri.parse(item.uriString))
                        .crossfade(true)
                        .build(),
                    contentDescription = item.fileName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    error = {
                        TypeIconTile(item.mediaType, item.fileName, Modifier.fillMaxSize())
                    }
                )
            }

            else -> {
                TypeIconTile(item.mediaType, item.fileName, Modifier.fillMaxSize())
            }
        }
    }
}
