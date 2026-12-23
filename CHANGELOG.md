# Changelog

All notable user-facing changes to Why1Time are listed here. Developer and
engineering notes live in [CHANGELOG.dev.md](CHANGELOG.dev.md).

## [0.1.0] - 2026-12-23

### ✨ Added

- First version of **Why1Time**: screenshots, video and audio capture on rooted Android 12+ devices with KernelSU or APatch.
- Secure virtual display capture for `FLAG_SECURE` windows: screenshots (PNG) and video (H.264 MP4 at 30 fps, native / 75% / 50% size).
- Audio capture from system media, calls/VoIP and the microphone: AAC audio-only files (M4A) and an audio track inside videos when available.
- Glass Jetpack Compose interface in Italian and English: helper status, quick capture, settings, recent captures, info.
- Capture overlay opened with a long press on the Recents button; short tap still opens Recents.
- Fallbacks for gesture navigation: draggable floating bubble and Quick Settings tile.
- One-click installer for Windows and Linux/macOS with the APK, KernelSU/APatch module and uninstaller.
- Automatic GitHub release workflow (`v`-prefixed commits or manual run) and nightly APK workflow publishing the `apk-nightly` branch.
- Centralized version in `version.txt`; app, helper, module and workflows all read it.
- Launcher icons generated from `logo.png`.

### 🔧 Changed

- Built for Android 14 (target and compile SDK 34), minimum Android 12 (API 31).
- Installer and uninstaller scripts now print a clear banner, check files, adb, device and root, and show numbered steps with a success or failure summary. The installer stops early with a clear message when the phone has no root (`su`). On Windows the window stays open with a "Press any key" prompt at the end and on errors.

### ⚠️ Known limits

- Rooted device with an unlocked bootloader required (KernelSU or APatch); Magisk is not supported.
- DRM-protected content is not captured.
- Real-device checks on WhatsApp view-once media, phone calls and VoIP audio are still open; the capture engine was verified on an Android 14 emulator.
- Speaker audibility during call/VoIP capture has not been verified on real hardware yet.
