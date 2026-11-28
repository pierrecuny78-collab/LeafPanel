# LeafPanel

LeafPanel est un centre de contrôle Android modulaire pour organiser les applications, fichiers et projets de l'écosystème Leaf.

## Version 0.1.0
- Tableau de bord mobile.
- Bibliothèque locale et espaces de projets.
- Explorateur via le sélecteur Android Storage Access Framework.
- Préparation des connexions GitHub et modules Leaf.
- Fonctionnement local en priorité.

## Construction
Utiliser Java 17 et Gradle 8.9, puis lancer : gradle assembleDebug

APK : app/build/outputs/apk/debug/app-debug.apk

## Confidentialité
Aucun accès général au stockage n'est demandé. L'utilisateur choisit les fichiers et dossiers via les sélecteurs Android. Aucune donnée personnelle n'est envoyée dans cette version.
