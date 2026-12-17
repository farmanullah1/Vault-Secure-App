# FAR Gallery <-> Vault-Secure-App Integration Audit (Vault-Secure-App side)

**Repository:** `SIM Service` (`Vault-Secure-App`)
**Package ID:** `com.aistudio.simvault.pzxyvw`
**Companion Package ID:** `com.aistudio.fargallery.mnpxqv` (`<queries>` declared in `AndroidManifest.xml`)
**Namespace:** `com.example`
**Room DB:** v20 (`sim_vault_database.db`), `exportSchema = false`
**Protocol Version:** `1` (`com.aistudio.fargallery.PROTOCOL_VERSION = 1` in `AndroidManifest.xml`)

---

## 1. Current State — Verified Architecture & Hardening Status

### 1.1 Protocol Contract (`integration/FarGalleryIntegrationContract.kt`)
- Defines all canonical v1 contract constants shared with Far-Gallery (`com.aistudio.fargallery.mnpxqv`):
  - Extras: `EXTRA_PROTOCOL_VERSION`, `EXTRA_TRANSFER_ID`, `EXTRA_SOURCE_APP`, `EXTRA_DESTINATION_FOLDER` (`"Far-Gallery"`), `EXTRA_IMPORT_MODE` (`"MOVE_TO_VAULT"`), `EXTRA_SOURCE_ACTION` (`"DELETE_AFTER_VERIFIED_IMPORT"`), `EXTRA_ITEM_IDS`.
  - Result envelope keys: `RESULT_TRANSFER_ID`, `RESULT_PROTOCOL_VERSION`, `RESULT_ITEM_RESULTS`, `RESULT_ITEM_ID`, `RESULT_ITEM_STATUS`, `RESULT_ITEM_SHA256`, `RESULT_ITEM_SIZE_BYTES`, `RESULT_ITEM_ERROR_CODE`.
  - Item statuses: `VERIFIED`, `DUPLICATE_REUSED`, `AUTH_REQUIRED`, `DECOY_BLOCKED`, `INVALID_URI`, `READ_FAILED`, `ENCRYPTION_FAILED`, `VERIFY_FAILED`, `DATABASE_FAILED`, `UNSUPPORTED`, `RETRY_REQUIRED`.
- **`parseIncomingIntent(intent)`** enforces fail-closed validation on untrusted incoming intents:
  - Rejects unknown or non-`1` protocol versions (`ERROR_UNSUPPORTED_PROTOCOL_VERSION`).
  - Rejects unexpected `EXTRA_SOURCE_APP` (`ERROR_UNEXPECTED_SOURCE_APP`).
  - Rejects any destination other than `"Far-Gallery"` (`ERROR_INVALID_DESTINATION`), invalid import modes (`ERROR_INVALID_IMPORT_MODE`), invalid source actions (`ERROR_INVALID_SOURCE_ACTION`), and empty URI payloads (`ERROR_EMPTY_TRANSFER`).
  - Maps caller-supplied `EXTRA_ITEM_IDS` cleanly onto each URI (falling back to `item_$idx` only when omitted).

### 1.2 Activity Entry & Result Return (`MainActivity.kt` & `AppNavigation.kt`)
- `MainActivity.processLaunchIntent()` invokes `FarGalleryIntegrationContract.parseIncomingIntent(launchIntent)`:
  - Protocol intents delegate to `viewModel.queueFarGalleryProtocolTransfer(parsed)` so configuration changes never drop pending transfer metadata or `transferId` inside `VaultMediaLibraryDelegate`.
  - Plain Android shares (`ACTION_SEND` / `ACTION_SEND_MULTIPLE` without protocol extras) route to `VaultShareImportSheet`.
- `MainActivity.onCreate()` collects `viewModel.farGalleryTransferOutcome`, builds per-item `Bundle` extras (`RESULT_ITEM_ID`, `RESULT_ITEM_STATUS`, `RESULT_ITEM_SHA256`, `RESULT_ITEM_SIZE_BYTES`, `RESULT_ITEM_ERROR_CODE`), calls `setResult(outcome.resultCode, resultIntent)`, and finishes cleanly.
- Inside `AppNavigation.kt`:
  - **Decoy lock isolation:** If unlocked with Decoy PIN while a Far-Gallery transfer is queued, `viewModel.rejectFarGalleryTransfer(isDecoy = true)` immediately returns `STATUS_DECOY_BLOCKED` (`ERROR_DECOY_SESSION`) with zero vault leakage.
  - **Real unlock flow:** Displays `FarGalleryTransferSheet` (`ui/components/FarGalleryTransferSheet.kt`) showing item count, protocol v1 badge, `/Far-Gallery` destination, transfer ID, and a RAM-only JPEG EXIF scrub toggle, transitioning smoothly into a live `LinearProgressIndicator` (`currentIndex/totalCount`, filename, stage label) while encrypting & verifying before invoking `setResult()`.

### 1.3 Zero-Temp-File Encrypted Pipeline (`VaultMediaLibraryDelegate.kt`, `ExifSanitizer.kt`, `FarGallerySyncRepository.kt`)
- `commitFarGalleryTransfer()` / `importSingleFarGalleryUri()`:
  - **Scheme check:** Rejects non-`content://` URIs (`STATUS_INVALID_URI`, `ERROR_NON_CONTENT_URI`).
  - **Idempotency:** Checks `farGalleryDao.getSyncItemByTransferAndKey(transferId, "fg_tx://$transferId/$itemId")` to return `STATUS_DUPLICATE_REUSED` with existing SHA-256 and byte count on replayed intents.
  - **Pure in-memory JPEG EXIF scrubbing:** Both `VaultMediaLibraryDelegate` (for protocol + share imports) and `FarGallerySyncRepository` (for SAF folder sync) call `ExifSanitizer.sanitizeJpegBytesInMemory(rawBytes)` for JPEGs within the 32 MB RAM guard, stripping `APP1` (EXIF/GPS/XMP), `APP13` (IPTC), and `COM` markers while preserving non-default EXIF orientation in a zero-PII 36-byte TIFF header and creating **zero** temporary plaintext cache files. Larger/non-JPEG assets stream single-pass through `DigestInputStream` + `MasterVaultCipher.encryptStream(...)`.
  - **Header & SHA-256 read-back verification:** Reads `MasterVaultCipher.readHeader(blobFile)` and decrypts 64 KB chunks via `MasterVaultCipher.readSlice(...)` in memory to verify full SHA-256 parity (`STATUS_VERIFY_FAILED` on mismatch).
  - **Clean deduplication:** When `mediaDao.findActiveBySha256(shaHex)` matches an existing vault asset, deletes the newly written `.vblob` immediately (preventing orphan storage leaks), links to `/Far-Gallery`, logs `STATE_SKIPPED_DUPLICATE`, and returns `STATUS_DUPLICATE_REUSED`.
  - **Failure granularity & audit:** Separates `STATUS_READ_FAILED`, `STATUS_ENCRYPTION_FAILED`, `STATUS_VERIFY_FAILED`, and `STATUS_DATABASE_FAILED`, and logs each batch to `TransferHistoryEntity` (`TYPE_FAR_SYNC`).

### 1.4 Room Schema v20 & Legacy Unification (`VaultDatabase.kt`)
- **`FarGallerySyncItemEntity` (`far_gallery_sync_items`):** Added `transferId: String = ""` column and `Index(value = ["transferId"])` with `FarGalleryDao.getSyncItemByTransferAndKey(transferId, remoteKey)`.
- **`MIGRATION_19_20`:**
  - Adds `transferId` column and index on `far_gallery_sync_items`.
  - Unifies legacy space-named `/Far Gallery` directory trees, `vault_media.folderName` / `originalDirectory`, `vault_albums`, `media_album_refs`, and `far_gallery_connections` into canonical hyphenated **`Far-Gallery` / `/Far-Gallery`**.
- **Runtime fallbacks:** `VaultDirectoryRepository`, `VaultFilterAndSearchDelegate`, `FileFormatHelper`, `FileManagerHomeAndComponents`, `VaultShareImportSheet`, and `VaultBackupDelegate` normalize legacy `"Far Gallery"` inputs into canonical `"Far-Gallery"`.

---

## 2. Gap Resolution Matrix

| Previous Audit Gap | Resolution Status | Verification |
|---|---|---|
| No protocol version constants | ✅ Resolved (`FarGalleryIntegrationContract.kt`) | Unit-tested in `FarGalleryIntegrationHardeningTest` |
| No protocol validation on incoming share | ✅ Resolved (fail-closed `parseIncomingIntent`) | Unit-tested for version, source, dest, mode, empty URIs |
| No result envelope return | ✅ Resolved (`FarGalleryTransferOutcome` -> `MainActivity.returnFarGalleryResults`) | Verified `EXTRA_ITEM_IDS`, SHA-256, byte count, error codes |
| `Far Gallery` (space) vs `Far-Gallery` (hyphen) | ✅ Resolved (`MIGRATION_19_20` + canonical constants) | Robolectric SQLite v19->v20 migration test passing |
| Plaintext temp file in EXIF path (`fg_exif_` / `share_exif_`) | ✅ Resolved (`ExifSanitizer.sanitizeJpegBytesInMemory`) | Asserted zero `cacheDir` temp files during JPEG EXIF strip |
| No SHA-256 read-back verification before commit | ✅ Resolved (`MasterVaultCipher.readSlice` full digest verify) | Verified SHA-256 parity in end-to-end transfer test |
| No idempotency by transfer ID + orphan duplicate blobs | ✅ Resolved (`transferId` + immediate `blobFile.delete()`) | Tested replay idempotency & zero extra `.vblob` files |
| Missing decoy isolation on incoming protocol intent | ✅ Resolved (`AppNavigation` + `rejectFarGalleryTransfer(true)`) | Tested `STATUS_DECOY_BLOCKED` with empty DB post-attempt |
| No confirmation / live encryption progress UI | ✅ Resolved (`FarGalleryTransferSheet.kt`) | Interactive cancel (`RESULT_CANCELED`) + progress indicator |

---

## 3. Automated Test Verification

- **`FarGalleryIntegrationHardeningTest.kt`** (`@Config(sdk = [36])`, Robolectric):
  1. `contractParser_acceptsValidV1AndFailsClosedOnInvalidProtocolInputs`
  2. `inMemoryExifScrubber_stripsSensitiveMetadataPreservesOrientationAndCreatesZeroTempFiles`
  3. `migration19To20_addsTransferIdAndUnifiesLegacyFarGalleryIntoHyphenatedDestination`
  4. `protocolTransfer_endToEndVerifyDeduplicateCancelAndDecoyBlock`
- Full unit + Robolectric suite: **`./gradlew :app:testDebugUnitTest`** — **56 suites, 228 tests passing, 0 failures, 0 errors**.
