# Why1Time — Käyttöohje

Suojatun näytön ja äänen tallennus Android 12+ -puhelimilla Magiskin kanssa.

## Pika-aloitus

1. Lataa `Why1Time-installer-v*.zip` Releases-sivulta ja pura se PC:lle.
2. Ota puhelimessa käyttöön Kehittäjäsovellukset ja USB-vianetsintä ja liitä puhelin PC:hen.
3. Magisk 31.1 tai uudempi: avaa Magisk, Superuser-välilehti, napauta + ja ota Shell käyttöön. Vanhempi Magisk: hyväksy root-pyyntö.
4. Suorita `install-why1time.cmd` (Windows) tai `install-why1time.sh` (Linux/macOS).
5. Uudelleenkäynnistyksen jälkeen avaa Why1Time ja tarkista, että helper on yhdistetty.

## Näin sovellus toimii

| Osa | Mitä se tekee | Oikeudet |
|---|---|---|
| Why1Time-sovellus | Paneeli, asetukset, tallentaa tiedostot | Tavallinen sovellus, ei rootia |
| Helper | Tallentaa näytön ja äänen | Järjestelmän käyttäjä (UID 1000) |
| Magisk-moduuli | Käynnistää helperin bootissa | Root muutaman sekunnin ajan |

Kulku:

1. Helper odottaa elettä tai sovelluksen komentoa.
2. Sovellus avaa lasipaneelin.
3. Valitse Screenshot, Video tai Audio.
4. Helper luo suojatun virtuaalinäytön ja/tai tallentaa äänen.
5. Sovellus tallentaa tiedoston MediaStoreen.

Stop, näyttö pois tai sovellus kiinni: helper lopettaa tallennuksen ja vapauttaa kaiken. Sovelluksella ei ole internettiä, mainoksia, eikä se kutsu `su`-komentoa. Se puhuu helperin kanssa paikallisella socketilla, ja helper hyväksyy vain asennetun sovelluksen.

## Näin root toimii

1. Avaat bootloaderin lukituksen: se poistaa kaikki puhelimen tiedot.
2. Asennat Magiskin paikkaamalla boot-imagen.
3. Asennat Why1Time-moduulin (asentajalla tai Magisk-sovelluksella).
4. Jokaisessa käynnistyksessä `service.sh` ajaa root-oikeuksin, käynnistää helperin komennolla `su 1000 -c ...` ja lopettaa.
5. Helper tarkistaa, että sen UID on 1000, ja hylkää muut UID:t.

Yksikään root-prosessi ei jää käyntiin. Magisk on systemless: järjestelmäosiota ei muuteta eikä SELinux-käytäntöön kosketa.

## Toiminnot

### Tallennus

| Toiminto | Mitä se tekee | Tiedosto |
|---|---|---|
| Screenshot | PNG täydellä resoluutiolla, myös `FLAG_SECURE`-ikkunat | `Pictures/Why1Time` |
| Video | H.264-MP4 30 fps:llä, laatu Native/75 %/50 %, ääni mukana jos saatavilla | `Movies/Why1Time` |
| Audio | M4A (AAC), vain ääni | `Music/Why1Time` |

### Äänilähteet

| Lähde | Mitä se tallentaa |
|---|---|
| Automaattinen (oletus) | Valitsee itse järjestelmän, puheluiden/VoIP:n ja mikrofonin väliltä |
| Järjestelmä (media) | Videot, ääniviestit, musiikin |
| Puhelut ja VoIP | Puhelut ja WhatsApp/VoIP |
| Mikrofoni | Puhelimen mikrofoni |

Järjestelmä- ja puheluääni tallentuu myös mediasisällön voimakkuudella 0; äänenvoimakkuus ei muutu.

### Paneelin avaaminen

| Tapa | Käyttö |
|---|---|
| Pitkä painallus Recents | Pidä neliömäistä painiketta 0,4 s. Lyhyt napautus avaa Recentsin. Vain 3 painikkeen navigointi. |
| Kelluva kupla | Ota käyttöön asetuksissa ja napauta sitä. Vedä mihin tahansa. Eleohjaukseen. |
| Pikavalintalaatta | Lisää Why1Time-laatta. Avaa paneelin tai sovelluksen, jos palvelu on pois. |
| Näytä overlay | Painike sovelluksessa. Vaatii esteettömyyspalvelun olevan päällä. |

### Paneeli ja sovellus

| Elementti | Mitä se tekee |
|---|---|
| Lasipaneeli | Screenshot, Video, Audio, Pysäytä kaikki, Sulje; näkyvä tila tallennuksen aikana |
| Sovellus — tila | Helper yhdistetty ja versio, esteettömyys päällä/pois, painikkeet Esteettömyys ja Näytä overlay |
| Pikatallennus | Samat painikkeet Screenshot, Video ja Audio |
| Asetukset | Äänilähde, videon laatu, kelluva kupla |
| Viimeisimmät tallennukset ja Info | Luettelo viimeisistä tiedostoista; sovellus-/helper-versio, Unlicense-lisenssi, ei seurantaa |

Tiedostojen nimet ovat `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Helperin loki on polussa `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Hyödyt

- Tallentaa `FLAG_SECURE`-ikkunat, kuten WhatsAppin view-once-kuvat ja -videot.
- Tallentaa järjestelmä- ja puhelu-/VoIP-äänen myös voimakkuudella 0.
- Ei internettioikeutta, ei mainoksia, ei telemetriaa.
- Sovelluksella ei ole rootia; rootia käytetään vain bootissa helperin käynnistämiseen.
- Magisk on helppo poistaa: ei muutoksia järjestelmäosioon.

## Haitat ja rajoitukset

- Vaatii Android 12+, avatun bootloaderin ja Magiskin.
- Bootloaderin avaaminen poistaa tiedot ja voi rikkoa Play Integrityn (pankit, maksut).
- DRM-sisältö (Netflix ja vastaavat) jää mustaksi.
- Liikkumaton näyttö = yksi videokehys; kiertoa tallennuksen aikana ei tueta.
- Osa oikealla Magisk-puhelimella tehtävistä tarkistuksista on yhä auki: moduulin käynnistys, WhatsApp view-once, oikeat puhelut, VoIP-ääni, kaiutin puhelun aikana.

## Riskit

- Root antaa täyden hallinnan puhelimeen: haitallinen moduuli tai sovellus voi lukea ja muuttaa kaiken.
- Avattu bootloader = vähemmän turvallinen puhelin, jos sen kadottaa tai lainaa.
- Shell-oikeuden antaminen ADB:lle antaa rootin jokaiselle USB-vianetsintään valtuutetulle PC:lle.
- Tallennuksia ei salata, ja ne voivat sisältää arkaluontoista tietoa.
- Avattu bootloader voi saada pankkisovellukset ja OTA-päivitykset kieltäytymään toimimasta.

## Kaiken peruminen

1. Suorita `uninstall-why1time.cmd` (Windows) tai `uninstall-why1time.sh` (Linux/macOS) puhelin liitettynä.
2. Tai: poista Why1Time-moduuli Magiskista, sammuta "Why1Time overlay" Esteettömyydestä ja poista sovellus.
3. Käynnistä puhelin uudelleen: helper pysähtyy ja moduuli katoaa.
4. Magiskin poistamiseksi: palauta alkuperäinen boot-image (Magisk-varmuuskopio tai firmware) ja käynnistä uudelleen.
5. Bootloader pysyy avattuna; uudelleen lukitseminen poistaa tiedot taas.

Tallennetut tiedostot jäävät kansioihin `Pictures/Why1Time`, `Movies/Why1Time` ja `Music/Why1Time`. Moduuli on vain polussa `/data/adb/modules/why1time` (ja `modules_update`-kansiossa ennen uudelleenkäynnistystä).

## Jos jokin epäonnistuu

- `Magisk was not found` → asenna Magisk puhelimeen, jonka bootloader on avattu.
- `Root access was denied` → salli Shell Magiskissa (Superuser, +).
- `Helper ei yhdistetty` → tarkista, että Why1Time-moduuli on käytössä Magiskissa, ja käynnistä uudelleen.
- Musta video tai kuvakaappaus → DRM-sisältö.
- Asennus epäonnistui → lue `[ERROR]` ja `[SOLUTION]` ja seuraa vaiheita.

## Seuraava askel

Avaa Why1Time-sovellus ja tarkista, että ylhäällä lukee "Helper yhdistetty".
