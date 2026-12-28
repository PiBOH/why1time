# Why1Time — User manual (Hinglish)

Magisk ke saath Android 12+ phone par protected screen aur audio ki recording.

## Quick start

1. Releases se `Why1Time-installer-v*.zip` download karo aur PC par extract karo.
2. Phone me Developer options aur USB debugging on karo, phir phone ko PC se connect karo.
3. Magisk 31.1 ya naya: Magisk kholo, Superuser tab, + dabao aur Shell on karo. Purana Magisk: root request approve karo.
4. `install-why1time.cmd` (Windows) ya `install-why1time.sh` (Linux/macOS) chalao.
5. Restart ke baad Why1Time kholo aur check karo ki helper connected hai.

## App kaise kaam karti hai

| Part | Kya karta hai | Permission |
|---|---|---|
| Why1Time app | Panel, settings, files save karta hai | Normal app, root nahi |
| Helper | Screen aur audio record karta hai | System user (UID 1000) |
| Magisk module | Boot par helper start karta hai | Kuch second ke liye root |

Flow:

1. Helper kisi gesture ya app ke command ka wait karta hai.
2. App glass panel kholta hai.
3. Screenshot, Video ya Audio chuno.
4. Helper secure virtual display banata hai aur/ya audio record karta hai.
5. App file ko MediaStore me save karta hai.

Stop, screen off ya app band: helper recording rok deta hai aur sab release kar deta hai. App me internet, ads nahi hain aur ye kabhi `su` nahi bulata. Ye helper se local socket par baat karta hai, aur helper sirf installed app ko accept karta hai.

## Root kaise kaam karta hai

1. Aap bootloader unlock karte ho: isse phone ka saara data delete ho jata hai.
2. boot image patch karke Magisk install karte ho.
3. Why1Time module install karte ho (installer ya Magisk app se).
4. Har boot par `service.sh` root banke chalta hai, helper ko `su 1000 -c ...` se start karta hai aur band ho jata hai.
5. Helper check karta hai ki wo UID 1000 hai aur kisi bhi dusre UID ko mana karta hai.

Koi root process chalu nahi rehta. Magisk systemless hai: system partition nahi badalta aur SELinux policy ko haath nahi lagta.

## Functions

### Recording

| Function | Kya karta hai | File |
|---|---|---|
| Screenshot | Full resolution PNG, `FLAG_SECURE` windows bhi | `Pictures/Why1Time` |
| Video | 30 fps H.264 MP4, quality Native/75 %/50 %, audio ho to uske saath | `Movies/Why1Time` |
| Audio | M4A (AAC), sirf awaaz | `Music/Why1Time` |

### Audio sources

| Source | Kya record karta hai |
|---|---|
| Automatic (default) | System, calls/VoIP aur mic me se khud chunta hai |
| System (media) | Videos, voice messages, music |
| Calls aur VoIP | Phone calls aur WhatsApp/VoIP |
| Microphone | Phone ka mic |

System aur call audio media volume 0 par bhi record hota hai; volume nahi badalta.

### Panel kaise kholen

| Tarika | Use |
|---|---|
| Recents par long press | Square button 0.4 s hold karo. Short tap Recents kholta hai. Sirf 3-button navigation. |
| Floating bubble | Settings me on karo aur tap karo. Jahan chaho drag karo. Gesture navigation ke liye. |
| Quick Settings tile | Why1Time tile add karo. Panel kholta hai, ya service off ho to app. |
| Show overlay | App me button. Accessibility service on honi chahiye. |

### Panel aur app

| Item | Kya karta hai |
|---|---|
| Glass panel | Screenshot, Video, Audio, Stop all, Close; recording me status dikhta hai |
| App — status | Helper connected aur version, accessibility on/off, Accessibility aur Show overlay buttons |
| Quick capture | Wahi Screenshot, Video aur Audio buttons |
| Settings | Audio source, video quality, floating bubble |
| Recent captures aur Info | Recent files ki list; app/helper version, Unlicense license, koi tracking nahi |

Files ka naam `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a` hota hai. Helper log `/data/adb/modules/why1time/helper.log` me hai (logcat: `Why1Time`).

## Fayde

- `FLAG_SECURE` windows record karta hai, jaise WhatsApp view-once photos aur videos.
- Volume 0 par bhi system aur call/VoIP audio record karta hai.
- Internet permission nahi, ads nahi, telemetry nahi.
- App me root nahi; root sirf boot par helper start karne ke liye.
- Magisk hatana aasan: system partition me koi change nahi.

## Nuksan aur limits

- Android 12+, unlocked bootloader aur Magisk chahiye.
- Bootloader unlock karne se data delete hota hai aur Play Integrity tut sakta hai (banks, payments).
- DRM content (Netflix aur similar) kaala rehta hai.
- Still screen = ek video frame; recording ke dauraan rotation support nahi hai.
- Asli Magisk phone par kuch checks baaki hain: module boot, WhatsApp view-once, asli calls, VoIP audio, call ke dauraan speaker.

## Risks

- root se phone par poora control milta hai: kharab module ya app sab padh aur badal sakta hai.
- Unlocked bootloader = kho jaane ya udhar dene par kam safe phone.
- ADB ko Shell dena USB debugging wale kisi bhi PC ko root deta hai.
- Recordings encrypt nahi hain aur sensitive data rakh sakti hain.
- Unlocked bootloader se banking apps aur OTA updates kaam karne se mana kar sakte hain.

## Undo

1. Phone connected rakho aur `uninstall-why1time.cmd` (Windows) ya `uninstall-why1time.sh` (Linux/macOS) chalao.
2. Ya: Magisk me Why1Time module hatao, Accessibility me "Why1Time overlay" off karo aur app uninstall karo.
3. Phone restart karo: helper ruk jata hai aur module chala jata hai.
4. Magisk hatane ke liye: original boot image wapas lao (Magisk backup ya firmware) aur restart karo.
5. Bootloader unlocked hi rehta hai; dobara lock karne par data phir delete hota hai.

Recorded files `Pictures/Why1Time`, `Movies/Why1Time` aur `Music/Why1Time` me rehti hain. Module sirf `/data/adb/modules/why1time` me rehta hai (aur restart se pehle `modules_update` me).

## Agar kuch fail ho

- `Magisk was not found` → unlocked bootloader wale phone par Magisk install karo.
- `Root access was denied` → Magisk me Shell allow karo (Superuser, +).
- `Helper connected nahi` → check karo Why1Time module Magisk me on hai aur restart karo.
- Kaala video ya screenshot → DRM content.
- Install fail → `[ERROR]` aur `[SOLUTION]` padho aur steps follow karo.

## Next step

Why1Time app kholo aur check karo ki upar "Helper connected" likha hai.
