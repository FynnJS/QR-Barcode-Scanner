# QR & Barcode Scanner - Release Notes

## [1.2.1] - 2026-09-02
### Changed
- **Visual identity:** Replaced the generic Material appearance with a distinctive neon-night scanner design.
- **Design system:** Added deep-space surfaces, electric cyan/violet accents, custom rounded shapes, stronger navigation states, and atmospheric gradients.
- **Scanner experience:** Added a glowing animated scan reticle with pulsing frame and gradient laser line.
- **Navigation:** Added a darker immersive navigation bar with a clear cyan active-state indicator.

### Fixed
- **Scanner stability:** Improved CameraX cleanup, camera availability handling, and ML Kit resource release.
- **External actions:** URL, email, phone, contact, sharing, export, and settings actions now fail gracefully when no compatible handler exists.
- **Parsing:** Improved `mailto:` query parameter decoding.
- **History filters:** Date filters now use local calendar-day boundaries.
- **Generator responsiveness:** Prevented stale QR bitmap results after rapid input changes.
- **Localization:** Added localized scanner controls, permission text, history actions, and accessibility labels.

### Documentation
- Added a complete project README with setup, architecture, privacy, update flow, and troubleshooting guidance.
- Updated agent documentation and maintenance rules.

## [1.2.0] - 2026-07-02
### Added
- **Barcode Generation:** Support for creating linear barcodes (CODE_128, CODE_39, EAN_13, EAN_8, UPC_A, ITF, CODABAR).
- **Advanced Validation:** Real-time input validation for URLs, Emails, Phone numbers, and Barcode formats with helpful error messages.
- **Improved UI:** 
    - Reorganized "Create" menu with a segmented toggle between QR and Barcode.
    - Added meaningful placeholders and examples to all input fields.
    - Seamless dropdown menus for Barcode formats and WiFi encryption.

### Changed
- **Header Alignment:** Unified page titles across all screens for a more consistent look.
- **Form Handling:** Automatic clearing of input fields when switching between categories or types to prevent data contamination.

## [1.1.9] - 2026-07-01
### Added
- **Required GitHub Updates:** New GitHub releases with APK assets are detected automatically, show localized changelog details, and block older app versions until the update flow is started.

### Fixed
- **Scanner Responsiveness:** Prevented short app freezes when a QR code or barcode is detected by moving live scan callbacks and follow-up work away from the UI thread.

## [1.1.8] - 2026-05-18
### Added
- **Private Mode:** Scan codes without saving them to history.
- **Duplicate Protection:** Prevent duplicate scans within a configurable time window.
- **Scan Feedback:** Actual haptic and sound feedback based on settings.
- **Enhanced History:** New period filters, sorting options, and a detailed scan info dialog.
- **Bulk Actions:** Multi-select scans to delete, favorite, or export as CSV.
- **Auto-Cleanup:** Automatically delete history entries older than 7, 30, or 90 days.
- **Generator Improvements:** Added Phone type, expanded Contact fields, and selectable Error Correction Levels (L, M, Q, H).
- **Export & Share:** Save generated QR codes as PNG to gallery or share them directly.
- **Result Actions:** Fully functional buttons for URLs, Emails, Phone calls, Contacts, and WiFi.

### Fixed
- **Database:** Fixed Room migration to prevent crashes on existing installations.
- **Camera:** Hardened CameraX lifecycle handling to prevent race conditions and crashes.
- **UI:** Fixed German translations and improved labels across the app.

## [1.1.7] - 2026-05-18
### Fixed
- **Stability:** Critical fix for CameraX lifecycle management to prevent crashes when switching between scanner, history, and settings.
- **Architecture:** Refactored Settings and History screen logic for better stability and performance.
- **Memory Management:** Improved cleanup of camera resources and barcode scanners.

## [1.1.6] - 2026-05-15
### Fixed
- **Stability:** Resolved crashes when opening History and Settings screens.
- **UX:** Implemented smooth fade transitions between all screens and fixed background flickering.

## [1.1.5] - 2026-05-15
### Fixed
- **Navigation Stability:** Resolved a frequent crash when switching between screens via the bottom navigation bar.
- **Update Installation:** Fixed an issue where the app would fail to install downloaded updates on certain devices.

## [1.1.4] - 2026-05-15
### Added
- **Front Camera Support:** You can now switch between front and back cameras for scanning.

### Fixed
- **Update Visibility:** Moved the "Update available" banner to a global position at the top of the app, ensuring it doesn't overlap with scanner controls.
- **Update Conflict:** Implemented semantic versioning for update checks to prevent "Package Conflict" errors when trying to install the same or older versions.

## [1.1.3] - 2026-05-15
### Added
- **Generator expansion:** Added vCard (Contacts) and E-Mail as new generation types.
- **QR Styling:** Support for Dot-Style QR codes and custom colors.
- **Intelligent History:** 
    - **Notes:** Add and edit notes for each scan.
    - **Statistics:** View scan counts categorized by type.
    - **Batch Actions:** Multi-select scans to delete them in bulk.
- **Scanner Improvements:**
    - **Gallery Scan:** Scan QR codes directly from images in your gallery with error detection.
    - **Pinch-to-Zoom:** Zoom in and out using gestures while scanning.
- **System & Data:**
    - **Backup/Restore:** Export and import your scan history as a JSON file.
    - **App Shortcuts:** Quick access to Scanner and Generator via app icon long-press.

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
