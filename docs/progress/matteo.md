# RCT — Journal Matteo

> Mis à jour le 10/12/2026 à partir des preuves Git et des commandes réellement exécutées.

## État actuel

- Branche active : `feat/authentication-foundation`, issue de `origin/dev` (`c2fa0d9`, intégration squash de la PR #3).
- Dernier SHA de code vérifié : `275fefa` (correctifs outbox/sécurité/React), poussé sur origin ; le commit de suivi suivant ne change que ce checkpoint.
- PR : [#5](https://github.com/matteodenee/RCTarasconWebSite/pull/5) ouverte vers `dev` ; la PR #3 de bootstrap est intégrée.
- Lot : première verticale d'authentification — inscription publique, vérification email et activation d'un compte précréé.
- Réalisé : modèle `member` unique, FK obligatoire unique, inscription atomique avec outbox persistante, aucune association automatique ; jetons hachés consommés sous verrou, liens en fragment effacé, CSRF, limitation inscription, interfaces non indexables. Reprises SMTP bornées à huit, erreurs sans données privées ; tests React StrictMode.
- Vérification du 10/12/2026 : `mvn -q test` dans `maven:3.9.12-eclipse-temurin-21`, socket Docker pour PostgreSQL 17 Testcontainers — 27 tests, zéro échec/erreur/ignoré. Dans `node:24.11.1-bookworm-slim` : `npm test` — 8/8 ; `npm run lint` et `npm run build` — succès. `docker compose --env-file .env.example config --quiet` et `git diff --check` — succès.
- Statut : en revue, branche publiée ; aucune fusion autonome.
- Limites : connexion, sessions, rôles, validation secrétaire et émission administrative des invitations restent à développer. Seule la consommation d'une invitation précréée est opérationnelle/testée ; ne pas annoncer un parcours administratif complet. Tous les accès sensibles restent fermés par défaut. SMTP reste au moins une fois en cas de crash après envoi.
- Contrôle du 14/12/2026 : PR #5 inchangée (`8f61a34`), CI backend/frontend/compose verte, aucun retour de revue. Validation croisée attendue avant intégration.
- Revue PR Théo #4 : corrections du SHA `dcf4b829c5de9996218abaaa9f3c47e0de5893df` examinées depuis `a98d66c` ; retours `4873250621`, `4873250628`, `4873250638` traités. CI backend/frontend/compose verte. Approbation assistée par IA publiée le 14/12, revue `6327223946`. La relance locale complète a été interrompue : aucun succès local complet revendiqué. Aucun changement sur la branche de Théo, aucune fusion.
- Prochaine action : revue humaine/croisée et intégration des PR #4/#5 avant le prochain lot dépendant, sur une branche courte depuis `origin/dev`. Puis connexion par session, `/auth/me`, déconnexion et rôles ; principal identity compatible `AuthenticatedAccount`, accès membre sensible interdit tant que `PENDING`, puis émission sécurisée d'invitations. Ne pas répéter la revue #4 sur le même SHA.

## Dernier bilan

- Date : 10/12/2026 — Codex pour Matteo.
- Branche / PR / commit : `feat/authentication-foundation` ; PR à ouvrir vers `dev` ; commits `3805e2e`, `85fb2cb`, `8ab7d2a` avant documentation finale.
- Réalisé et commité : fiche membre minimale `PENDING`, compte désactivé lié, inscription atomique et anti-doublon, vérification email, activation par invitation, protection CSRF, emails Mailpit, écrans d'inscription/vérification/activation.
- Tests (commandes + résultats) : tests Maven sous Java 21 avec PostgreSQL 17 Testcontainers exécutés par groupes et verts ; `npm test` — 8/8 ; `npm run lint` — succès ; `npm run build` — succès.
- Contrats API / migrations affectés : `POST /api/v1/auth/register`, `/email-verification/confirm`, `/account-activation/confirm`, `GET /csrf` ; migration `V20261210130741__create_members_and_identity_foundation.sql` (horodatage adapté pour éviter une collision avec la PR #4).
- Points à coordonner : la validation effective par secrétaire et l'émission d'invitations depuis l'administration seront réalisées dans les lots suivants. Aucun rattachement familial automatique n'existe.
- Prochain lot : connexion par session, lecture du compte courant et rôles de base, puis validation secrétaire du nouveau membre.
