<p align="center">
  <img src="logo.png" alt="Why1Time logo" width="160">
</p>

<h1 align="center">Why1Time</h1>

<p align="center">
  <b>Capture what Android hides.</b><br>
  <sub>Screenshots, video and audio from protected screens and calls on rooted Android 12+ devices.</sub>
</p>

<p align="center">
  <a href="https://github.com/PiBOH/why1time/releases">
    <img src="https://img.shields.io/github/v/release/PiBOH/why1time?include_prereleases&label=download&style=for-the-badge&color=4CAF50" alt="Download the latest release">
  </a>
  <a href="https://github.com/PiBOH/why1time/releases">
    <img src="https://img.shields.io/github/downloads/PiBOH/why1time/total?style=for-the-badge&color=blue" alt="Total downloads">
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/license-Unlicense-brightgreen?style=for-the-badge" alt="Unlicense">
  </a>
  <a href="https://github.com/PiBOH/why1time/commits/main">
    <img src="https://img.shields.io/github/last-commit/PiBOH/why1time?style=for-the-badge" alt="Last commit">
  </a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-12%2B-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 12+">
  <img src="https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin">
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
</p>

---

## 🔓 About Why1Time

**Why1Time** captures the screen and the sound Android normally blocks. Windows marked `FLAG_SECURE` — like WhatsApp view-once photos and videos — come out black in every normal screenshot or screen recorder. Calls and VoIP audio are blocked the same way. Why1Time captures both.

The app has a glass interface in **Kotlin** and **Jetpack Compose**. It runs on **Android 12+** (built for Android 14) on a device rooted with **Magisk** only. The app itself has no root: a small helper, started at boot, runs as the system user (UID 1000) and exposes one closed capture socket to the app.

> **Root required.** Why1Time needs **Magisk** and an unlocked bootloader. Magisk patches the boot image without changing the system partition and is easy to remove again. Your daily phone with a locked bootloader cannot run the helper.
>
> **Early build.** The capture engine was verified on an Android 14 emulator. Real-device checks for the Magisk module, WhatsApp and phone calls are still open.

---

## Features

<table align="center" width="100%">
<tr valign="top">
<td width="50%">

### 📸 Protected screen capture
- Screenshots (PNG) and video (H.264 MP4) of `FLAG_SECURE` windows, with real pixels instead of black frames.
- Captures the whole display at native resolution.
- Video quality: native, 75% or 50%; 30 fps.

</td>
<td width="50%">

### 🎧 Audio where it matters
- **Automatic** source: picks system media, calls/VoIP or the microphone by itself.
- Works with the media volume at **0**: system and call audio are captured through a loopback mix, without touching the volume.
- Audio-only files are M4A (AAC); video includes an audio track when the source is available.
- Saves to `Pictures/Why1Time`, `Movies/Why1Time` and `Music/Why1Time`.

</td>
</tr>
<tr valign="top">
<td width="50%">

### 🖐️ One gesture, one panel
- Long-press the **Recents** button for about 0.4 s: the glass overlay opens. A short tap opens Recents as usual.
- Fallbacks for gesture navigation: a draggable floating bubble and a Quick Settings tile.
- Stop all, close, and a visible status while recording.

</td>
<td width="50%">

### 🛡️ Small footprint, private by default
- No internet permission, no analytics, no telemetry, no ads.
- Root is used only once at boot to launch the helper as UID 1000; no persistent root process and no system partition changes.
- The helper accepts only the installed Why1Time app and exposes a closed capture-only API.
- Italian and English interface.

</td>
</tr>
</table>

---

## 📲 Install

### Requirements

- **Android 12 (API 31) or newer**, built and tested against **Android 14**.
- A **rooted** device with **Magisk** and an unlocked bootloader. Magisk is the only supported root manager.
- A PC with **adb** for the one-click installer.

### One-click install

1. Open the [**Releases page**](https://github.com/PiBOH/why1time/releases) and download the newest `Why1Time-installer-v*.zip` (it contains the APK, the root module and the scripts). The APK is signed: `Why1Time.apk` is the signed release build; a release without a signing key ships a debug-signed APK instead, and the installer handles a different signature on an older install automatically.
2. Extract the zip on your PC.
3. On the phone, enable **Developer options → USB debugging** and connect it to the PC. Authorize the PC when asked.
4. Run the installer for your system:
   - Windows: double-click `install-why1time.cmd`
   - Linux / macOS: `./install-why1time.sh`
5. Allow root for the ADB shell: on Magisk 31.1 or newer open **Magisk → Superuser → +** and enable **Shell** before running the script; on older Magisk approve the root prompt.
6. The script installs the app, grants the permissions it needs (accessibility service, background activity, restricted settings), installs the root module and reboots the phone. If something fails, it prints `[ERROR]` with the cause and `[SOLUTION]` with the steps to fix it, and the Windows window stays open.
7. After reboot, unlock the phone and open **Why1Time**. Make sure **Accessibility → Why1Time overlay** is on (it should already be enabled by the installer).

### Manual install

1. Install `Why1Time.apk` (signed release; `Why1Time-debug.apk` is in the same release if you need the debug build).
2. Install `Why1Time-module-v*.zip` in the Magisk app.
3. Enable **Why1Time overlay** in Android accessibility settings and reboot.

The `Why1Time-module-*.zip` file is required: the app alone cannot capture protected content.

---

## 🎯 How to use

1. **Long-press the Recents (square) button** for about 0.4 seconds. The Why1Time glass panel opens. A short tap still opens Recents normally.
2. Pick **Screenshot**, **Video** or **Audio**. The panel shows the capture state. Use **Stop all** or tap Video/Audio again to stop and save.
3. Pick the **audio source** in the app settings before capturing:
   - **Automatic** (default) — detects system playback, calls/VoIP and the microphone, and follows the phone between them
   - **System (media)** — videos and view-once voice messages
   - **Calls and VoIP** — phone calls and WhatsApp/VoIP calls
   - **Microphone** — the device microphone

   System and call audio are captured even when the media volume is 0, and capture never changes the volume.
4. With gesture navigation, enable **Floating bubble** in the app, or add the **Why1Time** Quick Settings tile. The bubble opens the same panel.
5. Files are saved in `Pictures/Why1Time` (screenshots), `Movies/Why1Time` (videos) and `Music/Why1Time` (audio), and appear in the app under **Recent captures**.

---

## ⚠️ Known limits

- **DRM-protected content** (Netflix, streaming apps with protected output) is out of scope and stays black.
- **Speaker during capture**: keeping the speaker audible while recording calls/VoIP has not been verified on real hardware yet.
- **Real-device checks pending**: Magisk module boot, WhatsApp view-once media, phone calls and VoIP audio were reproduced on the Android 14 emulator with a local test app, not on a physical rooted phone yet. The installer was checked on a stock phone: it installs the app and its permissions, then stops with a clear error and solution because that phone has no root.
- **Static screens** produce a single video frame until something on the screen changes; this is how Android mirrors displays.
- **Rotation during capture** is not handled: the virtual display keeps the size detected when the helper starts.
- The helper watches the bottom-right navigation zone for the Recents button. On gesture navigation use the bubble or the Quick Settings tile.

---

## 📖 Manual

A plain-language manual in **60 languages** lives in [`docs/manual/`](docs/manual/README.md). Each `Why1Time-Manual.<LANG-REGION>.md` file opens in [MultiMDReader](https://piboh.github.io/multimdreader/) and explains how the app works, how the Magisk root process works, every function, advantages, limits, risks and how to undo everything.

---

## 🧑‍💻 For developers

Architecture, build commands, helper protocol, module layout, workflows and signing secrets are documented in **[README.dev.md](README.dev.md)**. Release notes live in [CHANGELOG.md](CHANGELOG.md); the engineering log is in [CHANGELOG.dev.md](CHANGELOG.dev.md).

---

## 📄 License

Released into the public domain under the [Unlicense](LICENSE).

**No responsibility, no liability.** The repository owner assumes no responsibility of any kind and is not liable for the use made of the app. The owner is not liable for any legal, privacy or other issue arising from it. The app is provided "as is", without warranty of any kind; anyone who installs or uses it does so at their own risk.

---

<div align="center">

### Community & support

Report bugs, propose features or contribute code on GitHub.

<a href="https://github.com/PiBOH/why1time/issues/new/choose">
  <img src="https://img.shields.io/badge/Report%20a%20bug-EF4444?style=for-the-badge&logo=github&logoColor=white" alt="Report a bug">
</a>
<a href="https://github.com/PiBOH/why1time/pulls">
  <img src="https://img.shields.io/badge/Pull%20requests-38BDF8?style=for-the-badge&logo=github&logoColor=white" alt="Pull requests">
</a>
<a href="https://github.com/PiBOH/why1time/releases">
  <img src="https://img.shields.io/badge/Releases-4CAF50?style=for-the-badge&logo=github&logoColor=white" alt="Releases">
</a>

<br><br>

<sub>Made with ❤️ by <a href="https://piboh.github.io/">PiBOH</a></sub><br>
<sub>⭐ Star this repo if you find it useful!</sub>

</div>
