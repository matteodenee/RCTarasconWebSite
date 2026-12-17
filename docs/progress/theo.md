# RCT — Journal Théo

> Mis à jour le 17/12/2026 à partir des preuves Git et des commandes réellement exécutées.

## État actuel

- Branche active : `docs/nr-t0-baseline`, issue de `origin/dev` (`a066430`).
- État `dev` : PR #10 (`feat/website-public-ui`, Lot 2B `website`) fusionnée dans `dev` (`a066430`).
- Lot en cours : documentation de l'état initial **T0 Numérique Responsable** (`docs/NUMERIQUE_RESPONSABLE.md`) sur `dev` (`a066430`) pour relecture/validation avec Matteo en vue de la restitution du 25/01/2027.
- Blocages : aucun blocage ; validation attendue par Matteo sur les critères partagés et l'hébergement.

## Dernier bilan

- Date : 17/12/2026 — Relevé initial T0 Numérique Responsable (`docs/NUMERIQUE_RESPONSABLE.md`).
- Branche de départ : `docs/nr-t0-baseline` depuis `origin/dev` (`a066430`).
- Réalisé :
  - **RGESN 2024 (T0 sur `a066430`) :** score officiel recalculé à `46,18 %` (`33,25 / 72`) via le tableur officiel mai 2024 suite à la revue PR #11 (`1.8` passé en non validé en l'absence de fichier `LICENSE`, `2.3` passé en cours en attente du test réel bas débit ; `rgesn_2024_T0_rempli.xlsx` archivé sur l'espace partagé du binôme).
  - **RGAA (T0 sur `a066430`) :** pré-évaluation WAVE et audit rapide Ara (25 critères) sur `/`, `/equipes` et `/connexion` (`17/18` critères applicables conformes, soit `94,4 %`, critère `9.1` non conforme mineur et `1` erreur de contraste WAVE `3.2` sur `/`). Rapport partageable en lecture seule, `ara_T0.csv` et captures WAVE archivés sur l'espace partagé.
  - **Mesure réseau `/` (cache désactivé) :** `17 requêtes`, `166 kB transférés`, `528 kB ressources`, `DOMContentLoaded 349 ms`, `Load 457 ms`.
  - **Plan d'actions T1 :** formalisation des actions `NR-05` à `NR-09` dans `docs/NUMERIQUE_RESPONSABLE.md` et mention du suivi privé hebdomadaire S1–S2 (sans détail privé dans le dépôt).
- Prochain lot : Lot 2C (upload binaire contrôlé `/media/...` et écrans d'administration du site public) + corrections T1 (`NR-05`, `NR-07`).

## Bilan précédent (16/12/2026 — Lot 2B `website`, PR #10 fusionnée dans `dev`)

- Date : 16/12/2026 — Lot 2B `website` (frontend public Next.js).
- Branche de départ : `feat/website-public-ui` depuis `origin/dev` (`573ed92`).
- Réalisé :
  - **Client API serveur public (`frontend/src/lib/public-api.ts`) :** résolution d'URL interne (`BACKEND_INTERNAL_URL`, sinon `http://backend:8080` en production et `http://localhost:8080` en développement), révalidation `revalidate: 60`, timeout `3000 ms`, repli résilient sur `404` ou erreur réseau, validation UUID, filtrage défensif des URLs externes (`https://` uniquement) et des médias (`/media/...` sans traversée ou `https://`, avec texte alternatif non vide obligatoire RGAA 1.1).
  - **Layout, navigation et accessibilité (`layout.tsx`, `globals.css`) :** ajout du lien d'évitement clavier `#contenu-principal`, ajout de l'ancre sur `<main>`, enrichissement de la navigation principale (`Actualités`, `Équipes`, `Partenaires`, `Espace membre`), suppression du masquage des liens de navigation sur mobile pour une navigation accessible dès 375 px, états `:focus-visible` contrastés et styles d'impression sobres.
  - **Pages publiques Server Components :**
    - `/` (`export const revalidate = 60`) : consommation en parallèle de `/api/v1/public/site`, `/api/v1/public/news`, `/api/v1/public/partners` et `/api/v1/seasons/current` avec repli neutre sans affirmations non vérifiées.
    - `/actualites` (`export const revalidate = 60`) : liste paginée (`size=10`), dates formatées en français (`Europe/Paris`), pagination accessible et état vide.
    - `/actualites/[id]` (rendu à la demande, sans `generateStaticParams`) : `generateMetadata` dynamique, `notFound()` sur UUID invalide ou 404, corps rendu en paragraphes texte sécurisés sans `dangerouslySetInnerHTML`.
    - `/equipes` (`export const revalidate = 60`) : saison active et équipes associées avec tranches d'années de naissance, ou repli sur `/api/v1/teams`.
    - `/partenaires` (`export const revalidate = 60`) : séparation `SPONSOR` / `SCHOOL_LABEL`, logos sécurisés et liens externes `rel="noopener noreferrer"` avec mention d'ouverture dans un nouvel onglet.
  - **SEO (`sitemap.ts`) :** exposition de `/`, `/actualites`, `/equipes`, `/partenaires` sans routes privées ni admin ; conservation de `robots.ts`.
  - **Tests :** ajout/mise à jour de `public-api.test.ts`, `page.test.tsx`, `actualites/page.test.tsx`, `actualites/[id]/page.test.tsx`, `equipes/page.test.tsx`, `partenaires/page.test.tsx` et `metadata.test.ts`.
- Tests (commandes + résultats) :
  - `docker run --rm -v "$PWD/frontend:/workspace" -w /workspace node:24.20.0-alpine sh -c "npm ci && npm run lint && npm test && npm run build"` : `eslint .` vert, `Test Files 11 passed (11)`, `Tests 32 passed (32)`, `next build` réussi (`✓ Compiled successfully`, TypeScript sans erreur).
  - `git diff --check` : succès sans erreur.
- Contrats API / migrations / événements affectés :
  - Aucune modification backend ni migration ; consommation exclusive des contrats existants `/api/v1/public/*`, `/api/v1/seasons/current`, `/api/v1/seasons/{seasonId}/teams` et `/api/v1/teams`.
- Prochain lot : Lot 2C (upload binaire contrôlé `/media/...` et écrans d'administration du site public).
