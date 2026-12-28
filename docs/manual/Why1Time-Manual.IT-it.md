# Why1Time — Manuale utente

Cattura schermo e audio protetti su Android 12+ con Magisk.

## Avvio rapido

1. Scarica `Why1Time-installer-v*.zip` dalle Release e estrailo sul PC.
2. Sul telefono attiva Opzioni sviluppatore e debug USB, poi collegalo al PC.
3. Su Magisk 31.1 o più recente: apri Magisk, scheda Superuser, tocca + e attiva Shell. Su Magisk più vecchio: approva la richiesta di root.
4. Avvia `install-why1time.cmd` (Windows) o `install-why1time.sh` (Linux/macOS).
5. Dopo il riavvio apri Why1Time e controlla che l'helper sia connesso.

## Come funziona l'app

| Parte | Cosa fa | Permessi |
|---|---|---|
| App Why1Time | Pannello, impostazioni, salva i file | App normale, senza root |
| Helper | Cattura schermo e audio | Utente di sistema (UID 1000) |
| Modulo Magisk | Avvia l'helper all'accensione | Root per pochi secondi |

Flusso:

1. L'helper aspetta un gesto o un comando dell'app.
2. L'app apre il pannello di vetro.
3. Scegli Screenshot, Video o Audio.
4. L'helper crea un display virtuale sicuro e/o registra l'audio.
5. L'app salva il file in MediaStore.

Stop, schermo spento o app chiusa: l'helper ferma la cattura e rilascia tutto. L'app non ha internet, non ha pubblicità e non chiama `su`. Parla con l'helper su un socket locale, e l'helper accetta solo l'app installata.

## Come funziona il root

1. Sblocchi il bootloader: cancella tutti i dati del telefono.
2. Installi Magisk con la patch dell'immagine di boot.
3. Installi il modulo Why1Time (dall'installer o dall'app Magisk).
4. A ogni avvio `service.sh` parte come root, lancia l'helper con `su 1000 -c ...` ed esce.
5. L'helper verifica di essere UID 1000 e rifiuta qualsiasi altro UID.

Nessun processo root resta attivo. Magisk è systemless: la partizione di sistema non cambia e la policy SELinux non viene toccata.

## Funzioni

### Cattura

| Funzione | Cosa fa | File |
|---|---|---|
| Screenshot | PNG a piena risoluzione, anche finestre `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 a 30 fps, qualità Nativa/75%/50%, con audio se disponibile | `Movies/Why1Time` |
| Audio | M4A (AAC), solo suono | `Music/Why1Time` |

### Sorgenti audio

| Sorgente | Cosa cattura |
|---|---|
| Automatica (default) | Sceglie da sola tra sistema, chiamate/VoIP e microfono |
| Sistema (media) | Video, messaggi vocali, musica |
| Chiamate e VoIP | Chiamate telefoniche e WhatsApp/VoIP |
| Microfono | Microfono del telefono |

L'audio di sistema e chiamate si cattura anche con il volume media a 0; il volume non cambia.

### Come aprire il pannello

| Modo | Uso |
|---|---|
| Pressione lunga Recents | Tieni premuto il tasto quadrato 0,4 s. Un tap breve apre Recents. Solo con navigazione a 3 tasti. |
| Bolla flottante | Attivala nelle impostazioni e toccala. Trascinala dove vuoi. Per la navigazione a gesti. |
| Tile Quick Settings | Aggiungi la tile Why1Time. Apre il pannello, o l'app se il servizio è spento. |
| Mostra overlay | Pulsante nell'app. Serve il servizio di accessibilità attivo. |

### Pannello e app

| Elemento | Cosa fa |
|---|---|
| Pannello di vetro | Screenshot, Video, Audio, Stop tutto, Chiudi; stato visibile durante la registrazione |
| App — stato | Helper connesso e versione, accessibilità on/off, pulsanti Accessibilità e Mostra overlay |
| Cattura rapida | Gli stessi pulsanti Screenshot, Video e Audio |
| Impostazioni | Sorgente audio, qualità video, bolla flottante |
| Ultime catture e Info | Elenco dei file recenti; versione app/helper, licenza Unlicense, nessun tracciamento |

I file si chiamano `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Il log dell'helper è in `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Vantaggi

- Cattura finestre protette `FLAG_SECURE`, come le foto e i video view-once di WhatsApp.
- Cattura audio di sistema e chiamate/VoIP anche con il volume a 0.
- Nessun permesso internet, nessuna pubblicità, nessuna telemetria.
- L'app non ha root; il root serve solo all'avvio per lanciare l'helper.
- Magisk è facile da rimuovere: nessuna modifica alla partizione di sistema.

## Svantaggi e limiti

- Serve Android 12+, bootloader sbloccato e Magisk.
- Lo sblocco del bootloader cancella i dati e può rompere Play Integrity (banche, pagamenti).
- I contenuti DRM (Netflix e simili) restano neri.
- Schermata ferma = un solo fotogramma video; la rotazione durante la cattura non è gestita.
- Più verifiche su un telefono Magisk reale sono ancora aperte: avvio del modulo, WhatsApp view-once, chiamate reali, audio VoIP, altoparlante durante la chiamata.

## Rischi

- Il root dà controllo completo al telefono: un modulo o un'app malevola può leggere e cambiare tutto.
- Bootloader sbloccato = telefono meno protetto se lo perdi o lo presti.
- Concedere Shell ad ADB dà root a qualsiasi PC autorizzato al debug USB.
- Le catture non sono cifrate e possono contenere dati sensibili.
- Il bootloader sbloccato può far rifiutare app bancarie e aggiornamenti OTA.

## Reversibilità

1. Esegui `uninstall-why1time.cmd` (Windows) o `uninstall-why1time.sh` (Linux/macOS) con il telefono collegato.
2. In alternativa: rimuovi il modulo Why1Time in Magisk, spegni "Why1Time overlay" in Accessibilità e disinstalla l'app.
3. Riavvia il telefono: l'helper si ferma e il modulo sparisce.
4. Per togliere Magisk: ripristina l'immagine di boot stock (backup di Magisk o firmware) e riavvia.
5. Il bootloader resta sbloccato; richiuderlo cancella di nuovo i dati.

I file catturati restano in `Pictures/Why1Time`, `Movies/Why1Time` e `Music/Why1Time`. Il modulo vive solo in `/data/adb/modules/why1time` (e in `modules_update` prima del riavvio).

## Se qualcosa non va

- `Magisk was not found` → installa Magisk su un telefono con bootloader sbloccato.
- `Root access was denied` → concedi Shell in Magisk (Superuser, +).
- `Helper non connesso` → controlla che il modulo Why1Time sia attivo in Magisk e riavvia.
- Video o screenshot nero → contenuto DRM.
- Installazione fallita → leggi `[ERROR]` e `[SOLUTION]` e segui i passi.

## Prossimo passo

Apri l'app Why1Time e verifica che in alto ci sia "Helper connesso".
