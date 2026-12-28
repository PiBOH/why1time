# Why1Time — Brukerveiledning

Ta opp beskyttet skjerm og lyd på Android 12+-telefoner med Magisk.

## Hurtigstart

1. Last ned `Why1Time-installer-v*.zip` fra Releases og pakk den ut på PC-en.
2. På telefonen aktiver Utvikleralternativer og USB-feilsøking, og koble den til PC-en.
3. På Magisk 31.1 eller nyere: åpne Magisk, fanen Superuser, trykk + og aktiver Shell. På eldre Magisk: godkjenn root-forespørselen.
4. Kjør `install-why1time.cmd` (Windows) eller `install-why1time.sh` (Linux/macOS).
5. Etter omstarten, åpne Why1Time og sjekk at helperen er tilkoblet.

## Slik fungerer appen

| Del | Hva den gjør | Tillatelser |
|---|---|---|
| Why1Time-appen | Panel, innstillinger, lagrer filer | Vanlig app, uten root |
| Helperen | Tar opp skjerm og lyd | Systembruker (UID 1000) |
| Magisk-modulen | Starter helperen ved oppstart | Root i noen sekunder |

Flyt:

1. Helperen venter på en gest eller en kommando fra appen.
2. Appen åpner glasspanelet.
3. Velg Screenshot, Video eller Audio.
4. Helperen oppretter en sikker virtuell skjerm og/eller tar opp lyd.
5. Appen lagrer filen i MediaStore.

Stopp, skjerm av eller app lukket: helperen stopper opptaket og frigjør alt. Appen har ikke internett, ingen reklame og kaller aldri `su`. Den snakker med helperen over en lokal socket, og helperen godtar bare den installerte appen.

## Slik fungerer root

1. Du låser opp bootloaderen: det sletter alle data på telefonen.
2. Du installerer Magisk ved å patche boot-imaget.
3. Du installerer Why1Time-modulen (via installasjonsprogrammet eller Magisk-appen).
4. Ved hver oppstart kjører `service.sh` som root, starter helperen med `su 1000 -c ...` og avslutter.
5. Helperen sjekker at den er UID 1000 og avviser alle andre UID-er.

Ingen root-prosess blir værende. Magisk er systemless: systempartisjonen endres ikke, og SELinux-policyen røres ikke.

## Funksjoner

### Opptak

| Funksjon | Hva den gjør | Fil |
|---|---|---|
| Screenshot | PNG i full oppløsning, også `FLAG_SECURE`-vinduer | `Pictures/Why1Time` |
| Video | H.264-MP4 ved 30 fps, kvalitet Native/75 %/50 %, med lyd når tilgjengelig | `Movies/Why1Time` |
| Audio | M4A (AAC), bare lyd | `Music/Why1Time` |

### Lydkilder

| Kilde | Hva den tar opp |
|---|---|
| Automatisk (standard) | Velger selv mellom system, samtaler/VoIP og mikrofon |
| System (medier) | Videoer, talemeldinger, musikk |
| Samtaler og VoIP | Telefonsamtaler og WhatsApp/VoIP |
| Mikrofon | Telefonens mikrofon |

System- og samtalelyd tas opp selv med medievolum 0; volumet endres ikke.

### Slik åpner du panelet

| Måte | Bruk |
|---|---|
| Langt trykk på Recents | Hold den firkantede knappen 0,4 s. Et kort trykk åpner Recents. Bare 3-knappers navigasjon. |
| Flytende boble | Slå den på i innstillinger og trykk på den. Dra den hvor du vil. For gestnavigasjon. |
| Flis i hurtiginnstillinger | Legg til flisen Why1Time. Åpner panelet, eller appen hvis tjenesten er av. |
| Vis overlay | Knapp i appen. Krever at tilgjengelighetstjenesten er på. |

### Panel og app

| Element | Hva det gjør |
|---|---|
| Glasspanelet | Screenshot, Video, Audio, Stopp alle, Lukk; synlig status under opptak |
| App — status | Helper tilkoblet og versjon, tilgjengelighet på/av, knapper Tilgjengelighet og Vis overlay |
| Hurtigopptak | De samme knappene Screenshot, Video og Audio |
| Innstillinger | Lydkilde, videokvalitet, flytende boble |
| Siste opptak og Info | Liste over siste filer; app-/helperversjon, lisensen Unlicense, ingen sporing |

Filene heter `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Helper-loggen ligger i `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Fordeler

- Tar opp `FLAG_SECURE`-vinduer, som WhatsApp view-once-bilder og -videoer.
- Tar opp system- og samtale-/VoIP-lyd selv ved volum 0.
- Ingen internettillatelse, ingen reklame, ingen telemetri.
- Appen har ingen root; root brukes bare ved oppstart for å starte helperen.
- Magisk er lett å fjerne: ingen endringer på systempartisjonen.

## Ulemper og grenser

- Krever Android 12+, ulåst bootloader og Magisk.
- Å låse opp bootloaderen sletter data og kan ødelegge Play Integrity (banker, betalinger).
- DRM-innhold (Netflix og lignende) forblir svart.
- Stille skjerm = ett videobilde; rotasjon under opptak håndteres ikke.
- Flere sjekker på en ekte Magisk-telefon er fortsatt åpne: modulstart, WhatsApp view-once, ekte samtaler, VoIP-lyd, høyttaler under en samtale.

## Risiko

- Root gir full kontroll over telefonen: en ondsinnet modul eller app kan lese og endre alt.
- Ulåst bootloader = mindre sikker telefon hvis du mister eller låner den bort.
- Å gi Shell til ADB gir root til enhver PC som er autorisert for USB-feilsøking.
- Opptak er ikke kryptert og kan inneholde sensitive data.
- En ulåst bootloader kan få bankapper og OTA-oppdateringer til å nekte å virke.

## Gjør alt om igjen

1. Kjør `uninstall-why1time.cmd` (Windows) eller `uninstall-why1time.sh` (Linux/macOS) med telefonen tilkoblet.
2. Eller: fjern Why1Time-modulen i Magisk, slå av "Why1Time overlay" i Tilgjengelighet og avinstaller appen.
3. Start telefonen på nytt: helperen stopper og modulen er borte.
4. For å fjerne Magisk: gjenopprett den originale boot-imaget (Magisk-backup eller firmware) og start på nytt.
5. Bootloaderen forblir ulåst; å låse den igjen sletter dataene på nytt.

Opptakene blir liggende i `Pictures/Why1Time`, `Movies/Why1Time` og `Music/Why1Time`. Modulen bor bare i `/data/adb/modules/why1time` (og i `modules_update` før omstarten).

## Hvis noe feiler

- `Magisk was not found` → installer Magisk på en telefon med ulåst bootloader.
- `Root access was denied` → tillat Shell i Magisk (Superuser, +).
- `Helper ikke tilkoblet` → sjekk at Why1Time-modulen er aktiv i Magisk og start på nytt.
- Svart video eller skjermbilde → DRM-innhold.
- Installasjonen mislyktes → les `[ERROR]` og `[SOLUTION]` og følg stegene.

## Neste steg

Åpne Why1Time-appen og sjekk at det øverst står "Helper tilkoblet".
