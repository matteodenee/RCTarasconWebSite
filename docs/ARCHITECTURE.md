# RC Tarascon — Architecture technique et conventions d'intégration

> **Version :** 0.1 — architecture cible de préparation du PFE  
> **Projet :** PFE RC Tarascon, 7 décembre 2026 – 12 février 2027  
> **Destinataires :** équipe de développement  
> **Statut :** monolithe modulaire **validé** par les deux étudiants ; choix d'implémentation détaillés proposés et à vérifier au démarrage.

## 1. Objet et références

Ce document décrit les composants, leurs responsabilités, leurs communications, les règles de collaboration et le déploiement envisagé. Il doit être lu avec [`MODELE_DONNEES.md`](./MODELE_DONNEES.md), qui fait autorité sur les entités, contraintes et décisions métier déjà validées. **En cas de contradiction, arrêter la tâche concernée et proposer une correction coordonnée** ; ne pas créer un second modèle concurrent.

**Objectif métier :** créer le premier site officiel du club et offrir aux ~241 licenciés du RC Tarascon, à leurs proches et aux bénévoles une plateforme web intuitive : site public, comptes familiaux, inscriptions et licences, paiements, dotations, boutique et administration. Les dotations et la boutique partagent un catalogue mais **leurs parcours restent indépendants**.

**Contrainte prioritaire :** les utilisateurs finaux n'ont pas de compétences informatiques spécifiques. L'interface doit minimiser la saisie, présenter les actions avec des mots simples et éviter les écrans de suivi inutiles.

### 1.1 Décisions prises vs choix proposés

| Sujet | État | Décision / hypothèse |
|---|---|---|
| Architecture applicative | **Validé Matteo + Théo** | Monolithe modulaire, un backend principal |
| Organisation du travail | **Validé** | Deux étudiants par fonctionnalités de bout en bout ; interventions croisées coordonnées |
| Backend / base | **Orientation retenue** | Spring Boot + PostgreSQL |
| Frontend | **Validé par les deux étudiants** | Next.js (App Router) + React + TypeScript + Tailwind CSS, responsive sur PC et téléphone |
| Authentification | **Orientation retenue** | Spring Security intégré ; pas de Keycloak en V1 sauf besoin découvert |
| Spring Modulith | **À confirmer** | Utilisation si compatible et utile pour vérifier les frontières |
| Déploiement | **Cible retenue** | Next.js sous Node.js + backend Spring Boot dans Docker Compose sur VPS, reverse proxy HTTPS |
| Paiement en ligne | **Prestataire non choisi** | Intégration par interface abstraite ; pas de carte stockée dans l'application |
| Boutique O-Kit | **Audit requis** | Réemploi sélectif du code terminé ; architecture microservices O-Kit non reprise par défaut |
| Notifications | **Fonction validée** | Email + notifications internes, système fiable d'envoi asynchrone |
| Hébergement / budget | **Non chiffré définitivement** | Devis complet ultérieur ; ne pas présenter 120 €/an comme une garantie |

## 2. Vue d'ensemble

```mermaid
flowchart TB
    B[Visiteur / adhérent / secrétaire / directeur]
    B --> RP[Reverse proxy / TLS]
    RP -->|Pages publiques et espace connecté| FE[Next.js App Router / React / TypeScript]
    RP -->|/api/v1| API[Spring Boot — monolithe modulaire]
    FE -->|API REST interne via proxy, pas de règles métier dupliquées| API
    API --> DB[(PostgreSQL)]
    API --> FS[Stockage d'images et documents]
    API --> SMTP[Service d'envoi d'emails]
    API --> PSP[Prestataire de paiement — à choisir]
    API --> JOB[Travaux planifiés internes]
```

Il ne doit exister **qu'un seul backend métier** pour la V1 : Spring Boot. Le serveur Node.js de Next.js sert uniquement le frontend (rendu des pages, chargement de données et routage) et ne doit pas introduire de logique métier ou de persistance concurrente. La base PostgreSQL, le reverse proxy et le service d'envoi d'emails sont des composants d'infrastructure, **pas** des microservices métier. L'envoi des emails et les traitements planifiés peuvent s'exécuter dans le même backend, avec une file persistée en base si nécessaire.

### 2.1 Pourquoi un monolithe modulaire ?

- **Charge réelle :** ~241 licenciés, plus parents et visiteurs ; pas de justification actuelle pour du dimensionnement horizontal par service. À vérifier par des tests de charge, pas par intuition seule.
- **Livraison :** environ dix semaines de développement à deux ; minimiser le temps consacré à la communication interservices et aux déploiements multiples.
- **Maintenance :** le club doit être autonome sur les opérations courantes, avec une exploitation technique simple et des interventions rares.
- **Cohérence métier :** inscriptions, tarifs, paiements et dotations utilisent des données liées ; les transactions et contrôles d'intégrité sont plus faciles dans une même application et une seule base.
- **Évolutivité :** le découpage en modules et interfaces permet de faire évoluer ou extraire un module si des besoins futurs le justifient.

**Ce choix n'implique pas que le monolithe est toujours plus rapide qu'un microservice.** Les temps de réponse dépendront des requêtes, de la conception du code, du cache, du réseau et de l'hébergement. La V1 doit être mesurée avant toute optimisation complexe.

## 3. Frontières des modules métier

Le nom de module dans cette section correspond au propriétaire logique des données décrit dans `MODELE_DONNEES.md`.

| Module | Possède / décide | Expose aux autres modules |
|---|---|---|
| `identity` | Comptes, sessions, rôles techniques, récupération d'accès | Identifiant du compte connecté et droits de haut niveau |
| `members` | Membres, liens familiaux, activation/invitations, imports | Profil minimal, accès autorisé à un enfant, statut de rattachement |
| `organization` | Saisons, équipes, affectations, fonctions du club | Saison active, équipes admissibles et rôles sportifs |
| `registrations` | Intentions d'intersaison, inscriptions, statut FFR manuel | Statut annuel d'un joueur, inscription vérifiée |
| `finance` | Tarifs, réductions (directeur), paiements de licence, justificatifs | Solde, état du paiement, références confirmées |
| `catalog` | Fournisseurs, produits, variantes, prix et visibilité | Informations des articles et fournisseur associé |
| `allocations` | Campagnes de dotation, tailles, bénéficiaires, distribution | Besoins globaux/par équipe et statut de remise |
| `shop` | Panier, commande, paiement boutique, approvisionnement, retrait | État de commande du compte acheteur et préparation fournisseur |
| `notifications` | Emails, notifications internes, tentatives d'envoi | Publier des événements de notification, relances et préférences |
| `website` | Accueil, actualités, sponsors, label école de rugby | Contenu public publié et prévisualisations |
| `audit` | Journal des opérations sensibles | Enregistrement et consultation filtrée d'événements |

### 3.1 Règles obligatoires de modularité

1. Un module **ne modifie pas les entités JPA/repositories** d'un autre module directement. Il passe par une **interface publique applicative** (par exemple `MemberDirectory`, `ActiveSeasonReader`, `CatalogReader`).
2. Les données qui appartiennent à un module ne doivent pas être dupliquées et mises à jour par un autre module. Les éventuels **snapshots historiques** (`customer_order_item`, prix de licence) sont des exceptions explicites.
3. Un service de domaine ne doit pas dépendre d'un contrôleur REST d'un autre module.
4. Ne pas créer de dépendances circulaires. Si un cas d'usage traverse plusieurs modules, choisir un service orchestrateur explicite ou un événement métier.
5. Les événements métier internes déclenchent les effets différés (emails, projections). Pour les mutations administratives sensibles, la trace d'audit et l'outbox sont enregistrées dans la transaction métier ; seul l'envoi est différé. La validation et le paiement doivent rester cohérents même si l'email échoue.
6. **Ne pas créer de microservice** et ne pas changer les frontières des modules sans validation des deux étudiants.
7. Éviter les accès transversaux directs aux tables. Les clés étrangères intermodules nécessaires à l'intégrité sont admises, mais **ne justifient pas** une dépendance applicative libre.

### 3.2 Dépendances conceptuelles autorisées

```mermaid
flowchart LR
    ID[identity] --> M[members]
    O[organization] --> M
    R[registrations] --> M
    R --> O
    F[finance] --> R
    A[allocations] --> O
    A --> M
    A --> C[catalog]
    S[shop] --> ID
    S --> C
    N[notifications] -.-> ID
    W[website]
    AU[audit]
```

**Lecture du diagramme :** les flèches indiquent un besoin fonctionnel de consultation/contrat, **pas nécessairement** un import de classes ou un accès direct à une table. Pour `notifications`, le sens d'appel peut être inversé par la publication d'événements, afin que le module notification ne devienne pas un point central de dépendances.

**Point de conception :** `identity` a besoin d'associer un compte à un membre, tandis que certains parcours de `members` doivent inviter un compte. Pour éviter le cycle `identity` ↔ `members`, les contrats publics seront définis dans une couche partagée minimale ou orchestrés par un cas d'usage d'onboarding. **À trancher avant le premier code.**

## 4. Structure du dépôt Git

```text
rct-platform/
├── README.md
├── .gitignore
├── .env.example
├── compose.yaml
├── frontend/
│   ├── src/
│   │   ├── app/                 # Next.js App Router : routes et layouts
│   │   │   ├── (public)/        # pages indexables du site public
│   │   │   ├── (member)/        # espace membre authentifié
│   │   │   └── admin/           # administration protégée
│   │   ├── features/            # modules fonctionnels UI
│   │   ├── shared/              # composants visuels transversaux
│   │   └── api/                 # clients HTTP typés / contrats Spring Boot
│   ├── public/                 # médias statiques non sensibles
│   ├── next.config.ts          # output standalone pour Docker
│   └── package-lock.json       # dépendances npm verrouillées
├── backend/
│   ├── src/main/java/<package-racine>/
│   │   ├── identity/
│   │   ├── members/
│   │   ├── organization/
│   │   ├── registrations/
│   │   ├── finance/
│   │   ├── catalog/
│   │   ├── allocations/
│   │   ├── shop/
│   │   ├── notifications/
│   │   ├── website/
│   │   ├── audit/
│   │   └── shared/             # transverses techniques minimaux
│   ├── src/main/resources/db/migration/
│   └── src/test/
├── infra/
│   ├── proxy/
│   ├── backup/
│   └── deploy/
└── docs/
    ├── MODELE_DONNEES.md
    ├── ARCHITECTURE.md
    ├── API.md                   # à produire
    ├── CONVENTIONS.md           # à produire
    └── ROADMAP.md               # à produire
```

Le dépôt peut démarrer avec uniquement `docs/`, `README.md` et la configuration Git ; les dossiers applicatifs seront créés au démarrage du développement. Ne pas ajouter des répertoires vides juste pour matérialiser le diagramme.

**Documentation hors dépôt :** les instructions personnelles de développement peuvent rester locales. En revanche, **toute règle indispensable pour reproduire le build, l’API ou les migrations** doit être versionnée.

## 5. Conventions backend Spring Boot

### 5.1 Organisation recommandée d'un module

```text
members/
├── api/              # interface publique et DTO partagés entre modules
├── application/      # cas d'usage et services applicatifs
├── domain/           # modèles métier, règles, événements
├── infrastructure/   # JPA, implémentations, adaptateurs externes
└── web/              # contrôleurs et DTO de l'API HTTP
```

Il s'agit d'une **convention proposée**, pas d'une obligation de multiplier les classes. Sur un module simple, préférer moins de couches si cela réduit le bruit sans compromettre les frontières.

### 5.2 API REST

- Base proposée `/api/v1` ; ressources en pluriel (`/members`, `/teams`, `/allocations`, `/shop/orders`).
- API JSON, conventions d'erreurs homogènes (`application/problem+json` ou contrat documenté), statuts HTTP cohérents et validation des entrées.
- Pagination, tri et filtres côté serveur pour les listes administratives ; ne pas charger toutes les données si une liste est destinée à grandir.
- Les endpoints de création d'une commande, confirmation d'un paiement et envoi fournisseur doivent être **idempotents** ou protégés contre la répétition.
- Ne pas exposer directement les entités JPA en JSON ; utiliser des DTO et limiter les données selon les permissions.
- Documenter les contrats d'API avec OpenAPI et conserver une spécification/export exploitable dans Git lorsque cela aide la coordination.
- Toute modification incompatible d'une API utilisée par l'autre étudiant doit être annoncée et revue avant fusion.

### 5.3 Accès aux données

- PostgreSQL comme base unique ; migrations **Flyway versionnées** dans `backend/src/main/resources/db/migration/`.
- **Ne jamais réécrire** une migration déjà exécutée dans un environnement partagé ; ajouter une migration corrective.
- Éviter `hibernate.ddl-auto=update` comme mécanisme de production : le schéma évolue par migrations explicites.
- UUID pour identifiants ; montants en centimes entiers ; timestamps UTC côté stockage (`TIMESTAMPTZ`), dates métiers en `DATE`.
- Utiliser des transactions de service pour les opérations critiques, avec contraintes SQL en complément des validations Java.
- Aucune migration sur des données de production sans revue humaine et sauvegarde.

## 6. Frontend Next.js / React / TypeScript

### 6.1 Navigation attendue

- **Site public :** accueil, actualités visibles, partenaires / label école de rugby, consultation du catalogue.
- **Compte connecté :** un espace unique s'adapte aux permissions ; compte personnel, enfants autorisés, inscriptions, dotations, achats.
- **Secrétariat :** tableau de bord avec indicateurs **cliquables**, listes filtrées, fiches, relances groupées, exports.
- **Direction :** équipes/saisons, membres/fonctions, licences/tarifs, dotations, boutique/fournisseurs, site public.

La boutique ne figure **pas** dans la fiche administrative du joueur : les achats sont liés au compte acheteur. Le site doit être utilisable sur téléphone et ordinateur sans application React Native dédiée.

### 6.2 Rendu, SEO, contenus et sécurité

- Utiliser **Next.js App Router** avec une organisation par routes publiques, espace connecté et administration. Préférer les composants serveur pour les pages publiques ; n’utiliser `use client` que lorsque l’interactivité l’exige.
- Prévoir le **référencement du site officiel** : métadonnées propres à chaque page, titres, descriptions, URL lisibles, `sitemap.xml`, `robots.txt` et images de partage adaptées. Ne jamais indexer les pages membre et administration.
- Pour les actualités et partenaires modifiables depuis l’administration, appliquer une stratégie de rendu et de révalidation documentée : les publications doivent devenir visibles sans nouvelle compilation du frontend. Ne pas traiter des informations de session comme du contenu public mis en cache.
- Les pages et données privées ne doivent pas être mises en cache ou générées comme pages publiques. Les contrôles d’accès doivent s’effectuer dans Spring Boot ; le frontend ne constitue pas un contrôle de sécurité.
- Ne pas créer de Server Actions ou de Route Handlers contenant des règles métier, ni une seconde base de données. Le backend Spring Boot est la source de vérité. Les Route Handlers, si nécessaires, restent de simples adaptateurs explicitement documentés.
- En développement comme en production, privilégier **la même origine publique** : `/` pour Next.js et `/api/v1` routé vers Spring Boot. Configurer cookies de session, attributs de sécurité et CSRF pour ce schéma ; éviter l’exposition des secrets au navigateur (variables `NEXT_PUBLIC_*`).
- Utiliser une version stable de Next.js compatible avec Node 24, **verrouillée au bootstrap** dans `package-lock.json`. Le rendu serveur nécessite un processus Node distinct ; utiliser `output: standalone` pour Docker.
- Conserver les données de `demo/` dans les environnements de test, jamais comme contenu public certifié ni comme données de production.

### 6.3 Règles d'ergonomie

- Libellés métier explicites ; ne pas afficher de termes techniques (`UUID`, `webhook`, `migration`) à un bénévole.
- Indicateurs du tableau de bord cliquables et ouvrant la vue déjà filtrée.
- Préremplir saison active, quantités de dotation à 1 et tailles historiques **à confirmer**.
- Prévoir recherche simple, sauvegarde explicite, erreurs compréhensibles, états de chargement et confirmations pour les actions sensibles.
- Actions avancées discrètes (audit, notes) : ne pas multiplier les menus de gestion.
- Accessibilité de base : navigation clavier, labels, contrastes et messages d'erreur lisibles.
- Les permissions masquent les actions non autorisées pour l'ergonomie, **mais** seule l'autorisation backend fait foi.

## 7. Authentification, sécurité et confidentialité

### 7.1 Authentification proposée

- Spring Security et comptes locaux, email unique comme identifiant de connexion ; gestion des sessions via **cookie Secure, HttpOnly et SameSite**, avec protection CSRF adaptée à l'architecture.
- Mots de passe stockés avec fonction de hachage forte et paramètres maintenus à jour ; jamais en clair.
- Confirmation d'adresse email ; lien à usage unique et à durée limitée pour mot de passe oublié / activation.
- Limitation des tentatives de connexion, réponses de récupération de compte qui ne révèlent pas l'existence d'un email, invalidation de sessions selon les opérations sensibles.
- Deux comptes directeurs initiaux créés via une procédure technique sûre ; **pas de mot de passe partagé** et aucune donnée de connexion par défaut publiée dans le dépôt.

### 7.2 Contrôle d'accès

- `USER`, `SECRETARY`, `DIRECTOR` sont des **rôles d'accès** ; `Joueur`, `Entraîneur`, `Bénévole` sont des **fonctions club** sans droits administratifs implicites.
- Accès à un enfant uniquement via un rattachement de responsable **vérifié** ; suppression d'un responsable validée par le secrétariat.
- La première inscription d'un membre inconnu nécessite une validation administrative avant les fonctionnalités réservées aux adhérents ; renouvellement connu et vérifié non bloquant.
- Changement d'équipe par secrétaire ou directeur ; attribution de fonctions, tarifs, réductions et corrections financières **réservés aux directeurs**.
- Accès secrétaire/directeur aux données limité au besoin métier ; journaux et exports sans informations inutiles.

### 7.3 Données sensibles

- Minimiser les données personnelles des mineurs et les accès ; ne jamais exposer dans les logs mots de passe, tokens, données de carte, secrets ou dossiers complets.
- Paiement en ligne délégué à un prestataire agréé ; ne pas collecter ni stocker les numéros complets de cartes bancaires.
- Références de paiement uniques, vérification des notifications serveur signées et idempotence ; paiements échoués non comptabilisés.
- Sauvegardes chiffrées/protégées, procédure de restauration testée, politique de conservation et suppression à définir avec le club.
- Les exemples et environnements de démonstration utilisent des données **fictives** ; pas de fichier Excel réel des adhérents dans Git.

## 8. Intégrations et traitements asynchrones

### 8.1 Paiements

- **Deux parcours métier séparés :** paiement d'une licence (possibilité de paiements successifs) et paiement d'une commande boutique (à la commande).
- L'intégration prestataire est encapsulée derrière une interface (`PaymentGateway`) et ne doit pas imposer son format au reste du métier.
- Enregistrer la commande/l'opération en attente, attendre la confirmation fiable du prestataire, puis produire un événement métier pour les notifications.
- Les remboursements de licence s'effectuent **hors site** ; un directeur enregistre l'ajustement. Les remboursements boutique restent à définir avec le club.
- Générer un justificatif PDF de paiement confirmé (pas automatiquement un reçu fiscal).

### 8.2 Envois email et notifications

- Éviter l'envoi direct bloquant dans une transaction utilisateur. Enregistrer un événement de notification dans une **outbox persistante** puis traiter ses tentatives avec reprise et déduplication.
- Notifications internes enregistrées et visibles sur le compte autorisé.
- Relances groupées : modèles personnalisables, aperçu avant envoi et déduplication des destinataires ; ne pas divulguer les adresses des autres familles.
- Boutique : confirmation d'achat, notification lorsque **toutes les lignes** sont commandées aux fournisseurs, notification lorsque **toutes les lignes** sont prêtes au retrait.
- Dotations : ouverture de campagne, collecte des tailles, relance ciblée ; anciennes tailles suggérées mais non confirmées automatiquement.

### 8.3 Commandes fournisseurs

- Fournisseur configurable : seuil et/ou cadence, déclenchement si **l'une** des conditions est satisfaite, envoi manuel ou automatique.
- En manuel : notification au responsable et validation ; en automatique : traitement planifié sécurisé.
- Protéger la génération et l'envoi contre la concurrence et les doubles envois (statuts, clés d'idempotence, verrou transactionnel et reprise contrôlée).
- Commandes boutique et dotations **ne sont pas fusionnées automatiquement** ; la secrétaire prépare séparément les commandes des dotations.
- Délai de réception affiché sous forme de **fourchette indicative**, révisable selon le fournisseur et la date réelle d'envoi.
- Format du mail et des pièces jointes fournisseur **à décider avec le club**.

## 9. Réutilisation du projet O-Kit

O-Kit utilise React / React Native, Spring Boot, PostgreSQL et une architecture microservices. Son code pourra être réemployé après autorisation des auteurs, déjà annoncée, et après inspection de la version finale.

**Audit avant intégration :**

1. Dresser la liste des fonctions effectivement finies et testées : catalogue, panier, commandes, paiement, etc.
2. Identifier les dépendances techniques entre microservices O-Kit (auth, produits, stock, paiement, événements).
3. Vérifier les bibliothèques, licences des dépendances et ressources graphiques réutilisées.
4. Évaluer le temps d'adaptation à l'authentification, aux DTO, au catalogue et à la base du RCT.
5. Reprendre uniquement le code utile au **module `shop` et/ou `catalog`**, avec tests de non-régression.

**Décision par défaut :** intégrer au monolithe. Une extraction en service indépendant exige une justification précise du coût de migration, de l'exploitation et de la tolérance aux pannes ; ce n'est pas l'architecture cible actuelle.

## 10. Stratégie de tests et critères de qualité

| Niveau | Exemples |
|---|---|
| Unitaires | Calcul des soldes, règles de réductions, critères d'éligibilité des équipes, transitions de statuts |
| Intégration PostgreSQL | Unicités, migrations, imports, transactions, rapprochement commandes fournisseur |
| Contrats/API | Réponses REST, validation d'entrées, permissions, erreurs homogènes |
| Interface | Formulaires, préremplissage, filtres cliquables, écrans d'erreur |
| End-to-end | Parent inscrit un enfant ; secrétaire valide ; licence payée en plusieurs fois ; dotation confirmée ; commande boutique et retrait |
| Sécurité | Accès interdit au profil d'un enfant non lié, rôle secrétaire incapable d'appliquer une réduction, protection CSRF et réinitialisation |
| Exploitation | Redémarrage, sauvegarde et restauration, reprise d'emails en échec, double notification prestataire |

**Definition of Done minimale pour une fonctionnalité :** comportement spécifié livré côté UI et backend si nécessaire ; contrôles d'accès ; migrations réexécutables sur base vierge ; tests pertinents passants ; erreurs affichées clairement ; documentation/contrats mis à jour ; revue Git par l'autre étudiant.

Les objectifs chiffrés de performances (latence, utilisateurs simultanés) devront être **mesurés et fixés** une fois un parcours V1 opérationnel. Ne pas inventer un SLA sans mesure.

## 11. Git et collaboration

### 11.1 Répartition initiale (proposition révisable)

| Domaine | Responsable initial |
|---|---|
| Authentification, membres/familles, inscriptions, finances | Matteo |
| Saisons/équipes, dotations, boutique O-Kit, fournisseurs, site public | Théo |
| Contrats partagés, sécurité transversale, intégration et déploiement | Revue conjointe |

Chaque étudiant peut intervenir sur l'ensemble du code **après coordination**. La responsabilité initiale ne constitue pas une exclusivité permanente.

### 11.2 Flux de travail

- `main` et `dev` protégées ; branches courtes créées depuis `origin/dev` (`feat/`, `fix/`, `docs/`, `refactor/`) ; PR vers `dev` avec revue croisée, CI et Squash & Merge. Promotion vers `main` seulement après validation.
- Pour une fonction traversant deux modules, convenir du contrat (`docs/API.md`, interfaces Java, DTO) **avant** de commencer les développements parallèles.
- Les changements de structure SQL partagée ne sont pas développés concurremment sans coordination ; migrations numérotées et ordonnées avec soin.
- Chaque développeur peut développer, tester, corriger et committer **sur sa branche dédiée**, sans pousser directement sur `dev` ou `main`.
- Ne pas réaliser d’actions destructives sur la production, la rotation de secrets, la suppression d'historiques financiers ou le changement de règles métier sans validation humaine.
- Lorsqu'une spécification est incomplète, conserver le point dans la PR / rapport ; ne pas inventer une règle irréversible.

### 11.3 Comptes rendus reproductibles

Après chaque lot, le responsable produit un récapitulatif **à partir de Git et des tests**, plutôt que de souvenirs informels :

```text
Module / objectif :
Commits depuis le dernier bilan :
Fonctionnalités terminées :
Fonctionnalités encore incomplètes :
Migrations et contrats API modifiés :
Tests exécutés et résultats :
Risques / régressions possibles :
Décisions humaines nécessaires :
Prochaine tâche recommandée :
```

Un identifiant de commit ou de tag de référence est conservé pour comparer deux bilans. Les reprises de développement s'appuient sur les commits, les PR et les comptes rendus versionnés ; aucun mécanisme de reprise automatique n'est présumé.

### 11.4 Documentation et informations confidentielles

Les documents techniques nécessaires au développement sont versionnés. Les fichiers de configuration individuelle, identifiants, secrets et données personnelles restent hors du dépôt. Les informations nécessaires au travail commun doivent être accessibles aux deux contributeurs.

## 12. Déploiement et exploitation

### 12.1 Environnements

- **Local :** Compose avec PostgreSQL, backend, frontend et service d'emails de test (aucun email réel par défaut).
- **Test / préproduction :** environnement proche de la production, jeu de données fictif, tests d'intégration et simulation des paiements.
- **Production :** proxy HTTPS, serveur Next.js Node.js (`standalone`) derrière proxy, backend Spring Boot sur `/api/v1`, PostgreSQL, stockage persistant et sauvegardes. Vérifier la révalidation des actualités, les en-têtes de cache, les cookies, le CSRF et la disponibilité des assets Next.js (`/_next/`).

### 12.2 Exploitation minimale

- Variables d'environnement pour la configuration ; `.env.example` versionné sans secrets, valeurs réelles exclues de Git.
- Vérifications de santé (`/actuator/health` ou équivalent), redémarrage contrôlé, logs sans données sensibles.
- Sauvegardes automatisées de la base **et des fichiers** ; stockage séparé du serveur et **test de restauration documenté**.
- Mises à jour de sécurité planifiées ; ne pas promettre « zéro maintenance » à vie.
- Versionner la configuration Compose, reverse proxy et scripts de déploiement, sans credentials.
- Établir le devis réel de domaine, VPS, emails, sauvegarde et frais prestataire **après** choix techniques et fournisseur.

### 12.3 Flux de déploiement proposé

```mermaid
flowchart LR
    PR[Pull Request + revue] --> CI[Tests et build]
    CI --> ST[Préproduction]
    ST --> QA[Validation parcours métier]
    QA --> BK[Sauvegarde préalable]
    BK --> DEP[Déploiement production]
    DEP --> MON[Contrôle de santé et journaux]
```

## 13. Décisions restant ouvertes — ne pas masquer

1. Version exacte de Java / Spring Boot, version Node et gestionnaire de paquets ; fixer au démarrage et verrouiller les dépendances.
2. Choix final de Spring Modulith après prototype de vérification des frontières.
3. Convention définitive de DTO/API et génération de clients typés consommés par Next.js ; vérifier `docs/API.md`.
4. Audit de la version finale O-Kit, périmètre et conditions du réemploi.
5. Prestataire de paiement, webhooks, justificatifs et politique de remboursement boutique.
6. Sources réelles FFR et champs de licence nécessaires ; pas de synchronisation automatique prévue.
7. Règles détaillées de clôture/activation des saisons, de tarifs chevauchants et de corrections financières : voir `MODELE_DONNEES.md`.
8. Nature du stockage des images/PDF, quotas et nettoyage des imports.
9. Fournisseur d'email, politique de relances, format fournisseur et gestion des échecs.
10. Autorisations déléguées pour la boutique, les réceptions, les distributions et les annulations.
11. Durées de conservation, bases légales, information des familles, procédures d'effacement RGPD.
12. Hébergement final, budget et niveau de disponibilité attendu par le club.

## 14. Ordre de lancement conseillé

1. **Synchroniser la documentation** : Matteo et Théo lisent et valident `MODELE_DONNEES.md` et ce document ; résoudre les contradictions.
2. **Initialiser le squelette** : Next.js App Router/React/TypeScript/Tailwind, Spring Boot, PostgreSQL, Compose, migrations Flyway, convention API, CI minimale.
3. **Livrer une première verticale complète** : connexion + compte + membre + gestion de droits + tests et base persistante.
4. **Stabiliser les fondations partagées** : saisons/équipes, rattachement parent-enfant et catalogue minimal, avant de paralléliser les dépendances.
5. **Développer les lots métier** : inscriptions et finances d'un côté, dotations et boutique de l'autre selon les contrats stabilisés.
6. **Intégrer progressivement** : notifications, site public, import, exports, parcours end-to-end, sécurisation et déploiement.
7. **Valider avec le club** : démonstrations régulières sur données fictives, prioriser les corrections, documenter le fonctionnement courant.

---

**Critères de validation de cette V0.1 :** les deux étudiants approuvent les frontières des modules, la structure du dépôt et les règles de coordination ; les décisions ouvertes restent visibles et ne sont pas interprétées comme déjà tranchées.
