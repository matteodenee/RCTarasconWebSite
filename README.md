# Plateforme RC Tarascon

Socle du projet de fin d'études de Matteo et Théo pour le Rugby Club Tarascon. Le dépôt contient
un monolithe modulaire Spring Boot, un frontend Next.js et une stack locale PostgreSQL, Mailpit et
Nginx. La première verticale d'identité permet l'inscription publique, la vérification de l'email et
l'activation d'un compte précréé par invitation. Elle ne contient aucun paiement réel ni donnée de
licencié réelle.

## Prérequis

Le chemin recommandé nécessite uniquement Docker et Docker Compose. Pour un lancement hors
conteneurs, utiliser Java 21 avec Maven 3.9.12 et Node 24.20.0 avec npm.

## Démarrage local

```bash
cp .env.example .env
docker compose --env-file .env up --build --detach
docker compose --env-file .env ps
```

Les valeurs de `.env.example` sont fictives et réservées au développement. Changer les mots de
passe dans tout environnement partagé. `SITE_URL` doit correspondre à l'origine publique du proxy
pour générer les métadonnées et le sitemap corrects.

Services disponibles par défaut :

- application même origine : <http://localhost:8088> ;
- santé backend via proxy : <http://localhost:8088/actuator/health> ;
- frontend direct : <http://localhost:3000> ;
- backend direct : <http://localhost:8080> ;
- Mailpit : <http://localhost:8025>.

Le parcours d'inscription est disponible sur <http://localhost:8088/inscription>. Les emails de
développement sont capturés par Mailpit et ne sont pas envoyés vers Internet. L'inscription crée une
fiche membre minimale en attente de validation ; elle ne rattache aucun enfant ni aucune fiche
existante automatiquement.

Arrêt local :

```bash
docker compose --env-file .env down
```

Ajouter `--volumes` supprime aussi la base locale et ne doit être utilisé que si cette perte est
voulue. Les principes de sauvegarde et de restauration sont décrits dans
`infra/backup/README.md`.

## Vérifications

Backend complet, y compris migration Flyway sur PostgreSQL 17 éphémère :

```bash
docker run --rm --network host \
  -v /var/run/docker.sock:/var/run/docker.sock \
  -v rct-maven-cache:/root/.m2 \
  -v "$PWD/backend:/workspace" -w /workspace \
  maven:3.9.12-eclipse-temurin-21 mvn --batch-mode test
```

Frontend :

```bash
docker run --rm -v "$PWD/frontend:/workspace" -w /workspace \
  node:24.20.0-bookworm-slim npm ci --no-audit --no-fund
docker run --rm -v "$PWD/frontend:/workspace" -w /workspace \
  node:24.20.0-bookworm-slim npm test
docker run --rm -v "$PWD/frontend:/workspace" -w /workspace \
  node:24.20.0-bookworm-slim npm run lint
docker run --rm -v "$PWD/frontend:/workspace" -w /workspace \
  node:24.20.0-bookworm-slim npm run build
```

Configuration Compose :

```bash
docker compose --env-file .env.example config --quiet
```

## Architecture et limites

- API métier sous `/api/v1`, contrôlée par Spring Boot ; le frontend ne porte aucune règle de
  confiance.
- Swagger UI et OpenAPI sont activés avec le profil `dev`, désactivés par défaut et en production.
- Les routes d'inscription, de vérification et d'activation sont non indexables. La connexion et les
  sessions authentifiées restent le prochain incrément.
- Les contrats `PaymentGateway`, outbox et audit n'appellent aucun service externe réel.
- Les montants financiers futurs doivent rester des entiers en centimes.

Consulter `docs/ARCHITECTURE.md`, `docs/CONVENTIONS.md` et `docs/ROADMAP.md` avant tout nouveau lot.
