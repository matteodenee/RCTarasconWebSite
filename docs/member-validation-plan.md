# Validation des nouveaux membres — plan du lot

> Plan approuvé le 27/12/2026. Exécution dans la session principale, sans sous-agent.

## Conception confirmée le 25/12/2026

Objectif : permettre aux secrétaires et directeurs de traiter les nouveaux membres issus de l'inscription publique, avec liste paginée, consultation minimale, validation ou refus explicite, audit et notification. Les invitations constituent le lot suivant.

Approches : livrer validation et invitations ensemble élargirait le parcours et les états à vérifier ; le découpage confirmé livre d'abord la validation. Le modèle `members` existant reste unique. Aucun rapprochement, rattachement familial, import, retrait de validation existante ou attribution de rôle administratif dans ce lot.

Choix techniques proposés : seuls les membres ACTIVE/PENDING issus de SELF_SIGNUP sont décidables. Décision VERIFIED ou REJECTED ; répétition identique sans nouvel événement, décision contradictoire après traitement : 409. Pas de suppression du compte. La vérification administrative ne vérifie pas l'email et ne réactive pas un compte désactivé. Les droits restent réévalués par le mécanisme de session existant.

**Goal :** livrer le parcours de décision de bout en bout sans accès indu aux dossiers.

**Architecture :** `members` possède la sélection minimale et la transition du membre ; `identity` expose un contrat minimal de contrôle du personnel autorisé et de destination des notifications, sans exposer ses entités. Décision, audit et outbox partagent la transaction. Verrouillage et relecture de l'autorisation préviennent les décisions concurrentes et les droits révoqués.

**Tech Stack :** Java 21, Spring Boot 4.1.x (version fixée conservée), Maven, PostgreSQL 17, Node 24, Next.js/React, Vitest. Aucune dépendance nouvelle.

**Spec :** conception confirmée ci-dessus ; docs/API.md §3–4, docs/MODELE_DONNEES.md `member`/`user_account`, règles locales membres et sécurité.

## Contraintes

- Branche `feat/member-validation` depuis `origin/dev-next` à `6d7a0a7` ; PR vers `dev-next`, aucune fusion autonome.
- Accès SECRETARY/DIRECTOR revalidé côté serveur ; CSRF sur mutation, réponses privées sans cache.
- Pas de données réelles ni d'envoi réel ; notifications testées par adaptateur de test.
- Pagination bornée, DTO explicites ; aucun export ni chargement de toutes les fiches.
- 400 saisie invalide, 403 accès interdit, 404 membre absent, 409 conflit ; aucun 422.

## Points de vigilance et preuves attendues

1. Deux décisions opposées simultanées : une seule transition et un seul événement.
2. Personnel désactivé ou rôle révoqué : refus même avec une ancienne session.
3. Email non vérifié ou compte désactivé : la validation membre seule ne débloque pas la connexion.
4. Répétition après perte de réponse : ni double audit ni double notification.
5. Échec réseau et changement de sélection UI : aucune confirmation appliquée à la mauvaise personne, focus et message accessibles.

## Tâche 1 — Lecture et décision serveur

Fichiers : `backend/src/main/java/fr/rctarascon/platform/members/MemberValidationService.java`, `MemberValidationController.java`, `MemberRepository.java`, `MemberEntity.java` ; contrat `identity/api/StaffAuthorization.java` et implémentation ; tests `backend/src/test/java/fr/rctarascon/platform/members/MemberValidationIntegrationTests.java`.

Interfaces proposées : `GET /members/validation-requests?page=0&size=20` (size 1–50, ordre stable createdAt/id), `GET /members/validation-requests/{memberId}`, `POST /members/{memberId}/validation` avec `{decision: VERIFIED|REJECTED}`. Vue minimale : memberId, prénom, nom, date de naissance, email de contact, validationStatus, createdAt. Pas de dossier licence/famille. Les routes additives seront documentées avant publication.

- [ ] Écrire les tests MockMvc/PostgreSQL pour anonyme, USER, SECRETARY, DIRECTOR, paramètres invalides, cible absente et hors périmètre, CSRF, données minimales et absence de cache.
- [ ] Exécuter `mvn -Dtest=MemberValidationIntegrationTests test` ; constater les échecs des routes non implémentées.
- [ ] Implémenter `listPending(page,size)`, `inspect(memberId)` et `decide(actorId,memberId,decision)` ; contrôler les droits dans la transaction avant mutation, verrouiller le membre, préserver tous les autres champs.
- [ ] Tester concurrence, idempotence, droits révoqués et maintien de l'exigence email vérifié. Réutiliser le verrou administratif existant via le contrat identity pour ordonner les mutations de droits, sans importer d'entités identity dans members.
- [ ] Exécuter les tests ciblés, puis `ModularityTests` ; commit de l'incrément vérifié.

## Tâche 2 — Audit et notification transactionnels

Fichiers : service précédent, contrat minimal identity de notification, handler outbox existant ou handler dédié dans identity ; tests précédents et tests de livraison.

Interface : événement `members.validation.decided`, agrégat `member`, identifiant cible et décision ; aucun mot de passe, jeton ou dossier personnel dans la charge utile. Audit acteur/ressource/ancien et nouvel état. Résolution du destinataire depuis le compte lié, pas depuis une adresse fournie par le client.

- [ ] Ajouter tests rouges : audit et outbox uniques ; rollback de la décision si persistance d'un des deux échoue ; répétition sans doublon ; message de validation/refus sans révélation de données d'autres membres.
- [ ] Réutiliser `AuditTrail`, `OutboxPublisher` et la livraison existante. Ne pas modifier enabled/email_verified_at ou créer une relation.
- [ ] Exécuter la suite backend complète avec PostgreSQL 17 ; commit de l'incrément vérifié.

## Tâche 3 — Parcours accessible du secrétariat

Fichiers : `frontend/src/app/admin/membres/page.tsx`, `validation-panel.tsx`, `validation-panel.test.tsx`, lien depuis le panneau de connexion/compte, tests metadata ; styles existants seulement si nécessaires.

Parcours : accès réservé au personnel, liste paginée → consultation d'une demande → confirmation explicite « Valider » ou « Refuser » avec rappel de la personne → résultat et actualisation de la page. Pas de sondage périodique ni de décision en masse.

- [ ] Tests rouges : refus utilisateur ordinaire, liste vide, pagination, sélection, confirmation/annulation, CSRF, 403/409/erreur réseau, prévention double clic et maintien du bon identifiant cible.
- [ ] Implémenter le panneau avec fetch no-store, annulation des lectures obsolètes, labels, erreurs annoncées et gestion du focus. Page privée noindex.
- [ ] Exécuter `npm test`, `npm run lint`, `npm run build` sous Node 24.
- [ ] Recette avec comptes fictifs : secrétaire valide/refuse, utilisateur constate son état, révocation d'accès, clavier, focus, reflow 375/1280 px. Aucun envoi réel.
- [ ] Mettre à jour API, checkpoint Matteo et preuves ; vérifications backend/frontend/diff, commit et push puis PR vers dev-next. Ne pas déclarer terminé si un contrôle nécessaire manque.

## État

Implémentation réalisée le 27/12/2026. Les cases ci-dessus conservent le plan initial ; preuves et limites ci-dessous.

- Serveur : routes minimales, contrôle Sec/Dir, verrous, idempotence, audit et outbox atomiques. Tests de concurrence, révocation/désactivation, pagination, cible absente/hors périmètre, CSRF, rollback audit/outbox et notification au compte lié. Modèle existant réutilisé sans migration.
- UI : confirmation nominative, focus, pagination sans polling, erreurs et garde double clic. Recette Chromium avec backend/PostgreSQL réels : validation/refus, état utilisateur relu, révocation, clavier, focus, reflow 375/1280 ; captures inspectées. Comptes fictifs, SMTP désactivé.
- Décision technique : port shared.security.StaffAuthorization implémenté par identity plutôt que identity.api, pour éviter un cycle identity → members → identity ; vérifié par ModularityTests. Les contextes sans infrastructure mockent ce port ; les tests PostgreSQL exercent son implémentation réelle.
- Relecture par l'auteur sans autre agent, conformément à la consigne de session ; revue croisée humaine et CI restent nécessaires. Points mineurs différés : statut technique PENDING affiché et avertissement ESLint sur le compteur de requêtes dans le nettoyage d'effet (aucune règle désactivée).
- Résultats finaux et publication : checkpoint de docs/progress/matteo.md. Invitations administratives hors de ce lot.
