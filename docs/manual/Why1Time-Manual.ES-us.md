# Why1Time — Manual de usuario

Captura pantalla y audio protegidos en Android 12+ con Magisk.

## Inicio rápido

1. Descarga `Why1Time-installer-v*.zip` de Releases y extráelo en tu PC.
2. En el teléfono activa Opciones de desarrollador y depuración USB, y conéctalo a la PC.
3. En Magisk 31.1 o más nuevo: abre Magisk, pestaña Superuser, toca + y activa Shell. En Magisk más antiguo: aprueba la solicitud de root.
4. Ejecuta `install-why1time.cmd` (Windows) o `install-why1time.sh` (Linux/macOS).
5. Después de reiniciar, abre Why1Time y comprueba que el helper está conectado.

## Cómo funciona la app

| Parte | Qué hace | Permisos |
|---|---|---|
| App Why1Time | Panel, ajustes, guarda los archivos | App normal, sin root |
| Helper | Captura pantalla y audio | Usuario del sistema (UID 1000) |
| Módulo Magisk | Inicia el helper al arrancar | Root durante unos segundos |

Flujo:

1. El helper espera un gesto o un comando de la app.
2. La app abre el panel de cristal.
3. Elige Screenshot, Video o Audio.
4. El helper crea una pantalla virtual segura y/o graba el audio.
5. La app guarda el archivo en MediaStore.

Stop, pantalla apagada o app cerrada: el helper detiene la captura y libera todo. La app no tiene internet, ni anuncios, y nunca llama a `su`. Habla con el helper por un socket local, y el helper solo acepta la app instalada.

## Cómo funciona el root

1. Desbloqueas el bootloader: borra todos los datos del teléfono.
2. Instalas Magisk parcheando la imagen de arranque.
3. Instalas el módulo Why1Time (desde el instalador o la app Magisk).
4. En cada arranque, `service.sh` corre como root, inicia el helper con `su 1000 -c ...` y termina.
5. El helper comprueba que es UID 1000 y rechaza cualquier otro UID.

Ningún proceso root queda activo. Magisk es systemless: la partición del sistema no cambia y la política SELinux no se toca.

## Funciones

### Captura

| Función | Qué hace | Archivo |
|---|---|---|
| Screenshot | PNG a resolución completa, también ventanas `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 a 30 fps, calidad Nativa/75 %/50 %, con audio si está disponible | `Movies/Why1Time` |
| Audio | M4A (AAC), solo sonido | `Music/Why1Time` |

### Fuentes de audio

| Fuente | Qué captura |
|---|---|
| Automática (predeterminada) | Elige sola entre sistema, llamadas/VoIP y micrófono |
| Sistema (medios) | Videos, mensajes de voz, música |
| Llamadas y VoIP | Llamadas telefónicas y WhatsApp/VoIP |
| Micrófono | El micrófono del teléfono |

El audio del sistema y de llamadas se captura incluso con el volumen multimedia en 0; el volumen no cambia.

### Cómo abrir el panel

| Modo | Uso |
|---|---|
| Pulsación larga en Recents | Mantén presionado el botón cuadrado 0.4 s. Un toque corto abre Recents. Solo con navegación de 3 botones. |
| Burbuja flotante | Actívala en ajustes y tócala. Arrástrala donde quieras. Para navegación por gestos. |
| Mosaico de ajustes rápidos | Agrega el mosaico Why1Time. Abre el panel, o la app si el servicio está apagado. |
| Mostrar superposición | Botón en la app. Hace falta el servicio de accesibilidad activo. |

### Panel y app

| Elemento | Qué hace |
|---|---|
| Panel de cristal | Screenshot, Video, Audio, Detener todo, Cerrar; estado visible durante la grabación |
| App — estado | Helper conectado y versión, accesibilidad on/off, botones Accesibilidad y Mostrar superposición |
| Captura rápida | Los mismos botones Screenshot, Video y Audio |
| Ajustes | Fuente de audio, calidad de video, burbuja flotante |
| Capturas recientes e Info | Lista de archivos recientes; versión app/helper, licencia Unlicense, sin seguimiento |

Los archivos se llaman `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. El registro del helper está en `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Ventajas

- Captura ventanas `FLAG_SECURE`, como las fotos y videos view-once de WhatsApp.
- Captura audio de sistema y llamadas/VoIP incluso con el volumen en 0.
- Sin permiso de internet, sin anuncios, sin telemetría.
- La app no tiene root; el root solo se usa al arrancar para iniciar el helper.
- Magisk es fácil de quitar: sin cambios en la partición del sistema.

## Desventajas y límites

- Hace falta Android 12+, bootloader desbloqueado y Magisk.
- Desbloquear el bootloader borra los datos y puede romper Play Integrity (bancos, pagos).
- El contenido DRM (Netflix y similares) sigue negro.
- Pantalla quieta = un solo fotograma de video; la rotación durante la captura no está gestionada.
- Siguen abiertas varias pruebas en un teléfono Magisk real: arranque del módulo, WhatsApp view-once, llamadas reales, audio VoIP, altavoz durante una llamada.

## Riesgos

- El root da control total del teléfono: un módulo o una app maliciosa puede leer y cambiar todo.
- Bootloader desbloqueado = teléfono menos seguro si lo pierdes o lo prestas.
- Dar Shell a ADB da root a cualquier PC autorizada para depuración USB.
- Las capturas no están cifradas y pueden contener datos sensibles.
- Un bootloader desbloqueado puede hacer que apps bancarias y actualizaciones OTA se nieguen a funcionar.

## Reversibilidad

1. Ejecuta `uninstall-why1time.cmd` (Windows) o `uninstall-why1time.sh` (Linux/macOS) con el teléfono conectado.
2. O: elimina el módulo Why1Time en Magisk, apaga "Why1Time overlay" en Accesibilidad y desinstala la app.
3. Reinicia el teléfono: el helper se detiene y el módulo desaparece.
4. Para quitar Magisk: restaura la imagen de arranque original (copia de Magisk o firmware) y reinicia.
5. El bootloader sigue desbloqueado; volver a bloquearlo borra los datos otra vez.

Los archivos capturados quedan en `Pictures/Why1Time`, `Movies/Why1Time` y `Music/Why1Time`. El módulo vive solo en `/data/adb/modules/why1time` (y en `modules_update` antes de reiniciar).

## Si algo falla

- `Magisk was not found` → instala Magisk en un teléfono con bootloader desbloqueado.
- `Root access was denied` → permite Shell en Magisk (Superuser, +).
- `Helper no conectado` → comprueba que el módulo Why1Time está activo en Magisk y reinicia.
- Video o captura en negro → contenido DRM.
- Instalación fallida → lee `[ERROR]` y `[SOLUTION]` y sigue los pasos.

## Siguiente paso

Abre la app Why1Time y comprueba que arriba dice "Helper conectado".
