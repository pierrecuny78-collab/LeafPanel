# LeafPanel Desktop — feuille de route

## Cibles
Windows, Linux et macOS, avec un panneau redimensionnable, des widgets de bureau et un éditeur visuel.

## Architecture proposée
- Interface commune : tableau de bord, pages, grilles et bibliothèque de widgets.
- Adaptateurs natifs par système pour fenêtres, démarrage, notifications et widgets.
- Connecteur local sécurisé vers les modules Leaf.
- Synchronisation optionnelle avec Android via réseau local, avec appairage et confirmation.

## Éditeur visuel
- Grille et repères d'alignement.
- Glisser-déposer avec poignées de déplacement et redimensionnement.
- Calques, groupes, catégories, duplication et suppression.
- Annuler/rétablir et aperçu.
- Sauvegarde des dispositions en JSON versionné.

## Phasage
1. Stabiliser le contrat de widgets partagé avec Android.
2. Construire le prototype desktop et le moteur de disposition.
3. Ajouter les adaptateurs de widgets natifs et les connexions aux modules Leaf.
4. Ajouter la synchronisation sécurisée entre appareils.

Ce dépôt Android ne produit pas encore les exécutables desktop.
