# Changelog

All notable user-facing changes to Why1Time are listed here. Developer and
engineering notes live in [CHANGELOG.dev.md](CHANGELOG.dev.md).

## [0.1.2] - 2026-12-28

### ✨ Added

- **Magisk support**: Why1Time now works with **Magisk**. The installer checks that Magisk is installed, installs the module with `magisk --install-module`, and the boot service starts the helper with `su 1000 -c ...`.
- **Manual in 60 languages**: `docs/manual/` holds `Why1Time-Manual.<LANG-REGION>.md` for every language Axolotl Music is translated into (59 tags) plus English (UK), with suffixes like `.IT-it.md`, `.EN-us.md`, `.EN-uk.md`. Each file opens in MultiMDReader and explains, in short numbered steps, how the app works, how the Magisk root process works, every function, advantages, disadvantages, risks and reversibility.

### 🔧 Changed

- **Magisk only**: KernelSU and APatch support is removed. Magisk patches the boot image without changing the system partition and is easy to remove; KernelSU and APatch need more complicated changes to undo.
- **Installer root check**: the installer checks that Magisk is present and that `su` really grants root. If root is denied, it prints `[ERROR]` with the cause and `[SOLUTION]` with the steps to allow the ADB shell in Magisk (31.1 or newer: Superuser tab, tap + and enable Shell; older Magisk: approve the prompt or set Superuser access to Apps and ADB).
- Uninstaller removes the staged module too; module, installers, uninstallers and documentation now name Magisk only.
- **README license and liability**: the License section now states explicitly that the repository is under the Unlicense and that the owner assumes no responsibility of any kind and is not liable for the use of the app or for any legal, privacy or other issue.

## [0.1.1] - 2026-12-27

### ✨ Added

- **Automatic audio source**: new default source. It picks system playback, calls/VoIP or the microphone by itself and follows the phone between them.
- **Signed release APK and fixed debug key**: release builds are signed with the project release key; debug builds use a fixed debug key so updates install over each other.
- **Release and debug keystores**: provided as keystore files and base64 text for the GitHub secrets.

### 🔧 Changed

- **Audio capture works with the media volume at 0**: system and call/VoIP audio are captured through an audio policy loopback mix, independent of the speaker volume. The volume is not changed.
- **Installer**: installs over an older build with a different signature automatically (removes the old app and reinstalls), grants the accessibility service and background permissions automatically, and checks root afterwards.
- **Installer errors**: every failure prints `[ERROR]` with the cause and `[SOLUTION]` with concrete steps; the Windows window always stays open.
- Installer no longer asks for the overlay permission: the overlay and bubble use the accessibility overlay and need no separate permission.

### 🐛 Fixed

- Audio capture returned silence with the media volume at 0; fixed with the loopback mix.
- Installer failed on a real phone at the overlay permission step; the permission is not needed and the step is removed.
- Installer did not install the app over an older differently-signed build; it now removes and reinstalls automatically.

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
