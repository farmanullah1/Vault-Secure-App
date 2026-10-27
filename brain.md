# Project Brain

## Current State
- Current phase: PHASE R5 (Videos by length & resume chips: SIM glyph, real carrier rows, length buckets, resume chips) COMPLETED — Verified authentic SIM glyph vectors (`ic_sim_slot_1`, `ic_sim_slot_2`) with slot numerals and clean high-contrast black cover rows (R-06); implemented Code Pack E `DurationBucket` (`ALL`, `UNDER_1M`, `M1_5`, `M5_20`, `M20_60`, `OVER_60`, `UNKNOWN`) with live item counts and `LengthChips` horizontal selector (R-18); added `SortOption.DURATION_DESC` ("Longest first") and `SortOption.DURATION_ASC` ("Shortest first"); implemented Code Pack F `PlaybackMemoryEntity`, `PlaybackMemoryDao`, and `ResumePolicy` with Room schema v8; added `VideoListRow` and enhanced `VideoGridItem` with resume progress bar, "Resume MM:SS" badge, "✓ Watched" marker, and restored-scroll highlight pulse (R-09); created unit tests `DurationBucketTest` and `ResumePolicyTest`.
- Build status: Clean compilation and full unit test suite verified (`:app:testDebugUnitTest` BUILD SUCCESSFUL in 40s); awaiting owner verification in Android Studio.
- Last verified commit: Local workspace HEAD (Phase R5 complete).
- Known blockers: None. Awaiting owner command "next phase" to proceed to **PHASE R6 (Players: Code Pack G, H, I: video, audio, photo players with resume, gestures, loop, popups)**.

## Architecture
- Main modules: Native Android (Kotlin 2.2.10, Jetpack Compose Material 3, Single-Activity architecture).
- Application ID: `com.aistudio.simvault.pzxyvw` | Namespace: `com.example`.
- Design System: "Obsidian Aurora" tokens in `ui/theme` (`VColor`, `Dimens`, `Motion`, `VaultTheme`, `GlassPanel`, `PrimaryButton`, `SecondaryButton`, `IconAction`, `screenSafe`, `playerSafe`, `rememberWindowClass`, `photoColumns`).
- Transient notifications: `TransientMessenger` + `TransientHost` (glass panel popup styling, 3.5s standard auto-dismiss, 4s action chip dismiss, swipe-to-dismiss gesture, zero Toasts / zero Snackbars).
- Auth & Security: PBKDF2-HMAC-SHA256 with 210,000 iterations (`PinHasher`), automated migration on login, `LockoutPolicy` rate limiting with reboot fail-safe, `AutoLockPolicy` with 2-minute sensitive action re-auth window, backstack flush on lock, `FLAG_SECURE`, and `setRecentsScreenshotEnabled(false)` on API 33+.
- Persistence: Android Room SQLite (`VaultDatabase`) schema v8 with `VaultMediaItem`, `SourceEntity`, `PlaybackMemoryEntity`, `IntruderEventEntity`, and `OperationJournalEntity`.
- Video Browsing & Resume: `DurationBucket` filtering with `LengthChips`, duration sorting, `PlaybackMemoryEntity` with `ResumePolicy` (<10s ignored, >=95% marked watched), `VideoListRow` with resume progress bars and highlight pulse on return.
- Storage access: Storage Access Framework (SAF) via `DocumentFile` and `ContentResolver`. Default Index-in-Place for `new` and `new2` sources per Spec v6 §1 without copying or deleting originals.
- Thumbnails & Media: `ThumbnailGenerator` with `MediaMetadataRetriever` on `Dispatchers.IO` (skips 1s black frames, 30MB memory LRU, WebP disk cache, bounded concurrency `Semaphore(4)`), `ThumbPolicy` (Show, Blur, Hide).
- Scroll retention: `ScrollStore` (Code Pack D) preserves scroll offset and first visible index per tab/key across player navigation and returns, cleared on lock.
- DI choice: Manual AppContainer / ViewModel pattern (no Hilt/Koin).

## Requirements Status (R-01 through R-24 Audit)
- R-01 (Remove Retrofit & Moshi): FIXED (Phase R1)
- R-02 (Remove fake online features): FIXED (Phase R1)
- R-03 (PBKDF2 ≥210,000 iterations + migration): FIXED (PinHasher implemented with 210k iterations, salt, and auto-upgrade in Phase R3)
- R-04 (Default Index in Place vs source deletion): FIXED (Phase R4: Read-only scan without copy/delete; `SourceEntity` tracks roots, files remain in place)
- R-05 (Implement Sources `new` / `new2`): FIXED (Phase R4: Sources `new` and `new2` tracked via `SourceEntity`, `SourceDao`, and UI filter chips)
- R-06 (SIM glyph & real carrier rows): FIXED (Phase R5: Authentic custom SIM vector outlines with slot numerals 1/2, high-contrast black cover rows, real dialer launch, verified STK check)
- R-07 (Hide Calculator/Notes behind Experimental): FIXED (Phase R1)
- R-08 (Fix video thumbnails for .nomedia): FIXED (Phase R4: Code Pack J `ThumbnailGenerator` with `MediaMetadataRetriever` skipping 1s black frames, 2-tier disk/memory LRU cache, bounded concurrency, `durationMs` extraction)
- R-09 (Scroll retention on return from player): FIXED (Phase R4/R5: `ScrollStore`, `rememberStoredGridState`, `rememberStoredLazyListState`, restored scroll highlight pulse)
- R-10 (minSdk = 26): FIXED (Phase R1)
- R-11 (LoudnessEnhancer boost, remove HW+ fake chip): FIXED HW/SW toggle in Phase R1; LoudnessEnhancer scheduled for Phase R6
- R-12 (Zero simulated features on production screens): FIXED (Phase R1)
- R-13 (Replace "encrypted app storage" with "private app storage"): FIXED (Phase R1)
- R-14 (Remove "military-grade" / "crypto terminal" language): FIXED (Phase R1)
- R-15 (Settings registry dead switch audit): BROKEN (scheduled for Phase R7)
- R-16 (Design system v6 "Obsidian Aurora" tokens): FIXED (Color.kt, Dimens.kt, Motion.kt, Theme.kt implemented in Phase R2)
- R-17 (Transient popups 3.5s auto-dismiss): FIXED (TransientMessenger & TransientHost implemented; all Toasts replaced across repo in Phase R2)
- R-18 (Videos by length buckets & chips): FIXED (Phase R5: Code Pack E `DurationBucket`, `LengthChips`, live bucket counts, duration sort asc/desc, group by length)
- R-19 (Player resume setting Ask/Always/Never + 4s chip): SCHEDULED (Phase R6)
- R-20 (Target device tuning: 20:9 punch-hole cutout safe): FIXED (screenSafe, playerSafe, photoColumns, rememberWindowClass implemented in Phase R2)
- R-21 (Lock clears backstack to cover): FIXED (screenBackStack.clear() on lockVault in Phase R3)
- R-22 (Neutral Recents cover + setRecentsScreenshotEnabled): FIXED (black window background, setRecentsScreenshotEnabled(false) API 33+, FLAG_SECURE live in Phase R3)
- R-23 (Honest build/test reporting): OK (audit established, zero unverified claims)
- R-24 (Remove marketing language from README/docs): FIXED (Phase R1)

## Decisions
- Decision 1: Governed strictly by `Private_Vault_Complete_Spec.md` in REMEDIATION mode from Part 1 Section 11.
- Decision 2: Preserve existing `applicationId` (`com.aistudio.simvault.pzxyvw`) and package `com.example`. Never rename.
- Decision 3: Keep existing library versions in `libs.versions.toml` unless an API is missing; manual DI only (no Hilt/Koin).
- Decision 4: SIM Service is the sole active cover screen. Calculator and Notes are hidden behind an `Experimental` flag.
- Decision 5: Transient messages strictly governed by `TransientMessenger` with 3.5s auto-dismiss (4s for action chips). Zero Toasts and zero Snackbars permitted in the codebase.
- Decision 6: Code is adapted directly from Part 2 (Code Pack) before any custom modifications.
- Decision 7: PBKDF2 iterations set to 210,000 per NIST recommendation and Spec R-03; legacy SHA-256 and 12,000-iteration credentials auto-migrate on first successful authentication.
- Decision 8: Index-in-Place is the default import mode; files are scanned and indexed directly from source folders `new` and `new2` without destructive copy/delete.
- Decision 9: `.nomedia` video thumbnails use `ThumbnailGenerator` with `MediaMetadataRetriever` skipping 1s black frames, 2-tier caching (30MB memory + disk WebP), and bounded `Semaphore(4)` concurrency.
- Decision 10: Videos by length governed by `DurationBucket` with live counts and horizontal `LengthChips`; playback resume memory tracked in `playback_memory` Room table with `ResumePolicy` (<10s ignored, >=95% marked watched).

## Files created or changed this phase (Phase R5)
- `/app/src/main/java/com/example/data/model/DurationBucket.kt`: Created single source of truth for duration buckets per Code Pack E1 (`ALL`, `UNDER_1M`, `M1_5`, `M5_20`, `M20_60`, `OVER_60`, `UNKNOWN`).
- `/app/src/main/java/com/example/data/model/PlaybackMemoryEntity.kt`: Created Room entity for playback resume points per Code Pack F1 (`mediaId`, `positionMs`, `durationMs`, `finished`, `speed`, `aspectMode`, `updatedAt`) and `ResumePolicy`.
- `/app/src/main/java/com/example/data/dao/PlaybackMemoryDao.kt`: Created DAO for playback memory CRUD and queries.
- `/app/src/main/java/com/example/data/db/VaultDatabase.kt`: Bumped schema to version 8, registered `PlaybackMemoryEntity::class`, and added `playbackMemoryDao()`.
- `/app/src/main/java/com/example/ui/components/LengthChips.kt`: Created horizontal length filter chips row per Code Pack E4 with live counts per duration bucket.
- `/app/src/main/java/com/example/ui/components/VideoListRow.kt`: Created list row per Code Pack E5 with 112×63 thumbnail, duration pill, resume progress bar (2%..95%), "✓ Watched" / "Resume MM:SS" badge, and outline highlight pulse.
- `/app/src/main/java/com/example/viewmodel/VaultViewModel.kt`: Added `selectedDurationBucket`, `durationBucketCounts`, `isGroupByLength`, `playbackMemory`, duration sorting (`DURATION_DESC`, `DURATION_ASC`), and wired duration filtering in `FilterCriteria`.
- `/app/src/main/java/com/example/ui/screens/VaultMainScreen.kt`: Added `LengthChips` to `VaultTab.VIDEOS`, integrated `VideoListRow` and enhanced `VideoGridItem` with resume progress and watched badges, added group-by-length section headers, sort menu items, and restored-scroll highlight pulse.
- `/app/src/test/java/com/example/data/DurationBucketTest.kt`: Created unit tests for `DurationBucket` boundary mapping per Spec §57.1.
- `/app/src/test/java/com/example/data/ResumePolicyTest.kt`: Created unit tests for `ResumePolicy` (<10s, valid range, >=95% finished boundary).
- `/brain.md`: Updated to record Phase R5 completion.

## Not verified / Not run
- Android Studio on-device compilation and execution (awaits owner verification).
- Physical front-camera shutter triggering on physical hardware.
- Physical Bluetooth / 3.5mm headphone disconnect on physical hardware.
- Physical SD card ejection during playback.

## Known Limitations
- Android 12+ green camera privacy indicator dot: OS level, cannot be bypassed.
- Scoped Storage: Android 11+ requires picking a subfolder (e.g. `new` or `new2`).

## Open questions for the owner
- None for Phase R5. Ready to proceed to **Phase R6 (Players: Video, audio and photo players from Code Pack G, H, I)** upon owner instruction.

## Next Actions
- Owner reviews Phase R5 Video List Features report.
- Owner gives the command "next phase" (or pastes build output) to initiate **PHASE R6 (Players)**.
