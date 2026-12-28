# Why1Time — Panduan Pengguna

Rakam skrin dan audio yang dilindungi pada Android 12+ dengan Magisk.

## Mula pantas

1. Muat turun `Why1Time-installer-v*.zip` dari Releases dan ekstrak di PC.
2. Di telefon aktifkan Developer options dan USB debugging, kemudian sambungkan telefon ke PC.
3. Magisk 31.1 atau lebih baharu: buka Magisk, tab Superuser, tekan + dan aktifkan Shell. Magisk lama: benarkan permintaan root.
4. Jalankan `install-why1time.cmd` (Windows) atau `install-why1time.sh` (Linux/macOS).
5. Selepas restart, buka Why1Time dan semak helper bersambung.

## Cara aplikasi berfungsi

| Bahagian | Fungsinya | Kebenaran |
|---|---|---|
| Aplikasi Why1Time | Panel, tetapan, menyimpan fail | Aplikasi biasa, tanpa root |
| Helper | Merakam skrin dan audio | Pengguna sistem (UID 1000) |
| Modul Magisk | Menjalankan helper semasa boot | root beberapa saat |

Aliran:

1. Helper menunggu gerak isyarat atau arahan daripada aplikasi.
2. Aplikasi membuka panel kaca.
3. Pilih Screenshot, Video atau Audio.
4. Helper mencipta paparan maya yang selamat dan/atau merakam audio.
5. Aplikasi menyimpan fail ke MediaStore.

Stop, skrin mati atau aplikasi ditutup: helper menghentikan rakaman dan melepaskan semuanya. Aplikasi tiada internet, tiada iklan dan tidak pernah memanggil `su`. Ia bercakap dengan helper melalui socket setempat, dan helper hanya menerima aplikasi yang dipasang.

## Cara root berfungsi

1. Anda membuka kunci bootloader: ini memadam semua data telefon.
2. Anda memasang Magisk dengan menampal boot image.
3. Anda memasang modul Why1Time (melalui pemasang atau aplikasi Magisk).
4. Setiap boot, `service.sh` berjalan sebagai root, memulakan helper dengan `su 1000 -c ...`, kemudian selesai.
5. Helper menyemak bahawa ia UID 1000 dan menolak mana-mana UID lain.

Tiada proses root kekal aktif. Magisk bersifat systemless: partition sistem tidak berubah dan dasar SELinux tidak disentuh.

## Fungsi

### Rakaman

| Fungsi | Fungsinya | Fail |
|---|---|---|
| Screenshot | PNG resolusi penuh, juga tetingkap `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 30 fps, kualiti Native/75 %/50 %, dengan audio jika ada | `Movies/Why1Time` |
| Audio | M4A (AAC), bunyi sahaja | `Music/Why1Time` |

### Sumber audio

| Sumber | Apa yang dirakam |
|---|---|
| Automatik (lalai) | Memilih sendiri antara sistem, panggilan/VoIP dan mikrofon |
| Sistem (media) | Video, mesej suara, muzik |
| Panggilan dan VoIP | Panggilan telefon dan WhatsApp/VoIP |
| Mikrofon | Mik telefon |

Audio sistem dan panggilan tetap dirakam walaupun kelantangan media 0; kelantangan tidak berubah.

### Cara membuka panel

| Cara | Penggunaan |
|---|---|
| Tekan lama Recents | Tahan butang segi empat 0,4 s. Ketik pendek membuka Recents. Navigasi 3 butang sahaja. |
| Buih terapung | Aktifkan di tetapan dan ketik. Seret ke mana sahaja. Untuk navigasi gerak isyarat. |
| Jubin Quick Settings | Tambah jubin Why1Time. Membuka panel, atau aplikasi jika perkhidmatan mati. |
| Tunjukkan overlay | Butang dalam aplikasi. Perkhidmatan Accessibility mesti aktif. |

### Panel dan aplikasi

| Elemen | Fungsinya |
|---|---|
| Panel kaca | Screenshot, Video, Audio, Hentikan semua, Tutup; status kelihatan semasa merakam |
| Aplikasi — status | Helper bersambung dan versi, Accessibility on/off, butang Accessibility dan Tunjukkan overlay |
| Rakam pantas | Butang Screenshot, Video dan Audio yang sama |
| Tetapan | Sumber audio, kualiti video, buih terapung |
| Rakaman terkini dan Info | Senarai fail terkini; versi aplikasi/helper, lesen Unlicense, tanpa penjejakan |

Nama fail `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Log helper di `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Kelebihan

- Merakam tetingkap `FLAG_SECURE`, seperti foto dan video view-once WhatsApp.
- Merakam audio sistem dan panggilan/VoIP walaupun kelantangan 0.
- Tanpa kebenaran internet, tanpa iklan, tanpa telemetri.
- Aplikasi tanpa root; root hanya semasa boot untuk memulakan helper.
- Magisk mudah ditanggalkan: tiada perubahan partition sistem.

## Kelemahan dan had

- Perlukan Android 12+, bootloader dibuka dan Magisk.
- Membuka bootloader memadam data dan boleh merosakkan Play Integrity (bank, pembayaran).
- Kandungan DRM (Netflix dan seumpamanya) kekal hitam.
- Skrin pegun = satu bingkai video; putaran semasa merakam tidak disokong.
- Beberapa ujian pada telefon Magisk sebenar masih terbuka: boot modul, WhatsApp view-once, panggilan sebenar, audio VoIP, pembesar suara semasa panggilan.

## Risiko

- root memberi kawalan penuh telefon: modul atau aplikasi berniat jahat boleh membaca dan mengubah semuanya.
- Bootloader dibuka = telefon kurang selamat jika hilang atau dipinjamkan.
- Memberi Shell kepada ADB memberi root kepada mana-mana PC yang dibenarkan USB debugging.
- Rakaman tidak disulitkan dan boleh mengandungi data sensitif.
- Bootloader dibuka boleh menyebabkan aplikasi bank dan kemas kini OTA enggan berfungsi.

## Mengembalikan

1. Jalankan `uninstall-why1time.cmd` (Windows) atau `uninstall-why1time.sh` (Linux/macOS) dengan telefon disambungkan.
2. Atau: buang modul Why1Time dalam Magisk, matikan "Why1Time overlay" dalam Accessibility dan nyahpasang aplikasi.
3. Restart telefon: helper berhenti dan modul hilang.
4. Untuk menanggalkan Magisk: pulihkan boot image asal (sandaran Magisk atau firmware) dan restart.
5. Bootloader kekal dibuka; mengunci semula akan memadam data sekali lagi.

Fail rakaman kekal di `Pictures/Why1Time`, `Movies/Why1Time` dan `Music/Why1Time`. Modul hanya wujud di `/data/adb/modules/why1time` (dan `modules_update` sebelum restart).

## Jika sesuatu gagal

- `Magisk was not found` → pasang Magisk pada telefon dengan bootloader dibuka.
- `Root access was denied` → benarkan Shell dalam Magisk (Superuser, +).
- `Helper tidak bersambung` → semak modul Why1Time aktif dalam Magisk dan restart.
- Video atau tangkapan skrin hitam → kandungan DRM.
- Pemasangan gagal → baca `[ERROR]` dan `[SOLUTION]` serta ikut langkahnya.

## Langkah seterusnya

Buka aplikasi Why1Time dan semak bahawa di atas tertulis "Helper bersambung".
