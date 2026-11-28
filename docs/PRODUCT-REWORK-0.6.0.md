# LeafPanel — cahier de conception produit 0.6.0

## Positionnement
LeafPanel est un espace de travail personnel modulaire. Ce n'est ni un lanceur d'applications, ni un explorateur APK, ni un portail GitHub. Sa valeur centrale est la composition de tableaux et d'espaces organisés à l'intérieur de LeafPanel.

## Modèle mental
Un espace contient plusieurs tableaux ; un tableau contient des widgets. Chaque widget possède un type, des données, une apparence, une position, une taille, une visibilité et des actions. Les widgets partagent leurs données avec les vues détaillées de LeafPanel. Les widgets Android sur l'écran d'accueil sont une extension facultative, pas le produit principal.

## Espaces de premier niveau

### Privé — personnel et confidentiel
- Notes rapides, notes longues, journal et idées.
- Tâches, sous-tâches, listes, checklists et routines récurrentes.
- Agenda personnel : rendez-vous, anniversaires, échéances et rappels.
- Habitudes, objectifs, compteurs, séries et bilans.
- Budget personnel : dépenses, revenus, abonnements et échéances.
- Documents et pièces jointes privés, coffre local verrouillable.
- Projets personnels, listes de courses, inventaires et voyages.
- Suivi de temps, sessions de concentration et statistiques personnelles.

### Public — sorties et vie extérieure
- Cinéma : films, séances, salles, favoris et listes « à voir ».
- Concerts, festivals, spectacles et événements.
- Expositions, musées, patrimoine et activités culturelles.
- Restaurants, cafés, lieux et sorties.
- Sport, matchs, activités et événements locaux.
- Voyages, lieux à visiter, itinéraires et listes d'envies.
- Actualités et sujets suivis.
- Services et démarches publiques, dates et liens utiles.
- Listes de sorties planifiées et partageables.

Les informations externes doivent être datées, sourcées et signalées comme périssables. Ne jamais afficher une séance, un tarif, une disponibilité ou un horaire inventé. Prévoir des connecteurs et une saisie manuelle lorsque la source externe n'est pas disponible.

### Projets mixtes
- Projets, objectifs et tableaux de suivi.
- Tableaux de planification de travail ou d'étude.
- Listes collaboratives futures.
- Liens entre notes, tâches, événements, lieux et documents.

## Bibliothèque de widgets
Chaque widget doit être interactif, pas une carte décorative :
- Note, pense-bête et journal.
- Liste, checklist et tâches avec cases à cocher.
- Agenda, calendrier et prochain événement.
- Compte à rebours et date importante.
- Habitudes, progression et heatmap.
- Objectifs, jauges et statistiques.
- Budget, dépenses et échéances.
- Cinéma, films et séances (données vérifiées ou saisie manuelle).
- Sorties, événements et lieux (données sourcées ou saisie manuelle).
- Carte et lieux enregistrés.
- Liens et raccourcis contextualisés.
- Fichiers et documents.
- Galerie et images.
- Chronomètre, minuteur et focus.
- Tableaux, graphiques et widgets composés.

## Éditeur visuel — cœur de LeafPanel
- Toile libre avec grille facultative, zoom et panoramique.
- Déplacement tactile avec poignées ; redimensionnement et alignement.
- Calques, groupes, duplication, verrouillage et masquage.
- Annuler/rétablir, historique et autosauvegarde.
- Modèles de tableaux, pages et dispositions responsives.
- Panneau de propriétés : contenu, taille, couleur, typographie, bordure, opacité et comportement.
- Glisser-déposer depuis la bibliothèque vers la toile.
- Aperçu téléphone, tablette et ordinateur.
- Déplacer/copier un widget vers un autre tableau sans perdre son contenu.

## Architecture des données
- Modèle versionné JSON ou base locale structurée ; migration sans perte.
- Données d'un widget séparées de sa présentation.
- Identifiants stables, relations explicites, pièces jointes par URI.
- Sauvegarde/restauration, export complet et export sélectif.
- Stockage local prioritaire, mode hors ligne et synchronisations contrôlées par l'utilisateur.
- Cloisonnement Privé/Public ; verrouillage des éléments sensibles.
- Les données publiques importées conservent source, URL et date de consultation.

## Ce qui sort du périmètre principal
Retirer de l'accueil et du parcours principal :
- Lanceur générique de toutes les applications Android.
- Explorateur de fichiers généraliste.
- Catalogue d'APK et gestionnaire de projets GitHub.
- Pages de raccourcis vers des dépôts.
- Cartes factices LeafNotes, LeafSound ou autres modules non connectés.
- Widgets de remplissage qui affichent seulement « bientôt disponible ».

Les intégrations Leaf deviennent des fournisseurs de widgets et ne sont visibles que lorsqu'elles exposent un contrat fonctionnel et leurs permissions. Les fichiers restent disponibles comme pièces jointes dans l'espace Privé, pas comme explorateur autonome.

## Navigation cible
- Accueil : vue synthèse configurable.
- Privé.
- Public.
- Tableaux et éditeur.
- Bibliothèque de widgets.
- Paramètres et sauvegarde.

## Critères d'acceptation
1. Créer plusieurs tableaux nommés.
2. Ajouter, déplacer, redimensionner, dupliquer et supprimer un widget.
3. Sauvegarder puis restaurer la disposition et les données.
4. Les notes et tâches modifiées depuis un widget restent identiques dans leur vue détaillée.
5. Les espaces Privé et Public sont séparés et filtrables.
6. Les données externes affichent leur source et leur fraîcheur.
7. Aucun bouton ou widget de démonstration n'est présenté comme opérationnel.
8. Test sur Samsung Galaxy A15 5G (4 Go RAM), y compris hors ligne.
9. L'application reste légère ; les widgets coûteux ne s'actualisent pas en continu.
10. L'APK n'est livré comme vérifié qu'après CI réussie et inspection de l'artefact.
