package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.DiagLog
import com.example.data.model.VaultMediaItem
import com.example.ui.theme.Dimens
import com.example.ui.theme.GlassPanel
import com.example.ui.theme.VColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Native in-app PDF document viewer.
 * Uses Android's built-in PdfRenderer to securely render PDF pages without
 * transmitting document data to external third-party applications.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfViewerScreen(
    item: VaultMediaItem?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pfd by remember { mutableStateOf<ParcelFileDescriptor?>(null) }
    var pdfRenderer by remember { mutableStateOf<PdfRenderer?>(null) }
    var pageCount by remember { mutableIntStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var retryNonce by remember { mutableIntStateOf(0) }

    val pageBitmaps = remember { mutableStateMapOf<Int, Bitmap>() }
    val listState = rememberLazyListState()

    val currentPage by remember {
        derivedStateOf {
            if (pageCount == 0) 1 else (listState.firstVisibleItemIndex + 1).coerceIn(1, pageCount)
        }
    }

    BackHandler { onBack() }

    // Initialize PdfRenderer
    DisposableEffect(item?.uriString, retryNonce) {
        val uriStr = item?.uriString
        if (uriStr.isNullOrBlank()) {
            errorMessage = "No document selected"
            isLoading = false
            return@DisposableEffect onDispose {}
        }

        isLoading = true
        errorMessage = null
        pageCount = 0

        val loadJob = scope.launch(Dispatchers.IO) {
            try {
                val uri = Uri.parse(uriStr)
                val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
                if (descriptor != null) {
                    val renderer = PdfRenderer(descriptor)
                    withContext(Dispatchers.Main) {
                        pfd = descriptor
                        pdfRenderer = renderer
                        pageCount = renderer.pageCount
                        isLoading = false
                    }
                } else {
                    DiagLog.w("PdfViewer", "Null file descriptor id=${item.id}")
                    withContext(Dispatchers.Main) {
                        errorMessage = "Unable to open document file descriptor"
                        isLoading = false
                    }
                }
            } catch (e: Exception) {
                DiagLog.e("PdfViewer", "Failed opening PDF id=${item.id}", e)
                withContext(Dispatchers.Main) {
                    errorMessage = "Failed to load PDF: ${e.localizedMessage ?: "File may be encrypted or corrupted"}"
                    isLoading = false
                }
            }
        }

        onDispose {
            loadJob.cancel()
            pageBitmaps.values.forEach { runCatching { it.recycle() } }
            pageBitmaps.clear()
            runCatching { pdfRenderer?.close() }
            runCatching { pfd?.close() }
            pdfRenderer = null
            pfd = null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(VColor.Bg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("pdf_viewer_screen")
    ) {
        // Top App Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("pdf_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = VColor.TextPrimary
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item?.fileName ?: "Document Viewer",
                    color = VColor.TextPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (pageCount > 0) "$pageCount pages" else "PDF Document",
                    color = VColor.TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            if (pageCount > 0) {
                GlassPanel(radius = Dimens.RadiusChip) {
                    Text(
                        text = "$currentPage / $pageCount",
                        color = VColor.AccentA,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Content Area
        Box(
            modifier = Modifier
                .fillMaxSize()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            when {
                isLoading -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = VColor.AccentA)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Rendering Document...", color = VColor.TextSecondary)
                    }
                }
                errorMessage != null -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "PDF load error",
                            tint = VColor.Danger,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = errorMessage ?: "Unknown error",
                            color = VColor.TextPrimary,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (!item?.uriString.isNullOrBlank()) {
                                Button(
                                    onClick = { retryNonce++ },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = VColor.AccentSolid,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("pdf_retry_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retry")
                                }
                            }
                            OutlinedButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("pdf_error_back_button")
                            ) {
                                Text("Go Back", color = VColor.TextPrimary)
                            }
                        }
                    }
                }
                pageCount > 0 && pdfRenderer != null -> {
                    val renderer = pdfRenderer!!
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(pageCount) { pageIndex ->
                            PdfPageCard(
                                pageIndex = pageIndex,
                                renderer = renderer,
                                cachedBitmap = pageBitmaps[pageIndex],
                                onBitmapRendered = { bmp -> pageBitmaps[pageIndex] = bmp }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageCard(
    pageIndex: Int,
    renderer: PdfRenderer,
    cachedBitmap: Bitmap?,
    onBitmapRendered: (Bitmap) -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var pageError by remember { mutableStateOf(false) }
    var pageRetryNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(pageIndex, renderer, pageRetryNonce) {
        if (cachedBitmap == null) {
            pageError = false
            val failed = withContext(Dispatchers.IO) {
                try {
                    synchronized(renderer) {
                        val page = renderer.openPage(pageIndex)
                        val width = (page.width * 2).coerceAtLeast(1)
                        val height = (page.height * 2).coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(AndroidColor.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        page.close()
                        onBitmapRendered(bitmap)
                    }
                    false
                } catch (e: Exception) {
                    DiagLog.e("PdfViewer", "Failed rendering page=$pageIndex", e)
                    true
                }
            }
            if (failed) {
                pageError = true
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Dimens.RadiusCard))
            .background(Color.White)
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
        if (cachedBitmap != null) {
            Image(
                bitmap = cachedBitmap.asImageBitmap(),
                contentDescription = "PDF Page ${pageIndex + 1}",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(cachedBitmap.width.toFloat() / cachedBitmap.height.toFloat())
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
