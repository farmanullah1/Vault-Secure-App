package com.example.data.background

import android.content.Context
import com.example.core.DiagLog
import com.example.core.ErrorCause
import com.example.core.ErrorSeverity
import com.example.core.LogPrivacyScrubber
import com.example.data.dao.MediaDao
import com.example.data.health.ErrorCategory
import com.example.data.health.VaultHealthAuditor
import com.example.data.model.MediaClipUri
import com.example.data.model.MediaType
import com.example.data.repository.ErrorLogRepository
import com.example.security.MasterVaultCipher
import com.example.security.VaultBlobUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

data class ProactiveHealthResult(
    val lowStorageDetected: Boolean,
    val freeBytes: Long,
    val totalBytes: Long,
    val sampledBlobs: Int,
    val damagedBlobs: Int,
    val recurringDecoderFailures: Int = 0,
    val expiringIdCardCount: Int = 0,
    val backupOverdue: Boolean = false
)

/**
 * Offline periodic health watchdog invoked by [VaultMaintenanceJobService].
 * Emits zero lock-screen notifications; logs deduplicated, scrubbed warnings
 * directly into the encrypted [ErrorLogRepository] when internal storage falls
 * below threshold or sampled encrypted blobs fail header/slice checks.
 */
class ProactiveHealthWatcher(
    private val context: Context,
    private val mediaDao: MediaDao,
    private val errorLogRepository: ErrorLogRepository,
    private val personalRecordDao: com.example.data.dao.PersonalRecordDao? = null,
    private val isBackupOverdueCheck: (() -> Boolean)? = null,
    private val readStorageStats: () -> Pair<Long, Long> = {
        val dir = context.filesDir
        val free = dir.usableSpace
        val total = dir.totalSpace
        if (total > 0L) free to total else VaultHealthAuditor.readDeviceStorageStats()
    }
) {
    suspend fun runChecks(nowMillis: Long = System.currentTimeMillis()): ProactiveHealthResult =
        withContext(Dispatchers.IO) {
            val (rawFree, rawTotal) = runCatching { readStorageStats() }.getOrDefault(0L to 0L)
            val freeBytes = rawFree.coerceAtLeast(0L)
            val totalBytes = rawTotal.coerceAtLeast(0L)

            val freeRatio = if (totalBytes > 0L) freeBytes.toDouble() / totalBytes.toDouble() else 1.0
            val lowStorage = totalBytes > 0L && (
                freeBytes < LOW_STORAGE_THRESHOLD_BYTES || freeRatio < LOW_STORAGE_MIN_RATIO
                )

            if (lowStorage) {
                val freeMb = freeBytes / (1024L * 1024L)
                val pctRemaining = String.format(Locale.US, "%.1f", freeRatio * 100.0)
                val scrubbedMessage = LogPrivacyScrubber.scrub(
                    "Internal storage low: $freeMb MB ($pctRemaining% remaining). Review Storage & Diagnostics to free space or purge stale trash."
                )
                runCatching {
                    errorLogRepository.recordError(
                        title = "Low offline vault storage",
                        message = scrubbedMessage,
                        severity = ErrorSeverity.WARNING,
                        category = ErrorCategory.STORAGE,
                        explicitCause = ErrorCause.DEVICE,
                        contextSummary = LogPrivacyScrubber.scrub(
                            "source=$WATCHDOG_SOURCE_TAG | freeMb=$freeMb | freePct=$pctRemaining"
                        ),
                        reproSteps = listOf(
                            "Periodic offline maintenance",
                            "Checked internal filesDir usable space threshold"
                        ),
                        timestampMs = nowMillis
                    )
                }.onFailure { e ->
                    DiagLog.w("maintenance", "Failed recording low-storage warning: ${e.javaClass.simpleName}")
                }
            }

            val sampled = runCatching { mediaDao.getSampledEncryptedMedia(BLOB_SAMPLE_LIMIT) }
                .getOrDefault(emptyList())
                .filter { it.mediaType != MediaType.NOTE.name || VaultBlobUri.isVaultBlob(it.uriString) }

            var checkedCount = 0
            var damagedCount = 0
            for (item in sampled) {
                val baseUri = MediaClipUri.parse(item.uriString).baseUriString
                if (!VaultBlobUri.isVaultBlob(baseUri)) continue
                checkedCount++
                if (!verifyBlobHeaderAndSlice(baseUri)) {
                    damagedCount++
                }
            }

            if (damagedCount > 0) {
                val scrubbedMsg = LogPrivacyScrubber.scrub(
                    "Sampled integrity check found $damagedCount unreadable or damaged encrypted item(s) out of $checkedCount checked. Run Vault Health Audit in Diagnostics."
                )
                runCatching {
                    errorLogRepository.recordError(
                        title = "Encrypted blob integrity warning",
                        message = scrubbedMsg,
                        severity = ErrorSeverity.WARNING,
                        category = ErrorCategory.STORAGE,
                        explicitCause = ErrorCause.APP,
                        contextSummary = LogPrivacyScrubber.scrub(
                            "source=$WATCHDOG_SOURCE_TAG | damaged=$damagedCount | sampled=$checkedCount"
                        ),
                        reproSteps = listOf(
                            "Periodic offline maintenance",
                            "Sampled encrypted vblob headers and slices"
                        ),
                        timestampMs = nowMillis
                    )
                }.onFailure { e ->
                    DiagLog.w("maintenance", "Failed recording blob warning: ${e.javaClass.simpleName}")
                }
            }

            val decoderFailures = runCatching { errorLogRepository.countOpenDecoderFailures() }
                .getOrDefault(0)
            if (decoderFailures >= DECODER_FAILURE_TRIAGE_THRESHOLD) {
                val scrubbedDecoderMsg = LogPrivacyScrubber.scrub(
                    "Detected $decoderFailures recurring media decoder failure(s). Switch Video Player decoder to Software (SW) or review Diagnostics."
                )
                runCatching {
                    errorLogRepository.recordError(
                        title = "Recurring media decoder failures",
                        message = scrubbedDecoderMsg,
                        severity = ErrorSeverity.WARNING,
                        category = ErrorCategory.MEDIA,
                        explicitCause = ErrorCause.DEVICE,
                        contextSummary = LogPrivacyScrubber.scrub(
                            "source=$WATCHDOG_SOURCE_TAG | kind=decoder_triage | count=$decoderFailures"
                        ),
                        reproSteps = listOf(
                            "Periodic offline maintenance",
                            "Aggregated open VideoDecoder / Media3 codec errors"
                        ),
                        timestampMs = nowMillis
                    )
                }.onFailure { e ->
                    DiagLog.w("maintenance", "Failed recording decoder triage warning: ${e.javaClass.simpleName}")
                }
            }

            val expiringIdCount = runCatching {
                val cutoff = com.example.data.model.PersonalRecordExpiryEvaluator.todayEpochDay() +
                    com.example.data.model.PersonalRecordExpiryEvaluator.DEFAULT_WARNING_WINDOW_DAYS
                personalRecordDao?.countIdCardsExpiringOnOrBefore(cutoff) ?: 0
            }.getOrDefault(0)
            if (expiringIdCount > 0) {
                val scrubbedExpiryMsg = LogPrivacyScrubber.scrub(
                    "$expiringIdCount encrypted ID card(s) expired or expiring within 60 days. Open Personal Hub inside the vault to review."
                )
                runCatching {
                    errorLogRepository.recordError(
                        title = "ID document expiry reminder",
                        message = scrubbedExpiryMsg,
                        severity = ErrorSeverity.INFO,
                        category = ErrorCategory.GENERAL,
                        explicitCause = ErrorCause.APP,
                        contextSummary = LogPrivacyScrubber.scrub(
                            "source=$WATCHDOG_SOURCE_TAG | kind=id_expiry | count=$expiringIdCount"
                        ),
                        reproSteps = listOf(
                            "Periodic offline maintenance",
                            "Checked numeric ID expiry day counts only (no titles logged)"
                        ),
                        timestampMs = nowMillis
                    )
                }.onFailure { e ->
                    DiagLog.w("maintenance", "Failed recording expiry reminder: ${e.javaClass.simpleName}")
                }
            }

            val backupOverdue = runCatching { isBackupOverdueCheck?.invoke() ?: false }.getOrDefault(false)
            if (backupOverdue) {
                runCatching {
                    errorLogRepository.recordError(
                        title = "Encrypted backup reminder",
                        message = LogPrivacyScrubber.scrub(
                            "Local encrypted backup is overdue based on your reminder schedule. Export a fresh .vaultpack from Settings."
                        ),
                        severity = ErrorSeverity.INFO,
                        category = ErrorCategory.GENERAL,
                        explicitCause = ErrorCause.APP,
                        contextSummary = "source=$WATCHDOG_SOURCE_TAG | kind=backup_overdue",
                        reproSteps = listOf(
                            "Periodic offline maintenance",
                            "Checked encrypted backup age against reminder schedule"
                        ),
                        timestampMs = nowMillis
                    )
                }.onFailure { e ->
                    DiagLog.w("maintenance", "Failed recording backup reminder: ${e.javaClass.simpleName}")
                }
            }

            ProactiveHealthResult(
                lowStorageDetected = lowStorage,
                freeBytes = freeBytes,
                totalBytes = totalBytes,
                sampledBlobs = checkedCount,
                damagedBlobs = damagedCount,
                recurringDecoderFailures = decoderFailures,
                expiringIdCardCount = expiringIdCount,
                backupOverdue = backupOverdue
            )
        }

    private fun verifyBlobHeaderAndSlice(baseUriString: String): Boolean {
        return try {
            val blobFile = VaultBlobUri.resolveFile(context, baseUriString) ?: return false
            if (!blobFile.exists() || !blobFile.isFile) return false
            val header = MasterVaultCipher.readHeader(blobFile) ?: return false
            if (header.plaintextLength <= 0L) return true
            val probe = ByteArray(1)
            MasterVaultCipher.readSlice(blobFile, 0L, probe, 0, 1) > 0
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        const val LOW_STORAGE_THRESHOLD_BYTES = 500L * 1024L * 1024L
        const val LOW_STORAGE_MIN_RATIO = 0.10
        const val BLOB_SAMPLE_LIMIT = 24
        const val DECODER_FAILURE_TRIAGE_THRESHOLD = 2
        const val WATCHDOG_SOURCE_TAG = "maintenance_watchdog"
    }
}
