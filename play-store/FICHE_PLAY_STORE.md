# Fiche Google Play – Auto Clicker

## ⚠️ À décider AVANT le premier envoi (impossible à changer ensuite)
**Identifiant de l'application** : `com.aymen.autoclics` (même convention que Survivor).
Il ne pourra plus changer après le premier envoi : modifiez `applicationId` dans `app/build.gradle.kts` AVANT si besoin.

## Adresses à renseigner dans la Play Console
| Champ | Valeur |
|---|---|
| Règles de confidentialité | `https://autoclics.creationapp.academy/privacy` |
| Site web | `https://autoclics.creationapp.academy` |
| E-mail | `aymenkssi@gmail.com` |

Avant l'envoi, mettre le site en ligne (`deploy/README.md`) et vérifier que `/privacy` s'ouvre.

## Idées de noms (à vérifier sur le Play Store et l'INPI avant de choisir)
- TapPilot – Clics automatiques
- Clikko : clic automatique
- AutoTap Studio
- TapRythme
- Repeat Tap – Auto Clicker

## Description courte (80 caractères max.)
Clics automatiques réglables : choisissez l'endroit et le nombre de clics/minute.

## Description complète
Automatisez les touchers répétitifs sur votre téléphone, simplement et sans publicité.

Placez une cible à l'endroit voulu, choisissez la vitesse en clics par minute, appuyez sur ▶ : Auto Clicker touche l'écran pour vous.

★ FONCTIONNALITÉS
• Cible flottante déplaçable, au-dessus de n'importe quelle application
• Vitesse réglable de 1 à 1200 clics par minute, ajustable en direct (− / +)
• Nombre de clics limité ou illimité
• Pause automatique si vous quittez l'application choisie
• Panneau de contrôle compact et déplaçable
• Aucune permission Internet, aucune donnée collectée

★ IDÉAL POUR
• Les personnes qui ont du mal à toucher l'écran de façon répétée
• Les jeux « idle » et « clicker » qui autorisent l'automatisation
• Les tâches répétitives et les tests d'applications

★ SERVICE D'ACCESSIBILITÉ
Auto Clicker utilise l'API AccessibilityService uniquement pour simuler les touchers que vous configurez et afficher la cible à l'écran. Aucun contenu de vos écrans n'est lu ni envoyé.

Respectez les règles des applications et des jeux que vous utilisez : certains interdisent l'automatisation.

## Déclaration « API d'accessibilité » (Play Console › Contenu de l'appli)
- **Outil d'accessibilité (isAccessibilityTool) ?** Non.
- **Fonctionnalité principale :** simuler des touchers répétés, configurés par l'utilisateur
  (emplacement, vitesse, nombre), dans l'application qu'il choisit.
- **Pourquoi l'API est indispensable :** seule l'API AccessibilityService (`dispatchGesture`)
  permet à une application de simuler un toucher dans une autre application sans accès root.
- **Données consultées :** uniquement le nom de l'application au premier plan, pour mettre en pause
  les clics si l'utilisateur quitte l'application choisie. Aucune donnée collectée ni partagée.
- **Actions autonomes ?** Non : automatisation déterministe ; les clics ne démarrent que lorsque
  l'utilisateur appuie sur ▶, à l'endroit et au rythme qu'il a définis.

## Vidéo exigée pour la déclaration (30 à 60 s, à filmer sur le téléphone)
1. Ouvrir l'application → appuyer sur « Activer le service d'accessibilité ».
2. Montrer l'écran d'explication et appuyer sur « J'accepte ».
3. Activer le service dans les réglages Android.
4. Revenir, choisir une application, placer la cible, appuyer sur ▶.
5. Montrer les clics, le compteur, − / +, puis ⏸ et ✕.
Mettez la vidéo sur YouTube en « Non répertoriée » et collez le lien dans le formulaire.

## Section « Sécurité des données »
- Données collectées : **Aucune**
- Données partagées : **Aucune**

## Catégorie et classification
- Catégorie : **Outils**
- Questionnaire de classification du contenu : aucun contenu sensible → « Tout public ».
