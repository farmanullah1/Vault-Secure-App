package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transfer_history",
    indices = [
        Index(value = ["operationId"], unique = true),
        Index(value = ["startedAt"])
    ]
)
data class TransferHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val operationId: String,
    val operationType: String,
    val title: String,
    val sourceSummary: String = "",
    val destinationSummary: String = "",
    val conflictPolicy: String = "KEEP_BOTH",
    val totalItems: Int = 1,
    val processedItems: Int = 0,
    val failedItems: Int = 0,
    val totalBytes: Long = 0L,
    val processedBytes: Long = 0L,
    val status: String = STATUS_COMPLETED,
    val errorMessage: String = "",
    val startedAt: Long = System.currentTimeMillis(),
    val finishedAt: Long = 0L
) {
    companion object {
        const val TYPE_COPY = "COPY"
        const val TYPE_MOVE = "MOVE"
        const val TYPE_IMPORT = "IMPORT"
        const val TYPE_EXPORT = "EXPORT"
        const val TYPE_ZIP_CREATE = "ZIP_CREATE"
        const val TYPE_ZIP_EXTRACT = "ZIP_EXTRACT"
        const val TYPE_FAR_SYNC = "FAR_SYNC"
        const val TYPE_DELETE = "DELETE"
        const val TYPE_RENAME = "RENAME"

        const val STATUS_QUEUED = "QUEUED"
        const val STATUS_RUNNING = "RUNNING"
        const val STATUS_COMPLETED = "COMPLETED"
        const val STATUS_FAILED = "FAILED"
        const val STATUS_CANCELLED = "CANCELLED"
    }
}
