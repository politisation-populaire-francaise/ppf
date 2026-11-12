# Moyenne des sondages publiés : la méthode

Statut : **méthode codée le 12 novembre 2026, version 1, non compilée, à faire relire par un avocat avant l'ouverture au public.** Décision de la propriétaire du 12 novembre 2026 : « je valide tes précautions » (`docs/integration/elections.md`, sections 10.1 et 10.4). Code : `shared/core/.../core/elections/scrutins/AverageOfPolls.kt`. Ce document est écrit pour être publié tel quel, à côté de la moyenne.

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
4. **Seulement la même question.** On ne mélange jamais deux questions différentes :
   - seules les intentions de vote du **premier tour** entrent dans la moyenne ;
   - seulement entre sondages qui ont proposé **exactement les mêmes candidats**. Un sondage qui teste une autre liste de candidats pose une autre question : il a sa propre moyenne, à part, s'il y a assez de sondages pour elle ;
   - jamais d'intentions de vote du second tour, jamais de cote de popularité ni de baromètre de confiance, jamais de question dont la publication ne précise pas le tour.

## Le calcul

Pour chaque candidat, on additionne les pourcentages publiés par les sondages retenus et on divise par le nombre de sondages. **Chaque sondage compte pareil** : aucune pondération par la taille de l'échantillon, par la date ou par l'institut. Le résultat est arrondi au dixième de point (24,55 devient 24,6).

Exemple avec trois sondages fictifs : 25,0 %, 25,0 % et 24,5 % donnent 74,5 divisé par 3, soit 24,8 %.

## Le minimum : trois sondages

En dessous de **trois sondages de trois instituts différents sur la même question**, rien n'est calculé. L'écran dit : « Pas assez de sondages publiés ». Une moyenne de deux sondages en dirait plus sur un institut que sur les sondages.

## Ce qui est toujours affiché avec la moyenne

- la liste des sondages retenus, chacun avec son lien vers sa fiche complète et ses mentions ;
- pour chaque candidat, à côté de sa moyenne, **les chiffres publiés** qui ont servi au calcul, pour que chacun puisse le refaire ;
- la période (du … au …), la date du calcul et le nombre d'instituts ;
- un lien vers cette page.

La moyenne s'affiche **à part**, sous la liste des sondages, jamais mêlée à elle.

## La veille et le jour du vote

La loi interdit de publier, de diffuser et de commenter des sondages la veille et le jour de chaque tour de scrutin (loi n° 77-808 du 19 juillet 1977, article 11). Pendant ces deux jours, la moyenne est **masquée comme les sondages** : elle n'est ni affichée, ni recalculée, ni annoncée par une notification. Le masquage commence à 0 h, heure de Paris, la veille du premier jour de vote (certains territoires d'outre-mer votent un jour plus tôt) et dure jusqu'à la fin du jour du vote. Un tour de n'importe quelle élection connue de l'application masque tout.

## Ce que la méthode ne fait pas

- Elle ne corrige pas les sondages (pas de redressement, pas de « biais d'institut »).
- Elle ne tient pas compte des marges d'erreur : la moyenne de plusieurs sondages a elle aussi une incertitude, que nous ne chiffrons pas. Deux candidats proches ne sont pas départagés par elle.
- Elle ne compare pas des sondages qui ne posent pas la même question. Tant que les instituts testent des listes de candidats différentes, il y aura souvent « Pas assez de sondages publiés » : c'est voulu.
- Elle ne dit rien des candidats que les sondages n'ont pas testés.

## Les réglages, pour mémoire

| Réglage | Valeur | Dans le code |
|---|---|---|
| Version de la méthode | 1 | `AverageOfPollsMethod.VERSION` |
| Période | 30 jours, jour du calcul compris | `PERIOD_DAYS` |
| Minimum | 3 sondages de 3 instituts | `MIN_POLLS` |
| Tour | premier tour seulement | `ROUND` |
| Pondération | aucune | `meanOf` |
| Arrondi | au dixième de point, le demi vers le haut | `meanOf` |

Tout changement de la méthode change le numéro de version, se décide avant de voir ce qu'il donne pour tel ou tel candidat, s'applique à tous de la même façon et se note ici avec sa date.

## Questions pour l'avocat (rien n'est tranché)

1. Une moyenne de sondages est-elle une « opération de simulation de vote réalisée à partir de sondages liés au débat électoral » au sens de l'article 1 de la loi du 19 juillet 1977 ? Si oui, elle serait soumise aux mêmes obligations qu'un sondage (mentions de l'article 2, notice à la Commission des sondages) et cette page ne suffirait pas.
2. Le libellé imposé et l'affichage à part suffisent-ils à écarter toute confusion avec un sondage (article 12) ?
3. Les instituts ont-ils des droits sur leurs chiffres qui limiteraient leur reprise et leur moyenne ? Ce point n'a pas été étudié.
4. Le masquage jusqu'à la fin du jour du vote, plus long que la fermeture des bureaux, est un choix de prudence : est-il nécessaire, suffisant ?

Comme pour le reste de la rubrique, la relecture par un avocat est due avant l'ouverture au public ; elle ne bloque pas le développement.
