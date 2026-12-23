<p align="center">
  <img src="docs/icon.png" width="112" alt="Icône de Simple PDF Merger">
</p>

<h1 align="center">Simple PDF Merger Desktop</h1>

<p align="center">
  <b>Fusionner des fichiers PDF sous Windows et Linux – triés, avec signets, entièrement hors ligne</b><br>
  Choix d’un dossier ou de fichiers · signets tirés des noms de fichiers · traitement en arrière-plan · 11 langues d’interface
</p>

<p align="center">
  <a href="LICENSE"><img alt="Licence : Apache-2.0" src="https://img.shields.io/badge/License-Apache--2.0-blue"></a>
  <img alt="Windows 10 et 11, 64 bits" src="https://img.shields.io/badge/Windows-10%20%7C%2011%20x64-0078D4">
  <img alt="Linux x86-64" src="https://img.shields.io/badge/Linux-x86--64-FCC624">
  <a href="../../releases/latest"><img alt="Version 5.0" src="https://img.shields.io/badge/Version-5.0-success"></a>
  <img alt="Aucune connexion Internet requise" src="https://img.shields.io/badge/Internet-not%20required-lightgrey">
</p>

<p align="center">
  <a href="README.md">English</a> ·
  <b>Français</b> ·
  <a href="README.de.md">Deutsch</a> ·
  <a href="README.ru.md">Русский</a> ·
  <a href="README.zh.md">中文</a> ·
  <a href="README.hi.md">हिन्दी</a>
</p>

---

Simple PDF Merger réunit plusieurs fichiers PDF en un seul. Les fichiers sont triés par ordre alphabétique de leur nom, et chacun peut recevoir dans le nouveau document son propre signet portant le nom d’origine. Tout se passe sur votre ordinateur : le programme ne se connecte jamais à Internet.

Il s’agit de l’édition de bureau de l’application Android [Simple PDF Merger](../../../Simple-PDF-Merger), avec les mêmes fonctions et le même numéro de version. Windows et Linux partagent un seul code source ; les deux éditions se comportent donc de la même façon.

**Téléchargement :** les fichiers pour Windows et Linux se trouvent sur la [page des versions](../../releases/latest). Nécessite Windows 10 ou 11 (64 bits) ou une distribution Linux 64 bits (x86-64, glibc 2.17 ou plus récente).

| | |
|---|---|
| <img src="docs/screenshots/fr/1-language.png" alt="Choix de la langue au premier démarrage"> | <img src="docs/screenshots/fr/2-main.png" alt="Fenêtre principale"> |
| Choix de la langue au premier démarrage | Fenêtre principale |
| <img src="docs/screenshots/fr/3-progress.png" alt="Progression"> | <img src="docs/screenshots/fr/4-settings.png" alt="Paramètres"> |
| Progression | Paramètres |

## Fonctions

- **Dossier ou fichiers :** choisissez un dossier (sous-dossiers compris) ou des PDF isolés, ou glissez le tout dans la fenêtre. Les fichiers suivants complètent la liste ; les doublons sont ignorés.
- **Ordre alphabétique** des noms de fichiers.
- **Signets tirés des noms de fichiers** (activés par défaut) : les lettres et les chiffres sont conservés, les caractères spéciaux supprimés. Sans cette option, le résultat ne contient aucun signet.
- **Dossier de sortie** au choix, mémorisé pour la fois suivante ; sinon, le fichier va dans Téléchargements.
- **Progression** en pourcentage avec temps écoulé et temps restant estimé, sous Windows également sur le bouton de la barre des tâches.
- **Traitement en arrière-plan :** fermez la fenêtre et la fusion continue dans la zone de notification, ou en fenêtre réduite si le bureau n’en a pas. L’ordinateur reste éveillé jusqu’à la fin, puis une notification vous prévient.
- **Gros volumes :** les données de travail vont dans des fichiers temporaires ; même des PDF de plusieurs gigaoctets demandent peu de mémoire. Aucun résultat incomplet ne reste sur le disque.
- **11 langues d’interface :** anglais, allemand, chinois mandarin (simplifié), hindi, espagnol, français, arabe, bengali, portugais, russe et ourdou. L’arabe et l’ourdou s’affichent de droite à gauche.
- **Journal de débogage** qui se désactive tout seul (voir plus bas).

## Installation

| Fichier | Pour |
|---|---|
| `Simple-PDF-Merger-Desktop-v5.0-Windows-Setup.exe` | Windows, installation pour l’utilisateur actuel, sans droits d’administrateur |
| `Simple-PDF-Merger-Desktop-v5.0-Windows-portable.zip` | Windows sans installation : décompressez et lancez `Simple PDF Merger.exe`. Les paramètres restent dans le dossier `data` à côté |
| `Simple-PDF-Merger-Desktop-v5.0-Linux-x86_64.AppImage` | toutes les distributions Linux |
| `Simple-PDF-Merger-Desktop-v5.0-Linux-amd64.deb` | Debian, Ubuntu, Linux Mint et dérivées |

**Windows :** les fichiers ne sont pas signés ; SmartScreen affiche donc un avertissement au premier démarrage (« Informations complémentaires » → « Exécuter quand même »).

**AppImage :** rendez le fichier exécutable et lancez-le :

```sh
chmod +x Simple-PDF-Merger-Desktop-v5.0-Linux-x86_64.AppImage
./Simple-PDF-Merger-Desktop-v5.0-Linux-x86_64.AppImage
```

**Paquet Debian :** le programme apparaît ensuite dans le menu des applications :

```sh
sudo apt install ./Simple-PDF-Merger-Desktop-v5.0-Linux-amd64.deb
```

Il n’est pas nécessaire d’installer Java, les paquets le contiennent. Si vous le souhaitez, comparez votre téléchargement avec `SHA256SUMS.txt` de la même version. Au premier démarrage, choisissez la langue. Vous pourrez la changer plus tard dans **Paramètres**.

## Utilisation

1. Cliquez sur **Choisir un dossier** ou **Choisir des PDF**, ou glissez des dossiers et des PDF dans la fenêtre.
2. Au besoin, définissez un dossier de sortie et activez ou désactivez les signets.
3. Cliquez sur **Fusionner les PDF maintenant**. Pendant le traitement, vous pouvez fermer la fenêtre et choisir **Continuer en arrière-plan**.
4. Une fois terminé, cliquez sur **Ouvrir le dernier PDF** ou **Afficher dans le dossier**. Le fichier s’appelle `fusionne_<date>_<heure>.pdf`.

Les PDF qui exigent un mot de passe à l’ouverture doivent d’abord être déverrouillés. Les fichiers et dossiers indiqués sur la ligne de commande sont ajoutés à la liste.

## Journal de débogage

- Actif pendant les 24 premières heures après l’installation, ensuite seulement pendant une durée choisie après chaque démarrage (1 minute par défaut, jusqu’à permanent).
- Peut être activé immédiatement par le menu ⋮ ou dans les paramètres ; il reste alors actif jusqu’à ce que vous le désactiviez.
- Une fusion lancée pendant que le journal est actif est journalisée jusqu’à la fin.
- Un fichier texte UTF-8 par démarrage et par fusion, à consulter et à exporter dans le programme. Les fichiers de plus de 30 jours sont supprimés automatiquement, 100 au maximum sont conservés.
- Les journaux sont rédigés en anglais, pour que les rapports d’erreur soient identiques dans toutes les langues.

## Confidentialité

- Aucune connexion Internet, aucune publicité, aucun suivi, aucun compte.
- Les journaux contiennent les noms de fichiers avec leurs dossiers, les étapes, les heures, le système d’exploitation et les erreurs – jamais le contenu des PDF – et restent sur votre ordinateur. Relisez un journal avant de le partager.
- Les paramètres et les journaux se trouvent dans `%APPDATA%\Simple-PDF-Merger` (Windows) ou `~/.config/simple-pdf-merger` (Linux), les fichiers temporaires dans `%LOCALAPPDATA%\Simple-PDF-Merger` ou `~/.cache/simple-pdf-merger`. La désinstallation conserve les paramètres.

## Compiler depuis les sources

Le programme et les tests demandent le JDK 25 et Maven 3.9 :

```sh
mvn package
java --enable-native-access=ALL-UNNAMED -jar target/simple-pdf-merger.jar
```

`packaging/build-packages.sh` crée sous Linux tous les paquets pour les deux systèmes et les place dans `target/release`. Les outils nécessaires sont indiqués au début du script. Les paquets Windows sont produits de la même manière ; ils ont été vérifiés avec Wine.

| Dossier | Contenu |
|---|---|
| `src/main/java` | le programme ; `Merger.java` contient le traitement des PDF |
| `src/test/java` | les tests automatiques et l’outil qui dessine les captures d’écran |
| `packaging` | lanceur et installateur pour Windows, AppImage et paquet Debian |
| `tools` | les textes de l’interface |

## Traductions

Tous les textes de l’interface se trouvent dans `tools/strings_data.py`. Après une modification, `python3 tools/gen_strings.py` réécrit les fichiers de texte dans `src/main/resources` et vérifie la concordance des variables.

## Licence

Apache License 2.0 – voir [LICENSE](LICENSE) et [NOTICE](NOTICE). Le programme utilise Apache PDFBox et FlatLaf (tous deux sous Apache License 2.0). Les paquets contiennent aussi un environnement Java (Eclipse Temurin, GPL 2 avec exception Classpath). Détails : [THIRD-PARTY-NOTICES.txt](licenses/THIRD-PARTY-NOTICES.txt).

---

<sub>Cette page et les traductions du programme ont été réalisées avec l’aide de l’IA. Les corrections sont les bienvenues.</sub>
