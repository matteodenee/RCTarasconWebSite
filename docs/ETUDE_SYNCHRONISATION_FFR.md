# Étude de faisabilité — synchronisation des calendriers et résultats FFR

**Statut :** étude P3, sans implémentation

**Date :** 18 décembre 2026

**Périmètre testé :** RC Tarascon (`5273G`), qualification 2026-2027 `50104`, poule `72930`

## 1. Décision synthétique

La synchronisation est **techniquement faisable**, mais elle n'est **pas autorisable en production en l'état des informations publiques**.

- Mon Club House expose des pages publiques contenant les calendriers, résultats et classements, quelques endpoints JSON anonymes et, surtout, un export iCalendar officiel accessible depuis le bouton « Ajouter à mon calendrier ».
- Le flux `GET /ical/poule?id=72930` fournit proprement les 90 rencontres de la poule, leurs identifiants, dates, équipes, lieux et liens. Il ne contient ni scores ni classement.
- Les collections JSON détaillées utilisées par le site pour les rencontres et classements sont protégées : un appel anonyme retourne `403 FORBIDDEN`.
- Les pages publiques embarquent toutefois les mêmes données dans le rendu serveur Next.js. Un parseur est donc réalisable, comme le démontre le connecteur open source `scx_rugby_ffr`, mais il serait fragile face aux changements de rendu.
- Le fichier `robots.txt` interdit l'exploration automatisée des pages de matchs, calendriers et classements. Les CGU FFR encadrent en outre la reproduction et l'exploitation des bases de résultats, classements et calendriers.
- Aucun contrat public d'API, schéma versionné, quota, SLA ou licence de réutilisation spécifique à Mon Club House n'a été trouvé.

**Décision proposée :**

1. conserver cette fonction en P3 et ne pas interrompre les développements P1/P2 ;
2. utiliser l'export iCalendar officiel comme candidat prioritaire pour le calendrier, après confirmation du droit de republication sur le site RCT ;
3. demander à la FFR une autorisation écrite et, de préférence, un accès API documenté pour les scores et classements ;
4. préparer seulement un prototype hors production à partir du flux iCalendar et de réponses figées ;
5. conserver les matchs locaux comme source servie au site et la gestion manuelle comme solution toujours disponible.

Le statut de licence FFR des membres reste entièrement manuel : cette étude concerne uniquement les rencontres, résultats et classements publics.

## 2. Identifiants et navigation publique vérifiés

| Objet | Identifiant / URL |
|---|---|
| Club | code fédéral `5273G` |
| Page du club | [`/clubs/r-c-tarascon`](https://monclubhouse.ffr.fr/clubs/r-c-tarascon) |
| Saison | `30` — `2026-2027` |
| Qualification | `50104` |
| Poule du RC Tarascon | `72930` |
| Page de qualification | [`/qualification-50104/72930`](https://monclubhouse.ffr.fr/regionales/provence-alpes-cote-dazur/provence-alpes-cote-dazur-regionale-3-championnat-territorial/qualification-50104/72930) |
| Exemple de rencontre | [`/match/1594641`](https://monclubhouse.ffr.fr/regionales/provence-alpes-cote-dazur/provence-alpes-cote-dazur-regionale-3-championnat-territorial/match/1594641) |

La qualification `50104` comporte trois poules publiques (`72930`, `72931`, `72932`). L'identifiant de qualification seul ne suffit donc pas pour interroger un classement : il faut aussi connaître la poule.

## 3. Requêtes réseau et endpoints JSON

Le domaine API chargé par le site est :

```text
https://api-web.monclubhouse.ffr.fr
```

Deux familles d'endpoints doivent être distinguées.

### 3.1 Endpoints anonymes fonctionnels

Ces endpoints ont répondu sans cookie ni jeton lors du test du 17 décembre 2026.

| Requête | Usage observé | Cache HTTP observé | Limite pour le projet |
|---|---|---|---|
| `GET /monclub/saisons` | liste des saisons | `max-age=7200`, `s-maxage=14400` | pas de rencontres |
| `GET /monclub/saison` | saison courante | `max-age=7200`, `s-maxage=14400` | pas de filtre club |
| `GET /monclub/allmatches/{YYYY-MM-DD}` | rencontres nationales d'une date | `max-age=120`, `s-maxage=300` | réponse vide le jour du test ; pas d'API saison/club démontrée |
| `GET /monclub/live_full` | scores en direct | `max-age=60`, `s-maxage=90` | réponse vide hors rencontre en direct ; pas un calendrier |
| `GET /ical/poule?id={pouleId}` | export iCalendar officiel d'une poule | `max-age=300`, `s-maxage=600`, `ETag` | calendrier uniquement ; aucun score ni classement |

#### Export iCalendar officiel

Le bouton « Ajouter à mon calendrier » de la page de qualification pointe explicitement vers :

```http
GET https://api-web.monclubhouse.ffr.fr/ical/poule?id=72930
Accept: text/calendar
```

La réponse testée le 18 décembre 2026 est publique, sans cookie ni jeton, et contient :

- `Content-Type: text/calendar; charset=utf-8` ;
- `PRODID:-//FFR-MonClubHouse//FR` ;
- `REFRESH-INTERVAL;VALUE=DURATION:PT5M` et `X-PUBLISHED-TTL:PT5M` ;
- 90 événements, chacun avec `UID`, date de début et de fin, équipes, lieu, statut et URL de la fiche du match ;
- un `ETag` et un cache CDN de 5 à 10 minutes.

Exemple simplifié pour le RC Tarascon :

```ics
BEGIN:VEVENT
SUMMARY:RC Tarascon - Le XV Saint Remois | Régionale 3 - Championnat Territorial
DTSTART;TZID=Europe/Paris:20260913T151500
DTEND;TZID=Europe/Paris:20260913T171500
LOCATION:STADE DE LA PROVENCALE - Boulevard Alphonse Daudet, 13150 Tarascon
URL:https://monclubhouse.ffr.fr/.../match/1594641
STATUS:CONFIRMED
UID:dc08cbae-8fff-5725-afcd-534265c243ed
END:VEVENT
```

Le flux couvre toute la poule : le backend RCT devra filtrer les événements contenant le RC Tarascon et exclure les entrées « Club Exempt » selon une règle explicite. L'identifiant de match peut être extrait de l'URL ; le `UID` iCalendar fournit une seconde identité stable pour l'événement.

Une anomalie a été observée : le champ `SOURCE` du calendrier déclare `https://api-web.monclubhouse.ffr.fr/ical/poule/72930`, mais cette forme retourne actuellement `404 ROUTE_NOT_FOUND`. Seule la forme réellement liée par l'interface, avec `?id=72930`, a répondu correctement. Il faut donc conserver l'URL de téléchargement comme configuration et tester périodiquement sa validité.

Ce flux est la source publique la plus officielle et la plus stable trouvée pour le **calendrier**. Il ne constitue pas une API JSON et ne fournit ni résultat, ni score, ni classement.

Exemple simplifié de `GET /monclub/saisons` :

```json
{
  "data": [
    { "id": 30, "nom": "2026-2027", "enCours": true },
    { "id": 29, "nom": "2025-2026", "enCours": false }
  ]
}
```

Exemple observé de `GET /monclub/allmatches/2026-12-17` :

```json
{
  "data": {
    "Rencontres": [],
    "typesRencontres": {}
  }
}
```

Exemple observé de `GET /monclub/live_full` :

```json
{
  "data": {
    "Rencontres": []
  }
}
```

Ces réponses confirment l'existence de JSON public. Avec l'export iCalendar, elles permettent de récupérer de manière structurée les rencontres planifiées de la poule, mais **ne suffisent pas** à synchroniser les résultats et le classement.

### 3.2 Collections JSON utilisées par le site, mais non anonymes

Le code client de Mon Club House construit des requêtes Directus vers les collections suivantes :

| Collection | Fonction | Filtres observés |
|---|---|---|
| `GET /items/Journees` | calendrier groupé par journées | poule de l'équipe locale **ou** visiteuse, tri par numéro de journée |
| `GET /items/Rencontres` | liste paginée des rencontres et résultats | poule locale **ou** visiteuse, tri journée/date, `limit` et `offset` |
| `GET /items/ClassementIntraPoules` | classement d'une poule | `pouleId`, équipes triées par position puis identifiant |
| `GET /items/Clubs/{slug}` | métadonnées et données imbriquées du club | slug `r-c-tarascon` et sélection de champs |

Forme indicative d'une requête de rencontres :

```http
GET https://api-web.monclubhouse.ffr.fr/items/Rencontres
    ?limit=20
    &offset=0
    &sort=competitionJourId.numero,dateEffective
    &filter[_or][0][competitionEquipeLocaleId][competitionPouleId][_eq]=72930
    &filter[_or][1][competitionEquipeVisiteuseId][competitionPouleId][_eq]=72930
```

Forme indicative d'une requête de classement :

```http
GET https://api-web.monclubhouse.ffr.fr/items/ClassementIntraPoules
    ?filter[pouleId][_eq]=72930
```

Les paramètres exacts `fields` sont longs et dépendent du composant affiché. Ils incluent notamment les équipes, la journée, la date effective, les objets de résultat et les scores de feuille de match.

Un appel anonyme aux deux collections principales a retourné :

```json
{
  "errors": [
    {
      "message": "You don't have permission to access collection \"Rencontres\" or it does not exist. Queried in root.",
      "extensions": {
        "code": "FORBIDDEN"
      }
    }
  ]
}
```

Le site initialise côté serveur un client protégé à partir de sa configuration d'exécution. Cette configuration n'est ni une documentation d'API ni une autorisation de réutilisation. La clé correspondante n'a pas été extraite, affichée ou utilisée pendant cette étude, et ne doit pas constituer une dépendance du projet.

### 3.3 Données embarquées dans les pages publiques

Les pages Next.js sont rendues côté serveur et embarquent un flux React contenant les données nécessaires à leur affichage. C'est actuellement la seule source publique qui fournisse à la fois le périmètre du club, les rencontres détaillées et le classement.

Exemple simplifié des données de la rencontre `1594641`, constatées dans le rendu public :

```json
{
  "id": 1594641,
  "dateEffective": "2026-09-13T15:15:00.000Z",
  "equipeLocale": "R C TARASCON",
  "equipeVisiteuse": "LE XV SAINT REMOIS",
  "pointsTerrainEquipeLocale": 29,
  "pointsTerrainEquipeVisiteuse": 29,
  "etatMixte": "terminé",
  "etatFdmd": 5,
  "updatedAt": "2026-12-15T01:53:23.876Z"
}
```

Ce schéma est **illustratif** : il est reconstitué à partir du rendu embarqué et ne représente pas un contrat stable publié par la FFR.

Caches observés sur les pages :

- calendrier du club : `max-age=120`, `s-maxage=120`, `stale-while-revalidate=300`, `stale-if-error=300` ;
- page d'une rencontre : `max-age=60`, `s-maxage=60`, `stale-while-revalidate=120`, `stale-if-error=120`.

## 4. Test sur le RC Tarascon

Le 17 décembre 2026 :

- la page publique du club répondait correctement ;
- son calendrier embarquait **50 identifiants de rencontre uniques** répartis sur trois compétitions affichées, incluant des associations d'équipes de jeunes ;
- la page de qualification `50104`, poule `72930`, identifiait bien le RC Tarascon ;
- la rencontre senior `1594641` était lisible avec une date, deux équipes, un état final et le score `29-29` ;
- le classement affichait alors le RC Tarascon en 4e position avec 27 points après 8 rencontres.

Le classement est une photographie datée et changera au fil de la saison. Le nombre de rencontres vu sur la page du club n'est pas le nombre de rencontres de la seule équipe senior. Certaines entrées peuvent également représenter un exempt ou un cas sans adversaire : l'import doit les identifier explicitement plutôt que les transformer automatiquement en match local.

**Résultat du test :** la récupération ponctuelle est réalisable ; l'existence d'un endpoint anonyme et stable permettant de récupérer toute la saison du club n'est pas démontrée.

**Complément du 18 décembre 2026 :** l'export iCalendar officiel permet bien de récupérer les 90 événements de la poule `72930`, dont les rencontres du RC Tarascon. Il démontre une voie stable pour le calendrier de cette équipe senior, mais pas pour les autres équipes du club ni pour les scores et classements.

## 5. Étude du connecteur `scx_rugby_ffr`

Le connecteur SPIP [`scx_rugby_ffr`](https://plugins.spip.net/scx_rugby_ffr.html?compatible_spip=4.4) est publié sous licence GPL-3.0-or-later. Le [dépôt source](https://git.spip.net/spip-contrib-extensions/scx_rugby_ffr) étudié était au commit `0a62cd2319ef70701e51acbf8cd3d94ec98fd735`. La version distribuée `0.1.9`, datée du 22 novembre 2026, est indiquée « en développement ».

Son fonctionnement confirme les constats réseau :

- un calendrier ICS crée d'abord des événements SPIP ; le connecteur enrichit ensuite ceux qui possèdent une URL de match FFR ;
- seules les URL HTTPS sur des hôtes FFR autorisés et un chemin `/match/{id}` sont acceptées ;
- la page de match est téléchargée avec un délai de 12 secondes, une taille maximale de 3 Mio et sans redirection ;
- les noms, résultats et états sont extraits en priorité du flux React Next.js, avec des solutions de repli DOM et JSON-LD ;
- `live_full` peut compléter le score pendant une rencontre, avec une limite de 8 Mio ;
- une file persistante, un verrou par match, des reprises progressives et une isolation des erreurs rendent le traitement idempotent ;
- le traitement planifié s'exécute chaque minute mais limite le travail : au plus 20 anciens événements par passage, fréquence rapprochée seulement autour du coup d'envoi et nouveaux essais espacés après erreur ;
- un match n'est considéré terminé que si un état final explicite et les deux scores sont présents.

Limites pour RCTarasconWebSite :

- il s'agit d'un connecteur PHP/SPIP, pas d'une bibliothèque Java réutilisable directement ;
- ses tests utilisent des fixtures locales et ne prouvent pas la stabilité contractuelle du site distant ;
- son statut « en développement » et sa dépendance au rendu Next.js impliquent un risque de rupture ;
- son code GPL ne doit pas être copié dans le projet sans analyse de compatibilité avec la licence du dépôt. Les concepts d'architecture peuvent être réimplémentés indépendamment.

## 6. Conditions d'accès, d'utilisation et limitations

### 6.1 Constat public

Le [lancement officiel de Mon Club House](https://presse.ffr.fr/categories/projets-sportifs/mon-club-house-le-nouvel-outil-numerique-de-la-ffr-dedie-au-rugby-amateur) présente calendriers, résultats et classements comme des informations consultables par le public. Cela ne vaut pas autorisation de les aspirer ou de les republier automatiquement.

Les [CGU FFR](https://ligueidf.ffr.fr/cgu) incluent explicitement les bases de données, résultats, classements et calendriers parmi les contenus protégés et soumettent leur reproduction ou exploitation à une autorisation préalable expresse de la FFR. Elles indiquent `support.digital@ffr.fr` pour les demandes de reproduction, avec le contexte, la durée, le site concerné et les coordonnées du demandeur. Ceci est un constat documentaire et non un avis juridique.

Le fichier [`robots.txt`](https://monclubhouse.ffr.fr/robots.txt) autorise globalement le site mais interdit notamment aux robots :

```text
Disallow: /api/*
Disallow: /*/match*
Disallow: /clubs/*/calendrier-resultats*
Disallow: /clubs/*/classements*
Disallow: /_next/
```

Même si `robots.txt` n'est pas à lui seul un contrat, il exprime clairement que l'exploration automatisée des pages nécessaires n'est pas souhaitée.

### 6.2 Informations absentes

La recherche n'a pas trouvé de documentation publique précisant :

- une API destinée aux clubs ou développeurs ;
- une méthode d'authentification officiellement distribuée ;
- des quotas ou limites de fréquence ;
- un SLA ou un engagement de disponibilité ;
- une politique de versionnement des schémas ;
- les droits de republication, d'attribution et de conservation ;
- les droits sur les logos et autres médias.

Les recherches ciblées sur les domaines FFR, les catalogues publics et les chemins usuels `Swagger`/`OpenAPI` n'ont révélé aucun portail développeur public. Le sous-domaine officiel `api-agregateur.ffr.fr` existe, mais sa racine répond seulement « Nothing here... » et les chemins usuels de documentation retournent `404`. Des documents FFR mentionnent des API entre la Fédération et ses partenaires, sans indiquer qu'elles sont ouvertes aux clubs ou aux développeurs tiers.

### 6.3 Questions à adresser à la FFR

Avant toute connexion de production, demander par écrit à `support.digital@ffr.fr`, avec copie possible à `monclubhouse@ffr.fr` :

1. l'autorisation de récupérer et republier les rencontres, scores et classements du RC Tarascon ;
2. l'existence d'une API officielle, d'identifiants dédiés et d'un environnement de test ;
3. les quotas, durées de cache et horaires de mise à jour attendus ;
4. le schéma, son versionnement et les états métier possibles ;
5. les obligations d'attribution, de lien, de conservation et de suppression ;
6. le droit éventuel d'afficher les logos ;
7. le contact à utiliser en cas d'incident ou de changement d'API.

## 7. Options techniques

| Option | Robustesse | Conformité actuelle | Décision |
|---|---:|---:|---|
| Export iCalendar officiel de la poule | forte pour dates, équipes et lieux | fonctionnalité publique prévue pour l'abonnement ; republication à confirmer | **recommandé pour le calendrier** |
| API officielle avec identifiants dédiés | forte si contrat versionné | à obtenir | **recommandée** |
| Parseur des pages publiques autorisé explicitement | moyenne à faible | autorisation absente, `robots.txt` défavorable | repli éventuel |
| Réutilisation d'une clé trouvée dans la configuration publique | faible | non documentée et non autorisée | **rejetée** |
| Appels FFR directs depuis le navigateur du site RCT | faible, sans cache central | transfère charge et erreurs aux visiteurs | **rejetée** |
| Saisie manuelle uniquement | forte indépendance | maîtrisée | repli permanent |

## 8. Architecture backend proposée

Cette proposition ne crée pas immédiatement un nouveau module. Le contrat doit d'abord être validé par Matteo et Théo conformément aux règles d'architecture. Le module `organization`, déjà propriétaire des saisons et équipes, est le candidat naturel pour porter les rencontres locales ; `website` ne ferait que les lire. Un module `fixtures` séparé nécessiterait un arbitrage explicite.

```mermaid
flowchart LR
    FFR[Source FFR autorisée] --> ADAPTER[Adaptateur FfrMatchSource]
    ADMIN[Administration manuelle] --> SERVICE[Service des rencontres]
    ADAPTER --> IMPORT[Prévisualisation et normalisation]
    IMPORT --> SERVICE
    SERVICE --> DB[(Rencontres locales et historique de synchro)]
    DB --> CACHE[Cache applicatif / HTTP]
    CACHE --> API[API publique RCT]
    API --> WEB[Site Next.js]
    SERVICE --> CONFLICTS[Conflits à traiter manuellement]
```

### 8.1 Port et adaptateurs

Définir un port applicatif `FfrMatchSource`, indépendant du transport :

- `FfrIcalendarSource` pour les rencontres planifiées de la poule, avec requêtes conditionnelles `If-None-Match` ;
- `AuthorizedFfrApiClient` si la FFR fournit un contrat officiel ;
- `AuthorizedFfrPageParser` uniquement si la FFR autorise explicitement le parcours des pages ;
- un adaptateur de fixtures locales pour les tests et le prototype hors ligne.

L'adaptateur distant est contrôlé par une feature flag et peut être désactivé sans couper la consultation ni la saisie manuelle.

### 8.2 Modèle local minimal à arbitrer

| Champ | Rôle |
|---|---|
| `id` UUID | identité interne stable |
| `source_type` | `MANUAL` ou `FFR` |
| `source_external_id` nullable | identifiant de rencontre FFR |
| `source_qualification_id`, `source_pool_id` | origine sportive |
| `kickoff_at`, `home_team_name`, `away_team_name` | données normalisées |
| références d'équipes locales optionnelles | rattachement au modèle RCT |
| score local/visiteur, état | résultat courant |
| `source_updated_at`, `last_synced_at` | fraîcheur |
| `sync_status`, `payload_checksum` | idempotence et diagnostic |
| `management_mode` | `AUTO` ou `MANUAL` |
| `manual_override_at`, motif optionnel | protection d'une correction humaine |

Ajouter une contrainte unique sur `(source_type, source_external_id)` lorsque l'identifiant externe n'est pas nul. Une table `ffr_sync_run` conserve l'heure, la durée, le statut et les compteurs d'un passage, sans enregistrer inutilement les réponses brutes.

### 8.3 Règles de fusion et prévention des doublons

- L'identifiant de rencontre FFR est la seule clé d'import automatique.
- La date et les noms d'équipes servent seulement à proposer un rapprochement avec un match manuel ; ils ne déclenchent jamais une fusion silencieuse.
- Une contrainte SQL et un upsert transactionnel empêchent deux tâches concurrentes de créer deux fois la même rencontre.
- Le checksum évite les écritures et invalidations de cache si la donnée normalisée est inchangée.
- Un nouvel import ne remplace jamais un champ verrouillé manuellement.
- Une rencontre manuelle sans identifiant FFR reste visible et modifiable.
- Une rencontre absente d'une réponse distante n'est pas supprimée : elle devient « à vérifier » après plusieurs constats, puis une personne décide.
- Lier ou délier une rencontre FFR passe par une prévisualisation et laisse une trace d'audit.

### 8.4 Cache et fréquence

Le frontend ne contacte jamais la FFR. Il lit uniquement l'API RCT, alimentée depuis la base locale.

Valeurs initiales proposées, configurables et à aligner sur le futur contrat FFR :

- saisons : cache d'au moins 4 heures ;
- calendrier et classement : synchronisation normale toutes les heures ;
- dans les 48 heures autour d'une rencontre : au plus toutes les 5 à 15 minutes si le besoin est validé ;
- direct : désactivé par défaut ; fréquence minimale 60 à 90 secondes uniquement avec accord FFR et besoin métier explicite ;
- action « actualiser » d'administration limitée en fréquence, jamais exposée publiquement.

Utiliser `ETag` et `Last-Modified` si la source officielle les fournit. La dernière version valide reste servie avec sa date de synchronisation en cas de panne.

### 8.5 Gestion des erreurs

- délais courts et configurables : environ 3 secondes de connexion et 10 à 12 secondes de lecture ;
- taille maximale de réponse et liste blanche stricte des hôtes HTTPS ;
- pas de redirection automatique vers un autre hôte ;
- reprise exponentielle avec jitter sur `429` et `5xx`, en respectant `Retry-After` ;
- pas de reprise automatique sur `401`/`403` : désactivation du connecteur et alerte d'administration ;
- circuit breaker après échecs répétés ;
- validation stricte du schéma avant toute écriture ;
- transaction par lot ou rencontre pour isoler une donnée invalide ;
- journal technique limité au code HTTP, à la durée, aux compteurs et à l'identifiant de passage, sans secret ni donnée personnelle ;
- indicateur « dernière mise à jour » et état dégradé dans l'administration.

### 8.6 Gestion manuelle garantie

La gestion manuelle ne doit pas être une exception technique : elle reste un parcours complet.

- créer, modifier, publier et annuler un match sans FFR ;
- passer un match importé en mode manuel et protéger les corrections ;
- désactiver globalement la synchronisation ;
- prévisualiser les créations, mises à jour et conflits avant validation lors d'un import assisté ;
- continuer à servir la dernière donnée locale pendant une indisponibilité FFR ;
- revenir en mode automatique seulement après confirmation et comparaison des valeurs.

## 9. Vérifications à automatiser avant un pilote

- tests de contrat sur des fixtures versionnées, sans réseau dans la CI ;
- états `403`, `429`, `5xx`, timeout, réponse trop volumineuse et JSON/HTML mal formé ;
- rupture de schéma et champs optionnels absents ;
- deux exécutions identiques ne créent aucun doublon ;
- deux exécutions concurrentes conservent une seule rencontre ;
- une correction manuelle survit à la synchronisation suivante ;
- une rencontre absente de la source n'est pas supprimée ;
- la dernière version valide reste consultable après une panne ;
- filtres qualification/poule et cas exempt vérifiés ;
- aucun secret n'apparaît dans les logs ni les réponses de l'API RCT.

## 10. Déroulement P3 proposé

Ce travail ne commence qu'une fois les lots P1/P2 prioritaires suffisamment stabilisés.

1. **Autorisation :** obtenir la réponse écrite de la FFR et le contrat technique.
2. **Prototype hors ligne :** définir le port, le modèle normalisé et les tests à partir de fixtures enregistrées pour l'étude.
3. **Parcours manuel :** livrer d'abord la création, l'édition, le verrouillage et la résolution de conflits.
4. **Adaptateur autorisé :** implémenter l'API officielle, ou le parseur expressément permis, derrière une feature flag.
5. **Pilote :** activer uniquement le RC Tarascon, suivre les erreurs et comparer manuellement plusieurs journées.
6. **Décision de généralisation :** mesurer la stabilité, la charge et la valeur avant toute extension.

## 11. Conclusion

Le test prouve qu'un export officiel et structuré existe pour le calendrier de la poule du RC Tarascon. Il ne fournit pas les scores et classements, et aucune API publique documentée couvrant ces données n'a été trouvée. La voie soutenable est donc une synchronisation backend découplée : iCalendar pour les rencontres planifiées, puis API autorisée ou saisie manuelle pour les résultats. La base locale et le parcours manuel restent l'autorité opérationnelle lorsque la source FFR est absente, en retard ou indisponible.
