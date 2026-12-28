# Why1Time — Brugervejledning

Optag beskyttet skærm og lyd på Android 12+-telefoner med Magisk.

## Hurtig start

1. Hent `Why1Time-installer-v*.zip` fra Releases og udpak det på pc'en.
2. På telefonen aktiver Udviklerindstillinger og USB-fejlretning, og tilslut den til pc'en.
3. På Magisk 31.1 eller nyere: åbn Magisk, fanen Superuser, tryk + og aktiver Shell. På ældre Magisk: godkend root-anmodningen.
4. Kør `install-why1time.cmd` (Windows) eller `install-why1time.sh` (Linux/macOS).
5. Efter genstarten åbn Why1Time og kontroller, at helperen er tilsluttet.

## Sådan virker appen

| Del | Hvad den gør | Tilladelser |
|---|---|---|
| Why1Time-appen | Panel, indstillinger, gemmer filer | Almindelig app, uden root |
| Helperen | Optager skærm og lyd | Systembruger (UID 1000) |
| Magisk-modulet | Starter helperen ved opstart | Root i få sekunder |

Forløb:

1. Helperen venter på en gestus eller en kommando fra appen.
2. Appen åbner glaspanelet.
3. Vælg Screenshot, Video eller Audio.
4. Helperen opretter en sikker virtuel skærm og/eller optager lyd.
5. Appen gemmer filen i MediaStore.

Stop, slukket skærm eller lukket app: helperen stopper optagelsen og frigør alt. Appen har intet internet, ingen reklamer og kalder aldrig `su`. Den taler med helperen over en lokal socket, og helperen accepterer kun den installerede app.

## Sådan virker root

1. Du låser bootloader op: det sletter alle telefonens data.
2. Du installerer Magisk ved at patche boot-imaget.
3. Du installerer Why1Time-modulet (via installationsprogrammet eller Magisk-appen).
4. Ved hver opstart kører `service.sh` som root, starter helperen med `su 1000 -c ...` og afslutter.
5. Helperen kontrollerer, at den er UID 1000, og afviser enhver anden UID.

Ingen root-proces bliver kørende. Magisk er systemless: systempartitionen ændres ikke, og SELinux-politikken røres ikke.

## Funktioner

### Optagelse

| Funktion | Hvad den gør | Fil |
|---|---|---|
| Screenshot | PNG i fuld opløsning, også `FLAG_SECURE`-vinduer | `Pictures/Why1Time` |
| Video | H.264-MP4 ved 30 fps, kvalitet Native/75 %/50 %, med lyd når den findes | `Movies/Why1Time` |
| Audio | M4A (AAC), kun lyd | `Music/Why1Time` |

### Lydkilder

| Kilde | Hvad den optager |
|---|---|
| Automatisk (standard) | Vælger selv mellem system, opkald/VoIP og mikrofon |
| System (medier) | Videoer, stemmebeskeder, musik |
| Opkald og VoIP | Telefonopkald og WhatsApp/VoIP |
| Mikrofon | Telefonens mikrofon |

System- og opkaldslyd optages også ved medievolumen 0; volumen ændres ikke.

### Sådan åbnes panelet

| Måde | Brug |
|---|---|
| Langt tryk på Recents | Hold den firkantede knap 0,4 s. Et kort tryk åbner Recents. Kun 3-knaps navigation. |
| Flydende boble | Slå den til i indstillinger og tryk på den. Træk den hvor som helst. Til gestusnavigation. |
| Felt i hurtigindstillinger | Tilføj feltet Why1Time. Åbner panelet, eller appen hvis tjenesten er slukket. |
| Vis overlay | Knap i appen. Kræver, at tilgængelighedstjenesten er tændt. |

### Panel og app

| Element | Hvad det gør |
|---|---|
| Glaspanelet | Screenshot, Video, Audio, Stop alle, Luk; synlig status under optagelse |
| App — status | Helper tilsluttet og version, tilgængelighed til/fra, knapper Tilgængelighed og Vis overlay |
| Hurtig optagelse | De samme knapper Screenshot, Video og Audio |
| Indstillinger | Lydkilde, videokvalitet, flydende boble |
| Seneste optagelser og Info | Liste over seneste filer; app-/helperversion, licensen Unlicense, ingen sporing |

Filerne hedder `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Helperens log ligger i `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Fordele

- Optager `FLAG_SECURE`-vinduer, som WhatsApp view-once-fotos og -videoer.
- Optager system- og opkalds-/VoIP-lyd også ved volumen 0.
- Ingen internettilladelse, ingen reklamer, ingen telemetri.
- Appen har ingen root; root bruges kun ved opstart til at starte helperen.
- Magisk er nemt at fjerne: ingen ændringer af systempartitionen.

## Ulemper og grænser

- Kræver Android 12+, oplåst bootloader og Magisk.
- At låse bootloader op sletter data og kan ødelægge Play Integrity (banker, betalinger).
- DRM-indhold (Netflix og lignende) forbliver sort.
- Stillestående skærm = én videobillede; rotation under optagelse håndteres ikke.
- Flere tjek på en rigtig Magisk-telefon er stadig åbne: modulstart, WhatsApp view-once, rigtige opkald, VoIP-lyd, højttaler under et opkald.

## Risici

- Root giver fuld kontrol over telefonen: et ondsindet modul eller en app kan læse og ændre alt.
- Oplåst bootloader = mindre sikker telefon, hvis du mister eller låner den ud.
- At give Shell til ADB giver root til enhver pc, der er autoriseret til USB-fejlretning.
- Optagelser er ikke krypteret og kan indeholde følsomme data.
- En oplåst bootloader kan få bankapps og OTA-opdateringer til at nægte at virke.

## Fortryd alt

1. Kør `uninstall-why1time.cmd` (Windows) eller `uninstall-why1time.sh` (Linux/macOS) med telefonen tilsluttet.
2. Eller: fjern Why1Time-modulet i Magisk, slå "Why1Time overlay" fra i Tilgængelighed og afinstaller appen.
3. Genstart telefonen: helperen stopper, og modulet er væk.
4. For at fjerne Magisk: gendan den originale boot-image (Magisk-backup eller firmware) og genstart.
5. Bootloaderen forbliver oplåst; at låse den igen sletter data igen.

Optagne filer bliver i `Pictures/Why1Time`, `Movies/Why1Time` og `Music/Why1Time`. Modulet ligger kun i `/data/adb/modules/why1time` (og i `modules_update` før genstart).

## Hvis noget fejler

- `Magisk was not found` → installér Magisk på en telefon med oplåst bootloader.
- `Root access was denied` → tillad Shell i Magisk (Superuser, +).
- `Helper ikke tilsluttet` → kontroller, at Why1Time-modulet er aktivt i Magisk, og genstart.
- Sort video eller skærmbillede → DRM-indhold.
- Installation mislykkedes → læs `[ERROR]` og `[SOLUTION]` og følg trinene.

## Næste skridt

Åbn Why1Time-appen og kontroller, at der øverst står "Helper tilsluttet".
