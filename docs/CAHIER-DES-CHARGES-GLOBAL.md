# LeafPanel — Cahier des charges global
Version du document : 1.0
Statut : référence fonctionnelle et technique évolutive

## 1. Vision et périmètre
LeafPanel est le centre de contrôle personnalisable de LeafVibe. Il comprend :
- une application Android avec tableau de bord, éditeur et widgets d'écran d'accueil ;
- une application Desktop distincte pour Windows, Linux et macOS ;
- un format commun de panneaux, pages, widgets, thèmes et automatisations ;
- un système d'intégration explicite avec les applications Leaf et des fournisseurs externes compatibles.

Un APK Android ne peut pas créer directement des widgets natifs sur Windows/macOS/Linux. Le client Desktop est un livrable distinct. Une APK Leaf ne devient pas automatiquement un widget : elle doit exposer un AppWidgetProvider Android, un contrat d'intégration ou une API autorisée.

## 2. Éditeur visuel de type Canva
- Plusieurs espaces de travail, panneaux, pages, tableaux de bord et modèles.
- Glisser-déposer, poignées de déplacement et redimensionnement, rotation lorsque pertinente.
- Grille configurable, aimantation, règles, guides, alignement, distribution et marges.
- Zoom, panoramique, aperçu plein écran et aperçu par taille d'écran.
- Sélection simple/multiple, copier/coller, duplication, suppression.
- Groupes, sous-groupes, calques, ordre avant/arrière, verrouillage et masquage.
- Annuler/rétablir, historique, versions, restauration et autosauvegarde.
- Inspecteur de propriétés contextuel et édition en lot.
- Bibliothèque d'éléments, composants réutilisables et modèles.
- Import/export de panneaux en format JSON versionné avec ressources associées.

## 3. Constructeur de widgets sans code
Composants : texte, image, icône, bouton, lien, liste, grille, champ de saisie, menu, onglet, graphique, compteur, jauge, progression, horloge, calendrier, média, notification, météo via fournisseur, état système et aperçu de fichier.
- Propriétés visuelles : dimensions, marges, espacements, typographie, couleurs, bordures, ombres, transparence, fonds et états.
- Propriétés fonctionnelles : source de données, événements, actions, navigation, conditions et paramètres.
- Modes compact, normal, détaillé et responsive.
- États chargement, vide, erreur, hors ligne et données périmées.
- Prévisualisation et test sans exécuter de code arbitraire.
- Composants accessibles : libellés, taille de cible, contraste et navigation clavier.

## 4. Types de widgets et compatibilité
- Widgets natifs internes LeafPanel.
- Widgets fournis par les applications Leaf via contrat déclaré.
- Widgets Android externes utilisant les mécanismes officiels AppWidget.
- Widgets Desktop via adaptateurs natifs propres à chaque OS.
- Widgets intégrés dans le tableau de bord LeafPanel, indépendants du widget d'écran d'accueil.
- Un widget tiers installé ne peut être rendu arbitrairement interactif : son application doit publier un fournisseur ou une interface autorisée.
- Limiter les mises à jour selon les contraintes énergétiques et politiques de chaque plateforme.

## 5. Intégration de l'écosystème Leaf
- Registre des modules : identifiant stable, nom, version, icône, capacités, état, compatibilité et provenance.
- Détection, ouverture, installation assistée si permise, mise à jour et désactivation.
- Catalogue de widgets exposés par chaque Leaf.
- Contrat commun : manifeste, identifiant de widget, schéma de données versionné, événements, actions, permissions et exigences de plateforme.
- Connexions explicites : LeafNotes, LeafSound, LeafTracker, LeafStudio2D, LeafActu, LeafWatch, LeafColour, LeafBridge, LeafCore et modules futurs.
- Détection des modules absents, incompatibles, obsolètes ou déconnectés.
- API publique documentée et exemples d'intégration pour développeurs.
- Pas de lecture des bases privées d'une autre application sans API/autorisation explicite.

## 6. Actions, automatisations et événements
- Actions configurables : ouvrir une page/app, lancer une fonction exposée, créer une note, lancer une playlist, afficher une statistique, envoyer une notification ou demander une confirmation.
- Déclencheurs : appui, horaire, événement module, changement de connexion ou état système autorisé.
- Conditions et chaînes d'actions avec visualisation claire.
- Historique des exécutions, erreurs, délais et possibilité d'interrompre.
- Automatisations désactivables, limites d'exécution et confirmations pour actions sensibles.
- Aucun accès caché, contournement de permissions ou exécution arbitraire de scripts importés.

## 7. Organisation et bibliothèque
- Dossiers, catégories, tags, favoris, collections et recherche globale.
- Modèles de panneaux, widgets, thèmes et automatisations.
- Import/export avec prévisualisation, validation, gestion des conflits et détection de doublons.
- Corbeille avec restauration et suppression définitive confirmée.
- Liens entre éléments et références sans déplacer les fichiers sources.
- Explorateur des emplacements autorisés, stockage interne, carte SD et stockage externe.
- Gestion de l'espace, taille des ressources et fichiers manquants.

## 8. Synchronisation et multi-appareils
- Fonctionnement local et hors ligne en priorité.
- Appairage explicite des appareils et révocation.
- Synchronisation optionnelle téléphone/ordinateur sur réseau local ou service choisi.
- Choix par l'utilisateur des panneaux, données et ressources synchronisés.
- Chiffrement en transit, authentification des appareils et journal des transferts.
- Gestion des conflits, versions et restauration.
- Aucun compte LeafPanel obligatoire pour un usage local.
- Bluetooth réservé aux usages adaptés ; transfert de fichiers volumineux par réseau local ou support amovible.

## 9. Sécurité et confidentialité
- Permissions minimales par module, widget, action et ressource.
- Autorisations distinctes : lecture, écriture, suppression, lancement, réseau et partage.
- Consentement explicite et confirmation des opérations sensibles.
- Révocation facile et visibilité des accès actifs.
- Journal consultable et exportable.
- Validation des données importées, schémas, tailles et types MIME.
- Pas d'exécution de code provenant d'un widget tiers.
- Protection des secrets, données locales et sauvegardes.
- Mode verrouillé et masquage des informations sensibles sur écran verrouillé.
- Gestion de l'expiration, suppression et rétention des données.

## 10. Tableau de bord et personnalisation
- Pages et panneaux favoris, navigation latérale ou inférieure adaptée à la taille.
- Thèmes LeafColour, mode clair/sombre, fonds, palettes et typographies.
- Dispositions par profil et par appareil.
- Widgets redimensionnables, réorganisables et adaptatifs.
- Barre de recherche universelle, commandes rapides et raccourcis.
- Notifications regroupées, centre d'activité et indicateurs d'état.
- Mode compact, mode avancé, mode accessibilité et mode présentation.
- Possibilité de restaurer la disposition par défaut.

## 11. Surveillance et diagnostics
- État des modules, widgets, connexions, synchronisations et tâches.
- Informations système accessibles via API officielles : espace, batterie et mémoire selon les limites Android/OS.
- Diagnostics, journaux filtrables, rapports de plantage et export volontaire.
- Indicateurs de fraîcheur des données et dernière actualisation.
- Contrôle des tâches en arrière-plan et de la consommation énergétique.
- Vérification de l'intégrité des sauvegardes et ressources.

## 12. Desktop
- Application dédiée Windows, Linux et macOS.
- Fenêtre redimensionnable, mode panneau et démarrage configurable.
- Widgets intégrés au bureau via capacités natives de chaque système, selon disponibilité.
- Éditeur visuel partagé et format de projet commun.
- Raccourcis, notifications et gestion multi-écrans.
- Mises à jour et désinstallation propres.
- Le dépôt Android seul ne constitue pas un client Desktop.

## 13. Accessibilité, langues et expérience
- Français et architecture prête pour d'autres langues.
- Contraste, tailles de texte, lecteurs d'écran et navigation clavier.
- Zones tactiles suffisantes, commandes alternatives au glisser-déposer.
- Tutoriel, exemples, aide contextuelle et état des permissions.
- Messages d'erreur compréhensibles et récupération après erreur.

## 14. Sauvegardes et portabilité
- Sauvegarde manuelle et planifiée si la plateforme l'autorise.
- Export complet ou sélectif des panneaux, widgets, thèmes, connexions non secrètes et ressources.
- Aucun secret ou jeton exporté en clair.
- Restauration avec aperçu, validation, choix des éléments et gestion des conflits.
- Format JSON versionné, manifeste, empreintes et migrations.
- Import depuis carte SD, ZIP et emplacement choisi.

## 15. Qualité, tests et livraison
- Tests unitaires du moteur de disposition, modèles, migrations et permissions.
- Tests d'intégration des fournisseurs de widgets et API Leaf.
- Tests UI sur plusieurs tailles d'écran et orientations.
- Tests de reprise après arrêt, redémarrage, manque d'espace et hors ligne.
- Vérification des permissions, accessibilité et consommation.
- Compilation debug et release, signature maîtrisée et notes de version.
- Vérification de l'APK, de son nom, de sa version, de son empreinte et de l'artefact avant annonce.
- Matrice de compatibilité Android et essais réels sur appareils.
- Ne pas déclarer une fonction terminée avant test fonctionnel.

## 16. Phasage recommandé
A. Fondation : identité, navigation, modèle de données, sauvegarde, tests, icône et tableau de bord.
B. Éditeur : canvas, grille, drag/drop, resize, calques, groupes, undo/redo, modèles.
C. Widgets Android : AppWidgetProvider, configuration, tailles, mises à jour et actions sûres.
D. SDK Leaf : contrat, registre, catalogue de widgets, premières intégrations réelles.
E. Automatisations, bibliothèque, diagnostics et synchronisation.
F. Client Desktop et adaptateurs natifs.
G. Stabilisation, accessibilité, sécurité, performance et publication.

## 17. Critères d'acceptation
- Les modifications du panneau persistent après fermeture et redémarrage.
- Les commandes déplacer, redimensionner, grouper, dupliquer, supprimer, annuler et rétablir fonctionnent réellement.
- Les widgets Android peuvent être ajoutés, configurés, redimensionnés et retirés via Android.
- Un module Leaf peut déclarer un widget et ses capacités sans exposer ses données privées.
- Les permissions sont explicites, révocables et journalisées.
- Les imports et restaurations sont validés et ne détruisent pas les données existantes.
- Les fonctions affichent clairement leurs états hors ligne, erreur et indisponibilité.
- Les builds et artefacts sont vérifiés avant livraison.

## 18. Règle de gestion du périmètre
Ce document constitue la base de référence pour éviter les oublis connus. Toute nouvelle fonction devra être évaluée, documentée, sécurisée et ajoutée à la feuille de route. Aucune spécification ne peut garantir qu'aucun besoin nouveau n'apparaîtra ; l'architecture doit donc rester modulaire et extensible.
