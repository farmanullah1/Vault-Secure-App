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
- Build status: Clean compilation (`compile_applet` SUCCEEDED) and **92/92 unit tests passing (100% pass rate)** via `:app:testDebugUnitTest`.
- Known blockers: None. Awaiting owner command to proceed to the next phase in the prompt file sequence.

## Architecture
- Main modules: Native Android (Kotlin 2.2.10, Jetpack Compose Material 3, Single-Activity architecture).
- Application ID: `com.aistudio.simvault.pzxyvw` | Namespace: `com.example`.
- Design System: "Obsidian Aurora" tokens in `ui/theme` (`VColor`, `Dimens`, `Motion`, `VaultTheme`, `GlassPanel`, `PrimaryButton`, `SecondaryButton`, `IconAction`, `screenSafe`, `playerSafe`, `rememberWindowClass`, `photoColumns`).
- Transient notifications: `TransientMessenger` + `TransientHost` (glass panel popup styling, 3.5s standard auto-dismiss, 4s action chip dismiss, swipe-to-dismiss gesture, zero Toasts / zero Snackbars).
- Auth & Security: PBKDF2-HMAC-SHA256 with 210,000 iterations (`PinHasher`), automated migration on login, `LockoutPolicy` rate limiting with reboot fail-safe, `AutoLockPolicy` with 2-minute sensitive action re-auth window, backstack flush on lock, `FLAG_SECURE`, and `setRecentsScreenshotEnabled(false)` on API 33+.
- Persistence: Android Room SQLite (`VaultDatabase`) schema v9 with `VaultMediaItem`, `SourceEntity`, `PlaybackMemoryEntity`, `IntruderEventEntity`, and `OperationJournalEntity`.
- Duplicate Engine: `DuplicateFinder` in `com.example.data.duplicate` with SHA-256 head/tail hashing and `DuplicatesScreen`.
- Diagnostics & Error Handling: `DiagLog`, `CrashGuard`, `SafeMode`, `SafeModeBanner`, `PlayerErrorMapper`.
- Video Browsing & Resume: `DurationBucket` filtering with `LengthChips`, duration sorting, `PlaybackMemoryEntity` with `ResumePolicy` (<10s ignored, >=95% marked watched), `VideoListRow` with resume progress bars and highlight pulse on return.
- Storage access: Storage Access Framework (SAF) via `DocumentFile` and `ContentResolver`. Default Index-in-Place for `new` and `new2` sources per Spec v6 §1 without copying or deleting originals.
- Thumbnails & Media: `ThumbnailGenerator` with `MediaMetadataRetriever` on `Dispatchers.IO` (skips 1s black frames, 30MB memory LRU, WebP disk cache, bounded concurrency `Semaphore(4)`), `ThumbPolicy` (Show, Blur, Hide).
- Scroll retention: `ScrollStore` (Code Pack D) preserves scroll offset and first visible index per tab/key across player navigation and returns, cleared on lock.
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

## Files created or changed this phase
- `/app/src/main/java/com/example/core/DiagLog.kt`: In-memory scrubbed logger and AppError/Outcome types per Spec 04 §X-B.
- `/app/src/main/java/com/example/core/CrashGuard.kt`: Crash guard tracking, safe mode detector, and SafeModeBanner UI per Spec 04 §X-B.
- `/app/src/main/java/com/example/data/search/SearchParser.kt`: Smart search parser for duration boundaries, flags, media types, and SQL LIKE escaping per Spec 04 §X-P.
- `/app/src/main/java/com/example/ui/player/SubtitleParser.kt`: Subtitle parser for SRT/WebVTT with tag stripping and binary search `activeCue` per Spec 04 §X-I.
- `/app/src/main/java/com/example/ui/player/LrcParser.kt`: Synced lyrics parser per Spec 04 §X-J.
- `/app/src/main/java/com/example/ui/player/PlayerError.kt`: Playback error mapping per Spec 04 §X-Q.
- `/app/src/main/java/com/example/security/SettingsRegistry.kt`: Added v6 Section 9 setting definitions to ALL_SETTINGS.
- `/app/src/test/java/com/example/core/DiagLogScrubTest.kt`: Unit test verifying path and URI scrubbing from diagnostics log.
- `/app/src/test/java/com/example/core/CrashGuardTest.kt`: Unit test verifying crash window, threshold, expiration, and safe mode.
- `/app/src/test/java/com/example/data/SearchParserTest.kt`: Unit test verifying search syntax parsing and SQL LIKE escaping.
- `/app/src/test/java/com/example/ui/player/SubtitleParserTest.kt`: Unit test verifying SRT/VTT parsing and binary search offset cue lookup.
- `/app/src/test/java/com/example/ui/player/LrcParserTest.kt`: Unit test verifying lyric timestamps and index lookup.
- `/app/src/test/java/com/example/ui/player/ErrorRecoveryTest.kt`: Unit test verifying error classification and decode fallback.
- `/brain.md`: Updated project memory.

## Not verified / Not run
- Android Studio on-device compilation and execution (awaits owner verification).
- Physical front-camera shutter triggering on physical hardware.
- Physical Bluetooth / 3.5mm headphone disconnect on physical hardware.
- Physical SD card ejection during playback on physical hardware.

## Known Limitations
- Android 12+ green camera privacy indicator dot: OS level, cannot be bypassed.
- Scoped Storage: Android 11+ requires picking a subfolder (e.g. `new` or `new2`).

## Open questions for the owner
- None. Ready for next phase.

## Next Actions
- Continue through the prompt specification files in sequential order:
  - `00_START_HERE.md`
  - `01_Spec_Remediation_Redesign.md`
  - `02_Code_Design_Popups_Lists_Resume.md`
  - `03_Code_Players_Thumbnails_Tests.md`
  - `04_Reliability_UX_Extras.md`
  - `05_Code_App_Foundation.md`
  - `06_Code_Screens_And_ViewModels.md`
  - `07a_Base_Spec_v5_Sections_0-30.md`
  - `07b_Base_Spec_v5_Sections_31-41.md`
  - `07c_Base_Spec_v5_Sections_42-49.md`
  - `07d_Base_Spec_v5_Sections_50-59.md`
  - `07e_Base_Spec_v5_Appendix_C-E.md`
  - `08_Current_Build_Snapshot.md`
