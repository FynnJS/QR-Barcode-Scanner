# QR & Barcode Scanner

A privacy-first Android app for scanning, generating, storing, exporting, and acting on QR codes and barcodes.

Current release: **1.2.2** (`versionCode 14`).

## Highlights

- Live QR/barcode scanning with CameraX and ML Kit
- Gallery image scanning
- QR generation for text, URLs, Wi-Fi, contacts, email, and phone numbers
- Barcode generation for common linear formats
- Searchable history with favorites, notes, filters, sorting, bulk actions, undoable deletes, and CSV export
- Private mode, duplicate protection, history lock, scan feedback, and automatic cleanup
- JSON backup and restore
- PNG save/share for generated codes
- Optional GitHub release update checks
- Follows the system language by default, with English and German selectable in Settings
- Light, dark, and optional Android Dynamic Color themes
- Neon-night visual identity with deep-space surfaces, cyan/violet signal accents, glowing scan reticle, and immersive navigation

## Requirements

- Android Studio with a Java 17 JDK
- Android SDK 35
- Minimum Android version: 8.0 (API 26)

The project uses Kotlin 2.x, Jetpack Compose, Material 3, Hilt, Room, DataStore, CameraX, ML Kit, ZXing, and OkHttp.

## Build and test

From the repository root:

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

On Windows, use `gradlew.bat` instead of `./gradlew`.

The debug APK is generated under `app/build/outputs/apk/debug/`.

## Architecture

- `ui/` contains Compose screens, reusable components, and the theme system.
- `data/` contains Room persistence, DataStore settings, and repositories.
- `domain/` contains models used by the UI and data layers.
- `util/` contains parsing, QR payload building, QR generation, export/backup, locale, and update helpers.
- Hilt supplies shared dependencies. ViewModels own screen state and asynchronous work.

CameraX owns the camera lifecycle. ML Kit performs decoding, while ZXing is used for generation. The scanner preview is recreated per lens or retry, tracks in-flight ML Kit frame tasks before closing its scanner, always closes captured frames, and surfaces camera and permission errors as localized UI messages with retry or settings actions. Gallery images are decoded off the main thread and the first barcode with a value is selected. Scan callbacks are throttled and persistence is dispatched away from the main thread. `ContentParser` is pure Kotlin with case-insensitive prefixes, percent-decoding for `mailto:`, escaped Wi-Fi/MATMSG fields, and unfolded vCards with structured-name fallback. Auto-delete cleanup runs from the application startup path, not only when Settings are opened. History can be gated by device authentication using the system credential screen, re-locks on background, and explains when no device lock is configured. Settings sliders keep local state until the drag finishes, and the duplicate-protection default is 2000 ms in 1000-ms steps. QR image save/share runs on background IO, checks bitmap compression, cleans up failed pending gallery entries, uses localized chooser/error text, and asks for storage permission on Android 8–9 only. Result-sheet actions close the sheet after use: copy actions show feedback, Google Search falls back to a browser search, contact intents skip blank extras, and Wi-Fi connect opens Android 10+'s add-network system dialog with a `WifiNetworkSuggestion` after requesting location (API 29–32) or nearby-Wi-Fi (API 33+) permission. Android 8/9, WEP, invalid data, denied permission, and missing handlers copy the Wi-Fi payload with a localized notice instead of claiming a connection. Generator input is debounced; payloads are built by pure helpers with escaping for WiFi, contact, and email data, and QR bitmap rendering runs on a background dispatcher with stale requests cancelled. History search updates the text field immediately while only the database query is debounced; filtering, sorting, and date cutoffs use pure helpers with injected time and time zone, statistics cover all scans, selection is pruned to visible scans on filter changes, and deletions can be undone from a snackbar. Backup and CSV export run on background dispatchers, validate backup JSON before import, write RFC-4180 CSV with a UTF-8 BOM and CRLF row endings, and show localized snackbar feedback for success, empty, and error results.

All visible text, input placeholders, and content descriptions come from the English and German string resources. The language preference defaults to `system`, which follows the Android system language via `AppCompatDelegate`; release notes use the effective app locale from `LocalConfiguration`. Screen content applies top and horizontal `safeDrawing` insets only because the bottom navigation bar already handles the bottom inset, generator previews scale with the available width, and Settings chip groups use `FlowRow` so narrow displays and large fonts stay usable.

CSV exports neutralize spreadsheet formula prefixes in addition to RFC-4180 escaping and the UTF-8 BOM. The activity uses `singleTop` and forwards `onNewIntent` deep links through navigation without stacking duplicate destinations; deep-link targets are parsed by a pure helper with JVM tests. Room schema export is enabled under `app/schemas/`.

## Privacy and data

Scan history is stored locally in the app database. Private mode prevents newly scanned values from being saved. Optional history locking authenticates with the device screen lock and keeps the history hidden until unlocked. Backups and exports are user-triggered and are written to the app cache before Android's share sheet is opened. The app only uses network access for the optional GitHub update check and download flow. Android automatic cloud backup excludes the local scan database and settings DataStore; use the in-app JSON backup/export for manual backups.

Camera access is required for live scanning. Gallery scanning uses Android's document/media picker and does not require broad storage access. Connecting to a Wi-Fi network uses Android's system dialog; the app requests location permission on Android 10–12 or nearby Wi-Fi permission on Android 13+ only for that action.

## Update flow

The app checks the latest GitHub release once per app session from the public repository configured in `app/build.gradle.kts` (`UPDATE_REPO_OWNER` / `UPDATE_REPO_NAME`, default `FynnJS/QR-Barcode-Scanner`). The repository and its release APK asset must be publicly reachable without authentication. A release is considered applicable only when it has a newer semantic version (prerelease suffixes follow semantic version precedence) and an APK asset. Required updates are shown in a non-dismissable in-app dialog and can be downloaded through the Android package installer. Download and install failures are shown as localized messages. Android may require enabling installs from this source.

## Troubleshooting

- **Camera unavailable:** verify the camera permission and that another app is not using the camera.
- **No code found in an image:** use a sharp, well-lit image with sufficient contrast and a complete code visible.
- **Sharing fails:** confirm that a compatible mail, storage, or sharing app is installed.
- **Update cannot install:** enable permission to install unknown apps for this application, then retry. Android also requires the update to be signed with the same certificate as the installed app; if an older debug-signed build was installed, uninstall it once and install the new APK.
- **Build issues:** use Java 17 and run `./gradlew clean` only when normal incremental builds are insufficient.

## Contribution and maintenance

Keep user-facing strings localization-friendly and preserve safe Room migrations. Any scanner, navigation, persistence, or update change should be checked for lifecycle and error-handling regressions.

Commit messages must not contain co-author trailers, "Generated with ..." lines, or any AI/tool attribution (for example Codebuff).

`README.md` and `AGENTS.md` are living project documents and must be kept current whenever architecture, behavior, workflows, or recurring pitfalls change.
