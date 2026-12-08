# Données de démonstration — RC Tarascon

Ce répertoire fournit une référence visuelle **proche du vrai club** sans prétendre posséder ses données internes.

## Fichiers

- `club.public.json` : **informations publiques vérifiées** via FFR/Mon Club House (détails et limites dans `sources.md`).
- `fixtures.synthetic.json` : **données 100 % fictives** pour les écrans, la boutique, les dotations et les fournisseurs.
- `members.example.csv` : **dix membres fictifs**, adresses sous `example.test`, pour tester le parcours d'import.
- `sources.md` : liens des sources, réserves et points à faire valider.

## Utilisation par les développeurs

1. Afficher nom, localisation, coordonnées et couleurs depuis `club.public.json` sur le site en mode démo.
2. Utiliser `fixtures.synthetic.json` uniquement dans l'environnement de développement/recette, via un mécanisme de *seed* idempotent et explicitement désactivé en production.
3. Conserver les montants en **centimes entiers** (`price_cents`), pas en flottants.
4. Ne jamais envoyer de mails, de commandes fournisseur ni de paiements réels avec ces exemples.
5. Prévoir des espaces réservés pour le vrai logo, les vraies photographies et les sponsors, sans utiliser de visuels protégés récupérés automatiquement.
6. Prévoir que les catégories FFR ne correspondent pas forcément aux équipes réellement actives : vérifier auprès du RCT avant le lancement.
7. Les actualités de test doivent être marquées **« Démonstration »** et ne doivent pas apparaître sur un site public final.
8. Les indicateurs du tableau de bord sont fictifs, à l'exception de la référence historique 241 licenciés en 2024-2025.

## Remarque sur le label EDR

Le rapport Ligue Sud mentionne une labellisation deux étoiles mais comporte un code de club discordant. L'affichage public du badge devra attendre une confirmation et l'obtention du visuel officiel.
