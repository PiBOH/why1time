# Why1Time — Gebruikershandleiding

Beveiligde scherm- en audio-opnames op geroote Android 12+-telefoons met Magisk.

## Snelstart

1. Download `Why1Time-installer-v*.zip` van Releases en pak het uit op je pc.
2. Zet op de telefoon Ontwikkelaarsopties en USB-foutopsporing aan en sluit hem aan op de pc.
3. Op Magisk 31.1 of nieuwer: open Magisk, tabblad Superuser, tik op + en zet Shell aan. Op oudere Magisk: keur de rootvraag goed.
4. Start `install-why1time.cmd` (Windows) of `install-why1time.sh` (Linux/macOS).
5. Open na de herstart Why1Time en controleer of de helper verbonden is.

## Hoe de app werkt

| Deel | Wat het doet | Rechten |
|---|---|---|
| Why1Time-app | Paneel, instellingen, slaat bestanden op | Gewone app, geen root |
| Helper | Neemt scherm en audio op | Systeemgebruiker (UID 1000) |
| Magisk-module | Start de helper bij het opstarten | Root voor een paar seconden |

Verloop:

1. De helper wacht op een gebaar of een commando van de app.
2. De app opent het glazen paneel.
3. Kies Screenshot, Video of Audio.
4. De helper maakt een beveiligd virtueel scherm en/of neemt audio op.
5. De app slaat het bestand op in MediaStore.

Stop, scherm uit of app gesloten: de helper stopt de opname en geeft alles vrij. De app heeft geen internet, geen advertenties en roept nooit `su` aan. Hij praat met de helper via een lokale socket, en de helper accepteert alleen de geïnstalleerde app.

## Hoe root werkt

1. Je ontgrendelt de bootloader: dat wist alle gegevens van de telefoon.
2. Je installeert Magisk door de boot-image te patchen.
3. Je installeert de Why1Time-module (via de installer of de Magisk-app).
4. Bij elke start draait `service.sh` als root, start de helper met `su 1000 -c ...` en stopt.
5. De helper controleert dat hij UID 1000 is en weigert elke andere UID.

Er blijft geen root-proces actief. Magisk is systemless: de systeempartitie blijft ongewijzigd en het SELinux-beleid wordt niet aangeraakt.

## Functies

### Opnemen

| Functie | Wat het doet | Bestand |
|---|---|---|
| Screenshot | PNG op volledige resolutie, ook van `FLAG_SECURE`-vensters | `Pictures/Why1Time` |
| Video | H.264-MP4 met 30 fps, kwaliteit Native/75 %/50 %, met audio indien beschikbaar | `Movies/Why1Time` |
| Audio | M4A (AAC), alleen geluid | `Music/Why1Time` |

### Audiobronnen

| Bron | Wat het opneemt |
|---|---|
| Automatisch (standaard) | Kiest zelf tussen systeem, oproepen/VoIP en microfoon |
| Systeem (media) | Video's, spraakberichten, muziek |
| Oproepen en VoIP | Telefoongesprekken en WhatsApp/VoIP |
| Microfoon | De microfoon van de telefoon |

Systeem- en oproepaudio wordt ook opgenomen bij mediavolume 0; het volume verandert niet.

### Het paneel openen

| Manier | Gebruik |
|---|---|
| Lang indrukken op Recents | Houd de vierkante knop 0,4 s vast. Een korte tik opent Recents. Alleen bij 3-knopsnavigatie. |
| Zwevende bel | Zet hem aan in de instellingen en tik erop. Sleep hem waar je wil. Voor gebarennavigatie. |
| Tegel Snelle instellingen | Voeg de tegel Why1Time toe. Opent het paneel, of de app als de dienst uit staat. |
| Overlay tonen | Knop in de app. Vraagt om de actieve toegankelijkheidsdienst. |

### Paneel en app

| Element | Wat het doet |
|---|---|
| Glazen paneel | Screenshot, Video, Audio, Alles stoppen, Sluiten; zichtbare status tijdens opname |
| App — status | Helper verbonden en versie, toegankelijkheid aan/uit, knoppen Toegankelijkheid en Overlay tonen |
| Snel opnemen | Dezelfde knoppen Screenshot, Video en Audio |
| Instellingen | Audiobron, videokwaliteit, zwevende bel |
| Recente opnames en Info | Lijst met recente bestanden; app-/helperversie, Unlicense, geen tracking |

Bestanden heten `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Het helper-log staat in `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Voordelen

- Neemt `FLAG_SECURE`-vensters op, zoals WhatsApp view-once-foto's en -video's.
- Neemt systeem- en oproep-/VoIP-audio op, ook bij volume 0.
- Geen internettoestemming, geen advertenties, geen telemetrie.
- De app heeft geen root; root wordt alleen bij het opstarten gebruikt om de helper te starten.
- Magisk is makkelijk te verwijderen: geen wijzigingen aan de systeempartitie.

## Nadelen en grenzen

- Vereist Android 12+, een ontgrendelde bootloader en Magisk.
- Bootloader ontgrendelen wist gegevens en kan Play Integrity breken (banken, betalingen).
- DRM-inhoud (Netflix en vergelijkbaar) blijft zwart.
- Stil beeld = één videoframe; draaien tijdens het opnemen wordt niet ondersteund.
- Enkele controles op een echte Magisk-telefoon staan nog open: modulestart, WhatsApp view-once, echte gesprekken, VoIP-audio, luidspreker tijdens een gesprek.

## Risico's

- Root geeft volledige controle over de telefoon: een kwaadaardige module of app kan alles lezen en wijzigen.
- Ontgrendelde bootloader = minder veilige telefoon bij verlies of uitlenen.
- Shell aan ADB geven geeft root aan elke pc die voor USB-foutopsporing is geautoriseerd.
- Opnames zijn niet versleuteld en kunnen gevoelige gegevens bevatten.
- Een ontgrendelde bootloader kan bankapps en OTA-updates laten weigeren.

## Ongedaan maken

1. Voer `uninstall-why1time.cmd` (Windows) of `uninstall-why1time.sh` (Linux/macOS) uit met de telefoon aangesloten.
2. Of: verwijder de module Why1Time in Magisk, zet "Why1Time overlay" uit in Toegankelijkheid en verwijder de app.
3. Herstart de telefoon: de helper stopt en de module is weg.
4. Om Magisk te verwijderen: zet de originele boot-image terug (Magisk-back-up of firmware) en herstart.
5. De bootloader blijft ontgrendeld; opnieuw vergrendelen wist de gegevens opnieuw.

Opgenomen bestanden blijven in `Pictures/Why1Time`, `Movies/Why1Time` en `Music/Why1Time`. De module staat alleen in `/data/adb/modules/why1time` (en in `modules_update` vóór de herstart).

## Als iets mislukt

- `Magisk was not found` → installeer Magisk op een telefoon met ontgrendelde bootloader.
- `Root access was denied` → sta Shell toe in Magisk (Superuser, +).
- `Helper niet verbonden` → controleer of de module Why1Time aan staat in Magisk en herstart.
- Zwarte video of screenshot → DRM-inhoud.
- Installatie mislukt → lees `[ERROR]` en `[SOLUTION]` en volg de stappen.

## Volgende stap

Open de Why1Time-app en controleer of bovenaan "Helper verbonden" staat.
