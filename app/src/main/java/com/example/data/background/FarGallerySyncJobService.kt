package com.example.data.background

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.example.core.DiagLog
import com.example.data.db.VaultDatabase
import com.example.data.fargallery.FarGallerySyncRepository
import com.example.data.model.FarGalleryConnectionEntity
import com.example.data.repository.VaultDirectoryRepository
import com.example.ui.thumbs.ThumbnailGenerator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Deferred periodic JobScheduler worker for Far Gallery SAF folder sync.
 * Respects manualOnly, paused/disconnected state, charging-only, unmetered-network,
 * and requireAuthBeforeProcessing constraints truthfully.
 */
class FarGallerySyncJobService : JobService() {

    private var jobScope: CoroutineScope? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        jobScope = scope
        scope.launch {
            try {
                val ctx = applicationContext
                val db = VaultDatabase.getInstance(ctx)
                val conn = db.farGalleryDao().getPrimaryConnection()
                if (conn != null &&
                    !conn.manualOnly &&
                    conn.status == FarGalleryConnectionEntity.STATUS_CONNECTED &&
                    conn.connectionMethod == FarGalleryConnectionEntity.METHOD_SAF_FOLDER
                ) {
                    // When requireAuthBeforeProcessing is enabled, background jobs never process
                    // media unauthenticated; immediate sync runs automatically upon next PIN unlock.
                    if (!conn.requireAuthBeforeProcessing) {
                        val dirRepo = VaultDirectoryRepository(
                            db.directoryDao(),
                            db.mediaDao(),
                            db.albumDao(),
                            db.mediaAlbumRefDao()
                        )
                        val syncRepo = FarGallerySyncRepository(
                            context = ctx,
                            farGalleryDao = db.farGalleryDao(),
                            mediaDao = db.mediaDao(),
                            albumDao = db.albumDao(),
                            mediaAlbumRefDao = db.mediaAlbumRefDao(),
                            operationJournalDao = db.operationJournalDao(),
                            directoryRepository = dirRepo,
                            thumbnailGenerator = ThumbnailGenerator(ctx)
                        )
                        syncRepo.syncConnection(conn.id, isVaultUnlocked = false)
                    }
                }
            } catch (e: Exception) {
                DiagLog.e("far_gallery_job", "Scheduled sync failed", e)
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

object FarGallerySyncScheduler {
    private const val JOB_ID = 44021
    private const val INTERVAL_MS = 6L * 60L * 60L * 1000L // Every 6 hours when scheduled

    fun reschedule(context: Context, conn: FarGalleryConnectionEntity?) {
        val scheduler = context.getSystemService(Context.JOB_SCHEDULER_SERVICE) as? JobScheduler ?: return
        if (conn == null ||
            conn.manualOnly ||
            conn.status != FarGalleryConnectionEntity.STATUS_CONNECTED ||
            conn.connectionMethod != FarGalleryConnectionEntity.METHOD_SAF_FOLDER
        ) {
            runCatching { scheduler.cancel(JOB_ID) }
            return
        }

        val component = ComponentName(context, FarGallerySyncJobService::class.java)
        val builder = JobInfo.Builder(JOB_ID, component)
            .setPeriodic(INTERVAL_MS)
            .setRequiresCharging(conn.syncWhileChargingOnly)
            .setPersisted(false)

        if (conn.syncOnWifiOnly) {
            builder.setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED)
        }
        runCatching { scheduler.schedule(builder.build()) }
    }
}
