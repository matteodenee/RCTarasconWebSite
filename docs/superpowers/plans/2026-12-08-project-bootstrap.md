# Project Bootstrap Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Livrer un socle RC Tarascon reproductible, modulaire, testé et exécutable avec Docker Compose.

**Architecture:** Un reverse proxy même origine dessert Next.js et route `/api/v1` vers un monolithe Spring Boot connecté à PostgreSQL. Spring Modulith vérifie les frontières, tandis que les contrats outbox, audit et paiement restent minimaux et sans intégration externe réelle.

**Tech Stack:** Java 21, Spring Boot 4.1.2, Maven 3.9.12, Spring Modulith 2.1.3, springdoc 3.2.1, PostgreSQL 17, Node 24.20.0, Next.js 16.5.1, React 19.3.1, Tailwind CSS 4.3.5, npm.

**Spec:** `docs/superpowers/specs/2026-12-08-project-bootstrap-design.md`

## Global Constraints

- Branche `feat/project-bootstrap` issue de `origin/dev`; aucun push direct vers `dev` ou `main`.
- API `/api/v1`; validation invalide = 400, conflit métier = 409, jamais 422.
- Montants uniquement en centimes entiers (`long`/`BIGINT`/entier JSON).
- Aucun secret, aucune donnée réelle, aucun paiement ou email réel.
- Next.js ne porte aucune règle métier ou autorisation de confiance.

## Review Focus

- Démarrage sans Java 21 ni Node 24 sur l'hôte : le chemin Docker doit fonctionner.
- Démarrage avec base indisponible : les healthchecks doivent rester explicites et ne pas masquer l'échec.
- Production : Swagger UI et API docs doivent être désactivés.
- Frontend privé : aucune indexation ni cache public de données de session.
- Événements outbox et audit : payloads sans secret et montants représentés par des entiers.

---

### Task 1: Repository hygiene and runtime contracts

**Files:**
- Modify: `.gitignore`
- Create: `.env.example`, `.nvmrc`, `.node-version`, `.github/pull_request_template.md`

**Interfaces:**
- Produces: noms de variables communs utilisés par Compose, Spring Boot et la documentation.

- [ ] Écrire les attentes de configuration dans le design et vérifier qu'aucun fichier privé n'est suivi.
- [ ] Compléter `.gitignore` sans ignorer `docs/`, migrations, tests ou exemples synthétiques.
- [ ] Ajouter les fichiers de version Node et `.env.example` avec valeurs fictives.
- [ ] Vérifier avec `git status --ignored` et `git ls-files AGENTS.md .env`.
- [ ] Committer `chore: define project runtime configuration`.

### Task 2: Backend foundation and modular boundaries

**Files:**
- Create: `backend/pom.xml`
- Create: `backend/src/main/java/fr/rctarascon/platform/PlatformApplication.java`
- Create: `backend/src/main/java/fr/rctarascon/platform/{identity,members,organization,registrations,finance,catalog,allocations,shop,notifications,website,audit,shared}/package-info.java`
- Create: `backend/src/main/resources/application.yml`, `application-dev.yml`, `application-prod.yml`
- Test: `backend/src/test/java/fr/rctarascon/platform/PlatformApplicationTests.java`
- Test: `backend/src/test/java/fr/rctarascon/platform/ModularityTests.java`

**Interfaces:**
- Produces: application Spring, configuration DB/Flyway, modules Java directs et vérification `ApplicationModules.of(PlatformApplication.class).verify()`.

- [ ] Écrire les tests de contexte et de modularité avant les classes de production.
- [ ] Exécuter `mvn test` avec Java 21 et constater l'échec dû au scaffold absent.
- [ ] Ajouter le POM verrouillé et l'application minimale.
- [ ] Ajouter les packages de modules et configurations par environnement.
- [ ] Relancer `mvn test` et obtenir tous les tests verts.
- [ ] Committer `feat(backend): bootstrap modular Spring application`.

### Task 3: API health, error contract and transverse ports

**Files:**
- Create: `backend/src/main/java/fr/rctarascon/platform/shared/web/ApiExceptionHandler.java`
- Create: `backend/src/main/java/fr/rctarascon/platform/shared/web/ApiProblem.java`
- Create: `backend/src/main/java/fr/rctarascon/platform/finance/api/PaymentGateway.java`
- Create: `backend/src/main/java/fr/rctarascon/platform/notifications/api/OutboxPublisher.java`
- Create: `backend/src/main/java/fr/rctarascon/platform/audit/api/AuditTrail.java`
- Create: `backend/src/main/resources/db/migration/V20261208143000__create_outbox_and_audit_tables.sql`
- Test: `backend/src/test/java/fr/rctarascon/platform/shared/web/ApiExceptionHandlerTests.java`
- Test: `backend/src/test/java/fr/rctarascon/platform/finance/api/PaymentGatewayContractTests.java`
- Test: `backend/src/test/java/fr/rctarascon/platform/database/FlywayMigrationTests.java`

**Interfaces:**
- Produces: `PaymentGateway.startPayment(PaymentRequest) -> PaymentSession`, `OutboxPublisher.publish(OutboxMessage)`, `AuditTrail.record(AuditEvent)` et tables `outbox_event`/`audit_log`.

- [ ] Écrire les tests des statuts 400/409, des montants entiers et de la migration.
- [ ] Exécuter les tests ciblés et vérifier leurs échecs attendus.
- [ ] Implémenter les DTO/ports minimaux et le gestionnaire HTTP.
- [ ] Ajouter la migration avec UUID, `TIMESTAMPTZ`, contraintes et index utiles.
- [ ] Relancer les tests ciblés puis toute la suite backend.
- [ ] Committer `feat(platform): add shared audit outbox and payment contracts`.

### Task 4: Public and private frontend shell

**Files:**
- Create: `frontend/package.json`, `package-lock.json`, `next.config.ts`, `tsconfig.json`, `eslint.config.mjs`, `postcss.config.mjs`, `vitest.config.ts`
- Create: `frontend/src/app/layout.tsx`, `page.tsx`, `globals.css`, `robots.ts`, `sitemap.ts`
- Create: `frontend/src/app/connexion/page.tsx`, `frontend/src/app/espace-membre/page.tsx`
- Test: `frontend/src/app/page.test.tsx`, `frontend/src/app/metadata.test.ts`

**Interfaces:**
- Produces: accueil public SSR, métadonnées SEO, routes privées `noindex`, redirection de l'espace membre vers la connexion.

- [ ] Écrire les tests de contenu public et de non-indexation avant les pages.
- [ ] Exécuter `npm test` sous Node 24 et constater les échecs attendus.
- [ ] Ajouter le manifeste verrouillé et la configuration Next/Tailwind/Vitest.
- [ ] Implémenter le layout, l'accueil sobre mobile-first, robots/sitemap et routes privées.
- [ ] Exécuter `npm test`, `npm run lint` et `npm run build`.
- [ ] Committer `feat(frontend): add public and private application shell`.

### Task 5: Docker Compose and same-origin proxy

**Files:**
- Create: `compose.yaml`
- Create: `backend/Dockerfile`, `frontend/Dockerfile`
- Create: `infra/proxy/nginx.conf`
- Create: `infra/backup/README.md`

**Interfaces:**
- Produces: services `postgres`, `mailpit`, `backend`, `frontend`, `proxy`; `/api/v1` et `/actuator` routés vers Spring, le reste vers Next.js.

- [ ] Ajouter les Dockerfiles multi-stage avec Java 21 et Node 24.20.0.
- [ ] Ajouter Compose avec PostgreSQL 17, volumes nommés, healthchecks et variables sans secret en dur.
- [ ] Ajouter Nginx et vérifier le routage `/_next/` et `/api/`.
- [ ] Exécuter `docker compose config` puis les builds.
- [ ] Démarrer la stack et vérifier les healthchecks si les ressources locales le permettent.
- [ ] Committer `build: add local container stack`.

### Task 6: CI, documentation and progress handoff

**Files:**
- Create: `.github/workflows/ci.yml`
- Create: `README.md`
- Modify: `docs/progress/matteo.md`

**Interfaces:**
- Produces: commandes reproductibles et bilan vérifiable du bootstrap.

- [ ] Ajouter une CI backend Java 21, frontend Node 24 et validation Compose.
- [ ] Documenter prérequis, variables, démarrage, tests, URLs et limites du bootstrap.
- [ ] Exécuter la suite complète backend/frontend, les builds et `docker compose config`.
- [ ] Inspecter le diff, rechercher secrets/données personnelles et exécuter `git diff --check`.
- [ ] Mettre à jour uniquement `docs/progress/matteo.md` avec résultats réels.
- [ ] Committer `docs: document project bootstrap workflow`.
- [ ] Pousser `feat/project-bootstrap` et ouvrir une PR vers `dev` avec tests, risques, API et migrations.
