# Memory — decisions

Decision record for this workspace. Owner decisions and Jax decisions both go here, in the order taken. Read this file before touching or reusing an existing feature: a feature recorded as working is reused or left alone, not rewritten; an unknown feature is checked before it changes.

New entries use this shape:

```
## YYYY-MM-DD — short title
- **By:** Owner | Jax
- **Decision:** what was decided, one or two sentences.
- **Why:** the reason it was taken.
- **Basis:** what it rests on: the owner's words, a test, a measurement, a document, a file read, an assumption.
- **Affects:** files, features and rules it touches.
- **Status:** active | superseded by YYYY-MM-DD entry
```

---

## 2026-12-21 — `/clean` added to AGENTS.md
- **By:** Owner (request); Jax (adaptation to this workspace)
- **Decision:** AGENTS.md section 11.5 defines `/clean`. When the owner sends `/clean` or asks for a cleanup, the agent stops running producers, removes regenerable outputs and caches the work created, checks `git status`, does not remove protected files, and reports what was removed and kept, with sizes.
- **Why:** The owner wants one command that leaves no scratch behind on the machine.
- **Basis:** Owner request 2026-12-21. PiBOH/axolotl-music `AGENTS.md`, section "Cleanup — before every release commit, and when asked" (read 2026-12-21).
- **Affects:** AGENTS.md 11.5.
- **Assumption:** This workspace had no Android/Gradle project at the time (only AGENTS.md), so the Gradle, adb and Android SDK steps became workspace-generic steps.
- **Status:** active

## 2026-12-21 — `.ignore/` is the one scratch location
- **By:** Owner
- **Decision:** All temporary and scratch files go in `.ignore/` at the workspace root. The folder is gitignored and never committed. `/clean` removes what the work put there; the rest of `.ignore/` belongs to the owner and is not touched without asking. `.ignore/` and `.worktrees/` are never removed without asking.
- **Why:** Same convention as PiBOH/axolotl-music and similar repos: scratch stays out of the repository.
- **Basis:** Owner request 2026-12-21. PiBOH/axolotl-music `.gitignore` (`.ignore/` entry) and `AGENTS.md` cleanup rule (read 2026-12-21).
- **Affects:** AGENTS.md 11.5, 11.6; `.gitignore`; `.ignore/`.
- **Status:** active

## 2026-12-21 — Golden rule imported: "if it works, don't touch it"
- **By:** Owner (request); Jax (wording tied to this memory file)
- **Decision:** AGENTS.md section 7.3: do not refactor, rename, reformat or "clean up" code that the task does not require. Match the conventions of the file you edit and leave untouched code alone. A working feature is reused, not rewritten; check `MEMORY.md` before touching it.
- **Why:** Reuse working features without breaking the software being built.
- **Basis:** Owner request 2026-12-21. PiBOH/axolotl-music `AGENTS.md` section 4 (read 2026-12-21).
- **Affects:** AGENTS.md 7.3.
- **Status:** active

## 2026-12-21 — Decision record created (`MEMORY.md`)
- **By:** Owner (request)
- **Decision:** `MEMORY.md` at the workspace root records every decision by the owner and by Jax: date, who, what, why, basis, affects. It is read before reusing or changing a feature, and `/clean` never removes it.
- **Why:** To check whether a feature can be reused, and how it was built, without breaking the software in progress.
- **Basis:** Owner request 2026-12-21.
- **Affects:** AGENTS.md 11.5, 11.7; `MEMORY.md`.
- **Status:** active

## 2026-12-21 — New app: protected screen and audio capture (brainstorm only)
- **By:** Owner (request); Jax (technical baseline)
- **Decision:** Owner wants a licensed Android app (target Android 14, min Android 12) with Apple-style / glassmorphism UI that captures screenshots, screen video and audio even where the system denies them (FLAG_SECURE windows show black; restricted audio). License: the Unlicense (public domain dedication). No app code is written until the owner picks the engine.
- **Why:** Normal capture paths (MediaProjection, screencap, AccessibilityService.takeScreenshot) black out FLAG_SECURE windows on Android 12–14; the owner wants the real screen.
- **Basis:** Owner request 2026-12-21, owner picked the Unlicense 2026-12-21; Android Developers docs (FLAG_SECURE, MediaProjection, DisplayManager, AudioPlaybackCaptureConfiguration, AccessibilityService); LSPosed/DisableFlagSecure repo (GPL-3.0, Android 12–16); scrcpy/SecureCap research; CVE-2025-32322 record (Android 13–14, fixed 2025-09, consent bypass only).
- **Findings:** On a patched non-rooted Android 14 device there is no known public exploit to un-black FLAG_SECURE. Real routes: (1) privileged system app installed with root (Magisk/KernelSU) holding CAPTURE_SECURE_VIDEO_OUTPUT and CAPTURE_AUDIO_OUTPUT; (2) LSPosed hook in system_server (Enable Screenshot approach) plus normal MediaProjection; (3) hardware capture. Full playback and call audio need REMOTE_SUBMIX / VOICE_CALL with CAPTURE_AUDIO_OUTPUT (privileged) or an LSPosed patch. CVE-2025-32322 only skips the consent dialog on unpatched Android 13–14 builds; secure windows stay black.
- **Open:** root requirement, engine choice, app name and package, audio scope (calls/VoIP), test device. Unlicense limit: GPL-3.0 code from LSPosed/DisableFlagSecure must not be copied into the app; bypass code is clean-room, or the external module is only required as a dependency.
- **Status:** superseded by 2026-12-21 — "Protected capture app: engine chosen (root module, system-UID helper)"; brainstorming only, not implemented.

## 2026-12-21 — Brainstorming skill installed (`obra/superpowers@brainstorming`)
- **By:** Owner (request); Jax (install)
- **Decision:** The `brainstorming` skill is installed in the workspace at `.agents/skills/brainstorming` and loaded for design work.
- **Why:** The owner asked for it as the structure for this brainstorming.
- **Basis:** Owner request 2026-12-21; `npx --yes skills add obra/superpowers --skill brainstorming --yes` completed (1 skill installed).
- **Affects:** `.agents/skills/brainstorming`.
- **Status:** active

## 2026-12-21 — MEMORY.md holds no personal information
- **By:** Owner
- **Decision:** MEMORY.md never stores personal information: no names, contact details, device identifiers, serial numbers, device models or account data. Entries refer to "Owner" and to generic roles only.
- **Why:** The decision record must stay free of personal data.
- **Basis:** Owner instruction 2026-12-21.
- **Affects:** MEMORY.md and all future entries.
- **Status:** active

## 2026-12-21 — Protected capture app: engine chosen (root module, system-UID helper)
- **By:** Jax (technology choice delegated by Owner); Owner (constraints)
- **Decision:** One root module (Magisk / KernelSU / APatch) installs the UI app and a helper process that runs as UID 1000 (AID_SYSTEM). The helper creates a secure virtual display through DisplayManager (`VIRTUAL_DISPLAY_FLAG_PUBLIC | VIRTUAL_DISPLAY_FLAG_SECURE`, auto-mirror) feeding ImageReader / MediaCodec for screenshots and video, and records audio with AudioRecord (REMOTE_SUBMIX, VOICE_CALL, MIC, etc.). No LSPosed, no Zygisk, no hooked system_server, no GPL/AGPL code copied: clean-room code under the Unlicense. Options D (CVE-2025-32322) and E (HDMI / external camera) are excluded by the Owner. If the M0 spike shows the secure virtual display fails on Android 14, the fallback is an own clean-room hook module in system_server, active only during a capture session.
- **Why:** On Android 14 `CAPTURE_VIDEO_OUTPUT` and `CAPTURE_SECURE_VIDEO_OUTPUT` are signature-only, so a privileged app allowlist cannot grant them. But AOSP DisplayManagerService skips the AUTO_MIRROR and SECURE checks when the caller is the system UID; VirtualDisplayAdapter then has system_server (AID_SYSTEM) create the display, which SurfaceFlinger accepts; and a UID 1000 process passes component permission checks (root and system UID are granted everything).
- **Basis:** AOSP android-14.0.0_r1 source read 2026-12-21: `core/res/AndroidManifest.xml` (protection levels: `CAPTURE_VIDEO_OUTPUT`, `CAPTURE_SECURE_VIDEO_OUTPUT` = signature; `CAPTURE_AUDIO_OUTPUT`, `CAPTURE_MEDIA_OUTPUT`, `CAPTURE_VOICE_COMMUNICATION_OUTPUT`, `MODIFY_AUDIO_ROUTING` = signature|privileged|role), `DisplayManagerService.createVirtualDisplayInternal` (checks skipped when callingUid == SYSTEM_UID), `VirtualDisplayAdapter`, `SurfaceFlinger.createDisplay` (secure display allowed for AID_GRAPHICS or AID_SYSTEM), `ActivityManager.checkComponentPermission` (ROOT_UID and SYSTEM_UID granted). scrcpy PR #4127 / #5014: secure display as AID_SYSTEM works on Android 12-13, reports on Android 14 are mixed. Assumption: "tasto quadrato" is the Recents (Overview) button.
- **Affects:** app architecture, module layout, M0 test plan. Brainstorm only, no code.
- **Status:** active, pending M0 spike on a rooted Android 14 emulator or device

## 2026-12-21 — Protected capture app: overlay trigger, one-click install, test plan
- **By:** Owner (requirements); Jax (mechanism)
- **Decision:** Capture starts only when the user asks. The overlay opens from the Recents (square) button: the UID 1000 helper monitors global input (monitorInput / input filter, both allowed for the system UID) and detects a long press in the navigation bar area; the overlay is an accessibility overlay (`TYPE_ACCESSIBILITY_OVERLAY`) so apps that hide overlays cannot block it. A short tap still opens Recents normally. Fallbacks: show the overlay when the Recents screen is detected, floating bubble and Quick Settings tile for gesture navigation. For other users the install is one click: a single module zip plus an install script (adb + root) that installs the module, enables the accessibility service and overlay permission, and reboots. No Android 14 physical device is available: M0 runs on a rooted Android 14 AOSP emulator, then on real devices.
- **Why:** The owner wants on-demand activation through the square button, and everything configured here must be reproducible by another user with one simple script. The owner has no Android 14 phone, so the emulator is the only local Android 14 target. On 2026-12-21 adb (SDK and Escrcpy bundled) listed no connected device.
- **Basis:** Owner instructions 2026-12-21; AOSP android-14 android-14.0.0_r1 source: `InputManagerService.setInputFilter`, `InputManager` MONITOR_INPUT; `AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS` docs (software Recents key events are not reliably delivered to accessibility services); Android 12+ `HIDE_OVERLAY_WINDOWS`.
- **Affects:** UI flow, installer script, M0 spike. Brainstorm only, no code.
- **Status:** active, pending M0 spike (input trigger, overlay and secure capture must be verified)

## 2026-12-21 — App name and package fixed: Why1Time / com.piboh.why1time
- **By:** Owner (name and package); Jax (validity check)
- **Decision:** The app name is "Why1Time" and the application ID is `com.piboh.why1time`. The fallback `com.piboh.whyonetime` is not needed.
- **Why:** Owner's choice. `com.piboh.why1time` is a valid Android application ID: three segments, each starts with a letter, lower-case letters and digits only, no Java keyword.
- **Basis:** Owner message 2026-12-21; Android application ID rules (at least two segments, each starting with a letter, alphanumeric or underscore characters).
- **Affects:** future app module namespace and applicationId, manifest, module id, install scripts.
- **Status:** active

## 2026-12-21 — Root ruled out on the Owner's daily phone; Magisk excluded
- **By:** Owner (constraint); Jax (read-only adb check, web check)
- **Decision:** Magisk is excluded by the Owner. The Owner's daily phone cannot take any root in practice: the bootloader is locked, the OEM unlocking switch is not available, and no `su` binary or root manager is installed. KernelSU and APatch, the non-Magisk root managers, also need an unlocked bootloader. Nothing on the phone was changed, rebooted or flashed; any root step on it needs explicit Owner approval and a real unlock path. Without root, Android 14 gives the app no access to FLAG_SECURE windows; audio capture (playback and call sources) is still reachable through the shell user (ADB/Shizuku), see the Shizuku entry.
- **Why:** The Owner uses the phone every day and does almost no development work on it. A bootloader unlock wipes all data, and the manufacturer offers no official unlock for this device; community BootROM tools for the same chipset family report hard bricks on this model.
- **Basis:** Owner message 2026-12-21. Read-only adb check 2026-12-21: Android 14 (SDK 34), kernel 5.15, arm64, A/B dynamic partitions, `ro.boot.flash.locked=1`, `verifiedbootstate=green`, `vbmeta.device_state=locked`, `ro.oem_unlock_supported` empty, `sys.oem_unlock_allowed=0`, no `su` binary, no root manager package. Web check 2026-12-21: manufacturer support page (rooting voids warranty), XDA issue on the Unisoc BootROM unlock tool (hard-brick report for this model), XDA unlock guide limited to a different model, paid-tool claim only.
- **Assumption:** The Owner does not want a bootloader unlock or a data wipe on the daily phone unless they ask for it.
- **Affects:** test plan, root module packaging (KernelSU/APatch only, never Magisk), M0 on emulator, one-click install script.
- **Status:** active, pending Owner's choice: root build tested on emulator, or non-root build limited to non-secure content

## 2026-12-21 — Shizuku ruled out as capture engine
- **By:** Jax (answer to Owner question)
- **Decision:** Shizuku cannot power the protected capture. It runs its server as the shell user (UID 2000, ADB privilege) and apps call system APIs with that UID. On Android 14 a secure virtual display and protected audio need system-level rights that shell does not have: DisplayManagerService allows the SECURE flag only when `callingUid == SYSTEM_UID`; SurfaceFlinger accepts a secure display only from AID_SYSTEM or AID_GRAPHICS; `CAPTURE_SECURE_VIDEO_OUTPUT` and `CAPTURE_VIDEO_OUTPUT` are signature-only. Shizuku can only be a setup helper (permission grants, non-secure features), not the capture engine; without root it must be restarted through ADB or wireless debugging after each reboot.
- **Basis:** Owner question 2026-12-21. AOSP android-14.0.0_r1 reads recorded in the engine entry (DisplayManagerService `createVirtualDisplayInternal`, SurfaceFlinger `createDisplay`, AndroidManifest protection levels). Shizuku's documented run model: server started through ADB or wireless debugging as the shell user.
- **Affects:** engine choice, root requirement, one-click install idea.
- **Status:** superseded by 2026-12-21 — "Shizuku: screen blocked, audio and setup possible" (the audio part was wrong; the screen part stands)

## 2026-12-21 — Shizuku: screen blocked, audio and setup possible
- **By:** Jax (answer to Owner question)
- **Decision:** Shizuku is not a route to FLAG_SECURE screen capture on Android 14, but it is a working route for audio capture and setup without root on the Owner's phone.
- **Screen (no):** Shizuku runs its server as the shell user (UID 2000, ADB privilege) and apps call system APIs with that UID. On the Owner's phone `com.android.shell` has `CAPTURE_VIDEO_OUTPUT`, `READ_FRAME_BUFFER`, `CAPTURE_AUDIO_OUTPUT`, `CAPTURE_MEDIA_OUTPUT`, `CAPTURE_VOICE_COMMUNICATION_OUTPUT` and `MODIFY_AUDIO_ROUTING` granted, but not `CAPTURE_SECURE_VIDEO_OUTPUT`, `CAPTURE_BLACKOUT_CONTENT` or `MONITOR_INPUT`. AOSP 14: DisplayManagerService rejects `VIRTUAL_DISPLAY_FLAG_SECURE` unless the caller is system UID or holds `CAPTURE_SECURE_VIDEO_OUTPUT` (MediaProjection tokens return `canProjectSecureVideo() == false`); SurfaceFlinger `renderScreenImpl` returns `PERMISSION_DENIED` when a visible secure layer would be captured without `CAPTURE_BLACKOUT_CONTENT`; `SurfaceControl.createDisplay(..., secure=true)` accepts only AID_SYSTEM or AID_GRAPHICS. FLAG_SECURE windows therefore stay black or denied.
- **Audio (yes):** the shell user's granted audio capture permissions let a Shizuku UserService (shell UID) open REMOTE_SUBMIX / playback capture and VOICE_CALL / VOICE_UPLINK / VOICE_DOWNLINK. This is the same route scrcpy uses over adb and the route Shizuku-based call recorders use. `CAPTURE_VOICE_COMMUNICATION_OUTPUT` is granted on this phone, so voice-communication (VoIP) capture is possible too.
- **Setup (yes):** shell can grant overlay permission (`appops set <pkg> SYSTEM_ALERT_WINDOW allow`) and enable an accessibility service through secure settings. Without root Shizuku must be started through ADB or wireless debugging after each reboot; `MONITOR_INPUT` is not available to shell, so the long-press Recents trigger relies on the accessibility overlay fallback (Recents screen detection, bubble, Quick Settings tile).
- **Why:** The Owner uses the phone daily, rejects Magisk and has a locked bootloader. Shizuku covers audio and setup without root, not the protected-screen feature.
- **Basis:** Owner question 2026-12-21. Read-only adb check of `com.android.shell` granted permissions 2026-12-21. AOSP android-14.0.0_r1: `DisplayManagerService.java` (`createVirtualDisplayInternal`), `MediaProjectionManagerService.java` (`canProjectSecureVideo` returns false), `SurfaceFlinger.cpp` (`validateScreenshotPermissions`, `renderScreenImpl` secure-layer check, `createDisplay`), `AndroidManifest.xml` (`CAPTURE_SECURE_VIDEO_OUTPUT` and `CAPTURE_BLACKOUT_CONTENT` = signature). Web 2026-12-21: scrcpy 2.0 audio over adb shell (Android 12+ out of the box), scrcpy issue #5412 and Shizuku call-recorder code using shell `CAPTURE_AUDIO_OUTPUT` for VOICE_* sources.
- **Affects:** engine choice, root requirement, audio scope, setup flow. Corrects the audio part of the two earlier entries.
- **Status:** active

## 2026-12-21 — Shizuku-like tools: no FLAG_SECURE screen without root
- **By:** Jax (answer to Owner question)
- **Decision:** No non-root app similar to Shizuku can capture FLAG_SECURE windows on Android 14. Dhizuku gives Device Owner (device-admin) rights through ADB, not system UID or signature permissions, so it cannot create a secure display or capture secure layers (it can only disable capture as a policy). Sui provides the Shizuku API through root, so it needs root. LSPosed modules (DisableFlagSecure, Enable Screenshot) and Zygisk modules (NoShot) do remove FLAG_SECURE, but all need root with Magisk, KernelSU or APatch and an unlocked bootloader. scrcpy/Escrcpy over ADB stays black on protected windows from Android 12 on (confirmed on Android 14). Apps claiming a no-root bypass on Android 12+ either do normal capture or need root.
- **Basis:** Web check 2026-12-21: NoShot README (root with a Zygisk-capable manager), scrcpy issue #7065 (FLAG_SECURE black on Android 14, LSPosed suggested), Android Developers FLAG_SECURE docs, Google Play policy (apps must respect FLAG_SECURE); AOSP 14 checks recorded in the Shizuku entry.
- **Affects:** engine choice, root requirement.
- **Status:** active

## 2026-12-21 — Root approach approved; least-privilege boundary
- **By:** Owner (decision and constraint); Jax (design)
- **Decision:** The app uses the root route: a KernelSU/APatch module (no Magisk) starts one helper process that drops permanently to UID 1000 (AID_SYSTEM) and never holds root; the UI app stays a normal app UID. UID 0 appears only in the one-click installer and in the boot script that launches the helper and exits. The helper exposes a closed capture-only API: secure virtual display (DisplayManager, flags PUBLIC|SECURE, package "android"), ImageReader/MediaCodec, AudioRecord (playback, mic, calls, VoIP), nav-bar long-press monitor; no shell, no arbitrary files, no network. The Owner's daily phone stays untouched (locked bootloader); development and M0 run on a rooted AOSP Android 14 x86_64 emulator; module and installer target KernelSU/APatch devices.
- **Why:** Owner chose root after the Shizuku analysis, with the constraint that root stays minimal and never goes beyond the capture purpose.
- **Basis:** Owner message 2026-12-21; AOSP android-14.0.0_r1 reads recorded in the engine and Shizuku entries (DMS `createVirtualDisplayInternal` and `validatePackageName`, SurfaceFlinger `createDisplay`, MediaProjection `canProjectSecureVideo` false); brainstorm decisions 2026-12-21 (name, package, trigger, one-click install, no Magisk, Unlicense).
- **Assumption:** Audio scope is complete: media playback, microphone, voice calls, VoIP.
- **Affects:** design doc `docs/superpowers/specs/2026-12-21-why1time-design.md`, M0 spike, module layout, installer.
- **Status:** active, design pending Owner approval before any product code

## 2026-12-21 — Design approved; WhatsApp view-once and calls as target cases; visible verification
- **By:** Owner (approval, examples, visibility requirement); Jax (technical mapping)
- **Decision:** The Owner approved the design. Target cases named by the Owner: WhatsApp view-once photos/videos (viewer window with FLAG_SECURE), WhatsApp view-once voice messages (system audio playback; viewer with FLAG_SECURE), phone calls and WhatsApp/VoIP calls. Verification must be visible: M0 and demos run the Android 14 emulator with its window on the Owner's desktop (never `-no-window`) and save outputs in `.ignore/m0/out/`. The emulator uses a local test app that reproduces the same OS conditions (FLAG_SECURE image viewer, FLAG_SECURE audio player, USAGE_VOICE_COMMUNICATION playback). WhatsApp cannot be logged in on the emulator and cellular calls need a SIM; real WhatsApp and real call verification needs a rooted physical device (not the Owner's phone).
- **Why:** The Owner wants to see the emulator directly and named concrete protected content (view-once media, calls).
- **Basis:** Owner message 2026-12-21; web check 2026-12-21: WhatsApp view-once decompiled code adds FLAG_SECURE (0x2000) in the viewer (MediaViewFragment, ViewOnceViewerActivity); WhatsApp Help Center notes screen recorders capture view-once voice audio; AOSP checks recorded in earlier entries.
- **Affects:** design doc sections 2.1 and 12, M0 spike, test target app, demo workflow.
- **Status:** active

## 2026-12-23 — M0 spike results (emulator, headless)
- **By:** Jax (tests), Owner (no screen tests needed)
- **Decision:** M0 spike passed on the AOSP Android 14 x86_64 emulator, run headless (`-no-window`) per Owner message 2026-12-23 ("non serve testare a schermo"). Helper launched with `su 1000` (`app_process`); `/proc/self/status` Uid/Gid 1000, SELinux `u:r:su:s0`; fake Context package `"android"`. Secure virtual display via `DisplayManagerGlobal.createVirtualDisplay` + `VirtualDisplayConfig` reflection (`PUBLIC|SECURE`, 1080x2400): ImageReader gives real pixels of a FLAG_SECURE app (normal screencap black); MediaCodec H.264 + MediaMuxer gives MP4 (540x1200, 61 frames in 3.8 s, decoded frame correct). Audio: REMOTE_SUBMIX captures the USAGE_MEDIA 440 Hz tone (44100 mono, peak 271, rms ~190); VOICE_CALL captures the USAGE_VOICE_COMMUNICATION tone (peak 32751, but ~619 Hz instead of 880 Hz and silent after ~0.5 s on the emulator voice path); REMOTE_SUBMIX stays silent for USAGE_VOICE_COMMUNICATION; MIC/VOICE_COMMUNICATION open and record near silence. Input: `InputManagerGlobal.monitorGestureInput` (MONITOR_INPUT) receives Recents touches; short tap passes and opens Recents; >=400 ms long press calls `pilferPointers()` (~405-421 ms), Recents does not open, event RECENTS_LONG_PRESS sent. Accessibility overlay (`TYPE_ACCESSIBILITY_OVERLAY`) visible over FLAG_SECURE app. IPC: abstract Unix socket `LocalServerSocket("why1time-m0")` works under SELinux Enforcing, app (untrusted_app UID 10142) -> helper (su domain, UID 1000), peer UID check via `getPeerCredentials`; fallback loopback+INTERNET not needed. FD passing works: app creates MediaStore `Pictures/Why1Time` entry, sends FD via `LocalSocket.setFileDescriptorsForSend`, helper writes PNG into it via `getAncillaryFileDescriptors`, app clears IS_PENDING (125814 bytes, real content). Cleanup: screen off (`IPowerManager.isInteractive` reflection) -> EVENT SCREEN_OFF, AUDIO_RELEASED, helper exit; app force-stop -> PEER_CLOSED, AUDIO_RELEASED, helper exit, no app_process left. Notes: static screens yield only 1 video frame because SurfaceFlinger emits frames on damage; `uiautomator dump` restarts the accessibility service and drops its overlay; MediaMetadataRetriever needs a Context in app_process (decode frames with MediaCodec instead).
- **Why:** Proves the engine before product code and settles the IPC/SELinux/FD decisions.
- **Basis:** M0 logs and PNG/MP4/WAV artifacts in `.ignore/m0/out/`; test apps and helper sources in `.ignore/m0/`; 2026-12-23.
- **Assumption / open:** speaker still audible during capture with a RENDER/LOOPBACK mix (`MODIFY_AUDIO_ROUTING`) not tested; needs real hardware. Real WhatsApp, phone calls, KernelSU/APatch module and its SELinux context still need a rooted physical device.
- **Affects:** design doc §12.1, product implementation plan, IPC transport choice (abstract socket), capture pipeline.
- **Status:** active

## 2026-12-23 — logo.png is the master of every launcher icon
- **By:** Owner (requirement and asset); Jax (generator)
- **Decision:** `logo.png` at the repository root is the app logo and the single source for every launcher icon. `tools/generate_launcher_icons.py` derives from it: legacy `ic_launcher.png` and round `ic_launcher_round.png` in `mipmap-mdpi`..`mipmap-xxxhdpi`, adaptive `ic_launcher_foreground.png` (432 px, glass cropped at 212 px inside the 66 dp safe-zone circle), `mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml`, `values/colors.xml` (`ic_launcher_background` #FF000000), and a byte copy at `app/src/main/res/drawable-nodpi/logo.png` for in-app use. The master is 1024x1024 RGBA, corners opaque black, glass bounding box (102,101)-(922,922). Any future icon must be regenerated from `logo.png`, not drawn separately.
- **Why:** Owner wants every ic_launcher to be a derivative of logo.png.
- **Basis:** Owner message 2026-12-23 with logo.png; generated files under `app/src/main/res/`; generator output 2026-12-23.
- **Affects:** app resources, launcher/adaptive icons, in-app logo.
- **Status:** active

## 2026-12-23 — Development authorized: scaffold, PiBOH docs split, version.txt, workflows, GitHub repo
- **By:** Owner (request and authorization); Jax (implementation)
- **Decision:** Owner authorized development. The repository gets the full scaffold: Kotlin + Jetpack Compose app (`app/`), Java helper (`helper/`), KernelSU/APatch module (`module/`), one-click installers (`install/`), Unlicense. Documentation follows the PiBOH split: `README.md` for users (centred logo, badges, features, install, usage, limits), `README.dev.md` for developers (architecture, build, protocol, workflows); `CHANGELOG.md` for users (release body source), `CHANGELOG.dev.md` for the engineering log. All versions come from `version.txt` in the root (line 1 version name, line 2 versionCode, line 3 channel; `#` comments ignored) and are consumed by Gradle, helper/module build scripts and workflows; never hard-coded. `.github/workflows/auto-release.yml` (v-prefixed commit on main or dispatch; tests, module build, signed release with debug fallback, aapt2/apksigner verification, changelog extraction, release assets) and `.github/workflows/nightly-apk.yml` (3-hour schedule/dispatch/non-doc push; publishes `apk-nightly` branch with APK, module zip and `nightly.json`, no release) are created and test-run on GitHub, fixing failures. The public GitHub repo `PiBOH/why1time` is created. The rule is documented in AGENTS.md §11.8.
- **Why:** Owner asked to start developing, to write a user README inspired by other PiBOH repos, dev docs in `.dev.md` for both README and CHANGELOG, auto-release and nightly APK workflows like axolotl-music and the other PiBOH repos, and a centralized `version.txt` like them.
- **Basis:** Owner messages 2026-12-23; PiBOH/axolotl-music (`axolotl-music-apk` nightly-apk.yml, build-apk.yml, auto-release.yml, AGENTS.md README section), PiBOH/Arena-AI (README layout, auto-release.yml, version.txt, AGENTS.md changelog policy), PiBOH/chessbot (auto-release.yml, version.txt) read 2026-12-23.
- **Affects:** `AGENTS.md` §11.8, `version.txt`, `README.md`, `README.dev.md`, `CHANGELOG.md`, `CHANGELOG.dev.md`, `app/`, `helper/`, `module/`, `install/`, `tools/`, `.github/workflows/`, GitHub repo `PiBOH/why1time`.
- **Status:** active

## 2026-12-23 — Root necessary for the full app; daily phone bootloader stays locked
- **By:** Owner (question and constraint); Jax (answer, design update)
- **Decision:** Root stays required for the full Why1Time scope. On Android 14 an ordinary app (and Shizuku, shell UID 2000) cannot capture `FLAG_SECURE` windows or call/VoIP audio, and cannot monitor the Recents long-press (`MONITOR_INPUT`). A no-root build would only be a normal screen recorder (MediaProjection for non-secure content, media audio only when the app allows capture, microphone, bubble/tile trigger) and is out of scope. Root via KernelSU/APatch needs an unlocked bootloader (patched boot image; no custom ROM or custom bootloader), which wipes data and breaks Play Integrity/banking; the Owner does not want that on the daily phone. Route C (module + helper UID 1000 + normal app) stays; development, real tests and full use need a second device with an unlockable bootloader. The daily phone stays untouched.
- **Why:** Owner asked whether root is really necessary and said they do not want to use custom bootloader; then asked to update the design.
- **Basis:** Owner messages 2026-12-23; design doc §4, §5, §5.1; 2026-12-21 Shizuku/AOSP analysis entries; 2026-12-23 M0 results.
- **Affects:** design doc, device requirement, scope (no rootless variant), installer target (rooted devices).
- **Status:** active

## 2026-12-23 — No AI attribution in commits or contributors; installer echo and pause
- **By:** Owner (rule and bug report); Jax (implementation)
- **Decision:** No AI agent or AI tool appears as contributor, co-author, author or committer of a repository. Commits never carry `Co-Authored-By:` for AI tools, `Generated with` / `Generated by` lines or AI names; documented as an override in AGENTS.md §11.2 and §11.9. The two initial commits (with a Codebuff footer) were rewritten to remove it, force-pushed, and the `v0.1.0` tag and release moved to the rewritten commits. Installer/uninstaller `.cmd` and `.sh` scripts print a banner, file/adb/device/root (`su`) checks, numbered steps and success/failure boxes; Windows `.cmd` always pauses before closing (also on errors); `.gitattributes` enforces CRLF for `.cmd` and LF for `.sh`.
- **Why:** Owner reported the Windows installer window opened and closed with no output, and demanded no AI agent in contributors, commits without Co-Authored-By/Generated by, documentation in AGENTS.md and the repo fixed.
- **Basis:** Owner messages 2026-12-23; `git log --all` showed the Codebuff footer on both commits; `install/*` review; `gh api repos/PiBOH/why1time/contributors` showed only PiBOH.
- **Affects:** AGENTS.md §11.2/§11.9, `install/install-why1time.{cmd,sh}`, `install/uninstall-why1time.{cmd,sh}`, `.gitattributes`, git history on `main`, tag/release `v0.1.0`, `CHANGELOG.md`, `CHANGELOG.dev.md`, `README.dev.md`.
- **Status:** active

## 2026-12-27 — Audio capture must work with the media volume at 0
- **By:** Owner (requirement); Jax (mechanism and verification)
- **Decision:** Audio capture works while the stream volume is 0 and never changes the volume. System/call/VoIP audio is captured through a dynamic `AudioPolicy` with one `AudioMix` (`ROUTE_FLAG_LOOP_BACK_RENDER` = 3, usages 0–14 and 16 including `VOICE_COMMUNICATION`, 48 kHz stereo PCM) recorded from `AudioPolicy.createAudioRecordSink` on `REMOTE_SUBMIX`; the mix copies at full scale and bypasses stream volume. Fallbacks: policy without usages 2/3, then legacy `REMOTE_SUBMIX` `fixedVolume`, then plain `REMOTE_SUBMIX`. Legacy `fixedVolume` is not the primary path because AOSP `AudioService` reports `isFixedVolumeDevice` false while the legacy submix recording monitor is active and the forced-volume apply races that event (verified flaky on the emulator). The default audio source is `auto`: policy sink + `VOICE_CALL` + `MIC`, chosen per 10 ms chunk (system, plus mic during calls; call only while `IAudioService.getMode()` is 2/3 via reflection; mic; silence). `VOICE_CALL` is gated on an active call because the emulator leaks a loud phantom signal (rms ~16931) outside calls.
- **Why:** Owner said the only thing that matters is that the volume stays at 0; the old fixedVolume path returned silence at volume 0.
- **Basis:** Owner messages 2026-12-27; AOSP Android 14 `AudioService`/`RecordingActivityMonitor` analysis; emulator tests as UID 1000 with media volume 0 (explicit `system` + VoIP 880 Hz: clean tone peak ~11520 rms ~8095; `auto` + media 440 Hz: clean 440 peak ~11540 rms ~8098; `auto` + VoIP 880 Hz: clean 880; `auto` no tone: mic fallback; volume stayed 0).
- **Affects:** `helper/.../AudioInput.java`, `AacEncoder.java`, `VideoSession.java`, `Main.java`, `app/.../Protocol.kt`, `MainActivity.kt`, strings, `ProtocolTest.kt`, `README.md`, `README.dev.md`, `CHANGELOG*.md`, `dist/Why1Time-module-v0.1.1.zip`.
- **Status:** active (emulator verified; rooted physical phone still open)

## 2026-12-27 — Keystores generated; release and debug APKs signed; installer auto-permissions and error+solution
- **By:** Owner (request); Jax (implementation and phone/emulator tests)
- **Decision:** Release and debug keystores exist as files in gitignored `keys/` (`release.keystore` alias `upload`, RSA 4096; `debug.keystore` alias `androiddebugkey`, password `android`) and as `.base64` copies for GitHub secrets (`KEYSTORE_BASE64`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`, `DEBUG_KEYSTORE_BASE64`). Debug builds read `DEBUG_KEYSTORE_PATH` (plus optional `DEBUG_STORE_PASSWORD`/`DEBUG_KEY_ALIAS`/`DEBUG_KEY_PASSWORD`); both workflows decode `DEBUG_KEYSTORE_BASE64` to `$RUNNER_TEMP/debug.keystore`. Installers print `[ERROR]` + `[SOLUTION]` on every failure (`.cmd` always pauses), auto-remove an older differently-signed app and reinstall, grant accessibility (appended to existing services, `accessibility_enabled 1`), `ACCESS_RESTRICTED_SETTINGS allow`, `RUN_ANY_IN_BACKGROUND allow` and deviceidle whitelist, then check root; missing root leaves the app installed and fails with error+solution. The `SYSTEM_ALERT_WINDOW` step is removed: the app declares no permissions and uses `TYPE_ACCESSIBILITY_OVERLAY`; the vendor ROM on the Owner's Android 14 phone silently ignores `appops set ... SYSTEM_ALERT_WINDOW allow` for an unrequested op. Version bumped to `0.1.1` / versionCode `2`.
- **Why:** Owner could not install the app, wanted signed APKs with both keystores in keystore and base64 form, wanted the installer to grant permissions automatically and to show an error plus a solution on failure, and a test on the phone.
- **Basis:** Owner message 2026-12-27; phone tests 2026-12-27 (`.cmd` and `.sh` installed release 0.1.1 over debug-signed 0.1.0, accessibility bound in `dumpsys accessibility`, appops and deviceidle whitelist present, app launched to `topResumedActivity`, root step printed `[ERROR]` + `[SOLUTION]` with exit 1, missing-APK path printed `[ERROR]` + `[SOLUTION]`, media volume stayed 0); `keys/` files and SHA-256 fingerprints recorded in `keys/credentials.txt`.
- **Affects:** `keys/*`, `.gitignore`, `app/build.gradle.kts`, `.github/workflows/auto-release.yml`, `.github/workflows/nightly-apk.yml`, `install/*`, `README.md`, `README.dev.md`, `CHANGELOG*.md`, `version.txt`.
- **Status:** active

## 2026-12-28 — MEMORY.md records how and why things are built
- **By:** Owner (rule); Jax (implementation)
- **Decision:** Technical entries in MEMORY.md record the build mechanics and the reason for each non-obvious choice (how something is built and why it is built that way), not only the Owner's decisions. The Magisk entry below follows this rule.
- **Why:** Owner asked that MEMORY.md also say how a thing is built and why, not only record the Owner's requests.
- **Basis:** Owner message 2026-12-28.
- **Affects:** MEMORY.md.
- **Status:** active

## 2026-12-28 — Magisk support built; service.sh su form, module install path, root check
- **By:** Owner (decision to allow Magisk); Jax (implementation, source check, offline verification)
- **Owner decision:** Why1Time supports Magisk in addition to KernelSU and APatch. The Owner prefers Magisk as root (less risky, leaves root intact, easier to revert).
- **How built — boot launch (`module/service.sh`):** the helper starts with `su 1000 -c "CLASSPATH='$JAR' exec /system/bin/app_process /system/bin com.piboh.why1time.helper.Main serve >> '$LOG' 2>&1" &`. The old `su 1000 sh -c ...` is gone. `/system/bin/app_process` is a full path so the launch does not depend on the module shell PATH.
- **Why this su form:** MagiskSU (`native/src/core/su/su.cpp`) accepts a positional user (name or UID) and passes `-c CMD` to `/system/bin/sh`; KernelSU (`userspace/ksud/src/su.rs`) and APatch (`apd/src/apd.rs`) accept `su <uid> -c <cmd>` too. On Magisk, `su 1000 sh -c ...` runs `/system/bin/sh sh -c ...`, so the shell tries to open a script file named `sh` and the helper never starts. MagiskSU always allows UID-0 callers, so `service.sh` (root at boot) needs no Superuser grant; `adb shell` (UID 2000) needs Shell granted in Magisk 31.1+ (Superuser tab, +) or the root prompt / Superuser access "Apps and ADB" in older Magisk.
- **How built — root check (`install-why1time.cmd|.sh`):** step 3 still checks `command -v su` first (keeps the "No root" error naming Magisk/KernelSU/APatch and the unlocked bootloader), then runs `su -c 'echo ROOT_OK'`. Missing `ROOT_OK` is a separate error: `[ERROR] Root access was denied: su was found on the phone, but it did not run as root.` with `[SOLUTION]` giving the Shell grant steps for Magisk 31.1+, older Magisk, KernelSU/APatch.
- **Why separate root check:** an installed `su` does not mean root is granted; Magisk 31.1+ denies `adb shell` silently until Shell is granted, so the old check passed step 3 and failed later in step 4 with a generic module error.
- **How built — module install (`install-why1time.cmd|.sh`):** the `su -c` install script picks `magisk` from PATH or `/data/adb/magisk/magisk`, detects Magisk when `$M -c` output contains `MAGISK` (format `<ver>:MAGISK:R (<code>)`), removes `/data/adb/modules/why1time` and `/data/adb/modules_update/why1time`, then runs `magisk --install-module /data/local/tmp/why1time-module.zip`. Without Magisk (KernelSU/APatch) it unpacks directly to `/data/adb/modules/why1time` with 0755 dirs and 0644 `module.prop`/jar as before. The verification step accepts the module in `modules/why1time` or `modules_update/why1time`. Uninstallers delete both directories.
- **Why this install path:** `magisk --install-module` is Magisk's own installer (`scripts/util_functions.sh::install_module`): in boot mode it extracts the zip to `/data/adb/modules_update/why1time`, sets `system_file` SELinux context and permissions, writes `/data/adb/modules/why1time/update` and merges on reboot. A hand unzip into `modules/` would skip that context and merge handling. The zip needs only `module.prop`, `service.sh` and `helper/` (no `customize.sh`; Magisk accepts it and calls `set_default_perm`). Verification must check `modules_update` too because the staged module is not in `modules/` until reboot. Magisk is detected by `magisk -c` + `MAGISK` rather than "a binary named magisk exists" so a non-Magisk shim on another root manager cannot send the installer down the Magisk path.
- **How built — quoting across hosts:** the remote `su -c '...'` script avoids inner single quotes and, in the `.sh` installer, escapes every remote `$` (`\$M`, `\$F`, `\$(...)`) inside the double-quoted `adb shell` argument so the local shell does not expand them; `.cmd` needs no `$` escape (cmd does not expand `$`). `.cmd` stays CRLF.
- **Why quoting is built that way:** the same command string must survive bash (`.sh`), Windows cmd `call` (`.cmd`) and two shell levels (adb shell, then `su -c`). Keeping the inner script free of quotes and escaping `$` in `.sh` avoids local expansion. `bash -n` caught a missing closing quote on the install line and local expansion of `$M`/`$F` during verification; both were fixed before shipping.
- **Docs/version:** README, README.dev, design doc, installer text, `CHANGELOG.md` 0.1.2 and `CHANGELOG.dev.md` name Magisk/KernelSU/APatch; `version.txt` → `0.1.2` / versionCode `3` / `nightly`.
- **Verification (2026-12-28, local + simulated):** `sh -n module/service.sh`; `bash -n install/install-why1time.sh install/uninstall-why1time.sh`; both `.cmd` CRLF (317 / 174 lines); `bash tools/build_module.sh` → `dist/Why1Time-module-v0.1.2.zip` (25,381 bytes; module.prop v0.1.2 code 3; service.sh 0755; jar 0644); fake `su` captured args `1000`, `-c`, helper command and the embedded command passes `sh -n`; fake-adb installer: success path exit 0, denied path exit 1 with `[ERROR] Root access was denied` + `[SOLUTION] Allow root for Shell`, missing-su path exit 1 with `[ERROR] No root` + `[SOLUTION] Why1Time needs Magisk, KernelSU or APatch`; embedded remote scripts pass `sh -n`; `./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon` BUILD SUCCESSFUL.
- **Basis:** Owner messages 2026-12-28; Magisk master `native/src/core/su/su.cpp`, `scripts/util_functions.sh`, `native/src/core/su/daemon.rs` policy, Magisk v31.1 release notes (no root prompts; Superuser tab +), KernelSU `userspace/ksud/src/su.rs`, APatch `apd/src/apd.rs`, Magisk `magisk.cpp` `-c` output, checked 2026-12-28.
- **Affects:** `module/service.sh`, `install/install-why1time.{sh,cmd}`, `install/uninstall-why1time.{sh,cmd}`, `tools/build_module.sh`, `README.md`, `README.dev.md`, design doc, `CHANGELOG.md`, `CHANGELOG.dev.md`, `version.txt`.
- **Status:** superseded by 2026-12-28 — Magisk only; KernelSU and APatch removed

## 2026-12-28 — Magisk only; KernelSU and APatch removed
- **By:** Owner (decision); Jax (implementation and offline verification)
- **Owner decision:** Magisk is the only supported root manager. KernelSU and APatch are removed from module, installers, uninstallers, docs and build comments: undoing their changes is too complicated; Magisk is systemless and easier to revert.
- **How built — module (`module/service.sh`):** kept `su 1000 -c "CLASSPATH='$JAR' exec /system/bin/app_process /system/bin com.piboh.why1time.helper.Main serve >> '$LOG' 2>&1" &`; the comment now says MagiskSU accepts `su <uid> -c <command>`.
- **How built — installer step 3 (`install-why1time.cmd|.sh`):** first `adb shell magisk -c`; output must contain `MAGISK` (`31.1:MAGISK:R (31100)`). Missing Magisk keeps the app and permissions installed and exits 1 with `[ERROR] Magisk was not found on the phone.` and `[SOLUTION] Why1Time needs Magisk on a phone with an UNLOCKED bootloader ... Install Magisk by patching the boot image with the Magisk app. If another root method is installed, restore the stock boot image first, then install Magisk.` Then `su -c 'echo ROOT_OK'`; denied root gives `[ERROR] Root access was denied: Magisk is installed, but su did not run as root.` and `[SOLUTION] Allow root for the ADB shell in Magisk: Magisk 31.1 or newer: open Magisk, Superuser tab, tap + and enable Shell ... Older Magisk: approve the root prompt, or set Superuser access to Apps and ADB.`
- **How built — installer step 4:** the `su -c` script finds `magisk` with `command -v magisk 2>/dev/null` (fallback `/data/adb/magisk/magisk`), removes `/data/adb/modules/why1time` and `/data/adb/modules_update/why1time`, then runs `$M --install-module /data/local/tmp/why1time-module.zip`. The direct-unzip fallback and the root-manager detection branch are deleted. Verification accepts the module in `modules/` or `modules_update/`; uninstallers remove both directories; all error/solution text, README, README.dev, the design doc and `tools/build_module.sh` name Magisk only (historical changelog entries and this log keep the old names).
- **Why built this way:** with one supported root manager an untested direct-unzip fallback or root-manager detection branch would only hide failures, so both are removed. `magisk --install-module` is Magisk's own installer (`scripts/util_functions.sh::install_module`): in boot mode it extracts to `/data/adb/modules_update/why1time`, sets `system_file` context and permissions, writes `/data/adb/modules/why1time/update` and merges on reboot. Checking `magisk -c` before `su` separates "no Magisk" from "Magisk present, Shell not granted", so each failure gets its own solution; `magisk -c` works from a normal adb shell. The `/data/adb/magisk/magisk` fallback covers a root shell whose PATH lacks the magisk shim. Quoting is unchanged: the remote script has no single quotes; `.sh` escapes remote `$` (`\$M`, `\$F`, `\$(...)`) inside the double-quoted `adb shell` argument; `.cmd` needs no `$` escape and stays CRLF.
- **Verification (2026-12-28, local + simulated):** `sh -n module/service.sh`; `bash -n install/install-why1time.sh install/uninstall-why1time.sh`; `.cmd` CRLF (320 / 174 lines); active files (scripts, module, tools, README, README.dev) contain no KernelSU/APatch mention; `bash tools/build_module.sh` → `dist/Why1Time-module-v0.1.2.zip` (25,373 bytes; module.prop v0.1.2 code 3; service.sh 0755 with `su 1000 -c`; jar 0644); fake `su` captured `1000`, `-c`, helper command and the embedded command passes `sh -n`; fake-adb installer: ok exit 0 (`Magisk  : 31.1:MAGISK:R (31100)`, root allowed, module installed, Why1Time installed; install script uses `--install-module` and contains no `unzip`), denied exit 1 with the Magisk Shell solution, no-Magisk exit 1 with the Magisk boot-image solution and never reaches step 4; embedded remote scripts pass `sh -n`; `./gradlew :app:testDebugUnitTest :app:assembleDebug --no-daemon` succeeded on the same version code.
- **Basis:** Owner message 2026-12-28 (Magisk only; revert of KernelSU/APatch too complicated); Magisk `native/src/core/su/su.cpp`, `scripts/util_functions.sh`, `native/src/core/magisk.cpp`; previous 2026-12-28 entry sources.
- **Affects:** `module/service.sh`, `install/install-why1time.{sh,cmd}`, `install/uninstall-why1time.{sh,cmd}`, `tools/build_module.sh`, `README.md`, `README.dev.md`, design doc, `CHANGELOG.md`, `CHANGELOG.dev.md`, `MEMORY.md`.
- **Status:** active; not verified on a rooted phone or emulator with Magisk: real `service.sh` under MagiskSU, `magisk --install-module`, Shell grant, helper SELinux context and the `.cmd` installer on a rooted phone remain open.

## 2026-12-28 — User manual in 60 languages; README Unlicense and no-liability statement
- **By:** Owner (request); Jax (writing, translation, validation)
- **Decision:** `docs/manual/` holds a plain-language user manual as 60 Markdown files named `Why1Time-Manual.<LANG-REGION>.md` (59 Axolotl Music `values-*` tags plus `EN-uk`, e.g. `IT-it`, `EN-us`, `EN-uk`); `docs/manual/README.md` is the index with the MultiMDReader note. Every file keeps the same 10 `##` sections (Quick start, how the app works, how the root process works, Functions with 4 `###`: capture, audio sources, opening the panel, panel and app; Advantages; Disadvantages and limits; Risks; Reversibility; If something fails; Next step), 4 `###` headings and 5 tables, in short i-have-adhd style. The README License section states explicitly that the repo is under the Unlicense, that the owner assumes no responsibility of any kind and is not liable for the use of the app or for legal, privacy or other issues.
- **How built:** Italian and English were written first as the reference; the other 58 files were translated from that same structure. Every file keeps the literal strings `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`, `Pictures/Why1Time`, `Movies/Why1Time`, `Music/Why1Time`, `/data/adb/modules/why1time/helper.log`, `su 1000 -c`, `install-why1time.cmd|.sh`, `uninstall-why1time.cmd|.sh`, `FLAG_SECURE`, the Magisk Shell grant steps, the DRM limit and the open real-phone checks. README gained a Manual section and the rotation limit; README.dev version snippet fixed to 0.1.2/3 and `docs/manual/` added to layout and docs policy; both changelogs updated.
- **Why:** Owner asked for a manual that opens in MultiMDReader, covers every function, the root process, advantages, disadvantages, risks and reversibility, translated into every Axolotl Music language with region suffixes, in simple markdown, plus the explicit Unlicense/no-liability statement in the README.
- **Basis:** Owner message 2026-12-28; `PiBOH/axolotl-music` `axolotl-music-de` branch `shared/src/commonMain/composeResources/values-*` directory listing (59 tags); `piboh.github.io/multimdreader` behaviour (desktop `.md` file association; web demo drag and drop); validation run 2026-12-28.
- **Affects:** `docs/manual/*` (60 manuals + index), `README.md`, `README.dev.md`, `CHANGELOG.md`, `CHANGELOG.dev.md`, `MEMORY.md`.
- **Status:** active; MultiMDReader web demo cannot load a remote `.md` from a URL, so the file opens on double click in the desktop app (or by drag and drop in the web demo), as `docs/manual/README.md` states.
