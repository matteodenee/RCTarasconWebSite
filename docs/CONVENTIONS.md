# RC Tarascon — Conventions de développement et de collaboration

> **Version :** 0.5 — proposition du 14/12/2026 : ajout numérique responsable ; socle du 08/12 conservé  
> **Public :** équipe de développement et contributeurs  
> **Portée :** code, branches Git, tests, contrats, qualité et livraison. Ce document est **versionné dans le dépôt** ; les instructions de travail individuelles restent hors dépôt.

## 1. Références et ordre de résolution

À lire avec : [`ARCHITECTURE.md`](./ARCHITECTURE.md), [`MODELE_DONNEES.md`](./MODELE_DONNEES.md), [`API.md`](./API.md), [`ROADMAP.md`](./ROADMAP.md) et [`PROGRESS.md`](./PROGRESS.md) et [`NUMERIQUE_RESPONSABLE.md`](./NUMERIQUE_RESPONSABLE.md).

- Les **décisions métier validées** dans les spécifications font autorité pour le comportement fonctionnel ; `MODELE_DONNEES.md` décrit le modèle cible, `API.md` propose les contrats REST, `ARCHITECTURE.md` fixe les frontières techniques et `ROADMAP.md` les priorités.
- Si deux documents se contredisent, **ne pas inventer une règle** : signaler le conflit dans la PR ou la tâche, proposer une résolution et obtenir un accord de l'équipe avant une modification transversale.
- Une convention décrite ici comme « proposée » n'est pas une décision irrévocable. Toute modification adoptée doit être reportée dans les documents affectés.
- **La simplicité pour les bénévoles non techniciens prime sur la sophistication de l'interface.**

## 2. Socle technique et langues

| Sujet | Convention |
|---|---|
| Frontend | Next.js App Router + React + TypeScript + Tailwind CSS ; Node 24 LTS, npm, responsive ; versions exactes figées au bootstrap |
| Backend | Java 21 LTS, Spring Boot 4.1.x, Maven, package `fr.rctarascon.platform` ; versions exactes testées et figées au bootstrap |
| Base | PostgreSQL 17, migrations Flyway `VYYYYMMDDHHMMSS__description.sql` (UTC) |
| Authentification | Spring Security, sessions sécurisées par cookie ; pas de Keycloak en V1 sauf décision explicite |
| API | REST JSON sous `/api/v1` ; contrat détaillé dans `API.md` |
| Source code | Identifiants, classes, variables et noms de fichiers techniques en **anglais** |
| Interface | Textes affichés aux utilisateurs en **français clair** |
| Documentation | Français (noms techniques en anglais) |
| Fuseau et dates | Stocker les instants en UTC ; afficher les dates/heures à l'utilisateur selon `Europe/Paris` |
| Argent | Centimes entiers **partout** : `BIGINT` PostgreSQL, `long` Java, JSON entier sous limites JS ; pas de `float`/`double` ni de `BigDecimal` métier |

Le serveur Node.js utilisé par Next.js sert exclusivement le rendu et l’interface. Éviter un **deuxième backend métier** (autre ORM, microservice ou SGBD) sans bénéfice mesurable et décision commune.

## 3. Organisation des dossiers

```text
rct-platform/
├── frontend/
├── backend/
│   └── src/main/resources/db/migration/
├── infra/
├── docs/
│   ├── MODELE_DONNEES.md
│   ├── ARCHITECTURE.md
│   ├── ROADMAP.md
│   ├── API.md
│   ├── CONVENTIONS.md
│   ├── NUMERIQUE_RESPONSABLE.md
│   ├── PROGRESS.md
│   └── progress/{matteo,theo}.md
├── .github/
│   └── pull_request_template.md
├── .gitignore
└── README.md
```

La structure interne précise se trouve dans `ARCHITECTURE.md`. Les modules métier visés sont `identity`, `members`, `organization`, `registrations`, `finance`, `catalog`, `allocations`, `shop`, `notifications` et `website` (voir `API.md`). **Ne pas créer une nouvelle variante de ces modules sans discuter du propriétaire des données et des API.**

## 4. Conventions backend (Spring Boot)

- Nommer les classes en `PascalCase`, méthodes et variables en `camelCase`, constantes en `UPPER_SNAKE_CASE`, packages Java en minuscules.
- Séparer l'entrée HTTP (`controller`, DTO et validation), les règles métier (`service`/domain), l'accès aux données (`repository`) et les intégrations externes ; ne pas multiplier les couches lorsqu'elles ne servent à rien.
- **Ne jamais exposer directement une entité JPA dans l'API.** Utiliser des DTO de requête et réponse explicites.
- Valider les champs à l'entrée, puis **revalider les règles métier et autorisations côté serveur**. Le contrôle visuel côté React ne constitue pas une protection.
- Utiliser des transactions sur les opérations multi-écritures ; ne pas déclencher des appels réseau longs au milieu d'une transaction SQL si une solution plus sûre existe.
- Prévoir des erreurs métiers explicites et stables, traitées par un gestionnaire global HTTP, sans stacktrace ni secrets exposés aux clients.
- Les interfaces entre modules ont un propriétaire. Éviter les accès directs aux repositories ou entités internes d'un autre module ; exposer une interface métier ciblée ou un événement interne documenté.
- Privilégier des fonctions lisibles, des noms descriptifs et des commentaires qui expliquent le **pourquoi**, plutôt que répéter le code.

## 5. Conventions frontend (Next.js App Router + React + TypeScript)

- Utiliser Next.js **App Router** ; préférer les composants serveur pour l’affichage public et les composants clients uniquement pour les interactions nécessaires (`use client`).
- Préférer des composants fonctionnels typés ; éviter `any` sauf cas exceptionnel documenté.
- Organisation recommandée **par fonctionnalité** : composants, hooks, appels API, types et tests proches du module concerné ; composants génériques dans un espace partagé.
- Le frontend ne contient pas la logique d'autorisation de confiance : les droits affichés servent à l'ergonomie, le backend décide.
- Centraliser l'accès HTTP et gérer les cas `loading`, succès, formulaire invalide, accès refusé, erreur réseau et session expirée.
- Toujours afficher un retour clair pour une action qui écrit (enregistrer, payer, valider, envoyer une commande), et demander confirmation pour les opérations difficiles à annuler.
- Préserver les filtres lorsqu'un utilisateur passe du tableau de bord au détail puis revient à la liste.
- Accessibilité dès la conception : appliquer les exigences et contrôles du §16 aux interfaces nouvelles ou modifiées.
- Éviter les écrans supplémentaires qui ajoutent du travail (par exemple **pas de tableau dédié de suivi des invitations** ; un état discret sur la fiche membre suffit).
- Les dotations et les commandes boutique restent deux parcours distincts, même si le catalogue est partagé.
- Les pages publiques utilisent des métadonnées SEO, des URL lisibles, un sitemap et une stratégie de révalidation documentée pour les actualités ; les pages privées ne doivent jamais être indexées.
- Ne pas mettre en cache publiquement le contenu personnalisé (session, membre, enfant, achat, paiement). Les décisions d’autorisation relèvent exclusivement de Spring Boot.
- L’API Spring Boot sous `/api/v1` reste la source de vérité ; pas de Server Actions/Route Handlers qui dupliquent ses règles métier. Préférer une même origine HTTPS via reverse proxy pour cookies et CSRF.
- Pour l’hébergement VPS, utiliser Next.js sous Node.js avec `output: standalone`, `next.config.ts`, Docker et un traitement explicite des assets `/_next/`. Les variables `NEXT_PUBLIC_*` ne doivent jamais contenir de secrets.
- Verrouiller Node 24 LTS, la version stable compatible de Next.js et les versions React/Tailwind au bootstrap (manifestes + `package-lock.json`), et vérifier les mises à jour de sécurité.

## 6. Contrat API et compatibilité

- Base `/api/v1`, noms de ressources au pluriel et `kebab-case`, JSON UTF-8 ; identifiants UUID en chaînes, dates `YYYY-MM-DD`, instants ISO 8601 UTC.
- Respecter les enveloppes de pagination, codes de statut et formats d'erreur définis dans `API.md`. Pour la V1, utiliser `400` pour requête/validation invalide, `409` pour conflit métier/concurrence, pas de `422` ; générer OpenAPI avec springdoc-compatible Boot 4. Ne pas créer un second format de réponse sans accord.
- Documenter pour toute route : méthode, URL, autorisations, paramètres, DTO, erreurs, effet métier et exemple minimal.
- Pour une modification incompatible (nom de champ, enum, structure, endpoint), prévenir l'autre développeur **avant** de fusionner la PR. Mettre à jour `API.md`, clients Next.js et tests dans le même lot ou coordonner des changements compatibles en deux étapes.
- Ne pas supposer qu'un ID fourni par le client autorise l'accès à un membre, un enfant ou une commande : vérifier la relation et les permissions.
- Utiliser des clés d'idempotence pour les opérations critiques prévues dans `API.md` : paiements, création de commandes, envois fournisseur. Mettre en place une déduplication persistante côté serveur.

## 7. Base de données et migrations

- Une **seule base PostgreSQL** pour le backend principal. Les propriétaires des tables et les relations suivent `MODELE_DONNEES.md`.
- Les modifications de schéma passent par **Flyway**, dans `backend/src/main/resources/db/migration/` ; nommage décidé `VYYYYMMDDHHMMSS__<description_en_snake_case>.sql` en UTC (ex. `V20261208150001__create_allocation_campaign.sql`). Vérifier collisions et migrations déjà appliquées avant PR ; un horodatage ne garantit pas l’unicité.
- **Ne jamais modifier une migration déjà exécutée dans un environnement partagé.** Ajouter une migration corrective.
- Éviter `hibernate.ddl-auto=update` en environnement partagé/production ; les migrations versionnées font foi.
- Créer les contraintes utiles en base : clés étrangères, unicités applicables, index nécessaires, interdiction des montants négatifs lorsque pertinent.
- Le rapprochement de doublons ne doit **jamais** fusionner automatiquement deux membres sur leur seul nom/date de naissance.
- Ne pas créer de données de test réelles du club dans les migrations ni dans Git. Utiliser des jeux **fictifs** et reproductibles.
- Une PR de migration doit expliquer les données existantes affectées, la compatibilité avec les anciennes versions et la stratégie de restauration.

## 8. Sécurité, paiements et données personnelles

- Aucun secret, `.env`, cookie, mot de passe, clé API, token d'invitation ou fichier contenant des données réelles de licenciés ne doit être commité.
- Fournir un `.env.example` avec **noms de variables et valeurs fictives seulement** ; conserver les vraies valeurs dans un coffre/gestionnaire adapté.
- Sessions par cookies sécurisés (`HttpOnly`, `Secure`, `SameSite` selon contexte) et protection CSRF pour les mutations ; éviter d'enregistrer un jeton de session dans `localStorage`.
- Les mots de passe doivent être hachés via un mécanisme adapté et éprouvé. Les liens de récupération/invitation sont courts, expirables et à usage unique ; ne pas les enregistrer dans les logs.
- Vérifier les droits par rôle **et par objet** (parent autorisé pour cet enfant, acheteur pour sa commande, directeur pour réduction/correction financière).
- Les réductions et modifications des fonctions club sont réservées aux **directeurs** ; les corrections de paiements aussi. Les secrétaires peuvent enregistrer des règlements hors ligne et suivre les dossiers.
- Un paiement ne réduit le solde d'une licence **qu'après confirmation fiable** ; enregistrer chaque opération et préserver son historique. Ne pas simuler un paiement réel en production.
- Pour les paiements en ligne, utiliser un prestataire agréé à choisir ; **ne jamais collecter ni stocker les données de carte bancaire dans l'application**.
- Minimiser les données personnelles, les exports et les logs ; appliquer les obligations de protection des mineurs et les règles de conservation à déterminer avec le club.
- Toute opération destructive sur données réelles, tout changement de production ou manipulation de secrets exige une validation humaine explicite.

## 9. Qualité, tests et automatisation

**Chaque fonctionnalité livrée doit comprendre**, selon sa nature :

1. Tests unitaires de ses règles métier et validations.
2. Tests backend d'intégration pour les requêtes PostgreSQL/migrations et permissions sensibles.
3. Tests frontend des interactions essentielles et des principaux états d'erreur.
4. Au moins un scénario de bout en bout pour les parcours critiques au niveau d'intégration pertinent.
5. Vérification du build et des outils de formatage/lint du projet.

Les outils exacts (JUnit/Mockito/Testcontainers ; Vitest/Testing Library ; Playwright ; formatteurs/lint) sont des **propositions à figer au bootstrap**, avec leurs commandes documentées dans `README.md`. Un test ne doit pas être déclaré « passé » sans préciser les commandes exécutées et leurs résultats. En cas d'impossibilité d'exécuter un test, indiquer clairement pourquoi.

**Exemples de scénarios à couvrir** : association parent/enfant avec vérification ; renouvellement saisonnier sans duplication ; changement d'équipe avec historique ; réduction appliquée uniquement par directeur ; paiements partiels et trop-perçu ; tailles de dotation à reconfirmer ; panier multi-fournisseurs et remise complète ; envoi fournisseur idempotent.

## 10. Git — stratégie de branches `main` / `dev` / fonctionnalités

**Stratégie validée pour le PFE :** `main` représente les versions stables ; `dev` est la branche d’intégration commune ; **aucun développement direct sur ces deux branches**. Chaque changement passe par une branche courte et une Pull Request (PR). Une branche appartient à une tâche, **pas** de manière permanente à un outil ou à un étudiant.

```text
main                         # version stable, démontrable ou livrable
  └── dev                    # intégration partagée
       ├── feat/authentication
       ├── feat/members-import
       ├── feat/seasons
       ├── feat/allocations
       ├── feat/shop
       ├── fix/license-balance
       └── docs/api-payment-contract
```

### 10.1 Rôle et origine des branches

| Branche | Contenu | Créée à partir de | Fusion vers |
|---|---|---|---|
| `main` | Versions validées et stables | — | — |
| `dev` | Fonctionnalités intégrées et testées ensemble | `main` à l'initialisation | `main` via PR de release |
| `feat/<sujet>` | Fonctionnalité ou lot cohérent | `dev` à jour | `dev` |
| `fix/<sujet>` | Correction ordinaire | `dev` à jour | `dev` |
| `docs/<sujet>` | Documentation partagée | `dev` à jour | `dev` |
| `refactor/<sujet>` | Refactorisation sans nouveau comportement | `dev` à jour | `dev` |
| `hotfix/<sujet>` | Correction urgente de la version stable | `main` à jour | `main`, puis report dans `dev` |

- Un nom de branche est court et descriptif, en minuscules et `kebab-case` : `feat/members-import` ; ne pas créer de branches personnelles permanentes.
- Au démarrage, après publication des documents sur `main`, créer `dev` depuis `main` et la publier. Définir les protections avant les développements parallèles.
- **La branche par défaut GitHub peut rester `main`.** L'important est que les PR des fonctionnalités ciblent **explicitement `dev`** ; ne pas changer la branche par défaut dans le seul but de forcer les PR vers `dev`.
- Les spécifications et les contrats techniques nécessaires au développement sont versionnés dans `docs/`. Les configurations personnelles, informations confidentielles et secrets restent hors du dépôt.

### 10.2 Cycle standard d'une fonctionnalité

1. Vérifier `git status`, `git branch --show-current` et les PR en cours. Ne jamais écraser des modifications non commités d’un autre contributeur.
2. Mettre à jour `dev` depuis `origin/dev`, puis **créer une nouvelle branche depuis cette version** : `git switch dev && git pull --ff-only origin dev && git switch -c feat/<sujet>`.
3. Développer une fonctionnalité de bout en bout, effectuer des commits intermédiaires atomiques, exécuter les tests adaptés, mettre à jour API/documentation/migrations si elles changent.
4. Pousser **uniquement sa branche** : `git push -u origin feat/<sujet>` ; ouvrir une PR **vers `dev`**, avec description, tests, captures utiles et risques connus.
5. Vérifier les contrôles CI et effectuer une revue croisée Matteo ↔ Théo. En cas de conflit, résoudre explicitement et relancer les tests.
6. Fusionner par **Squash and merge** vers `dev` après approbation et contrôles réussis, pour un historique d'intégration lisible. Supprimer la branche distante après fusion ; conserver l'historique de la PR.
7. Tester régulièrement les parcours transversaux sur `dev`. Quand un ensemble est stabilisé, ouvrir une PR **`dev` → `main`**, vérifier la CI et les tests de non-régression, puis fusionner et créer si utile un tag `v0.x.y`. Pour cette PR de release, préférer une fusion qui conserve les commits de `dev` plutôt qu'un squash massif ; garder les branches synchronisées après la release.

> Les contributeurs peuvent **committer et pousser leurs branches de fonctionnalités**. Aucun push direct sur `dev` ou `main`, ni fusion sans la revue prévue, ni contournement des protections.

### 10.3 Format et qualité des commits

Format **Conventional Commits** : `type(scope): description`, en anglais, impératif ou formulation concise. Types courants : `feat`, `fix`, `docs`, `refactor`, `test`, `chore`, `build`, `ci`, `perf`.

Exemples :

```text
feat(auth): add password reset flow
feat(allocations): support multi-team campaigns
fix(finance): prevent duplicate payment credit
docs(api): clarify supplier order status
ci: add backend test workflow
```

- Un commit correspond à un changement cohérent ; ne pas mélanger code généré inutile, secrets, données réelles ou modifications indépendantes.
- Pas de `git add .` aveugle sans inspection préalable : consulter `git status` et `git diff --stat` ; ne sélectionner que les fichiers liés à la tâche.
- Ne pas réécrire l'historique partagé de `dev` / `main` (`push --force` interdit). Éviter les `force-push` sur toute branche partagée ; si nécessaire sur une branche personnelle, demander confirmation.
- Le message du commit de squash est lui aussi au format Conventional Commits pour que l'historique de `dev` reste homogène.

### 10.4 Pull Requests et protections GitHub

**Paramètres GitHub recommandés sur `main` et `dev`** (à appliquer selon les possibilités du dépôt) :

- Interdire les pushes directs et les suppressions de branches protégées ; exiger une PR.
- Exiger **au moins une approbation de l'autre étudiant**. Si les limites du plan ou la taille de l'équipe empêchent une règle automatique, appliquer la revue manuellement et le signaler dans la PR.
- Exiger des vérifications CI (build, tests, lint) avant la fusion ; configurer ces statuts lorsque les workflows existent.
- Rejeter les conversations non résolues et éviter les fusions avec conflits.
- Activer **Squash merge** pour les PR de fonctionnalités. Les règles de validation s’appliquent à tous les contributeurs ; aucune auto-approbation ne remplace la revue croisée.
- Envisager de désactiver les fusions classiques pour les branches de fonctionnalités si cela ne gêne pas les PR de release ; sinon préciser le mode de fusion dans le titre/description de PR.

**Modèle minimal de PR :**

```markdown
## Contexte et besoin
Règle métier / ticket lié : ...

## Modifications
- ...

## Contrats partagés
- API modifiée ? ...
- Migrations Flyway ajoutées ? ...
- Documentation mise à jour ? ...
- Impact sur le module de l'autre développeur ? ...

## Validation
- Tests (commandes + résultats) : ...
- Vérification UI : ...
- Captures si changement visible : ...

## Risques et points ouverts
- ...
```

### 10.5 Coordination des branches et migrations

- **Un seul responsable par fonctionnalité à un instant donné.** Les interventions croisées sont possibles après coordination.
- Avant de modifier une API commune, une entité partagée, une permission globale, une configuration Docker ou une migration Flyway, prévenir l'autre étudiant et préciser le contrat ciblé.
- Pour Flyway, prévoir une **allocation coordonnée des versions**. Deux contributeurs ne doivent pas créer le même identifiant `V...`. Réserver ou renuméroter avant toute fusion ; ne jamais renommer une migration déjà appliquée dans un environnement partagé.
- Si `dev` a changé pendant le travail, synchroniser la branche de fonctionnalité **sans supprimer les changements locaux**, relancer les tests et résoudre les conflits avant PR.
- Ne jamais faire de `git reset --hard`, `git clean -fd`, suppression de branche ou rebase destructif sur du travail non sauvegardé sans accord explicite.

### 10.6 Règles de réalisation et de revue

- Au début d'un lot, consulter les spécifications, la branche active, l'état Git et les PR ouvertes.
- Ne pas intervenir simultanément sur un même périmètre sans coordination.
- Les détails d'implémentation peuvent être décidés dans le périmètre attribué, puis testés et commités sur une branche dédiée. Les fusions vers `dev` ou `main` exigent une revue croisée.
- À chaque lot ou interruption, consigner le travail livré, les tests réellement exécutés, les contrats impactés et la prochaine action.
- Lors d'une reprise, inspecter l'historique Git et les modifications existantes avant de reprendre le travail.

## 11. Coordination du développement

- Une **fonctionnalité a un responsable initial**, mais un autre contributeur peut intervenir après coordination.
- Les documents partagés dans `docs/` constituent la référence technique commune.
- Les comptes rendus s'appuient sur les commits, les PR et les tests, pas uniquement sur les échanges informels.
- Les décisions structurantes, les fusions et les opérations sensibles en production nécessitent un accord des responsables du projet.
- Chaque changement de contrat entre modules doit être annoncé et documenté avant intégration.

### Bilan reproductible d'un lot

```markdown
# Bilan — <lot> — <date>
Branche : ...
Commit de départ : ...
Commit actuel : ...
Fonctionnalités terminées : ...
Fonctionnalités partielles : ...
Fichiers / migrations / API touchés : ...
Tests exécutés (commandes + résultats) : ...
Problèmes connus : ...
Décisions à valider : ...
Prochaine tâche recommandée : ...
```

Un bilan doit s'appuyer sur `git log`, le diff et des résultats de tests, **pas uniquement sur un compte rendu non vérifiable**.

## 12. Critères d'acceptation et définition de « terminé »

Une fonctionnalité est « terminée » lorsque :

- Le parcours utilisateur prévu est accessible et compréhensible sur PC et téléphone.
- Le backend applique les droits, la validation et les règles métier.
- Le schéma, les migrations et les contrats sont cohérents avec les docs communes.
- Les erreurs et états limites prévisibles sont traités.
- Les tests pertinents ont été exécutés avec résultats consignés.
- La PR a été relue et fusionnée vers `dev` selon la stratégie `main` / `dev` ; une intégration stable a été vérifiée.
- Les impacts opérationnels sont documentés (configuration, emails, sauvegarde, dépendances) le cas échéant.
- Les contrôles pertinents du §16 sont réalisés ; aucun défaut bloquant connu d’accessibilité sur le parcours livré. Les limites restantes sont documentées et priorisées.

Une interface seulement dessinée, un endpoint sans connexion aux données, ou un test non exécuté **ne suffisent pas** à qualifier un lot comme terminé.

## 13. Environnements et exploitation

- **Local :** PostgreSQL + backend Spring Boot + frontend Next.js (serveur Node.js) et service d’emails de test, orchestrés par Docker Compose lorsque pertinent.
- **Intégration/préproduction :** configuration proche de la production, jeu de données fictif, paiements en mode test, vérification des parcours critiques.
- **Production :** HTTPS, sauvegardes automatisées, procédure de restauration testée, journaux sobres, mises à jour de sécurité et surveillance minimale.
- Les scripts d'installation doivent être reproductibles par les deux étudiants et documentés. Ne pas dépendre exclusivement d'une machine personnelle ou d'une configuration non versionnée.
- Un budget d'exploitation définitif sera établi ultérieurement avec le club ; ne pas traiter l'estimation initiale comme un plafond garanti.

## 14. Points à figer au démarrage (7 décembre 2026)

- Versions Java/Spring Boot, Node/Next.js/React/Tailwind, PostgreSQL et outils de build.
- Choix et commandes exactes des formatteurs, linters et frameworks de test.
- Stratégie de numérotation des migrations et de CI GitHub.
- Prestataire de paiement, contrat webhook et politique de remboursement enregistré.
- Fournisseur d'email, politique d'envoi et format de commande fournisseur.
- Résultat de l'audit O-Kit : code réutilisé et adaptations nécessaires.
- Modalités d'hébergement, sauvegardes, sécurité, conservation des données et vérification des exports.

**Règle générale :** on cherche une solution simple, sûre, explicable et maintenable pour le RCT, pas une complexité destinée uniquement à impressionner le jury.


## 15. Socles techniques transverses

- Les montants financiers sont échangés en centimes entiers (`BIGINT` en PostgreSQL, `long` en Java et entier JSON dans les limites de précision JavaScript) ; les calculs financiers ne reposent pas sur des flottants.
- Le module `notifications` met à disposition une outbox persistante et des interfaces d'envoi réutilisables par les fonctionnalités métier.
- Le module `audit` centralise les traces des actions sensibles ; les données personnelles ou secrets ne doivent pas être recopiés inutilement dans les journaux.
- L'interface `finance.PaymentGateway` constitue le contrat de paiement commun aux flux `finance` et `shop`. Les méthodes et événements sont définis avant leur usage intermodules.
- Les migrations Flyway utilisent le format UTC `VYYYYMMDDHHMMSS__description.sql` ; l'unicité est contrôlée lors de chaque PR. Une migration déjà exécutée dans un environnement partagé n'est pas réécrite.
- Le socle technique est initialisé dans une PR dédiée `feat/project-bootstrap` vers `dev`, et toute modification ultérieure passe par des PR thématiques.
- Le bootstrap doit fournir une page publique Next.js indexable, une page privée protégée sans fuite de cache, une route santé Spring Boot, une base Flyway vierge initialisable et une documentation de lancement reproductible.
- Les paramètres et versions effectives sont figés dans les fichiers de build et d'infrastructure du dépôt ; vérifier la compatibilité des dépendances lors de l'initialisation.


## 16. Numérique responsable — exigences transversales

### 16.1 Sobriété (RGESN)

- Justifier les fonctionnalités par les besoins du club ; éviter les fonctionnalités, services et dépendances sans utilité démontrée.
- Limiter JavaScript client, requêtes redondantes, polling, réponses API et traitements inutiles ; pagination adaptée au besoin, optimisation des requêtes et index après mesure si nécessaire.
- Dimensionner et compresser les images, charger les ressources hors écran à la demande lorsque pertinent ; éviter les médias en lecture automatique et les scripts tiers non nécessaires.
- Réutiliser les ressources publiques via un cache adapté ; ne jamais mettre en cache publiquement les données privées. Maintenir les garanties de sécurité, de confidentialité et de cohérence.
- Définir avec le club la conservation des données, exports, logs et sauvegardes ; aucune suppression contraire aux obligations métier ou légales. Dimensionner l’hébergement sur les mesures réelles.
- Privilégier des interfaces simples, utilisables sur appareils modestes et réseau limité ; documenter les arbitrages significatifs.

### 16.2 Accessibilité (RGAA)

- Viser WCAG AA et appliquer les critères RGAA pertinents sans déclarer une conformité globale non vérifiée.
- HTML sémantique, titres hiérarchisés, langue de page, navigation clavier complète, focus visible et ordre logique ; gérer le focus des dialogues et éviter les pièges clavier.
- Contrastes suffisants (viser 4,5:1 pour texte courant, 3:1 pour grand texte et composants concernés), ne jamais coder un statut uniquement par couleur.
- Labels explicites, instructions et erreurs associées aux champs, annonces accessibles des changements importants ; alternatives textuelles pertinentes, images décoratives ignorées.
- Respecter le zoom, le redimensionnement, le reflow et la préférence de réduction des animations ; vérifier les tableaux, menus, formulaires et documents téléchargeables concernés.
- Réutiliser des composants accessibles partagés. Préférer les éléments HTML natifs aux composants ARIA complexes.

### 16.3 Validation et preuves

- Pour chaque changement UI significatif : contrôles clavier, focus, formulaires, contraste et affichage responsive selon le périmètre ; tests automatisés ciblés (axe-core avec Playwright si compatible, lint JSX accessibilité si pertinent). Vérifier l’outillage existant avant ajout.
- Les contrôles automatisés ne remplacent pas les vérifications humaines RGAA ; ne pas masquer les violations pour obtenir une CI verte.
- Établir l’état initial RGESN avec le fichier officiel du cours, puis réévaluer sur un périmètre comparable. Évaluer l’accueil et les pages d’une unité fonctionnelle centrale avec WAVE en pré-évaluation et Ara sur au moins 25 critères.
- Conserver dates, SHA, périmètre, critères, preuves, résultats, limites et actions dans `NUMERIQUE_RESPONSABLE.md` ou ses annexes coordonnées. Données de test fictives uniquement.
- Préparer la restitution avant le 25 janvier 2027 ; actualiser les résultats sur la V1 finale si nécessaire. Suivre séparément l’usage IA des deux étudiants pour une estimation EcoLogits, sans publier de journaux privés ou de secrets.
