<img src="design/logo-instants-v2.png" alt="Icône d’Instants" width="128">

# Instants — compteurs Android

**Français** · [English](README.en.md)

[![Version](https://img.shields.io/github/v/release/jswale/counter-android?label=version)](https://github.com/jswale/counter-android/releases/latest)
[![Dernier commit](https://img.shields.io/github/last-commit/jswale/counter-android?label=dernier%20commit)](https://github.com/jswale/counter-android/commits/main)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Java 17](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
[![Licence MIT](https://img.shields.io/badge/licence-MIT-blue)](LICENSE)

Application Android native en français, sans compte et sans connexion réseau. Compatible Android 8.0 (API 26) et plus.

Le thème de l’application suit automatiquement le réglage clair/sombre du téléphone, y compris les fenêtres de saisie et les sélecteurs de date/heure. Les couleurs du texte des compteurs sont adaptées pour garder un contraste lisible sur les fonds clairs, sans modifier leur couleur sauvegardée. Les widgets ont un fond entièrement de la couleur du compteur, sans bordure, avec un texte blanc ou noir choisi automatiquement pour maximiser le contraste.

- Liste de chronomètres et de comptes à rebours, conservée localement.
- Nom facultatif avec emojis, six couleurs au choix.
- Affichage adaptatif : secondes, minutes, heures, puis jours.
- Fiche : édition du nom, du type, de la couleur et de la date/heure ; reset avec confirmation ; suppression avec confirmation.
- Reset uniquement sur les chronomètres : départ à maintenant. Les comptes à rebours conservent leur échéance, modifiable depuis la fiche.
- Historique des chronomètres : chaque réinitialisation enregistre la durée écoulée avec ses dates. La fiche affiche la moyenne, sans compter la durée en cours ; toucher la ligne ouvre la liste.
- Accueil compact : titre et bouton « + », puis les cartes avec le nom et « ↗ Depuis » ou « ↘ À venir » directement avant la durée. Aucun slogan, date ni texte d’aide ; toucher la carte ouvre la fiche.
- Quatre affichages au choix (icône à côté du « + ») : Classique, Mosaïque, Anneaux et Typographique. L’anneau d’un compte à rebours se remplit jusqu’à l’échéance ; celui d’un chronomètre suit la journée en cours (24 h).
- Widgets à partir de 1 × 1, redimensionnables dans les deux directions, plusieurs widgets possibles pour un même compteur. La taille réelle dépend de la grille du lanceur.
- Toucher un widget ouvre directement la fiche du compteur associé.

## Télécharger

**[Télécharger l’APK (dernière version)](https://github.com/jswale/counter-android/releases/latest/download/Instants.apk)** — Android 8.0 ou plus. Android peut demander d’autoriser l’installation d’applications depuis votre navigateur.

Instants ne se connecte pas à Internet et ne signale donc pas les nouvelles versions. Pour être prévenu, installez [Obtainium](https://github.com/ImranR98/Obtainium), puis ajoutez-y l’adresse `https://github.com/jswale/counter-android` : il surveille les versions publiées et propose leur installation. À partir de la version 1.2, les mises à jour conservent vos compteurs. Depuis une version antérieure, il faut d’abord désinstaller Instants, ce qui efface les compteurs : la clé de signature a changé.

## Captures d’écran

<p align="center">
  <img src="docs/captures/classique.png" alt="Affichage Classique, thème clair" width="24%">
  <img src="docs/captures/mosaique.png" alt="Affichage Mosaïque, thème clair" width="24%">
  <img src="docs/captures/anneaux.png" alt="Affichage Anneaux, thème sombre" width="24%">
  <img src="docs/captures/typographique.png" alt="Affichage Typographique, thème sombre" width="24%">
  <img src="docs/captures/fiche.png" alt="Fiche d’un compte à rebours, affichage Anneaux" width="24%">
  <img src="docs/captures/fiche-mosaique.png" alt="Fiche d’un chronomètre, affichage Mosaïque" width="24%">
  <img src="docs/captures/apercu.png" alt="Aperçu du widget avant son ajout" width="24%">
  <img src="docs/captures/widgets.png" alt="Widgets sur l’écran d’accueil" width="24%">
</p>

## Utilisation

Appuyez sur **Ajouter un compteur**, choisissez le type et, pour un compte à rebours, une échéance future. Le nom est facultatif ; le clavier Android permet d’y saisir des emojis.

Depuis la fiche, **Ajouter un widget** demande au lanceur de l’ajouter. Vous pouvez aussi faire un appui long sur l’écran d’accueil, choisir **Widgets → Instants**, puis sélectionner un compteur. Faites ensuite un appui long sur le widget pour le redimensionner.

Le widget affiche le début du nom sur une seule ligne (avec « … » si nécessaire), puis un nombre entier seul, puis son unité sur la ligne suivante. Si le nom est vide, sa ligne est masquée. L’unité est la plus grande applicable : secondes sous 60 secondes, minutes sous une heure, heures sous un jour, puis jours. Le nombre est tronqué à l’entier inférieur. Les unités suivent la langue du téléphone : `sec`, `min`, `heure(s)`, `jour(s)` en français ; `sec`, `min`, `hour(s)`, `day(s)` en anglais et pour les autres langues. Les changements de langue rafraîchissent les widgets.

Le rafraîchissement est programmé au prochain changement du nombre ou de l’unité ; les mises à jour visuelles ne réveillent pas le téléphone. Les économies d’énergie peuvent les différer. L’échéance d’un compte à rebours utilise une alarme pouvant réveiller le système pour figer sa valeur à zéro. Sur Android 12, si l’autorisation des alarmes précises est refusée, les mises à jour peuvent être retardées. Aucun son ni notification n’est émis.

## Compiler

Ouvrez ce dossier dans Android Studio, configurez le SDK Android 36 et utilisez **Java 17 ou 21** pour Gradle. Le wrapper utilise Gradle 8.14.3 et le plugin Android 8.13.0. `local.properties` contient le chemin du SDK de votre machine et est exclu de Git.

```powershell
.\gradlew.bat assembleDebug lintDebug
```

APK : `app/build/outputs/apk/debug/app-debug.apk`. Il est signé avec la clé de développement.

Pour un APK de publication, créez `keystore.properties` à la racine (exclu de Git) :

```properties
storeFile=C:/Users/vous/.android/instants-release.jks
storePassword=…
keyAlias=instants
```

```powershell
.\gradlew.bat assembleRelease
```

APK : `app/build/outputs/apk/release/app-release.apk`. Conservez une sauvegarde de la clé et de son mot de passe : sans eux, aucune mise à jour ne pourra s’installer par-dessus une version existante.

## Vérifications sur émulateur

Les tests instrumentés sans dépendances externes contrôlent les seuils de format, les dates futures/passées, les resets, la sauvegarde avec emojis et couleur, l’absence de doublons à l’édition, la suppression, la navigation vers le détail et la configuration des widgets. Ils restaurent les compteurs préexistants après exécution.

```powershell
.\gradlew.bat assembleDebug assembleDebugAndroidTest
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w fr.instants.app.test/fr.instants.app.CounterChecks
```

Références techniques : [widgets Android](https://developer.android.com/develop/ui/views/appwidgets/advanced), [RemoteViews](https://developer.android.com/reference/android/widget/RemoteViews), [alarmes et permissions](https://developer.android.com/develop/background-work/services/alarms).

## Scripts

Le dossier `scripts` automatise ces étapes sous Windows. Lancez-les depuis la racine du projet ; `Get-Help .\scripts\publier.ps1 -Full` affiche l’aide de chacun.

| Script | Quand le lancer | Ce qu’il fait |
| --- | --- | --- |
| `verifier.ps1` | Après chaque modification du code, avant de commiter | Compile, lance lint et tous les tests sur émulateur |
| `compiler.ps1` | Pour obtenir un APK à installer soi-même, sans publier | Produit `app/build/Instants.apk`, signé, et contrôle sa signature |
| `tester-mise-a-jour.ps1` | Après `compiler.ps1`, si l’enregistrement des compteurs a changé | Installe l’APK par-dessus la dernière version publiée et vérifie qu’un compteur est conservé |
| `captures.ps1` | Quand l’apparence a changé, avant de publier | Refait les huit captures de `docs/captures` avec des compteurs de démonstration |
| `publier.ps1 1.5` | Quand tout est commité et prêt à être diffusé | Change le numéro de version, lance les trois premiers scripts, demande confirmation, puis commite, pousse et publie sur GitHub |

`commun.ps1` contient les fonctions partagées et ne se lance pas seul.

Pour publier : commitez vos changements, écrivez les nouveautés dans `notes.md` à la racine (ignoré par Git), puis lancez `.\scripts\publier.ps1 1.5`. Rien n’est envoyé avant votre « oui ».

Il faut `JAVA_HOME` (Java 17 ou 21), le SDK Android, un appareil virtuel et, pour les versions signées et la publication, `keystore.properties` et [GitHub CLI](https://cli.github.com) connecté. L’émulateur s’ouvre sans fenêtre et en lecture seule : votre appareil virtuel n’est pas modifié. `captures.ps1` demande une image avec le lanceur Pixel (Google APIs ou Google Play).

## Licence

Distribué sous licence [MIT](LICENSE).
