# Why1Time — Design

Data: 2026-12-21
Stato: approvato dall'Owner il 2026-12-21. Aggiornato il 2026-12-23: root confermata necessaria; serve un secondo dispositivo con bootloader sbloccabile. Prossimo passo: piano di implementazione.

## 1. Intent e perché

L'Owner vuole un'app Android che catturi screenshot, video dello schermo e audio anche dove Android li blocca (esempio whatsapp): finestre con `FLAG_SECURE` (che nelle catture normali appaiono nere) e audio protetto (riproduzione di sistema, chiamate, VoIP). La cattura parte solo su richiesta, da un overlay che appare tenendo premuto il tasto quadrato (Recents) della barra di navigazione. UI in stile Apple / vetro. Licenza Unlicense. Nome **Why1Time**, package **`com.piboh.why1time`**. Deve essere installabile con un click da altri utenti su dispositivi rootati.

## 2. Obiettivi

- Screenshot PNG, video MP4 (H.264 + AAC), audio M4A dello schermo intero, comprese le finestre `FLAG_SECURE`.
- Audio completo: riproduzione multimediale, microfono, chiamate, VoIP. Assunzione: l'Owner vuole tutti e quattro.
- Trigger: pressione lunga sul tasto quadrato (Recents) apre un overlay di accessibilità; il tap breve apre Recents come sempre. Fallback per navigazione a gesti: bolla flottante, tile Quick Settings, rilevamento schermata Recents.
- App con UID normale, nessun root concesso all'app; UI Compose in stile Apple / glassmorphism.
- Salvataggio in MediaStore (`Pictures/Why1Time`, `Movies/Why1Time`, `Music/Why1Time` o `Recordings/Why1Time`) senza permessi di storage.
- Installazione 1 click: script su PC con adb + root (KernelSU o APatch, non Magisk).
- Android 12+ (minSdk 31), target Android 14 (targetSdk 34).

### 2.1 Casi concreti e verifica visibile

Casi indicati dall'Owner (2026-12-21):
- **Foto e video WhatsApp view-once:** WhatsApp mette `FLAG_SECURE` (0x2000) sulla finestra del viewer; lo screenshot normale resta nero. Why1Time cattura dal display virtuale sicuro e mostra il contenuto reale.
- **Audio WhatsApp view-once:** è una normale riproduzione audio di sistema; si cattura con la sorgente di riproduzione (e la finestra del viewer è comunque `FLAG_SECURE`). WhatsApp stesso conferma che il registratore di schermo cattura l'audio dei messaggi view-once.
- **Chiamate:** telefoniche (`VOICE_CALL` / uplink / downlink) e WhatsApp/VoIP (usage `USAGE_VOICE_COMMUNICATION`).

Verifica: dal 2026-12-23 l'Owner non richiede test a schermo; M0 gira anche headless (`-no-window`). Gli output e i log di M0 vanno in `.ignore/m0/out/`. L'emulatore non può accedere a WhatsApp e non ha SIM per le chiamate cellulari: in M0 i casi si riproducono con un'app di test locale (stessa condizione Android: activity `FLAG_SECURE` con immagine, player audio `FLAG_SECURE`, riproduzione con usage `USAGE_VOICE_COMMUNICATION`). La prova con WhatsApp reale e chiamate reali richiede un dispositivo rootato fisico.

## 3. Non-obiettivi e anti-obiettivi

Non-obiettivi:
- Contenuti DRM/protetti (`USAGE_PROTECTED_CONTENT`, streaming tipo Netflix): possono restare neri; fuori scope.
- Cattura multi-display, editing media, cloud/sync, desktop.
- Pubblicazione sul Play Store: la policy vieta le app che aggirano `FLAG_SECURE`. Distribuzione: GitHub Releases / F-Droid / Obtainium.

Anti-obiettivi (se accadono, il progetto fallisce):
- App con permessi root o chiamate `su` dall'app.
- Processo root persistente; hook in `system_server`; Zygisk; LSPosed; patch di partizioni di sistema.
- Comandi shell o accesso a file arbitrari esposti dal helper.
- Traffico di rete esterno, telemetria, pubblicità.
- Cattura in background senza overlay/indicatore visibile.
- Codice GPL/AGPL copiato; dati personali in `MEMORY.md`.

## 4. Vincoli

Dall'Owner:
- Niente Magisk. Root solo tramite KernelSU o APatch.
- Root molto limitata: non deve andare oltre lo scopo della cattura.
- Il telefono quotidiano ha bootloader bloccato e non si tocca: niente root, niente wipe. Lo sviluppo e i test girano su emulatore Android 14 rootato.
- La root richiede il bootloader sbloccato (patch dell'immagine di boot per KernelSU/APatch; nessuna ROM custom, nessun bootloader custom). Lo sblocco cancella i dati e rompe Play Integrity/banking. Per questo serve un secondo dispositivo dedicato con bootloader sbloccabile; il telefono quotidiano resta intatto.
- Attivazione solo su richiesta; un click per altri utenti.
- Esclusi CVE-2025-32322 e HDMI/camera esterna.
- Unlicense; niente codice GPL/AGPL.

Tecnici (Android 14, verificati su AOSP `android-14.0.0_r1`):
- `CAPTURE_SECURE_VIDEO_OUTPUT` e `CAPTURE_BLACKOUT_CONTENT` sono `signature`: shell (UID 2000) e app normali non catturano `FLAG_SECURE`.
- `DisplayManagerService.createVirtualDisplayInternal` salta i controlli `VIRTUAL_DISPLAY_FLAG_SECURE`/`AUTO_MIRROR` quando `callingUid == SYSTEM_UID` (UID 1000). `validatePackageName` richiede che `packageName` appartenga all'UID chiamante: per UID 1000 va usato `"android"`.
- `SurfaceFlinger.createDisplay` accetta display sicuri solo da `AID_SYSTEM` o `AID_GRAPHICS`.
- `MediaProjection` non serve: `canProjectSecureVideo()` in A14 restituisce sempre `false`.
- La cattura diretta di layer sicuri (`SurfaceFlinger::renderScreenImpl`) richiede `CAPTURE_BLACKOUT_CONTENT` (UID 1000/AID_SYSTEM la ottiene via bypass), ma il percorso scelto è il display virtuale sicuro.

## 5. Approcci considerati

- **A — Shizuku / ADB shell (UID 2000).** Audio sì, schermo `FLAG_SECURE` no: mancano `CAPTURE_SECURE_VIDEO_OUTPUT` e `CAPTURE_BLACKOUT_CONTENT`. Scartato dopo analisi AOSP e permessi reali.
- **B — Root + LSPosed/Zygisk o patch `services.jar`.** Rimuove `FLAG_SECURE`, ma hook nel sistema, footprint grande, moduli esistenti GPL/AGPL, root comunque necessario. Scartato per il vincolo "root limitato" e per la licenza.
- **C — Modulo root + helper UID 1000 + app UID normale.** Scelto dall'Owner il 2026-12-21. Il modulo (KernelSU/APatch) avvia un helper che scende a UID 1000 (`AID_SYSTEM`); l'helper crea un display virtuale sicuro e registra l'audio; l'app resta un'app normale e parla con l'helper via socket locale.

### 5.1 Perché la root è necessaria (confermato il 2026-12-23)

Domanda dell'Owner: "la root è proprio necessaria? perché io non voglio usare custom bootloader". Risposta: sì, per l'app completa. `FLAG_SECURE` e l'audio di chiamate/VoIP sono protetti da permessi `signature` che Android concede solo al sistema (UID 1000). Un'app normale e Shizuku (UID shell 2000) non li hanno; i servizi di accessibilità non aggirano `FLAG_SECURE`. Anche il trigger con pressione lunga su Recents richiede `MONITOR_INPUT`, non concesso a shell.

| Funzione | Con root (helper UID 1000) | Senza root (app normale o Shizuku) |
|---|---|---|
| Schermo normale | sì | sì (`MediaProjection`) |
| Finestre `FLAG_SECURE` (foto/video view-once) | sì | no, viene nero |
| Audio media (video, vocale view-once) | sì | parziale: solo se l'app non blocca la cattura, da verificare |
| Audio chiamate telefoniche / VoIP | sì | no |
| Microfono | sì | sì |
| Pressione lunga su Recents | sì | no; fallback bolla, tile o notifica |

La variante senza root sarebbe un normale registratore di schermo e non copre i casi concreti del §2.1: resta fuori scope. La strada C resta quindi la scelta. La root non richiede un bootloader custom né una ROM custom: richiede lo sblocco del bootloader per installare KernelSU/APatch, con wipe dei dati e perdita di Play Integrity. L'Owner non sblocca il telefono quotidiano: lo sviluppo, i test reali e l'uso dell'app completa richiedono un secondo dispositivo con bootloader sbloccabile.

## 6. Architettura

Componenti:

| Componente | UID | Ruolo |
|---|---|---|
| App `Why1Time` | UID app (normale) | UI, overlay di accessibilità, salvataggio in MediaStore |
| Helper | 1000 (`AID_SYSTEM`) | Trigger input, display virtuale sicuro, ImageReader/MediaCodec/AudioRecord, socket |
| Modulo + `service.sh` | 0 solo all'avvio | Avvia l'helper e termina |

Flusso:
1. L'helper (UID 1000) osserva l'input sulla barra di navigazione.
2. Pressione lunga sul tasto quadrato → l'helper avvisa l'app via socket.
3. L'app, tramite il suo `AccessibilityService`, mostra l'overlay vetro (`TYPE_ACCESSIBILITY_OVERLAY`).
4. L'utente sceglie Screenshot, Video o Audio.
5. L'helper crea display virtuale sicuro e/o `AudioRecord`, e invia i dati all'app sul socket.
6. L'app scrive in MediaStore.
7. Stop, schermo spento o morte dell'app → l'helper rilascia display, codec, `AudioRecord` e buffer.

## 7. Confine di privilegio (root limitato)

- **UID 0 compare solo in due punti:** (1) lo script di installazione copia i file del modulo in `/data/adb/modules/why1time/` e imposta i permessi; (2) `service.sh` all'avvio lancia l'helper e termina. Nessun processo root resta attivo. Nessuna modifica a partizioni di sistema. Nessuna modifica alla SELinux policy: se M0 dimostra che serve, ci si ferma e si chiede all'Owner.
- **Helper (UID 1000):** dopo l'avvio scende in modo permanente a UID/GID 1000 (verifica: `/proc/self/status` con `Uid`/`Gid` tutti 1000, nessun saved root). Superficie chiusa:
  - `HELLO` (versione, stato)
  - `CAPTURE_SCREENSHOT`
  - `START_VIDEO` / `STOP_VIDEO`
  - `START_AUDIO` / `STOP_AUDIO` (con sorgente)
  - eventi in uscita: `RECENTS_LONG_PRESS`, stato sessione, errore
  - Nessun comando shell, nessun percorso di file arbitrario, nessun accesso di rete.
  - Ogni richiesta è validata; comando sconosciuto o peer non valido → chiusura connessione (fail closed).
- **Autenticazione IPC:** il peer deve avere l'UID dell'app e il pacchetto `com.piboh.why1time` con l'hash del certificato di firma atteso. Solo il socket locale, nessun listener di rete esterno.
- **Dati:** l'helper non scrive su disco; manda i dati all'app sul socket (o riceve dall'app il file descriptor MediaStore per il muxer). Solo l'app scrive i media.
- **Input:** l'helper guarda solo la zona del tasto Recents per il long-press; ogni altro evento è scartato subito, nessun log dei tasti.
- **App:** UID normale, nessun `su`. Nessun permesso `INTERNET` se il socket astratto funziona; se M0 richiede il fallback TCP su loopback, l'app avrà `INTERNET` solo per `127.0.0.1` con token casuale per sessione, e nessun client HTTP.
- **Fine sessione:** stop esplicito, schermo spento, disconnessione o morte dell'app; timeout di sicurezza per sessione video/audio.

## 8. Attivazione e UI

- **Trigger:** monitor input dell'helper (permesso `MONITOR_INPUT`, concesso a UID 1000). Pressione nella zona del tasto quadrato tenuta ≥ 400 ms. Prima della soglia gli eventi passano (il tap breve apre Recents); dopo la soglia l'helper consuma gli eventi fino al rilascio, così Recents non si apre.
- **Fallback:** se la barra è a gesti, niente tasto quadrato: bolla flottante trascinabile (`SYSTEM_ALERT_WINDOW`) e tile Quick Settings; overlay proposto anche quando si rileva la schermata Recents.
- **Overlay:** pannello vetro scuro (blur dietro via `FLAG_BLUR_BEHIND`/RenderEffect dove supportato), pulsanti Screenshot / Video / Audio / Stop, timer, indicatore visibile di registrazione in corso.
- **App:** schermata Home (stato helper/modulo, ultime catture, pulsanti cattura), Impostazioni (sorgente audio, microfono sì/no, risoluzione/fps), Info (versione helper/modulo, licenza Unlicense).
- **Lingua UI:** italiano e inglese (default italiano).
- **Nomi file:** `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`.
- **Logo e icone:** `logo.png` nella radice del repository è il logo ufficiale dell'app e l'unica sorgente delle icone. Tutti gli `ic_launcher` (mipmap mdpi–xxxhdpi, varianti rotonde, foreground adattivo) si generano da `logo.png` con `tools/generate_launcher_icons.py`; copia del master in `app/src/main/res/drawable-nodpi/logo.png` per l'uso in-app.

## 9. Cattura

- **Display virtuale (helper UID 1000, package `"android"`):** `DisplayManager` con flag `VIRTUAL_DISPLAY_FLAG_PUBLIC | VIRTUAL_DISPLAY_FLAG_SECURE` (PUBLIC aggiunge `AUTO_MIRROR`), stessa risoluzione e densità dello schermo reale. Superficie di uscita: `ImageReader` per screenshot, input surface di `MediaCodec` per video.
- **Screenshot:** crea display, attende i primi frame, codifica PNG, invia all'app, rilascia.
- **Video:** H.264 (Surface input), 30 fps (60 come opzione), bitrate ~8 Mbps a 1080p, AAC 48 kHz stereo; `MediaMuxer` scrive sul file descriptor MediaStore passato dall'app (via `SCM_RIGHTS` sul socket Unix). Se il passaggio di FD non funziona, M0 decide il fallback prima di costruire.
- **Audio:** `AudioRecord`:
  - riproduzione di sistema: `REMOTE_SUBMIX` / playback capture;
  - microfono: `MIC`;
  - chiamate: `VOICE_CALL` / `VOICE_UPLINK` / `VOICE_DOWNLINK`;
  - VoIP: cattura di `USAGE_VOICE_COMMUNICATION`.
  Lo speaker deve restare udibile: mix audio RENDER/LOOPBACK con `MODIFY_AUDIO_ROUTING`; se non riesce, fallback con device mutato durante la cattura e avviso in UI.
- **Sorgente audio non disponibile:** il video parte senza audio con avviso; l'audio da solo dà errore.
- **DRM/protected buffers:** non garantiti (non-obiettivo).

## 10. Modulo e installazione

- **Modulo (per KernelSU/APatch, senza Magisk):** usa lo stesso formato file dei moduli Magisk (`module.prop`, `service.sh`) perché KernelSU e APatch lo accettano; Magisk non è richiesto né supportato. File: `module.prop`, `service.sh`, `helper/why1time-helper.jar` (dex). `service.sh` lancia l'helper droppando a UID 1000 e termina; niente `post-fs-data.sh` se non serve.
- **Script di installazione (1 click):** `install-why1time.cmd` (Windows) e `install-why1time.sh` (Linux/macOS):
  1. controlla device adb collegato e sbloccato;
  2. `adb install -r Why1Time.apk`;
  3. copia il modulo in `/data/local/tmp`, esegue copia in `/data/adb/modules/why1time/` via `su` (una sola conferma nel manager KernelSU/APatch), imposta permessi;
  4. abilita il servizio di accessibilità (`settings put secure enabled_accessibility_services ...`), concede l'overlay (`appops set com.piboh.why1time SYSTEM_ALERT_WINDOW allow`);
  5. riavvia, attende il device, controlla che l'helper risponda.
- **Disinstallazione:** `uninstall-why1time` rimuove modulo, disabilita accessibilità, disinstalla l'app.
- **Release:** GitHub Releases con APK, zip modulo, script; versione app e helper con handshake (`HELLO`); mismatch → invito a reinstallare il modulo.

## 11. Struttura del progetto e build (pianificata)

- `app/` — Gradle Android, Kotlin + Jetpack Compose, namespace e applicationId `com.piboh.why1time`, minSdk 31, target/compile 34.
- `helper/` — Java puro (niente AndroidX), compilato con `javac` contro `android.jar` e convertito in dex con `d8`; un solo artefatto valido su emulatore x86_64 e dispositivi arm64.
- `module/` — template modulo + `service.sh`.
- `install/` — script di installazione e disinstallazione.
- `LICENSE` — Unlicense; `README.md`.
- Build: Gradle wrapper; target `dist` produce APK, zip modulo e script nella cartella di rilascio.
- Test: unit test per logica pura (protocollo, nomi file, manifest modulo); verifica manuale/integrata su emulatore per la cattura.

## 12. Test e verifica — spike M0 prima del prodotto

Ambiente: emulatore Android 14 x86_64 nell'SDK (immagine AOSP/userdebug, root con `adb root`). Dal 2026-12-23 l'Owner non richiede test a schermo: l'emulatore può girare headless (`-no-window`). Il telefono dell'Owner resta intatto.

App di test in `.ignore/m0/target/` (non spedita): activity `FLAG_SECURE` con un'immagine, player audio `FLAG_SECURE` e riproduzione con usage `USAGE_VOICE_COMMUNICATION` (VoIP), per riprodurre i casi dell'Owner a livello di sistema operativo. Output e log in `.ignore/m0/out/`.

Spike usa-e-getta in `.ignore/m0/` (non entra nel prodotto). Deve dimostrare:
1. Helper `app_process` avviato da root, droppato a UID 1000, con package `"android"`.
2. Display virtuale sicuro che specchia un'app di test con `FLAG_SECURE`: `ImageReader` restituisce i pixel veri (non neri); `MediaCodec` H.264 funziona.
3. Audio sotto UID 1000: `REMOTE_SUBMIX`, `VOICE_CALL`, `MIC`, VoIP; speaker ancora udibile con `MODIFY_AUDIO_ROUTING`.
4. Monitor input UID 1000: long-press sul tasto Recents rilevato, tap breve passa; overlay di accessibilità visibile; IPC app↔helper e passaggio FD funzionano con SELinux (socket Unix astratto preferito; fallback loopback con token + `INTERNET`).
5. Schermo spento / app terminata → l'helper ferma la cattura e rilascia tutto.

Limiti dichiarati:
- L'installazione tramite modulo KernelSU/APatch e il contesto SELinux di `service.sh` vanno provati su un dispositivo rooted reale, oggi non disponibile. L'emulatore verifica la logica (helper UID 1000 lanciato da root) ma non il modulo manager.
- Contenuti DRM non testati (fuori scope).

### 12.1 Esiti dello spike M0 (2026-12-23, emulatore headless)

Tutto in `.ignore/m0/`; artefatti e log in `.ignore/m0/out/`. App di test `com.piboh.why1time.target` (viewer `FLAG_SECURE` animato, toni 440 Hz `USAGE_MEDIA` e 880 Hz `USAGE_VOICE_COMMUNICATION`), app di controllo `com.piboh.why1time.control` (AccessibilityService + overlay vetro + client socket), helper `com.piboh.why1time.helper.Main` avviato con `su 1000` (`app_process`).

1. **Helper UID 1000:** confermato. `/proc/self/status` ha Uid/Gid 1000 su tutte le colonne, gruppi ereditati, SELinux `u:r:su:s0`; display virtuale con owner `android (uid 1000)`. Package `"android"` accettato da `validatePackageName`.
2. **Schermo sicuro:** confermato. Display virtuale `PUBLIC|SECURE` 1080x2400 via `DisplayManagerGlobal.createVirtualDisplay` con `VirtualDisplayConfig` (riflessione) e `Context` finto con package `"android"`; `ImageReader` RGBA restituisce i pixel veri dell'app `FLAG_SECURE` (normale `screencap` resta nero). H.264: `MediaCodec` `c2.android.avc.encoder` + `MediaMuxer` produce MP4 540x1200, 61 frame in 3,8 s; il frame estratto con decoder mostra il contenuto reale.
   - Nota: SurfaceFlinger manda frame al display virtuale solo quando c'è danno; una schermata statica produce 1 solo frame. Su schermo reale il contenuto cambia; per test statici serve un redraw o un frame pump.
3. **Audio UID 1000:** confermato con riserve.
   - `REMOTE_SUBMIX` cattura il tono media 440 Hz (44100 Hz mono, picco 271, RMS ~190; livello basso sull'emulatore, frequenza esatta 440 Hz).
   - `VOICE_CALL` cattura il tono VoIP `USAGE_VOICE_COMMUNICATION` (picco 32751, RMS ~11700; sull'emulatore la frequenza misurata è ~619 Hz invece di 880 Hz e il segnale si azzera dopo ~0,5 s: la pipeline voce dell'emulatore altera il tono; serve hardware reale per la fedeltà).
   - `REMOTE_SUBMIX` non vede il tono `USAGE_VOICE_COMMUNICATION` (resta a 0): il percorso VoIP/chiamate è `VOICE_CALL`.
   - `MIC` e `VOICE_COMMUNICATION` si aprono e registrano (livello quasi nullo senza microfono fisico).
   - **Non verificato:** speaker ancora udibile durante la cattura con mix RENDER/LOOPBACK (`MODIFY_AUDIO_ROUTING`). Da provare su dispositivo reale.
4. **Trigger, overlay, IPC, FD:** confermato.
   - `InputManagerGlobal.monitorGestureInput` (permesso `MONITOR_INPUT`, riflessione + stub di compilazione per `InputMonitor`/`InputChannel`/`InputEventReceiver`) riceve i tocchi del tasto Recents. Tap breve (< 400 ms) passa e apre Recents; pressione lunga (≥ 400 ms) chiama `pilferPointers()` a ~405–421 ms, il tasto non apre Recents e l'evento `RECENTS_LONG_PRESS` arriva all'app.
   - Overlay `TYPE_ACCESSIBILITY_OVERLAY` creato dall'AccessibilityService: visibile sopra l'app `FLAG_SECURE`, pannello vetro con pulsanti SCREENSHOT/AUDIO/STOP/CHIUDI. `uiautomator dump` ricrea il servizio di accessibilità e rimuove l'overlay: non usarlo nei test.
   - IPC: socket Unix **astratto** (`LocalServerSocket("why1time-m0")`, namespace ABSTRACT) funziona con SELinux **Enforcing**: l'app `untrusted_app` (UID 10142) si connette al helper `u:r:su:s0` (UID 1000) senza negazioni AVC. Autenticazione peer con `getPeerCredentials().getUid()` (UID atteso; gli altri vengono rifiutati). Fallback TCP loopback + `INTERNET` non necessario.
   - Passaggio FD: `LocalSocket.setFileDescriptorsForSend` (app) → `getAncillaryFileDescriptors` (helper) funziona. L'app crea la voce MediaStore in `Pictures/Why1Time`, passa il FD, il helper scrive il PNG direttamente nel FD, l'app finalizza `IS_PENDING=0`; file `Why1Time_m0_20261223_212524.png` (125814 byte) con contenuto reale e overlay visibili.
   - Comandi provati: `PING`, `SCREENSHOT` con FD, `START_AUDIO`/`STOP_AUDIO`, `STOP_ALL`, eventi `RECENTS_LONG_PRESS`/`SCREEN_OFF`.
5. **Cleanup:** confermato. STOP audio ferma e rilascia `AudioRecord` (`AUDIO_STOPPED bytes=…`). Schermo spento (`KEYCODE_POWER`): il helper legge `IPowerManager.isInteractive()` (riflessione), invia `EVENT SCREEN_OFF`, ferma l'audio, chiude socket/monitor ed esce (`SERVE_SHUTDOWN SCREEN_OFF`, `AUDIO_RELEASED`, `HELPER_EXIT 0`); l'app nasconde l'overlay. App terminata (`am force-stop`): EOF sul socket, il helper ferma l'audio, rilascia tutto ed esce (`PEER_CLOSED`, `AUDIO_RELEASED bytes=197538`, `HELPER_EXIT 0`); nessun processo `app_process` residuo.

Limiti M0: niente WhatsApp reale né SIM; modulo KernelSU/APatch e `service.sh` da provare su hardware; il contesto SELinux del helper su KernelSU/APatch può differire da `u:r:su:s0`; l'audio VoIP e l'udibilità dello speaker vanno riverificati su hardware reale.

## 13. Cosa resta al builder

- Trasporto IPC esatto (socket astratto → fallback loopback) e meccanica di drop UID/SELinux: decisi da M0.
- Parametri encoder, limiti di durata, gestione errori/riconnessione.
- Dettagli visivi della UI vetro.
- Aggiornamento modulo/app e log (`logcat -s Why1Time`).
- Piano di implementazione tramite la skill `writing-plans` dopo l'approvazione.

## 14. Rischi

- SELinux o KernelSU/APatch possono richiedere passi in più per l'helper UID 1000; se servono modifiche a policy o root più ampio, il lavoro si ferma e si chiede all'Owner.
- Nessun dispositivo rooted reale disponibile: il modulo KernelSU/APatch resta da verificare su hardware.
- Questo documento è una bozza finché l'Owner non la approva.
