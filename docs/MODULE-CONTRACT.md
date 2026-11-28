# Contrat d'interaction des modules Leaf

## Objectif
Définir une intégration sûre et prévisible entre LeafPanel et les applications Leaf sans créer de dépendance obligatoire entre elles.

## Principes
- Chaque module reste utilisable seul.
- Aucun module ne lit les données privées d'un autre sans autorisation explicite.
- Les échanges passent par des fichiers d'export/import ou des intents Android documentés.
- Chaque échange annonce son type MIME, sa version de schéma et son application source.
- Les données reçues sont validées avant import; les chemins arbitraires et scripts exécutables ne sont jamais lancés automatiquement.

## Enveloppe JSON proposée
```json
{
  "schema": "leaf.exchange.v1",
  "source": "LeafNotes",
  "createdAt": "2026-11-28T12:00:00Z",
  "contentType": "application/vnd.leaf.notes+json",
  "payload": {}
}
```

## Permissions
- Importer : l'utilisateur choisit le fichier.
- Exporter : l'utilisateur choisit la destination.
- Ouvrir un module : via son lien officiel ou un intent explicite.
- Automatiser : opt-in distinct, révocable, journalisé.
- Pas de contrôle distant ni d'exécution de code implicite.

## Compatibilité
Les champs inconnus doivent être ignorés; une version de schéma majeure incompatible doit être refusée avec un message explicite.
