# RCT — Journal Matteo

> Mis à jour le 10/12/2026 à partir des preuves Git et des commandes réellement exécutées.

## État actuel

- Branche active : `feat/project-bootstrap`, issue de `origin/dev` (`be69298`).
- Dernier commit de référence : `556d7df` avant le correctif de revue de cette branche.
- PR ouverte : [#3 — bootstrap modular RC Tarascon platform](https://github.com/matteodenee/RCTarasconWebSite/pull/3), vers `dev`.
- Lot : bootstrap technique complet ; authentification non commencée conformément au périmètre.
- Correctifs de revue : réponses d'erreur en `application/problem+json`, proxy Actuator limité à `/actuator/health`, documentation locale retirée du suivi et garde-fous CI renforcés.
- Tests exécutés : backend 10 tests verts sous Java 21 avec PostgreSQL 17 Testcontainers ; frontend 3 tests verts, lint sans erreur et build Next.js vert ; configuration Compose et syntaxe Nginx valides.
- Blocages : le port hôte 8080 était déjà utilisé lors de la vérification ; la stack a été validée sur des ports isolés sans interrompre le service existant.

## Dernier bilan

- Date : 10/12/2026 — suivi Matteo.
- Branche / PR / commit : `feat/project-bootstrap` ; PR #3 vers `dev` ; commits `41f2153` à `93bef99`, puis mise à jour de suivi de la PR.
- Réalisé et commité : configuration locale, backend Spring Boot 4.1.2 modulaire, erreurs HTTP 400/409, contrats paiement/outbox/audit, migration PostgreSQL, accueil Next.js responsive, routes privées `noindex`, Docker Compose, Nginx même origine, sauvegarde et CI.
- Tests (commandes + résultats) : `mvn -B test` sous Java 21 — 10/10 ; `npm test` — 3/3 ; `npm run lint` — succès ; `npm run build` — succès ; `docker compose config --quiet` — succès ; stack — services sains, `/` et `/actuator/health` à 200, route API anonyme à 401.
- Contrats API / migrations / événements affectés : `ApiProblem`, `BusinessConflictException`, `PaymentGateway`, `OutboxPublisher`, `AuditTrail` ; migration `V20261208143000__create_outbox_and_audit_tables.sql`.
- Points à coordonner : confirmer le domaine public avant production ; logo, photos et contenus officiels restent à fournir par le club. Aucune intégration externe réelle n'est activée.
- Prochain lot : faire relire et fusionner la PR de bootstrap vers `dev`, puis créer une branche courte depuis `origin/dev` pour l'authentification.
