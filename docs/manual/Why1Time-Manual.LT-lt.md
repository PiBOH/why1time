# Why1Time — Vartotojo vadovas

Apsaugoto ekrano ir garso įrašymas Android 12+ telefonuose su Magisk.

## Greitas startas

1. Atsisiųsk `Why1Time-installer-v*.zip` iš Releases ir išpakuok kompiuteryje.
2. Telefone įjunk Kūrėjo parinktis ir USB derinimą, tada prijunk telefoną prie kompiuterio.
3. Magisk 31.1 ar naujesnėje: atidaryk Magisk, skirtuką Superuser, bakstelėk + ir įjunk Shell. Senesnėje Magisk: patvirtink root prašymą.
4. Paleisk `install-why1time.cmd` (Windows) arba `install-why1time.sh` (Linux/macOS).
5. Po paleidimo iš naujo atidaryk Why1Time ir patikrink, ar helper prisijungęs.

## Kaip veikia programėlė

| Dalys | Ką daro | Teisės |
|---|---|---|
| Why1Time programėlė | Skydelis, nustatymai, įrašo failus | Įprasta programėlė, be root |
| Helper | Įrašo ekraną ir garsą | Sistemos naudotojas (UID 1000) |
| Magisk modulis | Paleidžia helper įjungus telefoną | Root kelioms sekundėms |

Eiga:

1. Helper laukia gesto arba programėlės komandos.
2. Programėlė atidaro stiklinį skydelį.
3. Pasirink Screenshot, Video arba Audio.
4. Helper sukuria apsaugotą virtualų ekraną ir (arba) įrašo garsą.
5. Programėlė įrašo failą į MediaStore.

Stop, išjungtas ekranas ar uždaryta programėlė: helper sustabdo įrašymą ir viską atlaisvina. Programėlė neturi interneto, reklamų ir niekada nekviečia `su`. Ji kalba su helper per vietinį socket, o helper priima tik įdiegtą programėlę.

## Kaip veikia root

1. Atrakini bootloader: tai ištrina visus telefono duomenis.
2. Įdiegi Magisk, pataisydamas boot atvaizdį.
3. Įdiegi Why1Time modulį (per diegėją arba Magisk programėlę).
4. Kiekvieną kartą įjungus `service.sh` veikia kaip root, paleidžia helper komanda `su 1000 -c ...` ir baigia darbą.
5. Helper patikrina, ar jo UID yra 1000, ir atmeta bet kurį kitą UID.

Joks root procesas nelieka aktyvus. Magisk yra systemless: sistemos skaidinys nesikeičia, o SELinux politika neliečiama.

## Funkcijos

### Įrašymas

| Funkcija | Ką daro | Failas |
|---|---|---|
| Screenshot | PNG visu skyra, taip pat `FLAG_SECURE` langai | `Pictures/Why1Time` |
| Video | H.264 MP4 30 fps, kokybė Native/75 %/50 %, su garsu jei yra | `Movies/Why1Time` |
| Audio | M4A (AAC), tik garsas | `Music/Why1Time` |

### Garso šaltiniai

| Šaltinis | Ką įrašo |
|---|---|
| Automatinis (numatytas) | Pats renkasi tarp sistemos, skambučių/VoIP ir mikrofono |
| Sistema (medija) | Vaizdo įrašus, balso žinutes, muziką |
| Skambučiai ir VoIP | Telefono skambučius ir WhatsApp/VoIP |
| Mikrofonas | Telefono mikrofoną |

Sistemos ir skambučių garsas įrašomas net kai medijos garsumas 0; garsumas nesikeičia.

### Kaip atidaryti skydelį

| Būdas | Naudojimas |
|---|---|
| Ilgas Recents paspaudimas | Laikyk kvadratinį mygtuką 0,4 s. Trumpas bakstelėjimas atidaro Recents. Tik 3 mygtukų naršymas. |
| Plaukiojantis burbulas | Įjunk nustatymuose ir bakstelėk. Tempk kur nori. Gestų naršymui. |
| Greitųjų nustatymų plytelė | Pridėk Why1Time plytelę. Atidaro skydelį arba programėlę, jei tarnyba išjungta. |
| Rodyti perdangą | Mygtukas programėlėje. Reikia įjungtos prieinamumo tarnybos. |

### Skydelis ir programėlė

| Elementas | Ką daro |
|---|---|
| Stiklinis skydelis | Screenshot, Video, Audio, Stabdyti viską, Uždaryti; matomas būsena įrašant |
| Programėlė — būsena | Helper prisijungęs ir versija, prieinamumas įj./išj., mygtukai Prieinamumas ir Rodyti perdangą |
| Greitas įrašymas | Tie patys mygtukai Screenshot, Video ir Audio |
| Nustatymai | Garso šaltinis, vaizdo kokybė, plaukiojantis burbulas |
| Paskutiniai įrašai ir Info | Paskutinių failų sąrašas; programėlės/helper versija, Unlicense licencija, jokio sekimo |

Failai vadinami `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Helper žurnalas yra `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Privalumai

- Įrašo `FLAG_SECURE` langus, pavyzdžiui, WhatsApp view-once nuotraukas ir vaizdo įrašus.
- Įrašo sistemos ir skambučių/VoIP garsą net kai garsumas 0.
- Nėra interneto teisės, reklamų, telemetrijos.
- Programėlė neturi root; root naudojamas tik įjungimui paleisti helper.
- Magisk lengva pašalinti: sistemos skaidinys nesikeičia.

## Trūkumai ir ribos

- Reikia Android 12+, atrakinamo bootloader ir Magisk.
- Bootloader atrakinimas ištrina duomenis ir gali sugadinti Play Integrity (bankai, mokėjimai).
- DRM turinys (Netflix ir panašūs) lieka juodas.
- Nejudantis ekranas = vienas vaizdo kadras; sukimas įrašant neapdorojamas.
- Dalis patikrų tikrame Magisk telefone dar atviros: modulio paleidimas, WhatsApp view-once, tikri skambučiai, VoIP garsas, garsiakalbis skambučio metu.

## Rizika

- Root suteikia visišką telefono kontrolę: kenkėjiškas modulis ar programėlė gali viską skaityti ir keisti.
- Atrakintas bootloader = mažiau saugus telefonas, jei jį pametum ar paskolintum.
- Suteikus Shell ADB, root gauna bet kuris kompiuteris, leistas USB derinimui.
- Įrašai nėra šifruoti ir gali turėti slaptos informacijos.
- Atrakintas bootloader gali priversti banko programėles ir OTA atnaujinimus nebeveikti.

## Kaip viską atgręžti

1. Paleisk `uninstall-why1time.cmd` (Windows) arba `uninstall-why1time.sh` (Linux/macOS) su prijungtu telefonu.
2. Arba: pašalink Why1Time modulį Magisk, išjunk "Why1Time overlay" Prieinamume ir pašalink programėlę.
3. Paleisk telefoną iš naujo: helper sustoja, modulis dingsta.
4. Norėdamas pašalinti Magisk: atkurk pradinį boot atvaizdį (Magisk kopija arba firmware) ir paleisk iš naujo.
5. Bootloader lieka atrakintas; užrakinus iš naujo, duomenys vėl ištrinami.

Įrašyti failai lieka `Pictures/Why1Time`, `Movies/Why1Time` ir `Music/Why1Time`. Modulis yra tik `/data/adb/modules/why1time` (ir `modules_update` prieš paleidžiant iš naujo).

## Jei kas nors nepavyksta

- `Magisk was not found` → įdiek Magisk telefone su atrakintu bootloader.
- `Root access was denied` → leisk Shell Magisk (Superuser, +).
- `Helper neprisijungęs` → patikrink, ar Why1Time modulis įjungtas Magisk, ir paleisk iš naujo.
- Juodas vaizdo įrašas ar ekrano nuotrauka → DRM turinys.
- Diegimas nepavyko → perskaityk `[ERROR]` ir `[SOLUTION]` ir atlik veiksmus.

## Kitas žingsnis

Atidaryk Why1Time programėlę ir patikrink, ar viršuje rašoma "Helper prisijungęs".
