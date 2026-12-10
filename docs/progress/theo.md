# RCT — Journal Théo

> Mis à jour le 10/12/2026 à partir des preuves Git et des commandes réellement exécutées.

## État actuel

- Branche active : `feat/organization-referentials`, issue de `origin/dev` (`c2fa0d9`).
- Dernier commit de référence : `32a86aa` (avant commit documentaire de suivi).
- PR ouverte : aucune ouverte à ce stade (prête pour revue avant ouverture vers `dev`).
- Lot : audit O-Kit clôturé (décision page blanche pour `catalog`/`shop`) et `organization` — Lot 1A (référentiels autonomes : saisons, équipes, associations saison-équipe, fonctions club).
- Tests exécutés : 21/21 tests backend verts sous Java 21 avec PostgreSQL 17 Testcontainers (unitaires, intégration PostgreSQL, sécurité/API MockMvc, `ModularityTests`, `FlywayMigrationTests`, `PlatformApplicationTests`, `HealthEndpointSecurityTests`, `ApiExceptionHandlerTests`, `PaymentGatewayContractTests`).
- Blocages : aucun blocage sur le lot ; un point transverse `pom.xml` à coordonner avec Matteo (absence de `spring-boot-starter-flyway` pour l'auto-configuration Flyway au démarrage applicatif sous Spring Boot 4.1.2).

## Dernier bilan

- Date : 10/12/2026 — suivi Théo.
- Branche / PR / commit : `feat/organization-referentials` ; commit code `32a86aa` (base `c2fa0d9`).
- Réalisé et commité :
  - **Audit O-Kit :** décision d'architecture « page blanche » retenue pour `catalog` et `shop` dans le monolithe modulaire (aucune reprise de code microservices externe).
  - **Lot 1A `organization` :** migration `V20261210094500__create_organization_referential_tables.sql` (`season`, `team`, `season_team`, `club_function` + index uniques partiel/insensibles à la casse et contraintes `CHECK`), façade publique `fr.rctarascon.platform.organization.api.OrganizationQueryApi`, services métier + intégration optionnelle `AuditTrail`, endpoints REST `/api/v1/seasons*`, `/api/v1/teams*`, `/api/v1/season-teams/*`, `/api/v1/club-functions*`, ajouts minimaux `shared/web` (`404`/`400` `application/problem+json`) et `shared/security` (configuration transitoire `@ConditionalOnMissingBean(SecurityFilterChain.class)` avec `ROLE_USER`/`ROLE_SECRETARY`/`ROLE_DIRECTOR`).
- Tests (commandes + résultats) :
  - `docker run --rm --network host -v /var/run/docker.sock:/var/run/docker.sock -v rct-maven-cache:/root/.m2 -v "$PWD/backend:/workspace" -w /workspace maven:3.9.12-eclipse-temurin-21 mvn --batch-mode test` : `Tests run: 21, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`.
  - `git diff --check` : succès sans erreur.
- Contrats API / migrations / événements affectés :
  - Nouvelle migration : `V20261210094500__create_organization_referential_tables.sql`.
  - Nouveau contrat intermodules : `fr.rctarascon.platform.organization.api.OrganizationQueryApi` (`SeasonSummary`, `TeamSummary`, `SeasonTeamSummary`, `ClubFunctionSummary`, `SeasonStatus`).
  - Nouveaux endpoints REST documentés dans `docs/API.md` §5 ; schéma mis à jour dans `docs/MODELE_DONNEES.md` §5 et §12.7.
- Points à coordonner :
  - Ajouter `org.springframework.boot:spring-boot-starter-flyway` dans `backend/pom.xml` (hors périmètre de ce lot) afin que `FlywayAutoConfiguration` s'exécute automatiquement au démarrage de Spring Boot 4.1.2 (actuellement seul `org.flywaydb:flyway-core` est déclaré, sans le module d'auto-configuration Boot 4).
  - Lot 1A-UI (écrans admin Next.js) et Lot 1B (`member_team_assignment`, `team_change_request`, `member_function_assignment`) à enchaîner après livraison des modules `identity` et `members`.
- Prochain lot : revue et fusion de `feat/organization-referentials` vers `dev`, puis préparation de `catalog` ou `organization` Lot 1B selon l'avancement de `identity`/`members`.
