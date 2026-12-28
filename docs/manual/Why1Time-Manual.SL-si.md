# Why1Time — Uporabniški priročnik

Snemanje zaščitenega zaslona in zvoka na telefonih Android 12+ z Magiskom.

## Hiter začetek

1. Prenesi `Why1Time-installer-v*.zip` iz Releases in ga razširi na računalniku.
2. Na telefonu vklopi Možnosti za razvijalce in odpravljanje napak USB, nato ga poveži z računalnikom.
3. Na Magisk 31.1 ali novejšem: odpri Magisk, zavihek Superuser, tapni + in vklopi Shell. Na starejšem Magisk: potrdi zahtevo za root.
4. Zaženi `install-why1time.cmd` (Windows) ali `install-why1time.sh` (Linux/macOS).
5. Po ponovnem zagonu odpri Why1Time in preveri, ali je helper povezan.

## Kako deluje aplikacija

| Del | Kaj dela | Dovoljenja |
|---|---|---|
| Aplikacija Why1Time | Plošča, nastavitve, shranjuje datoteke | Navadna aplikacija, brez roota |
| Helper | Snema zaslon in zvok | Sistemski uporabnik (UID 1000) |
| Modul Magisk | Zažene helper ob vklopu | Root za nekaj sekund |

Potek:

1. Helper čaka na gesto ali ukaz iz aplikacije.
2. Aplikacija odpre stekleno ploščo.
3. Izberi Screenshot, Video ali Audio.
4. Helper ustvari varen navidezni zaslon in/ali posname zvok.
5. Aplikacija shrani datoteko v MediaStore.

Stop, izklopljen zaslon ali zaprta aplikacija: helper ustavi snemanje in vse sprosti. Aplikacija nima interneta, oglasov in nikoli ne kliče `su`. Z helperjem govori po lokalnem socketu, helper pa sprejema le nameščeno aplikacijo.

## Kako deluje root

1. Odkleneš bootloader: to izbriše vse podatke telefona.
2. Namestiš Magisk z zakrpano zagonsko sliko.
3. Namestiš modul Why1Time (z namestitvenim programom ali aplikacijo Magisk).
4. Ob vsakem vklopu `service.sh` teče kot root, zažene helper z `su 1000 -c ...` in konča.
5. Helper preveri, da je UID 1000, in zavrne vsak drug UID.

Noben root proces ne ostane aktiven. Magisk je systemless: sistemska particija se ne spremeni, politika SELinux pa ostane nedotaknjena.

## Funkcije

### Snemanje

| Funkcija | Kaj dela | Datoteka |
|---|---|---|
| Screenshot | PNG v polni ločljivosti, tudi okna `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | H.264 MP4 pri 30 fps, kakovost Native/75 %/50 %, z zvokom, če je na voljo | `Movies/Why1Time` |
| Audio | M4A (AAC), samo zvok | `Music/Why1Time` |

### Viri zvoka

| Vir | Kaj posname |
|---|---|
| Samodejno (privzeto) | Sam izbere med sistemom, klici/VoIP in mikrofonom |
| Sistem (mediji) | Videoposnetke, glasovna sporočila, glasbo |
| Klici in VoIP | Telefonske klice in WhatsApp/VoIP |
| Mikrofon | Mikrofon telefona |

Sistemski zvok in zvok klicev se posname tudi pri glasnosti medijev 0; glasnost se ne spremeni.

### Kako odpreti ploščo

| Način | Uporaba |
|---|---|
| Dolg pritisk na Recents | Drži kvadratni gumb 0,4 s. Kratek dotik odpre Recents. Samo 3-gumbna navigacija. |
| Plavajoči mehurček | Vklopi ga v nastavitvah in tapni. Povleci ga kamor želiš. Za geste. |
| Ploščica hitrih nastavitev | Dodaj ploščico Why1Time. Odpre ploščo ali aplikacijo, če je storitev izklopljena. |
| Prikaži prekrivanje | Gumb v aplikaciji. Potrebuje vklopljeno storitev dostopnosti. |

### Plošča in aplikacija

| Element | Kaj dela |
|---|---|
| Steklena plošča | Screenshot, Video, Audio, Ustavi vse, Zapri; viden status med snemanjem |
| Aplikacija — stanje | Helper povezan in različica, dostopnost vkl./izkl., gumba Dostopnost in Prikaži prekrivanje |
| Hitro snemanje | Isti gumbi Screenshot, Video in Audio |
| Nastavitve | Vir zvoka, kakovost videa, plavajoči mehurček |
| Nedavni posnetki in Info | Seznam nedavnih datotek; različica aplikacije/helperja, licenca Unlicense, brez sledenja |

Datoteke so imenovane `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Dnevnik helperja je v `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Prednosti

- Posname okna `FLAG_SECURE`, na primer WhatsApp view-once slike in videoposnetke.
- Posname sistemski zvok in zvok klicev/VoIP tudi pri glasnosti 0.
- Brez dovoljenja za internet, brez oglasov, brez telemetrije.
- Aplikacija nima roota; root se uporabi le ob vklopu za zagon helperja.
- Magisk je enostavno odstraniti: brez sprememb sistemske particije.

## Slabosti in omejitve

- Potrebuje Android 12+, odklenjen bootloader in Magisk.
- Odklenitev bootloaderja izbriše podatke in lahko pokvari Play Integrity (banke, plačila).
- DRM-vsebina (Netflix in podobno) ostane črna.
- Mirujoč zaslon = en sam videokader; vrtenje med snemanjem ni podprto.
- Nekateri preizkusi na pravem telefonu z Magiskom so še odprti: zagon modula, WhatsApp view-once, pravi klici, zvok VoIP, zvočnik med klicem.

## Tveganja

- Root daje popoln nadzor nad telefonom: zlonameren modul ali aplikacija lahko vse prebere in spremeni.
- Odklenjen bootloader = manj varen telefon ob izgubi ali posoji.
- Dovoljenje Shell za ADB daje root vsakemu računalniku, pooblaščenemu za odpravljanje napak USB.
- Posnetki niso šifrirani in lahko vsebujejo občutljive podatke.
- Odklenjen bootloader lahko povzroči, da bančne aplikacije in posodobitve OTA nehajo delovati.

## Kako vse razveljaviti

1. Zaženi `uninstall-why1time.cmd` (Windows) ali `uninstall-why1time.sh` (Linux/macOS) s povezanim telefonom.
2. Ali: odstrani modul Why1Time v Magisku, izklopi "Why1Time overlay" v Dostopnosti in odstrani aplikacijo.
3. Znova zaženi telefon: helper se ustavi in modul izgine.
4. Za odstranitev Magiska: obnovi izvirno zagonsko sliko (varnostna kopija Magisk ali firmware) in znova zaženi.
5. Bootloader ostane odklenjen; ponovna zaklenitev spet izbriše podatke.

Posnetki ostanejo v `Pictures/Why1Time`, `Movies/Why1Time` in `Music/Why1Time`. Modul živi samo v `/data/adb/modules/why1time` (in v `modules_update` pred ponovnim zagonom).

## Če kaj ne uspe

- `Magisk was not found` → namesti Magisk na telefon z odklenjenim bootloaderjem.
- `Root access was denied` → dovoli Shell v Magisku (Superuser, +).
- `Helper ni povezan` → preveri, ali je modul Why1Time aktiven v Magisku, in znova zaženi telefon.
- Črn video ali posnetek zaslona → DRM-vsebina.
- Namestitev ni uspela → preberi `[ERROR]` in `[SOLUTION]` ter sledi korakom.

## Naslednji korak

Odpri aplikacijo Why1Time in preveri, ali na vrhu piše "Helper povezan".
