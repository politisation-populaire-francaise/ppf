# Rubrique « Élections » : conception et contrat de découpage

Statut : **prototype en cours**. Les décisions de la propriétaire du 12 novembre 2026 après la maquette sont en **section 10 : elles priment sur tout ce qui précède**. Le code et ses tests gardent des jeux fictifs [EXEMPLE] ; les vraies informations se constituent dans une base tenue hors du dépôt public (section 10.3).

Session directrice : la session « Élections » (branche d'intégration `feature/elections`). Quatre sous-sessions de code, une par lot (section 7), et une session « base de données » (section 10.3). Bloc de décisions : D-250 à D-259.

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

**Points ouverts le matin du 12 novembre, tranchés depuis (voir la section 10)** :
1. Cote de popularité : la conception du comparateur validée le 7 novembre dit « Pas de sondage » ; sa demande du 12 novembre veut une cote « basée sur des infos sourcées ». La loi n° 77-808 permet de reprendre un sondage publié avec ses mentions, et l'interdit la veille et le jour du vote. Reste à choisir la forme : le widget et le critère « Popularité » ont leur emplacement, vide, tant qu'elle n'a pas choisi.
2. Qui est « candidat » avant la liste officielle (attendue fin mars 2027) : la règle du 7 novembre (D-117) dit « les candidats déclarés qui le demandent » ; sa demande dit « tous les candidats qui se présentent ».
3. Jeux (« à l'aveugle », quiz de connaissance) et partage d'une comparaison en image : après le premier jet.

## 2. Menu et espace

- Nouvel espace `Space.ELECTIONS` (identifiant stable `elections`), ajouté à `Space.more`. Nouvelle rubrique du menu `MenuRubric.ELECTIONS`, placée **en tête du menu, avant « S'informer »** (décision du 12 novembre, section 10), icône `Lucide.Vote`, `home = Space.ELECTIONS`.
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

Cinq onglets (décision du 12 novembre, section 10.2) : **Tableau de bord**, Programme, Votes publics, Parti, Historique. Les sources se déplient sous chaque élément (pas d'onglet à part).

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

## 10. Décisions de la propriétaire du 12 novembre 2026, après la maquette (elles priment)

Ses mots : « C'est parfait vraiment, je vais juste faire des remarques pour paufiner ça et on va devoir approfondir les fonctionnalités mais oui dans l'idée c'est très bon ! »

### 10.1 Ce qu'elle a tranché

- Menu : « Sa place dans le menu : ça doit être la toute première rubrique ». « Élections » passe en tête, avant « S'informer ». « ordre des scrutins : je valide ». Les deux doublons quittent « Se politiser » (« oui en effet »).
- Candidats : « oui tous les candidats déclarés publiquement jusqu'à la liste officielle ». Chaque candidature porte la source et la date de sa déclaration ; à la publication de la liste officielle, la rubrique s'y aligne. Cette décision remplace, pour la rubrique, la règle du 7 novembre « les candidats déclarés qui le demandent » (D-117, Q1).
- Cote de popularité : « oui on respectera la loi ». Les sondages publiés sont listés un par un, chacun avec ses mentions légales (institut, commanditaire, dates, effectif, marges d'erreur, lien vers la notice de la Commission des sondages), masqués la veille et le jour du vote. Elle demande aussi une moyenne globale sous cette liste : rien n'est codé sur la moyenne avant sa décision.
  - Vérification du 12 novembre 2026 (loi n° 77-808, articles 1, 2, 11 et 12, lus sur Légifrance ; communiqués et rapports de la Commission des sondages, dont le rapport 2024) : aucun texte n'interdit une moyenne et aucune position de la Commission sur les agrégateurs n'a été trouvée. Une moyenne n'interroge aucun échantillon, donc ce n'est pas un sondage ; mais l'article 1 assimile aux sondages « les opérations de simulation de vote réalisées à partir de sondages liés au débat électoral », et il n'est pas tranché qu'une moyenne en soit une. Par analogie, la Commission écrit que les projections en sièges « ne constituent pas des sondages ».
  - Conditions si elle la veut : ne jamais l'appeler « sondage » (article 12 : 75 000 euros) ; libellé du type « Moyenne des sondages publiés, calculée par PPF. Ni un sondage au sens de la loi du 19 juillet 1977, ni une prévision. » ; affichée à part de la liste, avec cet avertissement ; calculée seulement sur des sondages ayant une notice à la Commission ; méthode publiée (sondages retenus, période, pondération, date du calcul) ; masquée, sans mise à jour ni notification, pendant le gel de la veille et du jour de chaque tour.
  - Pour l'avocat : la moyenne est-elle une « simulation de vote » soumise aux mentions et à la notice ? Les droits des instituts sur leurs chiffres n'ont pas été étudiés.
  - Elle ferait exception à deux règles des cahiers (« jamais comme une note unique », « aucune position calculée ») : c'est à la propriétaire de le dire.
- Jeux : « non pas de jeux, c'est un site quand même sérieux, je veux surtout de l'ux, ergonomie, interactivité, présentation claire et facile d'accès des infos ». Aucun jeu, aucun quiz. L'interactivité est celle de la lecture : dépliage, filtres, passage fluide d'un résumé à son détail.
- Vraies informations : « je ne veux pas d'exemples fictifs, commence dès maintenant à mettre des vraies infos stp, à constituer la base de données » ; « il faut que tu missionnes une session pour constituer cette base de données ».
- Compilation : « pas besoin de compiler pour le moment on fera ça à la fin du brainstorming pour tout tester ». Aucune sous-session ne compile ni n'attend le lanceur ; la session directrice donnera le signal.
- Enquêtes et condamnations : elles figurent dans la base et dans l'outil, selon la méthode M17 (étape exacte et datée de la procédure, présomption d'innocence tant que rien n'est définitif, relaxes, non-lieux et classements compris, sources primaires ou presse identifiée). La relecture par un avocat reste due avant l'ouverture au public.

### 10.2 Ses remarques sur les écrans

- Cartes : « le fond de couleur des card contenant les info doit être un petit peu plus foncé pour mieux les voir car là ça fait trop "blanc sur blanc" ». Les cartes d'information de la rubrique se détachent nettement de la page, en clair comme en sombre, avec des jetons de `PpfPalette` (aucune couleur en dur). Le lot 4 fixe la carte commune (fond teinté et filet), tous les lots l'emploient.
- Photos : « pour chaque candidat ajoute une photo publique et libre de droit de lui à la place du rond de couleur avec ses initiales ». Une photo sous licence libre par candidat, hébergée par PPF, avec auteur, licence et source affichables. La même règle vaut pour tous : faute de photo libre, une silhouette neutre identique et la mention « pas de photo libre de droits », jamais des initiales colorées pour certains seulement.
- Partis : « Les partis politiques doivent être des liens cliquables qui redirige vers la fiche du parti en question », partout où un parti est nommé.
- Onglet « Votes publics », entre Programme et Historique : « la liste de tous les votes public de ce candidat, contenant lui même deux onglets : votes en tant qu'élu, votes du parti (parti = celui auquel il appartient à l'instant T) ». Sous-onglets « Votes en tant qu'élu » et « Votes du parti ». Lecture retenue : par défaut le parti actuel ; des pastilles donnent ses partis précédents, chacun borné à la période où il en était membre.
- Onglet « Parti », avant Historique : « les infos condensés les plus importantes de son parti actuel et dans une card float à droite, indiquer la liste des partis qu'il a rejoins au fil de sa carrière, du plus récent au plus ancien, ce sont des liens cliquables aussi vers la fiche de leur parti ». Sur téléphone, cette carte passe sous les informations du parti. Il faut un modèle des appartenances successives (parti, du, au, source).
- Onglets de la fiche, dans l'ordre : Tableau de bord, Programme, Votes publics, Parti, Historique. Les paroles, promesses, changements de position et la justice s'ouvrent depuis leurs widgets du tableau de bord (page de détail) et se retrouvent dans la frise de l'onglet Historique par ses filtres.
- Filtres : « il faut compléter les filtres et être le plus exhaustif possible ». Le lot 3 écrit l'arbre complet des critères du comparateur dans `docs/integration/elections-criteres.md` (toutes les familles, tous les thèmes et sous-thèmes, toutes les périodes, tous les types de faits), et le lot 4 fait de même pour les filtres de la frise.

### 10.3 La base de données réelle

- Tenue par la session « base de données » dans `C:\Users\clair\.ppf\donnees\elections\`, **hors du dépôt public** : le dépôt est sur GitHub, y déposer des fiches sur des personnes réelles, affaires judiciaires comprises, reviendrait à les publier avant la relecture de l'avocat (CLAUDE.md, section 7 : jeux fictifs pour les personnes dans le dépôt, vraie information publique en préproduction, avocat avant l'ouverture publique).
- Mêmes formats que `content/` (Markdown avec en-tête), pour être signée et chargée dans l'application des essais et en préproduction sans réécriture.
- Point de départ : les vrais contenus déjà rédigés sur la branche locale `feature/voir-presence` (partis, dirigeants, faits), à revérifier et à étendre.
- Ordre de travail, critère par critère pour tous les candidats à la fois, afin que le traitement reste identique à chaque étape : candidatures déclarées et identité, partis successifs, mandats, photo, résultats électoraux ; identifiants parlementaires pour relier les votes ; sondages publiés ; programme par thème ; paroles et actes ; justice.
- Les tests du code gardent leurs jeux fictifs [EXEMPLE] : un test ne doit pas dépendre d'une personne réelle.

### 10.4 Décisions de la propriétaire du 12 novembre 2026, vers 11 h (elles priment sur 10.1 à 10.3)

- Chiffres calculés : « oui supprime la règle "jamais une note unique et aucune position calculée" » ; « on ne classe rien du tout, on liste et affiche des faits ». Dans la rubrique, un chiffre calculé à partir de faits publics est permis (moyenne des sondages, participation aux scrutins, position majoritaire des élus d'un parti sur un scrutin), avec sa méthode publiée, la même pour tous, et les nombres bruts à côté. Aucun classement : l'ordre reste alphabétique, rien n'est trié par un chiffre. Le « score de proximité » avec le lecteur reste exclu (aucun questionnaire). La phrase « jamais une note unique » du cahier fonctionnel concerne l'indice de gravité des violences policières (D-057), un autre sujet : elle n'est pas touchée.
- Moyenne des sondages : « je valide tes précautions ». Elle s'affiche sous la liste des sondages, à part, avec le libellé « Moyenne des sondages publiés, calculée par PPF. Ni un sondage au sens de la loi du 19 juillet 1977, ni une prévision. », sa méthode publiée (sondages retenus, période, calcul, date), seulement à partir de sondages ayant une notice à la Commission des sondages, et masquée pendant le gel. Jamais le mot « sondage » pour la désigner.
- Onglets de la fiche : « il faut ajouter les onglets "affaires judiciaires" et "discours" (regroupe les engagements, promesses, les contradictions doivent être mises en avant) ». Ordre : Tableau de bord, Programme, Votes publics, Discours, Affaires judiciaires, Parti, Historique (rangée d'onglets défilante sur téléphone).
  - « Discours » : d'abord les contradictions, mises en avant (déclarations contredites par les faits, changements de position, paroles et votes côte à côte), puis les engagements et promesses avec leur statut, puis les prises de position par thème. Vocabulaire de M17 inchangé.
  - « Affaires judiciaires » : procédures en cours avec leur étape exacte, condamnations définitives, relaxes, non-lieux et classements ; présomption d'innocence rappelée.
- Votes du parti : « on doit aussi accéder aux votes qu'il a fait dans ses anciens partis, du plus récent au plus anciens, on peut les mettre en accordéon ». Un accordéon par parti, le parti actuel ouvert en premier, puis les anciens du plus récent au plus ancien, chacun borné à la période d'appartenance.
- Critères du comparateur : « je valide ta liste du comparateur » (`docs/integration/elections-criteres.md` : dix familles, vingt-sept thèmes et leurs sous-thèmes).
- Taux de présence : « ah si si le taux de présence il faut le mettre, c'est public ça non ? et on ne classe rien du tout, on liste et affiche des faits ». Critère ajouté dans « Votes au Parlement » : la participation aux scrutins publics (le taux, les nombres bruts et la définition déjà écrite pour Voir, D-065), et la présence et les délégations là où une source officielle les donne (VO-35). Ordre alphabétique, aucun classement.

### 10.5 Précisions du 12 novembre 2026, vers 11 h 30

- Participation, ses mots : « dans ce cas on affiche tout en détail : nombre de votes à l'assemblée/sénat […] AU total durant son mandat ; participation aux scrutins publics ; on obtient donc sa non participation au scrutin ce qu'on indique aussi ; et on affiche sa réputation publique ». Pour chaque assemblée et chaque mandat : le nombre total de scrutins publics pendant le mandat, le nombre et la part de ceux où la personne a voté, le nombre et la part de ceux où elle n'a pas voté (avec, quand la source le donne, le motif officiel d'un non-vote et les délégations), la définition de ce que ces chiffres mesurent, puis la présence là où une source officielle l'enregistre.
- « Réputation publique » : elle s'affiche selon la méthode M17, sous les chiffres, dans un bloc « Dans la presse » : des mentions de presse identifiées (média, date, lien, citation courte et exacte), attribuées à leur auteur, sans adjectif ni étiquette de PPF, le même bloc pour tous, vide dit vide. Nouveau type de contenu « mention de presse » (personne, critère, média, date, titre, adresse, citation), réutilisable pour d'autres critères.
- Moyenne des sondages, méthode retenue par la session directrice : par candidat, la moyenne sans pondération de son score dans le dernier sondage d'intentions de vote du premier tour de chaque institut sur trente jours (dans un même sondage, la moyenne des hypothèses où il est testé), à partir de trois instituts ; l'écran dit que les listes de candidats testées diffèrent d'un sondage à l'autre. Les baromètres de popularité, dont les questions diffèrent, restent listés un par un sans moyenne.
- Onglets de la fiche, identifiants stables pour les liens : `tableau-de-bord`, `programme`, `votes-publics`, `discours`, `affaires-judiciaires`, `parti`, `historique`. `CandidatePage` reçoit `initialTab: String? = null` ; le comparateur et la page d'un scrutin peuvent ouvrir une fiche sur un onglet (`onOpenCandidateTab: (ContentAddress, String) -> Unit`) ; `ElectionsDestination.Candidate(address, tab: String? = null)`.
- Sources de presse : les écrans affichent le média et la date ; le titre exact reste dans les données.
- Dates : les appartenances à un parti, les mandats anciens et la date d'une déclaration de candidature acceptent l'année seule, le mois ou le jour, tels que la source les donne ; rien n'est complété.
- « Parti » : a une fiche de parti ce qui dépose des comptes à la CNCCFP ; les autres mouvements sont nommés comme « mouvement », avec leur source, sans fiche pour l'instant.


### 10.6 Décisions de la propriétaire du 12 novembre 2026, vers 12 h (elles priment)

- Courbe de popularité, ses mots : « j'aimerais qu'on affiche une courbe d'évolution de popularité grâce à ses données stp, au dessus des card contenant les chiffres ». Au-dessus des cartes des sondages (fiche de candidat, widget et page « Popularité » ; famille « Popularité » du comparateur) : une courbe dans le temps.
  - Intentions de vote du premier tour : chaque sondage publié est un point (date de fin de terrain), reconnaissable par son institut et ouvrant ses mentions au toucher ; une ligne relie les valeurs de la moyenne calculée chaque jour par la méthode de la section 10.5, avec le libellé de la moyenne (jamais le mot « sondage » pour elle). Dans le comparateur, une ligne par candidat choisi, chacune nommée en bout de ligne (jamais la seule couleur pour les distinguer).
  - Baromètres de popularité : une série par institut et par question, jamais fusionnées entre elles, puisque les questions diffèrent.
  - Toujours un tableau des valeurs juste sous la courbe (accessibilité) ; périodes 3 mois, 6 mois, 1 an, tout ; masquée pendant le gel de la veille et du jour du vote, comme les sondages.
- Affaires judiciaires, ses mots : « on inscrit toutes les condamnations, on met en évidence celle concernant les violences, les VSS etc, on inscrit même les accusations, leur nombre etc tout ce qui est public ».
  - Toutes les condamnations, quel que soit le domaine, y compris pour des faits de la sphère privée (violences conjugales, par exemple). Chaque affaire porte un domaine : « Violences », « Violences sexistes et sexuelles », « Probité et argent public », « Exercice des fonctions », « Autres infractions ».
  - Mise en évidence : dans l'onglet « Affaires judiciaires », une première section « Violences et violences sexistes et sexuelles », au-dessus des autres, avec son intitulé, son pictogramme et ses nombres ; dans le comparateur, le critère correspondant en tête de la famille « Justice et probité ».
  - Nombres : par section, le nombre de condamnations définitives, de procédures en cours, d'accusations publiques, de relaxes, non-lieux et classements, comptés de la même façon pour tous.
  - Accusations publiques : celles faites publiquement par des personnes identifiées ou rapportées par une enquête de presse identifiée (plainte rendue publique, témoignage public, enquête nommant ses sources ou leur nombre), avec le nombre de personnes qui accusent tel que la source le donne. Toujours : le statut « allégué », l'attribution exacte (« selon … »), la réponse publique de la personne visée quand elle existe, la suite donnée (plainte, enquête, classement, non-lieu, relaxe, condamnation pour dénonciation calomnieuse), et la présomption d'innocence. Jamais une rumeur sans source identifiée, jamais d'élément de la vie privée qui n'est pas une infraction alléguée ou jugée.
  - Limite légale qui demeure : une condamnation amnistiée ou une condamnation effacée par la réhabilitation ne peut pas être rappelée (code pénal, articles 133-11 et 133-16, lus sur Légifrance le 12 novembre 2026 ; la Cour de cassation a refusé la bonne foi à un rappel de condamnation amnistiée, 1re chambre civile, 16 mai 2013, n° 12-19.783). Elle n'est donc pas inscrite ; la base vérifie ce point pour chaque condamnation ancienne.
  - Point pour l'avocat : la loi du 29 juillet 1881 (article 29) punit aussi la reproduction d'une imputation diffamatoire, même sous forme dubitative ; reprendre une accusation n'est protégé que par la bonne foi (base factuelle sérieuse, prudence dans l'expression, sujet d'intérêt général, absence d'animosité). D'où l'attribution exacte, la réponse de la personne et l'absence de tout adjectif.

### 10.7 Argent et intérêts (demande de la propriétaire du 12 novembre 2026, vers 12 h 15)

Ses mots : « peut on aussi renseigner leur patrimoine si connu publiquement, les salaires surtout, très importants, et leurs actions […] ça permet de mettre en lumière sans le dire des conflits d'intérêts […] vérifie si j'ai pu oublier d'autres infos importantes ».

Vérification du 12 novembre 2026 (rapports `argent-*.md` dans `C:\Users\clair\.ppf\passation\elections\rapports\`, deux contre-vérifications comprises ; textes lus sur Légifrance et hatvp.fr) :
- Déclarations d'intérêts (code électoral, article LO 135-1 III ; loi n° 2013-907, articles 5 et 12) : publiées par la HATVP pour les parlementaires, les ministres, les députés européens et les exécutifs locaux visés, sous Licence Ouverte ; réutilisables à condition de ne pas les altérer ni en dénaturer le sens, et de citer la source et la date de mise à jour (LO 135-2 IV ; code des relations entre le public et l'administration, articles L. 322-1 et L. 322-2). Elles donnent les revenus nets avant impôt par activité et par année sur cinq ans, les fonctions dirigeantes et de conseil, les participations directes dans des sociétés (nombre de parts, pourcentage s'il est connu, valeur), l'activité professionnelle du conjoint (jamais son nom). Les placements en fonds (OPCVM) n'y figurent pas. Cela répond à la condition du cahier des charges (section 9, « toute autre réutilisation est vérifiée avant le développement »).
- Déclarations de patrimoine : publiées en ligne pour les ministres en fonction (et six mois après une déclaration de fin de fonctions) et pour les candidats à la présidentielle au plus tard quinze jours avant le premier tour, soit le 3 avril 2027, « sans contrôle » de la HATVP et retirées ensuite (aucune durée légale) ; seulement consultables en préfecture pour les députés, sénateurs et députés européens ; ni publiées ni consultables pour les élus locaux. Publier ou divulguer, « hors les cas prévus par la présente loi », une déclaration non publique est puni (loi n° 2013-907, article 26 III, qui renvoie au code pénal, article 226-1 : un an et 45 000 euros, deux ans et 60 000 euros quand la personne visée est élue ou candidate ; portée à confirmer par l'avocat). Aucun texte n'ouvre la réutilisation des déclarations de patrimoine.
- Montants officiels relevés : indemnité d'un député 7 637,39 euros bruts et 5 953,34 euros nets par mois (fiche 7 de l'Assemblée, janvier 2026), sénateur 5 676,12 euros nets ; frais de mandat 7 238,04 euros par mois ; crédit collaborateurs 11 463 euros par mois ; écrêtement des indemnités cumulées à 2 965,98 euros par mois.
- Registres publics : déports de l'Assemblée (assemblee-nationale.fr/dyn/17/deports), du Sénat (data.senat.fr/registre-des-deports) et du Gouvernement (data.gouv.fr, registre de prévention des conflits d'intérêts) ; dons, avantages et invitations reçus de plus de 150 euros (Assemblée et Sénat) ; réunions déclarées des députés européens ; avis de la HATVP sur les reconversions (seuls les avis d'incompatibilité ou avec réserves sont publics) ; comptes de campagne (CNCCFP) ; prêts des personnes morales aux candidats et flux avec les partis (loi n° 88-227, article 11-7).
- L'exemple cité par la propriétaire n'est pas établi : la déclaration d'intérêts d'Emmanuel Macron du 1er mars 2022 ne mentionne aucune participation dans Pfizer (seulement Crédit Mutuel, une action Gecina et Lagardère). Il ne peut pas se présenter en 2027 (Constitution, article 6).

Ce qui en découle pour la rubrique :
- Nouvelle famille du comparateur, la onzième : « Argent et intérêts ». Elle reprend les lignes « Transparence », « Argent public » et « Comptes de campagne » de « Justice et probité ». Critères : Indemnité du mandat actuel ; Indemnités de fonction et cumul ; Moyens du mandat (« ce n'est pas un salaire ») ; Revenus déclarés (par activité et par année, sur cinq ans) ; Fonctions dirigeantes et activités de conseil ; Participations dans des sociétés ; Déclaration de patrimoine ; Déports déclarés ; Dons, avantages et invitations reçus ; Réunions déclarées (députés européens) ; Avis de la HATVP sur les reconversions ; Comptes de campagne ; Prêts et flux avec le parti ; Réserve parlementaire (2013 à 2016) et dotation d'action parlementaire du Sénat ; Mandat de gestion des titres (mention fixe pour les ministres).
- Chaque case porte sa source, sa date et un état en mots : « barème officiel », « montant déclaré », « néant déclaré », « déclaration non contrôlée par la HATVP », « publication prévue au plus tard le 3 avril 2027 », « non public : la loi interdit sa diffusion ». Pour un parlementaire, la case « Déclaration de patrimoine » dit : « Consultable à la préfecture de … ; la loi interdit sa diffusion ».
- Patrimoine des ministres en fonction et des candidats : lien vers la déclaration et courte citation des totaux par catégorie, dettes comprises, jamais la déclaration recopiée ni archivée par PPF. Patrimoine des parlementaires et des élus locaux : jamais, même un seul chiffre.
- Jamais affichés : l'activité professionnelle du conjoint (décision de la propriétaire, 12 novembre 2026 : « Non »), adresses, noms du conjoint et de la famille, numéros de comptes et adresses des banques ; noms des collaborateurs (le nombre et le lien vers la liste officielle suffisent).
- Conflits d'intérêts « sans le dire » : la même fiche pour tous, « néant » compris, recopiée sans retouche, avec la date et le lien ; aucun mot comme « conflit », aucune couleur, aucune mise en avant ; participations et déports côte à côte ; un rapprochement avec un vote seulement sur un lien objectif (la même société nommée dans le texte ou la décision), jamais sur un secteur choisi par PPF. Insinuer une faute reste punissable (loi de 1881, article 29) : l'exhaustivité et l'égalité de traitement font le travail.
- Infos oubliées, ajoutées : « Activité au Parlement » dans « Votes au Parlement » (propositions de loi, amendements déposés et adoptés, questions écrites et orales, interventions, rapports ; nombres bruts avec leur définition, d'après data.assemblee-nationale.fr et data.senat.fr) ; « Organismes extra-parlementaires » et « Groupes d'amitié et d'études » dans « Parcours » ; « Sanctions disciplinaires au Parlement » dans « Justice et probité » ; « Équipe de campagne » (personnes publiques seulement) dans « Candidature et parrainages ».
- Écartés : frais de mandat individuels (non publiés), noms des donateurs particuliers (des tiers), pensions individuelles (non publiques), questionnaires d'organisations (sélection inégale).
- Fiche de candidat : un onglet « Argent et intérêts » entre « Affaires judiciaires » et « Parti » (identifiant `argent-interets`) et un widget du même nom au tableau de bord (indemnité actuelle, derniers revenus déclarés, participations déclarées).
