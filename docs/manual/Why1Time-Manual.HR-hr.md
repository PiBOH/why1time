# Why1Time — Korisnički priručnik

Snimanje zaštićenog zaslona i zvuka na Android 12+ telefonima s Magiskom.

## Brzi početak

1. Preuzmi `Why1Time-installer-v*.zip` s Releases i raspakiraj ga na računalu.
2. Na telefonu uključi Mogućnosti za razvijatelje i USB otklanjanje pogrešaka, pa ga spoji s računalom.
3. Na Magisk 31.1 ili novijem: otvori Magisk, karticu Superuser, dodirni + i uključi Shell. Na starijem Magisk: odobri zahtjev za root.
4. Pokreni `install-why1time.cmd` (Windows) ili `install-why1time.sh` (Linux/macOS).
5. Nakon ponovnog pokretanja otvori Why1Time i provjeri je li helper povezan.

## Kako aplikacija radi

| Dio | Što radi | Dozvole |
|---|---|---|
| Aplikacija Why1Time | Ploča, postavke, sprema datoteke | Obična aplikacija, bez roota |
| Helper | Snima zaslon i zvuk | Sustavni korisnik (UID 1000) |
| Magisk modul | Pokreće helper pri uključivanju | Root na nekoliko sekundi |

Tijek:

1. Helper čeka gestu ili naredbu iz aplikacije.
2. Aplikacija otvara staklenu ploču.
3. Odaberi Screenshot, Video ili Audio.
4. Helper stvara siguran virtualni zaslon i/ili snima zvuk.
5. Aplikacija sprema datoteku u MediaStore.

Stop, ugašen zaslon ili zatvorena aplikacija: helper zaustavlja snimanje i oslobađa sve. Aplikacija nema internet, reklame i nikad ne poziva `su`. Razgovara s helperom preko lokalnog socketa, a helper prihvaća samo instaliranu aplikaciju.

## Kako radi root

1. Otključaš bootloader: to briše sve podatke telefona.
2. Instaliraš Magisk zakrpom boot slike.
3. Instaliraš Why1Time modul (preko instalatera ili Magisk aplikacije).
4. Pri svakom pokretanju `service.sh` radi kao root, pokreće helper naredbom `su 1000 -c ...` i završava.
5. Helper provjeri da je UID 1000 i odbija svaki drugi UID.

Nijedan root proces ne ostaje aktivan. Magisk je systemless: particija sustava se ne mijenja i SELinux politika se ne dira.

## Funkcije

### Snimanje

| Funkcija | Što radi | Datoteka |
|---|---|---|
| Screenshot | PNG u punoj razlučivosti, i prozori `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | H.264 MP4 pri 30 fps, kvaliteta Native/75 %/50 %, sa zvukom ako postoji | `Movies/Why1Time` |
| Audio | M4A (AAC), samo zvuk | `Music/Why1Time` |

### Izvori zvuka

| Izvor | Što snima |
|---|---|
| Automatski (zadano) | Sam bira između sustava, poziva/VoIP-a i mikrofona |
| Sustav (mediji) | Videozapise, glasovne poruke, glazbu |
| Pozivi i VoIP | Telefonske pozive i WhatsApp/VoIP |
| Mikrofon | Mikrofon telefona |

Zvuk sustava i poziva snima se i pri glasnoći medija 0; glasnoća se ne mijenja.

### Kako otvoriti ploču

| Način | Korištenje |
|---|---|
| Dugi pritisak na Recents | Drži kvadratni gumb 0,4 s. Kratki dodir otvara Recents. Samo 3-tipkasta navigacija. |
| Lebdeći balon | Uključi ga u postavkama i dodirni ga. Povuci ga bilo gdje. Za geste. |
| Pločica brzih postavki | Dodaj pločicu Why1Time. Otvara ploču ili aplikaciju ako je usluga isključena. |
| Prikaži preklop | Gumb u aplikaciji. Treba uključena usluga pristupačnosti. |

### Ploča i aplikacija

| Element | Što radi |
|---|---|
| Staklena ploča | Screenshot, Video, Audio, Zaustavi sve, Zatvori; vidljiv status tijekom snimanja |
| Aplikacija — status | Helper povezan i verzija, pristupačnost uklj./isklj., gumbi Pristupačnost i Prikaži preklop |
| Brzo snimanje | Isti gumbi Screenshot, Video i Audio |
| Postavke | Izvor zvuka, kvaliteta videa, lebdeći balon |
| Nedavna snimanja i Info | Popis nedavnih datoteka; verzija aplikacije/helpera, licenca Unlicense, bez praćenja |

Datoteke se zovu `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Helperov log je u `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Prednosti

- Snima `FLAG_SECURE` prozore, poput WhatsApp view-once slika i videozapisa.
- Snima zvuk sustava i poziva/VoIP-a i pri glasnoći 0.
- Nema dozvole za internet, reklama ni telemetrije.
- Aplikacija nema root; root se koristi samo pri pokretanju za lansiranje helpera.
- Magisk je lako ukloniti: nema promjena particije sustava.

## Nedostaci i ograničenja

- Treba Android 12+, otključan bootloader i Magisk.
- Otključavanje bootloadera briše podatke i može pokvariti Play Integrity (banke, plaćanja).
- DRM sadržaj (Netflix i slično) ostaje crn.
- Miran zaslon = jedan kadar videa; rotacija tijekom snimanja nije podržana.
- Neke provjere na pravom Magisk telefonu još su otvorene: pokretanje modula, WhatsApp view-once, pravi pozivi, VoIP zvuk, zvučnik tijekom poziva.

## Rizici

- Root daje potpunu kontrolu nad telefonom: zlonamjeran modul ili aplikacija može čitati i mijenjati sve.
- Otključan bootloader = manje siguran telefon ako ga izgubiš ili posudiš.
- Davanje Shella za ADB daje root svakom računalu odobrenom za USB otklanjanje pogrešaka.
- Snimke nisu šifrirane i mogu sadržavati osjetljive podatke.
- Otključan bootloader može natjerati bankovne aplikacije i OTA ažuriranja da odbiju raditi.

## Kako sve vratiti

1. Pokreni `uninstall-why1time.cmd` (Windows) ili `uninstall-why1time.sh` (Linux/macOS) sa spojenim telefonom.
2. Ili: ukloni Why1Time modul u Magisk, isključi "Why1Time overlay" u Pristupačnosti i deinstaliraj aplikaciju.
3. Ponovno pokreni telefon: helper staje i modul nestaje.
4. Za uklanjanje Magiska: vrati izvornu boot sliku (Magisk sigurnosna kopija ili firmware) i ponovno pokreni.
5. Bootloader ostaje otključan; ponovno zaključavanje opet briše podatke.

Snimljene datoteke ostaju u `Pictures/Why1Time`, `Movies/Why1Time` i `Music/Why1Time`. Modul živi samo u `/data/adb/modules/why1time` (i u `modules_update` prije ponovnog pokretanja).

## Ako nešto ne uspije

- `Magisk was not found` → instaliraj Magisk na telefon s otključanim bootloaderom.
- `Root access was denied` → dopusti Shell u Magisk (Superuser, +).
- `Helper nije povezan` → provjeri je li Why1Time modul aktivan u Magisk i ponovno pokreni telefon.
- Crn video ili snimka zaslona → DRM sadržaj.
- Instalacija nije uspjela → pročitaj `[ERROR]` i `[SOLUTION]` i slijedi korake.

## Sljedeći korak

Otvori aplikaciju Why1Time i provjeri piše li na vrhu "Helper povezan".
