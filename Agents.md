# QR & Barcode Scanner - Project Documentation for AI Agents

This file is the shared project memory for all AI agents working on this repository. Keep it up to date whenever a change introduces relevant architecture decisions, workflows, integration details, or pitfalls that future developers and agents need to know.

## Project Overview
The **QR & Barcode Scanner** is a modern Android application for scanning, generating, storing, exporting, and acting on QR codes and barcodes. It follows current Android best practices and uses a modular Kotlin/Compose tech stack.

## Technical Specifications (Update May 2026)
- **Minimum SDK:** 26 (Android 8.0)
- **Target SDK:** 35 (Android 15)
- **Language:** Kotlin 2.3.21 (with AGP built-in support)
- **UI Framework:** Jetpack Compose (using Kotlin Compose Compiler Plugin)
- **Build System:** Gradle 9.5.1
- **Android Gradle Plugin (AGP):** 9.2.1
- **Dependency Injection:** Hilt 2.59.2
- **Database:** Room 2.8.4
- **Local Storage:** DataStore Preferences 1.1.1
- **Scanning Engine:** ML Kit Barcode Scanning 17.3.0
- **Generation Engine:** ZXing 3.5.3
- **Camera Support:** CameraX 1.4.0 (Compatible with 16 KB page size devices)
- **Networking:** OkHttp 4.12.0
- **Java Toolchain:** Java 17 via `kotlin { jvmToolchain(17) }`
- **Application ID / Namespace:** `com.gamingfynn.qrbarcodescanner`
- **Current Version:** `versionCode 14`, `versionName 1.2.2`

## Project Structure
- `ui/`: Contains Compose screens and components (Scanner, Generator, History, Settings).
- `data/`: Data sources including Room database and DataStore.
- `domain/`: Business logic and models.
- `util/`: Helper classes (UpdateManager, LocaleHelper).

## Architecture & Implementation Notes
- The app uses a Compose-first UI with Material 3 components and feature-focused screens.
- Hilt is used for dependency injection; keep dependencies injectable instead of constructing shared services directly inside UI code.
- Room stores scan history and related metadata locally. Room schema and migrations must remain safe for existing installations.
- DataStore Preferences stores user-facing settings such as dark mode, language, feedback options, duplicate protection, private mode, and cleanup preferences.
- CameraX owns the camera lifecycle. Scanner changes must be careful about lifecycle cleanup when navigating between Scanner, Generator, History, and Settings.
- ML Kit is the live scanning engine; ZXing is the generation engine. Avoid mixing responsibilities unless there is a clear technical reason.
- Generator payloads are built by pure helpers in `util/QrPayloadBuilder.kt` and rendered on `Dispatchers.Default` by `QrBitmapGenerator` through the injectable `QrCodeGenerator` interface. `GeneratorViewModel` requests generation only from input/style setters, debounces requests, and cancels stale work with `collectLatest`; never derive generation triggers from the whole UI state, because writing the generated bitmap back into state would cause an endless loop.
- History search keeps the text field state immediate and debounces only the database query. Filtering, sorting, and date cutoffs live in pure helpers in `ui/history/HistoryFilters.kt` with injected `now` and `timeZone` so they stay JVM-testable. Statistics and selected-scan export use the unfiltered `allScans` list. Selection is pruned to the visible scan IDs whenever search or filters change, and deletes can be restored through the undo snackbar.
- Backup and CSV export use suspend gateway/manager APIs returning sealed result types (`Success`, `Empty`, `Error`, `Invalid`). File and share work runs on `Dispatchers.IO`; launching the share chooser runs on `Dispatchers.Main`. Errors surface as localized string resource IDs with snackbar feedback in Settings and History; never show raw exception text. Backup export reads scans with `repository.getAllScans().first()` instead of a `WhileSubscribed` state, `BackupCodec` validates required JSON fields and falls back to `OTHER` for missing or unknown categories, and CSV output uses every-field RFC-4180 escaping, a UTF-8 BOM, and CRLF row endings.
- `SettingsDataStore` is an interface bound to `PreferencesSettingsDataStore` so settings ViewModels can be tested with fake data stores.
- `ScannerScreen` keys `CameraPreview` by lens and retry key, so each lens switch or retry disposes the old preview cleanly. `CameraPreview` runs frame analysis on a dedicated executor, posts ML Kit callbacks to the main executor, tracks in-flight frame tasks to close the ML Kit scanner only after the last task completes, and always closes each `ImageProxy`. Disposal clears the analyzer, unbinds only its own use cases, and shuts the executor down gracefully. Camera provider, missing-lens, and bind errors are reported as typed `CameraError` values and shown as a localized retry overlay. Permanently denied camera permission shows a settings hint in `PermissionDialog`. `ScanFrame` draws in an offscreen layer for `BlendMode.Clear`. Gallery images are decoded on `Dispatchers.IO`, the first barcode with a non-null `rawValue` is chosen through the testable `selectFirstBarcodeWithValue` helper, and scans are stored through `ScanHistoryRepository`. Batch mode counts every scan and labels the counter as scanned, including in private mode.
- `ContentParser` is pure Kotlin without Android `Uri` so it stays JVM-testable. It handles prefixes case-insensitively, decodes `mailto:` query escapes, parses escaped `WIFI:`/`MATMSG:` fields in any order, unfolds vCard lines, reads `FN`/`N`/`ORG`/`TEL` with parameters/`EMAIL`, and exposes `ScanContent.Contact.organization`. Result-sheet actions are typed as `ScanAction`; the sheet closes after each action and copy actions show localized feedback. Google search falls back to a browser search, contact intents omit blank extras, and Wi-Fi copy uses `QrPayloadBuilder`. Wi-Fi connect on Android 10+ launches the `Settings.ACTION_WIFI_ADD_NETWORKS` system dialog with `WifiNetworkSuggestion` after requesting location (API 29–32) or nearby-Wi-Fi (API 33+) permission; Android 8/9, WEP, invalid data, denied permission, and missing handlers fall back to copying the payload with a localized notice instead of reporting a false connection.
- `AutoDeleteUseCase` runs from `ScannerApp.onCreate` on an application-scoped IO coroutine so expired scans are cleaned without opening Settings; `SettingsViewModel.setAutoDeleteDays` also triggers it immediately. `ScanHistoryRepository` implements `ScanHistoryCleaner`, bound in Hilt, and use-case tests use a fake cleaner. History lock is gated in `HistoryScreen` with the testable `HistoryLockGate` and `KeyguardManager.createConfirmDeviceCredentialIntent`; `MainActivity` passes the nullable history-lock setting so content is not shown before it is resolved, and `ON_STOP` re-locks the gate. Settings sliders keep local state and persist only on `onValueChangeFinished`; the duplicate-window default is 2000 ms on a 1000-ms grid. `QrImageExporter` uses suspend functions and `QrImageExportResult` with localized string resources; file IO runs on `Dispatchers.IO`, failed saves delete pending entries, and sharing uses a localized chooser title. Android 8/9 asks for storage permission before saving a QR code to the gallery.
- `MainActivity` uses `singleTop` and handles deep links in both `onCreate` (fresh launch only) and `onNewIntent`; routes are forwarded to `MainScreen`, which skips navigation when the target route is already open. Deep-link targets are parsed by pure `util/DeepLinkParser.kt` (`deepLinkTarget`) and covered by JVM tests; match the target after `qrscanner://` instead of `contains("scan")`, because the scheme itself contains `scan`. Automatic cloud backup excludes the `scan_database` files and `datastore/settings.preferences_pb` in `backup_rules.xml` and `data_extraction_rules.xml`; `allowBackup` stays true so device-to-device transfer and explicit JSON backup keep working. Room schema export is enabled through `ksp { arg("room.schemaLocation", "$projectDir/schemas") }`, and the version 2 schema is checked in under `app/schemas/`.
- OkHttp is used by the update flow. Keep network behavior resilient and avoid blocking UI code.
- Edge-to-edge behavior and system bars are part of the app experience. UI changes must be checked for status bar and navigation bar overlap. Screen content sits above the bottom navigation bar inside `MainScreen`'s scaffold, so apply only top and horizontal `safeDrawing` insets to screen content to avoid double bottom padding. `MainActivity` passes the resolved `darkTheme` into `MainScreen` so manual light/dark settings stay consistent with `QRScannerTheme` instead of re-reading the system theme.
- Localization: user-facing text, input placeholders, and content descriptions live in both `values/strings.xml` and `values-de/strings.xml`; both app names are `QR & Barcode Scanner`. The language preference defaults to `system` (`LocaleHelper.SYSTEM_LANGUAGE`) and maps to an empty `LocaleListCompat` so the app follows the Android system language; English and German can be selected explicitly. Release-note language comes from `LocalConfiguration` (the effective app locale), not from the stored preference. The Scanner batch chip uses theme `primary`/`onPrimary` colors so its selected state stays readable in light and dark themes.
- The project intentionally uses the Kotlin Compose Compiler Plugin and Kotlin 2.x conventions. Do not reintroduce legacy `kotlinOptions`; use the top-level `kotlin {}` block and Java/Kotlin toolchains.
- The visual system uses a distinctive neon-night scanner language: deep-space surfaces, cyan/violet signal accents, custom rounded shapes, atmospheric gradients, and an animated scan reticle. Preserve this identity when adding UI.

## Core Features
- **Scanner:** Real-time scanning using ML Kit and CameraX.
- **Generator:** Create QR codes (Text, URL, WiFi, etc.) and Barcodes (EAN, UPC, Code 128, etc.) with real-time validation.
- **History:** Local storage of scanned results with action triggers.
- **Settings:** App-wide configurations for Dark Mode, Language, Feedback, and Update checks.
- **Update Manager:** Checks for new releases directly from the GitHub repository.
- **Private Mode:** Allows scans without saving them to history.
- **Duplicate Protection:** Prevents repeated scans within a configurable time window.
- **Export & Share:** Supports CSV export for history and PNG/share flows for generated QR codes.
- **Backup/Restore:** Supports scan history import/export.

## Developer & Agent Guidelines
0. **Living documentation:** Keep both `README.md` and `AGENTS.md` up to date at all times. Any change to architecture, behavior, workflows, build requirements, release/update behavior, or recurring pitfalls must update the relevant documentation in the same change.
1. **Read this file first:** Before changing code, read `Agents.md` and follow the project-specific guidance in it.
2. **Respect existing work:** The worktree may contain user changes. Do not revert, overwrite, or clean up unrelated changes unless the user explicitly asks for it.
3. **Build Integrity:** After every modification, a full build check must be performed to ensure no errors were introduced. Use `./gradlew assembleDebug` on Unix-like shells or `.\gradlew.bat assembleDebug` on Windows.
4. **No Automatic Commits or Pushes:** AI agents are strictly forbidden from performing Git commits or pushes to GitHub. All changes must be reviewed and committed manually by the user.
5. **Release Documentation:** For every version upgrade or user-visible release change, update the central `RELEASE_NOTES.md` file in the repository root. Preserve all previous notes in reverse chronological order.
6. **Project Knowledge Maintenance:** If a change introduces a new architectural decision, integration behavior, workflow requirement, migration rule, or recurring pitfall, add it to this `Agents.md` file.
7. **16 KB Compatibility:** All native libraries and build configurations must remain compatible with 16 KB page size devices, which is required for Target API 35+ readiness. Keep `jniLibs.useLegacyPackaging = false` unless there is a documented reason to change it.
8. **Kotlin 2.0+ Rules:** Be mindful of stricter type inference and the removal of legacy `kotlinOptions`. Use `jvmToolchain` and the top-level `kotlin {}` block for configuration.
9. **Room Migrations:** Any database schema change must include a safe migration path for existing users. Never rely on destructive migrations unless the user explicitly approves that trade-off.
10. **UI Quality:** UI changes must remain visually consistent with Material 3, responsive across screen sizes, accessible, and safe around system bars.
11. **Scanner Stability:** Any CameraX, ML Kit, or navigation change must be checked for lifecycle regressions, especially when switching between scanner, history, generator, and settings.
12. **Update Flow:** Update checks compare app versions against GitHub releases. Preserve semantic version handling and avoid changes that can trigger repeated update prompts for the same or older versions.
    When GitHub reports a newer release with an APK asset, the app shows a non-dismissable required-update dialog. The old version remains blocked until the user starts the update flow. Release notes can be localized by adding clear German/English sections to the GitHub release body, for example `## Deutsch` and `## English`; otherwise the full release body is used as fallback. The update dialog renders the section as plain text, so keep the GitHub release body free of Markdown headings, bold markers, and backticks.
    The release source is configured through the `UPDATE_REPO_OWNER` and `UPDATE_REPO_NAME` BuildConfig fields in `app/build.gradle.kts`. The repository and its APK release asset must be publicly reachable without authentication; private repositories return 404 to the app's anonymous GitHub API request. Version comparison and release-note parsing are pure helpers in `util/UpdateParser.kt` and must stay covered by JVM unit tests. Update failures use typed `UpdateInstallResult` values and localized strings; never show raw exception text. Do not reintroduce a dismissible update banner; the required-update dialog is the single update surface.
13. **Localization:** User-facing strings should remain localization-friendly. When adding visible text, check existing string resource patterns before hardcoding.
14. **Verification Notes:** When finalizing work, report what was changed, what build/test command was run, and provide a summary of the changes for the user's manual commit. **The suggested commit message must summarize all changes made since the last actual commit in the repository, not just the changes from the last prompt.**
15. **No AI or Tool Attribution:** Commit messages must never contain co-author trailers (`Co-Authored-By`), "Generated with ..." lines, or any mention of AI tools or assistants (for example Codebuff). Do not add AI or tool attribution to commits, pull requests, code comments, or documentation. A commit message contains only the project's own subject and description.

## Standard Agent Workflow
0. Read and update `README.md` and `AGENTS.md` whenever the task changes documented behavior, architecture, setup, or recurring pitfalls.
1. Inspect the current worktree with `git status --short`.
2. Read the files relevant to the request before editing.
3. Make narrowly scoped changes that match the existing architecture and style.
4. Run formatting or focused tests when relevant.
5. Run the full debug build with `.\gradlew.bat assembleDebug` from the repository root.
6. Review the diff with `git diff`.
7. Summarize the result, including build status and a suggested commit message for the user. **The commit message must reflect all changes since the last Git commit, encompassing the entire task/feature progress.** Never add co-author trailers or AI/tool attribution to commit messages.

## Versioning & Release Notes
- The Android version is defined in `app/build.gradle.kts` via `versionCode` and `versionName`. The current release is `versionCode 14`, `versionName 1.2.2`.
- Every release/version bump must update `RELEASE_NOTES.md` with a new top entry.
- Keep release notes concise, user-readable, and grouped by sections such as `Added`, `Changed`, `Fixed`, or `Technical`.
- Do not remove historical release notes.
- If a change is internal only and does not ship a new version, release notes are optional unless the user asks for them.

## Important Pitfalls
- Camera lifecycle bugs can cause crashes when switching tabs or leaving the scanner screen. Always check resource cleanup and lifecycle binding.
- FileProvider authorities must stay aligned with the application ID for APK installation and export/share flows.
- Backup/restore and CSV export need robust URI and permission handling across Android versions.
- Duplicate scan protection and private mode affect whether scans are saved. New scan flows must preserve both behaviors.
- Live scan callbacks must not run heavy work on the main thread. Run frame analysis on a dedicated camera executor, post ML Kit result listeners to the main executor, gate accepted scans atomically, cache scanner settings from DataStore, and move feedback/database work off the UI thread. Track in-flight frame tasks so the ML Kit scanner is not closed while a task is still running, and close every `ImageProxy` on all paths.
- Keep `ContentParser` free of Android dependencies and preserve escaping compatibility with `QrPayloadBuilder` when changing Wi-Fi, vCard, email, or MATMSG parsing. Never claim a Wi-Fi connection succeeded; the system dialog only opens or the payload is copied with a localized notice.
- Keep auto-delete cleanup in the application startup path, not only in a screen ViewModel. Do not show history content before the history-lock setting and authentication state are resolved; re-lock on background/leave and keep the no-device-lock hint. Save/share QR images off the main thread, delete pending MediaStore entries on failure, and use exporter result strings instead of backup strings.
- Generated QR export/share flows should keep working without requiring broad storage permissions.
- Existing users may already have older Room schemas. Database changes need migration coverage.
- External intents and Android share/install flows may have no compatible handler; always fail gracefully with localized feedback.
- Generated bitmap work can finish out of order after rapid input changes; only publish results that match the latest generation request.
- Calendar-based history filters should use local day boundaries rather than fixed millisecond windows.
- Do not read `WhileSubscribed` state values for exports; fetch data from the repository directly. Keep CSV escaping, UTF-8 BOM, CRLF row endings, and formula-prefix neutralization (`=`, `+`, `-`, `@`, tab, CR) when changing export formats, and validate backup JSON before inserting scans.
- Keep automatic cloud backup free of the scan database and settings DataStore; use the in-app JSON backup/export for manual backups. Handle deep links through `onNewIntent` with `singleTop`, parse the target after the `qrscanner://` scheme, and skip navigation when the target route is already open so scanner or shortcut links do not stack duplicate screens. Keep `exportSchema = true` and check in every new Room schema before shipping a migration.
- Release APKs are signed with the local Android debug keystore. Android only installs updates signed with the same certificate, so keep one stable keystore for all releases. The `v1.2.1` release used a different debug certificate, so existing `v1.2.1` installs require one uninstall/reinstall to move to `v1.2.2`.
- Do not derive `HistoryUiState.searchQuery` from the debounced database flow; update it from `_searchQuery` immediately to avoid cursor jumps and sluggish typing. Keep statistics and selection export backed by all scans, not the filtered visible list.
- The in-app update check uses the unauthenticated GitHub API. Keep the configured update repository public and publish a release with an `.apk` asset, otherwise the check silently returns no update.
- Update download and install failures must use typed results and localized strings; do not display raw exception messages from FileProvider, installer intents, or network errors.
- Generator WiFi encryption state stores stable protocol codes (`WPA`, `WEP`, `NOPASS`), not localized labels. Escape WiFi and vCard fields and percent-encode `mailto:` fields in `QrPayloadBuilder`, and keep payload builders covered by JVM unit tests.
- If QR generation returns no bitmap, show the localized `error_content_too_long` state instead of leaving the placeholder unchanged.
- Do not hardcode visible strings, placeholders, or content descriptions in Compose code; add matching entries to both string resource files and remove obsolete strings when UI is removed. Keep chip groups in `FlowRow` and cap generator preview sizes with an aspect ratio so narrow displays and large fonts do not clip.
