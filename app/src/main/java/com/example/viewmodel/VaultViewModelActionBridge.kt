package com.example.viewmodel

import android.net.Uri
import com.example.data.backup.BackupExportFilter
import com.example.data.backup.PlaybackPositionRecord
import com.example.data.model.AuditCategory
import com.example.data.model.SecretWalletEntry
import com.example.data.model.VaultMediaItem
import com.example.security.TotpConfig
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Helper extensions over [VaultViewModelDelegates] for cross-delegate actions (backup + audit logging,
 * EXIF scrubbing, album renames, and wallet password rotation) to keep [VaultViewModel] concise.
 */
internal fun VaultViewModelDelegates.exportMetadataBackupWithAudit(destUri: Uri) {
    val playRecords = playbackMemory.value.values.map {
        PlaybackPositionRecord(it.mediaId, it.positionMs, it.durationMs)
    }
    healthAndDb.exportMetadataBackup(
        destUri,
        allMedia.value,
        allFolders.value,
        playRecords,
        settingsAndAudit.currentSettingsSnapshot()
    )
    settingsAndAudit.recordBackupExportedNow()
}

internal fun VaultViewModelDelegates.batchExportSelectedWithAudit(destinationTreeUri: Uri) {
    mediaOps.batchExportSelected(allMedia.value, destinationTreeUri)
    if (!session.isDecoyActive.value) {
        settingsAndAudit.logAuditEvent(
            category = AuditCategory.HYGIENE,
            title = "Exported selected items",
            detail = "Decrypted copy written to external folder"
        )
    }
}

internal fun VaultViewModelDelegates.sanitizePhotoWithAudit(item: VaultMediaItem, onDone: (Boolean) -> Unit) {
    mediaOps.sanitizePhoto(item) { ok ->
        if (ok && !session.isDecoyActive.value) {
            settingsAndAudit.logAuditEvent(
                category = AuditCategory.HYGIENE,
                title = "Stripped EXIF location tags",
                detail = item.fileName
            )
        }
        onDone(ok)
    }
}

internal fun VaultViewModelDelegates.scrubSelectedPhotosExifWithAudit(
    items: List<VaultMediaItem>,
    selectedItemIds: MutableStateFlow<Set<Long>>
) {
    if (session.isDecoyActive.value) return
    securityAndBackup.scrubSelectedExif(items) {
        selectedItemIds.value = emptySet()
        settingsAndAudit.logAuditEvent(
            category = AuditCategory.HYGIENE,
            title = "Stripped EXIF location tags",
            detail = "Sanitized ${items.size} photo(s)"
        )
    }
}

internal fun VaultViewModelDelegates.exportPassphraseBackupWithAudit(
    destUri: Uri,
    passphrase: String,
    includeWalletAndBookmarks: Boolean
) {
    if (session.isDecoyActive.value) return
    backup.exportPassphraseBackup(
        destUri,
        passphrase,
        includeWalletAndBookmarks,
        allMedia.value,
        allFolders.value,
        playbackMemory.value,
        settingsAndAudit.currentSettingsSnapshot(),
        walletEntries.value,
        browserBookmarks.value,
        albumMetadata.value,
        mediaAlbumRefs.value
    )
    settingsAndAudit.logAuditEvent(
        category = AuditCategory.BACKUP,
        title = "Exported passphrase backup (.vbk2)",
        detail = "${allMedia.value.size} indexed item(s)"
    )
}

internal fun VaultViewModelDelegates.exportPortableVaultPackWithAudit(
    destUri: Uri,
    passphrase: String,
    includeWalletAndBookmarks: Boolean,
    exportFilter: BackupExportFilter = BackupExportFilter()
) {
    if (session.isDecoyActive.value) return
    val scopedCount = exportFilter.filterMedia(allMedia.value).size
    backup.exportPortableVaultPack(
        destUri,
        passphrase,
        includeWalletAndBookmarks,
        allMedia.value,
        allFolders.value,
        playbackMemory.value,
        settingsAndAudit.currentSettingsSnapshot(),
        walletEntries.value,
        browserBookmarks.value,
        albumMetadata.value,
        mediaAlbumRefs.value,
        exportFilter
    )
    settingsAndAudit.logAuditEvent(
        category = AuditCategory.BACKUP,
        title = "Exported portable .vaultpack archive",
        detail = "$scopedCount item(s) (${exportFilter.mode.name}) encrypted with passphrase"
    )
}

internal fun VaultViewModelDelegates.importPassphraseBackupWithAudit(srcUri: Uri, passphrase: String?) {
    if (session.isDecoyActive.value) {
        messenger.show("Nothing to restore in this backup")
        return
    }
    backup.importPassphraseBackup(srcUri, passphrase, allMedia.value, settingsAndAudit::applyRestoredSettings) {
        notesAndMiniApps.refreshUnlockedNoteIndex()
    }
    settingsAndAudit.logAuditEvent(
        category = AuditCategory.BACKUP,
        title = "Restored encrypted backup",
        detail = srcUri.lastPathSegment.orEmpty()
    )
}

internal fun VaultViewModelDelegates.saveBatchTotpWithAudit(configs: List<TotpConfig>) {
    if (configs.isEmpty()) return
    notesAndMiniApps.saveBatchTotpEntries(configs)
    settingsAndAudit.logAuditEvent(
        category = AuditCategory.HYGIENE,
        title = "Batch imported ${configs.size} 2FA token(s)",
        detail = "Sealed otpauth-migration batch into Secret Wallet"
    )
}

internal fun VaultViewModelDelegates.rotateWalletPasswordWithAudit(entry: SecretWalletEntry, newSecret: String) {
    notesAndMiniApps.rotateWalletPassword(entry, newSecret)
    settingsAndAudit.logAuditEvent(
        category = AuditCategory.HYGIENE,
        title = "Rotated Secret Wallet password",
        detail = entry.title
    )
}

internal fun VaultViewModelDelegates.renameAlbumAndReselect(oldFolderPath: String, newLeafName: String) {
    if (session.isDecoyActive.value) return
    notesAndMiniApps.renameAlbum(oldFolderPath, newLeafName) { renamed ->
        if (filter.selectedFolder.value?.equals(oldFolderPath, ignoreCase = true) == true) {
            filter.selectFolder(renamed)
        }
    }
}

internal fun VaultViewModelDelegates.deleteAlbumAndDeselect(folderPath: String) {
    if (session.isDecoyActive.value) return
    notesAndMiniApps.deleteAlbum(folderPath) {
        if (filter.selectedFolder.value?.equals(folderPath, ignoreCase = true) == true) {
            filter.selectFolder(null)
        }
    }
}
