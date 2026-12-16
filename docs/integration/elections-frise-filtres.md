# Fiche de candidat : les filtres de la frise « Historique » et de l'onglet « Votes publics »

Statut : liste complète demandée par la propriétaire le 12 novembre 2026 (« il faut compléter les filtres et être le plus exhaustif possible »). Écrite avec le code, sans compilation pour l'instant (décision du même jour). Ce document va avec `core/elections/candidat/CandidateTimeline.kt` et `PublicVotes.kt` : toute valeur ajoutée ici s'ajoute là, et inversement.

Règles communes :
- les mêmes filtres, dans le même ordre, pour chaque candidat, que sa fiche ait ou non de quoi les remplir (un filtre vide le dit en mots) ;
- un filtre ne fait que réduire ce qu'on lit : rien n'est noté, classé ni compté pour juger ;
- tout se passe sur l'appareil : le serveur n'apprend ni le candidat regardé ni les filtres choisis ;
- deux niveaux au plus : la famille (pastilles toujours visibles), puis « Filtres » (type de fait, période, assemblée, thème).

## 1. Ce qui entre dans la frise (règle d'entrée, la même pour tous)

Chaque mandat et chaque fonction non élective à son début et à sa fin, à la date que donne la source (une année seule reste une année) ; chaque fait sourcé de Voir qui nomme la personne, quel que soit son type ; chaque résultat officiel d'élection, à la date de son tour ; sa candidature datée ; chaque entrée dans un parti et chaque départ, quand la date est connue ; chaque changement de position, à la date de la seconde position ; sa réponse à la Constitution Citoyenne et Démocratique, à la date de réception. Rien n'est choisi à la main. Un mandat sans aucune date est listé à part (« Mandats sans date connue »), jamais placé à une date supposée.

## 2. Familles et types de faits

Premier niveau : neuf familles, en pastilles avec leur pictogramme et leur mot. Deuxième niveau : le type de fait, proposé dans « Filtres » une fois la famille choisie.

| Famille | Types de faits | D'où vient la donnée | État |
|---|---|---|---|
| Mandats | Début de mandat ; Fin de mandat ; Début de fonction ; Fin de fonction ; Organismes extra-parlementaires ; Groupes d'amitié et d'études | Mandats de la fiche de personne de Voir (relus avec leurs dates partielles et leur source) ; fonctions non électives (présidence de groupe, d'association d'élus), ligne `ppf-function` à part | Appliqué |
| Élections | Candidature ; Résultat du 1er tour ; Résultat du 2e tour | Fiche du comparateur (candidature) ; résultats officiels du lot 2 | Appliqué. La candidature suivra le modèle des candidatures déclarées (source et date de la déclaration) dès qu'il existera |
| Votes | Vote : pour ; contre ; abstention ; non-votant ; absent | Faits « vote » de Voir (position du vote) | Appliqué. Les votes nominatifs complets sont dans l'onglet « Votes publics », pas dans la frise (ils se comptent par centaines) |
| Déclarations | Promesse : tenue ; en cours ; abandonnée ; contredite par les actes. Discours et vote. Déclaration contredite par les faits. Déclaration officielle. Changement de position | Faits de Voir (type et statut de la promesse) ; changements de position par le format du lot 2 | Appliqué. « Changement de position » entre à la date de la seconde position, dès que son format existe (interface provisoire d'ici là, section 7) |
| Justice | Enquête ; Mise en examen ; Procès ; Condamnation en première instance ; Appel ; Condamnation définitive ; Relaxe ; Non-lieu ; Classement sans suite ; Sanctions disciplinaires au Parlement | Faits « affaire » de Voir, avec l'étape de la procédure (obligatoire) et son domaine | Appliqué. Aucune couleur d'alerte ; la présomption d'innocence est rappelée. L'onglet « Affaires judiciaires » range les affaires par domaine (section 8) |
| Parti | Adhésion ; Départ | Appartenances successives de la fiche (section 6) | Appliqué dès que les appartenances portent des dates |
| Intérêts et argent public | Intérêts ; Influence (rencontres avec des représentants d'intérêts) ; Argent public | Faits de Voir | Appliqué |
| Engagements | Réponse à la Constitution Citoyenne et Démocratique | Tableau public de la Constitution (Décider) | Appliqué |
| Autres faits | Décision officielle ; Réponse du gouvernement ; Mobilisation ; Libertés publiques | Faits de Voir qui nomment la personne | Appliqué |

Les sondages n'entrent pas dans la frise : ils ont leur widget « Popularité » et sa page de détail, masqués la veille et le jour du vote.

## 3. Périodes

« Tout » (par défaut), « 1 an », « 5 ans », « 10 ans », comptés à rebours depuis le jour de la lecture. Les mêmes quatre choix sur la frise et sur les votes. Appliqué.

À étudier plus tard, sans rien coder avant validation : « Depuis sa candidature », « Pendant le mandat en cours », une période libre entre deux dates.

## 4. Assemblées

| Assemblée | Mots du titre du mandat qui la désignent (sans accents ni majuscules), dans cet ordre |
|---|---|
| Présidence de la République | « président(e) de la République » |
| Gouvernement | « ministre », « secrétaire d'État » |
| Parlement européen | « europe » (député européen, eurodéputé) |
| Assemblée nationale | « député », « assemblée nationale » |
| Sénat | « sénat » (sénateur, sénatrice) |
| Conseil régional | « régional » |
| Conseil départemental | « départemental », « conseil général », « conseiller général » |
| Intercommunalité | « métropol », « communaut », « intercommunal » |
| Commune | « maire », « municipal », « adjoint » |

Comment un point de la frise reçoit son assemblée :
- un mandat : par la règle de mots ci-dessus, publiée et la même pour tous ; un titre qu'aucun mot ne désigne reste sans assemblée et n'apparaît alors que sans ce filtre ;
- un vote (ou un « discours et vote ») : l'assemblée où la personne siégeait à cette date, si un seul mandat parlementaire de sa fiche couvre la date ; sinon rien n'est supposé ;
- les autres faits : pas d'assemblée.

Limite connue : la règle lit un titre libre. Une donnée structurée (un champ « assemblée » sur chaque mandat et sur chaque fait de vote) serait plus sûre : à prévoir avec la session « base de données » (section 7).

Dans l'onglet « Votes publics », le filtre des assemblées est celui des données ouvertes : Assemblée nationale, Sénat, Parlement européen.

## 5. Thèmes

Les quinze thèmes des revendications, dans leur ordre habituel : Société, Santé, Éducation, Travail, Pouvoir d'achat, Logement, Transports, Environnement, Services publics, Démocratie, Justice, Fiscalité, Agriculture, Numérique, Culture.

- Frise : un fait porte les thèmes de ses mots-clés (les mêmes mots-clés et synonymes que les revendications). Appliqué ; un fait sans mot-clé n'apparaît que sans ce filtre.
- Votes publics : les thèmes du comparateur de l'élection, par la règle de mots publiée dans sa fiche (D-117) : un scrutin entre dans un thème si son titre officiel contient un des mots du thème. Classement automatique, annoncé comme tel à l'écran.

Sous-thèmes : aucun pour l'instant. L'arbre des thèmes et sous-thèmes est écrit par le lot 3 dans `docs/integration/elections-criteres.md` ; la frise reprendra le même arbre quand il sera validé, pour que les deux écrans parlent des mêmes thèmes.

## 6. Onglet « Votes publics »

Deux listes, toujours tous les scrutins publics, sans sélection éditoriale :

| Filtre | Votes en tant qu'élu | Votes du parti |
|---|---|---|
| Recherche dans les titres officiels | Oui | Oui |
| Période (Tout, 1 an, 5 ans, 10 ans) | Oui | Oui |
| Thème (règle de mots du comparateur) | Oui | Oui |
| Assemblée (Assemblée nationale, Sénat, Parlement européen) | Oui | Oui |
| Position : pour, contre, abstention, non-votant (les quatre, toujours ensemble) | Oui | Non : un parti n'a pas de position calculée, ses votes restent quatre nombres (D-117) |
| Parti : un accordéon par parti, le parti actuel ouvert en premier, puis les anciens du plus récent au plus ancien, chacun borné à sa période (décision du 12 novembre, vers 11 h) | Sans objet | Oui |

Chiffres calculés affichés (décision du 12 novembre, vers 11 h : « on ne classe rien du tout, on liste et affiche des faits »), chacun avec sa méthode et ses nombres bruts, jamais un tri ni un rang :
- participation de la personne aux scrutins publics : le taux, les deux nombres bruts, la période et la définition de Voir (D-065), au-dessus de la liste de ses votes ;
- position la plus nombreuse des élus d'un parti sur chaque scrutin, en un mot à côté des quatre nombres ; à égalité entre deux positions, « ses élus se sont partagés ».

Sources : votes nominatifs des données ouvertes des assemblées (mandat en cours) quand la fiche porte l'identifiant officiel de l'élu, sinon les faits « vote » de Voir ; pour le parti, l'historique des scrutins par parti (Assemblée nationale depuis 2012, Sénat depuis 2006, Parlement européen depuis 2019). Un candidat sans mandat parlementaire lit « Pas de mandat parlementaire : aucun scrutin public ne porte son nom », et les votes de son parti restent à part, jamais attribués à la personne.

## 8. Onglet « Affaires judiciaires » : domaines et nombres (décision du 12 novembre, vers 12 h)

Quatre sections, dans cet ordre pour tous, chacune avec ses quatre nombres comptés de la même façon (condamnations définitives, procédures en cours, accusations publiques, relaxes, non-lieux et classements), jamais additionnés en un total :

| Section | Domaines |
|---|---|
| Violences et violences sexistes et sexuelles (en tête, avec son pictogramme) | Violences ; Violences sexistes et sexuelles |
| Probité et argent public | Probité et argent public |
| Exercice des fonctions | Exercice des fonctions |
| Autres infractions | Autres infractions ; une affaire dont le domaine n'est pas renseigné y est placée et le dit (« Domaine non renseigné ») |

Dans chaque section : condamnations définitives (peine prononcée et exécutée visibles), procédures en cours (étape exacte et datée), accusations publiques (« Allégué », « Selon … », nombre de personnes qui accusent tel que la source le donne, réponse publique de la personne, suite connue), puis relaxes, non-lieux et classements. Une condamnation amnistiée ou effacée par la réhabilitation n'est pas inscrite. Le widget « Justice et probité » reprend les quatre nombres de chaque section et mène à l'onglet.

Domaines, sections, accusations publiques et nombres : ceux du lot 2 (`core/elections/justice/`). Le domaine d'une affaire de Voir est lu sur `ppf-justice-domain` (`violences`, `violences-sexistes-sexuelles`, `probite`, `fonctions`, `autres`), à défaut sur `ppf-case-domain` ; sans domaine, l'affaire va dans « Autres infractions » et le dit.

## 7. Ce qui manque en données, pour la session « base de données » et les autres lots

1. **Déclarations et changements de position** : leurs formats viennent du lot 2. D'ici là la fiche les lit par une interface provisoire (`CandidateStatementsSource` : une déclaration datée, sourcée, avec son thème ; un changement de position fait de deux déclarations sur un même sujet). L'onglet « Discours », la famille de la frise et le filtre existent déjà, vides.
2. **Appartenances successives à un parti** : lues sur la fiche de personne par l'étiquette `ppf-party-membership` (en-tête proposé : `party-membership: parti | nom | du | au | type de source | nom de la source | adresse | nature | organe parlementaire`). Dates : année, mois ou jour, tels que la source les donne. Nature : `parti` (par défaut) ou `mouvement` (affiché en texte avec sa source, sans lien). Organe : l'identifiant du même parti dans l'historique des assemblées (`an:PO…`), qui relie l'accordéon des votes à l'onglet « Parti ». L'outil de signature doit apprendre cet en-tête. Sans lui, seul le parti actuel de la fiche apparaît, sans dates.
3. **Assemblée d'un mandat ou d'un vote** : aujourd'hui déduite du titre (section 4) ; un champ structuré serait plus sûr.
4. **Thème des faits** : il dépend des mots-clés saisis sur chaque fait ; un fait sans mot-clé échappe au filtre.
5. **Votes nominatifs passés** : les données ouvertes ne donnent les votes personnels que pour le mandat en cours ; l'historique ne garde pas de noms (D-066).
6. **Sondages** : lus par `PollCatalog.visibleScoresOf` du lot 2 (masqués la veille et le jour du vote). La moyenne validée par la propriétaire attend son modèle (`core/elections/scrutins/`) ; la fiche a son emplacement, sous la liste, avec le libellé exact.

## 9. Argent et intérêts, activité au Parlement (décision du 12 novembre, vers 12 h 15)

Onglet « Argent et intérêts » (`argent-interets`), entre « Affaires judiciaires » et « Parti » : six rubriques dans le même ordre pour tous (Rémunérations, Revenus déclarés, Fonctions et participations, Patrimoine, Intégrité, Campagnes), chaque ligne avec sa source, sa date et son état en mots (« Barème officiel », « Montant déclaré », « Néant déclaré », « Déclaration non contrôlée par la HATVP », « Publication prévue au plus tard le … », « Non public : la loi interdit sa diffusion »). Jamais de nom de conjoint, d'adresse, de compte ni de collaborateur ; aucun mot comme « conflit », aucune couleur, aucun rapprochement automatique avec les votes. Widget du même nom : indemnité actuelle, derniers revenus déclarés, nombre de participations déclarées.

« Activité au Parlement » (onglet « Votes publics », sous la participation) : propositions de loi, amendements déposés et adoptés, questions écrites et orales, interventions, rapports, en nombres bruts avec leur définition. Les organismes extra-parlementaires, les groupes d'amitié et d'études et les sanctions disciplinaires entrent dans la frise à leur date (filtres ci-dessus). Argent et activité : catalogue du lot 2 (`core/elections/argent/`). Organismes, groupes et sanctions : interface provisoire `CandidateParliamentSource`, vide d'ici là.
