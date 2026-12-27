# SIM Service — Private Encrypted Vault

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white)](https://developer.android.com)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-36-00A88F.svg)](https://developer.android.com)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Room DB](https://img.shields.io/badge/Room-2.7.0%20(v21)-26A69A.svg)](https://developer.android.com/training/data-storage/room)
[![Localization](https://img.shields.io/badge/i18n-EN%20%7C%20UR%20RTL%20(993%20keys)-00897B.svg)](#-bilingual-english--urdu-rtl-localization)

**SIM Service** is a 100% offline-first, privacy-focused native Android encrypted vault built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room (`v21`, 19 entities)**, **CameraX (`1.5.0`)**, **Media3 ExoPlayer (`1.5.1`)**, and **Coil (`2.7.0`)**.

It pairs subtle utility-app disguises with **chunked 64 KB AES-256-GCM internal storage (`vblob://`)**, zero-plaintext-temp streaming playback, a calm minimal **Obsidian Glass** interface with progressive-disclosure expandable detail panels, a **Private File Manager**, **Secret Wallet with RFC 6238 TOTP 2FA**, **Private Camera & PDF Studio**, **Duplicates Radar**, **Health & Security Posture Diagnostics**, **Far-Gallery protocol v1 synchronization**, **encrypted local backups (`VBK2` / `VBK3`)**, and complete **English (LTR) + Urdu (RTL)** parity.

> **Preview Notice:** The 10 screen images below are illustrative UI previews reflecting the design, layout, and flows of the app's Jetpack Compose screens. The 5 artwork previews in the [Minimal Artwork System](#-bundled-minimal-artwork-system) section are the actual bundled raster assets shipped inside `app/src/main/res/drawable/`.

---

## Table of Contents

- [Screenshot Gallery](#-screenshot-gallery)
- [Bundled Minimal Artwork System](#-bundled-minimal-artwork-system)
- [Key Highlights](#-key-highlights)
- [Detailed Feature Guide](#-detailed-feature-guide)
  - [1. Disguise Covers & Camouflage Aliases](#1-disguise-covers--camouflage-aliases)
  - [2. Authentication, Decoy Isolation & Privacy Shield](#2-authentication-decoy-isolation--privacy-shield)
  - [3. Dual Storage Model (`vblob://` & SAF)](#3-dual-storage-model-vblob--saf)
  - [4. Calm Home Dashboard & Universal Quick Add](#4-calm-home-dashboard--universal-quick-add)
  - [5. Expandable Rich Details & Insight Engines](#5-expandable-rich-details--insight-engines)
  - [6. Media Suites & Built-In Viewers / Editors](#6-media-suites--built-in-viewers--editors)
  - [7. Private File Manager & Far-Gallery Sync](#7-private-file-manager--far-gallery-sync)
  - [8. Secret Wallet, Personal Hub & Private Browser](#8-secret-wallet-personal-hub--private-browser)
  - [9. Settings, Simple vs. Advanced Mode & Backups](#9-settings-simple-vs-advanced-mode--backups)
- [Bilingual English & Urdu RTL Localization](#-bilingual-english--urdu-rtl-localization)
- [Architecture Overview](#-architecture-overview)
- [Room Database Schema (v21)](#-room-database-schema-v21)
- [Tech Stack & Versions](#-tech-stack--versions)
- [Permissions & Privacy Posture](#-permissions--privacy-posture)
- [Build, Test & Quality Verification](#-build-test--quality-verification)
- [Project Snapshot & Modularity](#-project-snapshot--modularity)
- [Troubleshooting & Notes](#-troubleshooting--notes)

---

## 📸 Screenshot Gallery

### Entry, Camouflage & Unlock Flow

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/01_sim_cover.jpg" alt="SIM Service disguise cover screen" width="220" /><br />
      <strong>1. Disguise Cover</strong><br />
      <sub>Carrier diagnostics cover (Jazz/Zong rows, helpline, USSD & network tiles)</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/02_pin_unlock.jpg" alt="PIN unlock screen with 4/6/8-digit selector" width="220" /><br />
      <strong>2. Master PIN Unlock</strong><br />
      <sub>4 / 6 / 8-digit setup selector, translucent shield emblem & biometric prompt</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/03_home_dashboard.jpg" alt="Calm Home dashboard with merged Vault Storage card" width="220" /><br />
      <strong>3. Calm Home Dashboard</strong><br />
      <sub>Merged storage donut, expandable details, 2×2 categories & floating Quick Add FAB</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/04_quick_add_sheet.jpg" alt="Universal Quick Add bottom sheet" width="220" /><br />
      <strong>4. Universal Quick Add</strong><br />
      <sub>One-tap import, camera, PDF scan, note, personal record & quick utility pills</sub>
    </td>
  </tr>
</table>

### Inspection, Organization & Cleanup

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/05_media_details.jpg" alt="Photo viewer with Media Details bottom sheet" width="235" /><br />
      <strong>5. Media Details &amp; EXIF Privacy</strong><br />
      <sub>AES-256, MP, aspect ratio pills, orientation, copyable SHA-256 fingerprint &amp; GPS scrubber</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/06_albums_insights.jpg" alt="Albums grid with expandable Album Insights panel" width="235" /><br />
      <strong>6. Albums &amp; Insights</strong><br />
      <sub>PIN-locked albums with mix bar, sealed %, linked item count &amp; date span</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/07_duplicates_radar.jpg" alt="Duplicates finder with savings bar and copy details" width="235" /><br />
      <strong>7. Duplicates Radar</strong><br />
      <sub>Kept vs. reclaimable bar, Oldest/Newest quick select &amp; expandable copy comparison</sub>
    </td>
  </tr>
</table>

### Security Posture, Secret Wallet & Preferences

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/08_diagnostics_posture.jpg" alt="Diagnostics screen with Security Posture gauge" width="235" /><br />
      <strong>8. Diagnostics &amp; Posture</strong><br />
      <sub>Health core ring, expandable Security Posture checklist &amp; storage breakdown</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/09_secret_wallet.jpg" alt="Secret Wallet with TOTP 2FA codes" width="235" /><br />
      <strong>9. Secret Wallet &amp; 2FA</strong><br />
      <sub>Logins, masked cards, IDs, API tokens, RFC 6238 TOTP generator &amp; password tool</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/10_settings_hub.jpg" alt="Settings Hub with Simple vs Advanced mode toggle" width="235" /><br />
      <strong>10. Settings &amp; Simple Mode</strong><br />
      <sub>Simple / Advanced toggle, Resume Last Open Tab &amp; bilingual EN/UR hub</sub>
    </td>
  </tr>
</table>

---

## 🎨 Bundled Minimal Artwork System

Secondary screens share a cohesive **Quiet Obsidian Glass** artwork library loaded asynchronously via Coil (`ImageRequest` with `Precision.INEXACT`, `LocalReduceMotion`-aware crossfades, and `LocalInspectionMode` preview fallbacks) so scrolling and cold starts remain smooth:

<table>
  <tr>
    <td align="center" width="20%">
      <img src="docs/artwork/albums_minimal.jpg" alt="Minimal albums glass artwork" width="140" /><br />
      <sub><strong>Albums</strong><br />Empty albums &amp; preview</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/artwork/audio_minimal.jpg" alt="Minimal audio wave artwork" width="140" /><br />
      <sub><strong>Audio</strong><br />Empty audio &amp; player core</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/artwork/notes_minimal.jpg" alt="Minimal notes sheet artwork" width="140" /><br />
      <sub><strong>Notes &amp; Hub</strong><br />Notes, cover &amp; Personal Hub</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/artwork/security_core_minimal.jpg" alt="Minimal security shield prism artwork" width="140" /><br />
      <sub><strong>Security Core</strong><br />Diagnostics, logs &amp; shield</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/artwork/storage_radar_minimal.jpg" alt="Minimal storage radar artwork" width="140" /><br />
      <sub><strong>Storage Radar</strong><br />Duplicates, Trash &amp; Files</sub>
    </td>
  </tr>
</table>

---

## ✨ Key Highlights

- **Calm by Default, Deep on Demand**: Primary screens show concise headlines, inline pills, and generous breathing room; rich analytics and forensic metadata open smoothly inside `AnimatedVisibility` expandable sections (`≤ 220 ms`, honoring `LocalReduceMotion`) or dedicated bottom sheets.
- **Zero-Migration Pure Insight Layer**: Storage category shares, average item size, megapixels, aspect ratios, orientation labels, SHA-256 fingerprint previews, album mix spans, duplicate reclaimable ratios, and Security Posture scores are derived directly from existing Room fields—zero database migrations required.
- **Decoy-Safe Isolation**: Unlocking with the separate **Decoy PIN** isolates active media, albums, wallet entries, browser bookmarks, Far-Gallery connections, Security Posture checks, and `Resume Last Open Tab` (always resets to Home in decoy sessions).
- **One-Tap Undo Everywhere**: Deleting single or batch items to Recycle Bin, toggling favorites, and resetting active filters surface tactile snackbar popups with `48.dp` minimum touch-target **Undo** actions.
- **Strict Craft & Modularity**: **417** main Kotlin files and **74** test files—every single main source file is kept strictly **under 500 lines**.
- **Full Accessibility & Adaptive Layout**: Minimum `48.dp × 48.dp` interactive targets across buttons, chips, and steppers; `NavigationBar` on compact phones switching cleanly to `NavigationRail` on tablets/foldables; dynamic Dark/Light/Scheduled/Wallpaper themes plus custom accent hue support.

---

## 🔍 Detailed Feature Guide

### 1. Disguise Covers & Camouflage Aliases
Five selectable launcher disguises dynamically switch both the initial cover UI and enabled `<activity-alias>` entries without ever disabling `.MainActivity`:

| Alias Name | Disguise Theme | Unlock Trigger |
| :--- | :--- | :--- |
| `.AliasSimService` | Carrier diagnostics cover (Jazz / Zong rows, helpline `ACTION_DIAL`, STK check) | Configured PIN trigger |
| `.AliasCalculator` | Working basic & scientific calculator | Secret `=` PIN trigger |
| `.AliasNotes` | Realistic local notes utility cover | Long-press trigger |
| `.AliasWeather` | Local city weather dashboard cover | Long-press trigger |
| `.AliasClock` | Alarm / timer / stopwatch utility cover | 4-tap trigger |

### 2. Authentication, Decoy Isolation & Privacy Shield
- **Master PIN & Decoy PIN**: Derived using **PBKDF2-HMAC-SHA256**, with selectable **4 / 6 / 8-digit** length during setup.
- **Biometric Unlock**: Android `BiometricPrompt` with Class-3 `CryptoObject` (fingerprint / face), optional shuffled keypad, and monotonic `SystemClock.elapsedRealtime()` exponential lockout timers.
- **Privacy Shield Controls**:
  - `FLAG_SECURE` screenshot/screen-recording blocking
  - Recents privacy curtain overlay
  - Quick Settings lock tile (`VaultLockTileService`)
  - Flip-to-lock, shake-to-lock, screen-off lock, and configurable auto-lock timer (`Now`, `15s`, `1m`, `5m`, `On Exit`)
  - Optional inactivity auto-wipe & opt-in front-camera intruder capture logs

### 3. Dual Storage Model (`vblob://` & SAF)
- **Internal Encrypted Vault (`vblob://`) — Default**:
  - Stores media, PDFs, ZIP archives, documents, notes, and voice recordings as chunked **64 KB AES-256-GCM** encrypted frames backed by `AndroidKeyStore` (`MasterVaultCipher`).
  - Media3 (`VaultMediaDataSource`) and Coil (`VaultBlobCoilFetcher`) stream decrypted byte ranges **directly in memory**—zero temporary plaintext files written to flash storage.
  - Thumbnail caches (`cacheDir/vault_thumbs/*.vthumb`) are individually AES-256-GCM encrypted.
- **SAF Linked Folder Mode (Optional)**:
  - Indexes user-selected external folders via Storage Access Framework (`DocumentFile` / `.nomedia`) using a copy-verify-delete protocol logged inside Room `operation_journal`.

### 4. Calm Home Dashboard & Universal Quick Add
- **Single Merged Vault Storage Card**: Replaces stacked storage cards with one compact card displaying an animated donut ring, total item count pill, remaining device free space, category counts, two `48.dp` action pills (**Health Check**, **Duplicates**), and an expandable **Storage Details** panel.
- **Conditional Status Strip**: Security status alerts appear on Home **only** when attention is actually needed (Decoy session active, unseen intruder captures, or overdue encrypted backup).
- **Collapsible Secondary Sections**: First-run checklist, pinned albums, recently added carousel, recent activity feed, Far-Gallery card, and coach tips tuck neatly inside a **More on Home** toggle—and folder/recent derivations only compute when expanded for faster unlock and smoother scrolling.
- **Universal Quick Add (`+`) FAB**: Available across primary vault tabs (including **Files**), opening a sleek modal sheet with 5 core daily actions (**Import Photos & Files**, **Private Camera**, **Scan to PDF**, **Quick Note**, **Add Personal Record**) plus secondary pills (**Voice Note**, **New Album**, **Private Web**). Decoy sessions hide sensitive actions automatically.
- **Clean Top-Bar Alert Indicator**: The **Privacy Tools** grid button shows a subtle `8.dp` alert dot only when security/backup attention is needed, keeping Recycle Bin counts inside the drawer where they belong.

### 5. Expandable Rich Details & Insight Engines
Built on shared minimal UI primitives (`CategoryMixBar`, `InlineMetaChip`, `ExpandableDetailSection`) and pure Kotlin calculators:

| Screen | Collapsed View | Expanded / Sheet Detail |
| :--- | :--- | :--- |
| **Home Storage Card** | Donut chart, item badge, free space, Health & Duplicates pills | Proportional category mix bar, per-type bytes & `%`, average item size, share of device storage |
| **Media Details Sheet** | Inline pills (`AES-256`, `MP`, `4:3`, size) & clean metadata rows | Orientation (Landscape/Portrait/Square), origin directory, album membership, tap-to-copy **SHA-256** fingerprint with haptic tick, async EXIF GPS privacy card & one-tap stripper |
| **Album Preview Pane** | Album title, item count, PIN/Lock/Open Grid controls | Media-type mix bar, `% sealed` encryption share, linked vs. direct count, photo/video/audio/doc breakdown & oldest-to-newest date span |
| **Duplicates Radar** | Duplicate sets count, reclaimable bytes, `Clean All` button | Proportional kept vs. reclaimable savings bar, savings `%`, `Oldest` / `Newest` quick pickers, and expandable per-copy specs (resolution, MP, encryption, origin) |
| **Diagnostics Screen** | Unified minimal shield core hero & `VaultHealthGaugeRing` | **Security Posture** card (`0–100%` score, mix bar, expandable pass/info/warn checklist covering PIN length, auto-lock, backup freshness, Safe Mode, integrity & open errors) + quick jump links |
| **Recycle Bin** | Item count, recoverable bytes, Restore All / Empty Bin | Per-item countdown progress bar toward auto-purge, unified minimal empty-state art & full EN/UR localization |

### 6. Media Suites & Built-In Viewers / Editors
- **Photo Viewer & Studio**: `HorizontalPager`, pinch & double-tap zoom, slideshow mode, crop/rotate/tune, blur/pixelate/mosaic redaction markup, encrypted save-as-copy or replace, and EXIF/GPS inspection & stripping.
- **Video Player**: Media3 ExoPlayer hardware decoding, gesture brightness/volume/scrub HUD, audio & subtitle track selectors, chapter/timestamp bookmarks, clip trimming, playback memory resume, and Picture-in-Picture (PiP).
- **Audio Player & Voice Recorder**: Concentric minimal vinyl centerpiece, live waveform visualizer, 5-band equalizer, persistent mini-player across tabs, queue management, and headphone-disconnect auto-pause.
- **PDF Viewer & Studio**: `PdfRenderer`-backed viewer with page memory, per-page bookmarks & notes, signature/text stamps, merge & split studio panes, and direct camera scan-to-PDF workflow.
- **Private Camera & Document Scanner**: CameraX capture directly into encrypted storage, multi-page scan enhancement into PDF, and `otpauth://` QR code scanner for Secret Wallet 2FA setup.

### 7. Private File Manager & Far-Gallery Sync
- **Virtual Directory Tree (`vault_directories`)**: Nested folders, breadcrumb bar, back/forward history, pinned/favorite folders, hidden-folder masking, multi-select batch transfer engine (overwrite/skip/rename conflict resolution, cancelable progress), and category shortcuts (`Docs`, `Images`, `Videos`, `Audio`, `Archives`, `APKs`, `Large Files`, `Recently Deleted`, `Far-Gallery`).
- **Built-In Inspectors & Editors**: Traversal-safe ZIP browser/extractor/creator (ZIP-slip protected), encrypted text/code editor (`TXT`, `MD`, `JSON`, `CSV`, `XML`, `LOG`), APK metadata inspector, and safe `EphemeralShareBridge` Open-With handoff.
- **Far-Gallery Integration**: Offline sync via **Protocol v1** (`FarGalleryIntegrationContract`), **SAF Folder Sync** (persistent `OpenDocumentTree` + `JobScheduler`), and **Android Share Import** (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`) with RAM-only JPEG EXIF sanitization and SHA-256 deduplication.

### 8. Secret Wallet, Personal Hub & Private Browser
- **Secret Wallet**: AES-256-GCM sealed logins, bank cards, IDs, and API tokens; built-in **RFC 6238 TOTP 2FA** code generator with countdown ring; strong password generator; auto-clearing clipboard.
- **Personal Hub**: Private journal entries, ID cards with expiry summaries, and private contacts (automatically hidden inside Decoy mode).
- **Private Browser**: In-memory incognito `WebView` with HTTPS-only upgrades, tracker/ad-blocker shield counters, optional tab preservation or wipe-on-lock, encrypted bookmark vault, and direct encrypted download straight into `vblob://`.

### 9. Settings, Simple vs. Advanced Mode & Backups
- **12-Category Unified Settings Hub**: Security, Gallery, File Manager, Far-Gallery Integration, Storage, Backup, Appearance, Playback, Browser, Privacy, Language, and About.
- **Simple vs. Advanced View Mode**: Toggle between a streamlined everyday view (`Security`, `Backup`, `Appearance`, `Language`, `About`) and the full power-user surface with search across all controls.
- **Resume Last Open Tab**: Optional toggle that restores your last primary tab after unlock (always defaults to Home in Decoy sessions).
- **Encrypted Backups (`VBK2` & `VBK3 .vaultpack`)**: Exports and restores media metadata, settings, playback memory, Secret Wallet entries, browser bookmarks, virtual directory trees, album cross-references, sanitized Far-Gallery sync metadata, and PDF notes/bookmarks—with passphrase verification and non-destructive `BackupDryRunVerifier`.

---

## 🌐 Bilingual English & Urdu RTL Localization

- **993 / 993** paired string resources in `app/src/main/res/values/strings.xml` and `app/src/main/res/values-ur/strings.xml`.
- **0** missing keys, **0** duplicate keys, and **0** format-specifier mismatches verified via automated XML audit.
- Live runtime switching between **English (LTR)** and **Urdu (full RTL mirroring)** without losing vault unlock state.

---

## 🏗 Architecture Overview

```text
┌──────────────────────────────────────────────────────────────────────┐
│                         Entry & Disguise Layer                       │
│  5 Launcher <activity-alias> Entries  ──►  Cover UI  ──►  PIN / Bio  │
└──────────────────────────────────┬───────────────────────────────────┘
                                   │ (Main Session or Isolated Decoy)
                                   ▼
┌──────────────────────────────────────────────────────────────────────┐
│                     Security & Encryption Layer                      │
│  AndroidKeyStore · MasterVaultCipher (64 KB AES-256-GCM vblob://)    │
│  PBKDF2 PIN Manager · FLAG_SECURE · Privacy Curtain · Auto-Lock      │
└──────────────────┬───────────────────────────────┬───────────────────┘
                   │                               │
                   ▼                               ▼
┌──────────────────────────────────┐ ┌─────────────────────────────────┐
│    Local Persistence (Room v21)  │ │   Pure Insight & Domain Layer   │
│  19 Entities · FTS Search Index  │ │  StorageInsights · AlbumInsights│
│  Operation Journal · Error Log   │ │  MediaDetailFormatter · Posture │
│  Encrypted Backups (VBK2 / VBK3) │ │  DuplicateInsights · ExifStrip  │
└──────────────────┬───────────────┘ └───────────────┬─────────────────┘
                   │                                 │
                   └────────────────┬────────────────┘
                                    ▼
┌──────────────────────────────────────────────────────────────────────┐
│                 Jetpack Compose Material 3 UI Layer                  │
│  MVVM ViewModels + StateFlow · Adaptive Phone NavBar / Tablet Rail   │
│  Obsidian Glass Theme (Dark/Light/Scheduled/Dynamic Hue) · EN/UR RTL │
│  Async Coil Artwork (INEXACT + Crossfade) · Expandable Detail Panels │
└──────────────────────────────────────────────────────────────────────┘
```

---

## 🗄 Room Database Schema (v21)

`VaultDatabase` (`sim_vault_database.db`, `exportSchema = true`) maintains **19 entities** with indexed lookup columns (`durationMs`, `mediaType`, `isTrash`, `folderName`, `sourceId`, `directoryId`, `lastViewedAt`, `contentSha256`, unique `uriString`):

| Domain | Entities |
| :--- | :--- |
| **Core Vault & Search** | `VaultMediaItem`, `VaultMediaFts`, `VaultAlbumEntity`, `VaultMediaAlbumCrossRef`, `VaultDirectoryEntity` |
| **Media & Playback** | `PlaybackMemoryEntity`, `MediaBookmarkEntity`, `SavedFilterViewEntity` |
| **Security & Auditing** | `IntruderEventEntity`, `SecurityAuditEventEntity`, `ErrorLogEntity`, `OperationJournalEntity`, `TransferHistoryEntity` |
| **Private Data Suites** | `SecretWalletEntry`, `PersonalRecordEntity`, `BrowserBookmarkEntity` |
| **Sync & Sources** | `SourceEntity`, `FarGalleryConnectionEntity`, `FarGallerySyncItemEntity` |

---

## 🧰 Tech Stack & Versions

| Component | Library / Tool | Version |
| :--- | :--- | :--- |
| **Language & Build** | Kotlin / Android Gradle Plugin / KSP | `2.2.10` / `9.1.1` / `2.3.6` |
| **SDK Range** | `minSdk` / `compileSdk` / `targetSdk` | `26` (Android 8.0) / `36.1` / `36` |
| **UI Framework** | Jetpack Compose BOM (Material 3, Extended Icons) | `2024.09.00` |
| **Navigation & Lifecycle** | Navigation Compose / Lifecycle Runtime Compose | `2.8.9` / `2.8.7` |
| **Persistence** | Room (`runtime`, `ktx`, `compiler`) / DocumentFile | `2.7.0` / `1.0.1` |
| **Media & Imaging** | Media3 (`exoplayer`, `ui`, `session`) / Coil Compose | `1.5.1` / `2.7.0` |
| **Camera & Biometrics** | CameraX (`core`, `camera2`, `lifecycle`, `view`) / Biometric | `1.5.0` / `1.1.0` |
| **Testing** | JUnit 4 / Robolectric / Coroutines Test | `4.13.2` / `4.16.1` / `1.10.2` |

---

## 🔒 Permissions & Privacy Posture

Declared in `app/src/main/AndroidManifest.xml` with `android:allowBackup="false"`, **no `READ_PHONE_STATE`**, **no `MANAGE_EXTERNAL_STORAGE`**, and **no broad `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` storage permissions**:

| Permission | Scope | Runtime Prompt? |
| :--- | :--- | :--- |
| `INTERNET` | Strictly for user-initiated Private Browser `WebView` sessions | No |
| `USE_BIOMETRIC` | Fingerprint / face unlock via Android `BiometricPrompt` | No |
| `WAKE_LOCK` | Keep CPU/screen awake during video or audio playback | No |
| `VIBRATE` | Subtle tactile haptic feedback on controls and toggles | No |
| `POST_NOTIFICATIONS` | Optional local encrypted backup reminder notifications | Yes (Android 13+) |
| `CAMERA` | Optional Private Camera, PDF Scanner, QR scan & intruder capture | Yes (opt-in) |
| `RECORD_AUDIO` | Optional encrypted voice note recorder | Yes (opt-in) |

All user media selection relies on the zero-permission Android Photo Picker / Storage Access Framework.

---

## 🛠 Build, Test & Quality Verification

```bash
# Run JVM & Robolectric unit tests
./gradlew :app:testDebugUnitTest

# Run specific test suites (e.g., insight calculators & ease-of-use helpers)
./gradlew :app:testDebugUnitTest \
  --tests "com.example.VaultInsightsAndDetailsTest" \
  --tests "com.example.PostUnlockEaseOfUseTest"

# Assemble debug APK
./gradlew assembleDebug

# Verify English / Urdu string parity and format specifiers
python3 -c '
import xml.etree.ElementTree as ET, re
def parse(p):
    root = ET.parse(p).getroot()
    return {e.attrib["name"]: "".join(e.itertext()) for e in root.findall("string")}
en, ur = parse("app/src/main/res/values/strings.xml"), parse("app/src/main/res/values-ur/strings.xml")
fmt = lambda s: sorted(re.findall(r"%[0-9]+\$[sd]|%%|%[sd]", s))
print("EN:", len(en), "UR:", len(ur), "Missing UR:", sorted(set(en)-set(ur)), "Format mismatches:", sorted(k for k in set(en)&set(ur) if fmt(en[k]) != fmt(ur[k])))
'
```

> **Environment Note:** No instrumented emulator (`androidTest/`) tests are used. All automated UI logic, security isolation, backup verification, localization, and insight calculator checks run fast on the local JVM via **Robolectric 4.16.1** (`@Config(sdk = [36])`).

---

## 📊 Project Snapshot & Modularity

- **Application ID**: `com.aistudio.simvault.pzxyvw` (namespace: `com.example`)
- **Main Kotlin Source Files**: **417** (every single file strictly `< 500` lines)
- **Test Kotlin Source Files**: **74** (Robolectric + JVM unit suites)
- **Database Version**: Room `v21` (19 entities, FTS index, schema exported)
- **Localized String Keys**: **993** English + **993** Urdu RTL (`0` gaps, `0` mismatches)
- **Documentation Assets**: `docs/screenshots/` (10 UI previews) & `docs/artwork/` (5 bundled minimal illustrations)

---

## ❓ Troubleshooting & Notes

- **APK Size & Docs Assets**: Documentation previews live under `docs/screenshots/` and `docs/artwork/`—outside `app/src/main/res/`—so they never add bytes to compiled APKs or AABs.
- **Database Recovery**: If integrity issues ever arise, open **Diagnostics → Database Integrity & Backups** to run `PRAGMA integrity_check` or restore a verified rolling backup.
- **Backup Best Practice**: Export encrypted `VBK3 .vaultpack` archives periodically and store your passphrase safely offline; the app has no cloud account recovery by design.
- **Disguise Alias Switching**: Switching launcher icons changes which `<activity-alias>` is enabled—some launchers take a few seconds to refresh the home-screen shortcut.
