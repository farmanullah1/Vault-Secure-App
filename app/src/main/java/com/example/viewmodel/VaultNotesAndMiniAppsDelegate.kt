package com.example.viewmodel

import android.graphics.Bitmap
import com.example.data.db.VaultDatabase
import com.example.data.health.ErrorCategory
import com.example.data.model.BrowserBookmarkEntity
import com.example.data.model.SecretWalletEntry
import com.example.data.model.SecretWalletPayload
import com.example.data.model.VaultAlbumEntity
import com.example.data.model.WalletCategory
import com.example.data.repository.VaultRepository
import com.example.security.MasterVaultCipher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Modular ViewModel delegate managing:
 * - Envelope-encrypted Private Notes + session-scoped decrypted search cache
 * - Secret Wallet credential & password rotation actions
 * - Album personalization, tags, Private Camera & Document Scan saves
 * - Private Browser bookmarks & download-to-vault
 */
class VaultNotesAndMiniAppsDelegate(
    private val scope: CoroutineScope,
    private val database: VaultDatabase,
    private val repository: VaultRepository,
    private val messenger: com.example.ui.components.TransientMessenger,
    private val isDecoyActive: StateFlow<Boolean>,
    private val reportError: (title: String, message: String, category: ErrorCategory, retry: (() -> Unit)?) -> Unit
) {
    /**
     * In-memory unlocked plaintext note index (`mediaId -> unsealed prose`)
     * used for instant global/tab search without storing readable note text in SQLite FTS.
     * Strictly cleared on vault lock.
     */
    private val _notePlaintextCache = MutableStateFlow<Map<Long, String>>(emptyMap())
    val notePlaintextCache: StateFlow<Map<Long, String>> = _notePlaintextCache.asStateFlow()

    fun refreshUnlockedNoteIndex() {
        if (isDecoyActive.value) {
            _notePlaintextCache.value = emptyMap()
            return
        }
        scope.launch {
            runCatching {
                repository.sealLegacyPlaintextNotes()
                val notes = database.mediaDao().getActiveNotes()
                _notePlaintextCache.value = notes.associate { it.id to MasterVaultCipher.unsealText(it.noteContent) }
            }
        }
    }

    fun clearUnlockedNoteIndex() {
        _notePlaintextCache.value = emptyMap()
    }

    fun createNote(title: String, content: String, folder: String = "Default") {
        scope.launch {
            try {
                val id = repository.saveNote(title, content, folder)
                _notePlaintextCache.value = _notePlaintextCache.value + (id to content)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Create note failed",
                    e.message ?: "Could not save private note.",
                    ErrorCategory.STORAGE
                ) { createNote(title, content, folder) }
            }
        }
    }

    fun updateNote(id: Long, title: String, content: String) {
        scope.launch {
            try {
                repository.updateNote(id, title, content)
                _notePlaintextCache.value = _notePlaintextCache.value + (id to content)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Save note failed",
                    e.message ?: "Could not update private note.",
                    ErrorCategory.STORAGE
                ) { updateNote(id, title, content) }
            }
        }
    }

    fun saveWalletEntry(
        id: Long = 0L,
        title: String,
        category: WalletCategory,
        usernameOrHint: String,
        payload: SecretWalletPayload,
        isFavorite: Boolean = false
    ) {
        if (isDecoyActive.value || title.isBlank()) return
        scope.launch {
            try {
                val sealed = SecretWalletEntry.createSealed(
                    id = id,
                    title = title,
                    category = category,
                    usernameOrHint = usernameOrHint,
                    payload = payload,
                    isFavorite = isFavorite
                )
                database.secretWalletDao().upsert(sealed)
                messenger.show(if (id == 0L) "Saved to Secret Wallet" else "Updated Secret Wallet entry")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Secret Wallet save failed",
                    e.message ?: "Could not encrypt and store '$title'.",
                    ErrorCategory.STORAGE
                ) { saveWalletEntry(id, title, category, usernameOrHint, payload, isFavorite) }
            }
        }
    }

    fun saveBatchTotpEntries(configs: List<com.example.security.TotpConfig>) {
        if (isDecoyActive.value || configs.isEmpty()) return
        scope.launch {
            try {
                var savedCount = 0
                configs.forEach { cfg ->
                    val entryTitle = cfg.issuer.ifBlank { cfg.accountLabel }.ifBlank { "2FA Account" }
                    val sealed = SecretWalletEntry.createSealed(
                        id = 0L,
                        title = entryTitle,
                        category = WalletCategory.LOGIN,
                        usernameOrHint = cfg.accountLabel,
                        payload = SecretWalletPayload(
                            websiteOrIssuer = cfg.issuer,
                            totpSecret = cfg.toOtpAuthUri()
                        ),
                        isFavorite = false
                    )
                    database.secretWalletDao().upsert(sealed)
                    savedCount++
                }
                messenger.show("Imported $savedCount 2FA authenticator account(s)")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "2FA batch import failed",
                    e.message ?: "Could not seal imported 2FA accounts.",
                    ErrorCategory.STORAGE
                ) { saveBatchTotpEntries(configs) }
            }
        }
    }

    fun rotateWalletPassword(entry: SecretWalletEntry, newSecret: String) {
        if (isDecoyActive.value || newSecret.isBlank()) return
        scope.launch {
            try {
                val currentPayload = entry.unsealPayload()
                val updated = SecretWalletEntry.createSealed(
                    id = entry.id,
                    title = entry.title,
                    category = WalletCategory.fromId(entry.category),
                    usernameOrHint = entry.usernameOrHint,
                    payload = currentPayload.copy(primarySecret = newSecret),
                    isFavorite = entry.isFavorite
                )
                database.secretWalletDao().upsert(updated)
                messenger.show("Rotated strong secret for '${entry.title}'")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError("Password rotation failed", e.message ?: "Could not update '${entry.title}'.", ErrorCategory.STORAGE, null)
            }
        }
    }

    fun toggleWalletFavorite(entry: SecretWalletEntry) {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                database.secretWalletDao().updateFavorite(entry.id, !entry.isFavorite)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Wallet update failed",
                    e.message ?: "Could not update favorite status.",
                    ErrorCategory.STORAGE
                ) { toggleWalletFavorite(entry) }
            }
        }
    }

    fun deleteWalletEntry(entry: SecretWalletEntry) {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                database.secretWalletDao().delete(entry)
                messenger.show("Removed '${entry.title}' from Secret Wallet")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Wallet delete failed",
                    e.message ?: "Could not remove '${entry.title}'.",
                    ErrorCategory.STORAGE
                ) { deleteWalletEntry(entry) }
            }
        }
    }

    fun upsertAlbumMetadata(
        folderName: String,
        iconKey: String,
        accentHex: Long,
        isPinned: Boolean,
        description: String = "",
        isHiddenInMainGallery: Boolean = false,
        coverMediaUri: String? = null
    ) {
        if (isDecoyActive.value || folderName.isBlank()) return
        scope.launch {
            try {
                val dirRepo = repository.directoryRepository
                if (dirRepo != null) {
                    dirRepo.updateAlbumDetails(
                        folderName = folderName.trim(),
                        iconKey = iconKey,
                        accentHex = accentHex,
                        isPinned = isPinned,
                        description = description,
                        isHiddenInMainGallery = isHiddenInMainGallery,
                        coverMediaUri = coverMediaUri
                    )
                } else {
                    database.albumDao().upsert(
                        VaultAlbumEntity(
                            folderName = folderName.trim(),
                            iconKey = iconKey,
                            accentHex = accentHex,
                            isPinned = isPinned,
                            description = description.trim(),
                            isHiddenInMainGallery = isHiddenInMainGallery,
                            coverMediaUri = coverMediaUri,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
                messenger.show("Updated album '${folderName.trim()}'")
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Album update failed",
                    e.message ?: "Could not save album preferences.",
                    ErrorCategory.STORAGE
                ) { upsertAlbumMetadata(folderName, iconKey, accentHex, isPinned, description, isHiddenInMainGallery, coverMediaUri) }
            }
        }
    }

    fun renameAlbum(oldFolderPath: String, newLeafName: String, onRenamed: (String) -> Unit = {}) {
        if (isDecoyActive.value || oldFolderPath.isBlank() || newLeafName.isBlank()) return
        scope.launch {
            try {
                val renamedPath = repository.directoryRepository?.renameAlbum(oldFolderPath, newLeafName)
                if (renamedPath != null) {
                    messenger.show("Renamed album to '$renamedPath'")
                    onRenamed(renamedPath)
                } else {
                    messenger.show("Could not rename album (system or duplicate name)")
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Rename album failed",
                    e.message ?: "Could not rename album.",
                    ErrorCategory.STORAGE
                ) { renameAlbum(oldFolderPath, newLeafName, onRenamed) }
            }
        }
    }

    fun deleteAlbum(folderPath: String, onDeleted: () -> Unit = {}) {
        if (isDecoyActive.value || folderPath.isBlank()) return
        scope.launch {
            try {
                val ok = repository.directoryRepository?.deleteAlbum(folderPath, moveItemsToDefault = true) ?: false
                if (ok) {
                    messenger.show("Removed album '$folderPath' (items moved to Default)")
                    onDeleted()
                } else {
                    messenger.show("System album cannot be deleted")
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Delete album failed",
                    e.message ?: "Could not delete album.",
                    ErrorCategory.STORAGE
                ) { deleteAlbum(folderPath, onDeleted) }
            }
        }
    }

    fun toggleAlbumPin(folderName: String) {
        if (isDecoyActive.value || folderName.isBlank()) return
        scope.launch {
            try {
                val existing = database.albumDao().getAlbum(folderName)
                val nextPin = !(existing?.isPinned ?: false)
                if (existing != null) {
                    database.albumDao().setPinned(folderName, nextPin)
                } else {
                    database.albumDao().upsert(VaultAlbumEntity(folderName = folderName, isPinned = nextPin))
                }
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                reportError(
                    "Album pin failed",
                    e.message ?: "Could not update pinned state.",
                    ErrorCategory.STORAGE
                ) { toggleAlbumPin(folderName) }
            }
        }
    }

    fun saveCameraPhoto(bitmap: Bitmap, isScanEnhancement: Boolean, onSaved: (Long) -> Unit = {}) {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                val prefix = if (isScanEnhancement) "ScanPage" else "PrivateShot"
                val fileName = "${prefix}_${System.currentTimeMillis() % 100000}.jpg"
                val id = repository.saveCapturedBitmap(
                    bitmap = bitmap,
                    fileName = fileName,
                    folderName = if (isScanEnhancement) "Scans" else "Camera",
                    tagsCsv = if (isScanEnhancement) "scan" else "camera"
                )
                messenger.show("Captured securely into vault")
                onSaved(id)
            } catch (e: Exception) {
                reportError(
                    "Camera save failed",
                    e.message ?: "Could not store captured photo.",
                    ErrorCategory.CAMERA
                ) { saveCameraPhoto(bitmap, isScanEnhancement, onSaved) }
            }
        }
    }

    fun saveDocumentScanPdf(pages: List<Bitmap>, title: String, onSaved: (Long) -> Unit = {}) {
        if (isDecoyActive.value || pages.isEmpty()) return
        scope.launch {
            try {
                val id = repository.saveScannedPdf(pages, title)
                messenger.show("Saved ${pages.size}-page scan PDF to Docs")
                onSaved(id)
            } catch (e: Exception) {
                reportError(
                    "PDF scan export failed",
                    e.message ?: "Could not render PDF pages.",
                    ErrorCategory.CAMERA
                ) { saveDocumentScanPdf(pages, title, onSaved) }
            }
        }
    }

    fun saveBrowserDownloadToVault(fileName: String, mimeType: String, bytes: ByteArray) {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                repository.saveInternalVaultBytes(
                    fileName = fileName,
                    mimeType = mimeType,
                    bytes = bytes,
                    folderName = "Browser",
                    originDir = "Private Browser",
                    tagsCsv = "browser"
                )
                messenger.show("Saved '$fileName' straight into private vault")
            } catch (e: Exception) {
                reportError(
                    "Browser download failed",
                    e.message ?: "Could not store '$fileName'.",
                    ErrorCategory.BROWSER
                ) { saveBrowserDownloadToVault(fileName, mimeType, bytes) }
            }
        }
    }

    fun toggleBrowserBookmark(title: String, url: String, currentBookmarks: List<BrowserBookmarkEntity>) {
        if (isDecoyActive.value || url.isBlank()) return
        scope.launch {
            try {
                val existing = currentBookmarks.find { it.url == url }
                if (existing != null) {
                    database.browserBookmarkDao().deleteByUrl(url)
                    messenger.show("Removed bookmark")
                } else {
                    database.browserBookmarkDao().insert(
                        BrowserBookmarkEntity(
                            title = title.ifBlank { url }.take(64),
                            url = url
                        )
                    )
                    messenger.show("Bookmarked page")
                }
            } catch (e: Exception) {
                reportError(
                    "Bookmark update failed",
                    e.message ?: "Could not update bookmarks.",
                    ErrorCategory.BROWSER
                ) { toggleBrowserBookmark(title, url, currentBookmarks) }
            }
        }
    }

    fun deleteBrowserBookmark(bookmark: BrowserBookmarkEntity) {
        if (isDecoyActive.value) return
        scope.launch {
            try {
                database.browserBookmarkDao().delete(bookmark)
            } catch (e: Exception) {
                reportError(
                    "Remove bookmark failed",
                    e.message ?: "Could not delete bookmark.",
                    ErrorCategory.BROWSER
                ) { deleteBrowserBookmark(bookmark) }
            }
        }
    }
}
