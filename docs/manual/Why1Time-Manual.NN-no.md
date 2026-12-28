# Why1Time — Brukarrettleiar

Ta opp verna skjerm og lyd på Android 12+-telefonar med Magisk.

## Snøggstart

1. Last ned `Why1Time-installer-v*.zip` frå Releases og pakk han ut på PC-en.
2. På telefonen slå på Utviklarval og USB-feilsøking, og kople han til PC-en.
3. På Magisk 31.1 eller nyare: opne Magisk, fana Superuser, trykk + og slå på Shell. På eldre Magisk: godkjenn root-førespurnaden.
4. Køyr `install-why1time.cmd` (Windows) eller `install-why1time.sh` (Linux/macOS).
5. Etter omstarten, opne Why1Time og sjekk at helperen er tilkopla.

## Slik fungerer appen

| Del | Kva han gjer | Løyve |
|---|---|---|
| Why1Time-appen | Panel, innstillingar, lagrar filer | Vanleg app, utan root |
| Helperen | Tek opp skjerm og lyd | Systembrukar (UID 1000) |
| Magisk-modulen | Startar helperen ved oppstart | Root i nokre sekund |

Flyt:

1. Helperen ventar på ein gest eller ein kommando frå appen.
2. Appen opnar glasspanelet.
3. Vel Screenshot, Video eller Audio.
4. Helperen lagar ein trygg virtuell skjerm og/eller tek opp lyd.
5. Appen lagrar fila i MediaStore.

Stopp, skjerm av eller app lukka: helperen stoppar opptaket og frigjer alt. Appen har ikkje internett, ingen reklame og kallar aldri `su`. Han snakkar med helperen over ein lokal socket, og helperen godtek berre den installerte appen.

## Slik fungerer root

1. Du låser opp bootloaderen: det slettar alle data på telefonen.
2. Du installerer Magisk ved å patche boot-imaget.
3. Du installerer Why1Time-modulen (via installasjonsprogrammet eller Magisk-appen).
4. Ved kvar oppstart køyrer `service.sh` som root, startar helperen med `su 1000 -c ...` og avsluttar.
5. Helperen sjekkar at han er UID 1000 og avviser alle andre UID-ar.

Ingen root-prosess blir verande. Magisk er systemless: systempartisjonen blir ikkje endra, og SELinux-policyen blir ikkje rørt.

## Funksjonar

### Opptak

| Funksjon | Kva han gjer | Fil |
|---|---|---|
| Screenshot | PNG i full oppløysing, også `FLAG_SECURE`-vindauge | `Pictures/Why1Time` |
| Video | H.264-MP4 ved 30 fps, kvalitet Native/75 %/50 %, med lyd når tilgjengeleg | `Movies/Why1Time` |
| Audio | M4A (AAC), berre lyd | `Music/Why1Time` |

### Lydkjelder

| Kjelde | Kva ho tek opp |
|---|---|
| Automatisk (standard) | Vel sjølv mellom system, samtalar/VoIP og mikrofon |
| System (medium) | Videoar, talemeldingar, musikk |
| Samtalar og VoIP | Telefonsamtalar og WhatsApp/VoIP |
| Mikrofon | Mikrofonen til telefonen |

System- og samtalelyd blir teken opp sjølv med medievolum 0; volumet blir ikkje endra.

### Slik opnar du panelet

| Måte | Bruk |
|---|---|
| Langt trykk på Recents | Hald den firkanta knappen 0,4 s. Eit kort trykk opnar Recents. Berre 3-knapps navigasjon. |
| Flytande boble | Slå henne på i innstillingar og trykk på henne. Drag henne kvar du vil. For gestnavigasjon. |
| Flis i snøgginnstillingar | Legg til flisa Why1Time. Opnar panelet, eller appen om tenesta er av. |
| Vis overlay | Knapp i appen. Krev at tilgjengelegheitstenesta er på. |

### Panel og app

| Element | Kva det gjer |
|---|---|
| Glasspanelet | Screenshot, Video, Audio, Stopp alle, Lukk; synleg status under opptak |
| App — status | Helper tilkopla og versjon, tilgjengelegheit på/av, knappar Tilgjengelegheit og Vis overlay |
| Snøggopptak | Dei same knappane Screenshot, Video og Audio |
| Innstillingar | Lydkjelde, videokvalitet, flytande boble |
| Siste opptak og Info | Liste over siste filer; app-/helperversjon, lisensen Unlicense, inga sporing |

Filene heiter `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Helper-loggen ligg i `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Fordelar

- Tek opp `FLAG_SECURE`-vindauge, som WhatsApp view-once-bilete og -videoar.
- Tek opp system- og samtale-/VoIP-lyd sjølv ved volum 0.
- Inga internettløyve, inga reklame, ingen telemetri.
- Appen har ingen root; root blir berre brukt ved oppstart til å starte helperen.
- Magisk er lett å fjerne: ingen endringar på systempartisjonen.

## Ulemper og grenser

- Krev Android 12+, ulåst bootloader og Magisk.
- Å låse opp bootloaderen slettar data og kan øydeleggje Play Integrity (bankar, betalingar).
- DRM-innhald (Netflix og liknande) blir svart.
- Stille skjerm = eitt videobilete; rotasjon under opptak blir ikkje handtert.
- Fleire sjekkar på ein ekte Magisk-telefon er framleis opne: modulstart, WhatsApp view-once, ekte samtalar, VoIP-lyd, høgtalar under ein samtale.

## Risiko

- Root gir full kontroll over telefonen: ein vondsinna modul eller app kan lese og endre alt.
- Ulåst bootloader = mindre trygg telefon om du mistar eller lånar han bort.
- Å gi Shell til ADB gir root til kvar PC som er autorisert for USB-feilsøking.
- Opptak er ikkje krypterte og kan innehalde sensitive data.
- Ein ulåst bootloader kan få bankappar og OTA-oppdateringar til å nekte å verke.

## Gjer alt om att

1. Køyr `uninstall-why1time.cmd` (Windows) eller `uninstall-why1time.sh` (Linux/macOS) med telefonen tilkopla.
2. Eller: fjern Why1Time-modulen i Magisk, slå av "Why1Time overlay" i Tilgjengelegheit og avinstaller appen.
3. Start telefonen på nytt: helperen stoppar og modulen er borte.
4. For å fjerne Magisk: gjenopprett den originale boot-imaget (Magisk-backup eller firmware) og start på nytt.
5. Bootloaderen blir verande ulåst; å låse han att slettar dataa på nytt.

Opptaka blir liggjande i `Pictures/Why1Time`, `Movies/Why1Time` og `Music/Why1Time`. Modulen bur berre i `/data/adb/modules/why1time` (og i `modules_update` før omstarten).

## Om noko feilar

- `Magisk was not found` → installer Magisk på ein telefon med ulåst bootloader.
- `Root access was denied` → tillat Shell i Magisk (Superuser, +).
- `Helper ikkje tilkopla` → sjekk at Why1Time-modulen er aktiv i Magisk og start på nytt.
- Svart video eller skjermbilete → DRM-innhald.
- Installasjonen feila → les `[ERROR]` og `[SOLUTION]` og følg stega.

## Neste steg

Opne Why1Time-appen og sjekk at det øvst står "Helper tilkopla".
