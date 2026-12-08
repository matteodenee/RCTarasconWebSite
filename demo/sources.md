# Sources et vérifications — RC Tarascon

Vérifié le **8 décembre 2026**. Les données retenues sont des **informations publiques sur le RC Tarascon (13150)**, et non sur l'US Tarascon XV en Ariège.

## Sources principales

1. **FFR — Mon Club House, RC Tarascon** : https://monclubhouse.ffr.fr/clubs/r-c-tarascon  
   Nom, couleurs jaune/rouge, adresse, email, téléphone, **241 licenciés pour 2024-2025**, mention de compétitions.
2. **Comité départemental Bouches-du-Rhône — fiche club FFR** : https://comitebouchesdurhonerugby.ffr.fr/clubs/r-c-tarascon  
   Types de pratique affichés, responsables et compétitions. Une catégorie listée n'est pas nécessairement une équipe active du club cette saison.
3. **Annuaire du comité départemental** : https://comitebouchesdurhonerugby.ffr.fr/le-comite/annuaires/les-clubs  
   Code club **5273G**, email et ville.
4. **Ligue Sud — rapport d'activité 2025-2026**, p. 31 : https://api.liguesudpaca.ffr.fr/wp-content/uploads/2026/06/rapport-activites-2025-2026.pdf  
   Tableau indiquant **2 étoiles** pour « RC TARASCON », mais avec un code **5279G**, différent du code 5273G de l'annuaire. **Ne pas publier ce label comme définitivement vérifié avant confirmation du club** et obtention du visuel autorisé.

## Points nécessitant une confirmation du RCT

- Logo officiel (fichier et autorisation d'utilisation), photographies et partenaires.
- Slogan ou texte officiel de présentation.
- Liste réelle des équipes pour 2026-2027, leurs noms et tranches d'âge.
- Effectif actuel, horaires, calendrier d'entraînements et lieu précis des séances.
- Tarifs réels, dotations, produits, fournisseurs et règles d'approvisionnement.
- La labellisation exacte de l'école de rugby (niveau, date et logo).
- Faisabilité de la récupération automatisée des résultats depuis la FFR, API/conditions d'utilisation.

## Règles de traitement

- `club.public.json` ne contient que des champs publics sourcés, avec des champs éditoriaux explicitement provisoires.
- `fixtures.synthetic.json` et `members.example.csv` sont fictifs ; ne jamais les présenter comme des données du club.
- Ne pas exploiter les noms ou coordonnées des dirigeants pour créer des comptes ou profils test.
- Ne pas déclencher d'envois d'emails vers les contacts publics du club depuis les tests.
