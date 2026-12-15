# RC Tarascon — Roadmap de réalisation du PFE

> **Version :** 0.2 — proposition du 14/12/2026 : jalons numérique responsable ; plan métier conservé  
> **Période de développement :** 7 décembre 2026 → 12 février 2027 (10 semaines calendaires)  
> **Restitution numérique responsable :** à envoyer avant le 25 janvier 2027 (soutenance le 25 janvier).  
> **Livrables école :** 22 février 2027 ; soutenances : 24–26 février 2027  
> **Équipe :** Matteo et Théo, chacun sur des **fonctionnalités complètes**  
> **Statut :** proposition d'exécution. Les choix fonctionnels décidés avec le club sont distingués des engagements de livraison.

## 1. Objectif et références

Livrer une première version **utilisable, sécurisée et maintenable** de la plateforme du RC Tarascon, avec un parcours cohérent pour les familles, les secrétaires et les dirigeants. Le club compte environ **241 licenciés**. Ses bénévoles doivent pouvoir effectuer les opérations courantes **sans compétence informatique**.

Lire en complément :
- [`ARCHITECTURE.md`](./ARCHITECTURE.md) — architecture monolithique modulaire **validée par Matteo et Théo**, frontières des modules, conventions et exploitation ;
- [`MODELE_DONNEES.md`](./MODELE_DONNEES.md) — modèle PostgreSQL, contraintes et règles métier ;
- les spécifications fonctionnelles détaillées conservées **hors dépôt** et transmises directement aux deux développeurs.

**Important :** cette roadmap n’autorise pas à inventer une règle métier absente des documents. Si les documents divergent, consigner le conflit et obtenir un arbitrage ; ne pas créer un second modèle divergent.

## 2. Stratégie de livraison

### Niveaux de priorité

- **P0 — socle nécessaire :** sans lui, l'application ne peut pas être testée sérieusement ou exploitablement.
- **P1 — objectif principal de la V1 :** à viser en priorité pour démontrer la valeur apportée au club.
- **P2 — extension si capacité :** intégration avancée ou confort susceptible d'être reporté.

**P0 (socle)** : installation et exécution reproductibles ; migrations ; authentification et récupération de mot de passe ; contrôle d'accès ; profils membres et comptes parents ; saisons/équipes ; inscriptions et statuts FFR manuels ; tests minimums ; sauvegardes et journalisation ; interfaces simples et responsive.

**P1 (valeur métier)** : import guidé Excel/CSV et invitation ; suivi financier, réductions directeurs, saisie des paiements hors ligne ; dotations en campagnes, choix de tailles et récapitulatifs ; tableau de bord secrétaire cliquable, recherche et relances ; page d'accueil et actualités éditables ; boutique (catalogue, panier, commande, paiement et retrait) ; notifications utiles.

**P2 (extensions)** : campagnes intersaison enrichies et exports destinés aux entraîneurs ; envoi fournisseur automatique sur seuil/fréquence ; gestion optionnelle des stocks ; prévisualisation avancée du site ; suivi d'audit consultable dans chaque fiche ; autres automatismes et intégrations sportives externes (résultats FFR uniquement si source exploitable). Les fonctions P1 non stabilisées passent avant toute P2.

**Limite explicite :** les fonctionnalités validées métier constituent **la cible produit**, pas une garantie que leur intégralité sera livrée le 12 février. Le périmètre de V1 sera réestimé en W2, W5 et W8.

## 3. Répartition initiale et règles de collaboration

La responsabilité initiale indique **qui pilote le lot**. Elle n'interdit pas à l'autre étudiant d'intervenir ; toute modification transversale doit être coordonnée.

| Domaine / lot | Pilote initial | Dépendances importantes |
|---|---|---|
| Authentification, comptes et récupération | **Matteo** | conventions sécurité, `member` |
| Familles, membres, import, invitations | **Matteo** | auth, identifiants membres |
| Inscriptions, licence FFR manuelle | **Matteo** | membres, saisons, équipes |
| Tarifs, réductions et paiements licence | **Matteo** | inscriptions, prestataire à confirmer |
| Saisons, équipes, affectations et fonctions | **Théo** | `member`, modèle de données |
| Dotations (campagnes, tailles, synthèses) | **Théo** | équipes/fonctions, catalogue |
| Site public, actualités et partenaires | **Théo** | base frontend et stockage médias |
| Boutique et adaptation d'O-Kit | **Théo** | comptes, catalogue, audit O-Kit |
| Fournisseurs et regroupement des commandes | **Théo** | boutique, expédition email |
| Tableau de bord et administration | **Partagés selon leur domaine** | APIs stabilisées |
| Numérique responsable (RGESN, RGAA, EcoLogits) | **Les deux** | accueil, parcours central, mesures et preuves |
| Tests bout en bout, intégration et déploiement | **Les deux** | modules intégrés |

**Attention à l'équilibrage :** les paiements, l'authentification et l'import peuvent occuper beaucoup de temps côté Matteo ; la boutique O-Kit et les dotations peuvent être lourdes côté Théo. Réviser l'attribution après les premiers développements mesurés.

### Organisation des développements et revues

1. Un lot = objectif métier, interfaces, critères d'acceptation, tests attendus et fichiers permis.
2. Branche dédiée : `feat/<module>-<besoin>` ; pas de travail simultané non coordonné sur une migration ou une API commune.
3. Les développeurs peuvent coder, tester, corriger, documenter et committer dans leur branche **sans attendre une validation à chaque modification**.
4. Une Pull Request avec CI verte et revue croisée est requise avant intégration à `dev` ; aucune modification non revue des permissions métier ni des données de production.
5. Chaque fin de lot : bref rapport fondé sur les commits et tests exécutés, pas uniquement sur un récit de conversation.
6. Les instructions personnelles de développement et le cahier des charges détaillé peuvent rester **hors dépôt**. Les contrats d'API, migrations, tests, scripts de lancement et décisions techniques nécessaires à la reproductibilité restent **versionnés**.
7. Aucun test ne doit être déclaré réussi sans avoir été réellement exécuté et sans en donner le résultat.

## 4. Calendrier prévisionnel — 10 semaines

> Les semaines couvrent les dates du PFE, **pas** dix semaines de productivité continue garanties. Prévoir une réduction de disponibilité pendant les fêtes et les absences éventuelles ; le planning doit être réajusté au rythme réel.

| Semaine | Dates | Objectif principal | Résultat vérifiable |
|---|---|---|---|
| **W1** | 7–11 déc. 2026 | Initialisation : dépôt, CI, Docker, squelette Next.js App Router/Spring Boot, migrations, conventions ; audit O-Kit ; maquette de navigation | Application vide démarrable + tests CI ; rapport de réutilisation O-Kit |
| **W2** | 14–18 déc. | Comptes/connexion/récupération ; modèle `member` ; saisons/équipes ; droits de base | Connexion fonctionnelle, permissions testées, création équipe/saison |
| **W3** | 21–25 déc. | Parents/enfants et vérification ; affectations ; import CSV pilote ; premiers écrans admin | Cas parent + 2 enfants ; import de test avec détection des doublons |
| **W4** | 28 déc.–1 janv. 2027 | **Semaine tampon / intégration** : fiabilisation des fondations, corrections, tests et documentation ; ne pas y placer une grosse livraison obligatoire | Environnement et migrations cohérents, arriéré révisé |
| **W5** | 4–8 janv. | Inscriptions et statut FFR ; tarifs/réductions ; dotations (définition de campagne et ciblage) ; site public | Parcours inscription testable ; campagne de dotation créée ; accueil éditable |
| **W6** | 11–15 janv. | Paiements licence (d'abord hors ligne puis intégration prestataire), solde/justificatifs ; tailles et notifications | Paiements multiples + solde exact ; confirmation taille et récapitulatif |
| **W7** | 18–22 janv. | Boutique O-Kit adaptée : catalogue, panier, commande ; contrôle d'accès ; fournisseurs de base | Commande boutique de bout en bout en environnement de test |
| **W8** | 25–29 janv. | Tableau de bord cliquable, relances et exports ; flux fournisseur manuel ; réception et retrait ; tests de charge simples | Démonstration complète de scénarios club ; arbitrage de périmètre V1 |
| **W9** | 1–5 fév. | Intégration générale, sécurité, accessibilité, sauvegarde/restauration, tests E2E ; corrections prioritaires | Release candidate ; scénario de restauration vérifié |
| **W10** | 8–12 fév. | Recette avec représentants du club, corrections bloquantes, déploiement, documentation et transmission | Version présentable, guide utilisateur, guide d'exploitation, limites connues |

**Après développement (13–22 février)** : préparation et remise des livrables académiques selon les consignes Polytech, puis soutenances du 24 au 26 février. Éviter d'y décaler des fonctionnalités critiques.

### Points de contrôle

- **Fin W2 :** l'application démarre, l'authentification fonctionne, les conventions et la stratégie d'intégration O-Kit sont tranchées.
- **Fin W5 :** premiers parcours de club démontrables ; réévaluation P1/P2 selon le temps réel restant.
- **Fin W8 :** gel relatif du périmètre ; seules corrections de bugs et finitions essentielles ensuite.
- **Fin W10 :** livraison d'un fonctionnement réellement testé, pas seulement des écrans.

### 4.1 Jalons numérique responsable (en parallèle, sans modifier les lots métier)

| Échéance cible proposée | Travail | Résultat attendu |
|---|---|---|
| 14–18 déc. (W2) | État initial RGESN ; choisir le parcours central ; démarrer le suivi IA des deux étudiants | Score initial si calculable, critères non évaluables justifiés, SHA et relevé d’usage |
| Dès disponibilité de l’accueil et du parcours central | Pré-évaluation WAVE et audit Ara initial (au moins 25 critères) avant corrections dédiées | Pages, SHA, résultats, preuves et anomalies |
| W2–W7 | Appliquer les conventions §16 ; corriger les défauts prioritaires et documenter les décisions utiles | PR, tests et actions traçables |
| 18–22 janv. (W7) | Réévaluation RGESN/RGAA comparable, estimation EcoLogits, vérification humaine | Comparatif initial/atteint, limites et recommandations |
| 23–24 janv. | Finaliser et envoyer la restitution | Restitution transmise avant le 25 janvier |
| 25 janv. | Soutenance numérique responsable | Présentation des scores, actions, résultats et usage IA |
| 1–12 fév. (W9–W10) | Contrôles de non-régression et actualisation sur la V1 finale | Bilan final actualisé |

Les dates intermédiaires sont des cibles internes, non des échéances imposées par ISIA. Si le parcours central n’est pas encore disponible, documenter le blocage, conserver les premières versions testables et ajuster le planning avec le binôme sans fabriquer de score initial. Le parcours inscription/renouvellement est proposé, à confirmer. Voir [`NUMERIQUE_RESPONSABLE.md`](./NUMERIQUE_RESPONSABLE.md).

## 5. Dépendances entre lots

```mermaid
flowchart TD
  BASE[Socle : CI, Docker, DB, sécurité]
  MEMBER[Comptes + membres + liens familiaux]
  SEASON[Saisons, équipes et fonctions]
  REG[Inscriptions / FFR]
  FIN[Tarifs, réductions, paiements]
  CAT[Catalogue produits / variantes]
  DOT[Dotations]
  SHOP[Boutique]
  SUP[Fournisseurs]
  NOTIF[Emails et notifications]
  DASH[Tableau de bord / exports]
  WEB[Site public]
  BASE --> MEMBER
  BASE --> SEASON
  BASE --> CAT
  BASE --> WEB
  MEMBER --> REG
  SEASON --> REG
  REG --> FIN
  SEASON --> DOT
  MEMBER --> DOT
  CAT --> DOT
  CAT --> SHOP
  MEMBER --> SHOP
  SHOP --> SUP
  BASE --> NOTIF
  FIN --> DASH
  REG --> DASH
  DOT --> DASH
  NOTIF --> FIN
  NOTIF --> DOT
  NOTIF --> SHOP
```

Pour limiter les blocages, les interfaces communes doivent être posées **avant** leur intégration : identifiants UUID, format d'erreur API, permissions, événements de notifications, frontières de module et gestion des montants en centimes.

## 6. Définition de « terminé » pour un lot (Definition of Done)

Une fonctionnalité est terminée seulement si :

- Le parcours utilisateur principal est exploitable **sur téléphone et PC** et ne suppose pas de connaissances techniques.
- Les règles de sécurité et d'autorisation sont contrôlées **côté backend** ; les accès non autorisés sont testés.
- Les états vides, erreurs, délais réseau et doublons pertinents sont traités.
- Les migrations nécessaires sont versionnées, réexécutables et compatibles avec les données existantes.
- Les tests unitaires et d'intégration du module passent ; les tests E2E du parcours critique passent lorsqu'ils existent.
- Les changements d'API ou de schéma sont répercutés dans les documents communs.
- La PR est examinée par l'autre étudiant ; les contrôles CI requis sont verts.
- Les limites connues et les éléments volontairement différés sont notés.
- Les contrôles de sobriété et d’accessibilité applicables (CONVENTIONS §16) sont réalisés ; les preuves et corrections significatives sont consignées.

**Critères complémentaires selon le lot :**

| Parcours | Test d'acceptation minimal |
|---|---|
| Famille | Deux comptes responsables gèrent un même enfant sans dupliquer sa fiche ; accès refusé avant vérification du rattachement |
| Inscription | Nouveau joueur : validation avant accès adhérent ; ancien joueur : données préremplies, confirmation annuelle sans blocage injustifié |
| Paiement licence | 2 paiements confirmés diminuent correctement le solde ; tentative échouée ne le diminue pas ; réduction uniquement directeur |
| Dotations | Campagne pour 2 équipes ; tailles proposées mais confirmées ; vue globale/par équipe ; remise globale après disponibilité de tous les articles |
| Boutique | 1 panier, articles de 2 fournisseurs, 1 paiement ; achats rattachés au compte ; retrait après réception complète |
| Fournisseurs | Règle seuil OU fréquence ; mode manuel/automatique ; aucun double envoi en cas de relance technique |
| Administration | Une secrétaire trouve un impayé depuis un indicateur cliquable et prépare une relance groupée personnalisable |
| Import | CSV avec membre existant, membre nouveau et erreur ; prévisualisation avant validation ; pas de fusion automatique ambiguë |

## 7. Risques, arbitrages et mesures

| Risque | Effet | Mesure prévue |
|---|---|---|
| Trop de fonctionnalités pour 10 semaines | Modules inachevés | P0 d'abord, démonstrations hebdomadaires, gel W8, P2 reportable |
| Réutilisation O-Kit plus coûteuse que prévu | Retard boutique | Audit W1 ; conserver seulement composants et logique réellement réutilisables |
| Intégration prestataire de paiement | Délais, coûts et sécurité | Choix rapide, environnement sandbox, calcul de solde indépendant du prestataire ; pas de CB stockée |
| Deux développeurs modifient des contrats communs | Régressions, conflits | Propriété des modules, PR, migrations coordonnées, CI et tests d'intégration |
| Données personnelles de mineurs | Incident confidentialité | Accès minimal, vérification des liens familiaux, données de démonstration fictives |
| Emails non remis ou envoyés deux fois | Inscription/commande mal suivie | Journal d'envoi, file d'attente durable, idempotence, statut clair dans l'interface |
| Faible disponibilité des bénévoles | Recette tardive | Référents identifiés, démos courtes régulières, validation par scénario |
| Coût d'exploitation non maîtrisé | Difficulté après PFE | Devis ultérieur, sauvegardes, monitoring minimal, guide d'exploitation |
| Travaux des fêtes / imprévus | Retard dès janvier | W4 tampon ; tâches réalistes, révision des capacités W2/W5 |

### Règles de réduction de périmètre (si retard)

1. Ne jamais reporter la sécurité, les sauvegardes ou la cohérence financière pour ajouter du confort visuel.
2. Conserver un parcours minimum cohérent : membre → inscription → licence → suivi administratif ; et, si boutique retenue en V1, commande → paiement test → traitement → retrait.
3. Préférer un **envoi fournisseur manuel fiable** à un automatisme incomplet ; l'automatique peut passer en P2.
4. Préférer une gestion des paiements de licence avec suivi hors ligne correct à un paiement en ligne insuffisamment sécurisé ; la mise en service des paiements réels dépend de la validation du prestataire et de la recette.
5. Différer les résultats FFR, le planning d'entraînement et les stocks avancés si la stabilité des parcours principaux n'est pas acquise.

## 8. Suivi de développement et continuité

À l'issue de chaque lot, et au minimum à chaque revue hebdomadaire, chaque responsable de lot doit produire un compte rendu **vérifiable** :

```text
Période / branche :
Commits créés :
Fonctionnalités réellement terminées :
Fonctionnalités en cours :
Fichiers / modules touchés :
Migrations et contrats modifiés :
Tests exécutés (commandes + résultats) :
Bugs connus / éléments non vérifiés :
Décisions prises (et pourquoi) :
Points demandant l'avis de Matteo / Théo :
Prochaine tâche recommandée :
```

**Autonomie sur les branches de développement** : les responsables de lot peuvent créer du code et des commits, relancer les tests et corriger les régressions. **Pas** de suppression des données réelles, de modification directe en production, d'utilisation de vrais moyens de paiement pour les tests, ni de changement silencieux d'architecture ou de règles métier.

La reprise du travail entre sessions ou entre développeurs repose sur les commits, les PR, la CI et les journaux de progression versionnés ; les tâches en cours et les blocages doivent être explicités.

## 9. Mise en service et préparation des données

Le site doit être livré avec le maximum d'éléments préparamétrés par l'équipe de PFE (avec les informations fournies et autorisées par le club) : logo, équipes, tarifs, fonctions, fournisseurs, catégories de dotations, produits et actualités initiales.

- Préparer un modèle Excel/CSV d'import et une procédure de correction des doublons.
- Utiliser des données fictives ou anonymisées pendant les tests.
- Importer les données réelles uniquement avec les autorisations et protections appropriées ; ne jamais les committer.
- Documenter pour les dirigeants les opérations courantes en **captures et langage simple**.
- Vérifier le restaurateur de sauvegarde avant la mise en service.

## 10. Décisions restant ouvertes et premières actions

| Sujet | Prochain arbitrage | Échéance cible |
|---|---|---|
| Audit O-Kit | Quels composants réutiliser ; conditions de licence et dépendances | W1 |
| Prestataire de paiement | Coût, intégration, remboursements externes et sandbox | W2–W3 |
| Hébergement / emails | Offre, nom de domaine, délivrabilité et sauvegardes | W2 |
| Spring Modulith | Utilisation concrète, dépendances autorisées | W1 |
| Permissions détaillées | Matrice complète par action, notamment fonctions et finances | W2 |
| Import des données club | Format fourni par les secrétaires et données nécessaires | W2–W3 |
| Dates de saison et ouverture | Règle d'activation de saison, calendrier d'inscription | W2–W3 |
| Rythme de suivi club | Référents, démos, recette et validation métier | W1 |

**Premières actions du 7 décembre :** (1) point avec Théo sur cette roadmap ; (2) lancer le squelette applicatif et la CI ; (3) auditer O-Kit ; (4) vérifier les dépendances `MODELE_DONNEES.md` / `ARCHITECTURE.md` ; (5) choisir deux parcours pilotes à démontrer à la fin de W2.

---

**Règle de lecture :** une fonctionnalité « validée » dans les échanges avec le RCT signifie qu'elle est souhaitée et décrite ; **son statut de livraison** dépend des tests, de la recette et de la capacité réelle de l'équipe pendant le PFE.
