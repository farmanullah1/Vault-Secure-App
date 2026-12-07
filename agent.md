# SIM Service — Engineering Architecture & Context Guide (`agent.md`)

> Single-read technical reference for zero-context engineers and AI agents. Every path, symbol, schema field, color token, and build command below is derived from the repository on disk.

---

## 1. Project Overview

- **App Name:** `SIM Service` (`res/values/strings.xml` `@string/app_name`; launcher label under `.AliasSimService`; internal vault header title `"Private Vault"`).
- **Package / Application ID:** Namespace `com.example` (`app/build.gradle.kts`), `applicationId = "com.aistudio.simvault.pzxyvw"`, `minSdk = 26` (Android 8.0), `targetSdk = 36`, `compileSdk = 36.1`, `versionName = "1.0"` (`versionCode = 1`).
- **One-Line Description:** An offline-first, disguised native Android privacy vault featuring 5 selectable launcher covers, AES-256-GCM chunked media encryption (`vblob://`), a Private File Manager, hardened Far-Gallery protocol v1 + SAF sync, a zero-disk-trace Private Browser, a TOTP Secret Wallet, and an offline scrubbed Error Log hub.
- **Long Description:** To casual observers and OS launcher inspections, **SIM Service** presents itself as a functional utility app—defaulting to a dual-SIM carrier diagnostics screen (Jazz / Zong helplines and SIM Toolkit launcher) and optionally switching its `<activity-alias>` and cover UI to a working Calculator, Notes, Weather, or Clock utility. Entering a secret trigger (carrier helpline dialog PIN, `PIN=` in Calculator, long-press in Notes/Weather, 4-tap in Clock) unlocks a hardware-backed (`AndroidKeyStore`) private workspace using `vblob://` 64 KB chunked AES-256-GCM files streamed directly in memory into Coil and ExoPlayer with zero temporary plaintext files on flash. Inside the unlocked workspace are a multi-tab gallery, nested hierarchical virtual directories with ZIP/text/PDF/APK handlers, a CameraX photo/document scanner/QR reader, an incognito `WebView` with HTTPS-only and ad-block tracking, an encrypted Secret Wallet with RFC 6238 2FA, Far-Gallery protocol v1 + SAF/Share auto-import with RAM-only EXIF scrubbing, passphrase-encrypted `.vbk2` and `.vaultpack` (`VBK3`) backups, English LTR + Urdu RTL live switching, a Decoy PIN session, and a self-healing crash/error log diagnostics suite.
- **Problem It Solves & Target Users:** Designed for privacy-conscious Android users (primarily targeting local offline custody, including Pakistani telecom carrier branding for the default Jazz/Zong disguise and full Urdu RTL localization) who need deniable storage, anti-shoulder-surfing defenses, and recoverable encrypted backups without cloud accounts or telemetry.
- **Current Stage:** **Feature-complete MVP / Pre-production Release Candidate** (`300` main Kotlin files and `53` Robolectric/JVM unit test suites [`214` tests] passing on disk; Room schema `v20`; `0` `TODO`/`FIXME`/`HACK`/`XXX` comments).

### Repo Layout at a Glance

```text
/
├── app/
│   ├── build.gradle.kts                     # Android application module, Compose/KSP/Secrets config, dependencies
│   ├── proguard-rules.pro                   # Keep/shrink rules (isMinifyEnabled = false currently)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml          # Permissions, FileProvider, 5 disguise activity-aliases, widget, QS tile, JobServices
│       │   ├── java/com/example/
│       │   │   ├── (root) (3 files)         # VaultApplication, MainActivity, AppNavigation
│       │   │   ├── core/ (10 files)         # CrashGuard, DiagLog, ErrorBreadcrumbTracker, ErrorCauseClassifier, LogPrivacyScrubber, PreUnlockCrashSpool, DeviceRuntimeSnapshot, LocaleHelper, DispatcherProvider, PanicController
│       │   │   ├── data/
│       │   │   │   ├── background/ (2)      # VaultMaintenanceJobService, FarGallerySyncJobService
│       │   │   │   ├── backup/ (4)          # BackupManager (V1/VBK2/VBK3), BackupDryRunVerifier, BackupJsonSerializer, BackupModels
│       │   │   │   ├── dao/ (16)            # Room DAOs for all 18 entities
│       │   │   │   ├── db/ (2)              # VaultDatabase (v20), DbGuard (SQLite integrity & rolling backups)
│       │   │   │   ├── duplicate/ (1)       # DuplicateFinder (partial 1MB head+tail SHA-256 over vblob:// & SAF)
│       │   │   │   ├── fargallery/ (1)      # FarGallerySyncRepository
│       │   │   │   ├── files/ (3)           # FileFormatHelper, VaultArchiveEngine (ZIP), VaultTextFileOps
│       │   │   │   ├── health/ (2)          # VaultHealthAuditor (storage/corruption/orphan repair), VaultHealthModels
│       │   │   │   ├── model/ (21)          # Room @Entity definitions, FTS4, enums, SmartTagEngine
│       │   │   │   ├── prefs/ (1)           # MiniAppStateStore (cover mini-app state, browser tabs, doc notes, pinned dirs)
│       │   │   │   ├── repository/ (8)      # VaultRepository + storage/import/creation/scanner delegates, FileOperationRepository, VaultDirectoryRepository, ErrorLogRepository
│       │   │   │   ├── search/ (1)          # SearchParser (type:, tag:, before:, after:, fav:, large:)
│       │   │   │   └── storage/ (1)         # StorageWatcher (SAF root availability monitor)
│       │   │   ├── integration/ (1 file)    # FarGalleryIntegrationContract (fail-closed protocol v1 parser & result constants)
│       │   │   ├── security/ (30 files)     # MasterVaultCipher, PinSecurityManager, PinHasher, LockoutPolicy, AutoLockPolicy, AutoWipePolicy, DecoyGate, BiometricHelper, BiometricCryptoManager, SecretWalletCrypto, TotpGenerator, OtpMigrationParser, QrCodeDecoder, DisguiseLauncherManager, DisguiseShortcutSync, EphemeralShareBridge, EncryptedMediaBridge, ExifSanitizer, IntruderCaptureManager, SensitiveClipboardManager, BrowserAdBlocker, SettingsRegistry, VaultLockTileService, VerifiedSourceCleaner, etc.
│       │   │   ├── ui/
│       │   │   │   ├── components/ (31)     # Reusable sheets (incl. FarGalleryTransferSheet, VaultShareImportSheet), dialogs, audio mini-player, clipboard pill, privacy curtain, filter sheet, transient toast host
│       │   │   │   ├── player/ (24)         # Media3 ExoPlayer & audio controllers, subtitle/LRC parsers, EQ, gesture HUD, trim/frame capture
│       │   │   │   ├── screens/ (108)       # 5 covers, PIN entry, Onboarding, VaultMain + 25 subfiles, Settings + 14 subfiles, FileManager + 5 subfiles, ErrorLog + 3 subfiles, FarGallerySettings, Diagnostics, SecretWallet, PrivateCamera, PrivateBrowser, viewers/editors
│       │   │   │   ├── theme/ (7)           # Color (VColor/VaultColorScheme), VaultPalette, Dimens, Type, Theme, Motion, VaultThemeComponents
│       │   │   │   ├── thumbs/ (3)          # ThumbnailGenerator, ThumbnailImage, ThumbnailPolicy
│       │   │   │   └── util/ (4)            # A11yUtils, CalculatorEngine, FormatUtils, Haptics
│       │   │   ├── viewmodel/ (15 files)    # VaultViewModel facade + VaultViewModelDelegates + 12 domain delegates + VaultRoutes
│       │   │   └── widget/ (1 file)         # DisguiseGlanceWidgetProvider (home screen cover telemetry widget)
│       │   └── res/
│       │       ├── font/                    # 5 bundled .ttf fonts (Inter, JetBrains Mono, Playfair Display, Plus Jakarta Sans, Space Grotesk)
│       │       ├── layout/                  # widget_disguise_glance.xml (RemoteViews widget layout)
│       │       ├── mipmap-*/ & drawable*/   # Custom adaptive launcher icons for 5 disguises + static vector/raster assets
│       │       ├── values/strings.xml       # Base English string table (85 lines; note many sub-screens hardcode English strings)
│       │       ├── values-ur/strings.xml    # Urdu RTL translations for strings.xml entries
│       │       └── xml/                     # file_paths.xml, shortcuts.xml, disguise_widget_info.xml, backup_rules.xml, data_extraction_rules.xml
│       └── test/java/com/example/ (53 files)# JVM unit tests & Robolectric 4.16.1 suites (@Config(sdk = [36]), 214 tests)
├── build.gradle.kts                         # Root plugin declarations (AGP, Compose, KSP, Secrets, Google Services)
├── settings.gradle.kts                      # Repositories (google(), mavenCentral()), rootProject.name = "SIM Service"
├── gradle/
│   ├── libs.versions.toml                   # Version Catalog (central dependency & plugin versions)
│   └── wrapper/                             # gradle-wrapper.jar & gradle-wrapper.properties
├── gradle.properties                        # JVM -Xmx4g, configuration-cache=true, in-process Kotlin compiler
├── metadata.json                            # AI Studio app metadata ("SIM Service")
├── .env.example                             # Secrets Gradle Plugin template (no external API keys used)
├── scripts/update_audio_loop.py             # Developer helper script used during audio loop feature work
└── *.md                                     # Historical engineering specs & decision logs (00_START_HERE.md .. TECHNICAL_DECISIONS.md)
```

---

## 2. Tech Stack

| Category | Technology / Library | Exact Version (`gradle/libs.versions.toml`) | Status / Notes |
|---|---|---|---|
| **Language & Runtime** | Kotlin / JVM | `2.2.10` / Java `11` bytecode | `compileOptions` Java 11; AGP built-in Kotlin |
| **Build System** | Android Gradle Plugin / Gradle | AGP `9.1.1` / KSP `2.3.6` | Config cache enabled; `compileSdk = 36.1`, `minSdk = 26`, `targetSdk = 36` |
| **UI Toolkit** | Jetpack Compose + Material 3 | Compose BOM `2024.09.00` | Custom Obsidian Aurora / Daylight tokens (`VColor`), `material-icons-extended` |
| **Lifecycle & Activity** | `activity-compose`, `lifecycle-runtime-ktx`, `lifecycle-runtime-compose` | `1.10.1` / `2.8.7` | `MainActivity : FragmentActivity()` for `BiometricPrompt` + `enableEdgeToEdge()` |
| **State & Concurrency** | Kotlin Coroutines (`kotlinx-coroutines-*`) + `StateFlow` | `1.10.2` | Structured delegation via `VaultViewModelDelegates` |
| **Routing / Navigation** | Custom Sealed State Stack (`Screen` + `VaultSessionDelegate`) | — | `androidx-navigation-compose` (`2.8.9`) is commented out in `app/build.gradle.kts` |
| **Persistence (Local DB)** | Room (`room-runtime`, `room-ktx`, KSP `room-compiler`) | `2.7.0` | DB v20 (`sim_vault_database.db`), FTS4 virtual table, 18 entities |
| **Key-Value Preferences** | `android.content.SharedPreferences` | Framework SDK | `vault_security_prefs`, `vault_miniapp_state_prefs`, `crash_guard` (`androidx-datastore-preferences` commented out) |
| **Cryptography** | `AndroidKeyStore` (`AES/GCM/NoPadding`) + `PBKDF2WithHmacSHA256` + `BiometricPrompt` (`1.1.0`) | `androidx.biometric:1.1.0` | Custom 64 KB random-access chunked cipher (`VBLB`), `v1n:` note/log sealing, `v1:` wallet sealing |
| **Media Playback** | AndroidX Media3 (`exoplayer`, `ui`, `session`) | `1.5.1` | Custom in-memory `VaultMediaDataSource` (`EncryptedMediaBridge.kt`) + `MasterVaultCipher.createMediaDataSource` for `vblob://` |
| **Camera Capture** | CameraX (`camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`) | `1.5.0` | Front-camera silent intruder snap, Private Camera, PDF document scan, pure-Kotlin QR Reed-Solomon decoder |
| **Image Loading** | Coil Compose (`coil-compose`) | `2.7.0` | `diskCachePolicy(CachePolicy.DISABLED)`, custom `VaultBlobCoilFetcher` (`EncryptedMediaBridge.kt`) for `vblob://` & `.vthumb` |
| **Storage & PDF** | `androidx.documentfile` (`1.0.1`) + `android.graphics.pdf.PdfRenderer` | `1.0.1` / Framework | SAF `DocumentFile` + `android.permission` URI persistable grants |
| **Typography** | 5 Local Bundled `.ttf` Fonts (`res/font/`) | Static bundled | Plus Jakarta Sans, Inter, Playfair Display, Space Grotesk, JetBrains Mono |
| **Testing** | JUnit4 (`4.13.2`), Robolectric (`4.16.1`), `kotlinx-coroutines-test` (`1.10.2`), `androidx.test:core` (`1.6.1`), `ui-test-junit4` | — | `testOptions.unitTests.isIncludeAndroidResources = true` |
| **Inactive / Commented SDKs** | Firebase BOM (`34.17.0`), Retrofit (`2.12.0`), OkHttp (`4.10.0`), Moshi (`1.15.2`), Location (`21.3.0`), Accompanist (`0.37.3`) | Commented out | Kept in `libs.versions.toml`; offline policy (`R-01`) keeps network libs disabled; `google-services` uses `MissingGoogleServicesStrategy.WARN` |

---

## 3. Architecture

### High-Level Architecture Diagram

```text
┌────────────────────────────────────────────────────────────────────────────┐
│                              Android OS Entry                              │
│  MainActivity (FragmentActivity)   DisguiseGlanceWidgetProvider (Widget)   │
│  VaultLockTileService (QS Tile)    VaultMaintenanceJobService / FarSyncJob │
└───────────────────────────────┬────────────────────────────────────────────┘
                                │ state & actions
                                ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                           UI Layer (Jetpack Compose)                       │
│  AppNavigation (when(currentScreen))                                       │
│   ├── Disguise Covers: SimCover, CalculatorCover, NotesCover, Weather, Clock
│   ├── Auth / Onboarding: PinEntryScreen, FirstTimePermissionsScreen        │
│   ├── Shell: VaultMainScreen (NavRail on >=Medium, FloatingBar on Compact) │
│   └── Suites: FileManager, FarGallery, ErrorLog, Diagnostics, Wallet,      │
│               PrivateCamera, PrivateBrowser, Media Viewers/Players/Editors │
└───────────────────────────────┬────────────────────────────────────────────┘
                                │ observes StateFlows / dispatches intents
                                ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                      ViewModel Layer (MVVM + Delegates)                    │
│  VaultViewModel ──► VaultViewModelDelegates (12 cohesive delegates)        │
│   ├── Session & Nav: VaultSessionDelegate (screenBackStack, Decoy, Panic)  │
│   ├── Library/Ops:   VaultMediaLibraryDelegate, VaultMediaOpsDelegate      │
│   ├── Suites:        VaultFileManagerDelegate, VaultFarGalleryDelegate,    │
│   │                  ErrorLogDelegate, VaultNotesAndMiniAppsDelegate       │
│   ├── Search/Theme:  VaultFilterAndSearchDelegate, VaultSettingsAndAudit   │
│   └── Recovery:      VaultBackupDelegate, VaultHealthAndDbDelegate         │
└───────────────────────────────┬────────────────────────────────────────────┘
                                │ suspend calls & Flow<T>
                                ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                        Data & Domain Repository Layer                      │
│  VaultRepository (+ Storage/Import/Creation/Scanner delegates)             │
│  FileOperationRepository   VaultDirectoryRepository   FarGallerySyncRepo   │
│  ErrorLogRepository        BackupManager / DryRunVerifier  VaultHealthAudit│
├────────────────────────────────────────────────────────────────────────────┤
│                           Storage & Crypto Engine                          │
│  Room VaultDatabase (v20, 18 entities)    SharedPreferences (Security/Mini)│
│  MasterVaultCipher (VBLB 64KB AES-GCM, v1n:)   SecretWalletCrypto (v1:)    │
│  PreUnlockCrashSpool (.spool JSON)        LogPrivacyScrubber               │
└────────────────────────────────────────────────────────────────────────────┘
```

### Architectural Patterns
- **MVVM with Composition-Over-Inheritance Delegation:** `VaultViewModel` (`618` lines) acts as a single Compose-facing facade holding `VaultViewModelDelegates`, which wires 12 specialized domain delegates (`VaultSessionDelegate`, `VaultFilterAndSearchDelegate`, `VaultMediaOpsDelegate`, `VaultMediaLibraryDelegate`, `VaultFileManagerDelegate`, `VaultFarGalleryDelegate`, `ErrorLogDelegate`, `VaultBackupDelegate`, `VaultSecurityAndBackupDelegate`, `VaultHealthAndDbDelegate`, `VaultSettingsAndAuditDelegate`, `VaultNotesAndMiniAppsDelegate`).
- **Custom Type-Safe Navigation Stack:** Instead of Navigation Compose strings, `VaultSessionDelegate` owns `_currentScreen: MutableStateFlow<Screen>` and `screenBackStack: MutableList<Screen>`. Secondary screens attach `BackHandler { onBack() }`; switching tabs in `VaultMainScreen` handles intra-vault back progression (selection -> search -> nested album -> Home -> Lock). Every transition logs a privacy-safe screen name to `ErrorBreadcrumbTracker`.
- **Zero-Plaintext-At-Rest Media Streaming:** `VaultBlobUri` stores encrypted files as UUID blobs in `context.filesDir/encrypted_vault/`. `MasterVaultCipher` writes a 28-byte header (`"VBLB"`, chunkSize=`65536`, plaintextLength, 12-byte baseNonce) followed by AES-256-GCM frames (`chunkIndex` derived IV + AAD). `VaultMediaDataSource` (Media3) and `VaultBlobCoilFetcher` (Coil) in `EncryptedMediaBridge.kt` call `MasterVaultCipher.readSlice(...)` to decrypt requested byte ranges directly in RAM. Incoming JPEGs from Far-Gallery / shares can also have GPS & device EXIF stripped purely in memory via `ExifSanitizer.sanitizeJpegBytesInMemory(...)` before encryption.
- **Unidirectional Flows & Reactive Filtering:** Room DAOs expose `Flow<List<...>>` combined in delegates (`combine(...)`) with decoy state (`isDecoyActive`), filter chips, FTS4/parsed query criteria (`SearchParser`), and UI windowing (`pagedMediaWindow` slicing at 180 items).

### Entry Points
- **`VaultApplication` (`app/src/main/java/com/example/VaultApplication.kt`):** Installs `CrashGuard` (JVM `UncaughtExceptionHandler` + `PreUnlockCrashSpool`), evaluates Safe Mode (>= 3 crashes within 2 minutes), purges legacy plaintext thumbnails on startup, schedules `VaultMaintenanceJobService`, and configures Coil as the app-wide `ImageLoaderFactory` with disk cache disabled.
- **`MainActivity` (`app/src/main/java/com/example/MainActivity.kt`):** Wraps `attachBaseContext` via `LocaleHelper` for English/Urdu RTL, initializes `enableEdgeToEdge()`, applies `FLAG_SECURE` and API 33+ `setRecentsScreenshotEnabled(false)`, parses incoming `ACTION_SEND` / `ACTION_SEND_MULTIPLE` shares & Far-Gallery protocol v1 intents via `FarGalleryIntegrationContract.parseIncomingIntent`, observes `farGalleryTransferOutcome` to emit `setResult()` envelopes back to Far-Gallery (`com.aistudio.fargallery.mnpxqv`), processes Quick Settings / widget actions, listens to `ACTION_SCREEN_OFF` and accelerometer shake/flip sensors, manages Picture-in-Picture (`onUserLeaveHint`), and hosts `VaultTheme` + `AppNavigation`.

---

## 4. Features (Current)

| Feature | Summary | Status | Key Files |
|---|---|---|---|
| **1. Disguise Launcher Covers & Shortcuts** | 5 switchable covers (SIM Service, Calculator, Notes, Weather, Clock) + dynamic launcher icons, Home Widget, QS Lock Tile | ✅ Working | `SimCoverScreen.kt`, `CalculatorCoverScreen.kt`, `NotesCoverScreen.kt`, `WeatherCoverScreen.kt`, `ClockCoverScreen.kt`, `DisguiseLauncherManager.kt`, `DisguiseGlanceWidgetProvider.kt`, `VaultLockTileService.kt` |
| **2. Authentication, Biometrics, Decoy & Anti-Tamper** | 4–8 digit PBKDF2-HMAC-SHA256 PIN (210k iters), Class-3 Biometric, Shuffled Keypad, Exponential Lockout, Decoy PIN isolation, Auto-Wipe, Intruder Selfie Capture | ✅ Working | `PinSecurityManager.kt`, `PinHasher.kt`, `PinAuthDelegate.kt`, `LockoutPolicy.kt`, `BiometricHelper.kt`, `BiometricCryptoManager.kt`, `IntruderCaptureManager.kt`, `IntruderLogsScreen.kt` |
| **3. Encrypted Vault Storage (`vblob://`) & SAF Mode** | 64 KB random-access AES-256-GCM blobs in `filesDir/encrypted_vault`, encrypted `.vthumb` cache, optional SAF `.nomedia` linked folders, Copy-Verify-Delete journal | ✅ Working | `MasterVaultCipher.kt`, `EncryptedVaultStorageDelegate.kt`, `EncryptedMediaBridge.kt`, `ThumbnailGenerator.kt`, `VerifiedSourceCleaner.kt` |
| **4. Multi-Tab Vault Shell & Advanced Search** | Adaptive `NavigationRail` / Floating `NavigationBar` (`Home`, `Gallery`, `Files`, `Albums`, `Settings`), FTS4 + structured operators (`type:`, `tag:`, `fav:`, `large:`), saved views | ✅ Working | `VaultMainScreen.kt`, `VaultMainChrome.kt`, `VaultMainScaffoldParts.kt`, `GlobalSearchEngine.kt`, `SearchParser.kt`, `UnifiedFilterSheet.kt` |
| **5. Photos, Studio Editor, Slideshow & EXIF Scrubbing** | `HorizontalPager` viewer, pinch/pan zoom, batch/single EXIF GPS inspector & scrubber, crop/rotate/tune, blur/pixelate/mosaic markup redaction, optional watermark | ✅ Working | `PhotoViewerScreen.kt`, `PhotoMarkupScreen.kt`, `PhotoSlideshowScreen.kt`, `ExifSanitizer.kt`, `WatermarkOverlay.kt` |
| **6. Video & Audio Suites (Media3)** | Hardware/SW fallback ExoPlayer, brightness/volume/seek swipe HUD, speed/pitch, subtitles (`.srt`/`.vtt`), timestamp bookmarks, clip trimmer, PiP, Vinyl Audio Player + EQ + waveform + persistent Mini-Player, headphone disconnect privacy | ✅ Working | `VideoPlayerScreen.kt`, `AudioPlayerScreen.kt`, `AudioPlaybackController.kt`, `AudioMiniPlayerBar.kt`, `PlayerEqualizerManager.kt`, `VideoTrimDialog.kt`, `VoiceRecorderDialog.kt` |
| **7. Private File Manager, ZIP, Text Editor, PDF & APK** | Nested directory tree (`vault_directories`), copy/move/rename/link batch engine with conflict policies, traversal-safe ZIP extract/create, encrypted code/text editor (`TXT/MD/JSON/CSV/XML/LOG`), `PdfRenderer` with per-page bookmarks & notes, APK inspector, `StorageAnalyzerScreen` | ✅ Working | `FileManagerScreen.kt`, `FileOperationRepository.kt`, `VaultDirectoryRepository.kt`, `VaultArchiveEngine.kt`, `VaultTextFileOps.kt`, `TextFileViewerScreen.kt`, `ZipArchiveViewerScreen.kt`, `PdfViewerScreen.kt`, `NoteViewerScreen.kt`, `StorageAnalyzerScreen.kt` |
| **8. Far-Gallery Protocol v1, SAF Sync & Share Bridge** | Hardened fail-closed protocol v1 receiver + per-item SHA-256 read-back verification (`setResult`), `FarGalleryTransferSheet` confirmation/progress UI, RAM-only EXIF scrubbing, SAF folder auto-sync (`OpenDocumentTree`), `transferId` idempotency, decoy blocking | ✅ Working | `FarGalleryIntegrationContract.kt`, `FarGalleryTransferSheet.kt`, `FarGallerySettingsScreen.kt`, `FarGallerySyncRepository.kt`, `FarGallerySyncJobService.kt`, `VaultShareImportSheet.kt` |
| **9. Private Camera, Scanner & QR 2FA** | CameraX photo capture, multi-page scan enhancement to encrypted PDF, pure-Kotlin QR & `otpauth://` / Google Authenticator batch migration import | ✅ Working | `PrivateCameraScreen.kt`, `QrCodeDecoder.kt`, `OtpMigrationParser.kt` |
| **10. Secret Wallet (TOTP) & Private Browser** | AES-GCM (`v1:`) logins/cards/Wi-Fi/notes, password strength/generator, RFC 6238 TOTP generator, auto-clearing clipboard (`ClipboardGuardPill`), in-memory `WebView` with HTTPS-only, domain ad-blocker, Reader Mode, encrypted downloads & credential autofill | ✅ Working | `SecretWalletScreen.kt`, `SecretWalletCrypto.kt`, `TotpGenerator.kt`, `SensitiveClipboardManager.kt`, `PrivateBrowserScreen.kt`, `BrowserAdBlocker.kt` |
| **11. Offline Error Log Hub & Health Diagnostics** | Auto captures uncaught crashes (`PreUnlockCrashSpool` `.spool` files) + non-fatal `DiagLog`/UI errors, 5-bucket cause classifier, 15m dedup, repro breadcrumbs & notes, scrubbed JSON/TXT export preview & `FileProvider` share, `VaultHealthAuditor`, `DuplicateFinder`, `DbGuard` PRAGMA check | ✅ Working | `ErrorLogScreen.kt`, `ErrorLogRepository.kt`, `PreUnlockCrashSpool.kt`, `LogPrivacyScrubber.kt`, `ErrorCauseClassifier.kt`, `ErrorBreadcrumbTracker.kt`, `DiagnosticsScreen.kt`, `VaultHealthAuditor.kt`, `DuplicateFinder.kt` |
| **12. Encrypted Local Backups (`VBK2` & `.vaultpack`)** | Legacy GZIP v1, passphrase-encrypted AES-GCM metadata `VBK2`, portable chunked media+metadata `VBK3` (`.vaultpack`), non-destructive `BackupDryRunVerifier`, overdue backup reminders | ✅ Working | `BackupManager.kt`, `BackupDryRunVerifier.kt`, `BackupJsonSerializer.kt`, `VaultBackupDelegate.kt` |
| **13. 12-Category Settings & Bilingual Urdu RTL** | Searchable 12-category Settings hub, custom Theme/Typography/Surface studio (`AMOLED`, `Midnight Dusk`, `Daylight`, `Warm Sepia`, Wallpaper Dynamic), live English/Urdu RTL mirroring | ⚠️ Partial | `SettingsScreen.kt`, `SettingsExtraCategoriesSection.kt`, `LocaleHelper.kt`, `res/values-ur/strings.xml` *(Core shell & settings categories translated; many secondary UI Composables retain hardcoded English strings)* |

### Key Edge Cases & Limitations by Feature
- **Experimental Covers Flag:** `PinSecurityManager.disguiseMode` always returns `DisguiseMode.SIM_SERVICE` unless `isExperimentalCoversEnabled` (`KEY_EXPERIMENTAL_COVERS`) is toggled ON in Settings (`PinSecurityManager.kt` lines 99–108).
- **Zero Plaintext Disk Policy vs. `EphemeralShareBridge`:** Sharing media or scrubbed error logs to external apps creates a temporary file inside `cacheDir/ephemeral_share/`, exposed via `FileProvider` (`file_paths.xml`). It is randomly overwritten and deleted (`EphemeralShareBridge.purgeAll`) on `lockVault()`, `triggerPanicLock()`, `MainActivity.onCreate()`, and `VaultViewModel.init()`. External receiving apps retain whatever copy they read.
- **No Cloud / Google Sign-In:** All Firebase & Retrofit/OkHttp dependencies are commented out; `FarGallerySyncRepository` explicitly does local SAF folder sync and Android Share sheet ingestion rather than network cloud storage.
- **Decoy Session Boundary:** When unlocked via Decoy PIN (`isDecoyActive == true`), `allMedia`, `SecretWallet`, `ErrorLog`, `IntruderLogs`, `PrivateCamera`, `PrivateBrowser`, `FarGallery`, and `Backup` operations are hidden, suppressed, or read-only so real vault data or error logs are never revealed.

---

## 5. UI / UX

### Screen-by-Screen Inventory (`Screen` Sealed Hierarchy — 24 Destinations)
- **Disguise Covers & Auth:** `SimCover`, `CalculatorCover`, `NotesCover`, `WeatherCover`, `ClockCover`, `PinEntry`, `FirstTimePermissions`.
- **Main Vault Container (`VaultMain`):** Switches content across 9 `VaultTab` values: `ALL` (Home Dashboard), `PHOTOS`, `VIDEOS`, `FILES` (`FileManagerHome`), `AUDIO`, `DOCS_NOTES`, `ALBUMS`, `TRASH`, `SETTINGS`.
- **Full-Screen Viewers, Players & Editors:** `PhotoViewer(mediaId)`, `PhotoSlideshow(mediaId)`, `PhotoMarkup(mediaId)`, `VideoPlayer(mediaId)`, `AudioPlayer(mediaId)`, `NoteViewer(mediaId)`, `PdfViewer(mediaId)`, `TextFileEditor(mediaId)`, `ZipArchiveViewer(mediaId)`.
- **Utilities & Suites:** `FileManager`, `StorageAnalyzer`, `FarGallery`, `SecretWallet`, `PrivateCamera(initialMode)`, `PrivateBrowser`, `GalleryChecklist`, `IntruderLogs`, `Duplicates`, `Diagnostics`, `ErrorLog`.

### Design System & Visual Style
- **Aesthetic & Density:** "Obsidian Aurora" (dark glassmorphic) & "Crisp Daylight / Warm Sepia" (light paper) implemented via custom reactive CompositionLocals (`LocalVaultColors`, `VColor`, `Dimens`, `GlassPanel`, `VaultAmbientBackground`). Tone is high-contrast utility-minimal with glass borders (`1.dp`), `20.dp` card radii, `28.dp` modal sheets & floating bottom pill, and a strict `48.dp` minimum touch target (`Dimens.Touch`).
- **Color Tokens (`app/src/main/java/com/example/ui/theme/Color.kt` & `VaultPalette.kt`):**
  - **Dark Surfaces:** `AMOLED` (`bg=#000000`, `surface1=#0A0C12`, `surface2=#11151E`, `surface3=#1A2030`, `outline=#242C3D`), `MIDNIGHT_DUSK` (`bg=#0B101B`, `surface1=#131A29`, `surface2=#1C2538`, `surface3=#253149`).
  - **Light Surfaces:** `DAYLIGHT` (`bg=#F4F7FB`, `surface1=#FFFFFF`, `surface2=#EDF2F7`, `surface3=#E2E8F0`), `WARM_SEPIA` (`bg=#FBF5E8`, `surface1=#FFFDF8`, `surface2=#F3E9D6`, `surface3=#E9DBC1`).
  - **Semantic Status & Media Category Accents (AMOLED):** `success=#34D399`, `warning=#FBBF24`, `danger=#F87171`, `photos=#F59E0B`, `videos=#8B7BFF`, `audio=#2DD4F0`, `files=#34D399`.
  - **6 Selectable Palettes:** `WALLPAPER_DYNAMIC` (Material You `dynamicDarkColorScheme`/`dynamicLightColorScheme` on Android 12+; fallback `#38BDF8`/`#818CF8`), `EMERALD_MINT` (`#10B981`/`#34D399`), `AURORA_CYAN` (`#0284C7`/`#2DD4F0`), `CYBER_VIOLET` (`#6366F1`/`#8B7BFF`), `SUNSET_AMBER` (`#D97706`/`#F59E0B`), `STEALTH_MONO` (`#64748B`/`#CBD5E1`).
  - **Optional OLED Extra-Dim Overlay:** Adjustable `0%..65%` translucent black scrim over the entire Compose tree (`MainActivity.kt` line 287–293).
- **Typography (`Theme.kt` & `res/font/`):** 3 presets (`MODERN_GEOMETRIC` using Plus Jakarta Sans + Inter; `EDITORIAL_CLASSIC` using Playfair Display + Inter; `COMPACT_UTILITY` using Space Grotesk + -1sp scaling) + `JetBrains Mono` (`LocalMonoFontFamily`) for code/hashes/TOTP/stack traces, scaled by 4 `TextScalePreset` tiers (`0.90f`, `1.00f`, `1.12f`, `1.24f`).
- **Spacing Scale (`Dimens.kt`):** `4.dp` base (`s1=4`, `s2=8`, `s3=12`, `s4=16`, `s5=20`, `s6=24`, `s7=32`, `s8=40`, `s9=48`, `s10=64`); `maxContentWidth = 720.dp`; grid minimum widths (`96.dp` dense photos, `120.dp` default, `160.dp` video cards, `180.dp` albums).

### Responsiveness, Navigation Model & Accessibility
- **Responsive Breakpoints (`WindowSizeClass`):** `Compact` uses a floating glass `NavigationBar` (`VaultFloatingBottomBar`) with 5 tabs (`Home`, `Gallery`, `Files`, `Albums`, `Settings`); `Medium` and `Expanded` switch to a persistent side `NavigationRail` (`VaultNavigationRail`) adding direct `Audio`, `Docs`, and `Wallet` slots (`VaultMainScaffoldParts.kt`), plus list-detail side panes (`AlbumPreviewSidePane`, `MediaInspectorSidePane`).
- **Animations & Reduced Motion:** 220ms `animateColorAsState` theme transitions, spring press feedback (`pressable` in `VaultThemeComponents.kt`), and `LocalReduceMotion` honoring system `ANIMATOR_DURATION_SCALE` or user toggle, plus `LocalReduceBlur` fallback to opaque `Surface1`.
- **Accessibility & RTL:** Explicit TalkBack content descriptions on SIM rows (`sim_1_talkback`, `sim_2_talkback`), `48.dp` min interactive sizes, high-contrast daylight mode (`#FFFFFF` bg / `#020617` ink), and live `LocalLayoutDirection.Rtl` switching for Urdu.

---

## 6. Data & State

### Room Database (`VaultDatabase.kt` — `sim_vault_database.db`, Version `20`, `exportSchema = false`)
Migrations defined: `MIGRATION_9_10` through `MIGRATION_19_20` (which adds `transferId` indexing and merges legacy `/Far Gallery` entries into `/Far-Gallery`) with `.fallbackToDestructiveMigration(dropAllTables = false)`.

| Table Name | Entity Class | Primary Key & Core Fields | Purpose |
|---|---|---|---|
| `vault_media` | `VaultMediaItem` | `id`, `uriString` (unique), `fileName`, `mimeType`, `mediaType`, `fileSizeBytes`, `durationMs`, `dateAdded`, `width`, `height`, `isFavorite`, `folderName`, `noteContent` (`v1n:`), `isTrash`, `trashTimestamp`, `lastPlayedPositionMs`, `sourceId`, `partialHash`, `tagsCsv`, `isEncryptedInternal`, `directoryId`, `lastViewedAt`, `lastPlayedAt`, `contentSha256` | Master index for photos, videos, audio, docs, archives, notes |
| `vault_media_fts` | `VaultMediaFts` | FTS4 over `fileName`, `folderName`, `tagsCsv` (`vault_media` content table) | Fast search (intentionally omits encrypted `noteContent`) |
| `vault_directories` | `VaultDirectoryEntity` | `id`, `parentId`, `name`, `fullPath` (unique), `isHidden`, `isSystemVirtual`, `virtualKind`, `createdAt`, `updatedAt` | Hierarchical File Manager tree (`/` root + `/Downloads`, `/Documents`, `/Far-Gallery`, etc.) |
| `vault_albums` | `VaultAlbumEntity` | `folderName` (PK), `iconKey`, `accentHex`, `isPinned`, `parentFolderName`, `isLocked`, `pinHashHex`, `pinSaltHex`, `pinIterations`, `description`, `isHiddenInMainGallery`, `coverMediaUri`, `sortOrder` | Custom album styling, nested hierarchy, and per-album PIN locks |
| `media_album_refs` | `VaultMediaAlbumCrossRef` | `(mediaId, albumFolderName)` composite PK, `addedAt` | Many-to-many virtual album links without duplicating blobs |
| `secret_wallet` | `SecretWalletEntry` | `id`, `title`, `category`, `usernameOrHint`, `encryptedPayload` (`v1:`), `isFavorite`, `updatedAt` | Encrypted credentials, cards, Wi-Fi, recovery notes, TOTP seeds |
| `playback_memory` | `PlaybackMemoryEntity` | `mediaId` (PK), `positionMs`, `durationMs`, `finished`, `speed`, `aspectMode`, `audioTrackId`, `subtitleTrackId`, `subtitleOffsetMs`, `loopMode`, `lastPdfPage`, `pdfPageCount`, `updatedAt` | Resume position, speed/track prefs, and PDF page memory |
| `media_bookmarks` | `MediaBookmarkEntity` | `id`, `mediaId`, `positionMs`, `label`, `createdAt` | Timestamped chapters/bookmarks for video & audio |
| `browser_bookmarks` | `BrowserBookmarkEntity` | `id`, `title`, `url`, `createdAt` | Private Browser saved URLs |
| `saved_filter_views` | `SavedFilterViewEntity` | `id`, `name`, `tabScope`, `sourceId`, `folderName`, `tagFilter`, `favoritesOnly`, `sortOption`, `durationBucket`, `gridColumns` | Saved filter presets shown as quick chips |
| `vault_sources` | `SourceEntity` | `id`, `label` (unique), `treeUri`, `folderName`, `enabled`, `hideState`, `state`, `lastScanAt`, `itemCount`, `totalBytes` | External SAF linked folders & `.nomedia` tracking |
| `operation_journal` | `OperationJournalEntity` | `id`, `operationId`, `operationType`, `sourceUri`, `destinationUri`, `fileSizeBytes`, `bytesTransferred`, `stage`, `sanitizedError` | Crash-safe Copy-Verify-Delete file operation WAL |
| `transfer_history` | `TransferHistoryEntity` | `id`, `operationId` (unique), `operationType`, `title`, `sourceSummary`, `destinationSummary`, `conflictPolicy`, `totalItems`, `processedItems`, `failedItems`, `totalBytes`, `processedBytes`, `status` | File Manager / ZIP / Far-Gallery batch transfer audit |
| `far_gallery_connections` | `FarGalleryConnectionEntity` | `id`, `displayName`, `connectionMethod`, `treeUri`, `targetAlbumName`, `targetDirectoryPath`, `status`, media-type toggles, `skipDuplicates`, `manualOnly`, `syncOnWifiOnly`, `syncWhileChargingOnly`, `stripExifOnImport`, `requireAuthBeforeProcessing`, `lastSyncAt`, `lastSyncedCount`, `lastError` | External SAF / Share / Protocol auto-import profiles (`/Far-Gallery`) |
| `far_gallery_sync_items` | `FarGallerySyncItemEntity` | `id`, `connectionId`, `(connectionId, remoteKey)` unique, `fileName`, `fileSizeBytes`, `contentSha256`, `localMediaId`, `syncState`, `syncedAt`, `transferId` (indexed) | Content SHA-256 & `transferId` idempotency/deduplication ledger |
| `intruder_events` | `IntruderEventEntity` | `id`, `timestamp`, `attemptNumber`, `entryPoint`, `photoUri`, `seen`, `deviceLockedState` | Failed unlock logs and front-camera snapshot paths |
| `security_audit_events` | `SecurityAuditEventEntity` | `id`, `timestamp`, `category`, `severity`, `title`, `detail` | Security timeline (unlocks, failures, backups, hygiene, locks) |
| `error_logs` | `ErrorLogEntity` | `id`, `timestamp`, `lastOccurredAt`, `occurrenceCount`, `severity`, `cause`, `status`, `isFatal`, `fingerprint`, `appVersionName`, `appVersionCode`, `deviceModel`, `osVersion`, `osApiLevel`, `encryptedTitle`, `encryptedMessage`, `encryptedStackTrace`, `encryptedContext`, `encryptedReproSteps`, `encryptedUserNotes` | Persistent encrypted crash & non-fatal error history (capped at `500` rows; 15m dedup window for non-fatal errors) |

### Non-DB Storage & Encryption Schemes
- **`MasterVaultCipher` (`vblob://` & `v1n:`):** AndroidKeyStore key `vault_master_blob_aes_key_v1` (with deterministic SHA-256 fallback in JVM unit tests). `VBLB` files use 64 KB AES-256-GCM chunks; `sealText` (`v1n:`) seals notes, `error_logs` sensitive text, and `.spool` crash files (`filesDir/error_spool/*.spool`, max 25).
- **`SecretWalletCrypto` (`v1:`):** AndroidKeyStore key `vault_secret_wallet_aes_key_v1`, prefixes Base64(IV+ciphertext+tag) with `v1:`.
- **SharedPreferences:** `vault_security_prefs` (`PinSecurityManager`), `vault_miniapp_state_prefs` (`MiniAppStateStore` JSON arrays for alarms, notes, calc history, weather cities, browser tabs, PDF notes/bookmarks, pinned directories), and `crash_guard` (`CrashGuard` timestamps).
- **Backup Archives (`BackupManager`):** `V1_LEGACY_GZIP`, `V2_ENCRYPTED_METADATA` (`"VBK2"` header + PBKDF2 210k AES-256-GCM over JSON), and `V3_PORTABLE_VAULTPACK` (`"VBK3"` wrapped DEK + chunked 64 KB AES-GCM stream around ZIP with `manifest.json` + `blobs/`).

### Permissions (`app/src/main/AndroidManifest.xml`)
- **Explicitly Excluded:** No `READ_PHONE_STATE`, no `MANAGE_EXTERNAL_STORAGE`, no `READ_MEDIA_*` (`android:allowBackup="false"`). Media import and Far Gallery use SAF `OpenDocument`/`OpenMultipleDocuments`/`OpenDocumentTree` and `ACTION_SEND`/`SEND_MULTIPLE`.
- **Install-Time:** `INTERNET` (scoped to Private Browser `WebView`), `USE_BIOMETRIC`, `WAKE_LOCK`, `VIBRATE`.
- **Runtime Opt-In:** `CAMERA` (Private Camera, Scanner, QR 2FA, optional intruder photo), `RECORD_AUDIO` (Voice notes), `POST_NOTIFICATIONS` (optional overdue backup notifications on API 33+).

---

## 7. How to Run / Build / Test / Deploy

### Prerequisites
- JDK 11+ (project compiles with `JavaVersion.VERSION_11`).
- Android SDK Platform `36` (`compileSdk = 36`, `minorApiLevel = 1`, `minSdk = 26`).
- `ANDROID_SDK_ROOT` configured in the environment (do **not** create `local.properties` in the container).
- Note on Gradle invocation: Use the system `gradle` binary directly in container environments (or `./gradlew` locally where `gradle/wrapper/gradle-wrapper.jar` is present).

### Key Commands
```bash
# 1. Inspect tasks / verify Gradle configuration
gradle tasks

# 2. Run all 53 JVM & Robolectric unit test suites (214 tests; no emulator/ADB required)
gradle :app:testDebugUnitTest

# 3. Run a single targeted test class (e.g., ErrorLogFeatureTest)
gradle :app:testDebugUnitTest --tests "com.example.ErrorLogFeatureTest"

# 4. Build Debug APK (signed with debugConfig -> rootDir/debug.keystore)
gradle assembleDebug

# 5. Run Android Lint (slower; use when specifically auditing lint/manifest issues)
gradle :app:lintDebug
```

### Build & Deployment Details
- **Debug Signing:** `app/build.gradle.kts` `debugConfig` signs using `${rootDir}/debug.keystore` (`androiddebugkey` / `android`). Keep `debug.keystore` and `debug.keystore.base64` untouched.
- **Release Signing:** Uses `KEYSTORE_PATH` (default `${rootDir}/my-upload-key.jks`), `STORE_PASSWORD`, `keyAlias = "upload"`, `KEY_PASSWORD` via environment variables.
- **No Cloud Backend Provisioning Needed:** `googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }` and `googleServices.missing.passthrough=true` allow offline builds without `google-services.json`. `.env.example` defines no active API keys.

---

## 8. Conventions & Code Style

- **File Organization:**
  - `core/`: Cross-cutting pure-Kotlin/framework utilities (`CrashGuard`, `DiagLog`, `ErrorCauseClassifier`, `LocaleHelper`, `LogPrivacyScrubber`).
  - `data/`: Models (`data/model/`), Room DAOs (`data/dao/`), `db/`, and specialized repositories (`repository/`, `backup/`, `fargallery/`, `files/`, `health/`).
  - `security/`: All cryptographic, authentication, biometric, disguise, EXIF, and ephemeral sharing logic.
  - `viewmodel/`: `VaultViewModel` delegates all logic to focused domain delegate classes (e.g., `VaultSessionDelegate.kt`) injected via `VaultViewModelDelegates.kt`.
  - `ui/`: Strict separation of `screens/` (feature folders like `vault/`, `settings/`, `filemanager/`, `errorlog/`, `cover/`), `components/`, `player/`, `theme/`, `thumbs/`, `util/`.
- **UI & Theme Rules:** Always read colors via `VColor.*` and spacing/radii/min-touch (`48.dp`) via `Dimens.*`; never hardcode hex strings or ad-hoc `dp` touch targets in screens. Attach `Modifier.testTag("snake_case_name")` to interactive buttons, inputs, and cards for UI/Robolectric testing.
- **Settings Integrity:** All toggleable user preferences belong in `PinSecurityManager` / `MiniAppStateStore` and should be mirrored in `SettingsRegistry.kt` to avoid contradictory/dead toggles.
- **Privacy Logging Rule:** Never pass filenames, `content://` or `vblob://` URIs, HTTP URLs, PINs, or emails into `DiagLog` or `ErrorLogRepository` without routing through `LogPrivacyScrubber.scrub(...)`.
- **Kotlin Style:** `kotlin.code.style=official` (`gradle.properties`); sealed interfaces/classes for UI states (`Outcome<T>`, `DryRunVerificationState`, `Screen`, `VerificationResult`).

---

## 9. Known Issues, TODOs & Tech Debt

- **Explicit Code Comments (`TODO` / `FIXME` / `HACK` / `XXX`):** `0` found across `app/src` via recursive `grep`.
- **Oversized Source Files (>500 lines):** Several UI and delegate files exceed the 500-line modularity threshold and are hard to navigate:
  - `ui/screens/filemanager/FileManagerScreen.kt` (`793` lines) & `FileManagerDialogsAndSheets.kt` (`785` lines)
  - `ui/screens/settings/SettingsExtraCategoriesSection.kt` (`759` lines) & `SettingsScreen.kt` (`629` lines)
  - `viewmodel/VaultMediaLibraryDelegate.kt` (`1053` lines), `VaultBackupDelegate.kt` (`727` lines), `VaultMediaOpsDelegate.kt` (`602` lines), & `VaultViewModel.kt` (`618` lines)
  - `ui/screens/FarGallerySettingsScreen.kt` (`707` lines) & `data/fargallery/FarGallerySyncRepository.kt` (`677` lines)
  - `ui/screens/PhotoMarkupScreen.kt` (`635` lines) & `PhotoViewerScreen.kt` (`562` lines)
  - `data/db/VaultDatabase.kt` (`691` lines)
- **Incomplete Urdu RTL / String Localization:** `res/values/strings.xml` and `res/values-ur/strings.xml` contain only 85 lines (~65 string entries: app titles, cover labels, nav tabs, 12 settings category names, auto-lock strings). Most unlocked screens (`DiagnosticsScreen`, `ErrorLogScreen`, `FileManagerScreen`, `FarGallerySettingsScreen`, `SecretWalletScreen`, dialog bodies) still hardcode English strings directly in Composables.
- **Room Schema Export & Migration Coverage:** `VaultDatabase` sets `exportSchema = false` (no exported JSON schema history on disk for automated `MigrationTestHelper` verification) and migrations start at `9 -> 10` with `.fallbackToDestructiveMigration(dropAllTables = false)` (`VaultDatabase.kt` lines 66, 580–592).
- **Duplicate/Unused Gradle Catalog & Build Entries:** `gradle/libs.versions.toml` and commented lines in `app/build.gradle.kts` still retain `firebase-*`, `retrofit`, `okhttp`, `moshi`, `play-services-location`, `navigation-compose`, and `datastore-preferences` alongside `google-services` and `secrets` plugins (`googleServices.missing.passthrough=true`), increasing configuration surface area for an offline-only app.
- **Typography Font Weight Limitation:** `Theme.kt` lines 37–41 construct `FontFamily` instances with a single static `FontWeight.Normal` `.ttf` per family (`plus_jakarta_sans.ttf`, `inter.ttf`, `playfair_display.ttf`, `space_grotesk.ttf`, `jetbrains_mono.ttf`), so Compose synthesizes bold weights rather than rendering true Bold/SemiBold font files.
- **Test-Environment Key Fallback in Production Cipher Singletons:** `MasterVaultCipher` and `SecretWalletCrypto` catch any `KeyStore` exception and fall back to a static SHA-256 derived `SecretKeySpec` (`MasterVaultCipher.kt` lines 105–110, `SecretWalletCrypto.kt` lines 53–58) so JVM unit tests work. While convenient for Robolectric/JVM tests, in production a transient AndroidKeyStore failure would silently fall back to the deterministic key unless KeyStore availability is strictly enforced outside tests (`⚠️ UNCLEAR — verify if intentional for hardware-less emulators`).
- **Pre-Unlock `.spool` Cleartext Fallback:** `PreUnlockCrashSpool.writeSpoolRecord` falls back to writing scrubbed plaintext JSON if `MasterVaultCipher.sealText` throws during an unstable crash/OOM state (`PreUnlockCrashSpool.kt` lines 88–92).

---

## 10. Open Areas for Improvement

### 🚀 New Feature Ideas
1. **Selective Vault-Pack Export (By Album / Date Range / Tag):** Extend `VaultBackupDelegate` and `BackupManager` (`VBK3`) so users can export individual albums or date windows (`.vaultpack`) instead of only full-vault exports.
2. **Error Log Auto-Watchdog & Low-Space Alerting:** Hook `ErrorLogDelegate` + `StorageWatcher` + `VaultMaintenanceJobService` to automatically log low-storage or repeating playback codec failures with actionable quick-fix deep links (e.g., jumping straight to `StorageAnalyzer` or `Diagnostics`).
3. **Interactive Vault Search Filter Builder UI:** Expose `SearchParser` operators (`type:`, `tag:`, `before:`, `after:`, `fav:`, `large:`) in `GlobalSearchSheet.kt` as tappable token pills rather than requiring users to type query syntax manually.
4. **Encrypted PDF Multi-Signature / Redaction Stamp:** Extend `PhotoMarkupScreen.kt`'s blur/mosaic/draw tools or `PdfViewerScreen.kt` to allow annotating/redacting PDF pages before sharing via `EphemeralShareBridge`.

### ✨ Existing-Feature Enhancements
5. **Full String Resource Externalization for Urdu (`values-ur`):** Move hardcoded UI strings out of `ErrorLog*`, `FileManager*`, `Diagnostics*`, `FarGallerySettingsScreen`, and `SecretWalletScreen` into `res/values/strings.xml` + `res/values-ur/strings.xml` so Urdu RTL mode translates the entire app end-to-end.
6. **Hardware vs. Test Keystore Strict Mode Flag:** Guard the deterministic fallback key in `MasterVaultCipher` and `SecretWalletCrypto` behind a debug/test check (`BuildConfig.DEBUG` or injectable `KeyProvider`), refusing silent downgrade to static keys on release builds when `AndroidKeyStore` is locked.
7. **Error Log Retention & Grouping Rules:** Add user-configurable retention count/age (currently fixed at `MAX_RETAINED_ENTRIES = 500` and `15m` non-fatal dedup window in `ErrorLogRepository.kt`) and allow grouping by `fingerprint` across days instead of only a 15-minute window.

### 🎨 UI Polish Opportunities
8. **True Multi-Weight Typography Assets:** Bundle SemiBold/Bold `.ttf` weights for `Inter` and `Plus Jakarta Sans` via `font-util` and map them in `Theme.kt` (`FontWeight.Medium`, `FontWeight.SemiBold`, `FontWeight.Bold`) to eliminate synthetic bolding on high-DPI displays.
9. **RTL Audit of Canvas & Directional Icons:** Audit custom `Canvas` gauges, seek bars, waveform scrubbing (`AudioWaveformCanvas.kt`), and remaining directional `Icons.Default.Arrow*` usages to ensure `Icons.AutoMirrored.*` and mirrored RTL Canvas drawing when `LocalLayoutDirection.current == LayoutDirection.Rtl`.

### 🧭 UX Flow Improvements
10. **Settings Deep-Link Search Results:** Currently filtering in `SettingsScreen.kt` expands matching category hubs inline; tapping a search result could auto-scroll smoothly (`LazyListState.animateScrollToItem`) directly to the matched sub-card and highlight it briefly.
11. **Guided Onboarding Recovery Verification:** Require or encourage setting an encrypted `.vbk2` recovery passphrase (or backup reminder cadence) inside `FirstTimeSetupDialog.kt` / `GalleryChecklistScreen.kt` so users don't discover forgotten PINs without backups.

### 🐛 Likely Bug Fixes
12. **Room Schema Export & Migration Validation Tests:** Set `exportSchema = true` in `VaultDatabase.kt` (configuring KSP `room.schemaLocation`) and add a Robolectric schema migration test covering `9 -> 10` through `18 -> 19` to catch any drift between `@Entity` definitions and raw SQL `MIGRATION_*` statements.
13. **Prevent Large Crash Spool Retention on Repeated OOMs:** When an `OutOfMemoryError` crashes the app repeatedly, `PreUnlockCrashSpool` allocates JSON/regex buffers up to 12 KB; add a minimal OOM fast-path avoiding large `Regex` scans inside `UncaughtExceptionHandler`.

### ⚡ Performance & Code-Quality Wins
14. **Decompose >600-Line Screens & Delegates:** Split `FileManagerScreen.kt` (`790` lines), `SettingsExtraCategoriesSection.kt` (`759`), `FarGallerySyncRepository.kt` (`679`), and `VaultBackupDelegate.kt` (`725`) into smaller composable/service files (<400 lines) for faster incremental Kotlin compilation and cleaner code reviews.
15. **Prune Dead Dependencies & Plugins from `app/build.gradle.kts`:** Clean up unused Firebase BOM / commented networking catalog references (or isolate them) if the app remains strictly 100% offline, reducing build script complexity.

---

## 11. Quick-Reference Cheat Sheet

| If you want to change… | Look at… |
|---|---|
| App ID, SDK versions, dependencies | `/app/build.gradle.kts`, `/gradle/libs.versions.toml` |
| App name / Urdu translations | `/app/src/main/res/values/strings.xml`, `/app/src/main/res/values-ur/strings.xml`, `/metadata.json` |
| Permissions, disguises, widget, QS tile | `/app/src/main/AndroidManifest.xml` |
| App boot, CrashGuard, Coil setup | `/app/src/main/java/com/example/VaultApplication.kt` |
| Activity lifecycle, edge-to-edge, PiP, sensors | `/app/src/main/java/com/example/MainActivity.kt` |
| Screen routing & backstack | `/app/src/main/java/com/example/AppNavigation.kt`, `/app/src/main/java/com/example/viewmodel/VaultRoutes.kt`, `/app/src/main/java/com/example/viewmodel/VaultSessionDelegate.kt` |
| Bottom bar, NavigationRail, TopAppBar | `/app/src/main/java/com/example/ui/screens/VaultMainScreen.kt`, `/app/src/main/java/com/example/ui/screens/vault/VaultMainChrome.kt`, `/app/src/main/java/com/example/ui/screens/vault/VaultMainScaffoldParts.kt` |
| Theme colors, palettes, typography, spacing | `/app/src/main/java/com/example/ui/theme/Color.kt`, `VaultPalette.kt`, `Theme.kt`, `Dimens.kt` |
| PIN hashing, lockouts, security toggles | `/app/src/main/java/com/example/security/PinSecurityManager.kt`, `PinHasher.kt`, `SettingsRegistry.kt` |
| `vblob://` AES-GCM encryption & `v1n:` sealing | `/app/src/main/java/com/example/security/MasterVaultCipher.kt`, `SecretWalletCrypto.kt` |
| Room DB tables & SQL migrations | `/app/src/main/java/com/example/data/db/VaultDatabase.kt`, `/app/src/main/java/com/example/data/model/*` |
| ViewModel state & business delegates | `/app/src/main/java/com/example/viewmodel/VaultViewModel.kt`, `VaultViewModelDelegates.kt` |
| Private File Manager, ZIP, Text Editor | `/app/src/main/java/com/example/ui/screens/filemanager/*`, `/app/src/main/java/com/example/data/files/*`, `/app/src/main/java/com/example/data/repository/FileOperationRepository.kt` |
| Far-Gallery Protocol v1, SAF Sync & Sheet | `/app/src/main/java/com/example/integration/FarGalleryIntegrationContract.kt`, `/app/src/main/java/com/example/data/fargallery/FarGallerySyncRepository.kt`, `/app/src/main/java/com/example/ui/components/FarGalleryTransferSheet.kt`, `/app/src/main/java/com/example/ui/screens/FarGallerySettingsScreen.kt` |
| Offline Error Log, Scrubbing & Crash Spool | `/app/src/main/java/com/example/core/LogPrivacyScrubber.kt`, `PreUnlockCrashSpool.kt`, `ErrorCauseClassifier.kt`, `/app/src/main/java/com/example/data/repository/ErrorLogRepository.kt`, `/app/src/main/java/com/example/ui/screens/errorlog/ErrorLogScreen.kt` |
| Backups (`.vbk2` / `.vaultpack`) & Dry-Run | `/app/src/main/java/com/example/data/backup/BackupManager.kt`, `BackupDryRunVerifier.kt`, `BackupModels.kt` |
| Settings Hub categories | `/app/src/main/java/com/example/ui/screens/SettingsScreen.kt`, `/app/src/main/java/com/example/ui/screens/settings/SettingsExtraCategoriesSection.kt` |
| Cover mini-app prefs & PDF/doc notes | `/app/src/main/java/com/example/data/prefs/MiniAppStateStore.kt` |

---

## How to Use This Document

Read sections 1–6 for context, then jump to section 10 to pick an improvement area.
