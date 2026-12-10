# Sauvegarde PostgreSQL

Le bootstrap crée un volume Docker nommé `rct-platform_postgres-data`. Aucune sauvegarde de
production n'est automatisée à ce stade. Avant tout déploiement réel, définir une politique de
rétention chiffrée hors de l'hôte et tester régulièrement la restauration.

## Sauvegarde locale de développement

Créer le dossier local ignoré `backups/`, puis produire un dump au format custom avec le conteneur
PostgreSQL actif :

```bash
mkdir -p backups
docker compose --env-file .env exec -T postgres \
  sh -c 'pg_dump --format=custom --no-owner --username="$POSTGRES_USER" "$POSTGRES_DB"' \
  > "backups/rct-platform-$(date -u +%Y%m%dT%H%M%SZ).dump"
```

Ne jamais committer un dump, même issu d'un environnement de test réaliste.

## Test de restauration

Restaurer uniquement dans une base locale jetable, distincte de toute base partagée :

```bash
docker compose --env-file .env exec -T postgres \
  sh -c 'createdb --username="$POSTGRES_USER" rct_restore_test'
docker compose --env-file .env exec -T postgres \
  sh -c 'pg_restore --clean --if-exists --no-owner \
  --username="$POSTGRES_USER" --dbname=rct_restore_test' < backups/nom-du-dump.dump
```

Vérifier ensuite les migrations, les tables et un échantillon de données non sensibles, puis
supprimer la base de test. Une restauration de production exige une procédure validée et une
autorisation humaine explicite.
