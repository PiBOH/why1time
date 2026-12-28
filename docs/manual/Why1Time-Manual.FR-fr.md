# Why1Time — Manuel utilisateur

Capturer l'écran et l'audio protégés sur Android 12+ avec Magisk.

## Démarrage rapide

1. Télécharge `Why1Time-installer-v*.zip` depuis les Releases et extrais-le sur le PC.
2. Sur le téléphone, active les Options pour développeurs et le débogage USB, puis branche-le au PC.
3. Sur Magisk 31.1 ou plus récent : ouvre Magisk, onglet Superuser, touche + et active Shell. Sur un Magisk plus ancien : accepte la demande de root.
4. Lance `install-why1time.cmd` (Windows) ou `install-why1time.sh` (Linux/macOS).
5. Après le redémarrage, ouvre Why1Time et vérifie que l'helper est connecté.

## Comment fonctionne l'app

| Partie | Rôle | Autorisations |
|---|---|---|
| App Why1Time | Panneau, réglages, enregistre les fichiers | App normale, sans root |
| Helper | Capture l'écran et l'audio | Utilisateur système (UID 1000) |
| Module Magisk | Lance l'helper au démarrage | Root pendant quelques secondes |

Déroulement :

1. L'helper attend un geste ou une commande de l'app.
2. L'app ouvre le panneau en verre.
3. Choisis Screenshot, Video ou Audio.
4. L'helper crée un écran virtuel sécurisé et/ou enregistre l'audio.
5. L'app enregistre le fichier dans MediaStore.

Stop, écran éteint ou app fermée : l'helper arrête la capture et libère tout. L'app n'a pas Internet, pas de publicité et n'appelle jamais `su`. Elle parle à l'helper par un socket local, et l'helper n'accepte que l'app installée.

## Comment fonctionne le root

1. Tu déverrouilles le bootloader : cela efface toutes les données du téléphone.
2. Tu installes Magisk en modifiant l'image de boot.
3. Tu installes le module Why1Time (par l'installateur ou l'app Magisk).
4. À chaque démarrage, `service.sh` tourne en root, lance l'helper avec `su 1000 -c ...` et s'arrête.
5. L'helper vérifie qu'il est UID 1000 et refuse tout autre UID.

Aucun processus root ne reste actif. Magisk est systemless : la partition système ne change pas et la politique SELinux n'est pas touchée.

## Fonctions

### Capture

| Fonction | Ce qu'elle fait | Fichier |
|---|---|---|
| Screenshot | PNG en pleine résolution, y compris les fenêtres `FLAG_SECURE` | `Pictures/Why1Time` |
| Video | MP4 H.264 à 30 i/s, qualité Native/75 %/50 %, avec audio si disponible | `Movies/Why1Time` |
| Audio | M4A (AAC), son uniquement | `Music/Why1Time` |

### Sources audio

| Source | Ce qu'elle capture |
|---|---|
| Automatique (défaut) | Choisit seule entre système, appels/VoIP et micro |
| Système (média) | Vidéos, messages vocaux, musique |
| Appels et VoIP | Appels téléphoniques et WhatsApp/VoIP |
| Microphone | Le micro du téléphone |

L'audio système et les appels sont capturés même avec le volume média à 0 ; le volume ne change pas.

### Ouvrir le panneau

| Moyen | Utilisation |
|---|---|
| Appui long sur Recents | Maintiens le bouton carré 0,4 s. Un appui court ouvre Recents. Navigation à 3 boutons seulement. |
| Bulle flottante | Active-la dans les réglages et touche-la. Déplace-la où tu veux. Pour la navigation par gestes. |
| Tuile Quick Settings | Ajoute la tuile Why1Time. Ouvre le panneau, ou l'app si le service est off. |
| Afficher l'overlay | Bouton dans l'app. Le service d'accessibilité doit être actif. |

### Panneau et app

| Élément | Ce qu'il fait |
|---|---|
| Panneau en verre | Screenshot, Video, Audio, Tout arrêter, Fermer ; état visible pendant l'enregistrement |
| App — état | Helper connecté et version, accessibilité on/off, boutons Accessibilité et Afficher l'overlay |
| Capture rapide | Les mêmes boutons Screenshot, Video et Audio |
| Réglages | Source audio, qualité vidéo, bulle flottante |
| Captures récentes et Info | Liste des fichiers récents ; version app/helper, licence Unlicense, aucun suivi |

Les fichiers s'appellent `Why1Time_YYYYMMDD_HHmmss.png|mp4|m4a`. Le journal de l'helper est dans `/data/adb/modules/why1time/helper.log` (logcat : `Why1Time`).

## Avantages

- Capture les fenêtres `FLAG_SECURE`, comme les photos et vidéos view-once de WhatsApp.
- Capture l'audio système et les appels/VoIP même au volume 0.
- Aucune permission Internet, aucune publicité, aucune télémétrie.
- L'app n'a pas root ; le root sert seulement au démarrage pour lancer l'helper.
- Magisk est facile à retirer : aucune modification de la partition système.

## Inconvénients et limites

- Il faut Android 12+, un bootloader déverrouillé et Magisk.
- Déverrouiller le bootloader efface les données et peut casser Play Integrity (banques, paiements).
- Les contenus DRM (Netflix et similaires) restent noirs.
- Image fixe = une seule image vidéo ; la rotation pendant la capture n'est pas gérée.
- Plusieurs vérifications sur un vrai téléphone Magisk restent ouvertes : démarrage du module, WhatsApp view-once, vrais appels, audio VoIP, haut-parleur pendant un appel.

## Risques

- Le root donne le contrôle total du téléphone : un module ou une app malveillante peut tout lire et modifier.
- Bootloader déverrouillé = téléphone moins sûr en cas de perte ou de prêt.
- Accorder Shell à ADB donne root à tout PC autorisé au débogage USB.
- Les captures ne sont pas chiffrées et peuvent contenir des données sensibles.
- Un bootloader déverrouillé peut faire refuser les apps bancaires et les mises à jour OTA.

## Réversibilité

1. Lance `uninstall-why1time.cmd` (Windows) ou `uninstall-why1time.sh` (Linux/macOS) avec le téléphone branché.
2. Ou : retire le module Why1Time dans Magisk, désactive "Why1Time overlay" dans Accessibilité et désinstalle l'app.
3. Redémarre le téléphone : l'helper s'arrête et le module disparaît.
4. Pour retirer Magisk : restaure l'image de boot d'origine (sauvegarde Magisk ou firmware) et redémarre.
5. Le bootloader reste déverrouillé ; le reverrouiller efface encore les données.

Les fichiers capturés restent dans `Pictures/Why1Time`, `Movies/Why1Time` et `Music/Why1Time`. Le module vit seulement dans `/data/adb/modules/why1time` (et dans `modules_update` avant le redémarrage).

## En cas d'échec

- `Magisk was not found` → installe Magisk sur un téléphone au bootloader déverrouillé.
- `Root access was denied` → autorise Shell dans Magisk (Superuser, +).
- `Helper non connecté` → vérifie que le module Why1Time est actif dans Magisk et redémarre.
- Vidéo ou screenshot noir → contenu DRM.
- Échec de l'installation → lis `[ERROR]` et `[SOLUTION]` et suis les étapes.

## Étape suivante

Ouvre l'app Why1Time et vérifie qu'en haut il y a "Helper connecté".
