package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.core.ErrorCause
import com.example.core.ErrorSeverity
import com.example.core.ErrorStatus

@Entity(
    tableName = "error_logs",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["lastOccurredAt"]),
        Index(value = ["severity"]),
        Index(value = ["cause"]),
        Index(value = ["status"]),
        Index(value = ["fingerprint"])
    ]
)
data class ErrorLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val timestamp: Long = System.currentTimeMillis(),
    val lastOccurredAt: Long = timestamp,
    val occurrenceCount: Int = 1,
    val severity: String = ErrorSeverity.ERROR.name,
    val cause: String = ErrorCause.UNKNOWN.name,
    val status: String = ErrorStatus.OPEN.name,
    val isFatal: Boolean = false,
    val fingerprint: String = "",
    val appVersionName: String = "1.0",
    val appVersionCode: Int = 1,
    val deviceModel: String = "",
    val osVersion: String = "",
    val osApiLevel: Int = 0,
    val encryptedTitle: String = "",
    val encryptedMessage: String = "",
    val encryptedStackTrace: String = "",
    val encryptedContext: String = "",
    val encryptedReproSteps: String = "",
    val encryptedUserNotes: String = ""
)

data class ErrorLogRecord(
    val id: Long,
    val timestamp: Long,
    val lastOccurredAt: Long,
    val occurrenceCount: Int,
    val severity: ErrorSeverity,
    val cause: ErrorCause,
    val status: ErrorStatus,
    val isFatal: Boolean,
    val fingerprint: String,
    val appVersionName: String,
    val appVersionCode: Int,
    val deviceModel: String,
    val osVersion: String,
    val osApiLevel: Int,
    val title: String,
    val errorMessage: String,
    val stackTrace: String,
    val contextSummary: String,
    val reproSteps: List<String>,
    val userNotes: String
)
