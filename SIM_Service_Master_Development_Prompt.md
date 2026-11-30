# SIM Service — Master Development Prompt

## Complete Photos & Videos Gallery, Advanced Private File Manager, Far Gallery Integration, and iOS-Inspired Liquid Glass UI

> **Purpose:** Use this prompt in Google AI Studio or an AI coding agent with access to the complete SIM Service repository. It instructs the agent to audit, plan, implement, test, and document a major expansion of the existing Android application.
>
> **Important:** This is an enhancement of an existing application, not a request to create a new application or replace the current codebase.

---

# 0. Role and Overall Mission

Act as a senior Android software architect, Kotlin engineer, Jetpack Compose specialist, Android storage expert, database engineer, application-security engineer, QA engineer, and product/UI designer.

Your mission is to evolve **SIM Service** into a complete, reliable, private media and file-management ecosystem with three deeply integrated capabilities:

1. **A genuine Photos & Videos Gallery** with professional browsing, viewing, editing, album, timeline, and media-management functionality.
2. **A genuine Private File Manager** with real folder navigation, file operations, file previews, archive tools, storage analysis, and safe file-transfer workflows.
3. **Far Gallery integration** that imports media hidden in Far Gallery into SIM Service's encrypted vault and organizes it in a dedicated collection/folder named **Far Gallery**, using only integration mechanisms that Far Gallery and Android actually support.

All features must use a shared storage and security foundation. Gallery and File Manager must be distinct user experiences over shared media/file records. Do not create duplicate physical copies simply because the same item appears in multiple views.

The finished result must be functional, secure, maintainable, accessible, responsive, and tested. It must not be a collection of attractive mock screens or decorative controls.

---

# 1. Existing Project Context — Treat the Repository as the Source of Truth

The supplied project architecture guide describes the current application as:

- **Application name:** SIM Service.
- **Application ID:** `com.aistudio.simvault.pzxyvw`.
- **Namespace:** `com.example`.
- **Language:** Kotlin.
- **UI:** Jetpack Compose and Material 3.
- **Architecture:** MVVM, StateFlow, repository/delegate composition, and custom StateFlow-based navigation.
- **Database:** Room, currently documented as schema version 16.
- **Media encryption:** Android Keystore-backed AES-256-GCM encrypted blob storage using the `vblob://` scheme and chunked files.
- **Authentication:** PBKDF2 PIN authentication, biometric authentication, lockout policies, decoy vault, and optional album PINs.
- **Media playback:** Media3 ExoPlayer.
- **Images:** Coil with a custom encrypted-blob fetcher.
- **Camera/scanning:** CameraX.
- **External file access:** Storage Access Framework (SAF), Android Photo Picker, and content URIs.
- **Concurrency:** Kotlin Coroutines and StateFlow.
- **Tests:** JUnit, Robolectric, and Compose UI tests.

The existing architecture guide documents approximately 253 Kotlin source files, a Room database with 12 registered entities including an FTS table, and a delegate-based structure. These are documented values, not a substitute for inspecting the current repository. Verify all actual files, symbols, versions, schema definitions, and functionality before changing anything.

## 1.1 Existing components to inspect and reuse

Inspect these files and their actual implementations before modifying them:

- `VaultApplication.kt`
- `MainActivity.kt`
- `AppNavigation.kt`
- `viewmodel/VaultRoutes.kt`
- `viewmodel/VaultViewModel.kt`
- `viewmodel/VaultViewModelDelegates.kt`
- `viewmodel/VaultSessionDelegate.kt`
- `viewmodel/VaultMediaLibraryDelegate.kt`
- `viewmodel/VaultMediaOpsDelegate.kt`
- `viewmodel/VaultFilterAndSearchDelegate.kt`
- `data/repository/VaultRepository.kt`
- `data/repository/EncryptedVaultStorageDelegate.kt`
- `data/repository/VaultImportExportDelegate.kt`
- `data/repository/VaultSourceScannerDelegate.kt`
- `data/db/VaultDatabase.kt`
- `data/model/VaultMediaItem` and related entities
- `data/model/VaultAlbumEntity`
- `data/model/SourceEntity`
- `data/model/OperationJournalEntity`
- `data/duplicate/DuplicateFinder.kt`
- `data/health/VaultHealthAuditor.kt`
- `data/storage/StorageWatcher.kt`
- `security/MasterVaultCipher.kt`
- `security/EncryptedMediaBridge.kt`
- Existing Coil encrypted-blob fetcher and thumbnail code
- Existing backup and restore classes
- Existing gallery, player, PDF, notes, camera, wallet, and settings screens
- Existing design tokens in `ui/theme/`
- Existing tests and Android manifest declarations

## 1.2 Existing features that must be preserved

The project already documents these features. Audit them and retain working behavior:

- Five switchable cover/disguise utilities: SIM Service, Calculator, Notes, Weather, and Desk Clock.
- Master PIN and biometric authentication.
- Decoy PIN and isolated decoy session.
- Intruder event capture/logging where permissions and platform behavior allow it.
- Panic lock, privacy curtain, screenshot protection, clipboard protection, shake/flip lock, and Quick Settings lock tile.
- AES-256-GCM encrypted internal media storage (`vblob://`).
- SAF folder sources and external-source scanning.
- Incoming `ACTION_SEND` and `ACTION_SEND_MULTIPLE` media sharing.
- Existing media import/export and operation journaling.
- Gallery tabs, album management, search, filters, favorites, and Trash.
- Photo viewer, slideshow, markup/redaction, and EXIF tools.
- Video player, audio player, mini-player, subtitles, playback memory, and trimming features.
- Encrypted notes and PDF reader.
- Secret Wallet and TOTP authenticator.
- Private Camera, document scanner, and QR scanner.
- Private Browser.
- Encrypted backups, health auditing, diagnostics, and duplicate detection.
- Appearance Studio, theme customization, and English/Urdu strings.

Do not remove or silently regress any of these features while building the new systems.

---

# 2. Mandatory Audit Before Implementation

Before editing source code:

1. Inspect the entire repository and confirm the actual project structure.
2. Read the manifest, Gradle files, version catalog, database entities, migrations, repositories, delegates, routes, and relevant UI screens.
3. Map every existing import, export, encryption, media-viewing, and file-operation path.
4. Identify existing screens or helpers that already implement requested functionality.
5. Identify incomplete, duplicated, unsafe, or nonfunctional controls.
6. Confirm how Room entities map to encrypted blobs and legacy SAF URIs.
7. Confirm how media is imported from `ACTION_SEND` and `ACTION_SEND_MULTIPLE`.
8. Confirm which Android API levels and permissions are actually supported.
9. Confirm backup coverage before extending the schema.
10. Produce a concise audit report with findings categorized as:
   - Confirmed defect.
   - Confirmed limitation.
   - Incomplete feature.
   - Proposed enhancement.
   - Needs runtime/device verification.

Do not present an assumption as a confirmed bug. Do not infer implementation details solely from comments or documentation when source code is available.

After the audit, create a file-by-file implementation plan and identify database migrations, new dependencies, permission changes, and regression risks.

---

# 3. System One — Complete Photos & Videos Gallery

Transform the existing media gallery into a full-featured private photo and video management application.

## 3.1 Gallery information architecture

Create a dedicated Gallery experience with these primary views:

- All Media.
- Photos.
- Videos.
- Albums.
- Favorites.
- Recently Added.
- Recently Viewed.
- Recently Played.
- Continue Watching.
- Recently Deleted / Trash.
- Smart Albums.
- Far Gallery.
- Other connected/imported collections where appropriate.

The Gallery must be visually media-first. It should prioritize thumbnails, dates, album covers, and playback/viewing—not folder paths or technical file properties.

## 3.2 Browsing modes

Implement:

- Standard grid view.
- Masonry grid view where appropriate.
- Timeline view grouped by day, month, and year.
- Configurable thumbnail size.
- Adaptive 2-, 3-, 4-, or 5-column layouts based on screen width and user preference.
- Date separators and month/year headers.
- Efficient lazy loading and database-backed pagination.
- Thumbnail loading placeholders and error states.
- Smooth image loading transitions.
- Optional filename visibility.
- Sorting by newest, oldest, name, size, duration, and other meaningful metadata.
- Filters by media type, date range, album, tag, favorite status, and source.

Do not load the entire library or decode all thumbnails at once.

## 3.3 Photo viewer

Implement a polished fullscreen photo viewer with:

- Swipe left/right between photos.
- Pinch-to-zoom.
- Double-tap zoom.
- Pan while zoomed.
- Fit/fill modes.
- Tap-to-show/hide controls.
- Favorite toggle.
- Information/details panel.
- Share/export action.
- Move/copy to album.
- Delete/restore behavior based on the item's state.
- Slideshow entry point.
- Edit/markup entry point.
- EXIF and metadata viewer.

Handle EXIF orientation correctly for all supported image formats. Do not assume raw image bytes are already oriented.

## 3.4 Photo editing

Provide real, working editing capabilities where feasible:

- Crop.
- Rotate.
- Flip.
- Resize.
- Brightness.
- Contrast.
- Saturation.
- Temperature/tint.
- Sharpness where supported.
- Filters.
- Drawing and annotation.
- Blur.
- Pixelation.
- Sensitive-data redaction.
- Undo/redo.
- Before/after comparison.
- Editing history where practical.

Use non-destructive editing as the default. Save edits as a new version/copy unless the user explicitly chooses to replace the original. Never silently overwrite the source.

When saving an edited result:

1. Generate the output safely.
2. Validate that it can be decoded.
3. Import the result through the encrypted storage pipeline.
4. Verify the encrypted file.
5. Commit the database record.
6. Only then offer any source replacement/deletion operation.

## 3.5 Photo metadata and privacy

Implement:

- EXIF viewer.
- Image dimensions and file size.
- Date/time metadata where available.
- Camera make/model where available.
- GPS data viewer, only when the user opens details.
- Metadata sanitization for supported formats.
- Explicit disclosure when a format cannot be fully sanitized.
- Orientation handling.
- Optional metadata-preserving export.

Do not claim lossless or complete metadata removal unless the implementation verifies it for the relevant format.

## 3.6 Video gallery and playback

Provide:

- Dedicated Videos view.
- Video thumbnail grid.
- Duration badges.
- Resolution and file-size details.
- Continue Watching.
- Recently Played.
- Playback resume.
- Fullscreen Media3 player.
- Hardware decoder where supported and safe fallback behavior.
- Playback speeds (within supported player capabilities).
- Brightness and volume edge gestures.
- Seek gestures and double-tap seeking.
- Pinch-to-zoom and fit/fill modes.
- Audio track selection.
- Subtitle selection and loading for SRT/VTT where supported.
- Loop and A-B repeat.
- Timestamp bookmarks.
- Video trim/clip creation.
- Frame capture.
- Picture-in-Picture.
- Clear error states for unsupported codecs or corrupted files.

Retain existing player features rather than rewriting the player without cause.

## 3.7 Album management

Implement or improve:

- Create, rename, and delete album.
- Nested albums.
- Custom album name, icon, color, and cover.
- Album description.
- Pin/unpin.
- Reorder.
- Move media between albums.
- Assign media to more than one collection without duplicating the physical blob.
- Locked albums with PBKDF2-based authentication, using existing security patterns.
- Hide/show albums in the main Gallery view.
- Smart albums based on saved rules.
- Favorites collection.
- Far Gallery collection.
- Recently imported collection.

Distinguish a logical album/collection from an actual directory in the File Manager. Do not conflate them in the data model.

## 3.8 Batch operations

Support long-press multi-select and contextual actions:

- Select all visible items.
- Deselect all.
- Favorite/unfavorite.
- Tag/untag.
- Move to album.
- Copy to collection where it means a logical association.
- Export.
- EXIF sanitize where supported.
- Soft delete.
- Restore.
- Permanent secure shred.
- Show selected count and total size.

Use clear confirmation and progress for destructive or expensive operations.

## 3.9 Gallery Trash

Implement:

- Soft delete by default.
- Deleted timestamp.
- Restore one or multiple items.
- Restore all.
- Permanent deletion.
- Retention preference.
- Storage recovery estimate.
- Explicit permanent-delete confirmation.
- Secure encrypted-blob deletion with crash-safe cleanup.

Never equate soft delete with secure shredding. Ensure database rows, encrypted blobs, thumbnails, bookmarks, page notes, and related preferences are cleaned consistently during permanent deletion.

---

# 4. System Two — Complete Private File Manager

Create a dedicated File Manager screen and navigation flow. Do not simply rename the current Documents tab.

The File Manager must feel like a real file explorer, with folder hierarchy, breadcrumbs, file operations, sorting, filtering, previews, and storage information.

## 4.1 File Manager home

Provide entry points for:

- Internal Vault.
- All Files.
- Recent Files.
- Favorites.
- Downloads.
- Documents.
- Images.
- Videos.
- Audio.
- Archives.
- APK files.
- Large Files.
- Hidden Files (only within locations the app is allowed to inspect).
- Recently Deleted.
- User-authorized External Storage sources.
- Far Gallery.

Show a compact storage overview and recent file activity.

## 4.2 Folder navigation

Implement:

- Browse directory contents.
- Browse nested folders.
- Stable folder IDs.
- Parent-child directory relationships.
- Breadcrumb navigation.
- Back/forward navigation where meaningful.
- Create folder.
- Rename folder.
- Move folder.
- Copy folder.
- Delete folder.
- Folder properties.
- Folder item count.
- Folder size, calculated safely and asynchronously.
- Sort and filter.
- List view.
- Grid view.
- Folder favorites.
- Pinned locations.
- Search inside current directory.
- Global search across accessible locations.
- Refresh/rescan.
- Empty-folder state.
- Permission-lost state for external sources.

Use a proper virtual directory model for internal encrypted storage. Do not invent ordinary filesystem paths for encrypted blob files.

## 4.3 File operations

Implement genuine operations:

- Open.
- Preview.
- Rename.
- Copy.
- Move.
- Delete.
- Restore.
- Share.
- Import.
- Export.
- Multi-select.
- Batch rename where safe.
- Batch copy/move/delete.
- File properties.
- MIME type.
- Extension.
- File size.
- Available metadata.
- Creation/modification information when available.
- Checksum (SHA-256).
- Duplicate detection.

Use content streams and the appropriate URI/document APIs. Do not assume every URI resolves to a normal `java.io.File`.

## 4.4 Copy/move conflict handling

When the destination already contains a conflicting name, provide:

- Replace.
- Keep both (generate a collision-safe name).
- Skip.
- Compare details where possible.

Never silently overwrite.

For copy/move operations display:

- Source.
- Destination.
- Filename.
- File size.
- Progress.
- Transfer state.
- Cancel.
- Retry.
- Error details.

Verify the destination before deleting the source in a move operation. If source deletion is unsupported or denied, preserve the source and clearly report that the copy succeeded but the move did not fully complete.

## 4.5 File type handling

Provide real previews or open-with handling for:

- Images.
- Videos.
- Audio.
- PDF.
- TXT.
- JSON.
- XML.
- CSV.
- ZIP contents.
- Other formats supported by the application or installed handlers.

For DOC/DOCX, XLS/XLSX, PPT/PPTX, RAR, 7Z, APK, and uncommon formats, select a legitimate compatible library or use Android's Open With flow. Do not falsely claim editing or full preview support when only basic metadata is available.

For APK files, show basic package metadata only when it can be safely obtained. Installation must use the Android system installation flow and appropriate platform permissions; never silently install packages.

## 4.6 Archive manager

Implement ZIP support first:

- Create ZIP from selected files/folders.
- Extract ZIP.
- Browse archive contents.
- Extract selected entries.
- Choose destination.
- Show progress.
- Handle password-protected or unsupported archives with clear messaging.
- Validate extraction paths to prevent path traversal/zip-slip attacks.
- Prevent accidental overwrite during extraction.

Add RAR/7Z only if a suitable maintained library and compatible licensing are confirmed.

## 4.7 Built-in file tools

Add:

- Text viewer.
- Basic text editor with safe save behavior.
- JSON viewer/formatter.
- CSV preview.
- XML viewer.
- SHA-256 checksum tool.
- File comparison where meaningful.
- Duplicate finder.
- Large-file finder.
- Empty-folder finder.
- PDF properties/page preview.
- Transfer history.

Do not over-engineer a full office editor. Use supported previews or external handlers for complex office formats.

## 4.8 Storage analyzer

Show:

- Total encrypted vault usage.
- Media usage by type.
- Documents usage.
- Archive usage.
- Far Gallery usage.
- Largest files.
- Largest folders/virtual directories.
- Duplicate candidates.
- Orphaned encrypted blobs.
- Missing media records.
- Recoverable Trash size.
- Device storage information when the Android APIs provide it.

Differentiate encrypted vault usage from total device storage. Never represent an estimate as an exact value.

Cleanup recommendations must be advisory. Do not automatically delete files based on a heuristic.

---

# 5. System Three — Far Gallery Integration

This is a major product requirement.

## 5.1 Desired user experience

When a user hides a photo or video in Far Gallery, the same media should be imported into SIM Service's encrypted vault and appear inside a dedicated **Far Gallery** collection in Gallery and a corresponding **Far Gallery** virtual folder in File Manager.

The two views must reference the same underlying encrypted media record. Do not make duplicate encrypted copies for Gallery and File Manager.

The default import behavior must be **COPY AND ENCRYPT**. The original in Far Gallery must remain untouched unless the user explicitly chooses a supported move/delete workflow and confirms the required Android authorization.

## 5.2 Verify Far Gallery capabilities before implementing direct integration

First inspect any Far Gallery package information, documentation, source code, provider declarations, or supported share behavior supplied by the user or available to the development environment.

Determine whether Far Gallery exposes any supported mechanism:

- Official SDK/API.
- ContentProvider.
- DocumentProvider.
- Explicit Android Intent.
- `ACTION_SEND` or `ACTION_SEND_MULTIPLE`.
- Shared/export folder.
- Documented callback or event.

Do not assume Far Gallery's hidden media is accessible from another app's private directory or private database.

Do not use:

- Root-only access.
- Private database scraping.
- Unauthorized filesystem access.
- Accessibility-service automation to imitate user interactions.
- Deceptive permission workarounds.
- Undocumented APIs presented as guaranteed functionality.

If no direct integration is available, implement the best valid fallback and clearly document its limitations.

## 5.3 Integration strategy, in priority order

### Option A — Official direct app-to-app integration

If Far Gallery provides a supported contract:

1. Receive an event or media URI through the documented mechanism.
2. Validate sender/action and URI permissions as appropriate.
3. Validate URI readability, MIME type, size, and metadata.
4. Import through the existing encrypted repository pipeline.
5. Add the item to the Far Gallery collection/folder.
6. Return a success/failure result only if the documented contract supports it.
7. Make the import idempotent.

Do not invent the external app's package name, action strings, authority, permission model, or callback protocol. Obtain these from verified Far Gallery documentation or supplied source.

### Option B — User-authorized shared folder through SAF

If Far Gallery exports hidden media to a shared directory:

1. Show a Connect Far Gallery flow.
2. Ask the user to select the actual export/hidden-media directory using SAF.
3. Persist the returned URI and persistable permissions where supported.
4. Store the selected source in the existing source model or an appropriate dedicated connection model.
5. Scan only the selected directory and permitted descendants.
6. Discover new items and compare them against synchronization history.
7. Import verified items into encrypted internal storage.
8. Report missing permissions, unavailable source, and scan errors.

Do not promise instant event-driven detection when the implementation is based on periodic or on-open scanning.

### Option C — Android share receiver

Use the existing incoming share functionality as a fallback:

- Support single media and multiple media items.
- Validate incoming content URIs.
- Retain URI permissions only when supported and needed.
- Copy the content into encrypted internal storage.
- Associate it with the Far Gallery source when the user selects that source or the integration contract establishes it.
- Show import status and errors.

The fallback should not claim to automatically detect a Hide action if Far Gallery only offers manual sharing.

## 5.4 Far Gallery destinations

Create:

- Gallery album/collection: `Far Gallery`.
- File Manager virtual folder: `Far Gallery`.

Both should refer to the same encrypted media records.

Create media-type groupings where applicable:

- Photos.
- Videos.
- Audio (only if Far Gallery can provide it).
- Documents (only if Far Gallery can provide them).

Preserve original filenames, supported timestamps, MIME type, dimensions, duration, and other safe metadata. Store source identity and import time separately.

## 5.5 Far Gallery settings screen

Create a dedicated connection screen that shows:

- Connection status.
- Connection method (direct integration, SAF folder, or manual sharing).
- Authorized folder/source if applicable.
- Last successful synchronization.
- Imported item count.
- Imported encrypted storage usage.
- Pending imports.
- Failed imports.
- `Sync Now` action.
- Pause/resume synchronization.
- Reauthorize folder.
- Disconnect.
- Synchronization history.
- Error details and retry.

Provide controls for:

- Automatically import photos.
- Automatically import videos.
- Import audio/documents only if supported.
- Skip duplicates.
- Preserve original filenames.
- Preserve supported metadata.
- Require authentication before processing, where appropriate.
- Notify on success/failure.
- Manual-only import mode.
- Wi-Fi-only/charging-only scheduling where appropriate.

## 5.6 Import/synchronization algorithm

For each incoming item:

1. Receive a permitted URI or source document reference.
2. Validate the URI can be opened.
3. Read metadata without assuming it is complete.
4. Check MIME type and configured size limits.
5. Create or update a pending operation journal record.
6. Calculate a content-based fingerprint when feasible.
7. Check the sync database for an already imported item.
8. Stream the content into encrypted vault storage.
9. Verify the encrypted blob/header/integrity according to the encryption format.
10. Commit the Room media record and Far Gallery association in a safe transaction or recoverable sequence.
11. Mark the operation completed.
12. Update the Far Gallery album and virtual folder views.
13. Notify the user if notifications are enabled.

Requirements:

- Idempotency: repeated syncs must not create duplicate records.
- Recovery: interrupted operations must be safely resumed or rolled back.
- Concurrency: two sync workers must not import the same item simultaneously.
- Integrity: no success state before the encrypted destination and database record are valid.
- Source preservation: do not silently delete the original.
- Deletion independence: deleting an item from Far Gallery must not silently delete its SIM Service encrypted copy.
- User control: provide explicit source and destination behavior.

Use WorkManager or another appropriate Android background mechanism for deferred work. Do not promise continuous background execution or instant sync where Android or Far Gallery does not support it.

---

# 6. Shared Storage and Data Architecture

## 6.1 One storage backend

Gallery, File Manager, Albums, and Far Gallery must share the existing encrypted media storage backend.

A file should have one encrypted physical representation inside the vault, while multiple logical references/collections can display it.

Retain:

- Android Keystore key handling.
- AES-256-GCM encryption format and backward compatibility.
- Existing `vblob://` storage semantics.
- Encrypted media bridge.
- Existing repository/delegate design.
- Existing Room database data.
- Existing operation journaling.

Do not change encryption formats or key derivation without a migration and recovery plan.

## 6.2 Virtual directory model

Inspect the current schema and implement a proper directory model for the File Manager. A possible entity is:

- `VaultDirectoryEntity`
  - Stable directory ID.
  - Parent directory ID, nullable for root.
  - Directory name.
  - Created/modified timestamps.
  - Optional source/provider identity.
  - Optional attributes appropriate to a virtual directory.

Associate media/file records with directory IDs without relying solely on mutable path strings. Consider how existing `folderName`, `originalDirectory`, `sourceId`, and album relationships should migrate.

Keep these concepts separate:

- Physical encrypted blob location.
- Virtual File Manager directory.
- Gallery album/collection.
- External SAF source directory.
- Original import URI/path metadata.

Do not use `VaultAlbumEntity` as a substitute for all file-system directories if that would break its existing album semantics.

## 6.3 Far Gallery records

Inspect whether existing `SourceEntity` and `OperationJournalEntity` can safely support the connection and sync history. If not, add appropriately normalized entities, such as:

- `FarGalleryConnectionEntity`.
- `FarGallerySyncItemEntity`.

Keep source URI permissions and sensitive identifiers out of logs. Store only what is necessary and protect them using appropriate Android storage/security practices.

## 6.4 Database migrations

- Add Room migrations from the actual current schema version.
- Do not destructively rebuild the database.
- Preserve existing media and album records.
- Add indexes for frequently queried directory, source, media type, date, and sync fields.
- Add migration tests using representative existing databases.
- Verify restore/backup compatibility.

---

# 7. UI/UX — iOS-Inspired Liquid Glass Design

Redesign the unlocked vault UI with a refined, Apple-inspired Liquid Glass aesthetic implemented natively in Jetpack Compose.

This is a visual direction, not a request to copy Apple's proprietary assets or reproduce iOS exactly.

## 7.1 Visual language

Use:

- Deep AMOLED black and midnight surfaces.
- Subtle aurora gradients.
- Frosted/translucent glass cards.
- Restrained background blur.
- Fine translucent borders.
- Soft inner highlights.
- Layered depth.
- Gentle shadows.
- Consistent rounded corners.
- Floating glass navigation.
- Rounded, consistent iconography.
- Smooth spring-based motion.

Avoid:

- Excessive neon.
- Strong glow on every component.
- Too many unrelated accent colors.
- Low-contrast text over blur.
- Overloaded screens.
- Decorative controls without functionality.

Reuse and refine existing `VaultPalette`, `Color`, `Type`, `Dimens`, `Motion`, and theme components rather than adding a second conflicting design system.

## 7.2 Home dashboard

Redesign the unlocked Home dashboard with:

- Clear top header.
- Global search.
- Security status.
- Vault storage card.
- Recently added media carousel.
- Pinned albums.
- Recent activity.
- Continue Watching/recently played.
- Quick actions for Import, Camera, Scanner, Gallery, Files, Wallet, and Browser.
- Far Gallery connection/sync status.
- Storage insights.

Allow users to customize dashboard sections where practical.

## 7.3 Primary navigation

Recommended primary destinations:

- Home.
- Gallery.
- Files.
- Albums.
- Tools.
- Settings.

Use:

- Floating bottom glass navigation on compact phones.
- Navigation rail or adaptive navigation on medium/expanded widths.
- Split-pane/detail layouts where they materially improve tablet/foldable usability.

Keep touch targets accessible. Preserve predictable Android back behavior.

## 7.4 Gallery visual design

- Large, clear thumbnails.
- Date/timeline separators.
- Minimal media overlays.
- Video duration badges.
- Consistent selection indicators.
- Floating batch-action bar.
- Immersive photo/video viewers.
- Glass contextual sheets.

## 7.5 File Manager visual design

- Clear folder hierarchy.
- Breadcrumbs.
- File-type icons.
- Readable filenames.
- File sizes and relevant details.
- List/grid toggle.
- Sorting/filtering controls.
- Transfer progress panels.
- Contextual file-operation sheets.

Gallery and File Manager should look like parts of one premium app but must retain distinct interaction models.

## 7.6 Settings and integration design

Organize settings into:

- Security.
- Gallery.
- File Manager.
- Far Gallery Integration.
- Storage.
- Backup.
- Appearance.
- Playback.
- Browser.
- Privacy.
- Language.
- About.

Use grouped settings, clear descriptions, and search where practical.

## 7.7 Accessibility and responsiveness

- Maintain at least 48 dp touch targets.
- Respect system font scaling.
- Provide high-contrast settings.
- Respect reduced-motion preferences.
- Provide blur-reduction/fallback behavior.
- Add meaningful TalkBack descriptions.
- Support English and Urdu translations.
- Support RTL layout correctly for Urdu.
- Test compact phones, tablets, and foldables.

## 7.8 Disguise screen requirement

The Liquid Glass redesign applies primarily to the authenticated vault.

Preserve the ordinary utility appearance and existing functionality of:

- SIM Service cover.
- Calculator cover.
- Notes cover.
- Weather cover.
- Desk Clock cover.

Do not expose obvious vault branding or Gallery/File Manager shortcuts on cover screens unless the existing disguise behavior explicitly supports them.

---

# 8. Existing Known Issues to Verify and Fix

The supplied architecture guide reports the following issues. Confirm each in source code before changing it.

## 8.1 Launcher alias bug

- `DisguiseLauncherManager.applyDisguise()` reportedly maps the SIM Service mode to `MainActivity` while other modes use aliases targeting it.
- Disabling `MainActivity` can break aliases and explicit entry points.
- Proposed fix: create/use a dedicated SIM Service activity alias, remove launcher exposure from the base activity, and keep the target activity enabled.
- Verify manifest declarations, aliases, notifications, shortcuts, share intents, and Quick Settings behavior.

## 8.2 Vault Health Auditor `vblob://` bug

- `VaultHealthAuditor.isUriReadable()` reportedly recognizes ordinary file/content URIs but not encrypted blob URIs.
- This can mark valid encrypted media as broken and potentially remove valid DB records during repair.
- Add a dedicated encrypted-blob validation path that resolves the blob safely and validates its header/integrity using the real encryption APIs.
- Scan for unreferenced blobs separately.
- Repair must be dry-run first and must not delete valid records.
- Report actual bytes removed rather than estimated directory size.

## 8.3 Duplicate Finder encrypted-blob limitation

- `DuplicateFinder` reportedly lacks correct encrypted-blob content reading.
- Add safe content hashing or encrypted read-slice support using the existing cipher APIs.
- Do not hash random URI/UUID strings as a substitute for content identity.
- Avoid exposing plaintext to persistent temporary files.

## 8.4 Navigation back-stack bug

- Some screens reportedly navigate directly to `VaultMain` rather than popping the actual stack.
- Use consistent `popBackStack()` behavior with a safe fallback.
- Preserve entry context when opening items from Gallery Checklist, Duplicates, albums, or Wallet/browser flows.
- Prevent duplicate navigation stack entries.

## 8.5 Audio mini-player consistency

- The mini-player reportedly disappears on some secondary screens.
- Host it in a shared authenticated-vault scaffold or a carefully tested shared wrapper.
- Avoid overlap with bottom controls, FABs, and navigation.

## 8.6 Orphaned document preferences

- Permanently deleted media must also clean associated PDF bookmarks and page notes.
- Centralize permanent-delete cleanup for Room records, preferences, thumbnails, and encrypted blobs.

## 8.7 Backup coverage

- Verify whether v2 encrypted backups include Secret Wallet entries, bookmarks, album metadata, PDF notes, and any newly added File Manager/Far Gallery data.
- Extend backup/restore with backward compatibility.
- Add dry-run verification and tests before enabling restore.

## 8.8 EXIF and image orientation

- Verify EXIF orientation in encrypted image thumbnail decoding.
- Expand metadata sanitization only where format-specific handling is correct.
- Do not claim full sanitization for unsupported formats.

## 8.9 Documentation/dependency cleanup

- Update outdated README architecture and feature claims.
- Remove unused dependencies/permissions only after confirming they are not used elsewhere.
- Keep Gradle catalog and documentation synchronized with actual code.

---

# 9. Additional Improvements and Tools

Consider implementing the following after core Gallery, File Manager, and Far Gallery workflows are stable:

## 9.1 Smart organization

- Smart albums by date/type/source.
- Screenshot grouping where reliable metadata exists.
- Large-file collections.
- Recent imports.
- Far Gallery imports.
- Saved filters and searches.
- User-defined organization rules.

Do not use cloud AI by default for private media. Prefer local deterministic metadata rules and optional on-device processing.

## 9.2 Secure import/export

- Import inbox.
- Import queue.
- Export queue.
- Transfer history.
- Export warnings.
- Temporary export cleanup.
- User-confirmed destination.
- File checksum verification.

Explain that exported files are outside the vault's encryption boundary and can be copied by the receiving application or recipient.

## 9.3 Better backup/recovery

- Encrypted backup scheduling.
- Backup history.
- Backup integrity checks.
- Restore preview.
- Partial restore where safely supported.
- Media count and byte verification.
- Wallet and Far Gallery metadata coverage.
- Recovery guidance for lost keys/passphrases.

## 9.4 Playback improvements

- Persistent audio mini-player.
- MediaSessionService where supported/configured correctly.
- Notification and lock-screen controls.
- Queue management.
- Sleep timer.
- Player preferences.
- Subtitle handling.

## 9.5 Security improvements

- Clear biometric/decoy behavior.
- Configurable auto-lock.
- Secure temporary-file cleanup.
- Better encrypted thumbnail lifecycle.
- Stronger repair dry-run.
- Audit history.
- Secure sharing flow.
- Optional re-authentication for destructive actions.

Avoid adding high-risk features that could damage user data without a clear threat model and recovery path.

---

# 10. Performance and Engineering Requirements

The application must remain responsive with thousands of media items and large files.

Implement:

- Room/database-backed pagination.
- Indexed queries for frequent filters.
- Efficient Coil thumbnail loading for encrypted blobs.
- Bounded thumbnail and memory caches.
- Streaming encryption/decryption for large content.
- Background metadata extraction.
- Background hashing.
- Work cancellation.
- Bounded concurrency.
- Main-thread safety.
- Low-storage handling.
- Permission-loss handling.
- Interrupted operation recovery.
- Structured, sanitized logging.
- Stable item keys in Compose lazy layouts.

Never decode full-resolution images for grid thumbnails. Never read multi-gigabyte media fully into memory. Never block the main thread with hashing, compression, directory-size calculation, or media metadata scans.

Do not add a new dependency without reviewing maintenance status, licensing, minimum SDK compatibility, security implications, and whether an existing library already solves the requirement.

---

# 11. Suggested Code Organization

Use the current architecture and naming conventions. The following are suggested responsibilities, not mandates to duplicate existing classes.

Possible Gallery components:

- `ui/screens/gallery/GalleryScreen.kt`
- `ui/screens/gallery/GallerySections.kt`
- `ui/screens/gallery/GalleryGrid.kt`
- `ui/screens/gallery/GalleryTimeline.kt`
- `ui/screens/gallery/GalleryFiltersSheet.kt`
- `ui/screens/gallery/GallerySelectionBar.kt`
- Existing photo/video viewer modules, extended rather than replaced.

Possible File Manager components:

- `ui/screens/filemanager/FileManagerScreen.kt`
- `ui/screens/filemanager/FileManagerHome.kt`
- `ui/screens/filemanager/DirectoryBrowser.kt`
- `ui/screens/filemanager/FileListItem.kt`
- `ui/screens/filemanager/FileGrid.kt`
- `ui/screens/filemanager/FilePropertiesSheet.kt`
- `ui/screens/filemanager/FileOperationDialogs.kt`
- `ui/screens/filemanager/StorageAnalyzerScreen.kt`

Possible domain/data components:

- `data/model/VaultDirectoryEntity.kt`
- `data/model/FarGalleryConnectionEntity.kt` if needed.
- `data/model/FarGallerySyncItemEntity.kt` if needed.
- `data/repository/VaultDirectoryRepository.kt`
- `data/repository/FileOperationRepository.kt`
- `data/repository/FarGallerySyncRepository.kt`
- `data/background/FarGallerySyncWorker.kt`
- `security/FarGalleryImportReceiver.kt` or an appropriately located receiver/handler.
- `viewmodel/GalleryDelegate.kt`
- `viewmodel/FileManagerDelegate.kt`
- `viewmodel/FarGalleryDelegate.kt`

Possible design components:

- Shared Glass card/surface components.
- Shared glass bottom sheets.
- Shared toolbar and contextual menu components.
- Shared file/media selection controls.
- Shared transfer progress components.

Do not create new classes if equivalent working classes already exist. Prefer extending and modularizing the current implementation.

Keep new Kotlin files focused and consistent with the existing project's approximately 500-line modularity convention.

---

# 12. Development Phases and Required Outputs

Work incrementally. Complete and verify each phase before proceeding to dependent phases.

## Phase 1 — Repository audit and stability

Tasks:

- Inspect repository.
- Verify architecture and current functionality.
- Reproduce/confirm known bugs.
- Fix high-severity launcher, encrypted-blob audit, duplicate detection, navigation, and cleanup issues.
- Add regression tests.

Required output:

- Audit report.
- Confirmed issue list.
- Files changed.
- Tests run and actual results.

## Phase 2 — Shared storage and directory architecture

Tasks:

- Design directory model.
- Design Gallery/File Manager shared records.
- Add safe Room migration.
- Implement shared file operations.
- Add conflict handling and operation recovery.
- Verify encryption compatibility.

Required output:

- Schema diagram or description.
- Migration details.
- Repository/delegate structure.
- Tests for directory and file operations.

## Phase 3 — Complete Gallery

Tasks:

- Gallery navigation and home.
- Photos/Videos views.
- Timeline.
- Album improvements.
- Photo viewer/editor improvements.
- Video player improvements.
- Batch operations.
- Trash.

Required output:

- Working Gallery screens.
- Functional feature report.
- UI tests and domain tests.

## Phase 4 — Complete File Manager

Tasks:

- File Manager home.
- Folder hierarchy.
- Breadcrumb navigation.
- Real copy/move/rename/delete.
- File previews.
- ZIP handling.
- Search/filter/sort.
- Storage analyzer.

Required output:

- Working File Manager screens.
- Supported format matrix.
- File operation tests.
- Permission/unsupported-format limitations.

## Phase 5 — Far Gallery integration

Tasks:

- Verify Far Gallery integration capabilities.
- Implement official direct method if verified.
- Otherwise implement SAF folder connection and share receiver fallback.
- Create Far Gallery collection and virtual folder.
- Implement encrypted import and idempotency.
- Implement sync status, retries, history, and error recovery.

Required output:

- Actual integration method used.
- Any external Far Gallery requirements.
- Working connection screen.
- Sync test report.
- Honest limitations.

## Phase 6 — Liquid Glass UI redesign

Tasks:

- Refine design system tokens.
- Redesign authenticated Home.
- Redesign Gallery.
- Redesign File Manager.
- Redesign Albums and settings.
- Add consistent motion, blur, borders, surfaces, and adaptive layouts.
- Preserve disguise cover screens.

Required output:

- Screens updated.
- Design tokens/components added.
- Accessibility and adaptive-layout report.

## Phase 7 — Advanced tools and quality improvements

Tasks:

- Storage tools.
- Duplicate workflows.
- Archive support.
- Import/export history.
- Backup coverage.
- Mini-player consistency.
- Localization.

Required output:

- Implemented feature list.
- Dependency/license review.
- Backup and restore tests.

## Phase 8 — Final verification

Tasks:

- Run unit tests.
- Run Compose UI tests.
- Run Room migration tests.
- Run Android lint.
- Build debug APK.
- Build release variant if signing configuration is available.
- Test on physical/emulated Android devices where available.
- Validate data integrity and existing feature regression.

Required output:

- Exact build commands.
- Exact test commands.
- Pass/fail results.
- Environment-related failures distinguished from code failures.
- Known limitations.
- Final changed-file summary.

---

# 13. Acceptance Criteria

The work is not complete until the following requirements are met or their genuine platform limitations are clearly documented.

## Gallery

- Actual encrypted photos appear in Gallery.
- Actual encrypted videos appear in Gallery.
- Photos and Videos have dedicated browsing views.
- Timeline and sorting work.
- Album management works.
- Search and filters return real results.
- Fullscreen photo viewer works.
- Video playback works for supported formats.
- Editing saves verified output safely.
- Batch actions work.
- Trash and restoration work.

## File Manager

- Real folder navigation works.
- Breadcrumbs and nested folders work.
- Real file/folder copy, move, rename, and delete work.
- Conflict resolution works.
- Supported previews open actual file content.
- ZIP create/extract works if included in the selected implementation.
- Storage analyzer uses actual or clearly labeled estimated values.
- Failed file operations do not corrupt records or silently delete sources.

## Shared storage

- Gallery and File Manager reference the same underlying media record/blob.
- No redundant encrypted copy is created just because a record appears in multiple views.
- Virtual folders and albums remain distinct concepts.
- Database migrations preserve existing user data.
- Encrypted blob integrity can be checked safely.

## Far Gallery

- The actual supported integration method is identified and documented.
- The connection screen works.
- Imported media is encrypted in SIM Service.
- A Far Gallery collection appears in Gallery.
- A Far Gallery folder appears in File Manager.
- Both reference the same imported media records.
- Repeated sync does not duplicate records.
- Interrupted sync can be retried/recovered.
- Original media is not silently deleted.
- If Far Gallery does not expose an event API, the app does not falsely claim instantaneous Hide-event synchronization.

## Security and regression

- Master PIN remains functional.
- Biometric authentication remains functional.
- Decoy isolation remains functional.
- Cover disguises remain functional.
- Existing media remains decryptable.
- Backup/restore compatibility is verified.
- Temporary plaintext is cleaned after success, failure, and cancellation.
- No destructive repair runs without validation and confirmation.

## UI/UX

- Authenticated screens use a consistent Liquid Glass design system.
- Gallery and File Manager are visually consistent but functionally distinct.
- Navigation adapts to phone/tablet/foldable widths.
- Text remains readable over translucent surfaces.
- Accessibility and localization are considered.
- All visible controls perform their advertised actions.

---

# 14. Mandatory Engineering Rules

1. Do not rewrite the entire app from scratch.
2. Do not remove existing working features.
3. Do not replace encrypted storage with plaintext storage.
4. Do not change the encryption format without a compatibility/migration plan.
5. Do not delete or rebuild the Room database to avoid writing a migration.
6. Do not introduce a second, competing navigation architecture without strong justification.
7. Do not create duplicate implementations of existing working utilities.
8. Do not use fake/mock media in production screens.
9. Do not create buttons that do nothing.
10. Do not report a feature as complete unless it is wired to real data and tested.
11. Do not invent Far Gallery API details.
12. Do not bypass Android storage/privacy protections.
13. Do not silently delete source files after a copy.
14. Do not run expensive media operations on the main thread.
15. Do not store plaintext secrets or decrypted media unnecessarily.
16. Do not log PINs, secret wallet data, sensitive file contents, or private URIs.
17. Do not hide failed operations from the user.
18. Do not overstate test/build results.
19. Keep architecture documentation and README updated.
20. Prefer small, reviewable, tested changes over a single enormous rewrite.

---

# 15. Final Deliverables

At completion, provide:

1. Repository audit summary.
2. Confirmed bugs and fixes.
3. New Gallery functionality.
4. New File Manager functionality.
5. Far Gallery integration method and verified limitations.
6. New/modified architecture and file structure.
7. Room schema changes and migrations.
8. Encryption/storage compatibility assessment.
9. UI/UX redesign summary.
10. Accessibility/localization summary.
11. Tests executed and their real results.
12. Build results and exact commands.
13. Remaining limitations and recommended next steps.
14. A changed-file summary grouped by feature.

If the task is too large for one coding iteration, do not attempt an unsafe partial rewrite. Complete the current phase, test it, document exactly what remains, and continue in the next implementation step.

---

# Final Instruction

Build SIM Service as a complete private media ecosystem with:

- A genuine Photos & Videos Gallery.
- A genuine, advanced File Manager.
- A shared encrypted storage backend.
- A dedicated Far Gallery integration and import workflow.
- A refined iOS-inspired Liquid Glass interface.
- Reliable security, backup, recovery, and data integrity.

The application must be genuinely functional—not just visually attractive. Preserve the existing project's identity, user data, encryption compatibility, and working features. Prioritize correctness, privacy, usability, reliability, and maintainability over unnecessary complexity.
