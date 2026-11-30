# Waka Launcher

Launcher Android TV moderne pour la box **Waka TV** (et toute box Android 5.0+), écrit en Kotlin avec Jetpack Compose for TV.

## Fonctionnalités

- Interface sombre avec halo coloré qui prend la couleur de l'appli sélectionnée
- Horloge, date et salutation (Bonjour / Bonsoir…)
- Indicateur réseau (Wi-Fi / Ethernet / Hors ligne) : appuie dessus pour ouvrir les réglages réseau
- Bouton d'accès rapide aux **Paramètres** Android
- Rangée **Favoris** que tu peux réordonner
- Grille de **toutes les applications**, avec les bannières TV quand l'appli en a une
- Pensé pour la télécommande : zoom et contour sur l'élément sélectionné
- **Maintenir OK** sur une appli : ajouter/retirer des favoris, déplacer, masquer, infos, désinstaller
- Liste mise à jour automatiquement quand une appli est installée ou supprimée
- Bouton **Home** : remonte en haut de l'écran d'accueil

## Compiler l'APK

1. Installe [Android Studio](https://developer.android.com/studio) (version récente).
2. *File › Open* → choisis ce dossier, puis attends la synchronisation Gradle.
3. *Build › Build App Bundle(s) / APK(s) › Build APK(s)*.
4. L'APK se trouve dans `app/build/outputs/apk/debug/app-debug.apk`.

En ligne de commande : `./gradlew assembleDebug`

## Installer sur la box Waka TV

### Option A : clé USB
Copie l'APK sur une clé USB, branche-la sur la box et ouvre-le avec le gestionnaire de fichiers. Autorise les « sources inconnues » si on te le demande.

### Option B : ADB (Wi-Fi)
1. Sur la box : *Paramètres › À propos* → appuie 7 fois sur *Build* pour activer le mode développeur, puis active le **débogage USB / ADB**.
2. Sur ton PC :
   ```bash
   adb connect <IP_DE_LA_BOX>:5555
   adb install -r app-debug.apk
   ```

## Le définir comme écran d'accueil

Appuie sur le bouton **Home** de la télécommande et choisis **Waka Launcher** → *Toujours*.

Si la box ne propose pas le choix :

```bash
# Voir quel launcher est utilisé actuellement
adb shell cmd package resolve-activity -a android.intent.action.MAIN -c android.intent.category.HOME

# Définir Waka Launcher par défaut (Android 7+)
adb shell cmd package set-home-activity com.waka.launcher/.MainActivity
```

En dernier recours, tu peux désactiver le launcher d'origine (réversible) :

```bash
adb shell pm disable-user --user 0 <package.du.launcher.origine>
# pour le réactiver :
adb shell pm enable <package.du.launcher.origine>
```

> ⚠️ Ne désactive le launcher d'origine qu'**après** avoir vérifié que Waka Launcher fonctionne bien.

## Structure

```
app/src/main/java/com/waka/launcher/
├── MainActivity.kt          # Activité HOME, lancement des applis, écoute des installations
├── LauncherViewModel.kt     # État : applis, favoris, applis masquées
├── data/
│   ├── AppRepository.kt     # Liste des applis (TV + classiques), icônes, couleur dominante
│   └── LauncherPrefs.kt     # Sauvegarde des favoris / applis masquées
└── ui/
    ├── LauncherScreen.kt    # Écran principal, barre du haut, mise en avant, menu
    ├── Components.kt        # Carte d'appli, boutons
    └── Theme.kt             # Couleurs
```
