# Private Vault — PART 3b — BASE MASTER SPECIFICATION v5, sections 31–41

> **What is in this file:** Enhancements pack, intruder photo, playback rules (loop, headphone, phone lock), layout/spacing/responsive, settings registry, data flows, error handling, test and release gates, phases and reporting.
>
> **Reference map (this file belongs to a set of numbered files):** "Part 1" / "Spec v6" / "v6 §N" → **01**. "Part 2" / "Code Pack" (sections A–F) → **02**; (sections G–K) → **03**. "Part 2B" / "X-n" / "2B.n" → **04**. "Part 02", "Part 03", "Part 04", "file 05", "file 06" → the files with those numbers (05 = app foundation code, 06 = screens code). "Part 3" / "v5 §N" / "v5 Appendix" → **07a** (§0–30), **07b** (§31–41), **07c** (§42–49), **07d** (§50–59, Appendix A–B), **07e** (Appendix C–E). "Part 4" / "up_in_till_now" → **08**. Anything that says "attach these files" or "give this entire file" is obsolete: follow **00_START_HERE.md**.
> **Precedence when two files disagree:** 01 > 04 > 05/06 > 02/03 > 07a–e > 08.

---

## 31. Enhancements Pack (design polish + extra features)

Everything here is **in addition** to the sections above. If a feature cannot be made to work properly, omit it and list it under "Not built" in `brain.md`; never ship a dead button.

### 31.1 Design refinements (whole app)
- **Design tokens:** colors, type, spacing (4/8 dp), radii, elevation and motion defined once in `ui/theme/` and used everywhere. No hard-coded colors in screens.
- **Two themes, one family:** the cover screen is pure black and minimal (Section 8.1). The vault is deep dark with a violet-to-cyan accent. The transition between them (after authentication) is a short cross-fade through black so it feels intentional.
- **Edge-to-edge** everywhere, with correct insets, cutout handling, **predictive back** gesture support and consistent back behavior.
- **Collapsing large-title top bars** on Photos, Videos, Audio and Files; sticky filter chips under them.
- **Floating glass bottom bar** (Home, Library, Files, Settings) with a subtle blur on Android 12+ and a solid fallback; hides while scrolling down, returns on scroll up; hidden in the players.
- **Hero header on Vault Home:** a storage ring (used/free on the SD card), counts per type, and a "Continue" carousel. A subtle animated gradient behind the ring (respecting reduced motion).
- **Selection polish:** animated check badges, scale-in thumbnails, a bottom action bar that slides up with batch actions; a drag handle for range-select.
- **Thumbnails:** blur-up placeholders (dominant color first, then image), duration pill on videos, resume progress line, a small badge for favorites/format (GIF, RAW, HDR, 4K).
- **Empty states with purpose:** in-house line illustrations and one clear action ("Pick folder", "Import files", "Rescan").
- **Haptics and sounds:** light haptics for selection/lock/unlock; no sound effects.
- **Adaptive layouts:** window size classes (compact/medium/expanded): two-pane on tablets and foldables (grid + details), navigation rail on wide screens, landscape-optimised players.
- **Consistent micro-interactions:** pull-to-refresh to rescan, swipe actions on list rows (favorite, trash), long-press preview peek on thumbnails.
- **Post-auth panel styling:** a black bottom sheet (`#101012`, 28 dp top corners) matching the cover screen: three large rows (Call helpline, Open SIM Toolkit, Open Vault) with simple icons; **Open Vault** is the single accented (gradient) action.
- **Authentication screens** use the same black, high-contrast style as the cover: large keypad, white digits, subtle dot animation, clear but calm error shake.

### 31.2 Library & organisation
- **Timeline view** for photos and videos: grouped by day/month with a draggable date scrubber and a year jump.
- **Advanced search syntax:** `type:video`, `size:>100mb`, `dur:>10m`, `tag:family`, `album:trip`, `fav`, `ext:mkv`, with suggestion chips so users never need to type syntax.
- **Locked albums:** albums that require re-authentication every time they open (separate from the main session), plus an option to hide their counts and thumbnails on the home screen.
- **Ratings and notes:** 1–5 star rating and a private text note per item (stored in Room only; never written into the file).
- **Batch rename** with patterns (`Trip_{n}`, `{date}_{name}`) and a live preview.
- **Smart collections** (Section 13) plus: "Recently played", "Never opened", "Largest 50", "Short clips (< 30 s)", "Screenshots-like images" (by aspect ratio and size, no AI).
- **Sort/view memory per section** (each of Photos/Videos/Audio remembers its own grid size, sort and filters).
- **Compare mode:** open two photos side by side with synced zoom/pan.

### 31.3 Photo tools (non-destructive)
- Crop, rotate, flip and basic adjustments (brightness, contrast, saturation, warmth) with live preview.
- **"Save as copy" is the default**; "Replace original" requires an explicit confirmation and is blocked on read-only media.
- Slideshow with **music from the Audio section**, transition choices, interval and shuffle, and a screen-on setting.
- Copy a photo to the clipboard or share it only after a clear "this leaves the vault" prompt.

### 31.4 Video extras
- **Audio-only mode** and "Continue video audio in the background" (keeps playing while the phone is unlocked; **pauses when the phone locks** unless "Allow video audio to continue when the phone is locked" is on, Section 42.6).
- **Bookmarks and chapters:** tap to add a bookmark at the current time; list bookmarks in the info sheet; jump from the seek bar.
- **Per-video speed and subtitle-style memory**; global defaults in Settings.
- **Auto-play next** with a 5-second "Next up" card (cancelable); loop one/all; mirror flip.
- **First-run gesture tutorial** (skippable) that shows the swipe zones once.
- **In-app floating mini-player** when the user leaves the player screen while a video is playing (dismissible; not system PiP unless enabled).
- Frame capture saves **into the vault** and shows a snackbar with "View".

### 31.5 Audio extras
- Local **playlists** (create, reorder, duplicate), "Add to playlist" from anywhere, queue editing (drag to reorder, swipe to remove), "Play next" and "Add to queue".
- **Audiobook mode** for long files: remembers position, adds bookmarks, 0.5×–3× speed, skip 15/30 s.
- Sleep timer with "end of track", crossfade (0–10 s), and equalizer presets when the device supports it.
- Embedded artwork and tags read in the background, with a tasteful generated-gradient fallback.

### 31.6 Import & storage tools
- **Import wizard:** pick files from any storage via the system picker, choose Copy or Move, see space needed vs. free before starting, and get a results screen.
- **Optional "Add to vault" share target** (receives photos/videos/audio shared from other apps) is **off by default** because it makes the app visible in the share sheet; when enabled, it uses a neutral label.
- **Move from gallery:** after copying, offer to remove the originals using the system's own delete-confirmation request; never delete without that system confirmation.
- **Storage dashboard:** breakdown by type (simple chart), largest files, duplicates saving estimate, SD-card health hints (read-only mount, nearly full, slow card), and "Safe to remove card?" guidance that checks no job is running.
- **Local backup/restore of the index** (database + settings, no secrets) to a file the user chooses.
- **Scan history and diagnostics** (counts, durations, errors) viewable in Settings → Advanced.

### 31.7 Security extras
- **Lockdown mode:** one tap (from the lock-now button or Quick Settings tile) locks, clears caches and returns to the cover screen.
- **Panic gesture** (optional): triple-tap on the status-bar area of the vault returns to the cover screen and locks.
- **Secure session indicator:** a small, non-alarming lock dot in the vault top bar showing the time until auto-lock (hidden when the mode is "Until the app is closed").
- **Biometric re-enrollment handling** and clear messaging when biometrics are disabled by the system.
- **Tamper-evident hints:** if `.nomedia` disappears from a vault folder (for example after a file-manager clean-up), show a banner with a one-tap fix.

### 31.8 Help & onboarding polish
- Animated, skippable onboarding with a progress stepper and a **"Test your unlock"** step so the user confirms the PIN/biometrics work before continuing.
- In-app **Help & tips** (available only after authentication): how to paste files into the vault folder, how to show hidden folders in a file manager, how to verify gallery hiding, how to switch auto-lock modes.
- A one-time **"What this app does and doesn't do"** screen (Hidden ≠ encrypted), reachable again from Settings.

### 31.9 Quality bars
- 60 fps scrolling on 10 000+ items; cold start to cover screen < 800 ms; no ANR; crash-free handling of SD-card removal.
- **Accessibility audit:** TalkBack pass on every screen, touch targets ≥ 48 dp, contrast ≥ 4.5:1, font scale up to 200 %, reduced-motion support.
- **Tests:** unit tests for auth/lockout, auto-lock timing, scan diffing, file operations planner; Compose UI tests for the cover screen (layout, tap → auth), onboarding and the players' controls.
- **Release hygiene:** R8/minify, baseline profile if possible, no debug logging of file names or PINs, strict mode in debug builds.

### 31.10 Additional acceptance criteria
21. The default auto-lock timing is **1 minute** on a fresh install and after "Reset app".
22. The launcher icon matches Section 10.7 (light-gray squircle, matte black SIM with angled top-right notch, gold-and-orange segmented chip at the card's center) and has adaptive, monochrome and legacy variants.
23. The post-auth panel, PIN screen and biometric prompt visually match the black cover screen.
24. Photo editing is non-destructive and defaults to "Save as copy".
25. Locked albums re-prompt for authentication each time they open.
26. Every feature in this section is either working or listed as "Not built" in `brain.md`; there are no dead controls.
27. The cover screen has automated UI tests asserting: back arrow present, title text "SIM Service", exactly two rows ("Jazz", "Zong") with chevrons, and no other visible elements.

### 31.11 Phase adjustments (superseded)
See the unified plan in **Section 41.1**: foundation items go in Phase 1, the cover screen in Phase 3, enhancements in Phases 8–10 according to their priority (Section 2.2).

---

## 32. Intruder Photo & Owner Alert

**Purpose:** if someone enters a wrong PIN/password, the app quietly takes a front-camera photo, stores it privately, and shows the real owner an alert the next time they unlock successfully. This is **opt-in** (Settings → Security → Intruder photo, default **off**, offered during onboarding), because it needs the optional camera permission.

### 32.1 Trigger rules
- **Which failures count:** a wrong PIN/password on the cover-screen unlock, the re-authentication prompts (Settings, delete, export, change PIN) and the decoy-PIN screen. **Biometric mismatches** count only if the user turns on "Also capture on fingerprint failure" (default off, since a fingerprint failure is usually the owner's wet finger).
- **After how many wrong attempts:** user choice **1 (default) / 2 / 3**. One photo per qualifying attempt, with a minimum 3-second gap between captures so rapid tapping doesn't flood storage.
- **No capture during a lockout countdown** (no attempts can be made then) and none when the camera permission is missing: the event is **still logged** (time, count, entry point), just without a photo.
- **Owner-testing:** a **"Test intruder photo"** button in settings takes one sample so the user can see the result and verify it works on their phone.

### 32.2 How the capture works (honest limits)
- Use **CameraX `ImageCapture`** with the **front camera**, bound to the lifecycle of the unlock screen. Capture is **headless** (no preview shown), JPEG, long side 1280 px, quality ~80, EXIF orientation applied. Skip silently if no front camera exists.
- The capture happens **only while the unlock screen is in the foreground** (Android 9+ blocks camera use from the background, so the app never tries). It is never triggered from a service.
- **Be truthful in the UI text:** Android 12+ shows a small camera-in-use indicator and some devices make a shutter sound or briefly show a privacy dot. The app cannot hide these and **must not claim the capture is invisible or silent**. If another app holds the camera, the capture fails gracefully (event logged, no crash).
- Never keep the camera open: open → capture → close within about 1.5 s. A timeout of 3 s cancels a stuck capture.

### 32.3 Where the photos live ("privacy folder")
- Saved into the **vault's protected folder** `.pv_intruders/` (dot-prefixed, containing a `.nomedia`), next to the vault root on the SD card, so they never show in Gallery, Google Photos or share pickers.
- **Fallback:** if the SD card/folder is not reachable (card removed, permission lost), save to the app's **private internal storage** instead and move them to the vault folder on the next unlock. Never lose an event.
- File name: `intruder_YYYYMMDD_HHmmss.jpg` (no personal data). The entry is stored in Room as `IntruderEventEntity(id, timestamp, attemptNumber, entryPoint[COVER|SETTINGS|DELETE|EXPORT|DECOY|BIOMETRIC], photoUri?, seen, deviceLockedState)`.
- These photos are **not** part of the Photos library, search, albums or smart collections. They appear only in **Security → Intruder log**.
- Retention: keep the latest **50** (user choice 25 / 50 / 100 / unlimited); auto-prune oldest; "Delete all" requires re-authentication.
- **Reset app** never deletes the photos on the SD card; it clears the log entries and tells the user where the files remain.

### 32.4 Alert for the real owner
When the owner next **unlocks successfully**, before the post-auth panel opens:
1. **Security alert sheet** (black bottom sheet, matches the cover style): "**2 wrong attempts while you were away**", the time of the latest one, the entry point, and up to 3 photo thumbnails with a count badge.
2. Buttons: **View** (opens the Intruder log), **Dismiss** (marks as seen), and **Delete photos**.
3. A small **red dot** stays on the Security entry in the vault until the events are seen.
4. **Optional immediate notification** (default **off**): a local notification with neutral wording ("SIM Service: activity detected") and no photo on the lock screen. It is off by default because a visible notification can tip off the intruder. Respect `POST_NOTIFICATIONS`.
- The app has no internet permission, so it **cannot send the photo to email or the cloud**. State this plainly in settings. (A future, opt-in "send to my email" feature would need the INTERNET permission and a clear disclosure; it is out of scope for now.)

### 32.5 Intruder log screen
- List of events with thumbnail, date/time, attempt number and entry point; tap for a full-screen viewer with **Share (leaves the vault prompt)**, **Export**, **Delete**.
- Filters: unseen, last 7 days, by entry point. Empty state: "No failed attempts."
- Viewing requires the session to be unlocked; **sensitive-action re-auth** applies to "Delete all" and "Export".

### 32.6 Privacy & fairness notes (show in the setting's help text)
- Photos stay on this phone only. Only use this on your own device.
- If a family member mistypes the PIN, their photo is stored too, so keep "capture after 2–3 attempts" in mind for shared devices.

### 32.7 Additional guardrails (merged from the implementation addendum)
- **Priority P2, best-effort, opt-in.** Never enabled silently; never bypass Android camera indicators, privacy controls or background-camera restrictions.
- The explanation screen must say capture **can fail** because of permission, hardware, another app using the camera, device restrictions or lifecycle changes. **Never claim every failed attempt produces a photo, or that the photo is invisible or silent.**
- The qualifying attempt is **always logged** even when no photo could be taken.
- Retention and storage are bounded (32.3); event details are protected behind authentication; deletion and retention rules are explicit.
- **Before a reset**, show where intruder photos live and that they stay on the card unless the user deletes them.
- Photos are excluded from normal media indexing, thumbnails, search, albums and system gallery views.
- **Test on real hardware.** A mock or emulator does not prove camera behavior; record it as `Verified on Device` only after a physical test.

---

## 33. Playback Rules: Loop, Headphone Disconnect, Phone Lock

### 33.1 Loop (repeat) for video and audio
**Modes (same for both players), cycled by one button and also selectable from the options sheet:**

| Mode | Icon | Behavior |
|---|---|---|
| **Off** | repeat (dimmed) | Play once; stop (or go to the next item if "Auto-play next" is on). |
| **Loop one** | repeat-one (accent) | The current item restarts seamlessly from 0:00 when it ends (`Player.REPEAT_MODE_ONE`). |
| **Loop all** | repeat (accent) | The whole queue/folder/playlist repeats (`Player.REPEAT_MODE_ALL`). |

- **A-B loop** in **both** the video and audio players: tap **A** to mark the start, tap **B** to mark the end, the section repeats until cleared. Markers appear on the seek bar; **Clear** removes them. Works with speed changes.
- **Counted loop (repeat N times):** 2×, 3×, 5×, 10× or custom 1–99 for Loop one, with a badge ("Loop 2/5"); full semantics, the end card for Off, and the loop-button behavior are in **Section 42.2**.
- **Remember per item:** the last loop mode is saved per video/audio file (Room) and a **global default** exists in Settings → Playback (default Off). A user toggle controls whether loop resets when the app closes (default: remember).
- **Where the controls are:** a clearly visible loop button in the video bottom bar, and in the audio full player and **mini player** (long-press for the A-B/loop-count options). Also exposed as a **custom action in the media notification** and via `MediaSession` repeat commands so Bluetooth/lock-screen controls work.
- **Seamless looping:** for short clips, use `REPEAT_MODE_ONE` (no re-prepare) and avoid showing the controls overlay or a loading spinner on each loop. For audio, keep gapless behavior.
- **Interactions:** the sleep timer and "Stop after this track" still win over loop; a headphone disconnect or phone-lock pause (below) pauses the loop and does not auto-resume unless the user sets it so.

### 33.2 Headphone / earphone disconnect protection (privacy)
**Rule:** if headphones or wireless earphones are **disconnected while video or audio is playing**, playback must **stop (pause) immediately and the media volume must be set to 0**, so nothing suddenly plays out loud.

**Detection (use both, because neither alone is reliable on every phone):**
1. `AudioManager.ACTION_AUDIO_BECOMING_NOISY` (Media3 `setHandleAudioBecomingNoisy(true)` as a first line of defense).
2. `AudioManager.registerAudioDeviceCallback` → `onAudioDevicesRemoved` for output devices of type wired headphones/headset, USB headset, Bluetooth A2DP/SCO, BLE headset/broadcast (API 31+), and hearing aid. Only react if **that device was the active output when playback was running** (track the current routed device), so removing an unrelated accessory does nothing.
3. Treat **Bluetooth turning off** or the earbuds going out of range the same way.

**Action, in this order and within ~100 ms:**
1. `player.pause()` and **set `player.volume = 0f`** (player-level mute as the instant guard).
2. Set the media stream volume to 0: `AudioManager.setStreamVolume(STREAM_MUSIC, 0, FLAG_SHOW_UI)`. Skip with a clear on-screen message if the device uses fixed volume (`isVolumeFixed`). Because Android stores volume per output device, this mutes the **new** (speaker) route, which is what is wanted.
3. Show a calm banner/toast: "Playback stopped: headphones disconnected" with a **Resume** button. Resume does **not** restore loudness automatically; if the system volume is 0 it first shows the volume HUD and asks "Volume is muted. Turn it up?" with a slider, so the user must raise it deliberately.
4. Do **not** auto-restore the previous volume when headphones reconnect (avoids blasting the speaker if it was left high); the user raises volume themselves.

**Applies to:** video player, audio player (including background playback and the mini player), photo-slideshow music, and any item playing from the queue. It also applies while the app is in the background (handled in the playback service, not only the UI).

**Settings (Playback → Privacy):** "Stop when headphones disconnect" (default **on**); "Also set volume to 0" (default **on**); "Show Resume banner" (default on). If the user turns the volume option off, behavior falls back to pause only.

**Honest notes (show in the setting's help text):** the app has no internet access, so everything is local playback ("streaming" in your request means any currently playing media). Some Bluetooth/LE Audio devices report removal late, so the mute can lag by a moment on those phones.

### 33.3 Phone lock behavior
**Rule:** when the **phone is locked** (screen turned off or the system lock screen appears), **all media pauses except music audio**.
- **Detection:** `ACTION_SCREEN_OFF` plus `KeyguardManager.isKeyguardLocked()` checked in the playback service (registered at runtime) and in the UI; `ACTION_USER_PRESENT` for unlock.
- **Pauses on phone lock:** **video** (always), photo **slideshows**, and any **video-with-audio-only mode**. The paused position is saved so the user continues exactly there.
- **Keeps playing on phone lock:** **music audio** (audio files in the Audio section), with lock-screen controls and neutral notification text (title hidden by default).
- **Audiobook/podcast files** (Section 31.5 audiobook mode) are treated as music audio for this rule so they keep playing, because they are audio. A single toggle **"Also pause audio when the phone locks"** (default **off**) makes even audio pause for people who want stricter privacy.
- **After unlock:** playback does **not** auto-resume by default; the paused video waits at its position behind the app's own lock if the auto-lock timer has elapsed. A toggle **"Auto-resume after unlock"** (default off) exists for convenience.
- **Interaction with other rules:** headphone-disconnect protection (33.2) applies to the music that keeps playing; the app auto-lock (Section 9.4) controls the UI only.
- **Edge cases to handle:** phone call or alarm interrupts (audio focus), screen turning off while casting/PiP (not built), and a lock caused by the proximity sensor during a call (ignore proximity-only screen-off).

### 33.4 Playback settings summary
Settings → Playback → **Privacy & loop**: Loop default; Loop count; Stop when headphones disconnect; Also set volume to 0; Pause video when phone locks (always on, shown as info); Also pause audio when the phone locks; Auto-resume after unlock.

### 33.5 Playback state model & precedence
**One playback state model** with tested transitions: `Idle → Preparing → Playing ⇄ Paused → Buffering (slow SD/card read) → Completed | Failed | Interrupted (audio focus, call) | Stopped (source unavailable) → Released`.
- Every control (seek, play/pause, next/previous, loop, shuffle, speed, orientation) does what it advertises **only where supported**; unsupported controls are hidden or disabled with a reason.
- Restore playback only when the setting is on **and** the media is still accessible. Never restart playback several times after activity recreation.
- Respect audio focus, calls and other interruptions. Stop and release the player cleanly when the user stops it, the source becomes invalid, or the lifecycle policy requires it.
- Background audio runs in a foreground `MediaSessionService`. **Do not claim Android keeps a process alive indefinitely**; handle the service being killed.

**Precedence when rules overlap (highest first):**
1. **Headphone/earphone disconnect** → stop + mute (33.2).
2. **Phone locked** → pause video and slideshows; music continues unless "Also pause audio" is on (33.3).
3. **App UI locks** → blocks private screens; background audio continues only if enabled; "Stop playback when the app locks" does exactly what it says.
4. **Lock now** → locks the UI promptly; permitted audio may keep playing without exposing private UI.
5. Sleep timer / "stop after this track".
6. Loop mode (33.1) and then auto-play next.
Cold start and reboot **always** require authentication. Add automated tests for every supported combination; never let a setting promise behavior the player or Android lifecycle cannot deliver. Every gesture needs an equivalent visible control (12.5).

---

## 34. Layout, Spacing, Sizing & Responsive Design

**Goal:** every screen has consistent margins, padding, gaps, borders and component sizes, and works on every phone, tablet, foldable and orientation without clipping, overlap or tiny tap targets. Define everything as **design tokens** once (`ui/theme/Dimens.kt`) and never use a hard-coded dp value inside a screen.

### 34.1 Spacing scale (4-dp base)
`space0=0, space1=4, space2=8, space3=12, space4=16, space5=20, space6=24, space7=32, space8=40, space9=48, space10=64` dp.
- **Screen edge margin:** 16 dp (compact), 24 dp (medium), 32 dp (expanded); content is also inset by system bars/cutouts.
- **Gap between sections:** 24 dp. **Gap between a title and its content:** 8–12 dp. **Gap between sibling items (rows/cards/chips):** 8–12 dp. **Grid gutters:** 4 dp for dense photo grids, 8 dp for video/album cards, 12 dp for cards on tablets.
- **Card/sheet inner padding:** 16 dp (20 dp on expanded). **List row padding:** 16 dp horizontal, 12 dp vertical (min height 56 dp, 72 dp with thumbnail). **Dialog padding:** 24 dp. **Bottom sheet:** 24 dp top corners 28 dp, 16 dp content padding, drag handle 4×32 dp with 12 dp margin.

### 34.2 Borders & shape (vault screens)
- **Border width:** `border1 = 1 dp` (default), `border2 = 2 dp` (focus/selected). Borders are **inside** the element bounds so they never change layout size.
- **Border color:** `outline` `#262E3D` (default), `outlineStrong` `#3A4560` (hover/pressed), accent gradient 2 dp (focused/selected), error `#F87171` 2 dp.
- **Applied to:** buttons (outlined and tonal variants), text fields, cards, chips, list-row containers, album tiles, sheet containers, dialogs, mini player, player control clusters, keypad keys, toggles' track, and thumbnails in selection mode.
- **Radii:** chips 12 dp, buttons 14 dp (or full pill for primary actions), text fields 14 dp, cards 20 dp, sheets/dialogs 28 dp, thumbnails 12 dp (8 dp in dense grids), keypad keys full circle.
- **Cover screen exception (kept as designed):** the pure-black "SIM Service" screen stays borderless and card-less per Section 8.1; it still follows the spacing scale (20 dp horizontal padding, 12 dp row gap, 64 dp rows). A subtle 1 dp hairline divider `#1C1C1E` is the only line allowed there. *(If the user wants outlined rows on the cover, it is a one-token change, but it makes the screen look less like a plain SIM menu.)*

### 34.3 Component sizing table

| Component | Size / spec |
|---|---|
| **Primary button** | height **52 dp** (min width 120 dp), horizontal padding 24 dp, text 16 sp semibold, icon 20 dp + 8 dp gap |
| **Secondary / outlined button** | height **48 dp**, padding 20 dp, 1 dp border, text 15 sp medium |
| **Small / tonal button** | height **40 dp** (touch target still 48 dp via padding), text 14 sp |
| **Icon button** | visual 24 dp icon in a **48×48 dp** target; 4 dp inner padding; optional 1 dp circular border in the player |
| **Floating/primary action (FAB)** | 56 dp (extended: 56 dp height, 20 dp padding) |
| **Text field** | height **56 dp**, 16 dp horizontal padding, label 12 sp, input 16 sp, 1 dp border (2 dp accent focus), helper/error text 12 sp with 4 dp top gap |
| **Chip** | height **36 dp** (target 48), padding 12 dp, text 14 sp, 1 dp border, 8 dp gap between chips |
| **Switch row** | row height **64 dp**, title 16 sp + description 13 sp, switch 52×32 dp, 16 dp padding |
| **List item** | height 56 dp (one line) / 72 dp (two lines + thumb 48 dp) / 88 dp (video row with 96×64 dp thumb) |
| **Top app bar** | height **56 dp** (+ status-bar inset); collapsing large title 112 dp; title 20 sp |
| **Bottom bar (glass pill)** | height **64 dp**, floating 16 dp above the nav inset with 16 dp side margins, icon 24 dp, label 12 sp |
| **Mini player** | height **64 dp**, 12 dp padding, 48 dp artwork, 1 dp top border, 12 dp radius |
| **Keypad key** | **72 dp** diameter (compact) / 80 dp (large screens), 16 dp gap, digits 28 sp, 1 dp border |
| **PIN dots** | 14 dp dots, 16 dp gap |
| **Thumbnails** | photo grid cell = (width − gutters) / columns, 1:1; video 16:9 card; album tile 1:1 with 20 dp radius |
| **Seek bar** | track 4 dp (12 dp when dragging), thumb 16 dp (24 dp active), touch height 48 dp |
| **Player controls** | center play 72 dp (border 1 dp, glass), seek ±10 s 56 dp, bottom-bar icons 24 dp in 48 dp targets, 8 dp gaps |
| **Dialog** | max width 560 dp, 24 dp padding, buttons 48 dp tall with 8 dp gap |
| **Snackbar/toast** | 48 dp min height, 16 dp margin from edges, 12 dp radius |
| **Section header** | 20 sp semibold, 24 dp top margin, 8 dp bottom margin |

### 34.4 Typography sizing (all in `sp`, respects system font scale)
Display 32/40, Headline 24/32, Title 20/28 (app bar) and 18/26 (section), Body 16/24 (default) and 15/22 (secondary), Label 14/20 (buttons/chips), Caption 12/16 (hints). **Minimum text size 12 sp; never use `dp` for text.** At 200 % font scale, rows and buttons **grow in height** (`heightIn(min=…)`), text wraps up to 2 lines (names use ellipsis only after 2 lines), and nothing is clipped.

### 34.5 Responsive rules (Compose `WindowSizeClass`)

| Class | Width | Layout |
|---|---|---|
| **Compact** | < 600 dp | Single column; bottom bar; photo grid 3–4 columns (portrait), 5–6 (landscape); video grid 1–2 columns; sheets full width. |
| **Medium** | 600–839 dp | Navigation **rail** on the left; photo grid 4–6 columns; two-pane library + details when a landscape tablet; dialogs max 560 dp centered. |
| **Expanded** | ≥ 840 dp | Rail + **two/three-pane** (list/grid, details, preview); photo grid 6–10 columns; forms and settings limited to a **max content width of 720 dp**, centered; players use side panels (queue, info). |

- **Columns formula:** `columns = clamp(floor(availableWidth / minCellWidth), min, max)` with `minCellWidth` = 96 dp (photos, dense), 120 dp (default), 160 dp (video cards), 180 dp (album tiles); pinch-to-zoom changes the column count within the allowed range.
- **Orientation:** every screen supports portrait and landscape and survives rotation with state preserved (`rememberSaveable`, ViewModels). Players switch to **landscape-optimized layouts** (controls spread along the sides, gesture zones unchanged, bars shrink to 48 dp).
- **Foldables and multi-window:** use `androidx.window` fold posture; in **tabletop** posture the video sits on the top half with controls on the bottom half; support split-screen and freeform windows down to 320 dp width without clipping; resizable activity (`resizeableActivity=true`).
- **Insets:** respect status/navigation bars, display cutouts, IME (keyboard pushes fields into view) and gesture-navigation insets; the cover and player screens are edge-to-edge.
- **No fixed pixel widths.** Use weights, `fillMaxWidth`, `widthIn(max=…)`, `Modifier.aspectRatio`, and `LazyVerticalGrid(GridCells.Adaptive(minSize))`.
- **Small phones** (320–360 dp wide, short screens < 640 dp tall): scroll instead of squeezing; keypad scales to 64 dp keys; bottom sheets get a scrollable body; never hide the primary action off-screen.

### 34.6 Layout test matrix (must pass before release)

| Device class | Size (dp) | Checks |
|---|---|---|
| Small phone | 320×568 and 360×640 | No clipping, keypad fits, buttons ≥ 48 dp, text wraps |
| Normal phone | 392×800, 412×915 | Reference layouts for all screens |
| Large phone / phablet | 430×932 | Grids use extra width, no stretched buttons |
| Phone landscape | 800×360 | Players and cover screen usable, bars not covering content |
| Small tablet | 600×960 | Rail + two-pane layouts, 720 dp max content width |
| Large tablet | 1280×800 | Three-pane library, centered dialogs |
| Foldable | 674×841 folded/inner, tabletop posture | Layout reflows without restart |
| Accessibility | font scale 1.3× and 2.0×, display size large | Nothing overlaps or truncates the primary labels |

Use Compose previews with `@PreviewScreenSizes`, `@PreviewFontScale` and `@PreviewLightDark`, plus screenshot tests for each class.

### 34.7 Layout quality checklist (per screen)
- Every element sits on the 4-dp grid and uses a spacing token.
- Every interactive element has a **≥ 48×48 dp touch target**, a visible pressed/focused state and a content description.
- Text, icon and container **padding is symmetric** unless intentional; icons are optically aligned to text baselines.
- Borders are 1 dp (2 dp for focus/selected) and use the tokens above; no element has a shadow *and* a heavy border.
- Lists and grids use `contentPadding` instead of outer margins so scrolled content isn't cut off at the edges, with `key`s for stable items.
- No text overlaps media or controls; overlays on media use a scrim/gradient so white text meets 4.5:1 contrast.

---

## 35. Acceptance Criteria for Sections 32–34

28. With **Intruder photo on**, a wrong password takes a front-camera photo, saves it in `.pv_intruders/` (with `.nomedia`) or the internal fallback, and logs the event; the photo never appears in the gallery, Photos section or share pickers.
29. On the owner's next successful unlock, the Security alert sheet shows the number of failed attempts, time, entry point and photo thumbnails, with View / Dismiss / Delete; a red dot remains until seen.
30. Intruder photo is **off by default**, requests the camera permission only when enabled (after a rationale), works as "log only" if permission is denied, and never claims to be silent or invisible.
31. Video and audio each have **Loop Off / Loop one / Loop all** plus **A-B loop**; the mode shows in the player, mini player and notification, and is remembered per the setting.
32. Disconnecting wired or Bluetooth headphones during playback **pauses immediately and sets media volume to 0**, shows a Resume banner, and does not auto-restore loudness.
33. When the phone is locked, **video and slideshows pause and music audio keeps playing**; with "Also pause audio" on, audio pauses too. No auto-resume unless enabled.
34. Every screen uses the spacing, border, radius and sizing tokens of Section 34; all touch targets are ≥ 48 dp; buttons and fields use the stated heights.
35. The layout matrix in 34.6 passes: no clipping, overlap or horizontal scrolling at any listed size, in portrait and landscape, at font scale up to 2.0×.
36. Phone rotation, split-screen and fold/unfold keep playback position, selection and scroll state.

*Phase placement for these features is defined in Section 41.1.*

---

## 36. Settings Registry (one source of truth)

All settings described in Sections 9.4, 9.9, 16, 31, 32, 33 and 34 are consolidated into **one registry**. Remove duplicate or conflicting implementations. For **every** setting record:

| Field | Meaning |
|---|---|
| Key | Stable unique identifier |
| Type | Boolean, enum, integer, duration, URI, … |
| Default | The actual default value |
| Allowed values | Valid choices and bounds |
| Description | User-facing explanation |
| Effect | The exact behavior it changes |
| Persistence | Where/how it is stored (DataStore) |
| Security impact | Whether it changes privacy or security |
| Dependencies | Required permission or feature availability |
| Test | How its behavior is verified |

*Example rows:* `auto_lock_mode` (enum; default `AFTER_1_MIN`; Immediate/1m/2m/5m/30m/UntilClosed; security-relevant; test: elapsed-time lock test) · `intruder_photo_enabled` (boolean; default off; needs CAMERA; test: permission-denied and capture-failure tests) · `stop_on_headphone_disconnect` (boolean; default on; test: audio-device-removed test).

**Rules**
- A toggle must never be decorative. If a feature is unavailable, show why and do not imply it is active.
- Persist settings across process death and app updates. Reconcile related settings so they cannot contradict each other.
- Keep **app auto-lock, idle lock, manual lock, phone screen lock and playback interruption** as separate concepts with the documented precedence (33.5).
- Request a permission when the user enables the related feature (except the first-launch checklist, Section 9.8). If it is denied or revoked, show the feature's real status and a recovery path.
- Hide experimental or unfinished settings until the feature works and is tested. Resetting settings never deletes media.
- Explain that Android may terminate background work and the app cannot guarantee uninterrupted background execution.

---

## 37. Data Flows: Import, Export, Share, Backup, Reset

### 37.1 One consistent disclosure
Before any workflow that changes storage, show: what will happen; which files are affected; whether the original stays; where the result is stored; whether the destination is **outside the vault**; and what recovery exists if it fails.

### 37.2 Export and share
- Use Android's document-creation and sharing mechanisms with **content URIs and temporary URI permissions**; never expose raw file-system paths. Export only files the user selected.
- Use the system destination picker when required or when "Ask where to save" is on. Say clearly that an exported file is **outside the vault and no longer protected by the app lock**, and that the receiving app is beyond the vault's control.
- App-created temporary share files are **deleted on a documented schedule** (after the share completes, and on next app start; nothing older than 24 hours remains). Handle cancellation, destination failure, duplicate names and partial exports. Require fresh authentication per the sensitive-action policy.

### 37.3 Backup and restore (three different things)
- **Settings backup:** preferences only, **no secrets**.
- **Library/index backup:** metadata and references, which become invalid if the folder changes. **It does not contain media.**
- **Media backup:** actual files; a separate, explicit operation.
A restore **previews conflicts** and says whether it will merge, replace or skip. It never overwrites files by default. Backups never include credentials, keys or intruder photos.

### 37.4 Reset app (merged flow)
1. Explain exactly which app-owned records, settings and credentials will be cleared.
2. State that ordinary media on the SD card is **not** deleted, and that hidden-folder files and **intruder photos may remain** (show their location).
3. Require **fresh authentication** (or the forgotten-PIN path) and an explicit final confirmation; cancelling changes nothing.
4. Clear only the named app-owned data; return to first-run setup and folder re-selection (default auto-lock restored to 1 minute).
5. Report the **real** outcome, including anything that could not be cleaned up. Never imply that reset encrypts, securely erases or hides media.

---

## 38. Error Handling & Recovery UX
Messages are specific and actionable; never raw stack traces, unexplained codes or a generic "Something went wrong" when the cause is known. For every recoverable error state: **what failed; whether the original data is safe; what completed before the failure; what the user can do next; whether retrying is safe.**
Cover at least: folder access missing/revoked; SD card unavailable or changed; scan failed/cancelled; media moved, renamed or deleted outside the app; unsupported or corrupt media; copy/move/delete interrupted; storage full; provider permission denied; camera unavailable/denied; biometrics unavailable; playback failure or audio-focus interruption; database migration/persistence failure; export/share cancelled; restore conflict; invalid or expired operation state.
Never show private paths or credentials in errors. Logs hold sanitized error categories only, stay local, and are exported only if the user explicitly exports diagnostics.

---

## 39. Testing, Evidence & Release Gates

### 39.1 Automated checks (use the project's existing stack)
Unit tests for authentication, lockout, settings validation, sorting/filtering, operation-state transitions, recovery decisions, **auto-lock timing, loop modes, headphone-removal and phone-lock rules**; repository/storage tests with test doubles for provider failures; **database migration tests**; UI tests for primary flows, permission-denied, empty/error states, confirmation dialogs and the **cover-screen layout**; playback state-transition tests; **layout/screenshot tests for the size matrix (34.6)**; Android lint and dependency checks where supported.
**Tests must verify observable behavior and failure cases**; never write tests that only assert a method exists or that a fake returned success.

### 39.2 Required failure-path scenarios
Folder access denied then granted · permission revoked after a scan · SD card removed during scan or transfer · copy/move interrupted then app restarted · destination read-only or full · destination name exists · provider delete/move fails · **database write fails after a file operation** · **double-tap on a destructive action** · app backgrounded or killed mid-work · **lockout survives recreation** · reset cancelled then separately confirmed · media unavailable after indexing · playback interrupted by audio focus, phone lock or headset removal · notification permission denied · **camera permission denied or capture fails** · upgrade from the previous schema without losing settings or index.

### 39.3 Real-device verification
Before marking anything `Verified on Device`, record **device model, Android version, feature, result and limitations**. Use a **physical SD card** for SD workflows. Emulator success does not prove OEM-specific SAF, camera, notification or background behavior.

### 39.4 Build evidence
Run the real Gradle tasks for the project (debug build, unit tests, lint, instrumented tests where available) and **record the command and result**. If a task was not run, say so. If the build fails, record the failure summary and whether this update caused it. Never fabricate reports, screenshots, APKs or CI results. If a release APK is produced, verify it exists and record its exact path.

### 39.5 Definition of Done (per phase)
Requirements implemented or explicitly deferred · builds for the intended variant (or the blocker is documented) · relevant tests **actually ran** · no unresolved data-loss regression · every visible control does something real · permission and error states handled · documentation and statuses match reality · a concise phase report exists. **The release is not done while any P0 data-integrity or authentication blocker is open.**

### 39.6 Performance budgets
The numbers in Section 19 and 31.9 are **targets**, not claims. Keep scrolling responsive on large libraries; decode thumbnails without full-resolution loads; bound the thumbnail cache; avoid duplicate scans, transfers and player initialisations; use cancellation and back-pressure; release camera, player and temporary resources when not needed; handle low storage and memory pressure. **Profile the real bottleneck before adding caching, concurrency or dependencies**, and report measurements only with the named device and dataset.

---

## 40. Traceability, Documentation Set & Threat Model

### 40.1 Documents the builder must keep accurate
`README.md` (setup, build, supported Android versions, permissions, feature inventory, **media-support matrix**, limitations) · `TEST_PLAN.md` · `REQUIREMENTS_TRACEABILITY.md` · `TECHNICAL_DECISIONS.md` (versions, conflicts, security/storage decisions) · `SECURITY_AND_PRIVACY.md` · `brain.md` · `CHANGELOG.md` (if maintained). **Never write "all tests passed" unless every required test actually ran and passed.**

### 40.2 `brain.md` template (update after every phase)
```markdown
# Project Brain
## Current State
- Current phase / Build status / Last verified commit / Known blockers
## Architecture
- Main modules / Persistence / Storage access / Auth & session state / Media & player stack / DI choice
## Requirements Status   (use the Section 0.4 vocabulary only)
- Implemented / Tested / Verified on Device / Deferred / Blocked
## Decisions
- Decision / Reason / Alternatives considered (include conflict-resolution entries)
## Files created or changed this phase
## Not verified / Not run
## Known Limitations
- Limitation / User impact / Follow-up
## Open questions for the owner
## Next Actions
```

### 40.3 Requirements traceability matrix
One row per requirement, **stable IDs** (`PV-<AREA>-NNN`). Seed it from **every acceptance criterion in Sections 24, 31.10, 35 and 42–47 (criteria 1–68 → `PV-AC-001…068`)** and from this table's examples; add rows for every retained v3 requirement. Mark anything out of scope `Deferred` with a reason; never delete inconvenient requirements.

| ID | Requirement | Priority | Phase | Module | Test / evidence | Status | Notes |
|---|---|---|---|---|---|---|---|
| PV-SEC-001 | Cold start requires authentication | P0 | 2 | Security | Auth state test | Planned | |
| PV-STO-001 | Initial scan does not modify source files | P0 | 4 | Storage | Read-only scan test | Planned | |
| PV-STO-002 | Move preserves the source until the destination is verified | P0 | 4 | File ops | Interrupted-transfer test | Planned | |
| PV-STO-003 | Interrupted operations reconcile after restart | P0 | 4 | Recovery | Process-death test | Planned | |
| PV-DB-001 | User data survives supported migrations | P0 | 1 | Persistence | Migration tests | Planned | |
| PV-UI-001 | Every visible control has real behavior | P0 | All | UI | UI test + manual checklist | Planned | |
| PV-PRV-001 | Notifications show no media titles by default | P1 | 6 | Privacy/player | Notification inspection | Planned | |
| PV-PLY-001 | Headphone removal stops playback and sets volume to 0 | P1 | 6 | Player | Audio-device-removed test + device check | Planned | |
| PV-PLY-002 | Phone lock pauses video; music continues | P1 | 6 | Player | Lock-state test + device check | Planned | |
| PV-CAM-001 | Intruder photo is opt-in and reports capture failure honestly | P2 | 8 | Security | Permission/camera tests | Planned | |
| PV-LAY-001 | No clipping at any size in the layout matrix | P1 | 9 | UI | Screenshot tests | Planned | |
| PV-REL-001 | Release build and required tests have recorded evidence | P0 | 11 | Release | Build log + test report | Planned | |

The rows above are templates, not evidence that anything is implemented or tested.

### 40.4 Threat model (`SECURITY_AND_PRIVACY.md`)
For each threat state **mitigated / partially mitigated / not protected**, with plain-language residual risk:

| Threat | Expected position |
|---|---|
| Someone casually opens the app on your unlocked phone | Mitigated by the cover screen, PIN/biometric and auto-lock |
| Someone inspects installed apps and Android settings | **Partially**: the disguise does not hide the app from system screens |
| Someone removes the SD card and reads it elsewhere | **Not protected** (files are unencrypted in Hidden Mode) |
| Someone copies exported or shared files | **Not protected** once a file leaves the vault |
| Someone gains access after the device is unlocked | Partially: re-auth for sensitive actions, auto-lock |
| Android kills the process or revokes a permission | Handled gracefully (recovery UX), not preventable |
| A damaged or removed SD card | Index survives; media may not (no media backup unless the user makes one) |
| Accidental deletion, failed move, interrupted migration | Mitigated by trash, journal and copy-verify-delete |

Recovery expectations to document: lost folder permission; SD card replaced or reformatted; app reinstall; database corruption; interrupted operations; forgotten credentials and reset; restoring an index/settings backup; any future encrypted-storage migration. **Do not promise recovery when no recoverable copy exists**; prefer preserving originals and being honest about uncertainty.

---

## 41. Unified Phases, Change Control & Final Reporting

**This section replaces every earlier phase table (Sections 28, 31.11 and the Section 35 phase notes).** Reorder only if repository evidence requires it, and record why.

### 41.1 Phases and exit gates

| # | Phase | Priority | Contents | Exit gate |
|---|---|---|---|---|
| 1 | Audit & foundation | P0 | Inventory (if code exists), version matrix, build baseline, **design/layout tokens (`Dimens.kt`, borders, radii, type)**, shared loading/empty/error/permission components, **app icon assets and black splash**, **navigation shell and button system (Section 45)**, traceability matrix, `brain.md`, no dummy content | Baseline build status and inventory documented; no unexplained rewrite |
| 2 | Authentication & privacy state | P0 | Onboarding, PIN/password, hashing, lockout, biometric, **auto-lock modes (default 1 min)**, `FLAG_SECURE`, Recents snapshot, reset semantics, **settings registry**, **first-launch permission checklist** | Auth and reset tests pass; security wording corrected |
| 3 | Cover screen & carrier flow | P0/P1 | **Exact Section 8.1 screen**, post-auth panel, SIM Toolkit detection, `ACTION_DIAL` only, verified numbers only | Carrier actions truthful and cannot bypass authentication |
| 4 | SAF & data-integrity foundation | P0 | Folder picker, **multi-source folders `new` and `new2` (Section 44)**, persisted permission, **read-only scan**, scan state/cancel, permission-loss UX, **operation journal before any destructive operation**, consent-based `.nomedia` step | Failure-path tests show sources are preserved when a transfer cannot be verified |
| 5 | Media index & library UX | P1 | Real metadata and **the thumbnail pipeline for every section, with the Hide option (Section 43)**, paging, accurate counts and filters, empty/error/unavailable states, hidden-folder wording | Library works with no placeholder items and handles missing/unsupported media |
| 6 | Viewers & basic playback | P1 | Photo viewer; video and audio players with the **Section 42 MX-style player specification**, loop off/one/all, brightness/volume/seek gestures, aspect modes, touch lock, orientation; **headphone-disconnect stop+mute**; **phone-lock rules**; neutral notifications; lifecycle and audio focus | Core playback and interruption tests pass for the formats claimed |
| 7 | File management & export | P1 | Verified copy/move, trash/restore/permanent delete, import wizard with foreground jobs, export/share with warnings, recovery UX, bulk confirmations | No operation can silently discard an unverified original |
| 8 | Optional privacy features | P2 | **Intruder photo + owner alert**, fingerprint extras, A-B loop and counted loop, decoder toggle, subtitle styling, equalizer, volume boost, Kids lock, sleep timer, subtitles/audio tracks, locked albums, playlists; decoy/panic/shake **only if** state separation is proven | Each enabled feature has permission, failure, privacy and retention tests |
| 9 | Responsive layout & polish | P1/P2 | Layout matrix (34.6), tablet/foldable/split-screen, accessibility pass, Urdu scaffolding, animations, error-state review | Matrix passes; no clipping or overlap |
| 10 | Advanced enhancements | P3 | Photo editing, batch rename, compare mode, ratings/notes, share target, **`connected` flavor (Section 47)**, other Section 31 extras | No regression in core flows |
| 11 | Release verification | P0 | Build, lint, unit/migration/UI tests, **physical-device checks** (SD card, playback, notifications, camera), manifest/exported-components/backup review, claims review, README/TEST_PLAN/brain/traceability update, final report | No unresolved P0; every limitation documented |

After each phase: list files created or changed, status of each requirement (Section 0.4 vocabulary), what was **not verified**, update the documents in 40.1, then **stop for the user's feedback**.

### 41.2 Change control (answer before adding or changing anything)
Which requirement does it satisfy? Is it already implemented elsewhere? What security, privacy, storage or lifecycle risk does it add? What permission or dependency does it need? How is it tested? Which phase and priority? What happens when it fails? **A smaller set of fully working, tested features beats a long menu of unreliable options.**

### 41.3 Final implementation report format
```markdown
# Implementation Report
## Summary            - What changed / Current release readiness
## Completed          - [Requirement ID] Feature — evidence and test result
## Partially Completed- Feature — what works, what does not, why
## Deferred / Blocked - Feature — reason and dependency
## Validation Actually Run - Command / Result / Device or emulator / Limitations
## Data Safety        - Copy/move/delete/trash verified; recovery cases verified; remaining data-loss risks
## Security and Privacy - Auth checks; permissions; offline/network verification; claims and limitations documented
## Changed Files      - Path — purpose
## Known Issues       - Issue — impact — next step
## Next Recommended Phase
```
Never fabricate completion status, logs, tests, device results, carrier details or security guarantees.

### 41.4 Final acceptance checklist (in addition to criteria 1–68)
- [ ] Repository and spec were inspected before code changes (existing-project case); build/dependency baseline documented.
- [ ] No dummy media, fake counts or fabricated success states in production UI.
- [ ] Cold start and reboot require authentication; lockout survives recreation; credentials never plaintext or logged.
- [ ] Hidden Mode, `.nomedia`, the disguise and encryption are described accurately everywhere.
- [ ] Initial indexing is read-only; `.nomedia` is added only after consent and never overwrites an existing file.
- [ ] Copy/move/delete/trash have explicit semantics; source deletion never precedes verification; interrupted operations reconcile after restart.
- [ ] Export/share warns that files leave the vault and uses safe URIs.
- [ ] Supported formats documented honestly; corrupt/missing/unsupported files fail gracefully.
- [ ] Loop, headphone-disconnect and phone-lock rules behave as specified and are tested.
- [ ] Intruder photo is opt-in, best-effort, and does not crash on denial or capture failure.
- [ ] Layout matrix passes; touch targets ≥ 48 dp; every visible control works or is marked unavailable.
- [ ] Required builds and tests were actually run; device checks are recorded or clearly left unverified.
- [ ] Traceability, `brain.md`, `README.md`, `TEST_PLAN.md` and technical decisions match the code; no P0 blocker is unreported.

### 41.5 Final instruction to the builder
Implement against the existing codebase (if any) and this whole specification. Where parts conflict, do not silently choose the easier one: record it, follow the **safer, data-preserving** behavior, and flag decisions that need the owner. Do not remove a requirement without recording it as `Deferred` or explaining the approved change. Work in small, verifiable phases; prioritise authentication correctness, local-only privacy, safe SD-card operations, real functionality and honest behavior over visual extras. Do not stop after writing a plan: implement the phase, run the checks that exist, update the documents and report the actual outcome. **Never claim the app is complete while a required feature is unimplemented or unverified.**

---
