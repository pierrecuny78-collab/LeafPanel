# Contrat des widgets Leaf

## Objectif
Permettre à LeafPanel d'afficher et d'organiser des widgets fournis par les applications Leaf.

## Principe Android
Une application Leaf peut fournir un vrai widget d'écran d'accueil avec Android AppWidgetProvider. Elle déclare son provider dans son manifeste et fournit une configuration de widget si nécessaire. Android laisse ensuite l'utilisateur ajouter le widget depuis le sélecteur de widgets.

LeafPanel peut aussi afficher dans son propre éditeur des blocs intégrés fournis par ses propres modules via un contrat documenté.

## Ce que LeafPanel ne peut pas faire automatiquement
Une APK tierce ne peut pas être transformée arbitrairement en widget interactif simplement parce qu'elle est installée. Le module doit exposer un AppWidgetProvider Android, ou une API/intention d'intégration explicite. LeafPanel ne lit pas l'interface privée d'une autre application.

## Identifiant et métadonnées proposés
Chaque module doit déclarer :
- identifiant stable du module (ex. leaf.notes)
- nom et version du module
- types de widgets disponibles
- actions autorisées et destinations explicites
- schéma de données et version
- permissions minimales nécessaires

## Sécurité
- Aucune exécution de code fourni par un widget.
- Pas d'accès implicite aux données privées.
- L'utilisateur choisit les modules et widgets à connecter.
- Les actions sensibles demandent une confirmation.
- Les données affichées sont validées et limitées.

## Compatibilité ordinateur
Sur Windows, Linux et macOS, les widgets seront fournis par une application LeafPanel Desktop distincte. Le contrat de données pourra être partagé, mais les intégrations natives de widgets sont propres à chaque système.
