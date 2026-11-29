# Auto Clicker (Android)

Simule des clics automatiques à l'endroit voulu, dans l'application de votre choix.

## Installation
1. Copiez `AutoClicker.apk` sur le téléphone et ouvrez-le (autorisez « sources inconnues »).
2. Ouvrez **Auto Clicker** et touchez **Activer le service d'accessibilité**,
   puis activez « Auto Clicker » dans Réglages › Accessibilité.
   (Android 13+ : si l'option est grisée, allez dans Réglages › Applis › Auto Clicker › ⋮ ›
   « Autoriser les paramètres restreints ».)

## Utilisation
1. Réglez le nombre de **clics par minute** (1 à 1200) et le nombre de clics (0 = illimité).
2. Touchez une application dans la liste : elle s'ouvre avec une **cible bleue** et un **panneau**.
3. Glissez la cible à l'endroit à cliquer, puis touchez **▶**.
4. **−** / **+** changent les clics par minute en direct. **⏸** met en pause, **✕** ferme la cible. Pour déplacer la cible, mettez d'abord en pause.

Option « Cliquer seulement quand l'appli choisie est à l'écran » : les clics s'arrêtent
automatiquement si vous quittez l'application choisie.

## Compiler soi-même
```
./gradlew assembleDebug      # → app/build/outputs/apk/debug/app-debug.apk
```
Fichiers principaux :
- `AutoClickService.kt` — service d'accessibilité : cible flottante + clics via `dispatchGesture()`
- `MainActivity.kt` — réglages et liste des applications

## Signature (version Play Store)
Placez `upload-key.jks` et `keystore.properties` à la racine du projet (ils ne sont **pas** dans ce
dépôt, volontairement), puis :
```
./gradlew bundleRelease      # → app/build/outputs/bundle/release/app-release.aab
```
Le dossier `play-store/` contient la fiche du Play Store et la politique de confidentialité.
