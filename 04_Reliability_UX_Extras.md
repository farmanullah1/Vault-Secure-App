# Private Vault — PART 2B — RELIABILITY, UX POLISH & EXTRA CODE

> **What is in this file:** 25 extra features (X-01…X-25), transitions, haptics, accessibility, performance rules, data-model additions, control inventory, acceptance 79–95, phases R9–R11 and code sections X-A…X-W.
>
> **Reference map (this file belongs to a set of numbered files):** "Part 1" / "Spec v6" / "v6 §N" → **01**. "Part 2" / "Code Pack" (sections A–F) → **02**; (sections G–K) → **03**. "Part 2B" / "X-n" / "2B.n" → **04**. "Part 02", "Part 03", "Part 04", "file 05", "file 06" → the files with those numbers (05 = app foundation code, 06 = screens code). "Part 3" / "v5 §N" / "v5 Appendix" → **07a** (§0–30), **07b** (§31–41), **07c** (§42–49), **07d** (§50–59, Appendix A–B), **07e** (Appendix C–E). "Part 4" / "up_in_till_now" → **08**. Anything that says "attach these files" or "give this entire file" is obsolete: follow **00_START_HERE.md**.
> **Precedence when two files disagree:** 01 > 04 > 05/06 > 02/03 > 07a–e > 08.

---

> **Scope.** Part 2B adds **more reliable features, smoother UI/UX and more reference code** on top of Parts 1 and 2. It never removes anything from them. **Precedence:** Part 1 > Part 2B > Part 2 > Part 3 > Part 4. If Part 2B needs something that conflicts with Part 1 (for example a color or popup duration), Part 1 wins and the builder reports the conflict.
> **Rules that still apply:** offline only (no INTERNET, no new network libraries), no fake or simulated features, popups through `TransientMessenger` (3.5 s / 4 s), every color and dp from tokens, `UNVERIFIED API: <name>` for anything not sure, max 12 files or 1,800 lines per response.
> **Dependencies:** Part 2B adds **no new library**. Everything uses AndroidX, Media3, Room, Coil and Compose that are already in the project. Build-time only helpers (baseline profile) are optional and off by default.

## 2B.1 Why these additions (what makes the app "reliable")

A vault app is used when the user is in a hurry and is not allowed to fail. The additions follow five principles:
1. **Never lose data.** Index-in-place by default, journal for every file operation, DB backup, trash with undo, integrity check.
2. **Never trap the user.** Every error has a clear reason and a next step (Retry, Open with…, Rescan, Skip). The app never shows a blank screen or an endless spinner.
3. **Survive the real phone.** SD card removed or slow, process killed in the background, rotation, low memory, 120 Hz, gesture navigation, corrupt files, 4K/HEVC/MKV files.
4. **Stay private and honest.** Everything local; the panic button is instant; no claim the app cannot keep.
5. **Feel smooth.** Predictable motion, instant feedback (< 100 ms), no jank on first scroll, skeletons instead of spinners.

---

## 2B.2 New reliable features (each real, each with a control id in 2B.5)

| ID | Feature | What it does exactly | Priority |
|---|---|---|---|
| X-01 | **Crash guard and Safe mode** | Records crashes. 3 crashes within 2 minutes → the next launch opens in **Safe mode**: no thumbnail generation, no background scan, no player extras, a banner "Safe mode" with **Diagnostics** and **Exit safe mode** buttons. | P1 |
| X-02 | **Diagnostics screen and local log** | A ring buffer (last 500 lines, no names, no URIs, no PINs) with levels, an "Export log" button that writes a text file to a folder the user picks. Shows app version, Android version, free space, DB size, counts. | P1 |
| X-03 | **Storage watcher (SD card)** | Detects when the SD card is removed, ejected, slow or read-only. Shows a calm full-width banner "SD card not available" with **Retry** and **Open settings**; the library stays visible from the DB with a "Offline" badge on items; playback of an offline item fails with a clear message, not a crash. Re-scans automatically when the card comes back. | P1 |
| X-04 | **Fast scanner (DocumentsContract)** | 5–10× faster than `DocumentFile.listFiles()`; streams results in batches of 200; cancelable; progress "1,240 files · 86 folders"; incremental rescan (only changed `lastModified` or `size`); a **Rescan** and a **Full rescan** action. | P1 |
| X-05 | **Missing-file reconcile** | Items whose file is gone are marked `missing` (not deleted) for 30 days; a "Missing files" screen offers **Locate**, **Remove from library** and **Ignore**. | P1 |
| X-06 | **Database safety** | `PRAGMA integrity_check` on app start (cheap), automatic **rolling DB backup** (keep last 3) before every migration and once per week, "Restore database backup" in Diagnostics. | P1 |
| X-07 | **Backup and restore of library data** | Export a single `.vaultbackup` file (JSON, zipped) with favorites, playlists, bookmarks, resume points, settings (never the PIN hash or media). Import merges it. The user picks the destination with the system file picker. | P2 |
| X-08 | **Trash with auto-purge** | Deleting moves to Trash (index flag; with index-in-place the file stays untouched until purge). Trash auto-empties items older than **30 days** (setting 7/30/90/never) at app start. **Undo** popup 4 s. | P1 |
| X-09 | **Duplicate finder** | Groups by `size` first, then by a **partial hash** (first 1 MB + last 1 MB + size). Shows groups; the user chooses which to keep; the others go to Trash (never silent delete). Runs only on user request, can be cancelled. | P2 |
| X-10 | **Video bookmarks and chapters** | Add a bookmark at the current time with an optional name (long-press the seek bar or a bookmark button). A list under the seek bar jumps to each. Stored in Room. A bookmark marker is drawn on the seek bar. | P1 |
| X-11 | **Subtitle sidecar detection** | When playing `movie.mp4` the player looks for `movie.srt`, `movie.vtt`, `movie.ass` in the same folder (and `Subs/`) and offers them in the subtitles menu. Offset ±0.5 s steps; size, color, position remembered per video. | P1 |
| X-12 | **Audio: equalizer, speed, lyrics** | System `Equalizer` + `BassBoost` (presets saved), speed 0.5–2× with a "keep pitch" switch, local `.lrc` lyrics sidecar shown synchronized. | P2 |
| X-13 | **Frame capture** | A button in the video player saves the current frame as a JPEG into the app's private `captures` folder and adds it to Photos with source "Captures". Uses `MediaMetadataRetriever` at the current position (the saved frame is the nearest keyframe-accurate frame, which is stated in the popup). | P2 |
| X-14 | **Panic button** | A lock icon in every top bar and a **triple-tap on the status area** (setting) instantly: stops playback, locks, clears the back stack, shows the SIM Service cover and removes the Recents snapshot. Takes < 300 ms. | P1 |
| X-15 | **Decoy PIN (optional)** | A second PIN opens an **empty, harmless-looking** library (no import, no settings, no export). It is a convenience, **not** a security boundary, and the Settings text says so. Off by default. | P2 |
| X-16 | **Smart search** | One search box for the whole library: name, folder, type, duration filter words (`>10m`, `<30s`), `fav`, `unwatched`. Recent searches (max 8, clearable, off in Incognito mode). Room query with `LIKE` and an index on name; debounced 250 ms. | P1 |
| X-17 | **Favorites and playlists** | Favorites for every type; audio playlists with reorder (long-press drag), "Add to playlist" and "Play next / Add to queue". | P1 |
| X-18 | **Queue manager (audio and video)** | A bottom sheet lists the queue, drag to reorder, swipe to remove, "Clear queue". | P2 |
| X-19 | **Incognito mode (per session)** | A switch in the top bar. While on: no resume points, no recents, no "last opened", no search history. A small glass chip "Incognito" is visible. Off after lock. | P2 |
| X-20 | **First-run checklist** | A card on Home with 5 real steps (set PIN, enable fingerprint, pick folder, run first scan, choose resume behavior). Each step is checked by real state; the card disappears when done or dismissed. | P1 |
| X-21 | **Audio focus and noisy handling** | Correct focus behavior: pause on calls and other apps, duck for notifications, resume only if it was playing; pause on headphone unplug; never auto-resume after a phone call longer than 30 s. | P1 |
| X-22 | **Error recovery for playback** | Corrupt or unsupported file: show the reason, **Retry**, **Try software decoder**, **Skip to next**, **Open with…**; in a queue, auto-skip after 3 s with a popup; never loop on the same failing item. | P1 |
| X-23 | **Low-memory and battery behavior** | Respects `onTrimMemory`: clears the Coil memory cache and thumbnail queue; "Battery saver" setting reduces blur, shimmer and concurrent thumbnail jobs to 2. | P2 |
| X-24 | **Accessibility** | TalkBack labels on all icons, 48 dp targets, font scale up to 200 %, contrast ≥ 4.5:1 for small text, `reduceMotion` setting and system "Remove animations" respected, haptics setting. | P1 |
| X-25 | **Share-out safety** | Any export or share first shows a dialog "This leaves the vault. Others will see the file name and content." with **Continue** and **Cancel** (not transient). Share uses a `FileProvider`/`ContentResolver` URI, never a public path. | P1 |

If a feature cannot be finished to the standard of this file it is **hidden** and logged as `Deferred` (v5 §0.3). A half-working feature is worse than a missing one.

---

## 2B.3 UX polish specification (smoother, calmer, faster)

### 2B.3.1 Navigation and transitions
| Transition | Animation | Duration |
|---|---|---|
| Cover → PIN | slide up 24 dp + fade | 300 ms |
| PIN → Home (unlock) | cross-fade through black | 300 ms |
| Tab change (Home / Library / Files / Settings) | fade-through (out 90 ms, in 210 ms), content shifts 12 dp | 300 ms |
| Library → Folder / Details | shared axis X (forward: in from right 30 dp + fade; back: reverse) | 300 ms |
| Grid item → Photo viewer | shared element when supported, else scale-in from the item bounds + fade | 300 ms |
| List row → Video player | fade to black 160 ms, then the player controls fade in | 240 ms |
| Bottom sheet | spring up, scrim fades to 60 % | spring |
| Dialog | scale 0.92→1 + fade | 200 ms |
| Back from the player | the list is already at the stored position (Part 1 §6.4); the opened row pulses | 600 ms |
All transitions are skipped (instant or 80 ms fade) when `reduceMotion` is on or "Remove animations" is set (code X-L).

### 2B.3.2 Micro-interactions
1. **Press:** scale 0.97 and ripple, 90 ms (Part 2 A4 `pressable`).
2. **Haptics** (setting Off / Light / Strong): keypad tap (light), wrong PIN (3 short), long-press select (medium), toggle switch (light), delete confirm (strong). One `Haptics` object (X-O).
3. **Selection mode:** long-press enters; the item shrinks to 0.92 and shows a check badge pop (160 ms); a count chip "3 selected" slides down; the action bar slides up in the thumb zone (X-N).
4. **Skeletons:** every list or grid shows shimmer cells (12) until the first page arrives; never a spinner except inside buttons and the scan progress.
5. **Pull to refresh** on the Library triggers an incremental Rescan with a thin top progress line (no popup).
6. **Overscroll and fling:** keep platform stretch overscroll; set `flingBehavior` default.
7. **Number changes** (counts, times): `AnimatedContent` with a 120 ms vertical slide; times use tabular figures so they do not jitter.
8. **Empty states:** one own-drawn vector icon (72 dp, `textTertiary`), a 20 sp title, a 15 sp one-line explanation, one primary button. Each empty state has its own text (list in 2B.3.5).
9. **Error states:** icon, plain reason, one primary action (Retry or Rescan) and one secondary (Details). No jargon, no stack traces.
10. **Progress:** import, scan and export show a bottom sheet with a determinate bar when the total is known, "Cancel", and a 4 s auto-dismiss of the completion popup.

### 2B.3.3 Gestures and ergonomics on a tall phone
- Pull the Library **down from the top** to refresh; **swipe a row left** for "Add to favorites", **right** for "Move to Trash" (with Undo 4 s) — off by default in a Settings switch "Swipe actions" to avoid accidents.
- **Two-finger tap** anywhere in the vault = Panic (Settings switch, off by default).
- **Back gesture** never exits the app from the Home tab unexpectedly: first back shows a 3.5 s popup "Press back again to lock"; the second back locks and returns to the cover.
- Everything important is within the **bottom 60 %**; the top 15 % holds only Back, title, one overflow menu and the lock icon.

### 2B.3.4 Performance rules (what makes it feel instant on 120 Hz)
1. All list/grid items have **stable keys** and `contentType`.
2. State is hoisted; item composables receive **immutable** data classes (`@Immutable`/`@Stable` where needed) and lambdas that are `remember`ed.
3. Read scroll state with `derivedStateOf`; never in the composition body.
4. Coil: request exact cell size, `crossfade(120)`, memory cache 15 % of RAM (10 % in Battery saver), `allowHardware(true)`, disk cache **disabled** for private thumbnails unless the setting "Cache thumbnails" is on (default: app-private cache folder, cleared on "Clear thumbnail cache").
5. Thumbnail generation: max **3** concurrent (2 in Battery saver), cancellable when the cell leaves the screen, black-frame skip, LRU by key.
6. No work in `onDraw`; no allocations in gesture handlers; no `Modifier.blur` on scrolling content (only on panels and only API 31+).
7. Room queries are `PagingSource` or `Flow`, never loaded fully. All disk work on `Dispatchers.IO`; CPU work on `Default`.
8. Startup: the cover is drawn within one frame (no DB access before first draw); the DB opens lazily after the cover is visible; baseline profile optional (X-T).
9. In debug builds enable `StrictMode` (disk and network on main thread = log); in release none.
10. Compose compiler reports are checked once in R10 to find unstable parameters of hot composables.

### 2B.3.5 Text for every empty and error state (use exactly)
| State | Title | Line | Button |
|---|---|---|---|
| No folder chosen | Choose your folder | Pick the folder on your SD card that holds your files. | Choose folder |
| Empty library | Nothing here yet | Files from your chosen folders will appear here after a scan. | Scan now |
| No video in length range | No videos in this range | Try another length. | Show all |
| No search result | No results | Check the spelling or remove a filter. | Clear search |
| SD card offline | SD card not available | Insert the card and try again. | Retry |
| File missing | File not found | It may have been moved or deleted. | Locate |
| Unsupported format | Can't play this file | It uses a format this device cannot decode. | Open with… |
| Scan failed | Scan stopped | Some folders could not be read. | Retry |
| Trash empty | Trash is empty | Deleted items stay here for 30 days. | — |
| Safe mode | Safe mode is on | The app restarted after errors. Some features are paused. | Open Diagnostics |

### 2B.3.6 Accessibility checklist (X-24)
Every `Icon` has `contentDescription` (or `null` when decorative); `Role.Button`, `Role.Switch`, `Role.Tab` set; `semantics { stateDescription }` for toggles; focus order follows reading order; the seek bar exposes `progressBarRangeInfo` and `setProgress`; custom gestures have an on-screen alternative (tap buttons); text scales with `sp`; layouts use `heightIn(min=…)`, never fixed heights for text; contrast checked on `surface2`; color is never the only signal (a "Watched" mark has an icon and text).

---

## 2B.4 Data model additions (Room; bump the DB version and write explicit migrations)

```kotlin
@Entity(tableName = "bookmark", indices = [Index("mediaId")])
data class BookmarkEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val mediaId: Long, val positionMs: Long, val label: String?, val createdAt: Long)

@Entity(tableName = "playlist") data class PlaylistEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val createdAt: Long)
@Entity(tableName = "playlist_item", primaryKeys = ["playlistId", "mediaId"], indices = [Index("mediaId")])
data class PlaylistItemEntity(val playlistId: Long, val mediaId: Long, val position: Int)

@Entity(tableName = "search_recent") data class SearchRecentEntity(@PrimaryKey val query: String, val usedAt: Long)

// media additions (nullable / defaulted so migration is simple):
// isFavorite: Boolean = false, missingSince: Long? = null, partialHash: String? = null, inTrashAt: Long? = null
// Index("type","name"), Index("partialHash"), Index("isFavorite")
```
Migration rule: **never** `fallbackToDestructiveMigration()`. Each version has `Migration(n, n+1)` with `ALTER TABLE … ADD COLUMN …` and a unit test that opens the old schema (`MigrationTestHelper`). Before migrating, copy the DB file (X-06).

---

## 2B.5 Control inventory additions (extends Part 1 §7 and v5 §55)

| ID | Control | Action | Failure behavior |
|---|---|---|---|
| CG-01 | Safe mode banner: Diagnostics / Exit safe mode | opens Diagnostics / clears the flag and restarts the scan | — |
| DG-01 | Diagnostics → Export log | writes a text file to the chosen folder | popup "Couldn't save the log" |
| DG-02 | Diagnostics → Integrity check | runs `PRAGMA integrity_check`, shows OK or problems | offers Restore backup |
| DG-03 | Diagnostics → Restore DB backup | picks one of 3 backups, confirm dialog, restarts | keeps current DB if restore fails |
| SW-01 | SD card banner: Retry | re-checks the volume and scans | stays visible, popup "Still not available" |
| SC-10 | Rescan / Full rescan | incremental / complete scan with progress | Scan failed state |
| SC-11 | Cancel scan | stops within 1 s, keeps partial results | — |
| MF-01 | Missing files: Locate / Remove / Ignore | relinks via file picker / deletes the row / hides | — |
| BK-01 | Export backup | writes `.vaultbackup` | popup with reason |
| BK-02 | Import backup | merges, reports counts | validation error shown |
| TR-01 | Move to Trash + Undo | flag + 4 s Undo popup | — |
| TR-02 | Restore / Delete forever | confirm dialog for delete | — |
| TR-03 | Trash auto-purge setting | 7/30/90/never | — |
| DU-01 | Find duplicates | scan with progress | cancel available |
| DU-02 | Keep one / Trash others | confirm dialog | — |
| BM-01 | Add bookmark | stores time + optional label | duplicate within 2 s ignored |
| BM-02 | Bookmark list tap | seek | missing media handled |
| BM-03 | Delete bookmark | swipe, Undo | — |
| SB-01 | Subtitle menu: sidecar list | loads selected file | popup "Couldn't read subtitles" |
| SB-02 | Subtitle offset − / + | ±500 ms, shown in a chip | clamp ±10 min |
| AU-10 | Equalizer sheet | preset or 5 bands | hidden if the effect is unavailable |
| AU-11 | Speed and keep-pitch | 0.5–2× | — |
| AU-12 | Lyrics view | sync with `.lrc` | "No lyrics" state |
| FC-01 | Capture frame | saves JPEG, popup 3.5 s | "Couldn't capture this frame" |
| PN-01 | Panic button (all top bars) | lock + cover | never fails |
| PN-02 | Two-finger tap panic (setting) | same | — |
| PN-03 | Triple-tap status area (setting) | same | — |
| DP-01 | Decoy PIN setup | stores second PBKDF2 record | PIN must differ from the main PIN |
| SE-01 | Search box | debounced query | no results state |
| SE-02 | Recent searches / clear | list, delete | hidden in Incognito |
| FV-01 | Favorite toggle | updates row | — |
| PL-10 | Playlist create / rename / delete | Room | name required |
| PL-11 | Playlist reorder | drag | — |
| QU-01 | Queue sheet reorder / remove / clear | player queue | — |
| IN-01 | Incognito switch | flags session | resets on lock |
| FR-01 | First-run checklist step | opens the right screen | — |
| SH-01 | Share/export warning dialog | Continue / Cancel | — |
| ER-01 | Playback error: Retry / Software decoder / Skip / Open with | as named | at least one always available |
| BT-01 | Double back to lock | popup + lock | — |
Every row needs a composable and handler name in the report (v5 §59).

---

## 2B.6 Settings registry additions

`safeMode.enabled` (auto) · `diagnostics.logLevel` (INFO) · `storage.watcher.enabled` (true) · `scan.incremental` (true) · `trash.autoPurgeDays` (30) · `backup.dbRollingCount` (3) · `privacy.incognito.default` (false) · `privacy.panic.twoFingerTap` (false) · `privacy.panic.tripleTapStatus` (false) · `privacy.decoyPin.enabled` (false) · `privacy.search.saveRecent` (true) · `player.subtitle.sidecar` (true) · `player.subtitle.sizeSp` (18) · `player.subtitle.color` (WHITE) · `player.subtitle.offsetMs` (0, per video) · `audio.keepPitch` (true) · `audio.eq.preset` (FLAT) · `ui.swipeActions` (false) · `ui.reduceMotion` (system) · `ui.backTwiceToLock` (true) · `perf.thumbnailConcurrency` (3) · `perf.cacheThumbnails` (true).
**Audit rule (Part 1 §9) applies:** each key lists `consumer = file:function`; a key without a consumer is removed.

---

## 2B.7 Acceptance criteria (continue after Part 1 §10 number 78)

79. Three forced crashes in 2 minutes start Safe mode; Exit safe mode restores normal behavior. (X-01)
80. Diagnostics shows a log with no file names, no URIs and no PINs (grep test), and export works. (X-02)
81. Pulling the SD card while browsing keeps the app alive, shows the banner, marks items Offline, and a re-insert re-scans without restart. (X-03)
82. A 20,000-file folder scans without the UI freezing (frame time stays < 32 ms in the list), can be cancelled, and the second scan finishes much faster. (X-04)
83. A deleted file becomes "missing", appears in Missing files, and Locate relinks it. (X-05)
84. A forced corrupt DB (test) is detected, the app offers Restore, and a backup restores the library. (X-06)
85. Backup export then import on a clean install restores favorites, playlists, bookmarks, resume points and settings, and never the PIN. (X-07)
86. Trash with Undo works; items older than the limit are purged on start; with index-in-place the original file is untouched until purge. (X-08)
87. Duplicate finder lists correct groups and never deletes without confirmation. (X-09)
88. Bookmarks are added, shown on the seek bar, jump correctly and survive restart. (X-10)
89. `movie.srt` beside `movie.mp4` is offered automatically; offset changes apply live. (X-11)
90. Panic returns to the cover in < 300 ms from the video player, audio player, photo viewer, settings and a dialog, and the Recents card shows no content. (X-14)
91. Search returns correct results for text, `>10m`, `fav`, and clears recents. (X-16)
92. Playback of a corrupt file shows the error card with at least Retry and Open with…; in a queue it skips automatically; there is no crash and no loop. (X-22)
93. TalkBack can operate unlock, library, video player controls and settings; font scale 2.0 does not clip anything. (X-24)
94. Every transition in 2B.3.1 exists and is disabled by Remove animations. (2B.3.1)
95. First scroll of a 2,000-item grid shows skeletons, then images, with no visible jank on the owner's 120 Hz phone; memory stays below the limit in Battery saver. (2B.3.4)

---

## 2B.8 Extra phases (after R8; R9 may run after R5 if the owner wants reliability earlier)

| Phase | Content | Exit gate |
|---|---|---|
| **R9 Reliability** | X-01, X-02, X-03, X-04, X-05, X-06, X-08, X-21, X-22 (code X-A … X-G, X-Q) | Acceptance 79–84, 86, 92 |
| **R10 UX polish** | 2B.3 transitions, haptics, skeletons, empty/error texts, accessibility, performance rules (code X-L … X-O, X-S, X-T) | Acceptance 93–95 |
| **R11 Extras** | X-07, X-09, X-10, X-11, X-12, X-13, X-14, X-15, X-16, X-17, X-18, X-19, X-20, X-25 (code X-H … X-K, X-P, X-R) | Acceptance 85, 87–91 |

Prompts (paste one at a time with `Context: <brain.md>`):
- **R9:** "Phase R9 per Part 2B. Implement CrashGuard, DiagnosticsLog and the Diagnostics screen, StorageWatcher with banner, the DocumentsContract scanner with incremental rescan, missing-file reconcile, DB integrity check and rolling backup, Trash auto-purge, audio focus behavior and playback error recovery. Copy the code from Part 2B section X-A to X-G and X-Q first, then adapt names. List each control id with file:function."
- **R10:** "Phase R10 per Part 2B. Add navigation transitions, Haptics, shimmer skeletons, empty and error states with the exact texts of 2B.3.5, glass bottom bar, selection bar, PIN screen shake, accessibility fixes and the performance rules. Show a before/after list of changed composables."
- **R11:** "Phase R11 per Part 2B. Add bookmarks, sidecar subtitles, equalizer and lyrics, frame capture, panic button, optional decoy PIN, search with recents, favorites and playlists, queue sheet, incognito, first-run checklist and share warning. One feature group per response."

---

# EXTRA REFERENCE CODE (Part 2B)

> Same rules as Part 2: copy first, adapt imports and names to the repo, mark uncertain APIs `UNVERIFIED API`. Sections are labeled X-A … X-V.

## X-A. Error model, result type and local diagnostics log

```kotlin
package com.example.core

sealed interface AppError {
    val userMessage: String
    data class Storage(val offline: Boolean, override val userMessage: String) : AppError
    data class Permission(override val userMessage: String) : AppError
    data class Media(val canTrySoftware: Boolean, override val userMessage: String) : AppError
    data class Database(override val userMessage: String) : AppError
    data class Unknown(override val userMessage: String = "Something went wrong") : AppError
}

sealed interface Outcome<out T> {
    data class Ok<T>(val value: T) : Outcome<T>
    data class Fail(val error: AppError, val cause: Throwable? = null) : Outcome<Nothing>
}
inline fun <T> runOutcome(map: (Throwable) -> AppError = { AppError.Unknown() }, block: () -> T): Outcome<T> =
    try { Outcome.Ok(block()) } catch (e: CancellationException) { throw e } catch (e: Throwable) { Outcome.Fail(map(e), e) }
```

```kotlin
package com.example.core

/** Local ring-buffer log. NEVER pass names, URIs, paths or PINs. Use ids and counts only. */
object DiagLog {
    enum class Level { DEBUG, INFO, WARN, ERROR }
    private const val MAX = 500
    private val lines = ArrayDeque<String>(MAX)
    private val fmt = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)
    @Volatile var minLevel = Level.INFO

    @Synchronized fun log(level: Level, tag: String, msg: String) {
        if (level < minLevel) return
        if (lines.size == MAX) lines.removeFirst()
        lines.addLast("${fmt.format(Date())} ${level.name.first()}/$tag: ${scrub(msg)}")
    }
    fun i(tag: String, msg: String) = log(Level.INFO, tag, msg)
    fun w(tag: String, msg: String) = log(Level.WARN, tag, msg)
    fun e(tag: String, msg: String, t: Throwable? = null) = log(Level.ERROR, tag, msg + (t?.let { " [${it.javaClass.simpleName}]" } ?: ""))

    /** Defensive scrub: removes anything that looks like a URI or a path. */
    private fun scrub(s: String) = s.replace(Regex("(content|file)://\\S+"), "<uri>").replace(Regex("/storage/\\S+"), "<path>")
    @Synchronized fun snapshot(): List<String> = lines.toList()
    @Synchronized fun text(): String = lines.joinToString("\n")
}
```
Rule: a unit test (`DiagLogScrubTest`) logs `content://x/y` and `/storage/ABCD-1234/new/a.mp4` and asserts neither appears.

## X-B. Crash guard and Safe mode

```kotlin
package com.example.core

class CrashGuard(private val context: Context) {
    private val prefs = context.getSharedPreferences("crash_guard", Context.MODE_PRIVATE)
    private val window = 2 * 60_000L
    private val limit = 3

    fun install() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            runCatching { record(); DiagLog.e("crash", "uncaught", e) }
            previous?.uncaughtException(t, e)
        }
    }
    private fun record() {
        val now = System.currentTimeMillis()
        val list = (prefs.getString("times", "") ?: "").split(",").mapNotNull { it.toLongOrNull() }
            .filter { now - it < window } + now
        prefs.edit().putString("times", list.joinToString(",")).commit()      // commit(): the process is dying
    }
    /** Call once in Application.onCreate AFTER install(). */
    fun shouldEnterSafeMode(): Boolean {
        val now = System.currentTimeMillis()
        val recent = (prefs.getString("times", "") ?: "").split(",").mapNotNull { it.toLongOrNull() }.count { now - it < window }
        return recent >= limit
    }
    fun clear() { prefs.edit().remove("times").apply() }
}

object SafeMode {
    @Volatile var active = false
    val thumbnailsAllowed get() = !active
    val backgroundScanAllowed get() = !active
    val playerExtrasAllowed get() = !active
}
```
`Application.onCreate`: `val g = CrashGuard(this); g.install(); SafeMode.active = g.shouldEnterSafeMode()`. "Exit safe mode" calls `g.clear(); SafeMode.active = false`.

```kotlin
@Composable
fun SafeModeBanner(onDiagnostics: () -> Unit, onExit: () -> Unit) {
    GlassPanel(Modifier.fillMaxWidth().padding(Dimens.EdgeMargin), radius = 16.dp) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Warning, null, tint = VColor.Warning)
                Spacer(Modifier.width(8.dp))
                Text("Safe mode is on", color = VColor.TextPrimary, style = MaterialTheme.typography.titleMedium)
            }
            Text("The app restarted after errors. Some features are paused.", color = VColor.TextSecondary, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Diagnostics", onDiagnostics, Modifier.weight(1f))
                PrimaryButton("Exit safe mode", onExit, Modifier.weight(1f))
            }
        }
    }
}
```

## X-C. Storage watcher (SD card removed, slow or back)

```kotlin
package com.example.storage

enum class StorageState { OK, OFFLINE, READ_ONLY }

class StorageWatcher(private val context: Context, private val scope: CoroutineScope, private val roots: () -> List<Uri>) {
    private val _state = MutableStateFlow(StorageState.OK)
    val state = _state.asStateFlow()
    private var receiver: BroadcastReceiver? = null

    fun start() {
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_MEDIA_MOUNTED); addAction(Intent.ACTION_MEDIA_UNMOUNTED)
            addAction(Intent.ACTION_MEDIA_EJECT); addAction(Intent.ACTION_MEDIA_REMOVED); addAction(Intent.ACTION_MEDIA_BAD_REMOVAL)
            addDataScheme("file")
        }
        receiver = object : BroadcastReceiver() { override fun onReceive(c: Context, i: Intent) { refresh() } }
        ContextCompat.registerReceiver(context, receiver, f, ContextCompat.RECEIVER_EXPORTED)   // system broadcast
        refresh()
    }
    fun stop() { receiver?.let { runCatching { context.unregisterReceiver(it) } }; receiver = null }

    /** Also call from onResume and from the banner's Retry. */
    fun refresh() = scope.launch(Dispatchers.IO) {
        val list = roots()
        if (list.isEmpty()) { _state.value = StorageState.OK; return@launch }
        val readable = list.count { runCatching { DocumentFile.fromTreeUri(context, it)?.let { d -> d.exists() && d.canRead() } == true }.getOrDefault(false) }
        _state.value = when {
            readable == 0 -> StorageState.OFFLINE
            else -> StorageState.OK
        }
        DiagLog.i("storage", "state=${_state.value} roots=${list.size} readable=$readable")
    }
}
```
UI rules: `state == OFFLINE` shows the banner (X-03 text), sets `LocalOffline.current = true`; list rows draw an "Offline" chip; opening an item shows the "File not found / SD card not available" error card instead of the player. When the state flips back to `OK`, call the incremental scan once. `ACTION_MEDIA_*` receivers may not fire on every device, so `refresh()` is also called from `onResume`, before every scan and after every playback error of kind `Storage`.

## X-D. Fast incremental scanner (DocumentsContract)

```kotlin
package com.example.storage

data class ScannedFile(val documentId: String, val uri: Uri, val name: String, val mime: String, val size: Long, val modified: Long, val parentId: String)
data class ScanProgress(val files: Int, val folders: Int, val done: Boolean = false)

class SafScanner(private val resolver: ContentResolver) {
    private val columns = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE, DocumentsContract.Document.COLUMN_LAST_MODIFIED)

    /** Emits batches of media files. Cancel the collecting coroutine to stop (checked every row). */
    fun scan(tree: Uri, onProgress: (ScanProgress) -> Unit = {}): Flow<List<ScannedFile>> = flow {
        val rootId = DocumentsContract.getTreeDocumentId(tree)
        val stack = ArrayDeque<String>().apply { add(rootId) }
        var files = 0; var folders = 0
        var batch = ArrayList<ScannedFile>(200)
        while (stack.isNotEmpty()) {
            currentCoroutineContext().ensureActive()
            val parent = stack.removeLast()
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent)
            val cursor = try { resolver.query(children, columns, null, null, null) } catch (e: Exception) { DiagLog.w("scan", "query failed ${e.javaClass.simpleName}"); null } ?: continue
            cursor.use { c ->
                while (c.moveToNext()) {
                    currentCoroutineContext().ensureActive()
                    val id = c.getString(0); val name = c.getString(1) ?: continue
                    val mime = c.getString(2) ?: ""; val size = if (c.isNull(3)) 0L else c.getLong(3); val mod = if (c.isNull(4)) 0L else c.getLong(4)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) { folders++; if (!name.startsWith(".")) stack.add(id) ; continue }
                    if (name == ".nomedia" || !isMedia(mime, name)) continue
                    files++
                    batch += ScannedFile(id, DocumentsContract.buildDocumentUriUsingTree(tree, id), name, mime, size, mod, parent)
                    if (batch.size >= 200) { emit(batch); batch = ArrayList(200); onProgress(ScanProgress(files, folders)) }
                }
            }
        }
        if (batch.isNotEmpty()) emit(batch)
        onProgress(ScanProgress(files, folders, true))
    }.flowOn(Dispatchers.IO)

    private fun isMedia(mime: String, name: String): Boolean {
        if (mime.startsWith("video/") || mime.startsWith("audio/") || mime.startsWith("image/")) return true
        val ext = name.substringAfterLast('.', "").lowercase()
        return ext in setOf("mkv", "avi", "flv", "ts", "3gp", "wmv", "mpg", "mpeg", "m4a", "opus", "flac", "ogg", "wav", "webp", "heic", "heif")
    }
}
```
```kotlin
class LibraryIndexer(private val scanner: SafScanner, private val dao: MediaDao, private val probe: MediaProbe) {
    /** Incremental: only new or changed rows are written; rows not seen in this scan are marked missing. */
    suspend fun scanSource(source: SourceEntity, full: Boolean, progress: (ScanProgress) -> Unit) {
        val scanStart = System.currentTimeMillis()
        val known = if (full) emptyMap() else dao.signaturesFor(source.id).associateBy { it.documentId }   // documentId -> (size, modified)
        scanner.scan(Uri.parse(source.treeUri), progress).collect { batch ->
            val changed = batch.filter { f -> known[f.documentId]?.let { it.size != f.size || it.modified != f.modified } ?: true }
            if (changed.isNotEmpty()) dao.upsertAll(changed.map { it.toEntity(source.id, scanStart) })
            dao.touchSeen(source.id, batch.map { it.documentId }, scanStart)         // chunked to <= 900 ids per statement (SQLite limit)
        }
        dao.markMissingNotSeenSince(source.id, scanStart, System.currentTimeMillis())   // sets missingSince if null
        probe.enqueueUnknownDurations(source.id)                                         // background, max 2 concurrent (X-23)
    }
}
```
Rules: never delete rows during a scan; if the tree query fails entirely (card offline) **do not mark anything missing** (guard: `if (filesSeen == 0 && storageWatcher.state != OK) return`). `touchSeen` is chunked. `MediaProbe` uses `MediaMetadataRetriever` for duration/width/height with a 2 s timeout per file and writes the result back to Room.

## X-E. Duplicate finder

```kotlin
class DuplicateFinder(private val resolver: ContentResolver, private val dao: MediaDao) {
    data class Group(val ids: List<Long>, val sizeBytes: Long)

    suspend fun find(progress: (Int, Int) -> Unit): List<Group> = withContext(Dispatchers.IO) {
        val candidates = dao.sizeCollisions()                         // SELECT sizeBytes FROM media WHERE sizeBytes > 0 GROUP BY sizeBytes HAVING COUNT(*) > 1
        val groups = ArrayList<Group>()
        var done = 0
        for (size in candidates) {
            ensureActive()
            val items = dao.bySize(size)
            val byHash = items.groupBy { it.partialHash ?: partialHash(it).also { h -> dao.setPartialHash(it.id, h) } }
            byHash.values.filter { it.size > 1 }.forEach { groups += Group(it.map { m -> m.id }, size) }
            progress(++done, candidates.size)
        }
        groups
    }

    /** First 1 MB + last 1 MB + size. Not a cryptographic guarantee; the UI says "Probably identical" and offers a full compare. */
    private fun partialHash(m: MediaEntity): String {
        val md = MessageDigest.getInstance("SHA-256")
        resolver.openInputStream(Uri.parse(m.documentUri))?.use { input ->
            val buf = ByteArray(1 shl 20)
            val n = input.read(buf); if (n > 0) md.update(buf, 0, n)
            if (m.sizeBytes > 2L * buf.size) {
                // skip to the tail without loading the middle
                var toSkip = m.sizeBytes - n - buf.size
                while (toSkip > 0) { val s = input.skip(toSkip); if (s <= 0) break; toSkip -= s }
                val n2 = input.read(buf); if (n2 > 0) md.update(buf, 0, n2)
            }
        }
        md.update(m.sizeBytes.toString().toByteArray())
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
```
UI: groups as expandable cards with thumbnails, a radio "Keep this one" per group (default: the oldest), and one button "Move others to Trash" with a confirm dialog. Never auto-select deletions across groups.

## X-F. Backup and restore of library data (no media, no PIN)

```kotlin
@Serializable data class BackupFile(
    val version: Int = 1, val createdAt: Long,
    val favorites: List<String>,                       // stable key = sourceId:documentId, never a path
    val playlists: List<BackupPlaylist>, val bookmarks: List<BackupBookmark>,
    val resume: List<BackupResume>, val settings: Map<String, String>)
@Serializable data class BackupPlaylist(val name: String, val items: List<String>)
@Serializable data class BackupBookmark(val key: String, val positionMs: Long, val label: String?)
@Serializable data class BackupResume(val key: String, val positionMs: Long, val durationMs: Long, val finished: Boolean)

class BackupManager(private val resolver: ContentResolver, private val repo: LibraryRepository, private val settings: SettingsRepository) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun export(dest: Uri): Outcome<Unit> = withContext(Dispatchers.IO) { runOutcome({ AppError.Storage(false, "Couldn't save the backup") }) {
        val data = BackupFile(createdAt = System.currentTimeMillis(), favorites = repo.favoriteKeys(), playlists = repo.playlistsForBackup(),
            bookmarks = repo.bookmarksForBackup(), resume = repo.resumeForBackup(), settings = settings.exportNonSensitive())
        resolver.openOutputStream(dest, "wt")!!.use { out -> GZIPOutputStream(out).use { it.write(json.encodeToString(data).toByteArray()) } }
    } }

    suspend fun import(src: Uri): Outcome<ImportCounts> = withContext(Dispatchers.IO) { runOutcome({ AppError.Unknown("This isn't a valid backup file") }) {
        val text = resolver.openInputStream(src)!!.use { GZIPInputStream(it).readBytes().decodeToString() }
        val data = json.decodeFromString<BackupFile>(text)
        require(data.version == 1) { "unsupported" }
        repo.mergeBackup(data)                                   // merge, never wipe
    } }
}
```
Uses `kotlinx.serialization`; if that library is not in the project use `org.json.JSONObject` (built into Android) instead — **do not add a new dependency**. `settings.exportNonSensitive()` excludes every key under `security.*`. The settings screen shows counts after an import ("Imported 42 favorites, 6 playlists").

## X-G. Trash, auto-purge and database safety

```kotlin
// MediaDao
@Query("UPDATE media SET inTrashAt = :now WHERE id IN (:ids)") suspend fun moveToTrash(ids: List<Long>, now: Long)
@Query("UPDATE media SET inTrashAt = NULL WHERE id IN (:ids)") suspend fun restore(ids: List<Long>)
@Query("SELECT id FROM media WHERE inTrashAt IS NOT NULL AND inTrashAt < :before") suspend fun expiredTrash(before: Long): List<Long>
@Query("DELETE FROM media WHERE id IN (:ids)") suspend fun deleteRows(ids: List<Long>)
// All library queries add:  AND inTrashAt IS NULL

class TrashManager(private val dao: MediaDao, private val settings: SettingsRepository, private val messenger: TransientMessenger) {
    suspend fun trash(ids: List<Long>) {
        dao.moveToTrash(ids, System.currentTimeMillis())
        messenger.show("${ids.size} moved to Trash", "Undo") { CoroutineScope(Dispatchers.IO).launch { dao.restore(ids) } }
    }
    suspend fun purgeExpired() {
        val days = settings.trashAutoPurgeDays(); if (days <= 0) return
        val ids = dao.expiredTrash(System.currentTimeMillis() - days * 86_400_000L)
        if (ids.isNotEmpty()) { dao.deleteRows(ids.take(900)); DiagLog.i("trash", "purged ${ids.size}") }
    }
}
```
Index-in-place rule: "Delete forever" removes only the **index row** by default. A second, separate, red, confirm-twice action "Also delete the file from the SD card" is the only path that deletes a user's file (`DocumentsContract.deleteDocument`), and it writes an Operation Journal entry first (v5 §14).

```kotlin
class DbGuard(private val context: Context) {
    private val dbName = "vault.db"                                   // use the repo's real name
    fun backupBeforeMigration() = runCatching {
        val src = context.getDatabasePath(dbName); if (!src.exists()) return@runCatching
        val dir = File(context.filesDir, "db_backups").apply { mkdirs() }
        src.copyTo(File(dir, "${System.currentTimeMillis()}.db"), overwrite = true)
        dir.listFiles()?.sortedByDescending { it.name }?.drop(3)?.forEach { it.delete() }   // keep 3
    }
    fun integrityOk(db: SupportSQLiteDatabase): Boolean =
        db.query("PRAGMA integrity_check").use { it.moveToFirst() && it.getString(0).equals("ok", true) }
    fun backups(): List<File> = File(context.filesDir, "db_backups").listFiles()?.sortedByDescending { it.name }?.toList().orEmpty()
    fun restore(file: File): Boolean = runCatching {
        val dst = context.getDatabasePath(dbName); listOf("", "-wal", "-shm").forEach { File(dst.path + it).delete() }
        file.copyTo(dst, overwrite = true); true
    }.getOrDefault(false)
}
```
Call `backupBeforeMigration()` from the Room `Callback.onOpen` only when the stored version differs (or once per week), `integrityOk` after the cover is visible; if false, show the Diagnostics banner "Library data needs repair" (not a crash).

## X-H. Bookmarks (video) with seek-bar markers

```kotlin
@Dao interface BookmarkDao {
    @Query("SELECT * FROM bookmark WHERE mediaId = :id ORDER BY positionMs") fun forMedia(id: Long): Flow<List<BookmarkEntity>>
    @Insert suspend fun insert(b: BookmarkEntity): Long
    @Query("DELETE FROM bookmark WHERE id = :id") suspend fun delete(id: Long)
    @Query("SELECT COUNT(*) FROM bookmark WHERE mediaId = :id AND ABS(positionMs - :pos) < 2000") suspend fun nearby(id: Long, pos: Long): Int
}

suspend fun addBookmark(dao: BookmarkDao, mediaId: Long, pos: Long, label: String?, messenger: TransientMessenger) {
    if (dao.nearby(mediaId, pos) > 0) { messenger.show("Bookmark already here"); return }
    dao.insert(BookmarkEntity(mediaId = mediaId, positionMs = pos, label = label?.takeIf { it.isNotBlank() }, createdAt = System.currentTimeMillis()))
    messenger.show("Bookmark added at ${formatDuration(pos)}")
}
```
Draw markers in `PlayerSeekBar` (Part 2 G7): add a parameter `marks: List<Long>` and inside the `BoxWithConstraints` `marks.forEach { m -> Box(Modifier.offset(x = maxWidth * (m.toFloat() / durationMs) - 1.dp).width(2.dp).height(thick + 6.dp).background(VColor.Warning)) }`. A bookmark sheet lists the marks (time, label, delete by swipe with Undo).

## X-I. Subtitle sidecar finder, SRT/VTT parser and offset

```kotlin
class SubtitleSidecar(private val resolver: ContentResolver) {
    /** siblings: documents in the same folder (already known from the scan, name -> uri). */
    fun find(videoName: String, siblings: Map<String, Uri>): List<Pair<String, Uri>> {
        val base = videoName.substringBeforeLast('.')
        return siblings.filterKeys { n ->
            val ext = n.substringAfterLast('.', "").lowercase()
            ext in setOf("srt", "vtt", "ass", "ssa") && n.substringBeforeLast('.').startsWith(base, ignoreCase = true)
        }.map { it.key to it.value }.sortedBy { it.first }
    }
}

data class Cue(val startMs: Long, val endMs: Long, val text: String)

object SubtitleParser {
    private val time = Regex("(\\d{1,2}):(\\d{2}):(\\d{2})[,.](\\d{1,3})\\s*-->\\s*(\\d{1,2}):(\\d{2}):(\\d{2})[,.](\\d{1,3})")
    fun parse(text: String): List<Cue> {
        val cues = ArrayList<Cue>()
        val blocks = text.replace("\r\n", "\n").removePrefix("﻿").split(Regex("\n{2,}"))
        for (b in blocks) {
            val lines = b.lines().filter { it.isNotBlank() }
            val idx = lines.indexOfFirst { time.containsMatchIn(it) }; if (idx < 0) continue
            val m = time.find(lines[idx])!!.groupValues
            fun ms(h: String, mi: String, s: String, f: String) = h.toLong() * 3_600_000 + mi.toLong() * 60_000 + s.toLong() * 1000 + f.padEnd(3, '0').take(3).toLong()
            val start = ms(m[1], m[2], m[3], m[4]); val end = ms(m[5], m[6], m[7], m[8])
            val body = lines.drop(idx + 1).joinToString("\n").replace(Regex("<[^>]+>"), "").replace(Regex("\\{\\\\[^}]*}"), "")
            if (body.isNotBlank()) cues += Cue(start, end, body)
        }
        return cues.sortedBy { it.startMs }
    }
}

/** Binary search for the active cue; offset shifts the video clock. */
fun activeCue(cues: List<Cue>, positionMs: Long, offsetMs: Long): Cue? {
    val t = positionMs - offsetMs
    var lo = 0; var hi = cues.lastIndex
    while (lo <= hi) { val mid = (lo + hi) ushr 1; val c = cues[mid]
        when { t < c.startMs -> hi = mid - 1; t > c.endMs -> lo = mid + 1; else -> return c } }
    return null
}
```
Read the file as UTF-8, and if more than 2 replacement characters (`�`) appear, retry with `Charsets.ISO_8859_1`. The subtitle overlay (a `Text` with outline) sits above the bottom controls, moves up 72 dp when the controls are visible, and uses the size and color settings. `.ass` is parsed only for plain dialogue lines (`Dialogue:` fields 9+); styling is ignored and the menu says "Basic styling".

## X-J. Audio extras: equalizer, speed with keep-pitch, lyrics

```kotlin
class AudioEffects(private val sessionId: Int) {
    private var eq: Equalizer? = null; private var bass: BassBoost? = null
    val available: Boolean get() = eq != null
    fun attach() { runCatching { eq = Equalizer(0, sessionId).apply { enabled = true }; bass = BassBoost(0, sessionId).apply { enabled = false } }
        .onFailure { DiagLog.w("audio", "effects unavailable") } }
    fun bands(): List<Pair<Int, ShortArray>> = eq?.let { e -> (0 until e.numberOfBands).map { b -> e.getCenterFreq(b.toShort()) / 1000 to e.bandLevelRange } }.orEmpty()
    fun setBand(i: Int, level: Short) { eq?.setBandLevel(i.toShort(), level.coerceIn(eq!!.bandLevelRange[0], eq!!.bandLevelRange[1])) }
    fun setBass(strength: Short) { bass?.apply { enabled = strength > 0; setStrength(strength) } }
    fun release() { runCatching { eq?.release(); bass?.release() } }
    companion object { val PRESETS = mapOf("Flat" to shortArrayOf(0, 0, 0, 0, 0), "Bass" to shortArrayOf(500, 300, 0, 0, 0), "Vocal" to shortArrayOf(-200, 0, 300, 300, 0), "Treble" to shortArrayOf(0, 0, 0, 300, 500)) }
}
// Speed with pitch control (Media3): player.playbackParameters = PlaybackParameters(speed, if (keepPitch) 1f else speed)
```
`bands()` returns the raw device band count (often 5); the UI draws as many sliders as the device reports and **hides the Equalizer button if `available` is false**. The `Equalizer(0, sessionId)` call must use the player's `audioSessionId` (after it is not `C.AUDIO_SESSION_ID_UNSET`).

```kotlin
data class LrcLine(val timeMs: Long, val text: String)
object LrcParser {
    private val tag = Regex("\\[(\\d{1,2}):(\\d{2})(?:[.:](\\d{1,3}))?]")
    fun parse(text: String): List<LrcLine> = text.lineSequence().flatMap { line ->
        val tags = tag.findAll(line).toList(); val body = line.replace(tag, "").trim()
        tags.map { m -> LrcLine(m.groupValues[1].toLong() * 60_000 + m.groupValues[2].toLong() * 1000 + (m.groupValues[3].padEnd(3, '0').take(3).ifEmpty { "0" }).toLong(), body) }
    }.filter { it.text.isNotBlank() }.sortedBy { it.timeMs }.toList()
    fun indexAt(lines: List<LrcLine>, pos: Long): Int = lines.indexOfLast { it.timeMs <= pos }
}
@Composable
fun LyricsView(lines: List<LrcLine>, positionMs: Long, modifier: Modifier = Modifier) {
    val idx = remember(positionMs, lines) { LrcParser.indexAt(lines, positionMs) }
    val state = rememberLazyListState()
    LaunchedEffect(idx) { if (idx >= 0) state.animateScrollToItem((idx - 2).coerceAtLeast(0)) }
    LazyColumn(state = state, modifier = modifier, contentPadding = PaddingValues(vertical = 80.dp)) {
        itemsIndexed(lines) { i, l -> Text(l.text, Modifier.fillMaxWidth().padding(vertical = 8.dp), textAlign = TextAlign.Center,
            color = if (i == idx) VColor.TextPrimary else VColor.TextTertiary,
            style = if (i == idx) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge) }
    }
}
```

## X-K. Panic button, two-finger tap and decoy PIN

```kotlin
class PanicController(private val auth: AuthSession, private val playback: PlaybackStopper, private val nav: AppNavigator, private val activity: () -> Activity?) {
    /** Must finish in < 300 ms: no disk, no network, no dialogs. */
    fun panic() {
        playback.stopAll()                         // video controller release + MediaController.stop()
        auth.lock()                                // clears ScrollStore, incognito, decoy flag, thumbnails policy cache
        nav.resetToCover()                         // popUpTo(0) { inclusive = true }; navigate("cover")
        activity()?.let { a -> a.window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.BLACK))
            if (Build.VERSION.SDK_INT >= 33) a.setRecentsScreenshotEnabled(false) }
    }
}

// Two-finger tap: put at the vault root Box
fun Modifier.twoFingerTapPanic(enabled: Boolean, onPanic: () -> Unit) = if (!enabled) this else pointerInput(Unit) {
    awaitEachGesture {
        val first = awaitFirstDown(requireUnconsumed = false); val t0 = first.uptimeMillis
        var maxPointers = 1
        do { val ev = awaitPointerEvent(PointerEventPass.Initial); maxPointers = max(maxPointers, ev.changes.count { it.pressed })
        } while (ev.changes.any { it.pressed } && ev.changes.first().uptimeMillis - t0 < 350)
        if (maxPointers >= 2) onPanic()
    }
}
```
The two-finger helper never consumes events (so scrolling and the player keep working) and triggers only if two fingers touched and lifted within 350 ms. The triple-tap on the status area is a transparent 24 dp `Box` at the top with `detectTapGestures` counting three taps within 600 ms; it is off by default.

```kotlin
class DecoyGate(private val hasher: PinHasher, private val prefs: SecurePrefs) {
    enum class Result { MAIN, DECOY, WRONG }
    suspend fun check(pin: CharArray): Result = withContext(Dispatchers.Default) {
        val main = prefs.pinRecord(); val decoy = prefs.decoyRecord()
        when { hasher.verify(pin, main) -> Result.MAIN; decoy != null && hasher.verify(pin, decoy) -> Result.DECOY; else -> Result.WRONG }
    }
}
// After DECOY: AuthSession.decoy = true -> repository queries return an empty list, Import/Export/Settings are hidden, a normal-looking empty state is shown.
// The decoy PIN may not equal the main PIN (validated on setup). Both checks always run in similar time (do not short-circuit before computing both) to avoid a timing hint: compute the decoy verification even when MAIN matches.
```
Settings text (exact): "Decoy PIN opens an empty library. It helps in casual situations but does not protect your files."

## X-L. Navigation transitions (Navigation Compose 2.8)

```kotlin
object Nav {
    fun fade(reduce: Boolean) = if (reduce) tween<Float>(80) else tween(240, easing = FastOutSlowInEasing)
}

@Composable
fun VaultNavHost(nav: NavHostController, reduceMotion: Boolean, content: NavGraphBuilder.() -> Unit) {
    val slide = if (reduceMotion) 0 else 30
    NavHost(
        navController = nav, startDestination = "cover",
        enterTransition = { fadeIn(Nav.fade(reduceMotion)) + slideInHorizontally(tween(300)) { slide } },
        exitTransition = { fadeOut(tween(if (reduceMotion) 80 else 160)) },
        popEnterTransition = { fadeIn(Nav.fade(reduceMotion)) },
        popExitTransition = { fadeOut(tween(if (reduceMotion) 80 else 200)) + slideOutHorizontally(tween(300)) { slide } },
        modifier = Modifier.background(VColor.Bg),                       // black behind transitions: no white flash
        builder = content
    )
}
// Specific routes:
// composable("pin", enterTransition = { fadeIn(tween(300)) + slideInVertically(tween(300)) { 24 }}, exitTransition = { fadeOut(tween(300)) })
// composable("video/{id}", enterTransition = { fadeIn(tween(240)) }, exitTransition = { fadeOut(tween(160)) }, popEnterTransition = { fadeIn(tween(160)) })
// Library -> player keeps the library composition alive via the back stack entry, so the ScrollStore position is intact.
```
`reduceMotion = settings.reduceMotion || Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f`. Always set the `NavHost` and the window background to black so there is no white flash on any device.

## X-M. PIN screen with dot fill and shake

```kotlin
@Composable
fun PinScreen(length: Int, entered: Int, error: Boolean, lockedSeconds: Int?, showFingerprint: Boolean,
              onDigit: (Int) -> Unit, onBackspace: () -> Unit, onFingerprint: () -> Unit, onForgot: () -> Unit) {
    val shake = remember { Animatable(0f) }
    LaunchedEffect(error) { if (error) { Haptics.wrong(); for (t in listOf(-8f, 8f, -6f, 6f, 0f)) shake.animateTo(t, tween(44)) } }
    val tall = LocalConfiguration.current.screenHeightDp > 800
    val key = if (tall) Dimens.KeypadLarge else Dimens.Keypad
    Column(Modifier.fillMaxSize().background(VColor.Bg).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = Dimens.EdgeMargin),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.weight(0.22f))
        Text("Enter PIN", color = VColor.TextPrimary, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(24.dp))
        Row(Modifier.offset(x = shake.value.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(length) { i ->
                val filled = i < entered
                val scale by animateFloatAsState(if (filled) 1f else 0.7f, tween(120), label = "dot")
                Box(Modifier.size(14.dp).scale(scale).clip(CircleShape).background(if (error) VColor.Danger else if (filled) VColor.TextPrimary else VColor.OutlineStrong))
            }
        }
        lockedSeconds?.let { Spacer(Modifier.height(16.dp)); Text("Try again in ${it}s", color = VColor.Warning, style = MaterialTheme.typography.bodyMedium) }
        Spacer(Modifier.weight(0.3f))
        val rows = listOf(listOf(1, 2, 3), listOf(4, 5, 6), listOf(7, 8, 9))
        rows.forEach { r -> Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) { r.forEach { d -> Key(d.toString(), key, lockedSeconds == null) { Haptics.tap(); onDigit(d) } } }; Spacer(Modifier.height(16.dp)) }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (showFingerprint) IconKey(Icons.Rounded.Fingerprint, "Use fingerprint", key, onFingerprint) else Spacer(Modifier.size(key))
            Key("0", key, lockedSeconds == null) { Haptics.tap(); onDigit(0) }
            IconKey(Icons.Rounded.Backspace, "Delete", key, onBackspace)       // name UNVERIFIED API: use Icons.AutoMirrored.Rounded.Backspace if needed
        }
        Spacer(Modifier.height(12.dp))
        Text("Forgot PIN?", color = VColor.TextTertiary, style = MaterialTheme.typography.labelSmall, modifier = Modifier.pressable(onForgot).padding(12.dp))
        Spacer(Modifier.height(16.dp))
    }
}
@Composable private fun Key(label: String, size: Dp, enabled: Boolean, onClick: () -> Unit) =
    Box(Modifier.size(size).clip(CircleShape).border(1.dp, VColor.Outline, CircleShape).pressable(onClick, enabled).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Text(label, color = if (enabled) VColor.TextPrimary else VColor.TextTertiary, fontSize = 28.sp) }
@Composable private fun IconKey(icon: ImageVector, desc: String, size: Dp, onClick: () -> Unit) =
    Box(Modifier.size(size).clip(CircleShape).pressable(onClick), contentAlignment = Alignment.Center) { Icon(icon, desc, tint = VColor.TextSecondary, modifier = Modifier.size(28.dp)) }
```
Accessibility: PIN digits are announced as digits but **entered dots are never announced**. Keys are not shuffled by default (a "Randomize keypad" setting is optional).

## X-N. Glass bottom bar, shimmer, empty state, selection bar, section header

```kotlin
data class Tab(val route: String, val label: String, val icon: ImageVector)

@Composable
fun GlassBottomBar(tabs: List<Tab>, current: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    GlassPanel(modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 12.dp).height(Dimens.BottomPill), radius = Dimens.RadiusPill) {
        Row(Modifier.fillMaxSize().selectableGroup(), verticalAlignment = Alignment.CenterVertically) {
            tabs.forEach { t ->
                val sel = t.route == current
                val tint by animateColorAsState(if (sel) VColor.TextPrimary else VColor.TextTertiary, tween(160), label = "tab")
                val scale by animateFloatAsState(if (sel) 1.08f else 1f, Motion.spring(), label = "tabScale")
                Column(Modifier.weight(1f).fillMaxHeight().selectable(sel, role = Role.Tab, onClick = { Haptics.tick(); onSelect(t.route) }),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Icon(t.icon, null, tint = tint, modifier = Modifier.size(28.dp).scale(scale))
                    Text(t.label, color = tint, style = MaterialTheme.typography.labelSmall)
                    Box(Modifier.padding(top = 2.dp).height(3.dp).width(if (sel) 16.dp else 0.dp).clip(RoundedCornerShape(2.dp)).background(VColor.Accent))
                }
            }
        }
    }
}

fun Modifier.shimmer(enabled: Boolean = true): Modifier = if (!enabled) this else composed {
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(1200, easing = LinearEasing)), label = "x")
    background(Brush.linearGradient(listOf(VColor.Surface2, VColor.Surface3, VColor.Surface2), start = Offset(x * 600f, 0f), end = Offset(x * 600f + 400f, 200f)))
}
@Composable fun Skeleton(modifier: Modifier = Modifier.fillMaxSize()) = Box(modifier.clip(RoundedCornerShape(Dimens.RadiusThumb)).shimmer(!LocalBatterySaver.current))
@Composable fun VideoRowSkeleton() = Row(Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin, vertical = 6.dp)) {
    Skeleton(Modifier.size(Dimens.VideoThumbW, Dimens.VideoThumbH)); Spacer(Modifier.width(12.dp))
    Column { Skeleton(Modifier.fillMaxWidth(0.7f).height(16.dp)); Spacer(Modifier.height(8.dp)); Skeleton(Modifier.fillMaxWidth(0.4f).height(12.dp)) } }

@Composable
fun EmptyState(icon: ImageVector, title: String, line: String, actionLabel: String?, onAction: () -> Unit = {}, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, tint = VColor.TextTertiary, modifier = Modifier.size(72.dp))
        Spacer(Modifier.height(16.dp))
        Text(title, color = VColor.TextPrimary, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(line, color = VColor.TextSecondary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        if (actionLabel != null) { Spacer(Modifier.height(24.dp)); PrimaryButton(actionLabel, onAction) }
    }
}

@Composable
fun SelectionActionBar(count: Int, onClose: () -> Unit, onFavorite: () -> Unit, onShare: () -> Unit, onTrash: () -> Unit, modifier: Modifier = Modifier) {
    AnimatedVisibility(count > 0, enter = slideInVertically(Motion.spring()) { it } + fadeIn(), exit = slideOutVertically { it } + fadeOut(), modifier = modifier) {
        GlassPanel(Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 12.dp), radius = Dimens.RadiusPill) {
            Row(Modifier.padding(horizontal = 8.dp).height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                IconAction(Icons.Rounded.Close, "Cancel selection", onClose)
                AnimatedContent(count, transitionSpec = { slideInVertically { -it / 2 } + fadeIn() togetherWith slideOutVertically { it / 2 } + fadeOut() }, label = "count") { c ->
                    Text("$c selected", color = VColor.TextPrimary, style = MaterialTheme.typography.titleMedium) }
                Spacer(Modifier.weight(1f))
                IconAction(Icons.Rounded.FavoriteBorder, "Favorite", onFavorite)
                IconAction(Icons.Rounded.Share, "Share", onShare)
                IconAction(Icons.Rounded.Delete, "Move to Trash", onTrash, tint = VColor.Danger)
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, count: Int? = null, modifier: Modifier = Modifier) =
    Row(modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = VColor.TextSecondary, style = MaterialTheme.typography.labelLarge)
        count?.let { Text("  $it", color = VColor.TextTertiary, style = MaterialTheme.typography.labelSmall) } }
```
`LocalBatterySaver` is a `staticCompositionLocalOf { false }` provided at the root from the setting. The shimmer's infinite transition runs **only while a skeleton is on screen** (it leaves composition when real content arrives).

## X-O. Haptics

```kotlin
object Haptics {
    enum class Level { OFF, LIGHT, STRONG }
    @Volatile var level = Level.LIGHT
    lateinit var view: WeakReference<View>
    private fun go(light: Int, strong: Int) { if (level == Level.OFF) return
        view.get()?.performHapticFeedback(if (level == Level.STRONG) strong else light) }
    fun tap() = go(HapticFeedbackConstants.KEYBOARD_TAP, HapticFeedbackConstants.VIRTUAL_KEY)
    fun tick() = go(HapticFeedbackConstants.CLOCK_TICK, HapticFeedbackConstants.KEYBOARD_TAP)
    fun select() = go(HapticFeedbackConstants.LONG_PRESS, HapticFeedbackConstants.LONG_PRESS)
    fun wrong() { if (level == Level.OFF) return
        val v = view.get() ?: return
        if (Build.VERSION.SDK_INT >= 30) v.performHapticFeedback(HapticFeedbackConstants.REJECT) else v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) }   // REJECT is API 30 (UNVERIFIED API on older)
    fun confirmStrong() { if (level != Level.OFF) view.get()?.performHapticFeedback(if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS) }
}
// Set once in MainActivity: Haptics.view = WeakReference(window.decorView)
```
Uses the view's haptics, so **no VIBRATE permission is needed** and the system "touch feedback" setting is respected.

## X-P. Smart search with query parsing

```kotlin
data class SearchQuery(val text: String, val minMs: Long?, val maxMs: Long?, val onlyFav: Boolean, val onlyUnwatched: Boolean, val type: MediaType?)

object SearchParser {
    private val dur = Regex("([<>])\\s*(\\d+)\\s*(s|m|h)", RegexOption.IGNORE_CASE)
    fun parse(raw: String): SearchQuery {
        var s = raw.trim(); var min: Long? = null; var max: Long? = null
        dur.findAll(s).forEach { m ->
            val n = m.groupValues[2].toLong() * when (m.groupValues[3].lowercase()) { "s" -> 1000L; "m" -> 60_000L; else -> 3_600_000L }
            if (m.groupValues[1] == ">") min = n else max = n
        }
        s = dur.replace(s, " ")
        val words = s.split(Regex("\\s+")).filter { it.isNotBlank() }.toMutableList()
        val fav = words.removeAll { it.equals("fav", true) || it.equals("favorite", true) }
        val unw = words.removeAll { it.equals("unwatched", true) }
        var type: MediaType? = null
        words.removeAll { w -> when (w.lowercase()) { "video", "videos" -> { type = MediaType.VIDEO; true }; "photo", "photos" -> { type = MediaType.PHOTO; true }; "audio", "music" -> { type = MediaType.AUDIO; true }; else -> false } }
        return SearchQuery(words.joinToString(" "), min, max, fav, unw, type)
    }
}
// DAO: ... WHERE (:text = '' OR name LIKE '%' || :text || '%' ESCAPE '\') AND (:type IS NULL OR type = :type)
//        AND (:minMs IS NULL OR durationMs > :minMs) AND (:maxMs IS NULL OR durationMs < :maxMs) AND (:fav = 0 OR isFavorite = 1) ...
// Escape % and _ in the user's text before binding. Debounce 250 ms in the ViewModel: query.debounce(250).distinctUntilChanged().flatMapLatest{...}.
```

## X-Q. Playback error mapping, auto-recover and audio focus

```kotlin
data class PlayerError(val category: String, val message: String, val canTrySoftware: Boolean, val canRetry: Boolean = true, val canOpenExternally: Boolean = true)

fun mapError(e: PlaybackException, offline: Boolean): PlayerError = when {
    offline -> PlayerError("storage", "SD card not available", false)
    e.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND -> PlayerError("missing", "File not found. It may have been moved or deleted.", false)
    e.errorCode == PlaybackException.ERROR_CODE_IO_NO_PERMISSION -> PlayerError("permission", "No access to this file. Choose the folder again.", false)
    e.errorCode in setOf(PlaybackException.ERROR_CODE_DECODER_INIT_FAILED, PlaybackException.ERROR_CODE_DECODING_FAILED, PlaybackException.ERROR_CODE_DECODING_FORMAT_EXCEEDS_CAPABILITIES) ->
        PlayerError("decoder", "This device can't decode this video in hardware.", true)
    e.errorCode in setOf(PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED, PlaybackException.ERROR_CODE_PARSING_MANIFEST_MALFORMED, PlaybackException.ERROR_CODE_DECODING_FORMAT_UNSUPPORTED) ->
        PlayerError("format", "Can't play this file. It may be damaged or use an unsupported format.", true)
    else -> PlayerError("unknown", "Playback stopped unexpectedly.", true)
}

class ErrorRecovery(private val player: ExoPlayer, private val messenger: TransientMessenger, private val scope: CoroutineScope) {
    private val failed = HashSet<String>()
    /** Call from onPlayerError. Returns true when handled by auto-skip. */
    fun onError(mediaId: String, err: PlayerError): Boolean {
        failed += mediaId
        if (player.mediaItemCount > 1 && player.hasNextMediaItem() && player.nextMediaItemIndex.let { idx -> player.getMediaItemAt(idx).mediaId !in failed }) {
            messenger.show("Skipped a file that couldn't play")
            scope.launch { delay(3000); player.seekToNextMediaItem(); player.prepare(); player.play() }
            return true
        }
        return false                                                      // show the error card (Retry / Software decoder / Open with…)
    }
}
```
Audio focus: build the player with `setAudioAttributes(attrs, /* handleAudioFocus = */ true)` (Part 2 G2) so Media3 pauses on loss and ducks on transient loss. Extra rule: record `wasPlayingBeforeLoss`; on `AUDIOFOCUS_GAIN` after a **permanent** loss do **not** auto-resume; after a transient loss shorter than 30 s resume automatically (Media3 does this for `TRANSIENT`). A phone call longer than 30 s ends with the player paused. `setHandleAudioBecomingNoisy(true)` pauses on unplug (already in G2).

## X-R. Frame capture

```kotlin
class FrameCapture(private val context: Context, private val messenger: TransientMessenger, private val captureDir: File) {
    suspend fun capture(videoUri: Uri, positionMs: Long): Outcome<File> = withContext(Dispatchers.IO) {
        runOutcome({ AppError.Media(false, "Couldn't capture this frame") }) {
            val r = MediaMetadataRetriever()
            try {
                r.setDataSource(context, videoUri)
                val bmp = r.getFrameAtTime(positionMs * 1000, MediaMetadataRetriever.OPTION_CLOSEST) ?: error("no frame")
                captureDir.mkdirs()
                val out = File(captureDir, "capture_${System.currentTimeMillis()}.jpg")
                out.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) }
                bmp.recycle(); out
            } finally { runCatching { r.release() } }
        }
    }
}
// After success: index the file as PHOTO with source "Captures" and show the popup "Frame saved to Captures" (3.5 s) with the action "View".
// The saved frame is the nearest decodable frame to the current time (noted in the Info sheet). Captures live in the app's private folder, not in the public gallery.
```

## X-S. Accessibility and reduce-motion helpers

```kotlin
val LocalReduceMotion = staticCompositionLocalOf { false }

@Composable
fun rememberReduceMotion(settingOverride: Boolean): Boolean {
    val ctx = LocalContext.current
    return remember(settingOverride) {
        settingOverride || Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

fun Modifier.a11yToggle(label: String, on: Boolean) = semantics { contentDescription = label; stateDescription = if (on) "On" else "Off"; role = Role.Switch }

fun Modifier.a11ySeek(position: Long, duration: Long, onSeek: (Long) -> Unit) = semantics {
    progressBarRangeInfo = ProgressBarRangeInfo(position.toFloat(), 0f..duration.toFloat().coerceAtLeast(1f))
    setProgress { target -> onSeek(target.toLong()); true }
    contentDescription = "Seek bar, ${formatDuration(position)} of ${formatDuration(duration)}"
}
```
Apply `a11ySeek` to `PlayerSeekBar`. Provide `LocalReduceMotion` at the root and use it in every `tween`/`spring` helper (`Motion.standard(reduce)`).

## X-T. Performance: memory pressure, thumbnail limiter, optional baseline profile

```kotlin
class ThumbLimiter(maxConcurrent: Int) { private val sem = Semaphore(maxConcurrent)
    suspend fun <T> run(block: suspend () -> T): T = sem.withPermit { block() } }

class MemoryGuard(private val imageLoader: coil.ImageLoader) : ComponentCallbacks2 {
    override fun onTrimMemory(level: Int) {
        if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) imageLoader.memoryCache?.clear()
        if (level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE) DiagLog.w("mem", "trim complete")
    }
    override fun onConfigurationChanged(c: Configuration) {}
    @Deprecated("") override fun onLowMemory() { imageLoader.memoryCache?.clear() }
}
// Application.onCreate: registerComponentCallbacks(MemoryGuard(imageLoader))
```
```kotlin
// Coil 2 ImageLoader (adapt to the repo's Coil version)
ImageLoader.Builder(context)
    .memoryCache { MemoryCache.Builder(context).maxSizePercent(if (batterySaver) 0.10 else 0.15).build() }
    .diskCache(null)                                                  // private thumbnails: no shared disk cache unless the setting is on
    .crossfade(120).allowHardware(true).respectCacheHeaders(false)
    .build()
```
Optional baseline profile (build-time only, no runtime dependency): add module `:baselineprofile` generated with the AGP baseline profile template; keep it **off** unless the owner asks, because it adds build complexity. Cold-start target on the owner's phone: first frame of the cover < 400 ms.

## X-U. Added tests (each asserts behavior)

| Test | Proves |
|---|---|
| `DiagLogScrubTest` | URIs and paths never appear in the log |
| `CrashGuardTest` | 3 crashes in 2 min → safe mode; 2 crashes → not; old crashes expire |
| `SafScannerTest` (Robolectric `ContentProvider` fake) | files and folders found, `.nomedia` and dot folders skipped, batches of 200, cancellation stops quickly |
| `LibraryIndexerTest` | unchanged files are not rewritten; a removed file is marked missing; offline scan marks nothing missing |
| `DuplicateFinderTest` | same-size different content → not a group; identical → group; large file tail hashing |
| `TrashManagerTest` | trash, undo, purge after N days, "delete forever" only removes the row |
| `DbMigrationTest` (`MigrationTestHelper`) | each version migrates without data loss |
| `DbGuardTest` | keeps 3 backups; restore replaces DB and removes wal/shm |
| `BackupManagerTest` | export → import on empty DB restores lists; PIN and `security.*` never exported; invalid file → error |
| `SubtitleParserTest` | SRT with BOM, CRLF, tags; VTT with dots; overlapping cues; offset shifts `activeCue` |
| `LrcParserTest` | multiple tags per line, missing hundredths, ordering |
| `SearchParserTest` | `>10m <30s fav video beach` parsed correctly; `%` and `_` escaped |
| `ErrorRecoveryTest` | failed item is never retried in a queue; skip happens after 3 s |
| `PanicControllerTest` | stops playback, locks, clears ScrollStore, resets navigation (fakes), completes < 300 ms |
| `DecoyGateTest` | MAIN / DECOY / WRONG; decoy equal to main is rejected; both verifications always run |
| `TransitionsTest` (Compose UI) | with reduce motion, all durations ≤ 80 ms |
| `A11yTest` (Compose UI) | every `IconAction` has a content description; seek bar exposes range info |
| `ScrollRestoreAfterErrorTest` | opening a corrupt video, Back → list position unchanged |

## X-V. Owner's device checklist (run on the Infinix 6.78" phone; paste results into the next chat)

1. **Cold start:** cover visible instantly; no white flash; punch-hole not covered; edges ≥ 16 dp.
2. **120 Hz:** scroll the 2,000-item photo grid fast; no stutter; skeletons then images.
3. **SD card:** open a video, pull the card (or unmount in system settings), see the banner, no crash; re-insert, items return without restarting.
4. **Panic:** from the video player in landscape, two-finger tap (if enabled) or the lock icon returns to the cover instantly; check the Recents card is blank.
5. **Resume:** watch 2 minutes, Back → list at the same place with the row highlighted; reopen → chip "Resume from 2:00?" then auto-resume in 4 s.
6. **Length chips:** counts match the real files; a 45-minute video appears only in "20–60 min".
7. **Popups:** every message disappears in about 3.5 s; Undo in about 4 s.
8. **Corrupt file:** rename a text file to `.mp4` inside the folder; the app shows "Can't play this file" with Open with… and never crashes.
9. **Gestures:** gesture navigation and 3-button navigation both work; the player's left/right edge swipes do not trigger Back.
10. **Accessibility:** TalkBack on, unlock, open a video, pause, seek; font size at maximum; nothing is cut off.
11. **Battery saver setting on:** no blur, fewer animations, thumbnails still load.
12. **Backup:** export a backup, clear app data, restore it, favorites and resume points return, the PIN does not.

## X-W. Updated "Gap check" for Part 2B

| Gap found | Added in |
|---|---|
| App could crash-loop with no way out | X-01 / X-B Safe mode |
| No visibility when something goes wrong | X-02 / X-A Diagnostics log |
| SD card removal could freeze or crash | X-03 / X-C |
| Slow scanning of big folders | X-04 / X-D |
| Deleted files silently disappearing | X-05 missing files |
| Database corruption or bad migration | X-06 / X-G DbGuard |
| Lost favorites and resume points after reinstall | X-07 / X-F |
| Accidental deletion | X-08 Trash and Undo, double-confirm for real file delete |
| Duplicate files wasting SD space | X-09 / X-E |
| Long videos hard to navigate | X-10 bookmarks / X-H |
| Missing subtitles beside the video | X-11 / X-I |
| Basic audio features | X-12 / X-J |
| Needing to hide instantly | X-14 / X-K Panic |
| Finding things fast | X-16 / X-P Search |
| Corrupt or unsupported media | X-22 / X-Q |
| Phone calls and other apps interrupting audio | X-21 / X-Q audio focus |
| Not accessible | X-24 / X-S |
| Janky first scroll | 2B.3.4 and X-T |
| Share leaks | X-25 |
