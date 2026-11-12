# Rubrique « Élections » : conception et contrat de découpage

Statut : **prototype en cours, avec des candidats fictifs marqués [EXEMPLE]**. Rien ici ne vaut publication de personnes réelles. Les points encore ouverts sont dans `docs/projet/brainstorming-cahier-fonctionnel.md` (entrée du 12 novembre 2026) et `docs/projet/brainstorming-ergonomie.md` (E-07).

Session directrice : la session « Élections » (branche d'intégration `feature/elections`). Quatre sous-sessions, une par lot (section 7). Bloc de décisions : D-250 à D-259.

## 0. La demande de la propriétaire (12 novembre 2026, ses mots)

« Il faut rajouter une catégorie principale nommée "Elections", avec ces sous-rubriques :
- Comparateur (à mettre en évidence, de la même façon que les pages d'accueil des catégorie principal dans le menu latéral sauf que là la page d'accueil est directement le comparateur, il ne doit pas y en avoir d'autres) ; le comparateur doit fonctionner de la manière suivante : on sélectionne au moins 2 candidats, et ce qu'on veut comparer (du plus large au plus précis, et on peut cocher plusieurs éléments qu'on veut comparer (exemple : mesures sociales, économiques, environnementales, nombre de % de votes lors de la dernière élection au premier et/ou 2e tour, votes publiques durant les x dernières années, votes publiques "contre" durant les x dernières années, mais aussi les enquêtes judiciaires, les condamnations, les mensonges / promesses non tenues, changement de position, différence entre discours tenu publiquement et votes "discrets" en assemblée etc […] le but est de pouvoir comparer absolument tout entre les candidats pour faire un choix politique éclairé)
- Elections présidentielles en rouge et en gras (le rouge utilisé dans l'application)
- Elections législatives
- et toutes les élections pour lesquelles on peut voter en tant que citoyen français, de la plus importante à la moins importante »

« Utilité de la rubrique : Avoir une visibilité directe de tous les candidats qui se présentes aux élections, comme une fiche de candidat (en premier onglet, j'imagine un tableau de bord qui utilise plusieurs "widgets" : fiche du candidat (infos publiques + côte de popularité basé sur des info sourcées, % de votes obtenus lors de la dernière présidentielle 1er et 2e tour etc), Parti politique, Prise de position (propos tenus, votes faits), Historique (par ordre chronologique du plus récent au plus ancien, recenser sous forme de frise verticale les faits marquants de sa carrière politique), et d'autres choses pertinentes. Ca doit vraiment être épuré, design, moderne, lisible et assez ludique ou interactif pour ne pas qu'on ait envie de fermer l'appli car trop d'info partout, ça ne doit pas décourager donc l'ergonomie et l'ux sont ultra importants »

## 1. Ce qui est fixé, ce qui attend

**Fixé par sa demande** : une huitième rubrique « Élections » ; son accueil est le comparateur ; « Élection présidentielle » en rouge et gras ; une ligne par scrutin, du plus important au moins important ; comparateur à sélection libre (deux candidats au moins, critères cochés du plus large au plus précis) ; fiche de candidat dont le premier onglet est un tableau de bord à widgets, avec une frise verticale.

**Fixé par les cahiers et les décisions déjà validés (à appliquer, sans redemander)** :
- traitement strictement identique des candidats, sans appel à voter (cahier des charges, 9.2 ; code électoral, article L. 52-8) : mêmes rubriques, même ordre, même taille, ordre alphabétique des noms, aucune présélection ;
- aucune note, aucun classement, aucun « score de proximité », aucun questionnaire « quel candidat me ressemble » (`comparateur-2027.md`, D-117) ; aucune position calculée à la place d'un parti ou d'une personne ;
- vocabulaire : « déclaration contredite par les faits », jamais « mensonge » sauf décision de justice ; « promesse tenue, en cours, abandonnée, contraire » ; l'écart entre une parole et un vote se montre côte à côte, « sans aucun verdict » (cahier fonctionnel, M17, VO-39) ;
- toujours visibles : établi, allégué, en cours d'enquête ; statut de la procédure ; présomption d'innocence ; sources ; droit de réponse ;
- votes : tous les scrutins publics, sans sélection éditoriale ; toujours les quatre positions (pour, contre, abstention, non-votant), jamais « contre » seul ;
- gel de la veille du scrutin à zéro heure jusqu'à la fermeture des bureaux (D-117) ;
- vie privée : le serveur ne doit jamais apprendre quel candidat ou quel critère intéresse une personne. Tout se télécharge en bloc ; la sélection reste sur l'appareil ;
- une case vide est dite vide (« pas de mandat parlementaire », « rien de publié au … »), jamais comblée ;
- photos : pour tous ou pour personne (Q3 de `comparateur-2027.md`).

- personnes réelles (CLAUDE.md, section 7) : dans le dépôt public et les tests, les personnes restent fictives et marquées [EXEMPLE] ; la vraie information publique officielle se charge en préproduction ; la relecture par un avocat est due avant l'ouverture publique, sans bloquer le développement ; le comparateur reste [EXEMPLE] avant la liste officielle des candidats ;
- les textes sur les scrutins eux-mêmes (règles, dates, démarches) sont de vrais contenus sourcés, « Rédigé par l'IA ».

**En attente de sa décision (ne rien coder qui en dépende)** :
1. Cote de popularité : la conception du comparateur validée le 7 novembre dit « Pas de sondage » ; sa demande du 12 novembre veut une cote « basée sur des infos sourcées ». La loi n° 77-808 permet de reprendre un sondage publié avec ses mentions, et l'interdit la veille et le jour du vote. Reste à choisir la forme : le widget et le critère « Popularité » ont leur emplacement, vide, tant qu'elle n'a pas choisi.
2. Qui est « candidat » avant la liste officielle (attendue fin mars 2027) : la règle du 7 novembre (D-117) dit « les candidats déclarés qui le demandent » ; sa demande dit « tous les candidats qui se présentent ».
3. Jeux (« à l'aveugle », quiz de connaissance) et partage d'une comparaison en image : après le premier jet.

## 2. Menu et espace

- Nouvel espace `Space.ELECTIONS` (identifiant stable `elections`), ajouté à `Space.more`. Nouvelle rubrique du menu `MenuRubric.ELECTIONS`, placée entre « Se politiser » et « Agir », icône `Lucide.Vote`, `home = Space.ELECTIONS`.
- Lignes, dans cet ordre :
  1. **Comparateur** : première ligne, c'est l'accueil de la rubrique. Elle tient la place des lignes « Accueil de … » des autres rubriques et porte exactement la même mise en évidence qu'elles (si un style d'accueil permanent est ajouté, il vaut pour toutes ces lignes à la fois). Toucher le titre « Élections » ouvre aussi le comparateur.
  2. **Élections présidentielles** : texte en `palette.accent` et en gras, en permanence. Jamais de fond rouge ni de pastille (le rouge plein reste au bouton AIDE).
  3. Élections législatives
  4. Élections européennes
  5. Élections régionales
  6. Élections départementales
  7. Élections municipales
  8. Outre-mer et Français de l'étranger
  9. Référendums
- Les sénatoriales (suffrage indirect : le citoyen n'y vote pas) et les élections non politiques n'ont pas de ligne. La page « Référendums » porte une courte note « Et le Sénat ? ».
- « Prochaines élections » et « Comparer les candidats » quittent « Se politiser » (elles pointaient toutes deux le haut de l'accueil de Décider) : pas de doublon. Les sections de l'accueil de Décider restent en place (rien de codé n'est retiré, D-210) et renvoient vers la nouvelle rubrique.
- Le widget « Présidentielle J-N » de Mon espace ouvre la page de la présidentielle.
- Site : entrée « Élections » dans la navigation, pages `/elections`, `/elections/<scrutin>`, lisibles sans JavaScript. Sur le site, la sélection des candidats et des critères ne passe jamais par l'adresse ni par le serveur : sans JavaScript, la page montre la grille complète (tous les candidats, tous les critères, avec des ancres).

## 3. Comparateur (accueil de la rubrique)

Trois étapes sur téléphone, chacune en trois blocs au plus.

1. **Qui ?** Le scrutin (par défaut le prochain), puis les candidats en cartes identiques à cocher, par ordre alphabétique, avec une recherche par nom et « Tout sélectionner ». Aucune case cochée d'avance, aucun plafond. Barre basse collante « Continuer (2) », active à partir de deux.
2. **Quoi ?** Des lignes compactes à cocher, une par famille (pas de grandes tuiles) ; cocher une famille coche tous ses critères, la déplier permet de préciser. Deux niveaux au plus. Une période en pastilles (1 an, 5 ans, 10 ans, tout) pour ce qui est daté, la même pour tous. Barre basse « Comparer ».
3. **Résultat.** En haut, le bandeau des candidats choisis avec « Modifier », puis les familles cochées en pastilles : **une seule famille affichée à la fois**. Une carte par critère, une ligne par candidat, valeur courte ; toucher une ligne ouvre le détail, les sources, le statut et le droit de réponse. À deux candidats, chaque carte passe d'elle-même en deux colonnes face à face ; au-delà, « Face à face » se propose (colonne de droite changée par balayage et par boutons). Interrupteur « Seulement les différences », réservé aux données chiffrées officielles (résultats, votes). La sélection se modifie sans recommencer ; au retour, « Reprendre ma comparaison ».

Tablette : le choix à gauche, le résultat à droite. Ordinateur : tableau, en-tête des noms et colonne des critères figés, défilement horizontal au-delà de cinq.

Ordre de construction : Programme, Résultats électoraux, Votes au Parlement et Constitution d'abord ; Paroles et actes, puis Justice et probité ensuite. Sur ces deux dernières familles : jamais de chiffre comparé, jamais « Seulement les différences », jamais de partage.

Arbre des critères (mots exacts à l'écran) :

| Famille | Critères | Source des données |
|---|---|---|
| Programme | Par domaine puis par thème (les thèmes des revendications) | Positions du comparateur (DE-16) : résumé, citation courte, lien vers le document du candidat |
| Résultats électoraux | Dernière présidentielle, 1er tour ; 2e tour ; autres scrutins | Résultats officiels (Conseil constitutionnel, ministère de l'Intérieur) |
| Votes au Parlement | « Ses votes » : scrutins publics de la personne, par thème et par période ; « Scrutins où il ou elle a voté contre » (les quatre nombres pour, contre, abstention, non-votant restent toujours visibles) ; « Votes des élus de son parti », à part | Données ouvertes de Voir (D-066, D-117) |
| Paroles et actes | Promesses (tenues, en cours, abandonnées, contraires) ; déclarations contredites par les faits ; changements de position ; paroles et votes côte à côte | Faits de Voir (M17) |
| Justice et probité | Procédures en cours (avec leur étape) ; condamnations définitives ; relaxes et classements ; déclaration d'intérêts (lien HATVP) | Faits de Voir (M17) |
| Parti | Financement, aide publique, élus | Fiches de parti de Voir (D-054) |
| Constitution Citoyenne et Démocratique | Réponse mesure par mesure : signé, refusé, en attente, sans réponse | Tableau existant (D-060, D-062) |
| Popularité | En attente de décision (section 1) | |

Précisions :
- « Votes discrets » : seuls les scrutins publics sont nominatifs. Les votes à main levée n'existent pas en données ; l'écran le dit.
- Un candidat sans mandat parlementaire affiche « pas de mandat parlementaire » sur les votes, et les votes des élus de son parti restent à part, jamais attribués à la personne.
- Justice : jamais de compteur, de total ni de badge d'alerte ; le statut en toutes lettres, relaxes comprises, au même endroit pour tous.

## 4. Page d'un scrutin

Trois blocs :
1. **L'essentiel** : ce qu'on élit, qui vote, mode de scrutin en une ligne, durée du mandat, prochaine date (ou « non fixée »), statut « annoncée » ou « convoquée ».
2. **Dates clés** : calendrier et rappels existants (DE-28), inscription sur les listes, procuration.
3. **Candidats** : tous, en grille compacte de cartes identiques par ordre alphabétique (pas de bandeau qui en cache), avec une recherche ; chacune ouvre la fiche ; bouton « Comparer les candidats ». Le bloc suit le calendrier : candidatures déclarées, puis liste officielle, puis résultats proclamés (jamais d'estimation, rien avant la fermeture du dernier bureau). Quand les candidats ne sont pas connus : « Les candidats ne sont pas encore connus », la date attendue de la liste officielle, « Me prévenir » (rappel sur l'appareil) et les derniers résultats du scrutin.

Chaque scrutin porte un type (`ElectionKind`) qui fixe l'ordre du menu. Les textes sur les scrutins (règles, dates) sont de vrais contenus sourcés, étiquetés « Rédigé par l'IA », chaque fait relu sur une source officielle le jour même.

## 5. Fiche de candidat

Quatre onglets : **Tableau de bord**, Programme, Votes et paroles, Historique. Les sources se déplient sous chaque élément (pas d'onglet à part).

Tableau de bord : les mêmes widgets, dans le même ordre et à la même taille pour tous ; un widget vide reste affiché avec sa raison en mots. Pas de personnalisation de l'ordre. Neuf cartes au plus, chacune en pleine largeur sur téléphone (aucun demi-widget).

Visible sans défiler :
1. **Identité** : photo ou initiales, nom, parti, fonction actuelle, statut de candidature daté ; actions discrètes « Suivre » et « Comparer avec… ».
2. **Résultats** : deux tuiles, « 1er tour » et « 2e tour » de la dernière élection présidentielle, ou « N'était pas candidat(e) » ; à défaut, sa dernière élection.

Ensuite, des cartes de trois lignes terminées par « Voir tout » :
3. **Popularité** : emplacement prévu, en attente de décision (section 1).
4. **Parti** : nom, depuis quand, lien vers la fiche du parti.
5. **Prises de position** : dernier propos cité, dernier vote.
6. **Historique** : mini-frise verticale des trois derniers faits marquants.
7. **Programme** : trois thèmes.
8. **Justice et probité** : statuts en toutes lettres, présomption d'innocence rappelée, ni compteur ni couleur.
9. **Transparence et engagements** : réponse à la Constitution Citoyenne et Démocratique, lien vers la déclaration d'intérêts (HATVP), parrainages dès leur publication.

Tablette : deux colonnes ; ordinateur : trois, l'identité sur deux.

Frise verticale (onglet Historique) : du plus récent au plus ancien, regroupée par année (en-tête collant « 2019 : 4 faits »), les deux dernières années ouvertes ; filtres en pastilles (mandats, élections, votes, déclarations, justice, parti) ; le type de fait est donné par un pictogramme et un mot, jamais par la seule couleur. Ce qui entre dans les « faits marquants » suit une règle publiée, la même pour tous.

Actions : « Comparer avec… » (ouvre le comparateur, ce candidat coché), « Suivre », « Droit de réponse ».

La fiche part de la fiche de personne de Voir (`PublicPerson`, faits, mandats) : elle la présente autrement, elle ne la recopie pas.

## 6. Règles d'ergonomie communes

- Trois blocs au plus par écran ; une idée par carte blanche ; une seule action principale pleine par écran ; divulgation progressive (une ligne, puis le détail, puis les sources).
- Composants et jetons communs seulement (`PpfTheme.kt`, `ui/components`) ; aucune couleur de parti ; le rouge ne qualifie jamais un candidat.
- Texte agrandi : aucune hauteur fixe qui coupe le texte. Cibles tactiles de 48 dp. Tout balayage est doublé de boutons. Chaque case s'annonce « candidat, critère, valeur » au lecteur d'écran. Tout graphique a son tableau de données.
- Trois formats : téléphone (Samsung Galaxy A34 en référence), tablette, ordinateur ; clair et sombre.
- Gel de la veille et du jour du vote : il arrête les nouveautés, jamais un retrait, une correction ni un droit de réponse.
- Un critère ne s'ouvre que s'il est renseigné, ou vide avec sa raison, pour tous les candidats du scrutin.

## 7. Découpage en quatre sous-sessions

Chaque session travaille dans son propre dossier (worktree) et sa propre branche, coupée de `feature/elections`. Elle ne touche que ses fichiers ; elle ajoute des fichiers plutôt que de modifier ceux d'un autre bloc. Les textes d'interface vont dans un fichier de chaînes par lot.

| Lot | Nom | Fichiers | Livrable |
|---|---|---|---|
| 1 | `elections-socle` | `core/Space.kt`, `ui/shell/*`, `ui/elections/ElectionsScreen.kt`, `ui/elections/ElectionsState.kt`, `strings_menu.xml`, `strings_elections.xml`, `web/` (navigation, routes, `web/elections/`) | L'espace, la rubrique du menu, la navigation interne (`ElectionsDestination`), les emplacements des trois pages, le site |
| 2 | `elections-scrutins` | `core/elections/scrutins/`, `ui/elections/scrutin/`, `content/decider/elections/`, type de contenu dans `tools/content-signer` (fichier à part), `strings_elections_scrutins.xml` | Catalogue des scrutins et leur ordre, page d'un scrutin, vrais contenus sourcés des scrutins, modèle et données [EXEMPLE] des résultats électoraux |
| 3 | `elections-comparateur` | `core/elections/comparateur/`, `ui/elections/comparateur/`, `strings_elections_comparateur.xml` | Arbre des critères, sélection sur l'appareil, les trois étapes, les deux vues, les trois formats |
| 4 | `elections-candidat` | `core/elections/candidat/`, `ui/elections/candidat/`, nouveaux fichiers de `ui/components/` (grille de widgets, frise verticale, barres de résultats), `strings_elections_candidat.xml` | Fiche à onglets, tableau de bord, frise |

Points de raccord (noms imposés, pour un assemblage sans surprise) :
- lot 2 : `@Composable fun ScrutinPage(kind: ElectionKind, dependencies: AppDependencies, onOpenCandidate: (ContentAddress) -> Unit, onCompare: (ElectionKind) -> Unit, modifier: Modifier = Modifier)` ;
- lot 3 : `@Composable fun ElectionsComparatorPage(dependencies: AppDependencies, preselected: List<ContentAddress> = emptyList(), onOpenCandidate: (ContentAddress) -> Unit, modifier: Modifier = Modifier)` ;
- lot 4 : `@Composable fun CandidatePage(candidate: ContentAddress, dependencies: AppDependencies, onCompareWith: (ContentAddress) -> Unit, onOpenParty: (ContentAddress) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier)` ;
- un candidat est toujours désigné par l'adresse de sa fiche de personne de Voir (`ContentAddress`) ; un scrutin par son `ElectionKind` et l'identifiant de son élection ;
- identifiants stables des scrutins (valeur `id` de `ElectionKind`, entrées du menu, adresses du site `/elections/<id>`), dans l'ordre du menu : `presidentielle`, `legislatives`, `europeennes`, `regionales`, `departementales`, `municipales`, `outre-mer-etranger`, `referendums`. Le lot 1 ne connaît les scrutins que par ces chaînes (`ElectionsDestination.Scrutin(id: String)`), sans dépendre du code du lot 2 ;
- captures d'écran de démonstration : dans `C:\Users\clair\.ppf\passation\elections\captures\`, par les tests de capture existants (`PPF_SCREENSHOTS_DIR`).

Dépendances entre lots :
- le lot 2 livre d'abord le modèle des résultats électoraux (`core/elections/scrutins/ElectionResults.kt`) et prévient la session directrice ; les lots 3 et 4 font leur partie « résultats » en dernier, sur ce modèle ;
- seul le lot 2 ajoute des contenus dans `content/` et lance l'outil de signature ; les lots 3 et 4 utilisent les exemples déjà intégrés et des données de test ;
- aucune migration de base dans ce premier jet (la sélection du comparateur vit en mémoire) ; en cas de besoin, demander le numéro à la session directrice ;
- nouvelles icônes Lucide : les demander à la session directrice (le fichier généré `Lucide.kt` ne se modifie que dans un seul lot à la fois).

Assemblage : la session directrice fusionne les quatre branches dans `feature/elections`, branche les trois pages dans `ElectionsScreen`, puis demande la validation de la propriétaire avant toute entrée dans `main`.

## 8. Cadre légal relevé le 12 novembre 2026

Lu sur Légifrance et les sites officiels ce jour (extraits, à faire relire par un avocat avant l'ouverture publique) :
- code électoral, article L. 52-8 : aucun avantage d'une personne morale à un candidat ; L. 48-1 et L. 49 : propagande en ligne, rien à partir de la veille du scrutin à zéro heure ; L. 52-2 : aucun résultat avant la fermeture du dernier bureau ; L. 163-2 : référé contre les fausses informations dans les trois mois avant le scrutin ;
- loi n° 77-808 du 19 juillet 1977 sur les sondages : mentions obligatoires à chaque publication ou reprise (article 2), interdiction la veille et le jour du scrutin (article 11) ; communiqués de la Commission des sondages des 15 avril et 14 septembre 2026 : les baromètres de popularité entrent dans son champ pour la présidentielle de 2027 ;
- loi du 29 juillet 1881, articles 29 à 35 (diffamation, injure) ; code civil, article 9-1 (présomption d'innocence) ; loi du 21 juin 2004, article 1-1, III (droit de réponse en ligne : insertion sous trois jours) ;
- RGPD, articles 9 et 10 ; loi du 6 janvier 1978, articles 46 et 80 (données d'infractions ; exemption réservée au journalisme professionnel) ; code pénal, articles 133-11 et 133-16 (amnistie, réhabilitation).

Questions pour l'avocat : application de l'article 80 à PPF pour les enquêtes et condamnations ; protocole de neutralité au regard de L. 52-8 ; condamnations anciennes, amnistiées ou réhabilitées ; reprise de sondages ; photos.

## 9. Données : ce qui existe vraiment

- Import officiel possible : résultats électoraux, parrainages et liste officielle (dès février 2027), votes des assemblées, comptes des partis, liens HATVP.
- Avec relecture humaine : candidats déclarés, sondages, index des discours, photos.
- Entièrement éditorial : programmes par thème, promesses, changements de position, paroles et votes, enquêtes et condamnations, frise de carrière. Estimation pour douze candidats : 250 à 400 heures de relecture, puis 5 à 10 heures par semaine jusqu'au vote.
- Aujourd'hui dans `main`, toute la matière sur les personnes est fictive [EXEMPLE] ; aucun import réel n'a encore tourné.
