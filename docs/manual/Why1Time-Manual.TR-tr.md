# Why1Time — Kullanım kılavuzu

Magisk ile Android 12+ telefonlarda korumalı ekran ve ses kaydı.

## Hızlı başlangıç

1. `Why1Time-installer-v*.zip` dosyasını Releases sayfasından indir ve bilgisayarda aç.
2. Telefonda Geliştirici seçenekleri ve USB hata ayıklamayı aç, sonra telefonu bilgisayara bağla.
3. Magisk 31.1 veya yeniyse: Magisk'i aç, Superuser sekmesi, + düğmesine bas ve Shell'i etkinleştir. Eski Magisk'te: root isteğini onayla.
4. `install-why1time.cmd` (Windows) veya `install-why1time.sh` (Linux/macOS) dosyasını çalıştır.
5. Yeniden başlatmadan sonra Why1Time'ı aç ve helper'ın bağlı olduğunu kontrol et.

## Uygulama nasıl çalışır

| Parça | Ne yapar | İzinler |
|---|---|---|
| Why1Time uygulaması | Panel, ayarlar, dosyaları kaydeder | Normal uygulama, root yok |
| Helper | Ekranı ve sesi kaydeder | Sistem kullanıcısı (UID 1000) |
| Magisk modülü | Helper'ı açılışta başlatır | Birkaç saniye root |

Akış:

1. Helper bir hareket veya uygulamadan komut bekler.
2. Uygulama cam paneli açar.
3. Screenshot, Video veya Audio seç.
4. Helper güvenli bir sanal ekran oluşturur ve/veya ses kaydeder.
5. Uygulama dosyayı MediaStore'a kaydeder.

Stop, ekran kapalı veya uygulama kapalı: helper kaydı durdurur ve her şeyi serbest bırakır. Uygulamanın interneti, reklamı yoktur ve hiçbir zaman `su` çağırmaz. Helper ile yerel bir socket üzerinden konuşur, helper yalnızca yüklü uygulamayı kabul eder.

## Root nasıl çalışır

1. Bootloader'ın kilidini açarsın: bu telefonun tüm verilerini siler.
2. Boot imajını yamalayarak Magisk'i kurarsın.
3. Why1Time modülünü kurarsın (yükleyici veya Magisk uygulamasıyla).
4. Her açılışta `service.sh` root olarak çalışır, helper'ı `su 1000 -c ...` ile başlatır ve çıkar.
5. Helper UID 1000 olduğunu kontrol eder ve başka her UID'yi reddeder.

Hiçbir root süreci açık kalmaz. Magisk systemless çalışır: sistem bölümü değişmez, SELinux politikasına dokunulmaz.

## İşlevler

### Kayıt

| İşlev | Ne yapar | Dosya |
|---|---|---|
| Screenshot | Tam çözünürlükte PNG, `FLAG_SECURE` pencereleri dahil | `Pictures/Why1Time` |
| Video | 30 fps H.264 MP4, Native/75 %/50 % kalite, ses varsa sesli | `Movies/Why1Time` |
| Audio | M4A (AAC), yalnızca ses | `Music/Why1Time` |

### Ses kaynakları

| Kaynak | Neyi kaydeder |
|---|---|
| Otomatik (varsayılan) | Sistem, arama/VoIP ve mikrofon arasında kendi seçer |
| Sistem (medya) | Videolar, sesli mesajlar, müzik |
| Aramalar ve VoIP | Telefon aramaları ve WhatsApp/VoIP |
| Mikrofon | Telefonun mikrofonu |

Sistem ve arama sesi medya sesi 0'dayken de kaydedilir; ses seviyesi değişmez.

### Panel nasıl açılır

| Yol | Kullanım |
|---|---|
| Recents'e uzun basma | Kare düğmeye 0,4 s bas. Kısa dokunuş Recents'i açar. Yalnızca 3 düğmeli gezinme. |
| Yüzen balon | Ayarlarda aç ve dokun. İstediğin yere sürükle. Hareketli gezinme için. |
| Hızlı ayarlar kutucuğu | Why1Time kutucuğunu ekle. Hizmet kapalıysa uygulamayı, açıksa paneli açar. |
| Kaplamayı göster | Uygulamadaki düğme. Erişilebilirlik hizmeti açık olmalı. |

### Panel ve uygulama

| Öğe | Ne yapar |
|---|---|
| Cam panel | Screenshot, Video, Audio, Tümünü durdur, Kapat; kayıt sırasında görünür durum |
| Uygulama — durum | Helper bağlı ve sürüm, erişilebilirlik açık/kapalı, Erişilebilirlik ve Kaplamayı göster düğmeleri |
| Hızlı kayıt | Aynı Screenshot, Video ve Audio düğmeleri |
| Ayarlar | Ses kaynağı, video kalitesi, yüzen balon |
| Son kayıtlar ve Bilgi | Son dosyaların listesi; uygulama/helper sürümü, Unlicense lisansı, izleme yok |

Dosya adları `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Helper günlüğü `/data/adb/modules/why1time/helper.log` içinde (logcat: `Why1Time`).

## Avantajlar

- WhatsApp view-once fotoğraf ve videoları gibi `FLAG_SECURE` pencerelerini kaydeder.
- Sistem ve arama/VoIP sesini ses 0'dayken bile kaydeder.
- İnternet izni yok, reklam yok, telemetri yok.
- Uygulamada root yok; root yalnızca açılışta helper'ı başlatmak için kullanılır.
- Magisk kolayca kaldırılır: sistem bölümünde değişiklik yok.

## Dezavantajlar ve sınırlar

- Android 12+, açık bootloader ve Magisk gerekir.
- Bootloader kilidini açmak verileri siler ve Play Integrity'yi bozabilir (bankalar, ödemeler).
- DRM içeriği (Netflix ve benzerleri) siyah kalır.
- Hareketsiz ekran = tek video karesi; kayıt sırasında dönüş desteklenmez.
- Gerçek Magisk telefonundaki bazı kontroller hâlâ açık: modül açılışı, WhatsApp view-once, gerçek aramalar, VoIP sesi, arama sırasında hoparlör.

## Riskler

- Root telefona tam kontrol verir: kötü niyetli bir modül veya uygulama her şeyi okuyup değiştirebilir.
- Açık bootloader = kaybeder veya ödünç verirsen daha az güvenli telefon.
- ADB'ye Shell izni vermek, USB hata ayıklamasına yetkili her bilgisayara root verir.
- Kayıtlar şifreli değildir ve hassas veri içerebilir.
- Açık bootloader banka uygulamalarının ve OTA güncellemelerinin çalışmayı reddetmesine yol açabilir.

## Geri alma

1. Telefon bağlıyken `uninstall-why1time.cmd` (Windows) veya `uninstall-why1time.sh` (Linux/macOS) çalıştır.
2. Ya da: Magisk'te Why1Time modülünü kaldır, Erişilebilirlik'te "Why1Time overlay"ı kapat ve uygulamayı kaldır.
3. Telefonu yeniden başlat: helper durur ve modül gider.
4. Magisk'i kaldırmak için: özgün boot imajını geri yükle (Magisk yedeği veya yazılım) ve yeniden başlat.
5. Bootloader açık kalır; yeniden kilitlemek verileri yine siler.

Kaydedilen dosyalar `Pictures/Why1Time`, `Movies/Why1Time` ve `Music/Why1Time` içinde kalır. Modül yalnızca `/data/adb/modules/why1time` içinde yaşar (yeniden başlatmadan önce `modules_update` içinde).

## Bir şey ters giderse

- `Magisk was not found` → açık bootloader'lı bir telefona Magisk kur.
- `Root access was denied` → Magisk'te Shell'e izin ver (Superuser, +).
- `Helper bağlı değil` → Magisk'te Why1Time modülünün açık olduğunu kontrol et ve yeniden başlat.
- Siyah video veya ekran görüntüsü → DRM içeriği.
- Kurulum başarısız → `[ERROR]` ve `[SOLUTION]` satırlarını oku ve adımları uygula.

## Sonraki adım

Why1Time uygulamasını aç ve üstte "Helper bağlı" yazdığını kontrol et.
