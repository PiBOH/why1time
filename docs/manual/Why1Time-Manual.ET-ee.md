# Why1Time — Kasutusjuhend

Kaitstud ekraani ja heli salvestamine Android 12+ telefonides Magiskiga.

## Kiire algus

1. Laadi `Why1Time-installer-v*.zip` Releases-lehelt ja paki see arvutis lahti.
2. Telefonis luba Arendajavalikud ja USB-silumine, seejärel ühenda telefon arvutiga.
3. Magisk 31.1 või uuemal: ava Magisk, Superuser-vaheleht, vajuta + ja luba Shell. Vanemal Magiskil: kinnita root-i küsimus.
4. Käivita `install-why1time.cmd` (Windows) või `install-why1time.sh` (Linux/macOS).
5. Pärast taaskäivitust ava Why1Time ja kontrolli, kas helper on ühendatud.

## Kuidas rakendus töötab

| Osa | Mida see teeb | Load |
|---|---|---|
| Why1Time rakendus | Paneel, seaded, salvestab failid | Tavaline rakendus, ilma rootita |
| Helper | Salvestab ekraani ja heli | Süsteemi kasutaja (UID 1000) |
| Magisk moodul | Käivitab helperi alglaadimisel | Root mõneks sekundiks |

Kulg:

1. Helper ootab žesti või rakenduse käsku.
2. Rakendus avab klaaspaneeli.
3. Vali Screenshot, Video või Audio.
4. Helper loob turvalise virtuaalse ekraani ja/või salvestab heli.
5. Rakendus salvestab faili MediaStore'i.

Stop, ekraan kustub või rakendus suletakse: helper peatab salvestuse ja vabastab kõik. Rakendusel pole internetti, reklaame ega kutsu see kunagi `su`-d. See suhtleb helperiga lokaalse socketi kaudu ja helper aktsepteerib ainult paigaldatud rakendust.

## Kuidas root töötab

1. Sa avad bootloaderi luku: see kustutab telefoni kõik andmed.
2. Paigaldad Magiski, paigates boot-pildi.
3. Paigaldad Why1Time mooduli (installaatoriga või Magiski rakendusega).
4. Igal alglaadimisel jookseb `service.sh` root-ina, käivitab helperi käsuga `su 1000 -c ...` ja lõpeb.
5. Helper kontrollib, et selle UID on 1000, ja keeldub igast muust UID-st.

Ükski root-protsess ei jää tööle. Magisk on systemless: süsteemipartitsiooni ei muudeta ja SELinuxi poliitikat ei puudutata.

## Funktsioonid

### Salvestamine

| Funktsioon | Mida see teeb | Fail |
|---|---|---|
| Screenshot | PNG täisresolutsioonis, ka `FLAG_SECURE` aknad | `Pictures/Why1Time` |
| Video | H.264 MP4 30 fps, kvaliteet Native/75 %/50 %, heliga kui saadaval | `Movies/Why1Time` |
| Audio | M4A (AAC), ainult heli | `Music/Why1Time` |

### Heliallikad

| Allikas | Mida see salvestab |
|---|---|
| Automaatne (vaikimisi) | Valib ise süsteemi, kõnede/VoIP-i ja mikrofoni vahel |
| Süsteem (meedia) | Videod, häälsõnumid, muusika |
| Kõned ja VoIP | Telefonikõned ja WhatsApp/VoIP |
| Mikrofon | Telefoni mikrofon |

Süsteemi- ja kõneheli salvestatakse ka meedia helitugevusel 0; helitugevus ei muutu.

### Paneeli avamine

| Viis | Kasutamine |
|---|---|
| Pikk vajutus Recentsile | Hoia ruudukujulist nuppu 0,4 s. Lühike puude avab Recentsi. Ainult 3-nupuline navigeerimine. |
| Hõljuv mull | Luba seadetes ja puuduta seda. Lohista kuhu tahad. Žestinavigeerimiseks. |
| Kiirseadete paan | Lisa Why1Time paan. Avab paneeli või rakenduse, kui teenus on väljas. |
| Näita overlayd | Nupp rakenduses. Vajab lubatud juurdepääsuteenust. |

### Paneel ja rakendus

| Element | Mida see teeb |
|---|---|
| Klaaspaneel | Screenshot, Video, Audio, Peata kõik, Sulge; nähtav olek salvestamise ajal |
| Rakendus — olek | Helper ühendatud ja versioon, juurdepääs sees/väljas, nupud Juurdepääs ja Näita overlayd |
| Kiirsalvestus | Samad nupud Screenshot, Video ja Audio |
| Seaded | Heliallikas, videokvaliteet, hõljuv mull |
| Viimased salvestused ja Info | Viimaste failide loend; rakenduse/helperi versioon, Unlicense litsents, jälgimist pole |

Failide nimed on `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Helperi logi on `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Eelised

- Salvestab `FLAG_SECURE` aknaid, näiteks WhatsAppi view-once fotosid ja videoid.
- Salvestab süsteemi- ja kõne-/VoIP-heli ka helitugevusel 0.
- Internetti lubavaid õigusi pole, reklaame pole, telemeetriat pole.
- Rakendusel pole rooti; rooti kasutatakse ainult alglaadimisel helperi käivitamiseks.
- Magiski on lihtne eemaldada: süsteemipartitsiooni muudatusi pole.

## Puudused ja piirangud

- Vajab Android 12+, avatud bootloaderit ja Magiski.
- Bootloaderi avamine kustutab andmed ja võib rikkuda Play Integrity (pangad, maksed).
- DRM-sisu (Netflix ja sarnased) jääb mustaks.
- Liikumatu ekraan = üks videokaader; pööramist salvestamise ajal ei toetata.
- Osa päris Magiski telefoniga kontrolle on veel lahtised: mooduli käivitamine, WhatsApp view-once, päris kõned, VoIP-heli, kõlar kõne ajal.

## Riskid

- Root annab telefoni üle täieliku kontrolli: pahatahtlik moodul või rakendus võib kõike lugeda ja muuta.
- Avatud bootloader = vähem turvaline telefon, kui selle kaotad või laenad.
- ADB-le Shelli lubamine annab rooti igale USB-silumiseks volitatud arvutile.
- Salvestusi ei krüpteerita ja need võivad sisaldada tundlikke andmeid.
- Avatud bootloader võib panna pangaäppe ja OTA-värskendusi töötamast keelduma.

## Kõige tagasivõtmine

1. Käivita `uninstall-why1time.cmd` (Windows) või `uninstall-why1time.sh` (Linux/macOS) telefoniga ühendatud.
2. Või: eemalda Why1Time moodul Magiskis, lülita välja "Why1Time overlay" Juurdepääsus ja desinstalli rakendus.
3. Taaskäivita telefon: helper peatub ja moodul kaob.
4. Magiski eemaldamiseks: taasta originaalne boot-pilt (Magiski varukoopia või püsivara) ja taaskäivita.
5. Bootloader jääb avatuks; uuesti lukustamine kustutab andmed jälle.

Salvestatud failid jäävad kataloogidesse `Pictures/Why1Time`, `Movies/Why1Time` ja `Music/Why1Time`. Moodul asub ainult `/data/adb/modules/why1time` (ja enne taaskäivitust `modules_update` kaustas).

## Kui midagi ebaõnnestub

- `Magisk was not found` → paigalda Magisk telefoni, mille bootloader on avatud.
- `Root access was denied` → luba Shell Magiskis (Superuser, +).
- `Helper pole ühendatud` → kontrolli, kas Why1Time moodul on Magiskis aktiivne, ja taaskäivita.
- Must video või ekraanipilt → DRM-sisu.
- Paigaldus ebaõnnestus → loe `[ERROR]` ja `[SOLUTION]` ja järgi samme.

## Järgmine samm

Ava Why1Time rakendus ja kontrolli, et üleval oleks "Helper ühendatud".
