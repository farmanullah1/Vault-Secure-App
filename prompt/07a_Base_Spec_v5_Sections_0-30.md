# Private Vault — PART 3a — BASE MASTER SPECIFICATION v5, sections 0–30

> **What is in this file:** Product summary, decisions, architecture, permissions, design system, screens, security, cover/SIM flow, storage model, media viewing, file management, data model, tests, acceptance, honesty notes. (Any "give this entire file to AI Studio" text was removed.)
>
> **Reference map (this file belongs to a set of numbered files):** "Part 1" / "Spec v6" / "v6 §N" → **01**. "Part 2" / "Code Pack" (sections A–F) → **02**; (sections G–K) → **03**. "Part 2B" / "X-n" / "2B.n" → **04**. "Part 02", "Part 03", "Part 04", "file 05", "file 06" → the files with those numbers (05 = app foundation code, 06 = screens code). "Part 3" / "v5 §N" / "v5 Appendix" → **07a** (§0–30), **07b** (§31–41), **07c** (§42–49), **07d** (§50–59, Appendix A–B), **07e** (Appendix C–E). "Part 4" / "up_in_till_now" → **08**. Anything that says "attach these files" or "give this entire file" is obsolete: follow **00_START_HERE.md**.
> **Precedence when two files disagree:** 01 > 04 > 05/06 > 02/03 > 07a–e > 08.

---

# Private Vault — Master Build Specification (v5, build-ready)



---

## 0. Builder Operating Rules (Read This First)

### 0.1 Two starting situations
- **A. New project (no code yet):** build in the phases of **Section 41**. If your environment cannot compile or run Android, **do not claim a build, test or run passed**. Output the full project as individual files with exact relative paths so the user can paste them into Android Studio, build, and send errors back.
- **B. Existing project (code already exists, for example an earlier AI Studio output):** **do not rebuild blindly or replace working features.** Before changing code:
  1. Inspect the whole repository: structure, Gradle files, manifest, dependencies, navigation, persistence, UI, tests, and read `brain.md`, `README.md`, `TEST_PLAN.md` if present.
  2. Build a **feature inventory**: each requirement in this spec and its current status (vocabulary in 0.4).
  3. List contradictions, duplicate implementations, unsafe file operations, missing tests, dependency incompatibilities, and **controls that do nothing**.
  4. Write a short implementation plan and update `brain.md`, then work phase by phase.

### 0.2 Workflow for every phase
1. State the plan and update `brain.md` **before** substantial changes.
2. Implement in small steps that can be built and verified.
3. Run the build and the tests that actually exist; record the exact command and result. Do not continue past a blocking failure without recording it.
4. Update `README.md`, `TEST_PLAN.md`, `brain.md` and `REQUIREMENTS_TRACEABILITY.md` with **real** results.
5. Report truthfully (files changed, what works, tests actually run, failures, manual checks still needed, deferred items), then **stop and wait** for the user's build feedback.

### 0.3 Non-negotiable rules
- **Be honest about the environment.** Never claim a build, test, permission, device compatibility, safe move or encryption works without evidence.
- **No dummy data.** No sample photos, fake albums, fabricated counts, fake intruder events, pretend scan results or demo media on production screens.
- **No fake functionality.** Every visible button, toggle, menu item, setting, gesture and permission action must work, or be clearly marked *Unavailable / Not implemented*. Never show a success message unless the operation actually succeeded. **No dead switches.**
- **No silent omissions.** A feature that cannot be done safely or in the current phase is recorded as `Deferred` with a reason, never reported as implemented.
- **No destructive shortcuts.** Never overwrite, move or delete original media without explicit user intent and a recovery safeguard.
- **No security exaggeration.** Hidden Mode, a dot-prefixed folder, `.nomedia`, a disguised launcher or a hidden UI is **not** encryption and **not** guaranteed invisibility.
- **Never invent** carrier numbers, USSD codes, package names or API behavior. If unsure, say so and make it user-configurable.
- **No fake UI** that imitates something real (a fake SIM Toolkit menu, fake carrier branding, fake "encrypted" badges).
- **No unnecessary permissions.** Ask only for what a feature the user enables needs (the first-launch checklist in Section 9.8 is the one deliberate exception, and it still excludes everything not needed).
- **Preserve product identity.** This spec's own design (Sections 7, 8.1, 10.7, 31, 34) *is* the identity; do not redesign it without a documented defect. No needless dependencies; reuse what exists.
- **Offline by default.** The default `privacy` build has no INTERNET permission, accounts, cloud sync, analytics, ads, remote crash reporting or remote media processing. Optional internet features exist **only** in the separate `connected` flavor (Section 47).
- **No automatic execution of sensitive workflows.** The app must not silently enable the camera, permanently delete files, export private media, reset credentials, or perform a move that can lose data.
- Use only maintained, mainstream libraries; keep versions compatible (Section 2.3).
- Keep `brain.md` (Section 40) current after every phase.

### 0.4 Status vocabulary (use only these words in docs and reports)

| Status | Meaning |
|---|---|
| `Planned` | Not implemented yet. |
| `In Progress` | Implementation has started. |
| `Implemented` | Code exists; validation may be incomplete. |
| `Tested` | The relevant automated or manual test was **actually run and passed**. |
| `Verified on Device` | Checked on a real device (or a clearly named emulator where appropriate). |
| `Deferred` | Deliberately postponed, with a reason and follow-up. |
| `Blocked` | Cannot proceed because of a concrete dependency, platform limit or open decision. |

`Implemented`, `Tested` and `Verified on Device` are **never interchangeable**.

---

## 1. Product Summary

**Working name:** *Private Vault* (user may rename; keep the name in one string resource).

A native **Android** app that:

- Keeps the user's **photos, videos and audio** on the **SD card** (the phone's internal storage is full).
- **Hides them from the phone's gallery ecosystem** (Google Photos, Gallery, Instagram/WhatsApp/Facebook pickers, Chrome/browser pickers) while keeping them reachable from **this app** and from a **file manager** if the user navigates to the folder.
- Opens behind a **disguised cover screen** that looks like a normal SIM/carrier utility, titled **"SIM Service"**, with two list rows: **Jazz** and **Zong**.
- Tapping a row (Jazz or Zong) requires **fingerprint or PIN/password**. After success the user reaches a **post-auth panel** (carrier actions + Open Vault), then the vault.
- Inside the vault: three sections — **Photos**, **Videos**, **Audio** — each with a premium, polished viewer/player.
- Is **beautiful, fast and smooth**: this is a hard requirement, not a nice-to-have.

**Important truth to state in-app (Settings → About privacy):** This is **Hidden Mode** (removed from gallery indexing), **not encryption**. Anyone who opens the folder in a file manager or reads the card on a PC can see the files. Encrypted Mode is **`Deferred`** (Section 25).

---

## 2. Decisions Made (defaults — user can change later in Settings)

| Topic | Default | Why |
|---|---|---|
| Platform | Native Android, Kotlin, Jetpack Compose, Material 3 | Required for SD card, biometrics, SIM Toolkit intent, ExoPlayer |
| Entry flow | **Option A**: Cover screen → tap Jazz/Zong → authenticate → post-auth panel → vault | Matches the user's description |
| Storage mode | **Index in place** (recommended) with **Copy** and **Move** also available | User's files are already in the SD card folder `new`; storage is tight, so no duplication by default |
| Minimum Android | 8.0 (API 26); target latest stable | Wide device coverage; modern permissions handled properly |
| Language | English UI, with string resources ready for Urdu translation; full RTL-safe layouts | User is in Pakistan; keep Urdu-ready |
| Theme | Dark-first, with Light and AMOLED-black options | Media apps look best dark |

Open questions to ask the user **once** during Phase 1 (do not block on them; use defaults): Android version, phone model, SD card format (FAT32 / exFAT / adoptable), SD card free space.

### 2.1 Conflict Resolutions (v3 spec vs. the ChatGPT addendum)
The two source documents agree on most things (honesty, no dummy data, offline-only, SAF safety, no all-files access, honest `.nomedia` claims). Where they differed, this is the binding decision:

| # | Topic | v3 spec said | Addendum said | **v4 decision** |
|---|---|---|---|---|
| 1 | When to ask for permissions | Ask for everything the app needs on first launch (your explicit request) | Ask only when the user enables the related feature | **Core permissions at first launch** (folder access, notifications, fingerprint setup); **camera and battery exemption only when the user turns the feature on.** Every request has a rationale first. |
| 2 | `.nomedia` during setup | "Index in place" creates `.nomedia` automatically | The initial scan must be **read-only**; never create files or overwrite an existing `.nomedia` automatically | **Scan is read-only.** Adding `.nomedia` is a **separate, user-confirmed "Hide from gallery" step** that first checks for an existing file and never overwrites it (Section 14.8). |
| 3 | Redesign | Full redesign requested (black SIM Service screen, new icon, layout system) | "No forced redesign; preserve identity" | **The user's explicit design requests are the identity.** After this spec, no further redesign without a documented defect. |
| 4 | Decoy PIN, panic gesture, shake-to-lock, Quick Settings tile | Optional extras | Defer unless state separation is reliable | **P3, off by default, hidden until built and tested.** Decoy mode ships only if real and decoy state are provably separate (Section 9.10). |
| 5 | Tablet / foldable layouts | Required responsive design on all screens | Future scope unless targeted | **Phones (portrait, landscape, font scale up to 200 %) are P1.** Tablet, foldable and split-screen layouts are **P2**: built, but they do not block a release. |
| 6 | Performance numbers (60 fps, < 800 ms cold start) | Stated as targets | Never invent benchmarks | **They remain *targets*.** Report only measurements taken on a named device and dataset (Section 39.6). |
| 7 | Settings sprawl | Many options across Sections 9.9, 16, 31, 33 | One settings registry; no decorative toggles | **One registry** (Section 36). Sections 9.9, 16, 31 and 33.4 are the *candidate catalogue*; any option not working is hidden or shown as Unavailable. |
| 8 | Feature volume | "Add everything useful" | "Fewer, fully working features beat a long menu" | **Keep all requested features, but ship in priority order (Section 2.2).** P2/P3 never block a working P0/P1 app. |
| 9 | Dependency versions | "Verify latest stable" | "Do not blindly upgrade to latest" | **Pick a compatible, build-verified set**; upgrade only in a separate, verified step (Section 2.3). |
| 10 | Phase plans | 10 phases + an "enhancements" phase | 10 different phases | **One unified plan** in Section 41; the older phase tables are superseded. |
| 11 | Reset app | Confirmation + explanation | Fresh auth, explain leftover hidden folders and intruder photos, report real outcome | **Merged flow** in Section 37.4. |
| 12 | Fingerprint priority | Core | P2 | **PIN/password is P0; fingerprint is P1** (you asked for it) and always falls back to the PIN. |
| 13 | Background playback of video audio | Your rule: when the phone locks, everything except music audio pauses | *(video player reference)* plays video audio in the background, even with the screen locked | **Your rule wins.** Background video audio is optional and pauses on phone lock unless a separate toggle (default off) allows it (Section 42.6). |
| 14 | Meaning of double-tap | Double-tap left/right seeks | *(reference)* double-tap toggles aspect ratio | **Both:** double-tap left/right thirds seek; double-tap the center third toggles Fit ↔ Fill (Section 42.3). |
| 15 | Online subtitle search, network streaming, casting | No INTERNET permission, offline only | *(your player brief)* lists all three | **Separate opt-in `connected` build flavor (P3, Section 47).** The default `privacy` build keeps no INTERNET permission. |
| 16 | Vendor claims and modes ("HW+", "70 % smoother", volume "30 vs 15") | No unverified claims | *(reference)* states them | **Not adopted**; replaced by honest Auto/HW/SW decoder options and a labeled 200 % loudness boost (Section 42.4). |
| 17 | "Replicate MX Player" | Original design | *(your player brief)* copy the MX Player experience | **Replicate the interaction model and layout logic** (gestures, bars, HUDs); **do not** use its name, logo, icons, strings, code or assets, or imply affiliation (Section 42.0). |
| 18 | Kids Lock "disables all hardware buttons" | No unverified claims | *(your player brief)* | **Screen pinning + consumed Back/volume keys + complex unlock gesture.** Android controls the power button and the system exit, so it is never called child-proof (Section 42.4-D). |
| 19 | AVI container, VobSub subtitles | Honest format claims | *(your player brief)* lists them | **Not claimed.** Media3 has no built-in AVI/VobSub support; offered through an optional compatibility engine (P3) or an external player (Section 42.4). |
| 20 | Thumbnails for hidden (`.nomedia`) files | Thumbnail caching only | *(your testing)* video thumbnails do not show | Files in `.nomedia` folders are not in MediaStore, so **thumbnails are generated from the files themselves** (Section 43.2). |
| 21 | Default player top bar | Decoder chip, audio, subtitles, ⋮ | *(your latest brief)* Kids Lock, PiP, ⋮ | **Both**, with a defined collapse order on narrow screens (Section 42.1). |

If a new conflict appears while building, **record it in `TECHNICAL_DECISIONS.md` and `brain.md`**, follow the safer data-preserving behavior, and flag any decision that needs the owner's approval. Never silently pick the easier option and never drop a feature without marking it `Deferred`.

### 2.2 Priority tags (what blocks a release)

| Priority | Meaning | Features |
|---|---|---|
| **P0 Release blocker** | Core access, security, data integrity, crash prevention | Cover screen and PIN/password entry; hashing, lockout, auto-lock modes, cold-start/reboot lock; folder access via SAF; **read-only scan**; copy-verify-delete + operation journal; reset never deleting media; no INTERNET; honest security wording; no crashes on SD removal |
| **P1 Core release** | A complete, reliable app | Photos/Videos/Audio libraries and thumbnails; photo viewer; video and audio players (play/pause/seek, speed, brightness and volume gestures, orientation, loop off/one/all) with the **reference video layout, scrim, gestures, aspect modes and touch lock (Section 42)**; **headphone-disconnect stop + mute**; **phone-lock video pause**; neutral notifications; **thumbnails in every section (Section 43)**; **`new` and `new2` source folders (Section 44)**; **navigation and button system (Section 45)**; fingerprint unlock; first-launch permission checklist; trash/restore; export/share; `FLAG_SECURE`; settings registry; app icon; spacing/border/size tokens; phone responsiveness |
| **P2 Optional privacy / comfort** | Valuable, must not block P0/P1 | **Intruder photo + owner alert**; A-B loop and counted loop; decoder toggle; subtitle styling and sync; equalizer and volume boost; Kids Lock with screen pinning; A/V sync adjustment; thumbnail pre-generation; background video audio; subtitles and audio-track switching; PiP; albums, tags, search syntax, smart collections; duplicate finder; locked albums; playlists; sleep timer; tablet/foldable/split-screen layouts; settings backup; Urdu translation; storage dashboard |
| **P3 Advanced / future** | Needs separate feasibility or testing | Photo editing; extra subtitle formats (`.smi`, `.sub`, `.txt`, VobSub); optional compatibility engine for AVI; **`connected` flavor: online subtitles, network streaming, casting (Section 47)**; batch rename; compare mode; ratings/notes; shake-to-lock; panic gesture; decoy PIN; Quick Settings tile; "Add to vault" share target; disguise alias choices; **Encrypted Mode (`Deferred`, Section 25)** |

Tag every item with its priority in `REQUIREMENTS_TRACEABILITY.md`.

### 2.3 Platform & dependency compatibility
- Before coding, **inspect and record the actual versions** of Android Gradle Plugin, Gradle, Kotlin, Compose compiler/plugin, KSP, Room, Media3, CameraX and every other library. Record the verified matrix in `TECHNICAL_DECISIONS.md`.
- Do not mix incompatible versions or add a second dependency-injection system. Preserve the existing package/application ID unless a migration is approved.
- State `minSdk` and `targetSdk` from the real build configuration. Any version change is its own build-verified step.

---

## 3. Goals, Non-Goals, Constraints

### Goals
- Hide media from MediaStore-based apps using `.nomedia`.
- Fast browsing of thousands of items with smooth thumbnails.
- Excellent photo viewer, video player and audio player.
- Proper file management (Section 14).
- A security model that is honest and robust (Section 9).

### Non-Goals (do not build, do not claim)
- Root, "all files access" bypasses, hacking MediaStore rows, or any trick to deceive the OS.
- Cloud sync, accounts, analytics, ads, background network access. **The default `privacy` build must request no INTERNET permission**; optional internet features exist only in the `connected` flavor (Section 47).
- Claiming to support "all video formats" (Section 12 explains the honest approach).
- Copying carrier logos or implying the app is official/affiliated with Jazz or Zong.

### Constraints
- Android 11+ **scoped storage**: access SD card content through the **Storage Access Framework (SAF)** folder picker. The SD card **root cannot be selected** on Android 11+; the user must pick `new` or a subfolder.
- FAT32 has a **4 GB per-file limit** and coarse timestamps; exFAT is more lenient. Detect and report, never fail silently.
- Adoptable-storage SD cards are tied to the phone; warn the user.

---

## 4. Architecture

- **Language/UI:** Kotlin, Jetpack Compose, Material 3, single-activity, Navigation Compose.
- **Pattern:** MVVM + Unidirectional Data Flow. `ViewModel` exposes `StateFlow<UiState>`; UI sends `Events`.
- **Layers:** `ui/` → `domain/` (use cases) → `data/` (repositories, Room, SAF, DataStore).
- **DI:** Hilt (or manual DI if Hilt complicates AI Studio output — state the choice in `brain.md`).
- **Async:** Coroutines + Flow. No blocking IO on main thread.
- **Persistence:** Room (media index), DataStore (settings), EncryptedSharedPreferences is **not** required — store PIN hash + salt in DataStore/Room (Section 9).
- **Background work:** WorkManager + foreground service for scans/imports (Section 17).
- **Playback:** Media3 (ExoPlayer + MediaSession + UI components where useful).
- **Images:** Coil 3 (with video-frame and GIF/WebP support); custom zoomable image composable.

### Suggested package layout
```
app/src/main/java/com/example/privatevault/
  App.kt
  MainActivity.kt
  core/        (result types, dispatchers, formatters, permissions helpers)
  data/
    db/        (Room: MediaEntity, AlbumEntity, TagEntity, dao, database)
    storage/   (SafRepository, NoMediaManager, StorageDiagnostics, MoveCopyEngine)
    settings/  (SettingsRepository via DataStore)
    security/  (PinHasher, LockoutStore, AuthSession)
  domain/      (use cases: ScanFolder, ImportMedia, RenameMedia, DeleteToTrash, ...)
  ui/
    theme/     (Color, Type, Shape, Motion)
    cover/     (CoverScreen, SimCard, PostAuthPanel)
    auth/      (PinSetup, PinEntry, BiometricGate)
    onboarding/
    home/      (VaultHome, Sections)
    library/   (Photos/Videos/Audio grids, search, filters, selection)
    viewer/    (PhotoViewer)
    player/    (VideoPlayer, AudioPlayer, MiniPlayer, controls)
    files/     (FileManager, Details, Trash, Albums)
    storage/   (StorageDashboard, GalleryChecklist)
    settings/
  service/     (ImportService/Worker, PlaybackService)
```

### 4.1 Responsibilities (keep them separate)
- **UI** renders state and forwards intents. **ViewModels** hold screen state. **Repositories** own data access. The **storage / file-operation layer** owns SAF URIs, copy/move/delete, recovery and permission failures. The **media layer** owns metadata, thumbnails, playback, audio focus and formats. The **security layer** owns authentication state, lockout, re-authentication and sensitive-operation gates. The **persistence layer** owns settings, index/scan state, the operation journal and event logs.
- Follow the project's existing architecture where it is sound; avoid a rewrite just to match a preferred pattern. Use one DI approach only.

### 4.2 Single source of truth
Never keep conflicting copies of the same state in a screen, a service, the database and settings. Define explicit state models for: **authentication/lock**, **folder permission/access**, **library scan/index**, **file operations**, **playback**, **intruder events** (if enabled), and **settings/feature availability**. State that must survive process death is persisted; only transient UI state lives in memory. Never assume a process or service stays alive.

### 4.3 Database & migrations
- Inspect the existing schema first. Use **explicit migrations**; never "fix" a schema change by deleting the database. Preserve settings and index data through supported upgrades.
- Store durable SAF document URIs plus the metadata needed to reopen them. Keep media binaries out of the database (references and metadata only).
- Define behavior when the database is unavailable, corrupt or out of date. An index backup never contains the actual media (Section 37.3).

### 4.4 Work off the main thread
Scanning, metadata extraction, thumbnails, hashing and file transfers never run on the UI thread. They support cancellation, progress, lifecycle changes and process death, and use paging or incremental loading rather than loading a whole library into memory.

---

## 5. Dependencies (use a compatible, build-verified set; no blind upgrades)

- `androidx.compose` BOM, Material 3, Navigation Compose, Activity Compose, Lifecycle (runtime/viewmodel compose)
- `androidx.media3`: exoplayer, ui, session, common, datasource (optional: `decoder-ffmpeg` only if built manually — see Section 12)
- `androidx.room` (runtime, ktx, compiler via KSP), `androidx.work:work-runtime-ktx`
- `androidx.datastore:datastore-preferences`
- `androidx.biometric:biometric`
- `androidx.documentfile:documentfile`
- `io.coil-kt.coil3` (compose, video, gif)
- `com.google.dagger:hilt` (optional)
- `androidx.exifinterface:exifinterface`
- `androidx.camera` (camera-core, camera-camera2, camera-lifecycle) for the optional intruder photo (Section 32)
- `androidx.window` (window size classes, fold posture) and `androidx.compose.material3:material3-window-size-class` (Section 34)
- `androidx.core:core-splashscreen`
- Test: JUnit, Turbine, Room testing, Compose UI test

No network libraries. No analytics. No ads.

---

## 6. Permissions & Manifest

Declare **only** what is needed:

- `USE_BIOMETRIC` (and `USE_FINGERPRINT` only if supporting very old APIs)
- `POST_NOTIFICATIONS` (Android 13+, for import/playback notifications)
- `FOREGROUND_SERVICE` + the correct foreground service types for the target SDK (`dataSync` for imports, `mediaPlayback` for audio)
- `WAKE_LOCK` (player)
- `CAMERA` (runtime, **optional**, requested only when the user turns on "Intruder photo"; declare `<uses-feature android:name="android.hardware.camera.front" android:required="false"/>` so the app still installs on devices without a front camera)
- `MODIFY_AUDIO_SETTINGS` is **not** needed for `setStreamVolume`; do not declare it unless a specific API requires it.
- **Do NOT** request: `INTERNET`, `READ_PHONE_STATE`, `CALL_PHONE`, `MANAGE_EXTERNAL_STORAGE`, contacts, location, mic, or `BLUETOOTH_CONNECT` (headset removal is detected through `AudioManager`, which needs no Bluetooth permission). This list describes the default **`privacy` flavor**; the optional `connected` flavor adds `INTERNET` and related permissions only (Section 47).

`<queries>` block for SIM Toolkit package names (Section 10.3) and for external-player intents.

Other manifest items:
- `android:allowBackup="false"` and data-extraction rules excluding everything (so PIN data isn't backed up).
- Disable activity transition leaks in recents (`FLAG_SECURE`, Section 9).
- A `FileProvider` is **not** needed if content URIs from SAF are shared directly with temporary grants.
- Launcher: one activity alias for the cover screen. Optional **alternate launcher aliases** (Section 10.6) to let the user choose the default "SIM Service" icon/name or a plain "Utilities" one. The launcher icon is specified in Section 10.7.

---

## 7. Design System ("make it look amazing")

### 7.1 Visual identity
Two **distinct personalities** inside one app:

1. **Cover / "SIM Service" screen — "Normal but very good":** a minimalist, high-contrast, **pure-black** system-utility look: a slim top bar with a back arrow and the bold title "SIM Service", two simple list rows, and an empty black screen below. It looks like an ordinary SIM menu, not a vault. Exact layout in Section 8.1.
2. **Vault — "Premium & private":** deep, cinematic, dark. Feels like a high-end media app (think Apple Photos meets a pro video player).

### 7.2 Color
- **Cover / SIM Service (always dark, ignores system theme):** screen, status bar and navigation bar all `#000000`; primary text and icons `#FFFFFF`; chevrons `#C7C7CC` (light gray); pressed-row highlight `#141416`; optional hairline divider `#1C1C1E`. **No accent color, no gradients, no cards, no carrier brand colors or logos.** Contrast of white on black exceeds 20:1; chevron on black exceeds 11:1.
- **Vault (dark default):** background `#0B0D12`, elevated surface `#14181F`, high surface `#1C2230`, outline `#262E3D`. Primary accent: a refined violet-to-cyan gradient (`#7C5CFF → #22D3EE`) used sparingly for focus, progress and key actions.
- **AMOLED mode:** true `#000000` background.
- **Light vault mode:** warm off-white with the same accent.
- **Dynamic color (Material You):** optional toggle in Settings, off by default to keep identity consistent.
- Verify contrast ≥ 4.5:1 for text; ≥ 3:1 for large text and icons.

### 7.3 Typography
- Display/headings: a geometric sans (e.g. *Plus Jakarta Sans* or *Manrope*) bundled as a font resource (check licence: OFL).
- Body/UI: *Inter* or system default fallback.
- Numerals in the player (time, speed): tabular figures.
- Scale: Display 32/Headline 24/Title 18/Body 15/Label 12; respect user font-scale up to 200%.

### 7.4 Shape, elevation, spacing
- 8-pt grid. Corner radii: cards 20 dp, chips 12 dp, sheets 28 dp top corners, buttons full-pill or 14 dp.
- Prefer **tonal surfaces and thin borders** over heavy shadows in the dark vault.
- Subtle glass/blur effect only for the player overlay and top bars (blur on API 31+; solid translucent fallback below).

### 7.5 Motion
- Shared-element transition from grid thumbnail → photo/video viewer.
- Spring-based, 200–350 ms transitions; no jank; respect "Remove animations" accessibility setting.
- Skeleton shimmer placeholders while thumbnails load.
- Haptic feedback on selection, lock/unlock, errors (respect system haptic setting).
- Lottie is **not** required; build animations with Compose APIs.

### 7.6 Iconography
- Material Symbols Rounded (outlined) for UI; all custom icons (SIM, lock, etc.) as vector drawables **designed in-house**.

### 7.7 Loading, empty and error states
Every screen defines: loading (skeleton), empty (illustration + helpful action), error (plain-language message + retry), and offline-irrelevant (no network used).

---

## 8. Screens & Navigation (wireframes)

```
Splash (system SplashScreen API, neutral, no vault branding)
  └─ Cover Screen ──tap Jazz/Zong──▶ Auth (Biometric/PIN)
                                         └─▶ Post-Auth Panel
                                               ├─ Call helpline (dialer)
                                               ├─ Open SIM Toolkit
                                               └─ Open Vault ──▶ Vault Home
Vault Home
  ├─ Photos ─▶ Grid ─▶ Photo Viewer
  ├─ Videos ─▶ Grid/List ─▶ Video Player
  ├─ Audio  ─▶ List ─▶ Audio Player (+ Mini Player, Queue)
  ├─ Files (File Manager, Albums, Favorites, Trash)
  ├─ Storage (Dashboard, Gallery-Visibility Checklist)
  └─ Settings
First launch only: Onboarding (welcome → set PIN/password → choose auto-lock → "Set up access" permission checklist (Section 9.8: folder access, notifications, biometrics, optional battery) → choose storage mode → pick folder → scan)
```

### 8.1 Cover screen "SIM Service" (the disguise) — exact layout
This replaces any earlier cover design. Build it **exactly** like this:

```
┌──────────────────────────────┐
│ 12:43              ▂▄▆ 🔋    │  ← system status bar (black, light icons)
│ ←  SIM Service               │  ← top bar directly below status bar
│                              │
│  ▯¹   Jazz               ›   │  ← row 1
│                              │
│  ▯²   Zong               ›   │  ← row 2 (vertically spaced below row 1)
│                              │
│                              │
│                              │
│                              │
│                              │
│                              │
│                              │
│                              │
│                              │
│                              │
│                              │
│                              │
│                              │
│  (rest of the screen:        │
│   completely black, empty)   │
│                              │
└──────────────────────────────┘
```

**Top navigation bar** (sits immediately below the status bar, edge-to-edge, `#000000`, no elevation, no divider):
- Height 56 dp (plus the status-bar inset). Horizontal padding 4 dp for the back button, 8 dp before the title.
- **Left-pointing back arrow** (24 dp, white, Material "arrow_back" outlined/rounded, 48 dp touch target, ripple bounded/circular).
- **Title "SIM Service"** directly after the arrow: **bold** (700), clean sans-serif (Inter or system sans), 20 sp, white, single line, left-aligned, **not** centered. The title is a string resource (`sim_service_title`); do not call it "Vault", "Private" or "Safe".
- **Back arrow behavior:** closes the screen (finishes the activity), returning to the home screen or the previous app. It never requires authentication and never navigates elsewhere in the app.

**Menu list (upper-middle of the screen):**
- Two rows, stacked vertically with clear spacing (row height 64 dp, 12 dp gap between rows, 20 dp horizontal padding). The first row's top edge sits at roughly **20–25 % of the screen height** (below the top bar), so the list reads as "upper-middle".
- **Row 1:** tiny SIM-card icon (about 20 × 24 dp, white outline, own vector drawable) with the numeral **"1"** in its **bottom-right corner** (bold, about 9–10 sp, white), then 16 dp gap, then the text **"Jazz"** in white (17 sp, medium weight), and a **light-gray chevron "›"** (`#C7C7CC`, 20 dp, right-pointing) on the **far right** edge.
- **Row 2:** identical structure with the numeral **"2"** and the text **"Zong"**.
- Rows are full-width tap targets with a subtle pressed state (`#141416`) and a light haptic tick. No cards, no shadows, no gradients, no borders around rows. Optional hairline divider between rows (`#1C1C1E`) only if it still looks minimal.
- The carrier names are plain text labels. **No carrier logos or brand colors.**

**Everything below the list:** completely black (`#000000`) and empty. No buttons, no hints, no menu, no "help", no settings, no illustrations, no status text. The bottom (navigation) bar is black as well. This empty area must not contain hidden labels that screen readers announce as "vault".

**Behavior:**
- Tapping **Jazz** or **Zong** starts authentication (`BiometricPrompt` with PIN fallback, Section 10.5) **before any action**. On success, show the post-auth panel (Section 8.2) for that carrier.
- Unlocking from either row unlocks the whole app session.
- The screen uses edge-to-edge drawing: status-bar and navigation-bar icons are light on black; insets are respected so the top bar never overlaps the clock or camera cutout. Works in portrait and landscape (in landscape the list keeps the same left alignment and the empty area stays black).
- Always dark: the screen ignores the system light/dark theme and the vault's theme setting.
- Entry animation: a quick (150 ms) fade-in of the two rows with a 4 dp upward settle; reduced to none when "Remove animations" is on.
- **Optional alternate unlock (off by default):** a 2-second long-press on the title text. The normal tap flow must always work. Nothing visual indicates this gesture.
- There is **no overflow (⋮) menu, no Help, no Settings and no Recents list** on this screen. Settings are reachable only after authentication so a bystander can't discover anything else in the app.

### 8.2 Post-auth panel
A bottom sheet or small page with three large, clear actions:
1. **Call helpline** (dialer opens with pre-filled number; never auto-dials)
2. **Open SIM Toolkit** (if installed)
3. **Open Vault** (primary, gradient button)

Remembers last choice if the user enables "Go straight to Vault after unlock" in Settings (off by default).

### 8.3 Vault Home
- Large header with greeting-free, minimal style; storage ring showing used/free on the SD card.
- Three big **section cards** — Photos, Videos, Audio — each showing count, total size, and a **live mosaic preview** (4 latest thumbnails) with a gentle parallax.
- Quick actions row: Import, Search, Favorites, Trash.
- "Recently added" and "Continue watching/listening" horizontal carousels.
- Bottom navigation (Home, Library, Files, Settings) **or** a floating glass pill nav — pick one and keep it consistent.

### 8.4 Library grids
- **Photos:** adaptive grid (2–6 columns via pinch-to-zoom on the grid), date group headers (sticky), fast-scroll bar with date bubble, select mode with drag-to-select, thumbnails 1:1 or original aspect (toggle).
- **Videos:** thumbnail with duration badge and a thin **resume progress bar**; grid or list toggle; resolution badge (HD/4K) where known.
- **Audio:** list with album art (embedded art via `MediaMetadataRetriever` or a generated gradient placeholder), title, artist, duration; tabs for Tracks / Albums / Artists / Folders.
- Top bar: search, sort, filter, view toggle, select.
- Sort: name, date added, date taken/modified, size, duration, type. Asc/desc.
- Filter chips: Favorites, Recently added, Large files, Unplayed, By format, By album, By tag.

---

## 9. Security & Authentication

### 9.1 Credentials
- PIN (4–8 digits) **or** password (alphanumeric, min 6). User chooses at setup; can change later.
- Hash with **PBKDF2-HMAC-SHA256**, unique random salt (16+ bytes), iterations **calibrated on-device** (target ~250–500 ms, store iteration count). Constant-time compare. (Argon2id via a maintained library is acceptable if size/licence are fine.)
- Never store the PIN in plain text, logs, or backups.

### 9.2 Biometrics
- `BiometricPrompt` with `BIOMETRIC_STRONG` and PIN always available as fallback.
- Optional: bind a Keystore key to biometrics; if enrollment changes, require PIN re-entry once.

### 9.3 Lockout / rate limiting
- After 5 wrong attempts: 30 s, then 1 min, 5 min, 15 min, capped at 15 min. Persist counters across process death. Never permanent lockout.
- Show a calm countdown, not alarming language.

### 9.4 Session & auto-lock (user-selectable)
- Unlocking via either carrier row unlocks the whole session.
- **Auto-lock setting** (Settings → Security → Auto-lock), single choice, shown as radio rows with a one-line explanation under each:
  1. **Immediately:** locks the moment the app leaves the foreground (home, recents, another app, screen off).
  2. **After 1 minute**
  3. **After 2 minutes**
  4. **After 5 minutes**
  5. **After 30 minutes**
  6. **Until the app is closed:** after the user enters the password once, they can keep using the app (including leaving and coming back, switching apps, screen off) with **no further prompts until the app is closed**. When the user closes the app and opens it again, the password/fingerprint is required.
- **Default: After 1 minute.** It is pre-selected in onboarding (with a short explainer) and applied after "Reset app"; the user can change it any time in Settings.
- **How the timer works:** record `backgroundedAt` using `SystemClock.elapsedRealtime()` (not wall-clock, so changing the phone's clock can't bypass it) when the last activity stops; on return, compare elapsed time with the chosen limit and lock if exceeded. Do not rely on a coroutine timer alone (it dies with the process).
- **"Until the app is closed" semantics (be exact and honest):**
  - The unlocked state lives **only in memory** (an `AuthSession` singleton). It is never persisted, so it cannot survive the app being closed.
  - "Closed" means: the user swipes the app away from Recents, uses the in-app **Exit/Lock & close** button, the system kills the process (low memory), the phone reboots, or the app is force-stopped. Handle `onTaskRemoved` in the service and clear the session.
  - Because Android may kill background apps at any time, the user can occasionally be asked for the password even though they didn't close the app. Say this in the setting's helper text.
  - While this mode is active, show a small, persistent **"Lock now"** button in the vault top bar and in the media notification so the user can still lock instantly.
- **Always-applied rules, whatever the setting:**
  - Cold start (fresh process) **always** requires authentication.
  - After a **device reboot**, authentication is always required.
  - After **N failed attempts**, lockout applies (Section 9.3).
  - Changing the PIN/password, resetting, or changing security settings requires re-authentication even if the session is unlocked ("sensitive action re-auth", valid for 2 minutes).
- **Media playback exception (configurable):** music audio may continue in the background with lock-screen controls while the **app UI** is locked; the notification shows neutral text (hide-title option, default on). A toggle **"Stop playback when the app locks"** (default off) lets the user choose. **Separate from this, when the whole phone is locked, video and slideshows always pause (Section 33.3).** A second toggle **"Don't auto-lock while a video is playing in the foreground"** (default on) prevents locking mid-movie.

### 9.5 Screen privacy
- `FLAG_SECURE` **on by default** (blocks screenshots, hides content in recents) with a Settings toggle.
- Notification content hidden on lock screen by default.
- Recents thumbnail shows the cover screen or blank.

### 9.6 Forgot PIN
Offer **"Reset app"**: clears the app's database, settings and credentials **only**. **Media files on the SD card are never touched.** The user re-selects the folder and re-indexes. State plainly: because Hidden Mode isn't encryption, a reset doesn't expose anything an attacker couldn't already read from the card. Require fresh authentication (or the forgotten-PIN path) and a final confirmation; the full flow is in **Section 37.4**.

### 9.7 Optional extras (build if time allows, flagged in brain.md)
- **Decoy PIN (P3, `Deferred` unless real/decoy state separation is proven, Section 9.10):** a second PIN opens a harmless empty/benign state.
- **Intruder log + intruder photo:** full specification in **Section 32** (wrong-password photo, in-vault storage, alert on the owner's next successful login). Opt-in; needs the optional camera permission.
- **Panic gesture:** quick double-shake or a fast back-press sequence returns to the cover screen and locks.
- **Disguise icon/name** choices (Section 10.6).

### 9.8 First-launch permission setup ("ask for everything the app needs, once, properly")
On the **first launch**, right after the PIN is created, show a dedicated **"Set up access"** step (a friendly checklist, not a wall of system dialogs). Each item has an icon, a one-line reason, a status chip (Needed / Granted / Skipped) and a button. The user can continue with items skipped, and every item can be fixed later from **Settings → Permissions**.

| Item | Why the app needs it | How it's requested | Required? |
|---|---|---|---|
| **Folder access (SD card)** | Read, play and manage your media in the chosen folder | SAF folder picker (`ACTION_OPEN_DOCUMENT_TREE`), then `takePersistableUriPermission`. Guide the user to pick the `new` folder or the vault folder (Android 11+ doesn't allow the SD card root). Show a short illustrated how-to. | **Yes**, the app cannot work without it |
| **Notifications** (Android 13+) | Import/scan progress and audio playback controls | `POST_NOTIFICATIONS` runtime request after a short rationale screen | Strongly recommended; app works without it, but playback/import progress won't show |
| **Fingerprint / face unlock** | Faster unlocking | Check `BiometricManager.canAuthenticate`; if not enrolled, offer a shortcut to system security settings (`ACTION_BIOMETRIC_ENROLL` on API 30+) | Optional |
| **Battery optimization exemption** | Keeps long imports and background audio from being killed | Explain, then open the system battery-optimization screen (use `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` **only** if the platform policy allows for this app type; otherwise just open the settings screen and explain) | Optional, off by default |
| **Display over other apps / full-screen** | **Not requested.** | n/a | No |

Rules:
- **Request only what the app truly uses.** Do not request storage, phone, SMS, contacts, location, microphone or all-files access. State this on the screen: "This app never asks for internet, contacts or location."
- **Camera is the one extra, and it is optional:** add a row **"Camera (intruder photo)"** to the checklist table above. It is **not** requested during first-launch setup; it is requested the moment the user switches on "Intruder photo" (Section 32), with a rationale screen first. Status chip: Off / Granted / Denied.
- Show the rationale **before** the system dialog. If the user denies, show what stops working and a button to retry; if "Don't ask again" was triggered, deep-link to the app's system settings page.
- Handle permission revocation at any time (e.g. folder permission lost after SD card change): show a gentle "Access needed" screen with the fix, never a crash.
- A **Permissions status card** in Settings shows live state for each item (Granted / Not granted) with one-tap fix.
- Re-run the checklist automatically after an app update that adds a new permission.

### 9.9 More options (Settings → Security & Behavior)
*This list is the **candidate catalogue**. Every option must pass the registry rules in Section 36 and carry a priority from Section 2.2; anything not working is hidden or shown as Unavailable, never as a dead switch.*
Group into clear sections; each option has a title, a one-line description and a safe default.

**Locking & unlocking**
- Auto-lock timing (Section 9.4).
- **Lock when screen turns off** (default on; forced on unless "Until app is closed" is chosen, where it's a toggle, default off).
- **Lock now** shortcut: button in the vault top bar, in the notification, and as an optional **Quick Settings tile**.
- **Lock on shake** (optional, adjustable sensitivity, default off).
- **Lock on volume-button combo or power-button double press** is **not** included (not reliably possible; do not promise).
- **Fingerprint-only for quick unlock, PIN every N unlocks:** require the PIN again after every 5/10/20 biometric unlocks (default 10) or after 72 hours.
- **Require PIN instead of biometrics** (turn biometrics off).
- **Require password after reboot** (always on, shown as info).
- **Re-authenticate to open Settings** (default on).
- **Re-authenticate to delete permanently / empty trash / export** (default on).

**Keypad & input**
- Shuffle keypad digits (default off), hide PIN dots (show only a pulse), haptic feedback, vibration on wrong PIN, large-keypad mode for accessibility.
- Password strength meter and rule hints when creating/changing the password; block trivial PINs (0000, 1234, repeated digits) with a warning (user may override).
- **PIN length** 4–8 or alphanumeric password; switch type from Settings.

**Privacy**
- Screenshot/recording protection (`FLAG_SECURE`, default on).
- Hide app content in Recents (default on).
- Hide notification content on lock screen (default on).
- Hide media names in notifications and in "Continue watching" on the home screen (default off).
- **Blur thumbnails until tapped** ("Privacy blur" for grids, default off).
- **Hide section counts** on the home screen (default off).
- **Clear thumbnail cache on lock** (default off; trades speed for privacy).
- **Clear recent searches and "recently played" on lock** (default off).
- Disguise launcher name/icon (Section 10.6).
- Return to the cover screen (not the vault) when the app is relaunched from Recents.

**Safety nets**
- **Auto-exit idle timer on the vault** (separate from background auto-lock): lock after X minutes of no touches while the app is in the foreground and nothing is playing (Off / 5 / 10 / 15 minutes, default off).
- **Intruder log and Intruder photo** (Section 32): time, attempt count, which entry point, and an optional front-camera photo; local only, viewable after unlocking, with an alert on the next successful login.
- **Failed-attempt alert banner** on next successful unlock: "3 wrong attempts at 14:02" (default on).
- **Decoy PIN** (Section 9.7).
- **Reset app** (Section 9.6).
- **Backup of settings** (without secrets) as a local file, optional.

**Playback & behavior**
- Resume where you left off (on/off), auto-play next, background audio on/off, keep screen on during video, remember brightness per session, default orientation, default seek step, haptics, gesture toggles.
- **Headphone-disconnect protection** (stop + mute, default on) and **phone-lock pause** (Section 33), **pause when another app takes audio focus** (default on).
- **Confirm before delete** (default on), **trash retention** (7/30/90 days/never), **"Ask where to save" for exports** (default on).
- **Scan on app open** (default on), **scan only on Wi-Fi** is **not applicable** (no network), **scan hidden sub-folders** (default on).
- **Data saver for thumbnails** (lower quality thumbnails, default off), **thumbnail cache limit** (256 MB / 512 MB / 1 GB / 2 GB).

### 9.10 Security model clarity & hardening rules
**Three different things — never blur them in the UI or docs:**
1. **Hidden Mode / cover screen:** changes what is displayed before authentication.
2. **App authentication and session locking:** restricts access through *this app's UI*.
3. **Encryption at rest:** protects file contents if the card is read outside the app. **Not implemented in this release (`Deferred`, Section 25).** A `.nomedia` file, hidden folder name, disguised launcher or app lock does not encrypt anything.

**Authentication rules**
- One coherent authentication state machine. Lockout and attempt limits are enforced in **application logic**, not just by disabling a button, and **survive activity recreation and process death**.
- Use a monotonic clock (`elapsedRealtime`) for in-process timeouts. After a **reboot** the monotonic clock resets, so persisted lockouts fall back to wall-clock time but **never shorten a lockout because the user moved the clock back**.
- The sensitive-action re-authentication window (2 minutes, Section 9.4) is **one centralized constant with a test**.
- Never log credentials, PINs, biometric results, private file names or sensitive URIs.
- Never store a PIN in plaintext; use the salted, calibrated PBKDF2 scheme in 9.1. Do not invent cryptography. A password hash is **not** an encryption key; any future credential-derived key needs a separate design.
- Biometrics are a convenience: define behavior for no hardware, not enrolled, enrollment changes, lockout and when the PIN is required again.

**App switcher, notifications and temporary data**
- `FLAG_SECURE` is on by default, but it does not solve every task-snapshot case on every Android version. Also draw a neutral cover/blank surface when the app goes to Recents, and call `setRecentsScreenshotEnabled(false)` on Android 13+.
- Notifications use neutral text by default; never put media titles, private paths, photos, credentials or intruder details in notifications or logs unless the user explicitly picks a clearly explained less-private option.
- Clear or protect temporary files, thumbnails, clipboard content and caches per the privacy settings. Treat temporary exports and share files as sensitive (Section 37.2).

**Disguise and decoy honesty**
- A disguised name/icon is a **visual disguise only**. It stays visible in Settings → Apps, storage screens, permission screens and launcher management. Never claim it is undetectable.
- A decoy PIN must not reveal the real vault through navigation, notifications, shared state, recent tasks or error messages, and must **never erase real content**. If real and decoy state cannot be separated reliably, **defer it** instead of shipping a superficial screen.

---

## 10. Cover Screen & Carrier / SIM Flow

### 10.1 Rules
- Tiny own-designed SIM icons only; **no carrier logos**, no "official" wording.
- Rows: **Jazz** and **Zong**, plain white text labels on black (Section 8.1).
- Tapping a row → authenticate → post-auth panel. No carrier action and no vault access before success.

### 10.2 Helpline calling
- Use `Intent.ACTION_DIAL` with a pre-filled `tel:` URI. **Never auto-call.** No call permission.
- Numbers are **user-editable in Settings** (after auth). Pre-fill only with numbers the builder has verified from the carriers' **official websites at build time**; if not verified, leave empty and prompt the user to enter one. Do not hardcode unverified numbers or USSD codes. If USSD is supported later, encode `#` as `%23` and let the system dialer handle it.

### 10.3 SIM Toolkit
- On many devices the SIM Toolkit is an installed launchable app (commonly package `com.android.stk`, `com.android.stk2` for a second SIM, plus vendor variants).
- Declare candidates in `<queries>`, resolve with `PackageManager.getLaunchIntentForPackage`, and launch **only if found**.
- If not found: show "SIM Toolkit isn't available on this device" and offer the dialer. **Never draw a fake SIM Toolkit menu.**
- Handle: no SIM, dual SIM (let the system choose), missing dialer, and OEM-specific names. Make the candidate package list editable in a hidden "Advanced" screen.

### 10.4 "Looks normal but very good" checklist
- Minimal and modern: high-contrast white-on-black text, tiny simple icons, generous spacing, a 4/8 dp rhythm, and nothing decorative. Restraint is the design.
- Rows have a soft pressed highlight and haptic tick; no scale/bounce animations on this screen.
- Localised strings (English now, Urdu-ready); the screen stays dark in every theme and supports font scaling up to 200 % without clipping (rows grow in height, never truncate "Jazz"/"Zong").
- TalkBack: rows read "Jazz, SIM 1, button" and "Zong, SIM 2, button"; the back arrow reads "Back". No vault wording anywhere.
- Never any mention of "vault", "hidden", or "private" on this screen, in its accessibility labels, or in the Recents title.

### 10.5 Auth gate details
- Biometric prompt title/subtitle should be neutral: e.g. "Confirm it's you" / "Required to continue".
- If biometrics unavailable → PIN keypad (custom, large touch targets, shuffle-keys option, haptics, dots animation).

### 10.6 Disguise options (optional)
- (See also Section 10.7 for the launcher icon.)
- Alternate launcher aliases (default launcher label **"SIM Service"** with the SIM icon from Section 10.7; optional alternates such as "Utilities", "Calculator-style" is **not** to be faked as functioning calculator unless fully built). Changing alias may need app restart; explain this.

### 10.7 App icon ("SIM Service")
**Concept:** a modern, minimalist icon that looks like a plain SIM utility. A master vector is provided (`sim_service_icon.svg`; source also in Appendix A). Use it as the visual reference and rebuild it as native Android vectors.

**Composition (1024 × 1024 master):**
- **Backdrop (presentation/store art only):** dark charcoal `#2E3035 → #1C1D21` diagonal gradient. It is **not** part of the launcher icon the OS draws.
- **Container:** a smooth, light-gray **squircle** (about 70 % of the canvas, corner radius about 29 % of its width) with a soft top-left-to-bottom-right gradient `#F1F2F4 → #D9DCE1 → #BFC3CA`, a faint 3 px white inner stroke at about 55 % opacity, and a soft, low drop shadow.
- **SIM card:** centered, **matte black** (`#232427 → #0B0B0D`), portrait, about 45 % of the container's width, rounded corners (about 20 px at 1024), with the characteristic **angled top-right corner notch** (a 45° cut of about 80 px). A very faint inner outline (`#3A3C41` at 60 %) gives depth without gloss.
- **Chip:** at the exact center of the SIM card, a **metallic gold-and-orange contact pad** (190 × 170 px, 28 px corners) with a diagonal gradient `#FFE08A → #F7B84A → #EE8E2A → #C96A16`, a thin darker amber edge, a top highlight line, a soft sheen band, and **soft sub-divided segment lines** (`#8A4710` at about 60 %): two vertical and two horizontal dividers forming six outer pads around a rounded inner pad.

**Android implementation:**
- **Adaptive icon** (`mipmap-anydpi-v26/ic_launcher.xml`, plus `ic_launcher_round.xml`):
  - **Background layer:** the light-gray squircle gradient painted full-bleed (the OS applies its own mask shape).
  - **Foreground layer:** the black SIM with gold chip as a vector drawable, scaled so all content sits inside the central **66 %** safe zone of the 108 dp canvas.
  - **Monochrome layer** (Android 13+ themed icons): a single-color silhouette of the SIM outline with the chip segment lines as cut-outs.
- **Legacy fallback** (API < 26): PNGs at mdpi–xxxhdpi containing the full squircle composition on a transparent background.
- **Play/sideload listing art:** 512 × 512 PNG exported from the master SVG, with the charcoal backdrop.
- Verify the icon at 48 dp, 36 dp and 24 dp (notification/small sizes): the notch, chip and squircle must stay recognisable. Do not add text to the icon.
- The icon must **not** use any carrier logo, color or name. The app label is "SIM Service" (string resource, easy to change).
- The splash screen reuses the same icon on a black background (`windowSplashScreenBackground = #000000`), with no vault branding.

---

## 11. Storage Model

### 11.1 Three modes (selected during onboarding; changeable)
1. **Index in place (recommended default):**
   - The user picks `new` (or any folder) via `ACTION_OPEN_DOCUMENT_TREE`; persist permission with `takePersistableUriPermission`.
   - The scan itself is **read-only**. The app then offers a separate **"Hide from gallery"** step: after the user confirms, it creates `.nomedia` in the folder (and subfolders if "hide subfolders too" is on), **never overwrites an existing one**, and **verifies** the result (Section 14.8).
   - Scan recursively; build the Room index. **No files are copied, moved or deleted.**
   - Tell the user: files remain readable by file managers and USB.
2. **Copy to vault folder:** user creates/picks a destination (e.g. `Android-style` hidden folder such as `SD/.pv_data/`) — requires free space; warn if insufficient.
3. **Move to vault folder:** use `DocumentsContract.moveDocument` when the provider supports it on the same volume (instant, no duplication); else verified copy-then-delete with explicit confirmation and per-file verification (size + checksum).

### 11.2 The "paste files into a new folder" workflow the user wants
*Multiple source folders (`new` and `new2`) are specified in **Section 44**.*
- Offer a **"Create vault folder"** button: the user picks a parent folder on the SD card; the app creates a subfolder (default name `.private_vault`, dot-prefixed so it's hidden in many file managers by default — **tell the user how to show hidden files**) containing a `.nomedia` file.
- User then pastes files into this folder using any file manager; the app's **Watch/Rescan** detects them (manual "Rescan" and optional periodic scan when the app opens).
- Clarify: a folder under `Android/data/<app>` on the SD card is **not** recommended because uninstalling the app deletes it and file managers can't reliably open it on Android 11+.

### 11.3 Scanning
- Recursive SAF walk using `DocumentsContract.buildChildDocumentsUriUsingTree` + cursor queries (**much faster than DocumentFile**; use DocumentFile only for convenience paths).
- Classify by MIME type and extension fallback.
- Extract metadata in the background: dimensions/orientation (EXIF), duration, codec/resolution (`MediaMetadataRetriever`), title/artist/album/art for audio.
- Incremental scans: compare `lastModified` + size; add, update, mark missing.
- **Reconciliation:** files removed outside the app appear as "Missing" (greyed) with options to remove from index; never silently delete user data.
- Skip: files starting with `._`, tiny system files, `.thumbnails`, trash dir.

### 11.4 SD card specifics
- Show card volume info (total/free) via `StorageManager`/`StorageVolume` and the SAF tree.
- Detect and warn: FAT32 4 GB limit, read-only mount, card removed (graceful "SD card not available" screen with retry; never crash; keep the index).
- Handle card re-insertion / URI permission loss: guide user to re-grant.

### 11.5 Thumbnails & caching
*The complete thumbnail system, including hiding thumbnails, is **Section 43**; where they differ, Section 43 wins.*
- Generate thumbnails lazily and cache them in the app's private cache (`cacheDir`) with LRU limits (user-configurable cap, default 512 MB). Never write thumbnails to the SD card.
- Cache can be cleared in Settings → Storage.

---

## 12. Media Viewing & Playback

### 12.1 Photo viewer (premium)
- Full-screen pager with swipe navigation, shared-element open animation, preloading neighbors.
- **Zoom/pan** (pinch, double-tap to zoom, fling), rotate (90°, **non-destructive** preview; "Save rotation" optional), **flip**.
- Fit / Fill / Original size toggles; background tint option (black / blurred image).
- **Info panel:** name, path, size, resolution, date, camera/EXIF (hide GPS by default with a "Show location" tap; **offer "Remove location" is out of scope** unless copying).
- Slideshow (interval, shuffle, transition effect), swipe-down to close, swipe-up for info.
- Respects EXIF orientation. Supports JPEG, PNG, WebP, GIF (animated), HEIC/HEIF (device-dependent), BMP, AVIF (API 31+), RAW as "open externally".
- Actions: favorite, share (temporary read grant), open with, rename, move to album, delete to trash, set as "Cover" for album.
- Edge handling: very large images use tiled/subsampled decoding to avoid OOM.

### 12.2 Video player (the showpiece)
**The reference layout, loop options, gesture map and feature list in Section 42 take precedence over the wireframe and lists below wherever they differ.**
**Engine:** Media3 ExoPlayer. **Be honest about formats** (see 12.4).

**Layout & controls (overlay auto-hides after 3 s; tap to toggle):**
```
┌──────────────────────────────────────────┐
│ ←  Title.mp4            CC  ⚙  ⋮         │ top bar (glass)
│                                          │
│    ⏪10        ⏯ (big)        10⏩        │ center controls
│                                          │
│ 00:42 ━━━━●━━━━━━━━━━━━━━━━━━ 12:08      │ seek bar with thumbnails preview
│ 🔒  ⏮  ▶  ⏭   1.0x   ⛶ fit   🔄   PiP   │ bottom bar
└──────────────────────────────────────────┘
```

**Gestures (all with on-screen indicators and haptics):**
- **Double-tap left/right:** seek −/+10 s (configurable 5/10/15/30), with ripple + cumulative counter.
- **Vertical swipe on left half:** brightness (window brightness only; restore on exit).
- **Vertical swipe on right half:** volume (`AudioManager`); show volume HUD; allow boost up to 200% **only if** `LoudnessEnhancer` is used and clearly labeled.
- **Horizontal swipe:** scrub with time preview.
- **Long-press:** temporary 2x speed (release returns); slide up/down while holding to fine-tune.
- **Pinch:** zoom/fill; double-finger tap = reset.
- **Single tap:** show/hide controls. **Lock button:** disables all gestures and hides controls (long-press the lock to unlock).

**Features:**
- Playback speed 0.25x–4x (presets + slider), pitch correction on.
- **Orientation:** Auto / Portrait / Landscape / Reverse landscape / Follow sensor; smart auto-landscape for wide videos; remember per-user setting. Layout adapts for **both vertical and horizontal viewing** and tablets/foldables.
- **Aspect modes:** Fit, Fill/Crop, Stretch, 16:9, 4:3, 21:9, Original — cycle button.
- **Resume position** per file (Room), "Continue watching" carousel, auto-mark watched at 95%.
- **Subtitles:** load sidecar `.srt/.vtt/.ass`(if supported) from the same folder, or pick a file; style options (size, color, background, offset ±); embedded track selection.
- **Audio tracks** selector (multi-language), audio delay adjust (±).
- **Playlist/queue:** play next in folder, shuffle, next/previous.
- **Loop (repeat) modes:** full specification in **Section 33.1** (Off / Loop one / Loop all, A-B loop, loop count, remembered per item).
- **Keep screen on** during playback; **sleep timer**.
- **A-B loop**, frame-step (when paused), screenshot of current frame (saves **into the vault**, not the gallery).
- **Picture-in-Picture** (optional, off by default for privacy; if enabled, auto-lock rules still apply).
- Seek-bar **thumbnail previews** (generate sprite or use `MediaMetadataRetriever` at intervals; cache).
- Video info sheet: container, codecs, resolution, fps, bitrate, size, duration, HDR flag.
- Error screen with **real** error: container, codec, reason, and action buttons (Open with another player, Remove from index, Details).
- Audio focus handling; Bluetooth/media-button support. **Headphone disconnect and phone-lock behavior are defined in Section 33** (stop + mute volume to 0; pause video when the phone locks).
- Caption: Cast/network features are **not** included.

### 12.3 Audio player
- **Full player screen:** large artwork with blurred-artwork background, seek bar, shuffle/repeat, speed, sleep timer, queue sheet, lyrics (local `.lrc` sidecar only, optional), equalizer (system `Equalizer` API if available, optional).
- **Mini player** docked above bottom nav, swipe up to expand, swipe to dismiss.
- **Background playback** via Media3 `MediaSessionService` with notification and lock-screen controls (title hidden option).
- Gapless playback; fade-in/out; audio focus; resume position for long files (podcasts/audiobooks flag at > 20 min).
- Groupings: Tracks, Albums, Artists, Folders, Favorites, Recently played.
- Waveform seek bar is optional (only if time permits and verified).

### 12.4 Video format strategy (honest)
- **Primary:** Media3 ExoPlayer — plays MP4, MKV, WebM, MPEG-TS, FLV, 3GP, MOV, and more, **subject to device hardware codecs**.
- **Optional:** Media3 FFmpeg decoder extension **only if** the user builds it and accepts LGPL obligations and larger APK; document ABIs.
- Some containers/codecs (e.g. AVI, WMV, exotic codecs) may fail. Provide a genuine **"Open with another player"** using a content `Intent` with a temporary read grant, and tell the user it leaves the vault.
- **Never** state "supports all formats." Show the real failure and the fallback.

### 12.5 Accessibility for players
- All controls have content descriptions, ≥ 48 dp touch targets, TalkBack-friendly order, captions support, and a setting to disable gestures.
- **Every gesture has an equivalent visible control**, and no gesture may conflict with system back/navigation gestures or accessibility services.

---

## 13. Library Features

- **Search:** name, folder, tag, album, extension; instant results with debounce; recent searches (local, clearable).
- **Favorites**, **Albums** (virtual collections stored in Room, **no file movement**), **Tags** (user-defined, colored).
- **Smart collections:** Recently added, Large files (> 100 MB, configurable), Long videos, Never opened, Possible duplicates.
- **Multi-select:** long-press to enter, drag-select across grid, select all/none/invert; contextual action bar with count.
- **Batch actions:** favorite, add to album, tag, move, copy, share, export, delete to trash.
- **Grouping:** by day/month/year/folder/type.
- **Statistics screen:** counts and sizes per type, biggest files, storage trend (simple).

---

## 14. File Management (proper, safe, explicit)

All destructive actions go through a single, tested `FileOperations` layer using SAF. Every operation reports **success / partial / failure per item**.

### 14.1 Operations

| Operation | Behavior |
|---|---|
| **Rename** | Validates name, extension kept by default, conflict handling (skip/replace/keep both), updates index. |
| **Move** | Within same volume: `moveDocument`; else copy-verify-delete. Updates index, albums, favorites, resume data. |
| **Copy** | Streams with buffer, progress, cancel, free-space check, size + checksum verify (optional "fast verify" = size only). |
| **Delete** | **Soft delete to in-vault Trash** (a `.pv_trash/` folder next to the vault root containing `.nomedia`). |
| **Restore** | Returns to original location (or lets user choose if gone). |
| **Empty trash / permanent delete** | Requires confirmation with item count and total size; optional "auto-empty after 30 days" (default off). |
| **Create folder** | Within the vault tree; folders appear in the Files view. |
| **Share/Open with** | Temporary read grant via content URI; warns it leaves the vault; shows what apps. |
| **Export (un-hide)** | Copy or move selected files **out** to a user-chosen folder (e.g. back to DCIM) so the gallery can see them; explicit confirmation. |
| **Import** | From the system picker (multi-select) into the vault using the active storage mode. |
| **Properties** | Path, size, type, dates, checksum on demand, index status, `.nomedia` status. |

### 14.2 File Manager screen
- Breadcrumb path bar, list/grid toggle, sort/filter, folder sizes (calculated lazily, cached).
- Shows **hidden status** per folder (`.nomedia` ✓/✗) with a one-tap "Fix" that creates it.
- Drag-and-drop between folders inside the app (long-press → drag) **or** "Move to…" picker for reliability.
- Handles name collisions, illegal characters, very long names, Unicode (including Urdu) names.

### 14.3 Integrity & safety
- **Verify** screen: compares index vs. disk; lists Missing / New / Changed; one-tap resolve.
- **Duplicate finder:** group by size then partial hash then full hash (background, cancelable); user picks which to keep; never auto-delete.
- **Dry-run summary** before batch Move/Delete: "You're about to move 148 files (3.2 GB) …".
- **Undo** via Trash for deletes; **operation log** (local) viewable in Settings → Advanced.
- Never modify original file contents (no rewriting EXIF, no re-encoding) unless the user explicitly invokes an edit feature.

### 14.4 Operation semantics (labels must match behavior)

| Operation | What it does | Touches the source file? |
|---|---|---|
| **Index** | Records metadata/reference in the app database | **No** |
| **Copy to vault** | Creates a separate copy; original stays | No |
| **Move to vault** | Transfers content only after a verified transfer (14.5) | Yes, deletes only after verification and consent |
| **Remove from library** | Removes the app's index entry only | **No** |
| **Move to Trash** | Moves into the app's trash folder (14.7) | Moves (reversible) |
| **Delete permanently** | Removes the selected file after confirmation + fresh re-authentication | Yes |
| **Export** | Creates a user-chosen copy outside the vault | No |
| **Share** | Grants a temporary content URI to the receiving app | No |
| **Reset app** | Clears app-owned settings/database/credentials only | **Never deletes media** |

Never label something "Move" if it only removes an index entry. Never use vague labels such as "Secure", "Clean" or "Move safely".

### 14.5 Copy-verify-delete protocol (when no reliable atomic move exists)
1. Validate source access, destination access, free space (where measurable) and destination naming.
2. Create a unique **operation record** and a temporary destination file.
3. Copy with bounded buffers and cancellation-aware I/O.
4. Flush/close the destination and **verify** (size always; content hash or byte-for-byte compare when affordable).
5. Rename/finalize the destination where the provider supports it.
6. **Only after** the destination is verified **and** the user authorized the move, delete the source.
7. Verify the deletion result where possible.
8. Mark the operation complete only when the resulting state is known.
9. On **any** failure: keep the source, keep enough metadata to recover, and tell the user what happened.
**Never delete the source just because a copy call did not throw.** If safe verification is impossible, keep the original and report that the move could not be completed safely.

### 14.6 Operation journal & recovery
Persist a journal (Room) for long or destructive operations: unique ID, type, source/destination references, start time, **stage**, result and a sanitized error category (no credentials, no unnecessary private content).
Handle at least: process death mid-operation; user cancel; SD card removed; permission revoked mid-transfer; read-only destination; insufficient space; name collision; provider refusing rename/delete; corrupt/unreadable source; source changing during transfer; **double-tap duplicate operation**; leftover partial destination; **database write failing after a file-system step**.
On restart, **reconcile the journal with the real source and destination state**. Never blindly retry a destructive step; offer a clear recovery action (Resume / Roll back / Discard) and preserve recoverable originals.

### 14.7 Trash semantics (document what is actually true)
- **Location:** `.pv_trash/` inside the vault root on the same volume (with its own `.nomedia`). Items are **moved** there (the original file is not copied and left behind).
- Use `DocumentsContract.moveDocument`/rename when the provider supports it. **If a provider cannot move reversibly, trash is unavailable for that item** (or uses the staged protocol in 14.5 with confirmation); never claim reversible deletion that has not been verified on that provider.
- Actions: Restore, Delete permanently, Empty trash. **Permanent delete and Empty trash require confirmation and fresh re-authentication**, and show the item count and total size first.
- Retention auto-purge acts **only on items the app itself put in trash**, and **never runs** when permission is lost or the card is absent.

### 14.8 Hidden folders & `.nomedia` rules
- A dot-prefixed folder and `.nomedia` may reduce media-scanner visibility; **neither is encryption or a guarantee**. Do not promise every gallery, file manager, backup service or system indexer will honor `.nomedia`.
- **The initial scan never creates, moves or modifies files.** "Hide from gallery" is a separate, user-confirmed step that first **checks whether a `.nomedia` already exists**, never overwrites it, and tells the user what changes.
- Explain the consequences *before* the user chooses a storage organization that changes where files are kept.

### 14.9 Scan/index quality
- Scans are incremental and cancellable; never load the entire library into memory.
- De-duplicate by stable document reference (and a carefully chosen identity strategy), **never by display name alone**.
- Handle nested and overlapping selected folders, duplicate names, unsupported formats, unreadable items and stale entries.
- Distinguish **scanned / indexed / skipped / errored / cancelled**. **A failed scan never erases a previously valid index.** No fake progress or fake "scan complete".
- Reuse a valid cached thumbnail instead of regenerating, while respecting the privacy cache settings.

---

## 15. Gallery Visibility ("make it disappear" — the realistic procedure)

- `.nomedia` is honored by Android's media scanner and most apps reading MediaStore (Google Photos' device folders, Instagram/WhatsApp/Facebook pickers, most galleries). It is **not** honored by apps that browse the file system directly or by the system file picker's folder view. **Say so in-app.**
- Files already indexed may remain visible until the index refreshes. Provide a **"Gallery Visibility Checklist"** screen:
  1. App verifies `.nomedia` exists in the folder (and reports yes/no per folder).
  2. Restart the phone (normally triggers a rescan respecting `.nomedia`).
  3. If items still show: Settings → Apps → Media Storage (and Google Photos) → clear cache.
  4. Make sure Google Photos **backup** is off for this device folder; anything already uploaded stays in the cloud until deleted there.
  5. Re-open the picker in Instagram/WhatsApp to verify.
- The app must **not** delete MediaStore rows or request all-files access to force this. Never claim success; only report "`.nomedia` present: yes/no" and what the user should check.
- Apps with their own all-files permission, plus file managers, can still see the files. This matches the user's requirement that the file manager can still reach them.

---

## 16. Settings (reachable only after auth)

- **Security & Behavior:** change PIN/password, biometrics toggle, **auto-lock (Immediately / 1 min / 2 min / 5 min / 30 min / Until app is closed)**, lock-when-screen-off, Lock now, shake-to-lock, PIN every N biometric unlocks, FLAG_SECURE, hide notification content, privacy blur, decoy PIN, intruder log, "Go straight to Vault" and everything in Section 9.9.
- **Permissions:** live status and one-tap fix for folder access, notifications, biometrics and battery optimization (Section 9.8).
- **Storage:** active mode, folder(s), rescan, cache size/clear, trash settings, FAT32/exFAT info.
- **Playback:** default seek step, gesture toggles, default speed, orientation, subtitle style, background audio, PiP.
- **Appearance:** theme (System/Light/Dark/AMOLED), accent, dynamic color, grid density, thumbnail shape, language.
- **Carrier:** edit helpline numbers, SIM Toolkit package list.
- **Privacy & About:** the honest explanation of Hidden vs Encrypted; open-source licences; version; reset app.
- **Advanced:** operation log, export/import settings (no secrets), diagnostics report (local text, user-shareable).

---

## 17. Long-Running Work

- Imports, copies, moves, scans, duplicate search run in **WorkManager** with a **foreground notification** (correct service type for the target SDK; ask for notification permission on Android 13+).
- Persist job state in Room; after process death, reconcile and offer **Resume** or **Discard** — never auto-delete.
- Show real progress (bytes and files), speed, ETA, with **Pause/Cancel/Retry failed**.
- Batch results screen: succeeded / skipped / failed with reasons.
- Respect battery: pause large jobs on low battery (< 15 %) unless the user overrides.

---

## 18. Data Model (Room)
*Additions for sources, thumbnails, playback memory and bookmarks are in Section 46.5.*

```
MediaEntity(id, uri, relativePath, displayName, mime, type[PHOTO|VIDEO|AUDIO],
            size, dateModified, dateAdded, dateTaken?, width?, height?, durationMs?,
            title?, artist?, album?, codecInfo?, isFavorite, isMissing, inTrash,
            trashedAt?, originalUri?, checksum?, lastPlayedPosMs, lastPlayedAt?, playCount)
AlbumEntity(id, name, coverMediaId?, createdAt)
AlbumMediaCrossRef(albumId, mediaId, position)
TagEntity(id, name, color) ; MediaTagCrossRef(mediaId, tagId)
JobEntity(id, type, state, payloadJson, progress, createdAt, updatedAt)
SettingsKey-values in DataStore (not Room)
```
Indexes on `type`, `dateModified`, `displayName`, `isFavorite`, `inTrash`. Use Paging 3 for large lists.

---

## 19. Performance Targets
*These are **targets**, not claims: report only measurements taken on a named device and dataset (Section 39.6).*

- Cold start to cover screen < 800 ms on mid-range device.
- Grid scroll at 60 fps with 10 000+ items (Paging + thumbnail cache + `key`s + stable lambdas).
- Memory: thumbnails sized to cell; no full-size bitmaps in grids.
- Scan throughput: report items/sec; must stay responsive during scan.
- Release build with R8/minify, baseline profile if possible.

---

## 20. Accessibility & Localisation

- TalkBack labels everywhere; focus order logical; dynamic font up to 200%; colour-independent state cues; reduced-motion support.
- Strings in resources; **English + Urdu** scaffolding; RTL-safe layout (`start/end`, mirrored icons where appropriate).
- Number/date formatting by locale.

---

## 21. Error Handling Principles
*Detailed recovery UX and the required error list are in **Section 38**.*

- Plain-language errors with a next step; never raw exception text to users (keep in diagnostics).
- Cases to design for: SD card removed, permission revoked, corrupt file, unsupported codec, full storage, name collision, cancelled job, biometric hardware unavailable, no SIM, dialer missing, FAT32 limit.
- No crash on any of the above. Add a global handler that logs locally only.

---

## 22. Delivery Reality for Google AI Studio
*Applies whether the project is new or existing; see Section 0.1 for the existing-project audit workflow.*

- If the AI Studio environment cannot compile Android, **do not claim a build or test passed.** Output the full project as individual files with exact relative paths (Gradle files, manifest, Kotlin sources, resources), phase by phase.
- Run checks only if the environment truly supports them; otherwise list them under **"Not run"**.
- Provide `README.md` with steps to build a **debug APK** in Android Studio and **sideload** it (enable "install unknown apps" for the file manager/browser used; Play Protect may warn for sideloaded apps).
- Alternative if the user can't use Android Studio: describe building via GitHub Actions workflow (provide a ready `.github/workflows/android.yml` that assembles a debug APK as an artifact). Mark as untested unless verified.

---

## 23. Testing Plan
*Automated checks, failure-path scenarios, device evidence and the Definition of Done are in **Section 39**.*

**Unit:** PinHasher (vectors, timing), lockout logic, MIME classification, path/name sanitizer, sort/filter, scan diffing, trash/restore logic, move/copy planner.
**Instrumented:** Room migrations, SAF operations against a test tree (emulator with an SD-like volume if possible), biometric fallback flow (mock), foreground job resume.
**Manual checklist (provide as `TEST_PLAN.md`):**
1. Fresh install → onboarding → PIN → folder pick (`new`) → scan.
2. `.nomedia` present; restart phone; check Google Photos, Instagram/WhatsApp/Facebook pickers, Chrome upload picker.
3. Wrong PIN ×5 lockout and persistence after force-stop.
4. Each media type opens; videos: MP4/H.264, MKV, HEVC, 4K; audio: MP3/AAC/FLAC; photos: JPEG/PNG/WebP/GIF/HEIC.
5. Rotate device mid-playback; fold/tablet; split-screen.
6. Pull SD card while playing → graceful message.
7. Move/copy/delete/restore, name collisions, Urdu filenames.
8. TalkBack pass; font 200%; dark/light/AMOLED.
9. Reset app → media untouched.
10. Verify no INTERNET permission in the built APK.

---

## 24. Acceptance Criteria (must all be true)
*Each numbered criterion (here, 31.10, 35 and Sections 42–47: items 1–68) becomes a row `PV-AC-001…068` in `REQUIREMENTS_TRACEABILITY.md` (Section 40.3), with a status from Section 0.4.*

1. Cover screen matches Section 8.1 exactly: black screen, back arrow plus bold "SIM Service" title directly below the status bar, **Jazz** (SIM "1") and **Zong** (SIM "2") rows with light-gray right chevrons in the upper-middle, and a completely empty black area below. No vault wording, no extra buttons or menus.
2. Both rows require biometric/PIN **before** any carrier or vault access; the back arrow closes the app without authentication.
3. SIM Toolkit launches only when actually installed; otherwise a truthful message appears. No fake menus.
4. **Index in place** works: the scan is read-only, and the only change on the SD card is the `.nomedia` the user explicitly confirmed (never overwriting an existing one).
5. Copy and Move modes work with progress, cancel, verification and space checks.
6. Photos, Videos and Audio sections list files with thumbnails/metadata and open in dedicated polished viewers/players.
7. Video player has: brightness, volume, seek gestures, speed, aspect modes, orientation control (portrait + landscape), lock, resume, subtitles, audio tracks, and honest error handling with an external-player fallback.
8. Audio plays in the background with notification controls; Photo viewer supports zoom/pan/rotate/slideshow/info.
9. File management supports rename, move, copy, soft-delete/restore, create folder, export, import, properties, duplicate finder, integrity check.
10. Gallery Visibility Checklist exists and reports only verified facts.
11. **Reset app** leaves SD-card media untouched and says so.
12. `FLAG_SECURE` on by default; auto-lock works; no INTERNET permission in the `privacy` flavor.
13. README includes Android Studio build and sideload instructions; `brain.md` is current.
14. The UI looks premium: consistent theme, smooth transitions, skeleton loaders, empty/error states on every screen.
15. Auto-lock offers exactly: Immediately, 1 minute, 2 minutes, 5 minutes, 30 minutes, and "Until the app is closed"; the choice persists and is changeable in Settings.
16. In "Until the app is closed" mode the user is not prompted again while the app stays open (including after backgrounding and screen-off), but **is** prompted after swiping the app from Recents, an in-app Exit, process death or reboot.
17. Timers use `elapsedRealtime`; changing the phone's clock cannot bypass the lock.
18. First launch shows the "Set up access" checklist with a rationale before each system dialog, requests only the permissions in Section 9.8, handles denial and "Don't ask again", and the Settings → Permissions screen reflects live state.
19. Sensitive actions (change PIN, reset, permanent delete, export) re-authenticate even when the session is unlocked.
20. The Section 9.9 options exist with the stated defaults, and each toggle actually changes behavior (or is omitted and listed in `brain.md` as not built, never shown as a dead switch).

---

## 25. Future Phases (not for first build, listed so the architecture leaves room)

- **Encrypted Mode:** files encrypted on the SD card (AES-GCM/streaming, keys wrapped by Android Keystore + PIN-derived key), only openable in the app; streaming decrypt for ExoPlayer via a custom `DataSource`. Needs a migration tool and a strong "lose your PIN = lose your files" warning.
- Local-only **backup/restore** of the index.
- **Online subtitle search, network URL streaming and casting** live in the optional `connected` flavor (Section 47), each with a disclosure and a separate threat review.
- Wi-Fi transfer from PC (local network only; must be opt-in and would require the INTERNET/network permission — disclose clearly).
- Widgets, Android Auto-style audio browsing, Chromecast (out of scope for privacy).
- Tablet/two-pane layouts and desktop-mode keyboard shortcuts (Space, ←/→, F, M, J/L).

---

## 26. Honesty Notes (show in-app and keep in README)

- This app **hides** media from gallery indexing; it does **not encrypt** it. Anyone with a file manager or PC card reader can see the files.
- Google Photos copies already uploaded stay in your Google account until you delete them there.
- "Supports all video formats" is not achievable; the fallback plan above is the realistic version.
- The app is not affiliated with, endorsed by, or connected to Jazz, Zong, or any carrier.

---

## 27. Content Rules for the Builder

- No copying of proprietary assets, fonts without licence, carrier logos, or third-party app screenshots.
- Keep code commented where behavior is non-obvious (SAF quirks, `.nomedia` creation).
- **`.nomedia` creation via SAF:** `createFile("application/octet-stream", ".nomedia")` — then **verify the resulting file name** is exactly `.nomedia` (some providers append extensions); if renamed, rename it or report failure honestly.

---

## 28. Phased Delivery (superseded)
The phase plan is now **one unified plan in Section 41.1**, with the exit gates from the implementation addendum. After each phase: list files created/changed, give each requirement a status from Section 0.4, list what was **not verified**, update the documents in Section 40.1, then stop for the user's build feedback.

---

## 29. `brain.md` Template (superseded)
Use the template in **Section 40.2**, updated after every phase.

---

## 30. User Info the Builder Should Ask For (once, in Phase 1)

1. Android version and phone model.
2. SD card size, free space and format (FAT32 / exFAT / adoptable).
3. Whether the user has Android Studio, or prefers the GitHub-Actions APK build.
4. Confirm: Entry flow Option A, Storage mode Index-in-place (defaults in Section 2).
5. Preferred app name and launcher disguise name.
6. Verified helpline numbers for Jazz and Zong (or leave blank).
7. Confirm the source folder names **`new`** and **`new2`**, and whether both sit in the same parent folder on the SD card (Section 44).
8. Whether the optional `connected` build (online subtitles, streaming, casting) is wanted at all (default: no, Section 47).

---
