# Site : données des candidats (comparateur, fiches)

Le site affiche le comparateur, « tous les actes » et les fiches des candidats à partir de fichiers JSON lus
**une fois au démarrage** du serveur. Les données de personnes réelles ne sont jamais dans le dépôt public.

## Variable

`PPF_DECIDER_DATA_DIR` : chemin d'un dossier lisible par le serveur.

- Absente ou vide : le site sert le jeu fictif du dépôt (`web/src/main/resources/decider-exemple/`), marqué [EXEMPLE].
- Renseignée : le dossier est lu au démarrage. Pour recharger des données modifiées, redémarrer le serveur.
- Dossier introuvable, `index.json` ou `actes.json` illisible : le serveur refuse de démarrer (jamais de repli
  silencieux sur l'exemple quand des données réelles sont attendues).
- Une fiche illisible (personne ou parti) est refusée seule, avec une ligne d'avertissement dans le journal du
  serveur (nom du fichier et raison, jamais de contenu).
- Un fichier nommé hors du dossier (`../…`) n'est jamais ouvert.

## Contenu du dossier

```
index.json                 schéma « ppf-decider-reel/1 » : consulte_le, personnes[] et partis[] (slug, nom, fichier), dans l'ordre d'affichage (alphabétique)
actes.json                 format « ppf-actes/1 » (docs/FORMATS.md) : themes, mesures, actes, constitution, programmes
mesures.json               facultatif : la proposition exacte comparée pour chaque mesure
personnes/<slug>.json      une fiche par personne : candidature, parti, programme, actes, déclarations contredites, justice, sources
partis/<slug>.json         une fiche par parti : nom, personnes rattachées, sources
```

`actes-hors-format.json` et `README.md`, s'ils sont présents, ne sont pas lus.

## Sur le serveur

Monter le dossier en lecture seule dans le conteneur du serveur et donner son chemin, par exemple
`/srv/ppf/<environnement>/decider_data` monté sur `/data/decider_data`, avec `PPF_DECIDER_DATA_DIR=/data/decider_data`.
Un dossier par environnement (préproduction et production séparées).

## Vérifier un dossier avant de le déposer

Avec la variable définie dans l'environnement de la commande, le test
`CandidatePagesTest.theDirectoryOfTheVariableIsAcceptedWhenItIsSet` (`:web:test`) lit le dossier, construit
toutes les pages et n'affiche que des nombres.

## Ce que les pages disent toujours

Chaque page qui montre des données sur des personnes nommées porte la ligne « Rédigé par l'IA, en cours de
relecture » avec la date des données, le lien « Signaler une erreur » (`/signaler`), et reste hors des moteurs de
recherche (`<meta name="robots">` et en-tête `X-Robots-Tag: noindex, nofollow`).
