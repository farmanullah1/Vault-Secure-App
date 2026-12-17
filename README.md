# SIM Service — Private Encrypted Vault

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-36-green.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)

**SIM Service** is an offline-first, privacy-focused native Android encrypted vault built with Kotlin, Jetpack Compose, Material 3, Room (`v20`), CameraX, and Media3 ExoPlayer. It combines utility-app disguises with AES-256-GCM chunked internal storage (`vblob://`), a Private File Manager with built-in ZIP/Text/PDF/APK support, Far-Gallery protocol v1 + SAF + Android Share synchronization, an offline Obsidian Aurora glass UI with English + Urdu RTL localization, a zero-disk-trace Private Browser, a Secret Wallet with TOTP 2FA, offline Error Log diagnostics, and encrypted local backup archives.

---

## Architecture & Security Overview

### 1. Dual Storage Model
- **Internal Encrypted Vault (`vblob://`) — Default**: Media, PDFs, archives, documents, voice notes, and private notes are encrypted with chunked 64 KB AES-256-GCM frames backed by `AndroidKeyStore` (`MasterVaultCipher`).
  - Media3 (`VaultMediaDataSource`) and Coil (`VaultBlobCoilFetcher`) stream decrypted slices directly in memory with **zero temporary plaintext files** written to flash.
  - Thumbnail caches under `cacheDir/vault_thumbs/*.vthumb` are encrypted with AES-256-GCM.
- **SAF Linked Folder Mode (Optional)**: Reads user-selected external folders via Storage Access Framework (`DocumentFile` / `.nomedia`) using a verified copy-verify-delete protocol tracked in Room `operation_journal`.

### 2. Disguise Covers & Camouflage Launcher Aliases
Five selectable launcher disguises switch both the initial cover UI and enabled `<activity-alias>` entries without disabling `.MainActivity`:
- **SIM Service** (`.AliasSimService`): Carrier diagnostics cover (Jazz / Zong rows, helpline `ACTION_DIAL`, STK check).
- **Calculator** (`.AliasCalculator`): Working basic & scientific calculator with secret `=` PIN trigger.
- **Notes** (`.AliasNotes`): Realistic local utility notes cover with long-press unlock trigger.
- **Weather** (`.AliasWeather`): Local city weather dashboard cover with long-press unlock trigger.
- **Clock** (`.AliasClock`): Alarm/timer/stopwatch utility cover with 4-tap unlock trigger.

### 3. Authentication, Decoy & Anti-Tamper
- **PBKDF2-HMAC-SHA256** master PIN & separate **Decoy PIN** (isolates active media, wallet, browser bookmarks, directories, Far-Gallery sync, and albums when unlocked via Decoy PIN).
- **BiometricPrompt** (Class-3 `CryptoObject` / fingerprint / face), shuffled keypad option, exponential failed-attempt lockouts tracked via monotonic `SystemClock.elapsedRealtime()`.
- **Privacy Shield**: `FLAG_SECURE`, recents privacy curtain, Quick Settings lock tile (`VaultLockTileService`), flip-to-lock, shake-to-lock, screen-off lock, optional inactivity auto-wipe, and optional opt-in front-camera intruder logging.

### 4. Core Suites & Unlocked Vault Shell
Unlocked navigation organizes the vault into 5 primary bottom tabs (**Home**, **Gallery**, **Files**, **Albums**, **Settings**) on compact phones (with adaptive `NavigationRail` on tablets/foldables adding direct **Audio**, **Docs**, and **Wallet** slots):
- **Home Cockpit**: Glassmorphic metrics, storage health pill, quick import/scan/camera actions, backup reminder alerts, and Far-Gallery sync status.
- **Encrypted Gallery & Viewers**:
  - **Photos & Photo Studio**: `HorizontalPager`, pinch/double-tap zoom, EXIF inspection & GPS scrubbing, slideshow, crop/rotate/tune, blur/pixelate/mosaic redaction markup, and encrypted save-as-copy or replace.
  - **Videos**: Media3 hardware playback, adaptive gesture scrubbing, brightness/volume HUD, audio/subtitle track selectors, chapter/timestamp bookmarks, clip trimming, and PiP.
  - **Audio**: Vinyl disc player UI, waveform visualizer, 5-band EQ, persistent mini-player bar across vault screens, queue management, and headphone disconnect auto-pause/mute.
- **Private File Manager (`Files` tab)**:
  - Nested virtual directory tree (`vault_directories`), breadcrumbs, back/forward navigation, pinned/favorite folders, hidden folder masking, batch multi-select transfer engine (with overwrite/skip/rename conflict resolution & cancelable transfer progress), and category shortcuts (`Docs`, `Images`, `Videos`, `Audio`, `Archives`, `APKs`, `Large Files`, `Recently Deleted`, `Far-Gallery`).
  - **Built-in Inspectors & Editors**: ZIP archive browser/extractor/creator (with traversal-safe extraction & ZIP-slip protection), encrypted text/code editor (`TXT`, `MD`, `JSON`, `CSV`, `XML`, `LOG`), `PdfRenderer` PDF viewer with page memory & per-page bookmarks/notes, APK package metadata inspector, and safe `EphemeralShareBridge` Open-With handoff.
  - **Storage Analyzer**: Real byte-level breakdown across categories + top largest files and cleanup shortcuts.
- **Far-Gallery Integration**:
  - Offline sync via **Protocol v1** (`FarGalleryIntegrationContract` + `setResult`), **SAF Folder Sync** (persistent `OpenDocumentTree` + `JobScheduler` / unlock auto-sync), and **Android Share Import** (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`).
  - RAM-only JPEG EXIF sanitization with SHA-256 deduplication (`far_gallery_connections`, `far_gallery_sync_items`) preserving original external files unless verified protocol cleanup applies.
- **Private Camera & Document Scanner**: CameraX photo capture, multi-page scan enhancement -> encrypted PDF, and `otpauth://` QR scanning.
- **Secret Wallet**: AES-256-GCM sealed logins, cards, IDs, API keys, secure password generator, built-in RFC 6238 TOTP generator, and auto-clearing clipboard.
- **Private Browser**: In-memory incognito `WebView` with HTTPS-only upgrades, tracker/ad-blocking counters, optional tab preservation or wipe-on-lock, bookmark vault, and direct encrypted download into `vblob://`.
- **12-Category Settings & Bilingual RTL Localization**:
  - Unified glassmorphic Settings across **Security**, **Gallery**, **File Manager**, **Far-Gallery Integration**, **Storage**, **Backup**, **Appearance**, **Playback**, **Browser**, **Privacy**, **Language**, and **About**.
  - Live switching between **English (LTR)** and **Urdu (`values-ur`, full RTL layout mirroring)** without losing vault unlock state.
- **Extended Encrypted Backups (`VBK2` & `VBK3 .vaultpack`)**:
  - Exports/restores media records, settings, playback positions, Secret Wallet entries, browser bookmarks, virtual directory trees (`vault_directories`), album metadata & cross-references (`media_album_refs`), sanitized Far-Gallery sync metadata, and PDF page notes/bookmarks.
  - Supports passphrase verification and non-destructive dry-run inspection (`BackupDryRunVerifier`).

---

## Permissions Summary

Declared in `app/src/main/AndroidManifest.xml` (no `READ_PHONE_STATE`, no `MANAGE_EXTERNAL_STORAGE`, no broad `READ_MEDIA_*` permissions, `android:allowBackup="false"`):
- `INTERNET`: Scoped strictly for the built-in Private Browser `WebView` when opened by the user.
- `USE_BIOMETRIC`, `WAKE_LOCK`, `VIBRATE`, `POST_NOTIFICATIONS` (runtime on Android 13+): Biometrics, playback wake lock, haptics, and local backup reminders.
- `CAMERA`, `RECORD_AUDIO` (runtime opt-in): Private Camera/Scanner, optional intruder capture, and voice notes.

---

## Build & Test Commands

```bash
# Run JVM & Robolectric unit tests
./gradlew :app:testDebugUnitTest

# Assemble debug APK
./gradlew assembleDebug
```
