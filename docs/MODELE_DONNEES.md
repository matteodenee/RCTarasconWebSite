# RC Tarascon — Modèle de données PostgreSQL

> **Version :** 0.1 — proposition de conception à valider avant implémentation  
> **Projet :** PFE RC Tarascon 2026–2027  
> **Destinataires :** équipe de développement (Matteo et Théo)  
> **Statut :** spécification technique, **pas** un script SQL ni des migrations prêtes à exécuter.

## 1. Objet et principes

Ce document formalise les données et leurs relations pour une **application web monolithique modulaire** (Next.js App Router/React/TypeScript, Spring Boot, PostgreSQL). Il constitue une référence partagée pour deux développeurs travaillant par fonctionnalités complètes. L'architecture monolithique modulaire a été validée par les deux développeurs ; l'éventuelle réutilisation de code O-Kit doit faire l'objet d'un audit avant d'implémenter la boutique.

### Décisions fonctionnelles validées

- Un **compte** de connexion est distinct d'un **membre**. Un membre peut exister sans compte ; un compte correspond à un membre. Un parent non sportif est également un membre.
- Un membre possède un identifiant stable sur plusieurs saisons et peut être joueur, parent, entraîneur, bénévole, secrétaire, etc. Les **fonctions club** sont distinctes des **rôles d'accès**.
- Plusieurs responsables autorisés peuvent accéder au même enfant. Le retrait d'un responsable nécessite la validation d'une secrétaire ; le rattachement ne doit pas reposer sur le seul nom ou la date de naissance.
- Les saisons et équipes ont un historique. Une seule saison est active ; une saison suivante peut être en préparation ou en intersaison. Les équipes sont pérennes et participent à des saisons différentes.
- Les réponses d'**intention pendant l'intersaison** et les **inscriptions à la reprise des entraînements** sont distinctes. Les anciens membres disposent d'un parcours prérempli et non bloquant si leur identité est vérifiée ; une personne réellement nouvelle doit être validée avant l'accès adhérent.
- Une inscription de joueur comporte un état distinct de **licence FFR**, saisi **manuellement** par le secrétariat. Un joueur n'a pas plusieurs dossiers FFR pour une même saison dans le périmètre actuel.
- Les tarifs standards sont définis par **équipe et saison**. Les **directeurs** configurent/appliquent les réductions, notamment après sélection par équipe ou âge. Les familles peuvent effectuer plusieurs paiements distincts ; les secrétaires enregistrent les paiements hors ligne. Les **corrections financières sont réservées aux directeurs**.
- Les dotations sont des **campagnes facultatives** décidées pour une saison, ciblant plusieurs équipes, fonctions ou membres. Les quantités par article valent **1 par défaut**, les anciennes tailles sont suggérées mais exigent confirmation. Une dotation se remet **en bloc**, pas article par article. Les commandes de dotation restent **manuelles** et distinctes des commandes boutique.
- La boutique est indépendante des dossiers des joueurs : chaque commande est rattachée au **compte acheteur**. Un panier peut contenir plusieurs fournisseurs, mais chaque produit possède **un seul fournisseur**. Les achats sont payés à la commande et retirés au club lorsque **tous** les articles sont prêts.
- Les fournisseurs ont des règles d'envoi par seuil et/ou fréquence (déclenchement **OU**), en mode manuel ou automatique, et les clients reçoivent des notifications d'avancement. Les délais affichés sont des **fourchettes estimatives**.
- L'administration doit rester accessible à des bénévoles non techniciens. Les importations Excel/CSV peuvent créer des profils de membre sans compte et déclencher des invitations groupées, **sans tableau de suivi d'invitations dédié**.

### Règles de réalisation

1. Employer des identifiants `UUID` (`gen_random_uuid()` ou génération applicative), des timestamps `TIMESTAMPTZ` pour les événements, et des dates `DATE` pour les événements civils.
2. Pour l'argent, utiliser des **centimes entiers** (`BIGINT`) et une devise (`CHAR(3)`, initialement `EUR`) ; **jamais** `FLOAT` pour les montants.
3. Garder les anciennes opérations financières, commandes et participations saisonnières ; appliquer séparément les politiques de conservation et d'effacement des données personnelles.
4. Ne pas traiter les adresses email de contact des membres comme uniques (une famille peut partager la même adresse). L'email de **connexion** doit en revanche être unique après normalisation.
5. Toute décision de sécurité doit être appliquée côté backend. Ne pas considérer le masquage d'un bouton React comme un contrôle d'accès.
6. Les noms et les types ci-dessous sont **proposés** ; les choix non confirmés sont listés au §12. Ne pas figer ces choix par des migrations sans revue commune.

## 2. Vue d'ensemble des modules et propriétaires des données

| Module métier | Tables possédées (proposition) | Interfaces offertes aux autres modules |
|---|---|---|
| `identity` | `user_account`, `role`, `account_role`, `auth_token` | Identité du compte, rôles, activation |
| `members` | `member`, `member_relationship`, `member_invitation`, `import_batch`, `import_row` | Identité membre, responsables autorisés, statut compte lié |
| `organization` | `season`, `team`, `season_team`, `club_function`, `member_function_assignment`, `member_team_assignment`, `team_change_request` | Saison active, équipes, affectations, fonctions |
| `registrations` | `renewal_campaign`, `renewal_response`, `season_registration`, `ffr_license` | Intention, inscription, statut de licence |
| `finance` | `license_tariff`, `license_charge`, `discount_application`, `payment`, `financial_adjustment` | Montant dû, payé, trop-perçu, preuve de paiement |
| `catalog` | `supplier`, `product`, `product_variant` | Catalogue, tailles, fournisseur et disponibilité |
| `allocations` | `allocation_campaign`, `allocation_item`, `allocation_target`, `allocation_beneficiary`, `allocation_selection` | Campagnes, tailles, besoins et distribution |
| `shop` | `shopping_cart`, `cart_item`, `customer_order`, `customer_order_item`, `shop_payment`, `supplier_order`, `supplier_order_item`, `supplier_order_allocation`, `order_status_event` | Commandes clients et approvisionnements |
| `notifications` | `notification`, `outbox_event` | Envoi email, notifications internes, événements |
| `website` | `site_settings`, `news_post`, `partner` | Site public, actualités et partenaires |
| `audit` | `audit_log` | Traçabilité des actions importantes |

**Important :** dans un monolithe modulaire, ces tables peuvent résider dans une même base. Les modules doivent néanmoins exposer des services/API plutôt que faire des accès métiers arbitraires aux tables d'un autre module. Les clés étrangères intermodules seront arbitrées lors de la conception des migrations.

## 3. Diagrammes conceptuels Mermaid

Les diagrammes sont volontairement répartis pour rester lisibles dans GitHub. Ils montrent les relations structurantes, pas chaque colonne.

### 3.1 Membres, droits et organisation

```mermaid
erDiagram
    MEMBER ||--o| USER_ACCOUNT : "compte facultatif"
    USER_ACCOUNT ||--o{ ACCOUNT_ROLE : "possede"
    ROLE ||--o{ ACCOUNT_ROLE : "attribue"
    MEMBER ||--o{ MEMBER_RELATIONSHIP : "responsable"
    MEMBER ||--o{ MEMBER_RELATIONSHIP : "dependant"
    SEASON ||--o{ SEASON_TEAM : "comprend"
    TEAM ||--o{ SEASON_TEAM : "participe"
    MEMBER ||--o{ MEMBER_TEAM_ASSIGNMENT : "affecte"
    SEASON_TEAM ||--o{ MEMBER_TEAM_ASSIGNMENT : "accueille"
    MEMBER ||--o{ MEMBER_FUNCTION_ASSIGNMENT : "exerce"
    CLUB_FUNCTION ||--o{ MEMBER_FUNCTION_ASSIGNMENT : "qualifie"
    SEASON ||--o{ MEMBER_FUNCTION_ASSIGNMENT : "pendant"
    SEASON_TEAM o|--o{ MEMBER_FUNCTION_ASSIGNMENT : "eventuellement"
```

### 3.2 Renouvellement, licence et finances

```mermaid
erDiagram
    SEASON ||--o{ RENEWAL_CAMPAIGN : "prepare"
    RENEWAL_CAMPAIGN ||--o{ RENEWAL_RESPONSE : "recoit"
    MEMBER ||--o{ RENEWAL_RESPONSE : "repond"
    MEMBER ||--o{ SEASON_REGISTRATION : "sinscrit"
    SEASON ||--o{ SEASON_REGISTRATION : "concerne"
    SEASON_REGISTRATION ||--o| FFR_LICENSE : "licence_joueur"
    SEASON_REGISTRATION ||--o| LICENSE_CHARGE : "montant_du"
    LICENSE_TARIFF ||--o{ LICENSE_CHARGE : "tarif_source"
    LICENSE_CHARGE ||--o{ DISCOUNT_APPLICATION : "reductions"
    LICENSE_CHARGE ||--o{ PAYMENT : "reglements"
    LICENSE_CHARGE ||--o{ FINANCIAL_ADJUSTMENT : "corrections"
```

### 3.3 Dotations, produits et boutique

```mermaid
erDiagram
    SUPPLIER ||--o{ PRODUCT : "fournit"
    PRODUCT ||--o{ PRODUCT_VARIANT : "decline"
    ALLOCATION_CAMPAIGN ||--o{ ALLOCATION_ITEM : "contient"
    PRODUCT ||--o{ ALLOCATION_ITEM : "equipe"
    ALLOCATION_CAMPAIGN ||--o{ ALLOCATION_TARGET : "cible"
    ALLOCATION_CAMPAIGN ||--o{ ALLOCATION_BENEFICIARY : "attribue"
    MEMBER ||--o{ ALLOCATION_BENEFICIARY : "recoit"
    ALLOCATION_BENEFICIARY ||--o{ ALLOCATION_SELECTION : "choisit"
    ALLOCATION_ITEM ||--o{ ALLOCATION_SELECTION : "taille_de"
    PRODUCT_VARIANT ||--o{ ALLOCATION_SELECTION : "variante"
    USER_ACCOUNT ||--o{ CUSTOMER_ORDER : "achete"
    CUSTOMER_ORDER ||--|{ CUSTOMER_ORDER_ITEM : "contient"
    PRODUCT_VARIANT ||--o{ CUSTOMER_ORDER_ITEM : "achetee"
    SUPPLIER ||--o{ SUPPLIER_ORDER : "destinataire"
    SUPPLIER_ORDER ||--|{ SUPPLIER_ORDER_ITEM : "regroupe"
    SUPPLIER_ORDER_ITEM ||--o{ SUPPLIER_ORDER_ALLOCATION : "approvisionne"
    CUSTOMER_ORDER_ITEM ||--o{ SUPPLIER_ORDER_ALLOCATION : "source"
```

## 4. Authentification et membres

### `member`

| Champ | Type | Règles |
|---|---|---|
| `id` | `UUID` | PK |
| `first_name`, `last_name` | `VARCHAR(100)` | Non vides |
| `birth_date` | `DATE` | Nullable lors d'une fiche provisoire ; nécessaire pour les règles d'âge |
| `email` | `VARCHAR(255)` | Contact facultatif, **non unique** |
| `phone` | `VARCHAR(30)` | Facultatif |
| `address_line`, `postal_code`, `city` | `TEXT`, `VARCHAR(20)`, `VARCHAR(100)` | Facultatifs selon étape de collecte |
| `status` | `VARCHAR(20)` | `ACTIVE`, `INACTIVE`, `ARCHIVED` ; état de profil, **pas** de licence |
| `validation_status` | `VARCHAR(20)` | `PENDING`, `VERIFIED`, `REJECTED` ; indépendant de la vérification de l'email du compte |
| `origin` | `VARCHAR(20)` | `SELF_SIGNUP`, `STAFF`, `IMPORT` |
| `created_at`, `updated_at` | `TIMESTAMPTZ` | Obligatoires |

Aucune unicité sur `first_name`, `last_name`, `birth_date`. Les doublons sont **suggérés**, jamais fusionnés automatiquement sur ces seuls champs.

### `user_account`

| Champ | Type | Règles |
|---|---|---|
| `id` | `UUID` | PK |
| `member_id` | `UUID` | FK `member`, `UNIQUE NOT NULL` |
| `email` | `VARCHAR(255)` | Email de connexion obligatoire, unicité insensible à la casse |
| `password_hash` | `TEXT` | Hachage fort (paramètres à figer) |
| `email_verified_at` | `TIMESTAMPTZ` | Nullable |
| `enabled` | `BOOLEAN` | Défaut `FALSE` jusqu'à activation selon parcours |
| `created_at`, `last_login_at` | `TIMESTAMPTZ` | Date de création / nullable |

Un compte est associé à un seul membre ; un membre peut n'avoir **aucun** compte. Le compte utilisateur ne contient pas les données détaillées d'un enfant auquel il accède.

### `role` et `account_role`

- `role(id UUID PK, code VARCHAR(30) UNIQUE, label VARCHAR(100))` : valeurs initiales `USER`, `SECRETARY`, `DIRECTOR`, `TECH_ADMIN` (le rôle `TECH_ADMIN` est une **proposition**, non une exigence métier).
- `account_role(account_id UUID FK, role_id UUID FK, granted_at TIMESTAMPTZ, granted_by UUID NULL FK user_account, PRIMARY KEY(account_id, role_id))`.
- La gestion des rôles et des fonctions est distincte. Un entraîneur n'est pas automatiquement secrétaire.
- Décision révisée et validée le 16/12/2026 : un directeur peut attribuer et retirer `SECRETARY` et `DIRECTOR`. Les comptes restent personnels, sans partage ni transmission. La nomination d'un directeur exige un email vérifié, une fiche membre validée et la confirmation du mot de passe du directeur auteur. Attribution/retrait journalisés et personnes concernées informées ; droits réévalués dès la requête suivante. Interdire transactionnellement le retrait ou la désactivation du dernier directeur actif, y compris en concurrence. Procédure technique contrôlée pour l'initialisation et le secours uniquement ; aucun rôle `TECH_ADMIN` obligatoire introduit.

### `member_relationship`

| Champ | Type | Règles |
|---|---|---|
| `id` | `UUID` | PK |
| `responsible_member_id` | `UUID` | FK `member` |
| `dependent_member_id` | `UUID` | FK `member` |
| `relationship_type` | `VARCHAR(30)` | `FATHER`, `MOTHER`, `GUARDIAN`, `OTHER` (libellés UI traduits) |
| `status` | `VARCHAR(20)` | `PENDING`, `VERIFIED`, `REVOKED` |
| `verified_by` | `UUID` | FK `user_account`, nullable |
| `verified_at`, `created_at`, `revoked_at` | `TIMESTAMPTZ` | Selon état |

Contraintes : pas d'auto-rattachement ; pas de doublon **actif** sur `(responsible_member_id, dependent_member_id)` ; accès enfant **uniquement** après `VERIFIED`. Retrait d'un responsable : validation secrétaire. Vérifier également l'absence de cycles de relations invalides côté domaine.

### Invitations, récupération de compte et import

- `auth_token(id, account_id NULL, purpose, token_hash, expires_at, consumed_at, created_at)` : lien temporaire à usage unique pour vérification d'email, activation d'un compte précréé ou réinitialisation. Ne stocker **jamais le token brut**.
- `member_invitation(id, member_id, target_email, relationship_intent, token_hash, expires_at, consumed_at, created_by, created_at)` : support technique de l'invitation ; **pas d'écran de suivi dédié**. Une invitation parent-enfant doit inclure une procédure sûre de vérification du lien familial.
- `import_batch(id, original_filename, created_by, status, created_at, applied_at, summary_json)` ; `import_row(id, batch_id, line_number, status, payload_json, matched_member_id, error_json)` : import CSV/XLSX avec aperçu, correction, détection de doublons et application explicite. Purger les fichiers temporaires et lignes brutes selon une durée courte définie.
- Fiche membre : simple indicateur **compte activé / non activé** et action **renvoyer invitation** ; pas de module de pilotage d'invitations séparé.

## 5. Équipes, saisons et fonctions

### `season`

`id UUID PK`, `name VARCHAR(20) UNIQUE`, `start_date DATE`, `end_date DATE`, `status VARCHAR(20)` (`PREPARATION`, `INTERSEASON`, `ACTIVE`, `ARCHIVED`), `created_at TIMESTAMPTZ`, `updated_at TIMESTAMPTZ`.

- **Au plus une** saison `ACTIVE` (index unique partiel PostgreSQL `uq_season_single_active` sur `((true)) WHERE status = 'ACTIVE'`), avec contrainte `CHECK (start_date < end_date)`.
- **Règle V1 d'activation :** activation atomique pilotée par un directeur (`POST /seasons/{seasonId}/activate`) avec confirmation explicite (`confirmReplaceActive: true`) si une autre saison est déjà `ACTIVE` (archivage préalable puis activation avec journalisation `AuditTrail`, sans suppression d'historique). Les formulaires présélectionnent **la saison active**, pas arbitrairement l'année civile.

### `team`

`id UUID PK`, `name VARCHAR(150)`, `description TEXT NULL`, `active BOOLEAN DEFAULT TRUE`, `created_at TIMESTAMPTZ`, `updated_at TIMESTAMPTZ`. Unicité insensible à la casse via index `UNIQUE (LOWER(name))` (`uq_team_name_lower`). Une équipe existe indépendamment des saisons. Son nom n'est pas nécessairement la catégorie d'âge (ex. seniors féminines).

### `season_team`

`id UUID PK`, `season_id UUID FK`, `team_id UUID FK`, `birth_year_min SMALLINT NULL`, `birth_year_max SMALLINT NULL`, `active BOOLEAN DEFAULT TRUE`, `created_at TIMESTAMPTZ`, `updated_at TIMESTAMPTZ`, `UNIQUE(season_id, team_id)`. Contraintes PostgreSQL : bornes comprises dans `1900..2100` et `birth_year_min <= birth_year_max` lorsque les deux sont renseignées.

Si plusieurs équipes sont compatibles avec une année de naissance, le membre peut faire une demande de choix ; les responsables autorisés peuvent corriger l'affectation.

### `member_team_assignment`

`id UUID PK`, `member_id UUID FK`, `season_team_id UUID FK`, `start_date DATE`, `end_date DATE NULL`, `reason TEXT NULL` (validé pour le Lot 1B), `assigned_by UUID FK user_account`, `created_at TIMESTAMPTZ`. Historiser les transferts en **clôturant** l'affectation précédente, sans l'écraser. Règle nominale : une équipe principale à la fois pour un joueur dans la saison ; les cas d'exception passent par une demande/validation métier.

### `team_change_request`

`id UUID PK`, `member_id UUID FK`, `from_season_team_id UUID NULL`, `to_season_team_id UUID FK`, `status VARCHAR(20)` (`PENDING`, `APPROVED`, `REJECTED`), `requested_by UUID FK user_account`, `reviewed_by UUID NULL`, `created_at`, `reviewed_at`. Les directeurs et secrétaires peuvent changer directement l'affectation sans demande.

### `club_function` et `member_function_assignment`

- `club_function(id UUID PK, name VARCHAR(100), description TEXT NULL, active BOOLEAN DEFAULT TRUE, created_at TIMESTAMPTZ, updated_at TIMESTAMPTZ)` avec index d'unicité insensible à la casse `UNIQUE (LOWER(name))` (`uq_club_function_name_lower`) ; liste **créable/modifiable par les directeurs**.
- `member_function_assignment(id UUID PK, member_id UUID FK, function_id UUID FK, season_id UUID FK, season_team_id UUID NULL FK, start_date DATE, end_date DATE NULL, assigned_by UUID FK user_account)`.
- La fonction peut ne pas être liée à une équipe (bénévole, secrétaire, etc.). **Seuls les directeurs** créent, attribuent et retirent les fonctions. Une même personne peut cumuler joueur/entraîneur/bénévole ; les dotations sont ciblées séparément.

## 6. Intersaison, inscriptions et licences

### `renewal_campaign`

`id UUID PK`, `season_id UUID FK`, `starts_at TIMESTAMPTZ`, `ends_at TIMESTAMPTZ`, `status VARCHAR(20)` (`DRAFT`, `OPEN`, `CLOSED`), `created_by UUID FK user_account`.

### `renewal_response`

`id UUID PK`, `campaign_id UUID FK`, `member_id UUID FK`, `response VARCHAR(20)` (`STAY`, `LEAVE`, `UNDECIDED`), `responded_at TIMESTAMPTZ`, `recorded_by UUID FK user_account`, `UNIQUE(campaign_id, member_id)`.

**Sans réponse = absence de ligne**. La réponse peut changer pendant la période ouverte ; prévoir une trace des changements significatifs dans `audit_log` si nécessaire. Les secrétaires peuvent enregistrer une réponse reçue par téléphone. Les effectifs prévisionnels sont calculés par équipe, sans transférer aux entraîneurs de données financières.

### `season_registration`

`id UUID PK`, `member_id UUID FK`, `season_id UUID FK`, `status VARCHAR(20)` (`NOT_STARTED` si matérialisé, `IN_PROGRESS`, `TO_REVIEW`, `VALIDATED`, `REJECTED`), `information_confirmed_at TIMESTAMPTZ NULL`, `validated_by UUID NULL FK user_account`, `created_at`, `updated_at`, `UNIQUE(member_id, season_id)`.

- Nouvelle personne inconnue : vérification administrative **bloquante** avant les fonctionnalités d'adhérent.
- Membre déjà connu et identité vérifiée : accès non bloquant pour renouveler, informations préremplies puis confirmation annuelle explicite.
- Inscription et licence FFR **ne doivent pas** partager leur statut.

### `ffr_license`

`id UUID PK`, `season_registration_id UUID UNIQUE FK`, `status VARCHAR(20)` (valeurs métier proposées : `TO_COMPLETE`, `PENDING`, `VALIDATED`, `INCOMPLETE`, `REJECTED`), `updated_by UUID NULL FK user_account`, `updated_at TIMESTAMPTZ`, `comment TEXT NULL` (utiliser avec parcimonie). Un seul dossier pour une inscription joueur/saison dans la V1 ; ne pas créer plusieurs dossiers au seul motif de fonctions sportives multiples. **Aucune synchronisation FFR automatique prévue**.

Les champs nécessaires à la constitution d'un dossier FFR doivent être confirmés sur les formulaires réels du club ; les données personnelles spécifiques pourront relever d'une table complémentaire `member_registration_details` à définir après inventaire, plutôt que d'ajouter sans discernement de nombreux champs à `member`.

## 7. Tarifs, réductions et paiements

> Les montants utilisent des **centimes**, et le solde est un **calcul**, non un champ libre modifié par l'interface.

### `license_tariff`

`id UUID PK`, `season_team_id UUID FK`, `amount_cents BIGINT`, `currency CHAR(3) DEFAULT 'EUR'`, `effective_from DATE NULL`, `effective_to DATE NULL`, `created_by UUID FK user_account`, `created_at`. `CHECK(amount_cents >= 0)`.

Tarif standard **par équipe et saison**, avec possibilité de périodes tarifaires ; éviter des périodes contradictoires pour une même équipe (exclusion ou contrôle applicatif transactionnel). Les directeurs administrent les tarifs.

### `license_charge`

`id UUID PK`, `season_registration_id UUID UNIQUE FK`, `tariff_id UUID NULL FK`, `base_amount_cents BIGINT`, `currency CHAR(3)`, `created_at`, `updated_at`.

`base_amount_cents` est un **instantané** du tarif appliqué au moment du calcul initial ; les modifications ultérieures passent par ajustements tracés. Le dossier FFR et le montant à payer sont indépendants : le paiement peut précéder la validation FFR.

### `discount_application`

`id UUID PK`, `license_charge_id UUID FK`, `mode VARCHAR(10)` (`FIXED`, `PERCENT`), `value NUMERIC(10,2)`, `applied_amount_cents BIGINT`, `reason TEXT NULL`, `applied_by UUID FK user_account`, `applied_at TIMESTAMPTZ`, `revoked_at TIMESTAMPTZ NULL`.

Les critères (âge, équipe, sélection individuelle) servent à **filtrer les bénéficiaires** avant confirmation d'application ; ils ne déclenchent pas une réduction automatique sur les nouvelles inscriptions. **Seuls les directeurs** peuvent appliquer ou retirer des réductions. Le cumul peut être autorisé tant que le montant dû ne descend pas sous zéro (pourcentage : politique d'arrondi à confirmer).

### `payment`

`id UUID PK`, `license_charge_id UUID FK`, `amount_cents BIGINT CHECK(amount_cents > 0)`, `currency CHAR(3)`, `method VARCHAR(30)` (`ONLINE`, `CASH`, `CHECK`, `TRANSFER`, `OTHER`), `status VARCHAR(20)` (`PENDING`, `CONFIRMED`, `FAILED`, `CANCELLED`), `provider VARCHAR(50) NULL`, `provider_transaction_id VARCHAR(255) NULL`, `recorded_by UUID NULL FK user_account`, `paid_at TIMESTAMPTZ NULL`, `created_at TIMESTAMPTZ`.

Unicité `(provider, provider_transaction_id)` lorsqu'un identifiant fournisseur existe, pour éviter de comptabiliser deux fois une notification de paiement. Les secrétaires peuvent enregistrer les paiements **hors ligne** ; les corrections sont réservées aux directeurs. **Chaque licence est payée distinctement**, même pour deux enfants d'une famille.

### `financial_adjustment`

`id UUID PK`, `license_charge_id UUID FK`, `kind VARCHAR(30)` (`TARIFF_CORRECTION`, `PAYMENT_CORRECTION`, `EXTERNAL_REFUND`), `amount_cents BIGINT`, `reason TEXT`, `created_by UUID FK user_account`, `created_at TIMESTAMPTZ`, `related_payment_id UUID NULL FK payment`.

Une correction ne supprime pas le paiement initial ; elle doit être **traçable**. Les remboursements sont opérés hors site, puis enregistrés par un directeur si nécessaire. Le modèle exact de corrections et remboursements (montants signés / écritures de compensation) sera figé avant implémentation pour éviter le double comptage.

**Calcul de référence :**

- `montant_du = max(0, tarif_applique + ajustements_tarif - reductions_valides)` ;
- `net_encaisse = paiements_confirmes - remboursements_et_corrections_valides` ;
- `reste_a_payer = max(0, montant_du - net_encaisse)` ;
- `trop_percu = max(0, net_encaisse - montant_du)`.

Ne jamais compter un paiement `PENDING` ou `FAILED` comme encaissé. Générer un **justificatif PDF** par paiement confirmé (différent d'un reçu fiscal), avec identité, montant, date et référence. Les documents ne doivent pas exposer de données bancaires sensibles.

## 8. Catalogue, dotations et fournisseurs

### Catalogue commun

- `supplier(id UUID PK, name VARCHAR(150), contact_email VARCHAR(255), active BOOLEAN, sending_mode VARCHAR(20), threshold_amount_cents BIGINT NULL, cadence_days INTEGER NULL, estimated_min_days INTEGER NULL, estimated_max_days INTEGER NULL, created_at, updated_at)` ; vérifier seuils/délais positifs et `min <= max`.
- `product(id UUID PK, supplier_id UUID FK NOT NULL, name VARCHAR(200), description TEXT, availability VARCHAR(30), use_in_shop BOOLEAN, use_in_allocations BOOLEAN, image_ref TEXT NULL, created_at, updated_at)`. Disponibilités : `AVAILABLE`, `UNAVAILABLE`, `HIDDEN`.
- `product_variant(id UUID PK, product_id UUID FK, sku VARCHAR(100) NULL, label VARCHAR(100), size_code VARCHAR(50), sale_price_cents BIGINT NULL, active BOOLEAN, stock_tracking_enabled BOOLEAN DEFAULT FALSE, stock_qty INTEGER NULL)`.

**Une variante dépend d'un seul produit, et chaque produit dépend d'un seul fournisseur.** Le catalogue est partagé, mais les **processus** boutique et dotations sont indépendants. La gestion de stock est facultative ; ne pas bloquer les achats lorsque le suivi de stock est désactivé. Les valeurs de stock ont besoin de règles de réservation si cette option est activée (§12).

### Dotations

- `allocation_campaign(id UUID PK, season_id UUID FK, name VARCHAR(200), status VARCHAR(30), response_deadline TIMESTAMPTZ NULL, created_by UUID FK user_account, created_at, updated_at, ordered_at TIMESTAMPTZ NULL, source_campaign_id UUID NULL FK allocation_campaign)` ; états `DRAFT`, `COLLECTING`, `COLLECTED`, `ORDERING`, `DISTRIBUTING`, `COMPLETED`.
- `allocation_item(id UUID PK, campaign_id UUID FK, product_id UUID FK, quantity INTEGER NOT NULL DEFAULT 1 CHECK(quantity > 0))`.
- `allocation_target(id UUID PK, campaign_id UUID FK, target_type VARCHAR(20), season_team_id UUID NULL, function_id UUID NULL, member_id UUID NULL)` ; une cible = équipe, fonction ou membre **selon un seul type**, avec contrôle `CHECK` adapté.
- `allocation_beneficiary(id UUID PK, campaign_id UUID FK, member_id UUID FK, status VARCHAR(25), confirmed_at TIMESTAMPTZ NULL, ready_at TIMESTAMPTZ NULL, distributed_at TIMESTAMPTZ NULL, UNIQUE(campaign_id, member_id))`.
- `allocation_selection(id UUID PK, beneficiary_id UUID FK, allocation_item_id UUID FK, product_variant_id UUID FK, confirmed_at TIMESTAMPTZ NULL, UNIQUE(beneficiary_id, allocation_item_id))`.

Règles :

1. Une campagne peut viser **plusieurs équipes**, fonctions, et bénéficiaires sélectionnés individuellement. Les cibles sont résolues en bénéficiaires **uniques**.
2. Une campagne dupliquée reprend les articles/configurations **modifiables** et recalcule les membres de la saison ciblée ; l'original ne change pas.
3. Les tailles anciennes sont proposées mais ne valent **jamais confirmation** pour la nouvelle campagne.
4. Les membres modifient leurs tailles avant clôture ; après clôture, correction secrétaire **seulement si la commande n'est pas partie**.
5. La commande de dotation est **manuelle**. Les vues **globale** et **par équipe** sont des requêtes/agrégations sur les mêmes données.
6. Distribution **globale par bénéficiaire** : attendre la disponibilité de tous les articles, puis `READY` et `COLLECTED` ; pas de statut « remis » par article.
7. Éviter la mutation des articles/quantités après commande ; modifications de campagne ouverte avant commande = recalcul des réponses nécessaires et notifications ciblées.

### Boutique et commandes fournisseur

- `shopping_cart(id UUID PK, account_id UUID FK, updated_at TIMESTAMPTZ)` ; `cart_item(id UUID PK, cart_id UUID FK, variant_id UUID FK, quantity INTEGER CHECK(quantity>0), UNIQUE(cart_id, variant_id))`.
- `customer_order(id UUID PK, account_id UUID FK, order_number VARCHAR(50) UNIQUE, status VARCHAR(30), total_cents BIGINT, currency CHAR(3), delivery_window_start DATE NULL, delivery_window_end DATE NULL, created_at, paid_at TIMESTAMPTZ NULL, collected_at TIMESTAMPTZ NULL)`.
- `customer_order_item(id UUID PK, order_id UUID FK, variant_id UUID FK, product_name_snapshot VARCHAR(200), variant_snapshot VARCHAR(100), unit_price_cents BIGINT, quantity INTEGER, supplier_id_snapshot UUID FK supplier)` ; figer les libellés, prix et fournisseur à l'achat.
- `shop_payment(id UUID PK, order_id UUID FK, amount_cents BIGINT, status VARCHAR(20), provider VARCHAR(50), provider_transaction_id VARCHAR(255), created_at, confirmed_at TIMESTAMPTZ NULL)` ; paiement boutique distinct de `payment` (licence), à unifier uniquement si un véritable besoin apparaît.
- `supplier_order(id UUID PK, supplier_id UUID FK, status VARCHAR(25), mode VARCHAR(20), total_cents BIGINT NULL, prepared_at, approved_by UUID NULL, sent_at TIMESTAMPTZ NULL, received_at TIMESTAMPTZ NULL, external_reference VARCHAR(100) NULL)`.
- `supplier_order_item(id UUID PK, supplier_order_id UUID FK, variant_id UUID FK, quantity INTEGER, unit_cost_cents BIGINT NULL)`.
- `supplier_order_allocation(id UUID PK, supplier_order_item_id UUID FK, customer_order_item_id UUID FK, quantity INTEGER)` : quantités clients regroupées ; somme des allocations contrôlée pour éviter sur-approvisionnement ou double affectation.
- `order_status_event(id UUID PK, order_id UUID FK, status VARCHAR(30), actor_account_id UUID NULL, created_at, note TEXT NULL)` : historique de changements.

Cycle client simplifié : `PLACED` → `AWAITING_SUPPLIER` → `ORDERED_FROM_SUPPLIERS` → `RECEIVED_AT_CLUB` → `READY_FOR_PICKUP` → `COLLECTED` (avec `CANCELLATION_REQUESTED`, `CANCELLED` en branches contrôlées).

**Attention au cas multi-fournisseurs :** un statut global « commandé » signifie que **toutes les lignes** concernées ont été commandées. Le détail des lignes peut afficher les envois fournisseur partiels, sans bombarder le client d'emails. Une commande est `READY_FOR_PICKUP` seulement lorsque **tous** ses articles sont reçus.

Envoi fournisseur : selon `MANUAL` / `AUTOMATIC`, déclenchement si **seuil atteint OU échéance atteinte** quand les critères existent. Les événements d'envoi doivent être **idempotents**. Les coûts d'achat fournisseur sont à distinguer du prix de vente client ; préciser si le seuil concerne le coût d'achat ou les ventes avant implémentation (§12). Les dotations ne rejoignent **pas automatiquement** les commandes boutique.

Notifications client recommandées : achat confirmé ; tous articles envoyés aux fournisseurs ; commande prête au retrait. La fourchette de disponibilité doit être indiquée comme **estimative**, recalculée si les conditions changent.

## 9. Notifications, site public et audit

### Notifications

- `notification(id UUID PK, account_id UUID FK, type VARCHAR(50), title VARCHAR(200), body TEXT, read_at TIMESTAMPTZ NULL, created_at TIMESTAMPTZ, link_path TEXT NULL)`.
- `outbox_event(id UUID PK, event_type VARCHAR(100), payload_json JSONB, status VARCHAR(20), attempts INTEGER DEFAULT 0, next_attempt_at TIMESTAMPTZ NULL, created_at, processed_at TIMESTAMPTZ NULL)`.

L'**outbox** est une recommandation pour fiabiliser les emails et les notifications après transaction, pas une obligation de développer une plateforme de messagerie. Les relances groupées de licences et de tailles doivent être ciblées, personnalisables et limitées pour prévenir les envois en double.

### Site public

- `site_settings(id UUID PK, state VARCHAR(20) UNIQUE CHECK(state IN ('DRAFT', 'PUBLISHED')), club_name VARCHAR(150) NOT NULL, public_email VARCHAR(255) NULL, phone VARCHAR(40) NULL, address VARCHAR(300) NULL, introduction TEXT NULL, hero_image_ref VARCHAR(500) NULL, hero_image_alt VARCHAR(200) NULL, updated_by UUID NULL, published_at TIMESTAMPTZ NULL, updated_at TIMESTAMPTZ NOT NULL)` : configuration légère avec au plus deux lignes métier (`DRAFT` et `PUBLISHED`) ; contrainte `CHECK` RGAA imposant `hero_image_alt` non vide lorsque `hero_image_ref` est renseigné.
- `news_post(id UUID PK, title VARCHAR(200) NOT NULL, summary VARCHAR(400) NULL, body TEXT NOT NULL, image_ref VARCHAR(500) NULL, image_alt VARCHAR(200) NULL, status VARCHAR(20) NOT NULL CHECK(status IN ('DRAFT', 'PUBLISHED', 'UNPUBLISHED')), published_at TIMESTAMPTZ NULL, created_by UUID NULL, created_at TIMESTAMPTZ NOT NULL, updated_at TIMESTAMPTZ NOT NULL)` : actualités simples (brouillon, publication, dépublication) ; contraintes `CHECK` (`status <> 'PUBLISHED' OR published_at IS NOT NULL`, et `image_alt` obligatoire si `image_ref` est renseigné) + index partiel `idx_news_post_public_feed (published_at DESC, created_at DESC) WHERE status = 'PUBLISHED'`.
- `partner(id UUID PK, name VARCHAR(150) NOT NULL, logo_ref VARCHAR(500) NULL, logo_alt VARCHAR(200) NULL, website_url VARCHAR(500) NULL, kind VARCHAR(30) NOT NULL CHECK(kind IN ('SPONSOR', 'SCHOOL_LABEL')), display_order INTEGER NOT NULL DEFAULT 0 CHECK(display_order >= 0), visible BOOLEAN NOT NULL DEFAULT TRUE, created_at TIMESTAMPTZ NOT NULL, updated_at TIMESTAMPTZ NOT NULL)` : sponsors et éléments de labellisation de l'école de rugby ; contrainte `CHECK` (`logo_alt` obligatoire si `logo_ref` est renseigné) + index partiel `idx_partner_visible_order (kind, display_order ASC, name ASC) WHERE visible = TRUE`.

Résultats sportifs automatiques : **optionnels**, sous réserve d'une source officielle utilisable ; aucune saisie manuelle de résultats imposée aux dirigeants.

### `audit_log`

`id UUID PK`, `actor_account_id UUID NULL`, `action VARCHAR(100)`, `entity_type VARCHAR(80)`, `entity_id UUID NULL`, `occurred_at TIMESTAMPTZ`, `metadata_json JSONB` (champs minimisés / pas de secrets).

Tracer notamment : validation de profil, changement de rôle/fonction, modification d'un rattachement familial, changement d'équipe, modifications financières, correction d'import et commandes fournisseur. L'historique est consultable discrètement sur les fiches ; pas de surcharge de l'interface.

## 10. Contraintes, requêtes et transactions critiques

| Cas | Garantie attendue |
|---|---|
| Connexion | Email de connexion unique insensible à la casse ; limitation des tentatives ; cookies de session sécurisés |
| Mineurs | Relation familiale vérifiée **avant** l'accès ; seules données nécessaires visibles selon rôle |
| Doublons | Pas de fusion automatique à partir de nom + date de naissance ; résolution explicite |
| Saison active | Au plus une ; création/préparation de la suivante possible |
| Inscription | `UNIQUE(member_id, season_id)` ; licence FFR distincte |
| Paiement | Webhook de paiement idempotent ; un échec ne réduit pas le solde |
| Correction | Historique financier append-only ; correction/reversement réservé directeur |
| Réduction | Vérification backend du rôle `DIRECTOR` ; montant final non négatif |
| Dotation | `UNIQUE(campaign_id, member_id)` ; remise globale après disponibilité complète |
| Produit | Un fournisseur par produit ; variantes liées au produit |
| Achat | Snapshots des prix/libellés pour l'historique ; paiement confirmé avant préparation |
| Commande fournisseur | Envoi idempotent, verrouillage transactionnel contre double déclenchement |
| Import | Prévisualisation, validation, compte rendu des erreurs, traitement cohérent et réexécutable |
| Suppression | Politique de rétention/anonymisation ; ne pas supprimer arbitrairement les historiques nécessaires |

### Index initialement envisagés

- `user_account(lower(email))` **unique** ; `(member_id)` unique.
- `member(lower(last_name), lower(first_name), birth_date)` **non unique** pour suggestion de rapprochement.
- `member_relationship(dependent_member_id, status)` et `(responsible_member_id, status)`.
- `season(status)` avec unique partiel sur `ACTIVE`.
- `season_team(season_id, team_id)` unique ; `member_team_assignment(member_id, season_team_id, end_date)`.
- `renewal_response(campaign_id, member_id)` unique ; `season_registration(member_id, season_id)` unique.
- `payment(license_charge_id, status, paid_at)` ; identifiants prestataire uniques sous condition.
- `allocation_beneficiary(campaign_id, member_id)` unique ; `allocation_selection(beneficiary_id, allocation_item_id)` unique.
- `customer_order(account_id, created_at DESC)` ; `customer_order(status, created_at)` ; `supplier_order(supplier_id, status, prepared_at)`.

Les index finaux devront être ajustés aux requêtes réelles ; **241 licenciés ne justifient pas de complexification prématurée**.

### Transactions à traiter comme opérations atomiques

1. Validation d'une inscription nouvelle + création/association du membre, sans exposition prématurée des données.
2. Rattachement de compte/parent avec vérification et gestion de liens déjà existants.
3. Affectation d'équipe : clôturer l'ancienne affectation et ouvrir la nouvelle.
4. Création d'une commande client payée, capture du prix et publication de l'événement correspondant.
5. Regroupement des lignes client par fournisseur, création de la commande fournisseur et marquage des quantités déjà affectées.
6. Enregistrement de paiement, correction, remboursement externe et recalcul des soldes.
7. Clôture de campagne de dotation avec gel des besoins destinés à la commande.

## 11. Autorisations principales (récapitulatif)

| Opération | Utilisateur autorisé | Secrétaire | Directeur |
|---|:---:|:---:|:---:|
| Gérer son compte et ses enfants autorisés | Oui | Selon liens | Selon liens + cadre administratif |
| Valider une inscription réellement nouvelle | Non | Oui | Oui |
| Contacter une nouvelle inscription / « marquer comme contacté » | Non | Oui | Oui |
| Changer l'équipe d'un membre | Demande | Oui | Oui |
| Créer une équipe / saison | Non | Non | Oui |
| Créer, attribuer ou retirer une fonction club | Non | **Non** | **Oui** |
| Consulter licences et paiements (dans son périmètre) | Personnels | Oui | Oui |
| Enregistrer un paiement hors ligne | Non | Oui | Oui |
| Modifier tarifs, appliquer réductions | Non | **Non** | **Oui** |
| Corriger paiement / enregistrer remboursement externe | Non | **Non** | **Oui** |
| Configurer une dotation | Non | Gestion opérationnelle limitée | Oui |
| Confirmer les tailles de sa dotation | Oui | Compléter après contact | Selon permissions |
| Créer un fournisseur / configurer son envoi | Non | Non par défaut | Oui |
| Valider une commande fournisseur | Non | Si délégation explicite | Oui |
| Modifier actualités, sponsors et accueil | Non | Non par défaut | Oui |

Les contrôles complets (champs sensibles, périmètres équipe, délégations boutique et fonctions spéciales) seront détaillés dans un document `ROLES_PERMISSIONS.md` avant implémentation.

## 12. Points encore ouverts — **ne pas inventer lors du développement**

1. **O-Kit :** audit du code final pour identifier les éléments réutilisables sans casser les frontières modulaires ; intégration précise non décidée.
2. **FFR :** liste officielle des champs demandés pour la licence et éventuelles contraintes de conservation ; récupération automatique des résultats non garantie.
3. **Paiement en ligne :** prestataire, méthode de réconciliation webhook, coûts/frais, gestion des remboursements boutique et justificatifs. Paiement en plusieurs fois = paiements successifs, **pas** échéancier de prélèvements automatiques.
4. **Règles financières :** arrondi des pourcentages, priorité en cas de tarifs périodiques chevauchants, nature exacte des écritures de correction/remboursement, traitement d'un trop-perçu.
5. **Commandes fournisseur :** format du mail/fichier, notion de seuil (prix d'achat ou valeur des commandes clients), condition de première échéance, gestion des échecs et de la confirmation de réception par fournisseur.
6. **Stocks :** suivi facultatif validé ; si activé, définir réservation, réapprovisionnement, survente, modifications manuelles.
7. **Saisons :** en V1, l'activation est manuelle et atomique par un directeur avec confirmation explicite (`confirmReplaceActive: true`) lorsqu'une saison active existe déjà ; une éventuelle automatisation à date reste ouverte pour une évolution ultérieure.
8. **Dotations :** définition précise de la commande « passée » (enregistrement manuel d'une date/référence), traitement des changements de bénéficiaires après clôture, produit sans taille.
9. **Inscription initiale :** fichiers Excel réels, qualité des identifiants de rapprochement et validation des invitations parent-enfant.
10. **Autorisations déléguées :** qui peut valider/enregistrer la distribution, réceptionner les commandes, gérer les annulations et rembourser la boutique.
11. **Données personnelles :** durées de conservation, base légale, procédure d'effacement, sauvegardes, habilitations et informations aux familles à définir avec le club.
12. **Terminologie UI :** `member` comme entité de données générale (y compris les parents non sportifs) ; ne pas confondre avec « licencié ».

## 13. Plan d'implémentation recommandé

1. **Conventions transverses :** environnement Docker Compose, PostgreSQL, Flyway, migrations initiales, Spring Security, UUID, erreurs API, contrats de tests ; validation conjointe Matteo/Théo.
2. **Fondations :** `member`, `user_account`, rôles, relations familiales, `season`, `team`, `season_team`.
3. **Gestion club :** affectations d'équipes/fonctions, inscriptions, import guidé, renouvellements.
4. **Finances :** tarifs, application de réductions directeur, paiements et justificatifs.
5. **Catalogue commun :** fournisseurs, produits, variantes, statut de visibilité.
6. **Dotations et boutique :** développements en parallèle **après** stabilisation du catalogue et des contrats partagés.
7. **Notifications, site public et audit :** intégration progressive, tests de bout en bout, déploiement et documentation.

### Règles de collaboration technique

- Un **propriétaire fonctionnel initial** par lot, modifications croisées possibles après coordination.
- Chaque changement du schéma partagé = migration Flyway versionnée, description de compatibilité et tests ; ne jamais modifier une migration déjà exécutée dans un environnement partagé.
- Lorsqu’un développeur découvre une ambiguïté métier, il doit la signaler dans une proposition/PR, **pas l’inventer**.
- Documentation de conception plus détaillée hors dépôt possible ; **ce document et les contrats d'API nécessaires à la compilation restent versionnés dans Git**.
- Avant fusion : build backend/frontend, tests pertinents, vérification migration sur base vierge, contrôle de permissions et revue de l'autre étudiant.

---

**Critère de validation de ce document :** Matteo et Théo confirment les frontières des modules, la liste des entités et les points à résoudre avant génération des premières migrations. Les détails d'implémentation encore ouverts ne sont pas des décisions fonctionnelles déjà approuvées.
