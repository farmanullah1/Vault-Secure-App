# Private Vault — START HERE (index, order of use, kickoff and phase prompts)

> **Read this file first.** The specification is now split into **numbered part files** so that Google AI Studio (Gemini 3.8 Flash) never has to read everything at once. For each phase you attach **this file plus only the files listed for that phase**, then paste that phase's prompt (section 4).
> **Mode: REMEDIATION.** A project already exists (file 08). Do not rebuild from scratch and do not replace working features. Audit first, fix defects, redesign, then add features, one phase at a time. The owner builds in Android Studio and pastes the output back; the builder never claims "build successful" or "tests pass" on its own.

---

## 1. The files

| File | Contents | Size | Used in phases |
|---|---|---|---|
| **00_START_HERE.md** | This index, rules, kickoff, phase prompts | small | all |
| **01_Spec_Remediation_Redesign.md** | The 24 defects of the current build (R-01…R-24), the owner's phone (6.78" 20:9 punch-hole AMOLED), design system "Obsidian Aurora", screens, videos by length, resume, 3.5 s popups, scroll retention, control inventory, acceptance 69–78 | 30 KB | all |
| **02_Code_Design_Popups_Lists_Resume.md** | Code A–F: tokens, theme, components, window/cutout, popups, scroll store, length buckets, resume | 28 KB | R2, R4, R5, R7 |
| **03_Code_Players_Thumbnails_Tests.md** | Code G–K: video player, audio player, photo viewer, thumbnails, tests | 41 KB | R6, R8, R11 |
| **04_Reliability_UX_Extras.md** | 25 extra features, UX polish rules, code X-A…X-W (crash guard, storage watcher, scanner, trash, backup, bookmarks, subtitles, panic, search…), acceptance 79–95, phases R9–R11 | 76 KB | R8–R11 |
| **05_Code_App_Foundation.md** | Gradle, manifest, Application and DI, Room (entities, DAOs, migration, legacy import), settings repository, PIN/auth/auto-lock/biometric, MainActivity, navigation graph, SIM cover, post-auth panel, sources and scan coordinator | 74 KB | R1, R3, R4, R9 |
| **06_Code_Screens_And_ViewModels.md** | Every screen: scaffold, Home, Library (photos/videos/audio), Files, Settings pages, Trash, Missing, Duplicates, Diagnostics, Sources, Search, hosts, sheets, dialogs, sharing | 79 KB | R2, R5, R7, R10, R11 |
| **07a_Base_Spec_v5_Sections_0-30.md** | Base spec §0–30 (product, architecture, security, storage, data model, tests) | 85 KB | R3 |
| **07b_Base_Spec_v5_Sections_31-41.md** | Base spec §31–41 (extras, intruder photo, playback rules, layout, settings registry, data flows, gates) | 54 KB | R7 |
| **07c_Base_Spec_v5_Sections_42-49.md** | Base spec §42–49 (canonical video player, thumbnails, sources new/new2, navigation, Gemini protocol) | 60 KB | R4, R6 |
| **07d_Base_Spec_v5_Sections_50-59.md** | Base spec §50–59 (scaffold, manifest, contracts, control inventory §55, pitfalls §56, tests, CI, done) | 78 KB | R8 |
| **07e_Base_Spec_v5_Appendix_C-E.md** | Reference skeletons C.1–C.17 (PIN, auto-lock, .nomedia, journaled copy, loop, guards, PiP, intruder photo, biometric), strings | 31 KB | R3, R4, R6 |
| **08_Current_Build_Snapshot.md** | What AI Studio built so far (the state to fix) | 22 KB | R0, R1 |

### Reference map (how files point to each other)
"Part 1" / "v6 §N" → **01**. "Part 2" / "Code Pack A–F" → **02**; "Code Pack G–K" → **03**. "Part 2B" / "X-n" / "2B.n" → **04**. "Part 2C" / "F-n" → **05**; "S-n" → **06**. "Part 3" / "v5 §N" / "v5 Appendix C.x" → **07a–07e** (see the table). "Part 4" → **08**.
**Precedence when two files disagree:** 01 > 04 > 05/06 > 02/03 > 07a–e > 08. Known conflicts are already resolved in **05 §F0** (media flags, `MediaDao` as abstract class, type column, dependencies).

---

## 2. Rules for the builder (every response, every phase)

1. **One phase per response.** At most **12 files or 1,800 lines** per response. If more is needed write `CONTINUE: <file list>` and stop.
2. **Every file complete** with its path above the code block. No `...`, no `TODO`, no placeholders, no "similar to above".
3. **Copy first, adapt second.** The code in files 02, 03, 04, 05, 06 is the reference. Copy it, then change names, imports and package to the real repository. Do not rewrite it from imagination.
4. **Never invent an API.** If unsure, write `UNVERIFIED API: <name>` in the report and use the fallback given next to the code.
5. **Keep** `applicationId = com.aistudio.simvault.pzxyvw`, namespace `com.example`, the existing Gradle versions (change one library at a time only if a needed API is missing), and the existing test tags (`video_play_pause_button`, `sim_row_*`, …).
6. **No network.** No INTERNET permission, no Retrofit/Moshi, no simulated online features, no new network library.
7. **Honest wording.** No "encrypted", "military-grade", "enterprise-grade" in the UI, README or comments (except to say files are **not** encrypted).
8. **All transient popups** go through `TransientMessenger` (3.5 s, 4 s with an action). No other `Toast`/`Snackbar` timers.
9. **Tokens only.** No hard-coded colors or dp in screens (`VColor`, `Dimens`, `Motion`).
10. **End every response with:** (a) files changed, (b) requirement IDs with status OK / BROKEN / MISSING / FAKE / DEFERRED, (c) **Not run / Not verified**, (d) the full updated `brain.md` (project memory: decisions, files, open issues, next phase).
11. A half-working feature is worse than a missing one: hide it and log it as `DEFERRED`.
12. When the owner pastes a build error, return **only the changed files, in full**.

---

## 3. Kickoff prompt (first message in a new AI Studio chat)

Attach this file (00) and the files listed for **R0** (below), then paste:

```
You are the builder. A project already exists; file 08 describes what is built so far. Work in REMEDIATION mode, one phase at a time, using file 00 (rules and phase list) and the attached part files.
Follow the Rules in file 00 section 2 exactly. Do not change any code in PHASE R0.
PHASE R0 (audit): (1) list every file in the repository with one line each; (2) mark each requirement R-01..R-24 from file 01 as OK / BROKEN / MISSING / FAKE with one line of evidence; (3) list dependencies and versions; (4) list every Settings switch and whether something reads it; (5) print the plan for phases R1..R11 with the files you will touch in each. Finish with Not run / Not verified and a first brain.md. Then wait for me to say "next phase".
```

---

## 4. Phases: what to attach and what to paste

Always attach **00** plus the listed files. Add `Context: <paste the latest brain.md>` before each prompt. Paste build errors after the prompt when you have them.

| Phase | Goal | Attach (besides 00) | Exit gate |
|---|---|---|---|
| **R0** Audit | Find what is wrong, no code changes | 01, 08 | Report only |
| **R1** Clean-up | Remove fake and network features, honest wording, minSdk 26 | 01, 05, 08 | Builds; no fake controls |
| **R2** Design system | Tokens, theme, components, icons, motion, popups | 01, 02, 06 | Screens use tokens; popups 3.5 s |
| **R3** Security fix | PBKDF2 + migration, lockout, auth session, neutral Recents, lock clears back stack | 01, 05, 07a, 07e | Auth tests pass |
| **R4** Sources and library | Index in place, `new`/`new2`, scanner, DB v3, thumbnails, scroll store | 01, 02, 05, 07c, 07e | Library works with real data |
| **R5** Video list features | Length chips, sorting, grouping, resume in list, scroll retention | 01, 02, 06 | Acceptance 69, 72 |
| **R6** Players | Video, audio, photo players with resume, gestures, loop, popups | 01, 03, 07c, 07e | Acceptance 70, 71 |
| **R7** Home, settings, polish | Home, Library shell, Settings pages, cutout/responsive, icons | 01, 02, 06, 07b | Acceptance 76, 77 |
| **R8** Verification | Tests, traceability, control inventory | 01, 03, 04, 07d | Acceptance 78 |
| **R9** Reliability | Crash guard, diagnostics, storage watcher, fast scanner, missing files, DB safety, trash, error recovery | 01, 04, 05 | Acceptance 79–84, 86, 92 |
| **R10** UX polish | Transitions, haptics, skeletons, empty/error texts, accessibility, performance | 01, 04, 06 | Acceptance 93–95 |
| **R11** Extras | Bookmarks, subtitles, equalizer, frame capture, panic, decoy PIN, search, playlists, queue, incognito, share | 01, 03, 04, 06 | Acceptance 85, 87–91 |

R9 may be done right after R5 if reliability matters more than looks.

### Phase prompts (paste one at a time)

**R1:** `Phase R1. Remove Retrofit and Moshi and every simulated online feature (cast scanner, OpenSubtitles search, URL streaming). Rename misleading wording (R-13, R-14, R-24). Set minSdk 26. Hide the Calculator and Notes covers behind an Experimental flag. Follow file 05 §F1–F2 for Gradle and manifest. Print every changed file in full and a grep result proving no retrofit/moshi/INTERNET remains.`

**R2:** `Phase R2. Create ui/theme (Color, Dimens, Motion, Theme) and the shared components from file 02 §A, TransientMessenger and TransientHost from §C, and replace every Snackbar/Toast usage. Add GlassBottomBar, Skeleton, EmptyState, SectionHeader, SelectionActionBar from file 04 §X-N and the settings rows from file 06 §S5.1. Show the list of replaced call sites.`

**R3:** `Phase R3. Implement PinHasher (PBKDF2, migration from the old SHA-256 record), SecurePrefs, LockoutPolicy, AuthSession, AutoLockController and BiometricGate from file 05 §F6. Neutral Recents and a lock that clears the back stack (file 05 §F7). Include the unit tests PinHasherTest, LockoutPolicyTest, AuthSessionTest. Use file 07a §9 and file 07e C.1–C.3, C.16 for details.`

**R4:** `Phase R4. Database v3 with migration and legacy import (file 05 §F4), settings repository (§F5), sources new/new2 and ScanCoordinator (§F10), the SAF scanner and indexer (file 04 §X-D), thumbnails for hidden files (file 03 §J, file 07c §43), ScrollStore (file 02 §D). Read the generated schema JSON before writing the migration SQL.`

**R5:** `Phase R5. Videos by length (file 02 §E: DurationBucket, DAO queries, chips, rows), resume badges and progress in rows, scroll retention with highlight pulse (file 02 §D), Library screen and Videos tab (file 06 §S3). Acceptance 69 and 72.`

**R6:** `Phase R6. Video player, audio player and photo viewer exactly from file 03 §G, §H, §I, adapted to the repository, with the canonical behavior of file 07c §42 and guards from file 07e C.7–C.14. One player per response if needed (R6a video, R6b audio, R6c photo). Resume Ask/Always/Never, 3.5 s popups, cutout-safe controls.`

**R7:** `Phase R7. Home, Library shell (Photos and Audio tabs), Files, Settings home and group pages, Search shell, cutout and responsive rules (file 01 §3), icons (file 01 §4.4), using file 06 §S1–S5 and file 07b §34.`

**R8:** `Phase R8. Write and list the named tests of file 03 §K and file 04 §X-U, produce the requirement traceability table and the control inventory check (file 07d §55, §59, file 04 §2B.5, file 01 §7). Mark every row implemented or DEFERRED.`

**R9:** `Phase R9. Implement CrashGuard and Safe mode, DiagLog and the Diagnostics screen, StorageWatcher with banner, incremental scanner and missing-file reconcile, DbGuard (integrity check and rolling backups), TrashManager with auto-purge, audio focus behavior and playback error recovery. Copy file 04 §X-A to §X-G and §X-Q first, then adapt. List each control id with file:function.`

**R10:** `Phase R10. Navigation transitions, Haptics, skeleton loading, empty and error states with the exact texts of file 04 §2B.3.5, glass bottom bar, selection bar, PIN screen shake, accessibility fixes and the performance rules of file 04 §2B.3.4. Show a before/after list of changed composables.`

**R11:** `Phase R11. Bookmarks, sidecar subtitles, equalizer and lyrics, frame capture, panic button, optional decoy PIN, smart search with recents, favorites and playlists, queue sheet, incognito, first-run checklist and share warning (file 04 §X-H…X-R, file 06 §S9, §S11). One feature group per response.`

**Continue / fix / audit prompts (any time):**
- `Continue: finish the files you listed under CONTINUE and nothing else.`
- `Build error (paste output). Return only the changed files, in full, and explain the cause in two lines.`
- `Audit: re-check requirements R-01..R-24 and the acceptance list of the current phase against the repository; report OK / BROKEN / MISSING / FAKE with evidence; change nothing.`

---

## 5. If AI Studio struggles

| Symptom | What to do |
|---|---|
| It skips code or writes `// ...` | Reply: "Rule 2 of file 00: every file complete, no ellipsis. Resend the incomplete files only." |
| It invents an API that does not compile | Paste the error; it must reply with changed files only and mark `UNVERIFIED API` |
| It tries several phases at once | Reply: "One phase per response (file 00 §2). Stop after the current phase." |
| It forgets earlier decisions | Paste the latest `brain.md` before the prompt |
| Context is too long | Attach fewer files (use the table in section 4) and paste only the files you need for the phase |
| A screen looks different from the spec | Send a screenshot and say which screen and which spec section; it must change only that screen |
| App crashes at start after a database change | Do **not** let it use `fallbackToDestructiveMigration`; paste the stack trace and the generated schema JSON |

---

## 6. What the finished app must feel like (summary for the builder)

Black AMOLED background, one violet-to-cyan accent used sparingly, glass panels, a floating bottom bar in the thumb zone, calm motion (240–360 ms, springs, nothing infinite in the background), no white flash, no jank on the first scroll at 120 Hz, controls never under the camera cutout, every message gone in about 3.5 seconds, a video list that returns to the exact place after watching, resume that works from Settings and from the player, videos browsable by length, nothing that pretends to work but does not, nothing leaves the phone.
