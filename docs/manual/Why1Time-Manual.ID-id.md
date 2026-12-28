# Why1Time — Panduan Pengguna

Rekam layar dan audio yang dilindungi di Android 12+ dengan Magisk.

## Mulai cepat

1. Unduh `Why1Time-installer-v*.zip` dari Releases dan ekstrak di PC.
2. Di ponsel aktifkan Developer options dan USB debugging, lalu sambungkan ponsel ke PC.
3. Magisk 31.1 atau lebih baru: buka Magisk, tab Superuser, tekan + dan aktifkan Shell. Magisk lama: setujui permintaan root.
4. Jalankan `install-why1time.cmd` (Windows) atau `install-why1time.sh` (Linux/macOS).
5. Setelah restart, buka Why1Time dan periksa helper tersambung.

## Cara kerja aplikasi

| Bagian | Fungsinya | Izin |
|---|---|---|
| Aplikasi Why1Time | Panel, pengaturan, menyimpan file | Aplikasi biasa, tanpa root |
| Helper | Merekam layar dan audio | Pengguna sistem (UID 1000) |
| Modul Magisk | Menjalankan helper saat boot | root beberapa detik |

Alur:

1. Helper menunggu gestur atau perintah dari aplikasi.
2. Aplikasi membuka panel kaca.
3. Pilih Screenshot, Video, atau Audio.
4. Helper membuat tampilan virtual aman dan/atau merekam audio.
5. Aplikasi menyimpan file ke MediaStore.

Stop, layar mati, atau aplikasi ditutup: helper menghentikan rekaman dan melepas semuanya. Aplikasi tanpa internet, tanpa iklan, dan tidak pernah memanggil `su`. Ia bicara dengan helper lewat socket lokal, dan helper hanya menerima aplikasi yang terpasang.

## Cara kerja root

1. Anda membuka kunci bootloader: ini menghapus semua data ponsel.
2. Anda memasang Magisk dengan menambal boot image.
3. Anda memasang modul Why1Time (lewat installer atau aplikasi Magisk).
4. Setiap boot, `service.sh` berjalan sebagai root, menjalankan helper dengan `su 1000 -c ...`, lalu selesai.
5. Helper memeriksa bahwa ia UID 1000 dan menolak UID lain.

Tidak ada proses root yang tetap aktif. Magisk bersifat systemless: partisi sistem tidak berubah dan kebijakan SELinux tidak disentuh.

## Fungsi

### Rekaman

| Fungsi | Fungsinya | File |
|---|---|---|
| Screenshot | PNG resolusi penuh, juga jendela `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 30 fps, kualitas Native/75 %/50 %, dengan audio bila ada | `Movies/Why1Time` |
| Audio | M4A (AAC), suara saja | `Music/Why1Time` |

### Sumber audio

| Sumber | Yang direkam |
|---|---|
| Otomatis (bawaan) | Memilih sendiri antara sistem, panggilan/VoIP, dan mikrofon |
| Sistem (media) | Video, pesan suara, musik |
| Panggilan dan VoIP | Panggilan telepon dan WhatsApp/VoIP |
| Mikrofon | Mikrofon ponsel |

Audio sistem dan panggilan tetap direkam meski volume media 0; volume tidak berubah.

### Cara membuka panel

| Cara | Penggunaan |
|---|---|
| Tekan lama Recents | Tahan tombol persegi 0,4 dtk. Ketuk singkat membuka Recents. Hanya navigasi 3 tombol. |
| Gelembung mengambang | Aktifkan di pengaturan lalu ketuk. Seret ke mana saja. Untuk navigasi gestur. |
| Ubin Quick Settings | Tambah ubin Why1Time. Membuka panel, atau aplikasi bila layanan mati. |
| Tampilkan overlay | Tombol di aplikasi. Layanan Accessibility harus aktif. |

### Panel dan aplikasi

| Elemen | Fungsinya |
|---|---|
| Panel kaca | Screenshot, Video, Audio, Hentikan semua, Tutup; status terlihat saat merekam |
| Aplikasi — status | Helper tersambung dan versi, Accessibility on/off, tombol Accessibility dan Tampilkan overlay |
| Rekam cepat | Tombol Screenshot, Video, dan Audio yang sama |
| Pengaturan | Sumber audio, kualitas video, gelembung mengambang |
| Rekaman terbaru dan Info | Daftar file terbaru; versi aplikasi/helper, lisensi Unlicense, tanpa pelacakan |

Nama file `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Log helper di `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Kelebihan

- Merekam jendela `FLAG_SECURE`, misalnya foto dan video view-once WhatsApp.
- Merekam audio sistem dan panggilan/VoIP meski volume 0.
- Tanpa izin internet, tanpa iklan, tanpa telemetri.
- Aplikasi tanpa root; root hanya saat boot untuk menjalankan helper.
- Magisk mudah dilepas: tidak ada perubahan partisi sistem.

## Kekurangan dan batas

- Butuh Android 12+, bootloader terbuka, dan Magisk.
- Membuka bootloader menghapus data dan bisa merusak Play Integrity (bank, pembayaran).
- Konten DRM (Netflix dan sejenisnya) tetap hitam.
- Layar diam = satu frame video; rotasi saat merekam tidak didukung.
- Beberapa uji di ponsel Magisk nyata masih terbuka: boot modul, WhatsApp view-once, panggilan nyata, audio VoIP, speaker saat panggilan.

## Risiko

- root memberi kendali penuh atas ponsel: modul atau aplikasi jahat bisa membaca dan mengubah semuanya.
- Bootloader terbuka = ponsel kurang aman bila hilang atau dipinjamkan.
- Memberi Shell ke ADB memberi root ke PC mana pun yang diizinkan USB debugging.
- Rekaman tidak terenkripsi dan bisa berisi data sensitif.
- Bootloader terbuka bisa membuat aplikasi bank dan OTA menolak bekerja.

## Mengembalikan

1. Jalankan `uninstall-why1time.cmd` (Windows) atau `uninstall-why1time.sh` (Linux/macOS) dengan ponsel tersambung.
2. Atau: hapus modul Why1Time di Magisk, matikan "Why1Time overlay" di Accessibility, dan hapus aplikasi.
3. Restart ponsel: helper berhenti dan modul hilang.
4. Untuk melepas Magisk: pulihkan boot image asli (cadangan Magisk atau firmware) lalu restart.
5. Bootloader tetap terbuka; mengunci lagi akan menghapus data sekali lagi.

File rekaman tetap di `Pictures/Why1Time`, `Movies/Why1Time`, dan `Music/Why1Time`. Modul hanya ada di `/data/adb/modules/why1time` (dan `modules_update` sebelum restart).

## Jika ada yang gagal

- `Magisk was not found` → pasang Magisk di ponsel dengan bootloader terbuka.
- `Root access was denied` → izinkan Shell di Magisk (Superuser, +).
- `Helper tidak tersambung` → periksa modul Why1Time aktif di Magisk lalu restart.
- Video atau tangkapan layar hitam → konten DRM.
- Pemasangan gagal → baca `[ERROR]` dan `[SOLUTION]` lalu ikuti langkahnya.

## Langkah berikutnya

Buka aplikasi Why1Time dan periksa di bagian atas tertulis "Helper tersambung".
