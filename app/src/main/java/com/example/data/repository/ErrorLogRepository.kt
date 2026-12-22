package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.core.DeviceRuntimeSnapshot
import com.example.core.ErrorBreadcrumbTracker
import com.example.core.ErrorCause
import com.example.core.ErrorCauseClassifier
import com.example.core.ErrorSeverity
import com.example.core.ErrorStatus
import com.example.core.LogPrivacyScrubber
import com.example.core.PreUnlockCrashSpool
import com.example.data.dao.ErrorLogDao
import com.example.data.health.ErrorCategory
import com.example.data.model.ErrorLogEntity
import com.example.data.model.ErrorLogRecord
import com.example.security.EphemeralShareBridge
import com.example.security.MasterVaultCipher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class ErrorLogRepository(
    private val context: Context,
    private val dao: ErrorLogDao,
    private val crashSpool: PreUnlockCrashSpool = PreUnlockCrashSpool(context)
) {
    private val settingsPrefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    var retentionLimit: Int
        get() = settingsPrefs.getInt(KEY_RETENTION_LIMIT, MAX_RETAINED_ENTRIES)
            .let { if (it in ALLOWED_RETENTION_LIMITS) it else MAX_RETAINED_ENTRIES }
        set(value) {
            val sanitized = if (value in ALLOWED_RETENTION_LIMITS) value else MAX_RETAINED_ENTRIES
            settingsPrefs.edit().putInt(KEY_RETENTION_LIMIT, sanitized).apply()
        }

    var dedupWindowMinutes: Int
        get() = settingsPrefs.getInt(KEY_DEDUP_WINDOW_MINUTES, DEFAULT_DEDUP_WINDOW_MINUTES)
            .let { if (it in ALLOWED_DEDUP_MINUTES) it else DEFAULT_DEDUP_WINDOW_MINUTES }
        set(value) {
            val sanitized = if (value in ALLOWED_DEDUP_MINUTES) value else DEFAULT_DEDUP_WINDOW_MINUTES
            settingsPrefs.edit().putInt(KEY_DEDUP_WINDOW_MINUTES, sanitized).apply()
        }

    fun observeLogs(limit: Int = retentionLimit): Flow<List<ErrorLogRecord>> =
        dao.observeRecent(limit.coerceIn(50, MAX_ALLOWED_RETENTION))
            .map { entities -> entities.map { decryptEntity(it) } }
            .flowOn(Dispatchers.Default)

    suspend fun applyRetentionNow() = withContext(Dispatchers.IO) {
        dao.pruneExcess(retentionLimit)
    }

    suspend fun ingestPendingSpools(): Int = withContext(Dispatchers.IO) {
        val pending = crashSpool.drainPending()
        if (pending.isEmpty()) return@withContext 0
        var ingested = 0
        for (item in pending) {
            val stepsJson = JSONArray(item.reproSteps).toString()
            val fingerprint = computeFingerprint(
                severity = item.severity,
                cause = item.cause,
                title = item.title,
                stackTrace = item.stackTrace
            )
            val entity = ErrorLogEntity(
                timestamp = item.timestamp,
                lastOccurredAt = item.timestamp,
                occurrenceCount = 1,
                severity = item.severity.name,
                cause = item.cause.name,
                status = ErrorStatus.OPEN.name,
                isFatal = item.isFatal,
                fingerprint = fingerprint,
                appVersionName = item.appVersionName,
                appVersionCode = item.appVersionCode,
                deviceModel = item.deviceModel,
                osVersion = item.osVersion,
                osApiLevel = item.osApiLevel,
                encryptedTitle = sealSafely(item.title),
                encryptedMessage = sealSafely(item.errorMessage),
                encryptedStackTrace = sealSafely(item.stackTrace),
                encryptedContext = sealSafely(item.contextSummary),
                encryptedReproSteps = sealSafely(stepsJson),
                encryptedUserNotes = ""
            )
            dao.insert(entity)
            ingested++
        }
        dao.pruneExcess(retentionLimit)
        ingested
    }

    suspend fun recordError(
        title: String,
        message: String,
        severity: ErrorSeverity = ErrorSeverity.ERROR,
        category: ErrorCategory? = null,
        throwable: Throwable? = null,
        contextSummary: String = "",
        explicitCause: ErrorCause? = null,
        isFatal: Boolean = severity == ErrorSeverity.FATAL,
        reproSteps: List<String> = ErrorBreadcrumbTracker.snapshotSteps(),
        timestampMs: Long = System.currentTimeMillis()
    ): Long = withContext(Dispatchers.IO) {
        val runtime = DeviceRuntimeSnapshot.capture()
        val scrubbedTitle = LogPrivacyScrubber.scrub(title.ifBlank { "Application Error" }, maxLength = 160)
        val rawMsg = buildString {
            append(message)
            if (throwable != null && message.isBlank()) {
                append(throwable.message ?: throwable.javaClass.simpleName)
            }
        }.ifBlank { scrubbedTitle }
        val scrubbedMsg = LogPrivacyScrubber.scrub(rawMsg, maxLength = 2000)
        val scrubbedTrace = LogPrivacyScrubber.scrubStackTrace(throwable, maxLength = 12_000)
        val effectiveContext = buildString {
            val activeScreen = ErrorBreadcrumbTracker.currentScreen()
            append("screen=").append(activeScreen)
            if (category != null) append(" | category=").append(category.name)
            if (contextSummary.isNotBlank()) append(" | ").append(contextSummary)
        }
        val scrubbedContext = LogPrivacyScrubber.scrub(effectiveContext, maxLength = 750)
        val scrubbedSteps = reproSteps.mapNotNull { step ->
            LogPrivacyScrubber.scrub(step, maxLength = 160).takeIf { it.isNotBlank() }
        }
        val cause = explicitCause ?: ErrorCauseClassifier.classify(
            category = category,
            title = scrubbedTitle,
            message = scrubbedMsg,
            throwableClass = throwable?.javaClass?.name.orEmpty(),
            stackTrace = scrubbedTrace,
            contextSummary = scrubbedContext
        )

        val fingerprint = computeFingerprint(
            severity = severity,
            cause = cause,
            title = scrubbedTitle,
            stackTrace = scrubbedTrace
        )

        if (!isFatal) {
            val windowStart = timestampMs - (dedupWindowMinutes * 60_000L)
            val existing = dao.findRecentUnresolvedByFingerprint(fingerprint, windowStart)
            if (existing != null) {
                dao.updateOccurrence(
                    id = existing.id,
                    lastOccurredAt = timestampMs,
                    occurrenceCount = (existing.occurrenceCount + 1).coerceAtMost(9999),
                    encryptedContext = sealSafely(scrubbedContext),
                    encryptedReproSteps = sealSafely(JSONArray(scrubbedSteps).toString())
                )
                return@withContext existing.id
            }
        }

        val entity = ErrorLogEntity(
            timestamp = timestampMs,
            lastOccurredAt = timestampMs,
            occurrenceCount = 1,
            severity = severity.name,
            cause = cause.name,
            status = ErrorStatus.OPEN.name,
            isFatal = isFatal,
            fingerprint = fingerprint,
            appVersionName = runtime.appVersionName,
            appVersionCode = runtime.appVersionCode,
            deviceModel = runtime.deviceModel,
            osVersion = runtime.osVersion,
            osApiLevel = runtime.osApiLevel,
            encryptedTitle = sealSafely(scrubbedTitle),
            encryptedMessage = sealSafely(scrubbedMsg),
            encryptedStackTrace = sealSafely(scrubbedTrace),
            encryptedContext = sealSafely(scrubbedContext),
            encryptedReproSteps = sealSafely(JSONArray(scrubbedSteps).toString()),
            encryptedUserNotes = ""
        )
        val id = dao.insert(entity)
        dao.pruneExcess(retentionLimit)
        id
    }

    suspend fun updateStatus(id: Long, status: ErrorStatus) = withContext(Dispatchers.IO) {
        dao.updateStatus(id, status.name)
    }

    suspend fun updateUserNotes(id: Long, rawNotes: String) = withContext(Dispatchers.IO) {
        val scrubbed = LogPrivacyScrubber.scrub(rawNotes.trim(), maxLength = 1500)
        dao.updateUserNotes(id, if (scrubbed.isEmpty()) "" else sealSafely(scrubbed))
    }

    suspend fun deleteById(id: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(id)
    }

    suspend fun clearResolved() = withContext(Dispatchers.IO) {
        dao.deleteByStatus(ErrorStatus.RESOLVED.name)
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        dao.clearAll()
    }

    suspend fun countOpenDecoderFailures(limit: Int = 100): Int = withContext(Dispatchers.IO) {
        dao.getRecentSync(limit)
            .filter { it.status != ErrorStatus.RESOLVED.name }
            .sumOf { entity ->
                val title = unsealSafely(entity.encryptedTitle)
                val ctx = unsealSafely(entity.encryptedContext)
                val isTriageRow = ctx.contains("kind=decoder_triage")
                val isDecoderEvent = !isTriageRow && (
                    title.contains("VideoDecoder", ignoreCase = true) ||
                        ctx.contains("VideoDecoder", ignoreCase = true) ||
                        ctx.contains("DECODING_FAILED", ignoreCase = true) ||
                        ctx.contains("DECODER_INIT_FAILED", ignoreCase = true)
                    )
                if (isDecoderEvent) entity.occurrenceCount.coerceAtLeast(1) else 0
            }
    }

    fun formatAsJson(records: List<ErrorLogRecord>): String {
        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSSZ", Locale.US)
        val runtime = DeviceRuntimeSnapshot.capture()
        val array = JSONArray()
        for (record in records) {
            val obj = JSONObject().apply {
                put("id", record.id)
                put("timestampIso", isoFmt.format(Date(record.timestamp)))
                put("lastOccurredIso", isoFmt.format(Date(record.lastOccurredAt)))
                put("occurrenceCount", record.occurrenceCount)
                put("severity", record.severity.name)
                put("likelyCause", record.cause.label)
                put("status", record.status.label)
                put("isFatal", record.isFatal)
                put("appVersion", "${record.appVersionName} (${record.appVersionCode})")
                put("deviceModel", record.deviceModel)
                put("osVersion", "Android ${record.osVersion} (API ${record.osApiLevel})")
                put("title", LogPrivacyScrubber.scrub(record.title, 160))
                put("errorMessage", LogPrivacyScrubber.scrub(record.errorMessage, 2000))
                put("context", LogPrivacyScrubber.scrub(record.contextSummary, 750))
                put("stepsToReproduce", JSONArray(record.reproSteps.map { LogPrivacyScrubber.scrub(it, 160) }))
                if (record.userNotes.isNotBlank()) {
                    put("userNotes", LogPrivacyScrubber.scrub(record.userNotes, 1500))
                }
                if (record.stackTrace.isNotBlank()) {
                    put("stackTrace", LogPrivacyScrubber.scrubStackTraceText(record.stackTrace, 12_000))
                }
            }
            array.put(obj)
        }
        val root = JSONObject().apply {
            put("reportType", "sim_service_error_log")
            put("exportedAtIso", isoFmt.format(Date()))
            put("offlineOnly", true)
            put("privacyRedacted", true)
            put("appVersion", "${runtime.appVersionName} (${runtime.appVersionCode})")
            put("entryCount", records.size)
            put("entries", array)
        }
        return LogPrivacyScrubber.scrub(root.toString(2), maxLength = 500_000)
    }

    fun formatAsText(records: List<ErrorLogRecord>): String {
        val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm:ss z", Locale.US)
        val runtime = DeviceRuntimeSnapshot.capture()
        val sb = StringBuilder()
        sb.appendLine("====================================================")
        sb.appendLine("SIM SERVICE - OFFLINE SCRUBBED ERROR LOG REPORT")
        sb.appendLine("Exported: ${dateFmt.format(Date())}")
        sb.appendLine("App: ${runtime.appVersionName} (${runtime.appVersionCode})")
        sb.appendLine("Privacy: URIs, file paths, URLs, emails, keys & PINs redacted")
        sb.appendLine("Total Entries: ${records.size}")
        sb.appendLine("====================================================")
        sb.appendLine()
        if (records.isEmpty()) {
            sb.appendLine("(No error log entries match the selected scope.)")
        } else {
            records.forEachIndexed { idx, record ->
                sb.appendLine("#${idx + 1} [${record.severity.label.uppercase()}] ${LogPrivacyScrubber.scrub(record.title, 160)}")
                sb.appendLine("  First Seen : ${dateFmt.format(Date(record.timestamp))}")
                if (record.occurrenceCount > 1) {
                    sb.appendLine("  Last Seen  : ${dateFmt.format(Date(record.lastOccurredAt))} (x${record.occurrenceCount})")
                }
                sb.appendLine("  LikelyCause: ${record.cause.label}")
                sb.appendLine("  Status     : ${record.status.label}")
                sb.appendLine("  App Version: ${record.appVersionName} (${record.appVersionCode})")
                sb.appendLine("  Device     : ${record.deviceModel}")
                sb.appendLine("  OS Version : Android ${record.osVersion} (API ${record.osApiLevel})")
                sb.appendLine("  Message    : ${LogPrivacyScrubber.scrub(record.errorMessage, 2000)}")
                if (record.contextSummary.isNotBlank()) {
                    sb.appendLine("  Context    : ${LogPrivacyScrubber.scrub(record.contextSummary, 750)}")
                }
                if (record.reproSteps.isNotEmpty()) {
                    sb.appendLine("  Steps to Reproduce:")
                    record.reproSteps.forEachIndexed { stepIdx, step ->
                        sb.appendLine("    ${stepIdx + 1}. ${LogPrivacyScrubber.scrub(step, 160)}")
                    }
                }
                if (record.userNotes.isNotBlank()) {
                    sb.appendLine("  User Notes : ${LogPrivacyScrubber.scrub(record.userNotes, 1500)}")
                }
                if (record.stackTrace.isNotBlank()) {
                    sb.appendLine("  Stack Trace:")
                    LogPrivacyScrubber.scrubStackTraceText(record.stackTrace, 12_000)
                        .lineSequence()
                        .forEach { line -> sb.appendLine("    $line") }
                }
                sb.appendLine("----------------------------------------------------")
            }
        }
        return LogPrivacyScrubber.scrub(sb.toString(), maxLength = 500_000)
    }

    suspend fun prepareShareUri(content: String, extension: String, mimeType: String): Pair<Uri, String>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val cleanExt = if (extension.equals("json", ignoreCase = true)) "json" else "txt"
                val file = File(
                    EphemeralShareBridge.getShareDir(context),
                    "error-log-${UUID.randomUUID().toString().take(8)}.$cleanExt"
                )
                file.writeText(LogPrivacyScrubber.scrub(content, maxLength = 500_000), Charsets.UTF_8)
                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                uri to mimeType
            }.getOrNull()
        }

    private fun decryptEntity(entity: ErrorLogEntity): ErrorLogRecord {
        val stepsJson = unsealSafely(entity.encryptedReproSteps)
        val steps = runCatching {
            if (stepsJson.isBlank()) emptyList()
            else {
                val arr = JSONArray(stepsJson)
                buildList {
                    for (i in 0 until arr.length()) {
                        val s = LogPrivacyScrubber.scrub(arr.optString(i), 160)
                        if (s.isNotBlank()) add(s)
                    }
                }
            }
        }.getOrDefault(emptyList())

        return ErrorLogRecord(
            id = entity.id,
            timestamp = entity.timestamp,
            lastOccurredAt = entity.lastOccurredAt,
            occurrenceCount = entity.occurrenceCount.coerceAtLeast(1),
            severity = ErrorSeverity.fromName(entity.severity),
            cause = ErrorCause.fromName(entity.cause),
            status = ErrorStatus.fromName(entity.status),
            isFatal = entity.isFatal,
            fingerprint = entity.fingerprint,
            appVersionName = entity.appVersionName,
            appVersionCode = entity.appVersionCode,
            deviceModel = LogPrivacyScrubber.scrub(entity.deviceModel, 80),
            osVersion = entity.osVersion,
            osApiLevel = entity.osApiLevel,
            title = LogPrivacyScrubber.scrub(unsealSafely(entity.encryptedTitle), 160),
            errorMessage = LogPrivacyScrubber.scrub(unsealSafely(entity.encryptedMessage), 2000),
            stackTrace = LogPrivacyScrubber.scrubStackTraceText(unsealSafely(entity.encryptedStackTrace), 12_000),
            contextSummary = LogPrivacyScrubber.scrub(unsealSafely(entity.encryptedContext), 750),
            reproSteps = steps,
            userNotes = LogPrivacyScrubber.scrub(unsealSafely(entity.encryptedUserNotes), 1500)
        )
    }

    private fun sealSafely(plain: String): String {
        if (plain.isEmpty()) return ""
        return MasterVaultCipher.sealText(plain)
    }

    private fun unsealSafely(value: String): String {
        if (value.isEmpty()) return ""
        return if (MasterVaultCipher.isSealedText(value)) MasterVaultCipher.unsealText(value) else value
    }

    private fun computeFingerprint(
        severity: ErrorSeverity,
        cause: ErrorCause,
        title: String,
        stackTrace: String
    ): String {
        val topAppFrame = stackTrace.lineSequence()
            .firstOrNull { it.contains("com.example.") }
            ?.trim()
            .orEmpty()
        val raw = "${severity.name}|${cause.name}|$title|$topAppFrame"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val MAX_RETAINED_ENTRIES = 500
        const val MAX_ALLOWED_RETENTION = 1000
        const val DEFAULT_DEDUP_WINDOW_MINUTES = 15
        val ALLOWED_RETENTION_LIMITS = listOf(100, 250, 500, 1000)
        val ALLOWED_DEDUP_MINUTES = listOf(15, 60, 1440)
        private const val PREFS_NAME = "error_log_settings"
        private const val KEY_RETENTION_LIMIT = "retention_limit"
        private const val KEY_DEDUP_WINDOW_MINUTES = "dedup_window_minutes"

        fun formatDedupLabel(minutes: Int): String = when {
            minutes >= 1440 -> "24h"
            minutes >= 60 -> "${minutes / 60}h"
            else -> "${minutes}m"
        }

        fun groupByFingerprint(records: List<ErrorLogRecord>): List<ErrorLogRecord> {
            if (records.isEmpty()) return emptyList()
            return records
                .groupBy { it.fingerprint.ifBlank { "${it.title}|${it.cause.name}" } }
                .values
                .map { group ->
                    val latest = group.maxByOrNull { it.lastOccurredAt } ?: group.first()
                    val earliestTs = group.minOf { it.timestamp }
                    val totalOccurrences = group.sumOf { it.occurrenceCount.coerceAtLeast(1) }.coerceAtMost(9999)
                    val highestSeverity = group.maxByOrNull { it.severity.sortRank }?.severity ?: latest.severity
                    val status = when {
                        group.any { it.status == ErrorStatus.OPEN } -> ErrorStatus.OPEN
                        group.any { it.status == ErrorStatus.ACKNOWLEDGED } -> ErrorStatus.ACKNOWLEDGED
                        else -> ErrorStatus.RESOLVED
                    }
                    latest.copy(
                        timestamp = earliestTs,
                        occurrenceCount = totalOccurrences,
                        severity = highestSeverity,
                        status = status,
                        isFatal = group.any { it.isFatal }
                    )
                }
                .sortedByDescending { it.lastOccurredAt }
        }
    }
}
