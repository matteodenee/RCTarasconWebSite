# RCT — Journal Matteo

> Mis à jour le 10/12/2026 à partir des preuves Git et des commandes réellement exécutées.

## État actuel

- Branche active : `feat/authentication-foundation`, issue de `origin/dev` (`c2fa0d9`, intégration squash de la PR #3).
- Derniers commits : `3805e2e` (modèle transactionnel inscription/membre), `85fb2cb` (API sécurisée et invitation), `8ab7d2a` (parcours frontend).
- PR : à ouvrir vers `dev` après la revue finale de la branche ; la PR #3 de bootstrap est intégrée.
- Lot : première verticale d'authentification — inscription publique, vérification email et activation d'un compte précréé.
- Réalisé : modèle `member` unique dans le module `members`, compte obligatoire lié par FK unique, création atomique sans auto-rattachement, détection prudente de correspondances, jetons hachés à usage unique, CSRF, SMTP local Mailpit et interfaces responsive non indexables.
- Tests exécutés : backend Java 21/PostgreSQL 17 par groupes — inscription transactionnelle, API/CSRF/invitation, migrations, erreurs, contexte, sécurité et modularité verts ; frontend Node 24 — 8/8 tests, lint et build Next.js verts.
- Blocages : aucun blocage fonctionnel. La connexion, les sessions, les rôles et la validation secrétaire restent volontairement hors de cette verticale.

## Dernier bilan

- Date : 10/12/2026 — Codex pour Matteo.
- Branche / PR / commit : `feat/authentication-foundation` ; PR à ouvrir vers `dev` ; commits `3805e2e`, `85fb2cb`, `8ab7d2a` avant documentation finale.
- Réalisé et commité : fiche membre minimale `PENDING`, compte désactivé lié, inscription atomique et anti-doublon, vérification email, activation par invitation, protection CSRF, emails Mailpit, écrans d'inscription/vérification/activation.
- Tests (commandes + résultats) : tests Maven sous Java 21 avec PostgreSQL 17 Testcontainers exécutés par groupes et verts ; `npm test` — 8/8 ; `npm run lint` — succès ; `npm run build` — succès.
- Contrats API / migrations affectés : `POST /api/v1/auth/register`, `/email-verification/confirm`, `/account-activation/confirm`, `GET /csrf` ; migration `V20261210094500__create_members_and_identity_foundation.sql`.
- Points à coordonner : la validation effective par secrétaire et l'émission d'invitations depuis l'administration seront réalisées dans les lots suivants. Aucun rattachement familial automatique n'existe.
- Prochain lot : connexion par session, lecture du compte courant et rôles de base, puis validation secrétaire du nouveau membre.
