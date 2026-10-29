# Private Vault — PART 1 — REMEDIATION & REDESIGN SPEC

> **What is in this file:** Audit of the current build (R-01…R-24), device profile (6.78" 20:9 punch-hole AMOLED), design system "Obsidian Aurora", screens, new features (videos by length, resume, 3.5 s popups, scroll retention), control inventory, acceptance 69–78, phases R0–R8.
>
> **Reference map (this file belongs to a set of numbered files):** "Part 1" / "Spec v6" / "v6 §N" → **01**. "Part 2" / "Code Pack" (sections A–F) → **02**; (sections G–K) → **03**. "Part 2B" / "X-n" / "2B.n" → **04**. "Part 02", "Part 03", "Part 04", "file 05", "file 06" → the files with those numbers (05 = app foundation code, 06 = screens code). "Part 3" / "v5 §N" / "v5 Appendix" → **07a** (§0–30), **07b** (§31–41), **07c** (§42–49), **07d** (§50–59, Appendix A–B), **07e** (Appendix C–E). "Part 4" / "up_in_till_now" → **08**. Anything that says "attach these files" or "give this entire file" is obsolete: follow **00_START_HERE.md**.
> **Precedence when two files disagree:** 01 > 04 > 05/06 > 02/03 > 07a–e > 08.

---

## 1. Audit of the current build (why it "does not look or work as it should")

`up_in_till_now.md` describes the current build. Compared with v5 it has these defects. Each is a requirement `R-xx`; the builder must mark each **OK / BROKEN / MISSING / FAKE** in Phase R0 and fix all non-OK ones.

| ID | Finding in current build | Why it is wrong | Required fix |
|---|---|---|---|
| R-01 | Retrofit and Moshi are dependencies although the app is "100 % offline" | Dead weight; contradicts "no network libraries" | **Remove** both, and any code using them |
| R-02 | "Simulated OpenSubtitles search", "Cast scanner dialog", "direct URL player (HTTP/HLS/RTSP/RTMP)" | **Fake or non-working** features; need INTERNET which is not declared. Violates "no fake functionality" | **Remove from the `privacy` build.** They exist only in the optional `connected` flavor (v5 §47) |
| R-03 | PIN stored as SHA-256 + salt | Fast hash; brute-forceable | Replace with **PBKDF2-HMAC-SHA256, ≥210,000 iterations**, per v5 §9.1 and file 05 §F6.1. Migrate: on next successful login with the old hash, re-hash and store the new record |
| R-04 | Import pipeline **deletes the source** after copy (`STAGE_DELETE_SOURCE`) as the default flow, and everything goes to `.vault_*` folders | v5 default is **index in place** in the user's existing `new` / `new2` folders; deleting sources by default is data-loss risk | Default = **Index in place**. Copy/Move are optional, with explicit consent per v5 §14.5 |
| R-05 | No `new` / `new2` source folders | Missing v5 §44 | Implement Sources (v5 §44) |
| R-06 | "Official SIM outline icon" for Jazz/Zong; fake-looking carrier rows; "Open SIM Toolkit" scans packages | Must be own-drawn SIM glyph, no brand look; STK only if installed, never a fake menu | v5 §8.1, §10 |
| R-07 | Cover also offers Calculator and Notes disguises | Not in the owner's design; a half-working calculator is "fake UI" | Keep **SIM Service as the only enabled cover**. Calculator/Notes stay in code only behind an `Experimental` flag, hidden in Settings until each passes its tests |
| R-08 | Video thumbnails do not show | `.nomedia` files are not in MediaStore | v5 §43.2 and Code Pack J |
| R-09 | Video list jumps to the top after watching a video | State lost on navigation | **Scroll retention** (Section 6.4, Code Pack D) |
| R-10 | Old Compose BOM `2024.09.00`, Media3 `1.5.1`, minSdk 24 | Old; PiP and several APIs need ≥26 | `minSdk = 26`. Upgrade Compose BOM/Media3 **only** if a required API is missing; otherwise keep (do not break a working build) |
| R-11 | "Software volume boost up to 200 %" and "HW / HW+ / SW" decoder chip | HW+ is not real; boost must use `LoudnessEnhancer` | v5 §42.4 and Code Pack G |
| R-12 | "Simulated" anything on a production screen | Fake functionality | Delete or implement for real |
| R-13 | Intruder photos "saved into encrypted app storage" | The app does no encryption; wording is dishonest | Say "private app storage"; remove the word **encrypted** everywhere except where real |
| R-14 | "Encrypted Text and markdown note editor", "military-grade cryptographic terminal" UI language | Security exaggeration | Rename to "Private notes"; remove military/crypto wording from UI and docs |
| R-15 | Settings may contain toggles that are not read anywhere | Dead switches | Settings audit (Section 9) |
| R-16 | No consistent design tokens (colors named DarkCarbon etc.) | Inconsistent look | Replace with v6 design system (Section 4) |
| R-17 | Player popups and snackbars stay long or never dismiss | Annoying | **Every transient popup auto-dismisses in 3.5 s** (Section 6.3) |
| R-18 | No video-by-length feature | Requested | Section 6.1 |
| R-19 | Resume only inside the player, no setting | Requested | Section 6.2 |
| R-20 | App not tuned for the owner's 20:9 punch-hole phone | Cutout overlap, bad spacing | Section 3 |
| R-21 | Back stack can expose screens after lock | v5 §52.2 | Clear to cover on lock |
| R-22 | `FLAG_SECURE` hides screenshots but the Recents snapshot is not neutral | v5 §9.10 | Neutral cover on Recents + `setRecentsScreenshotEnabled(false)` |
| R-23 | `compile_applet`-style "BUILD SUCCESSFUL" claims | May be AI Studio's web compile, not Android Studio | Owner builds in Android Studio; builder never claims success |
| R-24 | Document named "military-grade", "enterprise-grade" | Marketing, not facts | Remove from README |

**Keep as they are (they match the spec):** application ID `com.aistudio.simvault.pzxyvw`, namespace `com.example`, Room database with migrations, Operation Journal idea, `.nomedia` per folder, SettingsRegistry idea, test tags (`video_play_pause_button`, `sim_row_*` and the others in §6 of `up_in_till_now.md`), FLAG_SECURE, flip/shake lock **only if** they work and are off by default.

---

## 2. Decisions that override v5

| Topic | v5 said | v6 decision |
|---|---|---|
| Package / ID | `com.example.simservice` | **Keep the existing** `com.aistudio.simvault.pzxyvw` / namespace `com.example`. Never rename |
| Versions | Fixed matrix in §50.1 | **Keep existing working versions.** v5 §50.1 is advisory. Upgrade a library only when a needed API is missing, one library at a time, each as its own build-verified step |
| DI | Manual `AppContainer` | Keep manual DI. Do not add Hilt/Koin |
| minSdk | 26 | 26 (raise from 24) |
| Default `auto-lock` | 1 minute | unchanged |
| Popups | not specified | **3.5 s auto-dismiss** (Section 6.3) |
| Player background | black or `#0A0A0A` | **True black `#000000`** (AMOLED) |
| Video resume default | Ask | **Ask**, with a 4 s auto-choice to Resume (Section 6.2) |
| Thumbnails | Show default | Show default; Hide/Blur remain |
| Calculator/Notes covers | not in v5 | Experimental, hidden (R-07) |

---

## 3. Target device profile (the owner's phone) and responsive rules

**Primary device:** 6.78" AMOLED, 20:9, 1080 × 2436 px, ≈393 ppi, 120 Hz, a single centered punch-hole camera, ultra-slim symmetric bezels, rounded display corners, Infinix XOS 14.5 (Android 14/15 base). The builder **must not hard-code** these numbers; it designs by window size class and insets. Estimates for sizing only: about **411 × 928 dp** (compact width, very tall).

### 3.1 Tall-screen rules (20:9)
1. **Thumb zone:** the phone is tall. Put primary actions in the **bottom 40 %** (bottom bar, FAB, selection action bar, sheet buttons). Put read-only content (titles, counts) at the top.
2. **No top-heavy controls:** do not place tappable controls in the top 15 % of the screen except Back and one menu.
3. **Photo grid:** 4 columns portrait (≈98 dp cells, 3 dp gutters), 7 columns landscape. Pinch changes 3–6.
4. **Video list:** default **list rows with 16:9 thumbnails** (112 × 63 dp) in portrait; optional 2-column grid; tablet/landscape 3–4 columns.
5. **Audio list:** 56 dp rows with a 48 dp artwork.
6. Home content uses `LazyColumn`; the hero card height is at most 28 % of the screen height so two carousels are visible without scrolling.

### 3.2 Cutout, corners, 120 Hz
- **Punch-hole:** draw edge-to-edge. Use `WindowInsets.displayCutout` + `statusBars`; Compose `safeDrawing` insets on every screen. In **landscape**, the cutout is on a short edge: add its inset to the player's left or right control padding so no control sits under the camera.
- Set `layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` in the player (video may draw behind the cutout; controls never do). Setting "Use cutout area in player" (default **on** for the picture, **off** for controls).
- **Rounded corners:** keep all tappable content **≥16 dp from the left/right screen edges** and bottom bars ≥12 dp above the gesture bar. Corner radii of floating panels (24 dp) must be larger than the screen corner radius so nothing looks clipped.
- **120 Hz:** animations are time-based (spring/tween) and never frame-count based. Avoid per-frame allocation in gestures. Do not force a refresh rate (let the system pick); allow system adaptive refresh. A "Battery saver" setting (v5 §46) lowers blur and animation.
- **AMOLED:** backgrounds are **true `#000000`**, with panels only slightly lifted (`#0A0C12`). No large bright surfaces in the vault (light theme is optional and off by default).
- **Navigation:** support gesture navigation and 3-button navigation (XOS offers both). Exclude the player's outer 24 dp from gestures.

### 3.3 Window size classes (all screens)
| Class | Layout |
|---|---|
| Compact (<600 dp) | Single column, floating bottom bar |
| Medium (600–839) | Rail, two-pane library + details |
| Expanded (≥840) | Rail, three panes, max content width 720 dp for forms |
Every screen is previewed at 360×640, 411×928, 600×960, 1280×800, landscape 928×411, font scale 1.0 / 1.3 / 2.0. Nothing clips or overlaps.

---

## 4. Design system v6 — "Obsidian Aurora"

Dark-first, AMOLED black, one gradient accent used sparingly, calm glass panels, generous spacing. **All values live in `ui/theme/` tokens (Code Pack A1–A3); screens never hard-code colors or dp.**

### 4.1 Color tokens
| Token | Value | Use |
|---|---|---|
| `bg` | `#000000` | Window and screen background |
| `surface1` | `#0A0C12` | Cards, list rows |
| `surface2` | `#11151E` | Raised panels, sheets |
| `surface3` | `#1A2030` | Pressed, chips, inputs |
| `outline` | `#242C3D` | 1 dp borders |
| `outlineStrong` | `#3A4560` | Focus, selected |
| `textPrimary` | `#F3F6FB` | Titles, body |
| `textSecondary` | `#A3AEC2` | Subtitles |
| `textTertiary` | `#6F7B91` | Hints, disabled |
| `accentA` | `#8B7BFF` | Gradient start (violet) |
| `accentB` | `#2DD4F0` | Gradient end (cyan) |
| `accentSolid` | `#6E8BFF` | Single-color uses (sliders, switches) |
| `success` | `#34D399` | Done, verified |
| `warning` | `#FBBF24` | Caution |
| `danger` | `#F87171` | Delete, errors |
| `scrimTop` | `#000000` 65 % → 0 % | Player top gradient |
| `scrimBottom` | `#000000` 75 % → 0 % | Player bottom gradient |
Contrast: body text ≥ 7:1 on `bg`; components ≥ 3:1. **Cover screen stays pure black with no accent (v5 §8.1).**

Section tints (small accents only, never full backgrounds): Photos `#F59E0B`, Videos `#8B7BFF`, Audio `#2DD4F0`, Files `#34D399`.

### 4.2 Typography
Use system sans fallback if the font resource is not bundled. Display 32/40, Headline 24/32, Title 20/28, Section 18/26, Body 16/24, Secondary 15/22, Label 14/20, Caption 12/16, Mono-tabular for times. Sentence case everywhere, no all-caps except tiny badges.

### 4.3 Shape, spacing, elevation
Spacing scale 4/8/12/16/20/24/32/40/48/64 (v5 §34.1). Radii: chips 12, buttons 16, cards 20, sheets/dialogs 28, thumbnails 12 (8 dense), mini player 20, bottom pill 28. Prefer tonal surfaces plus 1 dp `outline`; **no heavy shadows**. Glass (top bars, player panels, bottom pill): `surface2` at 78 % alpha + 1 dp `outline` at 60 %; real blur only on API 31+ and only if "Battery saver" is off.

### 4.4 Icons (all offline, bundled, no network)
Use `androidx.compose.material:material-icons-extended` **Rounded** set (R8 removes the unused ones) plus one own-drawn vector `SimGlyph` (v5 §10.7). Verify each name exists in the pinned version; if not, substitute the nearest and report it.
| Purpose | Icon (`Icons.Rounded.*`) |
|---|---|
| Home / Library / Files / Settings | `Home`, `VideoLibrary`, `Folder`, `Settings` |
| Photos / Videos / Audio | `PhotoLibrary`, `Movie`, `LibraryMusic` |
| Back / Close / More | `ArrowBack`, `Close`, `MoreVert` |
| Search / Sort / Filter / View | `Search`, `Sort`, `FilterList`, `GridView` / `ViewList` |
| Lock / Unlock / Fingerprint | `Lock`, `LockOpen`, `Fingerprint` |
| Play / Pause / Next / Previous | `PlayArrow`, `Pause`, `SkipNext`, `SkipPrevious` |
| Seek ±10 | `Replay10`, `Forward10` |
| Loop / One / Shuffle | `Repeat`, `RepeatOne`, `Shuffle` |
| Speed / Subtitles / Audio track | `Speed`, `Subtitles`, `Audiotrack` |
| PiP / Rotate / Aspect | `PictureInPictureAlt`, `ScreenRotation`, `AspectRatio` |
| Resume / Length / Timer | `History`, `Schedule`, `Timer` |
| Sleep timer | `Bedtime` |
| Favorite | `Favorite`, `FavoriteBorder` |
| Delete / Restore / Share / Info | `Delete`, `RestoreFromTrash`, `Share`, `Info` |
| Check / Warning / Error | `Check`, `Warning`, `ErrorOutline` |
| Chevron | `ChevronRight` |
| Scroll to top | `KeyboardArrowUp` |
| SIM | own `SimGlyph` |
Icon sizes: 24 dp in a 48 dp target; 20 dp inside chips; 28 dp in the bottom bar; 72 dp tile icons for empty states (tinted `textTertiary`).

### 4.5 Motion (all local Compose animation, no network, no Lottie)
Tokens in Code Pack A3. Rules:
- Durations: micro 120 ms, standard 240 ms, emphasized 360 ms, screen 300 ms. Springs: `dampingRatio 0.8`, `stiffness MediumLow` for movement.
- **Press feedback:** scale 0.97 + ripple, 90 ms.
- **List items:** fade + 8 dp rise on first appear (`animateItem`), only for the first 12 visible items per screen load (never on scroll).
- **Grid → viewer/player:** shared-element transition from the thumbnail (v5 §7.5) when supported, else a 240 ms scale+fade.
- **Tab switch:** fade-through. **Sheets:** spring up. **Selection:** check badge pops (scale 0→1, 160 ms) and the thumbnail shrinks to 0.92.
- **PIN dots:** fill with a 120 ms scale; wrong PIN = 3-step horizontal shake (±8 dp, 220 ms) plus haptic.
- **Unlock:** a 300 ms cross-fade cover → black → home.
- **Skeleton shimmer** while loading (1.2 s loop, ends when data arrives).
- **Player:** controls fade 180 ms; HUDs fade 600 ms after the gesture; the play/pause icon morphs.
- Respect system "Remove animations" and the `reduceMotion` setting: replace motion with instant or 80 ms fades.
- Nothing animates continuously in the background (battery).

### 4.6 Component recipes
Buttons (primary gradient 52 dp, secondary outlined 48, tertiary text 48, destructive red outline), text fields 56 dp, chips 36 dp, list rows 56/72/88 dp, top bar 56 dp, **floating glass bottom bar 64 dp** (28 dp radius, 16 dp side margins, 12 dp above the gesture inset), mini player 64 dp. Details in v5 §34.3 apply.

---

## 5. Screen redesign (layout + behavior)

### 5.1 Cover "SIM Service" (unchanged design, v5 §8.1)
Black screen, back arrow, bold "SIM Service", two rows (own SIM glyph with 1/2, Jazz / Zong, gray chevron). Below: empty black. Row tap → auth. No extra text.

### 5.2 PIN screen
Black background, 4–8 dots at 20 % screen height, **keypad in the bottom 55 %** (thumb zone): 72 dp keys (80 dp if height > 800 dp), 16 dp gaps, 1 dp outline circles, digits 28 sp, backspace and fingerprint keys in the last row. "Forgot PIN?" tiny text link under the keypad (control A-05). Lockout shows a calm countdown ring.

### 5.3 Post-auth panel
Black bottom sheet (`surface2`, 28 dp top corners): three 64 dp rows (Call helpline · Open SIM Toolkit · Open Vault). **Open Vault** has the gradient fill. If the "Go straight to Vault" setting is on, the panel is skipped.

### 5.4 Home
- **Top:** small title "Library" left; Lock-now icon button right (48 dp).
- **Hero card (≤28 % height):** storage ring (used/free of the SD card) left; right side counts "1,204 photos · 86 videos · 340 tracks" (real counts only); gradient hairline border.
- **Continue row (horizontal):** "Continue watching" cards (16:9 thumbnail, progress bar, time left) from `PlaybackMemory`; below it "Recently added".
- **Section cards:** Photos / Videos / Audio, each with a 2×2 live mosaic and count. Tapping opens the library.
- **Bottom glass bar:** Home · Library · Files · Settings.
- Empty state: illustration (own vector) + "Choose folder" primary button.

### 5.5 Library (Photos / Videos / Audio)
Shared shell: collapsing large title; segmented tabs **Photos · Videos · Audio**; source chips **All · new · new2**; sort, view, filter, select. Selection mode shows a bottom action bar. A **"Jump to top" button** appears after scrolling 3 screens. A **fast-scroll date bubble** appears on drag.

**Videos tab specifics (new):**
- **Length chips row (always visible, Section 6.1):** All · < 1 min · 1–5 min · 5–20 min · 20–60 min · > 60 min, each with a live count.
- Row: 112×63 thumbnail, duration pill, **resume progress bar** under it, title (2 lines), meta line "720p · 148 MB · 2 days ago", a **History icon + "Resume 12:03"** chip when applicable, a "✓ Watched" mark when finished.
- **Group by length** toggle in the view menu (section headers "Short", "Medium", "Long").

### 5.6 Players
Specified in v5 §42 and Code Pack G/H/I. v6 changes: pure black surfaces, accent white by default, **resume chip** (Section 6.2), 3.5 s popups, thumb-zone layout (primary controls in the lower half; top bar only Back, title, ⋮ and 3 icons), cutout-safe landscape padding.

### 5.7 Settings
Searchable groups (Security · Privacy · Library · Player · Appearance · Storage & Sources · Permissions · Advanced · About). Each group page uses 64 dp switch rows with title + 13 sp description. A **"Reset this section"** link at the bottom. Every row exists in the registry (Section 9).

---

## 6. New and changed features (with exact behavior)

### 6.1 Videos by length (R-18)
- **Buckets** (single source of truth `DurationBucket`, Code Pack E1): `ALL`, `UNDER_1M` (<60 s), `M1_5` (60 s–<5 min), `M5_20` (5–<20 min), `M20_60` (20–<60 min), `OVER_60` (≥60 min). Videos with unknown duration go to **"Unknown"** (separate chip shown only if any exist) and are re-probed in the background.
- Chips show counts from a Room `GROUP BY` query, not from loaded pages.
- Also: **sort by duration** (asc/desc), **group by length** headers, a **"Longest first"** quick sort in the sort menu, and a **custom range** (min–max slider, minutes) in the filter sheet.
- The chosen bucket and sort are remembered per section (`library.video.lengthBucket`, `library.video.sort`).
- Smart collection "Short clips (<30 s)" and "Long (>60 min)" remain.

### 6.2 Resume (R-19)
**Settings → Player → Resume** (new registry key `player.video.resume`, enum `ASK`, `ALWAYS`, `NEVER`, default `ASK`) and the same control inside the player's ⋮ menu → "Resume behavior" (changes the same key).
- `ALWAYS`: starts at the saved position and shows a 3.5 s chip "Resumed at 12:03 · Start over".
- `ASK`: shows a chip "Resume from 12:03? **Resume** · Start over" at the bottom; **auto-chooses Resume after 4 s**, never blocks playback (video starts paused for that time only if the user taps the chip area; otherwise it plays from the saved position immediately, and "Start over" restarts).
- `NEVER`: always starts at 0:00.
- Rules: no saved position for the first **10 s**; position cleared (marked watched) after **95 %**; position saved every **5 s** while playing, on pause, on exit, on lock, on headphone stop; a "Mark as unwatched" action resets it. Same for audio files longer than 20 minutes (audiobook rule). A global "Clear all resume points" is in Settings → Privacy.
- Per-video overrides are not needed; speed/subtitle/aspect memory is stored too (v5 §46.5).

### 6.3 Transient popups: 3.5 s (R-17)
**Definition.** A *transient popup* is any message that is not a decision: snackbar, toast, HUD, banner, resume chip, "Undo" bar, error hint, headphone/lock notice, permission hint, scan result, "Skipped file".
- Auto-dismiss after **3,500 ms** (token `Motion.POPUP_MS = 3500`). Messages with an action (Undo, Resume) use **4,000 ms** (`POPUP_ACTION_MS`). Swipe to dismiss is allowed. A new message replaces the old one (`collectLatest`), never stacks.
- Implemented only through the **`TransientMessenger`** (Code Pack C). **Forbidden:** `Snackbar` with `SnackbarDuration.Indefinite`, `Toast.LENGTH_LONG`, or any custom timer elsewhere.
- **Not transient (stay until the user decides):** confirmation dialogs for delete/reset/export, permission rationales, lockout countdown, Kids Lock overlay, error screens with Retry, and the first-run "What this app does" screen.
- They sit above the bottom bar (and never over the player's primary controls).

### 6.4 Keep list position after watching (R-09)
When the user opens an item and comes back (Back button, gesture, or the player's close), the list shows **the same scroll position**, with the opened item still visible:
1. `LibraryViewModel` is scoped to the library route, uses `Pager(...).flow.cachedIn(viewModelScope)`, and holds the filter/sort state; it is **not recreated** on return.
2. A `ScrollStore` (Code Pack D, in `AppContainer`) stores `firstVisibleItemIndex`, `firstVisibleItemScrollOffset` and `lastOpenedMediaId` per list key (`photos`, `videos`, `audio`, `folder:<id>`).
3. On return the grid restores the state; if `lastOpenedMediaId` is not on screen it calls `scrollToItem` to its index (queried by id) so the item is visible and briefly highlighted (a 600 ms outline pulse).
4. The store is **cleared on lock**, on sort/filter change, and on "Rescan".
5. Rotation and split-screen keep it too (`rememberSaveable` + store).
6. Tab switches keep each tab's own position.

### 6.5 More features (each real, each with a control row in Section 7)
| # | Feature | Priority |
|---|---|---|
| F-01 | Continue watching row with progress and time left | P1 |
| F-02 | "Mark watched / unwatched", filter "Unwatched" | P1 |
| F-03 | Jump-to-top button + fast scroller with date bubble | P1 |
| F-04 | Group videos by length / by day; sort by duration | P1 |
| F-05 | Per-video memory of speed, aspect/zoom, subtitle & audio track | P2 |
| F-06 | **Quick speed chips** in the player (0.5, 1, 1.25, 1.5, 2) | P1 |
| F-07 | Skip-intro button "Skip 85 s" (setting, default off) | P2 |
| F-08 | Sleep timer for video and audio, with a 10 s volume fade | P2 |
| F-09 | Auto-play next with a 5 s "Next up" card | P2 |
| F-10 | Highlight pulse on the last opened item | P1 |
| F-11 | Library statistics (counts by type, total hours of video) on Home | P2 |
| F-12 | "Show only new since last visit" chip | P2 |
| F-13 | Haptic settings (Off / Light / Strong) | P2 |
| F-14 | Battery saver (less blur and animation) | P2 |
| F-15 | Folder view (browse `new` / `new2` structure) with remembered path | P1 |
Any feature that cannot be finished is hidden and logged as `Deferred` (v5 §0.3).

---

## 7. Control inventory additions (extends v5 §55)
| ID | Control | Action | Failure behavior |
|---|---|---|---|
| LV-01 | Length chip | Sets `DurationBucket`, list re-queries, count shown | Zero results → empty state "No videos in this range" + Clear |
| LV-02 | Group by length toggle | Section headers | persisted |
| LV-03 | Duration range slider (filter sheet) | min–max minutes | invalid range prevented |
| LV-04 | Sort: Duration ↑/↓ | `ORDER BY durationMs` | unknown durations last |
| RS-01 | Resume chip (Resume / Start over) | seek or restart | expires at 4 s |
| RS-02 | Settings → Player → Resume (Ask/Always/Never) | writes `player.video.resume` | — |
| RS-03 | Player ⋮ → Resume behavior | same key | — |
| RS-04 | Mark watched/unwatched | updates `PlaybackMemory.finished` | — |
| RS-05 | Clear all resume points | confirmation dialog, deletes rows | — |
| SC-01 | Jump-to-top | animateScrollToItem(0) | hidden at top |
| SC-02 | Restore scroll on return | Section 6.4 | falls back to top only if the list changed |
| PP-01 | Transient popup | auto-dismiss 3.5/4 s | — |
| PP-02 | Popup swipe dismiss | dismiss now | — |
| PL-01 | Quick speed chips | set speed | unsupported speed hidden |
| PL-02 | Next-up card | auto-next in 5 s, Cancel | — |
| PL-03 | Skip 85 s | seek +85 s | disabled when near end |
Every row needs a composable and handler name in the report (v5 §59).

---

## 8. Honesty and cleanup rules (strengthened)
1. No word **encrypted / military-grade / enterprise-grade / unhackable / secure vault** in the UI, README or code comments (except "not encrypted" statements, v5 Appendix D).
2. No online search, casting or streaming controls in the `privacy` build.
3. No simulated data on production screens.
4. Remove unused dependencies (Retrofit, Moshi) and dead code; keep the dependency list in `TECHNICAL_DECISIONS.md`.
5. Never log names, URIs, PINs.
6. The builder never writes "BUILD SUCCESSFUL" or "tests pass" unless the owner pasted the output.

---

## 9. Settings registry additions (v5 §53.4 / §46.4)
`player.video.resume` (ASK) · `player.video.resume.autoChooseSec` (4) · `library.video.lengthBucket` (ALL) · `library.video.groupByLength` (false) · `library.video.sort` (DATE_DESC) · `library.video.minDurationMs`/`maxDurationMs` (null) · `popups.durationMs` (3500, read-only, shown as info) · `appearance.haptics` (LIGHT) · `appearance.batterySaver` (false) · `player.video.useCutoutArea` (true) · `player.video.skipIntroSec` (85, off) · `player.video.autoPlayNext` (false) · `player.video.quickSpeeds` (true).
**Settings audit rule:** for each key list `consumer = file:function`. A key without a consumer is removed.

---

## 10. Acceptance criteria (continue numbering from v5)
69. Video list has the six length chips with correct live counts, sort by duration, and group-by-length headers.
70. Resume works in Ask/Always/Never modes from Settings and the player menu; <10 s and ≥95 % rules hold; the chip auto-resolves in 4 s.
71. **Every** snackbar, toast, HUD, banner and chip disappears in 3.5 s (4 s with action); a grep finds no `Indefinite` snackbars and no direct `Toast`.
72. After opening a video and pressing Back, the list is at the same position and the opened item is visible (tested with 200+ items, after rotation, and after switching tabs).
73. Retrofit/Moshi removed; no simulated online features in `privacy`; manifest has no INTERNET.
74. PIN uses PBKDF2 with migration from the old hash.
75. Index-in-place is the default; sources `new` and `new2` work (v5 §44).
76. On the owner's phone: no control under the camera cutout in landscape; no tappable content within 16 dp of the side edges; primary actions are reachable in the bottom half.
77. Colors, icons and motion follow Section 4; no hard-coded colors or dp in screens.
78. Every control in v5 §55 and Section 7 here is implemented or hidden with a `Deferred` entry.

---

## 11. Remediation phases (replace v5 §41.1 order for this project)
| Phase | Content | Exit gate |
|---|---|---|
| **R0 Audit** | Repo inventory; mark R-01..R-24; version table; plan. No code changes | Report only |
| **R1 Clean-up** | Remove Retrofit/Moshi and fake features (R-01, R-02, R-12); wording clean-up (R-13, R-14, R-24); minSdk 26; Calculator/Notes flagged Experimental | Builds in Android Studio; no fake controls |
| **R2 Design system** | Code Pack A1–A4: tokens, theme, components, icons, motion, `TransientMessenger` (C) used everywhere | Screens use tokens only; popups 3.5 s |
| **R3 Security fix** | PBKDF2 + migration (R-03), Recents neutral (R-22), lock clears back stack (R-21), auto-lock check | Auth tests pass |
| **R4 Sources and library** | Index in place, `new`/`new2`, thumbnails (R-05, R-08), duration column, Room queries (E), `ScrollStore` (D) | Library works with real data |
| **R5 Video list features** | Length chips/sorting/grouping (6.1), resume UI in list, scroll retention (6.4) | Acceptance 69, 72 |
| **R6 Players** | Code Pack G, H, I: video, audio, photo players with resume, gestures, loop, popups | Acceptance 70, 71, plus v5 §42.9 |
| **R7 Home, settings, polish** | Home redesign, settings pages, motion, cutout/responsive (Section 3), icons | Acceptance 76, 77 |
| **R8 Verification** | Tests (Code Pack K), traceability, Control inventory check, owner device script | Acceptance 78 |

### 11.1 Per-phase prompts (paste one at a time; add `Context: <brain.md>`)
- **R1:** "Phase R1 per v6 §11. Remove Retrofit/Moshi and every simulated online feature, rename misleading wording (R-13, R-14, R-24), set minSdk 26, hide Calculator/Notes covers behind an Experimental flag. Print changed files in full."
- **R2:** "Phase R2. Create ui/theme (Color, Dimens, Motion, Theme), shared components, TransientMessenger and TransientHost from Code Pack A and C, and replace every Snackbar/Toast usage. Show a grep result list of replaced call sites."
- **R3:** "Phase R3. Implement PBKDF2 PinHasher with migration from SHA-256, neutral Recents, lock clears the back stack. Include the unit tests named in v5 §57.1 for PinHasher, LockoutPolicy and AutoLockPolicy."
- **R4:** "Phase R4. Sources new/new2, read-only scan, thumbnails fix (Code Pack J), Room durationMs index, ScrollStore (Code Pack D)."
- **R5:** "Phase R5. Videos by length (Code Pack E), resume chips in list rows, restored scroll and highlight pulse."
- **R6:** "Phase R6. Video, audio and photo players exactly from Code Pack G, H, I, adapted to the repo. One player per sub-response if needed (R6a video, R6b audio, R6c photo)."
- **R7/R8:** as in the table.

### 11.2 Gemini 3.8 Flash working rules (strengthen v5 §48)
1. **Max 12 files or 1,800 lines per response.** If more is needed write `CONTINUE: <files>` and stop.
2. Use **high thinking** for R3, R4, R6; medium for R2, R5, R7; low for wording fixes.
3. **Copy the Code Pack code first, then adapt names.** Do not rewrite it from imagination.
4. After each phase, run a **self-check list**: (a) no `TODO`; (b) every control id of this phase mapped to `file:function`; (c) no hard-coded color/dp; (d) no Indefinite snackbar; (e) no network class imported.
5. When an API is uncertain, write `UNVERIFIED API: <name>` and use the fallback in the Code Pack.
6. When the owner pastes a build error, return only the changed files, in full (v5 §48.5).

---

## 12. Gap check — what else was missing, now covered
| Gap | Where |
|---|---|
| No audit of the existing build | Section 1, Phase R0 |
| Fake/simulated features and unused libraries | R-01, R-02, R-12 |
| Weak PIN hash | R-03 |
| Destructive default import | R-04 |
| Design lacked a token system for the target phone | Sections 3, 4 |
| Popups with no timing rule | 6.3 |
| Scroll loss on return | 6.4 |
| Video length browsing | 6.1 |
| Resume setting and player control | 6.2 |
| Gesture/cutout/corner safety for a punch-hole 20:9 phone | 3.2 |
| Icon inventory | 4.4 |
| Motion rules that are private/local | 4.5 |
| Working reference code for every player | Code Pack G, H, I |
| Test list for the new features | Code Pack K |
| Misleading marketing wording | Section 8 |
