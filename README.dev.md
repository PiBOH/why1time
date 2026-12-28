# Why1Time — developer guide

This is the developer reference for Why1Time. User documentation is in
[`README.md`](README.md). Release notes for users live in
[`CHANGELOG.md`](CHANGELOG.md); engineering notes live in
[`CHANGELOG.dev.md`](CHANGELOG.dev.md).

---

## 1. Architecture

Three components, one privilege boundary:

| Component | UID | Role |
|---|---|---|
| App `com.piboh.why1time` | normal app UID | Compose UI, accessibility overlay, floating bubble, Quick Settings tile, MediaStore entries, abstract-socket client |
| Helper `com.piboh.why1time.helper.Main` | 1000 (`AID_SYSTEM`) | secure virtual displays, ImageReader/MediaCodec/MediaMuxer/AudioRecord, Recents long-press monitor, screen-off poll |
| Module `why1time` + `service.sh` | 0 once at boot | starts the helper as UID 1000 and exits |

- Root never stays alive: `service.sh` runs once at late_start, launches
  `su 1000 -c "CLASSPATH=... exec /system/bin/app_process /system/bin com.piboh.why1time.helper.Main serve"`
  and terminates. That `su <uid> -c <command>` form is accepted by MagiskSU.
  The helper refuses to run unless `Process.myUid() == 1000`.
- The app never calls `su` and has no `INTERNET` permission.
- IPC is an **abstract Unix socket** named `why1time`
  (`LocalServerSocket("why1time")`). The helper validates the peer UID against
  the UID of installed package `com.piboh.why1time` through
  `ActivityThread.getPackageManager().getPackageUid(package, flags, userId)`;
  any mismatch or lookup failure is rejected. Unknown commands close the
  connection (fail closed).
- Capture files are created by the app in MediaStore with `IS_PENDING=1`; the
  app passes the file descriptor with the command
  (`LocalSocket.setFileDescriptorsForSend` → `getAncillaryFileDescriptors`).
  The helper writes directly into that FD; the app finalizes `IS_PENDING=0`
  on success or deletes the pending row on error.

### Capture pipeline

- **Screenshot:** `ImageReader` RGBA + secure virtual display
  `VIRTUAL_DISPLAY_FLAG_PUBLIC | VIRTUAL_DISPLAY_FLAG_SECURE` created through
  reflection on `DisplayManagerGlobal.createVirtualDisplay(Context,
  MediaProjection, VirtualDisplayConfig, Callback, Executor)` with a fake
  context whose package is `"android"`. PNG goes into the app FD.
- **Video:** H.264 (`MediaCodec` surface input, 30 fps, bitrate
  `clamp(2..16 Mbps, width * height * 30 / 8)`) on the same secure virtual
  display, plus optional AAC-LC 48 kHz audio (stereo, mono fallback). The muxer
  waits for both track formats; if the audio source never produces a format
  within 1.5 s (silent source), the session drops audio and records video
  only. A/V presentation timestamps use the monotonic clock.
- **Audio only:** `AudioRecord` (48 kHz, 16-bit, stereo/mono fallback) → AAC-LC
  128 kbps → `MediaMuxer` M4A in the app FD.
- **Audio input (`AudioInput.java`):**
  - `system` registers a dynamic `AudioPolicy` with one `AudioMix`
    (`ROUTE_FLAG_LOOP_BACK_RENDER` = 3, usages 0–14 and 16 including
    `VOICE_COMMUNICATION`, 48 kHz stereo PCM) and records through
    `AudioPolicy.createAudioRecordSink` on `REMOTE_SUBMIX`. The mix copies
    audio at full scale, so capture works while the media volume is 0 and never
    changes the volume or normal playback. Legacy `REMOTE_SUBMIX` +
    `fixedVolume` is not tried first: `AudioService.isFixedVolumeDevice`
    returns false once the recording monitor marks legacy submix active, and
    the forced-volume apply races that event.
  - Fallback chain: register the policy without usages 2 and 3, then legacy
    `REMOTE_SUBMIX` with `fixedVolume`, then a plain `REMOTE_SUBMIX` record.
    Active policies are kept in a map keyed by `AudioRecord` and unregistered
    with `AudioManager.unregisterAudioPolicyAsyncStatic` when the record is
    released.
  - `auto` (default in the app) opens the policy sink, `VOICE_CALL` and `MIC`
    together and picks per 10 ms chunk: system audio (plus microphone while a
    call is active) when the system bus is active; call audio while a call is
    active; microphone otherwise; silence when nothing is active. `VOICE_CALL`
    is trusted only during a call (`IAudioService.getMode()` via reflection,
    modes 2/3), because on the emulator it leaks a loud phantom signal outside
    calls.
- **Sources:** `auto`, `system` → policy loopback sink, `call` → `VOICE_CALL`,
  `mic` → `MIC`, `voice_comm` → `VOICE_COMMUNICATION` (helper accepts it; not
  exposed in the UI), `none` → video without audio.
- **Trigger:** `InputManagerGlobal.monitorGestureInput("why1time", 0)`
  (hidden API, compile-time stubs under `helper/src/android/view/`, excluded
  from the dex). Only the bottom-right zone (`x >= width*2/3`,
  `y >= height - max(160, height/12)`) is inspected. A press held ≥ 400 ms
  calls `pilferPointers()` and sends `EVENT RECENTS_LONG_PRESS`; a shorter tap
  passes through and opens Recents.
- **Cleanup:** `IPowerManager.isInteractive()` is polled every 500 ms. Screen
  off stops active sessions and sends `EVENT SCREEN_OFF`; peer disconnect stops
  active sessions and deletes nothing (the app discards its own pending rows).
  The helper keeps serving and watching after cleanup. Sessions also stop on
  `STOP_ALL`, `STOP_VIDEO`, `STOP_AUDIO`.

### Helper protocol (line-delimited UTF-8)

Server greeting: `HELLO <protocol> <helperVersion>` (current protocol: `1`).
The app checks the protocol and shows an update notice on mismatch.

| App → helper | FD | Reply / event |
|---|---|---|
| `PING` | no | `PONG` |
| `SCREENSHOT` | 1 | `SCREENSHOT_OK <bytes>` or `ERROR screenshot` |
| `START_VIDEO <source> [scale]` | 1 | `VIDEO_STARTED[ noaudio]`, then `VIDEO_SAVED <ms>` or `ERROR video_start` / `ERROR video` |
| `STOP_VIDEO` | no | `VIDEO_SAVED <ms>` (or `ERROR no_video`) |
| `START_AUDIO <source>` | 1 | `AUDIO_STARTED`, then `AUDIO_SAVED <ms>` or `ERROR audio_start` / `ERROR audio` |
| `STOP_AUDIO` | no | `AUDIO_SAVED <ms>` (or `ERROR no_audio`) |
| `STOP_ALL` | no | `STOPPING` then SAVED lines, or `STOPPED` |

Unsolicited events: `EVENT RECENTS_LONG_PRESS`, `EVENT SCREEN_OFF`.
Error codes: `busy`, `no_fd`, `bad_source`, `screenshot`, `video_start`,
`video`, `audio_start`, `audio`, `no_video`, `no_audio`, `unknown`.
Only one video or audio-only session runs at a time; screenshot is refused while
video is recording. Helper events are logged on stdout (redirected to
`/data/adb/modules/why1time/helper.log`) and to logcat tag `Why1Time`.

---

## 2. Repository layout

| Path | Role |
|---|---|
| `version.txt` | single source of truth: version name, versionCode, channel |
| `app/` | Android app (Kotlin 2.2.10, Jetpack Compose, AGP 9.1.1, Gradle 9.3.1 wrapper, minSdk 31, compile/target 34) |
| `helper/` | Java 11 helper, compiled with `javac` + `d8`, packaged as a dex jar |
| `module/` | Magisk module template (`module.prop.in`, `service.sh`) |
| `install/` | one-click installer and uninstaller (`.cmd` + `.sh`) |
| `tools/` | `generate_launcher_icons.py`, `build_helper.sh`, `build_module.sh`, `build_dist.sh`, `zip_dir.py` |
| `.github/workflows/` | `auto-release.yml`, `nightly-apk.yml` |
| `logo.png`, `app/src/main/res/**` | logo master and generated launcher icons (always regenerate with `tools/generate_launcher_icons.py`) |
| `README.md`, `README.dev.md` | user guide / developer guide (this file) |
| `CHANGELOG.md`, `CHANGELOG.dev.md` | user release notes / engineering log |
| `docs/manual/` | user manual in 60 languages (`Why1Time-Manual.<LANG-REGION>.md`), index and MultiMDReader note in `docs/manual/README.md` |
| `LICENSE` | Unlicense |

### `version.txt`

```
0.1.2
3
nightly
```

Comments start with `#`; blank lines and comments are ignored everywhere.
Line 1 = version name, line 2 = versionCode, line 3 = channel
(`stable` → normal release, anything else → pre-release).

Consumers, all reading the same file:

- `app/build.gradle.kts` → `versionName` / `versionCode` (BuildConfig too).
- `tools/build_helper.sh` → generates `helper/build/generated/.../BuildInfo.java`.
- `tools/build_module.sh` → fills `module.prop.in` (`version`, `versionCode`).
- `auto-release.yml` / `nightly-apk.yml` → tag, release name, APK verification,
  `nightly.json`.

Never hard-code a version elsewhere, including README or workflows.

---

## 3. Build and test

Requirements: **JDK 21** (JDK 17+ should work; CI uses 21), **Android SDK
platform 34**, Android build-tools (for `d8`, `aapt2`, `apksigner`),
**Python 3** with **Pillow** for the icon generator only, and Git Bash on
Windows for the shell scripts.

```bash
# App unit tests + debug APK
export JAVA_HOME="/path/to/jdk-21"
export ANDROID_HOME="/path/to/Android/Sdk"
./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon

# Helper jar only (javac + d8, no Gradle)
bash tools/build_helper.sh

# Helper jar + module zip in dist/
bash tools/build_module.sh

# Local dev dist: debug APK + module zip + installers + installer zip in dist/
bash tools/build_dist.sh

# Regenerate every launcher icon from logo.png
python tools/generate_launcher_icons.py
```

Outputs: `app/build/outputs/apk/debug/app-debug.apk`,
`helper/build/why1time-helper.jar`, `module/build/stage/`,
`dist/Why1Time-module-v<version>.zip`, `dist/Why1Time-installer-v<version>.zip`.

Release signing is read from the environment by `app/build.gradle.kts`:
`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS` (default `upload`),
`KEY_PASSWORD`. Without `KEYSTORE_PATH`, `assembleRelease` produces an
unsigned APK. Debug builds use `DEBUG_KEYSTORE_PATH` when set (optional
`DEBUG_STORE_PASSWORD`, `DEBUG_KEY_ALIAS`, `DEBUG_KEY_PASSWORD`; defaults
`android`, `androiddebugkey`, `android`), otherwise Gradle's
`~/.android/debug.keystore` (create it with `keytool` if missing, like the
workflows do).

Signing material lives in `keys/` (gitignored: `keys/`, `*.keystore`,
`*.keystore.base64`): `keys/release.keystore` (alias `upload`, RSA 4096) and
`keys/debug.keystore` (alias `androiddebugkey`, store/key password `android`),
each with a `.base64` copy for the GitHub secrets. Passwords stay in the
owner's password store, never in the repository. Generate them with:

```bash
mkdir -p keys
keytool -genkeypair -noprompt -keystore keys/release.keystore -storetype JKS \
  -alias upload -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=PiBOH, OU=Why1Time, O=PiBOH, C=IT"
keytool -genkeypair -noprompt -keystore keys/debug.keystore -storetype JKS \
  -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 \
  -dname "CN=Android Debug,O=Android,C=US" \
  -storepass android -keypass android
base64 -w0 keys/release.keystore > keys/release.keystore.base64
base64 -w0 keys/debug.keystore > keys/debug.keystore.base64
```

Local signed builds:

```bash
DEBUG_KEYSTORE_PATH="$PWD/keys/debug.keystore" \
  ./gradlew :app:assembleDebug --no-daemon
KEYSTORE_PATH="$PWD/keys/release.keystore" \
  STORE_PASSWORD='<release store password>' KEY_ALIAS=upload \
  KEY_PASSWORD='<release key password>' \
  ./gradlew :app:assembleRelease --no-daemon
```

### Emulator smoke test

```bash
adb root
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb push helper/build/why1time-helper.jar /data/local/tmp/why1time-helper.jar
adb shell "su 1000 sh -c 'CLASSPATH=/data/local/tmp/why1time-helper.jar exec app_process /system/bin com.piboh.why1time.helper.Main serve' > /data/local/tmp/helper.log 2>&1 &"
adb shell settings put secure enabled_accessibility_services com.piboh.why1time/com.piboh.why1time.OverlayService
adb shell settings put secure accessibility_enabled 1
```

The helper validates the peer against the installed `com.piboh.why1time`
package, so the app must be installed before it can connect.

---

## 4. Module and installers

Module zip layout (built from `module/`):

```
module.prop          id=why1time, name=Why1Time, version from version.txt
service.sh           0755; starts helper as UID 1000, logs to helper.log
helper/why1time-helper.jar
```

`service.sh` uses `su 1000 -c ...`, accepted by MagiskSU
(`su [options] [user [argument...]]`). MagiskSU always allows a root (UID 0)
caller such as `service.sh`, so the boot launch needs no Superuser grant; for
`adb shell` (UID 2000), Magisk 31.1 and newer require granting Shell ahead of
time in Magisk, Superuser tab, +, and older Magisk needs the prompt or
Superuser access set to Apps and ADB. `helper.log` is created and chowned to
1000 before launch. The helper keeps running after the app closes and stops
sessions on peer disconnect/screen off.

Installers (`install/install-why1time.cmd|.sh`) expect `Why1Time.apk` and
`Why1Time-module-*.zip` next to the script (the release `installer-v*.zip`
contains both). Every failure prints `[ERROR]` with the cause and `[SOLUTION]`
with concrete steps; the `.sh` exits 1, the `.cmd` jumps to a `:fail` label and
always pauses. adb is found in `PATH` and in the usual SDK folders
(`ANDROID_HOME`, `ANDROID_SDK_ROOT`, `%LOCALAPPDATA%\Android\Sdk`,
`C:\platform-tools`, `C:\adb`).

Steps:

1. `adb install -r Why1Time.apk`. On `INSTALL_FAILED_UPDATE_INCOMPATIBLE` /
signature mismatch the old app is removed and the install retried; on
`INSTALL_FAILED_VERSION_DOWNGRADE` the install is retried with `-d`.
2. Permissions: append `com.piboh.why1time/com.piboh.why1time.OverlayService`
to `secure enabled_accessibility_services` (keeping existing entries), set
`secure accessibility_enabled 1`, `appops set ... ACCESS_RESTRICTED_SETTINGS
allow` (Android 13+ sideload gate), `appops set ... RUN_ANY_IN_BACKGROUND
allow`, `dumpsys deviceidle whitelist +com.piboh.why1time`. No
`SYSTEM_ALERT_WINDOW` grant: the overlay and bubble use
`TYPE_ACCESSIBILITY_OVERLAY`, the app declares no permissions, and on at least
one vendor ROM `appops set ... SYSTEM_ALERT_WINDOW allow` is silently ignored
for an app that did not request it.
3. Root check, Magisk only: `adb shell magisk -c` must print `MAGISK`; if
Magisk is missing the app and permissions stay installed and the script exits
1 with `[ERROR]` and `[SOLUTION]` naming Magisk, the unlocked bootloader and
the stock boot image to restore first if another root method is installed.
Then `su -c 'echo ROOT_OK'`: denied root exits 1 with `[ERROR]` +
`[SOLUTION]` for the ADB shell grant in Magisk (31.1+: Superuser tab, +;
older: prompt or Apps and ADB).
4. Push the module zip to `/data/local/tmp/`, then the `su -c` script removes
`/data/adb/modules/why1time` and `/data/adb/modules_update/why1time` and runs
`magisk --install-module /data/local/tmp/why1time-module.zip`. Magisk stages
the module in `/data/adb/modules_update/why1time` and merges it on reboot;
verification accepts the module in either directory. Then reboot, wait for
`sys.boot_completed=1`, and verify the accessibility service is still set.

Uninstallers remove `/data/adb/modules/why1time` and
`/data/adb/modules_update/why1time`, reset the accessibility service
(`settings delete secure enabled_accessibility_services`), uninstall the app
and reboot. Removing the module in the root manager also requires a reboot
to stop the running helper.

---

## 5. Workflows

### `.github/workflows/auto-release.yml`

- Triggers: manual dispatch; push to `main` whose commit subject starts with
  `v` (for example `v0.1.0 ...`).
- Inputs: `version` (override), `build_type` (`release` / `debug` / `both`),
  `allow_unsigned` (default `true`), `dry_run`.
- Steps: checkout → JDK 21 → Android SDK (`platforms;android-34`,
  `build-tools;34.0.0`, licenses) → resolve version from `version.txt` →
  extract the `## [<version>]` section from `CHANGELOG.md` into
  `release/changelog.md` → app unit tests → `tools/build_module.sh` →
  prepare debug keystore from `DEBUG_KEYSTORE_BASE64` → build
  APK (signed when secrets are valid, otherwise debug fallback) → copy module
  zip, build `Why1Time-installer-v<version>.zip`, write `SHA256SUMS` → verify
  each APK with `aapt2 dump badging` (package, versionName, versionCode) and
  `apksigner verify` → publish the GitHub release unless `dry_run`.
- Release assets: `Why1Time.apk` + `Why1Time_v<version>.apk` (or
  `Why1Time-debug.apk` + `Why1Time_v<version>-debug.apk` when signing is
  missing), `Why1Time-module-v<version>.zip`,
  `Why1Time-installer-v<version>.zip`, `changelog.md`, `SHA256SUMS`.
- Tag: `v<version>`; `prerelease` when channel in `version.txt` is not
  `stable`.
- Signing secrets: `KEYSTORE_BASE64` (base64 of the JKS), `STORE_PASSWORD`,
  `KEY_ALIAS` (default `upload`), `KEY_PASSWORD`, and
  `DEBUG_KEYSTORE_BASE64` (base64 of `keys/debug.keystore`). Both workflows
  decode `DEBUG_KEYSTORE_BASE64` into `$RUNNER_TEMP/debug.keystore` and export
  `DEBUG_KEYSTORE_PATH`; without it a throwaway debug keystore is generated.
  Without valid release secrets a debug-signed APK is published and the step
  logs a warning; with `allow_unsigned=false` the build fails instead.

### `.github/workflows/nightly-apk.yml`

- Triggers: every 3 hours (`0 */3 * * *`), manual dispatch, and push to
  `main` that changes non-doc files (`**/*.md` and `licenses/**` ignored).
- Builds unit tests, helper + module, and a signed release APK when the
  keystore secrets are valid, otherwise a debug APK. Assets in the artifact:
  `Why1Time-nightly.apk`, `Why1Time_v<version>-nightly.apk`,
  `Why1Time-module-nightly.zip`.
- Verifies package/version/signature with `aapt2`/`apksigner`.
- `publish` job force-replaces the `apk-nightly` branch with one commit:
  the assets plus `nightly.json` (`version`, `versionCode`, `channel`,
  `commit`, `builtAt`, `assets[].name/size/sha256`). No tag and no GitHub
  release is created.

---

## 6. Docs and changelog policy

- `README.md` — users only: features, install, usage, privacy, limits.
  No build internals, no protocol tables. Emojis expected.
- `README.dev.md` — developers: architecture, build, protocol, module,
  workflows, signing. No emojis required.
- `CHANGELOG.md` — user-facing release notes, Keep a Changelog sections
  (`### ✨ Added`, `### 🔧 Changed`, `### 🐛 Fixed`), headed
  `## [<version>] - YYYY-MM-DD`. The auto-release workflow reads its
  `## [<version>]` section as the release body.
- `CHANGELOG.dev.md` — engineering log: root causes, implementation details,
  CI/signing changes, test results, open hardware checks.
- `docs/manual/` — plain-language user manual: the same 10 sections in every
  language, file names `Why1Time-Manual.<LANG-REGION>.md` (59 Axolotl Music
  `values-*` tags plus `EN-uk`), plain GFM for MultiMDReader; update all 60
  files when a user-facing fact changes.
- Update both changelogs and `version.txt` in the same commit as a release.
  An `AGENTS.md`-only change does not go in the changelogs.

---

## 7. Known limits and open hardware checks

Verified locally (2026-12-23): helper compiles with `javac`+`d8`, module zip
builds from `version.txt`, all 6 unit tests pass, debug APK builds
(21,732,728 bytes), shell scripts pass `bash -n`, the installer zip contains
`Why1Time.apk`, `Why1Time-module-v*.zip` and the four installer scripts, and
`SHA256SUMS` matches the released files. The capture engine itself was proven
in the M0 spike on an AOSP Android 14 x86_64 emulator (secure screenshot/video,
audio sources, Recents long-press, overlay, abstract socket + FD, cleanup) —
see
[`docs/superpowers/specs/2026-12-21-why1time-design.md`](docs/superpowers/specs/2026-12-21-why1time-design.md)
§12.1.

Verified on GitHub Actions (2026-12-23): `Nightly APK` run `51452217232`
succeeded and published the `apk-nightly` branch (`Why1Time-nightly.apk`,
`Why1Time_v0.1.0-nightly.apk`, `Why1Time-module-nightly.zip`, `nightly.json`);
`Auto Release` dry run `51452261760` succeeded; `Auto Release` publish run
`51452939279` succeeded and created the pre-release `v0.1.0` with
`Why1Time-debug.apk`, `Why1Time_v0.1.0-debug.apk`,
`Why1Time-module-v0.1.0.zip`, `Why1Time-installer-v0.1.0.zip`, `changelog.md`
and `SHA256SUMS` (debug fallback because signing secrets are not set yet). The
`v`-prefixed push trigger to `main` was verified with a follow-up commit.

Still open on a rooted physical device (Magisk):

- `su 1000 -c ...` in `service.sh` and the helper's SELinux context
  (`u:r:su:s0` on the emulator; Magisk runs module scripts in
  `u:r:magisk:s0` and could require a policy rule, in which case work stops
  and the owner is asked).
- Speaker still audible during call/VoIP capture on real hardware.
- Real WhatsApp view-once photo/video/voice capture and cellular calls (require
  SIM and a logged-in WhatsApp session).
- Display rotation during capture is not handled; the virtual display uses the
  size detected at helper start.
- DRM/protected content is explicitly out of scope.

Verified locally and on devices (2026-12-27):

- Emulator (AOSP Android 14 x86_64, helper as UID 1000, release APK 0.1.1,
  media volume 0 throughout): explicit `system` + VoIP 880 Hz tone registered
  the dynamic policy (`ch=2 usages=16`) and decoded a clean 880 Hz tone (peak
  ~11520, rms ~8095); `auto` + media 440 Hz picked the system sink and decoded
  clean 440 Hz (peak ~11540, rms ~8098); `auto` + VoIP 880 Hz decoded clean
  880 Hz; `auto` with no tone fell back to microphone; media volume stayed 0.
  Explicit `call` captured the tone through `VOICE_CALL` in earlier runs.
- Real phone (stock firmware, locked bootloader, no root; 2026-12-27):
  `install-why1time.cmd` and `install-why1time.sh` both installed the signed
  release APK 0.1.1 (versionCode 2) over a debug-signed 0.1.0 (automatic
  remove + reinstall on signature mismatch), enabled the accessibility service
  (reported bound in `dumpsys accessibility`), granted
  `RUN_ANY_IN_BACKGROUND` / `ACCESS_RESTRICTED_SETTINGS` and the deviceidle
  whitelist, and launched the app (`topResumedActivity`). The root step then
  failed with `[ERROR]` + `[SOLUTION]` and exit code 1, leaving the app
  installed; missing-APK failure paths printed `[ERROR]` + `[SOLUTION]` in
  both scripts; media volume stayed 0.
- `SYSTEM_ALERT_WINDOW` step removed from the installers: the app declares no
  permissions and draws its overlay/bubble with `TYPE_ACCESSIBILITY_OVERLAY`;
  the vendor ROM ignored `appops set ... SYSTEM_ALERT_WINDOW allow` for an
  unrequested op and the installer's own check failed on it.
- GitHub Actions (2026-12-27): `Auto Release` dispatch run `52152573307`
  succeeded and published the pre-release `v0.1.1` with signed
  `Why1Time.apk` / `Why1Time_v0.1.1.apk` (release certificate SHA-256
  `a968ad87...`), `Why1Time-debug.apk` / `Why1Time_v0.1.1-debug.apk` (debug
  certificate SHA-256 `7da59afc...`), `Why1Time-module-v0.1.1.zip`,
  `Why1Time-installer-v0.1.1.zip`, `changelog.md` and `SHA256SUMS`; all
  checksums verify and the installer zip carries the updated scripts.
  `Nightly APK` push run `52152573366` succeeded on the same commit.

Verified locally (2026-12-28, Magisk only; no rooted device connected):

- `version.txt` → `0.1.2` / versionCode `3`; `dist/Why1Time-module-v0.1.2.zip`
  (25,373 bytes) contains `module.prop` (v0.1.2, versionCode 3), `service.sh`
  (0755, `su 1000 -c ...`) and `helper/why1time-helper.jar` (0644);
  `sh -n module/service.sh` and `bash -n install/*.sh` pass; both `.cmd` files
  stay CRLF (320 / 174 lines); active files contain no references to other
  root managers (historical changelog entries excluded).
- Fake `su` capture from `service.sh` received `1000`, `-c` and the helper
  command; the embedded command passes `sh -n`.
- Fake-adb run of `install-why1time.sh`: success path exits 0; denied-root
  path exits 1 with `[ERROR] Root access was denied: Magisk is installed, but
  su did not run as root.` and `[SOLUTION] Allow root for the ADB shell in
  Magisk`; missing-Magisk path exits 1 with `[ERROR] Magisk was not found on
  the phone.` and `[SOLUTION] Why1Time needs Magisk on a phone with an
  UNLOCKED bootloader`, stopping before step 4; the install script uses
  `--install-module` and has no `unzip` fallback; the two embedded remote
  `su -c` scripts pass `sh -n`.
- `./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon` succeeds.
- Not verified on hardware: Magisk executing `service.sh`,
  `magisk --install-module`, the Shell grant, the helper SELinux context, and
  the `.cmd` installer against a rooted phone.
