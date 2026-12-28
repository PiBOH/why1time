# Why1Time — Manwal ng Gumagamit

Mag-record ng protektadong screen at audio sa Android 12+ gamit ang Magisk.

## Mabilisang simula

1. I-download ang `Why1Time-installer-v*.zip` mula sa Releases at i-extract sa PC.
2. Sa telepono, i-on ang Developer options at USB debugging, pagkatapos ikonekta ang telepono sa PC.
3. Magisk 31.1 o mas bago: buksan ang Magisk, tab na Superuser, pindutin ang + at i-on ang Shell. Lumang Magisk: aprubahan ang request ng root.
4. Patakbuhin ang `install-why1time.cmd` (Windows) o `install-why1time.sh` (Linux/macOS).
5. Pagkatapos ng restart, buksan ang Why1Time at tingnan kung konektado ang helper.

## Paano gumagana ang app

| Bahagi | Ginagawa | Pahintulot |
|---|---|---|
| Why1Time app | Panel, settings, nagse-save ng file | Ordinaryong app, walang root |
| Helper | Nagre-record ng screen at audio | System user (UID 1000) |
| Magisk module | Pinapatakbo ang helper sa boot | root nang ilang segundo |

Daloy:

1. Naghihintay ang helper ng gesture o utos mula sa app.
2. Binubuksan ng app ang glass panel.
3. Pumili ng Screenshot, Video o Audio.
4. Gumagawa ang helper ng secure na virtual display at/o nagre-record ng audio.
5. Sini-save ng app ang file sa MediaStore.

Stop, patay ang screen o sarado ang app: itinitigil ng helper ang recording at inilalabas ang lahat. Walang internet ang app, walang ads, at hindi kailanman tumatawag ng `su`. Nakikipag-usap ito sa helper sa lokal na socket, at tinatanggap lang ng helper ang naka-install na app.

## Paano gumagana ang root

1. Binubuksan mo ang bootloader: mabubura nito ang lahat ng data sa telepono.
2. Nag-i-install ka ng Magisk sa pamamagitan ng pag-patch sa boot image.
3. Nag-i-install ka ng Why1Time module (sa installer o sa Magisk app).
4. Sa bawat boot, tumatakbo ang `service.sh` bilang root, pinapatakbo ang helper gamit ang `su 1000 -c ...`, at tapos na.
5. Sinusuri ng helper na UID 1000 ito at tinatanggihan ang ibang UID.

Walang root process na nananatiling bukas. Systemless ang Magisk: hindi nagbabago ang system partition at hindi ginagalaw ang SELinux policy.

## Mga function

### Pag-record

| Function | Ginagawa | File |
|---|---|---|
| Screenshot | PNG sa buong resolution, pati window na `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 sa 30 fps, kalidad Native/75 %/50 %, may audio kung meron | `Movies/Why1Time` |
| Audio | M4A (AAC), tunog lang | `Music/Why1Time` |

### Pinagmulan ng audio

| Pinagmulan | Ano ang nire-record |
|---|---|
| Automatic (default) | Pumipili mismo sa system, tawag/VoIP at mikropono |
| System (media) | Video, voice message, musika |
| Tawag at VoIP | Tawag sa telepono at WhatsApp/VoIP |
| Mikropono | Mikropono ng telepono |

Nire-record ang audio ng system at tawag kahit volume ng media ay 0; hindi nagbabago ang volume.

### Paano buksan ang panel

| Paraan | Gamit |
|---|---|
| Mahabang pindot sa Recents | Pindutin nang 0.4 s ang parisukat na button. Short tap ay Recents. 3-button navigation lang. |
| Lumulutang na bubble | I-on sa settings at tapikin. I-drag kahit saan. Para sa gesture navigation. |
| Quick Settings tile | Idagdag ang Why1Time tile. Binubuksan ang panel, o ang app kung patay ang serbisyo. |
| Ipakita ang overlay | Button sa app. Kailangan naka-on ang Accessibility service. |

### Panel at app

| Elemento | Ginagawa |
|---|---|
| Glass panel | Screenshot, Video, Audio, Itigil lahat, Isara; nakikita ang status habang nagre-record |
| App — status | Helper konektado at version, Accessibility on/off, button na Accessibility at Ipakita ang overlay |
| Mabilisang capture | Pareho ang Screenshot, Video at Audio buttons |
| Settings | Pinagmulan ng audio, kalidad ng video, lumulutang na bubble |
| Recent captures at Info | Listahan ng recent na file; version ng app/helper, lisensyang Unlicense, walang tracking |

Pangalan ng file `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Log ng helper sa `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Bentahe

- Nagre-record ng `FLAG_SECURE` windows, tulad ng view-once na larawan at video sa WhatsApp.
- Nagre-record ng system at tawag/VoIP audio kahit volume 0.
- Walang internet permission, walang ads, walang telemetry.
- Walang root ang app; root lang sa boot para patakbuhin ang helper.
- Madaling tanggalin ang Magisk: walang pagbabago sa system partition.

## Disbentahe at limitasyon

- Kailangan ang Android 12+, bukas na bootloader at Magisk.
- Ang pagbubukas ng bootloader ay nagbubura ng data at puwedeng mabasag ang Play Integrity (bangko, bayad).
- Nananatiling itim ang DRM content (Netflix at iba pa).
- Still screen = isang video frame; hindi suportado ang rotation habang nagre-record.
- Ilang test sa totoong Magisk phone ay bukas pa: module boot, WhatsApp view-once, totoong tawag, VoIP audio, speaker habang may tawag.

## Panganib

- Binibigyan ng root ang buong kontrol sa telepono: puwedeng basahin at baguhin ng masamang module o app ang lahat.
- Bukas na bootloader = hindi gaanong secure ang telepono kapag nawala o ipinahiram.
- Ang pagbibigay ng Shell sa ADB ay nagbibigay ng root sa kahit anong PC na pinapayagan ng USB debugging.
- Hindi naka-encrypt ang recording at puwedeng may sensitibong data.
- Bukas na bootloader ay puwedeng maging dahilan para tumanggi ang banking apps at OTA updates.

## Pag-undo

1. Patakbuhin ang `uninstall-why1time.cmd` (Windows) o `uninstall-why1time.sh` (Linux/macOS) habang konektado ang telepono.
2. O: tanggalin ang Why1Time module sa Magisk, i-off ang "Why1Time overlay" sa Accessibility at i-uninstall ang app.
3. I-restart ang telepono: titigil ang helper at mawawala ang module.
4. Para tanggalin ang Magisk: ibalik ang orihinal na boot image (backup ng Magisk o firmware) at mag-restart.
5. Bukas pa rin ang bootloader; ang pag-lock muli ay magbubura ng data muli.

Nananatili ang mga na-record na file sa `Pictures/Why1Time`, `Movies/Why1Time` at `Music/Why1Time`. Ang module ay nasa `/data/adb/modules/why1time` lang (at `modules_update` bago mag-restart).

## Kung may bigo

- `Magisk was not found` → mag-install ng Magisk sa teleponong bukas ang bootloader.
- `Root access was denied` → payagan ang Shell sa Magisk (Superuser, +).
- `Helper hindi konektado` → tingnan kung bukas ang Why1Time module sa Magisk at mag-restart.
- Itim na video o screenshot → DRM content.
- Nabigo ang install → basahin ang `[ERROR]` at `[SOLUTION]` at sundan ang mga hakbang.

## Susunod na hakbang

Buksan ang Why1Time app at tingnan kung nakasulat sa itaas ang "Helper konektado".
