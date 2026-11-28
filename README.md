# LeafPanel

Centre de contrôle Android modulaire pour organiser les applications, fichiers et projets de l'écosystème Leaf.

## Version 0.3.0 (en préparation)\n- Gestionnaire des applications installées avec recherche et lancement direct.\n- Bibliothèque avec recherche, catégories personnalisables et export JSON.\n\n## Version 0.1.1
- Tableau de bord mobile léger.
- Bibliothèque locale : import de fichiers via le sélecteur Android, liste persistante des URI et ouverture avec une application compatible.
- Choix d'un dossier de travail, y compris sur carte SD lorsque le fournisseur Android le propose.
- Conservation des autorisations URI persistantes après redémarrage.
- Raccourcis vers les dépôts Leaf.
- Fonctionnement local en priorité, sans compte ni transmission de données.

## Construction
Java 17 et Gradle 8.9 :
`gradle assembleDebug`

APK : `app/build/outputs/apk/debug/app-debug.apk`

## Stockage et limites Android
LeafPanel utilise le Storage Access Framework. L'utilisateur choisit explicitement les fichiers ou dossiers auxquels l'application accède. Android peut restreindre la sélection de la racine d'une carte SD ou de certains dossiers système. Les URI mémorisées peuvent devenir invalides si un fichier est déplacé ou supprimé.

## Feuille de route
- Bibliothèque APK avec métadonnées et gestion des catégories.
- Explorateur SAF complet (navigation, création et gestion des fichiers).
- Catalogue de dépôts GitHub et suivi des versions.
- Contrat d'échange local entre modules Leaf, avec permissions par module.
- Sauvegarde/restauration et tests automatisés.
