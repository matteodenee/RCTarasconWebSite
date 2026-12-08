# RC Tarascon — Conventions de développement et de collaboration

> **Version :** 0.3 — intégration des décisions bootstrap du 08/12/2026 ; versions correctives et compatibilité à vérifier au bootstrap  
> **Public :** Matteo, Théo, Codex et Antigravity  
> **Portée :** code, branches Git, tests, contrats, qualité et livraison. Ce document est **versionné dans le dépôt** ; les prompts personnels et le cahier des charges détaillé restent hors dépôt.

## 1. Références et ordre de résolution

À lire avec : [`ARCHITECTURE.md`](./ARCHITECTURE.md), [`MODELE_DONNEES.md`](./MODELE_DONNEES.md), [`API.md`](./API.md) [`ROADMAP.md`](./ROADMAP.md) et [`BOOTSTRAP_DECISIONS.md`](./BOOTSTRAP_DECISIONS.md).

- Les **décisions métier validées** dans les spécifications font autorité pour le comportement fonctionnel ; `MODELE_DONNEES.md` décrit le modèle cible, `API.md` propose les contrats REST, `ARCHITECTURE.md` fixe les frontières techniques et `ROADMAP.md` les priorités.
- Si deux documents se contredisent, **ne pas inventer une règle** : signaler le conflit dans la PR ou la tâche, proposer une résolution et obtenir un accord de l'équipe avant une modification transversale.
- Une convention décrite ici comme « proposée » n'est pas une décision irrévocable. Toute modification adoptée doit être reportée dans les documents affectés.
- **La simplicité pour les bénévoles non techniciens prime sur la sophistication de l'interface.**

## 2. Socle technique et langues

| Sujet | Convention |
|---|---|
| Frontend | React + TypeScript + Vite, Tailwind CSS ; Node 24 LTS, npm, responsive ; versions correctives figées au bootstrap |
| Backend | Java 21 LTS, Spring Boot 4.1.x, Maven, package `fr.rctarascon.platform` ; versions exactes testées et figées au bootstrap |
| Base | PostgreSQL 17, migrations Flyway `VYYYYMMDDHHMMSS__description.sql` (UTC) |
| Authentification | Spring Security, sessions sécurisées par cookie ; pas de Keycloak en V1 sauf décision explicite |
| API | REST JSON sous `/api/v1` ; contrat détaillé dans `API.md` |
| Source code | Identifiants, classes, variables et noms de fichiers techniques en **anglais** |
| Interface | Textes affichés aux utilisateurs en **français clair** |
| Documentation | Français (noms techniques en anglais) |
| Fuseau et dates | Stocker les instants en UTC ; afficher les dates/heures à l'utilisateur selon `Europe/Paris` |
| Argent | Centimes entiers **partout** : `BIGINT` PostgreSQL, `long` Java, JSON entier sous limites JS ; pas de `float`/`double` ni de `BigDecimal` métier |

Éviter l'introduction d'une deuxième stack (Node backend, ORM différent, microservice, autre SGBD) sans bénéfice mesurable et décision commune.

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
│   ├── BOOTSTRAP_DECISIONS.md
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

## 5. Conventions frontend (React + TypeScript)

- Préférer des composants fonctionnels typés ; éviter `any` sauf cas exceptionnel documenté.
- Organisation recommandée **par fonctionnalité** : composants, hooks, appels API, types et tests proches du module concerné ; composants génériques dans un espace partagé.
- Le frontend ne contient pas la logique d'autorisation de confiance : les droits affichés servent à l'ergonomie, le backend décide.
- Centraliser l'accès HTTP et gérer les cas `loading`, succès, formulaire invalide, accès refusé, erreur réseau et session expirée.
- Toujours afficher un retour clair pour une action qui écrit (enregistrer, payer, valider, envoyer une commande), et demander confirmation pour les opérations difficiles à annuler.
- Préserver les filtres lorsqu'un utilisateur passe du tableau de bord au détail puis revient à la liste.
- Accessibilité de base : navigation clavier, labels, erreurs associées aux champs, contrastes lisibles et états de focus.
- Éviter les écrans supplémentaires qui ajoutent du travail (par exemple **pas de tableau dédié de suivi des invitations** ; un état discret sur la fiche membre suffit).
- Les dotations et les commandes boutique restent deux parcours distincts, même si le catalogue est partagé.

## 6. Contrat API et compatibilité

- Base `/api/v1`, noms de ressources au pluriel et `kebab-case`, JSON UTF-8 ; identifiants UUID en chaînes, dates `YYYY-MM-DD`, instants ISO 8601 UTC.
- Respecter les enveloppes de pagination, codes de statut et formats d'erreur définis dans `API.md`. Pour la V1, utiliser `400` pour requête/validation invalide, `409` pour conflit métier/concurrence, pas de `422` ; générer OpenAPI avec springdoc-compatible Boot 4. Ne pas créer un second format de réponse sans accord.
- Documenter pour toute route : méthode, URL, autorisations, paramètres, DTO, erreurs, effet métier et exemple minimal.
- Pour une modification incompatible (nom de champ, enum, structure, endpoint), prévenir l'autre développeur **avant** de fusionner la PR. Mettre à jour `API.md`, clients React et tests dans le même lot ou coordonner des changements compatibles en deux étapes.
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

Les outils exacts (JUnit/Mockito/Testcontainers ; Vitest/Testing Library ; Playwright ; formatteurs/lint) sont des **propositions à figer au bootstrap**, avec leurs commandes documentées dans `README.md`. Les agents ne doivent pas déclarer « tests passés » sans fournir les commandes exécutées et leurs résultats. En cas d'impossibilité d'exécuter un test, indiquer clairement pourquoi.

**Exemples de scénarios à couvrir** : association parent/enfant avec vérification ; renouvellement saisonnier sans duplication ; changement d'équipe avec historique ; réduction appliquée uniquement par directeur ; paiements partiels et trop-perçu ; tailles de dotation à reconfirmer ; panier multi-fournisseurs et remise complète ; envoi fournisseur idempotent.

## 10. Git — stratégie de branches `main` / `dev` / fonctionnalités

**Stratégie validée pour le PFE :** `main` représente les versions stables ; `dev` est la branche d’intégration commune ; **aucun développement direct sur ces deux branches**. Chaque changement passe par une branche courte et une Pull Request (PR). Une branche appartient à une tâche, **pas** de manière permanente à Codex, Antigravity ou à un étudiant.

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

- Un nom de branche est court et descriptif, en minuscules et `kebab-case` : `feat/members-import` ; ne pas créer `matteo`, `theo`, `codex` ou `antigravity` comme branches permanentes.
- Au démarrage, après publication des documents sur `main`, créer `dev` depuis `main` et la publier. Définir les protections avant les développements parallèles.
- **La branche par défaut GitHub peut rester `main`.** L'important est que les PR des fonctionnalités ciblent **explicitement `dev`** ; ne pas changer la branche par défaut dans le seul but de forcer les PR vers `dev`.
- Le repo `docs/` est versionné ; `AGENTS.md` et les spécifications privées restent non suivis conformément au choix de l'équipe (règles `gitignore` vérifiées). Les contrats partagés utiles à compiler et tester doivent rester dans Git.

### 10.2 Cycle standard d'une fonctionnalité

1. Vérifier `git status`, `git branch --show-current` et les PR en cours. Ne jamais écraser des modifications non commités de l'autre étudiant ou agent.
2. Mettre à jour `dev` depuis `origin/dev`, puis **créer une nouvelle branche depuis cette version** : `git switch dev && git pull --ff-only origin dev && git switch -c feat/<sujet>`.
3. Développer une fonctionnalité de bout en bout, effectuer des commits intermédiaires atomiques, exécuter les tests adaptés, mettre à jour API/documentation/migrations si elles changent.
4. Pousser **uniquement sa branche** : `git push -u origin feat/<sujet>` ; ouvrir une PR **vers `dev`**, avec description, tests, captures utiles et risques connus.
5. Vérifier les contrôles CI et effectuer une revue croisée Matteo ↔ Théo. En cas de conflit, résoudre explicitement et relancer les tests.
6. Fusionner par **Squash and merge** vers `dev` après approbation et contrôles réussis, pour un historique d'intégration lisible. Supprimer la branche distante après fusion ; conserver l'historique de la PR.
7. Tester régulièrement les parcours transversaux sur `dev`. Quand un ensemble est stabilisé, ouvrir une PR **`dev` → `main`**, vérifier la CI et les tests de non-régression, puis fusionner et créer si utile un tag `v0.x.y`. Pour cette PR de release, préférer une fusion qui conserve les commits de `dev` plutôt qu'un squash massif ; garder les branches synchronisées après la release.

> Les agents ont l'autorisation de **committer et pousser leurs branches de fonctionnalités**. Ils ne poussent **jamais** directement sur `dev` ou `main`, ne fusionnent pas leurs PR sans l'accord prévu et ne désactivent pas les protections.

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
- Activer **Squash merge** pour les PR de fonctionnalités. Ne pas laisser un agent contourner ces règles ou auto-approuver sa PR.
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

- **Une seule personne ou un seul agent responsable par fonctionnalité à un instant donné.** Les interventions croisées sont possibles après coordination.
- Avant de modifier une API commune, une entité partagée, une permission globale, une configuration Docker ou une migration Flyway, prévenir l'autre étudiant et préciser le contrat ciblé.
- Pour Flyway, prévoir une **allocation coordonnée des versions**. Les deux agents ne doivent pas créer indépendamment un même numéro `V...`. Réserver ou renuméroter avant toute fusion ; ne jamais renommer une migration déjà appliquée dans un environnement partagé.
- Si `dev` a changé pendant le travail, synchroniser la branche de fonctionnalité **sans supprimer les changements locaux**, relancer les tests et résoudre les conflits avant PR.
- Ne jamais faire de `git reset --hard`, `git clean -fd`, suppression de branche ou rebase destructif sur du travail non sauvegardé sans accord explicite.

### 10.6 Règles des agents Codex / Antigravity

- Au début d'une session : lire `docs/CONVENTIONS.md`, `docs/ARCHITECTURE.md`, `docs/API.md`, `docs/MODELE_DONNEES.md` et la tâche attribuée ; vérifier branche active, état Git et PR ouvertes.
- Ne pas démarrer une tâche si un autre agent travaille déjà sur le même périmètre sans coordination.
- L'agent peut décider des détails d'implémentation dans son périmètre, exécuter les tests, corriger, committer, pousser sa branche et préparer une PR. Il **ne fusionne pas** sur `dev` / `main` sans la revue humaine prévue.
- En fin de tâche ou interruption : consigner branche, commits, travaux terminés/partiels, commandes de tests exécutées, conflits et prochaine action. Utiliser `git log` et le diff comme source de vérité, pas seulement la mémoire de conversation.
- Lors d'une reprise : inspecter les modifications déjà présentes et éviter de recommencer ou de dupliquer le travail.

## 11. Coordination des deux agents IA

- Une **fonctionnalité a un responsable initial**, mais l'autre étudiant peut intervenir après coordination. Éviter les modifications simultanées du même module ou de la même migration.
- Les agents partagent les **documents techniques versionnés** dans `docs/`, même si leurs instructions personnelles (`AGENTS.md` ou règles Antigravity) et le cahier des charges complet sont conservés hors Git.
- Un agent doit vérifier l'état courant du dépôt et lire les docs pertinentes **avant** de coder ; ne pas considérer son contexte précédent comme toujours à jour.
- En cloud, aucun accès implicite aux fichiers privés locaux. Les transmettre via un moyen adapté avant d'attendre leur application.
- En cas d'ambiguïté métier, produire une question et un choix recommandé plutôt qu'inventer ; continuer les sous-tâches indépendantes si possible.
- Les agents peuvent être très autonomes **sur le code de développement et leurs branches de fonctionnalité**, mais ils ne prennent pas seuls les décisions structurantes, les fusions vers `dev` / `main` ou les actions risquées en production.
- Aucun document d'instructions ne garantit une exécution continue ni la relance automatique d'un agent par un autre ; cela exige un orchestrateur ou une tâche programmée configurée séparément.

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

Un bilan doit s'appuyer sur `git log`, le diff et des résultats de tests, **pas uniquement sur la mémoire de l'agent**.

## 12. Critères d'acceptation et définition de « terminé »

Une fonctionnalité est « terminée » lorsque :

- Le parcours utilisateur prévu est accessible et compréhensible sur PC et téléphone.
- Le backend applique les droits, la validation et les règles métier.
- Le schéma, les migrations et les contrats sont cohérents avec les docs communes.
- Les erreurs et états limites prévisibles sont traités.
- Les tests pertinents ont été exécutés avec résultats consignés.
- La PR a été relue et fusionnée vers `dev` selon la stratégie `main` / `dev` ; une intégration stable a été vérifiée.
- Les impacts opérationnels sont documentés (configuration, emails, sauvegarde, dépendances) le cas échéant.

Une interface seulement dessinée, un endpoint sans connexion aux données, ou un test non exécuté **ne suffisent pas** à qualifier un lot comme terminé.

## 13. Environnements et exploitation

- **Local :** PostgreSQL + backend + frontend et service d'emails de test, orchestrés par Docker Compose lorsque pertinent.
- **Intégration/préproduction :** configuration proche de la production, jeu de données fictif, paiements en mode test, vérification des parcours critiques.
- **Production :** HTTPS, sauvegardes automatisées, procédure de restauration testée, journaux sobres, mises à jour de sécurité et surveillance minimale.
- Les scripts d'installation doivent être reproductibles par les deux étudiants et documentés. Ne pas dépendre exclusivement d'une machine personnelle ou d'une configuration non versionnée.
- Un budget d'exploitation définitif sera établi ultérieurement avec le club ; ne pas traiter l'estimation initiale comme un plafond garanti.

## 14. Points à figer au démarrage (7 décembre 2026)

- Versions Java/Spring Boot, Node/React, PostgreSQL et outils de build.
- Choix et commandes exactes des formatteurs, linters et frameworks de test.
- Stratégie de numérotation des migrations et de CI GitHub.
- Prestataire de paiement, contrat webhook et politique de remboursement enregistré.
- Fournisseur d'email, politique d'envoi et format de commande fournisseur.
- Résultat de l'audit O-Kit : code réutilisé et adaptations nécessaires.
- Modalités d'hébergement, sauvegardes, sécurité, conservation des données et vérification des exports.

**Règle générale :** on cherche une solution simple, sûre, explicable et maintenable pour le RCT, pas une complexité destinée uniquement à impressionner le jury.


## 13. Alignement technique et responsabilités transverses (08/12/2026)

Les versions retenues, l'ordre du bootstrap et les propriétaires des socles communs sont centralisés dans [`BOOTSTRAP_DECISIONS.md`](./BOOTSTRAP_DECISIONS.md). Codex seul prend la PR `feat/project-bootstrap` depuis `origin/dev`, pendant que Théo audite O-Kit.

Pour les montants, `BIGINT`/`long`/entiers JSON sous bornes JS sont la seule convention intermodules. Le socle `notifications` (outbox), le socle `audit` et l'interface `finance.PaymentGateway` appartiennent initialement à Matteo/Codex ; Théo les consomme depuis des interfaces publiques.

`docs/PROGRESS.md` est un index stable et les bilans sont répartis entre `docs/progress/matteo.md` et `docs/progress/theo.md`.
