# Why1Time — Manual d'usuari

Captura pantalla i àudio protegits en Android 12+ amb Magisk.

## Inici ràpid

1. Descarrega `Why1Time-installer-v*.zip` de Releases i extreu-lo al PC.
2. Al telèfon activa Opcions de desenvolupador i depuració USB, i connecta'l al PC.
3. A Magisk 31.1 o més nou: obre Magisk, pestanya Superuser, toca + i activa Shell. A Magisk més antic: aprova la sol·licitud de root.
4. Executa `install-why1time.cmd` (Windows) o `install-why1time.sh` (Linux/macOS).
5. Després de reiniciar, obre Why1Time i comprova que el helper està connectat.

## Com funciona l'app

| Part | Què fa | Permisos |
|---|---|---|
| App Why1Time | Panell, ajustos, desa els fitxers | App normal, sense root |
| Helper | Captura pantalla i àudio | Usuari de sistema (UID 1000) |
| Mòdul Magisk | Inicia el helper en arrencar | Root durant uns segons |

Flux:

1. El helper espera un gest o una ordre de l'app.
2. L'app obre el panell de vidre.
3. Tria Screenshot, Video o Audio.
4. El helper crea una pantalla virtual segura i/o grava l'àudio.
5. L'app desa el fitxer a MediaStore.

Stop, pantalla apagada o app tancada: el helper atura la captura i allibera tot. L'app no té internet, ni anuncis, i mai crida `su`. Parla amb el helper per un socket local, i el helper només accepta l'app instal·lada.

## Com funciona el root

1. Desbloqueques el bootloader: això esborra totes les dades del telèfon.
2. Instal·les Magisk pedaçant la imatge d'arrencada.
3. Instal·les el mòdul Why1Time (des de l'instal·lador o l'app Magisk).
4. A cada arrencada, `service.sh` s'executa com a root, inicia el helper amb `su 1000 -c ...` i acaba.
5. El helper comprova que és UID 1000 i rebutja qualsevol altre UID.

Cap procés root no queda actiu. Magisk és systemless: la partició de sistema no canvia i la política SELinux no es toca.

## Funcions

### Captura

| Funció | Què fa | Fitxer |
|---|---|---|
| Screenshot | PNG a resolució completa, també finestres `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 a 30 fps, qualitat Nativa/75 %/50 %, amb àudio si hi és | `Movies/Why1Time` |
| Audio | M4A (AAC), només so | `Music/Why1Time` |

### Fonts d'àudio

| Font | Què captura |
|---|---|
| Automàtica (per defecte) | Tria sola entre sistema, trucades/VoIP i micròfon |
| Sistema (mitjans) | Vídeos, missatges de veu, música |
| Trucades i VoIP | Trucades telefòniques i WhatsApp/VoIP |
| Micròfon | El micròfon del telèfon |

L'àudio de sistema i de trucades es captura també amb el volum multimèdia a 0; el volum no canvia.

### Com obrir el panell

| Manera | Ús |
|---|---|
| Pulsació llarga a Recents | Mantén premut el botó quadrat 0,4 s. Un toc curt obre Recents. Només navegació de 3 botons. |
| Bombolla flotant | Activa-la als ajustos i toca-la. Arrossega-la on vulguis. Per a navegació per gestos. |
| Rajola d'ajustos ràpids | Afegeix la rajola Why1Time. Obre el panell o l'app si el servei està apagat. |
| Mostra la superposició | Botó a l'app. Cal el servei d'accessibilitat actiu. |

### Panell i app

| Element | Què fa |
|---|---|
| Panell de vidre | Screenshot, Video, Audio, Atura-ho tot, Tanca; estat visible durant la gravació |
| App — estat | Helper connectat i versió, accessibilitat on/off, botons Accessibilitat i Mostra la superposició |
| Captura ràpida | Els mateixos botons Screenshot, Video i Audio |
| Ajustos | Font d'àudio, qualitat de vídeo, bombolla flotant |
| Captures recents i Info | Llista dels fitxers recents; versió app/helper, llicència Unlicense, sense seguiment |

Els fitxers es diuen `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. El registre del helper és a `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Avantatges

- Captura finestres `FLAG_SECURE`, com les fotos i vídeos view-once de WhatsApp.
- Captura àudio de sistema i de trucades/VoIP també amb el volum a 0.
- Sense permís d'internet, sense anuncis, sense telemetria.
- L'app no té root; el root només es fa servir en arrencar per iniciar el helper.
- Magisk és fàcil de treure: cap canvi a la partició de sistema.

## Desavantatges i límits

- Cal Android 12+, bootloader desbloquejat i Magisk.
- Desbloquejar el bootloader esborra les dades i pot trencar Play Integrity (bancs, pagaments).
- El contingut DRM (Netflix i similars) queda negre.
- Pantalla quieta = un sol fotograma de vídeo; la rotació durant la captura no es gestiona.
- Algunes proves en un telèfon Magisk real encara són obertes: arrencada del mòdul, WhatsApp view-once, trucades reals, àudio VoIP, altaveu durant una trucada.

## Riscos

- El root dóna control total del telèfon: un mòdul o una app maliciosa pot llegir i canviar-ho tot.
- Bootloader desbloquejat = telèfon menys segur si el perds o el deixes.
- Donar Shell a l'ADB dóna root a qualsevol PC autoritzat per a la depuració USB.
- Les captures no estan xifrades i poden contenir dades sensibles.
- Un bootloader desbloquejat pot fer que les apps bancàries i les actualitzacions OTA es neguin a funcionar.

## Reversibilitat

1. Executa `uninstall-why1time.cmd` (Windows) o `uninstall-why1time.sh` (Linux/macOS) amb el telèfon connectat.
2. O: elimina el mòdul Why1Time a Magisk, apaga "Why1Time overlay" a Accessibilitat i desinstal·la l'app.
3. Reinicia el telèfon: el helper s'atura i el mòdul desapareix.
4. Per treure Magisk: restaura la imatge d'arrencada original (còpia de Magisk o firmware) i reinicia.
5. El bootloader continua desbloquejat; tornar-lo a bloquejar esborra les dades una altra vegada.

Les captures queden a `Pictures/Why1Time`, `Movies/Why1Time` i `Music/Why1Time`. El mòdul viu només a `/data/adb/modules/why1time` (i a `modules_update` abans de reiniciar).

## Si alguna cosa falla

- `Magisk was not found` → instal·la Magisk en un telèfon amb bootloader desbloquejat.
- `Root access was denied` → permet Shell a Magisk (Superuser, +).
- `Helper no connectat` → comprova que el mòdul Why1Time està actiu a Magisk i reinicia.
- Vídeo o captura negre → contingut DRM.
- Instal·lació fallida → llegeix `[ERROR]` i `[SOLUTION]` i segueix els passos.

## Següent pas

Obre l'app Why1Time i comprova que a dalt hi ha "Helper connectat".
