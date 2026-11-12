# Brainstorming : cahier fonctionnel

Brouillon de travail pour `cahier-fonctionnel.md`. On y note les idées nouvelles, les questions et les remises en question. Rien de ce qui figure ici n'est validé tant que l'entrée n'a pas le statut « Intégré ».

Statuts possibles : Idée, Question, À étudier, À valider, Intégré le [date], Rejeté le [date].

---

### [2026-11-12] Rubrique « Élections » : comparateur à critères multiples, pages des scrutins, fiche de candidat en tableau de bord
- Statut : Intégré le 2026-11-12 pour l'essentiel (D-250 à D-255) ; reste ouvert : la moyenne des sondages ; cahiers définitifs à mettre à jour avec son accord
- Concerne : cahier-fonctionnel.md (M13.7 : DE-16, DE-28, DE-30, DE-33 ; M17 : VO-10 à VO-15, VO-30, VO-37, VO-39 ; TE-04) ; cahier-des-charges.md (9.2, 9.8) ; `docs/integration/comparateur-2027.md` (D-117) ; conception et découpage : `docs/integration/elections.md` ; menu : brainstorming-ergonomie.md, E-07
- Contexte : ses mots sont recopiés en tête de `docs/integration/elections.md`. En résumé : une catégorie principale « Élections » dont l'accueil est un comparateur (au moins deux candidats, critères cochés du plus large au plus précis, « pouvoir comparer absolument tout ») ; une ligne par scrutin, la présidentielle en rouge et gras ; une fiche de candidat dont le premier onglet est un tableau de bord à widgets, avec une frise verticale ; le tout « épuré, design, moderne, lisible et assez ludique ».
- Ce qui existe déjà et sera réutilisé, pas recopié : comparateur DE-16 (grille candidats par thèmes, votes des partis, gel, photos), calendrier électoral DE-28, fiches de personnes et de partis de Voir avec leurs faits (votes, promesses, paroles et votes, affaires, déclarations contredites par les faits), tableau de la Constitution Citoyenne et Démocratique.
- Ce qui est nouveau par rapport aux cahiers : le choix libre des candidats et des critères ; les résultats électoraux passés par candidat ; la cote de popularité ; les changements de position ; la frise de carrière ; un comparateur et des pages pour tous les scrutins, pas seulement la présidentielle ; le déplacement du comparateur et du calendrier de Décider vers la nouvelle rubrique.
- Ce que ses cahiers et décisions fixent déjà (appliqué sans redemander) : traitement identique, ni note ni classement ni score de proximité, ordre alphabétique, « déclaration contredite par les faits » et non « mensonge », écart entre parole et vote montré « sans aucun verdict », établi, allégué et en cours d'enquête toujours visibles, tous les scrutins publics sans sélection, gel la veille et le jour du vote, choix gardé sur l'appareil, personnes fictives dans le dépôt public, avocat avant l'ouverture publique.
- Points ouverts, avec la recommandation :
  1. **Cote de popularité.** La conception du 7 novembre dit « Pas de sondage » ; sa demande du 12 veut une cote « basée sur des infos sourcées ». La loi n° 77-808 (lue sur Légifrance le 12 novembre 2026) impose des mentions à chaque reprise d'un sondage et interdit toute publication la veille et le jour du vote ; les baromètres de popularité y sont soumis pour la présidentielle de 2027 (communiqué de la Commission des sondages du 15 avril 2026). A, les sondages publiés, un par un, chacun avec institut, commanditaire, dates, effectif, marges d'erreur et lien vers sa notice officielle, sans moyenne ni courbe calculée par PPF, masqués la veille et le jour du vote (recommandé : au plus près de sa demande, à faire relire par l'avocat) ; B, un simple lien vers les notices de la Commission des sondages (aucun risque, mais ce n'est plus une cote) ; C, rien, seulement les scores réels des élections passées.
  2. **Qui figure comme candidat avant la liste officielle** (fin mars 2027). Sa règle du 7 novembre (D-117) : « les candidats déclarés qui le demandent ». Sa demande du 12 : « tous les candidats qui se présentent ». A, sur les pages des scrutins, toute personne dont la candidature est déclarée publiquement, avec la source et la date de sa déclaration, selon un critère unique publié ; le comparateur de programmes garde la règle du 7 novembre jusqu'à la liste officielle (recommandé) ; B, tous les déclarés partout, comparateur compris (charge de relecture multipliée : une quarantaine de personnes déclarées début novembre selon un recensement citoyen non officiel) ; C, personne avant la liste officielle.
  3. **Jeux.** « À l'aveugle » (des mesures sans le nom du candidat, on retourne la carte) et « Qui a voté quoi ? » (quiz de connaissance, aucun score sur un candidat, rien d'enregistré) : maintenant ou après le premier jet (recommandé : après). Le quiz de positionnement reste la boussole DE-33, prévue plus tard.
- Limites à connaître : les votes à main levée ne sont pas enregistrés, seuls les scrutins publics le sont ; un candidat sans mandat parlementaire n'a aucun vote personnel ; aucune base publique ne recense les enquêtes et condamnations, tout y est rédigé à la main selon la méthode M17 ; programmes, promesses, changements de position et frises sont entièrement éditoriaux (estimation : 250 à 400 heures de relecture pour douze candidats).
- Coût : gratuit pour le développement. L'avocat avant l'ouverture publique est déjà prévu (cahier des charges, 9.8) ; ses questions sont listées dans `docs/integration/elections.md`, section 8.
- Décision (propriétaire, 12 novembre 2026) : point 1, « oui on respectera la loi », option A, et elle demande en plus une moyenne globale (à l'étude) ; point 2, « oui tous les candidats déclarés publiquement jusqu'à la liste officielle » ; point 3, « non pas de jeux, c'est un site quand même sérieux ». Elle ajoute : vraies informations dès maintenant, base de données à constituer par une session dédiée ; précisions sur les écrans dans `docs/integration/elections.md`, section 10.

### [2026-11-11] Nouveau nom : Constitution Citoyenne et Démocratique
- Statut : Intégré le 2026-11-11 (D-154)
- Description : décision de la propriétaire, relayée par le chef d’équipe, mot pour mot : « le pacte démocratique/pacte citoyen et démocratique doit devenir partout y compris dans les documents du projet : Constitution Citoyenne et Démocratique ». Le « Pacte démocratique » (ou « pacte citoyen et démocratique ») s’appelle désormais partout « Constitution Citoyenne et Démocratique », dans ce document comme ailleurs ; les entrées anciennes sont réécrites avec le nouveau nom, leur contenu ne change pas. Les identifiants techniques (`ppf-pacte-*`, type `pacte`) restent les mêmes.

### [2026-11-09] DE-30 Questions citoyennes aux candidats : qui propose, quelle sélection, quand, comment répondre
- Statut : À valider
- Concerne : cahier-fonctionnel.md (M13.7, DE-30 ; DE-16, DE-25) ; cahier-des-charges.md (section 9.2) ; conception `docs/integration/questions-aux-candidats.md`
- Contexte : DE-30 ouvre en janvier 2027. Les règles de traitement identique sont fixées (mêmes questions, même jour, même délai, absence de réponse affichée, ordre alphabétique). Quatre choix restent avant de coder.
- Options, avec la recommandation :
  1. **Qui propose** : A, toute personne avec un compte, relecture par l'équipe sur la forme seulement (une question pour tous, qui ne vise aucun candidat), motif des refus publié (recommandé) ; B, questions issues d'une délibération (DE-25), plus lent ; C, présélection par l'équipe (écarté : ce serait l'équipe qui choisit).
  2. **Sélection** : A, les dix questions les plus soutenues par les citoyens, deux au plus par thème, à égalité la plus ancienne (recommandé) ; B, la même règle avec les seuls bulletins vérifiés (plus robuste aux faux comptes, mais exclut les non vérifiés) ; C, sans limite par thème.
  3. **Envoi et délai** : A, envoi le lundi 1er mars 2027, 21 jours pour répondre, le même délai pour un candidat ajouté plus tard (recommandé) ; B, envoi le jour de la liste officielle des candidats (délai très court avant le premier tour). Propositions du 4 au 24 janvier, vote du 25 janvier au 14 février 2027 ; calendrier recalé sur le décret de convocation.
  4. **Réponse** : A, par écrit depuis l'adresse officielle de la campagne, 1 500 caractères au plus par question, publiée telle quelle avec sa date et la mention « réponse transmise par l'équipe de campagne », original archivé et horodaté (recommandé) ; B, signée depuis un compte certifié du candidat (demande une certification des candidats, comme DE-23) ; C, A puis B.
- Coût : gratuit (serveur et urnes existants). Avocat avant l'ouverture des propositions (section 9.8), déjà prévu.
- Décision : en attente (chef d'équipe, par délégation de la propriétaire).

### [2026-11-09] Délégué à la protection des données avant l'ouverture publique
- Statut : À valider (par la propriétaire elle-même : budget et juridique)
- Concerne : cahier-des-charges.md (sections 5, 9.8 et 12) ; toute la plateforme (votes, soutiens, engagements, questionnaire M26) ; analyse `docs/integration/questionnaire-aipd.md` (section 7, point 4)
- Contexte : le RGPD (article 37, paragraphe 1, c) impose de désigner un délégué à la protection des données quand l'activité de base consiste à traiter à grande échelle des catégories particulières de données (article 9 : les opinions politiques en font partie). PPF recueillera des votes, des soutiens, des engagements et, avec M26, des réponses sur le bord politique. L'analyse d'impact de M26 (9 novembre 2026) conclut que la désignation semble obligatoire avant l'ouverture publique.
- Options à présenter à la propriétaire (aucune n'est engagée) :
  - **A. Un délégué bénévole**, membre de l'association, formé (la CNIL propose une formation en ligne gratuite). Avantages : gratuit. Inconvénients : il doit être compétent et ses autres missions ne doivent pas entraîner de conflit d'intérêts (article 38, paragraphe 6) : ni la présidence ni la responsabilité technique, par exemple.
  - **B. Un délégué partagé** avec d'autres associations, qui exerce ses missions sur la base d'un contrat de service (article 37, paragraphe 6). Coût : à chiffrer.
  - **C. Un délégué externe** (cabinet ou avocat), lui aussi sous contrat de service. Coût : à chiffrer, probablement hors du budget de mise en route de 300 €.
- Recommandation : faire confirmer l'obligation par l'avocat (déjà prévu avant l'ouverture, cahier des charges, section 9.8), puis A si un membre compétent et indépendant se présente, sinon chiffrer B et C.
- Décision : en attente. Le chef d'équipe (9 novembre 2026, 8 h 45) : « question pour la propriétaire avant l'ouverture publique, à confirmer par l'avocat, aucune dépense ». Rien ne bloque le développement : la question doit être tranchée avant l'ouverture publique.

### [2026-11-09] M26 : analyse d'impact du questionnaire citoyen, choix avant de coder
- Statut : Décidé par le chef d'équipe (délégation) le 2026-11-09 pour les points 1, 2, 3 et 5 ; point 4 ouvert (entrée « Délégué à la protection des données » ci-dessus) ; rien à coder avant la relecture juridique de l'analyse
- Concerne : cahier-fonctionnel.md (M26, PR-01 à PR-07 ; DE-21) ; cahier-des-charges.md (sections 5 et 9.8) ; analyse `docs/integration/questionnaire-aipd.md`
- Contexte : le cahier demande une analyse d'impact avant le lancement de M26. Première version écrite le 9 novembre 2026. Elle relève que la liste anonyme des bulletins, publiée à la clôture pour le recomptage (D-110), réidentifierait des votants si les réponses du questionnaire y figuraient (département peu peuplé, âge, sexe, bord politique, vote).
- Choix à valider, avec la recommandation :
  1. **Réponses hors de la liste publiée, effacées après agrégation** (mesures M1 et M2). Option A (recommandée) : la liste publiée garde le vote et le recomptage, le serveur publie des répartitions signées puis efface les réponses bulletin par bulletin ; on recompte les votes, pas les réponses. Option B : réponses dans un bulletin séparé, sans lien avec le vote ; mais on perd ce que M26 veut montrer (qui soutient quoi). Option C : tout publier ; écartée (réidentification).
  2. **Seuil *k* par case** (PR-04) : recommandé 20 ; une seule catégorie à la fois face au vote, jamais deux croisées.
  3. **Département ou région** : recommandé, la région pour une question nationale, le département seulement pour une question départementale ou plus large si chaque case dépasse le seuil.
  4. **Délégué à la protection des données** (RGPD, article 37, 1, c) : la désignation semble obligatoire avant l'ouverture publique (opinions politiques à grande échelle : votes, soutiens, questionnaire) ; à faire confirmer par l'avocat ; délégué bénévole, mutualisé ou externe (coût à chiffrer, aucune dépense engagée).
  5. Libellés neutres des hauteurs du baromètre (point d'attention n° 9) et durée de la session (30 minutes proposées).
- Décision du chef d'équipe, par délégation de la propriétaire (9 novembre 2026, 8 h 45), consignée sous D-150 :
  1. oui : les réponses n'apparaissent jamais dans la liste publiée ; répartitions signées, puis effacement bulletin par bulletin ;
  2. oui : une case n'est affichée qu'à partir de 20 personnes, une seule catégorie à la fois ;
  3. oui : la région pour une question nationale ;
  4. délégué à la protection des données : question pour la propriétaire avant l'ouverture publique, à confirmer par l'avocat, aucune dépense (entrée ci-dessus) ;
  5. oui : mots neutres ; 30 minutes en mémoire au plus.
  - « Rien à coder de M26 avant la relecture juridique de l'analyse. »

### [2026-11-09] DE-09 « Interpeller ses élus » : le suivi public des réponses
- Statut : Décidé par le chef d'équipe (délégation) le 2026-11-09, à intégrer au cahier fonctionnel
- Concerne : cahier-fonctionnel.md (M13.1, DE-09 ; DE-23) ; conception `docs/integration/interpeller-ses-elus.md`
- Contexte : DE-09 demande des « modèles de courrier à personnaliser » et un « suivi public des réponses reçues ou non, sans données personnelles au-delà du mandat public ». La première partie est faite le 9 novembre 2026 (modèles remplis sur l'appareil et envoyés par la personne elle-même ; PPF n'envoie rien et ne garde rien). La seconde dit publiquement, d'un élu nommé, s'il a répondu : elle demande une décision.
- Options :
  - **A. Pas de suivi public pour l'instant.** Chacun peut noter sur son appareil s'il a reçu une réponse (privé, effaçable). Avantages : aucun risque juridique, rien sur le serveur. Inconvénients : la pression collective sur les élus reste invisible. Coût : nul.
  - **B. Un compteur anonyme et les réponses signées des élus (DE-23).** Après l'envoi, « J'ai envoyé ce courrier » ajoute 1 à un compteur public par élu et par modèle, sans compte ni lien avec la personne (preuve de travail auto-hébergée, limites de débit) ; la réponse n'est comptée que si l'élu la publie lui-même, signée, depuis un compte d'élu certifié (DE-23), avec le même affichage pour tous : « N citoyens disent lui avoir écrit ; réponse publique : oui (date) ou pas encore ». Avantages : rend visible la demande des citoyens sans exposer personne ; une seule source pour la réponse, l'élu lui-même. Inconvénients : un compteur déclaratif peut être gonflé (parade : preuve de travail, plafond par appareil et par jour, mention « déclaratif ») ; dire qu'un élu nommé n'a « pas encore » répondu relève de la méthode M17 et du droit de réponse ; relecture par un avocat avant la mise en ligne. Coût : gratuit (serveur existant).
  - **C. Les citoyens publient la réponse reçue** (copie ou capture), relue par l'équipe. Avantages : montre les vraies réponses. Inconvénients : authenticité impossible à garantir, courrier privé de l'élu publié sans son accord, risque de diffamation, charge de relecture. Coût : temps de l'équipe.
- Recommandation : **A maintenant, B avec DE-23** (après l'avis de l'avocat, en même temps que les réponses signées des élus) ; C écartée.
- Décision du chef d'équipe, par délégation de la propriétaire (9 novembre 2026, 1 h 35 ; « transparence d'abord, pousser au maximum ce qu'un citoyen peut faire, avocats à la fin ») : **B comme cible, A tout de suite comme première étape, C écartée.**
  - Maintenant (A) : chacun note en privé, sur son appareil, qu'il a écrit et s'il a reçu une réponse.
  - Avec DE-23 (B, au même moment) : deux compteurs publics, « N citoyens disent lui avoir écrit » et « N disent avoir reçu une réponse » ; chaque déclaration passe par un jeton anonyme (une personne, une voix, comme les urnes), jamais reliée à un compte ; mention visible « déclaré par des citoyens, non vérifié » (méthode établi, allégué) ; même règle pour tous les élus, aucun classement ; affichage seulement à partir de 5 déclarations ; les réponses que l'élu publie lui-même depuis son compte certifié, avec son droit de réponse.
  - Avocat : relecture avant l'ouverture publique, comme pour tout le reste (cahier des charges, section 9.8).

### [2026-11-08] Brainstorming de la nuit : fonctionnalités indispensables, innovantes et pertinentes
- Statut : Intégré le 2026-11-08 (cahier fonctionnel 2.1, cahier des charges 2.2)
- Concerne : cahier-fonctionnel.md (M1, M2, M4, M5, M6, M12, M13.1, M13.5 à M13.7, M14, M16 à M18, M20 à M25, M27, M29, M32 à M35, annexes B à D) ; cahier-des-charges.md (sections 3.2, 3.3, 3.4.2, 3.5, 3.8, 4.1, 5.1, 5.2, 5.7, 5.8, 5.11 à 5.13, 6 à 10, 12)
- Contexte : mandat de la propriétaire du 7 novembre 2026, 23 h : « brainstormer sur les fonctionnalités indispensables, innovantes et pertinentes », intégrer les décisions au cahier fonctionnel et mettre à jour le cahier des charges ; pour les décisions : « Pour les decisions a prendre, je suis tes recommandations ».
- Sources : 30 idées des pôles (Voir, Comprendre, Agir, Décider, Communauté, Directeur technique) et 41 idées de trois agents de recherche (démocratie et redevabilité ; mobilisation, sécurité et résilience ; expérience, engagement et inclusion), avec les sources citées dans leurs rapports. Les doublons sont fusionnés.
- Légende : **Tôt** = dans les prochaines vagues, avant la présidentielle d'avril 2027 ; **Plus tard** ; **Écarté**.
- Décisions du chef d'équipe par délégation de la propriétaire (8 novembre 2026), par pôle, avec le nouvel identifiant :
  - **Voir**
    - Alerte « mes élus ont voté » et alertes sur un mot suivi, triées sur l'appareil (fusion d'une idée de Voir et d'une idée de l'agent démocratie) : Tôt, VO-34 (M20, avec Communauté pour les notifications).
    - Présence et délégations par groupe et par chambre, sans classement d'élus : Tôt, VO-35 (M20).
    - Applicomètre (décrets d'application attendus et publiés) : Tôt, VO-36 (M20), licence du baromètre à vérifier.
    - Parrainages de la présidentielle 2027 : Tôt (février et mars 2027), VO-37 (M20), affiché aussi dans le comparateur (DE-16) et dans Mes élus (TE-01).
    - « Que sont devenues nos paroles ? » (Convention citoyenne pour le climat, grand débat et cahiers de doléances) : Tôt, VO-38 (M4).
    - Écart entre vote et parole, côte à côte et sans verdict : Tôt après l'alerte, VO-39 (M17).
    - Comptage de foule participatif (méthode de Jacobs) : Tôt après la carte de la manifestation, VO-40 (M2 ; outil d'Agir, urne de Décider).
    - Délai de réponse des ministères aux questions écrites : Tôt, VO-41 (M20) ; questions citoyennes : Plus tard.
    - « Ce que cette loi change pour moi » : promu de Plus tard à Tôt, ligne CO-15 modifiée (M22, avec Comprendre).
    - Journal des textes officiels modifiés : Plus tard, VO-42 (M4), accès gratuit à l'API de Légifrance (PISTE) à créer par la propriétaire.
    - Ce que le Parlement a changé dans le texte : Plus tard, VO-43 (M20), licence du code de La Fabrique de la loi à étudier.
    - Contributions extérieures (« portes étroites ») au Conseil constitutionnel : Plus tard, VO-44 (M20).
    - Observatoire des blocages avec OONI : Plus tard, VO-45 (M17, prolonge VO-26).
    - Budget de ma commune : déjà prévu, ligne VO-32 complétée (M21, avec Comprendre).
  - **Comprendre**
    - « Vacciner contre l'intox » (pré-démystification des techniques de manipulation) : Tôt, CO-23 (M6).
    - Kit d'atelier d'éducation populaire, mode animation hors ligne sans compte : Tôt, CO-24 (M23).
    - Fiches en cartes verticales et carrousel portant le code de vérification : Tôt, CO-25 (M6).
    - « Cette fiche vous a aidé ? », sans compte ni texte libre : Tôt, CO-26 (M6).
    - Carnet de route privé, sans série ni points : Tôt, CO-27 (M23, avec Communauté pour Mon espace).
    - Suis une loi qui me concerne : Tôt après l'alerte de Voir, CO-28 (M13.1, avec Voir).
    - Vérifier une image qui circule (empreinte visuelle sur l'appareil) : Tôt, deuxième vague, CO-29 (M6), licence de PDQ à vérifier.
    - Fiches essentielles dans les langues de France : Plus tard, CO-30 (M32).
  - **Agir**
    - Minuteur « sans nouvelles de moi », alertes déposées chiffrées à l'avance chez les proches : Tôt, AG-55 (M25, avec Communauté pour les cercles).
    - Préparer mon téléphone avant la manifestation : Tôt, AG-56 (M25), avocat.
    - Soutien aux personnes interpellées : Tôt, AG-57 (M25), données d'infractions (RGPD, article 10), avocat.
    - Caméra protégée : Tôt pour la galerie chiffrée, Plus tard pour l'envoi continu, AG-58 (M5), coût du stockage vidéo à présenter.
    - Kit contre le harcèlement et la divulgation d'informations personnelles : Tôt, deuxième vague, AG-59 (M25).
    - Simulateur du gréviste : Tôt, AG-60 (M35).
    - Affiche et tract à code QR (fusion d'une idée d'Agir et d'une idée de l'agent expérience) : Tôt, AG-61 (M12).
    - « Et après ? », suites sourcées d'une mobilisation : Tôt, AG-62 (M1, avec Voir pour la chronologie).
    - Créneaux de bénévolat : Tôt, deuxième vague, AP-11 (M12).
    - Mes proches à mobiliser, liste privée sur l'appareil : Tôt, AG-63 (M12).
    - Agenda fédéré ActivityPub et diffusion vers le fédivers (fusion de trois idées) : Plus tard (phase 3), AG-64 (M1, avec le Directeur technique).
    - Relais radio longue portée (LoRa) : Plus tard (phase 4), AG-65 (M25), achat des radios à présenter.
  - **Décider**
    - « Mon bulletin a été compté » : Tôt, DE-29 (M16).
    - Questions citoyennes aux candidats 2027 : Tôt (ouverture en janvier 2027), DE-30 (M13.7), avocat.
    - Demandes d'accès aux documents administratifs (CRPA, CADA, lien vers Ma Dada) : Tôt, DE-31 (M13.1 suite).
    - Observer son conseil municipal : Tôt pour le guide, Plus tard pour le relevé des délibérations, DE-32 (M13.1 suite, avec Comprendre).
    - Boussole 2027 (type Wahl-O-Mat) : Plus tard, DE-33 (M13.7), neutralité des thèses : avocat.
    - Carte des opinions (type Pol.is) : Plus tard, conception à étudier, DE-34 (M13.5).
    - Jury citoyen tiré au sort pour le suivi de la Constitution Citoyenne et Démocratique : Plus tard (après l'élection), DE-35 (M13.5), avocat.
    - Budget du peuple : Plus tard (automne 2027), DE-36 (M13.6).
    - Collectivités partenaires : Plus tard, DE-37 (M13.5), avocat.
    - Délégation de vote par thème (démocratie liquide) : **Écarté**, contraire à l'urne anonyme (D-110) ; inscrit à l'annexe D du cahier fonctionnel.
    - Audition publique au second seuil (agent démocratie) : **Écarté**, car la propriétaire a décidé le 7 novembre 2026 que l'équipe dépose une pétition officielle quand une revendication prend de l'ampleur ; inscrit à l'annexe D.
  - **Communauté**
    - Fil fini et explicable (« Vous êtes à jour », « Pourquoi je vois ça ? », heures de silence) : Tôt, S-145 (M18, nouveau tableau du module).
    - « Ma semaine », résumé hebdomadaire sur l'appareil (fusion d'une idée de Communauté et d'une idée de l'agent expérience) : Tôt, TE-10 (M27).
    - Déclarer mon compte compromis, avec une clé de secours créée avec le compte (fusion d'une idée de Communauté et d'une idée de l'agent sécurité) : Tôt, conception immédiate, S-146 (M16, avec Décider), proposition NIP-41 à étudier.
    - Salon d'accueil des nouveaux et kit d'accueil par collectif : Tôt, S-147 (M14).
    - Mode simple et accompagnant : Tôt, S-148 (M32, avec Comprendre pour l'audio).
    - Engagements de conception loyale : Tôt, PP-09 (M34).
    - Messages relayés avec leur provenance : Tôt, deuxième vague, S-149 (M14).
    - Réunion de collectif clé en main dans un salon : Tôt, deuxième vague, S-150 (M24, avec Agir).
    - Mode appareil partagé : Plus tard, S-151 (M29).
    - Notes de contexte communautaires au-delà des clivages : Plus tard, à étudier, S-152 (M18).
  - **Directeur technique** (cahier des charges 2.2)
    - Versions vérifiables par tous (recompilation par un tiers, journal public des empreintes) : Tôt, sections 4.1, 5.11 et 8.
    - Liste d'adresses de secours signée, DoH, ECH et sonde de blocage désactivée par défaut (fusion d'une idée du Directeur technique et d'une idée de l'agent sécurité) : Tôt, sections 3.3 et 5.2 ; ligne S-47 complétée.
    - Mode sobre automatique en cas d'afflux et test de charge avant chaque mise en production : Tôt (avant le lancement), sections 3.5 et 6.
    - Page publique de transparence technique : Tôt ; canari mensuel : avocat ; sections 5.7, 9.4 et 9.8.
    - Ponts Tor et relais Snowflake volontaire désactivé par défaut : Plus tard (phase 3), conçus dès maintenant, section 5.2.
    - Code PIN de contrainte : Plus tard, avis d'avocat indispensable (Code pénal, articles 434-4 et 434-15-2) ; ligne S-44 complétée, sections 5.13 et 9.8.
    - Stockage des vidéos de la caméra protégée et radios LoRa : dépenses à présenter à la propriétaire le moment venu, section 12.
- Exigences induites ajoutées au cahier des charges : clé de secours créée avec chaque compte (3.2) ; galerie chiffrée hors de la galerie du téléphone, alertes du minuteur déposées chiffrées à l'avance chez les proches, tri des alertes sur l'appareil sans envoyer les mots suivis, données d'infractions chiffrées de bout en bout et effacées rapidement (nouvelle section 5.13) ; huit points ajoutés à la liste de relecture par un avocat (9.8).
- Points restés « À étudier » (rien de ce qui en dépend n'est codé avant leur conception) :
  - carte des opinions (DE-34) : incompatible en l'état avec l'urne anonyme, qui ne relie pas les votes d'une même personne dans une conversation ; à étudier avec une analyse d'impact ;
  - notes de contexte communautaires (S-152) : analyse d'impact, jetons anonymes ;
  - code PIN de contrainte (S-44) : après l'avis d'un avocat.
- Décision : intégré le 8 novembre 2026 au cahier fonctionnel 2.1 et au cahier des charges 2.2 par le chef d'équipe, par délégation de la propriétaire. Copies locales modifiées par l'IA ; à reporter dans le projet claude.ai.

### [2026-11-07] Espace « Décider » : première version et questions ouvertes
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md, M10 (pétitions), M13.5 (Constitution Citoyenne et Démocratique) ; inventaire, DE-07 et DE-08
- Description : première version codée le 7 novembre 2026 avec des contenus [EXEMPLE] (D-059 à D-061) : pétitions officielles avec leurs seuils réels et ce qu'ils ne garantissent pas, Constitution Citoyenne et Démocratique avec son tableau public identique pour tous. Le droit a été revérifié le 7 novembre 2026 (`docs/integration/decider-petitions-droit.md`) : rien n'a changé depuis le 4 novembre ; une réforme du Règlement de l'Assemblée, qui aurait supprimé le seuil de 100 000, a été retirée de l'ordre du jour le 15 juillet 2026.
- Questions à la propriétaire :
  1. **CESE** : j'ai ajouté les pétitions au Conseil économique, social et environnemental (150 000 signataires dès 16 ans, avis sous six mois), absentes de M10. Les garde-t-on ? Recommandation : oui, c'est une pétition officielle prévue par la Constitution et ouverte dès 16 ans.
  2. **Réponse à la Constitution Citoyenne et Démocratique arrivée après la date limite** : A. comptée, avec la mention « réponse reçue après le délai » (codé, réversible) ; B. non comptée. Recommandation : A, le but est d'obtenir des engagements, l'équité est assurée par la même mention pour tous.
  3. **Relevé des compteurs** : aujourd'hui l'équipe relève le compteur à la main. Les pétitions de l'Assemblée et du Sénat sont publiées chaque lundi en données ouvertes sur data.gouv.fr (Licence Ouverte) : le serveur pourrait les relever automatiquement, sans que l'application contacte un tiers. Gratuit. Recommandation : oui, après le premier déploiement.
  4. **Objectifs par territoire** (M10) : aucune plateforme ne publie la répartition des signataires par département. On peut proposer des objectifs indicatifs proportionnels à la population, avec un référentiel des territoires (le même que pour « Qui décide de ça ? » et les salons). À faire avec ce référentiel.
  5. **Pétitions locales** (article 72-1 de la Constitution : un dixième des électeurs d'une commune pour demander une consultation) : à ajouter plus tard ?
  6. **Envoi réel de la Constitution Citoyenne et Démocratique** : par quel canal (courrier recommandé à l'adresse officielle de chaque candidat, courriel), et qui signe l'envoi pour l'association ? L'horodatage des réponses (OpenTimestamps, gratuit, ou RFC 3161) reste à choisir.
  7. Rappel : la **liste des mesures** (entrée « Liste de départ des mesures de la Constitution Citoyenne et Démocratique ») et les **modalités des campagnes** sont toujours « À valider » ; les mesures affichées sont des exemples.
- Décision de la propriétaire (2026-11-07, D-062) :
  1. CESE : gardé.
  2. Réponse arrivée après la date limite : **non comptée** (option B) : « si le candidat est en retard c'est qu'il n'a pas pris les choses au sérieux, donc on ne compte pas ». Elle reste visible sous le tableau, avec sa date de réception.
  3. Relevé automatique des compteurs par le serveur : oui.
  4. Objectifs de signatures par territoire : oui (référentiel des territoires confié au pôle « Comprendre »).
  5. Pétitions locales : oui.
  6. Envoi de la Constitution Citoyenne et Démocratique : manuel pour l'instant (envoi et prise de contact par l'équipe), à revoir plus tard. Le choix de l'horodatage reste technique (tâche « archivage horodaté » du pôle « Décider »).
  7. La liste des mesures et les modalités des campagnes « seront populaires » : celles de PPF ne sont qu'un modèle, rien d'officiel ni de validé tant que les utilisateurs n'y ont pas participé (voir les deux entrées concernées).

### [2026-11-07] Agir : publication des mobilisations et des appels
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md, M1, M3 ; AG-02, AG-18, AP-02, AP-08, AP-09 ; points d'attention n° 6 et n° 12
- Contexte : la première version de l'espace « Agir » (agenda des mobilisations, appels, annuaire des organisations, accueil) met en attente de relecture les contenus des comptes qui ne sont ni l'équipe ni une organisation vérifiée. Cinq questions posées par le développement.
- **Décisions de la propriétaire (2026-11-07)** :
  1. PPF, association loi 1901, peut lancer des appels à dons, comme les organisations vérifiées ; jamais pour un candidat ou un parti ;
  2. pas de période probatoire pour une organisation nouvellement vérifiée : elle publie directement ;
  3. l'auteur a le droit d'annuler son événement sans nouvelle relecture (et de clore son appel avec son bilan) ;
  4. un événement encore en attente dont la date est passée est refusé automatiquement, avec un motif fixe ;
  5. aucune limite de nombre sur les contenus envoyés en relecture.
- Mise en œuvre : la limitation de débit générale de la publication (60 envois par minute et par compte, 600 au total), exigée par le cahier des charges (anti-spam, section 4), est conservée : elle ne limite pas le nombre de propositions, seulement leur cadence. La preuve de travail (type ALTCHA) reste à ajouter avant l'ouverture au public.

### [2026-11-07] Agir : questions ouvertes après la première version
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0), sauf la contradiction avec le principe 10 (ci-dessous, À valider)
- Concerne : cahier-fonctionnel.md, M1, M3, M12 ; AG-03, AG-17, AG-21, AG-22, AG-49, AP-03 à AP-06, AP-09, AP-10 ; points d'attention n° 6, 7, 12 et 21 ; D-039 à D-043
- **Décision de la propriétaire sur la contradiction avec le principe 10 (2026-11-07, D-132, question 22)** : « Ca depend, participation à quoi ? Si c'est un vote, les organisations ne peuvent pas voter, mais les élus oui et eux leur vote est public. Sinon par defaut les publications sont visibles par les cercles d'un user sauf parametrage contraire. » Exception au principe 10 à reporter dans le cahier des charges.
- Contexte : la première version de l'espace « Agir » est intégrée (agenda des mobilisations, appels, annuaire des organisations, accueil, serveur ; D-039 à D-043). Les quatre notes d'intégration (`docs/integration/agir-agenda.md`, `agir-appels.md`, `agir-organisations.md`, `agir-serveur.md`) posent des questions que seule la propriétaire peut trancher ; elles sont regroupées ici, sans doublon. Rien de ce qui en dépend n'est codé au-delà du choix le plus protecteur, appliqué en attendant et indiqué pour chacune.
- Questions pour la propriétaire :
  1. **Procédure réelle de vérification des organisations** : qui vérifie, sur quelles pièces, à quelle fréquence on revérifie, comment on retire le badge. Sans période probatoire (votre décision du 7 novembre), la vérification porte tout le contrôle : une organisation vérifiée publie sans relecture. Options : A. pièces officielles (statuts, récépissé de déclaration, numéro RNA ou SIREN), échange avec une personne responsable (rencontre ou visio), charte signée, revérification chaque année ; B. pièces officielles seules ; C. A, plus le parrainage de deux organisations déjà vérifiées. Recommandation : A, avec une procédure écrite et chaque vérification ou retrait noté au journal d'audit ; le retrait se fait déjà en republiant la fiche sans la clé de l'organisation.
  2. **Coordonnées d'un petit collectif** sans local ni numéro : n'accepter que des coordonnées propres à l'organisation, jamais le téléphone ou l'adresse d'un bénévole. Options : A. courriel seul accepté (comme l'exemple du collectif des Tilleuls) ; B. aucune coordonnée, seulement le compte PPF de l'organisation ; C. accepter le numéro d'un bénévole avec son accord écrit. Recommandation : A, ou B si le collectif a un compte ; jamais C.
  3. **Statut juridique de PPF pour les contenus des organisations** (hébergeur ou éditeur ; points d'attention n° 6 et n° 21). Options : A. hébergeur : publication directe, retrait rapide sur signalement (règlement sur les services numériques) ; B. éditeur : relecture de tout avant publication. Recommandation : demander l'avis d'un avocat avant l'ouverture publique (coût reporté, cahier des charges, section 12) ; d'ici là, l'annuaire ne publie que des fiches rédigées par l'équipe, et les publications des organisations sous leur nom (AG-18) attendent.
  4. **Partis et candidats : cas limites** (point d'attention n° 7, option A : l'annuaire les exclut). Organisation de jeunesse d'un parti, association de soutien à un candidat, syndicat proche d'un parti ? Options : A. exclure toute organisation liée par ses statuts à un parti ou à un candidat ; B. exclure seulement les partis et les comités de soutien déclarés ; C. au cas par cas par l'équipe. Recommandation : A, écrite et appliquée à tous de la même façon, vérifiée sur les statuts lors de la vérification ; un syndicat reste admis.
  5. **Mention « non déclarée » d'une manifestation** : l'afficher publiquement pourrait exposer ses organisateurs (selon la note de l'agenda, organiser une manifestation sans déclaration préalable est puni par le Code pénal ; texte exact à vérifier sur Légifrance et à faire confirmer par un avocat). Aujourd'hui, le formulaire ne propose que « Ne pas préciser », « Déclarée » et « Déclaration en cours » ; la valeur reste lisible si une organisation l'emploie. Options : A. retirer la valeur `non-faite` du contrat (version 2) ; B. la garder lisible sans jamais la proposer (aujourd'hui) ; C. la proposer avec une mise en garde. Recommandation : A après l'avis d'un avocat, B en attendant.
  6. **Organisation nommée co-organisatrice sans son accord** : nommer une organisation (étiquette `p`) sans son accord serait trompeur ; le formulaire des contributeurs ne le propose pas, mais un autre client pourrait l'écrire, et l'application affiche aujourd'hui « Organisé par » d'après ces étiquettes. Options : A. une organisation nommée doit confirmer (un événement signé de sa part qui cite l'adresse de la mobilisation) ; B. seules les organisations vérifiées peuvent en nommer d'autres, sans confirmation ; C. ouvert à tous, la relecture suffit. Recommandation : A ; en attendant la confirmation, n'afficher « Organisé par » comme certain que pour l'auteur.
  7. **Outre-mer et fuseaux horaires** : l'agenda et les appels affichent l'heure de Paris. Options : A. l'heure du lieu, avec le fuseau propre à l'événement ou à l'appel (étiquette `start_tzid`, déjà acceptée par le serveur) et une petite table des fuseaux des territoires d'outre-mer intégrée à l'application ; B. l'heure de Paris, avec la mention « heure de Paris » ; C. l'heure réglée sur le téléphone. Recommandation : A avant l'ouverture publique (sans coût), B en attendant.
  8. **Durée de conservation des réponses** : les réponses de l'agenda s'effacent 24 heures après la fin de l'événement ; celles des appels n'ont pas de date et restent jusqu'à ce qu'on les retire. Options : A. garder ces règles (les plus protectrices pour l'agenda) ; B. proposer en plus un historique « Mes mobilisations », désactivé par défaut et activé après une mise en garde (principe de libre choix) ; C. effacer aussi les réponses aux appels quelques jours après leur clôture ou leur échéance. Recommandation : A et C par défaut, B en option.
  9. **Libellé « Intéressé »** : forme neutre « Ça m'intéresse » (sans accord au masculin ou au féminin) ? Recommandation : « Ça m'intéresse ».
  10. **Compteurs, barre de progression et tri des appels** (AP-03 : « le compteur est public » ; AP-04) : aujourd'hui, aucun compteur, un objectif et un compte à rebours sans barre, pas de tri par popularité, en attendant la méthode de comptage anonyme (comme les réactions du fil). Options : A. rester ainsi jusqu'à cette méthode ; B. compteur anonyme (option B des réactions) dès qu'elle est validée ; C. compteur public signé, au choix de chaque personne. Recommandation : A maintenant, puis B ; en attendant, ajouter un tri « près de chez moi », calculé sur l'appareil.
  11. **Discussion d'un appel** (AP-06 ; le bouton est présent mais désactivé). Options : A. un salon de collectif ouvert automatiquement pour chaque appel publié, avec son territoire ; B. l'auteur choisit d'ouvrir un salon ou de relier un salon existant ; C. pas de salon, les commentaires du fil quand ils existeront. Recommandation : B (moins de salons vides, et la règle contre les doublons de salons s'applique) ; l'auteur en est l'administrateur quand les rôles des salons existeront.
  12. **Prévenir les participants et rappels** (AP-04 : objectif atteint, appel modifié ; AG-49 : rappel avant un événement), sans que le serveur sache qui a répondu. Options : A. l'appareil surveille lui-même, à chaque synchronisation, les appels et événements auxquels il a répondu et affiche une notification locale ; B. notifications poussées par notre ntfy auto-hébergé, par sujet anonyme ; C. pas de notification. Recommandation : A d'abord (rien ne quitte l'appareil), B ensuite pour le temps réel, avec les notifications prévues par le cahier des charges.
  13. **Parcours d'une manifestation** : aujourd'hui dans le texte de l'appel. Options : A. le garder dans le texte ; B. un champ dédié (étiquette `ppf-route`) ; C. un tracé sur la carte, avec la vue carte. Recommandation : A maintenant, C avec la vue carte.
  14. **Bilan d'un appel à témoins** : il porte sur des faits sensibles (risque de diffamation). Appliqué en attendant : clore un appel à témoins se fait sans relecture si seul le statut change ; un bilan ajouté ou modifié repasse par la relecture, comme l'appel lui-même. Options : A. garder ce choix ; B. publier ce bilan directement, comme pour les autres appels. Recommandation : A.
  15. **File de relecture sans plafond** : sans limite propre à la file (votre décision du 7 novembre), seule la limitation par minute freine une inondation par des comptes créés en masse, jusqu'à environ 2 Go par heure dans le pire des cas. Options : A. garder la décision et ajouter avant l'ouverture publique la preuve de travail (déjà prévue) et une alerte quand le disque du serveur se remplit (sans coût) ; B. en plus, un plafond global de sécurité très haut, invisible en usage normal ; C. rien de plus. Recommandation : A ; B seulement si l'alerte se déclenche un jour.
  16. **Rubriques « En préparation » et mode manifestation** : la liste et l'ordre des sept rubriques grisées de l'accueil d'Agir (témoigner, mode manifestation, secours et sécurité en manifestation, solidarité et caisses de grève, je veux aider, matériel militant, messagerie sans Internet) vous conviennent-ils ? Le mode manifestation reste-t-il dans Agir ou devient-il le bouton AIDE (écart de navigation encore ouvert, brainstorming du cahier des charges) ? Options : A. les deux : le bouton AIDE pour l'urgence, à un geste de partout, et la rubrique d'Agir pour se préparer avant ; B. seulement dans Agir ; C. seulement le bouton AIDE. Recommandation : A.
  17. **Garder « près de chez moi »** : le territoire tapé dans l'annuaire n'est gardé nulle part (le plus protecteur), il faut le retaper. Options : A. ne rien garder ; B. un « Mon territoire » dans Mon espace, gardé sur l'appareil seulement, désactivé par défaut, commun à l'annuaire, à l'agenda, aux appels et aux revendications (brainstorming du cahier des charges, entrée « Navigation et UX ») ; C. le garder sans le demander. Recommandation : B.
- Déjà tranché en autonomie, réversible sur simple demande : effacer ses clés efface aussi les réponses de l'agenda et des appels et le suivi des propositions (protection par défaut, comme les comptes suivis) ; l'application n'annule un événement qu'à partir de sa version publiée, ce qui évite le cas où une annulation retirerait seulement une modification en attente ; la liste des organisations suivies pourra être rendue publique au choix de l'utilisateur, après une mise en garde, quand les profils existeront (AG-22).
- Décision (propriétaire, 7 novembre 2026) : **« la transparence passe avant tout le reste »**, et **« la doctrine du développement de l'application, c'est de pousser le curseur au maximum de ce qu'on peut faire en tant que citoyen, même quand ça pourrait attirer des problèmes ; on fera relire tout ça à la fin par des avocats »**. Ses décisions explicites :
  - **une manifestation non déclarée est affichée comme telle** (question 5 : option C, la valeur `non-faite` est proposée dans le formulaire et affichée publiquement ; une phrase prévient l'auteur que la mention est publique, sans l'en empêcher) ;
  - **participation** (questions 8 et 10) : le **nombre** de participants est public ; les membres d'un même cercle voient la participation les uns des autres ; **tous les élus et toutes les organisations qui participent sont affichés** ; chaque utilisateur, quel que soit son type, a le droit de masquer sa participation tout en comptant dans les chiffres ;
  - **le statut juridique de PPF** (question 3) n'est pas une question de forme (PPF est une association loi 1901) mais de responsabilité : hébergeur ou éditeur des contenus publiés par d'autres. Application de la doctrine : option A (hébergeur : publication directe, retrait rapide sur signalement), relue par un avocat à la fin.
- Les autres questions, tranchées selon cette doctrine par l'équipe technique (réversible sur simple demande) : 1. A, avec la procédure et les critères de vérification publiés ; 2. A ou B, et C seulement si le bénévole donne lui-même son accord écrit (libre choix) ; 4. B (exclure les partis, les candidats et leurs comités de soutien ou associations de financement déclarés, admettre le reste, au vu des statuts ; liste des cas limites pour l'avocat) ; 6. A (une organisation n'apparaît comme organisatrice ou participante que si elle l'a confirmé elle-même, par un événement signé de sa clé ; non confirmée, elle est affichée « annoncée, non confirmée ») ; 7. A ; 9. « Ça m'intéresse » ; 10. B dès que la méthode de comptage anonyme est en service (approuvée le 7 novembre), avec le tri « près de chez moi » ; 11. B ; 12. A puis B ; 13. C, avec la vue carte ; 14. A (les appels à témoins restent relus, décision du 5 novembre 2026) ; 15. A ; 16. A, avec la barre du bas (décision du 7 novembre) : la rubrique du mode manifestation dans Agir pour se préparer, et le bouton AIDE pour l'urgence ; 17. B.
- **Contradiction à trancher par la propriétaire** (vision 4.2 et cahier des charges, principe 10 : « tous les réglages de confidentialité et d'anonymat sont au niveau le plus élevé par défaut ») : si la participation d'un citoyen est visible de son cercle **par défaut**, et celle d'un élu publique **par défaut**, c'est un réglage moins protecteur à la création du compte, ce que ces documents définitifs interdisent aujourd'hui. Options : A. garder le principe 10 : la participation compte toujours dans les chiffres ; la montrer à son cercle, ou publiquement pour un élu, se fait d'un geste, avec la mise en garde habituelle, et reste réversible ; B. modifier la vision et le cahier des charges pour une exception : participation visible du cercle par défaut, publique par défaut pour les comptes certifiés d'élus et pour les organisations, masquable à tout moment ; C. B pour les élus et les organisations seulement, A pour les citoyens. Les organisations ne sont pas concernées par le principe 10 (ce ne sont pas des personnes physiques) : leur participation est publique dès qu'elles la confirment. Recommandation : C. Rien de ce qui en dépend n'est codé avant sa réponse (les cercles et les comptes d'élus n'existent pas encore).
  - **Décision de la propriétaire (7 novembre 2026, relayée par le chef d'équipe, mots exacts)** : « Si c'est un vote, les organisations ne peuvent pas voter, mais les élus oui et eux leur vote est public. Sinon par defaut les publications sont visibles par les cercles d'un user sauf parametrage contraire. » Application : option B pour les citoyens (une participation « J'y participe » est visible des cercles de l'utilisateur par défaut, réglable, et compte toujours dans l'urne anonyme) ; élus : vote public ; organisations : ne votent jamais, leur participation confirmée reste affichée publiquement (D-044, D-045). Le nombre de participants vient toujours de l'urne (contrat `core/urne`). À reporter dans la vision et le cahier des charges (principe 10, exception choisie par la propriétaire) par le chef d'équipe. Rien n'est codé tant que les cercles (M28, pôle Communauté) n'existent pas.

### [2026-11-07] « Voir » : feuille de route jusqu'à l'ambition de la vision
- Statut : Validé le 2026-11-07 (ordre des étapes)
- Concerne : vision.md (pilier « Voir »), cahier-fonctionnel.md (M2, M4, M5, M9, M13.2, M17), cahier-des-charges.md (phases 2 et 5)
- Contexte : la propriétaire confie au pôle « Voir » d'aller jusqu'au bout de l'ambition, y compris pour les objectifs oubliés en route (7 novembre 2026). Bilan de ce qui manque encore pour que « Voir » soit, comme le dit la vision, ce qui « rend visible, de façon chiffrée et sourcée, ce qui se passe et ce que fait le pouvoir ».
- En cours (vague 2, sous-agents) : fiches des partis (ordre d'entrée décidé le 7 novembre) ; « Voir » sur le site web, lisible sans JavaScript, avec une adresse stable par contenu (partage, iPhone, résistance à la censure) ; droit de réponse et « Signaler une erreur » envoyés chiffrés à l'équipe depuis chaque contenu.
- À faire ensuite, dans l'ordre proposé :
  1. **Données réelles et ouvertes** : import automatique des données ouvertes de l'Assemblée nationale, du Sénat et du Parlement européen (votes, mandats, amendements) dans des briques signées par l'équipe ; c'est la condition pour couvrir tous les élus sans tout saisir à la main (prévu en phase 5 par le cahier des charges, à avancer selon votre doctrine du « curseur au maximum »). Les votes et mandats sont des données publiques officielles ; les affaires restent saisies et relues à la main.
  2. **Export ouvert** : chaque chiffre, chaque fiche téléchargeable en données ouvertes (JSON et tableur), avec sa source ; c'est la promesse « Vérité et sources » de la vision et une fondation du cahier des charges.
  3. **Historique des versions** de chaque contenu (ce qui a changé, quand, pourquoi), en plus du journal des corrections.
  4. **Contradictoire visible** : sous chaque fait qui met en cause une personne, la date à laquelle elle a été sollicitée et sa réaction (ou « pas de réponse »), comme le prévoit la méthode M17.
  5. **Peine prononcée, peine exécutée, traitement habituel** : la comparaison prévue par M17 (VO-14), avec ses sources.
  6. **Signalements chiffrés des citoyens** (VO-03) : maintenant que la méthode « une personne, une voix » est approuvée (D-044), les utilisateurs pourront signaler un blocage, une nasse, une blessure ; un compte, un signalement, vérification avant intégration.
  7. **Témoignages publiés** (VO-08) dans « Le mouvement », dès que la modération existe.
  8. **Cartes** : les chiffres par territoire et les mesures de l'observatoire des libertés sur la carte de l'espace « Agir ».
  9. **Indice de gravité** des violences policières (entrée ci-dessus, grille proposée).
  10. **Alertes sur ce que l'on suit** : une notification quand un chiffre, une fiche ou un texte suivi change (avec les notifications UnifiedPush prévues).
- Question pour la propriétaire : validez-vous cet ordre ? Recommandation : 1 et 2 d'abord, parce qu'ils transforment « Voir » d'une démonstration en un outil complet et réutilisable par tous.
- Décision : validé le 7 novembre 2026 (« Oui, commencez », réponse de la propriétaire transmise par la session « Team lead [Voir] »), commencer par le point 1 (données ouvertes), confié à la session Section [Voir] Team dev ; les autres points suivent dans l'ordre proposé, sous la responsabilité du pôle Voir. L'avis sur le point 2 (export ouvert) reste à donner.

### [2026-11-06] Espace « Voir » : première version et questions ouvertes
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 1.4, D-036)
- Concerne : cahier-fonctionnel.md (M2, M4, M9, M13.2 ; futur module M17 « Mettre en lumière ») ; vision.md (pilier « Voir »)
- Contexte : demande de la propriétaire du 6 novembre 2026 : avancer les espaces que l'on peut déjà remplir, en commençant par « Voir », « ultra ergonomique », avec de petites fonctionnalités ajoutées en autonomie quand elles sont pertinentes.
- Fait (D-034, contenus tous fictifs et marqués [EXEMPLE]) : trois onglets parcourus au doigt (le mouvement, le pouvoir, libertés) ; recherche ; chiffres clés avec toutes les sources côte à côte ; fiche d'indicateur (graphique, tableau, méthode, corrections) ; chronologie ; observatoire des libertés et tableau de bord des contre-pouvoirs ; fiches des responsables publics ; législomètre (étape, prochain vote, 49.3, qui gagne et qui perd, votes, influence) ; mouvements dans le monde ; dossiers ; droit de réponse ; journal des corrections ; lexique des étiquettes.
- Ajouts faits en autonomie : « Suivre » un chiffre, une fiche ou un texte (liste sur l'appareil) ; « Copier avec la source » (un chiffre ne voyage jamais sans sa source) ; lexique des étiquettes ; bouton retour du système dans toute l'application ; barre de retour fixe en haut des pages longues.
- Questions pour la propriétaire :
  1. **Valider l'entrée M17 « Mettre en lumière »** (plus haut), dont « Voir : le pouvoir » applique déjà la méthode dans le code (statut établi, allégué, en cours d'enquête ; étape de la procédure ; présomption d'innocence ; droit de réponse ; journal des corrections). Sans cette validation, les rubriques « affaires », « déclarations contredites », « argent public » et « conflits d'intérêts » restent des démonstrations.
  2. **Couleurs de jugement** : une promesse « tenue » est en vert et « contredite par les actes » en rouge ; « y gagne » en vert, « y perd » en rouge dans « Qui gagne, qui perd ». Les votes, eux, sont volontairement neutres (gris). Recommandation : garder ces couleurs, toujours accompagnées du mot, parce qu'elles décrivent un fait et non une opinion ; les remplacer par une couleur neutre si vous craignez un reproche de partialité.
  3. **Qui figure dans « Responsables publics » au lancement** : tous les parlementaires (données ouvertes de l'Assemblée et du Sénat, prévues en phase 5 par le cahier des charges), seulement les ministres et les élus cités dans les contenus, ou les élus d'un territoire ? Recommandation : commencer par les personnes citées dans les contenus publiés, puis importer les données ouvertes.
  4. **Indice de gravité des violences policières** : la grille reste « À étudier » (entrée plus haut) ; l'indicateur affiche seulement le nombre en attendant.
  5. **Témoignages publiés** (VO-08) : ils rejoindront « Le mouvement » quand la modération existera ; d'accord ?
  6. **Chiffres clés dans « En direct »** (MA-01) : reprendre les quatre premiers chiffres de « Voir » sur l'écran « En direct » ? Recommandation : oui, c'est le parcours « Découvrir en 30 secondes ».
- Décision de la propriétaire (7 novembre 2026) : (1) méthode M17 validée ; (2) couleurs gardées ; (3) ordre d'entrée des responsables publics : d'abord les personnes citées dans les contenus publiés, puis les grands partis, puis les personnes les plus médiatisées de ces partis, puis les personnes condamnées, celles qui ont une affaire en cours, celles dont une affaire a été classée sans suite, etc. ; (4) chiffres clés repris dans « En direct ». Les questions 4 et 5 (indice de gravité, témoignages) restent ouvertes dans leurs entrées. Intégré au cahier fonctionnel 1.4 (M17) et consigné en D-036.

### [2026-11-06] Fil social : l'application comme premier réseau social de la vie politique
- Statut : Intégré le 2026-11-06 (cahier fonctionnel 1.1, module M18) ; modalités détaillées À étudier
- Concerne : cahier-fonctionnel.md (nouveau module M18, parcours clés) ; S-05 ; MA-03, S-120, S-121, S-23, S-37, S-38, S-39, AG-18, AG-22, TE-07
- **Décision de la propriétaire (2026-11-07, D-132, question 25)** : « On met en public les j'aime, on va pas faire plus de zèle que sur insta... oui pour tout le reste du point 25 » (j'aime publics et signés ; suggestions sur l'appareil, fil chronologique toujours disponible ; commentaires publics, signés, modérés).
- **Décision de la propriétaire (2026-11-06)** : l'écran par défaut de l'application est un **fil**, sur le modèle d'un réseau social : les publications des comptes que l'on suit, des contenus suggérés par un algorithme, et la possibilité de partager, d'aimer, de commenter et de publier. « Le premier réseau social sur le thème de la politique. » À ajouter au cahier fonctionnel et à développer.
- Ce qui existe déjà dans l'inventaire et s'y rattache : fil d'actualité éditorial (MA-03), suivre un compte, une organisation ou un collectif (S-120, AG-22), abonnements par thème (S-23), partager (S-37), signaler (S-38), commenter (S-39), publications des organisations (AG-18), partager avec ses cercles (TE-07), modération assistée par IA (S-137) et file de modération (S-72).
- Ce qui est nouveau : tout contributeur publie des messages courts dans le fil (texte, puis image avec métadonnées supprimées, lien) ; des réactions (« j'aime ») ; des suggestions algorithmiques ; le fil comme porte d'entrée de toute l'application.
- Points à cadrer, dans l'esprit du cahier des charges (principes 9 et 10) :
  - **Comptes suivis** : liste privée par défaut, gardée sur l'appareil (S-120, AG-22) ; donc le fil « comptes suivis » est assemblé **par l'appareil**, qui demande au serveur les publications des clés qu'il suit, sans jamais lui confier la liste complète (requêtes par lots, ordre aléatoire) ; à étudier.
  - **Réactions (« j'aime »)** : aimer un contenu politique est un soutien, donnée sensible. Options : A. réaction publique signée sous son pseudonyme, avec un avertissement clair ; B. réaction comptée de façon anonyme (jeton anonyme ou preuve de travail), visible seulement en agrégé, l'appareil se souvenant de ce que l'on a aimé ; C. réaction privée, sur l'appareil seulement, sans compteur public. Recommandation : B, avec A possible pour qui le choisit (principe de libre choix) ; C en attendant B. Jamais de liste publique « untel a aimé » par défaut.
  - **Commentaires** : publics et signés, modérés comme toute publication ; dans les débats sur les revendications, ils gardent l'étiquette Pour, Contre ou Mitigé (S-39, DE-20) ; dans le fil, commentaire simple.
  - **Suggestions algorithmiques** : aucun profil individuel côté serveur (point d'attention n° 23). Les suggestions se calculent sur l'appareil à partir de choix explicites (thèmes, territoire, comptes suivis) et de signaux agrégés fournis par le serveur (tendances par thème et par territoire, comptages). Le règlement sur les services numériques (DSA, article 27) impose d'expliquer les principaux critères du fil et d'offrir une option sans profilage : le fil « chronologique » reste toujours disponible.
  - **Publier** : réservé aux comptes (paire de clés) ; relecture avant publication maintenue pour les témoignages, appels à témoins et revendications ; le reste se publie immédiatement, analysé par l'IA après publication (S-137), signalable par tous (S-38).
  - **Non-partisanerie et charte** : la charte de contenu s'applique au fil ; les candidats et partis restent traités à l'identique.
- Première version développée (6 novembre 2026) : fil chronologique des publications courtes ([EXEMPLE]), publication d'un message par un compte (envoyé au serveur dès qu'il est joignable), boutons de réaction et de commentaire présents mais inactifs en attendant le cadrage ci-dessus.
- Prochaine étape : maquettes du fil validées sur l'application, puis cadrage des réactions et des suggestions (entrées « À étudier » séparées) ; maillage interne (guides et contenus connexes) plus tard.

### [2026-11-06] Navigation : barre du bas fixe, fil par défaut
- Statut : Intégré le 2026-11-06 (cahier fonctionnel 1.1, S-05 ; complète le point d'attention n° 22)
- Concerne : cahier-fonctionnel.md, section 2 et M18 ; brainstorming du cahier des charges, entrée « Navigation et UX »
- **Décision de la propriétaire (2026-11-06)** : une **barre du bas fixe** sur téléphone avec l'accès rapide à la carte et à « En direct » ; l'écran par défaut est le fil.
- **Décision de la propriétaire (6 novembre 2026, nuit)** : la barre du bas est confirmée ; elle reçoit aussi l'accès rapide à la messagerie et aux revendications ; les vues du fil se parcourent en glissant le doigt (image de référence fournie).
- Mise en œuvre : barre du bas à cinq entrées, Fil (défaut), En direct, Carte, Messages, Revendications ; « Mon espace » est l'avatar en haut à droite, comme sur les maquettes de la propriétaire (6 novembre, soir) ; les quatre piliers (Voir, Comprendre, Agir, Décider) restent dans le menu ouvert par le bouton en haut à gauche ; sur tablette la barre devient une colonne d'icônes, sur ordinateur une barre latérale permanente avec les mêmes entrées puis les piliers et la mention d'indépendance. Les maquettes proposent à la place des boutons flottants « Carte » et « AIDE » : écart à trancher (brainstorming du cahier des charges, entrée du 2026-11-06).

### [2026-11-06] Messagerie : trois vues, accès dans la barre du bas
- Statut : Intégré le 2026-11-06 (cahier fonctionnel 1.2, M14) ; protocole À valider (brainstorming du cahier des charges)
- Concerne : cahier-fonctionnel.md, M14 ; S-124 à S-128 ; S-05
- **Décision de la propriétaire (6 novembre 2026)** : la messagerie a toujours fait partie des ambitions fonctionnelles. Accès rapide dans la barre du bas ; même logique et même fonctionnement qu'une messagerie de réseau social ou que WhatsApp : conversations privées, de groupe, de collectif, de syndicat ou d'association ; une vue différente selon qu'il s'agit de privé, de public (association, syndicat, collectif) ou des flux des médias et des élus suivis.
- Mise en œuvre (6 novembre) : écran « Messages » avec les trois vues (Privé, Collectifs, Flux) parcourues au doigt, bouton « Nouvelle conversation » désactivé, explication du chiffrement ; aucune conversation possible tant que le protocole n'est pas choisi.
- Points à cadrer : les « flux » des médias et des élus sont des comptes suivis (S-120, AG-22) dont les publications sont présentées comme des conversations à sens unique, sans réponse privée ; les salons de collectifs publics ne sont pas chiffrés de bout en bout (ils sont lisibles par tous et modérés), les salons réservés le sont ; la liste des conversations reste sur l'appareil ; signalement d'un message chiffré par son destinataire seulement (S-127).

### [2026-11-07] Salons de collectifs : création ouverte, charte, doublons
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0) ; détection par le sens À étudier
- Concerne : cahier-fonctionnel.md, M14 ; S-129 à S-136 (collectifs) ; AG-47 à AG-53
- **Décision de la propriétaire (2026-11-07, D-132, question 26)** : garde-fous automatiques contre le squat et les doublons à la création (proximité des noms, collectifs connus, mise en attente), signalement maintenu.
- **Décision de la propriétaire (7 novembre 2026)** : tout compte peut créer le salon d'un collectif, d'un syndicat ou d'une association (laisser exister les initiatives citoyennes, ne pas être accusé de censure) ; le salon respecte la charte de valeurs ; les doublons (même but, même localité) sont évités pour ne pas disperser les citoyens.
- Mise en œuvre : charte acceptée à la création (étiquette `ppf-charter`), territoire obligatoire (`ppf-territory`), refus des doublons par nom normalisé et territoire avec proposition du salon existant, recherche avant création. À étudier : rapprochement par le sens (modèle d'IA auto-hébergé, comme DE-19 pour les revendications), fusion de salons, modération a posteriori et signalement, rôles d'administrateurs du collectif (NIP-29, kinds 9000 à 9022).

### [2026-11-06] Messagerie terminée : questions ouvertes
- Statut : À étudier
- Concerne : cahier-fonctionnel.md, M14 ; D-027, D-028, D-032
- **Décision de la propriétaire (2026-11-07, D-132, question 26)** : « On laisse le signalement mais l'idéal est que l'algo de la fonctionnalité mette plein de garde fou pour éviter ce genre de situation ainsi que les doublons etc. [...] Non, pas de limite sur les groupes privés. » Identités multiples : explication demandée, décision en attente.
- Mise en œuvre (6 novembre 2026, soir) : conversations privées de bout en bout, flux des comptes suivis, salons des collectifs, conservation réglable dans Mon espace ; le téléphone n'est pas encore relié à un serveur (il le sera avec la préproduction) : les échanges réels s'essaient sur l'ordinateur avec le serveur de développement.
- Questions à trancher :
  - **squat d'un nom de salon** : quelqu'un peut créer à l'avance « Collectif Éducation » à Lyon, puis le fermer ; le vrai collectif reçoit alors « ce salon existe déjà ». Options : reprise par l'équipe après signalement (avec journal d'audit), ne pas compter les salons fermés comme doublons, ou libérer un nom après une période sans activité. Recommandation : reprise par l'équipe, avec le back-office de modération ;
  - **clé distincte pour un collectif** : créer un salon relie publiquement son pseudonyme au collectif ; proposer de créer le salon avec une seconde identité ? Recommandation : oui, quand les identités multiples arriveront (S-43 et suivants) ;
  - **taille des conversations de groupe** : le protocole NIP-17 n'est pas fait pour de grands groupes ; limite proposée : 20 participants, au-delà un salon ;
  - **référentiel des territoires** : « Lyon », « Lyon 3e » et « 69 » sont aujourd'hui trois territoires différents ; une liste de communes et de départements réduirait la dispersion ;
  - **notifications** : sans elles, les messages n'arrivent que l'écran Messages ouvert (UnifiedPush avec ntfy auto-hébergé, prévu par le cahier des charges).

### [2026-11-07] Messagerie : conservation réglable par l'utilisateur
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md, M14 ; S-125
- **Décision de la propriétaire** : conservation des messages sur le serveur de trois mois au minimum, durée réglable par chaque utilisateur. Mise en œuvre : réglage dans Mon espace (3, 6 ou 12 mois), publié comme un événement NIP-78 signé que le serveur lit pour la boîte de l'utilisateur ; plafond haut du serveur à un an ; les appareils gardent leur copie déchiffrée sans limite.

### [2026-11-06] Revendications : vue du fil et accès dans la barre du bas
- Statut : Intégré le 2026-11-06 (cahier fonctionnel 1.2, M18) ; vote et débat bloqués par la méthode « une personne, une voix »
- Concerne : cahier-fonctionnel.md, M11, M18 ; DE-01, DE-18 à DE-21
- **Décision de la propriétaire (6 novembre 2026)** : accès rapide aux revendications dans la barre du bas, et une vue du fil qui ne montre que les revendications.
- Mise en œuvre : type de contenu `revendication` (une idée en une ou deux phrases, un résumé, un argumentaire, un thème, un territoire, un statut parmi nouvelle, en débat, très soutenue, retenue, campagne) ; mur en cards avec Pour, Contre et Débat affichés mais désactivés ; trois revendications [EXEMPLE] signées, qui ne sont pas des positions de PPF.
- Reste : proposer une revendication (DE-18, avec détection des doublons), vote et compteurs (méthode « une personne, une voix » à valider, protection anti-fraude), débat Pour, Contre, Mitigé (S-39, DE-20), tri et filtres (DE-01), baromètre (PR-07).

### [2026-11-06] Revendications : vues, filtres et vérifications automatiques
- Statut : Intégré le 2026-11-06 (cahier fonctionnel 1.3, M11 ; D-029, D-030) ; liste des thèmes À valider ; source des textes de loi et hébergement de l'IA : brainstorming du cahier des charges
- Concerne : cahier-fonctionnel.md, M11 ; DE-01, DE-18, DE-19, DE-20 ; S-137 ; point d'attention n° 33
- **Demande de la propriétaire (6 novembre 2026)** : l'utilisateur accède à différentes vues, personnalise ses propres vues et applique des filtres. « Filtre : par thème, par ville, popularité, nouveauté etc. Vue : thème société, médical, revendications portées par ceux que le user suit etc. » L'IA doit aussi gérer les problèmes possibles : doublons, loi déjà existante et en vigueur, etc.
- Mise en œuvre (6 novembre 2026) :
  - vues prêtes à l'emploi (Toutes, Comptes suivis, Mes revendications, Nationales, une vue par thème) et vues personnelles (nom, critères), rangées, renommées, retirées, rétablies ; enregistrées sur l'appareil seulement, car elles révèlent des centres d'intérêt politiques ;
  - filtres de la session (thème, territoire, statut, auteurs, mots-clés), tri (nouveauté, popularité, mises à jour récentes), « Enregistrer comme vue » ;
  - popularité provisoire : tant que le vote n'est pas ouvert, elle suit le statut donné par l'équipe (campagne, retenue, très soutenue, en débat, nouvelle) ; l'écran le dit ;
  - formulaire guidé « Proposer une revendication » : la revendication en une ou deux phrases, pourquoi, ce qui est demandé, ce qui existe déjà, un à trois thèmes, le territoire, l'acceptation de la charte ; les revendications qui disent la même chose s'affichent pendant la saisie ;
  - vérifications automatiques : règles du formulaire (longueur, une seule idée, thèmes, territoire, aucune coordonnée personnelle), seules à pouvoir bloquer l'envoi ; comparaison par les mots avec les revendications existantes (doublon, proche, déjà retenue ou devenue campagne), en tenant compte du territoire ; après l'envoi, sur le serveur, la même comparaison avec toutes les revendications, puis l'analyse par IA (doublon dit autrement, revendication contraire, loi en vigueur ou proposition de loi en discussion, plusieurs idées, hors sujet, personne visée, données personnelles, charte avec alertes rouge et orange) et la recherche dans les textes de loi, dès qu'elles seront en service ;
  - l'IA ne fait que conseiller : elle ne bloque, ne publie et ne refuse rien ; chaque avis porte la mention « Analyse par IA, à confirmer par l'équipe » ; une référence de loi citée de mémoire par l'IA est marquée « Référence à vérifier » ; seules les sources officielles (Légifrance, Assemblée nationale, Sénat, EUR-Lex) peuvent être liées.
- **À valider : la liste des thèmes**, proposée par l'équipe technique pour pouvoir coder les vues : Société, Santé, Éducation, Travail, Pouvoir d'achat, Logement, Transports, Environnement, Services publics, Démocratie et institutions, Justice et libertés, Impôts et finances publiques, Agriculture et alimentation, Numérique, Culture et médias. Ajouter un thème ne coûte rien ; en renommer un après le lancement oblige à convertir les vues enregistrées.
- Points ouverts :
  - popularité réelle et tri par débat ou par consensus : avec le vote (méthode « une personne, une voix » à valider) et le débat (DE-20) ;
  - vue « Près de chez moi » : avec « Mon territoire » (code postal gardé sur l'appareil) ;
  - statut des revendications citoyennes : aujourd'hui écrit dans l'événement signé par l'auteur (toujours « nouvelle ») ; quand l'équipe fera avancer une revendication, le statut devra venir d'une étiquette signée par la plateforme, pas de l'auteur ;
  - relecture par l'équipe : la file d'attente existe sur le serveur, l'écran de l'équipe viendra avec le back-office de modération (M15, double authentification, journal d'audit) ;
  - fusion des doublons (DE-19) : réunir les votes sans compter deux fois la même personne, quand le vote existera ;
  - durée maximale d'une proposition jamais traitée par l'équipe (par exemple 90 jours, puis refus automatique avec un motif fixe) : à étudier ;
  - une proposition refusée puis renvoyée à l'identique après 30 jours revient dans la file (l'empreinte du refus est oubliée) : acceptable ou empreinte à garder plus longtemps, à étudier ;
  - preuve de travail auto-hébergée (type ALTCHA) avant l'ouverture au public : sans elle, des comptes créés en masse rempliraient la file en quelques minutes.

### [2026-11-06] Maquettes de l'interface communautaire : cercles, visibilité, collectifs, messagerie, bouton AIDE
- Statut : À étudier
- Concerne : cahier-fonctionnel.md, M18 (fil), M16 (comptes), AG-22 et S-120 (collectifs, suivre), TE-07 (cercles), phase 4 (messagerie)
- **Décision de la propriétaire (2026-11-07, D-132, questions 22 à 24)** : audience par défaut d'une publication = les cercles de l'utilisateur, réglable ; publication pour un seul cercle en option (« Oui, une possibilité ») ; profil par cercle et « voir mon profil comme » (« Oui »).
- Description : les maquettes de la propriétaire (6 novembre 2026) montrent des fonctionnalités qui ne sont pas encore spécifiées ; elles sont listées ici pour être cadrées une à une, dans l'esprit des principes 9 et 10 du cahier des charges.
  - **Cercles** (Amis proches, Amis, Famille, Collectifs) : relations gardées sur l'appareil (point d'attention n° 26) ; onglets du fil « Mon cercle », « Collectifs », « Suivis », « Près de moi ».
  - **Visibilité par publication** (« Visible par : votre cercle », public) : suppose des publications chiffrées pour un cercle, donc un protocole de partage de clés entre appareils ; à relier au choix du protocole de messagerie.
  - **« Voir mon profil comme »** (Public, Mon cercle, Amis proches) et **« Qui voit quoi »** (pseudonyme et avatar, ville, mes collectifs, participation aux actions ; votes et soutiens jamais visibles) : chaque assouplissement affiche une feuille d'avertissement avec le choix sûr en premier (« Garder “Amis proches” ») et « Rendre public quand même » (principe 10). Déjà repris dans l'application : la ligne « Mes votes et soutiens : jamais visibles » et l'explication.
  - **Pages de collectif** : bannière, badge « Collectif vérifié », Rejoindre, Suivre, onglets Publications, Agenda, Membres, À propos, charte épinglée, nombre de membres et ville.
  - **Événements dans le fil** : encart date, titre, lieu, participants annoncés, bouton « J'y vais » (la participation est une donnée sensible : comptage anonyme à prévoir, comme pour les réactions).
  - **Chiffres sourcés dans le fil** (Observatoire des mobilisations : ministère, organisateurs, comptage indépendant, lien « Méthode et sources »).
  - **Messagerie chiffrée de bout en bout** (phase 4) : groupes, mode hors ligne par Bluetooth, position partagée effacée après deux heures, alertes de proximité.
  - **Bouton flottant « AIDE »** : accès immédiat au secours en manifestation (numéros utiles, « je suis en garde à vue », fiche réflexes) ; à spécifier avec la fiche « Sécurité numérique et mode manifestation ».
  - **Recherche** (une personne, un collectif, un sujet) et **notifications** : présentes dans la barre du haut, désactivées tant que les modules n'existent pas.
- Décision :

### [2026-11-04] Modalités du choix des campagnes par les citoyens
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md, M11 et M13.5
- Description : le principe est acquis (les citoyens choisissent par vote). Restent les modalités : fréquence des votes, nombre de campagnes actives en même temps, seuil de participation minimal, rôle de l'équipe.
- Recommandation : l'équipe vérifie seulement la faisabilité juridique et la conformité à la charte, sans filtrer selon ses préférences ; 3 campagnes actives au maximum pour concentrer les forces ; vote de priorisation tous les 6 mois.
- Décision de la propriétaire (2026-11-07) : « la liste des mesures et des modalités sera populaire » ; la recommandation ci-dessus n'est qu'un modèle de départ, rien d'officiel ni de validé tant que les utilisateurs n'y ont pas participé ; les citoyens la modifient et la valident dans l'application (proposer, amender, voter), avec la méthode « une personne, une voix ». Le modèle est affiché avec la mention « proposition de départ, pas encore votée ».

### [2026-11-04] Liste de départ des mesures de la Constitution Citoyenne et Démocratique
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md, M13.5
- Description : en attendant que le mur des revendications fonctionne, proposer au vote une liste de départ, marquée [EXEMPLE] :
  - référendum d'initiative citoyenne (législatif, abrogatoire, constituant) à partir d'un nombre de signatures fixé ;
  - reconnaissance du vote blanc comme suffrage exprimé, avec nouveau scrutin tant qu'il est majoritaire ;
  - débat suivi d'un vote obligatoire à l'Assemblée pour toute pétition dépassant 500 000 signatures ;
  - référendum obligatoire pour toute révision de la Constitution ;
  - conventions citoyennes tirées au sort dont les propositions sont soumises au Parlement ou au référendum ;
  - transparence des archives des responsables publics.
- Point d'attention : chaque mesure doit être rédigée de façon précise et vérifiable (texte à modifier, délai), sinon l'engagement ne peut pas être contrôlé.
- Calendrier : liste à arrêter rapidement pour une diffusion au début de l'année 2027, avant la présidentielle d'avril.
- Décision de la propriétaire (2026-11-07, D-062) : cette liste « n'est qu'un exemple, c'est le peuple qui doit la modifier et la valider via notre appli » ; rien d'officiel ni de validé tant que les utilisateurs n'y ont pas participé. Elle est affichée comme « proposition de départ, pas encore votée » ; la délibération citoyenne (proposer une mesure, l'amender, voter) dépend de la méthode « une personne, une voix », dont la conception est en cours. Pour tenir le calendrier du début de 2027, cette délibération doit être ouverte au plus tard en janvier 2027.

### [2026-11-04] Vote blanc : questions à trancher pour une proposition solide
- Statut : À étudier
- Concerne : cahier-fonctionnel.md, M13.5 (fiche de campagne)
- Description : pour la proposition « nouveau scrutin tant que le vote blanc est majoritaire », la fiche doit répondre à : qui gouverne entre deux scrutins ? combien de fois peut-on revoter ? les candidats battus peuvent-ils se représenter ? comment éviter qu'un vote blanc soit compté comme un « non » lors d'un référendum (argument avancé en 2014 contre la réforme) ? Ces réponses relèvent du collectif ; l'IA prépare un document de comparaison des options, avec des exemples étrangers sourcés.
- Décision :

### [2026-11-04] Grille de l'indice de gravité des violences policières
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 1.5, M2, puis 2.0)
- Concerne : cahier-fonctionnel.md, M2
- Description : l'IA propose une grille inspirée des observatoires existants, à valider par la propriétaire.
- Proposition (2026-11-07, pôle Voir) : une grille en cinq niveaux, calquée sur les catégories que le code pénal utilise déjà pour les violences (articles 222-7 à 222-13), pour qu'elle soit objective, vérifiable et difficile à contester :
  1. **Sans incapacité** : violence sans incapacité totale de travail (ITT) constatée ;
  2. **Blessure légère** : ITT de 8 jours ou moins ;
  3. **Blessure grave** : ITT de plus de 8 jours ;
  4. **Mutilation ou infirmité permanente** (perte d'un œil, d'une main, séquelle définitive) ;
  5. **Décès**.
  Chaque cas indique en plus : mineur ou non, arme ou moyen en cause (tir de LBD, grenade, matraque, étranglement…), et le niveau de preuve (certificat médical, vidéo, décision de justice, déclaration seule). Un cas déclaré sans certificat compte à part (« déclaratif »), jamais mélangé aux cas vérifiés. L'indice d'une journée est la répartition des cas entre les cinq niveaux, pas une note unique (un chiffre unique cacherait les cas graves).
  - Alternative : reprendre telle quelle la grille d'un observatoire existant (associations de défense des libertés, médias indépendants) ; avantage : comparabilité ; inconvénient : dépendance à leurs choix et à leurs mises à jour.
  - Recommandation : la grille en cinq niveaux ci-dessus.
- Décision : grille en cinq niveaux validée par la propriétaire le 7 novembre 2026 (« Oui, validée », relayé par le chef d'équipe ; D-057). Intégrée au cahier fonctionnel 1.5 (M2) le 7 novembre 2026, à sa demande (« Oui on inscrit l'ordre de gravité dans le cahier fonctionnel »).

### [2026-11-04] Sujets de départ de « Qui décide de ça ? »
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md, M13.1
- Description : commencer par une dizaine de sujets proches du quotidien : prix des carburants, loyers et logement, école, hôpital et santé, transports, impôts locaux, eau et énergie, salaires et retraites, services publics de proximité, environnement local.
- Décision : la propriétaire demande le 2026-11-07 de coder au maximum cette section sans attendre, avec « un encart en début de contenu qui contiendra le nom des élus concernés ». Mis en œuvre (D-038) : fiches par sujet avec la chaîne de décision (commune, intercommunalité, département, région, État, Union européenne), encart « Qui décide ? Les élus concernés » en tête (rôles par niveau, noms des personnes publiques liées par l'équipe), puis l'explication et « Et maintenant ? ». Quatre premiers sujets [EXEMPLE] : prix des carburants, école, transports du quotidien, manifester. Les noms des élus locaux de chacun demandent l'annuaire officiel des élus (Répertoire national des élus) : à proposer.

### [2026-11-04] Déroulé du Programme du peuple
- Statut : À étudier
- Concerne : cahier-fonctionnel.md, M13.3
- Description : définir comment on passe des revendications individuelles au Programme du peuple : regroupement par thème, rédaction de synthèses, vote de validation, fréquence des mises à jour, gestion des revendications contradictoires.
- Décision :

### [2026-11-04] Ressources pour les enseignants
- Statut : Décidé par le chef d'équipe (délégation de la propriétaire) le 2026-11-08 (CO-13 ; décision technique D-096) ; à intégrer à la prochaine version du cahier fonctionnel (annexe C)
- Concerne : cahier-fonctionnel.md, M13.1 puis M23 (CO-13), et CO-24 (kit d'atelier d'éducation populaire)
- Description : proposer des contenus librement réutilisables en classe (enseignement moral et civique), à condition qu'ils soient strictement pluralistes, l'école étant tenue à la neutralité. Mise à jour du 2026-11-04 : les professeurs et leurs élèves font désormais partie des publics de la vision (version 2.0) ; reste à définir la fonctionnalité dans le cahier fonctionnel (format des ressources, niveaux visés, licence de réutilisation).
- Options (présentées par le pôle « Comprendre » le 2026-11-08) :
  - Format : **A.** une « fiche pédagogique » rattachée à chaque parcours existant (objectifs, durée de 55 minutes, prérequis, déroulé, quiz à main levée, débat guidé avec les objections des deux côtés, version imprimable du site sans JavaScript), le même format servant au kit d'atelier CO-24 ; **B.** un espace « Enseignants » séparé avec ses propres ressources ; **C.** les parcours tels quels, avec un simple mode « projection ».
  - Niveaux : lycée (EMC de la seconde à la terminale) et cycle 4 (5e à 3e), alignés sur les programmes officiels du Bulletin officiel ; les adultes par CO-24.
  - Licence : la licence commune de tous les contenus de PPF (alors en attente), plutôt qu'une licence propre aux enseignants.
- Coût : aucun. Aucun compte, aucune donnée d'élève, rien n'est envoyé depuis la classe.
- Recommandation : format A (un seul format pour CO-13 et CO-24, peu de contenu nouveau) ; le lycée d'abord, le plus proche des parcours actuels ; la licence commune.
- Décision : les trois recommandations retenues par le chef d'équipe le 2026-11-08, par délégation de la propriétaire (« Pour les decisions a prendre, je suis tes recommandations ») :
  1. format A : une fiche pédagogique rattachée à chaque parcours (objectifs, durée de 55 minutes, prérequis, déroulé, quiz à main levée, débat guidé avec les objections des deux côtés, version imprimable sur le site sans JavaScript) ; le même format sert au kit d'atelier CO-24 ; aucun compte, aucune donnée d'élève, rien n'est envoyé depuis la classe ;
  2. niveaux : le lycée d'abord (EMC de la seconde à la terminale), puis le cycle 4 ; chaque fiche cite le programme officiel du Bulletin officiel qu'elle sert (vérifié et daté) ; une phrase rappelle que l'enseignant reste libre de ses choix pédagogiques et que la fiche respecte la neutralité de l'enseignement public : les faits et les débats, jamais une consigne de vote ni une position partisane ;
  3. licence : celle de tous les contenus de PPF, choisie par la propriétaire le 2026-11-08 (« Ok licence option b ») : CC BY 4.0 pour les textes et les images, Licence Ouverte 2.0 pour les données ; pas de licence propre aux enseignants.
  Les fiches restent marquées [EXEMPLE], avec la mention « rédigé avec l'aide d'une IA », jusqu'à leur relecture.

### [2026-11-04] Campagne sur la transparence des archives
- Statut : Idée
- Concerne : cahier-fonctionnel.md, M13.5 et M4
- Description : pistes : supprimer le contrôle personnel des anciens présidents et ministres sur l'accès à leurs archives (protocoles de remise), imposer l'archivage des messageries officielles, fixer tous les délais d'accès par la loi (et non jusqu'à la « perte de valeur opérationnelle » laissée à l'appréciation de l'administration), raccourcir les délais.
- Décision :

### [2026-11-04] Désignation citoyenne d'un candidat (phase 6) et neutralité
- Statut : Question
- Concerne : cahier-fonctionnel.md, M13.7 ; brainstorming-vision.md (statut de PPF)
- Description : la désignation d'un candidat populaire est-elle compatible avec le traitement identique de tous les candidats par la plateforme ? Pistes : la confier à la structure séparée envisagée dans le brainstorming de la vision, ou l'organiser comme un outil ouvert que tout groupe peut utiliser. Dépend de la décision sur le statut de PPF et de l'avis d'un avocat.
- Décision :

### [2026-11-04] Campagne : inscrire la Déclaration de 1793 dans la Constitution
- Statut : Idée
- Concerne : cahier-fonctionnel.md, M13.5 (campagnes) ; brainstorming-vision.md (entrée sur la non-violence, option C)
- Description : faire campagne pour ajouter la Déclaration des droits de l'homme et du citoyen de 1793 au Préambule de la Constitution, à côté de celle de 1789. Elle proclame notamment le droit de s'assembler paisiblement (article 7), le droit à l'intervention populaire en matière législative (article 29) et le droit à l'insurrection quand le gouvernement viole les droits du peuple (article 35).
- Contexte : des députés ont déjà déposé des amendements en ce sens, notamment l'amendement n° 308 du 25 mars 2026 au projet de loi constitutionnelle relatif à la Nouvelle-Calédonie. La fiche de campagne devra retracer ces tentatives et leur sort, et répondre aux objections.
- Décision :

### [2026-11-04] Nouveau module M17 « Mettre en lumière »
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 1.4, D-036)
- Concerne : cahier-fonctionnel.md (nouveau module) ; regroupe les fiches des responsables politiques (M4) et l'étage 2 de M13 (« Voir pour qui la loi est faite ») ; brainstorming-vision.md (nouveau pilier)
- Description : fonctionnalités proposées, au niveau national et européen (représentants français au Parlement européen et au Conseil) :
  1. **Affaires et condamnations** : fiche par responsable public avec le statut exact de chaque procédure, la peine prononcée, la peine réellement exécutée, les aménagements, réductions, prescriptions ou relaxes, et la comparaison avec le traitement habituel d'une même infraction pour un citoyen ordinaire.
  2. **Promesses** : suivi des engagements électoraux (tenus, en cours, abandonnés, contraires), avec la source de la promesse et celle de l'acte.
  3. **Discours et votes** : votes contraires aux déclarations publiques et aux programmes (lien avec M4 et M13.2), y compris les votes des eurodéputés français.
  4. **Déclarations contredites par les faits** : affirmation, date, contexte, faits établis, sources ; recensement des fausses informations diffusées par des responsables publics (lien avec le décryptage de M6).
  5. **Argent public** : détournements et condamnations pour atteinte à la probité, rapports de la Cour des comptes et des chambres régionales des comptes, suites données à leurs recommandations.
  6. **Conflits d'intérêts et pantouflage** : allers-retours entre fonctions publiques et secteur privé, avis de la HATVP, répertoire des représentants d'intérêts, liens entre décisions publiques et intérêts privés documentés.
  7. **Indépendance de la justice** : modes de nomination (parquet, Conseil constitutionnel, Conseil supérieur de la magistrature), liens hiérarchiques avec l'exécutif, affaires où une interférence a été établie, décisions et rapports qui en traitent.
  8. **À qui appartiennent les médias** : carte des propriétaires, de leurs autres activités économiques et de leurs liens avec le pouvoir ; analyse des lignes éditoriales selon une méthode publique et chiffrée (par exemple : temps de parole, choix des sujets, invités), jamais par simple appréciation.
  9. **État des contre-pouvoirs** : tableau de bord régulier (recours au 49.3, suites données aux rapports d'autorités indépendantes, classements internationaux de liberté de la presse, interdictions de manifester, etc.).
- Méthode obligatoire, pour que le module soit inattaquable :
  - uniquement des faits établis par des sources primaires (décisions de justice, Journal officiel, comptes rendus parlementaires, rapports officiels) ou par des enquêtes de presse identifiées ; distinction toujours visible entre ce qui est **établi**, ce qui est **allégué** et ce qui est **en cours d'enquête** ;
  - présomption d'innocence : statut de la procédure affiché sur chaque fiche ;
  - vocabulaire normé : « déclaration contredite par les faits » plutôt que « mensonge » (qui suppose de prouver l'intention), sauf décision de justice ;
  - principe du contradictoire : demander sa réaction à la personne concernée avant publication et la publier ;
  - **droit de réponse obligatoire** : toute personne nommée ou désignée sur un site dispose d'un droit de réponse (LCEN, article 1-1, III, depuis la loi n° 2024-449 du 21 mai 2024 ; auparavant article 6, IV ; correction du 2026-11-07), que le directeur de la publication doit insérer dans les trois jours sous peine d'amende ; prévoir un formulaire et une procédure ;
  - journal public des corrections ;
  - double validation éditoriale avant publication ;
  - points juridiques à faire valider par un avocat : diffamation (base factuelle suffisante, prudence, bonne foi), amnistie et réhabilitation, réutilisation des décisions de justice en données ouvertes (pseudonymisation), droit à l'oubli.
- Mise à jour du 2026-11-04 : dans la restructuration par espaces (entrée « Réorganiser le cahier fonctionnel par espaces »), ces fonctionnalités deviennent l'axe « Le pouvoir » et l'axe « Libertés et contre-pouvoirs » de l'espace « Voir ». Leur contenu et leur méthode restent valables.
- Mise à jour du 2026-11-06 : la première version de « Voir » (D-034) applique la méthode dans le code, avec des contenus fictifs [EXEMPLE] seulement : aucun fait sans statut, aucune affaire sans l'étape de sa procédure, présomption d'innocence affichée, rubriques identiques pour toutes les personnes, droit de réponse, journal des corrections. Voir l'entrée « Espace Voir : première version et questions ouvertes ».
- Décision : validé par la propriétaire le 7 novembre 2026, avec la méthode ; intégré au cahier fonctionnel 1.4 (module M17) ; un parti aura sa propre fiche (brique « Organisation », à faire) avant les personnes de ce parti.

### [2026-11-04] Canal sécurisé pour les lanceurs d'alerte
- Statut : À étudier
- Concerne : cahier-fonctionnel.md (M17 ou module dédié) ; cahier-des-charges.md (sécurité)
- Description : permettre de transmettre anonymement des documents (preuves de détournements, de conflits d'intérêts, etc.) à l'équipe, via un outil spécialisé auto-hébergé et accessible par Tor ; guide expliquant la protection légale des lanceurs d'alerte (loi du 21 mars 2022) et les précautions à prendre.
- Point d'attention : outil très sensible (sécurité des sources, responsabilité de l'association sur ce qu'elle publie) ; nécessite une procédure de vérification et l'avis d'un avocat.
- Décision :

### [2026-11-04] Suivi des lois en cours (« Législomètre »)
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md, M4 ou M13.1
- Description : textes en discussion au Parlement, calendrier des votes, amendements importants, alertes par sujet, comptage des recours au 49.3 ; bouton « interpeller mes élus avant le vote ».
- Décision :

### [2026-11-04] Observatoire des libertés publiques
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md, M2 ou M17
- Description : recenser les arrêtés d'interdiction de manifester, les dissolutions d'associations, les lois et décrets restreignant les libertés, les dispositifs de surveillance (drones, vidéosurveillance algorithmique), avec leurs sources et les recours engagés. Lien direct avec la valeur « défense de nos droits fondamentaux ».
- Décision :

### [2026-11-04] Solidarité concrète : caisses de grève et soutien juridique
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md, M12
- Description : annuaire des caisses de grève et des caisses de solidarité juridique (frais d'avocat des personnes poursuivies), avec liens vers leurs pages de dons ; entraide (covoiturage vers les manifestations, hébergement). Une grève dure moins longtemps quand on ne peut pas tenir financièrement : c'est un levier direct de la résistance civile.
- Points d'attention : choix des prestataires de paiement (sans traceurs), règles de l'appel public à la générosité.
- Décision :

### [2026-11-04] Boycotts et alternatives
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md, M12
- Description : fiches sourcées sur les entreprises visées par un boycott (motifs, faits établis) et alternatives possibles. Point juridique à vérifier : l'appel au boycott est en principe une forme de liberté d'expression, mais le dénigrement d'une entreprise peut engager la responsabilité de l'association.
- Décision :

### [2026-11-04] Sécurité numérique et « mode manifestation »
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md, M6
- Description : guides de sécurité numérique pour les militants (téléphone en manifestation, chiffrement, réseaux sociaux, protection de ses données) ; écran « mode manifestation » disponible hors ligne et en un geste, avec l'essentiel : droits, numéro de la legal team, premiers secours, que faire en cas d'interpellation.
- Décision :

### [2026-11-04] « Je veux aider » : bénévolat par compétences
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md, M12 ou M16
- Description : permettre aux personnes de proposer leurs compétences (juristes, traducteurs, développeurs, graphistes, vérificateurs de faits, modérateurs) et à l'équipe de publier des missions. Indispensable pour faire vivre une plateforme de cette ampleur. Données à minimiser (compétences et pseudonyme, pas d'identité).
- Décision :

### [2026-11-04] Transparence de PPF elle-même
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md (nouvelle section ou module) ; vision.md (valeurs)
- Description : publier les comptes de l'association, les dons reçus (montants agrégés), les décisions importantes, la composition et le fonctionnement des instances, le rapport de modération. Une plateforme qui exige des comptes du pouvoir doit être exemplaire : c'est aussi sa meilleure défense contre les accusations.
- Mise à jour du 2026-11-04 : la propriétaire demande une trésorerie publique et un tableau de bord fédérateur ; voir PP-06 à PP-08 dans l'entrée « Inventaire complet des fonctionnalités ».
- Décision :

### [2026-11-04] Soutien aux victimes
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md, M3 et M6
- Description : orienter les victimes de violences (policières ou autres) vers les associations d'aide aux victimes, l'accompagnement juridique et le soutien psychologique ; fiche « que faire après une blessure en manifestation » (certificat médical, dépôt de plainte, saisine de l'IGPN ou du Défenseur des droits).
- Décision :

### [2026-11-04] Réorganiser le cahier fonctionnel par espaces
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md (structure complète) ; dépend des entrées « Restructurer les piliers » (brainstorming-vision.md), « Navigation et UX » et « Briques de contenu communes » (brainstorming-cahier-des-charges.md)
- Proposition : le cahier fonctionnel n'est plus organisé en 16 modules techniques, mais selon les espaces vus par l'utilisateur, chacun reposant sur les briques communes. Correspondance avec l'existant et les idées en cours (noms mis à jour selon la décision ci-dessous) :

| Espace | Rubriques | Reprend |
|---|---|---|
| **En direct** (anciennement « Maintenant ») | Chiffres clés, prochaines mobilisations, fil d'actualité, alertes, journée de mobilisation en direct | M1 (extrait), M2 (extrait), M6 (fil) |
| **Voir** : le mouvement | Chiffres de la mobilisation et de la répression, chronologie, archives, international | M2, M4 (chronologie, archives), M9 |
| **Voir** : le pouvoir | Fiches des responsables publics, votes, promesses, affaires et peines, déclarations contredites par les faits, conflits d'intérêts, argent public, influence des lobbies, législomètre | M4 (fiches), M13.2, M17 (volets 1 à 6), législomètre |
| **Voir** : libertés et contre-pouvoirs | Indépendance de la justice, propriété des médias, état des contre-pouvoirs, libertés publiques | M17 (volets 7 à 9), observatoire des libertés |
| **Comprendre** | Qui décide de ça ?, parcours « Comprendre en 5 minutes », fiches pratiques et droits, décryptage des fausses informations, dossiers, histoire des luttes, bibliothèque, sécurité numérique, ressources pour les enseignants | M6, M7, M8, M13.1 (sauf « Mes élus »), idées en cours |
| **Agir** | Carte et agenda, annuaire, groupes locaux, appels, témoigner, lanceurs d'alerte, solidarité et caisses de grève, boycotts, je veux aider, mode manifestation, secours et sécurité en manifestation, soutien aux victimes, messagerie | M1, M3, M5, M12, M14, idées en cours |
| **Décider** | Revendications et Programme du peuple, campagnes et pétitions, Constitution Citoyenne et Démocratique, interpeller ses élus, s'engager en politique (collectifs, partis, kit du candidat), votations et assemblées citoyennes, élections | M10, M11, M13.3 à M13.7, M13.1 (interpeller) |
| **Mon espace** (anciennement « Mon territoire ») | Tableau de bord personnel et personnalisable : territoire, élus, votes, pétitions, chiffres et contenus suivis | M13.1 (« Mes élus »), idées en cours |
| **Transverse** | Carte, recherche, comptes, modération, transparence de PPF | M15, M16, idées en cours |

- Ce qui ne change pas : le contenu détaillé des modules actuels, leurs règles et leur méthode ; seule leur organisation change. Les numéros de modules peuvent être conservés comme identifiants techniques dans le code.
- Décision : validée par la propriétaire le 2026-11-04, avec deux changements de nom : « Maintenant » devient « En direct » ; « Mon territoire » devient « Mon espace », un tableau de bord personnalisable par l'utilisateur (son territoire, mais aussi tout ce qu'il suit : pétitions, chiffres, contenus). Nouvelle navigation : voir S-05 et le point d'attention n° 22 de l'inventaire. L'entrée « Navigation et UX » du brainstorming du cahier des charges sera mise à jour en conséquence lors du découpage en MVP.

### [2026-11-04] Inventaire complet des fonctionnalités : socle applicatif et fonctionnalités PPF
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md (structure et contenu complets, future version 2.0) ; découpage du cahier des charges en MVP
- Description : devenue trop longue pour un seul document, l'entrée est répartie en quatre documents :
  1. `docs/brainstorming-cahier-fonctionnel-inventaire-1-socle.md` : principes, historique des mises à jour, recommandation et décision, partie A (socle applicatif) ;
  2. `docs/brainstorming-cahier-fonctionnel-inventaire-2-ppf.md` : partie B (fonctionnalités PPF) et fonctionnalités retenues lors du tri ;
  3. `docs/brainstorming-cahier-fonctionnel-inventaire-3-points-attention.md` : points d'attention n° 1 à 25, options, analyses juridiques et décisions ;
  3 bis. `docs/brainstorming-cahier-fonctionnel-inventaire-3b-points-attention-suite.md` : points d'attention n° 26 à 34 (bloc communautaire, libre choix, intelligence artificielle).
- Décision : voir le document 1.

### [2026-11-04] Bloc communautaire : le nerf de la guerre
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0)
- Concerne : cahier-fonctionnel.md (socle A18, A21, A22 ; Agir ; Mon espace) ; inventaire, documents 1 à 3
- Description : la propriétaire estime que l'aspect communautaire est sans doute l'essentiel du projet. Sa définition (2026-11-05) :
  - le **cercle** d'un utilisateur regroupe ses amis et amis proches, sa famille et sa famille proche, et les organisations et collectifs dont il fait partie (un collectif est un groupe ou un club) ;
  - les **personnes suivies** forment un lien à sens unique, comme sur un réseau social classique ;
  - l'utilisateur invite des personnes par lien ou QR code, attribue un ou plusieurs statuts à chaque contact et gère les permissions de chacun de ses cercles ; un lien ne devient effectif que si l'autre accepte la demande ;
  - tout compte vérifié peut créer un **collectif** et le paramétrer (portée, nom, description, image, nombre de participants maximal et actuel, statuts des participants, etc.) ; on peut chercher un collectif et demander à le rejoindre ; le collectif a une page de profil pour partager un calendrier, des appels et tout type de contenu ;
  - des **canaux de communication chiffrés** entre les membres, les cercles et les collectifs, avec une gestion des demandes de contact.
- Proposition : relations et cercles (S-116 à S-123), messagerie chiffrée complétée (S-124 à S-128), collectifs (S-129 à S-136 pour le fonctionnement, AG-47 à AG-53 pour la page, le calendrier, les appels, les décisions et les alliances), partage avec ses cercles (TE-07), alertes en manifestation envoyées à ses cercles (AG-23). Les groupes locaux (AG-04) deviennent des collectifs.
- Décision (2026-11-05), détaillée dans les points d'attention n° 26 à 31 du document 3 bis de l'inventaire : graphe social minimisé (relations et cercles sur les appareils, listes de membres chiffrées sur le serveur) ; statuts privés ; création de collectifs par tout compte certifié, sans limite de nombre ; modération par IA qui alerte l'équipe, décision humaine ; appartenances et réglages protégés au maximum par défaut, que chacun peut librement assouplir après une mise en garde.

### [2026-11-05] Principe de libre choix : protéger par défaut, ne jamais décider à la place de l'utilisateur
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0) ; déjà intégré le 2026-11-05 dans la vision (version 4.2) et le cahier des charges (version 1.1, principe 10)
- Concerne : toute la plateforme ; vision.md (valeurs) ; cahier-des-charges.md (principes, section 5.1) ; cahier-fonctionnel.md ; code/CLAUDE.md
- Description : par défaut, la confidentialité et l'anonymat sont réglés au maximum. Chaque utilisateur peut assouplir autant qu'il le veut les réglages qui concernent ses propres données, jusqu'à les rendre publiques, après une mise en garde simple sur les risques. PPF est un garde-fou, pas un preneur de décision. Ce libre choix ne s'étend pas aux données des autres et ne lève ni les obligations légales ni les protections techniques communes. Détail : point d'attention n° 32 du document 3 bis de l'inventaire.
- Décision : demandée et validée par la propriétaire le 2026-11-05, avec la consigne de l'appliquer dans tous les documents qui en font mention.

### [2026-11-05] Intelligence artificielle : modération, assistant citoyen et crédits
- Statut : Intégré le 2026-11-07 (cahier fonctionnel 2.0) ; hébergement du modèle À valider (brainstorming du cahier des charges)
- Concerne : cahier-fonctionnel.md (S-137, CO-20, S-138, S-139) ; cahier-des-charges.md (section 5.6, hébergement du modèle, fiscalité)
- Description : la propriétaire demande une modération par IA qui alerte l'équipe pour une décision humaine (décidé), et un assistant conversationnel pour les utilisateurs, avec des crédits mensuels gratuits puis un petit abonnement payant ou l'attente du mois suivant.
- Options et recommandations : points d'attention n° 33 et n° 34 du document 3 bis de l'inventaire (hébergement du modèle : service d'IA européen sans conservation des requêtes pour démarrer, puis serveur loué par PPF ; assistant gratuit avec limite mensuelle pour commencer, puis codes de recharge anonymes si les coûts l'exigent ; masquage provisoire des seuls contenus graves et manifestement illicites).
- Décision (2026-11-05) : modération par IA décidée : alerte rouge (contenu grave et manifestement illicite masqué immédiatement en attendant la décision humaine), alerte orange (contenu limite publié, équipe prévenue), publication directe sans notification pour tout le reste, signalement manuel ouvert à tous ; assistant : achat ponctuel d'un produit numérique plutôt qu'un abonnement, avis d'un expert-comptable avant toute vente. Restent à valider : la relecture préalable de certains contenus (point n° 33), l'hébergement du modèle (aucun serveur à installer chez soi, options révisées) et le prestataire de paiement (point n° 34).
- Décision complémentaire (2026-11-05) : relecture avant publication maintenue pour les témoignages, les appels à témoins et les revendications, publication immédiate sous contrôle de l'IA pour le reste ; assistant citoyen et crédits mis de côté, à ajouter plus tard sous forme de module autonome. Reste à valider : l'hébergement du modèle de modération (brainstorming du cahier des charges).
