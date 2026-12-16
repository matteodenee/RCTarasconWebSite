# RCT — Journal Matteo

> Mis à jour le 10/12/2026 à partir des preuves Git et des commandes réellement exécutées.

## État actuel

- Revue #10 poursuivie le 16/12 à 10 h UTC, tête `b8aed91` inchangée : lecture accueil/CSS et tests du client API terminée. Dans le checkout isolé, Node 24.11.1 : `npm ci && npm test && npm run lint && npm run build` terminé avec code 0 (31 tests). Vérification navigateur et lecture finale des tests de pages encore à faire ; demande de correction des coordonnées toujours ouverte, aucune approbation publiée.

- Reprise du 16/12 à 09 h UTC : PR #8 intégrée dans `dev` (`573ed92`). Nouvelle PR Théo #10, tête `b8aed91aab353af0c78ded977d18e237d4cb5203`, CI 3/3 verte. Revue en cours : client API public, pages équipes/actualités/détail, partenaires, layout et sitemap examinés ; accueil partiellement lu (fin à reprendre), CSS/tests et vérification navigateur restent à examiner. Aucun test local exécuté pour #10.
- Retour #10 publié (`6368221449`) : des coordonnées optionnelles volontairement vidées dans la configuration publiée sont remplacées par les anciennes constantes ; distinguer configuration absente et champs absents. Attendre la correction sans refaire les lectures inchangées. Prochaine action prioritaire : terminer la revue #10 et ses tests ciblés. Arbitrage rôles inchangé ci-dessous.

- Checkpoint du 15/12 à 12 h UTC : PR #6 intégrée (`327a4bd`), corrections `7a08531` approuvées par Théo (revue `6348896573`), CI 3/3 verte. PR #7 intégrée (`8cf420d`). Base de reprise : `origin/dev` à `8cf420d` ; branche de suivi `docs/matteo-review-checkpoint`, worktree `project-bootstrap`.
- Revue PR #8 Théo en cours sur `4202406c175c87ef83582febe56166aa7bc27336` : demande de correction `6349754443` publiée pour les segments parents encodés des références média. Reproduction Node : `/media/%2e%2e/api/v1/admin/site/draft` devient `/api/v1/admin/site/draft` après normalisation URL. Aucun contournement des autorisations de la route cible revendiqué.
- Revue #8 achevée sur cette tête : services, contrôleurs, DTO, validation, entités, repositories/enums, migration, audit, tests et contrats examinés. Le défaut média signalé reste à corriger ; aucun autre défaut bloquant confirmé. CI 3/3 verte ; aucun nouveau SHA ni réponse au contrôle de 13 h UTC.
- Vérification locale du 15/12 : checkout de revue détaché sur `4202406`, Java 21/PostgreSQL 17 sous Docker ; `mvn -q -Dtest=WebsiteValidationTests,WebsiteSecurityApiTests,WebsitePostgresIntegrationTests,ModularityTests,FlywayMigrationTests test` terminé avec code 0 : 15 tests, aucun échec/erreur/ignoré. Aucun test frontend requis pour ce lot backend ; aucune conformité RGAA globale revendiquée.
- Correctif #8 du 15/12 à 14 h UTC : diff `4202406..5de2b95` examiné, chemins média encodés/non canoniques refusés. Six tests `WebsiteValidationTests` réussis localement sous Java 21 sur `5de2b95d0b161de6dc3f85a4065ea4e23c2183af` ; CI 3/3 verte, diff check valide. Approbation technique publiée (`6352787900`), validation humaine avant fusion toujours requise.
- Suivi publié dans la PR #9, branche `docs/matteo-review-checkpoint` (commit initial `ae7e1fa`). Prochaine action : préparer indépendamment le prochain lot identity (rôles administratifs/validation secrétaire) depuis `dev`, en lisant les contrats concernés avant conception ; contrôler les nouveaux retours des PR sans relire les diffs inchangés.
- Arbitrage demandé le 15/12 à 15 h UTC : `docs/API.md` marque encore l'attribution des rôles « À confirmer ». Confirmer qui peut attribuer SECRETARY et DIRECTOR, notamment si les directeurs ne peuvent nommer que des secrétaires et si DIRECTOR reste réservé à une procédure technique contrôlée. Aucun droit administratif ajouté en attendant. Ne pas répéter cette demande sans élément nouveau ; les tâches indépendantes restent autorisées.

### Checkpoint précédent — sessions intégrées

- PR #5 intégrée le 14/12 : tête revue `828821f`, CI 3/3 verte, intégration `3fdae0c` dans `origin/dev`.
- Lot courant : connexion/session, compte minimal `/auth/me`, déconnexion ; branche `feat/authentication-sessions` depuis `3fdae0c`, worktree `project-bootstrap`.
- Implémenté : email vérifié requis, rotation session/CSRF, cookies sécurisés, rôle USER uniquement pour ACTIVE/VERIFIED, état relu par requête, désactivation révoquant la session, limitation login et formulaire avec reprise de session. Aucun rôle administratif ni rattachement automatique.
- Vérifications finales du 14/12 : `mvn -q test` sous Docker Java 21/PostgreSQL 17 — 52 tests, aucun échec/erreur/ignoré ; Node 24 : `npm test` — 13 tests, lint et build réussis. Échecs rouges constatés sur connexion, limitation et reprise de session avant code. Compose et diff check valides. Chromium local : labels, clavier et absence de débordement à 375/1280 px contrôlés ; pas de conformité RGAA globale revendiquée.
- Aucune migration ni dépendance ajoutée. Limites : rôle USER dérivé du statut, aucun compte administratif réel opérationnel dans ce lot ; sessions et limitation locales à une instance.
- Publication : code initial `c55779a`, suivi `494b476`, PR [#6](https://github.com/matteodenee/RCTarasconWebSite/pull/6) vers `dev`. CI 3/3 verte sur `494b476`.
- Revue Théo du 15/12 `PRR_kwDOWBxUFc8AAAABelf27w` sur `494b476` : cinq points corrigés dans le commit accompagnant ce checkpoint : erreurs contrastées, inscription secondaire uniquement hors session, styles et état des boutons mutualisés, documentation corrigée, `/auth/me` limité à GET et principal incompatible refusé en 401.
- Vérifications du 15/12 : `mvn -q test` sous Docker Java 21/PostgreSQL 17 — 53 tests, aucun échec/erreur/ignoré ; Node 24 : 13 tests, lint et build réussis. Régressions reproduites avant correction. Compose et diff check valides. Chromium, API simulée : erreurs 401/429 contrastées, action principale unique, inscription masquée en session, déconnexion et état désactivé, aucun débordement à 375/1280 px.
- Statut : correctifs vérifiés, nouvelle revue attendue. Prochaine action : contrôler la CI et les nouveaux retours sur la tête corrigée de la PR #6. Après intégration, attribution administrative des rôles, validation secrétaire et émission d'invitations restent des lots distincts.

### Checkpoint précédent — inscription intégrée

- Branche active : `feat/authentication-foundation`, issue de `origin/dev` (`c2fa0d9`, intégration squash de la PR #3).
- Dernier SHA publié avant correctifs : `85ca717` ; nouveau code vérifié dans ce commit, avec intégration de `origin/dev` (`14307b4`).
- PR : [#5](https://github.com/matteodenee/RCTarasconWebSite/pull/5) ouverte vers `dev` ; la PR #3 de bootstrap est intégrée.
- Lot : première verticale d'authentification — inscription publique, vérification email et activation d'un compte précréé.
- Réalisé : modèle `member` unique, FK obligatoire unique, inscription atomique avec outbox persistante, aucune association automatique ; jetons hachés consommés sous verrou, liens en fragment effacé, CSRF, limitation inscription, interfaces non indexables. Reprises SMTP bornées à huit, erreurs sans données privées ; tests React StrictMode.
- Vérification du 10/12/2026 : `mvn -q test` dans `maven:3.9.12-eclipse-temurin-21`, socket Docker pour PostgreSQL 17 Testcontainers — 27 tests, zéro échec/erreur/ignoré. Dans `node:24.11.1-bookworm-slim` : `npm test` — 8/8 ; `npm run lint` et `npm run build` — succès. `docker compose --env-file .env.example config --quiet` et `git diff --check` — succès.
- Statut : correctifs de revue vérifiés, nouvelle revue attendue ; aucune fusion vers `dev`/`main`.
- Limites : connexion, sessions, rôles, validation secrétaire et émission administrative des invitations restent à développer. Seule la consommation d'une invitation précréée est opérationnelle/testée ; ne pas annoncer un parcours administratif complet. Tous les accès sensibles restent fermés par défaut. SMTP reste au moins une fois en cas de crash après envoi.
- Correctifs du 14/12, revue Théo `PRR_kwDOWBxUFc8AAAABeS-Lwg` : ordre des champs, messages de confirmation distincts, suppression de `shared -> identity`, neutralité du suivi, jetons sans compte refusés en 400, email insensible à la casse, aucun envoi de lien expiré. Flux cookie/jeton CSRF testé sans interférence des helpers Spring. Conflits avec `dev` résolus en préservant les contrats de Théo.
- Vérification complète du 14/12 : `mvn -q test` sous Docker Java 21/PostgreSQL 17 — 46 tests sans échec, erreur ni test ignoré ; Node 24 : `npm test` — 10 tests, `npm run lint` et `npm run build` réussis. Compose et `git diff --check` réussis. Reproductions rouges observées avant corrections. Worker email désactivé seulement dans les tests organization ; couverture outbox conservée.
- Recommandations : en-têtes proxy déjà activés par `server.forward-headers-strategy: framework` ; proxy de confiance impératif. Normalisation sans accents différée au lot membres : migration des clés stockées et analyse des faux rapprochements nécessaires, aucun rattachement automatique.
- Revue PR Théo #4 : corrections du SHA `dcf4b829c5de9996218abaaa9f3c47e0de5893df` examinées depuis `a98d66c` ; retours `4873250621`, `4873250628`, `4873250638` traités. CI backend/frontend/compose verte. Approbation publiée le 14/12, revue `6327223946`. La relance locale complète a été interrompue : aucun succès local complet revendiqué. PR désormais intégrée par son responsable dans `dev` (`14307b4`).
- Prochaine action : contrôler CI et nouveaux retours de la PR #5, puis attendre son intégration humaine avant connexion/session, `/auth/me`, déconnexion et rôles sur une branche depuis `origin/dev`. Principal compatible `AuthenticatedAccount`, accès sensible interdit tant que `PENDING`, puis émission sécurisée d'invitations.

## Dernier bilan

- Date : 10/12/2026 — suivi Matteo.
- Branche / PR / commit : `feat/authentication-foundation` ; PR à ouvrir vers `dev` ; commits `3805e2e`, `85fb2cb`, `8ab7d2a` avant documentation finale.
- Réalisé et commité : fiche membre minimale `PENDING`, compte désactivé lié, inscription atomique et anti-doublon, vérification email, activation par invitation, protection CSRF, emails Mailpit, écrans d'inscription/vérification/activation.
- Tests (commandes + résultats) : tests Maven sous Java 21 avec PostgreSQL 17 Testcontainers exécutés par groupes et verts ; `npm test` — 8/8 ; `npm run lint` — succès ; `npm run build` — succès.
- Contrats API / migrations affectés : `POST /api/v1/auth/register`, `/email-verification/confirm`, `/account-activation/confirm`, `GET /csrf` ; migration `V20261210130741__create_members_and_identity_foundation.sql` (horodatage adapté pour éviter une collision avec la PR #4).
- Points à coordonner : la validation effective par secrétaire et l'émission d'invitations depuis l'administration seront réalisées dans les lots suivants. Aucun rattachement familial automatique n'existe.
- Prochain lot : connexion par session, lecture du compte courant et rôles de base, puis validation secrétaire du nouveau membre.
