package com.example.viewmodel

import android.net.Uri
import com.example.core.CrashGuard
import com.example.core.DiagLog
import com.example.core.Outcome
import com.example.data.backup.BackupData
import com.example.data.backup.BackupManager
import com.example.data.backup.PlaybackPositionRecord
import com.example.data.db.DbGuard
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.health.VaultHealthAuditor
import com.example.data.health.VaultHealthReport
import com.example.data.health.VaultRepairResult
import com.example.data.model.VaultMediaItem
import com.example.data.repository.VaultRepository
import com.example.ui.components.TransientMessenger
import com.example.ui.theme.CoverThemePolicy
import com.example.ui.theme.DarkSurfaceStyle
import com.example.ui.theme.LightSurfaceStyle
import com.example.ui.theme.TextScalePreset
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.TypographyStyle
import com.example.ui.theme.VaultPalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * ViewModel delegate coordinating database integrity, health diagnostics/repair,
 * legacy v1 metadata backup/restore, and safe vault reset.
 */
class VaultHealthAndDbDelegate(
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val healthAuditor: VaultHealthAuditor,
    private val dbGuard: DbGuard,
    private val crashGuard: CrashGuard,
    private val backupManager: BackupManager,
    private val messenger: TransientMessenger,
    private val isDecoyActive: StateFlow<Boolean>,
    private val hasNoMedia: MutableStateFlow<Boolean>,
    private val reportError: (title: String, message: String, category: ErrorCategory, showHealth: Boolean, retry: (() -> Unit)?) -> Unit
) {
    private val _healthReport = MutableStateFlow<VaultHealthReport?>(null)
    val healthReport: StateFlow<VaultHealthReport?> = _healthReport.asStateFlow()

    private val _isAuditingHealth = MutableStateFlow(false)
    val isAuditingHealth: StateFlow<Boolean> = _isAuditingHealth.asStateFlow()

    private val _lastRepairResult = MutableStateFlow<VaultRepairResult?>(null)
    val lastRepairResult: StateFlow<VaultRepairResult?> = _lastRepairResult.asStateFlow()

    fun checkDbIntegrity(): Boolean {
        return try {
            val db = database.openHelper.readableDatabase
            val ok = dbGuard.integrityOk(db)
            DiagLog.i("diagnostics", "DB integrity check: $ok")
            ok
        } catch (e: Exception) {
            DiagLog.e("diagnostics", "DB integrity check threw error", e)
            false
        }
    }

    fun restoreDbBackup(file: java.io.File): Boolean {
        return try {
            database.close()
            VaultDatabase.resetInstance()
            val ok = dbGuard.restore(file)
            DiagLog.i("diagnostics", "Restore backup ${file.name}: $ok")
            ok
        } catch (e: Exception) {
            DiagLog.e("diagnostics", "Restore backup failed", e)
            false
        }
    }

    fun exitSafeMode() {
        crashGuard.clear()
        com.example.core.SafeMode.active = false
        messenger.show("Safe mode deactivated")
        DiagLog.i("diagnostics", "Safe mode deactivated by user")
    }

    fun runVaultHealthCheck(activeMedia: List<VaultMediaItem>, trashMedia: List<VaultMediaItem>, retentionDays: Int) {
        if (_isAuditingHealth.value) return
        scope.launch {
            _isAuditingHealth.value = true
            _lastRepairResult.value = null
            try {
                _healthReport.value = withContext(Dispatchers.IO) {
                    val dbOk = checkDbIntegrity()
                    healthAuditor.audit(
                        activeMedia = activeMedia,
                        trashMedia = trashMedia,
                        retentionDays = retentionDays,
                        dbIntegrityOk = dbOk
                    )
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Health scan failed",
                    e.message ?: "Unable to inspect vault integrity.",
                    ErrorCategory.STORAGE,
                    true
                ) { runVaultHealthCheck(activeMedia, trashMedia, retentionDays) }
            } finally {
                _isAuditingHealth.value = false
            }
        }
    }

    fun repairVaultHealthIssues(activeMedia: List<VaultMediaItem>, trashMedia: List<VaultMediaItem>, retentionDays: Int) {
        val current = _healthReport.value ?: return
        if (_isAuditingHealth.value) return
        scope.launch {
            _isAuditingHealth.value = true
            try {
                val (result, noMedia, report) = withContext(Dispatchers.IO) {
                    val repairResult = healthAuditor.repair(current, retentionDays)
                    val noMediaStatus = repository.checkNoMediaStatus()
                    val dbOk = checkDbIntegrity()
                    val updatedReport = healthAuditor.audit(
                        activeMedia = activeMedia,
                        trashMedia = trashMedia,
                        retentionDays = retentionDays,
                        dbIntegrityOk = dbOk
                    )
                    Triple(repairResult, noMediaStatus, updatedReport)
                }
                _lastRepairResult.value = result
                hasNoMedia.value = noMedia
                _healthReport.value = report
                messenger.show("Repaired ${result.removedBrokenEntries} broken record(s)")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Health repair failed",
                    e.message ?: "Could not repair vault issues.",
                    ErrorCategory.STORAGE,
                    true
                ) { repairVaultHealthIssues(activeMedia, trashMedia, retentionDays) }
            } finally {
                _isAuditingHealth.value = false
            }
        }
    }

    fun purgeUnreferencedBlobs(activeMedia: List<VaultMediaItem>, trashMedia: List<VaultMediaItem>, retentionDays: Int) {
        val current = _healthReport.value ?: return
        if (_isAuditingHealth.value || current.unreferencedBlobNames.isEmpty()) return
        scope.launch {
            _isAuditingHealth.value = true
            try {
                val (reclaimed, updatedReport) = withContext(Dispatchers.IO) {
                    val reclaimedBytes = healthAuditor.purgeUnreferencedBlobs(current.unreferencedBlobNames)
                    val dbOk = checkDbIntegrity()
                    val auditReport = healthAuditor.audit(
                        activeMedia = activeMedia,
                        trashMedia = trashMedia,
                        retentionDays = retentionDays,
                        dbIntegrityOk = dbOk
                    )
                    reclaimedBytes to auditReport
                }
                _healthReport.value = updatedReport
                messenger.show("Reclaimed ${com.example.ui.util.formatFileSize(reclaimed)} from orphaned blobs")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Orphan cleanup failed",
                    e.message ?: "Could not remove unreferenced blobs.",
                    ErrorCategory.STORAGE,
                    true
                ) { purgeUnreferencedBlobs(activeMedia, trashMedia, retentionDays) }
            } finally {
                _isAuditingHealth.value = false
            }
        }
    }

    fun exportMetadataBackup(
        destUri: Uri,
        allMedia: List<VaultMediaItem>,
        folders: List<String>,
        playRecords: List<PlaybackPositionRecord>,
        settingsMap: Map<String, Any>
    ) {
        scope.launch {
            try {
                val favs = allMedia.filter { it.isFavorite }.map { it.fileName }
                val data = BackupData(
                    favorites = favs,
                    folders = folders,
                    playbackPositions = playRecords,
                    settings = settingsMap
                )
                val res = withContext(Dispatchers.IO) {
                    backupManager.exportBackup(destUri, data)
                }
                when (res) {
                    is Outcome.Ok -> messenger.show("Metadata backup exported successfully")
                    is Outcome.Fail -> reportError(
                        "Backup export failed",
                        res.error.userMessage,
                        ErrorCategory.BACKUP,
                        false
                    ) { exportMetadataBackup(destUri, allMedia, folders, playRecords, settingsMap) }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Backup export failed",
                    e.message ?: "Could not write backup file.",
                    ErrorCategory.BACKUP,
                    false
                ) { exportMetadataBackup(destUri, allMedia, folders, playRecords, settingsMap) }
            }
        }
    }

    fun importMetadataBackup(
        srcUri: Uri,
        allMedia: List<VaultMediaItem>,
        settingsDelegate: VaultSettingsAndAuditDelegate
    ) {
        scope.launch {
            if (isDecoyActive.value) {
                messenger.show("Nothing to restore in this backup")
                return@launch
            }
            try {
                when (val res = withContext(Dispatchers.IO) { backupManager.importBackup(srcUri) }) {
                    is Outcome.Ok -> {
                        val data = res.value
                        if (data.favorites.isNotEmpty()) {
                            val favSet = data.favorites.toSet()
                            val toFav = allMedia.filter { it.fileName in favSet }.map { it.id }
                            if (toFav.isNotEmpty()) {
                                withContext(Dispatchers.IO) {
                                    repository.batchSetFavorite(toFav, true)
                                }
                            }
                        }
                        (data.settings["activePalette"] as? String)?.let { settingsDelegate.selectPalette(VaultPalette.fromId(it)) }
                        (data.settings["themeMode"] as? String)?.let { settingsDelegate.selectThemeMode(ThemeMode.fromId(it)) }
                        (data.settings["coverThemePolicy"] as? String)?.let { settingsDelegate.selectCoverThemePolicy(CoverThemePolicy.fromId(it)) }
                        (data.settings["typographyStyle"] as? String)?.let { settingsDelegate.selectTypographyStyle(TypographyStyle.fromId(it)) }
                        (data.settings["highContrastDaylight"] as? Boolean)?.let { settingsDelegate.setHighContrastDaylight(it) }
                        (data.settings["darkSurfaceStyle"] as? String)?.let { settingsDelegate.selectDarkSurfaceStyle(DarkSurfaceStyle.fromId(it)) }
                        (data.settings["lightSurfaceStyle"] as? String)?.let { settingsDelegate.selectLightSurfaceStyle(LightSurfaceStyle.fromId(it)) }
                        (data.settings["textScalePreset"] as? String)?.let { settingsDelegate.selectTextScalePreset(TextScalePreset.fromId(it)) }
                        val restoredStart = (data.settings["scheduleStartMinutes"] as? Number)?.toInt()
                        val restoredEnd = (data.settings["scheduleEndMinutes"] as? Number)?.toInt()
                        if (restoredStart != null && restoredEnd != null) {
                            settingsDelegate.setDarkScheduleWindow(restoredStart, restoredEnd)
                        }
                        (data.settings["ambientTintEnabled"] as? Boolean)?.let { settingsDelegate.setAmbientTintEnabled(it) }
                        messenger.show("Restored metadata (${data.favorites.size} favs, ${data.folders.size} albums)")
                    }
                    is Outcome.Fail -> reportError(
                        "Backup restore failed",
                        res.error.userMessage,
                        ErrorCategory.BACKUP,
                        false
                    ) { importMetadataBackup(srcUri, allMedia, settingsDelegate) }
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Backup restore failed",
                    e.message ?: "Unreadable or corrupted backup file.",
                    ErrorCategory.BACKUP,
                    false
                ) { importMetadataBackup(srcUri, allMedia, settingsDelegate) }
            }
        }
    }

    fun safeResetApp(onResetLocked: () -> Unit) {
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    repository.safeResetDatabase()
                }
                onResetLocked()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Vault reset failed",
                    e.message ?: "Could not wipe vault database.",
                    ErrorCategory.STORAGE,
                    true
                ) { safeResetApp(onResetLocked) }
            }
        }
    }
}
