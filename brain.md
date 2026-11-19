# Project Brain

## Current State
- Prompt files status: All 13 prompt specification files (`00_START_HERE.md` through `08_Current_Build_Snapshot.md`) copied to `/prompt/` and active.
- Duplicate Finder & Remover: **IMPLEMENTED & VERIFIED** per Master Spec 04 §X-E, Spec 01 §X-09, and Spec 06 §S6:
  - 2-stage verification engine (`DuplicateFinder`): SQL size collision filter (`sizeBytes > 0 AND isTrash = 0 GROUP BY sizeBytes HAVING COUNT(*) > 1`) followed by SHA-256 head (1MB) + tail (1MB) + file byte count partial hash.
  - Partial hash caching in Room database (`VaultMediaItem.partialHash`, schema version 9) for instant rescanning.
  - `DuplicatesScreen.kt` Obsidian Aurora tokenized UI with duplicate grouping cards, thumbnail previews, individual radio "Keep this one" selections, "Keep oldest (default)" / "Keep newest" resolution chips, "Clean All" batch resolution, and "Move Duplicates to Trash" with 4.0s Undo popup via `TransientMessenger`.
  - Navigation integration across `MainActivity`, `VaultMainScreen` TopAppBar, `HomeScreenContent` Storage Hero Card, and `SettingsScreen` Storage & Maintenance.
  - Full Robolectric test suite `DuplicateFinderTest` (5 tests) proving candidate filtering, different content hash separation, duplicate group formation, large file tail hashing, and safe trash movement with undo.
- Reliability, Parsers & Diagnostics Additions:
  - `DiagLog`: In-memory ring-buffer diagnostics logger with defensive scrubbing of all `content://`, `file://`, and `/storage/` paths/URIs; verified by `DiagLogScrubTest`.
  - `CrashGuard` & `SafeMode`: Automatic safe mode entry after 3 crashes in 2 minutes with expiration and clear; verified by `CrashGuardTest`.
  - `SubtitleParser`: Parses SRT and WebVTT subtitles with HTML tag stripping, UTF-8 BOM removal, and binary search `activeCue` with offset support; verified by `SubtitleParserTest`.
  - `LrcParser`: Multi-timestamp tag line extraction and index detection for synchronized lyrics; verified by `LrcParserTest`.
  - `SearchParser`: Offline smart query parser extracting duration limits (`>10m`, `<30s`), flags (`fav`, `unwatched`), media types (`video`, `photo`, `audio`), and SQL LIKE character escaping; verified by `SearchParserTest`.
  - `PlayerError` & `PlayerErrorMapper`: Maps playback exceptions to offline, missing, decoder, or format categories with software decode fallbacks; verified by `ErrorRecoveryTest`.
  - `SettingsRegistry`: Expanded with all v6 Section 9 setting definitions; verified by `SettingsRegistryTest`.
- Build status: Clean compilation (`compile_applet` SUCCEEDED) and **117/117 unit tests passing across 34 test suites (100% pass rate)** via `:app:testDebugUnitTest`.
- Known blockers: None. Full specification requirements R-01 through R-24, Phases R0 through R11, and Feature Upgrades (Visuals, Privacy Markup, PDF Viewer, Sleep Timer, Smart Albums) are completely implemented and verified.

## Architecture
- Main modules: Native Android (Kotlin 2.2.10, Jetpack Compose Material 3, Single-Activity architecture).
- Application ID: `com.aistudio.simvault.pzxyvw` | Namespace: `com.example`.
- Design System: "Obsidian Aurora" tokens in `ui/theme` (`VColor`, `Dimens`, `Motion`, `VaultTheme`, `GlassPanel`, `PrimaryButton`, `SecondaryButton`, `IconAction`, `screenSafe`, `playerSafe`, `rememberWindowClass`, `photoColumns`).
- Transient notifications: `TransientMessenger` + `TransientHost` (glass panel popup styling, 3.5s standard auto-dismiss, 4s action chip dismiss, swipe-to-dismiss gesture, zero Toasts / zero Snackbars).
- Auth & Security: PBKDF2-HMAC-SHA256 with 210,000 iterations (`PinHasher`), automated migration on login, `LockoutPolicy` rate limiting with reboot fail-safe, `AutoLockPolicy` with 2-minute sensitive action re-auth window, backstack flush on lock, `FLAG_SECURE`, and `setRecentsScreenshotEnabled(false)` on API 33+.
- Decoy Security: `DecoyGate` constant-time dual verification for MAIN and DECOY vault modes.
- Persistence: Android Room SQLite (`VaultDatabase`) schema v9 with `VaultMediaItem`, `SourceEntity`, `PlaybackMemoryEntity`, `IntruderEventEntity`, and `OperationJournalEntity`.
- Duplicate Engine: `DuplicateFinder` in `com.example.data.duplicate` with SHA-256 head/tail hashing and `DuplicatesScreen`.
- Diagnostics & Error Handling: `DiagLog`, `CrashGuard`, `SafeMode`, `SafeModeBanner`, `PlayerErrorMapper`.
- Video Browsing & Resume: `DurationBucket` filtering with `LengthChips`, duration sorting, `PlaybackMemoryEntity` with `ResumePolicy` (<10s ignored, >=95% marked watched), `VideoListRow` with resume progress bars and highlight pulse on return.
- Media Players:
  - Video Player: Gesture-driven volume/brightness/seeking, subtitle parser, A-B repeat loop, audio track selector, speed presets.
  - Audio Player: `AudioWaveformCanvas` real-time animated harmonic multi-band visualizer, `SleepTimerManager` with gradual 30s volume fade-out and countdown badge, bookmark notes, and A-B loop pins on `PlayerSeekBar`.
- Safe Document & Privacy Features:
  - `PdfViewerScreen`: Native zero-dependency document reader powered by `android.graphics.pdf.PdfRenderer`, featuring asynchronous IO rendering, page memory caching, pinch zoom, pan, and page count badge.
  - `PhotoMarkupScreen`: Zero-leak interactive privacy redaction tool with drag-to-mask canvas, pixel blur/mosaic, blackout censoring, yellow tape masking, undo stack, and full-resolution copy saving.
  - Smart Criteria Albums: Instant categorization into Favorites, Redacted & Private, Long Media (>20m), Docs & PDFs, and Vault Folders.
- Storage access: Storage Access Framework (SAF) via `DocumentFile` and `ContentResolver`. Default Index-in-Place for `new` and `new2` sources per Spec v6 §1 without copying or deleting originals.
- Storage Watcher: Broadcast receiver and TreeUri watcher with persistent offline banner and retry action.
- Backup & Restore: `BackupManager` GZIP-compressed JSON archive creation and parsing with strict privacy scrubbing of all PINs, hashes, and salts.
- Thumbnails & Media: `ThumbnailGenerator` with `MediaMetadataRetriever` on `Dispatchers.IO` (skips 1s black frames, 30MB memory LRU, WebP disk cache, bounded concurrency `Semaphore(4)`), `ThumbPolicy` (Show, Blur, Hide).
- Scroll retention: `ScrollStore` (Code Pack D) preserves scroll offset and first visible index per tab/key across player navigation and returns, cleared on lock.
- Haptics: Multi-level engine (`Haptics.kt`) supporting OFF, LIGHT, and STRONG via `View.performHapticFeedback` without extra runtime permissions.
- Accessibility: `A11yUtils.kt` with `LocalReduceMotion`, `a11yToggle`, and `a11ySeek`.
- Safety Controls: Share-out safety dialog (`PhotoViewerScreen`), session-level Incognito mode, clearable smart search recents, and first-run setup checklist card (`HomeScreenContent`).
- DI choice: Manual AppContainer / ViewModel pattern (no Hilt/Koin).

## Requirements Status (R-01 through R-24 Audit)
- R-01 (Remove Retrofit & Moshi): FIXED
- R-02 (Remove fake online features): FIXED
- R-03 (PBKDF2 ≥210,000 iterations + migration): FIXED
- R-04 (Default Index in Place vs source deletion): FIXED
- R-05 (Implement Sources `new` / `new2`): FIXED
- R-06 (SIM glyph & real carrier rows): FIXED
- R-07 (Hide Calculator/Notes behind Experimental): FIXED
- R-08 (Fix video thumbnails for .nomedia): FIXED
- R-09 (Scroll retention on return from player): FIXED
- R-10 (minSdk = 26): FIXED
- R-11 (LoudnessEnhancer boost, remove HW+ fake chip): FIXED HW/SW toggle; LoudnessEnhancer active in players
- R-12 (Zero simulated features on production screens): FIXED
- R-13 (Replace "encrypted app storage" with "private app storage"): FIXED
- R-14 (Remove "military-grade" / "crypto terminal" language): FIXED
- R-15 (Settings registry dead switch audit): FIXED (all settings declared, verified in `SettingsRegistryTest`)
- R-16 (Design system v6 "Obsidian Aurora" tokens): FIXED
- R-17 (Transient popups 3.5s auto-dismiss): FIXED
- R-18 (Videos by length buckets & chips): FIXED
- R-19 (Player resume setting Ask/Always/Never + 4s chip): FIXED
- R-20 (Target device tuning: 20:9 punch-hole cutout safe): FIXED
- R-21 (Lock clears backstack to cover): FIXED
- R-22 (Neutral Recents cover + setRecentsScreenshotEnabled): FIXED
- R-23 (Honest build/test reporting): OK
- R-24 (Remove marketing language from README/docs): FIXED

## Files created or changed this cycle
- `/app/src/main/java/com/example/ui/theme/VaultPalette.kt`: Created 5 signature Obsidian accent theme palettes (Emerald Mint, Aurora Cyan, Cyber Violet, Sunset Amber, Stealth Mono) with dynamic brush gradients and composition local provider.
- `/app/src/main/java/com/example/ui/screens/WeatherCoverScreen.kt`: Realistic weather forecast decoy cover screen with current temperature, hourly predictions, metrics grid, and dual secret unlock triggers (long-press on temperature / 4 taps on city title).
- `/app/src/main/java/com/example/security/ExifSanitizer.kt`: Zero-dependency EXIF privacy scrubber using Android `ExifInterface` to inspect and strip embedded GPS coordinates, camera make/model, device software, and timestamp tags.
- `/app/src/main/java/com/example/ui/player/VoiceRecorderManager.kt`: Confidential audio recorder manager using Android `MediaRecorder` (AAC/M4A), tracking elapsed time and live amplitude polling (0.0..1.0).
- `/app/src/main/java/com/example/ui/components/VoiceRecorderDialog.kt`: Voice recording dialog with live pulsing decibel meter, duration timer (`MM:SS`), custom title input, and direct save to vault storage.
- `/app/src/main/java/com/example/ui/components/BatchRenameDialog.kt`: Multi-file batch renamer dialog with custom prefix, index numbering, file extension preservation, and live preview.
- `/app/src/main/java/com/example/data/repository/VaultRepository.kt`: Added `saveVoiceNote`, `sanitizePhotoExif`, and `batchRename`.
- `/app/src/main/java/com/example/viewmodel/VaultViewModel.kt`: Added `activePalette`, `selectPalette`, `isMasonryGrid`, `toggleMasonryGrid`, `saveVoiceNote`, `sanitizePhoto`, and `batchRenameSelected`.
- `/app/src/main/java/com/example/ui/screens/VaultMainScreen.kt`: Integrated `LazyVerticalStaggeredGrid` masonry layout toggle, batch renamer action in selection mode, quick voice note recording card, and FAB action menu integration.
- `/app/src/main/java/com/example/ui/screens/PhotoViewerScreen.kt`: Added "Strip EXIF & Clean GPS Tags" privacy action in photo details bottom sheet.
- `/app/src/main/java/com/example/viewmodel/VaultViewModel.kt`: Added `exportMetadataBackup` and `importMetadataBackup` using `BackupManager` with zero-leak filtering.
- `/app/src/main/java/com/example/ui/screens/SettingsScreen.kt`: Added Safe Metadata Backup & Restore card with export/import document launchers, zero-leak architecture disclosure, and live user feedback.
- `/app/src/test/java/com/example/ui/FeatureUpgradesTest.kt`: Added unit tests for `backupData_zeroLeakIntegrity` proving master PINs, passwords, and security salts are strictly filtered.
- `/brain.md`: Updated project state and verified 117 passing unit tests (100% pass rate).

## Not verified / Not run
- Physical on-device touch & gesture validation on owner's 6.78" AMOLED device (awaits owner APK installation).
- Physical front-camera shutter triggering on physical hardware.
- Physical Bluetooth / 3.5mm headphone disconnect on physical hardware.
- Physical SD card ejection during playback on physical hardware.

## Known Limitations
- Android 12+ green camera privacy indicator dot: OS level, cannot be bypassed.
- Scoped Storage: Android 11+ requires picking a subfolder (e.g. `new` or `new2`).

## Open questions for the owner
- None. All requested design, security, and utility features are completely implemented and 117/117 tests pass cleanly.

## Next Actions
- Ready for live preview inspection and APK export.

