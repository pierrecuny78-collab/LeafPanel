# LeafPanel

LeafPanel est un espace de travail personnel modulaire : tableaux personnalisables, widgets interactifs, organisation privée et découverte publique.

## Direction produit 0.6.0
Le cœur de LeafPanel est l'éditeur de tableaux **dans l'application**. L'utilisateur crée plusieurs espaces, choisit ses widgets, les place librement, les redimensionne et relie leurs données.

### Espaces
- **Privé** : notes, journal, tâches, agenda, rappels, habitudes, objectifs, budget, documents privés, projets et listes.
- **Public** : cinéma et séances, concerts, spectacles, expositions, restaurants, sorties, sport, voyages, actualités et services utiles.
- **Projets** : tableaux de travail/étude et listes mixtes.

### Widgets visés
Notes, tâches/checklists, agenda, calendrier, compte à rebours, habitudes, objectifs, statistiques, budget, cinéma, événements, lieux, cartes, liens, documents, galerie, focus/minuteur, graphiques et widgets composés.

### Éditeur
Toile libre, glisser-déposer, poignées de redimensionnement, grille facultative, zoom, calques, groupes, alignement, duplication, verrouillage, annuler/rétablir, historique, modèles, sauvegarde automatique et aperçu multi-écrans.

## Nettoyage du périmètre
L'accueil ne doit plus être un lanceur Android, un explorateur généraliste, un catalogue APK, un portail GitHub ou une liste de raccourcis vers des modules. Les intégrations Leaf sont des fournisseurs de widgets et ne sont visibles que lorsqu'elles fonctionnent réellement. Les fichiers sont gérés comme pièces jointes de l'espace Privé. Aucun faux widget ou placeholder ne doit être présenté comme fonctionnel.

## État actuel du code Android
La version de production actuelle est 0.5.0. Son écran principal contient encore des cartes Applications installées, Explorateur, Projets GitHub et Modules Leaf ; ses widgets Notes et LeafSound sont des placeholders. L'éditeur est une liste réordonnable et non une toile libre. Cette branche documente la refonte produit ; elle ne prétend pas livrer déjà les fonctions de l'éditeur avancé.

Voir `docs/PRODUCT-REWORK-0.6.0.md` pour le cahier de conception et les critères d'acceptation.
