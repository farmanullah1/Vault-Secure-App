# `agent.md` — Codebase Architecture & Engineering Guide

> Self-contained technical reference for **SIM Service**, a Kotlin + Jetpack Compose Android privacy vault disguised behind multiple switchable cover utilities. All paths, symbols, schemas, and status flags below are verified against the current source tree.

---

## 1. Project Overview

- **App Name**: `SIM Service` (`app/src/main/res/values/strings.xml`, `metadata.json`, `settings.gradle.kts`)
- **Application ID / Namespace**: `applicationId = "com.aistudio.simvault.pzxyvw"`, `namespace = "com.example"` (`app/build.gradle.kts`)
- **One-Line Description**: Discreet offline-first encrypted media vault, TOTP/credential wallet, private camera/scanner, and tracker-filtering browser hidden behind switchable everyday cover apps.
- **Long Description**: On launch, `SIM Service` presents one of five interactive cover utilities (SIM Carrier Service, Scientific Calculator, Notes, Weather, or Desk Clock) or an optional direct PIN pad. Entering the master PIN (or biometric prompt) unlocks a hardware-backed AES-256-GCM encrypted vault (`vblob://` internal storage and/or legacy Storage Access Framework folders) containing photos, videos, audio/voice notes, PDFs, encrypted private notes, an encrypted Secret Wallet with 2FA/TOTP codes, a CameraX private camera/PDF scanner/QR code scanner, and a tracker-blocking `WebView` browser. Entering a configured secondary **Decoy PIN** opens an isolated empty/decoy vault session that hides real secrets, intruder logs, and wallet entries.
- **Problem It Solves & Target Users**: Protects sensitive personal files, private documents, and credentials against casual device snooping, gallery media indexing, recents thumbnails, shoulder surfing, and coerced unlocks. Designed for privacy-conscious Android users on handhelds and foldables/tablets.
- **Current Stage**: Feature-rich **MVP / Pre-production** (253 Kotlin files in `app/src/main/java`, Room DB at schema version `16`, custom adaptive launcher icons and Material 3 design system, 44 unit-test files; not yet wired to cloud sync, and several `vblob://` audit/duplicate/launcher edge cases remain — see Section 9).

### Repository Layout at a Glance

```text
/
├── agent.md                          # This architecture and onboarding guide
├── metadata.json                     # AI Studio platform metadata (must stay synced with strings.xml)
├── settings.gradle.kts               # Gradle plugin/dependency repos & rootProject.name ("SIM Service")
├── build.gradle.kts                  # Root Gradle plugin declarations (AGP, Kotlin Compose, KSP, Secrets, Google Services)
├── gradle.properties                 # JVM heap (-Xmx4g), parallel/caching/config-cache, in-process Kotlin compiler
├── .env.example                      # Unused Secrets Gradle Plugin template (no external API keys required)
├── .gitignore                        # Standard Android/Gradle/IDE/.env exclusions
├── README.md                         # ⚠️ Stale v4 overview (predates AES vblob:// encryption, extra covers, wallet, browser)
├── TEST_PLAN.md / 00_*.md .. 08_*.md # Historical planning & spec snapshots from earlier iterations
├── scripts/
│   └── update_audio_loop.py          # One-off utility script previously used to patch AudioPlayerScreen loop UI
├── gradle/
│   ├── libs.versions.toml            # Version Catalog (Kotlin 2.2.10, AGP 9.1.1, Compose BOM 2024.09.00, Room 2.7.0, Media3 1.5.1)
│   └── wrapper/gradle-wrapper.properties # Specifies Gradle 9.3.1-bin
└── app/
    ├── build.gradle.kts              # Android app config, signingConfigs, active + commented dependencies, KSP
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml   # Permissions, 4 <activity-alias> disguises, FileProvider, JobService, QS Tile, Widget
        │   ├── java/com/example/     # 253 Kotlin files across root, core, data, security, ui, viewmodel, widget
        │   └── res/                  # Adaptive launcher icons, empty-state art, 5 bundled .ttf fonts, English & Urdu strings, XML configs
        └── test/java/com/example/    # 44 JVM + Robolectric test files
```

### Package Breakdown (`app/src/main/java/com/example/`)

| Package | File Count | Responsibility |
| --- | ---: | --- |
| *(root `com.example`)* | 3 | `VaultApplication.kt`, `MainActivity.kt`, `AppNavigation.kt` |
| `core/` | 4 | `CrashGuard.kt`, `DiagLog.kt`, `DispatcherProvider.kt`, `PanicController.kt` |
| `data/background/` | 1 | `VaultMaintenanceJobService.kt` (`JobScheduler` cleanup + backup reminders) |
| `data/backup/` | 4 | Encrypted/legacy backup models, serializer, `BackupManager.kt`, `BackupDryRunVerifier.kt` |
| `data/dao/` | 11 | Room DAOs for all persistent entities |
| `data/db/` | 2 | `VaultDatabase.kt` (v16, migrations 9→16) & `DbGuard.kt` |
| `data/duplicate/` | 1 | `DuplicateFinder.kt` |
| `data/health/` | 2 | `VaultHealthAuditor.kt`, `VaultHealthModels.kt` |
| `data/model/` | 16 | 12 Room entities/FTS + `MediaType`, `DurationBucket`, `MediaClipUri`, `SmartTagEngine` |
| `data/prefs/` | 1 | `MiniAppStateStore.kt` |
| `data/repository/` | 5 | `VaultRepository.kt` + 4 focused storage/import/creation/scanner delegates |
| `data/search/` | 1 | `SearchParser.kt` (tokenized query parser: `tag:`, `fav:`, `type:`, `in:`) |
| `data/storage/` | 1 | `StorageWatcher.kt` |
| `security/` | 30 | Keystore AES-GCM cipher, PBKDF2 PIN auth, biometric, EXIF sanitizer, ad-blocker, TOTP, QR, launcher alias, QS tile, `SettingsRegistry` |
| `ui/components/` | 29 | Shared sheets, dialogs, mini-player, privacy curtain, clipboard pill, transient banners |
| `ui/player/` | 24 | Video/Audio ExoPlayer state, HUD, gestures, EQ, LRC/SRT/VTT subtitles, trim, voice recorder |
| `ui/screens/` | 91 | All top-level screens + modularized subpackages (`cover/`, `vault/`, `markup/`, `pdf/`, `notes/`, `wallet/`, `settings/`, `diagnostics/`, `duplicates/`, `browser/`, `camera/`, `onboarding/`, `pin/`) |
| `ui/theme/` | 7 | `VaultPalette.kt`, `Color.kt`, `Type.kt`, `Dimens.kt`, `Motion.kt`, `Theme.kt`, `VaultThemeComponents.kt` |
| `ui/thumbs/` | 3 | `ThumbnailGenerator.kt`, `ThumbnailImage.kt`, `ThumbnailPolicy.kt` |
| `ui/util/` | 4 | `A11yUtils.kt`, `CalculatorEngine.kt`, `FormatUtils.kt`, `Haptics.kt` |
| `viewmodel/` | 12 | `VaultRoutes.kt`, `VaultViewModel.kt`, `VaultViewModelDelegates.kt`, and 9 domain delegates |
| `widget/` | 1 | `DisguiseGlanceWidgetProvider.kt` |

---

## 2. Tech Stack

| Category | Choice | Version / Source | Notes |
| --- | --- | --- | --- |
| Language | Kotlin | `2.2.10` (`gradle/libs.versions.toml`) | Pure Kotlin codebase; Java 11 source/target in `app/build.gradle.kts` |
| UI Framework | Jetpack Compose + Material 3 | Compose BOM `2024.09.00`, `material-icons-extended` | 100% Compose screens (only `widget_disguise_glance.xml` uses RemoteViews XML) |
| Navigation | Custom StateFlow Backstack | `VaultRoutes.kt` + `AppNavigation.kt` | `androidx.navigation:navigation-compose:2.8.9` is imported in Gradle but **unused** |
| Local Database | Room + SQLite FTS4 + KSP | Room `2.7.0`, KSP `2.3.6` | `VaultDatabase` v16 (`sim_vault_database.db`) |
| Media Playback | Jetpack Media3 ExoPlayer | `1.5.1` (`exoplayer`, `ui`, `session`) | Custom `VaultMediaDataSource` for random-access AES-GCM `vblob://` decryption |
| Image Loading | Coil (`coil-compose`) | `2.7.0` | Disk cache disabled globally in `VaultApplication.kt`; custom `VaultBlobCoilFetcher` |
| Camera / Scanning | CameraX | `1.5.0` (`camera2`, `core`, `lifecycle`, `view`) | Live capture, document scan PDF export, and QR/OTP frame analysis |
| Authentication | `androidx.biometric` + Keystore + PBKDF2 | `1.1.0` | `PinHasher` (PBKDF2WithHmacSHA256, 210k iters), `BiometricCryptoManager` |
| Storage & Metadata | `androidx.documentfile`, `android.media.ExifInterface`, `PdfRenderer`/`PdfDocument` | `documentfile:1.0.1`, platform SDK | Encrypted `vblob://` internal storage + legacy SAF tree URIs |
| Concurrency | Kotlin Coroutines & `StateFlow` | `1.10.2` (`core`, `android`) | MVVM + ViewModel delegates + `collectAsState()` |
| Embedded Web | Android `WebView` | Platform WebKit | Used in `PrivateBrowserScreen` with incognito cookie wipe & host ad-blocking |
| Build System | Android Gradle Plugin + Gradle | AGP `9.1.1`, Gradle `9.3.1` | Secrets Gradle Plugin `2.0.1`, Google Services `4.5.0` (`WARN` if `google-services.json` absent) |
| Testing | JUnit4 + Robolectric + Compose UI Test | JUnit `4.13.2`, Robolectric `4.16.1`, Coroutines Test `1.10.2` | Offline container note on Robolectric SDK 36 in Section 7 |
| Cloud / Backend | **None active** (100% offline-first) | — | Firebase BOM `34.17.0` + commented Retrofit/Moshi/DataStore/Firestore/AI deps remain dormant in `app/build.gradle.kts` |

---

## 3. Architecture

### Module & Data-Flow Diagram

```text
  [Android System Entry Points]
  ├── MainActivity (Single-Activity UI, FLAG_SECURE, PiP, Shake/Flip Sensors, Intent Share Receiver)
  ├── Activity Aliases (.AliasCalculator, .AliasNotes, .AliasWeather, .AliasClock) ──► MainActivity
  ├── VaultLockTileService (Quick Settings panic lock) & DisguiseGlanceWidgetProvider (Home widget)
  └── VaultMaintenanceJobService (24h JobScheduler: trash purge, LRU thumb prune, backup reminder)
            │
            ▼
  [UI & Navigation Layer] (`AppNavigation.kt` + `ui/screens/*`)
  ├── Switches screens via `VaultViewModel.currentScreen: StateFlow<Screen>` + `BackHandler`
  ├── Cover Screens (`SimCover`, `CalculatorCover`, `NotesCover`, `WeatherCover`, `ClockCover`, `PinEntry`)
  └── Unlocked Screens (`VaultMainScreen` [8 tabs], Players, Viewers, Camera, Browser, Wallet, Diagnostics)
            │
            ▼
  [Presentation / State Layer] (`viewmodel/VaultViewModel.kt` + 9 Delegates)
  ├── VaultSessionDelegate          (unlock/lock, decoy session, backstack, panic lock, intruder alert)
  ├── VaultMediaLibraryDelegate     (filtering, sorting, SearchParser, smart tags, windowed paging)
  ├── VaultFilterAndSearchDelegate  (saved filter presets, duration/folder/tag filters)
  ├── VaultMediaOpsDelegate         (import/export, batch rename/move/tag/fav/delete, EXIF scrub, PDF/audio state)
  ├── VaultNotesAndMiniAppsDelegate (sealed notes cache, Secret Wallet TOTP, Camera, Browser bookmarks)
  ├── VaultSecurityAndBackupDelegate / VaultBackupDelegate (v2 encrypted backup + dry-run verifier)
  ├── VaultSettingsAndAuditDelegate (appearance prefs, disguise mode, security audit logs)
  └── VaultHealthAndDbDelegate      (DB integrity check, VaultHealthAuditor, Safe Mode, legacy v1 backup)
            │
            ▼
  [Data & Cryptography Layer] (`data/*` & `security/*`)
  ├── VaultRepository + 4 Delegates (ImportExport, MediaCreation, SourceScanner, EncryptedVaultStorage)
  ├── VaultDatabase (Room v16: 11 tables + FTS4 virtual table) & DbGuard (pre-migration SQLite backup)
  ├── MasterVaultCipher (AES-256-GCM 1 MB chunks for `vblob://` files + `ENC1:` sealed text)
  ├── EncryptedMediaBridge (`VaultMediaDataSource` for Media3 + `VaultBlobCoilFetcher` for Coil)
  ├── PinSecurityManager + SettingsRegistry + MiniAppStateStore (SharedPreferences)
  └── BackupManager (legacy gzip/JSON v1 + PBKDF2/AES-GCM v2) & BackupDryRunVerifier
```

### Architectural Patterns

1. **Delegate-Decomposed `VaultViewModel`**: `VaultViewModel` (`498` lines) acts as a slim facade exposing combined `StateFlow` streams and delegating domain logic to 9 specialized helper classes (`VaultSessionDelegate`, `VaultMediaLibraryDelegate`, `VaultMediaOpsDelegate`, `VaultNotesAndMiniAppsDelegate`, etc.) wired in `VaultViewModelDelegates.kt`.
2. **Repository + Delegate Pattern**: `VaultRepository` composes `EncryptedVaultStorageDelegate`, `VaultImportExportDelegate`, `VaultMediaCreationDelegate`, and `VaultSourceScannerDelegate`.
3. **Single-Activity Custom Screen State Machine**: `AppNavigation.kt` switches across the sealed `Screen` hierarchy (`VaultRoutes.kt`) held in `VaultSessionDelegate._currentScreen`. Only `MainActivity` hosts Compose (`enableEdgeToEdge()`, `VaultTheme`, `PrivacyCurtainOverlay`, `ClipboardGuardPill`, `TransientHost`).
4. **Pure Domain Policies Tested on JVM**: Security rules (`AutoLockPolicy`, `AutoWipePolicy`, `LockoutPolicy`, `DecoyGate`, `BackupReminderPolicy`), `SearchParser`, `DurationBucket`, `SubtitleParser`, `LrcParser`, `LoopController`, and `CalculatorEngine` isolate pure logic away from Android framework dependencies.

### Entry Points

- **Application**: `app/src/main/java/com/example/VaultApplication.kt` — purges legacy plaintext thumbnails on startup, schedules `VaultMaintenanceScheduler`, configures Coil `ImageLoader` with `CachePolicy.DISABLED` and `VaultBlobCoilFetcher.Factory`.
- **Activity**: `app/src/main/java/com/example/MainActivity.kt` — enforces `FLAG_SECURE`, `setRecentsScreenshotEnabled(false)` (API 33+), `CrashGuard` Safe Mode check, PiP support, accelerometer shake/flip-to-lock listeners, `ACTION_SCREEN_OFF` receiver, incoming `ACTION_SEND`/`ACTION_SEND_MULTIPLE` share ingestion, and Quick Settings / App Shortcut dispatch.
- **Navigation Root**: `app/src/main/java/com/example/AppNavigation.kt` — renders the active `Screen`, `SecurityAlertSheet`, `VaultShareImportSheet`, and floating `AudioMiniPlayerBar` on secondary audit screens.

---

## 4. Features (Current)

### 4.1 Disguise Cover Screens (5 Switchable Utility Personas)
- **Summary**: Hides vault existence behind functional local utility apps and launcher icons.
- **User Behavior**:
  - **SIM Service** (`SimCoverScreen.kt`): Shows Jazz (`SIM 1`) and Zong (`SIM 2`) rows; tapping a carrier or long-pressing the `"SIM Service"` title triggers biometric/PIN auth -> optional post-auth SIM carrier helper sheet (Helpline dialer, USSD dialog, SIM Toolkit launcher) -> "Open Vault", or skips straight to vault if `goStraightToVault` is enabled.
  - **Calculator** (`CalculatorCoverScreen.kt`): Working standard & scientific (`DEG`/`RAD`, history, unit converter) calculator. Typing `<4..8 digit PIN>=` unlocks directly (real or decoy vault); long-pressing triggers biometric/PIN entry (`Screen.PinEntry`).
  - **My Notes** (`NotesCoverScreen.kt`): Decoy checklist/notes app (`Personal`, `Work`, `Ideas` categories persisted in `MiniAppStateStore`). Unlock via long-press on `"My Notes"` title, long-press FAB, 4 rapid taps on Search icon, or optional Biometric icon.
  - **Weather** (`WeatherCoverScreen.kt`): Interactive multi-city forecast (`°C`/`°F`, hourly forecast, AQI/UV/wind cards, custom city picker). Unlock via long-press temperature reading, 4 taps on city header, or Biometric icon.
  - **Desk Clock** (`ClockCoverScreen.kt`): Live clock, persistent alarms, countdown timer, stopwatch with laps. Unlock via long-press `"Desk Clock"` header, 4 rapid taps on clock face, or Biometric icon.
- **Files**: `ui/screens/{SimCoverScreen,CalculatorCoverScreen,NotesCoverScreen,WeatherCoverScreen,ClockCoverScreen}.kt`, `ui/screens/cover/*`, `ui/util/CalculatorEngine.kt`, `data/prefs/MiniAppStateStore.kt`, `security/DisguiseLauncherManager.kt`, `security/DisguiseShortcutSync.kt`, `widget/DisguiseGlanceWidgetProvider.kt`.
- **Edge Cases & Bugs**:
  - **High-severity launcher bug**: `DisguiseLauncherManager.applyDisguise()` (`DisguiseLauncherManager.kt:14-48`) maps `DisguiseMode.SIM_SERVICE` to `com.example.MainActivity` and disables every other key. Switching to Calculator/Notes/Weather/Clock disables `.MainActivity`—which is the `targetActivity` for all `<activity-alias>` entries, `VaultLockTileService`, `shortcuts.xml`, and `ACTION_SEND` share filters.
- **Status**: ⚠️ Partial (Cover UIs work well; dynamic launcher alias switching has the `MainActivity` component-disable bug).

### 4.2 Authentication, Biometrics, Decoy Vault & Intruder Capture
- **Summary**: PBKDF2 PIN auth, Android Keystore biometric unlock, decoy vault isolation, lockout backoff, auto-wipe, and front-camera intruder snapshots.
- **User Behavior**: 4–8 digit PIN (`PinEntryScreen.kt`), optional biometric prompt (`BiometricHelper.kt` / `BiometricCryptoManager.kt`), progressive lockout after failed attempts (`LockoutPolicy.kt`), optional Decoy PIN opening a fake empty/decoy workspace (`DecoyGate.kt`), optional silent front-camera intruder photo (`IntruderCaptureManager.kt`) surfaced in `SecurityAlertSheet` & `IntruderLogsScreen`, and inactivity auto-wipe (`AutoWipePolicy.kt`).
- **Files**: `security/{PinSecurityManager,PinAuthDelegate,PinHasher,BiometricCryptoManager,BiometricHelper,DecoyGate,LockoutPolicy,AutoLockPolicy,AutoWipePolicy,IntruderCaptureManager}.kt`, `ui/screens/{PinEntryScreen,IntruderLogsScreen,FirstTimePermissionsScreen}.kt`, `ui/components/{PinSetupDialog,PinChangeDialog,PinKeypadDialog,SecurityAlertSheet}.kt`.
- **Data / APIs**: `sim_service_security_prefs`, Room `intruder_events` & `security_audit_events`, CameraX (`ProcessCameraProvider` front camera), `BiometricPrompt`.
- **Edge Cases & Limitations**: Biometrics always unlock the real vault (`PinSecurityManager` has no decoy biometric key). Direct PIN launch (`isDirectPinLaunchEnabled`) bypasses cover screens cleanly.
- **Status**: ✅ Working

### 4.3 Privacy Shielding, Panic Gestures, Quick Tile & Clipboard Guard
- **Summary**: Prevents OS recents leaks and lets the user lock and purge transient secrets instantly.
- **User Behavior**: `FLAG_SECURE` screenshot/recents block (`MainActivity.kt:329`), `setRecentsScreenshotEnabled(false)`, background/focus-loss blur curtain (`PrivacyCurtainOverlay.kt`), shake-to-lock & face-down flip-to-lock accelerometer triggers (`MainActivity.kt:59-88`), lock on screen off, auto-clearing clipboard (`SensitiveClipboardManager.kt` + live countdown `ClipboardGuardPill.kt`), Quick Settings tile (`VaultLockTileService.kt`), and `PanicController.kt` (locks vault, stops audio, purges `EphemeralShareBridge`, clears memory thumb cache and saved browser tabs).
- **Files**: `MainActivity.kt`, `core/PanicController.kt`, `security/{SensitiveClipboardManager,EphemeralShareBridge,VaultLockTileService}.kt`, `ui/components/{PrivacyCurtainOverlay,ClipboardGuardPill}.kt`.
- **Edge Cases**: Opening `VaultLockTileService` depends on `MainActivity` being enabled (impacted if non-SIM launcher disguise disabled `MainActivity`).
- **Status**: ✅ Working (aside from the launcher alias interaction above)

### 4.4 Encrypted Media Storage (`vblob://`) & SAF Vault Sync
- **Summary**: Stores imported media in chunked hardware-encrypted AES-256-GCM blobs or legacy SAF folders, with crash-resilient transfer journaling.
- **User Behavior**: Import files via `+` FAB (`Copy` or `Move` via `OpenMultipleDocuments`), share files into SIM Service from other apps (`VaultShareImportSheet.kt`), or sync external SAF folders (`new` / `new2` / custom `SourceEntity` roots) with `.nomedia` creation and `StorageWatcher` SD-card offline banners. One-click migration (`migrateUnencryptedMediaToInternalVault`) moves legacy SAF files into `vblob://` internal blobs. Every import/export/restore is journaled in `operation_journal`.
- **Files**: `security/{MasterVaultCipher,EncryptedMediaBridge}.kt`, `data/repository/{VaultRepository,EncryptedVaultStorageDelegate,VaultImportExportDelegate,VaultSourceScannerDelegate}.kt`, `data/storage/StorageWatcher.kt`.
- **Data / APIs**: Android Keystore `"sim_vault_master_blob_key_v1"` (AES-256-GCM, 1 MB chunk header `VBLOB1` in `filesDir/vault_blobs/`), Room `vault_media`, `vault_sources`, `operation_journal`.
- **Edge Cases**: `preferEncryptedInternalVault` defaults to `true`. `VaultImportExportDelegate.importFiles` with `isMove = true` attempts `DocumentsContract.deleteDocument` after copying, which can silently fail on read-only providers (`runCatching`).
- **Status**: ✅ Working

### 4.5 Gallery Organization, Search, Batch Operations & Recycle Bin
- **Summary**: Multi-tab media browser with Home dashboard, nested/PIN-locked albums, full-text + faceted search, batch tools, and soft-delete Trash.
- **User Behavior**: Browse 8 `VaultTab`s (`ALL`, `PHOTOS`, `VIDEOS`, `AUDIO`, `DOCS_NOTES`, `ALBUMS`, `TRASH`, `SETTINGS`); adaptive `NavigationBar` (phones) vs `NavigationRail` (tablets/foldables); 2–4 column grid, masonry grid, or collapsible monthly Timeline view; Home dashboard with storage telemetry, pinned albums, favorites carousel, resume strip (`ResumeChip` / recent playback), and `GalleryChecklistScreen` (review unorganized `"Default"` items). Tokenized `SearchParser` (`tag:`, `fav:`, `type:`, `in:`) + SQLite FTS4 + saved filter presets (`UnifiedFilterSheet.kt`). Long-press multi-select enables batch favorite, tag, rename, move to album, EXIF scrub, SAF export, soft delete, restore, or permanent secure shred. Nested albums (`VaultAlbumEntity` `parentFolderName`) support custom icon/color, pinning, and per-album PBKDF2 PIN locks.
- **Files**: `ui/screens/VaultMainScreen.kt`, `ui/screens/vault/*`, `ui/screens/GalleryChecklistScreen.kt`, `data/search/SearchParser.kt`, `data/model/SmartTagEngine.kt`, `viewmodel/{VaultMediaLibraryDelegate,VaultFilterAndSearchDelegate,VaultMediaOpsDelegate}.kt`.
- **Edge Cases**: `displayedTabMedia` windows large unfiltered tabs at 120 items initially (`VaultMainScreen.kt:124-133`) with incremental load-more in `VaultMediaLibraryDelegate`. `batchRename` (`VaultMediaCreationDelegate.kt:318-328`) updates DB `fileName` even if underlying `DocumentFile.renameTo` fails, and is a metadata-only rename for `vblob://` blobs.
- **Status**: ✅ Working

### 4.6 Video Player
- **Summary**: Feature-dense ExoPlayer video viewer with gesture controls, PiP, AB loop, equalizer, external subtitles, frame capture, and clip trimming.
- **User Behavior**: Stream `content://`, `file://`, or `vblob://` videos (up to 4K) with pinch-to-zoom/pan, swipe-down to dismiss, brightness/volume vertical edge swipes, horizontal seek swipe, double-tap ±10s, HW/SW decoder toggle, fit/fill aspect modes, speed (`0.5x–2.0x`), 5-band equalizer + loudness enhancer, audio/subtitle track selection + `.srt`/`.vtt` loader with timing offset, timestamp bookmarks (`media_bookmarks`), AB loop + normal loop modes, frame capture to vault photo (`FrameCapture.kt`), non-destructive trim (`ClipUri` / clip extractor), Picture-in-Picture, resume memory (`PlaybackMemoryEntity`), and optional anti-leak watermark.
- **Files**: `ui/screens/VideoPlayerScreen.kt`, `ui/player/{VideoPlayerSessionState,VideoPlayerStage,VideoPlayerControlsOverlay,VideoPlayerControlBars,VideoPlayerBottomRails,VideoPlayerOverlays,VideoPlayerGestureAndModals,PlayerFeatureSheets,PlayerEqualizerManager,LoopController,SubtitleParser,FrameCapture,WindowControls,PlayerGuards,PlayerHud,PlayerSeekBar}.kt`, `ui/components/{VideoTrimDialog,WatermarkOverlay}.kt`.
- **Edge Cases**: SW decoder fallback is persisted per `vault_player_prefs`; non-Media3 `MediaMetadataRetriever` operations cannot decode `vblob://` directly unless `VaultMediaDataSource` or file slice is used — `ThumbnailGenerator` / `FrameCapture` handle `vblob://` via temporary or `MediaDataSource` paths (`⚠️ UNCLEAR — verify exact FrameCapture vblob handling`).
- **Status**: ✅ Working

### 4.7 Audio Player, Mini-Player & Confidential Voice Recorder
- **Summary**: Background queue-based audio player with visualizer, LRC lyrics, EQ, sleep timer, and encrypted AAC voice recording.
- **User Behavior**: Play vault audio/music/voice notes via persistent `AudioPlaybackController` (`VaultViewModel.audioController`), queue persistence (`MiniAppStateStore`), 5-band EQ, sleep timer (`SleepTimerManager`), synchronized `.lrc` lyrics (`LrcParser`), waveform visualization, bookmarks, and playback speed. In-app mic recorder (`VoiceRecorderManager.kt` + `VoiceRecorderDialog.kt`) records 44.1 kHz `.m4a` into `EncryptedVaultStorageDelegate` with `"voice"` tag.
- **Files**: `ui/screens/AudioPlayerScreen.kt`, `ui/player/{AudioPlaybackController,AudioPlayerComponents,AudioPlayerControls,LrcParser,SleepTimerManager,VoiceRecorderManager}.kt`, `ui/components/{AudioMiniPlayerBar,AudioWaveformCanvas,AudioEqualizerDialog,VoiceRecorderDialog}.kt`, `AppNavigation.kt`.
- **Edge Cases**: `AudioMiniPlayerBar` renders in `VaultMainScreen` and on `Diagnostics`, `Duplicates`, `IntruderLogs`, and `GalleryChecklist` (`AppNavigation.kt:303-308`), **not** across `SecretWallet`, `PrivateBrowser`, `PdfViewer`, `NoteViewer`, `PhotoViewer`, or `PrivateCamera`.
- **Status**: ✅ Working

### 4.8 Photo Viewer, Slideshow, Markup/Redaction & EXIF Privacy Scrubbing
- **Summary**: Zoomable gallery pager, Ken-Burns slideshow, pixelation/drawing redaction editor, and GPS/camera EXIF inspector & scrubber.
- **User Behavior**: Swipe/zoom/pan encrypted photos (`PhotoViewerScreen.kt`), launch timed/shuffled Ken-Burns `PhotoSlideshowScreen`, draw/highlight/blur/pixelate redactions (`PhotoMarkupScreen.kt` + `ui/screens/markup/PhotoMarkupBars.kt`) saved as new vault photos, and preview/strip GPS coordinates, device make/model, and timestamps individually or in batch (`ExifSanitizer.kt` + `VaultSecurityAndExifDialogs.kt`).
- **Files**: `ui/screens/{PhotoViewerScreen,PhotoSlideshowScreen,PhotoMarkupScreen,PhotoViewerComponents}.kt`, `ui/screens/markup/*`, `security/ExifSanitizer.kt`, `data/repository/EncryptedVaultStorageDelegate.kt`.
- **Edge Cases**: Batch EXIF scrub rewrites JPEG streams in place for `vblob://` blobs (`scrubSinglePhotoInPlace`); non-JPEG images return `false` for `ExifSanitizer`. Note that Coil `VaultBlobCoilFetcher` currently ignores EXIF orientation tags when decoding raw byte arrays (`⚠️ UNCLEAR — verify EXIF orientation handling on rotated JPEGs`).
- **Status**: ✅ Working

### 4.9 Encrypted Private Notes & PDF Reader
- **Summary**: Envelope-encrypted rich note editor and multi-page PDF reader with page memory, bookmarks, and per-page margin notes.
- **User Behavior**: Create/edit Markdown-friendly private notes stored as `ENC1:` AES-GCM ciphertext (`MasterVaultCipher.sealText`) in `VaultMediaItem.noteContent`; unlocked plaintext is indexed strictly in RAM (`VaultNotesAndMiniAppsDelegate.notePlaintextCache`) and wiped on lock. View PDFs (`PdfViewerScreen.kt` + `ui/screens/pdf/*`) via native `PdfRenderer` with persistent last-read page (`PlaybackMemoryEntity.lastPdfPage`), page jump/thumbnail strip, bookmarks, and per-page notes (`MiniAppStateStore`).
- **Files**: `ui/screens/{NoteViewerScreen,PdfViewerScreen,NoteMarkdownUtils}.kt`, `ui/screens/notes/*`, `ui/screens/pdf/*`, `viewmodel/VaultNotesAndMiniAppsDelegate.kt`, `data/repository/VaultMediaCreationDelegate.kt`.
- **Edge Cases**: Encrypted notes are excluded from SQLite FTS4 (`VaultMediaFts.kt`) by design for privacy, so full-text note search works only after `refreshUnlockedNoteIndex()` completes following unlock.
- **Status**: ✅ Working

### 4.10 Secret Wallet & 2FA TOTP Authenticator
- **Summary**: Sealed credential safe supporting logins, cards, bank notes, recovery keys, password health analysis, and live TOTP codes + Google Authenticator `otpauth-migration://` QR import.
- **User Behavior**: Store/search/filter entries across categories (`WalletCategory` in `SecretWalletEntry.kt`), view password reuse/strength diagnostics (`WalletHealthAnalyzer.kt`), rotate passwords, copy secrets with auto-clearing clipboard, view 30-second countdown TOTP codes (`TotpGenerator.kt`), and import `otpauth://` or Google Authenticator protobuf batch migrations (`OtpMigrationParser.kt`) via CameraX QR scanner or gallery QR decoding (`QrCodeDecoder.kt`, `QrReedSolomon.kt`). Can also launch `PrivateBrowser` with a credential fill banner.
- **Files**: `ui/screens/SecretWalletScreen.kt`, `ui/screens/wallet/*`, `data/model/SecretWalletEntry.kt`, `security/{SecretWalletCrypto,TotpGenerator,OtpMigrationParser,QrCodeDecoder,QrPayloadAndTables,QrReedSolomon,WalletHealthAnalyzer}.kt`.
- **Data / APIs**: Room `secret_wallet` table; `SecretWalletCrypto` / `MasterVaultCipher` AES-GCM; completely hidden in decoy mode (`isDecoyActive`).
- **Status**: ✅ Working

### 4.11 Private Camera, Document Scanner & QR 2FA Scanner
- **Summary**: In-app CameraX capture saving photos, multi-page PDFs, or 2FA secrets directly into encrypted vault storage without touching the system gallery.
- **User Behavior**: Switch among `CameraCaptureMode` (`PHOTO`, `SCAN_PDF`, `QR_2FA`), capture and review multi-page scanned bitmaps -> compile to PDF (`VaultMediaCreationDelegate.saveScannedPdf`), or scan QR codes for `SecretWallet`.
- **Files**: `ui/screens/PrivateCameraScreen.kt`, `ui/screens/camera/*`, `viewmodel/VaultNotesAndMiniAppsDelegate.kt`.
- **Data / APIs**: `CAMERA` runtime permission, CameraX `1.5.0`, `android.graphics.pdf.PdfDocument`.
- **Status**: ✅ Working

### 4.12 Private Browser (Tracker Blocking & HTTPS-Only)
- **Summary**: Incognito multi-tab `WebView` with host-based tracker/ad blocking, HTTPS upgrade toggle, bookmarks, credential handoff, and streaming encrypted downloads.
- **User Behavior**: Browse across tabs, toggle Ad/Tracker blocking (`BrowserAdBlocker.kt`) & HTTPS-only enforcement, inspect live blocked-tracker/request stats (`BrowserSessionTracker`), save bookmarks (`browser_bookmarks`), autofill pending Secret Wallet username/password via clipboard/banner, and stream downloads (up to 250 MB) straight into `vblob://` blobs with optional JPEG EXIF stripping (`EncryptedVaultStorageDelegate.streamBrowserDownloadToVault`).
- **Files**: `ui/screens/PrivateBrowserScreen.kt`, `ui/screens/browser/*`, `security/BrowserAdBlocker.kt`, `data/model/BrowserBookmarkEntity.kt`.
- **Edge Cases**: Uses `INTERNET` permission. Cookie storage and WebView cache/history are cleared on session wipe / lock / panic lock.
- **Status**: ✅ Working

### 4.13 Backups (v1 Metadata & v2 Encrypted Vault), Dry-Run Verifier & Maintenance
- **Summary**: Local encrypted backup archive creation/verification/restore, scheduled backup reminder policy, health audit, and duplicate detector.
- **User Behavior**: Export/restore unencrypted metadata JSON (`VaultHealthAndDbDelegate` / `BackupManager`) or PBKDF2+AES-GCM passphrase-encrypted `.svb` v2 vault archives (`VaultBackupDelegate` + `SettingsScreen`), run non-destructive **Dry-Run Backup Verification** (`BackupDryRunVerifier.kt` previews counts, bytes, and schema without overwriting), configure reminder intervals + `POST_NOTIFICATIONS` (`BackupReminderPolicy.kt`), run `VaultHealthAuditor`, or scan for byte/hash duplicates (`DuplicateFinder.kt` + `DuplicatesScreen.kt`).
- **Files**: `data/backup/{BackupModels,BackupJsonSerializer,BackupManager,BackupDryRunVerifier}.kt`, `data/health/{VaultHealthAuditor,VaultHealthModels}.kt`, `data/duplicate/DuplicateFinder.kt`, `data/background/VaultMaintenanceJobService.kt`, `security/BackupReminderPolicy.kt`, `ui/screens/{SettingsScreen,DiagnosticsScreen,DuplicatesScreen}.kt`, `ui/screens/settings/*`, `ui/screens/diagnostics/*`.
- **Edge Cases & Bugs**:
  - **Health Auditor `vblob://` bug**: `VaultHealthAuditor.isUriReadable()` (`VaultHealthAuditor.kt:113-133`) does not recognize `vblob://` URIs, so internal encrypted files fail readability checks and get deleted from `vault_media` if the user runs **Repair**.
  - **Duplicate Finder `vblob://` limitation**: `DuplicateFinder.openStream()` (`DuplicateFinder.kt:111-135`) lacks `vblob://` handling, falling back to hashing the unique UUID `uriString`, so duplicate encrypted files are missed.
- **Status**: ⚠️ Partial (Backup/Verifier/Diagnostics UI work; `VaultHealthAuditor` and `DuplicateFinder` have real `vblob://` scheme bugs).

### 4.14 Appearance Studio & Bilingual Strings
- **Summary**: Extensive theming engine (6 palettes incl. Material You wallpaper dynamic, 4 theme modes incl. scheduled, 4 surface styles, 3 font pairings, 4 text scales, OLED extra-dim).
- **User Behavior**: Customize vault & per-cover polarity independently (`CoverThemePolicy`), switch font styles (`Plus Jakarta Sans`, `Playfair Display`, `Space Grotesk`, `Inter`, `JetBrains Mono`), adjust OLED dim overlay (`0%–65%`), toggle ambient tab tinting. Partial Urdu (`res/values-ur/strings.xml`, 33 cover/auth strings) + English (`res/values/strings.xml`).
- **Files**: `ui/theme/*`, `ui/screens/settings/{AppearanceStudioContent,AppearanceStudioSections}.kt`, `ui/components/{QuickAppearanceSheet,QuickAppearanceSections}.kt`, `app/src/main/res/font/*.ttf`.
- **Status**: ✅ Working (core vault UI strings remain mostly hardcoded English inside Composables; `res/values-ur/` translates cover/auth strings).

---

## 5. UI / UX

### Screen-by-Screen Inventory (`VaultRoutes.kt` + `VaultTab`)

| Route (`Screen`) / Tab | File Path | Purpose |
| --- | --- | --- |
| `Screen.SimCover` | `ui/screens/SimCoverScreen.kt` | Default disguise: black/surface SIM utility with Jazz/Zong auth rows |
| `Screen.CalculatorCover` | `ui/screens/CalculatorCoverScreen.kt` | Working calculator + scientific strip + history + converter disguise |
| `Screen.NotesCover` | `ui/screens/NotesCoverScreen.kt` | Decoy notes app with categories & pinned decoy notes |
| `Screen.WeatherCover` | `ui/screens/WeatherCoverScreen.kt` | Interactive multi-city forecast disguise |
| `Screen.ClockCover` | `ui/screens/ClockCoverScreen.kt` | Bedside clock, alarms, timer, and stopwatch disguise |
| `Screen.PinEntry` | `ui/screens/PinEntryScreen.kt` | 4–8 digit PIN pad, lockout timer, optional decoy hint, biometric button |
| `Screen.FirstTimePermissions` | `ui/screens/FirstTimePermissionsScreen.kt` | Initial onboarding checklist for permissions/storage setup |
| `Screen.VaultMain` (8 tabs) | `ui/screens/VaultMainScreen.kt` | Main workspace: `ALL` (Home), `PHOTOS`, `VIDEOS`, `AUDIO`, `DOCS_NOTES`, `ALBUMS`, `TRASH`, `SETTINGS` |
| `Screen.PhotoViewer(mediaId)` | `ui/screens/PhotoViewerScreen.kt` | Swipeable zoomable viewer, EXIF scrub, favorite, share, markup, slideshow |
| `Screen.PhotoSlideshow(mediaId)` | `ui/screens/PhotoSlideshowScreen.kt` | Fullscreen crossfade Ken-Burns slideshow with speed chips & shuffle |
| `Screen.PhotoMarkup(mediaId)` | `ui/screens/PhotoMarkupScreen.kt` | Redaction brush/blur/boxes & crop/annotate editor |
| `Screen.VideoPlayer(mediaId)` | `ui/screens/VideoPlayerScreen.kt` | Fullscreen ExoPlayer stage, gestures, tracks, EQ, bookmarks, trim, PiP |
| `Screen.AudioPlayer(mediaId)` | `ui/screens/AudioPlayerScreen.kt` | Queue player, waveform, LRC lyrics, EQ, sleep timer, speed |
| `Screen.NoteViewer(mediaId)` | `ui/screens/NoteViewerScreen.kt` | Encrypted note reader & editor |
| `Screen.PdfViewer(mediaId)` | `ui/screens/PdfViewerScreen.kt` | Multi-page PDF renderer, thumbnail strip, page bookmarks & margin notes |
| `Screen.SecretWallet` | `ui/screens/SecretWalletScreen.kt` | Credential cards, live TOTP rings, password health sheet, QR import |
| `Screen.PrivateCamera(mode)` | `ui/screens/PrivateCameraScreen.kt` | CameraX photo / multi-page PDF scan / QR 2FA capture |
| `Screen.PrivateBrowser` | `ui/screens/PrivateBrowserScreen.kt` | Tabbed incognito WebView, adblock stats, HTTPS-only, bookmarks, downloads |
| `Screen.GalleryChecklist` | `ui/screens/GalleryChecklistScreen.kt` | Triage list for unorganized media in `"Default"` album |
| `Screen.Duplicates` | `ui/screens/DuplicatesScreen.kt` | Duplicate collision groups with quick clean / reclaim metrics |
| `Screen.IntruderLogs` | `ui/screens/IntruderLogsScreen.kt` | Front-camera failed-PIN photo & timestamp audit list |
| `Screen.Diagnostics` | `ui/screens/DiagnosticsScreen.kt` | Vault health audit, repair trigger, DB integrity, safe-mode & debug logs |

### Design System, Palette & Typography

- **Palettes (`VaultPalette.kt`)**:
  - `WALLPAPER_DYNAMIC` (`0xFF38BDF8` / `0xFF818CF8` dark, Android 12+ `dynamicDarkColorScheme`/`dynamicLightColorScheme`), `EMERALD_MINT` (default: `#10B981` / `#34D399` / `#059669`), `AURORA_CYAN` (`#0284C7` / `#2DD4F0`), `CYBER_VIOLET` (`#6366F1` / `#8B7BFF`), `SUNSET_AMBER` (`#D97706` / `#F59E0B`), `STEALTH_MONO` (`#64748B` / `#CBD5E1`).
- **Surface Polarities (`Color.kt`)**:
  - Dark `AMOLED`: `bg = #000000`, `surface1 = #0A0C12`, `surface2 = #11151E`, `surface3 = #1A2030`, `textPrimary = #F3F6FB`.
  - Dark `MIDNIGHT_DUSK`: `bg = #0B101B`, `surface1 = #131A29`, `surface2 = #1C2538`, `surface3 = #253149`.
  - Light `DAYLIGHT`: `bg = #F4F7FB`, `surface1 = #FFFFFF`, `surface2 = #EDF2F7`, `surface3 = #E2E8F0`, `textPrimary = #0F172A`.
  - Light `WARM_SEPIA`: `bg = #FBF5E8`, `surface1 = #FFFDF8`, `surface2 = #F3E9D6`, `textPrimary = #332619`.
  - Semantic accents: `success = #34D399` (dark) / `#059669` (light), `warning = #FBBF24`, `danger = #F87171`; media category tints `photos = #F59E0B`, `videos = #8B7BFF`, `audio = #2DD4F0`, `files = #34D399`.
- **Typography (`Type.kt`, `app/src/main/res/font/`)**: Locally bundled TTF fonts (`plus_jakarta_sans.ttf`, `inter.ttf`, `playfair_display.ttf`, `space_grotesk.ttf`, `jetbrains_mono.ttf`) paired into 3 presets (`MODERN_GEOMETRIC`, `EDITORIAL_CLASSIC`, `COMPACT_UTILITY`) and 4 scale presets (`0.90x`–`1.24x`).
- **Spacing & Radii (`Dimens.kt`)**: Strict 4 dp grid (`s1=4dp`, `s2=8dp`, `s3=12dp`, `s4=16dp`, `s6=24dp`), `Touch = 48dp`, `RadiusChip = 12dp`, `RadiusCard = 20dp`, `RadiusSheet = 28dp`, `RadiusPill = 28dp`, `maxContentWidth = 720dp`.
- **Layout & Navigation Model**: Uses `WindowWidthSizeClass` (`rememberWindowClass()` in `Theme.kt`): `Compact` renders a translucent floating pill `VaultFloatingBottomBar` (Home, Photos, Videos, Albums, Settings); `Medium`/`Expanded` switches to a side `VaultNavigationRail` exposing all primary tabs plus Audio, Docs, and Secret Wallet directly. On compact phones, `Audio`, `Docs & Notes`, `Trash`, `Wallet`, `Browser`, `Camera`, and tools are reached from the **Home** quick actions or top-bar **Tools Drawer**.
- **Accessibility & Animations**: Minimum 48 dp touch targets enforced via `Dimens.Touch` and `minimumInteractiveComponentSize()`, `Modifier.testTag(...)` on interactive elements, high-contrast daylight option, TalkBack `contentDescription` on cover/nav items, `Haptics` helper respecting `isHapticEnabled`, `Motion.spring()`/`Crossfade`/ambient tint transitions (`VaultThemeComponents.kt`), and `PrivacyCurtainOverlay` blur/shield when unfocused.
- **Look & Feel**: "Obsidian Aurora" glassmorphic dark aesthetic (or clean Daylight / Warm Sepia paper modes) inside the vault; utilitarian, unadorned OEM-style UI on cover screens to minimize suspicion.

---

## 6. Data & State

### Room Database (`VaultDatabase.kt`, Version `16`, `sim_vault_database.db`)

12 registered entities (11 tables + 1 FTS4 table), with manual migrations `MIGRATION_9_10` through `MIGRATION_15_16`:

| Table / Entity | Key Columns & Types | Purpose |
| --- | --- | --- |
| `vault_media` (`VaultMediaItem`) | `id: Long` (PK), `uriString: String` (unique), `originalPathOrUri: String`, `originalDirectory: String`, `fileName: String`, `mimeType: String`, `mediaType: String`, `fileSizeBytes: Long`, `durationMs: Long`, `dateAdded: Long`, `width: Int`, `height: Int`, `isFavorite: Boolean`, `folderName: String`, `noteContent: String`, `isTrash: Boolean`, `trashTimestamp: Long`, `lastPlayedPositionMs: Long`, `sourceId: String`, `partialHash: String?`, `tagsCsv: String`, `isEncryptedInternal: Boolean` | Core index of all photos, videos, audio, docs, encrypted notes, and clips |
| `vault_media_fts` (`VaultMediaFts`) | FTS4 over `fileName`, `folderName`, `tagsCsv` (`contentEntity = VaultMediaItem`) | Fast metadata search (intentionally excludes `noteContent` ciphertext) |
| `vault_albums` (`VaultAlbumEntity`) | `folderName: String` (PK), `iconKey: String`, `accentHex: Long`, `isPinned: Boolean`, `updatedAt: Long`, `parentFolderName: String`, `isLocked: Boolean`, `pinHashHex: String`, `pinSaltHex: String`, `pinIterations: Int` | Nested album hierarchy, appearance, pinning, and per-album PIN locks |
| `secret_wallet` (`SecretWalletEntry`) | `id: Long` (PK), `title: String`, `category: String`, `usernameOrHint: String`, `encryptedPayload: String`, `isFavorite: Boolean`, `updatedAt: Long` | Hardware-encrypted credential/TOTP/card records (`ENC1:` payload JSON) |
| `playback_memory` (`PlaybackMemoryEntity`) | `mediaId: Long` (PK), `lastPositionMs: Long`, `durationMs: Long`, `lastSpeed: Float`, `lastLoopMode: Int`, `lastPdfPage: Int`, `pdfPageCount: Int`, `updatedAt: Long` (indexed) | Resume position/speed/loop for video/audio + last read page for PDFs |
| `media_bookmarks` (`MediaBookmarkEntity`) | `id: Long` (PK), `mediaId: Long` (indexed), `positionMs: Long` (indexed), `label: String`, `createdAt: Long` | Timestamped markers in video & audio players |
| `intruder_events` (`IntruderEventEntity`) | `id: Long` (PK), `timestamp: Long`, `attemptedPinLength: Int`, `photoUri: String?`, `isSeen: Boolean` | Failed unlock logs and front-camera capture paths |
| `security_audit_events` (`SecurityAuditEventEntity`) | `id: Long` (PK), `timestamp: Long`, `category: String`, `severity: String`, `title: String`, `detail: String` | Security timeline (unlocks, failures, locks, panics, maintenance) |
| `vault_sources` (`SourceEntity`) | `id: Long` (PK), `label: String`, `folderName: String`, `treeUri: String`, `enabled: Boolean`, `hideState: String`, `itemCount: Int`, `totalBytes: Long`, `lastScanAt: Long` | Synced external SAF folder sources (`new`, `new2`, user trees) |
| `operation_journal` (`OperationJournalEntity`) | `operationId: String` (PK), `operationType: String`, `sourceUri: String`, `destUri: String`, `fileSizeBytes: Long`, `bytesTransferred: Long`, `stage: String`, `timestamp: Long`, `sanitizedError: String?` | Crash-safe journal for copy/move/export/restore transfers |
| `saved_filter_views` (`SavedFilterViewEntity`) | `id: Long` (PK), `name: String`, `tabScope: String`, `sourceId: String?`, `folderName: String?`, `tagFilter: String`, `favoritesOnly: Boolean`, `sortOption: String`, `durationBucket: String`, `gridColumns: Int`, `createdAt: Long` | User-saved filter presets shown in `CompactFilterBar` |
| `browser_bookmarks` (`BrowserBookmarkEntity`) | `id: Long` (PK), `title: String`, `url: String`, `createdAt: Long` | Private Browser saved bookmarks |

### Other Storage & Preferences

- **`filesDir/vault_blobs/*.vblob`**: AES-256-GCM 1 MB-chunked encrypted media blobs (`MasterVaultCipher`, Keystore key `sim_vault_master_blob_key_v1`).
- **`cacheDir/ephemeral_share/` & `cacheDir/vault_thumbs/`**: Decrypted temporary share copies (purged on lock/panic/startup) and 100 MB LRU encrypted/cached thumbnails.
- **`sim_service_security_prefs`** (`PinSecurityManager` + `SettingsRegistry`): PIN/Decoy PBKDF2 hashes, biometric wrapped keys, disguise mode, theme/palette/typography settings, lockout counters, auto-lock/auto-wipe/clipboard timers, backup schedule timestamps.
- **`vault_miniapp_state_prefs`** (`MiniAppStateStore`): Decoy calculator history, decoy notes JSON, clock alarms/timer preset, weather city/unit prefs, audio queue IDs, PDF bookmarks & per-page notes, Private Browser tabs & adblock/HTTPS toggles.
- **`vault_player_prefs` & `crash_guard`**: ExoPlayer decoder mode, loop/resume modes, crash timestamps for `SafeMode`.

### Auth & Permissions Model

- **Hardware & System Auth**: Primary vault access via PBKDF2 PIN (`PinHasher`) or `BiometricPrompt`; secondary Decoy PIN switches `VaultSessionDelegate._isDecoyActive = true` (read-isolated empty/decoy view; wallet, intruder logs, and audit writes suppressed). Sub-albums can optionally set independent PBKDF2 PINs.
- **Manifest Permissions (`AndroidManifest.xml`)**:
  - Install-time: `INTERNET` (solely for `PrivateBrowserScreen`), `USE_BIOMETRIC`, `FOREGROUND_SERVICE`, `WAKE_LOCK`, `VIBRATE`.
  - Runtime (requested in Compose where used): `CAMERA` (Private Camera & Intruder capture), `RECORD_AUDIO` (Voice Recorder), `POST_NOTIFICATIONS` (optional scheduled local backup reminder).
  - Explicitly omitted: `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `READ_MEDIA_*`, `MANAGE_EXTERNAL_STORAGE`, `READ_PHONE_STATE`. Media access uses SAF document pickers and Android Photo Picker (`PickVisualMedia`).

---

## 7. How to Run / Build / Test / Deploy

### Prerequisites

- **JDK**: Java 17+ runtime (Gradle compiles with Java 11 source/target compatibility in `app/build.gradle.kts`).
- **Android SDK**: `compileSdk = 36` (minor API level 1), `minSdk = 26`, `targetSdk = 36`, configured via `ANDROID_SDK_ROOT`. Never create `local.properties` in cloud containers.
- **Gradle**: `9.3.1` (`gradle` binary on PATH in container, or `./gradlew` in standard local Android Studio / CLI setups).

### Setup & Configuration

1. Clone or open the repository root in Android Studio / CLI.
2. *(Optional)* Copy `.env.example` to `.env` if needed by the Secrets Gradle Plugin (no keys are required for current offline features).
3. Debug builds sign with `debug.keystore` (`storePassword = "android"`, `keyAlias = "androiddebugkey"`). `googleServices` uses `MissingGoogleServicesStrategy.WARN`, so no `google-services.json` is needed.

### Common Commands

> Note: In the cloud build container, use `gradle` directly (`gradlew` wrapper is absent/unsupported in container). Locally, `./gradlew` works normally.

- **Build Debug APK**:
  ```bash
  gradle :app:assembleDebug
  ```
- **Run Unit Tests (JVM)**:
  ```bash
  gradle :app:testDebugUnitTest
  ```
- **Run a Single Pure-JVM Test Class** (e.g., `StartupAndVideoPlayerFixTest` or `PinHasherTest`):
  ```bash
  gradle :app:testDebugUnitTest --tests "com.example.StartupAndVideoPlayerFixTest"
  ```
- **Android Lint**:
  ```bash
  gradle :app:lintDebug
  ```
- **Run Dev Preview / Emulator**: Open project in Android Studio and launch on an API 26–36 emulator or physical device (remember no emulator/`adb` runs inside the cloud build container).

### Testing Caveats

- Tests live in `app/src/test/java/com/example/` (44 test files covering crypto, policies, Room migrations, parser logic, and layout contracts).
- **Offline Robolectric Caveat**: `ExampleRobolectricTest.kt` uses `@Config(sdk = [36])` with Robolectric `4.16.1`. In offline environments without pre-cached Android 36 Robolectric framework jars, Robolectric tests may fail to download SDK jars while pure-JVM JUnit4 tests pass cleanly.

### Deployment / Signing (`app/build.gradle.kts`)

- `debug` builds use `signingConfigs["debugConfig"]` (`debug.keystore`).
- `release` builds use `signingConfigs["release"]` fed by environment variables `KEYSTORE_PATH` (default `${rootDir}/my-upload-key.jks`), `STORE_PASSWORD`, and `KEY_PASSWORD` (`keyAlias = "upload"`). `isMinifyEnabled = false` and `isCrunchPngs = false`. Keep `allowBackup="false"` in `AndroidManifest.xml` intact for vault security.

---

## 8. Conventions & Code Style

- **Strict 500-Line Modularity**: Every Kotlin source file is kept under ~500 lines (`VaultViewModel.kt` is 498 lines; `VaultMainChrome.kt` is 498; `AppearanceStudioContent.kt` is 497). Split new large features into sibling `*Parts.kt`, `*Sections.kt`, `*Dialogs.kt`, or `*Delegate.kt` files.
- **Formatting**: `kotlin.code.style=official` (`gradle.properties`), 4-space indentation, explicit imports (no unused wildcard sprawl).
- **Naming Rules**:
  - Screens end with `Screen.kt`; sheets/dialogs with `Sheet.kt` / `Dialog.kt` / `Dialogs.kt`; ViewModel & Repository slices with `Delegate.kt`.
  - Compose interactive components carry `Modifier.testTag("snake_case_name")`.
  - Use `VColor.*` / `Dimens.*` tokens rather than hardcoded hex colors or raw dp constants in screens.
  - Use `BackHandler` on all custom sub-screens and cover sheets.
- **Folder Organization**: Feature UI helpers go in subpackages under `ui/screens/<feature>/`; reusable cross-screen widgets go in `ui/components/`; cryptography, policy math, and receivers go in `security/`.
- **Commit / Branch Conventions**: `⚠️ UNCLEAR — verify` (no `.git` hook templates, `CONTRIBUTING.md`, or changelog commit spec exists in the workspace).

---

## 9. Known Issues, TODOs & Tech Debt

### TODO / FIXME / Suppression Audit
- **TODO / FIXME / HACK comments**: **0** occurrences found across `app/src/`.
- **Compiler/Lint Suppressions (5 total)**:
  1. `ui/screens/PrivateBrowserScreen.kt:49` & `ui/screens/browser/BrowserWebHost.kt:99` — `@SuppressLint("SetJavaScriptEnabled")` (intentional for `PrivateBrowser` WebView).
  2. `ui/player/VoiceRecorderManager.kt:53` — `@Suppress("DEPRECATION")` (pre-API 31 `MediaRecorder()` constructor fallback).
  3. `security/BiometricCryptoManager.kt:155` — `@Suppress("DEPRECATION")` (fallback biometric key protection).
  4. `security/VaultLockTileService.kt:55` — `@Suppress("DEPRECATION")` (pre-API 34 `startActivityAndCollapse(Intent)` fallback).

### Known Bugs & Broken Edge Cases

1. **`VaultHealthAuditor` marks `vblob://` items as broken** (`data/health/VaultHealthAuditor.kt:113-133`): `isUriReadable()` only handles `"file"`, `"content"`, and `File(rawUri).exists()`. Every internal AES-GCM `vblob://` file evaluates to `false`, causing Health Check to list all encrypted vault items in `brokenUriIds`. Running **Repair** deletes valid `vault_media` DB rows while leaving `.vblob` files orphaned on flash! Also, `VaultHealthAuditor.repair()` (`lines 94-103`) deletes only 0-byte thumbnails yet reports `clearedThumbCacheBytes = report.thumbnailCacheBytes` (the full directory size).
2. **`DuplicateFinder` ignores `vblob://` content** (`data/duplicate/DuplicateFinder.kt:111-135`): `openStream()` does not decrypt or stream `vblob://` blobs, so exception fallback hashes the random UUID `uriString`. Identical encrypted files inside the internal vault are never grouped as duplicates.
3. **Disguise Launcher disables `MainActivity`** (`security/DisguiseLauncherManager.kt:14-48` & `AndroidManifest.xml:53-138`): `DisguiseMode.SIM_SERVICE` maps to `com.example.MainActivity`, while the other 4 disguises map to `<activity-alias>` entries targeting `.MainActivity`. Switching away from `SIM_SERVICE` disables `.MainActivity` directly—which on Android breaks the `<activity-alias>` target itself, `VaultLockTileService` explicit intents, `shortcuts.xml` intents, notification intents, and `ACTION_SEND` share-sheet receivers.
4. **Hardcoded `VaultMain` back-navigation** (`AppNavigation.kt:141, 168, 204, 214, 231, 251, 258, 265, 272, 279, 298`): Almost all sub-screens ignore `viewModel.popBackStack()` and call `viewModel.navigateTo(Screen.VaultMain)` directly (creating inconsistent back behavior when opening a photo/PDF/note from `GalleryChecklist`, `Duplicates`, or `SecretWallet`→`PrivateBrowser`).
5. **`AudioMiniPlayerBar` missing on several screens** (`AppNavigation.kt:303-308`): Audio mini-player is rendered in `VaultMainScreen` and 4 utility screens (`Diagnostics`, `Duplicates`, `IntruderLogs`, `GalleryChecklist`), but disappears when browsing `SecretWallet`, `PrivateBrowser`, `PdfViewer`, `NoteViewer`, `PhotoViewer`, or `PrivateCamera`.
6. **Stale Documentation & Unused Dependencies**:
   - Root `/README.md` describes an old v4 `.nomedia`-only version (claiming no `INTERNET` permission and only SIM cover) and contradicts the v16 codebase.
   - `app/build.gradle.kts` includes `libs.androidx.navigation.compose` even though navigation is handled via StateFlow (`AppNavigation.kt`); `AndroidManifest.xml` declares `FOREGROUND_SERVICE` without a foreground service class or `FOREGROUND_SERVICE_*` type.
7. **Orphaned Data Cleans**: `MiniAppStateStore` stores `doc_bookmarks_<mediaId>` and `pdf_page_notes_<mediaId>` in `SharedPreferences`, which are not purged when the corresponding media item is permanently shredded.

---

## 10. Open Areas for Improvement

### 🐛 Likely Bug Fixes (Highest Priority)
1. **Fix `DisguiseLauncherManager` target-activity disabling**: Add `<activity-alias android:name=".AliasSimService" android:targetActivity=".MainActivity">` for the launcher `MAIN`/`LAUNCHER` intent filter, remove `LAUNCHER` from `.MainActivity`, keep `.MainActivity` permanently enabled, and switch `ALIAS_MAP[SIM_SERVICE]` to `.AliasSimService`.
2. **Teach `VaultHealthAuditor` to inspect `vblob://` headers & orphan blobs**: Update `isUriReadable()` in `VaultHealthAuditor.kt` to check `VaultBlobUri.resolveFile(context, rawUri)` + `MasterVaultCipher.readHeader(file) != null`, scan `filesDir/vault_blobs/` for orphaned `.vblob` files not referenced in `vault_media`, and report exact deleted bytes during thumbnail pruning.
3. **Support `vblob://` in `DuplicateFinder.computePartialHash()`**: Extend `DuplicateFinder.openStream()` (or read slices via `MasterVaultCipher.readSlice`) so head/tail SHA-256 comparison works across `vblob://` encrypted files as well as `content://` and `file://`.
4. **Clean up per-document `MiniAppStateStore` keys on purge/shred**: Delete `doc_bookmarks_<id>` and `pdf_page_notes_<id>` in `VaultRepository` permanent delete/shred flows.

### 🧭 UX Flow Improvements
5. **Consistent `popBackStack()` routing in `AppNavigation.kt`**: Replace hardcoded `navigateTo(Screen.VaultMain)` `onBack` callbacks with `if (!viewModel.popBackStack()) viewModel.navigateTo(Screen.VaultMain, false)`, and ensure duplicate pushes don't clutter the stack.
6. **Persist `AudioMiniPlayerBar` across `SecretWallet`, `PrivateBrowser`, `PdfViewer`, and `NoteViewer`**: Add those routes (with safe bottom padding so FABs/toolbars don't overlap) to `AppNavigation.kt` or host it in a shared scaffold wrapper.
7. **Global Search access & deep-linking improvements**: Expose Global Search directly from secondary views (like `Albums` or `GalleryChecklist`) and remember last-opened PDF/note scroll state inside `ScrollStore` across tab switches.

### ✨ Existing-Feature Enhancements
8. **Encrypted Secret Wallet Full Backup Coverage**: Verify/extend `BackupManager` v2 `.svb` archives (`BackupJsonSerializer.kt`) to export and restore `SecretWalletEntry`, `BrowserBookmarkEntity`, `VaultAlbumEntity` metadata (including locked-folder status/theme), and PDF page notes under the user's passphrase—not just media/settings metadata (`⚠️ UNCLEAR — verify current v2 serializer coverage before modifying`).
9. **EXIF Orientation + Full Lossless EXIF Scrubbing**: Ensure `VaultBlobCoilFetcher` applies EXIF rotation matrix on decode and extend `ExifSanitizer` to strip PNG/WebP metadata chunks (`tEXt`/`iTXt`/`eXIf`), rather than silently skipping non-JPEG files.
10. **Decoy Vault Realistic Seeding & Biometric Behavior Choice**: Allow users to customize decoy albums/photos (not just empty/synthetic decoy mode) and clarify in Settings how biometric auth interacts with Decoy PIN.

### 🎨 UI Polish Opportunities
11. **Expand Localization Beyond Cover Strings**: Extract remaining Compose hardcoded UI strings (`VaultMainScreen`, `SettingsScreen`, `DiagnosticsScreen`, `SecretWalletScreen`) into `res/values/strings.xml` and complete `res/values-ur/strings.xml`.
12. **Adaptive Two-Pane Inspector on `Expanded` Widths**: Leverage `MediaInspectorSidePane.kt` and `WindowWidthSizeClass.Expanded` consistently in `Albums`, `SecretWallet`, and `Duplicates` for tablet/foldable split-view ergonomics.

### ⚡ Performance & Code-Quality Wins
13. **Adopt Room `Paging 3` or True Offset Windowing**: Replace full-list in-memory filtering of `allMedia` (`VaultMediaLibraryDelegate`) with SQL-backed pagination/counting once libraries exceed several thousand items.
14. **Remove Unused Dependencies & Update `README.md`**: Comment out or remove unused `androidx-navigation-compose` in `app/build.gradle.kts` and unused `FOREGROUND_SERVICE` permission in `AndroidManifest.xml`, and bring `/README.md` up to date with v16 architecture.

### 🚀 New Feature Ideas (Grounded in Current Codebase)
15. **Auto-Encrypt New Folder Watcher / Post-Import Shred Prompt**: Offer a verified delete-from-source prompt via `MediaStore.createDeleteRequest` on Android 11+ (`R`+) for gallery photos after `importUriToEncryptedBlob` succeeds, solving scoped-storage residual originals.
16. **Play-Along Audio Background Foreground Notification**: Wire `media3-session` (`MediaSessionService`, dependency already in `libs.versions.toml`) to `AudioPlaybackController` so locked-screen media controls and background playback survive OS process throttling.

---

## 11. Quick-Reference Cheat Sheet

| If you want to change… | Look at… |
| --- | --- |
| App name & AI Studio sidebar metadata | `app/src/main/res/values/strings.xml`, `settings.gradle.kts`, `metadata.json` |
| Gradle dependencies, SDK targets, signing | `gradle/libs.versions.toml`, `app/build.gradle.kts`, `gradle.properties` |
| Permissions, Activity Aliases, Services, Provider | `app/src/main/AndroidManifest.xml`, `security/DisguiseLauncherManager.kt` |
| Lifecycle security (`FLAG_SECURE`, PiP, sensors, auto-lock, privacy curtain triggers) | `app/src/main/java/com/example/MainActivity.kt` |
| Screen routing & backstack | `viewmodel/VaultRoutes.kt`, `AppNavigation.kt`, `viewmodel/VaultSessionDelegate.kt` |
| Main ViewModel state & actions | `viewmodel/VaultViewModel.kt` + 9 files in `viewmodel/` |
| Color palettes, dark/light surfaces, typography, spacing tokens | `ui/theme/{VaultPalette,Color,Type,Dimens,Theme,VaultThemeComponents}.kt` |
| Cover screens (SIM / Calc / Notes / Weather / Clock) | `ui/screens/*CoverScreen.kt` + `ui/screens/cover/*` + `data/prefs/MiniAppStateStore.kt` |
| Main Vault Home, Tabs, Albums, Selection, Batch Bar | `ui/screens/VaultMainScreen.kt` + `ui/screens/vault/*` |
| PIN hashing, Decoy PIN, Auto-lock/wipe, `SettingsRegistry` | `security/{PinSecurityManager,PinAuthDelegate,PinHasher,SettingsRegistry,LockoutPolicy,AutoWipePolicy}.kt` |
| AES-256-GCM `vblob://` crypto, Media3 & Coil bridges | `security/{MasterVaultCipher,EncryptedMediaBridge}.kt`, `data/repository/EncryptedVaultStorageDelegate.kt` |
| Room database schema & SQL migrations | `data/db/VaultDatabase.kt`, `data/model/*.kt`, `data/dao/*.kt` |
| Video / Audio ExoPlayer, subtitles, EQ, AB loop, recorder | `ui/screens/{VideoPlayerScreen,AudioPlayerScreen}.kt`, `ui/player/*` |
| Photo viewer, markup redaction, slideshow, PDF/Note viewers | `ui/screens/{PhotoViewerScreen,PhotoMarkupScreen,PhotoSlideshowScreen,PdfViewerScreen,NoteViewerScreen}.kt`, `ui/screens/{markup,pdf,notes}/*` |
| Secret Wallet, TOTP, QR 2FA, Password Health | `ui/screens/SecretWalletScreen.kt`, `ui/screens/wallet/*`, `security/{TotpGenerator,OtpMigrationParser,QrCodeDecoder,WalletHealthAnalyzer}.kt` |
| Private Camera & Document PDF Scanner | `ui/screens/PrivateCameraScreen.kt`, `ui/screens/camera/*` |
| Private Browser, adblock, HTTPS-only, downloads | `ui/screens/PrivateBrowserScreen.kt`, `ui/screens/browser/*`, `security/BrowserAdBlocker.kt` |
| Backups, Dry-Run Verifier, Health Audit, Duplicate Finder | `data/backup/*`, `data/health/*`, `data/duplicate/DuplicateFinder.kt`, `data/background/VaultMaintenanceJobService.kt` |
| Unit & regression tests | `app/src/test/java/com/example/*` |

---

## How to Use This Document

Read sections 1–6 for context, then jump to section 10 to pick an improvement area.
