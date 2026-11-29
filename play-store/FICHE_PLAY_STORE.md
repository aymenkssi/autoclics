# Publier Auto Clicker sur Google Play

## Récapitulatif

| Élément | Valeur |
|---|---|
| Identifiant (définitif après le 1er envoi) | `com.aymen.autoclics` |
| Modèle | **Gratuit avec publicité** + achat unique **Takbiss**, la version payante (sans publicité, options en plus) |
| Produit intégré Takbiss | ID `autoclics_takbiss`, type **produit unique (non consommable)** |
| AdMob · éditeur | `pub-7488746561313974` (même compte qu'AgriPedia) |
| AdMob · application « Takbiss » | `ca-app-pub-7488746561313974~4983760483` (`ADMOB_APP_ID`) |
| AdMob · bloc Bannière | `ca-app-pub-7488746561313974/5646105468` (`ADMOB_BANNER_ID`) |
| AdMob · bloc Ouverture d'application | `ca-app-pub-7488746561313974/8731433801` (`ADMOB_APP_OPEN_ID`) |
| `app-ads.txt` | `google.com, pub-7488746561313974, DIRECT, f08c47fec0942fa0` (`site/app-ads.txt`) |
| Site web | `https://autoclics.creationapp.academy` |
| Règles de confidentialité | `https://autoclics.creationapp.academy/privacy` |
| E-mail | `aymenkssi@gmail.com` |

### Gratuit / Takbiss

| | Gratuit | Takbiss |
|---|---|---|
| Publicité | bannière en bas de l'écran principal + annonce d'ouverture au retour dans l'appli (max 1 / 10 min) | **aucune** |
| Points de clic | 1 | **jusqu'à 10, enchaînés** |
| Clics par minute | 1 à 1200 | 1 à 1200 |
| Nombre de clics, pause hors de l'appli | oui | oui |
| Durée d'appui (appui long) | 40 ms fixe | **10 ms à 5 s** |
| Arrêt automatique (minuterie) | — | **oui** |
| Cycles clic / pause | — | **clique X s, s'arrête Y s, recommence jusqu'à ⏸ (durées fixes ou aléatoires)** |

---

## 0. Avant de commencer (une seule fois)

1. **Site en ligne** (`deploy/README.md`) : vérifier que `/privacy` et `/app-ads.txt` s'ouvrent.
2. **AdMob** ✅ fait : application `Takbiss` (Android), blocs **Bannière** et **Ouverture d'application** créés,
   IDs intégrés en haut de `app/build.gradle.kts` (voir le récapitulatif). Les builds debug affichent toujours les
   annonces de test. Reste à faire dans AdMob :
   - **Confidentialité et messages** › **Réglementations européennes** › **Créer un message** pour Auto Clicker
     (français, anglais, arabe) › **Publier**. Sans ce message, presque aucune annonce n'est diffusée en Europe.
3. **Profil de paiement** dans la Play Console (Paramètres › Profil de paiement) : obligatoire pour vendre Takbiss.

## 1. Construire sur le VPS

```bash
cd /opt/apps/autoclics && git pull && ./scripts/build-vps.sh all
```

Fichiers : `~/builds/autoclics/autoclics-<version>-<code>.aab` (+ `-mapping.txt`, à envoyer avec le bundle).

## 2. Créer le produit Takbiss

Le produit ne peut être créé qu'**après** le premier envoi d'un `.aab` (même en test interne) :
**Monétiser** › **Produits** › **Produits intégrés** › **Créer un produit**
- ID : `autoclics_takbiss` (exactement)
- Nom : « Takbiss » · Description : « Sans publicité, cycles clic/pause, jusqu'à 10 points, appui long, minuterie »
- Prix : au choix (ex. 2,99 €) › **Activer**

Pour tester l'achat sans payer : **Paramètres** › **Test des licences** › ajouter votre Gmail.

## 3. Fiche du Store

### Nom (30 caractères max.) — idées à vérifier sur le Play Store
- Auto Clicker – Clic Auto
- TapPilot – Clics automatiques
- Clikko : clic automatique

### Description courte (80 caractères max.)
Clics automatiques réglables : placez vos cibles, choisissez la vitesse. Gratuit.

### Description complète
Automatisez les touchers répétitifs sur votre téléphone, simplement.

Placez une cible à l'endroit voulu, choisissez la vitesse en clics par minute, appuyez sur ▶ : Auto Clicker touche l'écran pour vous.

★ GRATUIT
• Cible flottante déplaçable, au-dessus de l'application de votre choix
• Vitesse réglable de 1 à 1200 clics par minute, ajustable en direct (− / +)
• Nombre de clics limité ou illimité
• Pause automatique si vous quittez l'application choisie
• Panneau de contrôle compact et déplaçable

★ TAKBISS, LA VERSION COMPLÈTE (achat unique, sans abonnement)
• Aucune publicité
• Cycles clic / pause : cliquez pendant un temps, faites une pause, recommencez, avec des durées fixes ou aléatoires
• Jusqu'à 10 points de clic, touchés à tour de rôle
• Durée d'appui réglable, pour les appuis longs
• Arrêt automatique après le temps choisi

★ IDÉAL POUR
• Les personnes qui ont du mal à toucher l'écran de façon répétée
• Les jeux « idle » et « clicker » qui autorisent l'automatisation
• Les tâches répétitives et les tests d'applications

★ SERVICE D'ACCESSIBILITÉ
Auto Clicker utilise l'API AccessibilityService uniquement pour simuler les touchers que vous configurez et afficher les cibles à l'écran. Aucun contenu de vos écrans n'est lu ni envoyé.

Respectez les règles des applications et des jeux que vous utilisez : certains interdisent l'automatisation.

Catégorie : **Outils**. Coordonnées : e-mail `aymenkssi@gmail.com`, site `https://autoclics.creationapp.academy`.

## 4. Contenu de l'application (déclarations)

| Rubrique | Réponse |
|---|---|
| Règles de confidentialité | `https://autoclics.creationapp.academy/privacy` |
| Annonces | **Oui, mon application contient des annonces** |
| Identifiant publicitaire | **Oui**, pour la **Publicité ou le marketing** |
| Accès à l'application | Toutes les fonctionnalités sont accessibles sans compte |
| Public cible | **18 ans et plus** conseillé (en dessous de 13 ans, les règles « Familles » imposent d'autres réglages AdMob) |
| Classification du contenu | **Tous les autres types d'applications** ; **Non** à toutes les questions ; achats numériques : **Oui** |
| Actualités, santé, finance, gouvernement | Non |

### Déclaration « API d'accessibilité »
- **Outil d'accessibilité (isAccessibilityTool) ?** Non.
- **Fonctionnalité principale :** simuler des touchers répétés, configurés par l'utilisateur
  (emplacements, vitesse, nombre), dans l'application qu'il choisit.
- **Pourquoi l'API est indispensable :** seule l'API AccessibilityService (`dispatchGesture`)
  permet à une application de simuler un toucher dans une autre application sans accès root.
- **Données consultées :** uniquement le nom de l'application au premier plan, pour mettre en pause
  les clics si l'utilisateur quitte l'application choisie. Aucune de ces données n'est collectée ni partagée.
- **Actions autonomes ?** Non : automatisation déterministe ; les clics ne démarrent que lorsque
  l'utilisateur appuie sur ▶, aux endroits et au rythme qu'il a définis.
- **Divulgation dans l'appli :** fenêtre « Utilisation du service d'accessibilité » avec « J'accepte » / « Refuser »,
  affichée avant l'ouverture des réglages d'accessibilité.

**Vidéo exigée (30 à 60 s, filmée sur le téléphone, mise sur YouTube en « Non répertoriée ») :**
1. Ouvrir l'application → « Activer le service d'accessibilité ».
2. Montrer la fenêtre d'explication et appuyer sur « J'accepte ».
3. Activer le service dans les réglages Android.
4. Revenir, choisir une application, placer la cible, appuyer sur ▶.
5. Montrer les clics, le compteur, − / +, puis ⏸ et ✕.

### Sécurité des données
- **Données collectées ou partagées ?** Oui (uniquement par le SDK publicitaire). **Chiffrées en transit ?** Oui.
  **Suppression sur demande ?** Non applicable : Auto Clicker n'a aucun serveur, tout reste sur le téléphone.
- **Google AdMob** : cocher ce que le SDK Google Mobile Ads collecte d'après la page officielle
  (<https://developers.google.com/admob/android/privacy/play-data-disclosure>) : *Position approximative*,
  *Interactions avec l'application*, *Diagnostics et journaux de plantage*, *Identifiants de l'appareil ou autres*,
  pour la **Publicité ou le marketing**, l'**Analyse** et la **Prévention des fraudes et sécurité**.
- **Achats** : gérés par Google Play ; Auto Clicker ne reçoit aucune information de paiement (rien à déclarer en plus).

## 5. Tester avant la production

1. **Tester et publier** › **Test interne** › **Créer une version** : importer le `.aab` et son `-mapping.txt`,
   ajouter votre Gmail aux testeurs, installer depuis le lien de test.
2. Créer le produit `autoclics_takbiss` (étape 2) et vérifier l'achat avec un compte de test de licence.
3. **Comptes récents** : test fermé avec **au moins 12 testeurs** pendant **14 jours d'affilée**,
   puis **Demander l'accès à la production**.

## 6. Activer les publicités AdMob

1. Une fois l'app publiée : AdMob › **Applications** › Auto Clicker › **Paramètres de l'application** ›
   **Plate-forme de téléchargement** › **Ajouter** › `com.aymen.autoclics`.
2. **`app-ads.txt`** : servi sur `https://autoclics.creationapp.academy/app-ads.txt` ; AdMob le vérifie en 24 h.
3. Ne jamais cliquer sur ses propres annonces ; déclarer son téléphone dans AdMob › **Paramètres** › **Appareils de test**.

La bannière s'affiche uniquement en bas de l'écran principal d'Auto Clicker, et l'annonce d'ouverture quand on revient
dans Auto Clicker (au plus une fois toutes les 10 minutes) : jamais par-dessus les autres applications (interdit par
Google). Hors ligne, il n'y a pas d'annonce et l'application fonctionne normalement.
