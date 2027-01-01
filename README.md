<p align="center">
  <img src="docs/branding/hero_banner.jpg" alt="SIM Service — Private Encrypted Vault Banner" width="100%" />
</p>

<h1 align="center">SIM Service — Private Encrypted Vault</h1>

<p align="center">
  <strong>A 100% offline-first, disguised native Android vault built with Kotlin, Jetpack Compose (Material 3), and AES-256-GCM encryption.</strong>
</p>

<p align="center">
  <a href="https://developer.android.com"><img src="https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026%2B)-3DDC84?logo=android&logoColor=white" alt="Platform: Android 8.0+" /></a>
  <a href="https://developer.android.com"><img src="https://img.shields.io/badge/Target%20SDK-36-00A88F.svg" alt="Target SDK: 36" /></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.2.10" /></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose Material 3" /></a>
  <a href="https://developer.android.com/training/data-storage/room"><img src="https://img.shields.io/badge/Room-2.7.0%20(v21)-26A69A.svg" alt="Room 2.7.0 v21" /></a>
  <a href="#-build-test--quality-verification"><img src="https://img.shields.io/badge/Tests-354%20Passing%20(80%20Suites)-00A88F.svg" alt="354 Tests Passing" /></a>
  <a href="#-bilingual-english--urdu-rtl-localization"><img src="https://img.shields.io/badge/i18n-EN%20%7C%20UR%20RTL%20(2%2C417%20keys)-00897B.svg" alt="EN and Urdu RTL Localization" /></a>
  <a href="use%20this%20app/app-debug.apk"><img src="https://img.shields.io/badge/APK-Debug%20Build%20Included-1E293B?logo=android&logoColor=00A88F" alt="Debug APK Included" /></a>
</p>

<p align="center">
  <a href="#-screenshot-gallery">Screenshots</a> •
  <a href="#-whats-new">What's New</a> •
  <a href="#-detailed-feature-guide">Features</a> •
  <a href="#-architecture-overview">Architecture</a> •
  <a href="#-install-pre-built-apk">Install APK</a> •
  <a href="#-build-test--quality-verification">Build &amp; Test</a> •
  <a href="#-contributing">Contributing</a>
</p>

---

**SIM Service** keeps sensitive photos, videos, audio memos, PDFs, notes, documents, bookmarks, and credentials completely offline inside **chunked 64 KB AES-256-GCM encrypted storage (`vblob://`)**. It pairs 5 subtle utility-app disguises with a calm **Obsidian Glass** Material 3 interface, an isolated **Decoy Vault** with an optional lived-in starter pack, a deep **Customization Studio**, **Smart Collections & Saved Search Filters**, **Photo Markup with 1-tap Redaction Masks**, an **upgraded offline Voice Memo Recorder**, a **Secret Wallet with RFC 6238 TOTP 2FA**, **Backup Health verification (`VBK2` / `VBK3`)**, and complete **English (LTR) + Urdu (RTL)** parity.

> **Screenshot & Preview Transparency Notice**
> This cloud build environment does not have an attached Android device, emulator, or `adb` connection, and the app enables `FLAG_SECURE` by default to prevent OS screen captures of private vault contents. Therefore:
> - The **13 vertical screen visuals** in [`docs/screenshots/`](docs/screenshots/) are high-fidelity illustrative UI previews matching the design, layout, and flows of the real Jetpack Compose screens (not raw ADB captures).
> - The **5 artwork thumbnails** in [`docs/artwork/`](docs/artwork/) are the actual minimal raster illustrations bundled inside the app.
> - To capture and replace them with live screenshots from your own Android device, follow the short steps in [Capturing Real Device Screenshots](#capturing-real-device-screenshots).

---

## Table of Contents

- [Screenshot Gallery](#-screenshot-gallery)
- [Bundled Minimal Artwork System](#-bundled-minimal-artwork-system)
- [What's New](#-whats-new)
- [Key Highlights](#-key-highlights)
- [Detailed Feature Guide](#-detailed-feature-guide)
  - [1. Disguise Covers & Camouflage Aliases](#1-disguise-covers--camouflage-aliases)
  - [2. Authentication, Decoy Vault & Privacy Shield](#2-authentication-decoy-vault--privacy-shield)
  - [3. Dual Storage Model (`vblob://` & SAF)](#3-dual-storage-model-vblob--saf)
  - [4. Calm Home Focus Mode & Universal Quick Add](#4-calm-home-focus-mode--universal-quick-add)
  - [5. Smart Collections, Saved Filters & Insight Engines](#5-smart-collections-saved-filters--insight-engines)
  - [6. Media Suites, Photo Redaction & Voice Memo Recorder](#6-media-suites-photo-redaction--voice-memo-recorder)
  - [7. Notes Checklists, Templates & Pin-to-Top](#7-notes-checklists-templates--pin-to-top)
  - [8. Private File Manager & Far-Gallery Sync](#8-private-file-manager--far-gallery-sync)
  - [9. Secret Wallet, Personal Hub & Private Browser](#9-secret-wallet-personal-hub--private-browser)
  - [10. Customization Studio, Settings & Backup Health](#10-customization-studio-settings--backup-health)
- [Install Pre-Built APK](#-install-pre-built-apk)
- [Bilingual English & Urdu RTL Localization](#-bilingual-english--urdu-rtl-localization)
- [Architecture Overview](#-architecture-overview)
- [Room Database Schema (v21)](#-room-database-schema-v21)
- [Tech Stack & Versions](#-tech-stack--versions)
- [Permissions & Privacy Posture](#-permissions--privacy-posture)
- [Build, Test & Quality Verification](#-build-test--quality-verification)
- [Project Snapshot & Modularity](#-project-snapshot--modularity)
- [Contributing](#-contributing)
- [Troubleshooting & Security Notes](#-troubleshooting--security-notes)

---

## 📸 Screenshot Gallery

### Entry, Camouflage & Unlock Flow

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/01_sim_cover.jpg" alt="SIM Service disguise cover screen" width="220" /><br />
      <strong>1. Disguise Cover</strong><br />
      <sub>Carrier diagnostics cover with Jazz/Zong rows, helpline, USSD &amp; network tiles</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/02_pin_unlock.jpg" alt="PIN unlock screen with 4/6/8-digit selector" width="220" /><br />
      <strong>2. Master PIN Unlock</strong><br />
      <sub>4 / 6 / 8-digit setup selector, translucent shield emblem &amp; biometric prompt</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/03_home_dashboard.jpg" alt="Calm Home dashboard with merged Vault Storage card" width="220" /><br />
      <strong>3. Calm Home Dashboard</strong><br />
      <sub>Merged storage donut, Calm/Full focus toggle, 2×2 categories &amp; Quick Add FAB</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/04_quick_add_sheet.jpg" alt="Universal Quick Add bottom sheet" width="220" /><br />
      <strong>4. Universal Quick Add</strong><br />
      <sub>One-tap import, camera, PDF scan, note, voice memo, personal record &amp; quick pills</sub>
    </td>
  </tr>
</table>

### Inspection, Organization & Cleanup

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/05_media_details.jpg" alt="Photo viewer with Media Details bottom sheet" width="235" /><br />
      <strong>5. Media Details &amp; EXIF Privacy</strong><br />
      <sub>AES-256, MP, aspect ratio pills, copyable SHA-256 fingerprint &amp; GPS scrubber</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/06_albums_insights.jpg" alt="Albums grid with expandable Album Insights panel" width="235" /><br />
      <strong>6. Albums &amp; Insights</strong><br />
      <sub>PIN-locked albums with mix bar, sealed %, linked count &amp; date span</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/07_duplicates_radar.jpg" alt="Duplicates finder with savings bar and copy details" width="235" /><br />
      <strong>7. Duplicates Radar</strong><br />
      <sub>Kept vs. reclaimable bar, Oldest/Newest quick select &amp; copy comparison</sub>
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
      <sub>Logins, masked cards, IDs, API tokens, RFC 6238 TOTP &amp; password generator</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/10_settings_hub.jpg" alt="Settings Hub with Simple vs Advanced mode toggle" width="235" /><br />
      <strong>10. Settings &amp; Simple Mode</strong><br />
      <sub>Simple / Advanced toggle, Resume Last Open Tab &amp; bilingual EN/UR hub</sub>
    </td>
  </tr>
</table>

### Studio, Redaction & Voice Productivity

<table>
  <tr>
    <td align="center" width="33%">
      <img src="docs/screenshots/11_customization_studio.jpg" alt="Customization Studio with accent hex, Calm Home toggle, tab and disguise previews" width="235" /><br />
      <strong>11. Customization Studio</strong><br />
      <sub>Accent hex studio, Calm/Full Home mode, live tab &amp; disguise visual previews</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/12_photo_redaction_studio.jpg" alt="Photo Markup studio with 1-tap Header, Footer, ID Strip, and Face redaction masks" width="235" /><br />
      <strong>12. Photo Markup &amp; Redaction</strong><br />
      <sub>1-tap Header, Footer, ID Strip &amp; Face masks with blur, mosaic, crop &amp; undo</sub>
    </td>
    <td align="center" width="33%">
      <img src="docs/screenshots/13_voice_memo_notes.jpg" alt="Voice Memo Recorder with 32-bar waveform and pinned checklist notes" width="235" /><br />
      <strong>13. Voice Memos &amp; Checklists</strong><br />
      <sub>32-bar live waveform, quality presets, tags, inline preview &amp; pinned note lists</sub>
    </td>
  </tr>
</table>

> **Other Implemented Screens Covered in Text Below:** Global Search with Smart Collections & Saved Filters, Backup Health Card with one-tap Restore Check & Export Backup button, Private File Manager, Private Browser, Personal Hub, and PDF Merge/Split Studio.

---

## 🎨 Bundled Minimal Artwork System

Secondary screens share a cohesive **Quiet Obsidian Glass** illustration set loaded asynchronously with Coil (`Precision.INEXACT`, `LocalReduceMotion`-aware crossfades, and `LocalInspectionMode` preview fallbacks) for smooth scrolling and quick cold starts:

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

## 🆕 What's New

Recent updates delivered across Waves 1–4 focus on everyday speed, visual polish, privacy believability, and trustworthy backups:

- **Customization Studio**: Live color/hex accent studio, custom bottom-tab labels/icons/badges, per-screen layout pickers, drag/reorder Home sections, pinned Settings cards, disguise skins, top-bar double-tap gestures, preset renaming, an in-place Customize sheet, and separate Decoy themes excluded from exported presets.
- **Calm Home Focus Mode**: One-tap `Calm` / `Full` pill keeps Home minimal by tucking secondary strips and the Continue Watching carousel into the expandable **More** drawer.
- **Lived-In Decoy Starter Pack**: Optional offline starter pack (toggleable strictly from the real vault) seeds 5 sealed notes and 2 synthetic Canvas receipt PNGs using isolated negative IDs (`-9001L..-9102L`) so a decoy session looks naturally used.
- **1-Tap Quick Redaction Masks**: Photo Markup adds instant **Header Mask**, **Footer Mask**, **ID Strip**, and **Center Face** redaction presets with full undo history and EN/UR localized status feedback.
- **Live Settings Visual Previews**: Mini interactive previews directly inside Tabs, Screen Layouts, and Disguise Skins Settings cards.
- **Smart Collections & Saved Search Filters**: Real/decoy-isolated saved filter chips (up to 12 per vault) with live collection counts, instant save confirmation banners, and one-tap reuse in Global Search.
- **Notes Checklists, Templates & Pin-to-Top**: 5 ready-made note templates, automatic checklist progress badges (`done/total`), pinned-first sorting, localized word counts, and inline `48.dp` Pin/Unpin toggles on note rows.
- **Upgraded Offline Voice Memo Recorder**: Quality presets, live 32-bar audio waveform `Canvas` meter, quick title tags, and stop-to-preview inline playback via `MediaPlayer`—saving straight into encrypted storage.
- **One-Tap Backup Health Card**: Evaluates backup freshness, encryption readiness, and restore verification right inside Settings—with a one-tap **Export backup** button whenever no backup exists yet.
- **Transient Messaging & RTL Polish**: Replaced legacy platform toasts with consistent in-app transient banners (`LocalTransientMessenger`), kept every Kotlin file strictly `< 500` lines, and expanded English/Urdu parity to **2,417** paired strings.

---

## ✨ Key Highlights

- **100% Offline Vault Core**: No cloud backend, no analytics SDK, no Firebase, no account required, and zero plaintext temp files written during media playback.
- **Calm by Default, Deep on Demand**: Concise primary cards expand smoothly via `AnimatedVisibility` (`≤ 220 ms`, honoring `LocalReduceMotion`) to reveal forensic metadata and storage breakdowns.
- **Zero-Migration Pure Insight Layer**: Storage shares, average item size, megapixels, aspect ratios, orientation labels, SHA-256 previews, duplicate savings, Security Posture scores, and Backup Health status derive cleanly from existing Room `v21` data.
- **Strict Real vs. Decoy Isolation**: Unlocking with the Decoy PIN isolates media, albums, wallet entries, bookmarks, Far-Gallery connections, smart collections, note pins, themes, and `Resume Last Open Tab` (always opens Home in decoy sessions).
- **One-Tap Undo & Safe Transient Feedback**: Single/batch recycle actions, favorite toggles, and filter resets show accessible `48.dp` **Undo** banners via `LocalTransientMessenger` (zero `Toast.makeText` or indefinite snackbars enforced by automated grep tests).
- **Adaptive Phone & Tablet Layouts**: `NavigationBar` on compact phones switches seamlessly to `NavigationRail` on foldables/tablets, with `48.dp × 48.dp` minimum touch targets across interactive controls.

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

### 2. Authentication, Decoy Vault & Privacy Shield
- **Master PIN & Decoy PIN**: Derived using **PBKDF2-HMAC-SHA256**, with selectable **4 / 6 / 8-digit** setup length.
- **Biometric Unlock**: Android `BiometricPrompt` with Class-3 `CryptoObject` (fingerprint / face), optional shuffled keypad, and monotonic `SystemClock.elapsedRealtime()` exponential lockout timers.
- **Lived-In Decoy Starter Pack**: Optional realistic decoy contents (5 sealed notes + 2 generated Canvas receipt PNGs under isolated negative IDs) toggleable only from the authenticated real vault.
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

### 4. Calm Home Focus Mode & Universal Quick Add
- **Single Merged Vault Storage Card**: Displays an animated donut ring, total item count pill, remaining device free space, category counts, two `48.dp` action pills (**Health Check**, **Duplicates**), and an expandable **Storage Details** panel.
- **Calm / Full Home Toggle**: Switches between a focused minimal dashboard and the full layout with secondary strips and Continue Watching carousel tucked inside the **More** drawer.
- **Conditional Status Strip**: Security notices appear **only** when attention is needed (active decoy session, unseen intruder captures, or overdue encrypted backup).
- **Universal Quick Add (`+`) FAB**: Opens a modal sheet with core daily actions (**Import Photos & Files**, **Private Camera**, **Scan to PDF**, **Quick Note**, **Add Personal Record**) plus secondary pills (**Voice Note**, **New Album**, **Private Web**). Decoy sessions hide sensitive actions automatically.

### 5. Smart Collections, Saved Filters & Insight Engines
- **Smart Collections & Saved Search Filters** (`SmartCollectionsStore` + `GlobalSearchSavedCollections`): Live collection counts, up to 12 saved search filters isolated separately for real vs. decoy vaults, one-tap filter recall, and save confirmation banners.
- **Shared Insight Calculators** (`CategoryMixBar`, `InlineMetaChip`, `ExpandableDetailSection`):

| Screen | Collapsed View | Expanded / Sheet Detail |
| :--- | :--- | :--- |
| **Home Storage Card** | Donut chart, item badge, free space, Health & Duplicates pills | Proportional category mix bar, per-type bytes & `%`, average item size, share of device storage |
| **Media Details Sheet** | Inline pills (`AES-256`, `MP`, `4:3`, size) & metadata rows | Orientation, origin directory, album membership, tap-to-copy **SHA-256** fingerprint with haptic tick, async EXIF GPS privacy card & one-tap stripper |
| **Album Preview Pane** | Album title, item count, PIN/Lock/Open Grid controls | Media-type mix bar, `% sealed` encryption share, linked vs. direct count, photo/video/audio/doc breakdown & oldest-to-newest date span |
| **Duplicates Radar** | Duplicate sets count, reclaimable bytes, `Clean All` button | Kept vs. reclaimable savings bar, savings `%`, `Oldest` / `Newest` pickers & expandable per-copy comparison |
| **Diagnostics Screen** | Unified minimal shield core hero & `VaultHealthGaugeRing` | **Security Posture** (`0–100%` score, mix bar, pass/info/warn checklist covering PIN length, auto-lock, backup freshness, Safe Mode, integrity & errors) |
| **Recycle Bin** | Item count, recoverable bytes, Restore All / Empty Bin | Per-item countdown progress bar toward auto-purge & minimal empty-state art |

### 6. Media Suites, Photo Redaction & Voice Memo Recorder
- **Photo Viewer & Redaction Studio**: `HorizontalPager`, pinch/double-tap zoom, slideshow mode, crop/rotate/tune, blur/pixelate/mosaic markup, **1-tap Quick Redaction Masks** (*Header Mask*, *Footer Mask*, *ID Strip*, *Center Face*), encrypted save-as-copy or replace, undo support, and EXIF/GPS stripping.
- **Video Player**: Media3 ExoPlayer hardware decoding, gesture brightness/volume/scrub HUD, audio & subtitle track selectors, timestamp bookmarks, clip trimming, playback memory resume, and Picture-in-Picture (PiP).
- **Audio Player & Upgraded Voice Memo Recorder**: Concentric vinyl centerpiece, 5-band equalizer, persistent mini-player, queue management, and headphone-disconnect auto-pause. The built-in recorder adds **quality presets**, a **live 32-bar waveform meter**, **quick title tags**, and **stop-to-preview inline playback** (`MediaPlayer`).
- **PDF Viewer & Studio**: `PdfRenderer`-backed viewer with page memory, per-page bookmarks & notes, signature/text stamps, merge & split studio panes, and camera scan-to-PDF.
- **Private Camera & Document Scanner**: CameraX capture straight into encrypted storage, multi-page scan enhancement into PDF, and `otpauth://` QR scanner for Secret Wallet 2FA setup.

### 7. Notes Checklists, Templates & Pin-to-Top
- **5 Built-In Templates** (`NoteTemplatesSheet`): Start structured checklists and notes in one tap.
- **Checklist Progress Tracking**: Automatic `done/total` progress badges via `NoteChecklistHelper.countProgress`.
- **Pin-to-Top Everywhere** (`VaultNotePinsStore`): Isolated real vs. decoy pinning, pinned-first sorting, inline `48.dp` Pin/Unpin buttons on note rows, and viewer-bar toggle.
- **Localized Word Counts**: Proper singular/plural counts in both English and Urdu.

### 8. Private File Manager & Far-Gallery Sync
- **Virtual Directory Tree (`vault_directories`)**: Nested folders, breadcrumb bar, back/forward history, pinned folders, hidden-folder masking, multi-select batch transfers (overwrite/skip/rename conflict handling, cancelable progress), and category shortcuts (`Docs`, `Images`, `Videos`, `Audio`, `Archives`, `APKs`, `Large Files`, `Recently Deleted`, `Far-Gallery`).
- **Built-In Inspectors & Editors**: Traversal-safe ZIP browser/extractor/creator (ZIP-slip protected), encrypted text/code editor (`TXT`, `MD`, `JSON`, `CSV`, `XML`, `LOG`), APK metadata inspector, and safe `EphemeralShareBridge` Open-With handoff.
- **Far-Gallery Integration**: Offline sync via **Protocol v1** (`FarGalleryIntegrationContract`), **SAF Folder Sync** (`OpenDocumentTree` + `JobScheduler`), and **Android Share Import** (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`) with RAM-only JPEG EXIF sanitization and SHA-256 deduplication.

### 9. Secret Wallet, Personal Hub & Private Browser
- **Secret Wallet**: AES-256-GCM sealed logins, bank cards, IDs, and API tokens; built-in **RFC 6238 TOTP 2FA** generator with countdown ring; strong password generator; auto-clearing clipboard.
- **Personal Hub**: Private journal entries, ID cards with expiry summaries, and private contacts (hidden in Decoy mode).
- **Private Browser**: In-memory incognito `WebView` with HTTPS-only upgrades, tracker/ad-blocker shield counters, optional tab preservation or wipe-on-lock, encrypted bookmark vault, and direct encrypted download into `vblob://`.

### 10. Customization Studio, Settings & Backup Health
- **12-Category Unified Settings Hub**: Security, Gallery, File Manager, Far-Gallery Integration, Storage, Backup, Appearance, Playback, Browser, Privacy, Language, and About—with **Simple vs. Advanced** view mode and full control search.
- **Customization Studio**: Color/hex accent studio, custom tab labels/icons/badges, per-screen layout selectors, live Home section reordering, pinned Settings cards, disguise skins, top-bar double-tap gestures, preset renaming, in-place Customize sheet, and **live visual previews** directly inside Settings cards.
- **Encrypted Backups & Backup Health Card (`VBK2` / `VBK3 .vaultpack`)**: Exports and restores media metadata, settings, playback memory, Secret Wallet entries, browser bookmarks, virtual directory trees, album cross-references, sanitized Far-Gallery metadata, and PDF notes/bookmarks—with passphrase verification, non-destructive `BackupDryRunVerifier`, recovery confirmation, and a **one-tap Export backup** button when no backup exists yet.

---

## 📦 Install Pre-Built APK

A ready-to-install debug APK is included directly in the repository root for quick sideloading and evaluation:

- **Path:** [`use this app/app-debug.apk`](use%20this%20app/app-debug.apk) (`~32 MB`)
- **Application ID:** `com.aistudio.simvault.pzxyvw`
- **Minimum Android Version:** Android 8.0 Oreo (`API 26`)

```bash
# Install via ADB onto a connected device or emulator
adb install -r "use this app/app-debug.apk"
```

> Because this APK is debug-signed, Android may ask you to allow **"Install unknown apps"** for your file manager or browser. Do not use a debug-signed APK for Play Store distribution.

---

## 🌐 Bilingual English & Urdu RTL Localization

- **2,417 / 2,417** paired string resources in `app/src/main/res/values/strings.xml` and `app/src/main/res/values-ur/strings.xml`.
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
│  PBKDF2 PIN Manager · DecoyStarterVault · FLAG_SECURE · Auto-Lock    │
└──────────────────┬───────────────────────────────┬───────────────────┘
                   │                               │
                   ▼                               ▼
┌──────────────────────────────────┐ ┌─────────────────────────────────┐
│    Local Persistence (Room v21)  │ │  Pure Insight & Utility Stores  │
│  19 Entities · FTS Search Index  │ │  Storage/Album/Duplicate Calc   │
│  Operation Journal · Error Log   │ │  SmartCollections · NotePins    │
│  Encrypted Backups (VBK2 / VBK3) │ │  BackupHealthEvaluator · Exif   │
└──────────────────┬───────────────┘ └───────────────┬─────────────────┘
                   │                                 │
                   └────────────────┬────────────────┘
                                    ▼
┌──────────────────────────────────────────────────────────────────────┐
│                 Jetpack Compose Material 3 UI Layer                  │
│  MVVM ViewModels + StateFlow · Adaptive Phone NavBar / Tablet Rail   │
│  Obsidian Glass + Customization Studio · EN/UR RTL · In-App Banners  │
│  Photo Markup Redaction · Voice Recorder Waveform · Live Previews    │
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
| **Lifecycle & Core** | Lifecycle Runtime Compose / Activity Compose / Core KTX | `2.8.7` / `1.10.1` / `1.18.0` |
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
| `RECORD_AUDIO` | Optional encrypted voice memo recorder | Yes (opt-in) |

All user media selection uses the zero-permission Android Photo Picker / Storage Access Framework.

---

## 🛠 Build, Test & Quality Verification

```bash
# 1. Assemble debug APK
./gradlew assembleDebug

# 2. Run all 354 JVM & Robolectric unit tests (80 test files)
./gradlew :app:testDebugUnitTest

# 3. Run focused feature suites
./gradlew :app:testDebugUnitTest \
  --tests "com.example.Wave4FeaturesTest" \
  --tests "com.example.CustomizationSuiteTest" \
  --tests "com.example.PopupGrepTest" \
  --tests "com.example.Phase7SettingsAndBackupTest" \
  --tests "com.example.LocalizationArtworkAndUndoTest"

# 4. Verify English / Urdu parity, format specifiers, file sizes & toast ban
python3 -c '
import os, re, xml.etree.ElementTree as ET
over_500 = [p for r,_,fs in os.walk("app/src/main/java") for f in fs if f.endswith(".kt")
            for p in [os.path.join(r,f)] if sum(1 for _ in open(p)) >= 500]
def parse(p):
    return {e.attrib["name"]: "".join(e.itertext()) for e in ET.parse(p).getroot().findall("string")}
en, ur = parse("app/src/main/res/values/strings.xml"), parse("app/src/main/res/values-ur/strings.xml")
fmt = lambda s: sorted(re.findall(r"%[0-9]+\$[sd]|%%|%[sd]", s))
print("OVER_500:", over_500)
print("EN:", len(en), "UR:", len(ur), "Missing UR:", len(set(en)-set(ur)),
      "Format mismatches:", sorted(k for k in set(en)&set(ur) if fmt(en[k]) != fmt(ur[k])))
'
```

### Capturing Real Device Screenshots

If you would like to replace the illustrative previews in `docs/screenshots/` with live captures from your own phone or emulator:

1. Open **Settings → Privacy / Security** inside the app and **temporarily disable screenshot blocking (`FLAG_SECURE`)** (otherwise Android captures a black screen).
2. Enable USB debugging and run:
   ```bash
   adb exec-out screencap -p > docs/screenshots/03_home_dashboard.png
   ```
3. **Re-enable `FLAG_SECURE`** immediately after capturing.
4. Use the optional **Decoy Starter Pack** (or non-sensitive test media) before capturing so no private data enters git history.

> **Test Environment Note:** No instrumented emulator (`androidTest/`) tests are required. Automated UI logic, security isolation, backup verification, localization, toast/snackbar policy, and insight calculator checks run locally on the JVM via **Robolectric 4.16.1** (`@Config(sdk = [36])`).

---

## 📊 Project Snapshot & Modularity

- **Application ID**: `com.aistudio.simvault.pzxyvw` (namespace: `com.example`)
- **Main Kotlin Source Files**: **460** (every single file strictly `< 500` lines)
- **Test Kotlin Source Files**: **80** (**354** `@Test` cases via Robolectric + JUnit 4)
- **Database Version**: Room `v21` (19 entities, FTS index, schema exported)
- **Localized String Keys**: **2,417** English + **2,417** Urdu RTL (`0` gaps, `0` duplicates, `0` format mismatches)
- **Documentation Assets**: `docs/branding/hero_banner.jpg`, `docs/screenshots/` (13 UI previews), `docs/artwork/` (5 actual bundled minimal illustrations)
- **Exported APK**: `use this app/app-debug.apk` (`~32 MB`)

---

## 🤝 Contributing

Contributions that keep the app offline-first, accessible, and well-modularized are welcome:

1. Keep every Kotlin file in `app/src/main/java/` strictly **under 500 lines**.
2. Add paired strings to **both** `values/strings.xml` and `values-ur/strings.xml` and run the parity check above.
3. Enforce `48.dp` minimum touch targets on interactive elements and use `LocalTransientMessenger` instead of `Toast.makeText` or indefinite snackbars.
4. Always preserve real-vs-decoy data isolation and never introduce cloud trackers or broad storage permissions.
5. Run `./gradlew :app:testDebugUnitTest` and verify `assembleDebug` passes before opening a pull request.

---

## ❓ Troubleshooting & Security Notes

- **Black Screenshots on Device**: `FLAG_SECURE` is enabled by design to block screen capture and Recents leaks. Only turn it off briefly when taking documentation screenshots of sample data.
- **APK Size & Docs Assets**: Documentation images live under `docs/branding/`, `docs/screenshots/`, and `docs/artwork/`—outside `app/src/main/res/`—so they add **zero bytes** to compiled APKs or AABs.
- **Database Recovery**: Open **Diagnostics → Database Integrity & Backups** to run `PRAGMA integrity_check` or restore a verified rolling backup.
- **Backup Best Practice**: Export encrypted `VBK3 .vaultpack` archives periodically and store your passphrase safely offline; there is no cloud account recovery by design.
- **Disguise Alias Switching**: Switching launcher icons changes which `<activity-alias>` is enabled—some Android launchers take a few seconds to refresh the home-screen shortcut.
