package com.example.core

import android.content.Context
import com.example.security.MasterVaultCipher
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
 * Survives abrupt process death when Room/coroutines cannot complete, and
 * enforces strict privacy scrubbing (plus AES-256-GCM sealing when KeyStore is responsive).
 */
class PreUnlockCrashSpool(private val context: Context) {

    private val spoolDir: File
        get() = File(context.filesDir, SPOOL_DIR_NAME).apply {
            if (!exists()) mkdirs()
        }

    fun writeSpoolRecord(
        threadName: String,
        throwable: Throwable,
        isFatal: Boolean = true,
        activeScreen: String = ErrorBreadcrumbTracker.currentScreen(),
        reproSteps: List<String> = ErrorBreadcrumbTracker.snapshotSteps(),
        timestampMs: Long = System.currentTimeMillis()
    ): File? {
        return runCatching {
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

            val json = JSONObject().apply {
                put("timestamp", timestampMs)
                put("severity", if (isFatal) ErrorSeverity.FATAL.name else ErrorSeverity.ERROR.name)
                put("cause", cause.name)
                put("isFatal", isFatal)
                put("title", scrubbedTitle)
                put("errorMessage", scrubbedMsg)
                put("stackTrace", scrubbedTrace)
                put("contextSummary", contextText)
                put("reproSteps", JSONArray(scrubbedSteps))
                put("appVersionName", runtime.appVersionName)
                put("appVersionCode", runtime.appVersionCode)
                put("deviceModel", runtime.deviceModel)
                put("osVersion", runtime.osVersion)
                put("osApiLevel", runtime.osApiLevel)
            }.toString()

            val payloadToWrite = runCatching {
                MasterVaultCipher.sealText(json)
            }.getOrElse {
                json
            }

            pruneOldestSpoolsIfNeeded()
            val target = File(spoolDir, "crash_${timestampMs}_${UUID.randomUUID().toString().take(8)}$FILE_EXT")
            target.writeText(payloadToWrite, Charsets.UTF_8)
            target
        }.getOrNull()
    }

    fun drainPending(): List<SpooledErrorRecord> {
        val dir = spoolDir
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(FILE_EXT) }
            ?.sortedBy { it.lastModified() }
            .orEmpty()
        if (files.isEmpty()) return emptyList()

        val results = mutableListOf<SpooledErrorRecord>()
        for (file in files) {
            runCatching {
                val raw = file.readText(Charsets.UTF_8)
                val unsealed = if (MasterVaultCipher.isSealedText(raw)) {
                    MasterVaultCipher.unsealText(raw)
                } else {
                    raw
                }
                if (unsealed.isNotBlank()) {
                    val obj = JSONObject(unsealed)
                    val stepsArr = obj.optJSONArray("reproSteps")
                    val steps = buildList {
                        if (stepsArr != null) {
                            for (i in 0 until stepsArr.length()) {
                                val s = LogPrivacyScrubber.scrub(stepsArr.optString(i), maxLength = 160)
                                if (s.isNotBlank()) add(s)
                            }
                        }
                    }
                    results.add(
                        SpooledErrorRecord(
                            timestamp = obj.optLong("timestamp", file.lastModified()),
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
                    )
                }
            }
            runCatching { file.delete() }
        }
        return results
    }

    fun pendingCount(): Int {
        return spoolDir.listFiles { f -> f.isFile && f.name.endsWith(FILE_EXT) }?.size ?: 0
    }

    private fun pruneOldestSpoolsIfNeeded() {
        val existing = spoolDir.listFiles { f -> f.isFile && f.name.endsWith(FILE_EXT) }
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
        private const val MAX_PENDING_SPOOLS = 25
    }
}
