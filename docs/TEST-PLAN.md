# Plan de tests LeafPanel

## À vérifier sur chaque APK
1. L'application démarre sans crash sur Android 8+.
2. Le tableau de bord et tous les boutons répondent.
3. Importer un fichier via le sélecteur Android.
4. La bibliothèque conserve sa liste après fermeture et redémarrage.
5. Les doublons d'URI ne créent pas de doublon.
6. La recherche filtre les fichiers sans en supprimer.
7. Retirer un élément enlève uniquement sa référence, jamais le fichier original.
8. Ouvrir un fichier transmet l'URI à une application compatible.
9. Choisir un dossier sur stockage interne et carte SD lorsque proposé.
10. Exporter le JSON puis vérifier qu'il est lisible.
11. Les URI révoquées ou fichiers déplacés affichent une erreur compréhensible.
12. Vérifier l'interface en petit écran et avec police agrandie.

## Limites connues
- Android peut bloquer la sélection de racines ou dossiers système.
- La bibliothèque conserve des URI, pas une copie des fichiers.
- La compatibilité d'ouverture dépend des applications installées.
- La connexion GitHub est actuellement un raccourci web, pas une API authentifiée.

## Critère de publication
Ne pas annoncer une version comme testée sur appareil tant qu'un essai réel sur un téléphone Android n'a pas été effectué.
