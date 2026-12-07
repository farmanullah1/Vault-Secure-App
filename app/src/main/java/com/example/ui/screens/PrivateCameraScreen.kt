package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.DiagLog
import com.example.data.health.ErrorCategory
import com.example.data.model.SecretWalletPayload
import com.example.data.model.WalletCategory
import com.example.security.OtpMigrationParser
import com.example.security.QrCodeDecoder
import com.example.security.TotpConfig
import com.example.security.TotpGenerator
import com.example.ui.screens.camera.CameraBottomDock
import com.example.ui.screens.camera.CameraPdfTitleDialog
import com.example.ui.screens.camera.CameraPermissionPromptScaffold
import com.example.ui.screens.camera.CameraTopModeOverlay
import com.example.ui.screens.camera.QrScannerReticleOverlay
import com.example.ui.screens.camera.ScannedQr2FaConfirmDialog
import com.example.ui.screens.camera.applyDocumentScanContrastFilter
import com.example.ui.screens.camera.imageProxyToBitmap
import com.example.ui.screens.wallet.BatchTotpMigrationDialog
import com.example.ui.util.Haptics
import com.example.viewmodel.CameraCaptureMode
import com.example.viewmodel.VaultViewModel
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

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
    var scannedMigrationBatch by remember { mutableStateOf<List<TotpConfig>?>(null) }

    if (!hasCameraPermission) {
        CameraPermissionPromptScaffold(
            mode = mode,
            isQrMode = isQrMode,
            errorBanner = errorBanner,
            onRetryError = { viewModel.retryLastError() },
            onDismissError = { viewModel.dismissError() },
            onGrantPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onBack = onBack
        )
        return
    }

    val previewView = remember { PreviewView(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val qrDialogOpen = remember { AtomicBoolean(false) }
    val lastQrAnalyzeMs = remember { AtomicLong(0L) }

    LaunchedEffect(scannedQrCandidate, scannedMigrationBatch) {
        qrDialogOpen.set(scannedQrCandidate != null || scannedMigrationBatch != null)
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
        var disposed = false
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        val mainExecutor = ContextCompat.getMainExecutor(context)
        cameraProviderFuture.addListener({
            if (disposed || !lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                return@addListener
            }
            try {
                val provider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().apply {
                    setSurfaceProvider(previewView.surfaceProvider)
                }
                val hasBack = runCatching { provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) }.getOrDefault(false)
                val hasFront = runCatching { provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA) }.getOrDefault(false)
                if (!hasBack && !hasFront) {
                    viewModel.reportError(
                        title = "No Camera Available",
                        message = "No usable camera hardware was detected on this device.",
                        category = ErrorCategory.CAMERA,
                        retryAction = { cameraRetryNonce++ }
                    )
                    return@addListener
                }
                val selector = when {
                    useFrontCamera && !isQrMode && hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                    hasBack -> CameraSelector.DEFAULT_BACK_CAMERA
                    hasFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                    else -> CameraSelector.DEFAULT_BACK_CAMERA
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
                                if (OtpMigrationParser.isMigrationUri(decoded)) {
                                    val batch = OtpMigrationParser.parseUri(decoded)
                                    if (batch.isNotEmpty() && qrDialogOpen.compareAndSet(false, true)) {
                                        mainExecutor.execute {
                                            Haptics.tap()
                                            scannedMigrationBatch = batch
                                        }
                                    }
                                } else {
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
                            }
                        } catch (e: Exception) {
                            DiagLog.w("PrivateCamera", "QR frame analysis error: ${e.javaClass.simpleName}")
                        } finally {
                            image.close()
                        }
                    }
                    val camera = provider.bindToLifecycle(lifecycleOwner, selector, preview, imageAnalysis)
                    if (camera.cameraInfo.hasFlashUnit()) {
                        camera.cameraControl.enableTorch(flashEnabled)
                    }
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
            disposed = true
            imageAnalysis.clearAnalyzer()
            if (cameraProviderFuture.isDone && !cameraProviderFuture.isCancelled) {
                runCatching { cameraProviderFuture.get().unbindAll() }
            }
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
        CameraTopModeOverlay(
            mode = mode,
            isQrMode = isQrMode,
            flashEnabled = flashEnabled,
            errorBanner = errorBanner,
            onSelectMode = { mode = it },
            onToggleFlash = { flashEnabled = !flashEnabled },
            onToggleFrontCamera = { useFrontCamera = !useFrontCamera },
            onRetryError = { viewModel.retryLastError() },
            onDismissError = { viewModel.dismissError() },
            onBack = onBack
        )

        // Bottom dock: multi-page scan strip + shutter (hidden in QR_2FA live scan mode)
        if (!isQrMode) {
            CameraBottomDock(
                isScanMode = isScanMode,
                isCapturing = isCapturing,
                scannedPages = scannedPages,
                onRemovePage = { index ->
                    if (index in scannedPages.indices) scannedPages.removeAt(index)
                },
                onCapture = {
                    if (!isCapturing) {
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
                    }
                },
                onSavePdfClick = { showPdfNameDialog = true },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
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

    scannedMigrationBatch?.let { configs ->
        BatchTotpMigrationDialog(
            configs = configs,
            onImportSelected = { chosen ->
                viewModel.saveBatchTotpEntries(chosen)
                scannedMigrationBatch = null
                qrDialogOpen.set(false)
                onBack()
            },
            onDismiss = {
                scannedMigrationBatch = null
                qrDialogOpen.set(false)
            }
        )
    }

    if (showPdfNameDialog) {
        CameraPdfTitleDialog(
            pdfTitle = pdfTitle,
            onTitleChange = { pdfTitle = it },
            onConfirm = {
                val pagesCopy = scannedPages.toList()
                showPdfNameDialog = false
                viewModel.saveDocumentScanPdf(pagesCopy, pdfTitle) {
                    scannedPages.clear()
                    onBack()
                }
            },
            onDismiss = { showPdfNameDialog = false }
        )
    }
}
