# Why1Time — Manual de utilizare

Captură de ecran și audio protejate pe Android 12+ cu Magisk.

## Pornire rapidă

1. Descarcă `Why1Time-installer-v*.zip` de pe Releases și extrage-l pe PC.
2. Pe telefon activează Opțiunile pentru dezvoltatori și depanarea USB, apoi conectează-l la PC.
3. Pe Magisk 31.1 sau mai nou: deschide Magisk, fila Superuser, atinge + și activează Shell. Pe Magisk mai vechi: aprobă cererea de root.
4. Rulează `install-why1time.cmd` (Windows) sau `install-why1time.sh` (Linux/macOS).
5. După repornire deschide Why1Time și verifică dacă helperul este conectat.

## Cum funcționează aplicația

| Parte | Ce face | Permisiuni |
|---|---|---|
| Aplicația Why1Time | Panou, setări, salvează fișierele | Aplicație normală, fără root |
| Helper | Capturează ecranul și sunetul | Utilizator de sistem (UID 1000) |
| Modulul Magisk | Pornește helperul la boot | Root pentru câteva secunde |

Flux:

1. Helperul așteaptă un gest sau o comandă de la aplicație.
2. Aplicația deschide panoul de sticlă.
3. Alege Screenshot, Video sau Audio.
4. Helperul creează un ecran virtual securizat și/sau înregistrează audio.
5. Aplicația salvează fișierul în MediaStore.

Stop, ecran stins sau aplicație închisă: helperul oprește captura și eliberează tot. Aplicația nu are internet, reclame și nu apelează niciodată `su`. Vorbește cu helperul printr-un socket local, iar helperul acceptă doar aplicația instalată.

## Cum funcționează root

1. Deblochezi bootloaderul: asta șterge toate datele telefonului.
2. Instalezi Magisk modificând imaginea de boot.
3. Instalezi modulul Why1Time (din instalator sau din aplicația Magisk).
4. La fiecare pornire `service.sh` rulează ca root, pornește helperul cu `su 1000 -c ...` și se oprește.
5. Helperul verifică să fie UID 1000 și refuză orice alt UID.

Niciun proces root nu rămâne activ. Magisk este systemless: partiția de sistem nu se schimbă și politica SELinux nu este atinsă.

## Funcții

### Captură

| Funcție | Ce face | Fișier |
|---|---|---|
| Screenshot | PNG la rezoluție completă, și ferestre `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 la 30 fps, calitate Nativă/75 %/50 %, cu audio dacă există | `Movies/Why1Time` |
| Audio | M4A (AAC), doar sunet | `Music/Why1Time` |

### Surse audio

| Sursă | Ce capturează |
|---|---|
| Automată (implicit) | Alege singură între sistem, apeluri/VoIP și microfon |
| Sistem (media) | Videoclipuri, mesaje vocale, muzică |
| Apeluri și VoIP | Apeluri telefonice și WhatsApp/VoIP |
| Microfon | Microfonul telefonului |

Sunetul de sistem și al apelurilor se capturează și cu volumul media la 0; volumul nu se schimbă.

### Cum se deschide panoul

| Mod | Folosire |
|---|---|
| Apăsare lungă pe Recents | Ține apăsat butonul pătrat 0,4 s. O atingere scurtă deschide Recents. Doar navigare cu 3 butoane. |
| Bulă flotantă | Activeaz-o în setări și atinge-o. Trage-o oriunde. Pentru navigare cu gesturi. |
| Placă setări rapide | Adaugă placa Why1Time. Deschide panoul sau aplicația, dacă serviciul e oprit. |
| Arată suprapunerea | Buton în aplicație. Are nevoie de serviciul de accesibilitate activ. |

### Panou și aplicație

| Element | Ce face |
|---|---|
| Panoul de sticlă | Screenshot, Video, Audio, Oprește tot, Închide; stare vizibilă în timpul înregistrării |
| Aplicație — stare | Helper conectat și versiunea, accesibilitate on/off, butoane Accesibilitate și Arată suprapunerea |
| Captură rapidă | Aceleași butoane Screenshot, Video și Audio |
| Setări | Sursă audio, calitate video, bulă flotantă |
| Capturi recente și Info | Lista fișierelor recente; versiunea aplicației/helperului, licența Unlicense, fără urmărire |

Fișierele se numesc `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Jurnalul helperului este în `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Avantaje

- Capturează ferestre `FLAG_SECURE`, ca pozele și videoclipurile view-once din WhatsApp.
- Capturează sunetul de sistem și al apelurilor/VoIP chiar la volumul 0.
- Fără permisiune de internet, fără reclame, fără telemetrie.
- Aplicația nu are root; rootul e folosit doar la pornire pentru a lansa helperul.
- Magisk se scoate ușor: fără modificări ale partiției de sistem.

## Dezavantaje și limite

- Necesită Android 12+, bootloader deblocat și Magisk.
- Deblocarea bootloaderului șterge datele și poate strica Play Integrity (bănci, plăți).
- Conținutul DRM (Netflix și similare) rămâne negru.
- Ecran nemișcat = un singur cadru video; rotația în timpul capturii nu este tratată.
- Câteva verificări pe un telefon Magisk real sunt încă deschise: pornirea modulului, WhatsApp view-once, apeluri reale, audio VoIP, difuzorul în timpul apelului.

## Riscuri

- Rootul dă control complet asupra telefonului: un modul sau o aplicație rău-intenționată poate citi și schimba tot.
- Bootloader deblocat = telefon mai puțin sigur dacă îl pierzi sau îl împrumuți.
- Acordarea Shell pentru ADB dă root oricărui PC autorizat pentru depanare USB.
- Capturile nu sunt criptate și pot conține date sensibile.
- Un bootloader deblocat poate face aplicațiile bancare și actualizările OTA să refuze să funcționeze.

## Reversibilitate

1. Rulează `uninstall-why1time.cmd` (Windows) sau `uninstall-why1time.sh` (Linux/macOS) cu telefonul conectat.
2. Sau: elimină modulul Why1Time din Magisk, oprește "Why1Time overlay" în Accesibilitate și dezinstalează aplicația.
3. Repornește telefonul: helperul se oprește și modulul dispare.
4. Pentru a scoate Magisk: restaurează imaginea de boot originală (backup Magisk sau firmware) și repornește.
5. Bootloaderul rămâne deblocat; blocarea la loc șterge din nou datele.

Fișierele capturate rămân în `Pictures/Why1Time`, `Movies/Why1Time` și `Music/Why1Time`. Modulul stă doar în `/data/adb/modules/why1time` (și în `modules_update` înainte de repornire).

## Dacă ceva nu merge

- `Magisk was not found` → instalează Magisk pe un telefon cu bootloader deblocat.
- `Root access was denied` → permite Shell în Magisk (Superuser, +).
- `Helper neconectat` → verifică dacă modulul Why1Time este activ în Magisk și repornește.
- Video sau captură neagră → conținut DRM.
- Instalarea a eșuat → citește `[ERROR]` și `[SOLUTION]` și urmează pașii.

## Următorul pas

Deschide aplicația Why1Time și verifică dacă sus scrie "Helper conectat".
