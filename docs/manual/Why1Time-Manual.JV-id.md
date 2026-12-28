# Why1Time — Pandhuan Panganggo

Rekam layar lan audio sing dilindhungi ing Android 12+ nganggo Magisk.

## Miwiti cepet

1. Undhuh `Why1Time-installer-v*.zip` saka Releases lan ekstrak ing PC.
2. Ing ponsel uripake Developer options lan USB debugging, banjur sambungake ponsel menyang PC.
3. Magisk 31.1 utawa anyar: buka Magisk, tab Superuser, pencet + lan uripake Shell. Magisk lawas: setujui panjaluk root.
4. Jalanake `install-why1time.cmd` (Windows) utawa `install-why1time.sh` (Linux/macOS).
5. Sawise restart, buka Why1Time lan priksa helper wis nyambung.

## Cara kerjane aplikasi

| Bagian | Fungsine | Izin |
|---|---|---|
| Aplikasi Why1Time | Panel, setelan, nyimpen file | Aplikasi biasa, tanpa root |
| Helper | Ngrampungake layar lan audio | Panganggo sistem (UID 1000) |
| Modul Magisk | Miwiti helper nalika boot | root sawetara detik |

Alur:

1. Helper ngenteni gerakan utawa prentah saka aplikasi.
2. Aplikasi mbukak panel kaca.
3. Pilih Screenshot, Video, utawa Audio.
4. Helper nggawe tampilan virtual sing aman lan/utawa ngrekam audio.
5. Aplikasi nyimpen file menyang MediaStore.

Stop, layar mati, utawa aplikasi ditutup: helper mandhegake rekaman lan ngeculake kabeh. Aplikasi tanpa internet, tanpa iklan, lan ora tau nelpon `su`. Dheweke ngobrol karo helper liwat socket lokal, lan helper mung nampa aplikasi sing wis diinstal.

## Cara kerjane root

1. Sampeyan mbukak kunci bootloader: iki mbusak kabeh data ponsel.
2. Sampeyan masang Magisk kanthi nambal boot image.
3. Sampeyan masang modul Why1Time (liwat installer utawa aplikasi Magisk).
4. Saben boot, `service.sh` mlaku minangka root, miwiti helper nganggo `su 1000 -c ...`, banjur rampung.
5. Helper mriksa yen dheweke UID 1000 lan nolak UID liya.

Ora ana proses root sing tetep aktif. Magisk iku systemless: partisi sistem ora owah lan kabijakan SELinux ora didemek.

## Fungsi

### Rekaman

| Fungsi | Fungsine | File |
|---|---|---|
| Screenshot | PNG resolusi lengkap, uga jendela `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 30 fps, kualitas Native/75 %/50 %, karo audio yen ana | `Movies/Why1Time` |
| Audio | M4A (AAC), swara wae | `Music/Why1Time` |

### Sumber audio

| Sumber | Sing direkam |
|---|---|
| Otomatis (standar) | Milih dhewe antarane sistem, telpon/VoIP, lan mikropon |
| Sistem (media) | Video, pesen swara, musik |
| Telpon lan VoIP | Telpon lan WhatsApp/VoIP |
| Mikropon | Mikropon ponsel |

Audio sistem lan telpon tetep direkam sanajan volume media 0; volume ora owah.

### Cara mbukak panel

| Cara | Panggunaan |
|---|---|
| Pencet suwe Recents | Tahan tombol kothak 0,4 dtk. Tutul cendhak mbukak Recents. Mung navigasi 3 tombol. |
| Gelembung ngambang | Uripake ing setelan banjur tutul. Seret menyang ngendi wae. Kanggo navigasi gerakan. |
| Ubin Quick Settings | Tambah ubin Why1Time. Mbukak panel, utawa aplikasi yen layanan mati. |
| Tampilake overlay | Tombol ing aplikasi. Layanan Accessibility kudu aktif. |

### Panel lan aplikasi

| Unsur | Fungsine |
|---|---|
| Panel kaca | Screenshot, Video, Audio, Mandhegake kabeh, Tutup; status katon nalika ngrekam |
| Aplikasi — status | Helper nyambung lan versi, Accessibility on/off, tombol Accessibility lan Tampilake overlay |
| Rekam cepet | Tombol Screenshot, Video, lan Audio sing padha |
| Setelan | Sumber audio, kualitas video, gelembung ngambang |
| Rekaman anyar lan Info | Dhaptar file anyar; versi aplikasi/helper, lisensi Unlicense, tanpa pelacakan |

Jeneng file `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Log helper ing `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Kaluwihan

- Ngrampungake jendela `FLAG_SECURE`, kayata foto lan video view-once WhatsApp.
- Ngrampungake audio sistem lan telpon/VoIP sanajan volume 0.
- Tanpa izin internet, tanpa iklan, tanpa telemetri.
- Aplikasi tanpa root; root mung nalika boot kanggo miwiti helper.
- Magisk gampang dicopot: ora ana owah-owahan partisi sistem.

## Kekurangan lan watesan

- Butuh Android 12+, bootloader kabukak, lan Magisk.
- Mbukak bootloader mbusak data lan bisa ngrusak Play Integrity (bank, pembayaran).
- Konten DRM (Netflix lan liya-liyane) tetep ireng.
- Layar meneng = siji frame video; rotasi nalika ngrekam ora didhukung.
- Sawetara uji ing ponsel Magisk nyata isih mbukak: boot modul, WhatsApp view-once, telpon nyata, audio VoIP, speaker nalika telpon.

## Resiko

- root menehi kendali lengkap ponsel: modul utawa aplikasi ala bisa maca lan ngganti kabeh.
- Bootloader kabukak = ponsel kurang aman yen ilang utawa disilihakake.
- Menehi Shell menyang ADB menehi root menyang PC apa wae sing diidini USB debugging.
- Rekaman ora dienkripsi lan bisa ngemot data sensitif.
- Bootloader kabukak bisa nggawe aplikasi bank lan OTA nolak mlaku.

## Mbalekake

1. Jalanake `uninstall-why1time.cmd` (Windows) utawa `uninstall-why1time.sh` (Linux/macOS) nalika ponsel nyambung.
2. Utawa: mbusak modul Why1Time ing Magisk, mateni "Why1Time overlay" ing Accessibility, lan copot aplikasi.
3. Restart ponsel: helper mandheg lan modul ilang.
4. Kanggo nyopot Magisk: mulihake boot image asli (cadangan Magisk utawa firmware) banjur restart.
5. Bootloader tetep kabukak; ngunci maneh bakal mbusak data maneh.

File rekaman tetep ing `Pictures/Why1Time`, `Movies/Why1Time`, lan `Music/Why1Time`. Modul mung ana ing `/data/adb/modules/why1time` (lan `modules_update` sadurunge restart).

## Yen ana sing gagal

- `Magisk was not found` → pasang Magisk ing ponsel kanthi bootloader kabukak.
- `Root access was denied` → izinake Shell ing Magisk (Superuser, +).
- `Helper ora nyambung` → priksa modul Why1Time aktif ing Magisk banjur restart.
- Video utawa tangkapan layar ireng → konten DRM.
- Pemasangan gagal → waca `[ERROR]` lan `[SOLUTION]` banjur tindakake langkahe.

## Langkah sabanjure

Buka aplikasi Why1Time lan priksa ing ndhuwur ana tulisan "Helper nyambung".
