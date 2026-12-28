# Why1Time — Felhasználói kézikönyv

Védett képernyő és hang rögzítése Android 12+ telefonon Magiskkel.

## Gyors indítás

1. Töltsd le a `Why1Time-installer-v*.zip` fájlt a Releases oldalról, és csomagold ki a számítógépen.
2. A telefonon kapcsold be a Fejlesztői beállításokat és az USB-hibakeresést, majd csatlakoztasd a géphez.
3. Magisk 31.1 vagy újabb: nyisd meg a Magisket, Superuser lap, koppints a + gombra és engedélyezd a Shellt. Régebbi Magisk: fogadd el a root-kérést.
4. Futtasd az `install-why1time.cmd` (Windows) vagy `install-why1time.sh` (Linux/macOS) fájlt.
5. Újraindítás után nyisd meg a Why1Time-ot, és ellenőrizd, hogy a helper csatlakozva van-e.

## Hogyan működik az app

| Rész | Mit tesz | Engedélyek |
|---|---|---|
| Why1Time app | Panel, beállítások, fájlok mentése | Normál app, root nélkül |
| Helper | Képernyő és hang rögzítése | Rendszerfelhasználó (UID 1000) |
| Magisk modul | Elindítja a helpert bootkor | Root néhány másodpercre |

Folyamat:

1. A helper gesztusra vagy az app parancsára vár.
2. Az app megnyitja az üveg panelt.
3. Válassz: Screenshot, Video vagy Audio.
4. A helper védett virtuális kijelzőt készít és/vagy hangot rögzít.
5. Az app elmenti a fájlt a MediaStore-ba.

Stop, kikapcsolt képernyő vagy bezárt app: a helper leállítja a rögzítést és mindent felszabadít. Az appnak nincs internete, reklámja, és sosem hívja a `su` parancsot. Lokális socketen beszél a helperrel, amely csak a telepített appot fogadja el.

## Hogyan működik a root

1. Feloldod a bootloadert: ez törli a telefon összes adatát.
2. Telepíted a Magisket a boot image módosításával.
3. Telepíted a Why1Time modult (telepítővel vagy a Magisk appból).
4. Minden indításkor a `service.sh` rootként fut, elindítja a helpert a `su 1000 -c ...` paranccsal, majd kilép.
5. A helper ellenőrzi, hogy UID 1000, és minden más UID-t elutasít.

Nem marad futó root folyamat. A Magisk systemless: a rendszerpartíció nem változik, a SELinux szabályzat érintetlen marad.

## Funkciók

### Rögzítés

| Funkció | Mit tesz | Fájl |
|---|---|---|
| Screenshot | PNG teljes felbontáson, `FLAG_SECURE` ablakokról is | `Pictures/Why1Time` |
| Video | H.264 MP4, 30 fps, Natív/75 %/50 % minőség, hanggal ha van | `Movies/Why1Time` |
| Audio | M4A (AAC), csak hang | `Music/Why1Time` |

### Hangforrások

| Forrás | Mit rögzít |
|---|---|
| Automatikus (alapértelmezett) | Maga választ rendszer, hívás/VoIP és mikrofon között |
| Rendszer (média) | Videók, hangüzenetek, zene |
| Hívások és VoIP | Telefonhívások és WhatsApp/VoIP |
| Mikrofon | A telefon mikrofonja |

A rendszer- és hívás hang akkor is rögzül, ha a médiahangerő 0; a hangerő nem változik.

### A panel megnyitása

| Mód | Használat |
|---|---|
| Hosszú nyomás a Recents gombon | Tartsd nyomva a négyzet gombot 0,4 s-ig. Rövid koppintás megnyitja a Recentset. Csak 3 gombos navigáció. |
| Lebegő buborék | Kapcsold be a beállításokban és koppints rá. Húzd bárhová. Gesztus navigációhoz. |
| Gyorsbeállítás csempe | Add hozzá a Why1Time csempét. Megnyitja a panelt, vagy az appot, ha a szolgáltatás ki van kapcsolva. |
| Overlay megjelenítése | Gomb az appban. Kell az aktív kisegítő szolgáltatás. |

### Panel és app

| Elem | Mit tesz |
|---|---|
| Üveg panel | Screenshot, Video, Audio, Mindent leállít, Bezár; látható állapot rögzítés közben |
| App — állapot | Helper csatlakozva és verzió, kisegítő be/ki, Kisegítő és Overlay megjelenítése gombok |
| Gyors rögzítés | Ugyanazok a Screenshot, Video és Audio gombok |
| Beállítások | Hangforrás, videó minőség, lebegő buborék |
| Legutóbbi rögzítések és Infó | Legutóbbi fájlok listája; app/helper verzió, Unlicense licenc, követés nélkül |

A fájlok neve `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. A helper naplója: `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Előnyök

- Rögzít `FLAG_SECURE` ablakokat, például WhatsApp view-once fotókat és videókat.
- Rögzíti a rendszer- és hívás/VoIP hangot 0 hangerőn is.
- Nincs internetengedély, reklám, telemetria.
- Az appnak nincs rootja; a root csak indításkor kell a helper elindításához.
- A Magisk könnyen eltávolítható: nincs változás a rendszerpartíción.

## Hátrányok és korlátok

- Kell Android 12+, feloldott bootloader és Magisk.
- A bootloader feloldása törli az adatokat, és elronthatja a Play Integrityt (bankok, fizetés).
- A DRM tartalom (Netflix és hasonlók) fekete marad.
- Álló képernyő = egyetlen videóképkocka; a forgatás rögzítés közben nem támogatott.
- Egyes ellenőrzések valódi Magisk telefonon még nyitottak: modul indítás, WhatsApp view-once, valódi hívások, VoIP hang, hangszóró hívás közben.

## Kockázatok

- A root teljes kontrollt ad a telefon felett: egy rosszindulatú modul vagy app mindent olvashat és módosíthat.
- Feloldott bootloader = kevésbé biztonságos telefon, ha elveszíted vagy kölcsönadod.
- Ha a Shellt engedélyezed az ADB-nek, minden USB-hibakeresésre jogosított gép rootot kap.
- A rögzítések nincsenek titkosítva, és érzékeny adatokat tartalmazhatnak.
- Feloldott bootloader miatt a banki appok és az OTA frissítések megtagadhatják a működést.

## Minden visszavonása

1. Futtasd az `uninstall-why1time.cmd` (Windows) vagy `uninstall-why1time.sh` (Linux/macOS) fájlt csatlakoztatott telefonnal.
2. Vagy: távolítsd el a Why1Time modult a Magiskből, kapcsold ki a "Why1Time overlay"-t a Kisegítőben, és töröld az appot.
3. Indítsd újra a telefont: a helper leáll, a modul eltűnik.
4. A Magisk eltávolításához: állítsd vissza az eredeti boot image-t (Magisk mentés vagy firmware), és indítsd újra.
5. A bootloader feloldva marad; újrazárása ismét törli az adatokat.

A rögzített fájlok a `Pictures/Why1Time`, `Movies/Why1Time` és `Music/Why1Time` mappákban maradnak. A modul csak a `/data/adb/modules/why1time` helyen van (és újraindítás előtt a `modules_update` mappában).

## Ha valami elromlik

- `Magisk was not found` → telepíts Magisket feloldott bootloaderű telefonra.
- `Root access was denied` → engedélyezd a Shellt a Magiskben (Superuser, +).
- `Helper nincs csatlakozva` → ellenőrizd, hogy a Why1Time modul aktív-e a Magiskben, és indítsd újra.
- Fekete videó vagy képernyőkép → DRM tartalom.
- A telepítés sikertelen → olvasd el az `[ERROR]` és `[SOLUTION]` üzenetet, és kövesd a lépéseket.

## Következő lépés

Nyisd meg a Why1Time appot, és ellenőrizd, hogy felül a "Helper csatlakozva" felirat látszik-e.
