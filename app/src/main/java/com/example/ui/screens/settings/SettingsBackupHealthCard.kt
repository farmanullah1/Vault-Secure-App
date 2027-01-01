package com.example.ui.screens.settings

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.VaultMediaItem
import com.example.security.BackupReminderPolicy
import com.example.security.VaultBlobUri
import com.example.ui.theme.VColor
import com.example.ui.theme.onAccentSolid
import com.example.ui.util.Haptics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date
import java.util.Locale

enum class BackupHealthStatus {
    HEALTHY,
    NEEDS_ATTENTION,
    ACTION_REQUIRED
}

data class BackupBlobCheckResult(
    val totalBlobs: Int,
    val missingBlobs: Int
)

data class BackupHealthSnapshot(
    val status: BackupHealthStatus,
    val unbackedCount: Int,
    val isOverdue: Boolean,
    val hasBackup: Boolean,
    val isVerified: Boolean,
    val blobCheck: BackupBlobCheckResult? = null
)

object BackupHealthEvaluator {
    fun evaluate(
        lastBackupTs: Long,
        lastVerifiedTs: Long,
        reminderIntervalDays: Int,
        allMedia: List<VaultMediaItem>,
        blobCheck: BackupBlobCheckResult? = null
    ): BackupHealthSnapshot {
        val hasBackup = lastBackupTs > 0L
        val isVerified = lastVerifiedTs > 0L
        val isOverdue = BackupReminderPolicy.isBackupOverdue(lastBackupTs, reminderIntervalDays)
        val unbackedCount = if (!hasBackup) {
            allMedia.count { it.id >= 0L }
        } else {
            allMedia.count { it.id >= 0L && it.dateAdded > lastBackupTs }
        }
        val hasMissingBlobs = (blobCheck?.missingBlobs ?: 0) > 0

        val status = when {
            !hasBackup || hasMissingBlobs -> BackupHealthStatus.ACTION_REQUIRED
            isOverdue || !isVerified || unbackedCount > 0 -> BackupHealthStatus.NEEDS_ATTENTION
            else -> BackupHealthStatus.HEALTHY
        }
        return BackupHealthSnapshot(
            status = status,
            unbackedCount = unbackedCount,
            isOverdue = isOverdue,
            hasBackup = hasBackup,
            isVerified = isVerified,
            blobCheck = blobCheck
        )
    }

    fun inspectVaultBlobs(context: Context, allMedia: List<VaultMediaItem>): BackupBlobCheckResult {
        var total = 0
        var missing = 0
        allMedia.forEach { item ->
            if (item.id >= 0L && VaultBlobUri.isVaultBlob(item.uriString)) {
                total++
                val file = VaultBlobUri.resolveFile(context, item.uriString)
                if (file == null || !file.exists() || file.length() <= 0L) {
                    missing++
                }
            }
        }
        return BackupBlobCheckResult(totalBlobs = total, missingBlobs = missing)
    }
}

@Composable
internal fun BackupHealthCard(
    context: Context,
    allMedia: List<VaultMediaItem>,
    lastBackupTs: Long,
    lastVerifiedTs: Long,
    reminderIntervalDays: Int,
    onVerifyRestoreFile: () -> Unit,
    onExportNow: (() -> Unit)? = null
) {
    val scope = rememberCoroutineScope()
    var isChecking by remember { mutableStateOf(false) }
    var blobResult by remember { mutableStateOf<BackupBlobCheckResult?>(null) }

    val snapshot = remember(lastBackupTs, lastVerifiedTs, reminderIntervalDays, allMedia, blobResult) {
        BackupHealthEvaluator.evaluate(
            lastBackupTs = lastBackupTs,
            lastVerifiedTs = lastVerifiedTs,
            reminderIntervalDays = reminderIntervalDays,
            allMedia = allMedia,
            blobCheck = blobResult
        )
    }

    val (statusLabelRes, statusColor, statusIcon) = when (snapshot.status) {
        BackupHealthStatus.HEALTHY -> Triple(R.string.w4_backup_health_healthy, VColor.Success, Icons.Default.CheckCircle)
        BackupHealthStatus.NEEDS_ATTENTION -> Triple(R.string.w4_backup_health_attention, VColor.Warning, Icons.Default.WarningAmber)
        BackupHealthStatus.ACTION_REQUIRED -> Triple(R.string.w4_backup_health_action, VColor.Danger, Icons.Default.ErrorOutline)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = VColor.Surface2,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("w4_backup_health_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.HealthAndSafety, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                    Text(
                        text = stringResource(R.string.w4_backup_health_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = VColor.TextPrimary
                    )
                }
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = statusColor.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(statusIcon, contentDescription = null, tint = statusColor, modifier = Modifier.size(14.dp))
                        Text(
                            text = stringResource(statusLabelRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }
            }

            // Freshness
            val freshnessText = if (!snapshot.hasBackup) {
                stringResource(R.string.w4_backup_health_never)
            } else {
                val formatted = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT, Locale.getDefault())
                    .format(Date(lastBackupTs))
                stringResource(R.string.w4_backup_health_last_fmt, formatted)
            }
            HealthDetailLine(
                text = freshnessText,
                isGood = snapshot.hasBackup && !snapshot.isOverdue
            )

            // Coverage
            val coverageText = if (snapshot.hasBackup && snapshot.unbackedCount == 0) {
                stringResource(R.string.w4_backup_health_all_backed)
            } else {
                stringResource(R.string.w4_backup_health_unbacked_fmt, snapshot.unbackedCount)
            }
            HealthDetailLine(
                text = coverageText,
                isGood = snapshot.hasBackup && snapshot.unbackedCount == 0
            )

            // Restore verification
            HealthDetailLine(
                text = stringResource(
                    if (snapshot.isVerified) R.string.w4_backup_health_verified_ok
                    else R.string.w4_backup_health_verified_pending
                ),
                isGood = snapshot.isVerified
            )

            // Blob integrity check result
            blobResult?.let { res ->
                HealthDetailLine(
                    text = if (res.missingBlobs == 0) {
                        stringResource(R.string.w4_backup_health_blobs_ok_fmt, res.totalBlobs)
                    } else {
                        stringResource(R.string.w4_backup_health_blobs_issue_fmt, res.missingBlobs)
                    },
                    isGood = res.missingBlobs == 0
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (isChecking) return@Button
                        Haptics.tick()
                        isChecking = true
                        scope.launch {
                            val checked = withContext(Dispatchers.IO) {
                                BackupHealthEvaluator.inspectVaultBlobs(context, allMedia)
                            }
                            blobResult = checked
                            isChecking = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = VColor.AccentSolid, contentColor = onAccentSolid()),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("w4_run_backup_health_check")
                ) {
                    if (isChecking) {
                        CircularProgressIndicator(color = onAccentSolid(), strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.w4_backup_health_checking), maxLines = 1)
                    } else {
                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.w4_backup_health_check_now), maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = {
                        Haptics.tick()
                        if (!snapshot.hasBackup && onExportNow != null) {
                            onExportNow()
                        } else {
                            onVerifyRestoreFile()
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag(if (!snapshot.hasBackup && onExportNow != null) "w4_export_from_health" else "w4_verify_restore_quick")
                ) {
                    Icon(
                        imageVector = if (!snapshot.hasBackup && onExportNow != null) Icons.Default.HealthAndSafety else Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = VColor.AccentSolid,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (!snapshot.hasBackup && onExportNow != null) R.string.backup_action_export
                            else R.string.w4_backup_health_verify_now
                        ),
                        color = VColor.AccentSolid,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun HealthDetailLine(text: String, isGood: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (isGood) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
            contentDescription = null,
            tint = if (isGood) VColor.Success else VColor.Warning,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = VColor.TextSecondary
        )
    }
}
