# Why1Time — İstifadəçi təlimatı

Magisk ilə Android 12+ telefonlarda qorunan ekran və səsin yazılması.

## Sürətli başlanğıc

1. `Why1Time-installer-v*.zip` faylını Releases səhifəsindən yüklə və kompüterdə aç.
2. Telefonda Tərtibatçı seçimlərini və USB sazlamağı aktiv et, sonra telefonu kompüterə qoş.
3. Magisk 31.1 və ya daha yenidə: Magisk-i aç, Superuser nişanı, + düyməsinə bas və Shell-i aktiv et. Köhnə Magisk-də: root sorğusunu təsdiqlə.
4. `install-why1time.cmd` (Windows) və ya `install-why1time.sh` (Linux/macOS) faylını işə sal.
5. Yenidən başlatmadan sonra Why1Time-ı aç və helper-in qoşulduğunu yoxla.

## Tətbiq necə işləyir

| Hissə | Nə edir | İcazələr |
|---|---|---|
| Why1Time tətbiqi | Panel, ayarlar, faylları saxlayır | Adi tətbiq, root yox |
| Helper | Ekranı və səsi yazır | Sistem istifadəçisi (UID 1000) |
| Magisk modulu | Açılışda helper-i başladır | Bir neçə saniyə root |

Gedişat:

1. Helper jest və ya tətbiqdən əmr gözləyir.
2. Tətbiq şüşə paneli açır.
3. Screenshot, Video və ya Audio seç.
4. Helper təhlükəsiz virtual ekran yaradır və/və ya səsi yazır.
5. Tətbiq faylı MediaStore-da saxlayır.

Stop, ekran sönük və ya tətbiq bağlı: helper yazmanı dayandırır və hər şeyi azad edir. Tətbiqin interneti, reklamı yoxdur və heç vaxt `su` çağırmır. Helper ilə yerli socket vasitəsilə danışır, helper isə yalnız quraşdırılmış tətbiqi qəbul edir.

## Root necə işləyir

1. Bootloader-in kilidini açırsan: bu telefonun bütün məlumatlarını silir.
2. Boot obrazını yamaqlayaraq Magisk-i quraşdırırsan.
3. Why1Time modulunu quraşdırırsan (quraşdırıcı və ya Magisk tətbiqi ilə).
4. Hər açılışda `service.sh` root kimi işləyir, helper-i `su 1000 -c ...` ilə başladır və çıxır.
5. Helper UID 1000 olduğunu yoxlayır və başqa hər UID-ni rədd edir.

Heç bir root prosesi aktiv qalmır. Magisk systemless-dir: sistem bölməsi dəyişmir və SELinux siyasətinə toxunulmur.

## Funksiyalar

### Yazma

| Funksiya | Nə edir | Fayl |
|---|---|---|
| Screenshot | Tam ölçülü PNG, `FLAG_SECURE` pəncərələri də | `Pictures/Why1Time` |
| Video | 30 fps H.264 MP4, Native/75 %/50 % keyfiyyət, səs varsa səslə | `Movies/Why1Time` |
| Audio | M4A (AAC), yalnız səs | `Music/Why1Time` |

### Səs mənbələri

| Mənbə | Nəyi yazır |
|---|---|
| Avtomatik (std.) | Sistem, zəng/VoIP və mikrofon arasında özü seçir |
| Sistem (media) | Videoları, səsli mesajları, musiqini |
| Zənglər və VoIP | Telefon zənglərini və WhatsApp/VoIP-i |
| Mikrofon | Telefonun mikrofonunu |

Sistem və zəng səsi media səviyyəsi 0 olduqda da yazılır; səviyyə dəyişmir.

### Paneli necə açmaq

| Üsul | İstifadə |
|---|---|
| Recents-ə uzun basma | Kvadrat düyməni 0,4 s bas. Qısa toxunuş Recents-i açır. Yalnız 3 düyməli naviqasiya. |
| Üzən qabarcıq | Ayarlarda aktiv et və toxun. İstədiyin yerə sürüklə. Jest naviqasiyası üçün. |
| Sürətli ayarlar plitəsi | Why1Time plitəsini əlavə et. Xidmət sönüktürsə tətbiqi, açıqdırsa paneli açır. |
| Örtüyü göstər | Tətbiqdəki düymə. Əlçatanlıq xidməti aktiv olmalıdır. |

### Panel və tətbiq

| Element | Nə edir |
|---|---|
| Şüşə panel | Screenshot, Video, Audio, Hamısını dayandır, Bağla; yazma zamanı görünən vəziyyət |
| Tətbiq — vəziyyət | Helper qoşulu və versiya, əlçatanlıq açıq/sönük, Əlçatanlıq və Örtüyü göstər düymələri |
| Sürətli yazma | Eyni Screenshot, Video və Audio düymələri |
| Ayarlar | Səs mənbəyi, video keyfiyyəti, üzən qabarcıq |
| Son yazmalar və Info | Son faylların siyahısı; tətbiq/helper versiyası, Unlicense lisenziyası, izləmə yox |

Faylların adı `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`-dir. Helper jurnalı `/data/adb/modules/why1time/helper.log` faylındadır (logcat: `Why1Time`).

## Üstünlüklər

- WhatsApp view-once foto və videoları kimi `FLAG_SECURE` pəncərələrini yazır.
- Sistem və zəng/VoIP səsini səviyyə 0-da da yazır.
- İnternet icazəsi yox, reklam yox, telemetriya yox.
- Tətbiqdə root yoxdur; root yalnız açılışda helper-i başlatmaq üçün işlənir.
- Magisk asanlıqla silinir: sistem bölməsində dəyişiklik yoxdur.

## Çatışmazlıqlar və məhdudiyyətlər

- Android 12+, açıq bootloader və Magisk lazımdır.
- Bootloader kilidini açmaq məlumatları silir və Play Integrity-ni poza bilər (banklar, ödənişlər).
- DRM məzmunu (Netflix və bənzərləri) qara qalır.
- Hərəkətsiz ekran = bir video kadrı; yazma zamanı fırlanma dəstəklənmir.
- Həqiqi Magisk telefonunda bəzi yoxlamalar hələ açıqdır: modul açılışı, WhatsApp view-once, real zənglər, VoIP səsi, zəng zamanı dinamik.

## Risk-lər

- Root telefona tam nəzarət verir: zərərli modul və ya tətbiq hər şeyi oxuya və dəyişə bilər.
- Açıq bootloader = itirsən və ya borc versən daha az təhlükəsiz telefon.
- ADB-yə Shell icazəsi USB sazlamasına icazəli hər kompüterə root verir.
- Yazmalar şifrələnmir və həssas məlumat saxlaya bilər.
- Açıq bootloader bank tətbiqlərinin və OTA yeniləmələrinin işləmədən imtina etməsinə səbəb ola bilər.

## Hər şeyi geri qaytarmaq

1. Telefon qoşulu ikən `uninstall-why1time.cmd` (Windows) və ya `uninstall-why1time.sh` (Linux/macOS) işə sal.
2. Və ya: Magisk-də Why1Time modulunu sil, Əlçatanlıqda "Why1Time overlay"-i söndür və tətbiqi sil.
3. Telefonu yenidən başlat: helper dayanır və modul yox olur.
4. Magisk-i silmək üçün: orijinal boot obrazını bərpa et (Magisk ehtiyat nüsxəsi və ya firmware) və yenidən başlat.
5. Bootloader açıq qalır; yenidən kilidləmək məlumatları yenə silir.

Yazılmış fayllar `Pictures/Why1Time`, `Movies/Why1Time` və `Music/Why1Time` qovluqlarında qalır. Modul yalnız `/data/adb/modules/why1time` yerindədir (və yenidən başlatmadan əvvəl `modules_update`-də).

## Bir şey alınmasa

- `Magisk was not found` → açıq bootloader-li telefona Magisk quraşdır.
- `Root access was denied` → Magisk-də Shell-ə icazə ver (Superuser, +).
- `Helper qoşulmayıb` → Magisk-də Why1Time modulunun aktiv olduğunu yoxla və yenidən başlat.
- Qara video və ya ekran şəkli → DRM məzmunu.
- Quraşdırma alınmadı → `[ERROR]` və `[SOLUTION]` sətirlərini oxu və addımları izlə.

## Növbəti addım

Why1Time tətbiqini aç və yuxarıda "Helper qoşulub" yazıldığını yoxla.
