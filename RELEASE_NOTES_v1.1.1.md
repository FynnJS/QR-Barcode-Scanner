# Release Notes - v1.1.1 (May 2026)

## 🔧 Bug Fixes & Stability
This is a maintenance release focused on fixing critical issues with the new update system and improving file sharing stability.

- **Update System Stability:** Fixed a bug that could cause an infinite update loop or app crashes when checking for new versions.
- **FileProvider Authority Fix:** Resolved an issue where APK installations and CSV exports could fail due to mismatched provider authorities.
- **Improved Version Comparison:** Implemented a more robust logic to compare local versions with GitHub releases, preventing unnecessary update prompts.
- **Session Optimization:** The update check now runs strictly once per app session to improve performance and reduce network calls.
- **Export Reliability:** Fixed an issue where CSV export sharing might not trigger on certain devices.

---
*Developed by FynnJS*
