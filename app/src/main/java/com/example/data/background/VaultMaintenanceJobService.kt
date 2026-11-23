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
                security.lastMaintenanceTimestamp = System.currentTimeMillis()
                DiagLog.i(
                    "maintenance",
                    "Background maintenance complete: purgedTrash=${expired.size}, prunedThumbs=$prunedThumbs"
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
