# Why1Time — User manual

Capture protected screen and audio on rooted Android 12+ phones with Magisk.

## Quick start

1. Download `Why1Time-installer-v*.zip` from Releases and extract it on your PC.
2. On the phone enable Developer options and USB debugging, then connect it to the PC.
3. On Magisk 31.1 or newer: open Magisk, Superuser tab, tap + and enable Shell. On older Magisk: approve the root prompt.
4. Run `install-why1time.cmd` (Windows) or `install-why1time.sh` (Linux/macOS).
5. After the reboot open Why1Time and check that the helper is connected.

## How the app works

| Part | What it does | Permissions |
|---|---|---|
| Why1Time app | Panel, settings, saves files | Normal app, no root |
| Helper | Captures screen and audio | System user (UID 1000) |
| Magisk module | Starts the helper at boot | Root for a few seconds |

Flow:

1. The helper waits for a gesture or a command from the app.
2. The app opens the glass panel.
3. Pick Screenshot, Video or Audio.
4. The helper creates a secure virtual display and/or records audio.
5. The app saves the file in MediaStore.

Stop, screen off or app closed: the helper stops the capture and releases everything. The app has no internet, no ads and never calls `su`. It talks to the helper on a local socket, and the helper accepts only the installed app.

## How root works

1. You unlock the bootloader: this erases all phone data.
2. You install Magisk by patching the boot image.
3. You install the Why1Time module (from the installer or the Magisk app).
4. At every boot `service.sh` runs as root, starts the helper with `su 1000 -c ...` and exits.
5. The helper checks that it is UID 1000 and refuses any other UID.

No root process stays alive. Magisk is systemless: the system partition is unchanged and the SELinux policy is untouched.

## Functions

### Capture

| Function | What it does | File |
|---|---|---|
| Screenshot | Full-resolution PNG, also of `FLAG_SECURE` windows | `Pictures/Why1Time` |
| Video | H.264 MP4 at 30 fps, Native/75%/50% quality, with audio when available | `Movies/Why1Time` |
| Audio | M4A (AAC), sound only | `Music/Why1Time` |

### Audio sources

| Source | What it captures |
|---|---|
| Automatic (default) | Picks system, calls/VoIP or microphone by itself |
| System (media) | Videos, voice messages, music |
| Calls and VoIP | Phone calls and WhatsApp/VoIP |
| Microphone | The phone microphone |

System and call audio are captured even with media volume at 0; the volume never changes.

### How to open the panel

| Way | How to use it |
|---|---|
| Recents long-press | Hold the square button 0.4 s. A short tap opens Recents. 3-button navigation only. |
| Floating bubble | Turn it on in settings and tap it. Drag it anywhere. For gesture navigation. |
| Quick Settings tile | Add the Why1Time tile. Opens the panel, or the app when the service is off. |
| Show overlay | Button in the app. Needs the accessibility service on. |

### Panel and app

| Item | What it does |
|---|---|
| Glass panel | Screenshot, Video, Audio, Stop all, Close; visible status while recording |
| App — status | Helper connected and version, accessibility on/off, Accessibility and Show overlay buttons |
| Quick capture | The same Screenshot, Video and Audio buttons |
| Settings | Audio source, video quality, floating bubble |
| Recent captures and Info | List of recent files; app/helper version, Unlicense, no tracking |

Files are named `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. The helper log is in `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Advantages

- Captures `FLAG_SECURE` windows, like WhatsApp view-once photos and videos.
- Captures system and call/VoIP audio even at volume 0.
- No internet permission, no ads, no telemetry.
- The app has no root; root is used only at boot to start the helper.
- Magisk is easy to remove: no system partition changes.

## Disadvantages and limits

- Needs Android 12+, an unlocked bootloader and Magisk.
- Unlocking the bootloader erases data and can break Play Integrity (banking, payments).
- DRM content (Netflix and similar) stays black.
- Still screen = one video frame; rotation during capture is not handled.
- More checks on a real Magisk phone are still open: module boot, WhatsApp view-once, real calls, VoIP audio, speaker during a call.

## Risks

- Root gives full control of the phone: a malicious module or app can read and change everything.
- Unlocked bootloader = less secure phone if you lose it or lend it.
- Granting Shell to ADB gives root to any PC authorized for USB debugging.
- Captures are not encrypted and can hold sensitive data.
- An unlocked bootloader can make banking apps and OTA updates refuse to work.

## Reversibility

1. Run `uninstall-why1time.cmd` (Windows) or `uninstall-why1time.sh` (Linux/macOS) with the phone connected.
2. Or: remove the Why1Time module in Magisk, turn off "Why1Time overlay" in Accessibility and uninstall the app.
3. Reboot the phone: the helper stops and the module is gone.
4. To remove Magisk: restore the stock boot image (Magisk backup or firmware) and reboot.
5. The bootloader stays unlocked; re-locking it erases the data again.

Captured files stay in `Pictures/Why1Time`, `Movies/Why1Time` and `Music/Why1Time`. The module lives only in `/data/adb/modules/why1time` (and in `modules_update` before the reboot).

## If something fails

- `Magisk was not found` → install Magisk on a phone with an unlocked bootloader.
- `Root access was denied` → allow Shell in Magisk (Superuser, +).
- `Helper not connected` → check that the Why1Time module is enabled in Magisk and reboot.
- Black video or screenshot → DRM content.
- Install failed → read `[ERROR]` and `[SOLUTION]` and follow the steps.

## Next step

Open the Why1Time app and check that the top shows "Helper connected".
