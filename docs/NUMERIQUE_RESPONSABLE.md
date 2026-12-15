# RC Tarascon — Suivi numérique responsable

> Version 1.0 — proposition à valider par Matteo et Théo, 14/12/2026.
> Source pédagogique : Groupe ISIA – Polytech PFE, diapositives 36, 44–52.
> Ce document ne constitue pas un audit réalisé : aucun score n'est encore renseigné.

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
| À renseigner | À renseigner | Non calculé | À renseigner | À renseigner |

## 4. État initial RGAA

Dès que les pages sont testables, conserver leur version avant les corrections dédiées. Utiliser uniquement des comptes et données fictifs pour les pages privées. Documenter les pages, les états (erreurs, menus, dialogues), navigateur, outils et critères testés. Pré-évaluation WAVE puis audit Ara d'au moins 25 critères ; compléter manuellement notamment clavier, focus, pertinence des alternatives et annonces des erreurs.

| Page / état | Date / SHA | Critère RGAA | Résultat et justification | Preuve |
|---|---|---|---|---|
| Accueil public | À renseigner | À renseigner | Non évalué | À renseigner |
| Parcours central (pages à préciser) | À renseigner | À renseigner | Non évalué | À renseigner |

Ne jamais assimiler un score automatisé à une conformité RGAA globale. Si certaines pages n'existent pas, indiquer ce qui manque ; ne pas leur attribuer un score fictif.

## 5. Journal des actions et recommandations

Ajouter seulement les changements significatifs, avec une preuve réelle. Les propositions ne sont pas des réalisations. Chaque étudiant peut consigner ses actions dans son checkpoint puis consolider ce tableau via PR coordonnée.

| ID | Critère / constat | Action | Responsable | Statut | PR / SHA / preuve |
|---|---|---|---|---|---|
| NR-01 | État initial RGESN | Évaluer la conception et le socle actuels | À répartir | À faire | — |
| NR-02 | Accessibilité | Auditer l'accueil et le parcours central | À répartir | À faire | — |
| NR-03 | Sobriété | Mesurer ressources et requêtes sur les parcours retenus | À répartir | Proposé | — |
| NR-04 | Usage IA | Collecter les données disponibles des deux étudiants | Les deux | À faire | Suivi privé |

## 6. Comparaison avant / après

Reprendre le même référentiel, les mêmes pages/états et critères autant que possible ; préciser les changements de périmètre et les critères devenus évaluables. Ne pas présenter une amélioration de score due uniquement à une modification de périmètre comme un gain réel.

| Indicateur | Initial (date/SHA) | Avant soutenance (date/SHA) | V1 finale | Limites / preuve |
|---|---|---|---|---|
| RGESN (score officiel) | Non mesuré | Non mesuré | Non mesuré | — |
| RGAA (score selon méthode retenue) | Non mesuré | Non mesuré | Non mesuré | — |
| Poids transféré / requêtes (complément proposé) | Non mesuré | Non mesuré | Non mesuré | — |

## 7. Usage de l'IA — suivi pédagogique

Chaque étudiant conserve dans un espace privé les dates/périodes, outil et modèle si connus, tokens d'entrée/sortie disponibles, nombre de requêtes si disponible, source des statistiques et limites. Ne pas transmettre de prompts privés, secrets, données de licenciés ou journaux complets au dépôt. Reconstituer les usages antérieurs uniquement sur preuves disponibles ; distinguer relevés exacts et estimations. Éviter les doubles comptes (sessions, sous-agents, cache). Documenter les hypothèses et utiliser EcoLogits pour l'estimation globale ; signaler les modèles non pris en charge et les incertitudes.

| Période | Outil/modèle | Entrée/sortie ou proxy | Source | Exact/estimé/inconnu |
|---|---|---|---|---|
| À renseigner en privé | — | — | — | — |

Restituer les résultats agrégés et limites pour l'évaluation, sans masquer les usages requis par les consignes académiques.

## 8. Restitution et validation

Avant le 25 janvier : réunir scores et preuves, expliquer les actions réellement réalisées, recommandations restantes, estimation IA et limites. Validation par les deux étudiants ; conserver les annexes dans un emplacement partagé autorisé. Voir ROADMAP §4.1.
