# Publication sur Google Play · version 1.0.0

Dossier complet pour publier **Takbiss Auto Clicker** (`com.aymen.autoclics`) sur Google Play : textes, images,
réponses aux déclarations de la Play Console et marche à suivre. Même modèle que Survivor et AgriPedia ; le fichier
pour Google Play (`.aab`) est construit sur le VPS avec `scripts/build-vps.sh`.

| Dossier / fichier | Contenu |
|---|---|
| `textes/fr.md`, `textes/en.md` | Nom, description courte, description complète, notes de version (limites vérifiées par `scripts/check_texts.py`) |
| `images/icon-512.png` | Icône de la fiche (512 × 512) |
| `images/feature-graphic-fr.png` (`-en`) | Bannière de la fiche (1024 × 500) |
| `images/screenshots-fr/` (`-en`) | 7 captures de téléphone légendées (1080 × 1920) par langue |
| `../site/privacy.html` | Politique de confidentialité (EN, FR, AR) : https://autoclics.creationapp.academy/privacy |
| `../site/app-ads.txt` | Fichier AdMob : https://autoclics.creationapp.academy/app-ads.txt |
| `scripts/` | Composition des images, contrôle des textes |

Ordre des captures : le clic en action sur une appli, la liste des applis, les réglages de vitesse, 4 points enchaînés
(Pro), les cycles clic / pause (Pro), la pause automatique, la fenêtre d'accord du service d'accessibilité.
Ce sont de vrais écrans de l'application, rendus par le test `StoreImagesTest` ; l'appli « Mine d'or » sous le panneau
est une démonstration fictive dessinée par le test (aucune vraie marque).

## Récapitulatif (à copier-coller)

| Élément | Valeur |
|---|---|
| Nom du paquet | `com.aymen.autoclics` (définitif après le premier envoi) |
| Version / code de version | `1.0.0` / `8` (`app/build.gradle.kts` › `versionName`, `versionCode`) |
| Android ciblé | Android 16 (API 36), exigé depuis le 31 août 2026 ; minimum Android 7.0 |
| Nom sur Google Play | `Takbiss Auto Clicker` (fr et en) ; nom sous l'icône : `Takbiss` |
| Application ou jeu | **Application** |
| Catégorie | **Outils** |
| E-mail de contact | `aymenkssi@gmail.com` (affiché publiquement sur la fiche) |
| Site web | `https://autoclics.creationapp.academy` |
| Politique de confidentialité | `https://autoclics.creationapp.academy/privacy` |
| Autorisations | Service d'accessibilité (déclaré), Internet (publicités, achat), identifiant publicitaire |
| Annonces | **Oui** : bannière + annonce d'ouverture AdMob, version gratuite uniquement |
| Achats dans l'application | **Oui** : `autoclics_takbiss` « Takbiss Pro », produit unique (non consommable) |
| AdMob | appli « Takbiss » `ca-app-pub-7488746561313974~4983760483` ; bannière `/5646105468` ; ouverture `/8731433801` |
| `app-ads.txt` | `google.com, pub-7488746561313974, DIRECT, f08c47fec0942fa0` |
| Public cible | **18 ans et plus** (publicités personnalisées ; en dessous de 13 ans, d'autres règles AdMob s'appliquent) |
| Prix | Gratuit, avec l'achat intégré Takbiss Pro |

### Gratuit / Takbiss Pro

| | Gratuit | Takbiss Pro |
|---|---|---|
| Publicité | bannière en bas de l'écran principal + annonce d'ouverture au retour dans l'appli (max 1 / 10 min) | **aucune** |
| Points de clic | 1 | **jusqu'à 10, enchaînés** |
| Clics par minute | 1 à 1200 | 1 à 1200 |
| Cycles clic / pause | — | **clique X s, s'arrête Y s, recommence jusqu'à ⏸ (fixe ou aléatoire)** |
| Durée d'appui | 40 ms | **10 ms à 5 s** |
| Minuterie d'arrêt | — | **oui** |

## Check-list avant l'envoi

- [ ] Le site est en ligne : `/privacy` et `/app-ads.txt` s'ouvrent (étape 1).
- [ ] La pull request est fusionnée et le `.aab` est construit sur le VPS ; la clé `~/.autoclics/` est **sauvegardée** (étape 2).
- [ ] L'APK de release a été essayé sur un vrai téléphone : activation du service, clic, ＋ point, cycles, pause hors de l'appli.
- [ ] Message de consentement européen publié dans AdMob (étape 1).
- [ ] Profil de paiement configuré dans la Play Console (obligatoire pour vendre Takbiss Pro).
- [ ] Vidéo de démonstration du service d'accessibilité filmée et mise en ligne (étape 5).

---

## 1. Site, politique de confidentialité et AdMob

1. **Site** : suivre `deploy/README.md` (DNS `autoclics`, puis `docker compose up -d`). Vérifier :
   https://autoclics.creationapp.academy/privacy et https://autoclics.creationapp.academy/app-ads.txt
2. **AdMob** ✅ appli « Takbiss » et blocs Bannière + Ouverture d'application créés, IDs intégrés en haut de
   `app/build.gradle.kts`. Reste à faire : **Confidentialité et messages** › **Réglementations européennes** ›
   **Créer un message** pour Takbiss (français, anglais, arabe) › **Publier**. Sans ce message, presque aucune annonce
   n'est diffusée en Europe.

## 2. Construire le fichier pour Google Play (.aab) sur le VPS

```bash
cd /opt/apps/autoclics && git pull && ./scripts/build-vps.sh aab
```

- Fichiers : `~/builds/autoclics/autoclics-1.0.0-8.aab` et `autoclics-1.0.0-8-mapping.txt`. Pour les récupérer :
  `scp 'utilisateur@vps:builds/autoclics/autoclics-1.0.0-8*' .`
- La clé créée au premier build (`~/.autoclics/`) devient la **clé d'importation** : au premier envoi, laisser Google
  Play gérer la clé de signature finale (**Signature d'application Play**, proposé par défaut). Sauvegarder
  `~/.autoclics/` ailleurs que sur le VPS.
- Google Play refuse un code de version déjà envoyé : **avant chaque nouveau build, augmenter `versionCode` de 1**
  (et `versionName` pour chaque version publiée).

## 3. Créer l'application dans la Play Console

https://play.google.com/console › **Créer une application** :

| Champ | Valeur |
|---|---|
| Nom de l'application | `Takbiss Auto Clicker` |
| Langue par défaut | Français – fr-FR |
| Application ou jeu | Application |
| Sans frais ou payante | **Sans frais** (Takbiss Pro est un achat intégré) |
| Déclarations | Cocher les règles du programme pour les développeurs et les lois d'exportation des États-Unis |

## 4. Fiche du Store

**Développer la présence sur le Store** › **Fiche principale du Store** :

1. Pour `fr-FR`, puis `en-US` (**Gérer les traductions** › **Ajouter vos propres traductions**) : **Nom**,
   **description courte**, **description complète** depuis `textes/<langue>.md` ; **bannière**
   `images/feature-graphic-<langue>.png` ; **captures de téléphone** : les 7 fichiers de
   `images/screenshots-<langue>/`, dans l'ordre.
2. **Icône** : `images/icon-512.png`.
3. **Paramètres du Store** : catégorie **Outils** ; e-mail `aymenkssi@gmail.com` ; site
   `https://autoclics.creationapp.academy` (sert aussi `app-ads.txt`).

L'interface de l'application est en français : la description anglaise le précise.

## 5. Contenu de l'application (déclarations)

**Règles et programmes** › **Contenu de l'application** :

| Rubrique | Réponse |
|---|---|
| Règles de confidentialité | `https://autoclics.creationapp.academy/privacy` |
| Accès à l'application (« Sign in details ») | **Yes** (Takbiss Pro est un achat intégré) : voir ci-dessous |
| Annonces | **Oui, mon application contient des annonces** |
| Identifiant publicitaire | **Oui**, pour la **Publicité ou le marketing** |
| Classification du contenu | Catégorie **Tous les autres types d'applications** ; **Non** à toutes les questions, sauf **achats numériques : Oui** |
| Public cible et contenu | **18 ans et plus** ; « pourrait attirer les enfants » : **Non** |
| Applications d'actualités, de santé, gouvernementales | Non |
| Fonctionnalités financières | Aucune |
| Sécurité des données | Voir ci-dessous |
| API d'accessibilité | Voir ci-dessous |

### Accès à l'application (« Sign in details »)

Les vérificateurs de Google ne peuvent pas acheter : un **code d'accès** débloque Takbiss Pro sans achat
(carte Takbiss Pro › **J'ai un code**). Le code n'est pas écrit dans ce dépôt public : seule son empreinte SHA-256
est dans `MainActivity.kt` (`ACCESS_CODE_SHA256`, majuscules ignorées). Pour le changer :
`printf '%s' "takbiss-review:nouveaucode" | sha256sum`, remplacer l'empreinte, puis mettre à jour le formulaire.

**Is any part of your app restricted?** → **Yes** › **Add instructions** :
- **Name** : `Takbiss Pro (paid features)` ; **Username / Password** : vides (pas de compte)
- **Any other information** :

```
No account is needed. All free features are available without restriction.
Takbiss Pro (one-time in-app purchase) unlocks: no ads, tap/pause cycles, up to 10 tap points, press duration and timer.
To unlock Takbiss Pro without purchasing: on the main screen, in the "Takbiss Pro" card, tap "J'ai un code" and enter the code: <le code d'accès>
The accessibility service must be enabled first: tap "Activer le service d'accessibilité", accept the dialog, then enable "Takbiss" in Android Settings > Accessibility.
```

### Sécurité des données

- **Données collectées ou partagées ?** Oui (uniquement par le SDK publicitaire). **Chiffrées en transit ?** Oui.
  **Suppression sur demande ?** Non applicable : Takbiss n'a aucun serveur, tout reste sur le téléphone.
- **Google AdMob** : cocher ce que le SDK Google Mobile Ads collecte d'après la page officielle
  (<https://developers.google.com/admob/android/privacy/play-data-disclosure>) : *Position approximative*,
  *Interactions avec l'application*, *Diagnostics et journaux de plantage*, *Identifiants de l'appareil ou autres*,
  pour la **Publicité ou le marketing**, l'**Analyse** et la **Prévention des fraudes et sécurité**.
- **Achats** : gérés par Google Play ; Takbiss ne reçoit aucune information de paiement.

### Déclaration « API d'accessibilité » (obligatoire)

| Question | Réponse |
|---|---|
| Outil d'accessibilité (`isAccessibilityTool`) ? | **Non** |
| Fonctionnalité principale | Simuler des touchers répétés, configurés par l'utilisateur (emplacements, vitesse, nombre, cycles), dans l'application qu'il choisit. |
| Pourquoi l'API est indispensable | Seule l'API AccessibilityService (`dispatchGesture`) permet de simuler un toucher dans une autre application sans accès root. |
| Données consultées | Uniquement le nom de l'application au premier plan, pour mettre les clics en pause si l'utilisateur quitte l'application choisie. Rien n'est collecté ni partagé. |
| Actions autonomes ? | **Non** : automatisation déterministe ; les clics ne démarrent que lorsque l'utilisateur appuie sur ▶, aux endroits et au rythme qu'il a définis (les cycles suivent les durées qu'il a réglées). |
| Divulgation dans l'appli | Fenêtre « Utilisation du service d'accessibilité » (« J'accepte » / « Refuser ») affichée avant l'ouverture des réglages d'accessibilité (capture 07). |

**Vidéo exigée** (30 à 60 s, filmée sur le téléphone, mise sur YouTube en « Non répertoriée ») :
1. Ouvrir Takbiss → « Activer le service d'accessibilité ».
2. Montrer la fenêtre d'explication et appuyer sur « J'accepte ».
3. Activer « Takbiss » dans les réglages d'accessibilité d'Android.
4. Revenir, choisir une application, placer la cible, appuyer sur ▶.
5. Montrer les clics, le compteur, − / +, puis ⏸ et ✕.

## 6. Créer le produit Takbiss Pro

Possible seulement **après** l'envoi d'un premier `.aab` (étape 7, test interne) :
**Monétiser** › **Produits** › **Produits intégrés** › **Créer un produit** :

| Champ | Valeur |
|---|---|
| ID du produit | `autoclics_takbiss` (exactement : l'application le cherche sous ce nom) |
| Nom | Takbiss Pro |
| Description | Sans publicité, cycles clic / pause, jusqu'à 10 points, appui long, minuterie |
| Prix | au choix (ex. 2,99 €), puis **Activer** |

Pour tester l'achat sans payer : **Paramètres** › **Test des licences** › ajouter votre Gmail, installer l'appli depuis
le lien de test interne et payer avec la « carte de test, toujours approuvée ».

## 7. Tester, puis publier

1. **Tester et publier** › **Test interne** › **Créer une version** : importer le `.aab`, nom `1.0.0 (8)`, notes de
   version depuis `textes/<langue>.md`, ajouter votre Gmail aux testeurs, installer depuis le lien de test.
2. Créer le produit (étape 6) et vérifier l'achat, la restauration (désinstaller / réinstaller) et le remboursement
   (**Gestion des commandes** › rembourser en cochant **Révoquer**).
3. **Comptes récents** : test fermé avec **au moins 12 testeurs** pendant **14 jours d'affilée**, puis **Demander
   l'accès à la production**.
4. **Production** › **Créer une version** (ou **Promouvoir la version**) › **Pays et régions** : tous › **Envoyer pour
   examen**.

## 8. Après la publication : relier AdMob

1. AdMob › **Applications** › Takbiss › **Paramètres de l'application** › **Plate-forme de téléchargement** ›
   **Ajouter** › `com.aymen.autoclics`. Le statut « Requires review » passe ensuite à « Approuvé ».
2. AdMob vérifie `app-ads.txt` sous 24 h.
3. Ne jamais cliquer sur ses propres annonces ; déclarer son téléphone dans AdMob › **Paramètres** › **Appareils de
   test**. Les builds debug affichent toujours les annonces de test.

## Refaire les images

```bash
./gradlew testDebugUnitTest --tests '*StoreImagesTest*' -PstoreImages   # captures brutes → play-store/build/raw/
python3 play-store/scripts/compose_images.py                            # images finales → play-store/images/
python3 play-store/scripts/check_texts.py                               # limites de caractères des textes
```

Le test télécharge au premier lancement l'image Android de Robolectric (~200 Mo, depuis Maven Central).

## Points d'attention

- **Nom** : vérifier sur le Play Store qu'aucune application ne s'appelle déjà « Takbiss ».
- **Description** : ne jamais présenter l'application comme un moyen de tricher dans un jeu ou de gonfler des
  statistiques sur un réseau social : refus quasi certain de la déclaration d'accessibilité.
- Une déclaration d'accessibilité fausse ou incomplète peut entraîner la suspension de l'application ou du compte.
