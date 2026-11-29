# Takbiss Auto Clicker (Android)

Simule des clics automatiques à l'endroit voulu, dans l'application de votre choix.

## Gratuit / Takbiss

| | Gratuit | **Takbiss Pro** (version payante, achat unique `autoclics_takbiss`) |
|---|---|---|
| Publicité | bannière AdMob en bas de l'écran principal + annonce d'ouverture au retour dans l'appli (max 1 / 10 min) | aucune |
| Points de clic | 1 | jusqu'à 10, touchés à tour de rôle |
| Clics par minute | 1 à 1200 | 1 à 1200 |
| Durée d'appui | 40 ms | 10 ms à 5 s (appui long) |
| Minuterie d'arrêt | — | oui |
| Cycles clic / pause | — | clique X s, s'arrête Y s, recommence jusqu'à ⏸ ; durées fixes ou aléatoires (min–max) |

Les annonces ne s'affichent jamais par-dessus les autres applications. En Europe, le consentement est demandé
d'abord (Google UMP). Les builds debug affichent toujours les annonces de test, et le bouton **« 🛠 Test : activer Takbiss Pro »**
active/désactive Takbiss Pro pour tester sans acheter (debug uniquement).

## Installation
1. Installez l'APK (ou la version Google Play).
2. Ouvrez **Takbiss** et touchez **Activer le service d'accessibilité**, acceptez l'explication,
   puis activez « Takbiss » dans Réglages › Accessibilité.
   (Android 13+ : si l'option est grisée, allez dans Réglages › Applis › Takbiss › ⋮ ›
   « Autoriser les paramètres restreints ».)

## Utilisation
1. Réglez le nombre de **clics par minute** (1 à 1200) et le nombre de clics (0 = illimité).
2. Touchez une application dans la liste : elle s'ouvre avec une **cible bleue** et un **panneau**.
3. Glissez la cible à l'endroit à cliquer, puis touchez **▶**.
4. **−** / **+** changent les clics par minute en direct. **⏸** met en pause, **✕** ferme tout.
   Pour déplacer une cible, mettez d'abord en pause.
5. Takbiss Pro : **＋ point** / **－ point** ajoutent ou retirent des cibles numérotées, cliquées dans l'ordre.
6. Takbiss Pro : avec « Cycles clic / pause », le panneau affiche le temps restant avant la pause ou la reprise.

Option « Cliquer seulement quand l'appli choisie est à l'écran » : les clics s'arrêtent
automatiquement si vous quittez l'application choisie.

## Compiler

### Sur le VPS (APK et .aab signés)

Une seule fois, pour installer le JDK 17 et le SDK Android (environ 1 Go) :

```bash
git clone https://github.com/aymenkssi/autoclics.git && cd autoclics
./scripts/build-vps.sh setup
```

Puis à chaque nouvelle version :

```bash
git pull
./scripts/build-vps.sh apk     # APK à installer sur un téléphone
./scripts/build-vps.sh aab     # .aab à envoyer sur Google Play
./scripts/build-vps.sh all     # les deux
```

- Les fichiers arrivent dans `~/builds/autoclics/` (`autoclics-<version>-<versionCode>.apk` / `.aab`).
  Pour les récupérer : `scp utilisateur@vps:builds/autoclics/*.aab .`
- La clé de signature est créée au premier build dans `~/.autoclics/` (jamais dans le dépôt).
  **Sauvegardez ce dossier** : la même clé doit signer toutes les mises à jour.
- Le `.aab` est accompagné de son fichier de désobscurcissement (`-mapping.txt`) : l'envoyer à Google Play
  avec le bundle pour pouvoir lire les rapports de plantage.
- Avant chaque build envoyé à Google Play : augmenter `versionCode` (et `versionName`) dans `app/build.gradle.kts`.
- L'identifiant `com.aymen.autoclics` (`applicationId`) ne pourra plus changer après le premier envoi.

### En local (développement)

```bash
./gradlew assembleDebug      # → app/build/outputs/apk/debug/app-debug.apk
```

## Fichiers principaux
- `app/src/main/java/com/autoclicker/app/AutoClickService.kt` — service d'accessibilité : cible flottante + clics via `dispatchGesture()`
- `app/src/main/java/com/autoclicker/app/MainActivity.kt` — réglages, version Takbiss Pro, liste des applications, écran d'accord
- `app/src/main/java/com/autoclicker/app/BillingManager.kt` — achat Takbiss Pro via Google Play Billing (vérifié à chaque ouverture)
- `app/src/main/java/com/autoclicker/app/AdsManager.kt` — consentement UMP et bannière AdMob (version gratuite)
- `site/` — page d'accueil et politique de confidentialité, servies sur https://autoclics.creationapp.academy
  (`/privacy`) par `deploy/` (nginx derrière Traefik sur le VPS, voir `deploy/README.md`)
- `play-store/` — dossier de publication Google Play : textes, images, déclarations, marche à suivre (`play-store/README.md`)
