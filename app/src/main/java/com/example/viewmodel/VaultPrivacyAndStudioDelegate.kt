package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.example.data.health.ErrorCategory
import com.example.data.health.PrivacyAuditReport
import com.example.data.health.VaultPrivacyAuditCalculator
import com.example.data.media.BatchStudioEngine
import com.example.data.media.GridPdfPreset
import com.example.data.model.MediaType
import com.example.data.model.VaultMediaItem
import com.example.data.repository.VaultRepository
import com.example.security.ExifSanitizer
import com.example.security.ExpiryPreset
import com.example.security.VaultExpiryStore
import com.example.ui.components.TransientMessenger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class VaultPrivacyAndStudioDelegate(
    private val application: Application,
    private val scope: CoroutineScope,
    private val repository: VaultRepository,
    private val messenger: TransientMessenger,
    private val isDecoyActive: StateFlow<Boolean>,
    private val onMigrateUnencrypted: () -> Unit,
    private val reportError: (title: String, message: String, category: ErrorCategory, retry: (() -> Unit)?) -> Unit
) {
    val expirySchedules: StateFlow<Map<Long, Long>> = isDecoyActive
        .flatMapLatest { decoy -> VaultExpiryStore.schedulesFor(decoy) }
        .stateIn(scope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _privacyAuditReport = MutableStateFlow<PrivacyAuditReport?>(null)
    val privacyAuditReport: StateFlow<PrivacyAuditReport?> = _privacyAuditReport.asStateFlow()

    private val _isPrivacyAuditRunning = MutableStateFlow(false)
    val isPrivacyAuditRunning: StateFlow<Boolean> = _isPrivacyAuditRunning.asStateFlow()

    private val _batchStudioBusy = MutableStateFlow(false)
    val batchStudioBusy: StateFlow<Boolean> = _batchStudioBusy.asStateFlow()

    private val _batchStudioProgress = MutableStateFlow<String?>(null)
    val batchStudioProgress: StateFlow<String?> = _batchStudioProgress.asStateFlow()

    fun setExpiryPreset(itemIds: Collection<Long>, preset: ExpiryPreset) {
        if (itemIds.isEmpty()) return
        val decoy = isDecoyActive.value
        val previous = itemIds.associateWith { VaultExpiryStore.currentMap(decoy)[it] }
        val expireAt = System.currentTimeMillis() + preset.durationMs
        VaultExpiryStore.setExpiryBatch(itemIds, expireAt, decoy)
        messenger.show(
            text = if (itemIds.size == 1) {
                "Auto-trash set for ${preset.labelKey}"
            } else {
                "Auto-trash set (${preset.labelKey}) for ${itemIds.size} items"
            },
            actionLabel = "Undo",
            onAction = {
                previous.forEach { (id, oldTs) ->
                    if (oldTs != null) VaultExpiryStore.setExpiry(id, oldTs, decoy)
                    else VaultExpiryStore.clearExpiry(id, decoy)
                }
            }
        )
    }

    fun clearExpiry(itemIds: Collection<Long>) {
        if (itemIds.isEmpty()) return
        val decoy = isDecoyActive.value
        val previous = itemIds.associateWith { VaultExpiryStore.currentMap(decoy)[it] }
        VaultExpiryStore.clearExpiries(itemIds, decoy)
        messenger.show(
            text = if (itemIds.size == 1) "Auto-trash cleared" else "Auto-trash cleared for ${itemIds.size} items",
            actionLabel = "Undo",
            onAction = {
                previous.forEach { (id, oldTs) ->
                    if (oldTs != null) VaultExpiryStore.setExpiry(id, oldTs, decoy)
                }
            }
        )
    }

    fun runExpiredSweep(isDecoy: Boolean = isDecoyActive.value) {
        if (isDecoy) return
        scope.launch {
            try {
                val now = System.currentTimeMillis()
                val expiredIds = VaultExpiryStore.findExpiredIds(now, isDecoy = false)
                if (expiredIds.isEmpty()) return@launch

                val toTrash = withContext(Dispatchers.IO) {
                    expiredIds.mapNotNull { id ->
                        repository.getMediaById(id)?.takeIf { !it.isTrash }
                    }
                }
                if (toTrash.isNotEmpty()) {
                    repository.moveToTrashBatch(toTrash)
                    messenger.show("${toTrash.size} expired item(s) moved to Trash")
                }
                VaultExpiryStore.clearExpiries(expiredIds, isDecoy = false)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Self-destruct sweep failed", e.message ?: "Could not move expired items to Trash.", ErrorCategory.STORAGE, null)
            }
        }
    }

    fun runPrivacyAudit(allMedia: List<VaultMediaItem>) {
        if (_isPrivacyAuditRunning.value) return
        val decoy = isDecoyActive.value
        scope.launch {
            _isPrivacyAuditRunning.value = true
            try {
                val photos = allMedia.filter { !it.isTrash && it.mediaType == MediaType.PHOTO.name }
                val (gpsIds, exifIds) = withContext(Dispatchers.IO) {
                    val gps = mutableListOf<Long>()
                    val exif = mutableListOf<Long>()
                    photos.forEach { photo ->
                        val summary = runCatching {
                            ExifSanitizer.inspectVaultPhoto(application, photo.uriString)
                        }.getOrNull()
                        if (summary != null) {
                            if (summary.hasGps) gps.add(photo.id)
                            if (summary.hasGps || summary.cameraMakeModel != null || summary.dateTime != null) {
                                exif.add(photo.id)
                            }
                        }
                    }
                    gps to exif
                }
                val report = VaultPrivacyAuditCalculator.evaluate(
                    allMedia = allMedia,
                    scannedPhotosCount = photos.size,
                    gpsExposedIds = gpsIds,
                    exifExposedIds = exifIds,
                    expiryMap = VaultExpiryStore.currentMap(decoy),
                    nowMs = System.currentTimeMillis()
                )
                _privacyAuditReport.value = report
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Privacy audit failed", e.message ?: "Could not scan metadata.", ErrorCategory.SECURITY) {
                    runPrivacyAudit(allMedia)
                }
            } finally {
                _isPrivacyAuditRunning.value = false
            }
        }
    }

    fun stripAuditGps(allMedia: List<VaultMediaItem>) {
        val currentReport = _privacyAuditReport.value ?: return
        val targets = allMedia.filter { it.id in currentReport.gpsExposedIds.toSet() && !it.isTrash }
        if (targets.isEmpty()) return
        scope.launch {
            _isPrivacyAuditRunning.value = true
            try {
                val res = repository.encryptedStorage.batchScrubExif(targets)
                messenger.show("Stripped metadata from ${res.scrubbed} photo(s)")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Metadata strip failed", e.message ?: "Could not scrub EXIF data.", ErrorCategory.SECURITY, null)
            } finally {
                _isPrivacyAuditRunning.value = false
            }
            runPrivacyAudit(allMedia)
        }
    }

    fun triggerEncryptAuditItems() {
        onMigrateUnencrypted()
    }

    suspend fun loadDownsampledBitmap(item: VaultMediaItem, maxDimPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        val bytes = repository.encryptedStorage.openDecryptedByteArray(item.uriString) ?: return@withContext null
        decodeSampledBitmap(bytes, maxDimPx)
    }

    fun exportWatermarkedPhotos(
        items: List<VaultMediaItem>,
        watermarkText: String,
        includeTimestamp: Boolean,
        opacity: Float,
        angleDeg: Float,
        onComplete: () -> Unit
    ) {
        if (items.isEmpty() || _batchStudioBusy.value) return
        scope.launch {
            _batchStudioBusy.value = true
            val stamp = if (includeTimestamp) {
                SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            } else null
            var saved = 0
            try {
                withContext(Dispatchers.IO) {
                    items.forEachIndexed { idx, item ->
                        _batchStudioProgress.value = "Watermarking ${idx + 1} / ${items.size}…"
                        val rawBytes = repository.encryptedStorage.openDecryptedByteArray(item.uriString) ?: return@forEachIndexed
                        val decoded = decodeSampledBitmap(rawBytes, 1920) ?: return@forEachIndexed
                        val marked = BatchStudioEngine.applyWatermarkToBitmap(
                            source = decoded,
                            watermarkText = watermarkText,
                            timestampText = stamp,
                            opacity = opacity,
                            angleDeg = angleDeg
                        )
                        val baos = ByteArrayOutputStream()
                        marked.compress(Bitmap.CompressFormat.JPEG, 92, baos)
                        val base = item.fileName.substringBeforeLast(".")
                        val outName = "${base}_wm_${System.currentTimeMillis() % 10000}.jpg"
                        repository.saveInternalVaultBytes(
                            fileName = outName,
                            mimeType = "image/jpeg",
                            bytes = baos.toByteArray(),
                            folderName = item.folderName.ifBlank { "Default" },
                            originDir = "Batch Studio",
                            tagsCsv = (item.parsedUserTags() + "watermarked").distinct().joinToString(",")
                        )
                        decoded.recycle()
                        marked.recycle()
                        saved++
                    }
                }
                messenger.show("Saved $saved watermarked copy(ies) to vault")
                onComplete()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Watermark export failed", e.message ?: "Could not render watermarked photos.", ErrorCategory.STORAGE, null)
            } finally {
                _batchStudioBusy.value = false
                _batchStudioProgress.value = null
            }
        }
    }

    fun exportPhotoGridPdf(
        items: List<VaultMediaItem>,
        preset: GridPdfPreset,
        title: String,
        showCaptions: Boolean,
        showFooter: Boolean,
        onComplete: () -> Unit
    ) {
        if (items.isEmpty() || _batchStudioBusy.value) return
        scope.launch {
            _batchStudioBusy.value = true
            try {
                val safeTitle = title.trim().ifBlank { "ContactSheet_${System.currentTimeMillis() % 100000}" }
                val pdfName = if (safeTitle.endsWith(".pdf", ignoreCase = true)) safeTitle else "$safeTitle.pdf"
                val footer = if (showFooter) {
                    "SIM Service • ${SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())}"
                } else null
                withContext(Dispatchers.IO) {
                    val inputs = mutableListOf<Pair<Bitmap, String>>()
                    try {
                        items.forEachIndexed { idx, item ->
                            _batchStudioProgress.value = "Preparing photo ${idx + 1} / ${items.size}…"
                            val rawBytes = repository.encryptedStorage.openDecryptedByteArray(item.uriString) ?: return@forEachIndexed
                            val bmp = decodeSampledBitmap(rawBytes, 1024) ?: return@forEachIndexed
                            inputs.add(bmp to item.fileName)
                        }
                        check(inputs.isNotEmpty()) { "No readable photos selected." }
                        _batchStudioProgress.value = "Building encrypted PDF…"
                        val pdfBytes = BatchStudioEngine.renderPhotoGridPdf(
                            pagesInput = inputs,
                            preset = preset,
                            showCaptions = showCaptions,
                            footerText = footer
                        )
                        repository.saveInternalVaultBytes(
                            fileName = pdfName,
                            mimeType = "application/pdf",
                            bytes = pdfBytes,
                            folderName = "Scans",
                            originDir = "Batch Studio",
                            tagsCsv = "pdf,contact-sheet"
                        )
                    } finally {
                        inputs.forEach { (bmp, _) -> runCatching { bmp.recycle() } }
                    }
                }
                messenger.show("Saved $pdfName to vault Documents")
                onComplete()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Grid PDF failed", e.message ?: "Could not build contact sheet PDF.", ErrorCategory.STORAGE, null)
            } finally {
                _batchStudioBusy.value = false
                _batchStudioProgress.value = null
            }
        }
    }

    fun resetOnLock() {
        _privacyAuditReport.value = null
        _isPrivacyAuditRunning.value = false
        _batchStudioProgress.value = null
    }

    private fun decodeSampledBitmap(bytes: ByteArray, maxDimPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val w = bounds.outWidth
        val h = bounds.outHeight
        if (w <= 0 || h <= 0) return null
        var sample = 1
        while ((w / sample) > maxDimPx || (h / sample) > maxDimPx) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }
}
