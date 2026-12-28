# Why1Time — Uživatelský manuál

Zachytávání chráněné obrazovky a zvuku na telefonech s Androidem 12+ a Magisk.

## Rychlý start

1. Stáhni `Why1Time-installer-v*.zip` z Releases a rozbal ho na PC.
2. V telefonu zapni Možnosti pro vývojáře a ladění USB, pak ho připoj k PC.
3. Na Magisk 31.1 nebo novějším: otevři Magisk, záložka Superuser, klepni na + a zapni Shell. Na starším Magisk: potvrď žádost o root.
4. Spusť `install-why1time.cmd` (Windows) nebo `install-why1time.sh` (Linux/macOS).
5. Po restartu otevři Why1Time a zkontroluj, že helper je připojený.

## Jak aplikace funguje

| Část | Co dělá | Oprávnění |
|---|---|---|
| Aplikace Why1Time | Panel, nastavení, ukládá soubory | Běžná aplikace, bez root |
| Helper | Zachytává obrazovku a zvuk | Systémový uživatel (UID 1000) |
| Modul Magisk | Spouští helper při startu | Root na několik sekund |

Průběh:

1. Helper čeká na gesto nebo příkaz z aplikace.
2. Aplikace otevře skleněný panel.
3. Vyber Screenshot, Video nebo Audio.
4. Helper vytvoří zabezpečený virtuální displej a/nebo nahraje zvuk.
5. Aplikace uloží soubor do MediaStore.

Stop, vypnutá obrazovka nebo zavřená aplikace: helper zastaví záznam a vše uvolní. Aplikace nemá internet, reklamy a nikdy nevolá `su`. Komunikuje s helperem přes lokální socket a helper přijímá jen nainstalovanou aplikaci.

## Jak funguje root

1. Odemkneš bootloader: smaže to všechna data telefonu.
2. Nainstaluješ Magisk záplatováním boot image.
3. Nainstaluješ modul Why1Time (přes instalátor nebo aplikaci Magisk).
4. Při každém startu `service.sh` běží jako root, spustí helper přes `su 1000 -c ...` a skončí.
5. Helper ověří, že má UID 1000, a odmítne jakékoli jiné UID.

Žádný root proces nezůstane běžet. Magisk je systemless: systémová partition se nemění a politika SELinux se nedotýká.

## Funkce

### Záznam

| Funkce | Co dělá | Soubor |
|---|---|---|
| Screenshot | PNG v plném rozlišení, i okna `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 při 30 fps, kvalita Nativní/75 %/50 %, se zvukem, když je k dispozici | `Movies/Why1Time` |
| Audio | M4A (AAC), jen zvuk | `Music/Why1Time` |

### Zdroje zvuku

| Zdroj | Co zachytává |
|---|---|
| Automaticky (výchozí) | Sám vybírá mezi systémem, hovory/VoIP a mikrofonem |
| Systém (média) | Videa, hlasové zprávy, hudbu |
| Hovory a VoIP | Telefonní hovory a WhatsApp/VoIP |
| Mikrofon | Mikrofon telefonu |

Zvuk systému a hovorů se zachytává i při hlasitosti médií 0; hlasitost se nemění.

### Jak otevřít panel

| Způsob | Použití |
|---|---|
| Dlouhý stisk Recents | Podrž čtvercové tlačítko 0,4 s. Krátký dotyk otevře Recents. Jen 3tlačítková navigace. |
| Plovoucí bublina | Zapni v nastavení a klepni na ni. Přetáhni ji kamkoli. Pro gestovou navigaci. |
| Dlaždice rychlého nastavení | Přidej dlaždici Why1Time. Otevře panel, nebo aplikaci, když je služba vypnutá. |
| Zobrazit překryv | Tlačítko v aplikaci. Potřebuje zapnutou službu přístupnosti. |

### Panel a aplikace

| Prvek | Co dělá |
|---|---|
| Skleněný panel | Screenshot, Video, Audio, Zastavit vše, Zavřít; viditelný stav během záznamu |
| Aplikace — stav | Helper připojen a verze, přístupnost zap./vyp., tlačítka Přístupnost a Zobrazit překryv |
| Rychlý záznam | Stejná tlačítka Screenshot, Video a Audio |
| Nastavení | Zdroj zvuku, kvalita videa, plovoucí bublina |
| Poslední záznamy a Info | Seznam posledních souborů; verze aplikace/helperu, licence Unlicense, bez sledování |

Soubory se jmenují `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Log helperu je v `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Výhody

- Zachytává okna `FLAG_SECURE`, například fotky a videa WhatsApp view-once.
- Zachytává systémový zvuk a hovory/VoIP i při hlasitosti 0.
- Žádné oprávnění k internetu, žádné reklamy, žádná telemetrie.
- Aplikace nemá root; root se použije jen při startu ke spuštění helperu.
- Magisk lze snadno odstranit: žádné změny systémové partition.

## Nevýhody a limity

- Vyžaduje Android 12+, odemčený bootloader a Magisk.
- Odemčení bootloaderu smaže data a může rozbít Play Integrity (banky, platby).
- Obsah DRM (Netflix a podobné) zůstává černý.
- Statická obrazovka = jeden snímek videa; otáčení během záznamu není řešené.
- Některé testy na skutečném telefonu s Magisk jsou otevřené: start modulu, WhatsApp view-once, skutečné hovory, zvuk VoIP, reproduktor během hovoru.

## Rizika

- Root dává plnou kontrolu nad telefonem: škodlivý modul nebo aplikace může číst a měnit vše.
- Odemčený bootloader = méně bezpečný telefon při ztrátě nebo půjčení.
- Povolení Shell pro ADB dává root každému PC oprávněnému k ladění USB.
- Záznamy nejsou šifrované a mohou obsahovat citlivá data.
- Odemčený bootloader může způsobit, že bankovní aplikace a OTA aktualizace odmítnou fungovat.

## Jak vše vrátit

1. Spusť `uninstall-why1time.cmd` (Windows) nebo `uninstall-why1time.sh` (Linux/macOS) s připojeným telefonem.
2. Nebo: odstraň modul Why1Time v Magisk, vypni "Why1Time overlay" v Přístupnosti a odinstaluj aplikaci.
3. Restartuj telefon: helper se zastaví a modul zmizí.
4. Pro odstranění Magisk: obnov původní boot image (záloha Magisk nebo firmware) a restartuj.
5. Bootloader zůstává odemčený; nové zamčení znovu smaže data.

Zachycené soubory zůstávají v `Pictures/Why1Time`, `Movies/Why1Time` a `Music/Why1Time`. Modul žije jen v `/data/adb/modules/why1time` (a v `modules_update` před restartem).

## Když něco selže

- `Magisk was not found` → nainstaluj Magisk na telefon s odemčeným bootloaderem.
- `Root access was denied` → povol Shell v Magisk (Superuser, +).
- `Helper nepřipojen` → zkontroluj, že modul Why1Time je aktivní v Magisk, a restartuj telefon.
- Černé video nebo screenshot → obsah DRM.
- Instalace selhala → přečti `[ERROR]` a `[SOLUTION]` a postupuj podle kroků.

## Další krok

Otevři aplikaci Why1Time a zkontroluj, že nahoře je "Helper připojen".
