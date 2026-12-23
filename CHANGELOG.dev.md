# Engineering changelog

Internal notes for whoever maintains Why1Time: root causes, implementation
details, CI and signing changes, test evidence and open hardware checks.
User-facing release notes live in [`CHANGELOG.md`](CHANGELOG.md); this file is
not used as the GitHub release body.

---

## 0.1.0 — 2026-12-23

### Added

- **Project scaffold**: Gradle 9.3.1 wrapper, AGP 9.1.1, Kotlin 2.2.10, Jetpack
  Compose (BOM 2024.02.02), compile/target SDK 34, minSdk 31, applicationId
  `com.piboh.why1time`. Version name/code parsed from `version.txt` in
  `app/build.gradle.kts`; release signing from `KEYSTORE_PATH`,
  `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`.
- **App (`app/`)**: `MainActivity` (Compose glass home: helper status,
  accessibility status, quick capture, audio source, video quality, bubble
  toggle, recent captures from MediaStore, info), `OverlayService`
  (AccessibilityService, ComposeView overlay via custom
  `LifecycleOwner`/`SavedStateRegistryOwner`, draggable bubble), Quick Settings
  `Why1TimeTileService`, `HelperClient` (abstract socket client with reconnect,
  FD passing, pending MediaStore rows), `CaptureStore` (MediaStore create,
  finalize, discard, recent), `Prefs`, `Protocol` + `ProtocolTest`.
- **Helper (`helper/`)**: Java 11 product version of the M0 spike:
  `Main` (socket server, peer package-UID check, command handling, power poll),
  `DisplayUtils` (display detection, secure virtual display via reflection,
  RGBA→PNG), `TouchWatcher` (Recents zone long press + `pilferPointers`),
  `AacEncoder` (AudioRecord + AAC-LC, monotonic-clock PTS),
  `AudioSession` (audio-only M4A), `VideoSession` (H.264 + optional AAC MP4,
  audio-format drop after 1.5 s when silent, pending-sample buffering until
  both muxer tracks are ready), compile-time stubs under
  `helper/src/android/view/` excluded from the dex. `BuildInfo.java` is
  generated from `version.txt` by `tools/build_helper.sh`.
- **Module (`module/`)**: `module.prop.in` (`id=why1time`, version/code from
  `version.txt`), `service.sh` launches `su 1000 sh -c 'CLASSPATH=... exec
  app_process /system/bin com.piboh.why1time.helper.Main serve >> helper.log'`
  and exits. Helper exits with code 3 if its UID is not 1000.
- **Installers (`install/`)**: `install-why1time.cmd|.sh` (install APK, push
  module, `su -c` unpack to `/data/adb/modules/why1time`, enable accessibility
  service, grant overlay appop, reboot) and `uninstall-why1time.cmd|.sh`.
- **Build tools (`tools/`)**: `build_helper.sh` (javac `--release 11` + `d8`
  `--min-api 31`, stubs via separate `--classpath` jar),
  `build_module.sh`, `zip_dir.py` (keeps `service.sh` 0755 in the zip),
  `build_dist.sh`.
- **Workflows**: `auto-release.yml` (PiBOH `v`-commit/dispatch signal,
  `version`/`build_type`/`allow_unsigned`/`dry_run` inputs, tests, helper +
  module build, signed release with debug fallback, aapt2/apksigner checks,
  changelog extraction, assets + SHA256SUMS, prerelease from channel) and
  `nightly-apk.yml` (3-hour schedule/dispatch/non-doc push, signed or debug
  fallback, `apk-nightly` branch with `nightly.json`, no tags/releases).
- **Docs**: user `README.md`, developer `README.dev.md`, user
  `CHANGELOG.md`, engineering `CHANGELOG.dev.md`, `version.txt`, Unlicense.

### Design decisions

- `version.txt` follows the PiBOH three-value-line format (comments stripped,
  blanks ignored) used by `PiBOH/Arena-AI`; the app Gradle file, helper build,
  module build and both workflows parse it the same way.
- Peer authentication uses the installed package UID resolved by the helper
  through `ActivityThread.getPackageManager().getPackageUid` instead of a
  hard-coded certificate hash: only the installed `com.piboh.why1time` app can
  own that UID on the device, so the check stays valid for both release-signed
  and debug-fallback installs.
- The helper stays alive after peer disconnect, screen off or stop; only
  sessions end. This keeps the boot-time trigger available without a
  persistent root process (the helper is UID 1000). Removing the module
  requires a reboot to stop the helper.
- Video capture drops audio after 1.5 s if the source never emits an AAC
  format, so a silent app never blocks the muxer; audio-only capture fails with
  `ERROR audio_start` / `ERROR audio` instead.
- Audio PTS starts from `SystemClock.uptimeMillis() * 1000` to stay aligned
  with Surface-input video timestamps, which are on the monotonic clock.

### Test evidence

- M0 spike (2026-12-23, AOSP Android 14 x86_64 emulator, headless): secure
  virtual display ImageReader real pixels vs black `screencap`; H.264 MP4
  (61 frames in 3.8 s); REMOTE_SUBMIX 440 Hz tone; VOICE_CALL VoIP tone
  (emulator distortion/~0.5 s cut noted); Recents long-press with
  `pilferPointers`; accessibility overlay over `FLAG_SECURE`; abstract socket
  with SELinux Enforcing and peer UID rejection; FD pass into MediaStore;
  cleanup on screen off and force-stop.
- Local build (2026-12-23): helper jar built (`version=0.1.0 code=1`), module
  zip contents `module.prop`, `service.sh` (0755), `helper/why1time-helper.jar`
  (0644); `./gradlew :app:testDebugUnitTest :app:assembleDebug` passed (6/6
  tests, `app-debug.apk` 21,732,728 bytes); all `.sh` scripts pass `bash -n`;
  installer zip listing verified (`Why1Time.apk`,
  `Why1Time-module-v0.1.0.zip`, install/uninstall `.cmd`+`.sh`, scripts 0755);
  `SHA256SUMS` matches downloaded assets. Fixed two Kotlin compile errors in
  `HelperClient.sendWithFd` (`FileDescriptor[0]` Java array syntax replaced with
  `emptyArray()`).
- GitHub Actions (2026-12-23): `Nightly APK` run `51452217232` succeeded on push
  to `main` and force-published `apk-nightly` (`Why1Time-nightly.apk`,
  `Why1Time_v0.1.0-nightly.apk`, `Why1Time-module-nightly.zip`, `nightly.json`);
  `Auto Release` dry run `51452261760` succeeded (all steps except publish);
  `Auto Release` publish run `51452939279` succeeded and created pre-release
  `v0.1.0` with `Why1Time-debug.apk`, `Why1Time_v0.1.0-debug.apk`,
  `Why1Time-module-v0.1.0.zip`, `Why1Time-installer-v0.1.0.zip`, `changelog.md`,
  `SHA256SUMS` — debug fallback because no signing secrets are configured yet.
  Push trigger with a `v`-prefixed commit on `main` verified on a follow-up
  commit. README release links point to `/releases` (not `/releases/latest`)
  because the channel in `version.txt` is `nightly` and the release is a
  pre-release.

### Open / not verified on hardware

- KernelSU/APatch `service.sh` execution, `su 1000` behavior and helper SELinux
  context on a physical rooted device.
- Speaker audibility during capture with `MODIFY_AUDIO_ROUTING` mix.
- VoIP/phone call audio fidelity, real WhatsApp view-once media, cellular calls
  (no SIM on emulator).
- Real-device installation via `install-why1time.cmd|.sh` (needs a rooted phone
  and the root manager confirmation prompt).
- Signed release APK path (requires the repository signing secrets
  `KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`; the current
  release used the debug fallback).
