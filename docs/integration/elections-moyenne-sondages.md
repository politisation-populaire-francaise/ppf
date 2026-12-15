# Moyenne des sondages publiés : la méthode

Statut : **méthode codée le 12 novembre 2026, version 2, non compilée, à faire relire par un avocat avant l'ouverture au public.** Décision de la propriétaire du 12 novembre 2026 : « je valide tes précautions » (`docs/integration/elections.md`, sections 10.1 et 10.4) ; méthode par candidat retenue par la session directrice le même jour (section 10.5), pour répondre à sa demande d'une « moyenne globale ». Code : `shared/core/.../core/elections/scrutins/AverageOfPolls.kt`. Ce document est écrit pour être publié tel quel, à côté de la moyenne.

## Ce que c'est, et ce que ce n'est pas

Sur les écrans, la moyenne est toujours présentée par cette phrase, sans en changer un mot :

> Moyenne des sondages publiés, calculée par PPF. Ni un sondage au sens de la loi du 19 juillet 1977, ni une prévision.

- Ce n'est pas un sondage : PPF n'interroge personne. Nous ne l'appelons jamais « sondage », ni dans l'application, ni sur le site, ni dans le code.
- Ce n'est pas une prévision : la moyenne résume des chiffres déjà publiés, à une date donnée. Elle ne dit pas ce qui se passera le jour du vote.
- Ce n'est pas un classement : les candidats restent rangés par ordre alphabétique. Aucune flèche de tendance, aucun rang, aucun « en tête ».

## Quels sondages sont retenus

1. **Seulement des sondages publiés et visibles dans l'application**, chacun avec toutes ses mentions (institut, commanditaire, dates, nombre de personnes interrogées, méthode, marges d'erreur) et **sa notice à la Commission des sondages**. Un sondage sans notice n'entre pas dans le calcul.
2. **Seulement les sondages de l'élection concernée**, publiés pendant les **30 derniers jours**, jour du calcul compris. Un sondage plus ancien ne compte plus.
3. **Un seul sondage par institut : le plus récent.** Un institut qui publie souvent ne pèse pas plus qu'un autre.
4. **Seulement des intentions de vote du premier tour.** Jamais d'intentions de vote du second tour, jamais de question dont la publication ne précise pas le tour, et **jamais de cote de popularité ni de baromètre de confiance** : leurs questions diffèrent d'un institut à l'autre, ils restent listés un par un, sans moyenne.
5. **Les listes de candidats peuvent différer d'un sondage à l'autre.** Les instituts ne testent pas tous les mêmes candidats. Pour chaque candidat, on retient les sondages, parmi ceux du point 3, qui l'ont testé. L'écran l'écrit toujours sous la moyenne : « Les listes de candidats testées diffèrent d'un sondage à l'autre. »

## Le calcul

Pour chaque candidat :

1. dans chaque sondage retenu qui l'a testé, on prend son score publié. Si ce sondage l'a testé dans plusieurs hypothèses du premier tour (plusieurs listes de candidats), on prend la moyenne de ses scores dans ces hypothèses ;
2. on additionne ces scores, un par institut, et on divise par le nombre d'instituts. **Chaque institut compte pareil** : aucune pondération par la taille de l'échantillon, par la date ou par l'institut ;
3. le résultat est arrondi au dixième de point, une seule fois, à la fin (24,55 devient 24,6).

Exemple avec trois sondages fictifs : 25,0 %, 25,0 % et 24,5 % donnent 74,5 divisé par 3, soit 24,8 %. Si le premier sondage avait testé le candidat dans deux hypothèses, à 25,0 % et 27,0 %, son score pour cet institut serait 26,0 %, et la moyenne (26,0 + 25,0 + 24,5) / 3 = 25,17, affichée 25,2 %.

À côté de chaque moyenne, l'écran donne le nombre d'instituts qui ont testé le candidat et leurs scores.

**Scores bornés.** Certains sondages publient « <1 » ou « <0,5 » au lieu d'un chiffre. Ce n'est pas un nombre : il n'entre jamais dans une somme ni dans la moyenne, et il n'est jamais tracé sur la ligne de la moyenne. Pour un candidat, la moyenne se calcule sur ses scores chiffrés seulement, à partir de trois instituts ; quand tous ses scores retenus sont bornés, l'écran dit « moins de 1 % dans N sondages » (la plus grande des bornes) ; quand il a moins de trois scores chiffrés et des scores bornés, il n'a pas de moyenne. Les scores bornés restent affichés tels que publiés, à côté.

**Non-réponses.** Les lignes « Ne se prononcent pas », abstention ou vote blanc sont affichées à part, avec leur base de calcul quand la notice la donne ; elles n'entrent jamais dans la moyenne.

## Le minimum : trois instituts

Un candidat que **moins de trois instituts** ont testé n'a pas de moyenne : sa ligne n'apparaît pas, et l'écran ne laisse rien supposer à sa place. Quand aucun candidat n'atteint ce seuil, l'écran dit : « Pas assez de sondages publiés ». Une moyenne de deux sondages en dirait plus sur un institut que sur les sondages.

## Ce qui est toujours affiché avec la moyenne

- la liste des sondages retenus, chacun avec son lien vers sa fiche complète et ses mentions ;
- pour chaque candidat, à côté de sa moyenne, **les chiffres publiés** qui ont servi au calcul, pour que chacun puisse le refaire ;
- la période (du … au …), la date du calcul et le nombre d'instituts ;
- un lien vers cette page.

La moyenne s'affiche **à part**, sous la liste des sondages, jamais mêlée à elle.

## La courbe

Décision de la propriétaire du 12 novembre 2026 (section 10.6 du contrat) : au-dessus des cartes des sondages, une courbe dans le temps.

- **Les points** : chaque intention de vote du premier tour publiée est un point, placé au dernier jour des interrogations, reconnaissable par son institut ; le toucher ouvre le sondage et toutes ses mentions.
- **La ligne de la moyenne** : pour chaque candidat, la moyenne telle que la méthode ci-dessus la donnait à la fin de chaque jour où un sondage d'intentions de vote a été publié pour la première fois. Un sondage compte à partir de sa publication, jamais avant : la valeur d'un jour est celle qu'un lecteur aurait vue ce jour-là. Elle n'est tracée que les jours où elle est calculable (trois instituts au moins), et elle porte toujours le libellé de la moyenne.
- **Les baromètres de popularité** : une série par institut et par question, avec les mots exacts de la question ; jamais fusionnées entre elles, jamais moyennées.
- **La période** choisie à l'écran (3 mois, 6 mois, 1 an, tout) limite ce qui est tracé ; chaque point de la moyenne garde sa propre période de 30 jours, même si elle commence avant.
- Un tableau des valeurs est toujours affiché sous la courbe, et chaque ligne est nommée en bout de ligne, jamais par sa seule couleur.

Code : `AverageOfPollsMethod.series`, `shared/core/.../core/elections/scrutins/PollSeries.kt`.

## La veille et le jour du vote

La loi interdit de publier, de diffuser et de commenter des sondages la veille et le jour de chaque tour de scrutin (loi n° 77-808 du 19 juillet 1977, article 11). Pendant ces deux jours, la moyenne et la courbe sont **masquées comme les sondages** : elle n'est ni affichée, ni recalculée, ni annoncée par une notification. Le masquage commence à 0 h, heure de Paris, la veille du premier jour de vote (certains territoires d'outre-mer votent un jour plus tôt) et dure jusqu'à la fin du jour du vote. Un tour de n'importe quelle élection connue de l'application masque tout.

## Ce que la méthode ne fait pas

- Elle ne corrige pas les sondages (pas de redressement, pas de « biais d'institut »).
- Elle ne tient pas compte des marges d'erreur : la moyenne de plusieurs sondages a elle aussi une incertitude, que nous ne chiffrons pas. Deux candidats proches ne sont pas départagés par elle.
- Elle met côte à côte des sondages qui n'ont pas testé exactement les mêmes candidats : le score d'un candidat dépend aussi de ceux qui sont proposés avec lui. C'est pourquoi l'avertissement sur les listes testées est toujours affiché, et pourquoi les scores de chaque institut restent visibles.
- Elle ne dit rien des candidats que les sondages n'ont pas testés.

## Les réglages, pour mémoire

| Réglage | Valeur | Dans le code |
|---|---|---|
| Version de la méthode | 2 | `AverageOfPollsMethod.VERSION` |
| Période | 30 jours, jour du calcul compris | `PERIOD_DAYS` |
| Minimum | 3 instituts ayant testé le candidat | `MIN_POLLS` |
| Plusieurs hypothèses dans un sondage | moyenne de ses scores dans ces hypothèses | `compute` |
| Tour | premier tour seulement | `ROUND` |
| Pondération | aucune | `meanOf` |
| Arrondi | au dixième de point, le demi vers le haut | `meanOf` |

Tout changement de la méthode change le numéro de version, se décide avant de voir ce qu'il donne pour tel ou tel candidat, s'applique à tous de la même façon et se note ici avec sa date.

Historique :

- version 1, 12 novembre 2026 : seulement entre sondages ayant testé exactement les mêmes candidats, une moyenne par liste. Gardée comme variante (`sameCandidatesOnly = true`) pour l'après-liste officielle, quand tous les instituts testeront les mêmes candidats ;
- version 2, 12 novembre 2026 : par candidat, quelle que soit la liste testée, avec l'avertissement sur les listes (section 10.5 du contrat).

## Questions pour l'avocat (rien n'est tranché)

1. Une moyenne de sondages est-elle une « opération de simulation de vote réalisée à partir de sondages liés au débat électoral » au sens de l'article 1 de la loi du 19 juillet 1977 ? Si oui, elle serait soumise aux mêmes obligations qu'un sondage (mentions de l'article 2, notice à la Commission des sondages) et cette page ne suffirait pas.
2. Le libellé imposé et l'affichage à part suffisent-ils à écarter toute confusion avec un sondage (article 12) ?
3. Les instituts ont-ils des droits sur leurs chiffres qui limiteraient leur reprise et leur moyenne ? Ce point n'a pas été étudié.
4. Le masquage jusqu'à la fin du jour du vote, plus long que la fermeture des bureaux, est un choix de prudence : est-il nécessaire, suffisant ?

Comme pour le reste de la rubrique, la relecture par un avocat est due avant l'ouverture au public ; elle ne bloque pas le développement.
