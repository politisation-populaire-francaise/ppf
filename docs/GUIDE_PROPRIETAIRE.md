# Guide de la propriétaire

Ce guide explique, en langage simple, comment installer, tester, relire et administrer la plateforme. Il est tenu à jour à chaque étape. Version du 5 novembre 2026 (phase 0).

## 1. Où sont les choses

- **Le code, sur votre ordinateur** : `C:\Users\clair\Documents\PPF`. C'est une copie de travail ; la référence est le dépôt GitHub.
- **Le dépôt GitHub** : public, sous votre compte. Son adresse est notée dans le fichier `README.md` dès sa création.
- **Les documents de référence** : `docs\projet` (vision, cahiers des charges et fonctionnel, brainstormings). La version de référence reste dans votre projet claude.ai : quand je modifie une copie locale avec votre accord, je vous le rappelle pour que vous reportiez le changement.
- **Les documents techniques** : `docs` (feuille de route, décisions, modèle de menaces, registre des données, ce guide, journal des modifications) et `docs\guides` (achats et installations, clic par clic).
- **Les outils installés le 5 novembre 2026** : Git, GitHub CLI, JDK 21 (le moteur Java nécessaire à Kotlin), SDK Android (outils de compilation Android), gitleaks (détection des secrets). Ils sont dans votre profil Windows ou dans `C:\Program Files`.

## 2. Installer une version de test sur votre téléphone Android

Chaque version de test est un fichier `.apk`, produit par l'intégration continue à chaque changement accepté, ou par moi en local. Toutes les versions de test portent la même signature : une nouvelle version s'installe par-dessus l'ancienne sans rien effacer.

### Récupérer l'APK depuis GitHub

1. Ouvrez le dépôt sur github.com, onglet **« Actions »**.
2. Cliquez sur la dernière exécution verte de **« CI »** (en haut de la liste).
3. En bas de la page, dans **« Artifacts »**, cliquez sur **« ppf-android-apk »** : un fichier `.zip` se télécharge.
4. Envoyez ce fichier sur votre téléphone : par câble USB (copie dans le dossier « Téléchargements »), ou en vous l'envoyant à vous-même par un canal que vous contrôlez. Décompressez-le sur le téléphone (appui long sur le zip, « Extraire ») pour obtenir le `.apk`.

Quand je produis l'APK sur votre ordinateur, il se trouve dans `C:\Users\clair\Documents\PPF\android\build\outputs\apk\preview\android-preview.apk` : c'est la **version d'essai** (identifiant `org.politisationpopulairefrancaise.app.test`, signée avec la clé de test). Depuis le 6 novembre 2026, c'est le seul fichier à envoyer sur un téléphone. L'ancien fichier `android-debug.apk` reste réservé à l'ordinateur : il est « débogable », c'est-à-dire que n'importe qui branchant le téléphone par câble pourrait lire les fichiers privés de l'application (compte compris). La version d'essai ne l'est pas. Elle s'installe par-dessus l'ancienne version sans rien effacer, et chaque nouveau fichier porte un numéro de version plus grand que le précédent.

### Installer ou mettre à jour l'APK

Suivez le guide pas à pas `docs/guides/installer-version-test-android.md`, que vous pouvez aussi transmettre aux personnes qui testent avec vous (votre sœur, par exemple). En résumé :

1. Sur un Samsung, désactivez le temps de l'installation le **Bloqueur automatique** (Paramètres, Sécurité et confidentialité, Bloqueur automatique).
2. Dans **Mes fichiers**, touchez le fichier `.apk` ; la première fois, autorisez cette source.
3. Si Google Play Protect propose d'**envoyer l'application pour analyse**, touchez **Envoyer** ; s'il parle de développeur inconnu, touchez **Plus de détails** puis **Installer quand même**. S'il parle de **code malveillant** (message rouge), n'installez pas et envoyez-moi une capture.
4. Réactivez le Bloqueur automatique.

Ces avertissements viennent du fait que l'application ne passe pas encore par un magasin d'applications ; ils ne signalent pas un problème dans l'application. Seule une distribution par Google Play les fera disparaître : c'est une décision qui coûte 25 dollars, en attente de votre réponse (brainstorming du cahier des charges, entrée « Distribution des versions de test sur Android »).

Si le téléphone refuse avec un message sur un **conflit de package** (signature), ne désinstallez rien et dites-le-moi : c'est que les clés diffèrent, et je corrige.

### Ce qu'il faut vérifier dans chaque version

- Les écrans qui n'existent pas encore (au 7 novembre 2026, seulement Décider) affichent « Affichage téléphone » en portrait et « Affichage tablette » en paysage (le téléphone tourné) : la barre du bas devient alors une colonne d'icônes sur le côté.
- Le menu s'ouvre par le bouton en haut à gauche et contient les quatre piliers.
- Le mode sombre du téléphone est respecté (Paramètres, Affichage, Thème sombre).
- Avec TalkBack activé (Paramètres, Accessibilité), chaque bouton est annoncé par son nom.

### Vérifier que les barres ne se chevauchent plus (ajouté le 11 novembre 2026)

Depuis Android 15, une application occupe tout l'écran, y compris sous la barre d'état du téléphone (l'heure, la batterie) et sous sa barre de navigation (les trois boutons, ou le trait des gestes). C'est donc à l'application de laisser ces zones libres : c'est ce qui manquait, et ce qui est corrigé (D-180). Je n'ai pu le vérifier que sur des téléphones simulés : votre essai sur un vrai Galaxy compte. Cinq minutes suffisent.

1. **En portrait** : ouvrez l'application. En haut, le bouton du menu, le nom, AIDE, la cloche et l'avatar sont entièrement sous l'heure et la batterie, rien ne se superpose. En bas, les cinq entrées (En direct, Actu, Carte, Agir, Appels depuis le 11 novembre) sont entièrement au-dessus des trois boutons du téléphone. La couleur des deux barres va jusqu'au bord de l'écran, sans bande d'une autre couleur.
2. **Dans chaque espace** (Fil, En direct, Agir, Décider, Comprendre, Mon espace, Revendications) : faites défiler jusqu'en bas ; la dernière ligne se lit en entier au-dessus de la barre du bas. Ouvrez aussi le menu (bouton en haut à gauche) : son premier et son dernier texte sont entièrement visibles.
3. **En paysage** (téléphone tourné, d'un côté puis de l'autre) : la colonne d'icônes et le haut de l'écran ne passent ni sous le poinçon de la caméra ni sous les trois boutons, qui se placent alors sur le côté.
4. **Clavier ouvert** : dans Revendications, touchez « Proposer une revendication », puis le premier champ. Ce que vous écrivez reste visible au-dessus du clavier, et vous pouvez faire défiler jusqu'au bouton d'envoi. Même essai dans Messages (zone d'écriture d'une conversation) et dans Mon espace (« J'ai déjà un compte »).
5. **Feuilles et fenêtres** : le bouton AIDE, puis, dans Revendications, « Filtres » et « Personnaliser ». Leur bouton de fermeture est sous l'heure, leurs boutons du bas au-dessus des trois boutons du téléphone, sans grand vide entre les deux.
6. **Mode sombre**, sans fermer l'application (Paramètres, Affichage, Sombre) : l'heure, la batterie et les trois boutons deviennent clairs sur fond sombre et restent lisibles ; revenez en clair, ils redeviennent sombres.
7. **Navigation par gestes**, si vous voulez l'essayer (Paramètres, Affichage, Barre de navigation) : le trait du bas ne touche pas les libellés de la barre du bas.

Si quelque chose se chevauche encore, envoyez-moi une capture d'écran avec le modèle du téléphone et le sens (portrait ou paysage).

### La nouvelle navigation et le tutoriel (ajouté le 11 novembre 2026)

Quand je vous enverrai une version (seulement si vous la demandez), voici quoi regarder, en trois minutes :

1. **Premier lancement** : la présentation en sept écrans s'ouvre (pourquoi l'application, vie privée, Agir, Se réunir, Décider, AIDE, « Je veux… »). « Passer » est toujours en haut à droite. Les choses pas encore prêtes sont dans un encadré « Bientôt ». Au dernier écran, chacun des quatre boutons mène au bon endroit. Elle ne revient plus ensuite ; « Revoir la présentation de l'application » la relance, dans Mon espace et dans la feuille AIDE.
2. **Barre du bas** : En direct, Actu, Carte, Agir, Appels, dans cet ordre ; l'application s'ouvre sur En direct. « Appels » montre le mur des appels (grève, manifestation, soutien, blocage).
3. **Barre du haut** : le menu, le nom en entier (sur deux ou trois lignes selon la place), le bouton AIDE rouge, plus petit et sans icône, la messagerie, la cloche et votre avatar. Rien ne déborde, même avec une grande police (Paramètres, Affichage, Taille et style de police).
4. **Le menu** (en haut à gauche) : Voir, Comprendre, Décider, Revendications. Rien n'a été retiré.
5. **Téléphone couché** : à gauche, une colonne avec les cinq entrées de la barre du bas, toutes visibles ; le reste est dans le menu.
6. **Le logo officiel** (11 novembre 2026) : sur l'icône de l'application (fond blanc), à côté du nom en haut quand il y a la place, en tête du menu et en bas de Mon espace ; la présentation s'ouvre sur votre bannière à la Marianne. En mode discret (« Outils »), l'icône reste grise et neutre, même à l'ouverture.

### Vérifier la version d'essai allégée (ajouté le 11 novembre 2026)

Pour passer sous 30 Mo, la version d'essai est maintenant « réduite » à la compilation : l'outil retire le code qui ne sert pas. Une erreur de sa part ne se voit qu'en utilisant l'application, et je n'ai pas de téléphone pour l'essayer : votre essai compte. Dix minutes suffisent ; si un écran se ferme tout seul ou reste vide, notez lequel et envoyez-moi le rapport que l'application propose au lancement suivant.

1. **Ouverture** : la présentation, puis En direct ; la barre du bas et la barre du haut.
2. **Carte** : la carte s'affiche et se déplace au doigt.
3. **Agir** : chaque rubrique s'ouvre (Se réunir, S'engager en politique, Fédérer, Témoigner, Solidarité, le simulateur du gréviste, les guides).
4. **AIDE** : la feuille s'ouvre ; touchez un numéro (le téléphone propose d'appeler, vous pouvez annuler).
5. **Compte** : dans Mon espace, créez un compte d'essai, notez la phrase de récupération, puis « Effacer mes clés ».
6. **Messages** : ouvrez la messagerie et un salon.
7. **Comprendre et Décider** : ouvrez une fiche pratique, une pétition, le mur des revendications.
8. **Vote anonyme** : en bas de Mon espace, la ligne du contrôle du vote doit dire qu'il fonctionne sur ce téléphone.
9. **Caméra** : dans le mode manifestation, la caméra protégée s'ouvre (accordez l'autorisation).

### Tester le compte (ajouté le 5 novembre 2026)

Le compte est le premier élément réel de la phase 1. Il ne sert encore à rien d'autre qu'à exister : aucun contenu ne peut être publié. Il vous permet de vérifier la création, la sauvegarde et la restauration. Faites le test avec un compte d'essai, pas avec un compte que vous voudriez garder.

1. Touchez l'icône de personne en haut à droite (**« Mon espace »**), puis **« Créer mon compte »**.
2. Douze mots français s'affichent. Notez-les sur un papier, dans l'ordre, puis touchez **« J'ai noté ces douze mots »**.
3. L'application demande trois des douze mots (par exemple les mots n° 2, 7 et 11). Saisissez-les ; les majuscules, les espaces et les accents tapés autrement n'ont pas d'importance. Essayez d'abord un mot faux : l'application le refuse et explique pourquoi.
4. Après validation, votre **clé publique** s'affiche : une longue suite qui commence par `npub1`. C'est votre identifiant public, un pseudonyme qui ne dit rien de vous.
5. Fermez complètement l'application, puis rouvrez-la : la clé publique est toujours là. Sur Android, elle est enregistrée chiffrée par une clé que le téléphone garde dans sa puce sécurisée.
6. **« Afficher ma phrase de récupération »** : un avertissement s'affiche d'abord ; confirmez, les douze mots réapparaissent, puis **« Masquer »**.
7. **« Afficher ma clé secrète »** : même principe ; la clé commence par `nsec1`. Ne la montrez à personne.
8. **« Se déconnecter de cet appareil »** : un avertissement rappelle que, sans la phrase, le compte est perdu. Confirmez : l'écran revient à « Créer mon compte ».
9. **« J'ai déjà un compte »** : saisissez les douze mots notés à l'étape 2, puis **« Restaurer »**. La clé publique affichée doit être exactement la même qu'à l'étape 4. Vous pouvez aussi coller la clé `nsec1…` à la place des mots.

Si une étape ne se passe pas comme décrit, notez l'étape et le message affiché, et dites-le-moi.

### Tester la navigation et le fil (version du 6 novembre 2026, identité visuelle de vos maquettes)

1. L'application s'ouvre sur le **Fil**. En haut : le bouton du menu, le nom « Politisation Populaire Française » en bleu sur deux lignes, la loupe et la cloche (grisées : la recherche et les notifications n'existent pas encore) et, tout à droite, l'avatar qui ouvre **Mon espace**. En bas : la barre fixe à cinq entrées, Fil, En direct, Carte, Messages, Revendications. Le menu contient les quatre piliers, et la mention « Plateforme citoyenne indépendante, sans lien avec l'État ni le gouvernement ».
2. Sous la barre du haut, les onglets **Tout**, **Comptes PPF**, **Revendications** (et **Mes publications** quand vous avez un compte). Passez de l'un à l'autre en touchant l'onglet ou en glissant le doigt de droite à gauche sur le contenu. Puis le bandeau rouge **EN DIRECT** avec une publication d'exemple : il ouvre l'espace En direct.
3. Sans compte, un encart bleu vous invite à créer le vôtre. Avec un compte, la zone « Partager une publication… » apparaît, avec la mention « Visible par : tout le monde » et le bouton **Publier**. Écrivez un message et publiez-le : il s'affiche en haut, signé « Vous », avec l'horloge « En attente d'envoi au serveur » (quand l'application n'est reliée à aucun serveur).
4. Chaque publication montre l'avatar et le nom de l'auteur (« Politisation Populaire Française » avec la coche bleue de compte vérifié pour les publications de l'équipe), l'heure, « Public », et le badge jaune [EXEMPLE] pour les contenus de démonstration. Les thèmes apparaissent en bleu (#manifestation).
5. Touchez **J'aime** : il passe en rouge carmin ; il ne compte que sur votre appareil pour l'instant. **Commenter** et **Relayer** sont grisés en attendant le cadrage de la vie privée.
6. Tournez le téléphone : la barre du bas devient une colonne d'icônes à gauche ; l'avatar reste en haut à droite.
7. Comparez avec vos maquettes, en clair puis en sombre : couleurs, police (Atkinson Hyperlegible), arrondis, ombres, badges. La barre du bas a remplacé le bouton rond « Carte » de vos maquettes (D-044). Le bouton rouge « AIDE » est présent dans tous les espaces (D-053) : touchez-le pour voir les numéros d'urgence, les avocats de votre territoire et votre point de ralliement ; le mode manifestation se trouve dans l'accueil d'« Agir ».

### Tester le suivi de comptes (ajouté le 7 novembre 2026)

1. Ouvrez l'application sans créer de compte. Dans le fil, l'onglet **Suivis** se trouve juste après « Tout » : touchez-le. Un encadré explique que vous ne suivez encore aucun compte, et une ligne discrète rappelle que la liste reste sur votre appareil.
2. Revenez sur « Tout ». Chaque publication porte, en haut à droite, un petit bouton **Suivre**. Utilisez-le sur une publication de Politisation Populaire Française : il devient « Suivi » avec une coche.
3. Touchez de nouveau l'onglet **Suivis** : les cinq publications d'exemple de ce compte s'y trouvent maintenant.
4. Sur l'une d'elles, utilisez le bouton « Suivi » : il redevient « Suivre » et la vue Suivis se vide.
5. Touchez l'avatar ou le nom de l'auteur d'une publication : une petite boîte s'ouvre avec son nom, sa clé publique complète (« npub1… », sélectionnable pour la copier) et un bouton « Suivre » ou « Ne plus suivre ». « Fermer » referme la boîte sans rien changer.
6. Suivez un compte, fermez complètement l'application, puis rouvrez-la : le compte est toujours suivi. La liste est enregistrée sur l'appareil, et nulle part ailleurs.
7. Si vous avez un compte : dans Mon espace, « Se déconnecter de cet appareil » prévient que la liste des comptes suivis sera aussi effacée ; après confirmation, l'onglet Suivis est de nouveau vide.
8. Sur téléphone, la rangée d'onglets défile de gauche à droite : balayez-la, ou balayez les vues, pour atteindre « Revendications ».

Pas encore là : la synchronisation de cette liste entre vos appareils (sauvegarde chiffrée, à étudier) et sa gestion depuis Mon espace.

### Tester les revendications et les messages (ajouté le 6 novembre 2026)

1. Touchez **Revendications** dans la barre du bas. Huit revendications d'exemple s'affichent en cards : le statut (Nouvelle, En débat, Très soutenue), la revendication en une phrase, son résumé, son territoire et ses thèmes. Les boutons **Pour** et **Contre** restent grisés sans connexion au serveur de PPF (c'est le cas de l'APK de test pour l'instant), et **Débat** viendra plus tard ; la ligne sous les boutons dit pourquoi. Pour essayer le vote, voir plus bas « Essayer le vote anonyme sur l'ordinateur ». Touchez une card : l'argumentaire s'ouvre ; la flèche revient à la liste. Sur l'ordinateur, la liste et le détail sont côte à côte.
2. Dans le Fil, l'onglet **Revendications** montre les mêmes cards.
3. Touchez **Messages** dans la barre du bas : trois onglets, **Privé**, **Collectifs**, **Flux**, se parcourent au doigt (détail dans « Tester la messagerie » ci-dessous).

### Tester les vues et les filtres du mur (ajouté le 6 novembre 2026)

1. Ouvrez « Revendications ». En haut, des onglets : Toutes, Comptes suivis, Société, Santé. Balayez l'écran vers la gauche ou touchez un onglet pour changer de vue. « Santé » ne montre que la revendication sur les médecins de garde.
2. Dans « Toutes », touchez « Filtres ». Choisissez le thème « Éducation » : le bouton du bas indique « Afficher 3 revendications ». Touchez-le. La liste n'en montre plus que trois, une puce « Éducation » apparaît au-dessus ; touchez sa croix pour retirer le filtre, ou « Tout effacer ».
3. Touchez « Tri : Nouveauté » et choisissez « Popularité » : en attendant l'ouverture des votes, l'ordre suit l'avancement (devenue campagne, retenue, très soutenue, en débat, nouvelle). Une phrase l'explique sous ce choix.
4. Ouvrez « Filtres » dans la vue « Santé » : le thème Santé est verrouillé, avec « Défini par la vue « Santé » ».
5. Dans « Toutes », mettez un filtre (par exemple le territoire « Métropole de Lyon »), puis « Enregistrer comme vue », donnez un nom et « Créer la vue ». Un nouvel onglet apparaît juste après « Toutes » et s'affiche. Fermez l'application et rouvrez-la : il est toujours là.
6. Touchez « Personnaliser » : montez ou descendez les vues avec les flèches, renommez ou modifiez une vue personnalisée, retirez une vue, ajoutez-en une (« Ajouter une vue », par exemple « Nationales »), ou « Rétablir les vues par défaut » (une question vous est posée d'abord, « Garder mes vues » en premier).
7. « Comptes suivis » : vide tant que vous ne suivez personne. Suivez le compte d'exemple depuis le fil (bouton « Suivre ») : les huit revendications d'exemple y apparaissent.
8. Avec un compte, l'onglet « Mes revendications » apparaît à la fin.

Vos vues restent sur votre appareil ; les filtres disparaissent quand l'application se ferme.

### Proposer une revendication et voir les vérifications automatiques (ajouté le 6 novembre 2026)

Il faut un compte (Mon espace) pour envoyer ; pour écrire et voir les vérifications, non.

1. Dans « Revendications », touchez **Proposer une revendication**. Le formulaire s'ouvre : la revendication en une ou deux phrases, « En résumé », « Pourquoi », « Ce que la revendication demande », « Ce qui existe déjà », les thèmes (un à trois), le territoire, puis la charte.
2. Écrivez comme revendication : « Cantine à un euro pour les familles modestes ». Pendant que vous tapez, un bloc **Revendications proches** apparaît sous le champ : « Cette revendication semble dire la même chose qu'une revendication existante », avec la revendication d'exemple sur les cantines. Touchez-la : elle s'ouvre ; touchez de nouveau « Proposer une revendication » : votre texte est toujours là.
3. Écrivez à la place : « Augmenter le SMIC et baisser la TVA sur l'énergie ». Le bloc **Vérifications automatiques** dit « À vérifier : votre texte semble contenir plusieurs idées ».
4. Écrivez un numéro de téléphone dans « Pourquoi » (par exemple 06 12 34 56 78) : « À corriger : retirez les coordonnées personnelles », et le bouton d'envoi se grise. Effacez-le.
5. Sans thème choisi, le bouton reste grisé avec « Corrigez d'abord les points marqués À corriger » ; choisissez un thème, puis cochez « J'ai lu la charte et ma revendication la respecte » : le bouton **Envoyer pour relecture** s'active.
6. Touchez-le. Sur votre téléphone, sans serveur, le message est « Revendication gardée sur cet appareil » : elle partira dès qu'un serveur répondra. Touchez « Retour aux revendications », puis l'onglet **Mes revendications** : votre revendication y est, avec le badge « En attente d'envoi ». Elle n'apparaît pas dans « Toutes » : rien n'est public avant la relecture par l'équipe.
7. Sous les vérifications, une ligne rappelle ce qui se passe après l'envoi : comparaison avec toutes les revendications sur le serveur, puis recherche des lois en vigueur et analyse par IA dès qu'elles seront en service, et toujours une relecture par une personne.

Sur l'ordinateur (pour qui veut aller plus loin) : avec le serveur de développement (`gradlew :server:runDev`) et l'application de bureau branchée dessus (`PPF_SERVER_URL=http://localhost:8080`), la revendication part au serveur et affiche « Revendication envoyée en relecture », puis « En relecture » dans « Mes revendications ». Le serveur de développement liste les propositions en attente avec leur rapport à l'adresse http://localhost:8080/dev/revendications/proposals (sur l'ordinateur seulement) ; je peux simuler la décision de l'équipe pour vous la montrer.

### Essayer l'espace « Agir » (ajouté le 7 novembre 2026)

Tout ce que vous verrez est inventé et marqué [EXEMPLE] : mobilisations, appels, organisations, lieux et personnes. Les numéros de téléphone des organisations d'exemple sont pris dans les blocs que l'Arcep réserve aux films et aux séries : ils n'appellent personne. Les sites et les courriels finissent par `example.org` ou `exemple.invalid`, des noms réservés aux exemples. Aucun compte n'est nécessaire pour lire et répondre ; il en faut un pour proposer un événement ou lancer un appel.

#### Sur le téléphone (version d'essai, sans serveur)

Installez l'APK d'essai comme d'habitude (section 2). Le téléphone n'est relié à aucun serveur : il montre les exemples intégrés à l'application, et ce que vous proposez reste sur le téléphone.

**L'accueil d'Agir**

1. Ouvrez le menu (les trois traits en haut à gauche) et touchez **Agir**. Une phrase d'introduction, puis cinq rubriques : Agenda des mobilisations, Appels, Organisations, Collectifs, Guides pour s'organiser. Plus bas, « En préparation » liste sept rubriques grisées, qui ne s'ouvrent pas.
2. Tournez le téléphone : les cartes passent d'une à deux colonnes (trois sur un grand écran).
3. Depuis chaque rubrique, le bouton retour du téléphone ramène à l'accueil d'Agir.

**L'agenda des mobilisations**

4. Touchez **Carte** dans la barre du bas (ou « Agenda des mobilisations » dans Agir). L'écran s'appelle « Carte et agenda » ; un encadré explique que la vue carte arrive bientôt.
5. Les mobilisations sont classées par jour (« Demain », puis la date). Chaque carte montre le type, le titre, l'heure, le lieu et le territoire. Le rassemblement de Seine-Saint-Denis porte la mention **Annulé**, le blocage de Toulouse **Reporté**.
6. Touchez **Passés** : la projection-débat de Rennes du 3 novembre y est.
7. Touchez **Filtres**, choisissez « Grève », puis « Afficher 1 mobilisation » : seule la grève de deux jours reste. Touchez la croix de la puce « Grève » pour revenir à toute la liste. Essayez aussi « Cette semaine », « Choisir des dates », un territoire ou un mot. Vos filtres restent sur le téléphone.
8. Ouvrez la marche de Marseille : la date, le lieu, la mention « Déclarée en préfecture » et la description. Touchez **Ouvrir le lien de l'événement** : la fenêtre « Vous quittez PPF » s'ouvre, avec « Rester sur PPF » en premier ; le lien d'exemple ne mène nulle part.
9. Touchez **Ajouter à mon agenda**, lisez l'avertissement, puis **Créer le fichier d'agenda** : choisissez votre application d'agenda (elle s'ouvre avec l'événement prérempli, vous confirmez ou vous annulez) ou une autre application.
10. Touchez **J'y serai** : la mention apparaît sur la carte de l'événement. Elle reste sur votre téléphone, n'est envoyée nulle part et disparaît un jour après l'événement.
11. Avec un compte, touchez **Proposer un événement**. Essayez une date déjà passée, ou une fin avant le début : le message s'affiche sous le champ. Tapez « Rassemblement pour les services publics » le 14/11/2026 : l'événement d'exemple du même jour est signalé avant l'envoi. Cochez la charte et envoyez : sans serveur, l'écran annonce « Gardé sur votre appareil » et la proposition apparaît dans l'onglet **Mes propositions**. Elle n'est pas dans l'agenda : rien n'est public avant la relecture par l'équipe.

**Les appels**

12. Dans Agir, touchez **Appels**. Sept appels d'exemple sont affichés ; le huitième, clos, n'apparaît qu'avec le filtre « Clos » ou « Tous ».
13. Touchez **Filtres** : choisissez « Ce mois-ci », un type, un territoire, ou tapez des mots. Chaque filtre apparaît en puce : touchez sa croix pour le retirer. Touchez **Tri** : « Échéance la plus proche » met en tête ce qui arrive bientôt ; une phrase explique qu'il n'y a pas encore de tri par popularité.
14. Ouvrez la pétition : l'objectif (1 000 signatures) et le compte à rebours s'affichent, sans barre de progression. Touchez **J'ai signé** : la réponse reste sur votre téléphone. Elle apparaît dans l'onglet **Mes réponses**, où « Effacer mes réponses » demande confirmation (« Garder mes réponses » en premier).
15. Touchez **Ouvrir la pétition** : « Vous quittez PPF » s'affiche avec le nom du site, « Rester sur PPF » en premier.
16. Ouvrez l'appel à témoins : « Je témoigne » est grisé, avec l'explication du canal sécurisé en préparation.
17. Touchez **Lancer un appel** : choisissez un type (« Collecter des fonds » est grisé, réservé aux organisations vérifiées et à PPF), remplissez les champs ; la liste « Avant d'envoyer » dit ce qui manque. Tapez « Garder le bureau de poste » dans le titre d'une pétition : l'appel proche s'affiche. Avec un compte, cochez la charte et envoyez : sans serveur, l'appel reste « En attente d'envoi » dans « Mes appels ».

**Les organisations**

18. Dans Agir, touchez **Organisations** : huit organisations fictives, toutes marquées [EXEMPLE] et « Vérifiée ». Touchez la puce « Syndicats » : il en reste deux. « Tous les types » les remet toutes.
19. Dans **Près de chez moi**, tapez 59000 : d'abord les organisations du Nord, puis celles qui agissent partout en France. Ce que vous tapez reste sur votre téléphone.
20. Ouvrez « Association fictive Les Ateliers de la Lanterne » : la date de vérification, le territoire, la présentation et les contacts. Touchez **Suivre** : le bouton devient « Suivi », et la phrase dessous rappelle que l'abonnement reste sur votre téléphone. Plus bas, l'agenda de l'organisation montre sa prochaine mobilisation, « [EXEMPLE] Assemblée générale ouverte du quartier » à Lyon ; touchez-la : elle s'ouvre dans « Carte ». Une organisation qui n'annonce rien affiche « Aucune mobilisation à venir annoncée par cette organisation. »
21. Touchez le site de l'association : « Vous quittez PPF » s'ouvre ; le grand bouton « Rester sur PPF » la referme sans rien ouvrir. Touchez le téléphone : l'application d'appel s'ouvre avec un numéro de fiction, qui n'appelle personne.
22. Revenez à l'accueil d'Agir : **Collectifs** montre les mêmes salons que dans Messages ; **Guides pour s'organiser** ouvre « Comprendre », où aucune organisation n'apparaît parmi les fiches pratiques.

**Ailleurs dans l'application**

23. Touchez **En direct** : « Prochaines mobilisations » montre les trois prochaines (sans les annulées) ; touchez-en une, elle s'ouvre dans « Carte ».
24. Avec un compte d'essai : dans Mon espace, « Se déconnecter de cet appareil » efface aussi, après confirmation, vos réponses « J'y serai », vos réponses aux appels et le suivi de vos propositions (protection par défaut).

#### Sur l'ordinateur, avec le serveur de développement (relecture, publication, annulation)

C'est là que l'on voit le circuit complet : une proposition attend la relecture de l'équipe, puis elle est publiée ou refusée. Le serveur de développement ne fonctionne que sur votre ordinateur et oublie tout quand on le ferme.

1. Lancez le serveur de développement et une application d'essai reliée à lui : étapes 1 à 4 de « Échanger un message entre deux comptes sur l'ordinateur » (plus bas dans ce guide). Dans l'application, créez un compte d'essai (Mon espace).
2. Dans le navigateur de l'ordinateur, ouvrez http://localhost:8080/agenda : l'agenda du site, lisible sans application et sans JavaScript, avec « [EXEMPLE] Assemblée générale de démonstration » et les mobilisations d'exemple. Tapez « Lyon » dans le territoire et touchez **Filtrer**. Le lien « S'abonner à cet agenda dans un logiciel de calendrier » donne le flux `.ics` (le même agenda pour un logiciel d'agenda).
3. Ouvrez http://localhost:8080/dev/held : la liste, en texte technique, des contenus qui attendent la relecture ; un rassemblement d'exemple y attend déjà. Chaque contenu a un `id`, une suite de 64 lettres et chiffres.
4. Dans l'application : **Carte**, **Proposer un événement**, remplissez le formulaire (titre commençant par [EXEMPLE]), cochez la charte, envoyez. Le message est « En attente de relecture par l'équipe » ; l'onglet **Mes propositions** le montre en relecture. Rechargez http://localhost:8080/dev/held : votre événement y est ; sélectionnez son `id` à la souris et copiez-le (Ctrl+C).
5. **Approuver** (c'est le geste que fera l'équipe dans son écran de relecture, à venir) : ouvrez une nouvelle fenêtre PowerShell et tapez `curl.exe -X POST http://localhost:8080/dev/held/ID/approve`, en remplaçant `ID` par l'identifiant copié (Ctrl+V), puis Entrée. Dans l'application, touchez **Actualiser l'agenda** : l'événement est publié et apparaît dans l'agenda, et sur la page http://localhost:8080/agenda.
6. **Annuler son événement** : ouvrez-le dans l'application, touchez **Annuler mon événement** : une confirmation s'ouvre, « Garder l'événement » en premier. Confirmez : l'événement porte la mention « Annulé » pour tout le monde, sans nouvelle relecture (rechargez la page de l'agenda du site pour le voir).
7. **Refuser** : proposez un autre événement, copiez son `id` dans http://localhost:8080/dev/held, puis tapez `curl.exe -X POST --data "[EXEMPLE] Motif du refus" http://localhost:8080/dev/held/ID/reject`. Dans l'application, rouvrez l'agenda : dans « Mes propositions », la proposition est « Non publié », avec « Raison donnée par l'équipe : [EXEMPLE] Motif du refus ». « Retirer de la liste » l'efface de l'ordinateur.
8. **Appels** : dans Agir, **Appels**, **Lancer un appel** avec ce compte : il part en relecture et apparaît dans http://localhost:8080/dev/held ; approuvez-le de la même façon (étape 5) puis rouvrez les appels : il est publié dans « Mes appels ». Ouvrez-le : **Clore l'appel** demande un bilan, avec « Garder l'appel ouvert » en premier ; après l'envoi, l'appel est affiché clos avec son bilan, sans relecture.
9. Où en est un contenu : http://localhost:8080/api/v1/held?id=ID. Une mobilisation en attente dont la date est passée y apparaît refusée, avec le motif « La date de l'événement est passée avant la relecture. ».
10. À la fin, fermez l'application et arrêtez le serveur (Ctrl+C dans sa fenêtre). Vous pouvez supprimer vous-même le dossier `ppf-essai-1` de votre dossier personnel : il ne contient que ce compte d'essai.

### Tester le bouton AIDE et la sécurité du téléphone (ajouté le 8 novembre 2026)

1. Touchez **AIDE** (rouge, en haut de l'écran du téléphone, en tête du menu sur tablette et ordinateur) : les numéros d'urgence s'affichent, le 15 et le 112 en premier ; touchez-en un, le téléphone propose d'appeler (vous pouvez annuler). Plus bas : les avocats de votre territoire, la rubrique **Besoin de parler ?** (lignes d'écoute : prévention du suicide, violences faites aux femmes, enfance en danger, aide aux victimes, harcèlement, puis deux associations), et votre point de ralliement, gardé sur le téléphone seulement.
2. Dans « Agir », ouvrez **Mode manifestation** : avant de partir, vos droits, numéros utiles, « Préparer mon téléphone ».
3. Dans **Mon espace**, carte « Sécurité de cet appareil » : activez le **verrouillage** avec un code de 6 chiffres au moins (pas 123456 ni 111111), quittez l'application puis revenez : le code est demandé. Le 15 et le 112 restent appelables sans le code.
4. Même carte : **icône discrète** ; après la mise en garde, l'icône de PPF devient « Outils » (gris) dans la liste des applications. Revenez en arrière de la même façon.
5. Le **contenu masqué** est activé : dans la liste des applications ouvertes, PPF apparaît vide, et les captures d'écran sont bloquées (c'est voulu).
6. **Effacement rapide** (à essayer en dernier, sur un compte d'essai) : il rappelle de noter la phrase de récupération, puis efface ce que PPF garde sur le téléphone ; pour retrouver le compte : Mon espace, « J'ai déjà un compte », puis la phrase.

### Tester la solidarité dans « Agir » (ajouté le 8 novembre 2026)

1. Ouvrez « Agir » : les cartes « Solidarité et caisses de grève » et « Je veux aider » sont maintenant ouvertes ; « En préparation » n'en garde que trois.
2. Touchez « Solidarité et caisses de grève » : des caisses fictives marquées [EXEMPLE], chacune avec son type, son territoire, à qui elle sert et qui la gère (« organisation vérifiée par PPF » ou « n'est pas dans l'annuaire de PPF »).
3. Dans « Près de chez moi », tapez 59000 : d'abord les caisses du Nord, puis celles qui servent partout en France. Ce que vous tapez reste sur votre appareil.
4. Ouvrez une caisse ouverte, touchez « Donner sur la page de la caisse » : « Vous quittez PPF » nomme le site et rappelle que les fausses cagnottes existent ; « Rester sur PPF » est en premier et referme simplement la fenêtre. PPF n'affiche jamais de montant : il viendrait d'un autre site et ne peut pas être vérifié.
5. Touchez « Voir la page de l'organisation » : la fiche de l'annuaire s'ouvre ; le retour ramène à la caisse.
6. Onglet « Je veux aider » : cochez « Traduction » : seules les missions de traduction restent ; la phrase dessous rappelle que vos compétences restent sur votre appareil. Sur une mission, « Proposer mon aide » est grisé avec l'explication (il arrivera avec la messagerie de l'équipe, M30).
7. Onglet « Entraide » : l'explication de ce qui se prépare (covoiturage, hébergement) et pourquoi ce n'est pas encore là.
8. Tournez le téléphone ou élargissez la fenêtre : sur ordinateur, la liste et la page sont côte à côte.

### Tester les collectifs dans « Agir » (ajouté le 9 novembre 2026, compilé le 11 novembre 2026)

Ce qui suit sera possible une fois le travail compilé et fusionné (il a été écrit sans pouvoir compiler, la machine étant réservée à une autre équipe). Un collectif est un groupe de citoyens avec une page, des rôles, un calendrier et des appels ; un salon reste un simple espace de discussion, ouvert à tous.

1. Lancez le serveur de développement (`gradlew :server:runDev`), puis l'application de bureau reliée à lui (variable `PPF_SERVER_URL=http://localhost:8080`, puis `gradlew :desktop:run`).
2. Ouvrez « Agir », puis la carte « Collectifs » : deux collectifs fictifs marqués [EXEMPLE] apparaissent (des cyclistes à Lyon, des parents d'élèves à Paris), avec leur type, leur portée et leur territoire. Les salons ordinaires n'y sont pas : le lien « Voir les salons de discussion » les ouvre, et le retour ramène aux collectifs.
3. Touchez un thème (« vélo »), un type ou une portée : la liste se resserre ; « Effacer les filtres » la remet. Si vous avez choisi votre commune dans « Mes élus » (espace « Comprendre »), le filtre « Près de chez moi » apparaît. Tout cela reste sur votre appareil.
4. Ouvrez « Collectif des cyclistes » : sa présentation, ses thèmes, sa charte interne (touchez « Lire la charte interne »), ses rôles publics, et dans « Prochains événements » une balade [EXEMPLE]. Touchez « Rejoindre le collectif » : la phrase rappelle que rien n'est publié. « Ouvrir le salon du collectif » ouvre son salon de discussion.
5. Touchez « Créer un collectif » avec un compte d'essai : comme ce compte n'est pas validé en personne, l'écran l'explique, renvoie vers « Mon espace » (carte « Mon niveau de votant ») et propose de créer un salon à la place. C'est voulu : seul un compte validé en personne peut fonder un collectif.
6. La création elle-même (quatre étapes, charte décochée au départ, mise en garde « Votre pseudonyme sera publiquement relié à ce collectif », « Annuler » avant « Créer le collectif ») est vérifiée par les tests automatiques. Pour l'essayer à la main, il faudra un compte validé en personne par une séance de validation du back-office ; je vous guiderai pas à pas quand ce sera prêt sur le serveur de développement.
7. Élargissez la fenêtre, puis réduisez-la à la taille d'un téléphone : la page reste lisible, centrée, sans débordement ; essayez aussi le mode sombre.

### Tester le minuteur « Sans nouvelles de moi » (ajouté le 9 novembre 2026, compilé le 11 novembre 2026)

Ce minuteur prévient vos proches si vous ne confirmez pas que vous allez bien à l'heure que vous avez choisie. **Il n'est pas encore dans une version installable** : ce guide servira dès qu'il aura été compilé et sera entré dans une version de test.

**Avant de commencer** : il faut **deux comptes** (la personne qui arme le minuteur et un proche qui reçoit l'alerte), et que les deux se soient déjà écrit au moins un message privé (le minuteur propose les contacts de vos conversations). L'idéal est **deux téléphones Android** avec la version de test reliée à la préproduction ; sinon, deux fenêtres de l'application sur l'ordinateur avec le serveur de développement, comme pour la messagerie (section « Échanger un message entre deux comptes sur l'ordinateur », étapes 1 à 8). Gardez toujours le même ordinateur ou les mêmes téléphones pendant l'essai.

1. Sur l'appareil de la personne (compte 1) : « Agir », **Mode manifestation**, rubrique **Sans nouvelles de moi**, **Préparer un minuteur**. Lisez « Comment ça marche ».
2. Cochez le compte 2. Laissez « Dans 2 h » ou touchez **Heure précise** et tapez une heure dans 20 minutes (pour ne pas attendre trop longtemps). Gardez le message proposé ou écrivez le vôtre, en commençant par [EXEMPLE]. Facultatif : un lieu prévu, par exemple « [EXEMPLE] Place de la République ».
3. Choisissez un code « je vais bien » (par exemple 7391 ; 1234 ou 0000 sont refusés), tapez-le deux fois, puis un **code de détresse** différent (par exemple 2580). Touchez **Continuer** : une fenêtre explique qui recevra l'alerte et quand. Touchez d'abord **Annuler** : rien n'est armé. Recommencez et touchez **Armer le minuteur** : « Minuteur armé, dépôts partis : 1 sur 1 ».
4. Sur l'appareil du proche (compte 2) : ouvrez « Agir » (et, si besoin, Messages pour actualiser) : en haut, le bloc **Minuteurs de vos proches** dit « … vous a désigné(e) pour un minuteur jusqu'à HH:MM ». Le message n'est pas encore visible : c'est voulu.
5. **Vrai code** : sur l'appareil de la personne, **Je vais bien**, tapez 7391, **Valider** : « Minuteur annulé ». Chez le proche, après une actualisation des messages, la ligne devient « … a confirmé aller bien ».
6. **Code de détresse** : armez un nouveau minuteur (étapes 2 et 3) avec une heure dans 20 minutes, puis **Je vais bien** avec 2580 : l'écran affiche exactement le même « Minuteur annulé », et plus aucun minuteur n'apparaît. Chez le proche, la ligne reste ; à l'heure prévue, **l'alerte s'affiche d'elle-même** en haut d'« Agir » et dans la feuille AIDE (après le 15 et le 112), avec le message, le lieu, l'heure de la dernière synchronisation et la phrase « une annulation a pu ne pas encore arriver ». Touchez **Masquer cette alerte**, puis **Masquer**.
7. **Repousser** : avec un minuteur en cours, touchez **Repousser**, choisissez « Dans 1 h », tapez le vrai code : « Minuteur repoussé », et l'heure change aussi chez le proche (après actualisation).
8. **Téléphone éteint** (deux téléphones seulement) : armez un minuteur dans 20 minutes, puis éteignez le téléphone de la personne. À l'heure, sur le téléphone du proche (PPF ouvert), l'alerte s'affiche quand même.
9. À la fin, sur un compte d'essai seulement, l'**effacement rapide** efface aussi le minuteur et les alertes reçues ; il n'annule jamais une alerte déjà déposée chez un proche (c'est le but si le téléphone est saisi).

Ce qui n'est pas encore là : le réveil du téléphone du proche à l'heure exacte quand PPF est fermé (il viendra avec les rappels de « Décider ») ; les cercles de « Communauté » à la place des contacts ; l'iPhone.

### Tester la caméra protégée (ajouté le 9 novembre 2026, compilé le 11 novembre 2026)

La caméra protégée prend des photos qui restent chiffrées dans PPF : elles ne vont jamais dans la galerie du téléphone ni dans une sauvegarde en ligne, et la position, le modèle du téléphone et la date sont retirés. **Elle n'est pas encore dans une version installable** : ce guide servira dès qu'elle aura été compilée et sera entrée dans une version de test. Il faut votre **téléphone Android** (sur l'ordinateur, l'écran dit seulement que la caméra protégée est sur l'application Android). Photographiez seulement des objets ou un paysage, jamais une personne réelle.

1. Ouvrez « Agir », **Mode manifestation**, rubrique **Caméra protégée**, puis **Ouvrir la caméra protégée**. La première fois, Android demande l'accès à la caméra : touchez **Pendant l'utilisation de l'application** (ou **Autoriser**). Si vous refusez, l'écran explique pourquoi et propose **Autoriser la caméra**.
2. Visez un objet et touchez **Prendre une photo protégée** : « Photo protégée. Elle est chiffrée dans PPF, hors de la galerie du téléphone. » La vignette apparaît dans **Mes photos protégées**.
3. **Vérifiez qu'elle n'est pas dans la galerie** : quittez PPF, ouvrez l'application Galerie (ou Photos) du téléphone : la photo n'y est pas.
4. **Vérifiez qu'elle est cachée** : revenez dans PPF, sur la caméra protégée, puis ouvrez la liste des applications récentes (le carré ou le geste du bas de l'écran) : l'aperçu de PPF est vide. Essayez une capture d'écran : Android la refuse. C'est voulu, même si « Masquer le contenu » est désactivé dans « Mon espace ».
5. Touchez la vignette : la photo s'ouvre. Touchez **Supprimer**, puis d'abord **Annuler** : elle reste. Prenez une deuxième photo, ouvrez-la, **Supprimer**, puis **Supprimer la photo** : elle disparaît.
6. Ouvrez une photo et touchez **Enregistrer dans la galerie du téléphone** : une mise en garde explique que la copie sortira de la protection. Touchez d'abord **Annuler** : rien ne se passe. Recommencez et touchez **Enregistrer quand même** : « Une copie est dans la galerie du téléphone ». Dans la Galerie, elle porte un nom neutre (IMG_ puis la date) ; la photo reste aussi dans PPF. Pensez à supprimer cette copie de la Galerie après l'essai. Sur Android 8 et 9, le téléphone vous demande d'abord où l'enregistrer.
7. Ouvrez une photo et touchez **Témoigner avec cette photo** : le formulaire « Témoigner » s'ouvre avec la photo, comme une photo choisie dans la galerie (floutage, mention des informations retirées). Le retour ramène au mode manifestation. Depuis « Témoigner », le bouton **Prendre une photo avec la caméra protégée** mène au même écran.
8. Si le verrouillage de PPF est activé (« Mon espace », « Sécurité de cet appareil ») : quittez PPF, revenez : l'écran de verrouillage protège aussi les photos.
9. À la fin, sur un compte d'essai seulement, l'**effacement rapide** efface aussi toutes les photos protégées : il détruit d'abord la clé qui les protège, puis les fichiers. Rouvrez la caméra protégée : « Aucune photo protégée sur ce téléphone ».

Ce qui n'est pas encore là : la vidéo (étape suivante), l'envoi automatique vers des avocats partenaires (son coût de stockage vous sera présenté avant toute décision), l'iPhone.

### Tester le simulateur du gréviste (ajouté le 9 novembre 2026, compilé le 11 novembre 2026)

Le simulateur estime ce qu'une grève retire de la paie, selon le statut (salarié du privé, fonction publique de l'État, territoriale ou hospitalière), et rappelle le préavis et la déclaration à faire avant la grève dans certains secteurs. **Il n'est pas encore dans une version installable** : ce guide servira dès qu'il aura été compilé et sera entré dans une version de test. Il marche de la même façon sur le téléphone et sur l'ordinateur, sans serveur. Tapez des montants fictifs, jamais votre vrai salaire si quelqu'un regarde l'écran : rien n'est enregistré, mais l'écran l'affiche.

1. Ouvrez « Agir », touchez **Solidarité et caisses de grève**, descendez tout en bas de la liste des caisses : l'encadré **Simulateur du gréviste**, puis **Ouvrir le simulateur**.
2. En haut, la phrase au cadenas rappelle que rien n'est enregistré ni envoyé. Le statut **Salarié d'une entreprise** est choisi. Tapez **2400** dans « Rémunération mensuelle brute » (laissez 35 heures par semaine et 7 heures par jour). Plus bas, l'estimation affiche **Retenue estimée : 110,77 €** (une journée de 7 heures sur 151,67 heures par mois), avec le détail, la règle, ses sources et la ligne « Rédigé par l'IA, règles vérifiées le 9 novembre 2026 ».
3. Choisissez **Fonction publique de l'État** : **80,00 €** (un trentième). Pour le jour 1, touchez **Heures** et tapez **2** : toujours **80,00 €**, car dans l'État une heure de grève coûte un trentième entier. Choisissez **Fonction publique territoriale** : **31,65 €** (2 heures divisées par 151,67).
4. Revenez à **Fonction publique de l'État**, touchez **Ajouter un jour de grève** (jour 2, journée entière), puis deux fois **+** sous « Jours sans service entre deux jours de grève » (un week-end) : **320,00 €**, soit quatre trentièmes, comme une grève le vendredi et le lundi suivant.
5. Dans « Votre secteur », choisissez **École maternelle ou élémentaire publique** : sous « Avant de faire grève », la négociation préalable, le préavis de cinq jours francs et la déclaration 48 heures avant apparaissent.
6. Revenez à **Salarié d'une entreprise** et choisissez le secteur **Autre service public géré par une entreprise** : le simulateur dit qu'il ne calcule pas encore ce cas (règle à faire confirmer par un avocat) et garde le rappel du préavis.
7. Sous « Caisses de grève proches », les caisses de grève fictives [EXEMPLE] de l'annuaire apparaissent ; tapez **35000** (Rennes) : seule reste celle qui sert partout en France. Touchez-la : sa page s'ouvre dans la rubrique Solidarité.
8. Tout en bas, touchez une source, par exemple « Service-public.gouv.fr … (fiche F117) » : « Vous quittez PPF » s'affiche ; **Rester sur PPF** referme la fenêtre, **Ouvrir la source** ouvre la page officielle dans le navigateur.
9. Quittez « Agir » (touchez un autre espace en bas), puis revenez au simulateur : tous les champs sont vides, la preuve que rien n'a été gardé. Essayez aussi le mode sombre et, sur l'ordinateur, une fenêtre large : les questions et l'estimation sont côte à côte.

Ce qui n'est pas encore là : les gardes de 24 heures, le forfait en jours, les entreprises privées chargées d'un service public hors transports (règles à confirmer) ; la relecture des règles par un avocat avant l'ouverture publique.

### Tester l'affiche à code QR (ajouté le 9 novembre 2026, compilé le 11 novembre 2026)

Une mobilisation ou un appel devient une affiche A4 ou A3, fabriquée sur votre appareil. Son code QR contient l'événement signé lui-même : un téléphone l'ajoute à son agenda **sans réseau**, après avoir vérifié qu'il n'a pas été modifié. **L'affiche n'est pas encore dans une version installable** : ce guide servira dès qu'elle aura été compilée. Il faut votre **ordinateur** (pour faire l'affiche) et votre **téléphone Android** (pour la scanner). Les événements de l'agenda sont tous fictifs ([EXEMPLE]).

1. **Sur l'ordinateur**, ouvrez « Carte » (ou « Agir », puis « Agenda des mobilisations ») et touchez la mobilisation « Rassemblement pour les services publics » (Paris). Dans son détail, cliquez sur **Faire une affiche**.
2. L'écran « Faire une affiche » montre un aperçu. Choisissez **A4**, puis **A3** : la ligne sous l'aperçu indique le format choisi (« 29,7 × 42 cm » pour l'A3). Revenez en A4.
3. Lisez l'encadré : « Le code QR contient l'événement signé lui-même… » et « Le code ne contient rien sur vous ».
4. Si vous le souhaitez, tapez une mention de l'imprimeur, par exemple « [EXEMPLE] Imprimé par nos soins » : elle s'ajoute en bas de l'aperçu. Elle n'est gardée nulle part.
5. Cliquez sur **Enregistrer en image PNG**, choisissez un dossier (par exemple votre Bureau) et validez : « Affiche enregistrée ». Ouvrez l'image : titre, date en toutes lettres, lieu, organisateur, code QR en bas à gauche et la phrase « Scannez pour ajouter à votre agenda, même sans réseau ».
6. **Sur le téléphone**, coupez le Wi-Fi et les données mobiles (mode avion). Ouvrez PPF, « Carte », puis **Scanner une affiche** en haut de la liste. La première fois, Android demande l'accès à la caméra : touchez **Pendant l'utilisation de l'application**.
7. Visez le code QR de l'image, à l'écran de l'ordinateur (ou sur la feuille imprimée) : « Signature vérifiée », puis « Signé par l'équipe de PPF », et l'événement. Touchez **Ajouter à mon agenda** : comme cet exemple est déjà dans l'agenda du téléphone, il répond « Cet événement est déjà dans votre agenda » (c'est normal ; un événement que le téléphone ne connaît pas encore donnerait « Ajouté à votre agenda »). **Voir dans l'agenda** ouvre son détail.
8. Touchez **Scanner un autre code** et visez un autre code QR (celui d'un emballage, d'un ticket) : « Ce code n'est pas celui d'une affiche PPF : rien n'est ouvert ».
9. Sur l'ordinateur, le bouton « Scanner une affiche » n'apparaît pas : la lecture se fait avec un téléphone. Sur le téléphone, **Faire une affiche** enregistre un PDF : choisissez l'endroit dans la fenêtre qui s'ouvre (par exemple « Téléchargements »), puis ouvrez-le pour vérifier.
10. En bas de l'écran de l'affiche, **Lire la fiche « Coller des affiches et distribuer des tracts »** ouvre la fiche pratique : où l'on peut afficher, ce que la loi demande, ce qui change pendant la campagne présidentielle.

Pour imprimer : choisissez **taille réelle** (ou « 100 % ») dans la fenêtre d'impression, sinon le code QR rétrécit. Ce qui n'est pas encore là : l'iPhone, le PDF sur ordinateur, les affiches d'une fiche ou d'une revendication, les pages du site pour les affiches d'événements très longs.

### Tester les « Kits d'action citoyenne » (ajouté le 11 novembre 2026)

1. Ouvrez « Agir » : sous « S'engager en politique », touchez **Kits d'action citoyenne**.
2. Sous « Je veux… », touchez **Faire grève** : il reste quatre kits (simulateur du gréviste, caisses, « Faire grève : vos droits », collecter de l'argent). Touchez de nouveau **Faire grève** pour tout revoir.
3. Touchez **M'organiser** puis **Utilisable sans réseau** : les collectifs disparaissent (ils demandent le serveur), les guides restent.
4. Touchez un guide : il s'ouvre dans Agir, avec ses sources ; la flèche revient aux kits. Touchez un outil (par exemple le simulateur) : il s'ouvre dans sa rubrique.

### Tester le kit contre le harcèlement (ajouté le 11 novembre 2026, sur le téléphone)

1. Touchez **AIDE**, puis **Harcèlement ou divulgation en ligne** (ou, dans « Agir », la carte du même nom).
2. Touchez **Ajouter une preuve** : la date et l'heure sont déjà remplies. Écrivez une plateforme et un texte inventés (par exemple « [EXEMPLE] message reçu »), puis **Garder cette preuve** : la preuve apparaît avec son empreinte (une suite de chiffres et de lettres).
3. Ouvrez l'onglet **PHAROS** : le texte du signalement reprend la preuve. **Copier le texte** le met dans le presse-papiers ; PPF n'envoie rien.
4. Ouvrez la preuve, **Supprimer cette preuve**, puis **Annuler** : elle reste ; recommencez et confirmez : elle disparaît.
5. Sur l'ordinateur, l'écran dit que les preuves ne sont gardées que sur un téléphone Android ; les modèles restent.

### Tester « S'engager en politique », « Se réunir », « En ce moment » et les appels à la grève et au blocage (ajouté le 11 novembre 2026)

1. Ouvrez « Agir » : sous le titre, la carte **S'engager en politique** donne la prochaine échéance (le dernier jour pour s'inscrire sur les listes électorales, le vendredi 12 mars 2027) et le nombre de jours restants. Touchez **Voir les étapes** : quatre étapes dans l'ordre du calendrier. **Vérifier mon inscription** ouvre le service officiel (il demande FranceConnect) ; les guides s'ouvrent dans Agir ; **Trouver des colistiers dans les collectifs** ouvre les collectifs, et la flèche retour revient aux étapes.
2. De retour sur l'accueil, touchez **Se réunir** : collectifs, organisations, « Créer une association » et salons ; chaque flèche retour revient sur « Se réunir ».
3. Ouvrez la **Carte** : quand une mobilisation de l'agenda est en cours, le bandeau rouge « En ce moment » la nomme, au-dessus de la liste comme de la carte.
4. Dans « Agir », **Appels**, **Lancer un appel** : les types **Faire grève** et **Bloquer** apparaissent. Choisissez **Bloquer** : l'encadré « Bloquer : ce que dit la loi » s'affiche et ne se ferme pas ; un appel à bloquer part toujours en relecture.

### Tester « Fédérer » (ajouté le 11 novembre 2026)

« Fédérer » rassemble ce qui aide à convaincre son entourage : votre liste de proches, le kit « Convaincre autour de soi » (écrit par l'équipe Comprendre, avec ses sources) et des cartes à montrer ou à partager. **Le kit arrivera avec la prochaine mise à jour des contenus** : en attendant, l'écran le dit et la liste des proches marche déjà. Aucune version d'essai n'est envoyée sans votre demande.

1. Ouvrez « Agir » et touchez la carte **Fédérer**, la troisième. L'écran « Fédérer autour de soi » s'ouvre.
2. Touchez **Ouvrir ma liste** : la liste de vos proches s'ouvre. Si PPF n'a pas encore de code, une ligne propose **Choisir un code pour PPF** (rien n'est imposé). Touchez la flèche retour : vous revenez sur « Fédérer », pas sur l'accueil.
3. Quand le kit sera là : sous « Cartes à montrer ou à partager », chaque argument, chaque réponse à une objection et « Le monde bouge » forment une carte, avec la mention « Produit avec l'aide d'une IA ». Touchez **Copier le texte** : « Texte copié ». Collez-le dans une note : la carte, la mention d'origine et l'adresse de la fiche complète apparaissent.
4. Sur le téléphone, touchez **Partager** : Android propose vos applications ; touchez la flèche retour pour ne rien envoyer.
5. Touchez **Lire le kit en entier, avec ses sources** : la fiche s'ouvre dans Agir ; la flèche la referme.

Rien de ce que vous faites ici ne quitte le téléphone, sauf ce que vous choisissez vous-même de partager.

### Tester « Mes proches à mobiliser » (ajouté le 9 novembre 2026, compilé le 11 novembre 2026)

Une liste rien qu'à vous, sur votre appareil, de quelques proches que vous aimeriez entraîner avec vous : pour chacun, un surnom, des sujets qui pourraient l'intéresser, la prochaine étape et, si vous voulez, un rappel. **Elle n'est pas encore dans une version installable** : ce guide servira dès qu'elle aura été compilée et sera entrée dans une version de test. Elle marche de la même façon sur le téléphone et sur l'ordinateur, sans serveur. Pour vos essais, prenez des surnoms inventés (par exemple « [EXEMPLE] Tante M. »), jamais le nom d'une vraie personne.

1. Ouvrez « Agir » et touchez la carte **Mes proches à mobiliser**. L'écran explique la liste et, en bas, l'encadré au cadenas « Ce que garde cette liste ».
2. Touchez **Ajouter un proche** : la mise en garde « Avant de commencer » s'affiche d'abord (ce qui est gardé, que rien n'est envoyé, qu'un surnom suffit). Touchez **Annuler** : rien n'est gardé, vous revenez à l'écran de départ.
3. Touchez de nouveau **Ajouter un proche**, puis **Commencer ma liste** : le formulaire s'ouvre. Touchez **Enregistrer** sans rien écrire : « Écrivez un surnom pour enregistrer ».
4. Tapez « [EXEMPLE] Tante M. ». Choisissez les sujets **Santé**, **Logement** et **Travail** : les autres sujets se grisent (trois au plus). Touchez de nouveau **Santé** pour le retirer.
5. Dans « Prochaine étape », choisissez **Partager un contenu** ; dans « Me le rappeler », choisissez **Demain** (la date s'affiche sous chaque choix). Touchez **Enregistrer**.
6. La carte de « [EXEMPLE] Tante M. » apparaît dans « Ma liste », avec « Prochaine étape : Partager un contenu », ses sujets et la date du rappel. Plus bas, « Des contenus sur ses sujets » propose des fiches et des parcours déjà sur votre appareil (par exemple « Faire grève : vos droits »). Touchez **Copier le lien** : « Lien copié ». Collez-le dans une note : seuls le titre et l'adresse publique du contenu apparaissent, jamais le surnom.
7. Sur le téléphone, touchez **Partager** sur un contenu : Android propose vos applications ; touchez la flèche retour pour ne rien envoyer.
8. Touchez **Passer à : L'inviter à une mobilisation** : l'étape change. Si vous avez ouvert l'agenda auparavant, des mobilisations à venir sur ces sujets passent en tête des contenus proposés.
9. Touchez **Modifier**, choisissez **Pas de rappel** puis **Enregistrer**. Touchez **Retirer** : la question « Retirer ce proche de votre liste ? » s'affiche ; **Annuler** le garde, **Retirer** l'efface de l'appareil.
10. Ajoutez deux proches, puis fermez et rouvrez PPF : la liste est toujours là. Dans « Mon espace », lancez l'**effacement rapide** (ou « Effacer mes clés » si vous avez un compte de test) : en revenant dans la rubrique, la liste est vide.
11. Essayez aussi le mode sombre et, sur l'ordinateur, une fenêtre large : les cartes se rangent par deux.

Ce qui n'est pas encore là : la notification le jour du rappel (elle viendra avec les rappels de l'appareil de « Décider » ; en attendant, le proche passe en tête de la liste avec « À faire aujourd'hui »), l'iPhone, le chiffrement de la liste par une clé du téléphone (question posée au chef d'équipe).

### Tester l'écran « En direct » (ajouté le 7 novembre 2026)

1. Touchez **En direct** dans la barre du bas (deuxième bouton).
2. En haut, **le direct** : la dernière publication du thème « en direct » (fictive).
3. **Alertes** : « Vote dans 5 jours » (motion de censure sur le budget, le 12 novembre) et « Vote dans 11 jours » (Sénat, le 18 novembre). Les jours se comptent à partir d'aujourd'hui : dans quelques jours, ces exemples disparaîtront d'eux-mêmes. Touchez une alerte : la fiche du texte s'ouvre dans « Voir » ; le bouton retour ramène au Fil.
4. **Chiffres clés** : les quatre premiers de « Voir », avec leurs sources côte à côte ; touchez-en un pour ouvrir sa fiche.
5. **Prochaines mobilisations** : les trois prochaines mobilisations de l'agenda (sans les annulées) ; touchez-en une, elle s'ouvre dans « Carte » (mis à jour le 7 novembre 2026 avec l'espace « Agir »).
6. **À la une** : la revendication « devenue campagne » ; « Lire la revendication » l'ouvre dans le mur.
7. Plus bas : les dernières publications de PPF et les derniers faits du mouvement.

Sur l'ordinateur, l'écran se présente en deux colonnes.

### Tester l'espace « Décider » (ajouté le 7 novembre 2026)

Les pétitions sont réelles depuis le 9 novembre 2026 : les deux pétitions ouvertes les plus signées sur le site de l'Assemblée nationale et sur celui du Sénat ce jour-là, avec le nombre de signatures relevé sur le site officiel et la mention « Rédigé par l'IA ». La Constitution Citoyenne et Démocratique, les candidats et leurs réponses restent inventés et marqués [EXEMPLE]. Aucun compte n'est nécessaire, et tout marche sans réseau.

1. Ouvrez le menu (les trois traits en haut à gauche) et touchez **Décider**. En haut, la **Constitution Citoyenne et Démocratique**, puis les **pétitions officielles ouvertes**, puis « Et aussi ».
2. Touchez la carte de la **Constitution Citoyenne et Démocratique**. Lisez l'encart « Les mêmes règles pour tous les candidats » (il dit maintenant qu'une réponse reçue après la date limite n'est pas comptée, votre décision du 7 novembre ; aucune réponse d'exemple n'est en retard), puis les six mesures. Plus bas, chaque candidat a sa carte, par ordre alphabétique : Alex a tout signé, Camille a refusé une mesure (avec son commentaire), Dominique a répondu à trois mesures (les autres sont « En attente » jusqu'au 30 novembre), Sacha n'a pas répondu.
3. Touchez le nom d'un candidat : sa fiche s'ouvre dans « Voir ». Revenez avec le bouton retour.
4. En bas de la page de la Constitution Citoyenne et Démocratique, **Empreinte du texte envoyé** : cette suite de caractères changerait si un seul mot des mesures changeait. Touchez **Copier l'empreinte**.
5. Revenez à l'accueil de « Décider » et touchez la pétition **Retirer le projet de loi relatif à l'ordre public**. Vous voyez le compteur, la barre vers 500 000 signatures, puis chaque seuil avec **ce qu'il obtient** et, en orange, **ce qu'il ne garantit pas** (le débat se termine sans vote).
6. Touchez **Signer sur le site officiel** : une mise en garde s'affiche avant d'ouvrir le vrai site de l'Assemblée nationale (sa page d'accueil, car la pétition est fictive). Touchez **Rester ici**.
7. Plus bas, **Faire signer autour de vous** : touchez **Copier le message** et collez-le dans une note.
8. Touchez **Suivre**, puis revenez à l'accueil : la pétition apparaît dans « Ce que vous suivez ». Cette liste reste sur votre téléphone.
9. Sur l'accueil, touchez **Comprendre les seuils** : une carte par plateforme (Assemblée, Sénat, CESE, référendum d'initiative partagée, initiative européenne), avec le texte officiel et la date de vérification.
10. Touchez **Pétitions closes** : la pétition au Sénat sur les retraites montre ce qu'elle a obtenu.
11. Allez dans **Mon espace** (l'avatar en haut à droite) : tout en bas, la version installée et votre système. Donnez-les-moi si vous me signalez un problème.

Sur l'ordinateur, les réponses à la Constitution Citoyenne et Démocratique forment un vrai tableau, une colonne par mesure.

### Vérifier que le vote anonyme peut marcher sur votre téléphone (ajouté le 7 novembre 2026)

Le vote anonyme (« une personne, une voix ») n'est pas encore ouvert, mais son moteur est déjà dans l'application. Le téléphone le vérifie lui-même, au premier lancement de « Mon espace ». C'est le seul moyen de savoir s'il fonctionne sur un vrai téléphone, car l'ordinateur n'a pas d'émulateur Android.

1. Ouvrez **Mon espace** (l'avatar en haut à droite) et faites défiler tout en bas.
2. Sous la version installée, une ligne indique d'abord « Vérification du vote anonyme sur cet appareil… », puis, au bout d'une seconde environ :
   - **« Vote anonyme : vérification réussie sur cet appareil »** : tout va bien ;
   - ou une ligne orange **« vérification échouée (étape …) »** : envoyez-moi une capture de cette ligne avec la version juste au-dessus. Rien n'est envoyé nulle part, et le vote restera simplement fermé sur ce téléphone.

### Tester le comparateur des candidats (ajouté le 7 novembre 2026, au soir)

Tout est inventé et marqué [EXEMPLE] : l'élection, les quatre candidats et leurs positions. Aucun compte n'est nécessaire, et tout marche sans réseau.

1. Ouvrez **Décider**. Sous la Constitution Citoyenne et Démocratique, la rubrique **Comparer les candidats** affiche « 4 candidats, 3 thèmes ». Touchez la carte.
2. L'encadré du haut rappelle les règles : mêmes thèmes, même ordre, ordre alphabétique, aucune consigne de vote.
3. Sur le téléphone, touchez un thème (Démocratie, Santé, Logement) : les quatre candidats s'affichent dessous, toujours dans le même ordre. Quand un candidat n'a rien publié, la case dit « Pas de position publiée sur ce thème ».
4. Touchez **Lire la source** : l'application demande d'abord si vous voulez quitter PPF. Touchez **Rester ici**.
5. **Sa fiche dans « Voir »** ouvre la fiche du candidat.
6. Sur l'ordinateur, la même page est un tableau : une colonne par candidat, une ligne par thème.

### Tester les rappels d'une élection (ajouté le 9 novembre 2026)

L'élection est réelle : la présidentielle de 2027, dont les dates sont annoncées (premier tour le 18 avril 2027, second tour le 2 mai 2027) mais pas encore fixées par le décret de convocation. Aucun compte n'est nécessaire, et rien ne part sur Internet : les rappels restent sur l'appareil.

1. Ouvrez **Décider**. Dans **Prochaines élections**, touchez la carte « Élection présidentielle de 2027 ».
2. Descendez jusqu'à **Rappels** : rien n'est programmé tant que vous ne le demandez pas. Touchez **Me rappeler ces dates**. Sur le téléphone, Android vous demande d'autoriser les notifications de PPF : touchez **Autoriser** (si vous refusez, les rappels arriveront seulement dans la cloche de l'application).
3. La liste **Prochains rappels** apparaît, avec la date et l'heure de chacun (par exemple « Veille du scrutin, le 17 avril 2027 à 10 h »).
4. Coupez l'interrupteur **Veille du scrutin** : ces rappels disparaissent de la liste. Touchez la croix d'un rappel : il disparaît, et ne reviendra pas.
5. Dans **Mon espace**, notifications : la ligne **Votes et pétitions** est allumée. Éteignez-la puis revenez sur l'élection : un encadré dit que les rappels ne s'afficheront pas, avec un bouton pour la rallumer.
6. Touchez **Ne plus me rappeler cette élection** : tout est effacé, le bouton du début revient.
7. Les vrais rappels arrivent à leur date ; pour en voir un tout de suite, il faudra une élection d'essai plus proche, préparée pour la phase de test.

À l'installation, Android indique que PPF peut « se lancer au démarrage » (permission `RECEIVE_BOOT_COMPLETED`) : elle sert seulement à remettre l'alarme du prochain rappel après un redémarrage du téléphone, ne lit aucune donnée et n'envoie rien.

### Tester les consultations publiques (ajouté le 9 novembre 2026)

Depuis le 9 novembre 2026, la consultation est réelle : le débat public sur le projet de train Réunion Express, ouvert jusqu'au 26 novembre 2026. Comme il concerne La Réunion, il n'apparaît que si une commune de La Réunion est choisie sur l'appareil. Pour l'essayer : dans **Comprendre**, rubrique **Mes élus**, choisissez par exemple Saint-Denis (code postal 97400) ; rien n'est envoyé. Après le 26 novembre, la section disparaît jusqu'à la prochaine consultation. Aucun compte n'est nécessaire. Les étapes ci-dessous décrivent les consultations d'essai des tests automatiques ; sur le téléphone, vous verrez le débat de La Réunion à la place.

1. Ouvrez **Décider** et descendez jusqu'à **Consultations publiques** : la consultation en ligne d'un ministère d'exemple (ouverte, avec le nombre de jours qui restent pour répondre), puis l'enquête publique d'exemple (« À venir », avec sa date d'ouverture).
2. Touchez la consultation en ligne : la page dit qui l'organise, ses dates, ce que prévoit la loi (avec les articles), et que PPF ne recueille aucune réponse.
3. Touchez **Répondre sur le site officiel** : l'application demande d'abord si vous voulez quitter PPF. Touchez **Rester ici** (l'adresse d'exemple ne mène nulle part).
4. Revenez en arrière et ouvrez l'enquête publique. Dans **Rappels**, touchez **Me rappeler cette consultation** : deux rappels apparaissent, à l'ouverture et trois jours avant la clôture, à 10 h. Touchez **Ne plus me rappeler cette consultation** : tout est effacé.

### Tester « Interpeller ses élus » (ajouté le 9 novembre 2026)

Le modèle de courrier est réel et utilisable tel quel : il demande à un député ou à un sénateur comment il votera un texte, à choisir vous-même. Rien n'est envoyé : c'est vous qui envoyez le courrier, si vous le voulez.

1. Ouvrez **Décider** et descendez jusqu'à **Interpeller ses élus**. Touchez le modèle « Avant un vote ».
2. Sans commune choisie, la page vous le dit : le courrier garde « [Nom de l'élu] » et « [Votre commune] ». Pour voir le nom de vos élus s'inscrire, choisissez d'abord votre commune dans **Comprendre**, rubrique **Mes élus**, puis revenez sur le modèle.
3. Modifiez le courrier directement dans la zone de texte, puis touchez **Copier le courrier** : un message confirme la copie. Collez-le dans une note pour vérifier.
4. Les boutons de **Où l'envoyer** ouvrent, après « Vous quittez PPF », la page de contact officielle (des adresses d'exemple pour l'instant).
5. Dans **Vos envois**, touchez **J'ai envoyé ce courrier** : une note apparaît avec la date du jour, gardée sur ce téléphone seulement. Touchez **J'ai reçu une réponse**, puis la croix pour effacer la note.
6. Quittez la page : le texte du courrier n'est gardé nulle part.

### Tester les pétitions locales (ajouté le 9 novembre 2026)

La pétition locale est inventée et marquée [EXEMPLE] ; elle est rattachée au code de commune 69123, et n'apparaît que si cette commune est choisie sur l'appareil.

1. Dans **Comprendre**, rubrique **Mes élus**, choisissez la commune 69123 (code postal 69001). Rien n'est envoyé : le code postal ne quitte pas l'appareil.
2. Ouvrez **Décider** : la section **Pétitions locales** apparaît, avec « 640 signatures sur 1 200 demandées ».
3. Touchez la carte : la page dit à quelle collectivité la demande s'adresse, comment signer (ici sur papier), et ce que dit la loi (un dixième des électeurs d'une commune, une seule demande par trimestre, le conseil décide librement).
4. Sans commune choisie, la section n'apparaît pas.

### Demander un document administratif (ajouté le 9 novembre 2026)

1. Ouvrez **Décider**, section **Demander un document administratif**, puis **Rédiger une demande et suivre ses délais**.
2. Écrivez une administration et un document, tous deux inventés et marqués [EXEMPLE] (par exemple « [EXEMPLE] Mairie de Lyon » et « [EXEMPLE] Délibération du 3 octobre 2026 »), choisissez **Copie papier** : la demande se remplit, avec les articles de loi. Touchez **Copier la demande**.
3. Dans **Mes demandes**, laissez la date du jour ou écrivez une date passée (par exemple 09/10/2026), puis **Noter cette demande** : la demande apparaît avec la date limite de réponse. Avec une date de plus d'un mois, elle est dite refusée et la date limite pour saisir la CADA s'affiche ; **Préparer la saisine de la CADA** montre le texte à copier.
4. **Effacer cette demande** la retire de l'appareil. Rien n'est envoyé à aucun moment.

### « Mon bulletin a été compté » (ajouté le 9 novembre 2026)

Quand une urne est close (par exemple une revendication que l'équipe a retenue), sa page propose **Recompter et vérifier mon bulletin**. Votre appareil télécharge la liste anonyme des bulletins, la même pour tout le monde, refait tout le compte et y cherche votre bulletin. Il vous dit si votre bulletin est compté avec votre choix, sans jamais afficher ce choix ni garder la réponse : elle ne peut servir de preuve à personne, et c'est voulu (personne ne peut vous obliger à prouver votre vote). En cas de problème, une alerte s'affiche.

Pas encore essayable à la main : il faut qu'une urne soit close, ce que fait l'équipe depuis le back-office. Les tests automatiques vérifient la recherche du bulletin et le recomptage.

### Essayer le vote anonyme sur l'ordinateur (ajouté le 7 novembre 2026, au soir)

Le vote marche maintenant de bout en bout, mais seulement avec un serveur. Sur votre ordinateur, un serveur de développement suffit ; il ne contient que des exemples. Il faut deux fenêtres de commande, ouvertes dans le dossier du projet.

1. Dans la première fenêtre, lancez le serveur de développement et laissez-le tourner :

   `gradlew.bat :server:runDev`

   Attendez la ligne « Development server: … http://localhost:8080 ».
2. Dans la seconde fenêtre, lancez l'application de bureau reliée à ce serveur :

   `set PPF_SERVER_URL=http://localhost:8080`

   puis

   `gradlew.bat :desktop:run`
3. Dans l'application, créez un compte dans **Mon espace** (une minute, avec les douze mots), puis ouvrez **Revendications**.
4. Les trois revendications d'exemple « En débat » ou « Très soutenue » ont chacune leur urne. La ligne sous les boutons passe de « s'ouvre dans quelques minutes » à « Votre vote est anonyme » ; comptez deux à quatre minutes après le démarrage du serveur.
5. Touchez **Pour**. Le bouton devient actif, et la ligne dit que votre vote partira tout seul dans quelques minutes, sans votre compte. Ce délai tiré au hasard est voulu : c'est ce qui empêche de relier votre vote à votre compte. Laissez l'application ouverte une dizaine de minutes.
6. La ligne devient « Votre vote est enregistré, anonymement », et les résultats « Citoyens : 1 pour, 0 contre » s'affichent. Les votes des autres arrivent ensuite toutes les trente minutes environ.
7. Vous pouvez changer d'avis (touchez **Contre**) ou **Retirer mon vote** jusqu'à la clôture.
8. Les revendications « Nouvelle », « Retenue » et « Campagne » n'ont pas d'urne : la ligne l'explique.

Pour arrêter, fermez l'application, puis tapez Ctrl+C dans la première fenêtre. Rien n'est gardé : le serveur de développement oublie tout à l'arrêt.

### Tester les partis, le droit de réponse et le signalement d'erreur dans « Voir » (ajouté le 7 novembre 2026)

1. Ouvrez **Voir**, onglet **Le pouvoir** : la rubrique **Partis politiques** arrive avant les responsables publics, les partis par ordre alphabétique. Touchez un parti : toutes les fiches ont les mêmes rubriques dans le même ordre (financement, sièges, aide publique, direction, membres, faits qui visent le parti), même vides.
2. Sur la fiche d'une personne, la puce de son parti ouvre la fiche du parti.
3. En bas de n'importe quel contenu, touchez **Signaler une erreur** : par défaut, l'envoi est anonyme (l'équipe ne pourra pas vous répondre) ; si vous avez un compte, « Avec mon compte » affiche d'abord une mise en garde.
4. Sur la fiche d'une personne ou d'un fait qui la concerne, touchez **Droit de réponse** : le formulaire explique la loi, compte les mots en direct et demande un compte (créé en une minute dans « Mon espace » ; votre texte est gardé pendant ce temps).
5. Sur l'ordinateur, avec le serveur de développement (`gradlew :server:runDev`), ouvrez http://localhost:8080/voir : les mêmes contenus sur le site, lisibles sans JavaScript.

### Tester les parlementaires et leurs votes (ajouté le 7 novembre 2026)

Tout est fictif et marqué [EXEMPLE] : 12 députés, 4 sénateurs, 3 eurodéputés, 6 scrutins.

1. Ouvrez **Voir**, onglet **Le pouvoir**, puis la carte **Tous les parlementaires et leurs votes** : un bandeau « Données fictives [EXEMPLE] » et la mention de la source avec sa date.
2. Cherchez un nom sans accent, filtrez par chambre ou par groupe.
3. Ouvrez un député : sa participation avec sa définition, puis ses votes écrits en toutes lettres (« Pour », « Contre », « Abstention », « Non-votant »), sans couleur de jugement. Un vote corrigé après coup montre la mise au point à côté du vote enregistré.
4. Ouvrez un scrutin : le résultat, le décompte et le tableau par groupe.
5. Ouvrez un sénateur : « Votes du Sénat : bientôt », avec le lien vers sa page officielle (après la mise en garde « Vous quittez PPF »).

### Tester « Cette semaine au Parlement » (ajouté le 7 novembre 2026)

Tout est fictif et marqué [EXEMPLE] : quelques séances de l'Assemblée nationale, du Sénat et du Parlement européen sur les quinze jours qui suivent l'import d'exemple.

1. Ouvrez **En direct** : un bloc « Cette semaine au Parlement » montre les quatre prochains points (heure, assemblée, objet). Touchez **Voir toute la semaine**.
2. La page présente un jour après l'autre (les jours passés sont masqués). Filtrez par assemblée : Assemblée nationale, Sénat, Parlement européen.
3. Chaque point indique l'heure, le type de réunion, l'objet et, quand la source le dit, son état (« Confirmé », « Prévisionnel », « Annulé ») en badge neutre.
4. Touchez un lien officiel (dossier législatif, ordre du jour) : la fenêtre « Vous quittez PPF » s'ouvre d'abord. Essayez aussi « Qui décide de ça ? » (espace Comprendre) et « Interpeller mes élus » (espace Décider).
5. La même page s'ouvre depuis **Voir**, onglet **Le pouvoir**, carte **Tous les parlementaires et leurs votes**, puis, sous la liste, la carte « Cette semaine au Parlement » et son bouton **Voir l'ordre du jour**.

### Tester l'espace « Voir » (ajouté le 6 novembre 2026, tard le soir)

Tout ce que vous verrez est inventé et marqué [EXEMPLE] : personnes, pays, organisations et chiffres. Aucun compte n'est nécessaire, et tout marche sans réseau.

1. Ouvrez le menu (les trois traits en haut à gauche) et touchez **Voir**. Trois onglets apparaissent : **Le mouvement**, **Le pouvoir**, **Libertés**. Faites glisser le doigt de droite à gauche pour passer de l'un à l'autre, comme dans le Fil.
2. Dans « Le mouvement », la première carte « Manifestants lors des journées nationales » montre **trois chiffres côte à côte** (autorités, organisateurs, comptage indépendant) et l'étiquette « Sources divergentes ». Touchez-la.
3. La fiche du chiffre s'ouvre : les trois sources avec leur fiabilité et un lien vers chacune, le graphique d'évolution (une courbe par source ; touchez un point pour voir les valeurs du jour), puis **Voir les données en tableau**. Plus bas : toutes les mesures, la méthode, la correction du 18 octobre, et « Et maintenant ? ».
4. Touchez **Copier avec la source**, puis collez dans une note de votre téléphone : le texte emporte chaque source, sa date et la mention [EXEMPLE].
5. Touchez **Suivre**, puis le **bouton retour** de votre téléphone : vous revenez à l'accueil de « Voir », où « Vos suivis » affiche ce chiffre. Cette liste reste sur votre téléphone.
6. Sur la fiche « Interpellations », touchez « Et maintenant ? » puis **Que faire en garde à vue** : la fiche pratique s'ouvre dans « Comprendre ».
7. Onglet **Le pouvoir** : touchez **Dominique Fictif**. Toutes les fiches ont les mêmes rubriques dans le même ordre (votes, promesses, discours et votes, affaires…), même vides. Dans « Affaires judiciaires », l'encadré de la **présomption d'innocence** ; touchez l'affaire : l'étape de la procédure (« Enquête en cours »), la correction du 5 juin, puis le **droit de réponse de Dominique Fictif** publié sous le contenu, et le bouton « Droit de réponse » qui explique la procédure.
8. Touchez le **projet de loi relatif à l'ordre public** : l'étape (4 sur 7, Sénat), le prochain vote, les deux recours au 49.3, **Qui gagne, qui perd**, les votes des élus et les rencontres avec des représentants d'intérêts.
9. Onglet **Libertés** : le tableau de bord des contre-pouvoirs, l'**observatoire des libertés publiques** (l'arrêté d'Exempleville apparaît ici et dans la chronologie : un même fait, deux endroits), les dossiers, le **journal des corrections**.
10. Touchez **Établi, allégué, fiabilité : ce que veulent dire les étiquettes** : le lexique explique chaque étiquette et chaque étape d'une procédure.
11. En haut, cherchez « temoin » (sans accent) : Sacha Témoin est trouvée.
12. Le bouton retour du téléphone ferme maintenant la page ouverte, puis ramène au Fil, partout dans l'application (avant, il quittait l'application).

Sur l'ordinateur, la fiche d'un chiffre ou d'un texte place la méthode et « Et maintenant ? » à côté du contenu quand la fenêtre est assez large ; la touche Échap fait comme le bouton retour.

### Tester la messagerie (ajouté le 6 novembre 2026 au soir)

### Ce qu'il faut savoir avant de commencer

- Pour s'écrire, deux comptes doivent passer par le même serveur. Le serveur de développement ne fonctionne que sur votre ordinateur, et l'application Android ne joint la préproduction que lorsque le tunnel est actif sur le téléphone (section 6 bis). Sans tunnel, un message écrit sur le téléphone y reste, marqué « En attente d'envoi ».
- Pour voir un vrai échange, le plus simple est d'ouvrir **deux fois l'application sur l'ordinateur, avec deux comptes d'essai**, reliées au serveur de développement. Chaque fenêtre garde ses données dans un dossier d'essai séparé : vos vraies données ne sont pas touchées.

#### Conversations privées et flux sur le téléphone

### Sur le téléphone Android (APK)

1. Installez l'APK de cette version comme d'habitude, ouvrez l'application, créez un compte si ce n'est pas fait.
2. Messages : la liste est vide et indique « Pas de serveur pour l'instant ». Vérifiez l'affichage plein écran : « Nouvelle conversation », collez une clé `npub1…` (par exemple celle d'un compte d'essai de l'ordinateur, envoyée par un moyen à vous), « Commencer », écrivez : le message s'affiche avec l'horloge « En attente d'envoi ». La flèche de retour en haut à gauche ramène à la liste.
3. Onglet « Flux » : même essai qu'au point 12 ci-dessus.

#### Salons des collectifs et conservation des messages sur le téléphone

### Sur votre téléphone Android

Sans tunnel, l'application installée sur le téléphone n'est reliée à aucun serveur : elle montre les salons enregistrés sur l'appareil (aucun pour l'instant) et explique que la création demande le serveur. Les essais complets (créer un salon, écrire, voir un doublon refusé) se feront sur l'ordinateur (ci-dessous), puis sur le téléphone avec le tunnel actif, sur la préproduction.

1. Installez le nouvel APK comme d'habitude, puis ouvrez l'application.
2. Touchez **Messages** dans la barre du bas, puis l'onglet **Collectifs** (ou glissez le doigt de droite à gauche).
3. Vous voyez : le champ « Rechercher un salon », le bouton bleu « Créer un salon », la ligne « Hors ligne : salons enregistrés sur l'appareil. », le titre « Mes salons » avec « Vous n'avez rejoint aucun salon pour l'instant. », puis « Aucun salon connu pour l'instant… », la carte « Vous ne trouvez pas votre collectif… » et, tout en bas, le rappel avec un cadenas : rejoindre un salon ne publie rien.
4. Touchez le champ de recherche et écrivez « santé ». La ligne « Aucun salon ne correspond à « santé ». » apparaît, et le bouton de la carte devient « Créer le salon « santé » ». Touchez-le.
5. Le formulaire prend tout l'écran. Vérifiez : le nom est déjà rempli avec « santé » ; un encadré jaune dit que l'appareil n'est relié à aucun serveur. Écrivez « Lyon » dans **Territoire** : la ligne « Identifiant du salon : sante-lyon » apparaît sous la description.
6. Faites défiler : la charte (« Autorisé », « Interdit ») et la case « J'ai lu la charte de valeurs… », **décochée**. Touchez-la : elle se coche. Plus bas, si vous n'avez pas de compte, un encadré propose « Créer mon compte » ; si vous en avez un, un encadré jaune « Votre pseudonyme sera relié à ce salon », puis « Annuler » à gauche et « Créer le salon » à droite, grisé faute de serveur.
7. Touchez la croix en haut à droite : vous revenez à la liste.
8. Touchez votre avatar en haut à droite (**Mon espace**). Créez un compte si vous n'en avez pas (comme d'habitude). Faites défiler jusqu'à la carte **« Messages privés : conservation sur le serveur »** : « 3 mois » est choisi, avec la mention « Par défaut, la durée la plus protectrice », et la ligne « Vous n'avez rien choisi : le serveur garde vos enveloppes 3 mois. »
9. Touchez **« 6 mois »** : une fenêtre « Garder vos enveloppes plus longtemps ? » s'ouvre. Touchez **Annuler** : « 3 mois » reste choisi.
10. Touchez **« 1 an »**, puis **« Garder 1 an »** : « 1 an » est choisi et la ligne dit « Réglage enregistré sur cet appareil, en attente d'envoi au serveur. »
11. Touchez **« 3 mois »** : aucune fenêtre (revenir à la durée la plus protectrice ne demande rien).
12. Tournez le téléphone en paysage : les écrans se réorganisent sans rien perdre.

#### Échanger un message entre deux comptes sur l'ordinateur

### Échanger un message entre deux comptes sur l'ordinateur

1. Ouvrez une fenêtre PowerShell dans le dossier `C:\Users\clair\Documents\PPF` (dans l'Explorateur, ouvrez ce dossier, puis Fichier, « Ouvrir Windows PowerShell »).
2. Tapez `.\gradlew.bat :server:runDev` puis Entrée. Attendez la ligne qui se termine par `http://localhost:8080`. Laissez cette fenêtre ouverte : c'est le serveur. Il oublie tout quand on le ferme.
3. Ouvrez une deuxième fenêtre PowerShell dans le même dossier et tapez `.\gradlew.bat :desktop:createDistributable` puis Entrée (une seule fois ; quelques minutes la première fois).
4. Dans cette deuxième fenêtre, lancez le premier compte d'essai en collant ces trois lignes, puis Entrée :
   ```
   $env:APPDATA = "$env:USERPROFILE\ppf-essai-1"
   $env:PPF_SERVER_URL = "http://localhost:8080"
   & ".\desktop\build\compose\binaries\main\app\PolitisationPopulaireFrancaise\PolitisationPopulaireFrancaise.exe"
   ```
5. Ouvrez une troisième fenêtre PowerShell dans le même dossier et lancez le second compte de la même façon, avec `ppf-essai-2` à la place de `ppf-essai-1`.
6. Dans chacune des deux fenêtres de l'application : Mon espace, « Créer mon compte », suivez les étapes (douze mots, que vous pouvez ne pas garder puisque ce sont des comptes d'essai).
7. Dans la première fenêtre : Messages. En bas de la liste, sous « Votre clé publique, à donner aux personnes qui veulent vous écrire », sélectionnez la clé `npub1…` à la souris et copiez-la (Ctrl+C).
8. Dans la seconde fenêtre : Messages, « Nouvelle conversation », cliquez dans le champ « npub1… ou clé hexadécimale », collez (Ctrl+V), puis « Commencer ». La conversation s'ouvre à droite de la liste. Écrivez un message (il doit commencer par [EXEMPLE]) et appuyez sur Entrée.
9. Dans la première fenêtre : au plus tard 20 secondes après (ou tout de suite avec le bouton d'actualisation, la flèche en cercle à côté de « Conversations »), la conversation apparaît avec une pastille rouge « 1 ». Cliquez dessus : le message s'affiche, la pastille disparaît. Répondez : la réponse arrive dans la seconde fenêtre de la même façon.
10. Hors ligne : fermez le serveur (dans sa fenêtre, Ctrl+C). Écrivez un message dans une des fenêtres : il s'affiche avec une petite horloge et la mention « Serveur injoignable ». Relancez le serveur (`.\gradlew.bat :server:runDev`) : à l'actualisation suivante, l'horloge disparaît et le message arrive de l'autre côté.
11. Petit groupe : avec un troisième compte d'essai (`ppf-essai-3`), utilisez « Ajouter » dans « Nouvelle conversation » pour mettre deux clés ; donnez un sujet si vous voulez.
12. Flux : dans le Fil, suivez Politisation Populaire Française avec le bouton « Suivre » d'une publication ; dans Messages, onglet « Flux », le compte apparaît ; cliquez dessus pour lire ses publications comme une conversation à sens unique.
13. Explication : dans une conversation, le bouton « i » en haut à droite ouvre « Comment vos messages sont protégés ».
14. Déconnexion : dans Mon espace, « Se déconnecter de cet appareil » prévient que les conversations seront effacées ; après confirmation, Messages invite de nouveau à créer un compte.
15. À la fin, fermez les fenêtres. Les dossiers `ppf-essai-1`, `ppf-essai-2` (et `ppf-essai-3`) dans votre dossier personnel `C:\Users\clair` ne contiennent que ces comptes d'essai : vous pouvez les supprimer vous-même dans l'Explorateur.

#### Salons des collectifs sur l'ordinateur

Avec le serveur de développement lancé (étape 2 ci-dessus) et un compte d'essai ouvert (étape 4) :

### Sur l'ordinateur, avec le serveur de développement (quand la branche du serveur des salons sera fusionnée)

1. Lancez le serveur de développement : `gradlew :server:runDev`.
2. Lancez l'application de bureau reliée à ce serveur : variable `PPF_SERVER_URL=http://localhost:8080`, puis `gradlew :desktop:run`.
3. Créez un compte dans Mon espace, puis Messages, Collectifs, **Créer un salon** : le formulaire s'affiche à droite de la liste. Nom « [EXEMPLE] Collectif vélo », territoire « Lyon », cochez la charte, touchez **Créer le salon** : le salon s'ouvre à droite, il apparaît dans « Mes salons » avec « Rejoint ».
4. Écrivez un message et touchez l'avion en papier : le message apparaît en bas, à droite, signé « Vous ».
5. Recommencez la création avec « [EXEMPLE] Collectif vélo » et « lyon » : l'encadré **« Ce salon existe déjà »** propose **« Rejoindre ce salon »**. Touchez-le : le salon existant s'ouvre.
6. Arrêtez le serveur, écrivez un message : il porte « En attente d'envoi ». Relancez le serveur et touchez le bouton « Actualiser les messages » (les deux flèches) : la mention disparaît.
7. Dans Mon espace, choisissez « 6 mois » et confirmez : la ligne dit « Réglage enregistré sur le serveur. »

### Tester les parcours « Comprendre en 5 minutes » (ajouté le 6 novembre 2026)

1. Ouvrez le menu (bouton en haut à gauche) et touchez **« Comprendre »**. L'écran commence par **« Comprendre en 5 minutes »** : les parcours (l'élection présidentielle, comment une loi est votée, la dissolution, le 49.3 et la motion de censure, et les autres). Depuis le 9 novembre 2026, ce sont de vrais contenus, vérifiés sur les sources officielles et rédigés avec l'aide d'une IA. Chaque carte indique la durée, le nombre d'étapes et de questions, « Produit avec l'aide d'une IA », et « Pas encore commencé ». Les fiches pratiques suivent, sous « Connaître ses droits ».
2. Touchez **« Comment une loi est votée »** : la première page présente le parcours avec son encart « En bref ». Touchez **« Commencer »**.
3. Chaque étape affiche « Étape 1 sur 5 », une barre de progression, un texte court, puis une **question**. Choisissez une réponse et touchez **« Valider ma réponse »** : l'application dit si c'est juste, montre la bonne réponse et l'explication avec l'article de loi. Après une mauvaise réponse, **« Réessayer »** permet de recommencer la question.
4. Passez d'une étape à l'autre avec **« Étape suivante »** et **« Étape précédente »**. Revenez à l'accueil par la flèche en haut à gauche : la carte indique « En cours : étape 2 sur 5 ». Rouvrez le parcours : le bouton propose **« Reprendre à l'étape 2 »**.
5. À la fin, la page **« Parcours terminé »** donne vos bonnes réponses, propose **« Et maintenant ? »** (le bouton « Voir les revendications des citoyens » ouvre le mur des revendications) et liste les sources.
6. Fermez complètement l'application et rouvrez-la : la progression est toujours là. Elle n'est enregistrée que sur votre téléphone, jamais envoyée, et n'est pas liée à votre compte (on peut tout faire sans compte).
7. En bas de l'accueil de « Comprendre », **« Effacer ma progression »** demande confirmation, puis remet tous les parcours à « Pas encore commencé ».
8. Mode avion : tout fonctionne, les parcours sont dans l'application. Sur l'ordinateur, l'accueil reste à gauche et le parcours s'affiche à droite.

Ces quatre parcours sont des brouillons rédigés avec l'aide d'une IA, vérifiés sur Légifrance (version en vigueur au 6 novembre 2026), le Conseil constitutionnel, l'Assemblée nationale et service-public ; ils doivent être relus par l'équipe éditoriale avant toute publication réelle. Pour en modifier un ou en demander un nouveau, dites-le-moi.

### Tester les décryptages, l'histoire des luttes et « Qui décide de ça ? » (ajouté le 7 novembre 2026)

1. Dans **« Comprendre »**, faites défiler l'accueil : après les parcours viennent **« Qui décide de ça ? »**, **« Le vrai du faux »** (les décryptages), **« Connaître ses droits »** (les fiches) puis **« Histoire des luttes »**. Depuis votre décision du 9 novembre 2026, ce sont de vrais contenus, sans la mention [EXEMPLE], vérifiés sur les sources officielles ; chacun indique qu'il a été rédigé avec l'aide d'une IA.
2. Touchez un décryptage : l'affirmation est citée entre guillemets, avec l'endroit où elle circule, puis le **verdict** écrit en toutes lettres (par exemple « Contredit par les faits »). Le lien **« Comment nous choisissons un verdict »** ouvre la page « Notre méthode » qui définit les cinq verdicts. Plus bas, l'encart **« Objections et réponses »** présente les arguments contraires et y répond avec des sources.
3. Touchez un récit de l'histoire des luttes (par exemple le Front populaire) : sous le titre, la période et le pays ; un encart dit **ce qui était demandé** et les **résultats obtenus** ; une **frise** donne les dates ; les objections et réponses présentent les débats des historiens.
4. Touchez **« Manifester : qui autorise, qui peut interdire ? »** (ou une autre fiche « Qui décide de ça ? ») : la fiche commence par l'encart **« Qui décide ? Les élus concernés »** : chaque niveau (commune, État...) avec ce qu'il décide et les élus concernés. Sous « État », le nom d'une personne d'exemple (« Dominique Fictif ») apparaît, liée par l'équipe. Une phrase indique que les noms de vos élus locaux apparaîtront quand l'annuaire officiel des élus sera intégré.
5. En bas de chaque contenu, **« Et maintenant ? »** propose une action (le bouton ouvre le mur des revendications), puis les sources.
6. Les parcours ont maintenant huit sujets ; certains se terminent aussi par des objections et réponses.

### Tester la vague 3 de « Comprendre » : vos élus, le glossaire, les nouveaux contenus (ajouté le 7 novembre 2026)

Trois nouveautés, que vous avez demandées le 7 novembre : l'annuaire des élus, le glossaire (les mots compliqués expliqués partout) et davantage de contenus. Depuis le 9 novembre 2026, ces contenus sont de vrais contenus rédigés avec l'aide d'une IA (votre décision : de vrais contenus plutôt que des exemples), à relire par l'équipe éditoriale avant l'ouverture publique.

#### Sur le téléphone (version d'essai `android-preview.apk`, sans serveur)

Installez la dernière version d'essai comme d'habitude (section 2, « Installer ou mettre à jour l'APK »).

**Vos élus (en attendant le serveur)**

1. Ouvrez le menu (les trois traits en haut à gauche) et touchez **Comprendre**. Juste après « Qui décide de ça ? », touchez **Mes élus**.
2. Cette version n'a pas encore de serveur : la page l'explique et propose les **annuaires officiels** (mairies, Assemblée nationale, Sénat, Parlement européen, Répertoire national des élus). Touchez-en un : la fenêtre **« Vous quittez PPF »** s'ouvre d'abord. Touchez **Rester sur PPF** (ou continuez si vous voulez voir le site officiel).
3. Ouvrez une fiche « Qui décide de ça ? » (par exemple « Le logement et les loyers ») : dans l'encart « Qui décide ? Les élus concernés », une phrase dit que les noms de vos élus locaux viendront plus tard, avec un bouton **Annuaires officiels des élus**.

**Le glossaire**

4. Ouvrez un parcours, par exemple **« Le Conseil constitutionnel »**. Dans le texte, certains mots sont **soulignés en pointillés**, suivis d'un petit **« ? »** dans un rond (par exemple « Constitution » ou « QPC »). Seule la première apparition de chaque mot est soulignée, jamais dans les titres, les liens ou les sources.
5. Touchez le mot ou le « ? » : une **infobulle** s'ouvre sous le mot, avec le terme, le badge [EXEMPLE], la définition rapide et « Produit avec l'aide d'une IA ».
6. Touchez **En savoir plus** : la page du mot s'ouvre par-dessus votre lecture (« En bref », l'explication détaillée, « Voir aussi », « Pour aller plus loin », les sources). Touchez un mot de « Voir aussi » : il s'ouvre à son tour ; le bouton retour revient au mot précédent. Fermez avec la croix ou le retour du téléphone : vous retrouvez votre texte là où vous l'aviez laissé.
7. Touchez à côté d'une infobulle ouverte : elle se ferme.
8. Revenez à l'accueil de « Comprendre » : sous les parcours, la rubrique **Glossaire** propose « Ouvrir le glossaire (64 mots) ». Touchez-la : les mots sont rangés par ordre alphabétique sous leur lettre. Dans la recherche, tapez `senat` (sans accent) puis `49` : le Sénat, puis le 49.3, apparaissent.
9. Les mots soulignés apparaissent aussi dans les autres espaces (« Voir », « Agir », revendications, fiches pratiques). Rien de ce que vous consultez n'est enregistré ni envoyé.

**Les nouveaux contenus**

10. **Parcours** (16 en tout) : huit nouveaux, dans cet ordre de priorité : « S'inscrire sur les listes électorales et voter », « Le droit de grève », « Le Conseil constitutionnel », « Qui fait quoi : la séparation des pouvoirs », « L'Union européenne : qui décide quoi ? », « Commune, département, région : qui s'occupe de quoi ? », « Se présenter à une élection », « Les pétitions officielles ». Chacun se lit étape par étape avec une question à la fin de chaque étape.
11. **« Qui décide de ça ? »** (12 en tout) : huit nouvelles fiches : logement et loyers, hôpital et médecins, eau du robinet, salaires et Smic, impôts locaux, retraites, ramassage des déchets, police municipale et nationale.
12. **Fiches pratiques** (« Connaître ses droits », 5 en tout) : « Faire grève : vos droits » et « Voter par procuration ».
13. Mode avion : tout fonctionne (sauf l'ouverture des annuaires officiels, qui sont des sites extérieurs).

#### Sur l'ordinateur, avec le serveur de développement (annuaire des élus fictifs)

Le serveur de développement sert un annuaire **fictif** : les noms sont inventés (« [EXEMPLE] Prénom Nom »), mais les communes, les codes postaux et les circonscriptions sont réels, pour Lyon, Lille, Marseille, Rennes, Paris et quelques communes voisines. Les vrais noms ne seront chargés qu'en production.

1. Ouvrez une fenêtre PowerShell dans le dossier `C:\Users\clair\Documents\PPF` (dans l'Explorateur, ouvrez ce dossier, puis Fichier, « Ouvrir Windows PowerShell »).
2. Tapez `.\gradlew.bat :server:runDev` puis Entrée. Attendez la ligne qui se termine par `http://localhost:8080`. Laissez cette fenêtre ouverte : c'est le serveur. Pour vérifier, ouvrez http://localhost:8080/api/v1/elus dans le navigateur : un texte technique commence par `{"format":1,"example":true`.
3. Ouvrez une deuxième fenêtre PowerShell dans le même dossier et collez ces deux lignes, puis Entrée :
   ```
   $env:PPF_SERVER_URL = "http://localhost:8080"
   .\gradlew.bat :desktop:run
   ```
   L'application s'ouvre au bout de quelques instants (quelques minutes la première fois).
4. Dans l'application : **Comprendre**, puis **Mes élus**, puis **Indiquer ma commune**. Une phrase rappelle que votre commune reste sur votre ordinateur et que le serveur sait seulement qu'un appareil a téléchargé la liste d'un département.
5. Tapez le code postal `69001` (Lyon) et touchez **Continuer**. L'application annonce la **taille** de la liste du Rhône sur le bouton (« Télécharger (… ko) ») : rien n'est téléchargé avant que vous touchiez ce bouton. Touchez-le.
6. S'il y a plusieurs communes pour ce code postal, choisissez la vôtre ; s'il n'y en a qu'une, elle est choisie tout de suite.
7. La page **Mes élus** s'ouvre avec le bandeau **« Données fictives [EXEMPLE] »**, puis vos élus par niveau : commune (le maire, les adjoints dans l'ordre, puis le conseil municipal), intercommunalité, département, région, État (vos députés et sénateurs), Union européenne. Pour Lyon, le niveau « Département » montre l'**assemblée de la Métropole de Lyon**, qui remplace le conseil départemental. En bas : la source, sa licence et ses dates, et les annuaires officiels.
8. Ouvrez une fiche « Qui décide de ça ? » (par exemple « L'école » ou « Le ramassage des déchets ») : sous chaque niveau de l'encart « Qui décide ? Les élus concernés », les noms fictifs de vos élus apparaissent, avec « Voir tous mes élus » et « Changer de commune ».
9. Revenez à « Mes élus », touchez **Changer de commune** et tapez `69400` (Villefranche-sur-Saône) : cette fois, le niveau « Département » montre les conseillers départementaux de son canton et la présidence du conseil départemental du Rhône, et non la Métropole.
10. Touchez **Oublier ma commune** : une confirmation s'ouvre, avec **Garder ma commune** en premier. Confirmez : la commune et les listes téléchargées sont effacées de l'ordinateur, et la page propose de nouveau « Indiquer ma commune ».
11. Hors ligne : choisissez de nouveau une commune, fermez l'application, arrêtez le serveur (Ctrl+C dans sa fenêtre) et relancez l'application (étape 3) : vos élus s'affichent toujours. **Rechercher une mise à jour** dit alors que le serveur ne répond pas et propose les annuaires officiels.
12. À la fin, fermez l'application et arrêtez le serveur.

### Tester les fiches pratiques (ajouté le 5 novembre 2026, encarts le 6)

1. Ouvrez le menu (bouton en haut à gauche) et touchez **« Comprendre »**. Chaque fiche commence par un encart bleu « En bref », puis des encarts verts « Légal » et rouges « Illégal » avec des listes à puces, et des encarts « Attention » (jaune) et « Conseils » (gris). Les titres des fiches sont en bleu de marque, le texte en Atkinson Hyperlegible, 16 points.
2. La rubrique **« Connaître ses droits »** liste les fiches pratiques, dont droits en manifestation, filmer les forces de l'ordre et garde à vue. Ce sont de vrais contenus depuis le 9 novembre 2026. La ligne d'état indique « Hors ligne : contenus intégrés à l'application ».
3. Touchez une fiche : son texte s'affiche avec les titres, les listes et les sources ; la ligne sous le titre indique le type, la date de mise à jour et l'origine (« Rédigé par un humain »). La flèche en haut à gauche revient à la liste.
4. Coupez le réseau (mode avion) et refaites les étapes 1 à 3 : tout doit fonctionner à l'identique, puisque les fiches sont dans l'application.
5. Sur l'ordinateur, la liste et la fiche s'affichent côte à côte quand la fenêtre est large.

Les textes de ces fiches sont rédigés avec l'aide d'une IA et vérifiés le 9 novembre 2026 sur les textes en vigueur, avec les sources de droit citées en bas de chaque fiche ; ils restent à faire relire par un avocat avant l'ouverture publique. Pour modifier une fiche ou en ajouter une, dites-le-moi : je modifie les fichiers de `content/fiches`, je les signe et je vous livre une nouvelle version.

### Voir « Comprendre » sur le site, sur votre ordinateur (ajouté le 7 novembre 2026)

Le site est la version de PPF pour les iPhone tant que l'application iOS n'existe pas. Il se lit sans JavaScript (le petit programme qui rend les pages interactives, souvent désactivé par prudence).

1. Lancez le serveur de développement : dans le dossier `C:\Users\clair\Documents\PPF`, faites un clic droit, « Ouvrir dans le terminal », tapez `gradlew :server:runDev` et appuyez sur Entrée. Attendez la ligne qui commence par « Comprendre: » (une à trois minutes).
2. Ouvrez votre navigateur à l'adresse http://localhost:8080/comprendre : les rubriques « Connaître ses droits », « Comprendre en 5 minutes », « Qui décide de ça ? », « Le vrai du faux », « Histoire des luttes », le glossaire et « Notre méthode ».
3. Ouvrez une fiche pratique, par exemple http://localhost:8080/comprendre/fiches/garde-a-vue : encarts en couleurs, puis « Les mots du glossaire de cette page », « Et maintenant ? » et les sources tout en bas. Les mots soulignés en pointillés mènent à leur page du glossaire.
4. Ouvrez un parcours, par exemple http://localhost:8080/comprendre/parcours/le-49-3-et-la-motion-de-censure : toutes les étapes sur une page ; sous chaque question, touchez « Voir la bonne réponse » pour la découvrir avec son explication. Rien n'est enregistré ni envoyé.
5. Essayez aussi http://localhost:8080/comprendre/glossaire (lettres et recherche), une fiche « Qui décide de ça ? » (les annuaires officiels en bas de l'encart) et http://localhost:8080/comprendre/hors-ligne (toutes les fiches sur une page, à enregistrer ou imprimer en PDF depuis le menu du navigateur).
6. Hors ligne : après avoir ouvert http://localhost:8080/comprendre une fois, arrêtez le serveur (Ctrl+C dans sa fenêtre) puis rouvrez une fiche : elle s'affiche toujours. Une page jamais ouverte affiche alors « Lire hors ligne ».
7. Mode sombre : réglez Windows en mode sombre (Paramètres, Personnalisation, Couleurs) ; les pages suivent. Réduisez la fenêtre à la largeur d'un téléphone : tout reste lisible.
8. À la fin, arrêtez le serveur (Ctrl+C).

### Voir « Décider » sur le site, sur votre ordinateur (ajouté le 8 novembre 2026)

1. Lancez le serveur de développement comme ci-dessus (`gradlew :server:runDev`) et attendez la ligne qui commence par « Décider: ».
2. Ouvrez http://localhost:8080/decider : la Constitution Citoyenne et Démocratique d'exemple, les pétitions officielles ouvertes, puis à part les pétitions closes.
3. Ouvrez une pétition, par exemple http://localhost:8080/decider/petitions/petition-senat-2456 : le bouton « Signer sur le site officiel » mène au site du Sénat (marqué « site extérieur ») ; PPF ne recueille aucune signature. Plus bas : les relevés du compteur officiel, les étapes et les sources.
4. Ouvrez la Constitution Citoyenne et Démocratique : http://localhost:8080/decider/pacte/pacte-election-exemple : les mesures, la méthode (même texte, même jour, même délai pour tous) et le tableau des réponses des candidats.
5. Réduisez la fenêtre à la largeur d'un téléphone et passez Windows en mode sombre : tout reste lisible. Arrêtez le serveur à la fin (Ctrl+C).

## 3. Lancer l'application de bureau sur votre ordinateur

### Depuis GitHub (installateur Windows)

1. Onglet **« Actions »**, dernière exécution verte, **« Artifacts »**, cliquez sur **« ppf-desktop-windows »** : un `.zip` se télécharge.
2. Décompressez-le (clic droit, « Extraire tout ») et double-cliquez sur le fichier `.msi`.
3. Windows SmartScreen peut afficher « Windows a protégé votre ordinateur » : cliquez sur **« Informations complémentaires »** puis **« Exécuter quand même »**. Ce message apparaît parce que l'installateur n'est pas encore signé par un certificat payant.
4. L'installation se fait sans droits d'administrateur ; l'application apparaît dans le menu Démarrer, dossier « Politisation Populaire Française ».

### Depuis votre ordinateur (sans installateur)

Au 16 décembre 2026, la version la plus récente sur votre ordinateur, avec la nouvelle navigation, est dans `C:\Users\clair\Documents\PPF\.claude\worktrees\ux\desktop\build\compose\binaries\main\app\PolitisationPopulaireFrancaise\`.

1. Ouvrez l'Explorateur de fichiers, collez ce chemin dans la barre d'adresse et appuyez sur Entrée.
2. Double-cliquez sur `PolitisationPopulaireFrancaise.exe`.

Ce dossier est une copie de travail temporaire : après un grand ménage, demandez-moi de préparer de nouveau l'application. Celle du dossier principal (`C:\Users\clair\Documents\PPF\desktop\...`) date du 6 novembre : ne l'utilisez pas. Lancée ainsi, l'application n'est reliée à aucun serveur : elle montre les contenus intégrés. Le dossier contient tout le nécessaire ; rien n'est installé sur l'ordinateur.

### Ce qu'il faut vérifier

- Fenêtre large : la barre latérale est toujours visible avec les cinq sections ; la section ouverte montre ses accès rapides ; le bouton « Carte » est en bas à droite avec son libellé.
- Réduisez la fenêtre : à moins d'environ 840 pixels de large, la barre devient une colonne d'icônes ; à moins d'environ 600, elle devient un menu.
- Mode sombre de Windows respecté.
- Le compte : mêmes étapes que sur le téléphone (section 2, « Tester le compte »). Sur l'ordinateur, le compte est enregistré dans le fichier `%APPDATA%\PolitisationPopulaireFrancaise\identity.json` (tapez `%APPDATA%` dans la barre d'adresse de l'Explorateur). Ce fichier est privé à votre session Windows mais n'est pas encore chiffré par un mot de passe : c'est prévu avant le lancement public, et noté dans le modèle de menaces. Pour tout effacer, utilisez « Se déconnecter de cet appareil » ou supprimez ce fichier.

### Protéger l'ordinateur : chiffrer le disque (ajouté le 8 novembre 2026)

Pourquoi : sur un ordinateur, le code de PPF ferme la porte de l'application, mais ses fichiers restent lisibles par quelqu'un qui emporte l'ordinateur ou son disque. **Chiffrer le disque** (le rendre illisible sans votre session Windows) les protège vraiment ; c'est aussi ce que PPF conseillera aux militants qui utilisent l'application sur ordinateur. Votre ordinateur est sous **Windows 11 Famille** (vu le 8 novembre 2026) : suivez la partie A. La partie B ne concerne que Windows 11 Professionnel. Sources : pages du support de Microsoft en français, consultées le 8 novembre 2026 (« Chiffrement d'appareil dans Windows », « Rechercher votre clé de récupération BitLocker », « Chiffrement de lecteur BitLocker »).

**Savoir quelle édition de Windows vous avez** : clic droit sur le bouton **Démarrer**, **Paramètres**, **Système**, puis tout en bas **Informations système** (Microsoft l'appelle aussi « À propos ») ; l'édition se lit sous **Spécifications Windows** (« Windows 11 Famille » ou « Windows 11 Professionnel »). Raccourci : touches **Windows + R**, tapez `ms-settings:about`, **OK**.

**A. Windows 11 Famille : « Chiffrement de l'appareil »**

1. Ouvrez votre session Windows avec un compte **administrateur** (c'est le cas du compte principal de l'ordinateur).
2. Touches **Windows + R**, tapez `ms-settings:deviceencryption`, puis **OK** : la bonne page des Paramètres s'ouvre directement. (Par les menus : **Démarrer**, **Paramètres**, **Confidentialité et sécurité**, **Chiffrement de l'appareil**.)
3. Si l'interrupteur **Chiffrement de l'appareil** est sur **Désactivé**, mettez-le sur **Activé**. Le chiffrement se fait pendant que vous continuez à utiliser l'ordinateur.
4. Si vous ouvrez Windows avec un **compte Microsoft**, la **clé de récupération** (48 chiffres, à taper si Windows ne reconnaît plus l'ordinateur, par exemple après un changement de matériel) est enregistrée dans ce compte. Pour la noter sur papier : depuis un autre appareil, allez sur `aka.ms/myrecoverykey`, connectez-vous, repérez votre ordinateur et recopiez la clé. Rangez ce papier loin de l'ordinateur. Microsoft ne peut ni retrouver ni refaire une clé perdue.
5. Si vous ouvrez Windows avec un **compte local** (sans adresse Microsoft), le chiffrement ne s'active pas tout seul. Faites quand même les étapes 2 et 3, puis dites-moi ce que Windows affiche à propos de la clé : je vous dirai comment la sauvegarder.

**Si « Chiffrement de l'appareil » n'apparaît pas** : votre ordinateur ne remplit pas une condition. Pour savoir laquelle : **Démarrer**, tapez `Informations système`, clic droit sur le résultat, **Exécuter en tant qu'administrateur**, puis lisez la ligne **Prise en charge du chiffrement automatique de l'appareil** :
- « Conforme aux conditions préalables » : l'option devrait être là ; vérifiez que vous êtes sur un compte administrateur ;
- « Le module de plateforme sécurisée n'est pas utilisable » : la puce de sécurité (TPM) est absente ou désactivée dans les réglages de démarrage (BIOS ou UEFI) ;
- « La liaison PCR7 n'est pas prise en charge » : le démarrage sécurisé est désactivé, ou un appareil est branché au démarrage (station d'accueil, carte graphique externe) ;
- « WinRE n'est pas configuré » : l'environnement de récupération de Windows manque.
Dans ces trois derniers cas, envoyez-moi une capture de cette ligne : changer les réglages de démarrage demande de la prudence, je vous guiderai pas à pas. Passer à Windows 11 Professionnel pour avoir BitLocker est payant : je ne le recommande pas sans en parler d'abord.

**B. Windows 11 Professionnel : BitLocker**

1. Session **administrateur**. **Démarrer**, tapez `BitLocker`, puis choisissez **Gérer BitLocker** (si ce choix n'apparaît pas, votre Windows est l'édition Famille : partie A).
2. Dans la fenêtre **Chiffrement de lecteur BitLocker**, en face du disque `C:`, cliquez sur **Activer BitLocker**.
3. Laissez Windows déverrouiller le disque automatiquement à l'ouverture de session.
4. **Sauvegardez la clé de récupération**, de préférence de deux façons : **Enregistrer dans votre compte Microsoft**, et **Imprimer la clé de récupération** (ou **Enregistrer sur une clé USB**). Ne gardez jamais la clé dans un fichier sur le disque que vous chiffrez, ni la clé USB ou le papier rangés avec l'ordinateur. **Suivant**.
5. Choisissez **Chiffrer le lecteur entier** (recommandé : un disque déjà utilisé garde des traces de fichiers effacés que « l'espace utilisé uniquement » laisserait lisibles).
6. Choisissez **Nouveau mode de chiffrement**, puis **Continuer**, et redémarrez si Windows le demande. Le chiffrement continue en arrière-plan ; l'ordinateur reste utilisable.

Les libellés des écrans de BitLocker viennent d'une page de Microsoft traduite automatiquement : ils peuvent varier un peu à l'écran. En cas de doute, une capture me suffit.

## 4. Relire et accepter une demande de fusion (pull request)

Je ne modifie jamais directement la branche principale. Chaque changement arrive dans une **demande de fusion**, que vous relisez et acceptez.

1. Sur github.com, ouvrez le dépôt, onglet **« Pull requests »**, puis la demande en attente.
2. Lisez la description : ce qui change, comment le tester. Les cases à cocher résument les vérifications faites.
3. Regardez les **« Checks »** : chaque vérification automatique (secrets, traceurs, compilation Linux, compilation Windows) doit être verte. Si une est rouge, je la corrige avant que vous relisiez.
4. Testez si la description le demande (APK ou application de bureau, section 2 ou 3).
5. Pour accepter : bouton **« Merge pull request »**, puis **« Confirm merge »**. Pour refuser ou demander un changement : bouton **« Review changes »**, choisissez « Request changes », écrivez votre remarque. Vous pouvez aussi simplement me le dire ici.
6. Après la fusion, GitHub propose de supprimer la branche : acceptez.

La branche principale refuse toute modification directe, toute suppression et toute réécriture de l'historique, et exige que les vérifications soient vertes.

## 5. La sécurité de vos comptes

- **GitHub** : la double authentification n'est pas encore activée ; elle est obligatoire (cahier des charges, section 8). Guide : sur github.com, photo de profil en haut à droite, **« Settings »**, **« Password and authentication »**, **« Enable two-factor authentication »**, choisissez **« Authenticator app »**, scannez le QR code avec Aegis (ou votre application), tapez le code, puis **téléchargez les codes de secours** et rangez-les sur papier. Dites-moi quand c'est fait.
- **Hostinger** : double authentification activée lors de l'achat des domaines (guide `docs\guides\achat-domaines-hostinger.md`).
- Un mot de passe différent pour chaque compte, dans un gestionnaire de mots de passe.

## 6. Clés et secrets, et où ils sont

- **Clé de signature de test des APK** : `C:\Users\clair\.ppf\ppf-test.keystore`, mot de passe dans `C:\Users\clair\.ppf\ppf-test.env`. Hors du dépôt. Une copie chiffrée est dans les secrets du dépôt GitHub pour l'intégration continue. Si elle est perdue, les téléphones devront désinstaller puis réinstaller l'application de test : rien de grave en phase 0.
- **Clé de signature des commits** : `C:\Users\clair\.ssh\ppf_signing_ed25519`. Sa partie publique est enregistrée dans votre compte GitHub comme clé de signature.
- **Clé de signature de publication** (magasins d'applications) : pas encore créée ; elle sera créée avant la première publication et gardée hors ligne, avec une procédure écrite.
- **Clé de signature des contenus d'exemple** : `C:\Users\clair\.ppf\content-example.nsec`, hors dépôt. Elle signe uniquement les fiches de démonstration intégrées à l'application ; elle sera retirée de la liste des auteurs de confiance avant le lancement public, quand l'équipe éditoriale aura ses propres clés.
- **Clés des comptes d'utilisateurs** (le vôtre compris) : uniquement sur l'appareil où le compte a été créé ou restauré ; sur Android dans le stockage privé de l'application, chiffré par le Keystore du téléphone ; sur l'ordinateur dans `%APPDATA%\PolitisationPopulaireFrancaise`. Aucun serveur ne les reçoit jamais : la phrase de douze mots est le seul moyen de récupération.
- **Clé d'administration du serveur** (7 novembre 2026) : `C:\Users\clair\.ssh\ppf_server_ed25519`. Sa partie publique (`.pub`) est la seule à aller sur le serveur, collée par vous lors de la commande (guide du serveur). L'autre fichier ne quitte jamais votre ordinateur. En cas de vol de l'ordinateur, dites-le-moi : je la retire du serveur.
- **Mot de passe des pages web de la préproduction** : vous le choisissez et le tapez vous-même au premier déploiement, dans l'onglet de terminal que j'ouvre ; il n'est écrit nulle part (le serveur n'en garde qu'une empreinte) : enregistrez-le dans votre gestionnaire de mots de passe.
- Ne m'envoyez jamais un mot de passe ou une clé par la conversation : je n'en ai pas besoin, tout est sur votre ordinateur.

## 6 bis. La préproduction en ligne (ajouté le 7 novembre 2026)

La **préproduction** est la version d'essai de PPF sur Internet, sur le vrai serveur, mais fermée au public : seuls vos appareils, reliés par un tunnel WireGuard, peuvent l'ouvrir, et elle ne contient aucune donnée personnelle d'un utilisateur ou d'un particulier. Elle peut montrer de vrais contenus publics (candidats, partis, actes, mesures), étiquetés « Rédigé par l'IA » (D-276). Le serveur est loué et la préproduction est en ligne depuis novembre 2026. C'est là que vous validez chaque nouveauté avant qu'elle parte en production.

- **Adresse** : https://preprod.politisation-populaire-francaise.org (tunnel actif, puis identifiant `equipe` et le mot de passe ci-dessus).
- **Mise en place**, dans l'ordre : `docs/guides/liaison-github.md` (GitHub), `docs/guides/serveur-hostinger-kvm1.md` (achat et configuration du serveur, après votre accord sur le prix), `docs/guides/wireguard-preproduction.md` (vos deux appareils). Avant l'ouverture au public : `docs/guides/creer-cles-equipe.md` (clé de la boîte de l'équipe et clé de l'équipe de sécurité, douze mots sur papier, avec moi dans la discussion).
- **Mises à jour** : dès qu'un changement est accepté dans la branche principale, GitHub fabrique une nouvelle version du serveur, la signe, et la préproduction l'installe d'elle-même dans les 10 minutes. Si la nouvelle version ne démarre pas correctement, le serveur revient seul à la précédente.
- **L'APK d'essai** se connecte tout seul à la préproduction quand le tunnel est actif sur le téléphone : fil, messages, salons et propositions passent alors par le vrai serveur, et deux téléphones peuvent échanger.
- **La production** (le site public) ne reçoit une version qu'avec votre accord écrit, et seulement une version que vous avez vue tourner en préproduction.

### Ouvrir ou refermer le site de démonstration (ajouté le 16 décembre 2026)

Pour montrer le site à des personnes sans tunnel, il a deux positions. Les trois commandes se tapent **sur le serveur** (je peux le faire pour vous, sur votre demande). Elles ne sont pas encore installées sur le serveur au moment où ces lignes sont écrites : il faut d'abord relancer le script de préparation.

Voir la position actuelle, sans rien changer :

```bash
sudo ppf-preprod-access status
```

Ouvrir : toute personne qui a l'adresse et le mot de passe (identifiant `equipe`) voit le site, sans tunnel.

```bash
sudo ppf-preprod-access open
```

Refermer et revenir au tunnel : seuls les appareils reliés par WireGuard peuvent de nouveau ouvrir le site.

```bash
sudo ppf-preprod-access close
```

- Chaque changement redémarre le relais web : quelques secondes d'interruption.
- Dans les deux positions, le back-office, les pages de signature et les notifications restent derrière le tunnel, et le site demande aux moteurs de recherche de ne pas le référencer.
- Un mot de passe partagé protège moins que le tunnel : refermez après la démonstration.

## 6 ter. Essayer le back-office de l'équipe sur votre ordinateur (ajouté le 13 novembre 2026)

Le back-office est l'espace réservé à l'équipe : tableau de bord, signalements, équipe, rôles. Cet essai se fait sur votre ordinateur, avec des données d'exemple, sans rien mettre en ligne.

1. Demandez-moi de lancer le serveur d'essai avec le back-office. Je vous donne alors un lien qui commence par `http://localhost:8081/invitation/`.
2. Ouvrez ce lien dans votre navigateur (Edge ou Firefox). La page vous propose de créer une **clé d'accès** (un moyen de connexion sans mot de passe, gardé par Windows) : acceptez, puis validez avec votre code Windows ou votre empreinte.
3. Vous arrivez sur le tableau de bord en tant que super administratrice. Dans la barre de gauche : « Signalements », « Recours », « Équipe », « Rôles et permissions », « Signaler un contenu », « Mon application ».
4. Pour ajouter un membre : « Équipe », puis « Inviter un membre », choisissez un pseudonyme et un rôle (de modérateur à super administrateur). La page affiche un lien à usage unique à transmettre à cette personne.
5. Pour voir l'entrée « Administration » dans l'application : dans le back-office, ouvrez « Mon application » et cliquez sur « Obtenir un code ». Dans l'application de bureau (reliée au serveur d'essai), ouvrez « Mon espace », tout en bas « Équipe PPF », saisissez le code puis « Activer l'accès à l'administration ». L'entrée « Administration » apparaît en dernier dans le menu ; elle ouvre le back-office dans le navigateur.
6. Pour voir arriver un signalement : dans le back-office, ouvrez « Signaler un contenu » (un membre de l'équipe signale lui-même), ou, dans l'application reliée au serveur d'essai, touchez « Signaler » sur un appel, une mobilisation ou une revendication. Le contenu apparaît dans la file « Signalements » et sur le tableau de bord.

## 7. Comment je travaille avec vous

- Par petites étapes : j'annonce, je fais, je teste, je vous explique comment tester.
- Avant toute décision structurante, je vous présente des options dans le brainstorming concerné et j'attends votre validation ; la décision est ensuite consignée dans `docs\DECISIONS.md`.
- Aucune dépense, aucune installation, aucune mise en ligne sans votre accord explicite.
- En début de session, je vous rappelle les décisions en attente ; en fin de session, ce qui a été fait, ce que vous devez tester et la prochaine étape.

## 8. Petit lexique

- **Dépôt** : l'ensemble du code et de son historique, sur GitHub et en copie sur votre ordinateur.
- **Commit** : un changement enregistré dans l'historique, avec un message qui dit ce qu'il fait.
- **Branche principale (`main`)** : la version de référence ; tout le reste est du travail en cours.
- **Demande de fusion (pull request)** : une proposition de changement, relue avant d'entrer dans la branche principale.
- **Intégration continue** : les vérifications automatiques lancées à chaque changement (tests, secrets, traceurs, compilation).
- **APK** : le fichier d'installation d'une application Android.
- **Gradle** : l'outil qui compile le projet.
- **SDK Android** : les outils fournis par Android pour compiler une application Android.
- **Préproduction** : la copie d'essai de la plateforme, en ligne mais fermée au public (sauf quand vous l'ouvrez pour une démonstration), avec des contenus publics ou d'exemple et aucune donnée personnelle d'utilisateur.
- **WireGuard** : un logiciel de tunnel chiffré ; il relie un appareil au serveur comme un câble privé.
- **Image** (Docker) : le serveur emballé avec tout ce qu'il faut pour tourner, identique en préproduction et en production.
- **Empreinte** (digest) : le code unique d'une image ; deux images différentes n'ont jamais la même empreinte.
- **DNS** : l'annuaire d'Internet, qui associe un nom (`preprod.politisation-populaire-francaise.org`) à l'adresse d'un serveur.
