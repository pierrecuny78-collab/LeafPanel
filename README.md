# LeafPanel

Centre de contrôle Android modulaire pour organiser les applications, fichiers et projets de l'écosystème Leaf.

## Version 0.5.0 — stabilisation du widget Android
- Tableau de bord Android et éditeur de blocs avec ajout, renommage, réordonnancement et suppression.
- Widget natif d'écran d'accueil affichant les blocs configurés (jusqu'à trois libellés, puis un compteur), l'heure de mise à jour et un accès direct au panneau.
- Bibliothèque locale via Storage Access Framework : import, recherche, catégories et export JSON.
- Gestionnaire des applications installées avec recherche et lancement.
- Choix d'un dossier de travail, y compris sur carte SD lorsque le fournisseur Android le propose.
- Identité visuelle LeafColour / LeafBridge : bleu nuit #0F1B2B et vert #22C55E.
- Compilation CI avec vérification de présence et de taille de l'APK avant publication de l'artefact.

## État honnête des fonctionnalités
L'éditeur actuel permet de gérer l'ordre des blocs, mais ne propose pas encore le glisser-déposer libre, le redimensionnement, les calques, les groupes ou l'historique annuler/rétablir. Le widget d'écran d'accueil est un résumé compact qui ouvre LeafPanel ; il ne reproduit pas encore toute la toile. Les blocs LeafNotes et LeafSound restent des points d'intégration tant que les applications ne publient pas un contrat compatible.

## Construction
JDK 17, Android SDK Platform 35, Gradle 8.9 :
`gradle --no-daemon assembleDebug`

APK : `app/build/outputs/apk/debug/app-debug.apk`

Le workflow GitHub Actions publie l'artefact `LeafPanel-0.5.0-debug` après compilation et vérification de l'existence de l'APK.

## Stockage et limites Android
LeafPanel utilise le Storage Access Framework. L'utilisateur choisit explicitement les fichiers ou dossiers auxquels l'application accède. Android peut restreindre la sélection de la racine d'une carte SD ou de certains dossiers système. Les URI mémorisées peuvent devenir invalides si un fichier est déplacé ou supprimé.

## Architecture et limites multiplateformes
- Le client Android fournit le tableau de bord et le widget d'écran d'accueil Android.
- Un client Desktop séparé est nécessaire pour Windows, Linux et macOS ; ce dépôt Android ne produit pas ces exécutables.
- Une application Leaf tierce doit publier un AppWidgetProvider Android ou une interface d'intégration documentée. Une APK installée ne peut pas être transformée arbitrairement en widget.
- Le fonctionnement reste local en priorité, sans compte LeafPanel obligatoire.

## Version 0.6.0
- Centre de contrôle des Leaf, distinct de LeafLauncherOS (l'accueil) : blocs
  personnalisables (ordre, nom, taille, blocs personnalisés avec lien), recherche globale.
- Nouveaux blocs : batterie, stockage, appareil, applications favorites/récentes, notes rapides.
- Applications : filtres Leaf/favoris/récents, détails, paramètres Android.
- Bibliothèque : catégories, favoris, import/export JSON fusionné sans écraser.
- Sauvegarde complète JSON, thèmes, journal de crash, widget d'accueil mis à jour.
- Anciens formats relus exactement (`widgets`, `widget_title_*`, `library`, `folder_uri`).

## Version 0.7.0 (deuxième passe)
- 21 types de blocs (+ calendrier, compte à rebours, presse-papiers, raccourcis
  Android, Leaf en chiffres, sauvegarde, recherche globale, aide).
- Démarrage plus rapide : panneau affiché tout de suite, applications chargées en
  arrière-plan et mises en cache ; listes paginées, recherche sans accents.
- Éditeur : dispositions prédéfinies (Essentiel, Complet, Applications, Minimal),
  monter un bloc tout en haut. 25 dépôts Leaf listés et cherchables.
- Notes multiples (ancienne note rapide conservée), bibliothèque triable avec
  renommage d'affichage et notes par fichier, dernière sauvegarde affichée.
- Export/import JSON v3 fusionné, anciens formats relus exactement.
