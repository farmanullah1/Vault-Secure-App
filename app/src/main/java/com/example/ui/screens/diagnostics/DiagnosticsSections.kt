package com.example.ui.screens.diagnostics

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.core.DiagLog
import com.example.core.SafeMode
import com.example.data.health.VaultHealthReport
import com.example.data.health.VaultRepairResult
import com.example.ui.theme.Dimens
import com.example.ui.theme.LocalMonoFontFamily
import com.example.ui.theme.VColor
import com.example.ui.util.Haptics
import com.example.ui.util.formatFileSize
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiagnosticsHealthRecoveryCard(
    healthReport: VaultHealthReport?,
    isAuditingHealth: Boolean,
    lastRepairResult: VaultRepairResult?,
    onRunHealthCheck: () -> Unit,
    onRepairIssues: () -> Unit,
    onPurgeOrphanedBlobs: () -> Unit = {}
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vault_health_card"),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Column(modifier = Modifier.padding(Dimens.cardPadding)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.HealthAndSafety,
                        contentDescription = null,
                        tint = if (healthReport?.isHealthy != false) VColor.Success else VColor.Warning,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = "Vault Health & File Recovery",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = VColor.TextPrimary
                        )
                        Text(
                            text = "Detects broken URIs, 0-byte items & .nomedia shield",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.TextSecondary
                        )
                    }
                }
                Button(
                    onClick = {
                        Haptics.tick()
                        onRunHealthCheck()
                    },
                    enabled = !isAuditingHealth,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VColor.AccentSolid,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("run_health_check_button")
                ) {
                    if (isAuditingHealth) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Scan", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            healthReport?.let { report ->
                Spacer(modifier = Modifier.height(12.dp))
                DiagnosticsMetricRow("Items Inspected", "${report.scannedCount} active")
                DiagnosticsMetricRow("Broken / Unreadable URIs", "${report.brokenUriIds.size}")
                DiagnosticsMetricRow("Zero-Byte / Corrupted Files", "${report.zeroByteIds.size}")
                DiagnosticsMetricRow("Stale Trash Items", "${report.staleTrashCount}")
                DiagnosticsMetricRow("Gallery .nomedia Shield", if (report.missingNoMedia) "Missing" else "Protected")
                DiagnosticsMetricRow("Database Integrity", if (report.dbIntegrityOk) "Verified OK" else "Needs Repair")
                DiagnosticsMetricRow("Thumbnail Cache", formatFileSize(report.thumbnailCacheBytes))
                DiagnosticsMetricRow(
                    "Orphaned Encrypted Blobs",
                    if (report.unreferencedBlobNames.isEmpty()) "0 (Clean)"
                    else "${report.unreferencedBlobNames.size} (${formatFileSize(report.unreferencedBlobBytes)})"
                )

                val repairNeeded = !report.isHealthy || report.staleTrashCount > 0
                if (repairNeeded) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            Haptics.tick()
                            onRepairIssues()
                        },
                        enabled = !isAuditingHealth,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VColor.Warning,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("repair_health_button")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Repair & Clean Corrupted Records", fontWeight = FontWeight.Bold)
                    }
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = VColor.Success,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "All vault files and index pointers passed verification.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VColor.Success,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (report.unreferencedBlobNames.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            Haptics.tick()
                            onPurgeOrphanedBlobs()
                        },
                        enabled = !isAuditingHealth,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, VColor.OutlineStrong),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = Dimens.Touch)
                            .testTag("purge_orphaned_blobs_button")
                    ) {
                        Text(
                            text = "Purge ${report.unreferencedBlobNames.size} Orphaned Blob(s) (${formatFileSize(report.unreferencedBlobBytes)})",
                            color = VColor.Warning,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            lastRepairResult?.let { repaired ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Last repair: removed ${repaired.removedBrokenEntries} broken entry(s), purged ${repaired.purgedStaleTrash} expired trash item(s), cleared ${formatFileSize(repaired.clearedThumbCacheBytes)} cache.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VColor.TextSecondary
                )
            }
        }
    }
}

@Composable
fun DiagnosticsSystemStatusCard(
    indexedMediaCount: Int,
    dbFile: File,
    usableSpaceBytes: Long
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            DiagnosticsMetricRow("Application", "Private Vault 1.0 (${BuildConfig.VERSION_CODE})")
            DiagnosticsMetricRow("Android OS", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            DiagnosticsMetricRow("Device", "${Build.MANUFACTURER} ${Build.MODEL}")
            DiagnosticsMetricRow("Safe Mode", if (SafeMode.active) "Active (Restricted)" else "Normal")
            DiagnosticsMetricRow("Indexed Media", "$indexedMediaCount items")
            DiagnosticsMetricRow("Database File", formatFileSize(if (dbFile.exists()) dbFile.length() else 0L))
            DiagnosticsMetricRow("Usable Storage", formatFileSize(usableSpaceBytes))
        }
    }
}

@Composable
fun DiagnosticsDatabaseCard(
    isCheckingIntegrity: Boolean,
    integrityResult: String?,
    backups: List<File>,
    onCheckIntegrity: () -> Unit,
    onSelectRestoreBackup: (File) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Dimens.RadiusCard),
        colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SQLite Integrity Check",
                        color = VColor.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Runs PRAGMA integrity_check to audit table coherence",
                        color = VColor.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        Haptics.tick()
                        onCheckIntegrity()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.Surface3),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .heightIn(min = Dimens.Touch)
                        .testTag("check_db_integrity_button")
                ) {
                    if (isCheckingIntegrity) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            color = VColor.TextPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Run Audit", color = VColor.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            integrityResult?.let { result ->
                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val isOk = result.endsWith("OK")
                    Icon(
                        imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.Warning,
                        contentDescription = null,
                        tint = if (isOk) VColor.AccentSolid else VColor.Danger,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = result,
                        color = if (isOk) VColor.AccentSolid else VColor.Danger,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Database Backups",
                color = VColor.TextPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "Rolling automated snapshots created prior to database schema migrations",
                color = VColor.TextSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (backups.isEmpty()) {
                Text(
                    text = "No local rolling backups available yet.",
                    color = VColor.TextTertiary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                backups.forEach { file ->
                    val dateMillis = file.name.substringBefore('.').toLongOrNull() ?: file.lastModified()
                    val formattedDate = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault()).format(Date(dateMillis))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(formattedDate, color = VColor.TextPrimary, fontSize = 13.sp)
                            Text(formatFileSize(file.length()), color = VColor.TextTertiary, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { onSelectRestoreBackup(file) },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, VColor.OutlineStrong),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = VColor.AccentSolid),
                            modifier = Modifier.heightIn(min = Dimens.Touch)
                        ) {
                            Text("Restore", color = VColor.AccentSolid, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DiagnosticsLogSection(
    onExportLog: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DIAGNOSTIC LOG (SCRUBBED)",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = VColor.TextTertiary,
                letterSpacing = 1.sp
            )
            TextButton(
                onClick = onExportLog,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Icon(Icons.Default.FileDownload, contentDescription = null, tint = VColor.AccentSolid, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Export Log", color = VColor.AccentSolid, fontSize = 12.sp)
            }
        }

        val lines = remember { DiagLog.snapshot().takeLast(120).reversed() }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Dimens.RadiusCard),
            colors = CardDefaults.cardColors(containerColor = VColor.Surface1),
            border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(VColor.Outline))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = "Ring buffer contains up to 500 recent events. All URIs, absolute paths, and secrets are stripped.",
                    color = VColor.TextTertiary,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                val mono = LocalMonoFontFamily.current
                if (lines.isEmpty()) {
                    Text(
                        text = "Log buffer is currently empty.",
                        color = VColor.TextSecondary,
                        fontSize = 12.sp,
                        fontFamily = mono,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                } else {
                    lines.forEach { line ->
                        Text(
                            text = line,
                            color = VColor.TextSecondary,
                            fontSize = 11.sp,
                            fontFamily = mono,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DiagnosticsRestoreDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Restore Database Backup?",
                color = VColor.TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "Library data returns to the selected snapshot. Current library pointers and tags will be replaced. The app will restart immediately.",
                color = VColor.TextSecondary,
                fontSize = 14.sp
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = VColor.Danger,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Restore & Restart", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Dimens.Touch)
            ) {
                Text("Cancel", color = VColor.TextPrimary)
            }
        },
        containerColor = VColor.Surface1
    )
}

@Composable
private fun DiagnosticsMetricRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = VColor.TextSecondary, fontSize = 13.sp)
        Text(
            text = value,
            color = VColor.TextPrimary,
            fontSize = 13.sp,
            fontFamily = LocalMonoFontFamily.current,
            fontWeight = FontWeight.Medium
        )
    }
}
