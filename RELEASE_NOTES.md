# QR & Barcode Scanner - Release Notes

## [1.1.2] - 2026-05-14
### Fixed
- **Layout Reset:** Removed redundant legacy Action Bar and fixed nested Scaffolds, resolving the issue where UI content was displayed too low.
- **Stability Fix:** Resolved an infinite recreation loop related to locale initialization that caused the app to close automatically.
- **Edge-to-Edge Support:** Properly implemented transparent status and navigation bars for a truly immersive experience.

### Improved
- **Professional Design:** 
    - Refined typography and spacing across all screens.
    - Updated `Settings`, `Generator`, and `History` screens with a cleaner, more modern look.
    - Improved Scanner overlay and system banner animations.
    - Material 3 integration refined with better color schemes and elevation.

## [1.1.1] - 2026-05-12
### Fixed
- **Update System Stability:** Fixed a bug that could cause an infinite update loop or app crashes when checking for new versions.
- **FileProvider Authority Fix:** Resolved an issue where APK installations and CSV exports could fail due to mismatched provider authorities.
- **Improved Version Comparison:** Implemented a more robust logic to compare local versions with GitHub releases, preventing unnecessary update prompts.
- **Session Optimization:** The update check now runs strictly once per app session.
- **Export Reliability:** Fixed an issue where CSV export sharing might not trigger on certain devices.

## [1.1] - 2026-05-11
### Added
- **Batch-Scan Mode:** Scan multiple codes in one session without leaving the camera view.
- **Intelligent History:** Automatic categorization (WiFi, URL, Contact, Email, Phone, Product).
- **Favorites:** Star scans for quick access.
- **CSV Export:** Export history to a CSV file.
- **QR-Code Styling:** Customize foreground and background colors.

### Changed
- **Material 3 Refactoring:** Modernized layouts using `LargeTopAppBar`, `SegmentedButtons`, and `ElevatedCards`.
- **Animations:** Added `animateContentSize` and spring animations.

### Technical
- **Target SDK 35:** Full compatibility with Android 15 and 16 KB page size devices.
- **Version:** Upgraded to `versionCode 2` and `versionName 1.1`.

## [1.0] - 2026-05-10
- Initial release with core scanning and generation features.

---
*Developed by FynnJS*
