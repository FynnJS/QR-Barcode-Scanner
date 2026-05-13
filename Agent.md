# Project Information: QR & Barcode Scanner

This project is a modern Android application for scanning and generating QR codes and barcodes. It follows current best practices and uses a modular tech stack.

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

## Project Structure
- `ui/`: Contains Compose screens and components (Scanner, Generator, History, Settings).
- `data/`: Data sources including Room database and DataStore.
- `domain/`: Business logic and models.
- `util/`: Helper classes (UpdateManager, LocaleHelper).

## Core Features
- **Scanner:** Real-time scanning using ML Kit and CameraX.
- **Generator:** Create QR codes from text, URLs, Wifi, Contacts, and more.
- **History:** Local storage of scanned results with action triggers.
- **Settings:** App-wide configurations for Dark Mode, Language, Feedback, and Update checks.
- **Update Manager:** Checks for new releases directly from the GitHub repository.

## Developer & Agent Guidelines
1. **Build Integrity:** After every modification, a full build check must be performed to ensure no errors were introduced. Use `./gradlew assembleDebug` or equivalent tools.
2. **Commit & Push Policy:** If the changes do not result in build errors, a Git commit must be created and immediately pushed to the remote repository (GitHub).
3. **Commit Messages:** Commit messages should be descriptive and explain exactly what was changed and why.
4. **Release Documentation:** For every version upgrade, the central `RELEASE_NOTES.md` file in the root directory must be updated with the latest changes. Previous version notes must be preserved in this file in reverse chronological order.
5. **16 KB Compatibility:** All native libraries and build configurations must remain compatible with 16 KB page size devices (Target API 35+ requirement).
6. **Kotlin 2.0+ Rules:** Be mindful of stricter type inference and the removal of legacy `kotlinOptions`. Use `jvmToolchain` and the top-level `kotlin {}` block for configuration.
