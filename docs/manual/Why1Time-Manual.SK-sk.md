# Why1Time — Používateľská príručka

Zachytenie chránenej obrazovky a zvuku na telefónoch s Androidom 12+ a Magisk.

## Rýchly štart

1. Stiahni `Why1Time-installer-v*.zip` z Releases a rozbaľ ho na PC.
2. V telefóne zapni Možnosti pre vývojárov a ladenie USB, potom ho pripoj k PC.
3. Na Magisk 31.1 alebo novšom: otvor Magisk, záložka Superuser, ťukni na + a zapni Shell. Na staršom Magisk: potvrď žiadosť o root.
4. Spusť `install-why1time.cmd` (Windows) alebo `install-why1time.sh` (Linux/macOS).
5. Po reštarte otvor Why1Time a skontroluj, že helper je pripojený.

## Ako aplikácia funguje

| Časť | Čo robí | Oprávnenia |
|---|---|---|
| Aplikácia Why1Time | Panel, nastavenia, ukladá súbory | Bežná aplikácia, bez root |
| Helper | Zachytáva obrazovku a zvuk | Systémový používateľ (UID 1000) |
| Modul Magisk | Spúšťa helper pri štarte | Root na niekoľko sekúnd |

Priebeh:

1. Helper čaká na gesto alebo príkaz z aplikácie.
2. Aplikácia otvorí sklenený panel.
3. Vyber Screenshot, Video alebo Audio.
4. Helper vytvorí zabezpečený virtuálny displej a/alebo nahrá zvuk.
5. Aplikácia uloží súbor do MediaStore.

Stop, vypnutá obrazovka alebo zatvorená aplikácia: helper zastaví záznam a všetko uvoľní. Aplikácia nemá internet, reklamy a nikdy nevolá `su`. Komunikuje s helperom cez lokálny socket a helper prijíma len nainštalovanú aplikáciu.

## Ako funguje root

1. Odomkneš bootloader: vymaže to všetky dáta telefónu.
2. Nainštaluješ Magisk záplatovaním boot image.
3. Nainštaluješ modul Why1Time (cez inštalátor alebo aplikáciu Magisk).
4. Pri každom štarte `service.sh` beží ako root, spustí helper cez `su 1000 -c ...` a skončí.
5. Helper overí, že má UID 1000, a odmietne akékoľvek iné UID.

Žiadny root proces nezostane bežať. Magisk je systemless: systémová partícia sa nemení a politika SELinux sa nedotýka.

## Funkcie

### Záznam

| Funkcia | Čo robí | Súbor |
|---|---|---|
| Screenshot | PNG v plnom rozlíšení, aj okná `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 pri 30 fps, kvalita Natívna/75 %/50 %, so zvukom, keď je dostupný | `Movies/Why1Time` |
| Audio | M4A (AAC), len zvuk | `Music/Why1Time` |

### Zdroje zvuku

| Zdroj | Čo zachytáva |
|---|---|
| Automaticky (predvolené) | Sám vyberá medzi systémom, hovormi/VoIP a mikrofónom |
| Systém (médiá) | Videá, hlasové správy, hudbu |
| Hovory a VoIP | Telefónne hovory a WhatsApp/VoIP |
| Mikrofón | Mikrofón telefónu |

Zvuk systému a hovorov sa zachytáva aj pri hlasitosti médií 0; hlasitosť sa nemení.

### Ako otvoriť panel

| Spôsob | Použitie |
|---|---|
| Dlhé podržanie Recents | Podrž štvorcové tlačidlo 0,4 s. Krátky dotyk otvorí Recents. Len 3-tlačidlová navigácia. |
| Plávajúca bublina | Zapni v nastaveniach a ťukni na ňu. Presuň ju kamkoľvek. Pre gestovú navigáciu. |
| Dlaždica rýchleho nastavenia | Pridaj dlaždicu Why1Time. Otvorí panel alebo aplikáciu, keď je služba vypnutá. |
| Zobraziť prekrytie | Tlačidlo v aplikácii. Potrebuje zapnutú službu prístupnosti. |

### Panel a aplikácia

| Prvok | Čo robí |
|---|---|
| Sklenený panel | Screenshot, Video, Audio, Zastaviť všetko, Zavrieť; viditeľný stav počas nahrávania |
| Aplikácia — stav | Helper pripojený a verzia, prístupnosť zap./vyp., tlačidlá Prístupnosť a Zobraziť prekrytie |
| Rýchly záznam | Tie isté tlačidlá Screenshot, Video a Audio |
| Nastavenia | Zdroj zvuku, kvalita videa, plávajúca bublina |
| Posledné záznamy a Info | Zoznam posledných súborov; verzia aplikácie/helpera, licencia Unlicense, bez sledovania |

Súbory sa volajú `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Log helpera je v `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Výhody

- Zachytáva okná `FLAG_SECURE`, napríklad fotky a videá WhatsApp view-once.
- Zachytáva systémový zvuk a hovory/VoIP aj pri hlasitosti 0.
- Žiadne oprávnenie na internet, žiadne reklamy, žiadna telemetria.
- Aplikácia nemá root; root sa použije len pri štarte na spustenie helpera.
- Magisk sa dá ľahko odstrániť: žiadne zmeny systémovej partície.

## Nevýhody a limity

- Vyžaduje Android 12+, odomknutý bootloader a Magisk.
- Odomknutie bootloadera vymaže dáta a môže pokaziť Play Integrity (banky, platby).
- Obsah DRM (Netflix a podobné) zostáva čierny.
- Statická obrazovka = jeden snímok videa; otáčanie počas záznamu nie je riešené.
- Niektoré testy na skutočnom telefóne s Magisk sú otvorené: štart modulu, WhatsApp view-once, skutočné hovory, zvuk VoIP, reproduktor počas hovoru.

## Riziká

- Root dáva plnú kontrolu nad telefónom: škodlivý modul alebo aplikácia môže čítať a meniť všetko.
- Odomknutý bootloader = menej bezpečný telefón pri strate alebo požičaní.
- Povolenie Shell pre ADB dáva root každému PC oprávnenému na ladenie USB.
- Záznamy nie sú šifrované a môžu obsahovať citlivé dáta.
- Odomknutý bootloader môže spôsobiť, že bankové aplikácie a OTA aktualizácie odmietnu fungovať.

## Ako všetko vrátiť

1. Spusť `uninstall-why1time.cmd` (Windows) alebo `uninstall-why1time.sh` (Linux/macOS) s pripojeným telefónom.
2. Alebo: odstráň modul Why1Time v Magisk, vypni "Why1Time overlay" v Prístupnosti a odinštaluj aplikáciu.
3. Reštartuj telefón: helper sa zastaví a modul zmizne.
4. Na odstránenie Magisk: obnov pôvodný boot image (záloha Magisk alebo firmware) a reštartuj.
5. Bootloader zostáva odomknutý; nové zamknutie znova vymaže dáta.

Zachytené súbory zostávajú v `Pictures/Why1Time`, `Movies/Why1Time` a `Music/Why1Time`. Modul žije len v `/data/adb/modules/why1time` (a v `modules_update` pred reštartom).

## Keď niečo zlyhá

- `Magisk was not found` → nainštaluj Magisk na telefón s odomknutým bootloaderom.
- `Root access was denied` → povoľ Shell v Magisk (Superuser, +).
- `Helper nepripojený` → skontroluj, že modul Why1Time je aktívny v Magisk, a reštartuj telefón.
- Čierne video alebo screenshot → obsah DRM.
- Inštalácia zlyhala → prečítaj `[ERROR]` a `[SOLUTION]` a postupuj podľa krokov.

## Ďalší krok

Otvor aplikáciu Why1Time a skontroluj, že hore je "Helper pripojený".
