# SIM Service — Private Encrypted Vault

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-36-green.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)

**SIM Service** is a privacy-focused native Android personal vault built with Kotlin, Jetpack Compose, Material 3, Room, CameraX, and Media3 ExoPlayer. It combines utility-app disguises with AES-256-GCM encrypted internal storage (`vblob://`), scoped-storage SAF support, a zero-disk-trace Private Browser, a Secret Wallet with TOTP 2FA, and encrypted local backup archives.

---

## Architecture & Security Overview

### 1. Dual Storage Model
- **Internal Encrypted Vault (`vblob://`) — Default**: Media, PDFs, documents, voice notes, and private notes are encrypted with chunked 64 KB AES-256-GCM frames backed by `AndroidKeyStore` (`MasterVaultCipher`).
  - Media3 (`VaultMediaDataSource`) and Coil (`VaultBlobCoilFetcher`) stream decrypted slices directly in memory with **zero temporary plaintext files** written to flash.
  - Thumbnail caches under `cacheDir/vault_thumbs/*.vthumb` are encrypted with AES-256-GCM.
- **SAF Linked Folder Mode (Optional)**: Reads user-selected external folders via Storage Access Framework (`DocumentFile` / `.nomedia`) using a verified copy-verify-delete protocol tracked in Room `operation_journal`.

### 2. Disguise Covers & Camouflage Launcher Aliases
Five selectable launcher disguises switch both the initial cover UI and enabled `<activity-alias>` entries without disabling `.MainActivity`:
- **SIM Service** (`.AliasSimService`): Carrier diagnostics cover (Jazz / Zong rows, helpline `ACTION_DIAL`, STK check).
- **Calculator** (`.AliasCalculator`): Working basic & scientific calculator with secret `=` PIN trigger.
- **Notes** (`.AliasNotes`): Realistic local utility notes cover with long-press unlock trigger.
- **Weather** (`.AliasWeather`): Local city weather dashboard cover with secret unlock trigger.
- **Clock** (`.AliasClock`): Alarm/timer/stopwatch utility cover with 4-tap unlock trigger.

### 3. Authentication, Decoy & Anti-Tamper
- **PBKDF2-HMAC-SHA256** master PIN & separate **Decoy PIN** (isolates active media, wallet, browser bookmarks, and albums when unlocked via Decoy PIN).
- **BiometricPrompt** (fingerprint/face), shuffled keypad option, exponential failed-attempt lockouts tracked via monotonic `SystemClock.elapsedRealtime()`.
- **Privacy Shield**: `FLAG_SECURE`, recents privacy curtain, Quick Settings lock tile (`VaultLockTileService`), flip-to-lock, shake-to-lock, screen-off lock, optional inactivity auto-wipe, and optional headless front-camera intruder logging.

### 4. Core Suites
- **Encrypted Gallery & Viewers**: Photos (`HorizontalPager`, pinch/double-tap zoom, EXIF inspection & GPS scrubbing, slideshow, crop/rotate/blur/pixelate/redact markup), Videos (Media3 hardware playback, brightness/volume HUD gestures, bookmarks, clip trimming, PiP), Audio (spinning vinyl UI, EQ visualizer, persistent mini-player bar across vault screens, headphone disconnect auto-pause/mute).
- **Notes & Documents**: Envelope-encrypted notes (`v1n:` AES-256-GCM) and native `PdfRenderer` PDF viewer with page memory & per-page notes/bookmarks.
- **Private Camera & Document Scanner**: CameraX photo capture, multi-page scan enhancement -> encrypted PDF, and `otpauth://` QR scanning.
- **Secret Wallet**: AES-256-GCM sealed logins, cards, IDs, API keys, secure password generator, built-in RFC 6238 TOTP generator, and auto-clearing clipboard.
- **Private Browser**: In-memory incognito `WebView` with HTTPS-only upgrades, tracker/ad-blocking counters, session wiping on lock, bookmark vault, and direct encrypted download into `vblob://`.
- **Encrypted Backups**:
  - `.vbk` (`VBK1`): Metadata JSON backup.
  - `.vbk2` (`VBK2`): Passphrase-protected PBKDF2 + AES-256-GCM metadata + wallet + bookmarks.
  - `.vaultpack` (`VBK3`): Streaming chunked PBKDF2 + AES-256-GCM full portable backup archive including encrypted vault media + dry-run verification without overwriting.
- **Theming & Localization**: Theme Studio with curated palettes, light/dark/AMOLED/scheduled modes, typography styles, high-contrast daylight mode, and English + Urdu (`values-ur`, full RTL).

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
gradle :app:testDebugUnitTest

# Assemble debug APK
gradle assembleDebug
```
