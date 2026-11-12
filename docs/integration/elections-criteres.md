# Comparateur « Élections » : l'arbre complet des critères

Statut : **proposition à valider par la propriétaire** (12 novembre 2026). Demande d'origine : « il faut compléter les filtres et être le plus exhaustif possible » (`docs/integration/elections.md`, section 10.2). Ce document liste tout ce qu'on peut cocher à l'étape « Quoi ? » du comparateur, du plus large au plus précis. La frise de la fiche de candidat a sa propre liste de filtres (lot 4).

## 0. Comment lire ce document

Quatre niveaux, toujours du plus large au plus précis :

1. la **famille** (onze familles, section 1) ;
2. la **rubrique** dans la famille (par exemple « Mesures sociales », ou « Assemblée nationale ») ;
3. le **critère** (par exemple « Santé », ou « Scrutins où il ou elle a voté contre ») ;
4. la **précision** (par exemple « Hôpital public et urgences »).

Cocher une famille ou une rubrique coche tous ses critères. Une précision se coche une à une, en dépliant son critère : elle resserre la lecture, elle ne s'ajoute pas d'office (sinon le résultat aurait des centaines de cartes). À l'écran, on ne voit jamais plus de deux niveaux à la fois, et un champ « Chercher un critère » trouve n'importe quelle ligne par ses mots (« retraite », « nucléaire », « mise en examen »).

Pour chaque critère, les tableaux donnent :

- **Mot à l'écran** : le texte exact de la ligne à cocher ;
- **Source** : d'où vient la donnée ;
- **Période** : si les pastilles « 1 an, 5 ans, 10 ans, Tout » s'appliquent ;
- **Si c'est vide** : la phrase affichée, la même pour tous les candidats ;
- **État** : `prototype` (déjà dans le code du premier jet), `à coder` (la donnée existe, l'écran reste à faire), `format à créer` (il faut d'abord un nouveau type de contenu), `à valider` (attend une décision ou une vérification juridique).

Abréviations des sources : **DE-16** = positions du comparateur de Décider (résumé rédigé, citation courte du candidat, lien vers son document) ; **Voir** = faits sourcés de Voir (méthode M17) ; **AN, Sénat, PE** = données ouvertes de l'Assemblée nationale, du Sénat, du Parlement européen ; **CC** = Conseil constitutionnel ; **MI** = ministère de l'Intérieur ; **CNCCFP** = Commission nationale des comptes de campagne et des financements politiques ; **HATVP** = Haute Autorité pour la transparence de la vie publique.

### Règles valables pour tous les critères

- Mêmes critères, même ordre, mêmes mots pour tous les candidats ; candidats par ordre alphabétique ; rien de coché d'avance.
- Une case vide est dite vide, avec sa raison en mots. Elle n'est jamais masquée ni comblée.
- Aucun classement, aucun rang, aucun tri par un chiffre : l'ordre reste alphabétique. Aucun score de proximité avec le lecteur, aucune couleur de parti. Jamais le mot « mensonge ».
- « Seulement les différences » n'existe que pour les chiffres officiels : résultats électoraux, votes, parrainages.
- Paroles et actes : jamais de total, de compteur ni de chiffre comparé ; chaque fait porte son statut (établi, allégué, en cours d'enquête), sa date et ses sources.
- Justice et probité (décision de la propriétaire du 12 novembre 2026, section 10.6 du contrat) : les nombres sont affichés (condamnations définitives, procédures en cours, accusations publiques, relaxes, non-lieux et classements), comptés de la même façon pour tous, à côté de la liste des faits ; jamais un classement ni un tri par ces nombres. Chaque fait garde son statut, sa date et ses sources.
- Votes : toujours les quatre nombres ensemble (pour, contre, abstention, non-votant).
- Un chiffre calculé à partir de faits publics est permis (décision de la propriétaire du 12 novembre 2026 : « on ne classe rien du tout, on liste et affiche des faits »), à trois conditions : sa méthode est publiée, elle est la même pour tous, et les nombres bruts sont affichés à côté. Exemples : la participation aux scrutins publics, la position la plus nombreuse des élus d'un parti sur un scrutin (à égalité : « partagés »), la moyenne des sondages publiés.
- La veille et le jour du vote : rien de nouveau n'apparaît, les sondages sont masqués ; corrections, retraits et droits de réponse passent toujours.

### La période

Un seul réglage pour toute la comparaison : **1 an, 5 ans, 10 ans, Tout**. Réglage de départ : « Tout » (rien n'est caché tant que la personne n'a pas choisi). Ajouts retenus par la session directrice le 12 novembre 2026, à confirmer par la propriétaire : « Depuis le début du mandat en cours », « Depuis la dernière présidentielle », et un choix libre « du … au … » (`à coder`).

| Famille | La période s'applique ? |
|---|---|
| Programme | Non : c'est la position en vigueur, avec sa date |
| Résultats électoraux | Non : on coche les scrutins eux-mêmes (sauf « Autres scrutins », qui suit la période) |
| Votes au Parlement | Oui |
| Paroles et actes | Oui |
| Justice et probité | Oui pour les faits datés ; les procédures en cours restent visibles quelle que soit la période |
| Parti | Non pour l'état actuel ; oui pour « Partis successifs » |
| Parcours | Oui pour les mandats passés |
| Constitution Citoyenne et Démocratique | Non |
| Candidature et parrainages | Non |
| Popularité | Oui (date de terrain du sondage) |

### Les phrases des cases vides

| Situation | Phrase affichée |
|---|---|
| Rien n'est publié sur ce critère pour cette personne | « Rien de publié au 12 nov. 2026 » (la date du jour) |
| La personne ne siège dans aucune assemblée aujourd'hui | « Pas de mandat parlementaire en cours » |
| La personne ne siège pas dans cette assemblée | « Pas de mandat dans cette assemblée » |
| Les votes nominatifs n'existent pas pour cette époque | « Votes nominatifs non disponibles avant le [date] » |
| L'historique des scrutins n'est pas téléchargé | « L'historique des scrutins n'est pas encore sur cet appareil » (avec le bouton pour le télécharger en bloc) |
| Résultats publiés, la personne n'était pas candidate | « N'était pas candidat ou candidate » |
| Tour dont les bureaux ne sont pas fermés | « Résultats proclamés après la fermeture des bureaux de vote » |
| Sa fiche ne nomme aucun parti | « Aucun parti indiqué sur sa fiche » |
| La Constitution ne lui a pas été envoyée | « La Constitution ne lui a pas été envoyée » |
| Parrainages pas encore publiés | « Parrainages pas encore publiés par le Conseil constitutionnel » |
| Aucun sondage publié ne mentionne la personne | « Aucun sondage publié ne le ou la mentionne au 12 nov. 2026 » |
| Veille et jour du vote, sondages | « Masqué la veille et le jour du vote » |
| PPF ne publie pas encore ce type d'information | « PPF ne publie pas encore ce type d'information, pour personne » |

## 1. Les onze familles

Numérotées dans l'ordre où elles ont été ajoutées. À l'écran, l'ordre est : Programme, Résultats électoraux, Votes au Parlement, Paroles et actes, Justice et probité, Argent et intérêts, Parti, Parcours, Constitution Citoyenne et Démocratique, Candidature et parrainages, Popularité.

| N° | Famille (mot à l'écran) | Ce qu'on y compare | État |
|---|---|---|---|
| 1 | Programme | Ce que chaque candidat propose, par domaine, thème et sous-thème | prototype (thèmes), `format à créer` (sous-thèmes) |
| 2 | Résultats électoraux | Ses résultats officiels passés, scrutin par scrutin, tour par tour | prototype (présidentielle), `à coder` (autres scrutins) |
| 3 | Votes au Parlement | Ses votes, et à part ceux des élus de son parti | prototype (base), `à coder` (assemblée, thème, type) |
| 4 | Paroles et actes | Promesses, déclarations, changements de position, parole et vote | prototype (3 critères), `format à créer` (2) |
| 5 | Justice et probité | Violences et violences sexistes et sexuelles en tête, puis les autres domaines ; procédures, condamnations, relaxes, accusations publiques, intérêts déclarés ; avec leurs nombres | prototype, domaines et accusations en attente du lot 2 |
| 6 | Parti | Le parti actuel, ses finances, ses élus, les partis successifs | prototype (3 critères), `format à créer` (partis successifs) |
| 7 | Parcours | Mandats, fonctions, cumul | `à coder` |
| 8 | Constitution Citoyenne et Démocratique | Sa réponse, mesure par mesure | prototype |
| 9 | Candidature et parrainages | Déclaration de candidature, investiture, parrainages | `à coder` |
| 10 | Popularité | La courbe des intentions de vote, puis les sondages publiés un par un avec leurs mentions, et la moyenne à part | prototype (intentions de vote et courbe), `format à créer` (cote de popularité) |
| 11 | Argent et intérêts | Indemnités, moyens du mandat, revenus et participations déclarés, déports, dons, patrimoine dans les limites de la loi, comptes de campagne (section 12) | prototype, formats du lot 2 attendus |

Mise à jour du 12 novembre 2026, après les arbitrages de la session directrice : en plus des lignes notées `prototype` dans les tableaux, le code du prototype porte maintenant, sans avoir été compilé :

- Programme : les 27 thèmes et leurs sous-thèmes, lus dans le catalogue ; un sous-thème dit « PPF ne publie pas encore ce type d'information, pour personne » tant que le format n'existe pas ;
- Votes au Parlement : les quatre positions, les trois assemblées et les trois types de scrutin, comme précisions de « Ses votes » ;
- Paroles et actes : les promesses par statut ; « Prises de position publiques » (en attente du format) ;
- Justice et probité : les procédures par étape et les fins sans condamnation par issue ; « Rencontres avec des représentants d'intérêts », « Usage de l'argent public » ; « Déclaration de patrimoine » et « Comptes de campagne » (en attente des données) ;
- Parti : « Parti actuel », « Fonction dans le parti », « Parti européen et groupe », « Promesses du programme du parti », « Procédures visant le parti » ; « Partis successifs » et « Comptes du parti » (en attente du modèle et des données) ;
- Parcours : « Fonction actuelle », « Mandats en cours », « Mandats passés » ;
- à l'écran : le champ « Chercher un critère », les précisions à déplier, une rubrique du programme à la fois dans le résultat.

Restent à coder : les résultats par type de scrutin (législatives, européennes, locales, sénatoriales), les votes par thème et par texte, les mises au point, les votes du parti par assemblée, les périodes en plus, la famille « Candidature et parrainages », le cumul de mandats.

La famille « Parcours » et la famille « Candidature et parrainages » sont nouvelles par rapport à la maquette. Si la propriétaire préfère moins de familles, « Candidature et parrainages » peut rejoindre « Parcours ».

## 2. Programme

Source de toutes les lignes : **DE-16**. Chaque case montre le résumé (280 caractères au plus), la citation courte du candidat avec son adresse et sa date, et le lien vers son document. Période : non. Si c'est vide : « Rien de publié au … ».

Six domaines, 27 thèmes. Les 15 thèmes marqués « existant » sont ceux du mur des revendications ; les 12 marqués « nouveau » sont à créer (identifiant proposé entre parenthèses). Les sous-thèmes demandent une position par sous-thème : c'est une évolution du format des positions, `format à créer`.

### 2.1 Mesures sociales

| Thème (mot à l'écran) | Sous-thèmes (mots à l'écran) | État |
|---|---|---|
| Pouvoir d'achat | Salaires et SMIC ; Prix de l'alimentation ; Prix de l'énergie et des carburants ; Minima sociaux et prestations ; Épargne, crédit et surendettement | existant |
| Travail et emploi | Temps de travail ; Contrats et précarité ; Chômage et assurance chômage ; Conditions de travail et santé au travail ; Droit syndical et négociation collective ; Formation professionnelle et apprentissage ; Égalité salariale ; Emploi des jeunes et des seniors | existant (`travail`) |
| Retraites | Âge de départ ; Durée de cotisation ; Montant des pensions et minimum vieillesse ; Financement du système ; Pénibilité et carrières longues ; Régimes spéciaux | nouveau (`retraites`, aujourd'hui rangé dans Travail) |
| Santé | Hôpital public et urgences ; Déserts médicaux et médecine de ville ; Assurance maladie et reste à charge ; Médicaments ; Santé mentale ; Prévention et santé publique ; Personnels soignants ; Fin de vie | existant |
| Société et solidarités | Famille et petite enfance ; Handicap et autonomie ; Grand âge et dépendance ; Pauvreté et exclusion ; Jeunesse ; Égalité entre les femmes et les hommes ; Lutte contre les discriminations ; Bioéthique | existant (`societe`) |
| Logement | Loyers et encadrement ; Logement social ; Construction et foncier ; Sans-abrisme et hébergement d'urgence ; Rénovation des logements ; Accession à la propriété ; Expulsions et rapports locatifs | existant |
| Éducation et recherche | École primaire ; Collège et lycée ; Enseignement professionnel ; Enseignement supérieur et vie étudiante ; Recherche ; Recrutement et salaires des enseignants ; Orientation ; Cantine et périscolaire ; Laïcité à l'école | existant (`education`) |
| Services publics | Services publics de proximité ; Fonction publique ; Guichets et démarches en ligne ; La Poste ; Services publics en zone rurale et dans les quartiers | existant |

### 2.2 Mesures économiques

| Thème | Sous-thèmes | État |
|---|---|---|
| Économie et entreprises | Industrie et réindustrialisation ; Petites entreprises, artisans et indépendants ; Commerce extérieur et protection des marchés ; Concurrence et régulation ; Banques et finance ; Nationalisations et privatisations ; Économie sociale et solidaire ; Tourisme | nouveau (`economie`) |
| Fiscalité | Impôt sur le revenu ; Patrimoine et successions ; TVA et taxes sur la consommation ; Fiscalité des entreprises ; Fraude et évasion fiscales ; Niches fiscales ; Fiscalité locale | existant |
| Finances publiques | Dette et déficit ; Dépense publique ; Financement de la sécurité sociale ; Priorités du budget de l'État | nouveau (`finances-publiques`, aujourd'hui rangé dans Fiscalité) |
| Agriculture et alimentation | Revenu des agriculteurs ; Modèle agricole et pesticides ; Politique agricole commune ; Alimentation et grande distribution ; Bien-être animal ; Pêche ; Installation et foncier agricole | existant (`agriculture`) |
| Transports et mobilités | Train ; Transports du quotidien ; Voiture, carburants et routes ; Avion et transport maritime ; Vélo et marche ; Fret et logistique | existant (`transports`) |
| Numérique | Données personnelles et vie privée ; Intelligence artificielle ; Plateformes et réseaux sociaux ; Souveraineté numérique ; Couverture du territoire et accès au numérique ; Cybersécurité | existant |

### 2.3 Mesures environnementales

| Thème | Sous-thèmes | État |
|---|---|---|
| Écologie et climat | Objectifs climatiques ; Biodiversité et espaces naturels ; Eau ; Pollution de l'air et santé ; Déchets et économie circulaire ; Artificialisation des sols ; Adaptation au changement climatique ; Forêts ; Condition animale | existant (`environnement`) |
| Énergie | Nucléaire ; Énergies renouvelables ; Prix et marché de l'électricité et du gaz ; Sobriété et rénovation énergétique ; Énergies fossiles ; Entreprises publiques et réseaux de l'énergie | nouveau (`energie`, aujourd'hui rangé dans Pouvoir d'achat) |

### 2.4 Institutions, libertés, sécurité

| Thème | Sous-thèmes | État |
|---|---|---|
| Institutions et démocratie | Référendum et initiative citoyenne ; Mode de scrutin et proportionnelle ; Pouvoirs du Président et du Parlement ; Révision de la Constitution ; Vote blanc, vote obligatoire, droit de vote ; Transparence et lutte contre la corruption ; Lobbies et conflits d'intérêts ; Décentralisation et collectivités ; Statut et cumul des élus ; Conventions citoyennes | existant (`democratie`) |
| Libertés publiques | Droit de manifester ; Liberté de la presse et pluralisme des médias ; Surveillance et fichiers ; Liberté d'association ; Laïcité et cultes ; État d'urgence et mesures d'exception | nouveau (`libertes`, aujourd'hui rangé dans Justice) |
| Sécurité | Police et gendarmerie ; Maintien de l'ordre ; Délinquance et prévention ; Terrorisme ; Drogues ; Violences faites aux femmes et aux enfants ; Sécurité civile | nouveau (`securite`) |
| Justice | Moyens de la justice ; Indépendance de la justice ; Politique pénale et peines ; Prisons ; Justice des mineurs ; Accès au droit | existant |
| Immigration et asile | Asile ; Immigration de travail ; Titres de séjour et régularisations ; Frontières et éloignement ; Intégration et nationalité ; Mineurs non accompagnés ; Accès aux soins | nouveau (`immigration`) |

### 2.5 Europe et monde

| Thème | Sous-thèmes | État |
|---|---|---|
| Europe | Traités et fonctionnement de l'Union ; Budget européen et règles budgétaires ; Euro et Banque centrale européenne ; Élargissement ; Frontières et espace Schengen ; Politique commerciale de l'Union | nouveau (`europe`) |
| International | Diplomatie et alliances ; Guerres et conflits en cours ; Aide au développement ; Traités de commerce ; Droits humains dans le monde ; Francophonie | nouveau (`international`) |
| Défense | Budget des armées ; OTAN et défense européenne ; Dissuasion nucléaire ; Service national ; Exportations d'armes ; Opérations extérieures | nouveau (`defense`) |

### 2.6 Culture, médias, territoires

| Thème | Sous-thèmes | État |
|---|---|---|
| Culture, médias et sport | Audiovisuel public ; Création et intermittents du spectacle ; Patrimoine ; Concentration des médias ; Sport ; Langues régionales | existant (`culture`) |
| Outre-mer | Vie chère ; Statuts et institutions ; Services publics et santé ; Eau et environnement ; Développement économique | nouveau (`outre-mer`) |
| Territoires | Ruralité ; Quartiers populaires ; Aménagement du territoire | nouveau (`territoires`) |

Un thème que personne n'a rangé va dans « Autres thèmes » : il n'est jamais perdu.

## 3. Résultats électoraux

Source : résultats officiels (CC pour la présidentielle, MI pour les autres scrutins), importés tels quels. Chaque case montre le nombre de voix et la part des suffrages exprimés, calculée à partir des deux nombres officiels (jamais saisie à la main) ; le détail donne les inscrits, les votants et le lien vers la source. Jamais d'estimation, rien avant la fermeture des bureaux. « Seulement les différences » : oui.

| Rubrique | Critère (mot à l'écran) | Précision | Si c'est vide | État |
|---|---|---|---|---|
| Présidentielle | Dernière présidentielle, 1er tour | | « N'était pas candidat ou candidate » | prototype |
| Présidentielle | Dernière présidentielle, 2e tour | | idem | prototype |
| Présidentielle | Présidentielles précédentes | une ligne par élection (2017, 2012, 2007…), 1er et 2e tour | idem | `à coder` |
| Législatives | Dernières législatives | 1er tour, 2e tour, dans sa circonscription ; « Élu ou élue » en mots | idem | `à coder` |
| Législatives | Législatives précédentes | une ligne par élection | idem | `à coder` |
| Européennes | Dernières européennes | résultat de sa liste, sa place sur la liste | idem | `à coder` |
| Européennes | Européennes précédentes | une ligne par élection | idem | `à coder` |
| Régionales | Dernières régionales | 1er tour, 2e tour, liste conduite ou liste d'appartenance | idem | `à coder` |
| Départementales | Dernières départementales | 1er tour, 2e tour, son canton | idem | `à coder` |
| Municipales | Dernières municipales | 1er tour, 2e tour, sa commune | idem | `à coder` |
| Outre-mer et Français de l'étranger | Derniers scrutins | assemblées d'outre-mer, conseillers des Français de l'étranger | idem | `à coder` |
| Tous | Autres scrutins | tout ce qui n'est pas listé au-dessus, du plus récent au plus ancien (suit la période) | idem | prototype |

Hors comparateur : les référendums (pas de candidat) ; les primaires des partis (ce ne sont pas des résultats officiels). Retenu par la session directrice le 12 novembre 2026 : une ligne « Sénatoriales (suffrage indirect) », pour les candidats qui ont été sénateurs, avec les résultats officiels du MI (`à coder` : le type de scrutin reste à ajouter au modèle des résultats).

## 4. Votes au Parlement

Source : scrutins publics des assemblées (AN, Sénat, PE). Seuls les scrutins publics sont nominatifs : les votes à main levée n'existent pas en données, l'écran le dit. Période : oui. « Seulement les différences » : oui, sur les quatre nombres de la personne.

Limite connue des données : les votes nominatifs ne couvrent aujourd'hui que le mandat en cours à l'Assemblée et au Parlement européen (le Sénat nominatif est à venir) ; avant, l'historique ne garde que les votes par parti, sans nom (D-066).

### 4.1 Ses votes (ceux de la personne)

| Rubrique | Critère (mot à l'écran) | Précision | Si c'est vide | État |
|---|---|---|---|---|
| Ensemble | Ses votes | les quatre nombres sur la période, puis la liste des scrutins | « Pas de mandat parlementaire en cours » | prototype |
| Par position | Scrutins où il ou elle a voté pour | la liste ; les quatre nombres restent affichés | idem | `à coder` |
| Par position | Scrutins où il ou elle a voté contre | idem | idem | prototype |
| Par position | Scrutins où il ou elle s'est abstenu ou abstenue | idem | idem | `à coder` |
| Par position | Scrutins où il ou elle était non-votant ou non-votante | idem, avec le motif officiel quand il existe (présidence de séance, membre du Gouvernement) | idem | `à coder` |
| Par assemblée | À l'Assemblée nationale | | « Pas de mandat dans cette assemblée » | `à coder` |
| Par assemblée | Au Sénat | | idem | `à coder` (données à venir) |
| Par assemblée | Au Parlement européen | | idem | `à coder` |
| Par type de scrutin | Scrutins solennels | catégorie officielle de l'Assemblée | « Rien de publié au … » | `à coder` |
| Par type de scrutin | Motions de censure | catégorie officielle | idem | `à coder` |
| Par type de scrutin | Scrutins ordinaires | catégorie officielle | idem | `à coder` |
| Par thème | Ses votes par thème | les 27 thèmes du programme ; un scrutin est rangé par les mots publiés de la fiche du comparateur (D-117), jamais à la main ; les scrutins hors thème restent listés à part | idem | `à coder` |
| Par texte | Son vote sur un texte suivi | un critère par projet ou proposition de loi suivi dans Voir | « N'a pas pris part à ce scrutin » | `à coder` |
| Corrections | Mises au point après le vote | le vote enregistré et la correction déclarée, côte à côte | « Rien de publié au … » | `à coder` |
| Délégations | Votes par délégation | quand la source le dit | idem | `à coder` |
| Participation | Participation aux scrutins publics | dans la case : « A voté à 412 scrutins sur 980 ». Dans le détail, par assemblée et par mandat : le total des scrutins publics du mandat ; le nombre et la part de ceux où la personne a voté ; le nombre et la part de ceux où elle n'a pas voté (non-votant enregistré avec son motif officiel, sans vote enregistré, votes par délégation) ; la définition (D-065) ; puis le bloc « Dans la presse » | « Pas de mandat parlementaire en cours » | prototype |
| Activité | Activité au Parlement | propositions de loi, amendements déposés et adoptés, questions écrites et orales, interventions, rapports : nombres bruts avec leur définition, d'après data.assemblee-nationale.fr et data.senat.fr ; personne n'est classé | « Pas de mandat parlementaire en cours » | prototype, format du lot 2 attendu |
| Participation | Présence et délégations | sur les scrutins solennels de l'Assemblée nationale : a voté en personne, par délégation, non-votant, sans vote enregistré (VO-35) | « Les données officielles de cette assemblée ne le donnent pas » | prototype |


Le bloc « Dans la presse » (décision du 12 novembre 2026 : « on affiche sa réputation publique ») suit la méthode M17 : des mentions de presse identifiées, chacune avec son média, sa date, une citation courte et exacte et son lien ; aucun adjectif ni étiquette de PPF ; le même bloc pour tous ; vide, il le dit (« Aucune mention de presse relevée au … »). État : `format à créer` (type « mention de presse », lot 2), l'emplacement est dans le prototype.

Sources de presse, partout : l'écran affiche le média et la date ; le titre exact de l'article reste dans la donnée.

### 4.2 Votes des élus de son parti (toujours à part, jamais attribués à la personne)

Scrutin par scrutin, les quatre nombres des élus du parti auquel la personne appartenait à la date du vote ; la position la plus nombreuse est écrite en mots à côté des quatre nombres (à égalité : « partagés »), avec sa méthode, la même pour tous les partis.

| Critère (mot à l'écran) | Précision | Si c'est vide | État |
|---|---|---|---|
| Votes des élus de son parti | tous les scrutins de la période | « Aucun parti relié à cette candidature dans l'historique des scrutins » | prototype |
| Par assemblée | Assemblée nationale (depuis 2012), Sénat (depuis 2006), Parlement européen (depuis 2019) | idem | `à coder` |
| Par thème | les 27 thèmes, même règle de mots | idem | `à coder` |
| Par type de scrutin | solennels, motions de censure, ordinaires | idem | `à coder` |
| Par parti successif | un accordéon par parti : le parti actuel ouvert en premier, puis les anciens du plus récent au plus ancien, chacun borné à la période d'appartenance | idem | `format à créer` (partis successifs) |

## 5. Paroles et actes

Source : faits de **Voir** (M17). Chaque ligne est un fait avec son statut, sa date, ses sources, le droit de réponse. Jamais de total ni de compteur ; « Seulement les différences » : non. Période : oui. Si c'est vide : « Rien de publié au … ».

| Rubrique | Critère (mot à l'écran) | Précision | État |
|---|---|---|---|
| Promesses | Promesses | toutes, de la plus récente à la plus ancienne | prototype |
| Promesses | Promesses tenues | | `à coder` |
| Promesses | Promesses en cours | | `à coder` |
| Promesses | Promesses abandonnées | | `à coder` |
| Promesses | Promesses contredites par les actes | | `à coder` |
| Promesses | Promesses par thème | les 27 thèmes | `à coder` |
| Déclarations | Déclarations contredites par les faits | la phrase exacte, puis le fait et sa source | prototype |
| Déclarations | Prises de position publiques | ses propos sourcés, la phrase exacte, sa date, son contexte et sa source | prototype (type « déclaration » du lot 2) |
| Changements | Changements de position | deux déclarations datées côte à côte, sans commentaire : seuls ceux que l'équipe a publiés, jamais déduits | prototype (type « changement de position » du lot 2) |
| Parole et vote | Paroles et votes côte à côte | la déclaration, puis le vote, sans aucun verdict | prototype |
| Parole et vote | Parole et vote par thème | les 27 thèmes | `à coder` |

## 6. Justice et probité

Décision de la propriétaire du 12 novembre 2026 (section 10.6 du contrat) : « on inscrit toutes les condamnations, on met en évidence celle concernant les violences, les VSS etc, on inscrit même les accusations, leur nombre etc tout ce qui est public ».

Depuis une case de cette famille, le détail ouvre la fiche du candidat sur son onglet « Affaires judiciaires » ; depuis « Paroles et actes », sur son onglet « Discours ».

Source : faits de **Voir** (M17) : décisions de justice, sources primaires, enquêtes de presse identifiées ; domaines et accusations publiques : contenus du lot 2 (`core/elections/justice/`, à venir). L'étape exacte et datée de la procédure est toujours écrite en toutes lettres ; la présomption d'innocence est rappelée sur chaque ligne tant que rien n'est définitif, accusations comprises ; relaxes, non-lieux et classements figurent au même endroit pour tous. Toutes les condamnations sont inscrites, quel que soit le domaine, sphère privée comprise (violences conjugales, par exemple).

Nombres : chaque case affiche ses nombres, comptés de la même façon pour tous. Pour un domaine, les quatre nombres dans la même phrase, zéros compris : « Condamnations définitives : 1 · Procédures en cours : 2 · Accusations publiques : 0 · Relaxes, non-lieux et classements : 1 » ; pour les autres critères, le nombre qui les nomme (« 2 procédures en cours »). Aucun classement, aucun tri par ces nombres : l'ordre des candidats reste alphabétique. « Seulement les différences » : non. Si c'est vide : « Rien de publié au … » ; tant que les domaines et les accusations ne sont pas publiés, la carte le dit une fois pour tous.

Accusations publiques : seulement celles faites publiquement par des personnes identifiées, ou rapportées par une enquête de presse identifiée. Toujours : le statut « allégué », l'attribution exacte (« selon … »), le nombre de personnes qui accusent tel que la source le donne, la réponse publique de la personne visée (ou « Aucune réponse publique relevée »), la suite connue (ou « Aucune suite connue »), la présomption d'innocence. Jamais une rumeur sans source identifiée, jamais un élément de la vie privée qui n'est pas une infraction alléguée ou jugée, jamais un adjectif.

Limite légale qui demeure : une condamnation amnistiée ou effacée par la réhabilitation n'est jamais rappelée (code pénal, articles 133-11 et 133-16) ; la base le vérifie avant qu'une condamnation ancienne entre. Avant l'ouverture au public, un avocat relit tout ce qui concerne des personnes réelles dans cette famille (loi du 29 juillet 1881, article 29 : la reprise d'une accusation n'est protégée que par la bonne foi).

| Rubrique | Critère (mot à l'écran) | Précision (mots exacts) | État |
|---|---|---|---|
| Domaines | Violences et violences sexistes et sexuelles (en tête de la famille) | « Violences » ; « Violences sexistes et sexuelles » ; toutes les affaires et accusations de ces domaines, avec les quatre nombres | prototype, sur les modèles du lot 2 |
| Domaines | Probité et argent public | idem | prototype, sur les modèles du lot 2 |
| Domaines | Exercice des fonctions | idem | prototype, sur les modèles du lot 2 |
| Domaines | Autres infractions | idem | prototype, sur les modèles du lot 2 |
| Procédures en cours | Procédures en cours | toutes ; par étape : « Enquête en cours » ; « Mise en examen » ; « Procès en cours » ; « Condamnation en première instance, appel possible » ; « Procès en appel » | prototype |
| Décisions définitives | Condamnations définitives | avec la peine prononcée et la peine exécutée | prototype |
| Fins sans condamnation | Relaxes et classements | toutes ; par issue : « Relaxe ou acquittement » ; « Non-lieu » ; « Classement sans suite » | prototype |
| Accusations | Accusations publiques | attribution, nombre de personnes qui accusent, réponse, suite connue, statut « allégué » | prototype, sur le modèle du lot 2 |
| Parlement | Sanctions disciplinaires au Parlement | rappel à l'ordre avec inscription au procès-verbal, censure, censure avec exclusion temporaire, d'après les comptes rendus officiels | prototype, format du lot 2 attendu |

## 7. Parti

Source : fiches de parti de **Voir** (D-054) et, pour les comptes, CNCCFP. Tout ce qui est dit ici concerne le parti, jamais la personne ; chaque parti nommé est un lien vers sa fiche. Période : non, sauf « Partis successifs ». Si c'est vide : « Aucun parti indiqué sur sa fiche ».

| Critère (mot à l'écran) | Précision | État |
|---|---|---|
| Parti actuel | nom, sigle, date de fondation, depuis quand la personne en est membre | `à coder` |
| Fonction dans le parti | dirigeant ou dirigeante, quand la fiche du parti le dit | `à coder` |
| Partis successifs | du plus récent au plus ancien, avec les dates et la source | `format à créer` (appartenances : parti, du, au, source) |
| Financement | association de financement agréée ou mandataire financier | prototype |
| Aide publique | montant de l'année, avec son décret | prototype |
| Comptes du parti | recettes, dons, cotisations, publiés par la CNCCFP | `à coder` (critère prêt dans le prototype, import officiel à venir) |
| Élus | nombre de sièges par assemblée, avec la source et la date | prototype |
| Parti européen et groupe | parti européen, groupe au Parlement européen | `à coder` |
| Promesses du programme du parti | faits de Voir liés au parti lui-même | `à coder` |
| Procédures visant le parti | celles du parti comme personne morale, jamais celles de ses membres | `à coder` |

## 8. Parcours

Source : fiche de personne de **Voir** (mandats) et Répertoire national des élus. Période : oui pour les mandats passés. Si c'est vide : « Rien de publié au … ».

| Critère (mot à l'écran) | Précision | État |
|---|---|---|
| Fonction actuelle | | `à coder` |
| Mandats en cours | titre, territoire, depuis quand | `à coder` |
| Mandats passés | du plus récent au plus ancien | `à coder` |
| Organismes extra-parlementaires | les organismes où la personne siège au titre de son mandat, d'après les sites des assemblées | prototype, format du lot 2 attendu |
| Groupes d'amitié et d'études | les groupes dont la personne est membre ou qu'elle préside, d'après les sites des assemblées | prototype, format du lot 2 attendu |
| Fonctions au Gouvernement | ministre, secrétaire d'État, avec les dates | `à coder` |
| Cumul de mandats | les mandats exercés en même temps aujourd'hui, listés | `à coder` |
| Premier mandat | date et nature du premier mandat électif | `à coder` |
| Candidatures précédentes | à quels scrutins la personne s'est déjà présentée (renvoie aux résultats) | `à coder` |

Non proposé, et pourquoi : l'âge et la profession sont exclus des fiches par minimisation des données (D-064).

## 9. Constitution Citoyenne et Démocratique

Source : tableau public de Décider (D-060, D-062). Période : non. Si c'est vide : « La Constitution ne lui a pas été envoyée ».

| Critère (mot à l'écran) | Valeurs possibles | État |
|---|---|---|
| Réponse d'ensemble | « A répondu le … » ; « En attente » ; « Sans réponse » ; « Réponse reçue après la date limite, non comptée » | `à coder` |
| Une ligne par mesure (son titre) | « Signé » ; « Refusé » ; « En attente » ; « Sans réponse », avec son commentaire | prototype |
| Suites données après l'élection | faits de Voir reliés à une mesure | `à coder` |

## 10. Candidature et parrainages

Source : déclarations publiques (avec leur source et leur date, D-251), liste officielle et parrainages publiés par le CC. « Seulement les différences » : oui pour les parrainages. Période : non.

| Critère (mot à l'écran) | Précision | Si c'est vide | État |
|---|---|---|---|
| Déclaration de candidature | date et source de la déclaration publique | « Rien de publié au … » | `à coder` |
| Liste officielle | « Inscrit ou inscrite sur la liste officielle du … », après sa publication | « Liste officielle pas encore publiée » | `à coder` |
| Soutiens et investiture | partis qui l'ont investi ou qui le soutiennent, avec la source | « Rien de publié au … » | `format à créer` |
| Parrainages validés | nombre publié par le Conseil constitutionnel, à la date de la dernière publication | « Parrainages pas encore publiés par le Conseil constitutionnel » | `à coder` (données déjà lues par Voir) |
| Parrainages par mandat | maires, parlementaires, conseillers départementaux et régionaux… | idem | `à coder` |
| Parrainages par département | | idem | `à coder` |
| Équipe de campagne | les personnes publiques seulement (directeur ou directrice de campagne, porte-parole, mandataire financier quand il est une personne publique), avec la source | « Rien de publié au … » | prototype, format du lot 2 attendu |

Les règles des parrainages (nombre requis, répartition par département) seront relues sur le site du Conseil constitutionnel le jour de l'écriture du texte, avec leur source.

## 11. Popularité

Décision de la propriétaire (D-252) : les sondages publiés sont listés **un par un**, chacun avec ses mentions légales ; sous cette liste et à part, la moyenne calculée par PPF, sous le libellé exact « Moyenne des sondages publiés, calculée par PPF. Ni un sondage au sens de la loi du 19 juillet 1977, ni une prévision. », avec sa méthode écrite dessous (le dernier sondage de chaque institut sur trente jours, premier tour seulement, à partir de trois instituts ; sinon l'écran dit qu'il n'y en a pas assez), jamais désignée par le mot « sondage » (calcul du lot 2, branché dans le prototype) ; tout est **masqué la veille et le jour du vote**. Source : sondages publiés, saisis avec relecture ; modèle du lot 2 (`core/elections/scrutins/Polls.kt`). « Seulement les différences » : non. Période : oui (dates de terrain).

Courbe (décision de la propriétaire du 12 novembre 2026, section 10.6 du contrat) : au-dessus des cartes des sondages, l'évolution des intentions de vote du premier tour. Chaque sondage publié est un point (date de fin de terrain ; dans un même sondage, la moyenne des hypothèses où la personne est testée) ; une ligne par candidat choisi relie la moyenne calculée chaque jour par la méthode de la section 10.5, nommée en bout de ligne et dans une légende (jamais la seule couleur pour distinguer les candidats, jamais une couleur de parti, jamais le rouge) ; périodes 3 mois, 6 mois, 1 an, tout ; au-delà de sept candidats, la courbe serait illisible et le tableau seul donne les valeurs. Toujours le tableau des valeurs juste dessous (date, institut, valeur, moyenne de ce jour-là). Masquée la veille et le jour du vote, comme les sondages. Les baromètres de popularité, quand ils existeront dans le modèle, auront une série par institut et par question, jamais fusionnées. État : prototype, sur une interface provisoire ; le composant commun de courbe vient du lot 4 et la série du lot 2.

Chaque sondage affiche : l'institut, le commanditaire, les dates de terrain, le nombre de personnes interrogées, la méthode, la marge d'erreur, la question posée, et le lien vers sa notice à la Commission des sondages.

| Rubrique | Critère (mot à l'écran) | Précision | Si c'est vide | État |
|---|---|---|---|---|
| Intentions de vote | Intentions de vote, 1er tour | un sondage par ligne, du plus récent au plus ancien | « Aucun sondage publié ne le ou la mentionne au … » | prototype |
| Intentions de vote | Intentions de vote, 2e tour | par hypothèse de second tour testée | idem | prototype |
| Intentions de vote | Autres hypothèses testées | les hypothèses dont la publication ne précise pas le tour : listées aussi, jamais écartées | idem | prototype |
| Image | Cote de popularité | baromètres de popularité ou de confiance, un par ligne, avec la question exacte ; dans la courbe, une série par institut et par question, jamais fusionnées ni moyennées | idem | prototype, sur le modèle du lot 2 |
| Filtres | Par institut | | idem | `à coder` |
| Filtres | Par commanditaire | | idem | `à coder` |

## 12. Argent et intérêts

Demande de la propriétaire du 12 novembre 2026 (section 10.7 du contrat) : « les salaires surtout, très importants, et leurs actions […] ça permet de mettre en lumière sans le dire des conflits d'intérêts ». La famille reprend « Transparence », « Argent public » et « Comptes de campagne », qui étaient dans « Justice et probité ».

État au 12 novembre 2026, après la livraison des modèles du lot 2 (`core/elections/argent/`) : tous les critères de la famille sont lus sur ces modèles, sauf « Réserve parlementaire et dotation d'action parlementaire » (pas encore de format) ; un registre lu pour une personne sans ligne dit « Rien de déclaré au … » avec le jour de sa lecture. « Activité au Parlement » est lue sur le même paquet. Restent sans format : « Organismes extra-parlementaires », « Groupes d'amitié et d'études », « Sanctions disciplinaires au Parlement » et la famille « Candidature et parrainages ».

Règles de la famille :
- tout est recopié sans retouche, avec sa source, sa date et son lien, la même fiche pour tous, « néant » compris (une ligne « Néant déclaré » n'est pas une case vide) ;
- chaque ligne porte son état en mots : « Barème officiel », « Montant déclaré », « Néant déclaré », « Déclaration non contrôlée par la HATVP », « Publication prévue au plus tard le 3 avril 2027 », « Non public : la loi interdit sa diffusion » ;
- jamais un patrimoine de parlementaire ou d'élu local, même un seul chiffre : la case dit « Consultable à la préfecture de … ; la loi interdit sa diffusion » (loi n° 2013-907, article 26 III). Le code n'affiche un montant de patrimoine que s'il vient du site de la HATVP ; tout autre montant est écarté et la case dit « Non public » ;
- jamais d'adresse, de nom de conjoint ou de famille, de numéro de compte, de nom de collaborateur (le nombre et le lien vers la liste officielle suffisent) : le modèle n'a pas de champ pour eux ;
- aucun mot comme « conflit », aucune couleur, aucune mise en avant ; participations et déports côte à côte ; aucun rapprochement automatique avec les votes, sauf un lien objectif (la même société nommée dans le texte ou la décision), jamais sur un secteur choisi par PPF ;
- « Seulement les différences » : oui, sur les montants officiels seulement ; les autres lignes restent toujours affichées. Période : oui pour ce qui est daté (revenus par année).

| Critère (mot à l'écran) | Source | Personnes couvertes | Affichage | Si c'est vide | État |
|---|---|---|---|---|---|
| Indemnité du mandat actuel | barèmes officiels (Assemblée, Sénat, Parlement européen, collectivités) | tout élu en fonction | brut et net par mois, « Barème officiel » | « Rien de publié au … » | prototype, format du lot 2 attendu |
| Indemnités de fonction et cumul | barèmes officiels, déclaration d'intérêts | tout élu en fonction | chaque indemnité, puis l'écrêtement du cumul | idem | idem |
| Moyens du mandat | barèmes officiels (frais de mandat, crédit collaborateurs) | parlementaires | « Moyens pour exercer le mandat : ce n'est pas un salaire » ; nombre de collaborateurs et lien vers la liste officielle | idem | idem |
| Revenus déclarés | déclaration d'intérêts (HATVP) | parlementaires, ministres, députés européens, exécutifs locaux visés | par activité et par année, sur cinq ans, nets avant impôt, « Montant déclaré » | idem | idem |
| Fonctions dirigeantes et activités de conseil | déclaration d'intérêts | idem | telles que déclarées, avec leurs dates | idem | idem |
| Participations dans des sociétés | déclaration d'intérêts | idem | société, nombre de parts, pourcentage s'il est connu, valeur déclarée ; les placements en fonds n'y figurent pas | idem | idem |
| Déports déclarés | registres des déports (Assemblée, Sénat, Gouvernement) | parlementaires, ministres | le sujet et la date, tels que publiés, juste après les participations | idem | idem |
| Déclaration de patrimoine | HATVP | ministres en fonction, candidats à la présidentielle | lien et courte citation des totaux par catégorie, dettes comprises, « Déclaration non contrôlée par la HATVP » ou « Publication prévue au plus tard le 3 avril 2027 » ; pour un parlementaire : « Consultable à la préfecture de … ; la loi interdit sa diffusion » ; pour un élu local : « Non public : la loi interdit sa diffusion » | idem | idem |
| Activité professionnelle du conjoint | déclaration d'intérêts (jamais le nom) | idem | en attente de la décision de la propriétaire | « Pas encore affiché : en attente d'une décision, pour tous » | prototype |
| Dons, avantages et invitations reçus | registres de l'Assemblée et du Sénat (plus de 150 euros) | parlementaires | tels que publiés, avec leur date | « Rien de publié au … » | prototype, format du lot 2 attendu |
| Réunions déclarées | Parlement européen | députés européens | telles que publiées | idem | idem |
| Avis de la HATVP sur les reconversions | HATVP (seuls les avis d'incompatibilité ou avec réserves sont publics) | anciens ministres et responsables visés | l'avis, sa date, son lien | idem | idem |
| Comptes de campagne | CNCCFP | candidats | approuvés, réformés ou rejetés, par élection, avec les montants publiés | idem | idem |
| Prêts et flux avec le parti | CNCCFP (loi n° 88-227, article 11-7) | candidats | tels que publiés | idem | idem |
| Réserve parlementaire et dotation d'action parlementaire | listes officielles (2013 à 2016 ; dotation du Sénat) | parlementaires concernés | bénéficiaire et montant, tels que publiés | idem | idem |
| Mandat de gestion des titres | loi n° 2013-907, article 8 | membres du Gouvernement | mention fixe : « Mandat de gestion obligatoire : pendant leurs fonctions, les membres du Gouvernement font gérer leurs instruments financiers sans aucun droit de regard » | « Concerne les membres du Gouvernement » | prototype |
| Déclaration d'intérêts : lien et faits relevés | HATVP, faits « intérêts » de Voir | idem | le lien vers la déclaration et les faits relevés | « Rien de publié au … » | prototype |
| Rencontres avec des représentants d'intérêts | faits « influence » de Voir | tous | tels que relevés | idem | prototype |
| Usage de l'argent public | faits « argent public » de Voir | tous | tels que relevés | idem | prototype |

Les seize critères de la section 10.7 sont les seize premières lignes ; les trois dernières sont les lignes de Voir déjà codées, gardées pour ne rien perdre (à confirmer).

Écartés, et pourquoi : frais de mandat individuels (non publiés), noms des donateurs particuliers (des tiers), pensions individuelles (non publiques), questionnaires d'organisations (sélection inégale).

## 13. Ce qui reste à décider

En attente de la propriétaire :

1. Le nombre de familles : dix comme ci-dessus, ou « Candidature et parrainages » rangée dans « Parcours ».
2. Les douze nouveaux thèmes du programme et les sous-thèmes : cette liste, ou une autre. La liste vit dans un catalogue à part (`core/elections/comparateur/ProgrammeCatalog.kt`) : elle se change sans toucher aux écrans.

Retenu par la session directrice le 12 novembre 2026 (elle veut « le plus exhaustif possible »), à confirmer par la propriétaire :

3. Les périodes en plus : « Depuis le début du mandat en cours », « Depuis la dernière présidentielle », dates libres.
4. La ligne « Sénatoriales (suffrage indirect) » dans les résultats électoraux.
5. Les comptes de campagne et les comptes des partis (CNCCFP) : critères préparés, données par import officiel plus tard.
6. Les types de faits « déclaration » et « changement de position » (formats écrits par le lot 2) et les partis successifs (modèle écrit par le lot 4) ; le comparateur les lit par une interface provisoire d'ici là.
