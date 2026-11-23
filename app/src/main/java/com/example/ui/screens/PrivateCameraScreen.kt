package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.core.DiagLog
import com.example.data.health.ErrorCategory
import com.example.data.model.SecretWalletPayload
import com.example.data.model.WalletCategory
import com.example.security.QrCodeDecoder
import com.example.security.TotpConfig
import com.example.security.TotpGenerator
import com.example.ui.components.VaultErrorBanner
import com.example.ui.screens.camera.QrScannerReticleOverlay
import com.example.ui.screens.camera.ScannedQr2FaConfirmDialog
import com.example.ui.theme.Dimens
import com.example.ui.theme.PrimaryButton
import com.example.ui.theme.VColor
import com.example.ui.theme.VaultAmbientBackground
import com.example.ui.theme.VaultThemeDefaults
import com.example.ui.util.Haptics
import com.example.viewmodel.CameraCaptureMode
import com.example.viewmodel.VaultViewModel
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivateCameraScreen(
    viewModel: VaultViewModel,
    initialMode: CameraCaptureMode = CameraCaptureMode.PHOTO,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val errorBanner by viewModel.errorBanner.collectAsState()
    var mode by remember(initialMode) { mutableStateOf(initialMode) }
    val isScanMode = mode == CameraCaptureMode.SCAN_PDF
    val isQrMode = mode == CameraCaptureMode.QR_2FA
    var useFrontCamera by remember { mutableStateOf(false) }
    var flashEnabled by remember { mutableStateOf(false) }
    var isCapturing by remember { mutableStateOf(false) }
    var cameraRetryNonce by remember { mutableIntStateOf(0) }
    val scannedPages = remember { mutableStateListOf<Bitmap>() }
    var showPdfNameDialog by remember { mutableStateOf(false) }
    var pdfTitle by remember { mutableStateOf("Document_Scan") }
    var scannedQrCandidate by remember { mutableStateOf<Pair<String, TotpConfig>?>(null) }

    if (!hasCameraPermission) {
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
                                    fontWeight = FontWeight.Bold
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
                        onRetry = { viewModel.retryLastError() },
                        onDismiss = { viewModel.dismissError() }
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
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier.testTag("grant_camera_button")
                        )
                    }
                }
                }
            }
        }
        return
    }

    val previewView = remember { PreviewView(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val qrDialogOpen = remember { AtomicBoolean(false) }
    val lastQrAnalyzeMs = remember { AtomicLong(0L) }

    LaunchedEffect(scannedQrCandidate) {
        qrDialogOpen.set(scannedQrCandidate != null)
    }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    val imageCapture = remember(useFrontCamera, flashEnabled) {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setFlashMode(if (flashEnabled) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF)
            .build()
    }
    val imageAnalysis = remember {
        ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
    }

    DisposableEffect(mode, useFrontCamera, flashEnabled, imageCapture, lifecycleOwner, cameraRetryNonce) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        cameraProviderFuture.addListener({
            try {
                val provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().apply {
                    setSurfaceProvider(previewView.surfaceProvider)
                }
                val selector = if (useFrontCamera && !isQrMode) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                provider.unbindAll()
                if (isQrMode) {
                    imageAnalysis.setAnalyzer(analysisExecutor) { image ->
                        try {
                            val now = android.os.SystemClock.elapsedRealtime()
                            if (qrDialogOpen.get() || now - lastQrAnalyzeMs.get() < 160L) {
                                return@setAnalyzer
                            }
                            lastQrAnalyzeMs.set(now)
                            val yPlane = image.planes.firstOrNull() ?: return@setAnalyzer
                            val buffer = yPlane.buffer
                            val bytes = ByteArray(buffer.remaining())
                            buffer.get(bytes)
                            val decoded = QrCodeDecoder.decodeYuvPlane(
                                yBytes = bytes,
                                width = image.width,
                                height = image.height,
                                rowStride = yPlane.rowStride
                            )
                            if (!decoded.isNullOrBlank()) {
                                val parsed = TotpGenerator.parseInput(decoded)
                                val isOtpAuth = decoded.startsWith("otpauth://", ignoreCase = true)
                                if (parsed != null && (isOtpAuth || parsed.secretBase32.length >= 16)) {
                                    if (qrDialogOpen.compareAndSet(false, true)) {
                                        mainExecutor.execute {
                                            Haptics.tap()
                                            scannedQrCandidate = decoded to parsed
                                        }
                                    }
                                }
                            }
                        } catch (e: Exception) {
                            DiagLog.w("PrivateCamera", "QR frame analysis error: ${e.javaClass.simpleName}")
                        } finally {
                            image.close()
                        }
                    }
                    val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis)
                    camera.cameraControl.enableTorch(flashEnabled)
                } else {
                    imageAnalysis.clearAnalyzer()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imageCapture)
                }
            } catch (e: Exception) {
                DiagLog.e("PrivateCamera", "Camera bind failed", e)
                viewModel.reportError(
                    title = "Camera Unavailable",
                    message = e.message ?: "Unable to initialize camera preview.",
                    category = ErrorCategory.CAMERA,
                    retryAction = { cameraRetryNonce++ }
                )
            }
        }, mainExecutor)

        onDispose {
            imageAnalysis.clearAnalyzer()
            try {
                cameraProviderFuture.get().unbindAll()
            } catch (_: Exception) {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .imePadding()
    ) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.fillMaxSize()
        )

        if (isQrMode) {
            QrScannerReticleOverlay(
                hintText = "Align a 2FA QR code inside the frame"
            )
        }

        // Top controls overlay + Error banner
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
                            onClick = { mode = chipMode },
                            label = { Text(label) },
                            colors = VaultThemeDefaults.filterChipColors(
                                containerColor = Color.White.copy(alpha = 0.12f),
                                labelColor = Color.White.copy(alpha = 0.88f),
                                selectedContainerColor = VColor.AccentSolid,
                                selectedLabelColor = Color.White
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
                        onClick = { flashEnabled = !flashEnabled },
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
                            onClick = { useFrontCamera = !useFrontCamera },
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
                onRetry = { viewModel.retryLastError() },
                onDismiss = { viewModel.dismissError() }
            )
        }

        // Bottom dock: multi-page scan strip + shutter (hidden in QR_2FA live scan mode)
        if (!isQrMode) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .navigationBarsPadding()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (isScanMode && scannedPages.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(scannedPages) { index, bmp ->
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
                                    onClick = { scannedPages.removeAt(index) },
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

                    // Shutter button
                    IconButton(
                        onClick = {
                            if (isCapturing) return@IconButton
                            Haptics.tap()
                            isCapturing = true
                            imageCapture.takePicture(
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageCapturedCallback() {
                                    override fun onCaptureSuccess(image: ImageProxy) {
                                        val rawBitmap = imageProxyToBitmap(image)
                                        image.close()
                                        isCapturing = false
                                        if (rawBitmap != null) {
                                            if (isScanMode) {
                                                val enhanced = applyDocumentScanContrastFilter(rawBitmap)
                                                scannedPages.add(enhanced)
                                                viewModel.messenger.show("Added scan page ${scannedPages.size}")
                                            } else {
                                                viewModel.saveCameraPhoto(rawBitmap, isScanEnhancement = false)
                                            }
                                        } else {
                                            DiagLog.w("PrivateCamera", "Captured frame decoded null")
                                            viewModel.reportError(
                                                title = "Capture Decode Failed",
                                                message = "Could not process the captured image frame. Please try again.",
                                                category = ErrorCategory.CAMERA
                                            )
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        isCapturing = false
                                        DiagLog.e("PrivateCamera", "Capture failed code=${exception.imageCaptureError}", exception)
                                        viewModel.reportError(
                                            title = "Capture Failed",
                                            message = exception.message ?: "Camera could not capture image.",
                                            category = ErrorCategory.CAMERA
                                        )
                                    }
                                }
                            )
                        },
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
                                onClick = { showPdfNameDialog = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VColor.AccentSolid,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .heightIn(min = Dimens.Touch)
                                    .testTag("save_scan_pdf_button")
                            ) {
                                Text("Save PDF")
                            }
                        }
                    }
                }
            }
        }
    }

    scannedQrCandidate?.let { (rawPayload, config) ->
        ScannedQr2FaConfirmDialog(
            rawPayload = rawPayload,
            parsedConfig = config,
            onDismiss = {
                scannedQrCandidate = null
                qrDialogOpen.set(false)
            },
            onConfirmSave = { title, account, issuer, totpRaw ->
                viewModel.saveWalletEntry(
                    id = 0L,
                    title = title,
                    category = WalletCategory.LOGIN,
                    usernameOrHint = account,
                    payload = SecretWalletPayload(
                        websiteOrIssuer = issuer,
                        totpSecret = totpRaw
                    ),
                    isFavorite = false
                )
                viewModel.messenger.show("Saved '$title' 2FA to Secret Wallet")
                scannedQrCandidate = null
                qrDialogOpen.set(false)
                onBack()
            }
        )
    }

    if (showPdfNameDialog) {
        AlertDialog(
            onDismissRequest = { showPdfNameDialog = false },
            containerColor = VColor.Surface1,
            title = { Text("Export Multi-Page PDF", color = VColor.TextPrimary) },
            text = {
                OutlinedTextField(
                    value = pdfTitle,
                    onValueChange = { pdfTitle = it },
                    label = { Text("Document filename") },
                    singleLine = true,
                    colors = VaultThemeDefaults.outlinedTextFieldColors(containerColor = VColor.Surface2),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pagesCopy = scannedPages.toList()
                        showPdfNameDialog = false
                        viewModel.saveDocumentScanPdf(pagesCopy, pdfTitle) {
                            scannedPages.clear()
                            onBack()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) {
                    Text("Save to Vault")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showPdfNameDialog = false },
                    modifier = Modifier.heightIn(min = Dimens.Touch)
                ) { Text("Cancel", color = VColor.TextSecondary) }
            }
        )
    }
}

private fun imageProxyToBitmap(image: ImageProxy): Bitmap? {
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
