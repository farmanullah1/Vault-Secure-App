package com.example.ui.screens.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import androidx.camera.core.ImageProxy
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.health.VaultBannerError
import com.example.ui.components.VaultErrorBanner
import com.example.ui.theme.Dimens
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.theme.onAccentSolid
import com.example.viewmodel.CameraCaptureMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CameraPermissionPromptScaffold(
    mode: CameraCaptureMode,
    isQrMode: Boolean,
    errorBanner: VaultBannerError?,
    onRetryError: () -> Unit,
    onDismissError: () -> Unit,
    onGrantPermission: () -> Unit,
    onBack: () -> Unit
) {
    VaultAmbientBackground(tintColor = VColor.Photos, modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            topBar = {
                Column {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = VColor.Bg.copy(alpha = 0.94f)),
                        navigationIcon = {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(Dimens.Touch)
                                    .testTag("camera_permission_back_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = VColor.TextPrimary)
                            }
                        },
                        title = {
                            Text(
                                when (mode) {
                                    CameraCaptureMode.SCAN_PDF -> "Document Scanner"
                                    CameraCaptureMode.QR_2FA -> "2FA QR Scanner"
                                    CameraCaptureMode.PHOTO -> "Private Camera"
                                },
                                color = VColor.TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                    HorizontalDivider(color = VColor.Outline.copy(alpha = 0.6f), thickness = 0.5.dp)
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                VaultErrorBanner(
                    error = errorBanner,
                    onRetry = onRetryError,
                    onDismiss = onDismissError
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.widthIn(max = 420.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_scanner),
                            contentDescription = "Private Camera & Scanner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(190.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .border(Dimens.Border, VColor.Outline, RoundedCornerShape(24.dp))
                        )
                        Spacer(Modifier.height(18.dp))
                        Text(
                            if (isQrMode) "Scan 2FA Authenticator QR" else "Capture Directly Into Vault",
                            style = MaterialTheme.typography.titleLarge,
                            color = VColor.TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (isQrMode) {
                                "Point your camera at a setup QR code to save the TOTP authenticator secret directly inside Secret Wallet."
                            } else {
                                "Photos and multi-page PDF scans stay inside encrypted vault storage without ever appearing in public device galleries."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = VColor.TextSecondary
                        )
                        Spacer(Modifier.height(20.dp))
                        PrimaryButton(
                            text = "Grant Camera Permission",
                            onClick = onGrantPermission,
                            modifier = Modifier.testTag("grant_camera_button")
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CameraTopModeOverlay(
    mode: CameraCaptureMode,
    isQrMode: Boolean,
    flashEnabled: Boolean,
    errorBanner: VaultBannerError?,
    onSelectMode: (CameraCaptureMode) -> Unit,
    onToggleFlash: () -> Unit,
    onToggleFrontCamera: () -> Unit,
    onRetryError: () -> Unit,
    onDismissError: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(Dimens.Touch)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .testTag("camera_close_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Close", tint = Color.White)
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(
                    CameraCaptureMode.PHOTO to "Photo",
                    CameraCaptureMode.SCAN_PDF to "Scan PDF",
                    CameraCaptureMode.QR_2FA to "2FA QR"
                ).forEach { (chipMode, label) ->
                    val selected = mode == chipMode
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMode(chipMode) },
                        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        colors = VaultThemeDefaults.filterChipColors(
                            containerColor = Color.White.copy(alpha = 0.12f),
                            labelColor = Color.White.copy(alpha = 0.88f),
                            selectedContainerColor = VColor.AccentSolid,
                            selectedLabelColor = onAccentSolid()
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = Color.White.copy(alpha = 0.25f),
                            selectedBorderColor = VColor.AccentSolid
                        ),
                        modifier = Modifier
                            .heightIn(min = Dimens.Touch)
                            .testTag("camera_mode_${chipMode.name.lowercase()}")
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = onToggleFlash,
                    modifier = Modifier
                        .size(Dimens.Touch)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                ) {
                    Icon(
                        if (flashEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                        contentDescription = "Flash",
                        tint = if (flashEnabled) Color(0xFFFBBF24) else Color.White
                    )
                }
                if (!isQrMode) {
                    IconButton(
                        onClick = onToggleFrontCamera,
                        modifier = Modifier
                            .size(Dimens.Touch)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.55f))
                    ) {
                        Icon(Icons.Filled.Cameraswitch, contentDescription = "Switch Camera", tint = Color.White)
                    }
                }
            }
        }

        VaultErrorBanner(
            error = errorBanner,
            onRetry = onRetryError,
            onDismiss = onDismissError
        )
    }
}

@Composable
internal fun CameraBottomDock(
    isScanMode: Boolean,
    isCapturing: Boolean,
    scannedPages: List<Bitmap>,
    onRemovePage: (Int) -> Unit,
    onCapture: () -> Unit,
    onSavePdfClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.65f))
            .navigationBarsPadding()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isScanMode && scannedPages.isNotEmpty()) {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(
                    scannedPages,
                    key = { index, bmp -> "${index}_${System.identityHashCode(bmp)}" }
                ) { index, bmp ->
                    Box(modifier = Modifier.size(64.dp, 84.dp)) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Scanned page ${index + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        )
                        IconButton(
                            onClick = { onRemovePage(index) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(Dimens.Touch)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(22.dp)
                                    .background(Color.Black.copy(alpha = 0.72f), CircleShape)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove page", tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Box(modifier = Modifier.width(100.dp), contentAlignment = Alignment.Center) {
                if (isScanMode) {
                    Text(
                        "${scannedPages.size} page(s)",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            IconButton(
                onClick = onCapture,
                modifier = Modifier
                    .size(74.dp)
                    .clip(CircleShape)
                    .border(4.dp, Color.White, CircleShape)
                    .background(if (isCapturing) Color.Gray else Color.White.copy(alpha = 0.25f))
                    .testTag("camera_shutter_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(if (isScanMode) Color(0xFF34D399) else Color.White)
                )
            }

            Box(modifier = Modifier.width(112.dp), contentAlignment = Alignment.Center) {
                if (isScanMode && scannedPages.isNotEmpty()) {
                    Button(
                        onClick = onSavePdfClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VColor.AccentSolid,
                            contentColor = onAccentSolid()
                        ),
                        modifier = Modifier
                            .heightIn(min = Dimens.Touch)
                            .testTag("save_scan_pdf_button")
                    ) {
                        Text("Save PDF", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
internal fun CameraPdfTitleDialog(
    pdfTitle: String,
    onTitleChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VColor.Surface1,
        title = { Text("Export Multi-Page PDF", color = VColor.TextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = pdfTitle,
                    onValueChange = onTitleChange,
                    label = { Text("Document filename") },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.AccentSolid,
                    contentColor = onAccentSolid()
                ),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Save to Vault")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) { Text("Cancel", color = VColor.TextSecondary) }
        }
    )
}

internal fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
    val buffer = image.planes.firstOrNull()?.buffer ?: return null
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
    val rotation = image.imageInfo.rotationDegrees
    if (rotation == 0) return decoded
    val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
    return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
}

internal fun applyDocumentScanContrastFilter(source: Bitmap): Bitmap {
    val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    val satMatrix = ColorMatrix().apply { setSaturation(0.08f) }
    val contrast = 1.48f
    val translate = (-0.5f * contrast + 0.5f) * 255f
    val contrastMatrix = ColorMatrix(
        floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f
        )
    )
    satMatrix.postConcat(contrastMatrix)
    val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(satMatrix) }
    canvas.drawBitmap(source, 0f, 0f, paint)
    return result
}
