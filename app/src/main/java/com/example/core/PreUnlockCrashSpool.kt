package com.example.core

import android.content.Context
import com.example.security.MasterVaultCipher
import com.example.security.VaultCryptoException
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class SpooledErrorRecord(
    val timestamp: Long,
    val severity: ErrorSeverity,
    val cause: ErrorCause,
    val isFatal: Boolean,
    val title: String,
    val errorMessage: String,
    val stackTrace: String,
    val contextSummary: String,
    val reproSteps: List<String>,
    val appVersionName: String,
    val appVersionCode: Int,
    val deviceModel: String,
    val osVersion: String,
    val osApiLevel: Int
)

/**
 * Synchronous, atomic local spool for fatal crashes and pre-unlock errors.
 * Enforces strict zero-plaintext disk storage: records are encrypted via AES-256-GCM
 * before touching disk; if sealing fails (e.g., locked/unavailable Keystore), scrubbed
 * records are held only in a bounded in-memory queue and drained upon unlock.
 */
class PreUnlockCrashSpool(private val context: Context) {

    private val spoolDir: File
        get() = File(context.filesDir, SPOOL_DIR_NAME)

    fun writeSpoolRecord(
        threadName: String,
        throwable: Throwable,
        isFatal: Boolean = true,
        activeScreen: String = ErrorBreadcrumbTracker.currentScreen(),
        reproSteps: List<String> = if (isOutOfMemory(throwable)) emptyList() else ErrorBreadcrumbTracker.snapshotSteps(),
        timestampMs: Long = System.currentTimeMillis()
    ): File? {
        if (isOutOfMemory(throwable)) {
            return writeOomFastPath(
                threadName = threadName,
                throwable = throwable,
                isFatal = isFatal,
                activeScreen = activeScreen,
                timestampMs = timestampMs
            )
        }

        val record = runCatching {
            val runtime = DeviceRuntimeSnapshot.capture()
            val scrubbedTitle = LogPrivacyScrubber.scrub(
                if (isFatal) "Uncaught ${throwable.javaClass.simpleName}" else throwable.javaClass.simpleName,
                maxLength = 140
            )
            val rawMsg = throwable.message?.takeIf { it.isNotBlank() } ?: throwable.javaClass.name
            val scrubbedMsg = LogPrivacyScrubber.scrub(rawMsg, maxLength = 2000)
            val scrubbedTrace = LogPrivacyScrubber.scrubStackTrace(throwable, maxLength = 12_000)
            val contextText = LogPrivacyScrubber.scrub(
                "screen=$activeScreen | thread=$threadName | safeMode=${SafeMode.active} | phase=${if (isFatal) "uncaught_crash" else "pre_unlock"}",
                maxLength = 512
            )
            val scrubbedSteps = reproSteps.mapNotNull { step ->
                LogPrivacyScrubber.scrub(step, maxLength = 160).takeIf { it.isNotBlank() }
            }
            val cause = ErrorCauseClassifier.classify(
                title = scrubbedTitle,
                message = scrubbedMsg,
                throwableClass = throwable.javaClass.name,
                stackTrace = scrubbedTrace,
                contextSummary = contextText
            )
            SpooledErrorRecord(
                timestamp = timestampMs,
                severity = if (isFatal) ErrorSeverity.FATAL else ErrorSeverity.ERROR,
                cause = cause,
                isFatal = isFatal,
                title = scrubbedTitle,
                errorMessage = scrubbedMsg,
                stackTrace = scrubbedTrace,
                contextSummary = contextText,
                reproSteps = scrubbedSteps,
                appVersionName = runtime.appVersionName,
                appVersionCode = runtime.appVersionCode,
                deviceModel = runtime.deviceModel,
                osVersion = runtime.osVersion,
                osApiLevel = runtime.osApiLevel
            )
        }.getOrNull() ?: return null

        return sealToDiskOrBufferInMemory(record)
    }

    private fun writeOomFastPath(
        threadName: String,
        throwable: Throwable,
        isFatal: Boolean,
        activeScreen: String,
        timestampMs: Long
    ): File? {
        val record = try {
            val runtime = DeviceRuntimeSnapshot.capture()
            SpooledErrorRecord(
                timestamp = timestampMs,
                severity = if (isFatal) ErrorSeverity.FATAL else ErrorSeverity.ERROR,
                cause = ErrorCause.DEVICE,
                isFatal = isFatal,
                title = if (isFatal) "Uncaught OutOfMemoryError" else "OutOfMemoryError",
                errorMessage = sanitizeOomMessage(throwable.message),
                stackTrace = buildOomMinimalTrace(throwable),
                contextSummary = "screen=${activeScreen.take(32)} | thread=${threadName.take(24)} | safeMode=${SafeMode.active} | oomFastPath=true",
                reproSteps = emptyList(),
                appVersionName = runtime.appVersionName,
                appVersionCode = runtime.appVersionCode,
                deviceModel = runtime.deviceModel,
                osVersion = runtime.osVersion,
                osApiLevel = runtime.osApiLevel
            )
        } catch (_: Throwable) {
            return null
        }

        return sealToDiskOrBufferInMemory(record)
    }

    private fun sealToDiskOrBufferInMemory(record: SpooledErrorRecord): File? {
        val sealedPayload = try {
            val json = recordToJsonString(record)
            MasterVaultCipher.sealText(json)
        } catch (_: Throwable) {
            enqueueInMemory(record)
            return null
        }

        if (!MasterVaultCipher.isSealedText(sealedPayload)) {
            enqueueInMemory(record)
            return null
        }

        return try {
            val dir = spoolDir.apply { if (!exists()) mkdirs() }
            pruneOldestSpoolsIfNeeded(dir)
            val target = File(dir, "crash_${record.timestamp}_${UUID.randomUUID().toString().take(8)}$FILE_EXT")
            target.writeText(sealedPayload, Charsets.UTF_8)
            target
        } catch (_: Throwable) {
            enqueueInMemory(record)
            null
        }
    }

    private fun recordToJsonString(record: SpooledErrorRecord): String {
        return JSONObject().apply {
            put("timestamp", record.timestamp)
            put("severity", record.severity.name)
            put("cause", record.cause.name)
            put("isFatal", record.isFatal)
            put("title", record.title)
            put("errorMessage", record.errorMessage)
            put("stackTrace", record.stackTrace)
            put("contextSummary", record.contextSummary)
            put("reproSteps", JSONArray(record.reproSteps))
            put("appVersionName", record.appVersionName)
            put("appVersionCode", record.appVersionCode)
            put("deviceModel", record.deviceModel)
            put("osVersion", record.osVersion)
            put("osApiLevel", record.osApiLevel)
        }.toString()
    }

    fun drainPending(): List<SpooledErrorRecord> {
        val results = mutableListOf<SpooledErrorRecord>()
        synchronized(inMemoryLock) {
            while (inMemoryQueue.isNotEmpty()) {
                results.add(inMemoryQueue.removeFirst())
            }
        }

        val dir = spoolDir
        val files = if (dir.exists()) {
            dir.listFiles { f -> f.isFile && f.name.endsWith(FILE_EXT) }
                ?.sortedBy { it.lastModified() }
                .orEmpty()
        } else {
            emptyList()
        }

        for (file in files) {
            var deleteFile = true
            try {
                val raw = file.readText(Charsets.UTF_8)
                // Strictly reject and delete non-sealed files (zero plaintext spool parsing).
                if (MasterVaultCipher.isSealedText(raw)) {
                    val unsealed = MasterVaultCipher.unsealText(raw)
                    if (unsealed.isNotBlank()) {
                        parseRecordJson(unsealed, file.lastModified())?.let { results.add(it) }
                    }
                }
            } catch (_: VaultCryptoException) {
                // Keep encrypted spool intact on disk if Keystore is still unavailable.
                deleteFile = false
            } catch (_: Throwable) {
                deleteFile = true
            }
            if (deleteFile) {
                runCatching { file.delete() }
            }
        }
        return results
    }

    private fun parseRecordJson(jsonText: String, fallbackTimestamp: Long): SpooledErrorRecord? {
        val obj = JSONObject(jsonText)
        val stepsArr = obj.optJSONArray("reproSteps")
        val steps = buildList {
            if (stepsArr != null) {
                for (i in 0 until stepsArr.length()) {
                    val s = LogPrivacyScrubber.scrub(stepsArr.optString(i), maxLength = 160)
                    if (s.isNotBlank()) add(s)
                }
            }
        }
        return SpooledErrorRecord(
            timestamp = obj.optLong("timestamp", fallbackTimestamp),
            severity = ErrorSeverity.fromName(obj.optString("severity", ErrorSeverity.FATAL.name)),
            cause = ErrorCause.fromName(obj.optString("cause", ErrorCause.UNKNOWN.name)),
            isFatal = obj.optBoolean("isFatal", true),
            title = LogPrivacyScrubber.scrub(obj.optString("title", "Uncaught Crash"), 160),
            errorMessage = LogPrivacyScrubber.scrub(obj.optString("errorMessage", ""), 2000),
            stackTrace = LogPrivacyScrubber.scrubStackTraceText(obj.optString("stackTrace", ""), 12_000),
            contextSummary = LogPrivacyScrubber.scrub(obj.optString("contextSummary", ""), 512),
            reproSteps = steps,
            appVersionName = obj.optString("appVersionName", "1.0"),
            appVersionCode = obj.optInt("appVersionCode", 1),
            deviceModel = LogPrivacyScrubber.scrub(obj.optString("deviceModel", "Unknown"), 80),
            osVersion = obj.optString("osVersion", "Unknown"),
            osApiLevel = obj.optInt("osApiLevel", 0)
        )
    }

    fun pendingCount(): Int {
        val memoryCount = synchronized(inMemoryLock) { inMemoryQueue.size }
        val dir = spoolDir
        val diskCount = if (dir.exists()) {
            dir.listFiles { f -> f.isFile && f.name.endsWith(FILE_EXT) }?.size ?: 0
        } else {
            0
        }
        return memoryCount + diskCount
    }

    private fun pruneOldestSpoolsIfNeeded(dir: File) {
        val existing = dir.listFiles { f -> f.isFile && f.name.endsWith(FILE_EXT) }
            ?.sortedBy { it.lastModified() }
            .orEmpty()
        if (existing.size >= MAX_PENDING_SPOOLS) {
            val dropCount = existing.size - MAX_PENDING_SPOOLS + 1
            existing.take(dropCount).forEach { runCatching { it.delete() } }
        }
    }

    companion object {
        private const val SPOOL_DIR_NAME = "error_spool"
        private const val FILE_EXT = ".spool"
        const val MAX_PENDING_SPOOLS = 25

        private val inMemoryLock = Any()
        private val inMemoryQueue = ArrayDeque<SpooledErrorRecord>()

        internal fun enqueueInMemory(record: SpooledErrorRecord) {
            synchronized(inMemoryLock) {
                while (inMemoryQueue.size >= MAX_PENDING_SPOOLS) {
                    inMemoryQueue.removeFirst()
                }
                inMemoryQueue.addLast(record)
            }
        }

        fun clearInMemoryQueue() {
            synchronized(inMemoryLock) {
                inMemoryQueue.clear()
            }
        }

        internal fun isOutOfMemory(throwable: Throwable?): Boolean {
            var cur: Throwable? = throwable
            var depth = 0
            while (cur != null && depth < 6) {
                if (cur is OutOfMemoryError) return true
                cur = cur.cause
                depth++
            }
            return false
        }

        private fun sanitizeOomMessage(raw: String?): String {
            if (raw.isNullOrBlank()) return "OutOfMemoryError"
            val bounded = raw.take(120)
            return if (
                bounded.contains("://") ||
                bounded.contains("/storage") ||
                bounded.contains("/sdcard") ||
                bounded.contains("/data/") ||
                bounded.contains("@") ||
                bounded.contains("pin=", ignoreCase = true) ||
                bounded.contains("token=", ignoreCase = true)
            ) {
                "[redacted under OOM]"
            } else {
                bounded
            }
        }

        private fun buildOomMinimalTrace(throwable: Throwable): String {
            return try {
                val frames = throwable.stackTrace
                val limit = minOf(frames.size, 5)
                val sb = StringBuilder(256)
                sb.append(throwable.javaClass.name)
                for (i in 0 until limit) {
                    val f = frames[i]
                    sb.append("\n  at ")
                        .append(f.className)
                        .append('.')
                        .append(f.methodName)
                        .append(':')
                        .append(f.lineNumber)
                }
                sb.toString().take(480)
            } catch (_: Throwable) {
                throwable.javaClass.name
            }
        }
    }
}
