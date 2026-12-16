# RCT — Journal Théo

> Mis à jour le 15/12/2026 à partir des preuves Git et des commandes réellement exécutées.

## État actuel

- Branche active : `feat/website-backend`, issue de `origin/dev` (`3fdae0c`).
- Commit applicatif : `6e007e8` (`feat(website): implement public site settings, news and partners backend`).
- Lot : `website` — Lot 2A : socle backend du site public (configuration brouillon/publiée, actualités, partenaires/sponsors et label école de rugby) + correctif de revue PR #8 (`[P2]`).
- Tests exécutés : 66/66 tests backend verts sous Java 21 avec PostgreSQL 17 Testcontainers, auto-migration Flyway (`ddl-auto: validate`) et vérification Spring Modulith.
- Blocages : aucun blocage ; branche prête pour revue avant ouverture de PR vers `dev`.

## Dernier bilan

- Date : 15/12/2026 — Lot 2A `website` (socle backend).
- Branche / commit : `feat/website-backend` ; départ `3fdae0c`, commit applicatif `6e007e8`.
- Réalisé et commité :
  - **Migration Flyway :** `V20261215091734__create_website_tables.sql` (`site_settings` à états `DRAFT`/`PUBLISHED`, `news_post`, `partner`, contraintes `CHECK` RGAA 1.1 sur les textes alternatifs et index partiels publics).
  - **Module `website` :** structuration `internal/{domain,application,infrastructure,web}`, validation stricte des URLs (`https://`), références médias (`/media/...` ou `https://`), RGAA 1.1 (`*_alt` obligatoire si `*_ref` renseigné), pagination bornée (`1..50`) et journalisation `AuditTrail` (`website.site.published`, `website.news.published`, `website.news.unpublished`, `website.partner.created`, `website.partner.updated`) via `CurrentAccountProvider`.
  - **API REST :** endpoints `/api/v1/public/{site,news,news/{id},partners}` ouverts en `GET` avec `Cache-Control: public, max-age=60, stale-while-revalidate=300` et endpoints `/api/v1/admin/*` réservés à `ROLE_DIRECTOR` avec CSRF et `Cache-Control: no-store`.
  - **Tests :** `WebsiteValidationTests` (6 tests), `WebsitePostgresIntegrationTests` (4 tests Testcontainers PostgreSQL 17), `WebsiteSecurityApiTests` (3 tests MockMvc) et ajout des `@MockitoBean` des repositories `website` dans `PlatformApplicationTests` et `HealthEndpointSecurityTests`.
  - **Documentation :** mise à jour de `docs/API.md` (§12), `docs/MODELE_DONNEES.md` (§9, Site public) et `docs/progress/theo.md`.
- Tests (commandes + résultats) :
  - `docker run --rm --network host -v /var/run/docker.sock:/var/run/docker.sock -v rct-maven-cache:/root/.m2 -v "$PWD/backend:/workspace" -w /workspace maven:3.9.12-eclipse-temurin-21 mvn --batch-mode test` : `Tests run: 66, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (incluant `ModularityTests`, `FlywayMigrationTests`, `PlatformApplicationTests`, `HealthEndpointSecurityTests`, les 13 nouveaux tests `website` et la suite `identity` après fusion de `origin/dev`).
  - `git diff --check` : succès sans erreur.
- Contrats API / migrations / événements affectés :
  - Nouvelle migration : `V20261215091734__create_website_tables.sql`.
  - Endpoints documentés dans `docs/API.md` §12 ; schéma documenté dans `docs/MODELE_DONNEES.md` §9.
  - Aucune dépendance ajoutée vers les autres modules métier (utilisation exclusive de `shared.*` et optionnelle de `audit.api.AuditTrail`).
- Prochain lot : Lot 2B (pages publiques Next.js + SEO) puis Lot 2C (upload binaire contrôlé et écrans d'administration).
