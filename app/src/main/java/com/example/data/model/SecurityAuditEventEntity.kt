package com.example.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AuditCategory(val id: String, val label: String) {
    UNLOCK("UNLOCK", "Unlocks"),
    FAILURE("FAILURE", "Failures"),
    BACKUP("BACKUP", "Backups"),
    HYGIENE("HYGIENE", "Hygiene"),
    LOCK("LOCK", "Locks")
}

enum class AuditSeverity(val id: String) {
    INFO("INFO"),
    WARNING("WARNING"),
    CRITICAL("CRITICAL")
}

@Entity(
    tableName = "security_audit_events",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["category"])
    ]
)
data class SecurityAuditEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val category: String = AuditCategory.UNLOCK.id,
    val severity: String = AuditSeverity.INFO.id,
    val title: String,
    val detail: String = ""
)
