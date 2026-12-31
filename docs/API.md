# RC Tarascon — Contrat d'API REST (proposition V0.1)

> **Destinataires :** équipe de développement  
> **Statut :** proposition technique à valider entre les deux développeurs ; les règles métier marquées **validées** viennent des décisions de cadrage.  
> **Références :** [`ARCHITECTURE.md`](./ARCHITECTURE.md), [`MODELE_DONNEES.md`](./MODELE_DONNEES.md), [`ROADMAP.md`](./ROADMAP.md).  
> **But :** éviter la création de routes, DTO et statuts incompatibles entre modules. Ce document **n'est pas un export OpenAPI généré**, ni la garantie que ces routes sont déjà développées.

## 1. Principes et conventions transverses

| Sujet | Convention proposée |
|---|---|
| URL de base | `/api/v1` ; noms de ressources pluriels et en `kebab-case` |
| Transport | HTTPS en production ; JSON UTF-8 ; dates `YYYY-MM-DD`, instants ISO 8601 UTC |
| Identifiants | UUID transmis comme chaînes ; les identifiants internes ne donnent aucun droit d'accès |
| Montants | Entiers **en centimes**, `currency: "EUR"` ; pas de `float` pour l'argent |
| Authentification | Session Spring Security avec cookie `HttpOnly`, `Secure`, `SameSite` adapté ; CSRF sur mutations |
| Autorisation | Contrôle obligatoire **côté serveur**, y compris sur chaque membre/enfant/commande |
| Pagination | `page` (0 par défaut), `size` (20 par défaut, maximum configurable, recommandé 100), `sort` allowlist ; réponse structurée |
| Filtres | Query params explicites documentés par endpoint ; le frontend conserve les filtres à la navigation |
| Validation | 400 pour JSON/paramètres/champs incorrects ; 409 pour conflit métier ou état incompatible ; pas de 422 en V1 ; jamais de traces internes |
| Non-divulgation | 404 possible au lieu de 403 si la ressource ne doit pas être révélée |
| Contrats | DTO dédiés, **jamais** d'entités JPA renvoyées directement ; OpenAPI versionné à terme |
| Idempotence | `Idempotency-Key` requise pour paiements, commandes et envois fournisseur ; déduplication persistante côté serveur |
| Compatibilité | Toute rupture de contrat ou modification de valeurs de statut doit être revue avec l'autre étudiant |

**Terminologie :** `member` désigne tout profil connu du club (y compris un parent non sportif) ; `user-account` désigne un compte de connexion. `USER`, `SECRETARY`, `DIRECTOR` sont des **rôles d'accès** ; « entraîneur », « joueur », « bénévole » sont des **fonctions métier**. Les deux ne se confondent pas.

### 1.1 Enveloppe des collections

```json
{
  "items": [
    { "id": "ae4bc2f0-cbc8-4efb-8171-288b69f2e3be", "displayName": "Exemple fictif" }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1
}
```

Une liste d'agrégats (par exemple les besoins de dotation) peut avoir une réponse dédiée, documentée dans son contrat.

### 1.2 Format d'erreur commun

Utiliser `application/problem+json` (RFC 9457, à implémenter de manière cohérente) :

```json
{
  "type": "https://rct.example/errors/validation",
  "title": "Données invalides",
  "status": 400,
  "detail": "Vérifiez les champs signalés.",
  "instance": "/api/v1/members",
  "code": "VALIDATION_ERROR",
  "fieldErrors": [
    { "field": "birthDate", "message": "La date est invalide." }
  ],
  "traceId": "example-trace-id"
}
```

L'URL `.example` est illustrative. `traceId` sert à retrouver un incident sans exposer de secrets ni de données personnelles. Ne jamais renvoyer de stack trace en production.

**Codes attendus :** `200` lecture / mise à jour ; `201` création avec `Location` ; `202` traitement asynchrone accepté ; `204` suppression logique / action sans corps ; `400` entrée mal formée ; `401` non connecté ; `403` droits insuffisants ; `404` inexistant ou inaccessible ; `409` conflit (doublon, état incompatible, version concurrente) ; `429` limitation des tentatives. Convention figée : `400` pour saisie/payload invalide ; `409` pour conflit avec l’état courant ; pas de `422` en V1.

### 1.3 Règles des mutations

- Les **actions métier** explicites (`/approve`, `/confirm`, `/publish`, `/mark-collected`) sont préférées à des modifications arbitraires de statut par `PATCH`.
- Ajouter un champ `version` (verrou optimiste JPA) sur les agrégats sensibles (`season`, campagne, commande, tarifs) et traiter les conflits `409`.
- Tout envoi de mail, notification ou appel fournisseur est déclenché **après validation transactionnelle**, via outbox ou mécanisme persistant équivalent.
- Les événements de paiement sont confirmés par le **serveur du prestataire**, jamais par le seul retour navigateur.
- Une action de masse possède un aperçu / décompte et une confirmation explicite ; elle produit un résultat par élément en cas d'échec partiel.

## 2. Sécurité et lecture des rôles

| Abréviation | Sens |
|---|---|
| `Public` | Accessible sans connexion (lecture uniquement sauf connexion/inscription) |
| `Self` | Utilisateur connecté, limité à ses données propres |
| `Family` | Compte associé à un enfant via relation **vérifiée** |
| `Sec` | Secrétaire, pour les fonctions administratives explicitement autorisées |
| `Dir` | Directeur |
| `Delegate` | Délégation boutique/fournisseurs explicitement accordée |

L'identifiant de membre transmis dans une URL **ne suffit jamais** à autoriser l'accès ; le serveur contrôle `Self`, `Family` ou le rôle administratif autorisé. Les exports et documents PDF appliquent les mêmes vérifications.

## 3. Identité, connexion et comptes — propriétaire : `identity`

| Méthode | Route | Accès | Rôle / réponse clé |
|---|---|---|---|
| `POST` | `/auth/register` | Public | Crée atomiquement un compte limité et sa fiche membre minimale `PENDING` ; réponse uniforme `202 ACCEPTED`, email à confirmer, aucun rattachement automatique ni rôle administratif |
| `POST` | `/auth/login` | Public + CSRF | Email/mot de passe JSON ; email vérifié et compte activé requis ; `204` avec session, sinon `401` uniforme |
| `POST` | `/auth/logout` | Connecté | Invalide la session |
| `GET` | `/auth/me` | Connecté | Compte, `memberId`, rôles, accès autorisés ; **pas** de dossier complet |
| `POST` | `/auth/email-verification/request` | Public ou connecté | Déclenche email sans divulguer si l'adresse existe |
| `POST` | `/auth/email-verification/confirm` | Public | Consomme jeton à usage unique |
| `POST` | `/auth/account-activation/confirm` | Public | Active par jeton à usage unique un compte précréé par le club et définit son mot de passe |
| `POST` | `/auth/password-reset/request` | Public | Réponse uniforme même si adresse inconnue |
| `POST` | `/auth/password-reset/confirm` | Public | Réinitialise via jeton temporaire à usage unique |
| `POST` | `/auth/invitations/accept` | Public ou connecté | Accepte invitation sécurisée et rattache le **bon** profil après vérification |
| `POST` | `/admin/accounts/{accountId}/disable` | Dir | Désactive compte avec journal d'audit |
| `POST` | `/admin/accounts/{accountId}/send-recovery` | Sec/Dir selon politique | Envoie lien ; ne permet jamais de lire un mot de passe |
| `PUT` | `/admin/accounts/{accountId}/roles` | Dir | Attribue ou retire `SECRETARY` et `DIRECTOR`, avec les protections de succession ci-dessous (décision révisée et validée le 16/12/2026) |

**Succession des directeurs — règle validée :** comptes personnels, jamais partagés ni transmis. Un directeur peut nommer un autre directeur parmi les comptes dont l'email est vérifié et la fiche membre validée, après confirmation avec son propre mot de passe. Les attributions et retraits sont journalisés et les personnes concernées sont informées. Impossible de retirer le rôle ou de désactiver le dernier directeur actif ; cette garantie doit également résister aux opérations concurrentes. Au départ d'un directeur, retirer son rôle sans transmettre son compte ; ses droits sont réévalués dès la requête suivante. Une procédure technique contrôlée reste prévue pour le premier directeur et le secours lorsqu'aucun directeur ne peut se connecter. Cette règle remplace la restriction antérieure de l'attribution de `DIRECTOR` à la seule procédure technique ; elle ne décrit pas une fonctionnalité déjà implémentée.

**Cas particulier :** l'utilisateur peut demander la récupération d'un identifiant oublié via un parcours encadré par le club. Ne jamais permettre une découverte publique des comptes à partir du nom + date de naissance. Pas de mot de passe par défaut, aucun secret dans Git.

Connexion implémentée : `GET /auth/me` renvoie uniquement `accountId`, `memberId`,
`email`, `validationStatus`, `roles`. Un membre `ACTIVE` et `VERIFIED` reçoit le rôle
de base `USER` ; les autres comptes activés restent sans rôle sensible. L'état est
relu avant chaque requête authentifiée ; un compte désactivé perd sa session.
Les rôles administratifs persistants sont relus à chaque requête ; leur mutation
est réservée aux directeurs via la route dédiée ci-dessous. La validation secrétaire
est décrite au §4. Aucun rôle n'est accepté depuis le formulaire de connexion ou d'inscription.
`POST /auth/logout` avec CSRF invalide la session et retourne `204`.
La session serveur expire après 30 minutes d'inactivité ; cookie HttpOnly,
SameSite=Lax et Secure sous le profil `prod`. Aucun token de session en localStorage.
Le CSRF est renouvelé à la connexion ; récupérer `/auth/csrf` avant chaque mutation.
Connexion et inscription sont limitées chacune à cinq requêtes/minute/IP par instance,
configurables avec le paramètre existant `app.auth.registration-requests-per-minute`.
Cette limite locale exige un proxy de confiance et n'est pas une protection distribuée.

Le contrat actuellement implémenté pour `POST /auth/register` exige `firstName`, `lastName`,
`birthDate`, `email` et un `password` de 12 à 128 caractères. Un email de compte déjà présent ou
une fiche membre potentiellement correspondante produisent la même réponse publique que la création
acceptée. Dans le second cas, aucun compte ni nouvelle fiche n'est créé et aucun rattachement n'est
effectué ; le secrétariat doit vérifier la situation. La confirmation d'email active le compte, mais
la fiche `PENDING` reste à valider avant tout accès adhérent sensible.

L'inscription écrit l'événement `identity.email-verification.requested` dans l'outbox au sein
de la même transaction. Son payload contient seulement `tokenId` : le jeton brut n'est jamais
persisté. Le worker reconstruit le lien signé avec `AUTH_TOKEN_SECRET` (secret requis en production,
à conserver stable pendant la validité des liens), puis envoie l'email après commit. Les liens
portent le jeton dans le fragment `#token=`, effacé par le navigateur avant confirmation ; la
politique de référent est `no-referrer`. La consommation est verrouillée en base et à usage unique.
Les erreurs d'envoi ne conservent que leur classe, jamais le contenu SMTP. Les tentatives sont
espacées exponentiellement, limitées à huit ; un échec final reste visible dans l'outbox.
SMTP ne garantit pas l'exactement-une-fois après une interruption survenue entre l'envoi et son
acquittement en base : un renvoi éventuel contient le même lien à usage unique.

Gestion des accès administratifs (interface `/admin/comptes`, accessible depuis « Mon compte » aux directeurs) :
- `GET /admin/accounts/{accountId}` : lecture réservée au directeur d'un identifiant exact, sans annuaire ni recherche par identité. Réponse `200` limitée à `accountId`, `email`, `enabled`, `eligible` et `roles` administratifs ; `Cache-Control: no-store`. Les droits de l'auteur sont relus côté serveur ; `401` sans session, `403` sans rôle directeur, `404` si cible absente. Aucun dossier membre, mot de passe ni donnée familiale exposé. L'éligibilité affichée est indicative : chaque mutation la contrôle à nouveau dans sa transaction.
- `PUT /admin/accounts/{accountId}/roles` : `{ "roles": ["SECRETARY", "DIRECTOR"], "password": "mot de passe du directeur auteur" }` ; remplace uniquement les rôles administratifs, une liste vide les retire. USER reste dérivé, jamais attribuable par cette route.
- `POST /admin/accounts/{accountId}/disable` : `{ "password": "mot de passe du directeur auteur" }`.
- Réponse `204`, CSRF obligatoire ; auteur non directeur ou confirmation incorrecte : `403` ; cible introuvable : `404` ; cible inéligible ou dernier directeur actif : `409` ; saisie invalide : `400`.
- Les mutations sont sérialisées sous verrou transactionnel commun avant relecture des droits. Un changement effectif inscrit son audit et ses notifications outbox dans la même transaction. Une répétition sans changement n’ajoute ni audit ni notification. Auteur et cible sont informés (un seul événement destinataire si identiques), y compris la cible désactivée. Les mots de passe ne figurent pas dans ces événements.
- L'envoi SMTP reste asynchrone et au moins une fois en cas de panne après envoi, selon les limites de reprise ci-dessus ; sa défaillance n'annule pas les droits déjà enregistrés.
- Les confirmations administratives partagent une limite par adresse IP et par minute, indépendante de la cible et de l'action (même seuil configuré que les tentatives de connexion, 5 par défaut). Réponse `429` et `Retry-After` au-delà ; compteur local à l'instance, proxy de confiance nécessaire.
- Le formulaire présente le compte et les rôles avant confirmation ; le mot de passe n'est conservé ni en état React ni dans le stockage navigateur et son champ est vidé dès l'envoi. Après mutation, les droits de session sont relus. L'identifiant exact du compte est disponible sur l'écran de connexion authentifié ; aucun annuaire de licenciés n'est ajouté.
- Premier directeur/secours : procédure opérateur explicite dans `backend/ops/README.md` et `director-access.psql`, jamais une migration ni un hook de démarrage. Compte déjà activé, email vérifié, membre ACTIVE/VERIFIED, ticket d'autorisation et confirmation obligatoires ; verrou commun, attribution/audit/outbox atomiques. Aucun compte réel préconfiguré, aucun mot de passe modifié. Le mode secours nécessite une vérification humaine de l'indisponibilité des directeurs.

L'émission administrative des invitations reste à développer.

## 4. Membres, familles, invitations et imports — propriétaire : `members`

### Validation des inscriptions publiques — implémentée

Interface privée `/admin/membres`, accessible depuis Mon compte aux secrétaires/directeurs.
Les routes ci-dessous sont préfixées par `/api/v1` et recontrôlent les droits côté serveur.

| Méthode | Route | Réponse |
|---|---|---|
| `GET` | `/members/validation-requests?page=0&size=20` | `200`, `{items, page, size, hasNext}` ; page ≥ 0, size 1–50, ordre `created_at,id` |
| `GET` | `/members/validation-requests/{memberId}` | `200`, demande minimale |
| `POST` | `/members/{memberId}/validation` | `{ "decision": "VERIFIED" }` ou `REJECTED` ; `204`, CSRF obligatoire |

- Liste limitée aux membres `ACTIVE/PENDING/SELF_SIGNUP`. Consultation et décision limitées à `ACTIVE/SELF_SIGNUP` ; une demande déjà traitée peut être relue.
- DTO : `memberId`, `firstName`, `lastName`, `birthDate`, `email` de contact, `validationStatus`, `createdAt`. Aucun dossier licence, relation familiale ou secret. Réponses privées `Cache-Control: no-store`.
- `401` sans session valide, `403` sans droit Sec/Dir, `400` pagination/décision invalide, `404` cible absente ou hors périmètre, `409` décision opposée après traitement. Une répétition identique est sans effet supplémentaire.
- Les mutations prennent le verrou administratif commun avant relecture des droits, puis verrouillent la fiche. Seul `validation_status` (et `updated_at`) change. Aucun rattachement, rôle administratif, activation de compte ou vérification d'email implicite.
- Audit et événement `members.validation.decided` sont atomiques avec la décision ; charge outbox limitée à `memberId` et `decision`, destinataire résolu depuis le compte lié, pas l'email de contact. Livraison SMTP asynchrone selon les limites de reprise du §3, sans garantie exactement-une-fois de l'envoi.
- Port interne `shared.security.StaffAuthorization`, implémenté par `identity` et consommé dans une transaction par `members` : évite un cycle entre les modules. Le modèle `member` existant reste unique, sans migration additionnelle.
- UI : sélection individuelle, confirmation nominative, annulation, prévention du double clic, erreurs annoncées et rechargement après réponse incertaine ; pagination sans polling, page non indexable. Les droits restent réévalués à chaque requête.

### Contrats des autres parcours membres

| Méthode | Route | Accès | Effet attendu |
|---|---|---|---|
| `GET` | `/members` | Sec/Dir | Recherche paginée (`query`, `status`, `teamId`, `seasonId`) |
| `POST` | `/members` | Sec/Dir | Crée un profil **sans** compte si nécessaire |
| `GET` | `/members/{memberId}` | Self/Family/Sec/Dir | DTO filtré selon permissions |
| `PATCH` | `/members/{memberId}` | Self/Family/Sec/Dir | Mise à jour des champs permis ; modifications critiques tracées |
| `POST` | `/members/{memberId}/reactivate` | Sec/Dir | Réactive un ancien profil, après contrôle |
| `GET` | `/me/dependents` | Connecté | Enfants/personnes liées dont le rattachement est vérifié |
| `POST` | `/member-relationships` | Connecté/Sec/Dir | Demande de rattachement, jamais activée sur simple date de naissance |
| `POST` | `/member-relationships/{id}/approve` | Sec/Dir ou responsable autorisé | Validation vérifiée ; contrôle d'identité hors simple correspondance |
| `POST` | `/member-relationships/{id}/revoke` | Sec/Dir | Retrait contrôlé ; jamais retrait libre d'un autre responsable |
| `POST` | `/members/{memberId}/send-invitation` | Sec/Dir | Utilise email déjà renseigné, notamment lors de l'import |
| `POST` | `/members/imports/preview` | Sec/Dir | Analyse fichier CSV/XLSX et prévisualise erreurs/doublons **sans modifier la base** |
| `POST` | `/members/imports/{importId}/confirm` | Sec/Dir | Valide import avec décisions explicites de rapprochement |
| `GET` | `/members/{memberId}/audit` | Sec/Dir | Historique administratif filtré et limité |

**Décision ergonomique validée :** pas de tableau de bord séparé « suivi des invitations ». La fiche membre peut afficher discrètement `accountLinked: true/false` et proposer « Renvoyer l'invitation ».

**Import :** pas de fusion automatique sur nom, prénom et date de naissance. Le retour de prévisualisation inclut `create`, `updateCandidate`, `duplicateCandidate`, `invalid`, et un identifiant temporaire de lot. Les imports de données réelles ne doivent jamais être committés dans Git. **À confirmer :** format exact des colonnes et procédure de confirmation du responsable légal d'un mineur.

## 5. Organisation : saisons, équipes, fonctions — propriétaire : `organization`

| Méthode | Route | Accès | Effet attendu |
|---|---|---|---|
| `GET` | `/seasons` | `ROLE_USER` (champs minimaux) / `ROLE_SECRETARY` / `ROLE_DIRECTOR` | Liste des saisons triée par `startDate DESC` (`createdAt`/`updatedAt` réservés à `ROLE_SECRETARY`/`ROLE_DIRECTOR`) |
| `GET` | `/seasons/current` | Public | Saison **active configurée** (`id`, `name`, `startDate`, `endDate`, `status`), ou `404` si aucune saison active |
| `POST` | `/seasons` | `ROLE_DIRECTOR` | Crée une saison en `PREPARATION` ; reprise optionnelle des `season_team` actives via `copyTeamsFromSeasonId` et `birthYearOffset` (`-10..10`, défaut `0`) |
| `PATCH` | `/seasons/{seasonId}` | `ROLE_DIRECTOR` | Met à jour `name`, `startDate`, `endDate` et/ou `status` entre `PREPARATION` et `INTERSEASON` (`409` si archivée, doublon de nom ou passage direct `ACTIVE`/`ARCHIVED`) |
| `POST` | `/seasons/{seasonId}/activate` | `ROLE_DIRECTOR` | Activation atomique : corps optionnel `{ confirmReplaceActive?: boolean }` ; si une saison active existe déjà, `409` sans `confirmReplaceActive: true`, sinon archivage + activation journalisés via `AuditTrail` |
| `POST` | `/seasons/{seasonId}/archive` | `ROLE_DIRECTOR` | Archivage sans destruction des historiques, journalisé via `AuditTrail` (`409` si déjà archivée) |
| `GET` | `/teams` | Public (actives) / `ROLE_SECRETARY` / `ROLE_DIRECTOR` (`includeInactive=true`) | Liste des équipes permanentes triée par nom (`TeamResponse`) |
| `POST` | `/teams` | `ROLE_DIRECTOR` | Crée une équipe permanente (`active = true`, `409` si nom en doublon insensible à la casse) |
| `PATCH` | `/teams/{teamId}` | `ROLE_DIRECTOR` | Modifie `name`, `description`, `active` (`404` introuvable, `409` doublon de nom) |
| `GET` | `/seasons/{seasonId}/teams` | Public (actives) / `ROLE_SECRETARY` / `ROLE_DIRECTOR` (`includeInactive=true`) | Liste des associations `season_team` de la saison (filtre optionnel `birthYear`, `404` si saison inconnue) |
| `POST` | `/seasons/{seasonId}/teams` | `ROLE_DIRECTOR` | Associe une équipe permanente active à une saison avec `birthYearMin`/`birthYearMax` optionnels (`400`, `404`, `409`) |
| `PATCH` | `/season-teams/{id}` | `ROLE_DIRECTOR` | Modifie `birthYearMin`, `birthYearMax`, `active` pour cette saison seulement (`400`, `404`, `409` si saison archivée) |
| `GET` | `/members/{memberId}/team-assignments` | Self/Family/Sec/Dir | Historique d'affectation autorisé (Lot 1B) |
| `POST` | `/members/{memberId}/team-change-requests` | Self/Family | Demande une autre équipe (Lot 1B) |
| `POST` | `/team-change-requests/{id}/decide` | Sec/Dir | Accepte ou refuse, notifie et historise (Lot 1B) |
| `PUT` | `/members/{memberId}/team-assignment` | Sec/Dir | Affecte directement, avec raison et historique (Lot 1B) |
| `GET` | `/club-functions` | `ROLE_USER` / `ROLE_SECRETARY` / `ROLE_DIRECTOR` | Liste des fonctions disponibles triée par nom (`includeInactive=true` réservé à `ROLE_DIRECTOR`) |
| `POST` | `/club-functions` | `ROLE_DIRECTOR` | Crée fonction métier librement (`active = true`, `409` si doublon insensible à la casse) |
| `PATCH` | `/club-functions/{id}` | `ROLE_DIRECTOR` | Modifie/désactive fonction (`404` introuvable, `409` doublon) |
| `POST` | `/members/{memberId}/functions` | `ROLE_DIRECTOR` | Attribue fonction + saison + équipe optionnelle (Lot 1B) |
| `PATCH` | `/member-function-assignments/{id}` | `ROLE_DIRECTOR` | Met fin / modifie affectation fonctionnelle (Lot 1B) |

**Validé (Lot 1A) :**
- Rôles Spring Security stricts : `ROLE_USER`, `ROLE_SECRETARY`, `ROLE_DIRECTOR` (401 anonyme, 403 rôle insuffisant).
- Toutes les erreurs du module utilisent `application/problem+json` : `400` pour validation/dates/bornes invalides, `404` pour ressource absente ou aucune saison active, `409` pour conflit métier/unicité/état incompatible (jamais `422`).
- Seuls les directeurs (`ROLE_DIRECTOR`) créent et administrent les saisons, équipes, associations saison-équipe et fonctions club (ainsi que les attributions/retraits de fonctions en Lot 1B). Les secrétaires (`ROLE_SECRETARY`) pourront changer l'équipe d'un joueur (Lot 1B), mais pas lui attribuer une fonction.
- La saison est **préremplie** à partir de la saison active configurée, et non obligatoirement déduite de l'année civile. En cas de plusieurs équipes d'âge compatible, présentation du choix et validation selon le parcours.

## 6. Intersaison, inscriptions et licence FFR — propriétaire : `registrations`

| Méthode | Route | Accès | Effet attendu |
|---|---|---|---|
| `POST` | `/renewal-campaigns` | Dir | Crée campagne pour saison suivante |
| `POST` | `/renewal-campaigns/{id}/open` | Dir | Déclenche notifications ciblées |
| `PATCH` | `/renewal-campaigns/{id}` | Dir | Dates limites, prolongation |
| `GET` | `/renewal-campaigns/{id}/responses` | Sec/Dir | Liste filtrable par équipe et réponse |
| `PUT` | `/renewal-campaigns/{id}/members/{memberId}/response` | Self/Family/Sec | Réponse `STAY`, `LEAVE`, `UNDECIDED` ; `NO_RESPONSE` dérivé de l'absence |
| `POST` | `/renewal-campaigns/{id}/reminders` | Sec/Dir | Relance ciblée après aperçu |
| `GET` | `/registrations` | Sec/Dir | Dossiers d'inscription, filtres saison/équipe/statut |
| `POST` | `/registrations` | Self/Family | Inscription annuelle (inconnus à vérifier, connus non bloqués) |
| `GET` | `/registrations/{id}` | Self/Family/Sec/Dir | Statut annuel, infos confirmées, licence (selon droits) |
| `POST` | `/registrations/{id}/confirm-information` | Self/Family | Confirmation annuelle des champs préremplis |
| `POST` | `/registrations/{id}/mark-contacted` | Sec/Dir | Marque nouvelle demande comme contactée |
| `POST` | `/registrations/{id}/approve` | Sec/Dir | Vérifie un **nouveau** membre inconnu |
| `POST` | `/registrations/{id}/reject` | Sec/Dir | Refus avec motif |
| `PATCH` | `/registrations/{id}/ffr-license` | Sec/Dir | Modifie **manuellement** statut du dossier FFR |
| `GET` | `/registrations/exports` | Sec/Dir | Export selon filtres de la requête ; données minimisées |

**Règles validées :** intention pendant l'intersaison, inscription au début des entraînements (ouverture anticipée à arbitrer). Un ancien membre vérifié conserve l'accès, ses données sont préremplies mais **doivent être reconfirmées chaque saison**. Une nouvelle inscription inconnue est bloquée pour les services adhérents tant qu'elle n'est pas validée. Paiement de licence possible avant validation FFR. La liste exhaustive des données FFR est **à collecter auprès du club**, pas à inventer.

## 7. Finances des licences — propriétaire : `finance`

| Méthode | Route | Accès | Effet attendu |
|---|---|---|---|
| `GET` | `/finance/tariffs` | Sec/Dir (lecture) | Prix par équipe/saison/période |
| `POST` | `/finance/tariffs` | Dir | Crée tarif |
| `PATCH` | `/finance/tariffs/{id}` | Dir | Modifie tarif ; historique et dossiers déjà tarifés préservés |
| `GET` | `/finance/license-charges` | Sec/Dir | Liste paginée : payé/partiel/impayé/trop-perçu |
| `GET` | `/finance/license-charges/{id}` | Self/Family/Sec/Dir | Montant dû, payé confirmé, solde, réductions |
| `POST` | `/finance/discounts/preview` | Dir | Prévisualise sélection par âge/équipe/membres et coût total |
| `POST` | `/finance/discounts/apply` | Dir | Application après validation explicite, journalisation |
| `POST` | `/finance/license-charges/{id}/payments` | Sec/Dir | Enregistre paiement **hors ligne** (chèque, espèces, virement…) |
| `POST` | `/finance/license-charges/{id}/checkout` | Self/Family | Crée tentative de paiement en ligne du montant choisi |
| `GET` | `/finance/payments/{paymentId}` | Self/Family/Sec/Dir | Consulte paiement autorisé et état réel |
| `GET` | `/finance/payments/{paymentId}/receipt` | Self/Family/Sec/Dir | Justificatif PDF pour paiement confirmé |
| `POST` | `/finance/payments/{paymentId}/adjustments` | Dir | Rectification, annulation comptable ou remboursement externe tracé |
| `POST` | `/finance/license-charges/reminders/preview` | Sec/Dir | Prépare relance personnalisée de dossiers filtrés |
| `POST` | `/finance/license-charges/reminders/send` | Sec/Dir | Envoie relances validées, sans divulguer les autres familles |
| `GET` | `/finance/license-charges/exports` | Sec/Dir | Export filtré pour suivi comptable |

**Important :** `checkout` ne marque **jamais** l'opération comme payée. Seule la confirmation serveur vérifiée par le fournisseur de paiement change l'état et réduit le solde. Les paiements multiples sont successifs, **sans prélèvement automatique**. Les réductions et corrections financières sont **réservées aux directeurs**, les secrétaires pouvant enregistrer un paiement hors ligne. Paiement séparé par licence, sans panier familial commun. Un trop-perçu doit apparaître explicitement.

**À confirmer :** prestataire et contrats de paiement, règles de calcul de réductions cumulables, remboursement/justificatif conforme et comportement précis des révisions de tarif déjà appliqué.

## 8. Catalogue, produits, fournisseurs — propriétaire : `catalog`

| Méthode | Route | Accès | Effet attendu |
|---|---|---|---|
| `GET` | `/catalog/products` | Public | Catalogue visible (`query`, `category`, `availability`) |
| `GET` | `/catalog/products/{id}` | Public | Produit, variantes et disponibilité publiques |
| `POST` | `/catalog/products` | Dir | Crée produit lié à **un seul fournisseur** |
| `PATCH` | `/catalog/products/{id}` | Dir | Modifie produit, variantes via actions dédiées |
| `POST` | `/catalog/products/{id}/variants` | Dir | Ajoute une taille/variante |
| `PATCH` | `/catalog/variants/{id}` | Dir | Modifie taille/état (avec historique commandes intact) |
| `PATCH` | `/catalog/products/{id}/visibility` | Dir | `AVAILABLE`, `UNAVAILABLE`, `HIDDEN` |
| `GET` | `/suppliers` | Sec (lecture opérationnelle) / Dir | Liste fournisseurs |
| `POST` | `/suppliers` | Dir | Crée fournisseur |
| `PATCH` | `/suppliers/{id}` | Dir | Email, seuil, fréquence, délai, mode d'envoi |

Catalogue **partagé** avec les dotations, mais la boutique et les dotations ont des parcours et états distincts. Prix et fournisseur d'une commande client sont figés au moment de l'achat. Stock facultatif : endpoints non figés avant décision de gestion du stock.

## 9. Dotations — propriétaire : `allocations`

| Méthode | Route | Accès | Effet attendu |
|---|---|---|---|
| `POST` | `/allocations/campaigns` | Dir | Crée campagne brouillon, une ou plusieurs équipes/fonctions/personnes |
| `POST` | `/allocations/campaigns/{id}/duplicate` | Dir | Copie **modifiable**, bénéficiaires recalculés pour la saison choisie |
| `PATCH` | `/allocations/campaigns/{id}` | Dir | Modifie brouillon/campagne ouverte avant commande passée |
| `POST` | `/allocations/campaigns/{id}/open` | Dir | Ouvre collecte et notifie |
| `POST` | `/allocations/campaigns/{id}/close` | Dir | Clôture collecte |
| `GET` | `/allocations/campaigns` | Self/Family/Sec/Dir selon périmètre | Liste campagnes accessibles |
| `GET` | `/allocations/campaigns/{id}` | Bénéficiaire/Sec/Dir | Articles et dates, pas de listes privées pour le public |
| `GET` | `/allocations/campaigns/{id}/summary` | Sec/Dir | `view=global|team`, agrégats par produit/taille ; équipe facultative |
| `GET` | `/allocations/campaigns/{id}/missing-responses` | Sec/Dir | Personnes sans confirmation pour relance |
| `PUT` | `/allocations/campaigns/{id}/beneficiaries/{memberId}/sizes` | Self/Family/Sec selon état | Confirme toutes les tailles de la campagne pour ce membre |
| `POST` | `/allocations/campaigns/{id}/reminders` | Sec/Dir | Relances ciblées, aperçu nécessaire |
| `POST` | `/allocations/campaigns/{id}/mark-ordered` | Sec/Dir | Saisie **manuelle** de date/référence fournisseur ; verrouille articles |
| `POST` | `/allocations/campaigns/{id}/beneficiaries/{memberId}/mark-ready` | Sec/Dir ou délégation à définir | Seulement si **tous** les articles disponibles |
| `POST` | `/allocations/campaigns/{id}/beneficiaries/{memberId}/mark-collected` | Sec/Dir ou délégation à définir | Distribution **globale** ; pas article par article |
| `GET` | `/allocations/campaigns/{id}/export` | Sec/Dir | Export global / par équipe / détaillé |

**Validé :** quantité d'un article préremplie à `1` ; campagnes multiples simultanées ; anciennes tailles **suggérées mais non confirmées** ; bénéficiaires uniques même si plusieurs critères de ciblage ; membres ayant plusieurs fonctions peuvent recevoir plusieurs campagnes. Les dotations ne créent **aucune** commande fournisseur boutique automatiquement.

**À confirmer :** gestion des modifications après clôture, signification exacte de « commande passée », produits sans taille et attribution d'articles supplémentaires exceptionnels.

## 10. Boutique, commandes clients et approvisionnements — propriétaire : `shop`

| Méthode | Route | Accès | Effet attendu |
|---|---|---|---|
| `GET` | `/shop/cart` | Connecté | Panier du compte, jamais celui d'un autre |
| `POST` | `/shop/cart/items` | Connecté | Ajoute variante + quantité, contrôle disponibilité |
| `PATCH` | `/shop/cart/items/{id}` | Connecté | Modifie quantité |
| `DELETE` | `/shop/cart/items/{id}` | Connecté | Retire article |
| `POST` | `/shop/checkout` | Connecté | Fige prix/variantes et démarre paiement sécurisé |
| `GET` | `/shop/orders` | Connecté | Commandes de **son compte** |
| `GET` | `/shop/orders/{id}` | Propriétaire / gestionnaire habilité | Commande, lignes et suivi fournisseur |
| `POST` | `/shop/orders/{id}/request-cancellation` | Propriétaire | Demande annulation, sans remboursement automatique |
| `GET` | `/shop/admin/orders` | Dir/Delegate | Vue des commandes et filtres de gestion |
| `POST` | `/shop/admin/orders/{id}/decide-cancellation` | Dir/Delegate | Accepte/refuse selon état d'approvisionnement |
| `POST` | `/shop/admin/orders/{id}/mark-collected` | Dir/Delegate | Retrait uniquement après réception **de tous les articles** |
| `GET` | `/shop/supplier-orders` | Dir/Delegate | Commandes fournisseur en attente/envoyées |
| `POST` | `/shop/supplier-orders/prepare` | Dir/Delegate | Prépare regroupement, contrôle seuil ou déclenchement exceptionnel |
| `POST` | `/shop/supplier-orders/{id}/approve-and-send` | Dir/Delegate | **Envoi manuel** idempotent |
| `POST` | `/shop/supplier-orders/{id}/mark-received` | Dir/Delegate | Enregistre réception effective |
| `GET` | `/shop/supplier-orders/{id}/preview` | Dir/Delegate | Prévisualise contenu du mail/fichier fournisseur |

**Règles validées :** un produit = un fournisseur ; un panier peut combiner plusieurs fournisseurs ; un seul achat côté client ; retrait au club après **réception de tous les articles** ; notification de commande payée, puis quand **toutes les lignes** sont envoyées aux fournisseurs, puis quand la commande complète est disponible. Délai affiché en **fourchette indicative**.

**Envoi fournisseur :** tâche interne planifiée pour fournisseur en `AUTOMATIC` ; seuil **OU** cadence. En `MANUAL`, notification et validation explicite. Double envoi interdit par idempotence persistante ; cas d'incertitude après timeout SMTP à réconcilier avant renvoi. Les détails du format et du seuil de regroupement sont à définir avec le club.

## 11. Notifications et relances — propriétaire : `notifications`

| Méthode | Route | Accès | Effet attendu |
|---|---|---|---|
| `GET` | `/notifications` | Connecté | Notifications internes du compte |
| `POST` | `/notifications/{id}/mark-read` | Propriétaire | Marque comme lue |
| `POST` | `/notifications/mark-all-read` | Connecté | Marque les notifications du compte comme lues |
| `POST` | `/notifications/previews` | Sec/Dir/Delegate ciblé | Aperçu d'un modèle de message, destinataires et variables |
| `POST` | `/notifications/bulk-send` | Sec/Dir/Delegate ciblé | Envoi après confirmation de l'aperçu ; audit et déduplication |

Les emails sont envoyés via outbox ou système persistant équivalent, avec retries bornés. Ne **jamais** mettre toutes les adresses des familles dans les champs To/Cc d'un même message. Les boutons « Contacter » sur fiches et « Marquer comme contacté » restent des actions simples, sans page « pilotage des invitations » dédiée.

## 12. Site public — propriétaire : `website`

| Méthode | Route | Accès | Effet attendu |
|---|---|---|---|
| `GET` | `/public/site` | Public | Présentation, contacts, paramètres publiés (`404` si aucune configuration publiée) |
| `GET` | `/public/news` | Public | Actualités publiées paginées (`page=0`, `size=10`, max `50`), tri `publishedAt DESC, createdAt DESC`, projection allégée sans `body` |
| `GET` | `/public/news/{id}` | Public | Détail complet (`body` inclus) d'une actualité `PUBLISHED` (`404` sinon) |
| `GET` | `/public/partners` | Public | Sponsors et label école de rugby `visible=true` triés par `displayOrder ASC, name ASC` ; filtre optionnel `kind=SPONSOR\|SCHOOL_LABEL` |
| `GET` | `/admin/site/draft` | Dir | Brouillon courant (`DRAFT`), repli `PUBLISHED` si absent, ou état vide (`hasDraft`, `hasPublished`) |
| `PATCH` | `/admin/site/draft` | Dir | Crée ou met à jour `DRAFT` sans modifier `PUBLISHED` (chaînes vides optionnelles converties en `null`) |
| `GET` | `/admin/site/preview` | Dir | Prévisualisation exacte du `DRAFT` (`404` si aucun brouillon) |
| `POST` | `/admin/site/publish` | Dir | Copie atomiquement `DRAFT` vers `PUBLISHED`, trace `website.site.published` (`409` si aucun brouillon) |
| `GET` | `/admin/news` | Dir | Liste paginée (`page=0`, `size=20`, max `50`), filtre optionnel `status=DRAFT\|PUBLISHED\|UNPUBLISHED`, tri `updatedAt DESC, createdAt DESC` |
| `GET` | `/admin/news/{id}` | Dir | Détail complet d'une actualité quel que soit son statut (`404` si introuvable) |
| `POST` | `/admin/news` | Dir | Crée actualité en statut `DRAFT` (`201 Created` + `Location`) |
| `PATCH` | `/admin/news/{id}` | Dir | Modifie les champs éditoriaux sans changer `status` (`404` si introuvable) |
| `POST` | `/admin/news/{id}/publish` | Dir | Passe `DRAFT`/`UNPUBLISHED` -> `PUBLISHED`, fixe `publishedAt` si absent, trace `website.news.published` (`409` si déjà `PUBLISHED`) |
| `POST` | `/admin/news/{id}/unpublish` | Dir | Passe `PUBLISHED` -> `UNPUBLISHED`, trace `website.news.unpublished` (`409` si non `PUBLISHED`) |
| `GET` | `/admin/partners` | Dir | Liste des sponsors/labels triés par `displayOrder ASC, name ASC` (`includeHidden=true` par défaut) |
| `POST` | `/admin/partners` | Dir | Ajoute sponsor/label (`201 Created` + `Location`), trace `website.partner.created` |
| `PATCH` | `/admin/partners/{id}` | Dir | Modifie nom, logo, lien, type, ordre ou visibilité, trace `website.partner.updated` (`404` si introuvable) |

**Cache, sécurité et accessibilité :**
- Routes `/api/v1/public/*` : en-tête `Cache-Control: public, max-age=60, stale-while-revalidate=300`.
- Routes `/api/v1/admin/*` : rôle `DIRECTOR` requis, CSRF requis sur les mutations (`PATCH`/`POST`), en-tête `Cache-Control: no-store`.
- Validation URL/médias : `websiteUrl` accepte uniquement `https://` valide avec hôte non vide ; les références d'image (`heroImageRef`, `imageRef`, `logoRef`) acceptent uniquement `/media/...` propre ou `https://` (rejet de `..`, `\`, `http://`, `javascript:`, `data:`, `file:`).
- Règle RGAA 1.1 : toute référence d'image non nulle impose un texte alternatif (`heroImageAlt`, `imageAlt`, `logoAlt`) non vide.
- Erreurs : `400 application/problem+json` sur validation/paramètres invalides (y compris `size > 50` ou enum inconnu), `404` sur ressource absente/non publiée, `409` sur conflit d'état ; aucun code `422`.
- Les uploads binaires d'images feront l'objet d'un lot ultérieur dédié (contrôle type MIME, taille, extension, stockage hors répertoire exécutable). Les résultats sportifs automatiques restent **optionnels**, sous réserve de source officielle.

## 13. Tableau de bord, exports et audit

| Méthode | Route | Accès | Effet attendu |
|---|---|---|---|
| `GET` | `/admin/dashboard` | Sec/Dir | Compteurs cliquables et destinations de filtre : inscriptions, licences, paiements, dotations, renouvellements |
| `GET` | `/admin/audit` | Dir (ou Sec filtré selon politique) | Historique des opérations sensibles, pagination et filtres |
| `GET` | `/admin/exports/members` | Sec/Dir | Export membres par équipe/saison/filtres |
| `GET` | `/admin/exports/renewals` | Sec/Dir | Effectifs prévisionnels, export équipe et partage coach contrôlé |

**Dashboard :** chaque indicateur renvoie un `targetPath` interne **sans données personnelles dans l'URL**, avec filtres cohérents avec les listes existantes. Les commandes boutique restent dans l'espace boutique, **pas** dans la fiche administrative du joueur. Les notes internes sont secondaires et ne justifient pas un module de navigation principal.

## 14. Webhooks, tâches programmées et API non publiques

| Événement | Traitement |
|---|---|
| Paiement licence confirmé | Réception webhook prestataire (route **à définir selon le PSP**), signature vérifiée, transaction réconciliée, solde recalculé, justificatif disponible |
| Paiement boutique confirmé | Webhook prestataire, création/confirmation de commande sans duplication, notification d'achat |
| Fournisseur : seuil/fréquence | Tâche planifiée côté serveur ; génération et envoi sécurisé suivant mode configuré |
| Notifications email | Traitement asynchrone de la file persistée, retry et journal sans secrets |
| Activation saison | Tâche éventuelle : date configurée, invariant « une seule saison active », règles de transition à confirmer |

**Important :** les webhooks ne sont pas des routes publiques classiques. Ils ne s'authentifient pas avec un compte parent : ils exigent une **vérification cryptographique du prestataire**, protections anti-rejeu et idempotence. Ne pas inventer d'URL ou de format d'événement de paiement avant le choix du prestataire.

## 15. Exemples de contrats JSON à figer avant les PR

### 15.1 Dossier membre (réponse filtrée)

```json
{
  "id": "3e9a1f10-8c29-4ca7-9c83-7ddc21a7cdd0",
  "firstName": "Lucas",
  "lastName": "Martin",
  "birthDate": "2013-04-12",
  "status": "ACTIVE",
  "accountLinked": false,
  "currentTeam": { "id": "351fa5d1-82e5-4c33-9c48-35e911411e1c", "name": "U14" },
  "editableFields": ["addressLine", "postalCode", "city"]
}
```

Pour un parent autorisé, inclure uniquement les champs du mineur nécessaires à la gestion. Les coordonnées des autres responsables ne sont pas automatiquement exposées. La forme exacte de `editableFields` est une **proposition**, à retenir seulement si utile à l'interface.

### 15.2 Récapitulatif financier d'une licence

```json
{
  "chargeId": "0b521f98-3f3c-4c04-a70a-43a018ea830e",
  "currency": "EUR",
  "baseAmountCents": 22000,
  "discountAmountCents": 5000,
  "dueAmountCents": 17000,
  "confirmedPaidAmountCents": 10000,
  "remainingAmountCents": 7000,
  "paymentStatus": "PARTIAL"
}
```

`remainingAmountCents` est **dérivé des opérations financières confirmées**. Ne pas le modifier isolément. Si paiement > dette, exposer explicitement `overpaymentAmountCents` et un état de régularisation.

### 15.3 Confirmation des tailles de dotation

```json
{
  "items": [
    {
      "allocationItemId": "e1db8f2f-1a0d-4c04-88e7-e035f625ed3c",
      "variantId": "42418b26-3a93-4ccb-a071-f5b46d2791c9"
    },
    {
      "allocationItemId": "66f06634-fecf-49fd-b755-c2a462acbd4c",
      "variantId": "b679293c-7c84-4330-bbaa-f2bbc3a5a66f"
    }
  ]
}
```

Les tailles proposées depuis une ancienne campagne sont **affichées**, mais cet endpoint doit recevoir une confirmation **explicite** pour la campagne actuelle. La quantité est attachée à l'article de campagne (défaut 1), pas modifiable arbitrairement par le bénéficiaire.

### 15.4 Commande client et estimation

```json
{
  "orderId": "ff83c2e9-0ca1-4d3e-860b-871b4b1f842c",
  "orderNumber": "RCT-2027-0042",
  "status": "AWAITING_SUPPLIER",
  "currency": "EUR",
  "totalCents": 5000,
  "estimatedPickupWindow": {
    "start": "2027-10-05",
    "end": "2027-10-12",
    "isEstimate": true
  },
  "items": [
    { "productName": "Polo RCT", "size": "L", "quantity": 1, "unitPriceCents": 3000 },
    { "productName": "Short RCT", "size": "M", "quantity": 1, "unitPriceCents": 2000 }
  ]
}
```

La fenêtre de retrait est **une estimation**, pas un engagement contractuel ; le backend doit tenir compte de la cadence fournisseur et des lignes appartenant à des fournisseurs différents.

## 16. Points ouverts et décisions bloquantes

| Sujet | Décision nécessaire avant implémentation |
|---|---|
| Paiements | Prestataire (Stripe/autre), checkout, signatures webhooks, remboursement boutique, justificatifs et frais |
| FFR | Champs réellement nécessaires et statuts internes exacts ; pas d'API FFR présumée |
| Import | Colonnes Excel réelles, rapprochement et invitations aux responsables légaux |
| Saisons | Activation automatique à date ou confirmation directeur ; ouverture anticipée des inscriptions |
| Fournisseurs | Base du seuil (coût d'achat / valeur de vente), première échéance, format email/fichier et erreur d'envoi |
| Boutique O-Kit | Audit du code final et contrats repris, sans reproduire automatiquement ses microservices |
| Stock | Mode activable/désactivable, réservation et survente si retenus |
| Dotations | Correction après clôture, produits sans taille, commande « passée » et permissions de distribution |
| Délégations | Utilisateurs autorisés à approuver les envois, réception, annulation et remboursement boutique |
| RGPD | Conservation, droit d'effacement, sécurité des exports et droits de visibilité |
| API | La V1 exclut `422` (convention détaillée dans `CONVENTIONS.md`) ; conventions de tri, noms finaux DTO et erreur d'optimistic locking |

**Règle d'équipe :** ne pas inventer silencieusement les éléments de ce tableau. Si une tâche en dépend, la mettre en attente ou proposer un contrat provisoire explicitement identifié, puis faire valider par Matteo et Théo.

## 17. Processus d’intégration des API

1. **Avant chaque lot :** lire ce fichier ainsi que `ARCHITECTURE.md` et `MODELE_DONNEES.md` ; choisir les routes réellement nécessaires à la fonctionnalité (ne pas tout implémenter d'un seul coup).
2. **Contrat d'abord :** pour chaque route développée, définir méthode, URL, autorisation, request DTO, response DTO, erreurs et tests ; faire valider toute modification des contrats utilisés par l'autre étudiant.
3. **OpenAPI :** générer la spécification depuis l'application Spring (ou maintenir une spécification source équivalente), l'archiver dans `docs/openapi/` et en tirer les clients TypeScript si utile. Le fichier `API.md` est le **catalogue de référence**, pas une alternative à une spécification machine lisible.
4. **Tests :** inclure cas positif, accès interdit, objet appartenant à un autre compte, entrée invalide, conflit, répétition d'une requête critique et non-régression des règles de calcul.
5. **PR :** indiquer les routes créées/modifiées, exemples, migrations associées, captures de parcours utilisateur quand pertinent et résultats des tests. Aucune rupture de contrat sans revue croisée.
6. **Secrets :** variables et fichiers de production hors Git ; jamais de données réelles des membres dans les fixtures ou rapports de développement.
7. **Bilan de lot :** terminé / partiel / bloqué ; liens PR/commits ; tests exécutés ; éventuelles modifications proposées de ce contrat ; points à arbitrer.

### Checklist minimale pour une route nouvelle

- [ ] Route et propriétaire de module identifiés.
- [ ] Authentification et autorisation **sur la ressource** testées.
- [ ] DTO validés et dépourvus de données personnelles inutiles.
- [ ] Contrat documenté dans OpenAPI.
- [ ] Statuts HTTP et erreurs cohérents.
- [ ] Idempotence, concurrence et audit traités si opération sensible.
- [ ] Tests backend + client frontend intégrés au lot.
- [ ] Migrations et documentation synchronisées.

---

**Note de cadrage :** les endpoints de ce catalogue sont proposés pour favoriser la coordination. La livraison réelle est priorisée dans `ROADMAP.md` : un endpoint non nécessaire à la première version ne doit pas être développé uniquement parce qu'il est listé ici.


## 15. Alignement API du 08/12/2026

- Erreur de validation syntaxique ou de champs : **HTTP 400** ; conflit de ressource, d'état ou de concurrence : **HTTP 409**. Ne pas introduire HTTP 422 en V1.
- Tous les montants exposés par l'API sont des **entiers en centimes**, validés à l'entrée, jamais en euros décimaux.
- **springdoc-openapi 3.x** compatible Spring Boot 4 : documenter les contrôleurs et générer un contrat OpenAPI ; ne pas exposer Swagger UI en production sans contrôle explicite.
- `PaymentGateway` est le port partagé du module `finance`, utilisé par `shop` ; notifications et outbox sont communes, et `audit_log` relève du module `audit`. Voir `CONVENTIONS.md`.
