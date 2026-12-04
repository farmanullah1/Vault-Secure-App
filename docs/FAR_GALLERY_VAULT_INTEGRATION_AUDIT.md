# FAR Gallery <-> Vault-Secure-App Integration Audit (Vault-Secure-App side)

**Repository:** `D:\Ai Studio\Vault-Secure-App`
**Package ID:** `com.aistudio.simvault.pzxyvw`
**Namespace:** `com.example`
**Room DB:** v19 (`sim_vault_database.db`), `exportSchema = false`

---

## 1. Current State — What Exists (Verified from Source)

### 1.1 Package & Manifest (`AndroidManifest.xml`)
- Package: `com.aistudio.simvault.pzxyvw`
- `INTERNET` permission declared (for Private Browser WebView) — integration must not add network usage
- `ACTION_SEND` / `ACTION_SEND_MULTIPLE` intent filters registered on `MainActivity` for `image/*`, `video/*`, `audio/*`, `application/pdf`, `text/plain`
- 4 activity-alias disguises (SIM Service default, Calculator, Notes, Weather, Clock)
- No `<queries>` element for Vault's own package (not needed — Vault is the receiver)

### 1.2 Incoming Share Path (`MainActivity.kt:95-139`)
- `processLaunchIntent()` handles `ACTION_SEND` and `ACTION_SEND_MULTIPLE`
- Extracts `EXTRA_STREAM` URI(s), `EXTRA_TEXT`, `EXTRA_SUBJECT`, MIME type
- Calls `viewModel.queueIncomingShare(uris, sharedText, sharedSubject, mimeType)`
- `launchIntent.action = null` after queueing (prevents re-processing)
- **No protocol validation** — no version check, no source app marker, no `content://` scheme validation

### 1.3 Pending Share State (`VaultMediaLibraryDelegate.kt:31-105`)
- `PendingShareImport` data class: `uris: List<Uri>`, `sharedText`, `sharedSubject`, `mimeType`
- `queueIncomingShare()` stores to `_pendingShareImport`
- `commitPendingShare(folderName, stripExifPhotos, ...)` — imports after user confirms via `VaultShareImportSheet`
- Already detects `isFarGalleryTarget` when `folderName == "Far Gallery"` (note: space, not hyphen)
- Creates `FarGalleryConnectionEntity` with `METHOD_ANDROID_SHARE` if none exists
- Creates `FarGallerySyncItemEntity` with `remoteKey = "share://$mediaId/..."`
- Uses `contentSha256` for dedup via `computeUriSha256()`

### 1.4 Import Sheet UI (`VaultShareImportSheet.kt`)
- Bottom sheet shown after authentication
- Folder chips: "Shared", "Far Gallery", "Default" + available folders
- `stripExifPhotos` toggle
- Confirm button: `onConfirm(folderName, stripExifPhotos)` -> `commitPendingShare()`
- Cancel button: `onDismiss` -> `dismissPendingShare()`

### 1.5 Encrypted Import Pipeline (`FarGallerySyncRepository.kt` + `MasterVaultCipher.kt`)
- `ensureFarGalleryDestinations()` — creates `/Far Gallery` virtual directory (`KIND_FAR_GALLERY`) + `Far Gallery` album
- `importSingleDocumentCopyAndEncrypt()`:
  - Opens source URI via `contentResolver.openInputStream()`
  - **ISSUE:** For JPEG EXIF sanitization, writes plaintext to `File.createTempFile("fg_exif_", ".jpg", context.cacheDir)` — violates "no plaintext temp files" rule
  - Calls `MasterVaultCipher.encryptStream(inp, blobFile, size)` — writes chunked AES-256-GCM vblob
  - Validates header: `header.plaintextLength == writtenPlain`
  - Returns `VaultMediaItem` or `null` on failure
- `MasterVaultCipher.encryptStream()` — chunked 64 KB AES-256-GCM frames with header `VBLB`
- `MasterVaultCipher.readHeader()` / `readSlice()` / `decryptToBytes()` — read-back verification available
- Dedup: `mediaDao.findActiveBySha256(shaHex)` checks existing content

### 1.6 Room Schema (VaultDatabase.kt)
- v19, migration chain 9→10→...→18→19
- Migration 16→17 creates `far_gallery_connections`, `far_gallery_sync_items`, `transfer_history`
- Migration 17→18 adds `autoImportAudio`, `autoImportDocuments`, `preserveMetadata`, `requireAuthBeforeProcessing`, `notifyOnSyncResult`
- Migration 18→19 adds `error_logs`
- `FarGalleryConnectionEntity`: id, displayName, connectionMethod, treeUri, status, autoImportPhotos/Videos/Audio/Documents, skipDuplicates, preserveFilenames, manualOnly, syncOnWifiOnly, syncWhileChargingOnly, stripExifOnImport, lastSyncAt, lastSyncedCount, lastError, createdAt, updatedAt, requireAuthBeforeProcessing, notifyOnSyncResult
- `FarGallerySyncItemEntity`: id, connectionId, remoteKey, fileName, fileSizeBytes, sourceLastModified, contentSha256, localMediaId, syncState, errorMessage, syncedAt
- `VaultMediaItem`: uriString (unique), originalPathOrUri, fileName, mimeType, mediaType, fileSizeBytes, folderName, directoryId, sourceId, contentSha256, isEncryptedInternal, tagsCsv
- `VaultDirectoryEntity`: id, parentId, name, fullPath, virtualKind (KIND_FAR_GALLERY = "FAR_GALLERY"), isSystemVirtual
- `VaultAlbumEntity`: folderName (PK), iconKey, accentHex, isPinned, description
- `VaultMediaAlbumCrossRef`: mediaId + albumFolderName (composite PK)
- `OperationJournalEntity`: operationId, operationType, sourceUri, destinationUri, fileSizeBytes, stage, bytesTransferred, sanitizedError

### 1.7 Far-Gallery Sync Delegate (`VaultFarGalleryDelegate.kt`)
- `syncRepository` (FarGallerySyncRepository), `primaryConnection` StateFlow (null in decoy), `syncItems` StateFlow
- `connectSafFolder()`, `enableShareFallback()`, `syncNow()`, `togglePause()`, `disconnect()`, `updatePreferences()`
- All methods return early if `isDecoyActive.value` — decoy isolation already enforced
- `onVaultUnlockedAutoSync()` — auto-syncs SAF folder connections on unlock

### 1.8 Existing Gaps for Integration
| Gap | Detail |
|-----|--------|
| No protocol version constants | No `com.aistudio.fargallery.extra.*` keys defined |
| No protocol validation on incoming share | `MainActivity` accepts any `ACTION_SEND` without version/source checks |
| No result envelope return | Incoming share is fire-and-forget; no per-item status returned to caller |
| No `Far-Gallery` (hyphen) directory | Existing uses `Far Gallery` (space) — needs rename/merge |
| Plaintext temp file in EXIF path | `FarGallerySyncRepository` writes sanitized JPEG to cacheDir |
| No read-back verification before commit | Header check only; no full SHA-256 read-back of encrypted blob |
| No idempotency by transfer ID | No `TRANSFER_ID` tracking for duplicate intent protection |
| `exportSchema = false` | No exported schema JSON to update for migrations |

---

## 2. Reusable APIs (No Parallel Engines Needed)

| API | File | Reuse Purpose |
|-----|------|---------------|
| `MasterVaultCipher.encryptStream()` | `security/MasterVaultCipher.kt` | Encrypt incoming media stream to vblob |
| `MasterVaultCipher.readHeader()` / `readSlice()` / `decryptToBytes()` | `security/MasterVaultCipher.kt` | Read-back verification of committed blob |
| `VaultRepository.saveInternalVaultBytes()` | `data/repository/VaultRepository.kt` | Save encrypted bytes + commit VaultMediaItem |
| `VaultRepository.syncNewItemDirectoryAndAlbum()` | `data/repository/VaultRepository.kt` | Link item to directory + album |
| `VaultRepository.encryptedStorage.importUriToEncryptedBlob()` | `data/repository/EncryptedVaultStorageDelegate` | Import URI to encrypted blob |
| `FarGallerySyncRepository.ensureFarGalleryDestinations()` | `data/fargallery/FarGallerySyncRepository.kt` | Create `/Far Gallery` dir + album |
| `FarGallerySyncRepository.recordShareImportForFarGallery()` | `data/fargallery/FarGallerySyncRepository.kt` | Record sync item for Far Gallery connection |
| `OperationJournalDao.insert()` / `updateStage()` | `data/dao/OperationJournalDao.kt` | Crash-safe import journaling |
| `MediaDao.findActiveBySha256()` | `data/dao/MediaDao.kt` | Exact-content deduplication |
| `AlbumDao.getAlbum()` / `upsert()` | `data/dao/AlbumDao.kt` | Far-Gallery album management |
| `DirectoryDao.getByVirtualKind()` / `upsert()` | `data/dao/DirectoryDao.kt` | Far-Gallery directory management |
| `FarGalleryDao.upsertConnection()` / `upsertSyncItem()` | `data/dao/FarGalleryDao.kt` | Connection + sync item persistence |

---

## 3. Schema Changes Needed

**No new tables required.** Existing `far_gallery_connections`, `far_gallery_sync_items`, `transfer_history`, `operation_journal`, `vault_media`, `vault_directories`, `vault_albums`, `media_album_refs` cover all needs.

**Potential additions (verify if needed):**
- `FarGallerySyncItemEntity` may need a `transferId` field for idempotency by transfer ID (currently uses `remoteKey`)
- No new migration if `transferId` can be stored in existing fields (e.g., repurpose `remoteKey` or add column via migration)

**Migration path:** If adding `transferId` column to `far_gallery_sync_items`, need migration 19→20 with forward-only ALTER TABLE, schema export update, and migration test.

---

## 4. Risks

1. **Plaintext temp file** — `FarGallerySyncRepository.importSingleDocumentCopyAndEncrypt()` line 463 writes sanitized JPEG to `context.cacheDir`. Must be eliminated for the Far-Gallery import path (stream directly into `MasterVaultCipher.encryptStream()` without temp plaintext).

2. **Folder name mismatch** — Plan requires exact destination `Far-Gallery` (hyphen). Existing code uses `Far Gallery` (space) in `FAR_GALLERY_FOLDER`, `FAR_GALLERY_VIRTUAL_PATH`, album name, and folderName. Need one-time rename/merge strategy.

3. **No protocol versioning** — Incoming share accepts any sender. Must add `PROTOCOL_VERSION` validation and source app marker check.

4. **No result return** — Vault must return per-item result bundle to Far-Gallery via `setResult()` + result extras.

5. **Decoy isolation** — `VaultFarGalleryDelegate` already guards on `isDecoyActive`, but the share receiver path in `MainActivity`/`VaultMediaLibraryDelegate` must also enforce decoy rejection.

---

## 5. Implementation Sequence (Vault side)

1. Add protocol contract constants (`com.aistudio.fargallery.extra.*`) 
2. Add protocol version metadata to `AndroidManifest.xml` (`<meta-data android:name="com.aistudio.fargallery.PROTOCOL_VERSION" android:value="1" />`)
3. Add `<queries>` for Far-Gallery package if needed for discovery
4. Extend `MainActivity.processLaunchIntent()` to validate protocol version + source app marker before queueing
5. Add result envelope construction (`Activity.RESULT_OK` with per-item `Bundle` results)
6. Remove plaintext temp file from EXIF sanitization path in Far-Gallery import
7. Add full SHA-256 read-back verification before committing `VaultMediaItem`
8. Ensure `/Far-Gallery` (hyphen) directory + album exist; merge/rename from `/Far Gallery` (space)
9. Add idempotency by `TRANSFER_ID`
10. Add tests

---
