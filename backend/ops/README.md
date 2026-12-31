# Premier directeur et secours

Procédure **opérateur**, jamais exécutée au démarrage ni par Flyway. Aucun endpoint public,
compte partagé, mot de passe par défaut ou rôle TECH_ADMIN. Le script ne crée aucun compte,
ne valide pas de fiche et ne modifie ni email ni mot de passe.

## Avant toute exécution

1. Obtenir et conserver l'autorisation humaine du club dans un ticket sécurisé. Vérifier
   l'identité et l'UUID du compte par un canal indépendant : jamais sur la seule base du nom,
   de la naissance ou de l'email. La personne garde son compte personnel.
2. Le compte doit déjà être activé, son email vérifié et sa fiche ACTIVE/VERIFIED. Si ce
   préalable manque, **arrêter** : ne pas contourner les contrôles par une modification SQL
   improvisée. La validation secrétaire constitue un lot distinct.
3. Vérifier l'environnement et le nom de la base, le SHA déployé, les sauvegardes et la présence
   de la migration des rôles. Pour des données réelles/production, obtenir l'accord explicite
   avant toute opération. Utiliser un accès opérateur nominatif, temporaire et sécurisé ;
   ne pas ajouter de permissions au compte applicatif pour ce parcours.
4. Choisir `bootstrap` pour le premier directeur (refus si un directeur actif existe),
   ou `recovery` uniquement si les directeurs ne peuvent plus intervenir et que le ticket
   autorise le secours. Le script ne peut pas prouver cette indisponibilité humaine.

## Exécution contrôlée

Depuis un poste autorisé avec PostgreSQL 17 `psql`, configurer une connexion sécurisée via
un service libpq (`PGSERVICE`) ou un mécanisme approuvé. Ne pas mettre le mot de passe de
la base dans une commande, URL, fichier versionné ou capture de terminal.

```sh
psql -X --file=backend/ops/director-access.psql
```

Les quatre invites demandent l'UUID existant, le mode, la référence du ticket (3–100
caractères alphanumériques, `.`, `_`, `/`, `-`, sans donnée personnelle), puis la confirmation
exacte `GRANT DIRECTOR`. Aucune invite ne demande le mot de passe du membre.

Le script prend le même verrou DIRECTOR que les mutations applicatives, vérifie la cible,
ajoute uniquement DIRECTOR et conserve ses autres rôles. Attribution, audit et notifications
outbox partagent la transaction. L'opérateur de base et le ticket sont enregistrés ;
`actor_account_id` et `granted_by` restent nuls pour ne pas usurper un compte applicatif.
La cible et les directeurs existants sont informés. Une répétition pour un compte déjà
directeur ne crée ni attribution ni trace ni notification supplémentaire.

En cas d'erreur, `ON_ERROR_STOP` interrompt psql ; la transaction non validée est annulée à
la fermeture. Aucun `COMMIT` manuel pour « finir » une exécution en erreur. Les attentes de
verrou sont limitées à 10 secondes et les instructions à 30 secondes.

## Après exécution

- Vérifier l'audit `identity.roles.changed` pour l'UUID et le ticket, ainsi que l'outbox.
- Faire vérifier à la personne sa connexion habituelle et l'accès « Gérer les accès
  administratifs » ; ne pas demander ni partager son mot de passe. Les sessions existantes
  relisent les rôles à la requête suivante.
- Vérifier la livraison des notifications ; le SMTP est asynchrone, au moins une fois.
- Clore le ticket avec SHA, environnement, opérateur, résultat et preuves sans secrets.
  Révoquer l'accès opérateur temporaire.
- En secours, faire réexaminer par le club les anciens accès. Le script ne retire aucun rôle
  et ne désactive personne automatiquement. Les retraits se font ensuite dans l'interface
  avec la protection du dernier directeur. Ne pas utiliser une restauration globale comme
  annulation d'une attribution isolée.

Tests automatisés : `SessionAuthenticationTests` exécute le même SQL sur PostgreSQL 17
jetable (bootstrap, cible non validée, bootstrap refusé si directeur actif, secours autorisé,
référence obligatoire, idempotence et audit/outbox). Aucune opération réelle n'est effectuée.
