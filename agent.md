# SIM Service — Architecture & Codebase Guide (`agent.md`)

> Complete single-read technical reference for zero-context engineers and AI agents. Every file path, symbol, entity field, color token, test count, and build command below is verified against the repository on disk.

---

## 1. Project Overview

- **App Name:** `SIM Service` (`app/src/main/res/values/strings.xml` `@string/app_name`; `settings.gradle.kts` `rootProject.name`; `metadata.json` `"name"`). Unlocked vault header title is `"Private Vault"`.
- **Package / Application ID:** Namespace `com.example` (`app/build.gradle.kts`), `applicationId = "com.aistudio.simvault.pzxyvw"`, `minSdk = 26` (Android 8.0), `targetSdk = 36`, `compileSdk = 36` (`minorApiLevel = 1`), `versionCode = 1`, `versionName = "1.0"`.
- **One-Line Description:** Offline-first, disguised native Android privacy vault featuring 5 selectable launcher covers, AES-256-GCM 64 KB chunked media encryption (`vblob://`), a hierarchical Private File Manager, Far-Gallery protocol v1 + SAF sync, an incognito Private Browser, a TOTP Secret Wallet, and an offline privacy-scrubbed Error Log suite.
- **Long Description:** To casual observers and OS launcher inspections, **SIM Service** presents itself as a working carrier utility (default `.AliasSimService` showing dual-SIM Jazz/Zong diagnostics and SIM Toolkit actions) and can camouflage its launcher icon and initial screen as Calculator (`.AliasCalculator`), My Notes (`.AliasNotes`), Weather (`.AliasWeather`), or Clock (`.AliasClock`). Entering the configured secret trigger (helpline PIN dialog in SIM Service, `PIN=` in Calculator, long-press in Notes/Weather, or 4-tap on seconds in Clock) unlocks an `AndroidKeyStore`-backed workspace (`vblob://` 64 KB AES-256-GCM files streamed purely in RAM into Coil and Media3 ExoPlayer with zero plaintext temp files on disk). Inside the vault are a 9-tab gallery/workspace shell, virtual directories with ZIP/text/PDF/APK tools, a CameraX camera/document scanner/QR 2FA reader, an in-memory `WebView` with HTTPS-only upgrades and tracker blocking, an encrypted Secret Wallet with RFC 6238 TOTP codes, hardened Far-Gallery protocol v1 + SAF auto-import with RAM-only EXIF scrubbing, `.vbk2` / `.vaultpack` (`VBK3`) backups, English LTR + Urdu RTL mirroring, an isolated Decoy PIN session, and offline crash/error diagnostics.
- **Problem It Solves & Target Users:** Built for privacy-conscious Android users (including Pakistani telecom SIM branding for the Jazz/Zong cover and full Urdu RTL localization) who require plausible deniability, anti-shoulder-surfing defenses, and recoverable encrypted local storage without cloud accounts, telemetry, or network-dependent vaults.
- **Current Stage:** **Feature-complete Pre-Production / Release Candidate** — `411` Kotlin files under `app/src/main/java` (all `< 500` lines each), `72` JVM/Robolectric test files (`307` `@Test` functions) passing, Room schema `v21` (with exported JSON schema in `app/schemas/`), `872/872` English/Urdu string parity, and `0` `TODO`/`FIXME`/`HACK`/`XXX` comments.

### Repo Layout at a Glance

```text
/
├── app/
│   ├── build.gradle.kts                         # Android app config, signingConfigs, Compose/KSP/Secrets, dependencies
│   ├── proguard-rules.pro                       # ProGuard/R8 rules (`isMinifyEnabled = true`, `isShrinkResources = true` in release)
│   └── src/
│       ├── main/
│       │   ├── AndroidManifest.xml              # Permissions, FileProvider, 5 disguise activity-aliases, widget, QS tile, JobServices
│       │   ├── java/com/example/
│       │   │   ├── (root) (4 files)             # VaultApplication, MainActivity, AppNavigation, AppNavigationRoutes
│       │   │   ├── core/ (11 files)             # CrashGuard, DiagLog, ErrorBreadcrumbTracker, ErrorCauseClassifier, LogPrivacyScrubber, PreUnlockCrashSpool, DeviceRuntimeSnapshot, LocaleHelper, DispatcherProvider, PanicController, ContextExt
│       │   │   ├── data/ (68 files)
│       │   │   │   ├── background/ (3)          # VaultMaintenanceJobService (+ Scheduler), ProactiveHealthWatcher, FarGallerySyncJobService (+ Scheduler)
│       │   │   │   ├── backup/ (4)              # BackupManager (V1/VBK2/VBK3 + strict PBKDF2-SHA256 & selective export), BackupDryRunVerifier, BackupJsonSerializer, BackupModels (BackupArchiveSanitizer, BackupExportFilter)
│       │   │   │   ├── dao/ (16)                # Room DAOs for all 19 entities (incl. PersonalRecordDao)
│       │   │   │   ├── db/ (4)                  # VaultDatabase (v21), VaultDatabaseMigrations, VaultDatabaseMajorMigrations (incl. MIGRATION_20_21), DbGuard
│       │   │   │   ├── duplicate/ (1)           # DuplicateFinder (2-stage size + 1 MB head/tail SHA-256)
│       │   │   │   ├── fargallery/ (2)          # FarGallerySyncRepository, FarGallerySyncHelpers
│       │   │   │   ├── files/ (3)               # FileFormatHelper, VaultArchiveEngine (ZIP), VaultTextFileOps
│       │   │   │   ├── health/ (2)              # VaultHealthAuditor, VaultHealthModels / StorageAnalyzerCalculator
│       │   │   │   ├── model/ (21)              # Room @Entity models, FTS4, SmartTagEngine, Wallet/Vault enums, PersonalRecordPayload (incl. backMediaId)
│       │   │   │   ├── personal/ (2)            # PersonalVCardCodec, PersonalHubPdfExporter (+ PersonalJournalGrouper)
│       │   │   │   ├── prefs/ (1)               # MiniAppStateStore (cover mini-apps, browser tabs, PDF notes, pinned dirs)
│       │   │   │   ├── repository/ (9)          # VaultRepository + storage/import/creation/scanner delegates, EncryptedPdfRedactionSaver, FileOperationRepository, VaultDirectoryRepository, ErrorLogRepository
│       │   │   │   ├── search/ (1)              # SearchParser (type:, tag:, before:, after:, fav:, large:)
│       │   │   │   └── storage/ (1)             # StorageWatcher (SAF root availability monitor)
│       │   │   ├── integration/ (1 file)        # FarGalleryIntegrationContract (protocol v1 parser & result constants)
│       │   │   ├── security/ (34 files)         # MasterVaultCipher, SecureTempFiles, SecurityTestHooks, VaultCryptoException, VaultCustomizationStore (typed preferences, hue/corner/density, tab order, folder privacy, cover branding, watermark/export defaults, panic/haptics), PinSecurityManager, PinHasher, PinAuthDelegate, LockoutPolicy, AutoLockPolicy, AutoWipePolicy, BackupReminderPolicy, DecoyGate, BiometricHelper, BiometricCryptoManager, SecretWalletCrypto, TotpGenerator, OtpMigrationParser, QrCodeDecoder, QrPayloadAndTables, QrReedSolomon, DisguiseLauncherManager, DisguiseShortcutSync, EncryptedMediaBridge, EphemeralShareBridge, ExifSanitizer, IntruderCaptureManager, SensitiveClipboardManager, BrowserAdBlocker, SettingsRegistry, VaultLockTileService, VerifiedSourceCleaner, WalletHealthAnalyzer, SecurityModels
│       │   │   ├── ui/ (215 files)
│       │   │   │   ├── components/ (31)         # Shared sheets (FarGalleryTransferSheet, VaultShareImportSheet, UnifiedFilterSheet, FolderActionSheets), AudioMiniPlayerBar, ClipboardGuardPill, PrivacyCurtainOverlay, ScrollStore, TransientMessenger, VaultErrorBanner, VaultGraphicsWidgets (Canvas storage donut, health gauge, live EQ bars), ImportProgressDialog, WatermarkOverlay
│       │   │   │   ├── player/ (24)             # Media3 ExoPlayer & AudioPlaybackController, AudioWaveformCanvas (RTL-mirrored), GestureHUD, LoopController, LrcParser, SubtitleParser, PlayerEqualizerManager, VideoTrimDialog, VoiceRecorderDialog
│       │   │   │   ├── screens/ (147)           # 5 covers + cover/, PinEntry + pin/, Onboarding + onboarding/, VaultMain + vault/ (incl. GlobalSearchFilterBuilder), Settings + settings/ (incl. AppearanceCustomizationSection, VaultCustomizationHubSections, VaultSecurityPrivacyCustomizationCards, SettingsHubLayout, SettingsBackupScopeSelector, DisguiseTriggerPracticeDialog), FileManager + filemanager/, ErrorLog + errorlog/ (incl. ErrorLogBadges, ErrorLogRetentionDialog), FarGallerySettings*, Diagnostics*, Duplicates*, SecretWallet + wallet/, PrivateCamera + camera/, PrivateBrowser + browser/, Encrypted PDF Studio (pdfstudio/: Merge, Split, Organize/Rotate, Photos-to-PDF), Photo/Video/Audio/Note/Pdf (incl. PdfViewerLoader, PdfRedactionEngine, PdfRedactionUi, PdfRedactionBatchControls) & PhotoMarkup + markup/
│       │   │   │   ├── theme/ (9)               # Color, VaultPalette, Dimens, Theme, VaultTypography, Type, Motion, VaultMotionEffects, VaultThemeComponents
│       │   │   │   ├── thumbs/ (3)              # ThumbnailGenerator, ThumbnailImage, ThumbnailPolicy
│       │   │   │   └── util/ (4)                # A11yUtils, CalculatorEngine, FormatUtils, Haptics
│       │   │   ├── viewmodel/ (26 files)        # VaultViewModel, VaultRoutes, VaultViewModelWiring, VaultViewModelDelegates + 12 domain delegates & helpers
│       │   │   └── widget/ (1 file)             # DisguiseGlanceWidgetProvider (AppWidgetProvider)
│       │   └── res/
│       │       ├── drawable/                    # Vector icons, adaptive FG/BG layers, refined widget drawables, Obsidian Aurora raster artworks (img_*)
│       │       ├── font/                        # 6 bundled Google Font .ttf files (incl. noto_naskh_arabic.ttf)
│       │       ├── layout/                      # widget_disguise_glance.xml
│       │       ├── mipmap-*/                    # Adaptive launcher icons for all 5 disguise aliases + fallback PNGs
│       │       ├── values/                      # colors.xml, strings.xml (872 strings — English, 100% parity incl. Personal Hub dual scans/PDF exports/next-expiry, PDF stamps/redo, backup dry-run & orphan audit preview, Vault dialogs, File Manager dialogs, Security/EXIF dialogs, Browser Shield, Cover, PDF Studio, Wallet, Camera/QR & Error Logs), themes.xml
│       │       ├── values-ur/                   # strings.xml (872 strings — Urdu RTL translations, 100% parity)
│       │       └── xml/                         # backup_rules.xml, data_extraction_rules.xml, disguise_widget_info.xml, file_paths.xml, shortcuts.xml
│       └── test/java/com/example/ (72 files)    # JUnit4 + Robolectric 4.16.1 suites (307 @Test methods, incl. NextPassComprehensiveTest & AppWideQualityAndHardeningTest)
├── build.gradle.kts                             # Top-level Gradle plugin declarations
├── settings.gradle.kts                          # Repositories & rootProject.name = "SIM Service"
├── gradle/libs.versions.toml                    # Central dependency & plugin Version Catalog
├── gradle.properties                            # -Xmx4g, configuration-cache=true, in-process Kotlin compiler
├── metadata.json                                # AI Studio metadata
├── .env.example                                 # Empty secrets placeholder template
├── README.md                                    # Project overview & quick build/test instructions
├── agent.md                                     # Self-contained codebase guide for AI agents
└── docs/FAR_GALLERY_VAULT_INTEGRATION_AUDIT.md  # Far-Gallery protocol v1 security/integration audit notes
```

---

## 2. Tech Stack

| Category | Technology / Library | Version (`gradle/libs.versions.toml`) | Notes |
|---|---|---|---|
| **Language & JVM** | Kotlin / Java | Kotlin `2.2.10` / Java `11` bytecode | `compileOptions` Java 11; AGP built-in Kotlin support |
| **Build System** | Android Gradle Plugin / KSP | AGP `9.1.1` / KSP `2.3.6` | `compileSdk = 36.1`, `minSdk = 26`, `targetSdk = 36`; configuration cache + build cache enabled |
| **UI Toolkit** | Jetpack Compose + Material 3 | Compose BOM `2024.09.00` | `material-icons-core`, `material-icons-extended`, custom `VaultTheme` + `VColor` tokens |
| **Activity & Lifecycle** | `activity-compose`, `lifecycle-runtime-*` | `1.10.1` / `2.8.7` | `MainActivity : FragmentActivity()` for `BiometricPrompt`, `enableEdgeToEdge()`, PiP |
| **Concurrency & State** | `kotlinx-coroutines-core/android` + `StateFlow` | `1.10.2` | Manual constructor/delegate wiring via `VaultViewModelWiring` & `VaultViewModelDelegates` |
| **Navigation** | Custom Sealed State Stack (`Screen` + `VaultSessionDelegate`) | — | `AnimatedContent` with `vaultRouteTransitionSpec`; `navigation-compose` (`2.8.9`) commented out |
| **Database** | AndroidX Room (`room-runtime`, `room-ktx`, KSP `room-compiler`) | `2.7.0` | `sim_vault_database.db` (v21), 19 entities incl. `VaultMediaFts` (FTS4) & `PersonalRecordEntity` |
| **Preferences** | `android.content.SharedPreferences` | Framework SDK | `vault_security_prefs`, `vault_miniapp_state_prefs`, `crash_guard` (`datastore-preferences` commented out) |
| **Security & Crypto** | `AndroidKeyStore`, `PBKDF2WithHmacSHA256`, `androidx.biometric` | `1.1.0` | 64 KB chunked AES-256-GCM (`VBLB`), `v1n:` note/log sealing, `v1:` wallet/personal-record sealing |
| **Media Playback** | AndroidX Media3 (`exoplayer`, `ui`, `session`) | `1.5.1` | Custom `VaultMediaDataSource` (`EncryptedMediaBridge.kt`) decrypting `vblob://` byte ranges in RAM |
| **Camera Capture** | CameraX (`core`, `camera2`, `lifecycle`, `view`) | `1.5.0` | Intruder front-camera capture, Private Camera, PDF scanner, pure-Kotlin `QrCodeDecoder` |
| **Image Loading** | Coil Compose (`io.coil-kt:coil-compose`) | `2.7.0` | `CachePolicy.DISABLED` disk cache + custom `VaultBlobCoilFetcher` for `vblob://` & `.vthumb` |
| **Storage & PDF** | `androidx.documentfile` + `android.graphics.pdf.PdfRenderer` | `1.0.1` / Framework | SAF `DocumentFile` persisted permissions; framework PDF page rendering |
| **Typography** | 6 bundled `.ttf` Google Fonts (`res/font/` + `VaultTypography.kt`) | Static assets | Plus Jakarta Sans, Inter, Playfair Display, Space Grotesk, JetBrains Mono, Noto Naskh Arabic (strict native family slots + Urdu script pairing) |
| **Testing** | JUnit4 (`4.13.2`), Robolectric (`4.16.1`), `kotlinx-coroutines-test` (`1.10.2`), `androidx.test:core` (`1.6.1`), `ui-test-junit4` | — | 72 test files, 307 `@Test` functions (`@Config(sdk = [36])`, `isIncludeAndroidResources = true`) |
| **Offline-Only** | Network, location & Firebase dependencies pruned | — | Unused Retrofit/OkHttp/Moshi/Location/Accompanist/Firebase entries removed from catalog & Gradle |

---

## 3. Architecture

### High-Level Architecture Diagram

```text
┌────────────────────────────────────────────────────────────────────────────┐
│                           Android OS Entry Points                          │
│  MainActivity (FragmentActivity)   DisguiseGlanceWidgetProvider (Widget)   │
│  VaultLockTileService (QS Tile)    VaultMaintenanceJob / FarGallerySyncJob │
└───────────────────────────────┬────────────────────────────────────────────┘
                                │ intents, lifecycle, sensors, state
                                ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                       UI Layer (Jetpack Compose / M3)                      │
│  AppNavigation ──► AnimatedContent(vaultRouteTransitionSpec)               │
│   ├── Disguise Covers: SimCover, CalculatorCover, NotesCover, Weather, Clock
│   ├── Auth / Setup:    PinEntryScreen, FirstTimePermissionsScreen          │
│   ├── Shell:           VaultMainScreen (NavRail >=Medium / FloatingBar)    │
│   └── Feature Suites:  FileManager, StorageAnalyzer, FarGallery, ErrorLog,   │
│                        Diagnostics, Duplicates, SecretWallet,              │
│                        PrivateCamera, PrivateBrowser, Viewers/Players/Edit │
└───────────────────────────────┬────────────────────────────────────────────┘
                                │ observes StateFlows / invokes facade actions
                                ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                  ViewModel Layer (MVVM + Delegate Composition)             │
│  VaultViewModel ──► VaultViewModelWiring ──► VaultViewModelDelegates       │
│   ├── Session & Nav:   VaultSessionDelegate (screenBackStack, Decoy, Lock) │
│   ├── Library & Ops:   VaultMediaLibraryDelegate, VaultMediaOpsDelegate    │
│   ├── Suites:          VaultFileManagerDelegate, VaultFarGalleryDelegate,  │
│   │                    ErrorLogDelegate, VaultNotesAndMiniAppsDelegate     │
│   ├── Search & Audit:  VaultFilterAndSearchDelegate, VaultSettingsAndAudit │
│   └── Recovery:        VaultBackupDelegate, VaultHealthAndDbDelegate       │
└───────────────────────────────┬────────────────────────────────────────────┘
                                │ suspend calls & Flow<T>
                                ▼
┌────────────────────────────────────────────────────────────────────────────┐
│                        Data, Security & Storage Layer                      │
│  Repositories: VaultRepository (+ 4 delegates), FileOperationRepository,   │
│                VaultDirectoryRepository, FarGallerySyncRepo, ErrorLogRepo  │
│  Engines:      BackupManager (V1/VBK2/VBK3), DuplicateFinder, HealthAudit  │
│  Storage/Sec:  VaultDatabase (Room v20, 18 entities), DbGuard,             │
│                MasterVaultCipher (VBLB 64KB AES-GCM, v1n:), SecretWallet   │
│                Crypto (v1:), PinSecurityManager, PreUnlockCrashSpool       │
└────────────────────────────────────────────────────────────────────────────┘
```

### Architectural Patterns
- **MVVM + Delegate Facade (`VaultViewModel`):** `VaultViewModel` (`484` lines) exposes reactive `StateFlow` streams and UI action methods, delegating implementation across `VaultViewModelWiring` and 12 focused domain delegates + helpers in `com.example.viewmodel.*` (each strictly under `500` lines).
- **Custom Sealed Stack Routing (`Screen` + `VaultSessionDelegate`):** Instead of Navigation Compose routes, `VaultSessionDelegate` manages `_currentScreen: MutableStateFlow<Screen>` and `screenBackStack`. Returning/locking to any disguise cover forces `EnterTransition.None togetherWith ExitTransition.None` inside `vaultRouteTransitionSpec` (`AppNavigationRoutes.kt`) so no vault frame lingers on screen. All secondary screens attach `BackHandler`.
- **RAM-Only Encrypted Media Streaming (`vblob://`):** `MasterVaultCipher` writes a 28-byte `"VBLB"` header (`chunkSize = 65536`, `plaintextLength`, 12-byte base nonce) followed by per-chunk AES-256-GCM frames (`chunkIndex`-XORed IV + 8-byte AAD). `VaultBlobCoilFetcher` (Coil) and `VaultMediaDataSource` (Media3) in `EncryptedMediaBridge.kt` call `MasterVaultCipher.readSlice(...)` to decrypt requested byte ranges directly in RAM without creating plaintext cache files.
- **Unidirectional Flows & Debounced Filtering:** Room DAOs emit `Flow<List<...>>` streams combined in `VaultMediaLibraryDelegate` / `VaultViewModelDelegates` with decoy isolation (`isDecoyActive`), structured query operators (`SearchParser`), and UI paging (`pagedMediaWindow` slicing).

### Entry Points
- **`VaultApplication` (`app/src/main/java/com/example/VaultApplication.kt`):** Installs `CrashGuard` (JVM `UncaughtExceptionHandler` + `PreUnlockCrashSpool`), evaluates `SafeMode.active` (`>= 3` crashes in 2 minutes), purges legacy plaintext thumbnails and orphaned scratch files (`SecureTempFiles.purgeOrphanedScratchFiles`), schedules `VaultMaintenanceJobService`, and provides the Coil `ImageLoader` with `CachePolicy.DISABLED` and `VaultBlobCoilFetcher.Factory`.
- **`MainActivity` (`app/src/main/java/com/example/MainActivity.kt`):** Applies `LocaleHelper.wrapContext` in `attachBaseContext`, calls `enableEdgeToEdge()`, enables `FLAG_SECURE` + `setRecentsScreenshotEnabled(false)` (API 33+), parses `ACTION_SEND`/`ACTION_SEND_MULTIPLE` and Far-Gallery protocol v1 intents (`FarGalleryIntegrationContract`), emits `setResult` envelopes back to caller (`com.aistudio.fargallery.mnpxqv`), monitors screen-off and accelerometer flip/shake panic locks, manages PiP (`onUserLeaveHint`), and hosts `VaultTheme` + `AppNavigation`.

---

## 4. Features (Current)

| # | Feature | Summary | Status | Primary Files |
|---|---|---|---|---|
| 1 | Disguise Launcher Covers & Shortcuts | 5 functional disguise apps + launcher alias icons, widget & QS tile | ✅ Working | `SimCoverScreen.kt`, `CalculatorCoverScreen.kt`, `NotesCoverScreen.kt`, `WeatherCoverScreen.kt`, `ClockCoverScreen.kt`, `DisguiseLauncherManager.kt`, `DisguiseGlanceWidgetProvider.kt`, `VaultLockTileService.kt` |
| 2 | Authentication, Biometrics & Decoy | PBKDF2 PIN, Class-3 Biometric, shuffled pad, lockout, Decoy PIN, Intruder camera | ✅ Working | `PinEntryScreen.kt`, `PinSecurityManager.kt`, `PinHasher.kt`, `LockoutPolicy.kt`, `BiometricHelper.kt`, `IntruderCaptureManager.kt`, `IntruderLogsScreen.kt` |
| 3 | Encrypted Blob Vault (`vblob://`) & SAF | 64 KB AES-GCM internal blobs + encrypted `.vthumb` + optional SAF `.nomedia` | ✅ Working | `MasterVaultCipher.kt`, `EncryptedVaultStorageDelegate.kt`, `EncryptedMediaBridge.kt`, `ThumbnailGenerator.kt`, `VerifiedSourceCleaner.kt` |
| 4 | Multi-Tab Shell, Dashboard & Search | Adaptive NavRail / Floating Bar, Hero Storage, FTS4 + visual search filter builder | ✅ Working | `VaultMainScreen.kt`, `HomeScreenContent.kt`, `GlobalSearchSheet.kt`, `GlobalSearchFilterBuilder.kt`, `SearchParser.kt`, `UnifiedFilterSheet.kt` |
| 5 | Photos, Markup Studio & EXIF Scrub | Pager, zoom, slideshow, EXIF inspector/stripper, crop/tune/blur/mosaic | ✅ Working | `PhotoViewerScreen.kt`, `PhotoMarkupScreen.kt`, `PhotoSlideshowScreen.kt`, `ExifSanitizer.kt` |
| 6 | Video & Audio Suites (Media3) | ExoPlayer + SW fallback, gesture HUD, trim, PiP, Vinyl Audio + EQ + mini-bar | ✅ Working | `VideoPlayerScreen.kt`, `AudioPlayerScreen.kt`, `AudioPlaybackController.kt`, `AudioMiniPlayerBar.kt`, `PlayerEqualizerManager.kt`, `VoiceRecorderDialog.kt` |
| 7 | Private File Manager, ZIP, Text, PDF & APK | Virtual directory tree, batch conflict engine, ZIP, Text Editor, `PdfRenderer` + encrypted redaction, APK info, Storage Analyzer | ✅ Working | `FileManagerScreen.kt`, `FileOperationRepository.kt`, `VaultDirectoryRepository.kt`, `VaultArchiveEngine.kt`, `TextFileViewerScreen.kt`, `ZipArchiveViewerScreen.kt`, `PdfViewerScreen.kt`, `PdfRedactionEngine.kt`, `PdfRedactionUi.kt`, `EncryptedPdfRedactionSaver.kt`, `StorageAnalyzerScreen.kt` |
| 8 | Far-Gallery Protocol v1, SAF & Share | Protocol v1 `setResult` + SHA-256 read-back, `FarGalleryTransferSheet`, SAF WorkManager/Job sync | ✅ Working | `FarGalleryIntegrationContract.kt`, `FarGallerySyncRepository.kt`, `FarGalleryTransferExecutor.kt`, `FarGalleryTransferSheet.kt`, `FarGallerySettingsScreen.kt` |
| 9 | Private Camera, Doc Scanner & QR 2FA | CameraX capture, multi-page PDF scan, pure-Kotlin QR & `otpauth://` import | ✅ Working | `PrivateCameraScreen.kt`, `QrCodeDecoder.kt`, `OtpMigrationParser.kt` |
| 10 | Secret Wallet (TOTP) & Private Browser | AES-GCM (`v1:`) credentials, RFC 6238 TOTP, clipboard guard, incognito `WebView` | ✅ Working | `SecretWalletScreen.kt`, `SecretWalletCrypto.kt`, `TotpGenerator.kt`, `SensitiveClipboardManager.kt`, `PrivateBrowserScreen.kt`, `BrowserAdBlocker.kt` |
| 11 | Offline Error Log, Health & Duplicates | Encrypted crash spool + proactive health watchdog, scrubber, diagnostics, hash duplicate scan | ✅ Working | `ErrorLogScreen.kt`, `ErrorLogRepository.kt`, `PreUnlockCrashSpool.kt`, `ProactiveHealthWatcher.kt`, `VaultMaintenanceJobService.kt`, `LogPrivacyScrubber.kt`, `DiagnosticsScreen.kt`, `VaultHealthAuditor.kt`, `DuplicatesScreen.kt`, `DuplicateFinder.kt` |
| 12 | Encrypted Local Backups (`VBK2`/`VBK3`) | Strict SHA-256 PBKDF2 `.vaultpack` (`VBK3`) selective export & metadata (`VBK2`) restore + dry-run verifier | ✅ Working | `BackupManager.kt`, `BackupDryRunVerifier.kt`, `BackupJsonSerializer.kt`, `VaultBackupDelegate.kt`, `SettingsBackupScopeSelector.kt` |
| 13 | 12-Category Settings & Urdu RTL | Searchable settings (scroll-to-match + highlight), Obsidian Aurora studio, expanded English/Urdu RTL + `Noto Naskh Arabic` | ⚠️ Partial | `SettingsScreen.kt`, `SettingsHubLayout.kt`, `AppearanceStudioContent.kt`, `VaultTypography.kt`, `LocaleHelper.kt`, `res/values-ur/strings.xml` |

### Feature Details

#### 4.1 Disguise Launcher Covers & Shortcuts
- **Summary:** Five working utility covers switch both initial UI and launcher `<activity-alias>` icons, paired with a home widget and Quick Settings lock tile.
- **User-Facing Behavior:** Users see SIM Service diagnostics (Jazz/Zong helplines, carrier codes, STK launch), or—once `isExperimentalCoversEnabled` is turned on in Settings—a functional Calculator, Notes+checklists utility, multi-city Weather app, or Clock with Bedside Dial, Alarms, Timer, and Stopwatch. Each cover has a hidden unlock gesture (`PIN=` in Calculator, long-press in Notes/Weather, 4-tap on seconds in Clock, dial/helpline trigger in SIM Service).
- **Files / Components:** `SimCoverScreen.kt`, `ui/screens/cover/SimCoverSheets.kt`, `CalculatorCoverScreen.kt`, `ui/screens/cover/CalculatorCoverSheets.kt`, `NotesCoverScreen.kt`, `ui/screens/cover/NotesCoverDialogs.kt`, `WeatherCoverScreen.kt`, `ui/screens/cover/WeatherCoverArtwork.kt`, `WeatherCoverSheets.kt`, `ClockCoverScreen.kt`, `ui/screens/cover/ClockCoverDial.kt`, `ClockCoverTabs.kt`, `ClockTimerAndStopwatchTabs.kt`, `security/DisguiseLauncherManager.kt`, `DisguiseShortcutSync.kt`, `widget/DisguiseGlanceWidgetProvider.kt`, `security/VaultLockTileService.kt`.
- **Data / APIs:** `MiniAppStateStore` (`vault_miniapp_state_prefs`), `PinSecurityManager`, `PackageManager.setComponentEnabledSetting`, `AppWidgetProvider`, `TileService`.
- **Edge Cases & Limitations:** `PinSecurityManager.disguiseMode` forces `DisguiseMode.SIM_SERVICE` whenever `isExperimentalCoversEnabled == false`. Cover mini-app state is stored unencrypted in `vault_miniapp_state_prefs` intentionally so covers appear genuine before unlock.
- **Status:** ✅ Working

#### 4.2 Authentication, Biometrics, Decoy & Anti-Tamper
- **Summary:** Master 4–8 digit PIN, separate Decoy PIN, Class-3 Biometric, shuffled keypad, monotonic lockout, auto-wipe, and intruder capture.
- **User-Facing Behavior:** Users unlock via keypad (`PinEntryScreen`), opt into fingerprint/face unlock, enable keypad randomization, configure failed-attempt cooldowns or auto-wipe, trigger panic lock by shaking/flipping phone (`MainActivity.sensorListener`) or tapping QS Quick Lock tile, view unauthorized access photos (`IntruderLogsScreen`), or enter a Decoy PIN to present an isolated empty/decoy session.
- **Files / Components:** `PinEntryScreen.kt`, `ui/screens/pin/PinEntryComponents.kt`, `PinEntryKeypad.kt`, `PinSecurityManager.kt`, `PinHasher.kt`, `PinAuthDelegate.kt`, `LockoutPolicy.kt`, `AutoLockPolicy.kt`, `AutoWipePolicy.kt`, `DecoyGate.kt`, `BiometricHelper.kt`, `BiometricCryptoManager.kt`, `IntruderCaptureManager.kt`, `IntruderLogsScreen.kt`, `PrivacyCurtainOverlay.kt`.
- **Data / APIs:** `PBKDF2WithHmacSHA256` (`210,000` iterations, legacy SHA-256 auto-migration), `SystemClock.elapsedRealtime()`, `BiometricPrompt`, `CameraX`, `Room` (`intruder_events`, `security_audit_events`).
- **Edge Cases & Limitations:** Lockout timers persist monotonic + wall-clock deadlines plus duration (`KEY_LOCKOUT_DURATION_MS`) across reboots with a 5-minute (`300_000L` ms) wall-clock skew tolerance while preserving `KEY_FAILED_ATTEMPTS`. Release builds require a working `AndroidKeyStore` (no static fallback key); failures block `unlockVault()` and show a retryable `VaultErrorBanner` pre-unlock. Front-camera intruder capture requires runtime `CAMERA` permission.
- **Status:** ✅ Working

#### 4.3 Encrypted Blob Vault (`vblob://`) & SAF Storage Mode
- **Summary:** 64 KB random-access AES-256-GCM internal blobs with encrypted `.vthumb` thumbnails and optional SAF `.nomedia` folders.
- **User-Facing Behavior:** Imported photos, videos, audio, and docs are encrypted into `filesDir/encrypted_vault` and streamed in memory. Users can alternatively link external SAF folders, auto-generate `.nomedia`, migrate SAF items into encrypted storage (`EncryptedMigrationProgress`), or run verified source cleanup (`Copy -> Verify -> Delete` via `operation_journal`).
- **Files / Components:** `MasterVaultCipher.kt`, `EncryptedMediaBridge.kt`, `EncryptedVaultStorageDelegate.kt`, `VaultImportExportDelegate.kt`, `VaultSourceScannerDelegate.kt`, `VerifiedSourceCleaner.kt`, `ThumbnailGenerator.kt`, `ThumbnailImage.kt`, `ThumbnailPolicy.kt`.
- **Data / APIs:** `AndroidKeyStore` (`vault_master_blob_aes_key_v1`), `vault_media`, `vault_sources`, `operation_journal`, `androidx.documentfile`.
- **Edge Cases & Limitations:** Sharing externally creates a temporary file under `cacheDir/ephemeral_share/` via `EphemeralShareBridge`, which is overwritten and purged on lock/panic/startup, though external receiving apps keep copies they read.
- **Status:** ✅ Working

#### 4.4 Multi-Tab Vault Shell, Home Dashboard & Global Search
- **Summary:** Responsive 9-tab vault shell featuring a glassmorphic Home cockpit, storage breakdown, setup checklist, and structured FTS4 search.
- **User-Facing Behavior:** Users browse `Home`, `Gallery` (Photos/Videos + timeline grouping Day/Month/Year + sub-views), `Files`, `Albums`, and `Settings` (plus `Audio` & `Docs` via `NavigationRail` or dashboard shortcuts), customize Home dashboard cards, and search with operators (`type:`, `tag:`, `before:`, `after:`, `fav:`, `large:`) via either typed syntax or the bidirectional interactive visual chip bar (`GlobalSearchFilterBuilder`).
- **Files / Components:** `VaultMainScreen.kt`, `HomeScreenContent.kt`, `ui/screens/vault/HomeDashboardSections.kt`, `HomeQuickActionsAndChecklist.kt`, `VaultMainChrome.kt`, `VaultMainScaffoldParts.kt`, `VaultMediaPanes.kt`, `VaultAlbumsPane.kt`, `GlobalSearchSheet.kt`, `GlobalSearchEngine.kt`, `GlobalSearchFilterBuilder.kt`, `UnifiedFilterSheet.kt`, `data/search/SearchParser.kt`.
- **Data / APIs:** `VaultMediaItem`, `VaultMediaFts`, `SavedFilterViewEntity`, `VaultAlbumEntity`, `VaultMediaAlbumCrossRef`, `StorageAnalyzerCalculator`.
- **Edge Cases & Limitations:** `pagedMediaWindow` caps initial grid slices (e.g. 180 items with load-more) to keep Compose lazy grids smooth on huge vaults.
- **Status:** ✅ Working

#### 4.5 Photos, Markup Studio, Slideshow & EXIF Scrubbing
- **Summary:** High-res zoomable photo viewer, slideshow, non-destructive/destructive editor, redaction brush/blur/pixelate/mosaic, and EXIF GPS scrubber.
- **User-Facing Behavior:** Users swipe across `HorizontalPager`, pinch/double-tap zoom, run timed slideshows, inspect/strip EXIF location & camera tags in batches or single view, crop/rotate/adjust brightness-contrast-saturation, draw or pixelate/blur/mosaic sensitive regions, apply watermarks, and save encrypted copies or overwrite originals.
- **Files / Components:** `PhotoViewerScreen.kt`, `PhotoViewerBars.kt`, `PhotoViewerComponents.kt`, `PhotoSlideshowScreen.kt`, `PhotoMarkupScreen.kt`, `ui/screens/markup/*`, `security/ExifSanitizer.kt`, `ui/components/WatermarkOverlay.kt`.
- **Data / APIs:** `Coil`, `VaultBlobCoilFetcher`, `ExifInterface`, `MasterVaultCipher`.
- **Edge Cases & Limitations:** Very large raw bitmaps during markup editing are downsampled defensively (`PhotoMarkupScreen`) to avoid OOM crashes.
- **Status:** ✅ Working

#### 4.6 Video & Audio Suites (Media3)
- **Summary:** Hardware-accelerated ExoPlayer with software/compatibility fallback, gesture HUD, subtitles, chapters, video trimmer, and vinyl turntable Audio Player + EQ + mini-player.
- **User-Facing Behavior:** Video playback supports swipe-left/right brightness & volume, horizontal seek previews, playback speed/pitch, `.srt`/`.vtt` subtitles with timing offset, chapter bookmarks, clip trimming, PiP mode, and audio-track selection. Audio playback renders a spinning vinyl record (`AudioVinylArtwork` with Nano Banana 3 holographic center label & animated tonearm), 5-band Equalizer, LRC lyrics, loop ranges, waveform scrub, voice recorder, persistent bottom mini-player (`AudioMiniPlayerBar`), and automatic pause/mute on headphone unplug.
- **Files / Components:** `VideoPlayerScreen.kt`, `AudioPlayerScreen.kt`, `ui/player/*` (24 files incl. `AudioPlaybackController.kt`, `AudioPlayerComponents.kt`, `PlayerEqualizerManager.kt`, `VideoTrimDialog.kt`, `VoiceRecorderDialog.kt`, `LrcParser.kt`, `SubtitleParser.kt`), `ui/components/AudioMiniPlayerBar.kt`.
- **Data / APIs:** `androidx.media3` (`1.5.1`), `VaultMediaDataSource`, `playback_memory`, `media_bookmarks`, `AudioManager` / `Equalizer`.
- **Edge Cases & Limitations:** Animated vinyl spin and tonearm automatically pause/snap when `LocalReduceMotion` is active.
- **Status:** ✅ Working

#### 4.7 Private File Manager, ZIP, Text Editor, PDF & APK Inspector
- **Summary:** Hierarchical virtual directory manager (`vault_directories`), batch transfer WAL, ZIP viewer/creator, code/text editor, PDF notes/bookmarks + encrypted page redaction, APK inspector, and Storage Analyzer.
- **User-Facing Behavior:** Users navigate `/`, `/Downloads`, `/Documents`, `/Far-Gallery`, create nested folders, hide/pin/star folders, batch copy/move/delete/rename with conflict resolution (`OVERWRITE`/`SKIP`/`KEEP_BOTH`), inspect/extract/archive ZIP files (protected against ZIP-slip path traversal), edit plaintext/code (`TXT`, `MD`, `JSON`, `CSV`, `XML`, `LOG`) with line numbers & syntax tinting, view PDFs with saved page progress + per-page bookmarks/notes, redact sensitive regions directly on PDF pages (`Blackout`, `Pixelate`, `Blur`, `Ink Pen`, LIFO Undo / Clear Page, reusable `Header`/`Footer`/`Stamp` masks, and one-tap `All Pages` apply via `PdfRedactionBatchControls.kt`) and save encrypted redacted copies or overwrite originals (`vblob://`), inspect APK metadata, and analyze storage usage (`StorageAnalyzerScreen`).
- **Files / Components:** `ui/screens/filemanager/*` (11 files incl. `FileManagerScreen.kt`, `TextFileViewerScreen.kt`, `ZipArchiveViewerScreen.kt`, `StorageAnalyzerScreen.kt`), `PdfViewerScreen.kt`, `ui/screens/pdf/*` (`PdfRedactionEngine.kt`, `PdfRedactionUi.kt`, `PdfRedactionBatchControls.kt`, `PdfPageComponents.kt`, `PdfToolbarAndDialogs.kt`, `SerializedPdfController.kt`), `data/repository/EncryptedPdfRedactionSaver.kt`, `NoteViewerScreen.kt`, `data/files/*`, `data/repository/FileOperationRepository.kt`, `VaultDirectoryRepository.kt`.
- **Data / APIs:** `vault_directories`, `operation_journal`, `transfer_history`, `playback_memory` (`lastPdfPage`), `MiniAppStateStore` (PDF per-page notes/bookmarks), `PdfRenderer`, `android.graphics.pdf.PdfDocument`, `MasterVaultCipher`, `ZipInputStream`/`ZipOutputStream`.
- **Edge Cases & Limitations:** Editing files inside a ZIP creates updated archives atomically via `VaultArchiveEngine`; ultra-large text files are guarded against unbounded UI string allocation in `TextFileViewerScreen.kt`. PDF redaction renders and re-seals pages directly into `vblob://` via RAM-backed streams with zero plaintext temp PDFs on disk.
- **Status:** ✅ Working

#### 4.8 Far-Gallery Integration (Protocol v1, SAF & Share Bridge)
- **Summary:** Hardened fail-closed protocol v1 receiver with SHA-256 read-back verification, confirmation sheet, SAF folder auto-sync, and idempotent ledger.
- **User-Facing Behavior:** External gallery companion (`com.aistudio.fargallery.mnpxqv`) or share targets (`ACTION_SEND` / `SEND_MULTIPLE`) open `FarGalleryTransferSheet` or `VaultShareImportSheet` with optional RAM-only EXIF stripping and destination folder selection, or users configure recurring SAF folder profiles in `FarGallerySettingsScreen`.
- **Files / Components:** `integration/FarGalleryIntegrationContract.kt`, `data/fargallery/FarGallerySyncRepository.kt`, `FarGallerySyncHelpers.kt`, `data/background/FarGallerySyncJobService.kt`, `viewmodel/VaultFarGalleryDelegate.kt`, `FarGalleryTransferExecutor.kt`, `VaultShareImportHelper.kt`, `ui/components/FarGalleryTransferSheet.kt`, `VaultShareImportSheet.kt`, `ui/screens/FarGallerySettingsScreen.kt`, `FarGallerySettingsComponents.kt`.
- **Data / APIs:** `far_gallery_connections`, `far_gallery_sync_items`, `JobScheduler`, `Intent.setResult()`, `ExifSanitizer`.
- **Edge Cases & Limitations:** Transfers and pending shares are actively rejected when `isDecoyActive == true` (`AppNavigation.kt` lines 50–58) so external imports never leak into or expose a decoy session. Protocol result codes return per-item status (`STATUS_VERIFIED`, `STATUS_DUPLICATE_REUSED`, `STATUS_DECOY_BLOCKED`, `STATUS_VERIFY_FAILED`, etc.).
- **Status:** ✅ Working

#### 4.9 Private Camera, Document Scanner & QR 2FA Reader
- **Summary:** Encrypted CameraX capture, multi-page perspective/contrast PDF document scan, and offline QR / `otpauth://` importer.
- **User-Facing Behavior:** Users capture private photos directly into `vblob://`, scan multi-page documents enhanced into encrypted PDFs, or scan QR codes (`otpauth://` single or `otpauth-migration://` Google Authenticator batch exports) directly into Secret Wallet without internet or ML Kit dependencies.
- **Files / Components:** `PrivateCameraScreen.kt`, `ui/screens/camera/*`, `security/QrCodeDecoder.kt`, `QrPayloadAndTables.kt`, `QrReedSolomon.kt`, `OtpMigrationParser.kt`.
- **Data / APIs:** `CameraX` (`1.5.0`), `PdfDocument`, `VaultMediaCreationDelegate`.
- **Edge Cases & Limitations:** Requires runtime `CAMERA` permission; pure-Kotlin Reed-Solomon decoder targets clean flat QR framing (`CameraCaptureMode.QR_2FA`).
- **Status:** ✅ Working

#### 4.10 Secret Wallet (TOTP) & Private Browser
- **Summary:** AES-256-GCM sealed credential/TOTP safe paired with an incognito `WebView` featuring HTTPS-only, ad-block counters, and encrypted downloads.
- **User-Facing Behavior:** Users store logins, payment cards, Wi-Fi passwords, and secret notes (`SecretWalletCrypto`), generate passwords & RFC 6238 TOTP codes, copy secrets with auto-expiring clipboard pill (`ClipboardGuardPill`), launch Private Browser with Reader Mode, tracker blocking stats, autofill integration, optional session tab saving or wipe-on-lock, and direct downloads encrypted into `vblob://`.
- **Files / Components:** `SecretWalletScreen.kt`, `ui/screens/wallet/*`, `SecretWalletCrypto.kt`, `TotpGenerator.kt`, `WalletHealthAnalyzer.kt`, `SensitiveClipboardManager.kt`, `ui/components/ClipboardGuardPill.kt`, `PrivateBrowserScreen.kt`, `ui/screens/browser/*`, `security/BrowserAdBlocker.kt`.
- **Data / APIs:** `secret_wallet` (`v1:` payload), `browser_bookmarks`, `Android WebView`, `INTERNET` permission (scoped solely to `PrivateBrowserScreen`).
- **Edge Cases & Limitations:** Wallet health check (`WalletHealthAnalyzer`) runs locally on unsealed payloads; WebView state/cookies are cleared on vault lock when configured.
- **Status:** ✅ Working

#### 4.11 Offline Error Log Hub, Proactive Health Watchdog & Duplicate Finder
- **Summary:** Privacy-scrubbed offline crash/error tracking (`PreUnlockCrashSpool` + `ErrorLogRepository`), background storage/integrity alerts (`ProactiveHealthWatcher`), database/blob auditor, and hash-based duplicate finder.
- **User-Facing Behavior:** Uncaught exceptions spool encrypted JSON to `filesDir/error_spool` (`CrashGuard`) and drain into `error_logs` upon unlock; non-fatal `DiagLog` and banner errors deduplicate over a user-configurable window (`15m` / `1h` / `24h`), support configurable retention (`100` / `250` / `500` / `1000` via `ErrorLogRetentionDialog`), toggle `Group by issue` fingerprint aggregation across days, attach breadcrumb reproduction steps (`ErrorBreadcrumbTracker`), classify 5 failure causes, and allow filtered inspection + scrubbed JSON/TXT export (`ErrorLogScreen`). Background `VaultMaintenanceJobService` runs `ProactiveHealthWatcher` to emit scrubbed deduplicated warnings when internal free space falls below `< 500 MB` / `< 10%`, sampled `vblob://` headers fail integrity checks, or recurring `VideoDecoder` / Media3 codec failures trigger auto-triage with Diagnostics/Software Decoder guidance in `ErrorLogScreen`. `DiagnosticsScreen` runs `VaultHealthAuditor` + `DbGuard` checks; `DuplicatesScreen` scans identical media via file size + 1 MB head/tail SHA-256.
- **Files / Components:** `CrashGuard.kt`, `PreUnlockCrashSpool.kt`, `LogPrivacyScrubber.kt`, `ErrorCauseClassifier.kt`, `ErrorBreadcrumbTracker.kt`, `ErrorLogRepository.kt`, `ErrorLogDelegate.kt`, `data/background/ProactiveHealthWatcher.kt`, `VaultMaintenanceJobService.kt`, `ui/screens/errorlog/*` (`ErrorLogScreen.kt`, `ErrorLogComponents.kt`, `ErrorLogRetentionDialog.kt`), `DiagnosticsScreen.kt`, `ui/screens/diagnostics/*`, `VaultHealthAuditor.kt`, `DbGuard.kt`, `DuplicatesScreen.kt`, `ui/screens/duplicates/*`, `DuplicateFinder.kt`.
- **Data / APIs:** `error_logs` (configurable retention default `500` rows, `error_log_settings` prefs), `filesDir/error_spool/*.spool` (max `25` files), `StatFs`, `VaultBlobUri.getVaultDir`, `DbGuard` rolling SQLite integrity snapshots.
- **Edge Cases & Limitations:** Error logs are suppressed when `isDecoyActive == true`. `PreUnlockCrashSpool` never writes plaintext `.spool` files on disk: if `MasterVaultCipher.sealText` fails, scrubbed records stay in a bounded in-memory queue (max `25`) until unlock, and `OutOfMemoryError` crashes use an allocation-minimal fast path skipping regexes and full stack expansion.
- **Status:** ✅ Working

#### 4.12 Encrypted Local Backups (`VBK2` & `VBK3 .vaultpack`) & Recovery Readiness
- **Summary:** Strict `PBKDF2WithHmacSHA256` metadata (`VBK2`) and portable chunked media+metadata (`VBK3 .vaultpack`) backup with ZipSlip hardening, selective album/date-range export, dry-run verifier, and recovery readiness card.
- **User-Facing Behavior:** Users export full vault (`FULL_VAULT`), selected albums (`SELECTED_ALBUMS`), or filtered date ranges (`DATE_RANGE`) into `VBK2` or portable `VBK3 .vaultpack` archives, review non-destructive counts/integrity via `BackupDryRunVerifier`, verify recovery readiness via `RecoveryReadinessCard` (including an interactive `DisguiseTriggerPracticeDialog` sandbox in Settings & `FirstTimePermissionsScreen` onboarding), restore across devices, and get overdue backup reminders (`BackupReminderPolicy` / `BackupReminderScheduleDialog`).
- **Files / Components:** `data/backup/BackupManager.kt`, `BackupDryRunVerifier.kt`, `BackupJsonSerializer.kt`, `BackupModels.kt` (`BackupArchiveSanitizer`, `BackupExportFilter`), `viewmodel/VaultBackupDelegate.kt`, `VaultBackupMetadataBuilder.kt`, `VaultBackupMetadataRestorer.kt`, `ui/screens/settings/SettingsBackupCard.kt`, `SettingsBackupDialogs.kt`, `SettingsBackupScopeSelector.kt` (`RecoveryReadinessCard`, `BackupReminderScheduleDialog`), `DisguiseTriggerPracticeDialog.kt`.
- **Data / APIs:** Strict `PBKDF2WithHmacSHA256` (no weak SHA-1 fallback; 210k iterations) + AES-256-GCM DEK wrapping + 64 KB streamed encryption around ZIP (`manifest.json` + `blobs/`), Room DAOs, `PinSecurityManager`.
- **Edge Cases & Limitations:** `BackupArchiveSanitizer.sanitizeEntryPath` rejects traversal (`..`), absolute paths, backslashes, and oversized entry names on both backup import and dry-run verification; `V1_LEGACY_GZIP` kept for backward import compatibility.
- **Status:** ✅ Working

#### 4.13 12-Category Settings & Bilingual Urdu RTL
- **Summary:** Searchable 12-category Settings hub (with scroll-to-match & animated highlight), Obsidian Aurora appearance customizer, and expanded English LTR / Urdu RTL localization with `Noto Naskh Arabic`.
- **User-Facing Behavior:** Users filter settings across Security, Gallery, File Manager, Far-Gallery Integration, Storage, Backup, Appearance, Playback, Browser, Privacy, Language, and About—auto-scrolling to the first matched category with a 1.3s animated Aurora border highlight (`SettingsHubLayout`); customize palettes, dark/light surfaces, multi-weight typography + Urdu `Noto Naskh Arabic` script styling, text scale, OLED extra dim, reduced motion/blur, and cover polarity; and toggle live between English and Urdu (mirroring layout RTL incl. `AudioWaveformCanvas` and `AutoMirrored` icons).
- **Files / Components:** `SettingsScreen.kt`, `ui/screens/settings/*` (19 files incl. `SettingsHubLayout.kt`, `SettingsHubComponents.kt`, `AppearanceStudioContent.kt`, `AppearanceStudioSections.kt`, `SettingsSecurityAndDisguiseSection.kt`, `SettingsExtraCategoriesSection.kt`, `SettingsPrivacyAndAboutSection.kt`), `ui/theme/VaultTypography.kt`, `core/LocaleHelper.kt`, `res/values/strings.xml`, `res/values-ur/strings.xml`.
- **Data / APIs:** `PinSecurityManager`, `SettingsRegistry`, `LocalLayoutDirection`.
- **Edge Cases & Limitations:** `res/values/strings.xml` and `res/values-ur/strings.xml` (`176` lines / `148` strings each) cover app/cover titles, nav tabs, dashboard status cards, and major Settings categories/actions; some secondary unlocked utilities and legacy modal dialogs still contain hardcoded English literals.
- **Status:** ⚠️ Partial *(Settings hub, Home status, covers, and typography/RTL work fully; remaining deep sub-screen string extraction is incremental.)*

---

## 5. UI / UX

### Screen-by-Screen Inventory (`Screen` Sealed Hierarchy — 28 Routes + 9 `VaultTab`s)
- **Disguise Covers & Auth (7):** `SimCover`, `CalculatorCover`, `NotesCover`, `WeatherCover`, `ClockCover`, `PinEntry`, `FirstTimePermissions`.
- **Main Vault Container (`VaultMain` across 9 `VaultTab` values):** `ALL` (Home Dashboard), `PHOTOS`, `VIDEOS`, `FILES` (`FileManagerHome`), `AUDIO`, `DOCS_NOTES`, `ALBUMS`, `TRASH`, `SETTINGS`.
- **Viewers, Players & Editors (9):** `PhotoViewer(mediaId)`, `PhotoSlideshow(mediaId)`, `VideoPlayer(mediaId)`, `AudioPlayer(mediaId)`, `NoteViewer(mediaId)`, `PdfViewer(mediaId)`, `PhotoMarkup(mediaId)`, `TextFileEditor(mediaId)`, `ZipArchiveViewer(mediaId)`.
- **Security, Sync & Utilities (11):** `FileManager`, `StorageAnalyzer`, `FarGallery`, `SecretWallet`, `PrivateCamera(initialMode)`, `PrivateBrowser`, `GalleryChecklist`, `IntruderLogs`, `Duplicates`, `Diagnostics`, `ErrorLog`.

### Design System, Components & Nano Banana 3 Visual Assets
- **Theme Core (`ui/theme/`):** Reactive `VaultColorScheme` (`LocalVaultColors` / `VColor`), `Dimens`, `Theme.kt` + `VaultTypography.kt` (builds full 15-slot Material 3 `Typography`), `Type.kt` (`TextStyle.tabular(...)`), `Motion.kt`, `VaultMotionEffects.kt` (`VaultShimmerBox`, `VaultAuroraHalo`), and `VaultThemeComponents.kt` (`GlassPanel`, `VaultAmbientBackground`, `VaultScaffold`, `PrimaryButton`, `SecondaryButton`, `VaultThemeDefaults`, `Modifier.pressable(...)`).
- **Pre-Bundled Visual Artwork (`app/src/main/res/drawable/`):** Custom adaptive icons for all 5 disguises (`ic_launcher_*_fg.xml`), slot/nav icons, and Nano Banana 3 raster drawables:
  - `img_vault_hero_aurora_1797419496780.jpg` — Layered backdrop inside `VaultStorageHeroCard` (`HomeDashboardSections.kt`)
  - `img_onboarding_shield_1797419496384.jpg` — Crystalline vault shield hero banner (`FirstTimePermissionsScreen.kt`)
  - `img_audio_vinyl_center_1797419518867.jpg` — Centered radial holographic vinyl center disc (`AudioVinylArtwork` in `AudioPlayerComponents.kt`)
  - `img_empty_notes_cover_1797419496921.jpg` — Dark-slate stationery empty state (`NotesCoverEmptyState` in `NotesCoverDialogs.kt`)
  - `img_duplicates_radar_1797419496724.jpg` — Twin-prism hash radar illustration (`DuplicatesInitialPane` & `DuplicatesCleanStatePane` in `DuplicatesComponents.kt`)
  - `img_empty_pdf_studio_1797931660044.jpg`, `img_empty_file_manager_1797931658641.jpg`, `img_browser_shield_hero_1797931659262.jpg`, `img_far_gallery_bridge_1797931662680.jpg`, `img_diagnostics_core_1797931661233.jpg` — Obsidian Aurora illustrations & heroes across PDF Studio, File Manager, Private Browser Shield, Far-Gallery Bridge, and Diagnostics Core
  - `img_empty_audio_1797418353172.jpg`, `img_empty_trash_1797418352144.jpg`, `img_empty_shield_1797418353801.jpg`, `img_empty_notes_1797418353713.jpg`, `img_empty_vault.jpg`, `img_empty_albums.jpg`, `img_empty_scanner.jpg`, `img_empty_wallet.jpg` — Tailored empty-state illustrations across tabs and sub-screens.

### Color Palette, Typography & Spacing Scale
- **Surface Presets (`Color.kt`):**
  - `DarkSurfaceStyle.AMOLED`: `bg = #000000`, `surface1 = #0A0C12`, `surface2 = #11151E`, `surface3 = #1A2030`, `outline = #242C3D`, `outlineStrong = #3A4560`, `textPrimary = #F3F6FB`, `textSecondary = #A3AEC2`.
  - `DarkSurfaceStyle.MIDNIGHT_DUSK`: `bg = #0B101B`, `surface1 = #131A29`, `surface2 = #1C2538`, `surface3 = #253149`, `outline = #2D3A54`, `textPrimary = #E2E8F0`.
  - `LightSurfaceStyle.DAYLIGHT`: `bg = #F4F7FB`, `surface1 = #FFFFFF`, `surface2 = #EDF2F7`, `surface3 = #E2E8F0`, `outline = #D5DEE9`, `textPrimary = #0F172A` (`#020617` high contrast).
  - `LightSurfaceStyle.WARM_SEPIA`: `bg = #FBF5E8`, `surface1 = #FFFDF8`, `surface2 = #F3E9D6`, `surface3 = #E9DBC1`, `textPrimary = #332619`.
- **Semantic & Media Tokens (Dark):** `success = #34D399`, `warning = #FBBF24`, `danger = #F87171`, `photos = #F59E0B`, `videos = #8B7BFF`, `audio = #2DD4F0`, `files = #34D399`.
- **6 Selectable Palettes (`VaultPalette.kt`):** `WALLPAPER_DYNAMIC` (Material You dynamic on API 31+; fallback `#38BDF8` / `#818CF8`), `EMERALD_MINT` (`#10B981` / `#34D399`), `AURORA_CYAN` (`#0284C7` / `#2DD4F0` / `#0EA5E9`), `CYBER_VIOLET` (`#6366F1` / `#8B7BFF` / `#7C3AED`), `SUNSET_AMBER` (`#D97706` / `#F59E0B`), `STEALTH_MONO` (`#64748B` / `#CBD5E1`).
- **WCAG Contrast Enforcement (`Color.kt`):** `contrastingOnColor(background)` computes exact WCAG luminance contrast ratios against `#0F172A` vs `#FFFFFF` and returns whichever gives higher contrast (tested across all 6 palettes in dark and light modes in `ThemeAndAppearanceTest`).
- **Typography (`Theme.kt`, `VaultTypography.kt`, `Type.kt`):** All 15 Material 3 slots map bundled `.ttf` assets across explicit `Normal`/`Medium`/`SemiBold`/`Bold` weights (`MODERN_GEOMETRIC`: Plus Jakarta Sans + Inter; `EDITORIAL_CLASSIC`: Playfair Display + Inter; `COMPACT_UTILITY`: Space Grotesk + `-1sp` compact scaling), switch seamlessly to `Noto Naskh Arabic` (`noto_naskh_arabic.ttf`) when `languageCode == "ur"`, and provide `JetBrains Mono` (`LocalMonoFontFamily`) + `.tabular(...)` (`fontFeatureSettings = "tnum"`) for clocks, timers, keypad, and storage readouts. 4 text scale presets: `0.90f`, `1.00f`, `1.12f`, `1.24f`.
- **Spacing (`Dimens.kt`):** `4.dp` base (`s1=4`, `s2=8`, `s3=12`, `s4=16`, `s5=20`, `s6=24`, `s7=32`, `s8=40`, `s9=48`, `s10=64`); `EdgeMargin = 16.dp`; `Touch = 48.dp`; radii (`Chip = 12.dp`, `Button = 16.dp`, `Card = 20.dp`, `Sheet/Dialog/Pill = 28.dp`); `maxContentWidth = 720.dp`; adaptive min cell widths (`96.dp` dense photos, `120.dp` default, `160.dp` video cards, `180.dp` albums).

### Layout, Navigation, Accessibility & Motion
- **Responsive Layout (`WindowSizeClass`):** `Compact` uses `VaultFloatingBottomBar` (5 tabs: Home, Gallery, Files, Albums, Settings); `Medium` / `Expanded` switch to `VaultNavigationRail` (adding Audio, Docs, Wallet slots) and split list-detail panes (`AlbumPreviewSidePane`, `MediaInspectorSidePane`).
- **Animations & Motion (`Motion.kt`, `VaultMotionEffects.kt`, `AppNavigationRoutes.kt`):** `220ms` `animateColorAsState` polarity transitions, `1300ms` animated Aurora border highlight on Settings search matches (`SettingsHubComponents.kt`), spring `pressable` feedback, sweeping `VaultShimmerBox` loading gradients, subtle pulsing `VaultAuroraHalo`, vinyl rotation & pivoting tonearm (`AudioVinylArtwork`), `ClockPrecisionBezel` dial arc, and `vaultRouteTransitionSpec` (`fadeIn + scaleIn(0.985f)` inside vault; instant cut to disguise covers). All loops and transitions respect `LocalReduceMotion` and `LocalReduceBlur`.
- **Accessibility & Contrast:** Strict `48.dp` minimum touch targets, TalkBack descriptions on SIM rows (`sim_1_talkback`, `sim_2_talkback`) and actions, High Contrast Daylight toggle, OLED extra-dim scrim (`0%..65%`), `AutoMirrored` directional icons, and live RTL mirroring for Urdu (including mirrored playback progress inside `AudioWaveformCanvas`).
- **Overall Look & Feel:** Sleek, restrained "Obsidian Aurora" dark glassmorphic utility aesthetic with crisp geometric typography, subtle cyan/emerald aurora rim lighting, and understated light/sepia daylight alternatives—avoiding bright gimmicky neon clutter while keeping disguise covers indistinguishable from stock system utilities.

---

## 6. Data & State

### Room Database (`VaultDatabase.kt` — `sim_vault_database.db`, Version `20`, `exportSchema = true`)
Migrations (`VaultDatabaseMigrations.kt`, `VaultDatabaseMajorMigrations.kt`): `MIGRATION_9_10` through `MIGRATION_19_20` with `.fallbackToDestructiveMigration(dropAllTables = false)` and KSP schema export under `app/schemas/`.

| Table | Entity Class | Key Fields | Purpose |
|---|---|---|---|
| `vault_media` | `VaultMediaItem` | `id`, `uriString` (unique), `fileName`, `mimeType`, `mediaType`, `fileSizeBytes`, `durationMs`, `dateAdded`, `width`, `height`, `isFavorite`, `folderName`, `noteContent` (`v1n:`), `isTrash`, `trashTimestamp`, `lastPlayedPositionMs`, `sourceId`, `partialHash`, `tagsCsv`, `isEncryptedInternal`, `directoryId`, `lastViewedAt`, `lastPlayedAt`, `contentSha256` | Master index for all vault media, docs, notes & archives |
| `vault_media_fts` | `VaultMediaFts` | FTS4 over `fileName`, `folderName`, `tagsCsv` | Fast keyword search (excludes sealed `noteContent`) |
| `vault_directories` | `VaultDirectoryEntity` | `id`, `parentId`, `name`, `fullPath` (unique), `isHidden`, `isSystemVirtual`, `virtualKind`, `createdAt`, `updatedAt` | Nested File Manager directory tree |
| `vault_albums` | `VaultAlbumEntity` | `folderName` (PK), `iconKey`, `accentHex`, `isPinned`, `parentFolderName`, `isLocked`, `pinHashHex`, `pinSaltHex`, `pinIterations`, `description`, `isHiddenInMainGallery`, `coverMediaUri`, `sortOrder` | Album appearance, nesting & per-album PIN locks |
| `media_album_refs` | `VaultMediaAlbumCrossRef` | `(mediaId, albumFolderName)` composite PK, `addedAt` | Many-to-many virtual album links |
| `secret_wallet` | `SecretWalletEntry` | `id`, `title`, `category`, `usernameOrHint`, `encryptedPayload` (`v1:`), `isFavorite`, `updatedAt` | Sealed credentials, cards, Wi-Fi, recovery notes, TOTP |
| `playback_memory` | `PlaybackMemoryEntity` | `mediaId` (PK), `positionMs`, `durationMs`, `finished`, `speed`, `aspectMode`, `audioTrackId`, `subtitleTrackId`, `subtitleOffsetMs`, `loopMode`, `lastPdfPage`, `pdfPageCount`, `updatedAt` | Resume position, speed/tracks & PDF page state |
| `media_bookmarks` | `MediaBookmarkEntity` | `id`, `mediaId`, `positionMs`, `label`, `createdAt` | Video & audio timestamp chapters |
| `browser_bookmarks` | `BrowserBookmarkEntity` | `id`, `title`, `url`, `createdAt` | Private Browser saved bookmarks |
| `saved_filter_views` | `SavedFilterViewEntity` | `id`, `name`, `tabScope`, `sourceId`, `folderName`, `tagFilter`, `favoritesOnly`, `sortOption`, `durationBucket`, `gridColumns` | Saved quick-filter chips |
| `vault_sources` | `SourceEntity` | `id`, `label` (unique), `treeUri`, `folderName`, `enabled`, `hideState`, `state`, `lastScanAt`, `itemCount`, `totalBytes` | External SAF linked directories |
| `operation_journal` | `OperationJournalEntity` | `id`, `operationId`, `operationType`, `sourceUri`, `destinationUri`, `fileSizeBytes`, `bytesTransferred`, `stage`, `sanitizedError` | Crash-safe Copy-Verify-Delete journal |
| `transfer_history` | `TransferHistoryEntity` | `id`, `operationId` (unique), `operationType`, `title`, `sourceSummary`, `destinationSummary`, `conflictPolicy`, `totalItems`, `processedItems`, `failedItems`, `totalBytes`, `processedBytes`, `status` | Batch transfer & Far-Gallery audit history |
| `far_gallery_connections` | `FarGalleryConnectionEntity` | `id`, `displayName`, `connectionMethod`, `treeUri`, `targetAlbumName`, `targetDirectoryPath`, `status`, media toggles, `skipDuplicates`, `manualOnly`, `syncOnWifiOnly`, `syncWhileChargingOnly`, `stripExifOnImport`, `requireAuthBeforeProcessing`, `lastSyncAt`, `lastSyncedCount`, `lastError` | Far-Gallery SAF / Share / Protocol sync profiles |
| `far_gallery_sync_items` | `FarGallerySyncItemEntity` | `id`, `connectionId`, `(connectionId, remoteKey)` unique, `fileName`, `fileSizeBytes`, `contentSha256`, `localMediaId`, `syncState`, `syncedAt`, `transferId` (indexed) | Content SHA-256 & `transferId` idempotency ledger |
| `intruder_events` | `IntruderEventEntity` | `id`, `timestamp`, `attemptNumber`, `entryPoint`, `photoUri`, `seen`, `deviceLockedState` | Unauthorized attempt audit & selfie URIs |
| `security_audit_events` | `SecurityAuditEventEntity` | `id`, `timestamp`, `category`, `severity`, `title`, `detail` | Security timeline events |
| `error_logs` | `ErrorLogEntity` | `id`, `timestamp`, `lastOccurredAt`, `occurrenceCount`, `severity`, `cause`, `status`, `isFatal`, `fingerprint`, `appVersionName`, `appVersionCode`, `deviceModel`, `osVersion`, `osApiLevel`, `encryptedTitle`, `encryptedMessage`, `encryptedStackTrace`, `encryptedContext`, `encryptedReproSteps`, `encryptedUserNotes` | Sealed crash & non-fatal error log (max `500` rows; 15m dedup) |

### Local Storage, IPC Contracts & Permissions
- **Encrypted Storage & Preferences:**
  - `filesDir/encrypted_vault/`: `VBLB` 64 KB AES-256-GCM blobs (`MasterVaultCipher`).
  - `cacheDir/vault_thumbs/*.vthumb`: AES-256-GCM encrypted thumbnails.
  - `filesDir/error_spool/*.spool`: Pre-unlock crash spool (max `25`, `v1n:` sealed).
  - `SharedPreferences`: `vault_security_prefs` (`PinSecurityManager`), `vault_miniapp_state_prefs` (`MiniAppStateStore`), `crash_guard` (`CrashGuard`).
  - `BackupManager`: `V1_LEGACY_GZIP`, `VBK2` (PBKDF2 210k AES-256-GCM JSON), `VBK3 .vaultpack` (wrapped DEK + streamed 64 KB AES-GCM ZIP with `manifest.json` + `blobs/`).
- **Network / IPC Endpoints:** Zero backend REST APIs (`INTERNET` permission is strictly for user-initiated `PrivateBrowserScreen` `WebView`). External IPC consists of Android `ACTION_SEND` / `SEND_MULTIPLE` and Far-Gallery Protocol v1 intents (`FarGalleryIntegrationContract` communicating with `com.aistudio.fargallery.mnpxqv` via `Activity.setResult`).
- **State Management:** Unidirectional `StateFlow` exposed from `VaultViewModel` backed by `VaultViewModelDelegates` + Room `Flow` + `VaultSessionDelegate` (`screenBackStack`, `isUnlocked`, `isDecoyActive`).
- **Permissions (`AndroidManifest.xml`):**
  - *Excluded:* `READ_PHONE_STATE`, `MANAGE_EXTERNAL_STORAGE`, `READ_MEDIA_*` (`android:allowBackup="false"`).
  - *Install-time:* `INTERNET`, `USE_BIOMETRIC`, `WAKE_LOCK`, `VIBRATE`.
  - *Runtime opt-in:* `CAMERA`, `RECORD_AUDIO`, `POST_NOTIFICATIONS`.

---

## 7. How to Run / Build / Test / Deploy

### Prerequisites
- **JDK:** 11+ (`compileOptions` targets Java 11).
- **Android SDK:** Compile SDK `36` (`minorApiLevel = 1`), Min SDK `26`, `ANDROID_SDK_ROOT` set in environment (never create `local.properties`).
- **No Cloud Setup Required:** `.env.example` and the offline Gradle setup build without `google-services.json`, Firebase, or cloud API keys.

### Install, Build & Test Commands
- **Dev Server / Emulator Note:** This is a native Android app—there is no Node/Vite dev server. In cloud container environments, there is no ADB/emulator; UI preview installs via the platform build after file edits complete.

```bash
# 1. Inspect available Gradle tasks
./gradlew tasks

# 2. Build Debug APK (signed with rootDir/debug.keystore via debugConfig)
./gradlew assembleDebug

# 3. Run all 66 JVM & Robolectric unit test suites (272 tests; local JVM, no emulator needed)
./gradlew :app:testDebugUnitTest

# 4. Run Robolectric tests offline in container environments where Maven Central returns HTTP 429
#    and root HOME differs from /home/appuser (uses the pre-cached SDK 36 jar):
JAVA_TOOL_OPTIONS="-Drobolectric.offline=true -Drobolectric.dependency.dir=/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7" \
  ./gradlew :app:testDebugUnitTest

# 5. Run a targeted test suite
JAVA_TOOL_OPTIONS="-Drobolectric.offline=true -Drobolectric.dependency.dir=/home/appuser/.m2/repository/org/robolectric/android-all-instrumented/16-robolectric-13921718-i7" \
  ./gradlew :app:testDebugUnitTest --tests "com.example.UiAndSecurityRegressionTest"

# 6. Run Android Lint (slower; use for targeted manifest/lint audits)
./gradlew :app:lintDebug
```

### Deployment & Signing Config (`app/build.gradle.kts`)
- **Debug (`debugConfig`):** Uses `${rootDir}/debug.keystore` (`androiddebugkey` / `android`). Do not alter `debug.keystore` or `debug.keystore.base64`.
- **Release (`release`):** Reads `KEYSTORE_PATH` (defaults to `${rootDir}/my-upload-key.jks`), `STORE_PASSWORD`, `keyAlias = "upload"`, `KEY_PASSWORD` from environment variables.

---

## 8. Conventions & Code Style

- **Strict Modularity (< 500 Lines/File) & Locale Safety:** Enforced automatically by `UiAndSecurityRegressionTest.sourceFilesStayModularUnder500LinesAndLocaleSafe`:
  - Every Kotlin file under `app/src/main/java` **must stay strictly under `500` lines** (`0` violations currently).
  - Every `String.format(...)` call must pass an explicit `Locale` (`Locale.US` or `Locale.getDefault()`).
- **Package & File Naming:**
  - `core/` (cross-cutting crash, logging, locale, panic utilities)
  - `data/` (`model/`, `dao/`, `db/`, `repository/`, `backup/`, `fargallery/`, `files/`, `health/`, `duplicate/`, `search/`, `storage/`, `background/`, `prefs/`)
  - `security/` (crypto, auth, biometrics, disguises, EXIF, ephemeral shares, QR)
  - `viewmodel/` (`VaultViewModel` + `*Delegate.kt` / `*Helper.kt` suffix)
  - `ui/` (`screens/<feature>/`, `components/`, `player/`, `theme/`, `thumbs/`, `util/`)
- **Theme, Touch Target & TestTag Rules:**
  - Use `VColor.*`, `MaterialTheme.typography.*` (plus `.tabular(LocalMonoFontFamily.current)` for numeric readouts), `Dimens.*`, and `contrastingOnColor(...)` / `onAccentSolid()`—never hardcode `Color.White` on variable accent buttons.
  - Maintain `>= 48.dp` (`Dimens.Touch`) touch targets and `Modifier.testTag("snake_case")` on primary interactive controls.
- **Privacy Logging:** Always sanitize arbitrary strings, URIs, emails, or paths via `LogPrivacyScrubber.scrub(...)` before passing to `DiagLog`, `ErrorLogRepository`, or `PreUnlockCrashSpool`.
- **Settings Registry Rule:** User-facing security/vault toggles in `PinSecurityManager` / `MiniAppStateStore` should be indexed in `SettingsRegistry.kt` so settings search and diagnostics remain synchronized.
- **Formatting & Import Ordering:** `kotlin.code.style=official` (`gradle.properties`); standard alphabetical Jetpack/Kotlin imports, Jetpack Compose state-hoisting (`StateFlow` -> `collectAsState()` / `collectAsStateWithLifecycle()`).
- **Commit / Branch Conventions:** ⚠️ UNCLEAR — verify (no `.git` history or `CONTRIBUTING.md` exists in the workspace).

---

## 9. Known Issues, TODOs & Tech Debt

- **Explicit `TODO` / `FIXME` / `HACK` / `XXX` Comments:** `0` found across `app/src` via recursive `grep`.
- **Expanded (Partial) Urdu (`values-ur`) String Externalization:** `app/src/main/res/values/strings.xml` and `app/src/main/res/values-ur/strings.xml` (`278` strings each — 100% key parity) now cover app/cover titles, nav labels, dashboard status cards, backup verification badge, PDF batch templates & page ranges, Error Log retention/grouping/SW-decoder shortcut, disguise practice sandbox, top-level headers for Diagnostics/Duplicates/Files/Secret Wallet, and major Settings/Security/Recovery actions. Deeper sub-screen body rows and legacy dialog copy still contain hardcoded English strings.
- **Bundled Typography (`VaultTypography.kt`):** Maps explicit `Normal`/`Medium`/`SemiBold`/`Bold` slots per bundled family (`plus_jakarta_sans.ttf`, `inter.ttf`, `playfair_display.ttf`, `space_grotesk.ttf`, `jetbrains_mono.ttf`, `noto_naskh_arabic.ttf`); static single-file `.ttf` assets are retained per user preference.
- **Strict Release Keystore Enforcement (Hardened):** `MasterVaultCipher` and `SecretWalletCrypto` delegate key retrieval to `SecurityTestHooks.getOrCreateAesKey(...)`; `SecurityTestHooks.isKeystoreFallbackAllowed()` requires both `BuildConfig.DEBUG` and a JVM/Robolectric test environment. In Release builds, keystore failure throws `VaultCryptoException`, blocks `VaultSessionDelegate.unlockVault`, and displays a retryable `VaultErrorBanner`.
- **Zero-Plaintext Pre-Unlock Spool & Scratch-File Shredding (Hardened):** `PreUnlockCrashSpool.writeSpoolRecord()` never writes unencrypted `.spool` files on `MasterVaultCipher.sealText` failure. `SecureTempFiles` zero-overwrites and deletes backup staging/dry-run ZIPs (`BackupManager.kt`, `BackupDryRunVerifier.kt`), prefers anonymous RAM `memfd_create` descriptors on API 30+ for `PdfRenderer` (`PdfViewerLoader.kt`, shredding fallback files in `SerializedPdfController.closeAsync()`), and sweeps orphaned scratch files on app boot.
- **Room Schema Export & Migrations Verified:** `VaultDatabase.kt` uses `exportSchema = true` with `app/schemas/` (`MIGRATION_9_10`..`MIGRATION_19_20` verified in `RoomMigrationsTest`). Note pre-v9 migration history is intentionally absent.
- **Offline Network Catalog Pruned:** Unused Retrofit, OkHttp, Moshi, `play-services-location`, and `accompanist-permissions` declarations have been removed from `gradle/libs.versions.toml` and `app/build.gradle.kts` (Firebase BOM and `google-services` were previously removed).
- **Release R8 Minification & Resource Shrinking Enabled:** `app/build.gradle.kts` enables `isMinifyEnabled = true` and `isShrinkResources = true` for `release` builds with targeted rules in `app/proguard-rules.pro`.

---

## 10. Open Areas for Improvement

### ✨ Existing-Feature Enhancements
1. **End-to-End Urdu RTL Localization (Deep Sub-Screen Body Copy):** Extract remaining body/dialog literals inside `ErrorLog*` detail sheets, `FileManager*`, `Diagnostics*`, `Duplicates*`, `SecretWallet*`, and legacy modals into `res/values/strings.xml` + `res/values-ur/strings.xml` (extending the `278` strings already externalized).
2. **Completed Hardening & Feature Passes:** `SecureTempFiles` zero-overwrite shredding + startup sweep + `memfd_create` PDF descriptors, automatic post-export `BackupDryRunVerifier` verification + **Last Verified** badge in `SettingsBackupCard`, `PdfViewerLoader` split + pruned unused network/location/accompanist deps, PDF page-range batch redaction (`Current`/`All`/`First`/`Even`/`Odd` + custom `1-3, 5` parser), one-tap **Use Software Decoder** fallback in Error Log, RTL-mirrored `WeatherCoverArtwork` rain slant, `onAccentSolid()`/`contrastingOnColor()` fixes, `GlobalSearchFilterBuilder`, `ProactiveHealthWatcher`, `ErrorLogRetentionDialog` + `groupByFingerprint`, and `DisguiseTriggerPracticeDialog` are all implemented and verified.

### 🎨 UI Polish Opportunities
3. **Optional Static Bold/SemiBold `.ttf` Variants:** Current 6 bundled font files (`res/font/`) are intentionally retained; separate static Medium/SemiBold/Bold `.ttf` files for `Inter` and `Plus Jakarta Sans` remain optional if non-variable hinting on low-end GPUs is later desired.
4. **Live Emulator Visual RTL Walkthrough:** Verify complex multi-pane layouts and modals interactively on an Urdu RTL device/emulator (rain slant in `WeatherCoverArtwork`, `AudioWaveformCanvas`, and `ClockCoverDial` clockwise sweep are already audited in source).

### 🐛 Remaining Hardening / Cleanup Items
5. **Continuous Dep & Line-Count Hygiene:** Keep all Kotlin files under `500` lines (`VaultViewModel.kt` is currently `493` lines) and consider extracting additional delegated helpers if new ViewModel actions are added.

---

## 11. Quick-Reference Cheat Sheet

| If you want to change… | Look at… |
|---|---|
| App ID, SDK versions, dependencies, signing | `/app/build.gradle.kts`, `/gradle/libs.versions.toml` |
| App name, cover labels, Urdu translations | `/app/src/main/res/values/strings.xml`, `/app/src/main/res/values-ur/strings.xml`, `/metadata.json` |
| Permissions, disguise `<activity-alias>`, widget, QS tile | `/app/src/main/AndroidManifest.xml` |
| Boot initialization, `CrashGuard`, Coil `ImageLoader` | `/app/src/main/java/com/example/VaultApplication.kt` |
| Activity lifecycle, `FLAG_SECURE`, PiP, flip/shake sensors, Share/Protocol IPC | `/app/src/main/java/com/example/MainActivity.kt` |
| Screen routing, transition specs & backstack | `/app/src/main/java/com/example/AppNavigation.kt`, `AppNavigationRoutes.kt`, `viewmodel/VaultRoutes.kt`, `VaultSessionDelegate.kt` |
| Vault shell, `NavigationRail`, floating bottom bar | `/app/src/main/java/com/example/ui/screens/VaultMainScreen.kt`, `ui/screens/vault/VaultMainChrome.kt`, `VaultMainScaffoldParts.kt`, `GlobalSearchFilterBuilder.kt` |
| Colors, palettes, contrast, typography (`Noto Naskh Arabic`), spacing, motion | `/app/src/main/java/com/example/ui/theme/Color.kt`, `VaultPalette.kt`, `Theme.kt`, `VaultTypography.kt`, `Type.kt`, `Dimens.kt`, `Motion.kt`, `VaultMotionEffects.kt`, `VaultThemeComponents.kt` |
| Disguise cover screens, unlock triggers & practice sandbox | `/app/src/main/java/com/example/ui/screens/{Sim,Calculator,Notes,Weather,Clock}CoverScreen.kt`, `ui/screens/cover/*`, `ui/screens/settings/DisguiseTriggerPracticeDialog.kt` |
| PIN hashing, lockouts, security toggles & SettingsRegistry | `/app/src/main/java/com/example/security/PinSecurityManager.kt`, `PinHasher.kt`, `PinAuthDelegate.kt`, `SettingsRegistry.kt` |
| `vblob://` AES-GCM encryption, shredding, RAM streaming & `v1:` wallet crypto | `/app/src/main/java/com/example/security/MasterVaultCipher.kt`, `SecureTempFiles.kt`, `EncryptedMediaBridge.kt`, `SecretWalletCrypto.kt` |
| PDF viewer, loader, redaction canvas, page ranges & encrypted PDF save | `/app/src/main/java/com/example/ui/screens/PdfViewerScreen.kt`, `ui/screens/pdf/PdfViewerLoader.kt`, `PdfRedactionEngine.kt`, `PdfRedactionUi.kt`, `PdfRedactionBatchControls.kt`, `/app/src/main/java/com/example/data/repository/EncryptedPdfRedactionSaver.kt` |
| Room DB tables, DAOs & SQL migrations | `/app/src/main/java/com/example/data/db/VaultDatabase.kt`, `VaultDatabaseMigrations.kt`, `VaultDatabaseMajorMigrations.kt`, `/app/src/main/java/com/example/data/model/*` |
| ViewModel state facade & domain delegates | `/app/src/main/java/com/example/viewmodel/VaultViewModel.kt`, `VaultViewModelWiring.kt`, `VaultViewModelDelegates.kt` |
| Private File Manager, ZIP, Text Editor, Storage Analyzer | `/app/src/main/java/com/example/ui/screens/filemanager/*`, `/app/src/main/java/com/example/data/files/*`, `/app/src/main/java/com/example/data/repository/FileOperationRepository.kt` |
| Far-Gallery Protocol v1, SAF Sync & Sheet | `/app/src/main/java/com/example/integration/FarGalleryIntegrationContract.kt`, `/app/src/main/java/com/example/data/fargallery/FarGallerySyncRepository.kt`, `/app/src/main/java/com/example/ui/components/FarGalleryTransferSheet.kt`, `/app/src/main/java/com/example/ui/screens/FarGallerySettingsScreen.kt` |
| Offline Error Log, Retention/Grouping, Health & SW Decoder Shortcut | `/app/src/main/java/com/example/core/LogPrivacyScrubber.kt`, `PreUnlockCrashSpool.kt`, `ErrorCauseClassifier.kt`, `/app/src/main/java/com/example/data/background/ProactiveHealthWatcher.kt`, `/app/src/main/java/com/example/data/repository/ErrorLogRepository.kt`, `/app/src/main/java/com/example/ui/screens/errorlog/ErrorLogScreen.kt`, `ErrorLogRetentionDialog.kt` |
| Encrypted Backups (`.vbk2` / `.vaultpack`), Auto-Verify & Dry-Run | `/app/src/main/java/com/example/data/backup/BackupManager.kt`, `BackupDryRunVerifier.kt`, `BackupModels.kt`, `/app/src/main/java/com/example/ui/screens/settings/SettingsBackupCard.kt`, `SettingsBackupScopeSelector.kt` |
| Settings Hub, Search Highlight & Appearance Studio | `/app/src/main/java/com/example/ui/screens/SettingsScreen.kt`, `/app/src/main/java/com/example/ui/screens/settings/SettingsHubLayout.kt`, `SettingsHubComponents.kt`, `/app/src/main/java/com/example/ui/screens/settings/*` |
| Cover mini-app prefs & PDF/doc notes | `/app/src/main/java/com/example/data/prefs/MiniAppStateStore.kt` |
| Regression & UI tests | `/app/src/test/java/com/example/TempShredRangeAndBackupVerifyTest.kt`, `BatchRedactionAndErrorLogGroupingTest.kt`, `SecurityBackupSearchHardeningTest.kt`, `PdfRedactionAndHealthWatcherTest.kt`, `UiAndSecurityRegressionTest.kt`, `ThemeAndAppearanceTest.kt`, `CoverScreenLayoutTest.kt`, `ErrorLogFeatureTest.kt` |

---

## How to Use This Document

Read sections 1–6 for context, then jump to section 10 to pick an improvement area.
