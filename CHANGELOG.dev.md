# Engineering changelog

Internal notes for whoever maintains Why1Time: root causes, implementation
details, CI and signing changes, test evidence and open hardware checks.
User-facing release notes live in [`CHANGELOG.md`](CHANGELOG.md); this file is
not used as the GitHub release body.

---

## 0.1.1 — 2026-12-27

### Changed

- **System/call audio at media volume 0 (`AudioInput.java`)**: legacy
  `REMOTE_SUBMIX` + `fixedVolume` was unreliable — AOSP `AudioService` reports
  `isFixedVolumeDevice`/`isFullVolumeDevice` false while
  `RecordingActivityMonitor.isLegacyRemoteSubmixActive()` is true (address
  "0"), so the forced-full-volume apply races the monitor event; on the
  emulator it worked only intermittently. Replaced with a dynamic
  `AudioPolicy` carrying one `AudioMix` (`ROUTE_FLAG_LOOP_BACK_RENDER` = 3,
  usages 0–14 and 16 including `VOICE_COMMUNICATION`, 48 kHz stereo PCM) and
  `AudioPolicy.createAudioRecordSink` on `REMOTE_SUBMIX`; the mix copies at
  full scale, so capture works while the stream volume is 0 and normal
  playback/volume are untouched. Reflection path: `AudioMixingRule$Builder`
  `addRule(attr, 0x1)`, `AudioMix$Builder(rule).setFormat/setRouteFlags(3)`,
  `AudioPolicy$Builder(null).addMix(mix)`, `registerAudioPolicyStatic`,
  `unregisterAudioPolicyAsyncStatic`. Policies are kept in a map keyed by
  `AudioRecord` and released with it. Fallback chain: policy without usages
  2/3 → legacy `REMOTE_SUBMIX` `fixedVolume` → plain `REMOTE_SUBMIX`.
- **Automatic audio source**: protocol accepts `auto`; app defaults to it and
  lists **Automatic** first (`source_auto` strings, `ProtocolTest` AUTO cases).
  `AutoInput` opens the policy sink, `VOICE_CALL` and `MIC`; per 10 ms chunk it
  uses system audio (+ microphone during a call) when the sink is active, then
  call audio only while a call is running (`IAudioService.getMode()` via
  reflection, modes 2/3, cached and rechecked every 50 chunks), then the
  microphone, else silence. The `isInCall()` gate exists because the emulator
  `VOICE_CALL` leaks a loud phantom signal (rms ~16931) outside calls.
- **Signing**: generated `keys/release.keystore` (JKS, alias `upload`, RSA
  4096, validity 10000, DN `CN=PiBOH, OU=Why1Time, O=PiBOH, C=IT`) and
  `keys/debug.keystore` (JKS, alias `androiddebugkey`, store/key password
  `android`), with `.base64` copies; `keys/` and `*.keystore.base64` stay
  gitignored. GitHub secrets set on `PiBOH/why1time`: `KEYSTORE_BASE64`,
  `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`, `DEBUG_KEYSTORE_BASE64`.
  `app/build.gradle.kts` signs debug builds from `DEBUG_KEYSTORE_PATH`
  (`DEBUG_STORE_PASSWORD`/`DEBUG_KEY_ALIAS`/`DEBUG_KEY_PASSWORD`, defaults
  `android`/`androiddebugkey`/`android`); both workflows decode
  `DEBUG_KEYSTORE_BASE64` into `$RUNNER_TEMP/debug.keystore` and export
  `DEBUG_KEYSTORE_PATH`; `ensure_debug_keystore` skips throwaway keygen when
  it is set.
- **Installers (`install/install-why1time.cmd|.sh`)** rewritten: signature
  mismatch (`INSTALL_FAILED_UPDATE_INCOMPATIBLE` / certificate error) removes
  the old app and retries; version downgrade retries with `-d`; permissions
  step appends `com.piboh.why1time/com.piboh.why1time.OverlayService` to the
  existing `enabled_accessibility_services`, sets `accessibility_enabled 1`,
  `ACCESS_RESTRICTED_SETTINGS allow`, `RUN_ANY_IN_BACKGROUND allow`,
  `deviceidle whitelist +pkg`; root is checked after installing app and
  permissions, and when missing the app stays installed while the script
  exits 1 with `[ERROR]` + `[SOLUTION]`; with root it pushes/unpacks the
  module to `/data/adb/modules/why1time` (0755/0644), reboots, waits for boot
  and re-verifies accessibility. adb is autodetected in PATH and standard SDK
  paths. `.cmd` uses `ERR_MSG`/`SOL_MSG` + `goto :fail` labels and always
  `pause`s (CRLF); `.sh` uses `die` (LF).
- **Overlay permission step removed**: the app declares no permissions and
  draws overlay/bubble with `TYPE_ACCESSIBILITY_OVERLAY`, so
  `SYSTEM_ALERT_WINDOW` is unnecessary; on the real Android 14 phone tested
  `appops set ... SYSTEM_ALERT_WINDOW allow` returned 0 but the op stayed
  `default` (unrequested op ignored by the vendor ROM), which made the
  installer's own verification fail.
- **Version**: `version.txt` → `0.1.1` / versionCode `2` / `nightly`; helper
  and module rebuilt with the final `AudioInput.java` (module zip 25,389
  bytes).

### Test evidence

- Emulator (AOSP Android 14 x86_64, helper UID 1000, release APK 0.1.1, media
  volume 0 throughout, 2026-12-27): explicit `system` + VoIP 880 Hz tone —
  policy sink `ch=2 usages=16`, decoded clean 880 Hz, peak ~11520, rms ~8095;
  `auto` + media 440 Hz — `pick=sys`, decoded clean 440 Hz, peak ~11540, rms
  ~8098; `auto` + VoIP 880 Hz — clean 880 Hz (first 0.5 s transient peak
  ~32271); `auto` with no tone — mic fallback (peak ~10, rms ~4.5); media
  volume stayed 0 in every run. Explicit `call` captured the VoIP tone via
  `VOICE_CALL`.
- Real phone (stock Android 14, locked bootloader, no root; 2026-12-27):
  `.cmd` and `.sh` installers both installed release 0.1.1 (versionCode 2)
  over debug-signed 0.1.0 by removing and reinstalling on signature mismatch;
  accessibility service enabled and bound (`dumpsys accessibility`), appops
  `RUN_ANY_IN_BACKGROUND: allow`, `ACCESS_RESTRICTED_SETTINGS: allow`,
  deviceidle whitelist entry present; app launched to
  `topResumedActivity`; root step failed with `[ERROR]` + `[SOLUTION]` and
  exit 1 with the app left installed; missing-APK failure path printed
  `[ERROR]` + `[SOLUTION]` with exit 1 in both scripts; media volume stayed 0.
  The helper cannot run on this phone (no root).
- Local Gradle (2026-12-27): `:app:testDebugUnitTest :app:assembleDebug` with
  `DEBUG_KEYSTORE_PATH=$PWD/keys/debug.keystore` passed — 6/6 tests, debug APK
  21,734,460 bytes signed with the debug keystore (certificate SHA-256
  `7da59afc...`); release APK 17,742,282 bytes signed with the release
  keystore (certificate SHA-256 `a968ad87...`).

### Open / not verified on hardware

- Rooted physical phone: KernelSU/APatch module boot, `su 1000` in
  `service.sh`, helper SELinux context.
- Real WhatsApp view-once media, cellular calls, VoIP audio fidelity on
  hardware, speaker audibility during capture.
- (resolved) Signed `v0.1.1` GitHub release: `Auto Release` dispatch run
  `52152573307` (`build_type=both`, `allow_unsigned=false`) succeeded and
  published pre-release `v0.1.1` with signed release and debug APKs, module
  zip, installer zip, `changelog.md` and `SHA256SUMS` (all checksums OK);
  `Nightly APK` push run `52152573366` succeeded.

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
  service, grant overlay appop, reboot) and `uninstall-why1time.cmd|.sh`. Both
  print a banner, file/adb/device checks, numbered steps and a success/failure
  box. The installer checks `command -v su` before touching the phone and
  stops with a clear message on stock/locked devices with no root. The `.cmd`
  scripts always end with `pause` (also on every error path) so the console
  window stays open when double-clicked; `.gitattributes` enforces CRLF for
  `.cmd` and LF for `.sh`.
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
- Commits carry no AI attribution (no `Co-Authored-By:`, no `Generated with` /
  `Generated by`, no AI agent in contributors); documented in `AGENTS.md`
  §11.2 and §11.9. History was rewritten on 2026-12-23 to drop the Codebuff
  footer from the two initial commits, and the `v0.1.0` tag was moved to the
  rewritten commit.
- `.gitattributes` enforces CRLF for `.cmd`/`.bat` and LF for `.sh` so the
  Windows installers packed on the Linux CI runner keep CRLF line endings
  (`cmd.exe` needs CRLF for reliable `goto` labels).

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
