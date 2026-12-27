package com.example.data.background

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.example.core.DiagLog
import com.example.data.db.VaultDatabase
import com.example.security.PinSecurityManager
import com.example.security.VaultBlobUri
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Periodic offline maintenance JobService backed by Android's native JobScheduler.
 * Cleans expired Recycle Bin items beyond retention days and enforces the 100 MB
 * LRU thumbnail disk cache cap without consuming runtime battery unnecessarily.
 */
class VaultMaintenanceJobService : JobService() {

    private var jobScope: CoroutineScope? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        jobScope = scope
        scope.launch {
            try {
                val ctx = applicationContext
                val db = VaultDatabase.getInstance(ctx)
                val security = PinSecurityManager(ctx)
                val retentionDays = security.trashRetentionDays.coerceIn(1, 90)
                val cutoff = System.currentTimeMillis() - retentionDays * 24L * 60L * 60L * 1000L

                val expired = db.mediaDao().getTrashOlderThan(cutoff)
                for (item in expired) {
                    runCatching {
                        if (VaultBlobUri.isVaultBlob(item.uriString)) {
                            VaultBlobUri.resolveFile(ctx, item.uriString)?.delete()
                        } else {
                            val uri = Uri.parse(item.uriString)
                            if (uri.scheme == "file") {
                                uri.path?.let { java.io.File(it).delete() }
                            } else {
                                runCatching { DocumentsContract.deleteDocument(ctx.contentResolver, uri) }
                                    .onFailure { DocumentFile.fromSingleUri(ctx, uri)?.delete() }
                            }
                        }
                    }
                }
                if (expired.isNotEmpty()) {
                    db.mediaDao().purgeTrashOlderThan(cutoff)
                }

                val prunedThumbs = ThumbnailGenerator(ctx).enforceDiskCacheCap()
                val healthWatcherResult = ProactiveHealthWatcher(
                    context = ctx,
                    mediaDao = db.mediaDao(),
                    errorLogRepository = com.example.data.repository.ErrorLogRepository(ctx, db.errorLogDao()),
                    personalRecordDao = db.personalRecordDao(),
                    isBackupOverdueCheck = {
                        com.example.security.BackupReminderPolicy.isBackupOverdue(
                            lastBackupTimestampMs = security.lastBackupTimestampMs,
                            intervalDays = security.backupReminderIntervalDays
                        )
                    }
                ).runChecks()
                security.lastMaintenanceTimestamp = System.currentTimeMillis()
                checkAndNotifyBackupDue(ctx, security)
                DiagLog.i(
                    "maintenance",
                    "Background maintenance complete: purgedTrash=${expired.size}, prunedThumbs=$prunedThumbs, lowStorage=${healthWatcherResult.lowStorageDetected}, damagedSampled=${healthWatcherResult.damagedBlobs}"
                )
            } catch (e: Exception) {
                DiagLog.e("maintenance", "Background maintenance failed", e)
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        jobScope?.cancel()
        return true
    }

    private fun checkAndNotifyBackupDue(context: Context, security: PinSecurityManager) {
        if (!security.isBackupReminderNotificationsEnabled) return
        val intervalDays = security.backupReminderIntervalDays
        if (!com.example.security.BackupReminderPolicy.isBackupOverdue(security.lastBackupTimestampMs, intervalDays)) return
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager ?: return
        val channelId = "vault_backup_reminders"
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                channelId,
                "Maintenance Reminders",
                android.app.NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }
        val intent = android.content.Intent(context, com.example.MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = android.app.PendingIntent.getActivity(
            context,
            44020,
            intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        val notification = androidx.core.app.NotificationCompat.Builder(context, channelId)
            .setSmallIcon(com.example.R.drawable.ic_stat_sim_service)
            .setContentTitle("Configuration backup due")
            .setContentText(com.example.security.BackupReminderPolicy.reminderSummary(security.lastBackupTimestampMs, intervalDays))
            .setVisibility(androidx.core.app.NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
        runCatching { nm.notify(44020, notification) }
    }
}

object VaultMaintenanceScheduler {
    private const val JOB_ID = 44019
    private const val INTERVAL_MS = 24L * 60L * 60L * 1000L

    fun schedule(context: Context) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        val existing = scheduler.getPendingJob(JOB_ID)
        if (existing != null) return

        val component = ComponentName(context, VaultMaintenanceJobService::class.java)
        val jobInfo = JobInfo.Builder(JOB_ID, component)
            .setPeriodic(INTERVAL_MS)
            .setRequiresBatteryNotLow(true)
            .setPersisted(false)
            .build()
        runCatching { scheduler.schedule(jobInfo) }
    }
}
