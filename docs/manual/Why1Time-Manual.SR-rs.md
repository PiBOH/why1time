# Why1Time — Korisnički priručnik

Snimanje zaštićenog ekrana i zvuka na Android 12+ telefonima uz Magisk.

## Brzi početak

1. Preuzmi `Why1Time-installer-v*.zip` sa Releases i raspakuj ga na računaru.
2. Na telefonu uključi Opcije za developere i USB otklanjanje grešaka, pa ga poveži sa računarom.
3. Na Magisk 31.1 ili novijem: otvori Magisk, karticu Superuser, dodirni + i uključi Shell. Na starijem Magisk: odobri zahtev za root.
4. Pokreni `install-why1time.cmd` (Windows) ili `install-why1time.sh` (Linux/macOS).
5. Nakon ponovnog pokretanja otvori Why1Time i proveri da li je helper povezan.

## Kako aplikacija radi

| Deo | Šta radi | Dozvole |
|---|---|---|
| Aplikacija Why1Time | Panel, podešavanja, čuva datoteke | Obična aplikacija, bez roota |
| Helper | Snima ekran i zvuk | Sistemski korisnik (UID 1000) |
| Magisk modul | Pokreće helper pri uključivanju | Root na nekoliko sekundi |

Tok:

1. Helper čeka gest ili komandu iz aplikacije.
2. Aplikacija otvara stakleni panel.
3. Izaberi Screenshot, Video ili Audio.
4. Helper pravi siguran virtuelni ekran i/ili snima zvuk.
5. Aplikacija čuva datoteku u MediaStore.

Stop, ugašen ekran ili zatvorena aplikacija: helper zaustavlja snimanje i oslobađa sve. Aplikacija nema internet, reklame i nikad ne poziva `su`. Razgovara sa helperom preko lokalnog socketa, a helper prihvata samo instaliranu aplikaciju.

## Kako radi root

1. Otključaš bootloader: to briše sve podatke telefona.
2. Instaliraš Magisk zakrpom boot slike.
3. Instaliraš Why1Time modul (preko instalatera ili Magisk aplikacije).
4. Pri svakom pokretanju `service.sh` radi kao root, pokreće helper komandom `su 1000 -c ...` i završava.
5. Helper proveri da je UID 1000 i odbija svaki drugi UID.

Nijedan root proces ne ostaje aktivan. Magisk je systemless: particija sistema se ne menja i SELinux politika se ne dira.

## Funkcije

### Snimanje

| Funkcija | Šta radi | Datoteka |
|---|---|---|
| Screenshot | PNG u punoj rezoluciji, i prozori `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | H.264 MP4 pri 30 fps, kvalitet Native/75 %/50 %, sa zvukom ako postoji | `Movies/Why1Time` |
| Audio | M4A (AAC), samo zvuk | `Music/Why1Time` |

### Izvori zvuka

| Izvor | Šta snima |
|---|---|
| Automatski (podrazumevano) | Sam bira između sistema, poziva/VoIP-a i mikrofona |
| Sistem (mediji) | Video zapise, glasovne poruke, muziku |
| Pozivi i VoIP | Telefonske pozive i WhatsApp/VoIP |
| Mikrofon | Mikrofon telefona |

Zvuk sistema i poziva snima se i pri jačini medija 0; jačina se ne menja.

### Kako otvoriti panel

| Način | Korišćenje |
|---|---|
| Dugi pritisak na Recents | Drži kvadratno dugme 0,4 s. Kratki dodir otvara Recents. Samo 3-tasterska navigacija. |
| Lebdeći balon | Uključi ga u podešavanjima i dodirni ga. Povuci ga bilo gde. Za gestove. |
| Pločica brzih podešavanja | Dodaj pločicu Why1Time. Otvara panel ili aplikaciju ako je usluga isključena. |
| Prikaži preklop | Dugme u aplikaciji. Treba uključena usluga pristupačnosti. |

### Panel i aplikacija

| Element | Šta radi |
|---|---|
| Stakleni panel | Screenshot, Video, Audio, Zaustavi sve, Zatvori; vidljiv status tokom snimanja |
| Aplikacija — status | Helper povezan i verzija, pristupačnost uklj./isklj., dugmad Pristupačnost i Prikaži preklop |
| Brzo snimanje | Ista dugmad Screenshot, Video i Audio |
| Podešavanja | Izvor zvuka, kvalitet videa, lebdeći balon |
| Nedavna snimanja i Info | Spisak nedavnih datoteka; verzija aplikacije/helpera, licenca Unlicense, bez praćenja |

Datoteke se zovu `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Helperov log je u `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Prednosti

- Snima `FLAG_SECURE` prozore, poput WhatsApp view-once slika i video zapisa.
- Snima zvuk sistema i poziva/VoIP-a i pri jačini 0.
- Nema dozvole za internet, reklama ni telemetrije.
- Aplikacija nema root; root se koristi samo pri pokretanju za lansiranje helpera.
- Magisk je lako ukloniti: nema promena particije sistema.

## Nedostaci i ograničenja

- Treba Android 12+, otključan bootloader i Magisk.
- Otključavanje bootloadera briše podatke i može pokvariti Play Integrity (banke, plaćanja).
- DRM sadržaj (Netflix i slično) ostaje crn.
- Miran ekran = jedan kadar videa; rotacija tokom snimanja nije podržana.
- Neke provere na pravom Magisk telefonu još su otvorene: pokretanje modula, WhatsApp view-once, pravi pozivi, VoIP zvuk, zvučnik tokom poziva.

## Rizici

- Root daje potpunu kontrolu nad telefonom: zlonameran modul ili aplikacija može čitati i menjati sve.
- Otključan bootloader = manje siguran telefon ako ga izgubiš ili posudiš.
- Davanje Shella za ADB daje root svakom računaru odobrenom za USB otklanjanje grešaka.
- Snimci nisu šifrovani i mogu sadržati osetljive podatke.
- Otključan bootloader može naterati bankarske aplikacije i OTA ažuriranja da odbiju rad.

## Kako sve vratiti

1. Pokreni `uninstall-why1time.cmd` (Windows) ili `uninstall-why1time.sh` (Linux/macOS) sa povezanim telefonom.
2. Ili: ukloni Why1Time modul u Magisk, isključi "Why1Time overlay" u Pristupačnosti i deinstaliraj aplikaciju.
3. Ponovo pokreni telefon: helper staje i modul nestaje.
4. Za uklanjanje Magiska: vrati izvornu boot sliku (Magisk sigurnosna kopija ili firmware) i ponovo pokreni.
5. Bootloader ostaje otključan; ponovno zaključavanje opet briše podatke.

Snimljene datoteke ostaju u `Pictures/Why1Time`, `Movies/Why1Time` i `Music/Why1Time`. Modul živi samo u `/data/adb/modules/why1time` (i u `modules_update` pre ponovnog pokretanja).

## Ako nešto ne uspe

- `Magisk was not found` → instaliraj Magisk na telefon sa otključanim bootloaderom.
- `Root access was denied` → dopusti Shell u Magisk (Superuser, +).
- `Helper nije povezan` → proveri da li je Why1Time modul aktivan u Magisk i ponovo pokreni telefon.
- Crn video ili snimak ekrana → DRM sadržaj.
- Instalacija nije uspela → pročitaj `[ERROR]` i `[SOLUTION]` i prati korake.

## Sledeći korak

Otvori aplikaciju Why1Time i proveri piše li na vrhu "Helper povezan".
