# Technical Decisions & Architecture Record

> Built according to **Private Vault — Master Build Specification (v4, merged)** Section 40.1.

---

## 1. Verified Toolchain Matrix

| Component | Verified Version | Notes |
|---|---|---|
| Android Gradle Plugin (AGP) | 9.1.1 | Modern declarative DSL in Kotlin script |
| Gradle | 9.3.1 | Configured via `gradle-wrapper.properties` |
| Kotlin | 2.2.10 | Target JVM 11 |
| Jetpack Compose BOM | 2024.09.00 | Material 3, Single-Activity architecture |
| Android Room | 2.7.0 (with KSP) | Version 7 schema (`VaultMediaItem`, `SourceEntity`, `IntruderEventEntity`, `OperationJournalEntity`) with `durationMs` index |
| Media3 ExoPlayer | 1.5.1 | Hardware accelerated playback with external player fallback |
| CameraX | 1.5.0 | Headless front-camera capture for intruder logging |
| AndroidX Biometric | 1.1.0 | BiometricPrompt authentication |
| AndroidX DocumentFile | 1.0.1 | Storage Access Framework (SAF) tree manipulation |
| Min SDK | API 26 (Android 8.0) | Elevated for modern crypto and security compliance |
| Target & Compile SDK | API 36 | Latest modern platform standard |

---

## 2. Master Conflict Resolutions (Spec 2.1)

Where the original v3 spec and the v4 implementation addendum differed, these binding decisions govern the implementation:

1. **Permission Timing**: Core permissions (SAF folder tree, notifications on Android 13+, biometric setup) are requested at first launch via `FirstTimePermissionsScreen` with clear rationale. Camera and battery exemption are requested **only when the user explicitly enables** the corresponding feature in Settings.
2. **`.nomedia` Behavior**: Initial folder scan is **strictly read-only**. It never creates, overwrites, or modifies `.nomedia` or media files. Adding `.nomedia` is a separate, user-confirmed "Hide from gallery" action that checks for existing files and never overwrites them.
3. **Product Design & Identity**: The black SIM Service disguise screen, authentic SIM vector drawables, dark cinematic vault theme, and complete token system (`Dimens.kt`, `Type.kt`) define the product identity. No unapproved redesigns are permitted.
4. **Decoy Safe & Panic Gestures**: Categorized as **P3**. Decoy PIN opens an isolated empty safe. Flip-to-lock and shake-to-lock are disabled by default until user toggles them.
5. **Form Factor Layouts**: Phones (portrait, landscape, font scaling up to 200%) are **P1**. Tablets, foldables, and multi-window split screens are **P2** and built using fluid grids.
6. **Performance Targets**: Numbers (60 fps, < 800 ms cold start) are documented as **engineering targets**, not unsubstantiated benchmark claims.
7. **Settings Consolidation**: Consolidated into **one authoritative registry** (`SettingsRegistry.kt`). Zero dead or decorative toggles exist.
8. **Release Prioritization**: Ship in priority order: P0 (Blockers) -> P1 (Core) -> P2 (Privacy/Comfort) -> P3 (Advanced).
9. **Dependency Stability**: Maintained a stable, compatible version set; no blind upgrades to untested milestones.
10. **Phase Plan**: Governed strictly by the unified phase plan in Spec Section 41.

---

## 3. Storage Architecture & Copy-Verify-Delete

Direct filesystem paths on modern Android (API 30+) are heavily restricted by Scoped Storage. All external and SD card access uses the **Storage Access Framework (SAF)**:
- Persistent root URI permissions are acquired via `takePersistableUriPermission`.
- Operations stream through `ContentResolver` with bounded 8KB buffers.
- Destructive moves employ the **Copy-Verify-Delete Protocol (Spec 14.5)**:
  1. Initialize `OperationJournalEntity` record in Room database.
  2. Stream bytes to destination DocumentFile.
  3. Flush output stream and verify destination byte count against source size.
  4. Only after size verification succeeds, delete source file.
  5. If verification fails or transfer is interrupted, destination is purged and **source is preserved**.
- **Startup Reconciliation**: `VaultRepository.reconcilePendingOperations()` checks for unfinished operations after process death or crash, marking interrupted transfers as failed and ensuring source preservation.

---

## 4. Security & Cryptographic Model (Phase R3 Upgraded)

1. **Master PIN Verification**:
   - Algorithm: PBKDF2-HMAC-SHA256 (`PinHasher.kt`).
   - Parameters: **210,000 iterations** (OWASP 2024 mobile baseline), 16-byte cryptographically secure random salt generated via `SecureRandom`.
   - In-memory safety: Plaintext `CharArray` is wiped with zeros immediately after hash calculation.
   - Auto-Migration: Detects legacy SHA-256 and legacy 12,000 iteration hashes on successful unlock and automatically re-hashes and persists the credentials using 210,000 PBKDF2 iterations.
2. **Lockout Policy (`LockoutPolicy.kt`)**:
   - Exponential backoff schedule: 30s after 5 failed attempts, 60s after 6, 300s after 7, and 900s (15 min) cap for subsequent failures.
   - Reboot fail-safe: Persists wall-clock `lockoutUntilWallTimeMs` in addition to monotonic elapsed realtime to prevent bypass via device reboot.
3. **Auto-Lock Policy (`AutoLockPolicy.kt`)**:
   - Configurable timeout: Immediate, 1m, 2m, 5m, 30m, until app closed.
   - Video player exemption: Auto-lock timer does not fire while video playback is actively ongoing.
   - Sensitive action grace window: Re-authenticates for sensitive exports/settings if 2 minutes have elapsed since last activity.
4. **Neutral Recents Cover (Spec §22)**:
   - On Android 13+ (API 33+), uses `Activity.setRecentsScreenshotEnabled(false)` in combination with `FLAG_SECURE` to display a neutral dark card in the Android Recents Overview without leaking thumbnail contents or the SIM disguise brand.
5. **Backstack Flush on Lock (Spec §21)**:
   - Calling `lockVault()` immediately purges `screenBackStack.clear()`, routing to the SIM cover and preventing back-navigation into vault screens.

---

## 5. Root-cause Checklist for `.nomedia` Video Thumbnails & Index-in-Place Architecture (Spec v5 §43.2 & Appendix C.5)

### 5.1 Root Cause Analysis for `.nomedia` Video Thumbnails (R-08)
1. **MediaStore Bypassing**: When a folder contains a `.nomedia` sentinel file, Android's `MediaScannerConnection` and background indexers deliberately ignore all files within that directory. As a consequence, `MediaStore.Video.Thumbnails` contains zero entries for the video files.
2. **Coil Limitation**: Standard Coil `ImageRequest` with a `content://` or `file://` URI relies on MediaStore content providers or system thumbnail caches on Android. When given a `.nomedia` SAF Document URI, Coil fails to load any frame, leaving thumbnails blank, black, or broken.
3. **Black Frame Problem**: Simply extracting the frame at timestamp 0 via `MediaMetadataRetriever` often yields a solid black screen because many video codecs and camera encoders start with a black frame or fade-in transition.

### 5.2 The 7-Step Solution (Code Pack J)
1. **Dedicated Extractor**: Implemented `ThumbnailGenerator.kt` operating strictly on `Dispatchers.IO`.
2. **SAF File Descriptor**: Opens media files using `context.contentResolver.openFileDescriptor(uri, "r")?.fileDescriptor` or `setDataSource(context, uri)`.
3. **Black Frame Skip**: Queries frame at **1,000,000 microseconds (1.0s)** using `OPTION_CLOSEST_SYNC`, falling back to timestamp 0 if duration is under 1 second.
4. **Bounded Concurrency**: Throttles simultaneous frame decoding using a Kotlin `Semaphore(4)` to prevent memory exhaustion and UI thread starvation during rapid grid scrolling.
5. **Two-Tier Caching**:
   - Memory Cache: In-memory `LruCache<String, Bitmap>` capped at 30MB.
   - Disk Cache: Persistent WebP compressed images stored in `context.cacheDir/vault_thumbs/` indexed by SHA-256 of the URI and file size.
6. **Metadata Extraction**: Extracts `METADATA_KEY_DURATION`, `METADATA_KEY_VIDEO_WIDTH`, and `METADATA_KEY_VIDEO_HEIGHT` during indexing and persists into Room.
7. **ThumbPolicy**: UI respects `ThumbPolicy` (Show, Blur with `Modifier.blur(24.dp)`, Hide) with graceful `TypeIconTile` fallback.

### 5.3 Index-in-Place Architecture (R-04 & R-05)
- **Zero File Movement by Default**: Import from sources `new` and `new2` scans and indexes DocumentFiles in-place. Source files remain in their original directories without copy/delete overhead or data loss risk.
- **Source Management**: Room `SourceEntity` stores source root URIs, labels, enabled toggles, scan states, and aggregate file counts/bytes.
- **Source Filter Chips**: UI provides horizontal filter chips (`All Sources`, `new`, `new2`) allowing users to isolate items by import source.
- **Duration Indexing**: Room column `durationMs` is indexed for instantaneous range filtering and duration badge display.
- **Scroll Position Retention (R-09)**: `ScrollStore` preserves list/grid scroll offsets and first visible item indices across navigation to/from `VideoPlayerScreen` and between tabs, cleared safely upon vault lock.

---

## 6. Reliability, UX Polish & Extras Architecture (Phases R9–R11)

### 6.1 Duplicate Detection Engine (§X-E)
- Two-stage verification: SQL exact-size collision query (`sizeBytes > 0 AND isTrash = 0 GROUP BY sizeBytes HAVING COUNT(*) > 1`) followed by partial SHA-256 hashing (head 1MB + tail 1MB + byte count).
- Room column `partialHash` caches hashes to prevent redundant I/O on re-scan.
- Dedicated `DuplicatesScreen.kt` with grouped cards, keep-oldest/newest chips, batch resolution, and 4.0s Undo popup via `TransientMessenger`.

### 6.2 Diagnostic & Safe Mode Architecture (§X-A, §X-B)
- `CrashGuard`: sliding-window crash detector enters Safe Mode upon 3 uncaught crashes in 2 minutes.
- `DiagLog`: 500-entry in-memory ring-buffer logger defensively sanitizes all URIs (`content://`, `file://`), absolute paths (`/storage/`), and sensitive parameters before display or text export.
- `DbGuard`: SQLite `PRAGMA integrity_check` audit runner and rolling backup restorer.

### 6.3 Storage Watcher & SD Card Resilience (§X-C)
- Continuous monitoring of volume availability and tree URI accessibility.
- Non-blocking offline state with a prominent card banner offering a `Retry` action upon re-insertion without crashing or UI freeze.

### 6.4 Library Backup & Privacy Guarantee (§X-F)
- GZIP-compressed JSON archive created strictly using Android SDK primitives (`GZIPOutputStream`, `JSONObject`).
- Strictly non-sensitive: exports favorites, folders, custom playlists, bookmarks, and UI preferences.
- **Privacy Zero-Knowledge Rule**: Permanently strips master/decoy PINs, salts, hashes, and lockout state.

### 6.5 Media Extras & Parsers (§X-H...§X-R)
- Subtitles: SRT and WebVTT sidecar parser with HTML tag stripping, UTF-8 BOM handling, and binary-search cue lookup (`activeCue`) with live offset adjustment.
- Lyrics: Synchronized `.lrc` parser supporting multi-timestamp lines.
- Smart Search: Natural language parser supporting duration boundaries (`>10m`, `<30s`), flags (`fav`, `unwatched`), media types (`photo`, `video`, `audio`), and SQL LIKE character escaping.
- Frame Capture: Nearest keyframe capture via `MediaMetadataRetriever.OPTION_CLOSEST_SYNC` saved to private storage `captures/`.
- Haptics: Centralized non-permission haptics controller (`Haptics.kt`) with light/strong presets.
- Accessibility: `A11yUtils.kt` with `LocalReduceMotion`, 48dp minimum touch targets, and assistive TalkBack descriptions.
- Safety Controls: Explicit Share-Out Safety Dialog (SH-01, §X-25), session-level Incognito mode (IN-01, §X-19) with automatic reset on lock, and First-Run Checklist (FR-01, §X-20) tracking 5 live system states.

