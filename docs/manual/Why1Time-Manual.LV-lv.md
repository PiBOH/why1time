# Why1Time — Lietotāja rokasgrāmata

Aizsargāta ekrāna un skaņas ierakstīšana Android 12+ tālruņos ar Magisk.

## Ātrais starts

1. Lejupielādē `Why1Time-installer-v*.zip` no Releases un izpako datorā.
2. Tālrunī ieslēdz Izstrādātāja opcijas un USB atkļūdošanu, tad pievieno tālruni datoram.
3. Magisk 31.1 vai jaunākā: atver Magisk, cilni Superuser, pieskaries + un ieslēdz Shell. Vecākā Magisk: apstiprini root pieprasījumu.
4. Palaid `install-why1time.cmd` (Windows) vai `install-why1time.sh` (Linux/macOS).
5. Pēc pārstartēšanas atver Why1Time un pārbaudi, vai helper ir pievienots.

## Kā darbojas lietotne

| Daļa | Ko dara | Atļaujas |
|---|---|---|
| Why1Time lietotne | Panelis, iestatījumi, saglabā failus | Parasta lietotne, bez root |
| Helper | Ieraksta ekrānu un skaņu | Sistēmas lietotājs (UID 1000) |
| Magisk modulis | Palaiž helper pie ieslēgšanas | Root dažas sekundes |

Gaita:

1. Helper gaida žestu vai lietotnes komandu.
2. Lietotne atver stikla paneli.
3. Izvēlies Screenshot, Video vai Audio.
4. Helper izveido drošu virtuālo ekrānu un/vai ieraksta skaņu.
5. Lietotne saglabā failu MediaStore.

Stop, ekrāns izslēgts vai lietotne aizvērta: helper pārtrauc ierakstīšanu un atbrīvo visu. Lietotnei nav interneta, reklāmu, un tā nekad neizsauc `su`. Tā runā ar helper caur vietējo socket, un helper pieņem tikai instalēto lietotni.

## Kā darbojas root

1. Tu atslēdz bootloader: tas dzēš visus tālruņa datus.
2. Instalē Magisk, labojot boot attēlu.
3. Instalē Why1Time moduli (ar instalētāju vai Magisk lietotni).
4. Katrā ieslēgšanā `service.sh` darbojas kā root, palaiž helper ar `su 1000 -c ...` un beidz darbu.
5. Helper pārbauda, vai tam ir UID 1000, un noraida jebkuru citu UID.

Neviens root process nepaliek aktīvs. Magisk ir systemless: sistēmas nodalījums nemainās un SELinux politika netiek aiztikta.

## Funkcijas

### Ierakstīšana

| Funkcija | Ko dara | Fails |
|---|---|---|
| Screenshot | PNG pilnā izšķirtspējā, arī `FLAG_SECURE` logi | `Pictures/Why1Time` |
| Video | H.264 MP4 ar 30 fps, kvalitāte Native/75 %/50 %, ar skaņu, ja pieejama | `Movies/Why1Time` |
| Audio | M4A (AAC), tikai skaņa | `Music/Why1Time` |

### Skaņas avoti

| Avots | Ko ieraksta |
|---|---|
| Automātisks (noklusējums) | Pats izvēlas starp sistēmu, zvaniem/VoIP un mikrofonu |
| Sistēma (mediji) | Video, balss ziņas, mūziku |
| Zvani un VoIP | Tālruņa zvanus un WhatsApp/VoIP |
| Mikrofons | Tālruņa mikrofonu |

Sistēmas un zvanu skaņa tiek ierakstīta arī ar mediju skaļumu 0; skaļums nemainās.

### Kā atvērt paneli

| Veids | Lietojums |
|---|---|
| Ilgs Recents nospiedums | Turi kvadrātveida pogu 0,4 s. Īss pieskāriens atver Recents. Tikai 3 pogu navigācija. |
| Peldošs burbulis | Ieslēdz iestatījumos un pieskaries. Velc kur vēlies. Žestu navigācijai. |
| Ātro iestatījumu flīze | Pievieno Why1Time flīzi. Atver paneli vai lietotni, ja pakalpojums ir izslēgts. |
| Rādīt pārklājumu | Poga lietotnē. Vajag ieslēgtu piekļuves pakalpojumu. |

### Panelis un lietotne

| Elements | Ko dara |
|---|---|
| Stikla panelis | Screenshot, Video, Audio, Apturēt visu, Aizvērt; redzams statuss ierakstīšanas laikā |
| Lietotne — statuss | Helper pievienots un versija, piekļuve iesl./izsl., pogas Piekļuve un Rādīt pārklājumu |
| Ātrais ieraksts | Tās pašas pogas Screenshot, Video un Audio |
| Iestatījumi | Skaņas avots, video kvalitāte, peldošs burbulis |
| Pēdējie ieraksti un Info | Pēdējo failu saraksts; lietotnes/helper versija, Unlicense licence, bez izsekošanas |

Faili saucas `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Helper žurnāls ir `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Priekšrocības

- Ieraksta `FLAG_SECURE` logus, piemēram, WhatsApp view-once foto un video.
- Ieraksta sistēmas un zvanu/VoIP skaņu arī ar skaļumu 0.
- Nav interneta atļaujas, reklāmu, telemetrijas.
- Lietotnei nav root; root tiek izmantots tikai ieslēgšanā, lai palaistu helper.
- Magisk ir viegli noņemt: sistēmas nodalījums nemainās.

## Trūkumi un ierobežojumi

- Vajag Android 12+, atslēgtu bootloader un Magisk.
- Bootloader atslēgšana dzēš datus un var sabojāt Play Integrity (bankas, maksājumi).
- DRM saturs (Netflix un līdzīgi) paliek melns.
- Nekustīgs ekrāns = viens video kadrs; rotācija ierakstīšanas laikā netiek apstrādāta.
- Dažas pārbaudes īstā Magisk tālrunī vēl ir atvērtas: moduļa palaišana, WhatsApp view-once, īsti zvani, VoIP skaņa, skaļrunis zvana laikā.

## Riski

- Root dod pilnīgu kontroli pār tālruni: ļaunprātīgs modulis vai lietotne var lasīt un mainīt visu.
- Atslēgts bootloader = mazāk drošs tālrunis, ja to pazaudē vai aizdod.
- Shell atļaušana ADB dod root jebkuram datoram, kas atļauts USB atkļūdošanai.
- Ieraksti nav šifrēti un var saturēt sensitīvus datus.
- Atslēgts bootloader var likt banku lietotnēm un OTA atjauninājumiem atteikties darboties.

## Kā visu atcelt

1. Palaid `uninstall-why1time.cmd` (Windows) vai `uninstall-why1time.sh` (Linux/macOS) ar pievienotu tālruni.
2. Vai: noņem Why1Time moduli Magisk, izslēdz "Why1Time overlay" Piekļuvē un atinstalē lietotni.
3. Pārstartē tālruni: helper apstājas un modulis pazūd.
4. Lai noņemtu Magisk: atjauno sākotnējo boot attēlu (Magisk kopija vai firmware) un pārstartē.
5. Bootloader paliek atslēgts; atkārtoti bloķējot, dati atkal tiek dzēsti.

Ierakstītie faili paliek `Pictures/Why1Time`, `Movies/Why1Time` un `Music/Why1Time`. Modulis atrodas tikai `/data/adb/modules/why1time` (un `modules_update` pirms pārstartēšanas).

## Ja kaut kas neizdodas

- `Magisk was not found` → instalē Magisk tālrunī ar atslēgtu bootloader.
- `Root access was denied` → atļauj Shell Magisk (Superuser, +).
- `Helper nav pievienots` → pārbaudi, vai Why1Time modulis ir aktīvs Magisk, un pārstartē.
- Melns video vai ekrānuzņēmums → DRM saturs.
- Instalēšana neizdevās → izlasi `[ERROR]` un `[SOLUTION]` un izpildi soļus.

## Nākamais solis

Atver Why1Time lietotni un pārbaudi, vai augšā rakstīts "Helper pievienots".
