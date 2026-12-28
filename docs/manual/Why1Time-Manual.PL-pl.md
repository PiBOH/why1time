# Why1Time — Podręcznik użytkownika

Przechwytywanie chronionego ekranu i dźwięku na telefonach z Androidem 12+ i Magisk.

## Szybki start

1. Pobierz `Why1Time-installer-v*.zip` z wydań i rozpakuj go na komputerze.
2. W telefonie włącz Opcje programisty i debugowanie USB, potem podłącz go do komputera.
3. W Magisk 31.1 lub nowszym: otwórz Magisk, zakładkę Superuser, dotknij + i włącz Shell. W starszym Magisk: zatwierdź prośbę o root.
4. Uruchom `install-why1time.cmd` (Windows) lub `install-why1time.sh` (Linux/macOS).
5. Po restarcie otwórz Why1Time i sprawdź, czy helper jest połączony.

## Jak działa aplikacja

| Część | Co robi | Uprawnienia |
|---|---|---|
| Aplikacja Why1Time | Panel, ustawienia, zapisuje pliki | Zwykła aplikacja, bez root |
| Helper | Przechwytuje ekran i dźwięk | Użytkownik systemu (UID 1000) |
| Moduł Magisk | Uruchamia helper przy starcie | Root przez kilka sekund |

Przebieg:

1. Helper czeka na gest lub polecenie z aplikacji.
2. Aplikacja otwiera szklany panel.
3. Wybierz Screenshot, Video lub Audio.
4. Helper tworzy bezpieczny ekran wirtualny i/lub nagrywa dźwięk.
5. Aplikacja zapisuje plik w MediaStore.

Stop, wyłączony ekran lub zamknięta aplikacja: helper zatrzymuje nagrywanie i zwalnia wszystko. Aplikacja nie ma internetu, reklam i nigdy nie wywołuje `su`. Rozmawia z helperem przez lokalny socket, a helper akceptuje tylko zainstalowaną aplikację.

## Jak działa root

1. Odblokowujesz bootloader: to usuwa wszystkie dane telefonu.
2. Instalujesz Magisk, patchując obraz boot.
3. Instalujesz moduł Why1Time (przez instalator lub aplikację Magisk).
4. Przy każdym starcie `service.sh` działa jako root, uruchamia helper przez `su 1000 -c ...` i kończy pracę.
5. Helper sprawdza, czy ma UID 1000, i odrzuca każdy inny UID.

Żaden proces root nie zostaje aktywny. Magisk jest systemless: partycja systemowa się nie zmienia, a polityka SELinux nie jest ruszana.

## Funkcje

### Nagrywanie

| Funkcja | Co robi | Plik |
|---|---|---|
| Screenshot | PNG w pełnej rozdzielczości, także okna `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 przy 30 fps, jakość Natywna/75 %/50 %, z dźwiękiem, gdy dostępny | `Movies/Why1Time` |
| Audio | M4A (AAC), tylko dźwięk | `Music/Why1Time` |

### Źródła dźwięku

| Źródło | Co przechwytuje |
|---|---|
| Automatyczne (domyślne) | Samo wybiera między systemem, połączeniami/VoIP i mikrofonem |
| System (media) | Filmy, wiadomości głosowe, muzykę |
| Połączenia i VoIP | Połączenia telefoniczne i WhatsApp/VoIP |
| Mikrofon | Mikrofon telefonu |

Dźwięk systemu i połączeń jest przechwytywany nawet przy głośności multimediów 0; głośność się nie zmienia.

### Jak otworzyć panel

| Sposób | Użycie |
|---|---|
| Długie przytrzymanie Recents | Przytrzymaj kwadratowy przycisk 0,4 s. Krótkie dotknięcie otwiera Recents. Tylko nawigacja 3 przyciskami. |
| Pływająca bańka | Włącz w ustawieniach i dotknij. Przesuń gdzie chcesz. Do nawigacji gestami. |
| Kafelek szybkich ustawień | Dodaj kafelek Why1Time. Otwiera panel albo aplikację, gdy usługa jest wyłączona. |
| Pokaż nakładkę | Przycisk w aplikacji. Wymaga włączonej usługi ułatwień dostępu. |

### Panel i aplikacja

| Element | Co robi |
|---|---|
| Szklany panel | Screenshot, Video, Audio, Zatrzymaj wszystko, Zamknij; widoczny stan podczas nagrywania |
| Aplikacja — stan | Helper połączony i wersja, ułatwienia dostępu wł./wył., przyciski Ułatwienia dostępu i Pokaż nakładkę |
| Szybkie nagrywanie | Te same przyciski Screenshot, Video i Audio |
| Ustawienia | Źródło dźwięku, jakość wideo, pływająca bańka |
| Ostatnie nagrania i Info | Lista ostatnich plików; wersja aplikacji/helpera, licencja Unlicense, brak śledzenia |

Pliki nazywają się `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Log helpera jest w `/data/adb/modules/why1time/helper.log` (logcat: `Why1Time`).

## Zalety

- Przechwytuje okna `FLAG_SECURE`, np. zdjęcia i filmy view-once z WhatsAppa.
- Przechwytuje dźwięk systemu i połączeń/VoIP nawet przy głośności 0.
- Brak uprawnienia internetu, brak reklam, brak telemetrii.
- Aplikacja nie ma roota; root jest używany tylko przy starcie, by uruchomić helper.
- Magisk łatwo usunąć: brak zmian w partycji systemowej.

## Wady i ograniczenia

- Wymaga Androida 12+, odblokowanego bootloadera i Magisk.
- Odblokowanie bootloadera usuwa dane i może zepsuć Play Integrity (banki, płatności).
- Treści DRM (Netflix i podobne) zostają czarne.
- Nieruchomy ekran = jedna klatka wideo; obrót podczas nagrywania nie jest obsługiwany.
- Część testów na prawdziwym telefonie z Magisk jest otwarta: start modułu, WhatsApp view-once, prawdziwe połączenia, dźwięk VoIP, głośnik podczas rozmowy.

## Ryzyka

- Root daje pełną kontrolę nad telefonem: złośliwy moduł lub aplikacja może wszystko czytać i zmieniać.
- Odblokowany bootloader = mniej bezpieczny telefon po zgubieniu lub pożyczeniu.
- Przyznanie Shell dla ADB daje root każdemu komputerowi uprawnionemu do debugowania USB.
- Nagrania nie są szyfrowane i mogą zawierać wrażliwe dane.
- Odblokowany bootloader może sprawić, że aplikacje bankowe i aktualizacje OTA odmówią działania.

## Cofnięcie zmian

1. Uruchom `uninstall-why1time.cmd` (Windows) lub `uninstall-why1time.sh` (Linux/macOS) z podłączonym telefonem.
2. Albo: usuń moduł Why1Time w Magisk, wyłącz "Why1Time overlay" w Ułatwieniach dostępu i odinstaluj aplikację.
3. Zrestartuj telefon: helper się zatrzyma, a moduł zniknie.
4. Aby usunąć Magisk: przywróć oryginalny obraz boot (kopia Magisk lub firmware) i zrestartuj.
5. Bootloader pozostaje odblokowany; ponowne zablokowanie znowu usuwa dane.

Przechwycone pliki zostają w `Pictures/Why1Time`, `Movies/Why1Time` i `Music/Why1Time`. Moduł mieszka tylko w `/data/adb/modules/why1time` (i w `modules_update` przed restartem).

## Gdy coś nie działa

- `Magisk was not found` → zainstaluj Magisk na telefonie z odblokowanym bootloaderem.
- `Root access was denied` → zezwól na Shell w Magisk (Superuser, +).
- `Helper nie połączony` → sprawdź, czy moduł Why1Time jest aktywny w Magisk, i zrestartuj telefon.
- Czarny film lub zrzut → treść DRM.
- Instalacja nieudana → przeczytaj `[ERROR]` i `[SOLUTION]` i wykonaj kroki.

## Następny krok

Otwórz aplikację Why1Time i sprawdź, czy na górze jest "Helper połączony".
