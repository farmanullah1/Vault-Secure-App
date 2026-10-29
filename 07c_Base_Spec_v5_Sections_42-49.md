# Private Vault — PART 3c — BASE MASTER SPECIFICATION v5, sections 42–49

> **What is in this file:** Canonical video player (MX-style), thumbnails, source folders new/new2, navigation and buttons, perfection pack, build flavors, builder protocol for Gemini, gap audit.
>
> **Reference map (this file belongs to a set of numbered files):** "Part 1" / "Spec v6" / "v6 §N" → **01**. "Part 2" / "Code Pack" (sections A–F) → **02**; (sections G–K) → **03**. "Part 2B" / "X-n" / "2B.n" → **04**. "Part 02", "Part 03", "Part 04", "file 05", "file 06" → the files with those numbers (05 = app foundation code, 06 = screens code). "Part 3" / "v5 §N" / "v5 Appendix" → **07a** (§0–30), **07b** (§31–41), **07c** (§42–49), **07d** (§50–59, Appendix A–B), **07e** (Appendix C–E). "Part 4" / "up_in_till_now" → **08**. Anything that says "attach these files" or "give this entire file" is obsolete: follow **00_START_HERE.md**.
> **Precedence when two files disagree:** 01 > 04 > 05/06 > 02/03 > 07a–e > 08.

---

## 42. Video Player: Canonical Specification (MX-style interaction model)

### 42.0 Scope and ground rules
- This section merges **three** descriptions you supplied (the player reference notes, the loop options, and the detailed "MX Player-style" brief) into **one** specification. **Where it differs from the wireframe or gesture list in Section 12.2, this section wins.**
- The goal is to **replicate the interaction model, layout logic and gesture map** that people know from MX Player: a lightweight, immersive, full-screen, gesture-driven player. The app must **not** use MX Player's name, logo, icons, strings, code or other assets, and must not imply any affiliation. All visuals are original.
- Features that need the internet (online subtitles, network streaming, casting) are built **only** in the optional `connected` flavor (Section 47). Items that rest on vendor marketing claims or cannot be delivered honestly are listed in 42.8.
- Status of each feature is tracked with the Section 0.4 vocabulary; nothing is described as working until it has been tested on a device.

### 42.1 Visual design and layout

**Principles:** minimalist, dark, never distracting. **The UI is hidden during playback and appears only on interaction (a tap).** Controls fade after about 3 seconds of inactivity (setting: 2 / 3 / 5 / 10 s / never; default 3 s). They do **not** auto-hide while the user drags the seek bar, a menu or sheet is open, or Touch/Kids Lock is active (where only the unlock affordance can appear).

**Colors**
- **Player surface and overlays:** pure black `#000000` by default (best contrast and battery on OLED) or very dark gray `#0A0A0A` (setting "Player background").
- **Accent** (progress bar fill, thumb, active icons): default **white `#FFFFFF`**, optional themes **blue `#4FA3FF`, red `#FF5252`, yellow `#FFD54F`**, and a custom color. The accent never reduces contrast below 4.5:1 against the scrim.
- **Scrims:** top gradient from 60 % black to transparent over 112 dp; bottom gradient from 70 % black to transparent over 144 dp, so white text stays legible on bright video.

**Top bar (header), 56 dp plus the status-bar inset**

| Zone | Content | Priority |
|---|---|---|
| **Left** | **Back arrow**: returns to the file browser / folder view the user came from | P1 |
| **Center** | **Video file name**, one line; **scrolls (marquee) when too long** or truncates with an ellipsis (setting "Title: Scroll / Truncate / Hidden"); a minimal display is allowed | P1 |
| **Right (action cluster, in this order)** | **Decoder chip (Auto / HW / SW)** · **Audio track** (only when there is more than one track) · **Subtitles (CC)** · **Kids Lock (padlock)** · **Picture-in-Picture** · **More (⋮)** | P1 for Subtitles/PiP/Kids Lock/More; P2 for Decoder chip and Audio track |

- **Narrow screens:** when the cluster does not fit (width < 360 dp or font scale > 1.3), buttons move into **More (⋮)** in this order: Decoder chip, Audio track, PiP, Subtitles; **Kids Lock and More stay longest**.
- **More (⋮) menu contents:** Audio track · Subtitle selection · **Playback speed** · **Display modes (aspect ratio)** · Equalizer · Sleep timer · Loop options · Bookmarks · Screenshot (saved into the vault) · **File info** · **Rename · Delete (to trash) · Share · Open file location** (42.4-E) · Player settings · Open with another player.

**Bottom bar (footer), 72 dp portrait / 64 dp landscape (plus the navigation inset)**
1. **Progress row:** **current time** at the left, a **scrubbable progress bar with a draggable thumb** in the center, **total duration** at the right ("04:12" … "12:45", tabular numerals; tapping the total toggles remaining time). The bar is **thick enough to touch easily**: 6 dp by default (4 / 6 / 8 / 10 dp in settings), growing to 12 dp while dragging, with a 16 dp thumb (24 dp when active) and a 48 dp touch height. **Style: Flat or Material** (setting). It shows read-ahead/buffered progress when the player reports buffering, and **thumbnail previews while dragging** (Section 43).
2. **Primary controls row, centered, below the progress bar:** **Previous** · **Rewind 10 s** · **Play/Pause (72 dp, the largest control)** · **Fast-forward 10 s** · **Next**. The rewind/forward step follows the configurable seek step (5 / 10 / 15 / 30 s) and the icon label updates. Previous/Next jump to the previous or next video in the current folder or queue.

**Right-edge quick actions (a vertical rail, vertically centered, 48 dp buttons with 8 dp gaps)**
- **Aspect ratio:** cycles **Fit to Screen → Stretch → Crop (Fill) → 100 %** (plus 16:9, 4:3, 21:9 in the long-press menu); shows a label for each change.
- **Screen rotation lock, independent of the system auto-rotate setting:** cycles **Auto → Portrait → Landscape → Locked to current**. It never changes system settings.
- **Loop / Repeat:** cycles Off → Repeat one → Loop all (long-press opens the loop sheet, 42.2).
- **Touch Lock:** disables touches until a long-press unlock (Kids Lock is the stronger, padlock version in the top bar, 42.4-D).
- In **portrait** the rail becomes a horizontal row of chips, right-aligned just above the progress bar, so it does not cover the picture. A **left-handed mode** mirrors the rail.

**HUD (heads-up display) overlays.** When a gesture runs, a small **semi-transparent HUD** (55 % black, 16 dp radius) appears **on the side of the gesture** and nothing else opens:
- **Right side:** vertical **volume** slider with percentage and a speaker icon. **Left side:** vertical **brightness** slider with a sun icon.
- **Center, above the finger:** **seek preview** with the target time and jump ("+00:15", "−00:10") and a thumbnail.
- **Zoom** ("Zoom 150 %"), **speed** ("2.0×" during long-press), and **subtitle** ("Position", "Sync +0.2 s", "Size 120 %") HUDs. HUDs fade 600 ms after the gesture ends.

**Portrait (vertical) mode**
- **Screen fit:** the video scales to the screen width; depending on its aspect ratio (for example 16:9) **black bars appear above and below (letterboxing)**.
- **Compact controls:** the top and bottom bars are compressed horizontally (see 42.5).
- **Aspect/zoom:** a **double-tap on the center third** or a **two-finger drag/pinch** quickly toggles Fit / Stretch / Crop / 100 % to remove black bars at the cost of cropping the sides.

**Landscape (horizontal) mode**
- **Full-screen canvas:** the video fills the whole screen, using the maximum display area (edge-to-edge, behind cutouts when "Use cutout area" is on).
- **Spaced controls:** the bottom bar spreads across the wider view with even gaps (at least 8 dp) between Play/Pause, the seek bar, Subtitles, Audio and Rotation.
- **Edge gestures for thumb control:** dragging vertically along the **left edge** adjusts brightness and along the **right edge** adjusts volume.

### 42.2 Loop options (complete set)

| Option | Behavior |
|---|---|
| **Off (default)** | When the video finishes, playback stops and an **end card (Replay · Next (if any) · Back)** appears. No online recommendations (the default build is offline). |
| **Loop single (Repeat one)** | Repeats the current video from start to finish **indefinitely** (`REPEAT_MODE_ONE`, no reload, no flicker). |
| **Loop all (Repeat playlist)** | Plays the queue (current folder, playlist, album or filtered list) and **automatically restarts from the first video after the last** (`REPEAT_MODE_ALL`). Works with shuffle. |
| **A-B loop (custom section repeat)** | Tap **A** to set the start and **B** to set the end on the seek bar; only that section repeats. Markers sit on the bar and can be dragged; **±0.1 s fine-tune** buttons; **Clear** removes them. Ideal for tutorials, music practice and sports analysis. Seeking outside the section pauses the A-B loop (chip shows "A-B paused"; tap to resume). |
| **Counted loop (repeat N times)** | Repeats the current video **N times** (2×, 3×, 5×, 10×, or custom 1–99) with a badge "Loop 2/5". After the last repeat **playback stops** (default) or continues to the next video (option). Can also count A-B section repeats. |

- **Bottom/rail button:** tap cycles Off → Repeat one → Loop all; long-press opens the sheet with A-B and Counted loop. Icons: dimmed repeat = Off; repeat-one with "1" = single; accent repeat = all; badges "N×" and "A-B" when active. Off/Single/All are exclusive; A-B and Counted loop modify Loop single.
- Loop mode is remembered per video with a global default (Section 33.1). Sleep timer and "stop after this video" win over looping; headphone-disconnect and phone-lock pauses stop the loop without auto-resuming (Section 33.5).

### 42.3 Gesture and touch-event model (the core interaction)
The screen is a **control surface**. The gesture layer must be precise, so recognition uses explicit pixel and velocity thresholds.

**Canonical gesture map**

| Gesture | Zone | Action and feedback |
|---|---|---|
| **Single tap** | Anywhere | Show/hide the UI |
| **Double-tap** | Left and right thirds | Jump **backward/forward by a configurable number of seconds** (5 / 10 / 15 / 30, default 10) with ripple and a cumulative counter |
| **Double-tap** | Center third | Toggle **Fit ↔ Crop** with a label (removes black bars) |
| **Horizontal swipe** | **Anywhere** (except when starting on subtitles) | **Seek (scrub)**; a **preview overlay with the target time appears above the user's finger**, plus the jump amount and a thumbnail |
| **Vertical swipe** | **Left half** | **Screen brightness** with a **dead-zone threshold** so accidental drags do nothing; left HUD slider; window brightness only, restored on exit |
| **Vertical swipe** | **Right half** | **Media volume** with the same dead zone; right HUD slider; boost rules in 42.4-C |
| **Pinch** | Anywhere | **Zoom in/out** of the video frame (1×–4×) with snap points at Fit, Crop and 100 % and a label on release |
| **Two-finger pan** | Anywhere (when zoomed) | **Zoom and pan**: lets the user crop or fill the screen for different aspect ratios (for example a 21:9 movie on a 16:9 phone). With one finger while zoomed, drag pans instead of seeking |
| **Two-finger tap** | Anywhere | Reset zoom to Fit |
| **Long-press** | Anywhere | Temporary **2× speed** while held; slide up/down to fine-tune; release returns |
| **Subtitle scroll (horizontal drag)** | Starting on the subtitle text | **Resync subtitle timing** (± ms, HUD "Sync +0.2 s") |
| **Subtitle drag (vertical)** | Starting on the subtitle text | **Reposition subtitle text** up/down |
| **Subtitle pinch** | On the subtitle text | **Change subtitle text size** |

**Touch-event handling: thresholds (defined once in a `GestureConfig` and unit-tested with synthetic touch input)**

| Concept | Rule |
|---|---|
| **Touch slop** | `ViewConfiguration.scaledTouchSlop` (about 8 dp). Movement below it keeps the touch a **tap / long-press candidate**. |
| **Tap** | Release inside the slop before the long-press timeout. A single tap is confirmed after the double-tap timeout (300 ms) so it never fires before a double-tap. |
| **Double-tap** | Second tap within **300 ms** and within the double-tap slop (about 100 dp) of the first. |
| **Long-press** | Held at least **400 ms** (system long-press timeout) inside the slop. |
| **Scroll / drag** | Starts when displacement exceeds the slop. **Axis lock:** if |dx| > 1.5·|dy| the gesture is horizontal (seek); if |dy| > 1.5·|dx| it is vertical (brightness/volume); otherwise it stays undecided until it resolves. |
| **Dead zone** | Vertical gestures change brightness/volume only after **24 dp** of accumulated vertical travel; the value then changes in proportion to travel (full screen height = full range), with a sensitivity setting (Low / Medium / High). |
| **Fling** | Release velocity ≥ the system minimum fling velocity and at least 1,500 dp/s. A horizontal fling may jump by one seek step if "Fling to seek" is on (default off); a fling while zoomed pans with inertia; vertical flings are ignored. |
| **Multi-touch** | A second pointer cancels any single-finger gesture and starts pinch/two-finger pan if it moves more than 3 % scale or 8 dp together. |
| **System gesture zones** | The **outer 24 dp at both edges is ignored** so the system back gesture always works; the seek bar declares system-gesture-exclusion rectangles. |
| **Palm rejection** | Touches with a very large contact size are ignored. |

- **One gesture per touch sequence.** When the screen is locked, **every gesture is disabled.**
- Every gesture has a **visible equivalent control** (buttons, sliders, and the subtitle sheet with ± step buttons) and each gesture can be switched off in Settings → Player → Gestures. Haptic ticks mark the ends of brightness/volume ranges and zoom snap points.

### 42.4 Playback engine, formats and feature set

**A. Core playback and performance**

| Feature | Requirement and honest notes | Priority |
|---|---|---|
| **Engine** | Media3/ExoPlayer, local files only in the default build | P1 |
| **Containers** | MP4, MKV/WebM (Matroska), MPEG-TS/PS, FLV, 3GP, MOV, OGG and others the pinned Media3 version supports. **AVI is not supported by Media3's built-in extractors.** Offer "Open with another player", and optionally a **compatibility engine** (for example an LGPL libVLC build) behind a setting, accepting the larger APK and licence duties. Never claim AVI support unless that engine is built and tested. | P1 / AVI engine P3 |
| **Codecs** | H.264, H.265/HEVC, VP9, AV1 and others **depend on the device's hardware decoders** (and optional software decoder extensions). The app shows the real reason when a codec is unsupported. | P1 |
| **Hardware acceleration and multi-core decoding** | Default to the platform's hardware (MediaCodec) decoders for **low battery use and smooth HD/4K where the device supports it**; threading is handled by the underlying decoder. **No performance percentages are promised**; verify 4K on named devices and record it in the support matrix. | P1 |
| **Decoder toggle (Auto / HW / SW)** | Auto = default selection; **HW** restricts to hardware-accelerated decoders; **SW** prefers software decoders (software-only codec selection on Android 10+, or the optional FFmpeg extension). Switching restarts the decoder at the same position. Shows "Not available on this device" when no decoder exists for a mode. **"HW+" is vendor-specific and has no standard equivalent, so it is not offered.** | P2 |
| **Seamless handoff** | The player opens from the file browser with a **shared-element transition** from the thumbnail; the thumbnail is shown as the first frame while a **pre-created player instance prepares in the background**, so there are **no loading spinners or separate launches** for local files (a subtle ring appears only if preparation exceeds 300 ms). | P1 |
| **Playback memory** | Remembers and **automatically resumes the last position for every video** (Room). Setting: Auto-resume / Ask / Start over. Ignored below 10 s and after 95 % (marked watched). Optionally remembers per-video audio track, subtitle track, speed, aspect/zoom. | P1 |

**B. Subtitles**

| Feature | Requirement and honest notes | Priority |
|---|---|---|
| **Formats** | **SRT, WebVTT, SSA/ASS (basic styling), TTML** and **embedded tracks in MKV/MP4**; bitmap tracks (PGS/DVB) where the pinned Media3 version supports them. **VobSub (`.idx/.sub`), `.smi`, MicroDVD `.sub` and `.txt` need custom parsers** and are P3 until implemented and tested. The tested list is recorded in the media-support matrix. | P1 for SRT/VTT/embedded; ASS P2; others P3 |
| **Load and switch** | Load an external file (system picker), **auto-detect a sidecar file with the same base name in the same folder**, and **switch between embedded tracks**. | P1 |
| **Customization** | **Font style, size, color, outline, background shade, position** and **sync delay**. | P2 |
| **Gestures** | Scroll to resync, drag up/down to reposition, pinch to resize (42.3), each with an equivalent control in the subtitle sheet. | P2 |
| **Online subtitle search** | Requires the internet and a third-party service | `connected` flavor only (Section 47) |

**C. Audio management**

| Feature | Requirement and honest notes | Priority |
|---|---|---|
| **Multiple audio tracks** | List with language and codec; tracks the device cannot decode (for example some AC-3/DTS variants) are greyed with the reason. | P2 |
| **Volume boost up to 200 %** | `LoudnessEnhancer`, clearly labeled with a hearing-safety warning; **resets to 100 % at every app start and whenever headphones disconnect (Section 33.2)**. | P2 |
| **A/V sync adjustment** | Offset the audio against the video (**±5 s, 50 ms steps**) for poorly muxed files, with a live HUD. Implement with a custom audio delay in the pipeline; **if it cannot be made reliable on the pinned Media3 version, mark `Deferred` with the reason** rather than shipping a slider that does nothing. | P2 |
| **Equalizer** | System `Equalizer`, `BassBoost`, `Virtualizer` on the player's audio session with presets **Flat, Bass Boost, Vocal, Treble**; **hidden when the device lacks the effects**. Also used by the audio player. | P2 |

**D. Privacy, security and screen modes**

| Feature | Requirement and honest notes | Priority |
|---|---|---|
| **Touch Lock** | Disables all touches and hides the controls; the lock icon reappears for 2 s on any tap and a **long-press** unlocks. | P1 |
| **Kids Lock** | A stronger lock for children: uses Android **screen pinning** (`startLockTask()`, after the system's confirmation unless the device is managed), **consumes touch input, the Back key and the volume keys**, and shows a tiny hint. It unlocks only with a **deliberate, complex gesture**: **hold the bottom-right corner for 2 s, then tap the four corners clockwise within 6 s** (alternative: draw a custom pattern). **Honest limits:** Android controls the power button and the system's own exit (holding Back + Overview ends pinning), so a child can still turn the screen off, and the app **never claims it is child-proof**. The phone-lock rule still pauses the video when the screen turns off. | P2 |
| **Privacy folder** | The whole app is the private vault. The player **plays hidden-folder files without revealing their location** (see E). | P1 |

**E. Integration with the file manager**

- **File information** (More → File info): name, **resolution, video/audio codecs, container, bitrate, frame rate, duration, size**, dates, index/hidden status. **Full paths are hidden by default** (setting "Show file paths", off); location is shown only as the source name (for example `new`) and a relative folder.
- **Actions inside the player:** **Rename** (updates the index and the resume memory), **Delete** (to trash with an Undo snackbar; permanent delete needs re-authentication), **Share** (temporary content URI with the "leaves the vault" prompt), **Open file location** (opens the in-app Files screen at that folder, never a raw path).
- **Hidden files:** files in hidden folders (including `.nomedia` sources) play like any other without exposing the path in the UI, the notification, the title bar or the recents list.

**F. Background play and Picture-in-Picture:** see 42.6.

### 42.5 Controls by width (responsive)
- **≥ 600 dp or landscape:** all controls visible; the rail is vertical on the right; speed chip, subtitle and audio buttons sit in the bottom bar.
- **360–599 dp portrait:** compact bars; the rail becomes a horizontal chip row above the progress bar; Decoder chip and Audio move into ⋮.
- **< 360 dp or font scale > 1.3:** the bottom row keeps only Previous · Play/Pause · Next; Rewind/Forward, loop, aspect and rotation move to ⋮ or the chip row. Nothing clips or overlaps; touch targets stay ≥ 48 dp; gesture zones are **fractions of the screen** (thirds, halves) plus dp thresholds, so they scale with the device.

### 42.6 Background playback, Picture-in-Picture and phone lock
- **"When leaving the player" (Home, Recents or another app):** Pause (**default**, most private) · **Picture-in-Picture** · **Background audio** · Stop.
- **Picture-in-Picture (Android 8.0+):** native PiP with aspect ratio taken from the video, a source-rect hint for a smooth transition, and **Play/Pause, Previous, Next actions in the PiP window**. Enter automatically when the user leaves (on Android 12+ using auto-enter; on 8–11 from `onUserLeaveHint`), hide all overlays in PiP, and restore the full player on return. **Off by default for privacy** because the window stays visible over other apps. PiP **closes and pauses when the phone locks or the app session locks.**
- **Background play:** audio continues when the user leaves the app, via a foreground `MediaSessionService` with a **neutral notification** (no title by default).
- **Conflict with your phone-lock rule (kept):** when the phone is locked, everything except **music audio** pauses. Video audio playing in the background therefore **pauses on phone lock** unless "Allow video audio to continue when the phone is locked" is turned on (default **off**). Music from the Audio section continues.
- The headphone-disconnect stop + mute rule and the precedence list (Section 33.5) apply to every mode.

### 42.7 Customizable UI and sizing
**Player settings (all real, all in the registry):**

| Setting | Options (default first) |
|---|---|
| Show top bar | On / Off (when off, gestures and a tap-to-reveal still work) |
| Show bottom bar | On / Off |
| Theme accent | White / Blue / Red / Yellow / Custom |
| Player background | Black / Dark gray |
| Progress bar thickness | 6 dp / 4 / 8 / 10 |
| Progress bar style | Material / Flat |
| Title display | Scroll / Truncate / Hidden |
| Seek step | 10 s / 5 / 15 / 30 |
| Controls auto-hide | 3 s / 2 / 5 / 10 / Never |
| Button size | Normal / Small / Large |
| Left-handed rail | Off / On |
| Time display | Total / Remaining |
| Gesture toggles and sensitivity | Brightness, volume, seek, double-tap, pinch, subtitle gestures; Low / Medium / High |
| Show file paths | Off / On |
| When leaving the player | Pause / PiP / Background audio / Stop |

**Sizing tokens (extends Section 34.3):** top bar 56 dp; bottom bar 72 dp portrait / 64 dp landscape; icon buttons are a 24 dp icon in a 48 dp target with 8 dp gaps; Play/Pause 72 dp; Rewind/Forward 56 dp; Previous/Next 48 dp; chips 36 dp high; time text 14 sp tabular; HUD text 16 sp; 1 dp glass borders from Section 34.2. Landscape widens gaps instead of enlarging controls.

### 42.8 Network features and what is not adopted

| Item from your briefs | Decision | Reason |
|---|---|---|
| **Online subtitle search/download** | `connected` flavor only (Section 47) | Needs INTERNET and a third-party service; sends data off the device |
| **Network URL streaming** | `connected` flavor only | Needs INTERNET |
| **Casting to TV / Chromecast** | `connected` flavor only | Needs network access and exposes content on the local network |
| "HW+" decoder mode | Not offered | Vendor-specific; no standard equivalent |
| "First player with multi-core decoding / up to 70 % smoother" | Not adopted | Marketing claim; the spec forbids unverified performance claims |
| Volume "30 instead of 15" | Replaced | Device-specific scale; a labeled 200 % loudness boost is used |
| `.smi`, MicroDVD `.sub`, `.txt`, VobSub | P3 | Need custom parsers |
| AVI container | Optional compatibility engine (P3) or external player | Not supported by Media3 built-ins |
| "End-screen recommendations" | Replaced by an end card | No network, no recommendations |
| Disabling **all** hardware buttons in Kids Lock | Not possible | Android controls power/system exit; see 42.4-D |

### 42.9 Acceptance criteria for the video player (numbered across the whole spec)
37. The loop control offers **Off, Loop single, Loop all, A-B and Counted loop (N×)**; the button cycles Off → One → All and long-press opens A-B/count; when Off, the end card (Replay · Next · Back) appears.
38. Counted loop stops after exactly N repeats (or continues to the next video per the setting) and shows "n/N"; A-B markers can be set, dragged, fine-tuned and cleared.
39. The UI is hidden during playback, appears on tap, fades after about 3 s with a gradient scrim; portrait letterboxes with compact bars; landscape is full-screen with an evenly spaced bottom bar.
40. The top bar, progress row (current time, scrub bar, total), primary controls (Previous, Rewind, Play/Pause, Forward, Next) and the right-edge rail (aspect, rotation lock, loop, touch lock) match 42.1 and collapse correctly at every width in the layout matrix.
41. Gestures follow 42.3 (double-tap seek, center double-tap Fit↔Crop, horizontal scrub with preview above the finger, brightness left, volume right with a dead zone, pinch zoom with two-finger pan, subtitle gestures); thresholds live in one tested `GestureConfig`; the outer 24 dp edges never conflict with the system back gesture; each gesture has a visible equivalent control.
42. HUD overlays appear on the side of the gesture without opening the full controls.
43. Volume boost returns to 100 % on headphone disconnect and on the next launch; the equalizer is hidden when the device lacks the effects.
44. In the default `privacy` build, online subtitle search, network streaming and casting are absent (hidden, not dead) and the manifest has **no INTERNET permission**; the optional `connected` flavor follows Section 47.
45. **Touch Lock** blocks every touch until a long-press unlock; **Kids Lock** uses screen pinning, consumes Back and volume keys, unlocks only with the complex gesture, and is described honestly as not child-proof.
46. **Playback memory** resumes each video's last position (per the setting) and ignores the first 10 s and the last 5 %.
47. **File actions in the player** work: File info (resolution, codecs, size, container), Rename, Delete to trash with Undo, Share with warning, Open file location in-app; **paths are hidden by default**, including for hidden-folder files.
48. **Customizable UI settings** (top/bottom bar visibility, accent, background, bar thickness and style, title mode, seek step, auto-hide, button size, left-handed mode) all take effect.
49. **PiP** (Android 8.0+) works with Play/Pause/Previous/Next actions, is off by default, and closes and pauses on phone lock; **"When leaving the player"** behaves as chosen.
50. The **media-support matrix** lists the formats, codecs and subtitle types actually tested on named devices; AVI, VobSub, `.smi`, `.txt` and MicroDVD are **not claimed** unless implemented and tested.

### 42.10 Phase placement
Phase 6 (P1): layout, scrim and auto-hide, bars and rail, HUDs, gesture layer with thresholds, loop Off/One/All, aspect modes, rotation lock, Touch Lock, playback memory, seamless handoff, file info and actions, sidecar subtitles. Phase 8 (P2): counted loop, A-B loop, decoder toggle, subtitle styling and gestures, audio tracks, A/V sync, equalizer, volume boost, sleep timer, Kids Lock, PiP, background audio, customization settings. Phase 10 (P3): extra subtitle formats, compatibility engine, `connected` flavor.

---

## 43. Thumbnails & Media Previews (every section)

### 43.1 Requirement
Thumbnails appear **in every section and list**: **Photos, Videos, Audio (album art), Files and folders, Albums, Favorites, Trash, Search results, "Recently added" and "Continue watching/listening" carousels, the Intruder log, the Duplicate finder, the Import preview, Storage dashboard rows, the video seek-bar preview (Section 42.1) and the player handoff (Section 42.4-A).** Video thumbnails are the first priority: **in the current build they do not show.**

### 43.2 Why video thumbnails fail (find and fix these causes)

| # | Likely cause | Fix |
|---|---|---|
| 1 | Files in a `.nomedia` folder are **not in MediaStore**, so system thumbnail APIs (`MediaStore.Video.Thumbnails`, `ContentResolver.loadThumbnail` for MediaStore URIs) return nothing | **Generate thumbnails from the file itself**, never from MediaStore |
| 2 | A SAF **tree URI** is passed to the decoder instead of a **document URI** | Build `DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)` and open that |
| 3 | The persisted URI permission is missing or lost, and the `SecurityException` is swallowed | Verify `takePersistableUriPermission`; surface "Access needed" and log the sanitized error category |
| 4 | The image loader has no video-frame support for `content://` document URIs, or frame extraction runs on the main thread | Use a dedicated `VideoThumbnailFetcher` (Coil `Fetcher` + stable `Keyer`) on a background dispatcher |
| 5 | `MediaMetadataRetriever` returns `null` for some codecs (for example 10-bit HEVC) or at an unlucky timestamp (black first frame) | Try several timestamps; fall back to a Media3 frame extractor; finally show a typed placeholder with a Retry |
| 6 | The cache key includes the volatile URI string or grant, so every launch misses the cache | Key = hash(source id + document id + file size + last-modified + size variant + mode) |
| 7 | Requests are cancelled by list recomposition, or too many run at once | Per-item stable keys, a priority queue and bounded concurrency (43.4) |

Record the actual root cause(s) in `TECHNICAL_DECISIONS.md` and add a regression test.

### 43.3 Pipeline
`Request(item, size variant)` → **memory cache** (LRU, sized to ~15 % of the heap) → **disk cache** (`cacheDir/thumbs`, WebP/JPEG, **256 px and 512 px variants**) → **generator** → **typed placeholder**.

| Type | Generator |
|---|---|
| **Photo** | Sampled decode with `inSampleSize` / `ImageDecoder` at target size, **EXIF orientation applied**, first frame of GIF/animated WebP, HEIC/AVIF where the device decodes them; never decode full resolution for a grid cell |
| **Video** | `MediaMetadataRetriever.getScaledFrameAtTime(...)` (API 27+; `getFrameAtTime` + scale below) with `OPTION_CLOSEST_SYNC`. **Default position:** 10 % of the duration (about 1 s for clips under 10 s). **Skip near-black frames** (mean luma < 12) by trying 25 % and 50 %. Setting "Video thumbnail position": Auto / Start / 10 % / Middle. Fallback to a Media3 frame extractor, then the placeholder |
| **Audio** | Embedded artwork (`embeddedPicture`) → `cover.jpg` / `folder.jpg` in the same folder → generated gradient with the track initials (stable per title) |
| **Folder / Album** | Mosaic of up to four child thumbnails (1×1 or 2×2) with an item-count badge |
| **Intruder photo** | The stored JPEG scaled down (only when thumbnails are not hidden) |

- **Badges on thumbnails:** video duration pill, resume progress line, favorite star, format badges (GIF, HDR, 4K), "Missing" greyed state.
- Thumbnails are generated **lazily and in the background**; nothing blocks the UI; each Room row keeps `thumbState` (`NONE | OK | FAILED`), `thumbFailReason` (sanitized category) and an attempt counter (stop retrying after 3 automatic attempts; the user can **Retry**).

### 43.4 Scheduling and performance
- Load **visible items first**, prefetch about two screens ahead, cancel requests for items scrolled off, and **de-duplicate** identical in-flight requests.
- **Bounded concurrency:** videos `min(cores / 2, 3)`, photos up to 4, audio art up to 4. Pause generation during heavy scans or when the battery is below 15 % (unless the user overrides).
- Optional **"Pre-generate thumbnails after a scan"** (only while charging, **off by default**) for very large libraries.
- Thumbnails are written only to the **app cache** (never to the SD card), capped at 512 MB by default (256 MB / 512 MB / 1 GB / 2 GB), excluded from backups, and cleared by Reset app.

### 43.5 States and placeholders
- **Loading:** skeleton shimmer at the exact cell size (no layout shift).
- **Failed:** a typed icon (video/photo/audio) with a small **Retry**; long-press → Details shows the sanitized reason ("Codec not supported", "File unreadable", "Access needed").
- **Hidden** (43.6): a clean typed icon tile with the file extension.

### 43.6 Hide thumbnails (privacy setting)
**Settings → Privacy → Thumbnails** with three modes:

| Mode | Behavior |
|---|---|
| **Show** (default) | Thumbnails as described above |
| **Blur until tapped** | Thumbnails are generated but drawn heavily blurred; tap/long-press reveals one item for a few seconds |
| **Hide** | **No thumbnails are generated or shown anywhere**: grids, lists, carousels, folder mosaics, the seek-bar preview, the player handoff image and embedded art are replaced by typed icons; the existing cache is **purged** when this mode is chosen (after a confirmation) |

- **Per-section overrides:** Photos, Videos, Audio and Files can each use their own mode (for example hide only Photos).
- Related options: "Clear thumbnail cache on lock", "Rebuild thumbnails", "Thumbnail quality" (Data saver / Standard / High), "Thumbnail shape" (Square / Original aspect / Rounded), "Video thumbnail position".
- Changing the mode takes effect immediately without a restart.

### 43.7 Settings registry rows (Section 36)
`thumbnails_mode` (enum Show/Blur/Hide; default Show) · `thumbnails_mode_photos|videos|audio|files` (enum Inherit/Show/Blur/Hide; default Inherit) · `thumbnail_quality` (Standard) · `thumbnail_shape` (Square) · `video_thumb_position` (Auto) · `thumbnail_cache_limit_mb` (512) · `pregenerate_thumbnails` (false) · `clear_thumbnails_on_lock` (false).

### 43.8 Acceptance criteria
51. **Video thumbnails show** for MP4, MKV and WebM files in `.nomedia` source folders on the target device, including 4K and HEVC files where the device can decode them; failures show a typed placeholder with a working Retry and a reason.
52. Thumbnails appear in **every** list named in 43.1 (Photos, Videos, Audio, Files/folders, Albums, Favorites, Trash, Search, carousels, Intruder log, Duplicates, Import preview, seek-bar preview).
53. **Settings → Privacy → Thumbnails** offers Show / Blur / Hide with per-section overrides; **Hide generates nothing, purges the cache and replaces every thumbnail (including previews and embedded art) with typed icons.**
54. Thumbnail generation never runs on the main thread, respects the concurrency limits, survives rapid scrolling without jank, and reuses the disk cache across launches.
55. The cache is bounded, lives in `cacheDir`, is cleared by "Clear cache" and Reset app, and is not backed up.
56. A regression test covers the root cause found for the missing video thumbnails (43.2) and a test covers Hide mode.

---

## 44. Source Folders: `new` and `new2`

### 44.1 Requirement
The SD card holds **two media folders**, **`new`** and a second folder named **`new2`**. The user puts some media in `new` and some in `new2` (using any file manager) and the app indexes **both**, shows them in one combined library, and can filter by source. More sources can be added later (up to 8).

### 44.2 Granting access (Storage Access Framework)
Android 11+ does **not** allow selecting the SD card root, so the app supports two ways:
- **Option A (recommended): choose the parent folder that contains `new` (and `new2`).** One grant covers both. The app lists its children, recognizes **`new`** and **`new2`** by name, and, if `new2` does not exist, offers **"Create new2"** (`createDirectory` inside the granted parent) and, after the user's confirmation, adds the `.nomedia` marker (Section 14.8).
- **Option B: add each folder separately** ("Add source" → pick `new`, then "Add source" → pick `new2`). Use this when the folders sit directly in the SD card root: the app cannot create `new2` in the root, so it tells the user to create it with a file manager and then add it.
- Persist each grant (`takePersistableUriPermission`); if a grant is lost, only that source shows **Access needed** and the other keeps working.

### 44.3 Source model (Room)
`SourceEntity(id, label, treeUri, folderName, enabled, hideState[PRESENT|ABSENT|UNKNOWN], state[OK|ACCESS_NEEDED|MISSING|READ_ONLY], lastScanAt, itemCount, totalBytes)`; `MediaEntity.sourceId` references it. The first-run wizard pre-creates two source **slots labeled `new` and `new2`** (labels are editable). A file that exists in both sources is two items (never merged by name).

### 44.4 Manage Sources screen (Settings → Storage → Sources; also from Home)
- A card per source: label, folder name, **status chip**, counts per type (photos/videos/audio), total size, last scan, **.nomedia: present / absent**.
- Per-source actions: **Scan now**, **Enable/Disable** (excluded from the library but not deleted), **Hide from gallery** (creates `.nomedia` after confirmation, never overwrites an existing one), **Verify**, **Rename label**, **Re-grant access**, **Remove source** (removes only the index entries; **never deletes files**).
- Global actions: **Add source**, **Create folder** (inside a granted parent), **Scan all**.
- A source that is missing or read-only never blocks the other; the library clearly marks items from an unavailable source as "Unavailable".

### 44.5 Behavior in the rest of the app
- **Library filters:** chips **All · new · new2** (and any added source) in Photos, Videos, Audio and Files; the selection is remembered per section.
- **Import / Copy / Move:** the destination picker lists the sources; Move between `new` and `new2` uses the verified protocol (Section 14.5) and updates albums, favorites and resume data.
- **Trash:** each source keeps its own `.pv_trash/` (Section 14.7); the Trash screen merges them.
- **Search, smart collections, thumbnails and statistics** work across all enabled sources.
- **Scanning** runs per source with its own progress and cancellation; a failed scan of one source does not erase the other's index.
- **Gallery visibility checklist** (Section 15) reports `.nomedia` per source.

### 44.6 Acceptance criteria
57. After granting the parent folder (or each folder), media in **both `new` and `new2`** appears in Photos, Videos and Audio, and the source filter chips narrow the list correctly.
58. If `new2` is missing, the app offers to create it (when it has a parent grant) or explains how to create it; creating it never touches existing files.
59. Each source has its own status, grant, scan, enable/disable, hide-from-gallery state and removal; **removing a source never deletes media**.
60. One source being unavailable (card change, revoked grant) shows "Access needed" for that source only; the other source and the existing index keep working.

---

## 45. Navigation, Buttons & UX (native Android navigation)

### 45.1 Navigation map and Back rules

| Screen | System Back / back arrow does |
|---|---|
| Cover ("SIM Service") | Closes the app (no authentication needed) |
| Authentication | Returns to the cover |
| Post-auth panel | Returns to the cover |
| **Vault Home** | **Lock and exit** (default), or "double-Back to exit", or "ask" (setting "Back on Home") |
| Library tab / Files / Settings root | Returns to Home |
| Photos / Videos / Audio grid | Returns to Library; if a filter, search or selection is active, Back first clears it |
| **Selection mode** | Clears the selection |
| **Search** | Closes search, then clears the query |
| Photo viewer / Audio player | Returns to the previous list at the **same scroll position** |
| **Video player** | Exits the player (or enters PiP / background audio per "When leaving the player", Section 42.6) |
| Bottom sheets, dialogs, menus | Dismiss only the top-most one |
| Kids Lock | **Back is consumed** (Section 42.4-D) |
| Jobs/Activity sheet | Collapses |

- **Nothing in the back stack may expose private screens after the session locks:** the stack is cleared back to the cover on lock, and a process restart always returns to the cover.

### 45.2 Native Android navigation
- **Predictive back** (Android 13+): set `android:enableOnBackInvokedCallback="true"` and use the Compose predictive-back APIs, so the back gesture shows the preview animation (screen peel, player shrinking back to its thumbnail).
- **Edge-to-edge everywhere** with transparent status and navigation bars; content respects insets and cutouts; contrast scrims behind system bar icons; works with **gesture navigation and 3-button navigation**.
- **System gesture exclusion:** the player's outer 24 dp, the seek bar and sliders declare exclusion rectangles so they never fight the back gesture.
- **Single-task entry**, `onNewIntent` handled, state restored with `SavedStateHandle`/`rememberSaveable` (never past authentication), orientation changes and multi-window handled without recreating playback.
- **Recents:** neutral title and snapshot (Section 9.10); optional "Exclude from Recents" (off by default).
- **No exported components** except the launcher activity; no custom URL schemes or deep links into the vault; "Open with" intents from other apps are **not accepted** unless the user enables "Open external files in the player" (off by default) and they still require authentication.
- Media notification, PiP actions and the lock-screen controls follow Section 42.6 and 33.

### 45.3 Bottom navigation and top bars
- **Bottom bar (compact):** four destinations, **Home · Library · Files · Settings**, as a floating glass pill (64 dp, 16 dp margins) with icons and labels; the **selected item is clear by shape and weight, not color alone**; a **badge** appears on Settings for an unseen intruder alert; reselecting a tab **scrolls to top**; each tab **keeps its own back stack and scroll state**; the bar hides on scroll down and returns on scroll up, and is hidden in players and viewers. **Navigation rail** on medium/expanded widths (Section 34.5).
- **Library** uses a segmented control or tabs for **Photos · Videos · Audio** at the top, with the source chips (Section 44.5) beneath.
- **Top bars:** collapsing large title on list screens, consistent action order **Search · Sort · View · More**, a **contextual selection bar** (count, Select all, actions), and an expandable search field with recent searches.
- **Breadcrumb bar** in Files with tappable segments and a "Up" button.

### 45.4 Buttons and controls system

| Level | Use | Style |
|---|---|---|
| **Primary** | The one main action per screen | Filled, accent gradient, 52 dp |
| **Secondary** | Alternative actions | Outlined, 48 dp |
| **Tertiary** | Low-emphasis actions | Text, 48 dp target |
| **Destructive** | Delete, empty trash, reset | Red outline or fill, always confirmed |

- Every button has **default / pressed / focused / disabled / loading** states (a spinner replaces the label while working; the button stays the same size), ≥ 48 dp targets, a ripple, a light haptic tick, and a **long-press tooltip for icon-only buttons**.
- **Placement conventions:** confirm on the right, cancel on the left; primary action at the bottom of sheets and dialogs; the extended FAB **"Import"** opens a speed dial (**Import files · Create folder · Scan sources**).
- **Selection mode:** a **bottom action bar** (Share, Favorite, Add to album, Move, Trash, More) slides up; drag-to-select and "Select range".
- **Undo:** snackbars with **Undo** for trash, move, favorite and rename; they sit above the bottom bar and never cover primary actions.
- **Swipe actions** on list rows (favorite, trash) with an equivalent button; **pull-to-refresh** triggers a rescan.
- **Hardware keyboard / D-pad:** logical focus order, visible focus rings, shortcuts on tablets and desktop mode (Space, ←/→, F, M, Delete, Ctrl+A).

### 45.5 UX flows
- **Onboarding:** short, skippable, with a progress stepper (PIN → auto-lock → permissions → sources `new`/`new2` → scan), and a **"Test your unlock"** step.
- **Activity center:** one place showing running **scans, imports, copies and thumbnail jobs** with progress, speed, **Pause / Cancel / Retry** and a results summary.
- **Global search** across all enabled sources with filters and recent searches (clearable).
- **Contextual tips:** one-time, dismissible coach marks for gestures and selection (never blocking).
- **Microcopy:** short, calm and **honest** (never "secure" or "encrypted" unless true), with a next step in every error (Section 38).
- **Transitions:** shared-element from thumbnail to viewer/player, fade-through between tabs, spring-based and reduced when "Remove animations" is on.
- **Empty and error states** follow Section 7.7 and 38.

### 45.6 Settings navigation
Grouped, **searchable** settings with a clear hierarchy (Security · Privacy · Storage & Sources · Library · Player · Appearance · Permissions · Advanced · About), a **"Reset this section to defaults"** action, a **permission status card**, and unavailable options shown with a reason (Section 36).

### 45.7 Accessibility of navigation
TalkBack announces the screen title on navigation; focus returns to the item that opened a screen when going back; back arrows mirror in RTL; selection state is spoken; all gestures have buttons; font scale up to 200 % never clips tabs or buttons.

### 45.8 Acceptance criteria
61. The Back behavior in 45.1 is implemented and tested for every listed screen, including selection mode, search, sheets, the player and Kids Lock.
62. **Predictive back** works on Android 13+; the app runs correctly with **gesture navigation and 3-button navigation**, edge-to-edge, with no content hidden behind system bars or cutouts.
63. The bottom bar/rail keeps per-tab state, scrolls to top on reselect, shows the intruder badge, and hides in players and viewers.
64. The button system (levels, states, 48 dp targets, tooltips, haptics, Undo snackbars, FAB speed dial, selection action bar) is used consistently on every screen.
65. The **Activity center** shows real progress for scans, imports, copies and thumbnail jobs with working Pause/Cancel/Retry.
66. After the session locks or the process restarts, the back stack never exposes a private screen; no component other than the launcher activity is exported.

---

## 46. Perfection Pack: More Options & Polish

### 46.1 Owner testing fix list (apply to an existing build first)

| # | Issue or request | Where specified |
|---|---|---|
| 1 | **Video thumbnails not showing; add thumbnails everywhere; add a hide-thumbnails setting** | Section 43 |
| 2 | **Add the second folder `new2` next to `new`** | Section 44 |
| 3 | **Improve navigation, on-screen buttons and Android native navigation** | Section 45 |
| 4 | **MX-style video player (layout, gestures, loop, features)** | Section 42 |
| 5 | Layout, spacing, borders and responsiveness | Section 34 |
| 6 | Intruder photo, headphone-disconnect stop + mute, phone-lock pause | Sections 32 and 33 |
| 7 | Default auto-lock 1 minute; auto-lock "until app is closed"; first-launch permissions | Sections 9.4 and 9.8 |

### 46.2 More options (candidate catalogue; each must pass Section 36 before it is shown)

| Area | Option | Priority |
|---|---|---|
| **Home** | Reorder or hide sections (Continue, Recent, Favorites, Albums); compact/large cards; quick **Lock now** button | P2 |
| **Library** | Saved filters / smart views; hide watched; mark watched/unwatched; select by date; folder view vs flat view; thumbnail shape; per-source chips; "Show file extensions" | P2 |
| **Files** | Conflict dialog with **Keep both / Replace / Skip (apply to all)**; folder size on demand; "Show file paths" (off by default); Open file location in-app | P1/P2 |
| **Player** | Everything in Section 42 plus "Skip forward 85 s" quick button, speed presets, "Resume prompt", per-video memory of track/speed/aspect, screenshot into the vault | P2/P3 |
| **Audio** | Playlists, queue editing, sleep timer with "end of track", crossfade, gapless, equalizer, audiobook mode | P2 |
| **Photos** | Slideshow with music, compare mode, non-destructive edit (Save as copy) | P2/P3 |
| **Appearance** | Theme (System/Light/Dark/AMOLED), accent, **in-app font scale 80–130 %**, density (compact/comfortable), haptics level, animation scale, language (English/Urdu), date and number formats | P1/P2 |
| **Security** | Everything in Sections 9.9 and 32; "Back on Home" behavior; "Exclude from Recents" | P1/P2 |
| **System** | **Battery saver mode** (less blur/animation/background work), storage warnings, sanitized **diagnostics export**, "What's new", honest **About privacy** page | P2 |
| **Safety** | Operation log, verify index, duplicate finder, tamper banner when `.nomedia` disappears | P1/P2 |

### 46.3 Quality bars
Follow Section 31.9 and 39. Every option in 46.2 either works and is tested or is hidden and listed in `brain.md` as `Deferred`.

### 46.4 Settings registry additions
`back_on_home` (Lock & exit / Double-back / Ask) · `player_accent` (White) · `player_background` (Black) · `progress_thickness_dp` (6) · `progress_style` (Material) · `title_mode` (Scroll) · `leave_player_action` (Pause) · `kids_lock_unlock_pattern` (Corners) · `open_external_in_player` (false) · `show_file_paths` (false) · `font_scale_inapp` (100) · `density` (Comfortable) · `battery_saver` (Off).

### 46.5 Data model additions (extends Section 18)
`SourceEntity` (Section 44.3) · `MediaEntity.sourceId, thumbState, thumbFailReason, thumbAttempts, lastAudioTrack, lastSubtitleTrack, lastSpeed, lastAspect, lastZoom, loopMode, loopCount, watched` · `BookmarkEntity(id, mediaId, positionMs, label)` · `PlaybackMemory(mediaId, positionMs, updatedAt)` · `IntruderEventEntity` (Section 32.3) · `JobEntity` extended with a journal stage (Section 14.6). Add explicit migrations for every change.

---

## 47. Build Flavors & the Optional `connected` Module

### 47.1 Why flavors
The default app is **offline by design** (no INTERNET permission). Because you asked for **online subtitle search, network streaming and casting**, those live in a **separate, optional build flavor** so the private build stays clean.

| Flavor | Permissions and features |
|---|---|
| **`privacy` (default, recommended)** | **No INTERNET permission.** None of the connected features exist in the UI (hidden, not dead). |
| **`connected` (optional, P3)** | Adds `INTERNET` and the related permissions through a flavor-specific manifest, plus the features in 47.2. Built only after the `privacy` build passes its release gates. |

Wherever this spec says "no INTERNET permission", it means the **`privacy` flavor**. A CI/manual check lists the APK's permissions (for example with `aapt dump permissions`) and records the result.

### 47.2 Connected features (each opt-in, each with a disclosure)
- **Online subtitle search/download:** queries a third-party subtitle service (it needs the service's account/API terms). It sends **a file hash by default, not the file name**, shows **exactly what will be sent** and asks for confirmation each time; downloaded subtitles are saved next to the video or in the vault.
- **Network streaming:** plays HTTP(S), HLS and DASH URLs with Media3; cleartext HTTP is blocked unless the user confirms; no credentials are stored; recent URLs are off by default and clearable.
- **Casting to a TV/Chromecast:** uses the Google Cast framework; casting a local file requires a **temporary, token-protected server on the local network**, so the app warns that other devices on the network could reach the stream while casting, and stops the server when casting ends.
- **Global rules:** no analytics, no ads, no accounts, no background network activity, and every network feature can be switched off or disabled; a "Network activity" screen lists what the app has contacted.

### 47.3 Acceptance criteria
67. The `privacy` flavor's manifest declares **no INTERNET permission** and contains no network features or settings; the permission check is recorded.
68. The `connected` flavor (if built) shows a disclosure before each network feature, sends nothing without confirmation, works only when its permission is granted, and can be disabled entirely in Settings.

## 48. Builder Protocol for Gemini 3.8 Flash (and any AI builder)

### 48.1 What is known about the builder (public pages checked on 2026-10-22)
- **Gemini 3.8 Flash** has a context window of about **1,048,576 tokens** and a maximum of about **65,536 output tokens per response**, with thinking levels **low / medium / high**. It is described as tuned for multi-step, long-horizon coding, but it is also **token-hungry (verbose reasoning)** and some reviewers report weaker self-testing and uneven coding results.
- **What that means for this spec:** the **whole file fits in context**, but **one response cannot contain the whole app** (64K output tokens is roughly a few thousand lines of code at most). The app must therefore be built **phase by phase, a few files at a time**, and every response must be self-contained and complete.
- Google AI Studio's default app builder targets web apps, and nothing here can be assumed to compile or run Android. **The builder writes native Android (Kotlin) source files; the owner compiles them in Android Studio** and pastes build errors back (Section 48.5).
- If any of the facts above turn out to differ in your AI Studio session, keep the rules below anyway; they are safe for any model.

### 48.2 Output discipline (hard rules, every response)
1. **One phase (or sub-phase) per response.** Start with a header line `PHASE n.k, files in this response: …` listing every file path.
2. **Every file is complete.** Print each file in its own fenced code block, **with its full relative path on the line above the block**, and the **full content**. Never write `...`, "rest unchanged", "same as before", "implement later", or `TODO` in a shipped code path.
3. **Size cap per response:** at most about **25 files or 2,500 lines**. If more is needed, finish the current file, then write `CONTINUE: remaining files: [list]` and stop. The owner replies `continue`.
4. **End every response with a report:** (a) the file manifest of Section 50.5 with ✔ for files finished in this phase, (b) requirement IDs touched with their Section 0.4 status, (c) **Not verified / Not run**, (d) known gaps, (e) the exact next step.
5. **Never invent an API.** If you are not certain an API exists in the pinned version, use the fallback in Appendix C or write `UNVERIFIED API: <name>` in the report. Do not use deprecated or removed APIs (Section 56).
6. **Use only the versions in Section 50.1.** If a conflict appears, report it; do not upgrade or downgrade silently.
7. **Print the updated `brain.md` in full** at the end of every phase so the owner can save it (chats can lose context). At the start of a phase, read the `brain.md` the owner pastes.
8. **Self-review before finishing:** re-read the acceptance criteria and the Control Inventory rows for this phase (Sections 24, 31.10, 35, 42.9, 43.8, 44.6, 45.8, 47.3, 59) and list any that are not met.
9. **No half-built features.** If something cannot be finished in the phase, switch it off behind a flag, mark it `Unavailable` in the settings registry, list it as `Deferred` in `brain.md`, and say so. Never leave a button that does nothing.
10. **Do not add features, dependencies or permissions that are not in this spec.** If you think something is missing, report it under "Suggestions" and wait.

### 48.3 Thinking level and effort by phase

| Phase type | Thinking level | Why |
|---|---|---|
| Security, storage/SAF, file operations, playback service, gestures | **High** | Easy to get subtly wrong; data-loss and privacy risk |
| Data layer, settings registry, navigation, state | **High** for the first pass, medium for additions | Contracts must stay consistent |
| UI screens, resources, strings, theme | Medium | Mostly mechanical once contracts exist |
| Build fixes from pasted errors | Medium | Small, targeted diffs |
| Mechanical edits (renames, adding a setting) | Low | Fast and cheap |

### 48.4 Reading map: which sections to apply in each phase

| Phase (Section 41.1) | Read and apply |
|---|---|
| 1 Audit & foundation | 0, 2, 4, 5, 6, 7, 34, 45.2–45.4, 48–51, 56, 58, Appendix C (C.11), Appendix D |
| 2 Authentication & privacy state | 9, 36, 53, 54, 52 (AuthGate), 55 (A-, P-, O-), 59, Appendix C (C.1–C.3, C.16) |
| 3 Cover & carrier flow | 8.1, 8.2, 10, 55 (C-, P-), Appendix C |
| 4 SAF & data integrity | 11, 14, 15, 17, 44, 53, Appendix C (C.4, C.6) |
| 5 Media index & library | 8.4, 13, 43, 44, 45, 53, 55 (L-, S-), Appendix C (C.5) |
| 6 Viewers & basic playback | 12, 33, 42, 55 (V-, PV-, AP-), Appendix C (C.7–C.14) |
| 7 File management & export | 14, 37, 38, 55 (F-, SO-, AC-), Appendix C (C.6) |
| 8 Optional privacy features | 32, 42 (P2 items), 55, Appendix C (C.15) |
| 9 Responsive layout & polish | 34, 45, 46, 20 |
| 10 Advanced | 31, 47 |
| 11 Release verification | 39, 40, 57, 58, 59 |

Always also apply Sections 0, 36 and 38 (rules, settings registry, error handling) in every phase.

### 48.5 Error-feedback loop (when the owner pastes a build error)
1. State the **root cause in one sentence**.
2. Return **only the changed files, in full**; do not rewrite unrelated files.
3. If the fix needs a dependency or version change, say so first and wait for approval.
4. Never "fix" an error by deleting a feature, a test or a permission rule; if a feature cannot compile, mark it `Deferred` with a reason.

---

## 49. Gap Audit: what was still missing, and where it is now covered
The v5 specification was strong on behavior but light on the concrete material a builder needs to produce compiling, working code. This audit lists what was missing and where it is now provided.

| # | Gap found | Risk if left out | Now covered in |
|---|---|---|---|
| 1 | No pinned version baseline, Gradle setup or product-flavor wiring | Builder guesses versions; mismatched plugins; build fails | 50.1–50.4 |
| 2 | No file-by-file manifest of the project | Files forgotten; features half-present | 50.5 |
| 3 | No DI decision (Hilt was "optional") | Weaker models mix DI systems and break KSP | 50.4 (manual DI) |
| 4 | No manifest skeleton (components, flags, foreground service types, queries, aliases) | Wrong permissions, exported components, crashes on Android 14/15 | 51.1 |
| 5 | No backup/extraction rules, notification channels, theme/splash resources, R8 notes | PIN data backed up; notifications missing | 51.2–51.5 |
| 6 | No route table or auth-gate design | Back-stack leaks private screens | 52 |
| 7 | No concrete entities, DAOs, enums or a complete settings key list | Inconsistent names; missing settings | 53 |
| 8 | No UI state/event contracts | Screens and ViewModels drift apart | 54 |
| 9 | No inventory of every control and what it does | Dead buttons, forgotten flows (for example "Forgot PIN?") | 55 |
| 10 | No list of common Android/Compose/Media3 mistakes | Deprecated APIs, `ComponentActivity` with BiometricPrompt, background-service crashes | 56 |
| 11 | Tests described but not named | Tests that assert nothing | 57 |
| 12 | No CI workflow or exact build/release commands | Owner cannot build the APK | 58 |
| 13 | No completeness procedure | "Done" claimed without proof | 59 |
| 14 | No code for the riskiest parts (PBKDF2, auto-lock timing, SAF scan, `.nomedia`, thumbnails, copy-verify-delete, headphone/lock guards, loop controller, gesture logic, PiP, Kids Lock, decoder modes, playback service, intruder capture, biometrics) | Subtle bugs the spec cannot prevent | Appendix C |
| 15 | No exact user-facing strings | Dishonest or inconsistent wording; hard-coded text | Appendix D |
| 16 | No ready-to-paste prompts per phase | Builder works out of order or overreaches | Appendix E |
| 17 | **"Repeat N times" was ambiguous** | Off-by-one loop counts | **Decision: N = total plays including the first** (2× plays twice; badge "Play 2/5") |
| 18 | **"Forgot PIN?" had no entry point** on the minimal cover/PIN screens | Owner locked out with no path | Link on the PIN screen (control A-05) leading to the Reset flow (37.4) |
| 19 | **Locking when the task is swiped away** was not mechanically defined | "Until the app is closed" mode could stay unlocked | C.3: lock in `onDestroy` (when not a configuration change) and in the service's `onTaskRemoved` |
| 20 | **Queue context for the players** (what "next in folder" means) was undefined | Next/Previous do nothing or play the wrong item | 52.3 (in-memory queue holder keyed by context id) |
| 21 | Notification channel names and neutral titles | Titles leak in notifications | 51.4, C.14 |
| 22 | Release signing and versioning | APK cannot be updated over itself | 58.3 |
| 23 | Open-source licence notices page | Licence non-compliance | Control ST-81 and 58.4 |
| 24 | Crash/diagnostic logging policy | PINs or file names in logs | 56 (rule 40) and C (SafeLog note) |
| 25 | **Foreground-service start limits and Android 14/15 type rules** | Crash when importing or playing | 51.1, 56 |

---
