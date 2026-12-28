# Why1Time — Användarmanual

Spela in skyddad skärm och ljud på Android 12+-telefoner med Magisk.

## Snabbstart

1. Hämta `Why1Time-installer-v*.zip` från Releases och packa upp det på datorn.
2. Aktivera Utvecklaralternativ och USB-felsökning på telefonen och anslut den till datorn.
3. På Magisk 31.1 eller nyare: öppna Magisk, fliken Superuser, tryck + och aktivera Shell. På äldre Magisk: godkänn root-frågan.
4. Kör `install-why1time.cmd` (Windows) eller `install-why1time.sh` (Linux/macOS).
5. Efter omstarten, öppna Why1Time och kontrollera att helpern är ansluten.

## Så fungerar appen

| Del | Vad den gör | Behörigheter |
|---|---|---|
| Why1Time-appen | Panel, inställningar, sparar filer | Vanlig app, utan root |
| Helpern | Fångar skärm och ljud | Systemanvändare (UID 1000) |
| Magisk-modulen | Startar helpern vid uppstart | Root i några sekunder |

Flöde:

1. Helpern väntar på en gest eller ett kommando från appen.
2. Appen öppnar glaspanelen.
3. Välj Screenshot, Video eller Audio.
4. Helpern skapar en säker virtuell skärm och/eller spelar in ljud.
5. Appen sparar filen i MediaStore.

Stopp, skärm av eller appen stängd: helpern stoppar inspelningen och släpper allt. Appen har inget internet, inga annonser och anropar aldrig `su`. Den pratar med helpern via en lokal socket, och helpern accepterar bara den installerade appen.

## Så fungerar root

1. Du låser upp bootloadern: det raderar all data på telefonen.
2. Du installerar Magisk genom att patcha boot-imagen.
3. Du installerar Why1Time-modulen (via installationsprogrammet eller Magisk-appen).
4. Vid varje start kör `service.sh` som root, startar helpern med `su 1000 -c ...` och avslutas.
5. Helpern kontrollerar att den är UID 1000 och avvisar alla andra UID:n.

Ingen root-process blir kvar. Magisk är systemless: systempartitionen ändras inte och SELinux-policyn rörs inte.

## Funktioner

### Inspelning

| Funktion | Vad den gör | Fil |
|---|---|---|
| Screenshot | PNG i full upplösning, även `FLAG_SECURE`-fönster | `Pictures/Why1Time` |
| Video | H.264-MP4 i 30 fps, kvalitet Native/75 %/50 %, med ljud när det finns | `Movies/Why1Time` |
| Audio | M4A (AAC), bara ljud | `Music/Why1Time` |

### Ljudkällor

| Källa | Vad den fångar |
|---|---|
| Automatisk (standard) | Väljer själv mellan system, samtal/VoIP och mikrofon |
| System (media) | Videor, röstmeddelanden, musik |
| Samtal och VoIP | Telefonsamtal och WhatsApp/VoIP |
| Mikrofon | Telefonens mikrofon |

System- och samtalsljud fångas även med mediavolymen på 0; volymen ändras inte.

### Öppna panelen

| Sätt | Användning |
|---|---|
| Långtryck på Recents | Håll den fyrkantiga knappen 0,4 s. En kort tryckning öppnar Recents. Bara 3-knappsnavigering. |
| Flytande bubbla | Slå på i inställningar och tryck på den. Dra den vart du vill. För gestnavigering. |
| Snabbinställningsruta | Lägg till rutan Why1Time. Öppnar panelen, eller appen om tjänsten är av. |
| Visa overlay | Knapp i appen. Kräver att tillgänglighetstjänsten är på. |

### Panel och app

| Del | Vad den gör |
|---|---|
| Glaspanel | Screenshot, Video, Audio, Stoppa alla, Stäng; synlig status under inspelning |
| App — status | Helper ansluten och version, tillgänglighet på/av, knappar Tillgänglighet och Visa overlay |
| Snabbinspelning | Samma knappar Screenshot, Video och Audio |
| Inställningar | Ljudkälla, videokvalitet, flytande bubbla |
| Senaste inspelningar och Info | Lista över senaste filer; app-/helperversion, licensen Unlicense, ingen spårning |

Filerna heter `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Helperns logg finns i `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Fördelar

- Fångar `FLAG_SECURE`-fönster, som WhatsApp view-once-foton och -videor.
- Fångar system- och samtals-/VoIP-ljud även vid volym 0.
- Ingen internetbehörighet, inga annonser, ingen telemetri.
- Appen har ingen root; root används bara vid start för att starta helpern.
- Magisk är lätt att ta bort: inga ändringar på systempartitionen.

## Nackdelar och gränser

- Kräver Android 12+, upplåst bootloader och Magisk.
- Upplåsning av bootloadern raderar data och kan förstöra Play Integrity (banker, betalningar).
- DRM-innehåll (Netflix och liknande) förblir svart.
- Stillastående skärm = en videobildruta; rotation under inspelning stöds inte.
- Några kontroller på en riktig Magisk-telefon är fortfarande öppna: modulstart, WhatsApp view-once, riktiga samtal, VoIP-ljud, högtalare under samtal.

## Risker

- Root ger full kontroll över telefonen: en skadlig modul eller app kan läsa och ändra allt.
- Upplåst bootloader = mindre säker telefon om du tappar eller lånar ut den.
- Att ge Shell till ADB ger root till varje dator som är auktoriserad för USB-felsökning.
- Inspelningar är inte krypterade och kan innehålla känsliga data.
- En upplåst bootloader kan få bankappar och OTA-uppdateringar att vägra fungera.

## Ångra allt

1. Kör `uninstall-why1time.cmd` (Windows) eller `uninstall-why1time.sh` (Linux/macOS) med telefonen ansluten.
2. Eller: ta bort Why1Time-modulen i Magisk, stäng av "Why1Time overlay" i Tillgänglighet och avinstallera appen.
3. Starta om telefonen: helpern stannar och modulen är borta.
4. För att ta bort Magisk: återställ originalets boot-image (Magisk-backup eller firmware) och starta om.
5. Bootloadern förblir upplåst; att låsa den igen raderar data på nytt.

Inspelade filer stannar i `Pictures/Why1Time`, `Movies/Why1Time` och `Music/Why1Time`. Modulen finns bara i `/data/adb/modules/why1time` (och i `modules_update` före omstarten).

## Om något går fel

- `Magisk was not found` → installera Magisk på en telefon med upplåst bootloader.
- `Root access was denied` → tillåt Shell i Magisk (Superuser, +).
- `Helper inte ansluten` → kontrollera att Why1Time-modulen är aktiv i Magisk och starta om.
- Svart video eller skärmbild → DRM-innehåll.
- Installationen misslyckades → läs `[ERROR]` och `[SOLUTION]` och följ stegen.

## Nästa steg

Öppna Why1Time-appen och kontrollera att det står "Helper ansluten" högst upp.
