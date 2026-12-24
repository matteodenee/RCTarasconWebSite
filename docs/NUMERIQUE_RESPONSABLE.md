# RC Tarascon — Suivi numérique responsable

> Version 1.1 — mise à jour T0 du 17/12/2026 (mesures initiales consignées sur `dev` / `a066430`, à valider par Matteo pour les critères partagés et l'hébergement).
> Source pédagogique : Groupe ISIA – Polytech PFE, diapositives 36, 44–52.

## 1. Objectifs et périmètre

Évaluer l'écoconception (RGESN), l'accessibilité (RGAA) et l'impact de l'usage de l'IA des deux étudiants. Restitution avant le 25/01/2027 ; actualisation sur la V1 du 12/02 si nécessaire. Les deux étudiants valident les résultats et les hypothèses.

Unité fonctionnelle centrale proposée : inscrire ou renouveler un licencié depuis un compte familial jusqu'à confirmation. À confirmer selon la disponibilité réelle des pages. Inclure la page d'accueil publique dans l'audit d'accessibilité.

## 2. Références et outils du cours

- RGESN : [fichier Excel officiel indiqué dans le cours](https://ecoresponsable.numerique.gouv.fr/docs/2024/rgesn-mai2024/rgesn_2024_outil_declaration_ecoconception.xlsx).
- RGAA : WAVE (pré-évaluation), [Ara](https://ara.numerique.gouv.fr/) (évaluation sur au moins 25 critères).
- IA : [EcoLogits Calculator](https://calculator.ecologits.ai/).
- Skill recommandé à étudier avant installation : [INR skill-nr](https://github.com/Institut-du-Numerique-Responsable/skill-nr).
- Contrôles complémentaires proposés : axe-core/Playwright, outils réseau navigateur, Lighthouse si utile. Ils ne remplacent pas les référentiels ni les vérifications manuelles.

## 3. État initial RGESN

Évaluer le projet au stade actuel, sans attendre la V1. Conserver le fichier Excel original rempli, la date et le SHA ; distinguer les critères conformes, non conformes, non applicables (motif) et non évaluables. Respecter les statuts et le calcul du fichier officiel. Ne pas considérer une fonctionnalité prévue comme implémentée. Si un score est impossible, l'indiquer et compléter dès que possible ; conserver l'état initial inchangé.

| Date | SHA / périmètre | Score officiel | Critères non évaluables / limites | Preuve |
|---|---|---|---|---|
| `17/12/2026` | `a066430` (`dev` — pages publiques `/`, `/actualites`, `/equipes`, `/partenaires`, authentification `/connexion`, `/inscription`, API `organization`, `identity`, `website`) | `46,18 %` (`33,25 / 72`) via tableur officiel RGESN mai 2024 (Stratégie 65,3 %, Spécifications 26,8 %, Architecture 52,6 %, UX/UI 72,4 %, Contenus 0 %, Frontend 50,0 %, Backend 64,3 %, Hébergement 11,6 %, Algorithmie 100 % — pas d'IA embarquée dans le service) | Hébergeur VPS et prestataire paiement non encore sélectionnés (`8.1`–`8.7`, `2.8`), licence open source non décidée (`1.8` non validé), essai réel bas débit / throttling non encore réalisé (`2.3` en cours), upload médias binaire (`5.1`–`5.2`, `6.4`) et parcours métier inscriptions/finances/boutique non encore implémentés. | `rgesn_2024_T0_rempli.xlsx` archivé sur l'espace partagé du binôme (à relire/valider par Matteo) |

## 4. État initial RGAA

Dès que les pages sont testables, conserver leur version avant les corrections dédiées. Utiliser uniquement des comptes et données fictifs pour les pages privées. Documenter les pages, les états (erreurs, menus, dialogues), navigateur, outils et critères testés. Pré-évaluation WAVE puis audit Ara d'au moins 25 critères ; compléter manuellement notamment clavier, focus, pertinence des alternatives et annonces des erreurs.

| Page / état | Date / SHA | Critère RGAA | Résultat et justification | Preuve |
|---|---|---|---|---|
| Accueil public `/` (Chrome, cache désactivé, sans contenu publié) | `17/12/2026` / `a066430` | Pré-évaluation WAVE + Ara (25 critères) | WAVE : `0` erreur, `1` erreur de contraste (`3.2`, *Very low contrast*), `4` alertes (`1` *Possible heading* sur `<p class="card-title">Le rugby au cœur de la ville</p>`, `3` *Redundant links*), score AIM `9,6/10`. Ara : critère `9.1` **Non conforme** (impact mineur, facile à corriger). | [Rapport Ara (lecture seule)](https://ara.numerique.gouv.fr/rapport/-pmxddOB2zYlDapl-rNNp), `ara_T0.csv` et captures WAVE archivés sur l'espace partagé du binôme |
| `/equipes` et `/connexion` (Chrome, cache désactivé, comptes fictifs) | `17/12/2026` / `a066430` | Pré-évaluation WAVE + Ara (25 critères) | WAVE : `0` erreur, `0` erreur de contraste, `0` alerte (score AIM `10/10`). Ara : tous les critères applicables conformes. | Idem ([Rapport Ara](https://ara.numerique.gouv.fr/rapport/-pmxddOB2zYlDapl-rNNp)) |
| Synthèse T0 (échantillon de 3 pages) | `17/12/2026` / `a066430` | Audit rapide Ara (25 critères) | **17 critères conformes sur 18 applicables** (`94,4 %`, 1 non conforme mineur, 0 bloquant, 7 non applicables). Ce résultat partiel (25 critères sur 3 pages à l'état T0) ne constitue pas une conformité RGAA globale. | `ara_T0.csv` et captures WAVE sur l'espace partagé du binôme |

Ne jamais assimiler un score automatisé à une conformité RGAA globale. Si certaines pages n'existent pas, indiquer ce qui manque ; ne pas leur attribuer un score fictif.

## 5. Journal des actions et recommandations

Ajouter seulement les changements significatifs, avec une preuve réelle. Les propositions ne sont pas des réalisations. Chaque étudiant peut consigner ses actions dans son checkpoint puis consolider ce tableau via PR coordonnée.

| ID | Critère / constat | Action | Responsable | Statut | PR / SHA / preuve |
|---|---|---|---|---|---|
| NR-01 | État initial RGESN | Évaluer la conception et le socle actuels | Théo (relecture Matteo) | Fait (T0 — à valider par Matteo) | `17/12/2026` / `a066430` (`rgesn_2024_T0_rempli.xlsx`) |
| NR-02 | Accessibilité | Auditer l'accueil et le parcours testable (`/`, `/equipes`, `/connexion`) | Théo (relecture Matteo) | Fait (T0 — à valider par Matteo) | `17/12/2026` / `a066430` ([Rapport Ara](https://ara.numerique.gouv.fr/rapport/-pmxddOB2zYlDapl-rNNp), WAVE) |
| NR-03 | Sobriété | Mesurer ressources et requêtes sur `/` (cache désactivé) : `17 requêtes`, `166 kB transférés`, `528 kB ressources`, `DOMContentLoaded 349 ms`, `Load 457 ms` | Théo | Fait (T0) | `17/12/2026` / `a066430` |
| NR-04 | Usage IA | Collecter les données disponibles des deux étudiants | Les deux | À faire | Suivi privé |
| NR-05 | RGAA `9.1`, `3.2` | Passer `<p class="card-title">` en `<h2>` et corriger le contraste sur `/` | Théo | À faire | — |
| NR-06 | RGESN `6.1`, `6.3` | Activer explicitement `gzip` dans `nginx.conf` et formaliser un budget poids/requêtes | À répartir | À faire | — |
| NR-07 | RGESN `5.1`, `5.2`, `6.4` | Contrôler format (WebP/JPEG/PNG), poids et dimensions des images lors du lot médias | Théo | À faire | — |
| NR-08 | RGESN `7.2`, `5.8` | Prévoir la purge automatique des jetons expirés / outbox traités et la politique de conservation RGPD | Matteo | À faire | — |
| NR-09 | RGESN `2.1`, `2.3`, `2.4`, `8.1`–`8.6` | Documenter les profils matériels/navigateurs cibles, réaliser le test réel bas débit (`2.3`, throttling 3G / 512 Kbit/s) et intégrer des critères environnementaux (PUE/WUE/localisation France) au choix d'hébergement | Les deux | À faire | — |

## 6. Comparaison avant / après

Reprendre le même référentiel, les mêmes pages/états et critères autant que possible ; préciser les changements de périmètre et les critères devenus évaluables. Ne pas présenter une amélioration de score due uniquement à une modification de périmètre comme un gain réel.

| Indicateur | Initial (date/SHA) | Avant soutenance (date/SHA) | V1 finale | Limites / preuve |
|---|---|---|---|---|
| RGESN (score officiel) | `17/12/2026 (a066430)` : `46,18 % (33,25/72)` | Non mesuré | Non mesuré | `rgesn_2024_T0_rempli.xlsx` (hébergeur, paiement et médias non encore implémentés) |
| RGAA (score selon méthode retenue) | `17/12/2026 (a066430)` : `17/18 (94,4 %)` (Ara 25 critères, 3 pages) + `1` err. contraste WAVE sur `/` | Non mesuré | Non mesuré | Audit rapide 25 critères sur 3 pages ([Rapport Ara](https://ara.numerique.gouv.fr/rapport/-pmxddOB2zYlDapl-rNNp)) ; non assimilable à une conformité globale |
| Poids transféré / requêtes (complément proposé) | `17/12/2026 (a066430)` : `/` `166 kB transférés / 17 requêtes` (`528 kB` ressources) | Non mesuré | Non mesuré | Mesure Chrome cache désactivé (`DOMContentLoaded 349 ms`, `Load 457 ms`) |

## 7. Usage de l'IA — suivi pédagogique

Chaque étudiant conserve dans un espace privé les dates/périodes, outil et modèle si connus, tokens d'entrée/sortie disponibles, nombre de requêtes si disponible, source des statistiques et limites. Ne pas transmettre de prompts privés, secrets, données de licenciés ou journaux complets au dépôt. Reconstituer les usages antérieurs uniquement sur preuves disponibles ; distinguer relevés exacts et estimations. Éviter les doubles comptes (sessions, sous-agents, cache). Documenter les hypothèses et utiliser EcoLogits pour l'estimation globale ; signaler les modèles non pris en charge et les incertitudes.

| Période | Outil/modèle | Entrée/sortie ou proxy | Source | Exact/estimé/inconnu |
|---|---|---|---|---|
| S1–S2 (côté Théo) | Consigné dans l'espace privé de Théo | Consolidation agrégée prévue avec Matteo avant le `25/01/2027` | Suivi privé (sans détail privé dans le dépôt) | Estimé / en cours |
| Côté Matteo | À renseigner en privé | Consolidation agrégée prévue avant le `25/01/2027` | Suivi privé | — |

Restituer les résultats agrégés et limites pour l'évaluation, sans masquer les usages requis par les consignes académiques.

## 8. Restitution et validation

Avant le 25 janvier : réunir scores et preuves, expliquer les actions réellement réalisées, recommandations restantes, estimation IA et limites. Validation par les deux étudiants ; conserver les annexes dans un emplacement partagé autorisé. Voir ROADMAP §4.1.
