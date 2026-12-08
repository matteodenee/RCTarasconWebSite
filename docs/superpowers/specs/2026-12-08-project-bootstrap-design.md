# Project Bootstrap Design

## Intent

Fournir le socle reproductible du monolithe modulaire RC Tarascon afin que Matteo et Théo puissent développer des parcours verticaux sans recréer l'infrastructure, les conventions API ou les contrats transverses. Le socle doit démarrer sur une machine ne disposant que de Docker, rester simple à expliquer, et empêcher les dépendances sauvages entre modules.

## Goals

- Backend Java 21 / Spring Boot 4.1.2 / Maven avec API sous `/api/v1`, santé Actuator, erreurs homogènes et OpenAPI en développement seulement.
- Frontend Node 24 / Next.js App Router 16.5.1 / React 19.3.1 / Tailwind CSS 4.3.5, page publique indexable et routes privées non indexables sans données personnelles mises en cache.
- PostgreSQL 17, Flyway, Mailpit et reverse proxy même origine dans Docker Compose.
- Frontières Spring Modulith 2.1.3 vérifiées automatiquement.
- Contrats minimaux possédés par Matteo/Codex : outbox persistante, audit et `PaymentGateway` sans prestataire réel.
- CI minimale, tests backend/frontend, lint, builds et documentation de lancement.

## Non-goals

- Aucun parcours d'authentification, membre, saison, paiement réel, boutique ou dotation.
- Aucun seed métier, compte ou donnée réelle.
- Aucun déploiement, email réel ou intégration de paiement.
- Aucun choix anticipé des règles métier encore ouvertes dans les spécifications.

## Constraints

- Branche `feat/project-bootstrap` issue de `origin/dev`, PR vers `dev`.
- Java 21, Spring Boot 4.1.x, Maven, Node 24, npm, PostgreSQL 17.
- UUID métier, centimes entiers, HTTP 400/409 et aucun HTTP 422 en V1.
- Un seul backend métier Spring Boot ; Next.js reste une couche de rendu.
- Secrets uniquement via variables d'environnement ; `.env.example` ne contient que des valeurs fictives.

## Runtime configuration

Le contrat local commun utilise `POSTGRES_DB`, `POSTGRES_USER` et `POSTGRES_PASSWORD` pour la base, `SPRING_PROFILES_ACTIVE` pour le profil backend, puis `BACKEND_PORT`, `FRONTEND_PORT`, `PROXY_PORT`, `MAILPIT_SMTP_PORT` et `MAILPIT_UI_PORT` pour les ports exposés. Le fichier `.env.example` fournit uniquement des valeurs locales fictives ; Compose injecte ces variables dans les services et aucun secret n'est compilé dans le frontend.

## Approaches considered

1. **Générateurs Spring Initializr et create-next-app sans contrôle.** Rapide, mais produit des choix et plages de versions implicites difficiles à auditer et une structure non alignée sur les modules du projet.
2. **Scaffold contrôlé et minimal, versions verrouillées.** Les manifestes, tests et configurations sont écrits explicitement, puis les lockfiles sont générés avec les runtimes cibles dans Docker. C'est l'approche retenue : elle rend les décisions visibles et reproductibles.
3. **Infrastructure d'abord, applications factices ensuite.** Réduit le code initial, mais ne prouve ni la modularité Java, ni le rendu Next.js, ni les builds de production ; rejeté car le bootstrap doit être réellement exécutable.

## Architecture

Le reverse proxy Nginx expose Next.js à la racine et route `/api/` vers le backend. Le backend utilise PostgreSQL via Flyway/JPA et publie sa santé par Actuator. Mailpit capte les emails de développement mais aucun envoi métier n'est encore implémenté.

Les packages directs sous `fr.rctarascon.platform` représentent les modules Spring Modulith. Les modules transverses `notifications`, `audit` et `finance` exposent uniquement des contrats minimaux. La première migration crée `outbox_event` et `audit_log`; aucun schéma métier ouvert n'est figé.

Le frontend rend l'accueil côté serveur avec métadonnées, sitemap et robots. Les routes de connexion et d'espace membre sont explicitement `noindex`; l'espace membre redirige vers la connexion tant que l'authentification n'existe pas, sans prétendre fournir une autorisation métier.

## Verification

- Maven : tests de contexte, santé, contrat d'erreurs et vérification Spring Modulith.
- Frontend : tests Vitest/Testing Library, lint et build Next.js.
- Infrastructure : `docker compose config`, démarrage des services, santé PostgreSQL/backend/frontend/proxy si l'environnement le permet.
- Diff : absence de secrets, données personnelles et fichiers générés inutiles.
