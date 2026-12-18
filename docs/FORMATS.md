# Formats ouverts de la plateforme

Version 1 des formats, 5 novembre 2026. Ce document décrit les formats de données que la plateforme expose ou exporte, pour que n'importe qui puisse lire, vérifier et réutiliser ses contenus (cahier des charges, section 3.2 : identifiants stables et export JSON documenté). Toute évolution incompatible donne une nouvelle version numérotée ; les anciens fichiers restent lisibles.

## 1. Clés et identités

Une identité est une paire de clés secp256k1, la même famille de clés que Nostr.

| Forme | Exemple | Usage |
|---|---|---|
| Clé publique en hexadécimal (64 caractères minuscules) | `3bf0c63fcb93463407af97a5e5ee64fa883d107ef9e558472c4eb9aaaefa459d` | Dans les événements signés (`pubkey`) |
| Clé publique lisible, bech32 (NIP-19) | `npub180cvv07tjdrrgpa0j7j7tmnyl2yr6yr7l8j4s3evf6u64th6gkwsyjh6w6` | Affichée aux utilisateurs, partagée |
| Clé secrète lisible, bech32 (NIP-19) | `nsec1…` | Sauvegarde ou export par l'utilisateur seul ; jamais transmise |

La clé publique est un pseudonyme : elle ne révèle rien de la personne mais relie entre eux les contenus d'un même compte.

### Phrase de récupération

Douze mots d'une liste officielle BIP-39 (française par défaut, anglaise acceptée). La clé est dérivée selon NIP-06 : graine BIP-39 sans mot de passe, puis chemin BIP-32 `m/44'/1237'/0'/0/0`. Exemple officiel (liste anglaise) : la phrase `leader monkey parrot ring guide accident before fence cannon height naive bean` donne la clé publique `npub1zutzeysacnf9rru6zqwmxd54mud0k44tst6l70ja5mhv8jjumytsd2x7nu`.

La même phrase donne aussi la **clé de secours** (S-146, D-134, section 4 undecies) : chemin `m/44'/1237'/0'/1/0`, branche « 1 » de BIP-32 que NIP-06 n'utilise pas. Pour la phrase d'exemple ci-dessus, sa clé publique est `bfbb7b7fa954b8e5468bebf7b899696f5aab822412013053d891ed7602fbc24e`. Elle ne sert qu'à signer l'avis de compromission ; l'appareil ne la garde pas.

## 2. Événement signé (format d'export des contenus)

Chaque contenu publié est un événement au format Nostr NIP-01, en JSON :

```json
{
  "id": "dc90c95f09947507c1044e8f48bcf6350aa6bff1507dd4acfc755b9239b5c962",
  "pubkey": "3bf0c63fcb93463407af97a5e5ee64fa883d107ef9e558472c4eb9aaaefa459d",
  "created_at": 1644271588,
  "kind": 1,
  "tags": [],
  "content": "[EXEMPLE] Texte du contenu",
  "sig": "230e9d8f…"
}
```

| Champ | Contenu |
|---|---|
| `id` | SHA-256, en hexadécimal minuscule, de la sérialisation canonique ci-dessous. C'est l'identifiant de cette version exacte du contenu. |
| `pubkey` | Clé publique de l'auteur, hexadécimal minuscule. |
| `created_at` | Date de création, en secondes depuis le 1er janvier 1970 (UTC). |
| `kind` | Type de l'événement, entier de 0 à 65535 (section 3). |
| `tags` | Liste de listes de chaînes. Le premier élément d'une étiquette est son nom. |
| `content` | Le contenu lui-même (texte, ou JSON selon le type). |
| `sig` | Signature Schnorr BIP-340 de `id` par la clé de l'auteur, 128 caractères hexadécimaux. |

### Sérialisation canonique (pour calculer `id`)

Le tableau JSON `[0,"pubkey",created_at,kind,tags,"content"]` sans aucun espace ni retour à la ligne, en UTF-8. Dans les chaînes, seuls sept caractères sont échappés : `"` en `\"`, `\` en `\\`, retour à la ligne en `\n`, retour chariot en `\r`, tabulation en `\t`, retour arrière en `\b`, saut de page en `\f`. Tout autre caractère, accents compris, est écrit tel quel. Un événement est **authentique** si `id` correspond à cette sérialisation et si `sig` est une signature valide de `id` par `pubkey`.

### Pourquoi ce format

Il est déjà lu par des dizaines d'applications (Nostr), il est signé par construction et il permettra en phase 3 de relayer les contenus sur Nostr et sur des miroirs statiques sans les re-signer.

## 3. Types d'événements (`kind`)

Le numéro détermine le comportement :

| Plage | Comportement |
|---|---|
| 1, 2, 4 à 44, 1000 à 9999 | Réguliers : conservés tels quels. |
| 0, 3, 10000 à 19999 | Remplaçables : le plus récent du même auteur et du même type remplace le précédent. |
| 20000 à 29999 | Éphémères : non conservés. |
| 30000 à 39999 | Adressables : remplaçables par identifiant (`d`), voir section 4. |

Types standards utilisés : `0` (profil), `1` (note courte), `5` (demande de suppression), `30023` (article long), `31923` (événement de calendrier daté, NIP-52 : mobilisation de l'agenda, section 4 sexies), `31925` (réponse à un événement de calendrier, NIP-52 : réponse publique d'une organisation à une mobilisation, section 4 sexies), `9` (message d'un salon, NIP-29), `9000`, `9001`, `9002` et `9005` (rôles et modération d'un salon, NIP-29, D-131 : section 5, partie rôles et modération), `39000` (description d'un salon, NIP-29), `1776` (engagement envers une clé de secours) et `1777` (avis de compromission), du brouillon NIP-41 : section 4 undecies, `1985` (étiquette NIP-32 : statut d'une revendication), `1040` (attestation OpenTimestamps, NIP-03 : preuve d'horodatage d'une archive). Types propres à PPF : `37240` (certificat d'une clé de travail de la plateforme) et `37241` (liste de l'équipe pour les accords de signature), section 4 decies ; types privés, qui ne voyagent que chiffrés dans une enveloppe : `8590` à `8592` (témoignages, `docs/integration/agir-temoignages.md`) et `8593` (minuteur « Sans nouvelles de moi », section 4 quindecies). Les types propres aux contenus PPF (fiche pratique, événement de mobilisation, revendication, etc.) seront attribués dans la plage adressable et ajoutés ici au fur et à mesure.

## 4. Identifiant stable d'un contenu modifiable

Un contenu adressable porte une étiquette `["d", "identifiant"]`. Son adresse stable est `kind:pubkey:identifiant`, par exemple `30023:3bf0c63f…459d:fiche-droits-manifestation`. Elle ne change pas quand le contenu est corrigé, alors que `id` change à chaque version. L'identifiant peut contenir des deux-points : l'adresse se lit en coupant aux deux premiers.

## 4 bis. Contenus éditoriaux (fiches pratiques, dossiers, décryptages, articles)

Un contenu éditorial est un événement de type `30023` (NIP-23). Son `content` est le texte en Markdown (titres `##`, paragraphes, listes `-`, gras `**`, liens `[texte](adresse)`). Ses étiquettes :

| Étiquette | Contenu | Obligatoire |
|---|---|---|
| `d` | Identifiant stable du contenu (par exemple `garde-a-vue`), jamais modifié | Oui |
| `title` | Titre | Oui |
| `summary` | Résumé | Non |
| `published_at` | Première publication, secondes depuis 1970, en texte | Non |
| `t` | Un thème par étiquette (`droits`, `manifestation`, …) | Non |
| `ppf-type` | `fiche-pratique`, `dossier`, `decryptage`, `article` (défaut), `parcours`, `histoire`, `qui-decide`, `fiche-pedagogique` ou `revendication` (et les briques de « Voir », section 4 quinquies) ; `appel` et `organisation` pour l'espace « Agir » (section 4 sexies) ; `suite` pour les suites d'une mobilisation (section 4 septdecies) ; `glossaire` pour une entrée du glossaire (ci-dessous, D-048) | Non |
| `ppf-status` | Revendications seulement : `nouvelle`, `en-debat`, `tres-soutenue`, `retenue` ou `campagne` | Non |
| `ppf-territory` | Revendications seulement : le territoire concerné (« France », un département, une métropole) | Non |
| `ppf-territory-code` | Code du référentiel des territoires (section 4 nonies) à côté du libellé ; pas encore accepté par le serveur pour les revendications | Non |
| `ppf-from` | Revendications de l’équipe seulement : `mouvement` pour une revendication déjà portée par le mouvement, relevée par PPF (D-152) ; lue seulement sur une clé de l’équipe | Non |
| `ppf-carried-by` | Avec `ppf-from` : qui la porte, où et quand, une étiquette par organisation ou appel, dans l’ordre des sources (D-152) | Non |
| `ppf-supported-by` | Toute revendication de l’équipe : une organisation (parti, syndicat, collectif) qui la soutient publiquement, avec la date ; sources dans le texte ; affichée « Également portée par » (D-152) | Non |
| `ppf-duration` | Parcours : durée de lecture annoncée ; fiches pédagogiques : durée de la séance ; en minutes (1 à 240) | Non |
| `ppf-rhythm` | Parcours seulement : rythme de lecture conseillé ; seule valeur, `quotidien` (une leçon, c'est-à-dire une étape, par jour, comme « Je découvre », CO-19). Simple suggestion affichée au lecteur, jamais un verrou ; une valeur inconnue est ignorée | Non |
| `ppf-origin` | `human` (rédigé par un humain) ou `ai-assisted` (produit avec l'aide d'une IA) | Oui |
| `ppf-review-by` | Tous les types de « Comprendre » et de « Voir » (D-097) : date de revue `AAAA-MM-JJ` (champ `review_by` de l'en-tête et du formulaire), postérieure à la date de mise à jour, écrite après les étiquettes propres au type. Elle ne masque ni ne bloque jamais un contenu et n'est pas montrée au public : elle alimente seulement la file « À revoir » de la rédaction (dates passées et 60 jours à venir). Lue par `core.editorial.ReviewDates` ; une valeur qui n'est pas une date est ignorée | Non |
| `ppf-correction` | Journal public des corrections (circuit éditorial, D-095) : date `AAAA-MM-JJ` (heure de Paris), résumé public du changement, nature `correction` (erreur de fond) ou `mise-a-jour` ; une étiquette par mise à jour d'un contenu publié, celles des versions précédentes reprises à l'identique et jamais retirées ; mêmes deux premières positions que dans « Voir » (section 4 quinquies) | Non (obligatoire sur une mise à jour publiée par le circuit éditorial) |

La date de dernière mise à jour est `created_at`. Une nouvelle version porte le même `d` et une date plus récente : elle remplace la précédente partout (section 4). L'application n'affiche que les contenus dont l'auteur figure dans sa liste d'auteurs de confiance.

Dans le Markdown, un bloc ouvert par une ligne `::: en-bref`, `::: legal`, `::: illegal`, `::: attention` ou `::: conseil` et fermé par une ligne `:::` est un **encart** (résumé, ce qui est légal, ce qui est illégal, avertissement, conseils). Les lecteurs qui ne connaissent pas cette convention voient simplement le texte du bloc.

### Parcours « Comprendre en 5 minutes »

Un parcours (cahier fonctionnel, M13.1) est un contenu éditorial de `ppf-type` `parcours` (décision D-033). Son Markdown se lit ainsi (`core/comprendre/ParcoursFormat`) :

- le texte avant le premier intertitre `## ` est l'**introduction** (son encart « En bref ») ;
- chaque intertitre `## ` (hors d'un encart) ouvre une **étape** ; l'intertitre `## Sources` n'est pas une étape : il vient en dernier et porte les sources ;
- un bloc `::: quiz` ... `:::` clôt chaque étape : une ligne `? question`, de deux à cinq options `- [ ] texte` dont une seule `- [x] texte`, puis une ou plusieurs lignes `> explication` (la bonne réponse et sa source) ;
- un bloc `::: et-maintenant` ... `:::` porte les actions proposées à la fin (« Et maintenant ? ») : une puce faite d'un seul lien `[texte](ppf:<espace>)` vers un espace de l'application (`revendications`, `agir`, `decider`, `carte`, `comprendre`...) devient un bouton ; les autres puces restent du texte.

L'application lit un quiz mal formé comme une étape sans question ; l'outil de signature refuse un parcours dont une étape, un quiz, le bloc « Et maintenant ? » ou les sources manquent ou sont mal formés. Un lecteur qui ne connaît pas ce format voit un article ordinaire.

**Progression, sur l'appareil seulement** : tables locales `learning_progress(address, furthest_step, completed_at, updated_at)` et `learning_answer(address, step, choice, correct)`, indexées par l'adresse stable du parcours (`30023:<clé>:<identifiant>`), étapes et options numérotées à partir de 0. Elles ne sont jamais envoyées, ne sont pas liées au compte et s'effacent d'un geste.

### Décryptages, histoire des luttes, « Qui décide de ça ? » (D-038)

Blocs communs du Markdown de « Comprendre » (`core/comprendre/ContentBlocks`) :

- `::: objections` ... `:::` : des paires faites d'une ligne `? objection` puis d'une ou plusieurs lignes `> réponse` (la réponse cite sa source) ; affiché comme un encart « Objections et réponses » (pluralisme) ;
- `::: chronologie` ... `:::` : des lignes `- DATE : texte`, DATE au format `AAAA`, `AAAA-MM` ou `AAAA-MM-JJ`, dans l'ordre des dates ; affiché comme une frise.

| `ppf-type` | Étiquettes et corps |
|---|---|
| `decryptage` | `ppf-verdict` (obligatoire) : `exact`, `plutot-exact`, `trompeur`, `contredit-par-les-faits`, `inverifiable` ; `ppf-claim` (obligatoire) : l'affirmation mot pour mot ; `ppf-claim-context` : où et quand elle circule. Corps : l'explication, un bloc `objections` (obligatoire), « Et maintenant ? », `## Sources` en dernier. |
| `histoire` | `ppf-country` et `ppf-period` (début, fin facultative ; obligatoires), `ppf-claim` (une par revendication), `ppf-result` (une par résultat obtenu), comme les mouvements de « Voir ». Corps : contexte, déroulé avec un bloc `chronologie`, ce qui a été obtenu, ce qui a fonctionné ou échoué, un bloc `objections` (obligatoire), « Et maintenant ? », `## Sources`. |
| `qui-decide` | Corps commençant par un bloc `::: decideurs` : une ligne `- niveau | rôles | ce que ce niveau décide (référence)` par niveau, du plus proche au plus lointain ; niveaux `commune`, `intercommunalite`, `departement`, `region`, `etat`, `union-europeenne` ; rôles `maire`, `elu-local`, `depute`, `senateur`, `eurodepute`, `ministre`, `president`. Étiquettes `a` de rôle `personne` vers les personnes publiques de « Voir » à nommer dans l'encart des élus concernés. « Et maintenant ? » et `## Sources` obligatoires. |
| `fiche-pedagogique` | Fiche pédagogique pour la classe (CO-13, D-096, `docs/integration/comprendre-enseignants.md`), dossier `content/enseignants/`, identifiant `classe-<identifiant du parcours>-<niveau>`, paquet `comprendre.json`. Étiquette `a` de rôle `parcours` vers le parcours qu'elle fait vivre (`["a", "30023:<clé>:<identifiant>", "", "parcours"]`, une seule, obligatoire) ; `ppf-level` (obligatoire) : `lycee`, `cycle-4` ou `atelier` (kit d'atelier d'éducation populaire, CO-24, identifiant `atelier-<identifiant du parcours>`) ; `ppf-programme` (500 caractères au plus) : le programme officiel servi en une phrase, avec le numéro et la date du Bulletin officiel et « vérifié le AAAA-MM-JJ », obligatoire pour `lycee` et `cycle-4`, refusé pour `atelier` ; `ppf-duration` obligatoire (55 pour une heure de cours ; de 45 à 120 pour un atelier). Corps : sections `## Objectifs`, `## Prérequis`, `## Déroulé` (étapes `- 10 min : texte` dont la somme fait la durée), `## Débat guidé` (un bloc `objections` d'au moins deux objections, une de chaque côté du débat), `## Pour aller plus loin` (facultative), `## Sources`, dans cet ordre ; aucun bloc `quiz` : les questions à main levée sont celles du parcours lié, réponses à part pour l'enseignant. Le rappel de neutralité (un texte pour la classe, un autre pour les ateliers) et la licence sont des textes fixes de l'application et du site. |

La page qui définit la méthode et les verdicts est un article d'identifiant `notre-methode`.

### Glossaire (D-048)

**Fichier source** `content/glossaire/<slug>.md` (format complet dans `content/README.md`) :

```markdown
---
slug: motion-de-censure
title: [EXEMPLE] Motion de censure
summary: Vote par lequel les députés peuvent renverser le gouvernement.
variants: motion de censure, motions de censure
topics: parlement, gouvernement
see_also: 49-3, dissolution, gouvernement
related: parcours:le-49-3-et-la-motion-de-censure, qui-decide:ecole
origin: ai-assisted
published_at: 2026-11-07
updated_at: 2026-11-07
---
Explication détaillée (« En savoir plus »), encarts `::: en-bref` permis.

## Sources

- [Constitution, article 49](https://www.legifrance.gouv.fr/...)
```

| Champ de l'en-tête | Contenu | Obligatoire |
|---|---|---|
| `slug` | Identifiant stable de l'entrée (devient `d`) | Oui |
| `title` | Le terme affiché, précédé de `[EXEMPLE] ` pour l'instant | Oui |
| `summary` | La définition rapide de l'infobulle : une ou deux phrases, 200 caractères au plus | Oui |
| `variants` | Les formes repérées dans les textes, séparées par des virgules (singulier, pluriel, sigle, forme longue) ; `\,` écrit une virgule à l'intérieur d'une forme (`Conseil économique\, social et environnemental`). Au moins une ; une forme n'appartient qu'à une entrée (deux formes qui ne diffèrent que par les majuscules comptent comme la même) | Oui |
| `topics` | Thèmes (étiquettes `t`) | Non |
| `see_also` | Slugs d'autres entrées du glossaire | Non |
| `related` | Contenus liés : `parcours:<slug>`, `fiche:<slug>`, `decryptage:<slug>`, `qui-decide:<slug>`, `histoire:<slug>` | Non |
| `auto` | `non` : l'entrée n'est jamais repérée dans les textes (mot trop courant), seulement listée | Non |
| `origin`, `published_at`, `updated_at` | Comme les autres contenus | `origin` oui |

Le corps est l'explication détaillée ; il se termine par `## Sources` (sources primaires).

**Événement** : article NIP-23 (type `30023`), `ppf-type` = `glossaire`, `title` = le terme, `summary` = la définition rapide, et en plus des étiquettes communes :

| Étiquette | Contenu |
|---|---|
| `["ppf-variant", "<forme>"]` | Une par forme, sans l'échappement `\,` |
| `["ppf-auto", "non"]` | Seulement pour une entrée jamais repérée automatiquement |
| `["a", "30023:<clé>:<slug>", "", "voir-aussi"]` | Une par entrée de `see_also` (l'application la retrouve par son slug, quelle que soit la clé de l'équipe qui l'a signée) |
| `["a", "30023:<clé>:<slug>", "", "lie"]` | Une par contenu de `related` (l'application retrouve son type et son titre dans sa copie locale ; un contenu absent n'est pas affiché) |

Fichier intégré : `glossaire.json`, produit par `tools/content-signer`, qui refuse : définition absente ou de plus de 200 caractères, aucune forme, forme en double entre deux entrées, `## Sources` absent, `see_also` ou `related` vers un slug inconnu.

**Repérage** (`core/comprendre/Glossary.kt`, `GlossaryIndex`) : majuscules ignorées, sauf pour un sigle (seulement des capitales et des chiffres, au moins deux lettres : `UE`, `QPC`, `COP21`), comparé avec ses capitales ; apostrophes `'`, `’`, `‘`, `ʼ` équivalentes ; espaces et traits d'union insécables lus comme les ordinaires ; accents respectés ; limites de mot (ni lettre ni chiffre avant et après) ; la forme la plus longue gagne, sans chevauchement ; première occurrence seulement par contenu ; jamais dans les titres, les liens, la section des sources, les adresses écrites en clair (`http://…`, `https://…`, `www.…`, `ppf:…`), ni dans la page d'une entrée pour son propre terme. Un lecteur qui ne connaît pas ce format voit un article ordinaire.

### Publications courtes du fil

Une publication du fil est un événement de type `1` : `content` est le texte brut, les étiquettes `t` portent les thèmes. Pas de HTML, pas de Markdown. Un contenu qui commence par `[EXEMPLE]` est un contenu de démonstration : l'application affiche ce marqueur sous forme de badge. La publication la plus récente portant le thème `en-direct` alimente le bandeau « EN DIRECT » du fil.

## 4 ter. Messagerie : enveloppes NIP-59, messages NIP-17

Les conversations privées (deux personnes ou petit groupe) suivent les NIP-17, NIP-59 et NIP-44 de Nostr (décision D-027). Le serveur ne voit jamais ni l'auteur réel, ni les destinataires au-delà de l'étiquette de livraison, ni la date réelle, ni le contenu.

**Message (rumeur, kind 14)** : un événement NIP-01 **non signé**, avec son `id` mais sans `sig`. `content` est le texte brut du message (ni Markdown ni HTML, 16 Kio au plus). Étiquettes : une `["p", "<clé>"]` par destinataire (l'auteur n'y figure pas), `["e", "<id>"]` facultative pour une réponse, `["subject", "<sujet>"]` facultative. La conversation est l'ensemble des participants (auteur et destinataires) ; son identifiant local est leurs clés triées et jointes par des virgules. `created_at` est la vraie date du message. Une rumeur ne circule jamais seule.

**Sceau (kind 13)** : `content` = chiffrement NIP-44 (version 2) du JSON de la rumeur avec la clé de conversation de l'auteur et du destinataire ; signé par l'auteur ; aucune étiquette ; `created_at` tiré au hasard jusqu'à deux jours dans le passé. Le lecteur vérifie que la clé du sceau est celle de la rumeur, sinon n'importe qui pourrait écrire au nom de n'importe qui.

**Enveloppe (kind 1059)** : `content` = chiffrement NIP-44 du JSON du sceau avec une clé jetable, générée pour cette seule enveloppe puis détruite ; signée par la clé jetable ; une seule étiquette `["p", "<destinataire>"]` ; `created_at` aléatoire aussi. Il y a une enveloppe par participant, l'expéditeur compris (pour ses autres appareils). C'est le seul objet que le serveur reçoit et conserve.

**Chiffrement NIP-44 v2** : clé de conversation = HKDF-extract SHA-256 (sel `nip44-v2`) de la coordonnée x du point ECDH secp256k1 ; clés de message = HKDF-expand(clé de conversation, info = nonce de 32 octets, 76 octets) découpées en clé ChaCha20 (32), nonce ChaCha20 (12) et clé HMAC (32) ; texte rembourré à une taille qui ne révèle que l'ordre de grandeur ; charge utile = base64(0x02 ‖ nonce ‖ chiffré ‖ HMAC-SHA-256(nonce ‖ chiffré)). La plateforme accepte des textes de 1 à 65 535 octets. Le NIP-44 ne fournit ni confidentialité persistante ni déni : la compromission d'une clé expose les anciennes conversations ; c'est la limite connue acceptée par D-027 en attendant MLS.

**Relevé** : l'appareil demande ses enveloppes par `GET /api/v1/events?kind=1059&tag=p:<sa clé>&since=<dernier relevé moins deux jours>` (section 5), par pages, et ne garde que celles qu'il sait ouvrir. Les marques de lecture ne quittent jamais l'appareil.

**Réglage de la boîte** : chaque utilisateur choisit combien de temps le serveur garde les enveloppes qui lui sont adressées, par un événement NIP-78 signé de sa clé : type 30078, `["d","ppf:mailbox"]`, `["retention_days","<jours>"]` (1 à 9 chiffres). Le serveur borne la valeur entre `PPF_WRAP_RETENTION_DAYS` (90 jours, aussi la valeur par défaut) et `PPF_WRAP_RETENTION_MAX_DAYS` (365 jours) ; sans réglage lisible, la valeur par défaut s'applique. Événement adressable : une nouvelle version remplace la précédente. Il est public, comme tout événement du serveur.

## 4 quater. Revendications proposées par les citoyens, rapports des vérifications automatiques

Une revendication proposée par un citoyen est un contenu éditorial de type `30023` (section 4 bis) écrit par le formulaire guidé de l'application (`RevendicationDraft.toUnsignedEvent`) : `d` = premiers mots du titre repliés et quatre caractères hexadécimaux aléatoires (`medecin-garde-soir-3f9a`), `title` = la revendication en une ou deux phrases (280 caractères au plus), `summary` facultatif (300 au plus), `published_at` = `created_at`, `ppf-type` = `revendication`, `ppf-origin` = `human`, `ppf-status` = `nouvelle` (seule l'équipe fait avancer une revendication), `ppf-territory` (« France » par défaut), de un à trois `t` pris parmi les identifiants de thème ci-dessous. Le `content` enchaîne, dans cet ordre et seulement s'ils sont remplis, les intertitres `## Pourquoi`, `## Ce que la revendication demande` et `## Ce qui existe déjà` (4000 caractères au plus chacun).

**Thèmes** (identifiants stables, `RevendicationThemes`) : `societe`, `sante`, `education`, `travail`, `pouvoir-d-achat`, `logement`, `transports`, `environnement`, `services-publics`, `democratie`, `justice`, `fiscalite`, `agriculture`, `numerique`, `culture`. Des alias relient les anciens sujets à un thème (`ecole` et `cantine` à `education`, `medical` et `hopital` à `sante`, `transparence` et `institutions` à `democratie`...). Liste à valider par la propriétaire.

**Rapport des vérifications** (`ProposalReport`, JSON) : `{"issues":[…],"checks":[…],"checked_at":<secondes>}`. Un constat (`ProposalIssue`) : `kind` parmi `duplicate`, `similar`, `already_advanced`, `existing_law`, `pending_bill`, `contradiction`, `several_ideas`, `too_short`, `too_long`, `all_caps`, `missing_theme`, `too_many_themes`, `missing_territory`, `personal_data`, `targets_person`, `charter`, `out_of_scope`, `unclear` ; `severity` parmi `blocking` (règles du formulaire seulement), `warning`, `info` ; `source` parmi `rules`, `similarity`, `legal`, `ai` ; `field` (partie du formulaire en cause) ; `related` (revendications existantes : `address`, `title`, `score` de 0 à 1, `status`, `territory`) ; `references` (textes juridiques : `title`, `nature`, `status`, `identifier`, `url` limitée à Légifrance, Assemblée nationale, Sénat et EUR-Lex, `excerpt`, `verified` vrai seulement pour un texte venu du corpus officiel interrogé par le serveur) ; `detail` (explication du modèle d'IA, 400 caractères au plus, jamais remplie par les règles) ; `alert` (`red` ou `orange`, pour la charte, une personne visée ou des données personnelles relevées par l'IA). Une vérification (`CheckStatus`) : `kind` parmi `rules`, `similarity`, `legal`, `ai` ; `state` parmi `done`, `after_sending` (sur l'appareil : elle tournera sur le serveur), `unavailable` (pas encore en service), `failed` ; `compared` (nombre de revendications comparées) ; `model` (nom du modèle d'IA qui a répondu).

**Statut donné par l'équipe** (décision du chef d'équipe sur la relecture R5, Q3 ; `core/revendications/StatusLabels.kt`) : une étiquette NIP-32, type `1985`, signée par une clé éditoriale, à part de la revendication, qui garde ainsi la signature de son auteur : `[["L","ppf-status"],["l","<statut>","ppf-status"],["a","30023:<auteur>:<d>"]]`, contenu vide, une seule revendication par étiquette. Pour une revendication, l'étiquette la plus récente d'une clé éditoriale l'emporte ; sans étiquette, le statut écrit dans la revendication ne compte que si elle vient de l'équipe (celle d'un citoyen est toujours « nouvelle »). Produite par la file du back-office (Directeur technique) ; lue par le serveur (urnes des revendications) et, à venir, par l'application.

**Vues du mur, sur l'appareil seulement** : table locale `revendication_view(id, position, name, query)` ; une vue intégrée n'a ni nom ni requête (`tout`, `suivis`, `mes-revendications`, `nationales`, `theme:<id>`), une vue personnalisée (`custom:` et 16 caractères hexadécimaux) a un nom et une requête JSON `{"themes":[…],"territories":[…],"statuses":[…],"authors":"anyone"|"followed"|"mine","text":"…","sort":"newest"|"popular"|"updated"}` (valeurs par défaut omises, champs inconnus ignorés). Rien de tout cela n'est jamais envoyé au serveur.

## 4 quinquies. Espace « Voir » : briques sourcées (D-034)

> Ajouts du 7 novembre 2026 (D-054, D-056) : brique `parti` et liens de rôle `parti` et `responsable` (détail prêt à reprendre dans `docs/integration/voir-partis.md`, section « Format ») ; demandes à l'équipe de rédaction `ppf-voir-request` version 1, envoyées en message privé NIP-17 (détail dans `docs/integration/voir-demandes.md`, section 2) ; adresses des pages du site dans `docs/integration/voir-web.md`.

Chaque brique est un contenu éditorial NIP-23 (type `30023`) : étiquettes communes de la section 4 bis (`d`, `title`, `summary`, `published_at`, `t`, `ppf-origin`), corps en Markdown lisible partout, `ppf-type` pour dire ce qu'elle est, puis des étiquettes structurées. Les étiquettes à plusieurs champs sont positionnelles ; un champ vide veut dire « inconnu ». Les dates sont au format `AAAA-MM-JJ`. Seules les briques signées par une clé de l'équipe éditoriale sont affichées ; une brique mal formée est ignorée.

Étiquettes communes à plusieurs briques :

| Étiquette | Champs |
|---|---|
| `ppf-source` | type de source, nom, adresse web, date |
| `ppf-archive` | empreinte SHA-256 de l'original, preuve d'horodatage (`opentimestamps`, `rfc3161`), adresse de la copie archivée, date |
| `ppf-correction` | date, motif (journal public des corrections) ; une troisième position facultative donne la nature, `correction` ou `mise-a-jour` (D-095) |
| `ppf-next` | libellé, cible : adresse d'un contenu `30023:<clé>:<identifiant>` ou `space:<espace>` (« Et maintenant ? ») |
| `a` | `30023:<clé>:<identifiant>`, champ vide, rôle : `personne`, `texte`, `indicateur` ou `cible` (contenu auquel répond un droit de réponse) |
| `ppf-axis` | `mouvement`, `pouvoir` ou `libertes` |

Types de source : `autorites`, `organisateurs`, `comptage-independant`, `medias`, `signalements`, `texte-officiel`, `justice`, `parlement`, `rapport`, `declaration`, `enquete-presse`. Niveaux de fiabilité : `elevee`, `moyenne`, `faible`.

| `ppf-type` | Étiquettes propres |
|---|---|
| `indicateur` | `ppf-unit` (obligatoire), `ppf-rank` (ordre parmi les chiffres clés), `ppf-declarative` (`true` pour un indicateur déclaratif), `ppf-breakdown` (libellé de la part, par exemple « dont mineurs »), `ppf-accepted-source` (une par type retenu), `ppf-measure` : identifiant, date, valeur, type de source, nom de la source, adresse, fiabilité, occasion (« Journée du 18 septembre »), lieu, part. Le corps décrit la méthode. |
| `fait` | `ppf-fact` (obligatoire) : `mobilisation`, `declaration-officielle`, `decision-officielle`, `reponse-gouvernement` (chronologie), `vote`, `promesse`, `discours-vote`, `affaire`, `declaration-contredite`, `argent-public`, `interets`, `influence`, `liberte` ; `ppf-date` (obligatoire), `ppf-place`, `ppf-fact-status` (obligatoire) : `etabli`, `allegue`, `enquete` ; `ppf-procedure` (obligatoire pour une affaire) : `enquete`, `mise-en-examen`, `proces`, `condamnation-premiere-instance`, `appel`, `condamnation-definitive`, `relaxe`, `non-lieu`, `classement-sans-suite` ; `ppf-sentence` et `ppf-sentence-served` (peine prononcée, peine exécutée) ; `ppf-promise` : `tenue`, `en-cours`, `abandonnee`, `contraire` ; `ppf-vote` : `pour`, `contre`, `abstention`, `non-votant`, `absent` ; `ppf-quote` (propos exacts) ; `ppf-liberty` : `interdiction-manifester`, `dissolution`, `loi-restrictive`, `surveillance`, `autre` ; `ppf-recourse` : `aucun`, `en-cours`, `suspendu`, `annule`, `rejete`. Tout fait qui porte `ppf-liberty` figure dans l'observatoire des libertés, quel que soit son type. |
| `personne` | `ppf-role` (une par fonction) : `depute`, `senateur`, `eurodepute`, `ministre`, `president`, `maire`, `elu-local`, `autre` ; `ppf-group` ; `ppf-territory` ; `ppf-mandate` : intitulé, territoire, début, fin (vide si en cours). |
| `texte` | `ppf-text-kind` (`projet` ou `proposition`), `ppf-stage` (obligatoire) : `depot`, `commission`, `assemblee`, `senat`, `cmp`, `lecture-definitive`, `adopte`, `conseil-constitutionnel`, `promulgue`, `rejete`, `retire` ; `ppf-stage-history` : étape, date ; `ppf-next-vote` : date, libellé ; `ppf-493` : date (une par recours à l'article 49.3) ; `ppf-impact` : catégorie de population, `gagne` / `perd` / `mitige`, effet, nom de la source, adresse. |
| `mouvement` | `ppf-country` (obligatoire), `ppf-period` : début, fin ; `ppf-claim` (une par revendication), `ppf-result` (une par résultat obtenu). |
| `dossier` | `ppf-axis` (un dossier sans axe n'est pas affiché dans « Voir »). |
| `reponse` | `ppf-respondent` (nom de la personne qui répond, obligatoire) et un lien `a` de rôle `cible`. Le corps est la réponse. |
| (API) | « Tableau de bord fédérateur » (PP-07, D-107) : `GET /api/v1/tableau-de-bord` renvoie `{"format": 1, "updatedOn": "AAAA-MM-JJ", "metrics": [{"code": "<code>", "measured": true, "months": [{"month": "AAAA-MM", "added": 3}]}]}`, chaque code de la liste fixe (`adherents`, `comptes-actifs`, `revendications`, `votes`, `appels`, `organisations`, `collectifs`, `signatures`, `engagements`, `argent-collecte`, `argent-redistribue`, montants en centimes) dans cet ordre ; `measured: false` veut dire « non mesuré » (jamais zéro). Modèle : `core/voir/Dashboard.kt`. |
| `communique` | « Espace presse » (PP-04, D-106) : `ppf-date` (obligatoire) ; `ppf-archive`, `ppf-source`, `ppf-correction` comme ci-dessus. Le corps est le communiqué. Jamais parmi les briques des axes. |
| `victoire` | « Nos victoires » (PP-03, D-105) : `ppf-victory` (obligatoire) : `engagement-tenu`, `revendication-satisfaite`, `loi-modifiee`, `autre` ; `ppf-date` (obligatoire) ; liens `a` de rôle `lie` vers les briques de « Voir » ; au moins une `ppf-source` ; `ppf-archive`, `ppf-correction`, `ppf-next` comme ci-dessus. Jamais parmi les briques des axes. |
| `transparence` | « Transparence de PPF » (PP-01, D-104) : `ppf-rubric` (obligatoire) : `instance`, `decision`, `comptes`, `rapport` ; `ppf-instance` : `assemblee-generale`, `conseil-administration`, `bureau`, `equipe-editoriale`, `equipe-moderation`, `autre` (obligatoire pour une instance) ; `ppf-seat` : fonction, nom (obligatoire pour le `bureau` et le `conseil-administration`, décision de la propriétaire du 9 novembre 2026 ; ailleurs seulement à la demande de la personne), depuis, mode de désignation, rien d'autre sur la personne ; `ppf-date` (obligatoire pour une décision) ; `ppf-tally` : pour, contre, abstention ; `ppf-year` (obligatoire pour des comptes) ; `ppf-account-line` : `produit` ou `charge`, catégorie, montant en euros ; `ppf-approved` : date d'approbation ; `ppf-period` : début, fin (début obligatoire pour un rapport) ; `ppf-figure` : code de la liste fixe de `docs/integration/transparence-ppf.md`, section 2, valeur ; `ppf-archive`, `ppf-source`, `ppf-correction` comme ci-dessus. Jamais parmi les briques des axes. |

## 4 sexies. Espace « Agir » : mobilisations, appels, organisations (D-039 à D-044)

Le vocabulaire commun est dans `shared/core/.../core/agir/AgirFormats.kt` ; le contrat complet et son historique dans `docs/integration/agir-contrat.md` (version 1) et `docs/integration/agir-transparence.md` (version 2 : réponses publiques des organisations, type 31925). Qui publie quoi, et ce que fait le serveur, est décrit en section 5. Textes en texte brut : aucun caractère de contrôle, saut de ligne permis dans `content` seulement.

### Mobilisation de l'agenda (type 31923, NIP-52)

Événement de calendrier daté, adressable par `31923:<clé>:<d>`. Une correction, un report ou une annulation est une nouvelle version à la même adresse. `content` : la description, en texte brut, 8000 caractères au plus.

| Étiquette | Obligatoire | Contenu |
|---|---|---|
| `d` | Oui | Identifiant stable, 1 à 64 caractères `a-z0-9._~-` ; l'application prend le début du titre replié et 8 caractères hexadécimaux aléatoires (`marche-pour-l-hopital-3fa94c1e`) |
| `title` | Oui | 1 à 140 caractères |
| `start` | Oui | Début, secondes depuis 1970 |
| `end` | Non | Fin, strictement après `start` |
| `start_tzid` | Non | Fuseau IANA de forme `Zone/Ville` ; l'application écrit `Europe/Paris` |
| `location` | Oui | Lieu en clair (adresse, place, ville) |
| `g` | Non | Géohash de 9 caractères au plus, seulement si l'auteur a placé le point lui-même ; jamais de géolocalisation par un service tiers |
| `ppf-event-type` | Oui | `manifestation`, `blocage`, `rassemblement`, `greve`, `assemblee-generale`, `reunion` ou `autre` |
| `ppf-event-status` | Non | `prevu` (par défaut, non écrit), `annule` ou `reporte` |
| `ppf-territory` | Oui | Commune, département ou `France`, 100 caractères au plus |
| `ppf-charter` | Oui | `1.0` |
| `ppf-declaration` | Non | Pour une manifestation : `faite`, `en-cours` ou `non-faite` ; les trois sont proposées dans le formulaire et affichées (« Déclarée en préfecture », « Déclaration en préfecture en cours », « Non déclarée en préfecture »), avec une phrase qui prévient l'auteur que la mention est publique (D-044) |
| `p` | Non | `["p", "<clé hex>", "", "organizer"]` pour chaque organisation organisatrice nommée (AG-21) ; elle n'est montrée co-organisatrice que si elle l'a confirmé par sa propre réponse (type 31925, `ppf-role` = `organisateur`), sinon « annoncée, non confirmée » |
| `a` | Non | Adresse de l'appel dont l'événement est issu (AP-07) |
| `r` | Non | Lien `http` ou `https`, sans espace |
| `summary` | Non | Résumé court |
| `ppf-collective` | Non | Identifiant du salon du collectif au nom duquel l'événement est publié (M24, section 4 quaterdecies) ; accepté seulement de son fondateur, de ses administrateurs et de ses modérateurs |

**Codes d'erreur**, communs à l'application et au serveur : `missing_field` (message `d`), `missing_title`, `missing_start`, `bad_end`, `missing_location`, `bad_event_type`, `missing_territory`, `missing_charter`, `missing_field` avec le nom de l'étiquette pour une valeur facultative illisible, `too_long` avec le nom de l'étiquette. L'application est plus stricte que le serveur sur certaines longueurs (lieu 200 caractères, résumé 280) ; le serveur borne toute étiquette sans limite propre à 1000 caractères.

**Annulation par l'auteur** : nouvelle version à la même adresse, `created_at` plus récent, où seule `ppf-event-status` passe à `annule` (remplacée à sa place, ou insérée juste après `ppf-event-type`) ; texte et autres étiquettes identiques, dans le même ordre. Le serveur la publie sans relecture (section 5).

**Export iCalendar** (RFC 5545), construit sur l'appareil (`ICalendar`) ou servi par `GET /api/v1/agenda.ics` : un `VEVENT` par mobilisation, `UID` = adresse stable `31923:<clé>:<d>` (l'agenda remplace l'événement importé au lieu de le doubler), `DTSTAMP` = date de la version, `DTSTART` et `DTEND` en UTC (`Z`, pas de `DTEND` sans fin), `SUMMARY`, `LOCATION`, `DESCRIPTION`, `URL` (premier lien `http(s)`), `STATUS` ; textes échappés (`\`, `;`, `,`, retours à la ligne en `\n`, autres caractères de contrôle retirés), lignes repliées à 75 octets UTF-8 sans couper un caractère, fins de ligne CRLF. Deux écarts entre les deux mises en œuvre, à unifier : l'appareil écrit `METHOD:PUBLISH`, `STATUS` `CONFIRMED`, `TENTATIVE` (reporté) ou `CANCELLED` et une `DESCRIPTION` faite du résumé puis du texte ; le serveur n'écrit pas `METHOD`, ajoute `X-WR-CALNAME`, n'écrit que `STATUS:CANCELLED` et prend le texte, ou le résumé à défaut.

**Sur l'appareil seulement** : tables locales `agenda_response(address, response, ends_at, responded_at)` (`response` = `going`, « J'y serai », ou `interested`, « Ça m'intéresse » ; effacée 24 heures après la fin de l'événement) et `agenda_proposal(event_id, state, reason, updated_at)` (`state` = `review`, `published` ou `rejected`, avec la raison de l'équipe). Jamais envoyées.

### Réponse publique à une mobilisation (type 31925, NIP-52, version 2 du contrat)

Réponse NIP-52 à un événement de calendrier (« Calendar Event RSVP »), adressable par `31925:<clé>:<d>`, signée par la clé qui répond. Elle permet à une **organisation vérifiée** ou à une **clé de l'équipe éditoriale** (PPF) d'afficher qu'elle participe à une mobilisation, ou de confirmer qu'elle la co-organise (décision de la propriétaire du 7 novembre 2026, D-044 : « la transparence passe avant tout »). Personne ne peut répondre au nom d'une autre clé.

| Étiquette | Obligatoire | Contenu |
|---|---|---|
| `d` | Oui | Identifiant stable, 1 à 200 caractères parmi lettres, chiffres et `._~:-` ; l'application écrit l'adresse de la mobilisation (`31923:<clé>:<d>`), pour qu'une nouvelle réponse de la même clé remplace la précédente ; un autre client peut écrire un UUID (NIP-52) |
| `a` | Oui | Adresse de la mobilisation, `31923:<clé>:<d>` (une seule ; une adresse de relais peut suivre, comme dans NIP-52) |
| `status` | Oui | `accepted`, `declined` ou `tentative` (NIP-52) |
| `ppf-role` | Non | Extension PPF : `participant` (par défaut) ou `organisateur` ; `organisateur` ne compte que pour une clé que la mobilisation nomme en `p` ; ailleurs, la réponse compte comme une participation |
| `p` | Non | Clé de l'auteur de la mobilisation (celle de `a`, NIP-52) |
| `e` | Non | Identifiant de la version de la mobilisation à laquelle on répond (NIP-52) ; l'application ne l'écrit pas |
| `fb` | Non | `free` ou `busy` (NIP-52) ; l'application ne l'écrit pas |

`content` : vide, ou une phrase courte (280 caractères au plus, sans coordonnée personnelle) ; **l'application ne l'affiche jamais**, d'où la publication directe, sans relecture. Retirer sa participation publie une version plus récente à la même adresse, `declined`.

**Lecture sur l'appareil** (`Participation`, `Participations`, `Hosting`) : pour chaque clé et chaque mobilisation, seule la réponse la plus récente compte, quel que soit son `d` (la plus récente gagne, à date égale l'identifiant le plus petit) ; un statut inconnu ou une adresse `a` illisible écarte la réponse ; un rôle inconnu se lit `participant`. **Seules les réponses des organisations vérifiées et des clés éditoriales sont montrées** ; celle de toute autre clé (un citoyen sur un autre client) est ignorée : la visibilité de la participation des citoyens attend une décision de la propriétaire, et leur nombre viendra de la méthode de comptage anonyme. Affichage : « Organisé par » = l'auteur, puis les organisations nommées qui ont confirmé (`accepted` et `organisateur`, badge « Vérifiée »), puis celles qui n'ont pas confirmé, « annoncée, non confirmée » ; « Organisations participantes (N) » = les clés qui comptent et dont la réponse est `accepted`, organisateurs compris ; les réponses `declined` et `tentative` ne sont jamais montrées.

**Synchronisation** : `GET /api/v1/events?kind=31925`, tout le type en bloc avec son propre curseur (`pull:31925`, parti de 0 la première fois), jamais une requête par mobilisation : le serveur ne sait pas quels événements l'appareil regarde ; copie dans la table `event`, versions remplacées par la règle habituelle.

**Codes d'erreur du serveur** : `missing_field` avec le nom de l'étiquette (`d`, `a`, `status`, `ppf-role`, `p`, `e`, `fb`), `too_long` (`content` au-delà de 280 caractères, toute autre étiquette au-delà de 1000), `personal_data` (`content`), `malformed_event` (caractère de contrôle). Écarts avec NIP-52 : le `d` de l'application n'est pas un identifiant aléatoire mais l'adresse de la mobilisation (une seule réponse par clé et par mobilisation) ; `ppf-role` n'existe pas dans NIP-52 (les autres clients l'ignorent).

### Appel (type 30023, `ppf-type` = `appel`)

Contenu adressable `30023:<clé>:<d>`, comme les revendications. `content` : le texte de l'appel en texte brut (pas de Markdown, donc aucun lien cliquable caché), 8000 caractères au plus ; pour un appel à témoins, la description factuelle, sans accuser nommément personne.

- **Étiquettes communes** : `d` (l'application prend les premiers mots du titre repliés et quatre caractères hexadécimaux, 64 caractères `a-z0-9-` au plus ; le serveur accepte jusqu'à 128), `title`, `ppf-type` = `appel`, `ppf-call-type`, `ppf-territory`, `ppf-charter` = `1.0`, `published_at`, `ppf-origin` = `human`.
- **Facultatives** : `summary`, `ppf-goal` (entier positif), `ppf-deadline` (secondes), `start`, `end`, `start_tzid` (`Europe/Paris`), `location`, `g`, `r` (liens), `ppf-call-status` (`ouvert`, écrit à la création, ou `clos` ; absente, elle se lit `ouvert`), `ppf-report` (bilan à la clôture, 2000 caractères au plus), `ppf-collective` (salon du collectif au nom duquel l'appel est lancé, M24, section 4 quaterdecies ; fondateur, administrateurs et modérateurs seulement).
- **Valeurs libres** des champs propres aux types : texte (l'application limite à 300 caractères, 1000 pour `ppf-action`, `ppf-request`, `ppf-use`, `ppf-mission`, `ppf-alternatives` et `ppf-accessibility`, comme le serveur, qui borne toute étiquette sans limite propre à 1000 caractères, `AgirFormats.MAX_TAG_VALUE`) ; aucune coordonnée personnelle (adresse électronique, téléphone, IBAN, numéro de sécurité sociale) dans le texte ni dans les champs libres, vérifié par l'application puis par le serveur (`400 personal_data`) ; `ppf-people` et `ppf-goal` sont des entiers positifs ; `ppf-remote` vaut `oui` pour une mission à distance ; le parcours d'une manifestation va dans le texte.
- **Clôture par l'auteur** : nouvelle version à la même adresse où seuls `ppf-call-status` (`clos`) et `ppf-report` changent (pour un appel à témoins, seul le statut peut changer sans relecture).

Étiquettes obligatoires selon le type (AP-10, `AgirFormats.CALL_REQUIRED_TAGS` ; « `a|b` » : l'une ou l'autre). Le serveur répond `400 missing_field` avec le nom de la première qui manque.

| `ppf-call-type` | Étiquettes obligatoires en plus des communes | Réponse proposée dans l'application |
|---|---|---|
| `se-reunir`, `debattre`, `s-organiser` | `ppf-object`, `start`, `location\|r`, `ppf-organizer`, `ppf-accessibility` | J'y serai |
| `manifester` | `start`, `location`, `ppf-organizer`, `ppf-declaration` | J'y serai |
| `greve` (D-199) | `ppf-sector` (secteur ou entreprise), `start`, `ppf-organizer` | Je soutiens |
| `bloquer` (D-199) | `start`, `location`, `ppf-organizer` ; toujours relu, encadré juridique dans le formulaire et sur l'appel | J'y serai |
| `soutenir` | `ppf-cause`, `ppf-action`, `ppf-deadline` | Je soutiens |
| `petition` | `r`, `ppf-platform` (`assemblee-nationale`, `senat`, `initiative-citoyenne-europeenne` ou `autre`), `ppf-goal`, `ppf-deadline` | J'ai signé |
| `interpeller` | `ppf-targets`, `ppf-request`, `ppf-deadline` | Je soutiens |
| `boycotter` | `ppf-company`, `ppf-source`, `ppf-alternatives`, `ppf-boycott-duration` | Je soutiens |
| `collecte` | `ppf-beneficiary`, `ppf-goal`, `ppf-use`, `r`, `ppf-deadline` ; organisations vérifiées et équipe éditoriale seulement | J'aide |
| `benevoles` | `ppf-mission`, `ppf-skills`, `ppf-people`, `location\|ppf-remote`, `ppf-period` | J'aide |
| `information` | `ppf-source` | Je soutiens |
| `temoins` | `start`, `end`, `location`, `ppf-evidence`, `ppf-recipient` ; toujours relu | Je témoigne (désactivé tant que le canal sécurisé n'existe pas) |
| `autre` | aucune | Je soutiens |

**Sur l'appareil seulement** : table locale `call_response(address)`, l'adresse de chaque appel auquel l'utilisateur a répondu, sans date. Jamais envoyée. Une réponse est effacée 7 jours (`CallResponseStore.KEPT_AFTER_END`) après la fin de l'appel, au chargement suivant des appels : la fin est la clôture (date de la version close) ou l'échéance (`ppf-deadline`), la première des deux, et à défaut d'échéance la fin (`end`) ou le début (`start`) de ce qu'il annonce ; pour un appel à témoins, dont les dates sont celles des faits passés, seules l'échéance et la clôture comptent. Un appel ouvert sans aucune date garde la réponse jusqu'à son retrait.

### Fiche de l'annuaire des organisations (type 30023, `ppf-type` = `organisation`)

Publiée seulement par une clé de l'équipe éditoriale. `content` : la présentation, en Markdown simple, comme les fiches.

| Étiquette | Obligatoire | Contenu |
|---|---|---|
| `d` | Oui | Identifiant stable, 1 à 64 caractères `a-z0-9._~-` |
| `title` | Oui | Nom de l'organisation, 1 à 140 caractères |
| `summary` | Oui | Résumé |
| `published_at` | Oui | Secondes, en texte |
| `ppf-type` | Oui | `organisation` |
| `ppf-org-type` | Oui | `association`, `syndicat`, `collectif`, `legal-team`, `street-medics`, `avocats-benevoles` ou `autre` (une valeur inconnue se lit `autre`) |
| `ppf-territory` | Oui | « Commune (dd) », « Département (dd) » ou `France` ; le numéro de département sert à « près de chez moi » |
| `ppf-verified` | Oui | Date de la vérification, `AAAA-MM-JJ` |
| `ppf-origin` | Non | `human` ou `ai-assisted`, affichée sur la fiche |
| `p` | Non | Clé de l'organisation si elle a un compte : c'est elle qui devient « organisation vérifiée » |
| `ppf-org-status` | Non | `verifiee` (valeur par défaut, l'étiquette est alors omise) ou `revoquee` : la vérification est retirée (contrat d'Agir, version 2). Le serveur refuse toute autre valeur (`missing_field`, message `ppf-org-status`) ; l'appareil lit une valeur inconnue comme `revoquee`, pour qu'une version future n'étende jamais la confiance |
| `r` | Non | Site web `http(s)` à nom d'hôte ASCII, sans « utilisateur@ » ; plusieurs possibles, cinq lus au plus |
| `ppf-contact-phone`, `ppf-contact-email`, `ppf-contact-address` | Non | Coordonnées publiques de l'organisation, jamais celles d'une personne |
| `g` | Non | Géohash |

**Organisation vérifiée** : une clé nommée en `p` d'une fiche signée par une clé éditoriale de confiance (`PPF_EDITOR_KEYS` sur le serveur, `EditorialTrust` sur l'appareil). La fiche la plus récente décrit la clé (à date égale, le plus petit identifiant) ; une nouvelle version sans `p` retire la vérification, de même qu'une version `ppf-org-status` = `revoquee` qui garde sa clé `p` : celle-ci n'est plus vérifiée, ni sur l'appareil (`VerifiedOrganisations.revocationFor` rend la fiche révoquée) ni sur le serveur (le cache est oublié dès le stockage de la fiche). Transparence : la fiche révoquée n'est jamais effacée en silence ; elle perd son badge « Vérifiée », sort de la liste par défaut de l'annuaire (filtre « Inclure les vérifications retirées ») et sa page, ouverte par un lien, affiche « Vérification retirée par PPF le … » (date de la version révoquée, heure de Paris). Republier la fiche avec `verifiee` ou sans l'étiquette rétablit la vérification. Les écrans des fiches pratiques n'affichent jamais ces fiches.

## 4 septies. Espace « Décider » : pétitions, Constitution Citoyenne et Démocratique, réponses (D-059, D-060)

Même principe que « Voir » : des événements NIP-23 (type 30023) signés par l'équipe éditoriale, avec `ppf-type`, un corps Markdown et des étiquettes structurées (champs positionnels, champ vide = inconnu). Les étiquettes communes `ppf-source`, `ppf-archive`, `ppf-correction`, `ppf-next` et les liens `a` gardent leur sens. Contenus intégrés : `decider.json`. Signés par la plateforme, ces contenus relèvent de l'usage `decider.pacte` (section 4 decies), qui accepte exactement un `ppf-type` parmi `pacte`, `engagement`, `petition` et `proposition-finale` (texte final d'une délibération, format à décrire par « Décider ») ; ces quatre types ne sont jamais ceux d'un contenu éditorial.

### Pétition (`ppf-type` = `petition`)

| Étiquette | Contenu |
|---|---|
| `ppf-platform` | `assemblee`, `senat`, `cese`, `rip` ou `ice` (obligatoire) |
| `ppf-official-url` | Page de la pétition, en `https`, sur un site de la plateforme : `petitions.assemblee-nationale.fr`, `petitions.senat.fr`, `petitions.lecese.fr`, `www.referendum.interieur.gouv.fr`, `citizens-initiative.europa.eu` (obligatoire ; sinon la brique est ignorée) |
| `ppf-petition-status` | `ouverte` ou `close` (obligatoire) |
| `ppf-reference` | Numéro donné par la plateforme |
| `ppf-opened`, `ppf-closes` | Dates d'ouverture et dernier jour de signature (AAAA-MM-JJ) |
| `ppf-count` | Relevé du compteur : `nombre`, `date`, `source` ; répétée pour l'historique, le plus récent compte |
| `ppf-departments` | Départements d'origine des signataires, si la plateforme les publie : `nombre`, `date` |
| `ppf-required` | Soutiens nécessaires pour cette procédure (référendum d'initiative partagée) |
| `ppf-milestone` | Étape franchie : `date`, `libellé` |
| `a` rôle `texte` | Le texte de loi de « Voir » concerné |

### Constitution Citoyenne et Démocratique (`ppf-type` = `pacte`)

| Étiquette | Contenu |
|---|---|
| `ppf-election` | `identifiant`, `libellé`, `premier tour` (facultatif) |
| `ppf-pacte-status` | `proposee` (liste de départ, à voter), `envoye`, `clos` |
| `ppf-measure` | `identifiant`, `titre`, `engagement précis`, `texte à modifier` ; 1 à 10, dans l'ordre, identifiants distincts |
| `ppf-sent`, `ppf-deadline` | Jour d'envoi et date limite, les mêmes pour tous (obligatoires dès l'envoi) |
| `a` rôle `candidat` | Chaque candidat, vers sa fiche de « Voir » |

Empreinte du texte envoyé : SHA-256 (hexadécimal) du texte `ppf-pacte-v1\n`, puis `identifiant␟libellé\n` de l'élection, puis pour chaque mesure `identifiant␟titre␟engagement␟texte à modifier\n` (␟ = U+001F, espaces de début et de fin retirés).

### Réponse d'un candidat (`ppf-type` = `engagement`)

| Étiquette | Contenu |
|---|---|
| `a` rôle `pacte` | La Constitution Citoyenne et Démocratique (un seul) |
| `a` rôle `candidat` | Le candidat (un seul) |
| `ppf-pacte-text` | Empreinte du texte répondu ; la réponse ne compte que si elle est égale à celle de la Constitution Citoyenne et Démocratique |
| `ppf-received` | Jour de réception (obligatoire) |
| `ppf-answer` | `identifiant de mesure`, `signe` ou `refuse`, `commentaire` (facultatif) ; une seule par mesure |
| `ppf-archive` | Document reçu : `empreinte SHA-256`, `preuve d'horodatage`, `adresse de l'archive`, `date` |

Suivi après l'élection : un fait de « Voir » porte `a` rôle `pacte` et `ppf-pacte-measure` = identifiant de la mesure.

### Comparateur d'une élection (`ppf-type` = `comparateur`, DE-16, conception : `docs/integration/comparateur-2027.md`)

| Étiquette | Contenu |
|---|---|
| `ppf-election` | `identifiant`, `libellé`, `premier tour (AAAA-MM-JJ, facultatif)` (comme la Constitution Citoyenne et Démocratique) |
| `ppf-theme` | Un thème, dans l'ordre de la grille (répétée, 1 à 20, distincts) ; identifiants des thèmes des revendications |
| `a` rôle `candidat` | Chaque candidat : sa fiche de « Voir » |
| `ppf-round` | Un tour (répétée, numéros distincts) : `numéro`, `jour du vote en métropole`, `premier jour de vote (outre-mer, facultatif, au plus 2 jours avant)`, `fermeture des derniers bureaux (HH:MM, heure de Paris, facultatif : 20:00)`. Fixe le gel (`ElectionRound`) ; un tour illisible fait refuser toute la fiche, jamais ignorer |
| `ppf-addition-delay` | Le délai d'ajout, le même pour tous : nombre de jours (1 à 30) entre la demande d'un candidat et son ajout |
| `ppf-request` | La demande d'un candidat déclaré (répétée, une par candidat) : `candidat (identifiant de sa fiche)`, `demandé le`, `ajouté le` (pas avant la demande) |
| `ppf-official-list` | La liste officielle des candidats, quand elle est publiée : `page (https)`, `date` ; le comparateur la suit dès lors |
| `ppf-theme-words` | Les mots d'un thème pour les votes passés (D-117, option A) : `thème`, puis les mots (1 à 60) ; un scrutin entre dans le thème si son titre officiel contient l'un d'eux (sans accents ni majuscules, mot entier ou début de mot, expression permise) ; plusieurs thèmes possibles ; les scrutins hors de tout thème restent listés à part |
| `ppf-words-version` | L'historique public des mots (répétée) : `version`, `date`, `motif` (obligatoire) ; la dernière est en vigueur et affichée sous chaque liste ; la première doit dater d'avant la liste officielle |
| `ppf-photo` | La photo officielle d'un candidat (Q3, une au plus par candidat) : `candidat`, `sha256` du fichier (minuscules), `licence`, `auteur`, `page de la source (https)` ; fichier servi par PPF seulement à `GET /api/v1/decider/photos/{sha256}` (dossier `PPF_DECIDER_PHOTOS_DIR`, 512 Ko au plus), seulement si ses octets correspondent à l'empreinte ; affichées seulement si **chaque** candidat a la sienne, sinon aucune |
| `ppf-party` | Le parti d'un candidat dans les paquets historiques de « Voir » (répétée) : `candidat`, `identifiant du parti` (`an:PO…`, `senat-grp:…`, `pe-org:…`), `du`, `au (facultatif)` ; sourcé par les `ppf-source` de la fiche |

Règle d'entrée (décision de la propriétaire, Q1 option B ; `ComparatorSheet.ruleProblems`, appliquée par l'outil de signature, qui refuse une fiche qui la viole) : avant la liste officielle, chaque candidat a sa demande et un délai d'ajout est publié ; chaque demande est honorée dans ce délai ; une demande nomme un candidat de la fiche ; au moins un tour est donné. **Gel** (Q4 option A) : de 0 h, heure de Paris, la veille du premier jour de vote d'un tour jusqu'à la fermeture des derniers bureaux, le serveur refuse (409 `comparator_frozen`) toute publication, mise à jour ou suppression (kind 5) d'un comparateur ou d'une position de cette élection, d'après les tours des comparateurs **déjà enregistrés** (une nouvelle version qui déplacerait les dates ne lève pas un gel en cours) ; un premier comparateur dont ses propres tours disent l'élection gelée est refusé aussi. L'application reste lisible et affiche le gel.

### Élection du calendrier électoral (`ppf-type` = `election`, DE-28, conception : `docs/integration/calendrier-electoral.md`)

| Étiquette | Contenu |
|---|---|
| `ppf-election` | `identifiant`, `libellé` (le même que la Constitution Citoyenne et Démocratique et le comparateur de cette élection) |
| `ppf-election-status` | `annoncee` (dates annoncées, décret attendu) ou `convoquee` (décret publié) |
| `ppf-decree` | Le décret de convocation : `numéro`, `jour du Journal officiel`, `page sur Légifrance (https)` ; obligatoire pour `convoquee`, interdit pour `annoncee` |
| `ppf-round` | Les tours, au format du comparateur (au moins un) |
| `ppf-deadline` | Une échéance (une par type) : `type` (`inscription-mairie`, `inscription-en-ligne`, `procuration-conseillee`, `candidatures`), `date`, `source (https)` ; écrite d'après la source officielle, jamais calculée par PPF |
| `ppf-territory-code` | Le territoire d'un scrutin local (référentiel des territoires) ; absent pour un scrutin national |

Contrôles de l'outil de signature (avertissements, jamais un refus du droit par le code) : une inscription en mairie qui ne tombe pas le sixième vendredi avant le premier tour (code électoral, article L17), une échéance après le premier tour. L'application montre les élections à venir ; un scrutin local seulement pour les territoires gardés sur l'appareil.

### Consultation publique officielle (`ppf-type` = `consultation`, DE-27, conception : `docs/integration/consultations-publiques.md`)

| Étiquette | Contenu |
|---|---|
| `ppf-consultation-kind` | `consultation-ouverte` (consultation ouverte sur internet, CRPA L132-1 à L132-3), `participation-environnement` (participation du public par voie électronique, code de l'environnement L123-19 à L123-19-2), `enquete-publique` (code de l'environnement L123-1 et suivants), `debat-public` (débat public ou concertation préalable de la CNDP, code de l'environnement L121-1 et suivants), `consultation-locale` (consultation des électeurs ou référendum local, CGCT LO1112-1 et L1112-15 et suivants) |
| `ppf-organizer` | Qui l'organise, comme son avis officiel le nomme (ministère, préfecture, CNDP, commune) |
| `ppf-official-url` | La page officielle où l'on répond : `https`, sans nom d'utilisateur ni port ; PPF ne recueille aucune réponse |
| `ppf-opened`, `ppf-closes` | Premier et dernier jour (inclus), écrits d'après l'avis officiel ; un dernier jour avant le premier rend la consultation illisible |
| `ppf-territory-code` | Le territoire d'une consultation locale (référentiel des territoires) ; absent pour une consultation nationale |
| corps | Le guide pour y répondre |

Contrôles de l'outil de signature (avertissements, jamais un refus du droit par le code) : une durée plus courte que le minimum légal (15 jours pour une consultation ouverte, une participation du public ou une enquête publique ; 30 jours pour une enquête publique d'un projet soumis à évaluation environnementale, code de l'environnement L123-9), une page officielle hors de `.gouv.fr` (beaucoup d'enquêtes ont lieu sur le registre d'un prestataire ou le site d'une commune : à vérifier dans l'avis). L'application montre les consultations ouvertes puis à venir ; une consultation locale seulement pour les territoires gardés sur l'appareil.

### Modèle de courrier à ses élus (`ppf-type` = `modele-courrier`, DE-09, conception : `docs/integration/interpeller-ses-elus.md`)

| Étiquette | Contenu |
|---|---|
| `ppf-recipient` | À qui il s'adresse (au moins un, répété) : `maire`, `depute`, `senateur`, `departemental`, `regional`, `europeen` |
| `ppf-subject` | L'objet du courrier |
| `ppf-contact` | Où trouver les contacts officiels : `destinataire`, `libellé`, `page (https)` ; écrit et vérifié par l'équipe |
| `a` rôle `texte` | Le texte de « Voir » dont il parle, s'il y en a un (le législomètre l'ouvrira avant un vote) |
| corps | Le courrier, avec `{elu}`, `{commune}` et `{date}`, que l'application remplit sur l'appareil ; des crochets pour ce que la personne écrit elle-même |

Le nom de l'élu vient de l'annuaire des élus de la commune choisie sur l'appareil (D-047), tel quel, sans civilité devinée ; la formule d'appel reste neutre (« Madame, Monsieur »). Contrôles de l'outil de signature (avertissements) : une marque entre accolades que l'application ne remplit pas, un destinataire sans contact officiel. PPF n'envoie rien et ne garde rien du courrier.

### Pétition locale (`ppf-type` = `petition-locale`, DE-26, conception : `docs/integration/petitions-locales.md`)

| Étiquette | Contenu |
|---|---|
| `ppf-territory-code` | La collectivité (référentiel des territoires : code INSEE d'une commune, code d'un département…) ; obligatoire |
| `ppf-collectivity` | `nom`, `commune` (un dixième des électeurs) ou `autre` (un vingtième), CGCT L1112-16 |
| `ppf-voters` | Les électeurs inscrits relevés par l'équipe : `nombre`, `date`, `source` ; le seuil est calculé sur l'appareil, arrondi à l'unité supérieure |
| `ppf-local-status` | `en-collecte`, `deposee`, `inscrite`, `consultation-decidee`, `refusee` |
| `ppf-official-url` | La page de signature de la collectivité, s'il y en a une (`https`, sans nom d'utilisateur ni port) |
| `ppf-how-to-sign` | Comment signer sinon (sur papier, auprès des organisateurs) |
| `ppf-count`, `ppf-milestone`, `ppf-opened` | Comme pour une pétition officielle : décomptes des organisateurs datés, étapes, début de la collecte |

Contrôles de l'outil de signature (avertissements) : une collecte sans page ni façon de signer, plus de signatures que d'électeurs inscrits. PPF ne recueille aucune signature. L'application ne montre une pétition locale que pour la commune choisie sur l'appareil dans « Mes élus » et son département.

### Position d'un candidat (`ppf-type` = `position`)

| Étiquette | Contenu |
|---|---|
| `title` | Résumé de la position, écrit par l'équipe : 280 caractères au plus, la même limite pour tous |
| `ppf-election` | L'élection (son identifiant suffit) |
| `a` rôle `candidat` | Le candidat (un seul) |
| `ppf-theme` | Le thème (un seul, parmi ceux du comparateur) |
| `ppf-quote` | Citation courte du candidat : `texte` (300 caractères au plus), `page (https)`, `date` ; obligatoire |

Règles de la grille (`ComparatorGrid`) : une ligne par candidat du comparateur, en ordre alphabétique ; chaque ligne a tous les thèmes, dans l'ordre ; une seule position par candidat et par thème (la plus récente) ; une case sans position reste vide (« pas de position publiée ») ; une position d'une autre élection, d'une personne absente du comparateur ou d'un thème absent est listée à part. Ni note, ni classement, ni questionnaire.

### Délibération citoyenne (DE-25, conception : `docs/integration/deliberation.md`)

Trois contenus longs (type 30023), lus par `core/decider/Deliberation.kt`, les mêmes règles sur l'appareil et sur le serveur :
- **délibération** (`ppf-type` = `deliberation`, une clé de l'équipe éditoriale) : `title`, `ppf-subject` (objet), `["ppf-measures","<min>","<max>"]` (10 au plus), et exactement trois `["ppf-phase","propositions|amendements|vote","<début>","<fin>"]` (secondes, temps universel ; dans cet ordre, chaque phase finissant avant la suivante) ;
- **proposition** (`ppf-type` = `proposition`) : un seul `a` vers la délibération, `title`, le texte en contenu (20 000 caractères au plus), `ppf-justification` ; `["ppf-origin","depart"]` pour la proposition de départ, retenue seulement si elle est signée par une clé de l'équipe ;
- **amendement** (`ppf-type` = `amendement`) : un seul `a` vers la proposition, la **nouvelle rédaction complète** en contenu, `ppf-justification`.

Règles : une proposition par compte et par délibération (la première créée) ; trois amendements par compte et dix par proposition (les premiers créés) ; au-delà de 60 propositions, les plus soutenues passent (et toujours celles de départ) ; un amendement l'emporte quand les citoyens lui donnent plus de `pour` que de `contre` (plusieurs : le plus de `pour`, puis le moins de `contre`, puis le plus ancien) ; mesures gardées : plus de `pour` que de `contre`, les plus soutenues, entre le minimum et le maximum de la délibération (moins que le minimum : dit, jamais complété). Urnes (ouvertes par le serveur à l'arrivée de leur phase, closes à sa fin, résultats après la clôture) : `decider:deliberation:soutien:<adresse de la proposition>` (choix unique `soutien`), `decider:deliberation:amendement:<adresse de l'amendement>` et `decider:deliberation:final:<adresse de la proposition>` (`pour`, `contre`, `blanc` ; objet : l'adresse de la rédaction retenue).

Envoi par un citoyen : `POST /api/v1/events` comme tout contenu ; une proposition ou un amendement signé hors de l'équipe éditoriale attend la relecture d'une personne : `202 {"id":…,"status":"pending_review"}` ; refus `400 malformed_contribution` | `personal_data`, `403 starting_proposal_reserved`, `404 unknown_deliberation`, `409 phase_closed` | `one_proposition_per_account` | `three_amendments_per_account` | `superseded` | `already_decided`, `429 too_many_pending` (5 en attente par compte, 2 000 en tout). Statut pour l'auteur : `GET /api/v1/deliberations/submissions/{id}` → `{"id":…,"status":"pending|approved|rejected","reason":…}`. Une contribution approuvée est publiée telle quelle, seulement pendant sa phase.

## 4 octies. Annuaire des élus (D-047)

Données publiques du Répertoire national des élus (RNE), servies par le serveur en JSON (ce ne sont pas des événements signés). Détail des sources et des règles de construction : `docs/integration/elus-serveur.md` ; lecture sur l'appareil : `docs/integration/elus-app.md`.

### Index (`GET /api/v1/elus`)

```json
{
  "format": 1,
  "example": true,
  "source": {
    "name": "Répertoire national des élus (ministère de l'Intérieur)",
    "url": "https://www.data.gouv.fr/fr/datasets/5c34c4d1634f4173183a64f1/",
    "licence": "Licence Ouverte 2.0",
    "updatedOn": "2026-08-11"
  },
  "importedOn": "2026-11-07",
  "packages": [
    { "code": "69", "name": "Rhône", "sha256": "<64 hex>", "bytes": 123456, "postalCodes": ["69001", "69002"] },
    { "code": "FR", "name": "France", "sha256": "<64 hex>", "bytes": 4567, "postalCodes": [] }
  ]
}
```

- `example` : vrai pour le jeu fictif (`PPF_RNE_SOURCE=example`, valeur par défaut) ; l'application affiche alors « Données fictives [EXEMPLE] ».
- `packages` : un par département (`01` à `95`, `2A`, `2B`, `971` à `976`), par collectivité d'outre-mer qui a des élus dans le RNE (`975`, `977`, `978`, `986`, `987`, `988`) et `FR` (membres du Parlement européen élus en France), triés par code. `sha256` : empreinte SHA-256, en hexadécimal minuscule, des **octets exacts du corps JSON non compressé** (UTF-8) ; `bytes` : leur nombre ; `postalCodes` : les codes postaux des communes du paquet, triés.

### Paquet (`GET /api/v1/elus/{code}`)

```json
{
  "format": 1,
  "example": true,
  "code": "69",
  "name": "Rhône",
  "region": { "code": "84", "name": "Auvergne-Rhône-Alpes" },
  "sourceUpdatedOn": "2026-08-11",
  "communes": [
    { "code": "69123", "name": "Lyon", "postalCodes": ["69001", "69002"], "epci": null, "cantons": [], "circonscriptions": ["6901", "6902"], "collectivite": "69M" }
  ],
  "epcis": [ { "code": "<SIREN>", "name": "…" } ],
  "cantons": [ { "code": "6901", "name": "…" } ],
  "circonscriptions": [ { "code": "6901", "name": "1re circonscription du Rhône" } ],
  "officials": [
    { "mandate": "municipal", "territory": "69123", "name": "[EXEMPLE] Prénom Nom", "function": "Maire", "since": "2026-03-22", "functionSince": "2026-03-28" },
    { "mandate": "communautaire", "territory": "<SIREN>", "commune": "<code Insee>", "name": "…", "function": null, "since": "…", "functionSince": null }
  ],
  "collectivites": [ { "code": "69M", "name": "Métropole de Lyon" } ]
}
```

| Champ | Contenu |
|---|---|
| `region` | Région du département ; `null` pour une collectivité d'outre-mer et pour `FR` |
| `communes[]` | Code Insee, nom, codes postaux (ceux des arrondissements pour Paris, Lyon et Marseille), `epci` (SIREN de l'intercommunalité ou `null`), `cantons` et `circonscriptions` (toutes celles de la commune, plusieurs pour une commune partagée ; aucun canton là où il n'y a pas de conseil départemental), `collectivite` (facultatif, voir ci-dessous) |
| `epcis`, `cantons`, `circonscriptions`, `collectivites` | Listes `{code, name}` des territoires cités |
| `officials[]` | `mandate`, `territory`, `name` (« Prénom Nom »), `function` (libellé du RNE ou `null`), `since` (début du mandat), `functionSince` (début de la fonction ou `null`) ; `commune` seulement pour `communautaire` (commune représentée, quand le RNE la donne) |

Valeurs de `mandate` et de `territory` : `municipal` (code Insee de la commune), `communautaire` (SIREN de l'intercommunalité), `departemental` (code du canton), `regional` (code de la région ; le paquet contient les conseillers de la section départementale et le président du conseil régional), `collectivite` (code de la collectivité à statut particulier : `69M`, `94` pour la Corse, `972`, `973`, `975`, `977`, `978`, `986`, `987`, `988`), `depute` (code de la circonscription), `senateur` (code du département : `69`, `2A`, `972`, `977`), `europeen` (`FR`, paquet national seulement).

**Codes des circonscriptions** : code du département ou de la collectivité suivi du numéro sur deux chiffres : `0101`, `6901`, `7518` en métropole ; `2A01`, `2B02` en Corse ; `97101` à `97104`, `97401` à `97407` outre-mer ; `97501`, `97701` (Saint-Barthélemy et Saint-Martin, circonscription commune, présente dans les paquets `977` et `978`), `98601`, `98701` à `98703`, `98801`, `98802`. Le numéro est toujours les deux derniers caractères. Les circonscriptions des Français établis hors de France (`ZZ01` à `ZZ11`) ne sont dans aucun paquet, pas plus que leurs sénateurs.

**`collectivite` d'une commune** (ajouté le 7 novembre 2026, facultatif) : code de la collectivité dont l'assemblée remplace le conseil départemental pour cette commune (`69M` Métropole de Lyon, `94` Corse, `972` Martinique, `973` Guyane, collectivités d'outre-mer), tiré du champ `CTCD` du Code officiel géographique ; le nom est dans `collectivites`. L'application montre alors cette assemblée sous le niveau « Département », à la place du conseil départemental. Un paquet dont aucune commune ne porte ce champ (écrit avant cet ajout) est lu comme avant : toutes les assemblées du paquet sont montrées.

**Règles communes** : dates `AAAA-MM-JJ` ; JSON compact, champs dans l'ordre ci-dessus ; listes triées (communes par nom sans accents ni majuscules, puis code ; élus par mandat, territoire, rang dans le conseil, nom) pour que deux imports des mêmes fichiers donnent les mêmes octets. **Jamais** de date de naissance, de sexe, de profession ni de nationalité.

**HTTP** : `ETag: "<sha256>"`, **entre guillemets** (RFC 9110), la valeur entre les guillemets étant le `sha256` de l'index ; `If-None-Match` (avec ou sans guillemets, `W/`, liste ou `*`) répond `304` sans corps ; `Cache-Control: public, no-cache` ; `Vary: Accept-Encoding` ; avec `Accept-Encoding: gzip`, le corps est envoyé compressé (`Content-Encoding: gzip`), l'empreinte restant celle des octets décompressés. L'appareil refuse un paquet dont l'empreinte ne correspond pas à l'index, ou qui ne se lit pas comme le paquet du code demandé.

**Lecture par l'appareil** (`core/elus/ElusFormats.kt`, `ElusReader`) : stricte pour le document (format 1, code valide, nom présent ; sinon le paquet est ignoré), tolérante pour ses entrées (une commune ou un élu illisible est écarté, les champs inconnus ignorés) ; 32 Mo au plus par paquet.

### Identifiant d'un mandat (`rne1:`)

Le RNE ne donne aucun identifiant de mandat. Le serveur en calcule un, stable d'un import à l'autre, pour le back-office (file `elus.certifications`, `ElusLookup`, `docs/integration/elus-serveur.md`, section 4 bis) :

```
rne1:<32 caractères hexadécimaux minuscules>
```

- Les 32 caractères sont les 16 premiers octets (128 bits) du SHA-256 des octets UTF-8 de `mandat LF territoire LF nom LF début` (LF = U+000A), où `mandat` est la valeur de `mandate` (`municipal`, `depute`…), `territoire` la valeur de `territory`, `début` la date de début du mandat `AAAA-MM-JJ` (`since`), et `nom` le nom affiché du paquet (`name`, « Prénom Nom ») mis sous forme canonique : décomposition Unicode NFD, marques combinantes retirées, minuscules (sans paramètre régional), suites d'espaces réduites à une, espaces de début et de fin retirées.
- La fonction et sa date n'entrent pas dans l'empreinte : un adjoint qui devient maire garde l'identifiant de son mandat. Une correction d'accent ou de casse dans le RNE ne le change pas ; une correction du nom, du territoire ou de la date de début, si.
- Exemple (jeu fictif) : `municipal`, `69123`, « [EXEMPLE] Claude Démonstration », `2026-03-15` donnent l'empreinte de `municipal⏎69123⏎[exemple] claude demonstration⏎2026-03-15` (⏎ = LF).
- Le préfixe `rne1` changera si la règle change ; un identifiant d'une autre forme n'est jamais trouvé.
- L'identifiant n'est écrit ni dans les paquets ni dans la base : il est recalculé sur les données servies. Il désigne un mandat en cours « selon la source mise à jour le … », jamais une personne.

### Sur l'appareil : schéma local en version 11

Migration `shared/core/src/commonMain/sqldelight/.../core/db/migrations/10.sqm` (schéma 10 vers 11), identique aux définitions de `Elus.sq` (un test compare une base neuve et une base migrée) :

| Table | Colonnes | Rôle |
|---|---|---|
| `elus_commune` | `id` (toujours 0 : une seule ligne), `commune_code` (code Insee), `department_code` (code du paquet) | La commune choisie ; jamais envoyée |
| `elus_package` | `code` (clé : un département, `FR`, ou `index` pour l'index du serveur), `sha256`, `json` (le JSON exact vérifié), `source_updated_on` (`AAAA-MM-JJ`), `downloaded_at` (secondes depuis 1970) | Les listes téléchargées, lues hors ligne ; seuls restent le paquet de la commune, `FR` et l'index |

« Oublier ma commune » vide les deux tables.

### Sur le serveur : migration Flyway `V6__elus.sql`

| Table | Rôle |
|---|---|
| `elus_import` | Un essai d'import par ligne : source (`example` ou `official`), statut (`building`, `ready`, `failed`), dates, date de la source, nombres d'élus par mandat (`counts`, pour la garde des 20 %), index exact et son empreinte, motif d'échec (code court, jamais une valeur lue dans un fichier). Un seul import servi et un seul en construction à la fois |
| `elus_package` | Les paquets d'un import : code, nom, `sha256` et `bytes` du JSON non compressé, codes postaux, corps compressé en gzip |
| `elus_staging` | Table de travail (`UNLOGGED`) des élus lus pendant un import, vidée dès que les paquets sont écrits |

Rien sur les lecteurs : ni adresse, ni requête, ni qui a téléchargé quel paquet.

Variables d'environnement du serveur pour l'annuaire :

| Variable | Rôle | Défaut |
|---|---|---|
| `PPF_RNE_SOURCE` | `example` (jeu fictif embarqué, ne contacte personne) ou `official` (vrai RNE, suivi avec `PPF_ENVIRONMENT=production` ou `preproduction`, décision de la propriétaire du 7 novembre 2026 : « on reste dans la vraie info même en preprod » ; ailleurs le jeu fictif est servi) | `example` |
| `PPF_RNE_REFRESH_DAYS` | Jours entre deux imports ; nouvel essai six heures après un échec ; `0` coupe l'import automatique (tests) | 7 |

## 4 nonies. Référentiel des territoires (D-090)

Statistiques publiques de l'Insee (populations, électeurs inscrits) et codes officiels des territoires, servis en JSON (ce ne sont pas des événements signés). Aucune donnée personnelle. Conception, sources et limites : `docs/integration/territoires.md` ; lecture sur l'appareil : `shared/core/.../core/territoires/`.

### Codes et étiquette `ppf-territory-code`

| Type | Code | Exemples |
|---|---|---|
| France | `fr` | `fr` |
| Région (COG) | `reg:<REG>` | `reg:84`, `reg:94` |
| Département (COG) | `dep:<DEP>` | `dep:01`, `dep:2A`, `dep:971` |
| Collectivité à compétences départementales (COG `CTCD`) | `ctcd:<CTCD>` | `ctcd:01D`, `ctcd:69D` (Rhône hors Métropole), `ctcd:69M`, `ctcd:20R`, `ctcd:6AE`, `ctcd:75C`, `ctcd:972R`, `ctcd:973R`, `ctcd:976R` |
| Collectivité d'outre-mer et Nouvelle-Calédonie (COG `COMER`) | `comer:<COMER>` | `comer:975`, `comer:987`, `comer:988` |
| EPCI à fiscalité propre | `epci:<SIREN>` | `epci:200040590` |
| Commune (COG) | `com:<COM>` | `com:69123`, `com:2A004`, `com:97502` |
| Arrondissement municipal | `arm:<ARM>` | `arm:75101`, `arm:69381` |

Forme exacte : `^(fr|reg:[0-9]{2}|dep:(0[1-9]|1[0-9]|2[1-9AB]|[3-8][0-9]|9[0-5]|97[1-6])|ctcd:([0-9]{2}D|97[14]D|20R|69M|6AE|75C|972R|973R|976R)|comer:9[78][0-9]|epci:[0-9]{9}|com:([0-9]{5}|2[AB][0-9]{3})|arm:[0-9]{5})$` (préfixe en minuscules, code en majuscules ; `TerritoryCode.parse` lit aussi les majuscules et les espaces autour). La Métropole de Lyon est toujours `ctcd:69M`, jamais un EPCI.

**`ppf-territory`** (salons, mobilisations, appels, organisations, revendications) **ne change pas** : un libellé lisible, obligatoire là où il l'est. Forme recommandée quand il vient du référentiel : « Nom (dd) » pour une commune ou un département, le nom seul pour une région, une collectivité d'outre-mer ou « France ».

**`ppf-territory-code`** (nouvelle étiquette, **facultative**, au plus une) : le code du **plus petit territoire du référentiel qui contient** ce que dit le libellé (« Quartier de la Guillotière » : `arm:69387`). L'application l'écrit seulement quand l'utilisateur a choisi un territoire proposé par le référentiel, jamais deviné à partir d'un texte. À la lecture : un code connu sert aux comparaisons (filtres, « près de chez moi », doublons) ; l'ancien code d'une commune fusionnée est suivi (`formerCodes`) ; un code absent, invalide ou inconnu laisse le comportement d'aujourd'hui sur le libellé. Le serveur ne vérifie que la forme, jamais l'existence. Une étiquette séparée est indexée comme les autres : `GET /api/v1/events?tag=ppf-territory-code:dep:69`. État le 7 novembre 2026 : acceptée par le serveur pour l'espace « Agir » et les salons (aucune liste fermée d'étiquettes) ; **refusée pour les revendications** (`DemandDrafts.ALLOWED_TAGS`) tant que le serveur ne l'accepte pas (pôle « Décider », à l'entrée dans `main`) : l'application ne l'écrit pas sur une revendication avant.

### Niveau national (`GET /api/v1/territoires`)

```json
{
  "format": 1, "example": true, "partial": true, "geography": "2026-01-01", "builtOn": "2026-02-11",
  "sources": [ { "id": "popref-2023", "kind": "population", "name": "Populations de référence 2023 (Insee)", "url": "https://www.insee.fr/fr/statistiques/8681011", "licence": "Licence Ouverte 2.0", "vintage": 2023, "date": "2026-01-01" } ],
  "france": { "name": "France", "population": 68094280, "populationTotale": 69294105, "populationPerimeter": "…", "inscrits": 48154748, "inscritsComplementaires": 373681, "inscritsPerimeter": "…" },
  "regions": [ { "code": "94", "name": "Corse", "of": "de la Corse", "population": 355486, "populationTotale": 360270, "inscrits": 253064, "inscritsComplementaires": 7210, "heldBy": "20R" } ],
  "departements": [ { "code": "69", "name": "Rhône", "of": "du Rhône", "region": "84", "collectivites": ["69D", "69M"], "population": 1914667, "populationTotale": 1940015, "inscrits": 1227213, "inscritsComplementaires": 7992, "spread": "counts" } ],
  "collectivites": [ { "code": "69M", "name": "Métropole de Lyon", "of": "de la Métropole de Lyon", "special": true, "region": "84", "departements": ["69"], "population": 1, "inscrits": 1, "inscritsComplementaires": 1, "computed": ["population", "inscrits", "inscritsComplementaires"] } ],
  "outreMer": [ { "code": "975", "name": "Saint-Pierre-et-Miquelon", "of": "de Saint-Pierre-et-Miquelon", "population": 5790, "inscrits": 5059, "inscritsComplementaires": 4, "spread": "counts", "sources": { "population": "insee-com-2023" } } ],
  "packages": [ { "code": "69", "name": "Rhône", "sha256": "<64 hex>", "bytes": 123456, "postalCodes": ["69001"] }, { "code": "communes", "name": "Toutes les communes", "sha256": "<64 hex>", "bytes": 1234, "postalCodes": [] } ]
}
```

(Chiffres du Rhône, de la Corse, de Saint-Pierre-et-Miquelon et de la France relevés le 7 novembre 2026 ; les `1` des exemples ne montrent que la place d'un chiffre.)

- `sources[].kind` : `population`, `electorate` ou `geography`. La source d'un chiffre est la première de son genre, sauf `sources` sur l'entrée (`{"population": "insee-com-2023"}`).
- `population` (population municipale), `populationTotale`, `inscrits` (liste principale), `inscritsComplementaires` (listes complémentaires municipales) : entiers ; **absent = inconnu** (`0` est une valeur). `computed` : les chiffres additionnés par le serveur (la population totale n'est jamais additionnée, elle compte deux fois certaines personnes).
- `spread` (départements et outre-mer) : `counts`, `to-confirm` ou `excluded`, règle de l'article 148, alinéa 6, du Règlement de l'Assemblée nationale.
- `heldBy` : collectivité qui exerce les compétences de la région (`20R`, `972R`, `973R`, `976R`).
- `example` : jeu d'exemple (vrais chiffres publics, quelques départements) ; `partial` : tous les départements n'ont pas de paquet. `builtOn` : la date la plus récente des sources (stable d'un import des mêmes sources à l'autre).
- `france` : les deux chiffres publiés n'ont pas le même périmètre, dit par `populationPerimeter` et `inscritsPerimeter` ; jamais un dénominateur d'objectif.

### Paquet d'un département ou d'une collectivité d'outre-mer (`GET /api/v1/territoires/{code}`)

```json
{
  "format": 1, "example": true, "code": "69", "name": "Rhône", "outreMer": false, "region": "84", "geography": "2026-01-01", "sources": [ "…" ],
  "communes": [ { "code": "69264", "name": "Villefranche-sur-Saône", "of": "de Villefranche-sur-Saône", "postalCodes": ["69400"], "epci": "200040590", "collectivite": "69D", "population": 1, "populationTotale": 1, "inscrits": 1, "inscritsComplementaires": 1, "computed": [], "formerCodes": [] } ],
  "arrondissements": [ { "code": "69381", "name": "Lyon 1er Arrondissement", "of": "…", "commune": "69123", "postalCodes": ["69001"], "population": 1, "inscrits": 1 } ],
  "epcis": [ { "code": "200040590", "name": "…", "of": "…", "nature": "CA", "departements": ["01", "69"], "communes": ["01194", "…"], "population": 1, "inscrits": 1, "computed": ["population", "inscrits", "inscritsComplementaires"] } ]
}
```

- `collectivite` d'une commune : son code CTCD (ou, outre-mer, celui de la collectivité) ; département et région se déduisent du paquet. `formerCodes` : codes remplacés par fusion depuis 2024. Une commune fusionnée depuis la géographie des chiffres de l'Insee (2025) reçoit la somme de ses anciennes communes (`computed`) ; une commune scindée n'a pas de chiffre.
- `epcis` : ceux qui ont une commune dans le paquet, avec **toutes** leurs communes (aussi d'un autre département) et des totaux calculés sur toutes. `nature` : `CC`, `CA`, `CU`, `METRO`.
- **Index des noms** (`GET /api/v1/territoires/communes`) : `{"format":1,"example":…,"code":"communes","geography":"2026-01-01","communes":[["69123","Lyon","69"],…]}`, un tableau `[code, nom, paquet]` par commune, trié par code.

**Règles communes** : JSON compact, UTF-8, champs dans l'ordre ci-dessus, listes triées : deux imports des mêmes sources donnent les mêmes octets. HTTP comme l'annuaire des élus (section 4 octies) : `ETag: "<sha256>"`, `If-None-Match`, `304`, gzip, `Cache-Control: public, no-cache` ; `404 unknown_package` ; `503 territoires_unavailable` avec `Retry-After: 60` tant qu'aucun import n'a réussi. L'appareil refuse un paquet dont l'empreinte ne correspond pas au niveau national ou qui ne se lit pas comme le paquet demandé ; lecture stricte du document, tolérante des entrées ; 2 Mo au plus pour le niveau national, 8 Mo pour un paquet.

### Sur l'appareil : schéma local en version 12

Migration `migrations/12.sqm` (schéma 12 vers 13), identique à `Territoires.sq` : table `territoire_package(code, sha256, json, built_on, downloaded_at)` : le niveau national quand une copie plus récente que celle de l'application a été vérifiée (`national`), les paquets téléchargés et l'index des noms (`communes`). Jamais envoyée. La copie embarquée est `shared/ui/src/commonMain/composeResources/files/territoires/national.json`, identique à celle que le serveur construit à partir du jeu d'exemple (vérifié par `TerritoiresBundleTest`).

### Sur le serveur : migration Flyway `V7__territoires.sql`

| Table | Rôle |
|---|---|
| `territoires_import` | Un essai d'import par ligne : source (`example`, `official`), statut, dates, nombres pour la garde (`counts` : communes et population de la France ; import refusé au-delà de 2 % et 3 % d'écart), niveau national exact et son empreinte, motif d'échec (code court) |
| `territoires_package` | Les documents d'un import : code, nom, `sha256` et `bytes` du JSON non compressé, corps compressé |

| Variable | Rôle | Défaut |
|---|---|---|
| `PPF_TERRITOIRES_SOURCE` | `example` (jeu embarqué, ne contacte personne) ou `official` (Insee, data.gouv.fr, La Poste), suivi en production, ou en préproduction avec la variable suivante ; ailleurs le jeu d'exemple est servi | `example` |
| `PPF_TERRITOIRES_REFRESH_DAYS` | Jours entre deux imports ; nouvel essai six heures après un échec ; `0` coupe l'import automatique (tests) | 30 |
## 4 decies. Urnes anonymes : « une personne, une voix » (D-110, D-112)

Conception : `docs/integration/une-personne-une-voix.md`. Les octets sont en hexadécimal minuscule, les dates en secondes depuis 1970, les niveaux valent `non-verifie`, `verifie` ou `elu`. Jetons : VOPRF de la RFC 9497, mode `0x01`, suite ristretto255-SHA512 ; clé de chaque urne et de chaque niveau = `DeriveKeyPair(graine de sa version, "ppf-urne-v1" ␟ identifiant de l'urne ␟ sel ␟ niveau)` (␟ = U+001F ; sel = 16 octets tirés au hasard à l'ouverture, en hexadécimal, jamais publiés : les clés d'une urne restent les siennes même si son identifiant revenait ou si une graine était partagée par erreur entre deux environnements). Formats Kotlin communs : `core/urne/UrneApi.kt`. Une urne s'ouvre au moment de son ouverture (`opensAt` passé ou présent, jamais futur : son numéro d'ordre est donné à l'ouverture et la délivrance des jetons suit cet ordre) ; `UrneService.closeEarly(id, at)` avance sa clôture (jamais ne la recule).

| Requête | Authentification | Rôle | Réponses |
|---|---|---|---|
| `GET /api/v1/urnes?after=<n>&limit=<1-500>` | Aucune | Les urnes (numéro, identifiant, objet, choix, ouverture, clôture, version de graine, **clé publique de chaque niveau**, résultats en direct ou non, close ou non, et `results` : les résultats par niveau des urnes qui les montrent, en direct ou closes, `null` sinon), par numéro croissant, et les preuves de travail demandées (`difficulties` : inscription, jetons, bulletin). Les résultats viennent avec la liste entière : les lire ne dit rien de ce qu'on regarde. L'application la demande par son client anonyme | 200 |
| `GET /api/v1/urnes/{n}/journal` | Aucune | Journal public en continu : comptes par niveau, jetons délivrés par niveau, bulletins reçus par niveau, remplacements ; résultats si l'urne les montre en direct ou si elle est close | 200, 404 `unknown_urne` |
| `GET /api/v1/urnes/{n}/closing` | Aucune | Après la clôture : clés secrètes et publiques de chaque niveau, jetons délivrés, bulletins anonymes triés par `y` (`y`, jeton, niveau, choix, `day` : début du jour UTC de la dernière réception, jamais plus fin), résultats | 200, 409 `not_closed` |
| `POST /api/v1/urnes/register` | NIP-98 (corps vide) avec preuve de travail NIP-13 | Inscrit le compte au niveau `non-verifie` | 201 nouveau, 200 déjà inscrit ; 401 |
| `GET /api/v1/urnes/me` | NIP-98 | Niveau, semaine d'effet, numéros des urnes ouvertes sans jeton pour ce compte, niveau précédent (`previousLevel`) et semaine d'inscription (`registeredWeek`) : l'application en déduit le niveau attendu de chaque jeton et refuse tout autre niveau | 200, 404 `not_registered` |
| `POST /api/v1/urnes/tokens` | NIP-98 avec empreinte du corps et preuve de travail | Jetons pour un **préfixe** des urnes en attente, toutes dans l'ordre : `{"requests":[{"urne":n,"blinded":"…"}]}` → `{"tokens":[{"urne":n,"level":"…","evaluated":"…","proof":"…"}],"upTo":n}` ; la même requête dans la journée renvoie la même réponse ; l'application renvoie d'abord, inchangée, une requête dont la réponse ne lui est pas parvenue | 200 ; 409 `pending_changed` (sous-ensemble choisi, ou urnes changées) ; 400 |
| `POST /api/v1/ballots` | **Aucune** (ni compte, ni signature, ni en-tête) | Bulletin `{"urne":n,"level":"…","y":"…","token":"…","choice":"…","nonce":k,"padding":"000…"}`, complété par des zéros jusqu'à 640 octets (tous les bulletins ont la même taille) ; SHA-256 de `ppf-bulletin-v1␟urne␟niveau␟y␟jeton␟choix␟nonce` doit avoir 12 bits à zéro, le même nombre sur tous les appareils (`Ballot.DIFFICULTY` ; le serveur en demande autant ou moins, jamais un nombre qui varierait d'un appareil à l'autre) ; le même `y` remplace le bulletin ; le choix `retire` retire le vote | 202 `recorded` (même réponse pour un nouveau bulletin et un remplacement) ; 403 `invalid_token` ; 409 `urne_closed` ; 400 |

NIP-98 : événement de type 27235, étiquettes `u` (adresse exacte, celle de `PPF_PUBLIC_URL` suivie du chemin), `method`, `payload` (SHA-256 du corps s'il y en a un), date à 60 secondes près, chaque autorisation acceptée une seule fois. Un compte ne reçoit jamais deux jetons d'une même urne ; le niveau d'un jeton est celui du compte la semaine de l'ouverture de l'urne. Tables : migration Flyway `V13__urnes.sql`.

Vote public d'un élu certifié (D-115) : événement NIP-78, type `30078`, signé de la clé de l'élu : `[["d","ppf-vote:<n>"],["ppf-urne","<n>"],["ppf-choice","<choix>"],["a","<objet voté>"]]`, contenu vide ; `POST /api/v1/urnes/public-votes` (l'événement est sa propre authentification ; `202 recorded`, `403 not_elected` si le compte n'est pas « élu » la semaine d'ouverture de l'urne, `409 urne_closed`, `400 invalid_signature` | `malformed_vote` | `unknown_choice` | `dated_in_the_future`) ; `GET /api/v1/urnes/{n}/public-votes` → `{"urne":n,"votes":[<événements signés>]}`, aussi publiés à la clôture (`publicVotes`). Un compte « élu » ne reçoit aucun jeton anonyme pour une urne ouverte pendant qu'il l'est ; un bulletin anonyme de niveau `elu` est refusé (`400 elected_vote_publicly`). La colonne des élus des résultats vient de ces votes et n'est jamais cachée. Validation en personne (D-112, étape 5) : le citoyen montre un code QR qui contient un événement éphémère de PPF, signé de la clé de son compte, `{"kind":22243,"tags":[["ppf-proof","validation"]],"content":""}`, valable cinq minutes autour de la date du serveur et accepté une seule fois (l'application en dessine un nouveau chaque minute) ; il n'est jamais publié ni gardé. L'application du validateur l'envoie tel quel, comme corps (4 Ko au plus), à `POST /api/v1/urnes/validations`, signée NIP-98 avec la clé de sa séance ouverte (adresse : `PPF_PUBLIC_URL` suivie du chemin) : `202` `{"status":"pending","effectiveWeek":"AAAA-MM-JJ"}` (vérifié à partir de ce lundi) ou `{"status":"already"}` (déjà vérifié, déjà en attente ou élu : rien n'est compté) ; refus `401` (codes de la séance : `missing_authorization`, `malformed_authorization`, `expired_authorization`, `wrong_url`, `wrong_method`, `wrong_payload`, `invalid_signature`, `no_open_session`, `before_start`, `replayed`, `organisation_not_verified`), `400 invalid_proof` | `expired_proof`, `409 proof_replayed` | `session_full`, `403 not_a_person`, `503 validation_unavailable` (sans back-office, sans clé « audit » ou sans `PPF_PUBLIC_URL`). `GET /api/v1/urnes/me` dit `validationPending: true` pendant l'attente.

Certification d'un élu (DE-23, étape 5) : `POST /api/v1/urnes/certifications`, signé NIP-98 par le compte créé pour le mandat, corps `{"mandate":"rne1:<32 hexadécimaux>","mandateType":"municipal","territory":"69123"}` (types : ceux de l'annuaire, `municipal`, `communautaire`, `departemental`, `regional`, `collectivite`, `depute`, `senateur`, `europeen`) ; `202 {"status":"pending"}` ; refus `400 malformed_request` | `invalid_mandate`, `404 not_registered` | `mandate_not_found`, `409 not_a_dedicated_account` | `already_certified` | `mandate_taken`, `403 not_a_person`, `503 certification_unavailable` | `directory_unavailable`. `GET /api/v1/urnes/me` donne `certification` (`pending`, `certified`, `refused`, `withdrawn`, `ended`), `mandate` et `certificationReason`. Un compte dont la certification attend ou tient ne reçoit aucun jeton (`409 elected_account`). Chaque vote public, son remplacement par un vote plus récent et son retrait (`ppf-choice` = `retire`) sont inscrits au registre légal des contenus publics (D-077 : identifiants, dates, clé, jamais le choix), dans la transaction qui écrit le vote.

Urnes des revendications : identifiant `decider:revendication:<adresse>`, choix `pour`, `contre`, `blanc` (le vote blanc est compté et affiché ; ne pas voter, c'est l'abstention, montrée par la participation ; décision de la propriétaire du 7 novembre 2026), ouvertes pour une revendication « en débat » ou « très soutenue », fermées quand elle quitte le débat. Tant qu'une urne est ouverte, une colonne de niveau qui a de 1 à 4 bulletins (seuil privé `PPF_VOTE_MIN_DISPLAY`, 5 par défaut) est cachée dans les résultats (`ChoiceCounts.hidden` = `true`, `UrneResults.minimum` = 5) et dans le journal, avec le total des citoyens si elle en fait partie (le total moins l'autre colonne la redonnerait) ; tout est publié à la clôture.
## 4 octies. Données ouvertes du Parlement (D-064, D-065)

Index : événement NIP-01, kind 30078, `d` = `ppf:parlement-index`, signé par une clé d'import (`OpenDataKeys`) ; `content` = l'index JSON (`example`, `importedOn`, `sources` avec nom, adresse, licence et date, `packages` avec nom, sha256 et taille). Paquets : `membres` (membres et groupes), `scrutins-an-AAAA-MM`, `votes-pe-AAAA-MM` (scrutins avec décomptes, décompte par groupe, positions `pour`, `contre`, `abstention`, `nonVotant`, `delegated`, `corrections` de type `mise-au-point` ou `dysfonctionnement`, `notVotingCauses`). Identifiants préfixés : `an:PA…`, `senat:…`, `pe:…`, scrutins `an:17:<numéro>`, dossiers `an-dossier:DLR5L17N…`. Code de circonscription : département puis numéro sur deux chiffres (`0101`, `2A01`, `97101`), commun avec l'annuaire des élus. Une brique de « Voir » peut porter `ppf-official-id` (personne ou texte). Paquets à part dans le même index : `parrainages-2027` (source `cc`, `docs/integration/voir-parrainages.md`, section 2) et `application-lois-<législature>` (source `an-barometre`, `docs/integration/voir-applicometre.md`, section 2), lus par `core/voir/parlement/OpenDataPackageLoader.kt`. Modèles Kotlin : `core/voir/parlement/ParliamentFormat.kt` ; détail dans `docs/integration/voir-donnees-ouvertes.md`, section 3.

### Historique des votes, pour le comparateur de « Décider » (D-066)

Paquets `historique-an-<législature>` (14 à 17), `historique-senat-<année de session>` (octobre à septembre, depuis 2006), `historique-pe-<législature européenne>` (9 et 10), cités dans le même index signé, avec trois sources de plus (`an-history`, `senat-history`, `pe-history`). Même JSON que les autres paquets (champs inconnus ignorés, valeurs par défaut non écrites). Modèles Kotlin : `core/voir/parlement/ParliamentHistory.kt` (`HistoryPackage`, `HistoryBallot`, `PartyDistribution`, `PartyRef`, `PartyBasis`, `HistoryCoverage`) ; lecture vérifiée : `ParliamentHistory.read(name, json)`, et dans l'application `ParliamentRepository.history(name)` et `downloadHistory()`.

| Champ | Contenu |
|---|---|
| `format`, `example`, `chamber`, `period` | version (1), données fictives, `an`, `senat` ou `pe`, législature ou année de session ; doivent correspondre au nom du paquet |
| `coverage` | `first` et `last` (AAAA-MM-JJ) : premier et dernier jour des scrutins du paquet ; absent pour un paquet vide |
| `parties[]` | `id` (`an:PO…`, `senat-grp:<code>`, `pe-org:<identifiant>`, lignes spéciales `senat-grp:aucun` et `pe-org:aucun`), `label` tel que la source l'écrit, `abbreviation`, `basis` (`parti` ou `groupe`), `basisLabel` pour un groupe (« groupe, rattachement au parti non publié ») ; trié par `id` |
| `ballots[]` | `id` (`an:<lég.>:<numéro>`, `senat:<session>:<numéro>`, `pe:<date>:<numéro du vote>`), `date`, `title` officiel, `kind` (`SPO`, `SPS`, `MOC`, `appel-nominal`), `text`, `dossier` (`an-dossier:…`), `committee` (prévu, vide pour l'instant), `adopted` (absent sans résultat), `counts` (totaux de toute l'assemblée), `parties[]`, `url` ; trié par date puis identifiant |
| `ballots[].parties[]` | `party`, `basis` (toujours écrit), `pour`, `contre`, `abstention`, `nonVotant`, `members` (membres du parti à la date du scrutin) ; trié par `party` |

Parti à la date du vote : Assemblée, parti de rattachement (`PARPOL`, publié depuis décembre 2012) sinon le groupe ; Sénat, toujours le groupe ; Parlement européen, parti national des élus en France. **Aucun nom de personne, aucun vote nominatif, aucune position majoritaire calculée.** Détail : `docs/integration/voir-historique-import.md`.

### Paquet `semaine` : « Cette semaine au Parlement » (D-100)

Cité par le même index signé, réécrit à chaque import (deux imports identiques donnent les mêmes octets). JSON : `format` (1), `example`, `from` et `to` (AAAA-MM-JJ : le jour de l'import, heure de Paris, et le quatorzième jour suivant), `items` triés par heure, assemblée puis identifiant. Chaque point : `id` stable (`an:<uid de la réunion>:<rang du point>` ou `an:<uid>`, `senat:<UID>:<AAAAMMJJHHMM>`, `pe:<séance>:<ordre>`), `chamber` (`an`, `senat`, `pe`), `start` et `end` (heure de Paris, `AAAA-MM-JJTHH:MM`), `kind` (`seance-publique`, `commission`, `autre`), `body` (commission), `title`, `pointKind`, `detail` (2 000 caractères au plus), `dossier` (`an-dossier:DLR5L17N…`) et `dossierUrl`, `status` (`confirme`, `previsionnel`, `annule`, absent quand la source ne dit rien), `url` (page officielle de l'ordre du jour). Jamais de participant, d'organisateur, de contact ni de lieu. Lecture stricte sur le format, tolérante sur les champs inconnus ; un paquet illisible est ignoré. Modèles Kotlin : `core/voir/parlement/ParliamentWeek.kt` ; détail dans `docs/integration/voir-semaine.md`.

## 4 decies. Signature de la plateforme : certificats, révocations, liste de l'équipe (D-129)

Contrat : `docs/integration/service-signature.md` (version 1.3 du 8 novembre 2026). Modèles Kotlin communs aux applications, au serveur et au service de signature : `core/platform/` (`KeyCertificate`, `TeamList`, `PasskeyFingerprint`, `PlatformTrust`, `SigningUse`, `UrnClosures`, `ApprovalChallenge`, `SigningProtocol`, `RootRequests`, `RootRequestQr`).

**Clé racine.** Clé secp256k1 de la plateforme, sur le téléphone de la propriétaire (option A du contrat). Elle ne signe que les deux types ci-dessous : un contenu signé par la racine n'est jamais un contenu de la plateforme. Sa clé publique est la seule constante de confiance (`PlatformRoot.PUBLIC_KEY`) ; elle reste vide tant que la racine n'existe pas, et rien n'est alors reconnu comme contenu de la plateforme (jamais « tout »). La préproduction a sa propre racine, qui ne certifie jamais une clé de la production, et inversement.

**Numéros.** Vérifiés le 7 novembre 2026 dans le tableau « Event Kinds » du README du dépôt officiel des NIP (github.com/nostr-protocol/nips) : aucune NIP n'utilise 37240 ni 37241, ni aucun type de 37000 à 37515 (les plus proches : 35128, NIP-5A ; 37516 et 37517, NIP-CC).

### Certificat d'une clé de travail (type 37240, adressable)

Signé par la racine, `content` vide.

| Étiquette | Contenu | Nombre |
|---|---|---|
| `d` | Clé publique de la clé de travail, hexadécimal minuscule (jamais la racine) | Une |
| `ppf-key-use` | Un usage : `editorial.comprendre`, `editorial.voir`, `revendications.status`, `agir.organisations`, `decider.pacte`, `archives.timestamps`, `opendata.index`, `decider.urn_closure`, `groups.takeover` | Une par usage ; un usage inconnu est ignoré par les applications ; le service de signature n'accepte un certificat `active` que s'il nomme exactement l'usage de la clé, une seule fois |
| `ppf-not-before` | Début de la validité, secondes depuis 1970, en chiffres | Une |
| `ppf-not-after` | Fin de la validité (exclue), 90 jours au plus après le début | Une |
| `ppf-key-status` | `["ppf-key-status","active"]`, ou `["ppf-key-status","revoquee","<date d'effet en secondes>"]` | Une |
| `alt` | Texte montré par les clients Nostr qui ne connaissent pas ce type (NIP-31) | Facultative |

- **Révocation** : le même certificat republié (même `d`) avec le statut `revoquee` ; les contenus datés (`created_at`) de la date d'effet ou après ne sont plus reconnus ; sans date d'effet, plus aucun contenu de cette clé ne l'est.
- **Pour l'usage et la validité, la version la plus récente l'emporte** (`created_at` le plus grand, à égalité le plus petit `id`), comme pour tout événement adressable.
- **Les révocations sont définitives** (8 novembre 2026) : une fois reçue, une révocation signée par la racine est gardée quel que soit l'ordre d'arrivée des événements, même si elle est plus ancienne qu'un certificat `active` déjà reçu ; si plusieurs révocations existent, la date d'effet la plus ancienne l'emporte (sans date : depuis le début ; à égalité, le plus petit `id`) ; un certificat `active` plus récent ne rend jamais confiance à la clé. Les applications gardent donc, pour chaque clé, le dernier certificat **et** la révocation retenue (`PlatformTrust.events`) ; le service les sert ensemble (`GET /v1/certificates`).
- **Lecture qui échoue fermée** : statut inconnu, absent ou en double, dates illisibles ou en double, fin avant le début, validité de plus de 90 jours : la clé est tenue pour révoquée depuis le début, et cette révocation est elle aussi définitive.
- **Révocation de clôture** : au retrait d'une clé de travail, la racine signe une révocation à la date `last_signed_at + 1` (donnée par `GET /v1/keys` : la plus grande des dates de signature et des `created_at` de ce que la clé a signé) ; tout ce que la clé a signé reste valide, rien de ce qu'une copie volée signerait ensuite ne l'est.

Un événement est un **contenu valide de la plateforme pour un usage** (`PlatformTrust.check`) si sa signature est authentique, si sa clé n'est pas la racine, si son type est l'un de ceux de l'usage et s'il a la **forme de l'usage** (`SigningUse.matches`, colonne « Forme commune » ci-dessous), si le dernier certificat de sa clé signé par la racine nomme cet usage, si son `created_at` est dans la validité (début compris, fin exclue) et avant la date d'effet de toute révocation reçue. La forme commune distingue les usages d'un même type : une clé certifiée pour un usage ne valide jamais le contenu d'un autre usage, même si elle est volée ; seuls les deux espaces éditoriaux partagent une forme, et leurs clés les distinguent.

| Usage | Types | Forme commune (applications et service) | Accords | Forme exigée par le service de signature (version 1) |
|---|---|---|---|---|
| `editorial.comprendre`, `editorial.voir` | 30023 | Aucun `ppf-type` d'un autre usage (`organisation`, `pacte`, `engagement`, `petition`, `proposition-finale`) | Un ; deux pour la double validation, que le service exige lui-même pour les contenus de M17 de `editorial.voir` (règle de forme, `docs/integration/service-signature.md`, section 5) | `d`, `title` et `ppf-origin` (`human` ou `ai-assisted`), une fois chacune ; `ppf-type` au plus une fois, jamais `organisation`, `pacte`, `engagement`, `petition` ni `proposition-finale` (types d'autres usages) |
| `agir.organisations` | 30023 | Exactement un `ppf-type` = `organisation` | Un ; deux sur demande | `d` (1 à 64 caractères `a-z0-9._~-`), `title`, `ppf-type` = `organisation`, au plus un `p` hexadécimal, `ppf-org-status` = `verifiee` ou `revoquee` s'il est présent |
| `decider.pacte` | 30023 | Exactement un `ppf-type` : `pacte`, `engagement`, `petition` ou `proposition-finale` | Un ; deux sur demande | `d`, `title`, `ppf-origin`, `ppf-type` = `pacte`, `engagement`, `petition` (pétition officielle relayée, avec le lien vers le site officiel) ou `proposition-finale` (texte final d'une délibération) |
| `revendications.status` | 1985 | Exactement un `L` = `ppf-status` | Un ; deux sur demande | Exactement `["L","ppf-status"]`, `["l","<statut>","ppf-status"]` (statuts de la section 4 bis) et un `a` vers une revendication `30023:<clé>:<d>`, aucune autre étiquette |
| `archives.timestamps` | 1040 | Le type suffit | Aucun | Exactement un `e` (64 caractères hexadécimaux : l'empreinte horodatée) et au plus un `k` (type, en chiffres) ; `content` = la preuve `.ots` en base64 canonique, 8 Kio au plus une fois décodée, qui commence par l'en-tête OpenTimestamps (`\x00OpenTimestamps\x00\x00Proof\x00` puis `bf89e2e884e89294`), la version majeure 1, l'opération SHA-256 du fichier (`0x08`) et les 32 octets de l'empreinte, égaux à la valeur de `e`. **Aucun autre format de preuve n'est accepté pour l'instant** (RFC 3161 compris : un jeton RFC 3161 n'entre pas dans un événement 1040 de NIP-03 ; s'il en faut un, ce sera un autre type et une modification du contrat) |
| `opendata.index` | 30078 | Exactement `d` = `ppf:parlement-index` | Aucun | Exactement `["d","ppf:parlement-index"]` (section 4 octies) ; `content` = un objet JSON |
| `decider.urn_closure` | 30078 | Exactement un `d` qui commence par `ppf:urne-cloture:` | Aucun | Exactement `d` = `ppf:urne-cloture:<n>`, `ppf-urne` = `<n>` et `ppf-closing-sha256` = l'empreinte SHA-256 du document de clôture (`GET /api/v1/urnes/{n}/closing`) ; `content` = un objet JSON ; **jamais une seconde clôture pour le même `d`** |
| `groups.takeover` (D-144) | 9000 | Toute la forme : exactement un `h` (identifiant de salon valide), exactement un `p` = `["p","<clé>","admin"]`, aucune autre étiquette, `content` = le motif, non vide, 500 caractères au plus | Un, d'un autre membre que l'auteur, toujours nommé (D-142, D-144) | La même forme (codes `kind_not_allowed`, `tag_not_allowed`, `missing_tag`, `bad_tag`, `bad_content`) ; la clé nommée n'est jamais une clé de la plateforme (clé de travail du service ou racine) |

Les formes des trois usages automatiques sont celles de la version 1 du contrat : « Décider » les confirme avant de brancher l'archivage horodaté et la clôture des urnes, et toute modification est une modification du contrat (section 4). Pour tous les usages : 64 Kio au plus (forme canonique), 1000 étiquettes au plus, `created_at` au plus 5 minutes dans le futur et au plus 8 jours dans le passé (1 jour pour un usage automatique). **La signature prouve que la plateforme a dit le contenu, pas qu'il est vrai** : l'index des données ouvertes et les clôtures d'urnes portent un JSON choisi par le serveur sans relecture humaine, et les applications vérifient tout ce qui peut l'être (empreintes des paquets, empreinte du document de clôture, recomptage quand la méthode le permet).

### Clôture d'une urne : la première l'emporte (pour « Décider »)

Exception à la règle des événements adressables : pour un même `d` = `ppf:urne-cloture:<n>`, l'application garde la **première** clôture signée par la plateforme (le plus petit `created_at`, à égalité le plus petit `id`), jamais la plus récente, et montre toute autre clôture signée par la plateforme pour le même `d` comme un **conflit** (« Deux clôtures signées existent pour cette urne : la première est retenue »). Une clôture plus récente ne remplace jamais la première, qu'elle vienne de la même clé ou de la clé suivante (autre adresse). Code commun : `UrnClosures.choose(événements, confiance)` rend, pour chaque `d`, la clôture retenue et la liste des conflits ; seuls comptent les événements que `PlatformTrust` accepte pour `decider.urn_closure`. Le service de signature, de son côté, refuse définitivement une seconde clôture pour le même `d` (`urn_already_closed`). Le stockage local et le serveur gardent donc **toutes** les clôtures reçues pour un `d` (pas de remplacement par `EventReplacement` pour ce type et ce préfixe), à brancher par « Décider ».

### Reprise d'un salon resté sans administrateur (usage `groups.takeover`, D-144)

Quand le seul administrateur d'un salon public a été déclaré compromis, l'équipe peut nommer un administrateur, par une action à deux (conception `docs/integration/salons-reprise.md`). La trace est publique et vérifiable : un **put-user de NIP-29 (type 9000)** signé par la clé de travail certifiée pour `groups.takeover`, de la forme exacte du put-user des salons (`RoomModeration.putUser`), le motif en plus :

```json
{"kind":9000,"pubkey":"<clé de travail groups.takeover>","tags":[["h","collectif-exemple"],["p","<clé nommée>","admin"]],"content":"[EXEMPLE] Le seul administrateur a été déclaré compromis ; le modérateur en place reprend le salon."}
```

- Étiquettes : exactement un `h` (l'identifiant du salon, 1 à 64 caractères `a-z0-9._~-`) et exactement un `p` à trois éléments, la clé nommée en 64 caractères hexadécimaux minuscules et le rôle `admin` (jamais `moderator`, jamais sans rôle) ; aucune autre étiquette (le put-user des salons n'en ajoute aucune).
- `content` : le motif, montré publiquement dans le journal du salon, non vide, 500 caractères au plus, sans donnée personnelle (règle de la file `groups.orphans`).
- La clé nommée n'est jamais une clé de la plateforme : la clé de la plateforme ne reçoit jamais de rôle.
- Les applications reconnaissent la nomination comme celle de l'équipe quand `PlatformTrust.check(événement, SigningUse.GROUPS_TAKEOVER)` l'accepte, et l'affichent avec la mention « par l'équipe de PPF » et son motif. Le serveur ne la publie que si le salon n'a toujours aucun administrateur (`409 room_has_admin`).
- Code commun : `GroupTakeover.breach` (la forme et ses codes de refus, la même dans les applications, le serveur et le service de signature), `GroupTakeover.unsigned` (construit l'événement non signé), `GroupTakeover.target` (la clé nommée).

### Liste de l'équipe (type 37241, adressable)

Signée par la racine, `d` = `ppf-equipe`, `content` vide. La plus récente l'emporte ; un membre absent de la dernière liste ne peut plus rien approuver, et ses approbations déjà données ne comptent plus.

| Étiquette | Champs (positionnels) |
|---|---|
| `ppf-not-after` | Fin de validité de la liste (exclue), secondes depuis 1970, au plus 90 jours après son `created_at` (comme un certificat, pour que la propriétaire signe tout en une seule fois) ; une seule |
| `ppf-member` | Identifiant du compte du back-office (1 à 64 caractères `A-Za-z0-9._-`) ; date à partir de laquelle ses accords comptent (secondes) ; clé publique Nostr reliée au compte (hexadécimal) ou champ vide (ou absent) |
| `ppf-member-use` | Identifiant du compte ; un usage qu'il peut approuver (une étiquette par usage) |
| `ppf-credential` | Identifiant du compte ; identifiant de sa clé d'accès WebAuthn ; clé publique COSE de cette clé ; les deux en base64url canonique sans remplissage (une étiquette par clé d'accès) |
| `alt` | Texte montré par les clients Nostr (NIP-31) |

Lecture qui échoue fermée (8 novembre 2026) : une liste sans `ppf-not-after`, avec une fin illisible, en double, avant sa date ou à plus de 90 jours, ou échue, ne permet **aucune** approbation (`team_list_expired`) ; un compte décrit deux fois, dont une ligne `ppf-member` est illisible ou a moins de trois champs, est écarté ; un identifiant de clé d'accès ou une clé COSE qui n'est pas en base64url **canonique** (décoder puis encoder de nouveau doit redonner exactement le même texte : ni `=`, ni bits de fin non nuls) est ignoré ; un identifiant de clé d'accès listé deux fois (comparé sur ses octets) est écarté de tous les comptes ; une **clé COSE listée deux fois**, par le même compte ou par deux comptes, écarte **tous les comptes qui la listent**. Les clés de sécurité physiques des super-administrateurs n'y figurent pas : elles ne servent pas à publier.

**Empreinte d'une clé d'accès** (`PasskeyFingerprint.of`, `TeamCredential.fingerprint`) : les 8 premiers octets du SHA-256 de la clé COSE, en hexadécimal minuscule par groupes de 4 caractères (exemple : la clé de trois octets `abc` donne `ba78 16bf 8f01 cfea`). Montrée par l'écran d'inscription du back-office et par le téléphone de la propriétaire avant de signer la liste.

### Demande pour la racine (D-141)

Les événements **non signés** que la racine doit signer, préparés par le back-office et gardés 24 heures par le service de signature pour le téléphone de la propriétaire (contrat, section 5). Dépôt : `POST /v1/root-requests` (API interne), corps `{"events":[<événement non signé>, …]}`, chaque événement au format NIP-01 sans `id` ni `sig` (`pubkey`, `created_at`, `kind`, `tags`, `content`), de 1 à 100, 512 Kio au plus. Lecture par le téléphone : `GET /racine/demandes/{id}` (adresse d'approbation), réponse `{"id","created_at","expires_at","sha256","events":[…]}`.

- **Identifiant** : 128 bits aléatoires, 32 caractères hexadécimaux minuscules.
- **Empreinte** (`sha256`, `RootRequests.sha256`) : SHA-256, en hexadécimal minuscule, du texte `[` + les sérialisations canoniques NIP-01 des événements (`[0,"<pubkey>",<created_at>,<kind>,<tags>,"<content>"]`, celles dont le SHA-256 est l'identifiant de chaque événement), dans l'ordre, séparées par des virgules, sans espace + `]`. Elle lie chaque événement et leur ordre : le téléphone la recalcule sur ce qu'il a lu et refuse une demande dont l'empreinte n'est pas celle du code QR.
- **Événements acceptés** (`RootRequests.read` et `RootRequests.check`, lecture qui échoue fermée) : signés par la racine (`pubkey`), `content` vide, datés d'au plus 5 minutes dans le futur et d'au plus 24 heures dans le passé ; un certificat (type 37240, `ppf-key-status` = `active`) ou une révocation (même type, `["ppf-key-status","revoquee","<date d'effet>"]`, la date toujours présente) d'une clé connue du service, avec les seules étiquettes `d`, `ppf-key-use` (une seule, l'usage de la clé), `ppf-not-before`, `ppf-not-after` (90 jours au plus), `ppf-key-status` et `alt` ; une liste de l'équipe (type 37241, `d` = `ppf-equipe`, `ppf-not-after` au plus 90 jours après sa date) avec les seules étiquettes `d`, `ppf-not-after`, `ppf-member` (quatre champs), `ppf-member-use` (un usage humain), `ppf-credential` (quatre champs) et `alt`, dont la lecture de `TeamList` garde chaque membre et chaque clé d'accès ; jamais deux événements de même adresse. Codes de refus dans le contrat, section 5.

### Code QR d'une demande pour la racine (D-141)

Texte : `PPF-RACINE:1:<environnement>:<identifiant>:<empreinte>`, par exemple `PPF-RACINE:1:preproduction:0123456789abcdef0123456789abcdef:<64 caractères hexadécimaux>`. `PPF-RACINE` puis la version du format (`1`), l'environnement (`production`, `preproduction` ou `development`), l'identifiant de la demande et son empreinte, séparés par `:` ; rien d'autre (`RootRequestQr.parse` refuse tout autre texte). Le téléphone choisit l'adresse d'approbation **qu'il connaît** pour cet environnement (jamais une adresse venue du code), y lit la demande et compare son empreinte. Dessiné par le back-office en SVG (ZXing core, correction d'erreur M, noir sur blanc, marge de 4 modules, aucun style en ligne), avec à côté le texte et l'empreinte par groupes de 4 caractères pour la comparer ou la recopier.

### Défi d'un accord

Le défi WebAuthn qu'un membre signe pour approuver la signature d'un événement est SHA-256 du texte `ppf-approval-v1`, saut de ligne, usage, saut de ligne, identifiant hexadécimal de l'événement non signé (`ApprovalChallenge`). Exemple : l'usage `editorial.voir` et l'identifiant fait de 64 fois `a` donnent `6191c603b63bb16d1acb87d97834ad0872576eac06bb6027bd13929c38674f9a`. Depuis la version 1.2 du contrat, ce défi est donné au navigateur par le **service de signature lui-même**, sur sa propre page d'approbation (`<PPF_SIGNER_APPROVAL_ORIGIN>/approbation/<usage>/<id>`), jamais par le serveur principal. Le service vérifie l'assertion avec la clé COSE de la liste de l'équipe (jamais avec une clé envoyée dans la requête), son **origine d'approbation seulement** (une assertion faite sur le back-office est refusée), l'identifiant de partie de confiance des clés du back-office (`PPF_SIGNER_RP_ID`) et la vérification de la personne. L'auteur nommé d'un brouillon n'approuve jamais son propre contenu, et un brouillon éditorial nomme toujours son auteur (D-142).

### API interne et pages d'approbation du service de signature

Hors API publique. API interne : port 8090 de son conteneur, joignable seulement par le serveur, qui présente `Authorization: Bearer <jeton>` (fichier secret partagé) ; brouillons (`POST /v1/drafts`, `GET /v1/drafts/{usage}/{id}`), signature (`POST /v1/sign`, qui refuse tout corps portant encore une approbation), certificats, liste, journal. Pages d'approbation : port 8091, sur leur propre adresse, servies et vérifiées par le service ; elles reçoivent aussi directement de l'application de la propriétaire les certificats, révocations et listes signés (`POST /racine/certificats`, `POST /racine/liste-equipe`). Depuis la version 1.3 : demandes pour la racine (`POST /v1/root-requests` sur l'API interne, `GET /racine/demandes/{id}` sur les pages d'approbation). Requêtes et réponses en JSON (`core/platform/SigningProtocol.kt`) ; détail dans le contrat, section 5.

## 4 undecies. Clé de secours et compte compromis (S-146, D-134)

Conception complète : `docs/integration/compte-compromis.md`. Code commun : `core/identity/AccountRecovery.kt` (constructeurs, lecture et vérifications partagées par les appareils et le serveur) ; serveur : `server/accounts/CompromisedAccounts.kt`.

**Engagement** (type `1776`, forme du brouillon NIP-41, demande de fusion n° 829 non adoptée), signé par la clé du compte à sa création, contenu vide :

| Étiquette | Valeur |
|---|---|
| `p` | Clé publique de secours (hexadécimal), exactement une, différente de la clé du compte |
| `alt` | `pubkey whitelisting event` |
| `ppf-recovery` | `1` (version du mécanisme), exactement une |

Seul le **premier** engagement reçu par le serveur pour une clé compte ; un autre est refusé (`409 recovery_already_set`). Quand l'horodatage OpenTimestamps des engagements sera branché (service d'archives de Décider), le plus ancien selon sa preuve fera foi.

**Avis de compromission** (type `1777`), signé par **la clé de secours** nommée par le premier engagement :

| Étiquette | Valeur |
|---|---|
| `p` | Clé compromise, exactement une |
| `e` | Identifiant de l'engagement `1776` de ce compte, exactement un |
| `proof` | Facultative, au plus une : identifiant de l'événement `1040` (NIP-03) qui porte la preuve d'horodatage de l'engagement |
| `alt` | `pubkey migration event` |
| `ppf-compromised-since` | Date en secondes depuis 1970, exactement une : au plus tôt 30 jours avant `created_at`, au plus tard `created_at` (D-134, décision 2) |
| `ppf-successor` | Facultative, au plus une : clé publique du nouveau compte, différente de la clé compromise et de la clé de secours. C'est une affirmation, jamais une preuve d'identité : un appareil ne suit jamais ce compte sans vérification en personne. |

L'avis est irréversible : un seul par compte (`409 already_compromised`), une clé ne succède qu'à un seul compte (`409 successor_taken`). Le serveur ne garde que les avis qu'il a acceptés : un avis de type `1777` servi par `GET /api/v1/events` est donc valide. Un appareil peut le revérifier lui-même : signature, lien avec l'engagement (`e`), signataire égal à la clé `p` de l'engagement, borne de `ppf-compromised-since`. Les événements de la clé compromise publiés avant l'avis restent servis tels quels ; ceux datés d'après `ppf-compromised-since` sont à marquer « suspects » par l'appareil, qui lit la date dans l'avis ou par `GET /api/v1/accounts/<clé>/status` (section 5). Ni l'engagement ni l'avis ne sont envoyés à un salon (pas d'étiquette `h`).

## 4 duodecies. Dossiers de contact, tickets et réclamations (M30, D-140)

Contrat : `docs/integration/contact-reclamations.md`. Code commun (Android, ordinateur, iOS, serveur) : `shared/core/.../core/contact/`. Tout échange avec l'équipe est un **dossier** ; son texte part chiffré de bout en bout vers la **boîte de l'équipe** (une clé dédiée, distincte des clés qui signent les contenus) ; le serveur ne garde que des enveloppes illisibles et les métadonnées du suivi.

### Numéro et code secret

- **Numéro** : `PPF-XXXXX-XXXXX`, 10 symboles aléatoires de la base 32 de Crockford (alphabet `0123456789ABCDEFGHJKMNPQRSTVWXYZ`, sans I, L, O ni U ; 50 bits), tirés par l'appareil, jamais un compteur. Cette forme affichée est la forme canonique : identifiant du dossier sur le serveur et entrée des dérivations. Une saisie est lue avec tolérance : majuscules ou minuscules, espaces et tirets ignorés, `O` lu `0`, `I` et `L` lus `1`, préfixe `PPF` facultatif (13 symboles avec lui, 10 sans). L'API n'accepte que la forme canonique.
- **Code secret** : 20 symboles de la même base (100 bits), montré une seule fois, en cinq groupes de quatre séparés par des tirets ; même lecture tolérante. Forme normalisée : les 20 symboles canoniques, en ASCII.

### Dérivations (HKDF-SHA-256, RFC 5869)

Sel `ppf-case-v1` (ASCII), matière : le code normalisé (ASCII).

| Sortie | `info` | Ce qu'en garde le serveur |
|---|---|---|
| Jeton d'accès, 32 octets, envoyé en `Authorization: Bearer <base64url sans remplissage, 43 caractères>` | `access PPF-XXXXX-XXXXX` | `access_hash` : SHA-256 du jeton, hexadécimal minuscule |
| Clé secrète du dossier, 32 octets | `key PPF-XXXXX-XXXXX <compteur>` : compteur décimal 0, puis 1, et ainsi de suite tant que les 32 octets ne sont pas une clé secrète secp256k1 valide (255 au plus) | `case_pubkey` : clé publique, x seule, hexadécimal minuscule |

La clé du dossier signe le sceau des messages de la personne et reçoit les réponses de l'équipe ; elle n'est reliée à aucun compte. Quand la personne relie son compte (contestation de modération, droits sur les données, droit de réponse), le sceau est signé par la clé de son compte : seule la boîte de l'équipe le voit, après déchiffrement.

### Messages `ppf-case`, version 1

Chaque message est une rumeur NIP-17 (kind 14, une étiquette `["p", "<destinataire>"]`) scellée puis enveloppée comme en section 4 ter, en une seule enveloppe, adressée à la boîte de l'équipe (messages de la personne) ou à la clé du dossier (réponses de l'équipe, dont le sceau est signé par la clé de la boîte). Le texte de la rumeur est un objet JSON :

| Champ | Type | Genre | Sens |
|---|---|---|---|
| `format` | texte | tous | toujours `ppf-case` |
| `version` | entier | tous | `1` ; un lecteur refuse un autre format ou une version qu'il ne connaît pas |
| `case` | texte | tous | numéro du dossier, forme canonique |
| `kind` | texte | tous | `opening` (premier message), `message` (suivi de la personne), `reply` (réponse de l'équipe), `status` (changement de statut expliqué) |
| `text` | texte | tous | 1 à 20 000 caractères |
| `type` | texte | `opening` | `ticket`, `contact` ou `claim` |
| `subtype` | texte | `opening` d'un ticket | `bug`, `suggestion`, `report`, `verification` (demande de vérification d'une rumeur pour l'équipe de « Comprendre », CO-18, D-143 : `subject` est l'affirmation telle qu'elle a été vue, `text` dit où, quand et ce qui la rend douteuse, `content` facultatif désigne une vérification proche ; jamais de compte relié) |
| `category` | texte | `opening` d'un contact | `citizen`, `association`, `union`, `journalist`, `elected`, `institution`, `company`, `other` |
| `motif` | texte | `opening` d'une réclamation | `moderation_decision`, `data_rights`, `right_of_reply`, `funds`, `team_member`, `other` |
| `subject` | texte | `opening` | 1 à 200 caractères |
| `technical` | texte, facultatif | `opening` | rapport technique joint avec l'accord de la personne (S-101), 16 000 caractères au plus |
| `content` | texte, facultatif | `opening` | adresse stable du contenu concerné, 300 caractères au plus |
| `decision` | objet, facultatif | `opening` d'une contestation de modération | `{"id": "<identifiant de la décision>", "at": <secondes depuis 1970>}` |
| `declared_identity` | texte, facultatif | `opening` d'un droit de réponse ou de droits sur les données | ce que la personne veut bien dire d'elle, 2 000 caractères au plus |
| `motives` | texte, facultatif | `reply` | motifs de la décision sur une contestation (DSA, article 17), 4 000 caractères au plus |
| `automated` | booléen, facultatif | `reply` | un outil automatisé est-il intervenu dans la décision |
| `status` | texte | `status` | nouveau statut : `received`, `in_progress`, `answered`, `awaiting_you`, `closed` |
| `deadline_at` | entier, facultatif | `status` | nouvelle échéance (secondes), après une prolongation motivée |

Un champ facultatif absent est omis (jamais `null`) ; un champ inconnu de la version 1 est ignoré ; un champ d'un autre genre rend le message invalide. Les réponses ne sont jamais modifiées : une correction est une nouvelle réponse. Exemple :

```json
{"format":"ppf-case","version":1,"case":"PPF-ABCDE-12345","kind":"opening","text":"[EXEMPLE] Mon commentaire a été masqué sans raison.","type":"claim","motif":"moderation_decision","subject":"[EXEMPLE] Contestation","decision":{"id":"decision-exemple","at":1780000000}}
```

L'application n'accepte une réponse que si l'auteur du sceau est la clé de la boîte **intégrée à l'application** pour son environnement (`ContactInbox`, jamais une clé reçue du serveur), si `case` est le numéro du dossier, et si le genre est `reply` ou `status`.

### Enveloppes : contrôles du serveur

Une enveloppe (kind 1059) est acceptée si : exactement une étiquette `p`, égale à la clé attendue (pour les messages de la personne, la boîte de l'équipe de l'environnement, `PPF_CONTACT_INBOX_KEY`), au plus une étiquette `nonce` et aucune autre ; 96 Kio de JSON au plus ; `created_at` entre 3 jours dans le passé et 10 minutes dans le futur ; identifiant et signature valides. Pour la **création** d'un dossier, une preuve de travail NIP-13 d'au moins `PPF_CASE_POW_BITS` bits (16 par défaut) : l'identifiant commence par autant de bits nuls, et l'étiquette `["nonce", "<compteur sur 16 chiffres>", "<cible>"]` annonce une cible au moins égale (un événement chanceux, miné pour une cible plus basse, ne compte pas). Le calcul repasse sur toute l'enveloppe à chaque essai (environ 65 000 essais en moyenne pour 16 bits) : l'application le fait hors du fil de l'interface.

### Échéances

Calculées à la réception, en heure de Paris, à la même heure (la lecture la plus stricte pour l'équipe), le jour borné à la fin d'un mois plus court :

| Dossier | Échéance | Nature |
|---|---|---|
| Réclamation `data_rights` | 1 mois (RGPD, article 12, paragraphe 3) ; 3 mois après une prolongation, possible une fois et seulement pendant le premier mois, avec un motif | légale |
| Réclamation `right_of_reply` | 3 jours (LCEN, article 1-1, III) | légale |
| Réclamation `moderation_decision` | 15 jours ; la réclamation n'est acceptée que jusqu'à 6 mois après la décision (DSA, article 20, appliqué par choix) | objectif interne |
| Contact | 15 jours | objectif interne |
| Réclamation `funds`, `team_member` ou `other` | 30 jours | objectif interne |
| Ticket `verification` (demande de vérification, CO-18, D-143) | 15 jours | objectif interne |
| Ticket (bug, suggestion, signalement) | aucune | |

Les objectifs internes se règlent dans la configuration privée du serveur (`PPF_CASE_GOAL_*_DAYS`) ; les délais légaux, jamais.

### Sur le serveur : migration Flyway `V20__contact_cases.sql`

- `contact_case` : numéro (clé), type, sous-type, catégorie ou motif, statut, priorité (`normal`, `high`), membre assigné, dates de réception, d'échéance (et sa nature), de prolongation (et son motif), de la décision contestée, auteur de la décision et membre mis en cause (comptes de l'équipe, remplis par l'équipe), clôture, archive juridique (motif, date de réexamen, date de l'alerte), anonymisation, `access_hash`, `case_pubkey`, dernière activité. Jamais d'adresse IP, d'e-mail, de téléphone, d'identifiant d'appareil ni de compte de la personne.
- `contact_envelope` : identifiant de l'enveloppe (clé), ordre de réception, numéro du dossier, sens (`in` vers la boîte, `out` vers la clé du dossier), JSON de l'enveloppe, date de réception, membre auteur d'une réponse. Jamais modifiée (un déclencheur l'interdit, et le rôle restreint du serveur n'a pas le droit `UPDATE`).
- `contact_legal_hold_request` : une demande d'archive juridique, ou de sa levée, qui attend une deuxième personne (7 jours au plus).

## 4 terdecies. Solidarité d'« Agir » : caisses et missions (M35, D-085)

Contenus éditoriaux publics (type 30023), publiés seulement par une clé éditoriale et lus seulement s'ils sont signés par une clé de confiance. Détail et raisons : `docs/integration/agir-solidarite.md`. Le serveur les accepte comme tout 30023 éditorial (il refuse tout 30023 non éditorial qui n'est pas un appel). Paquet de l'application : `solidarite.json`.

### Caisse de solidarité (`ppf-type` = `caisse`)

| Étiquette | Obligatoire | Contenu |
|---|---|---|
| `d` | oui | identifiant stable, 1 à 64 caractères `a-z0-9._~-` |
| `title` | oui | nom de la caisse, 1 à 140 caractères ([EXEMPLE] pour un exemple) |
| `summary` | oui | résumé |
| `published_at` | oui | première publication, secondes depuis 1970 |
| `ppf-type` | oui | `caisse` |
| `ppf-fund-type` | oui | `greve` (caisse de grève), `juridique` (solidarité juridique : frais d'avocat, amendes, soutien aux personnes poursuivies), `autre` ; une valeur inconnue est lue `autre` |
| `ppf-territory` | oui | commune, département ou `France`, écrit « Commune (dd) » comme l'annuaire |
| `ppf-beneficiary` | oui | à qui elle sert, en clair (« Grévistes des transports urbains de Lille ») ; même nom d'étiquette que la collecte des appels (AP-10) |
| `ppf-verified` | oui | date `AAAA-MM-JJ` à laquelle l'équipe a vérifié la caisse (la page de dons appartient bien à celui qui la gère) |
| `ppf-no-party` | oui | `oui` : l'équipe a vérifié que la caisse ne sert ni un candidat ni un parti (point d'attention n° 12, D-039) ; sans cette valeur, la fiche est écartée |
| `ppf-manager` | l'un des deux | nom de celui qui gère la caisse, en clair |
| `a` | l'un des deux | adresse (`30023:<clé>:<d>`) de la fiche de l'annuaire de l'organisation qui gère la caisse |
| `r` | pour une caisse ouverte | la page de dons de la caisse : seulement `https://`, nom d'hôte ASCII, sans partie « utilisateur@ » ; la première adresse valable est la seule retenue |
| `ppf-sector` | non | secteur (« Transports », « Éducation ») |
| `ppf-strike` | non | la grève ou le mouvement soutenu |
| `ppf-fund-status` | non | `ouverte` (défaut, absente), `close` (la caisse ne reçoit plus de dons), `retiree` (l'équipe a retiré la fiche) ; une valeur inconnue est lue `retiree` : elle n'étend jamais la confiance |
| `ppf-origin` | non | `human` ou `ai-assisted`, affichée |
| `g` | non | géohash placé par l'équipe elle-même |

`content` : présentation en Markdown simple (8 000 caractères au plus), sans lien cliquable (le rendu Markdown commun n'ouvre aucun lien).

**Pourquoi un type à part plutôt qu'une fiche d'organisation de type « caisse »** : une caisse n'est pas une organisation, elle est gérée par une organisation ; elle a ses propres champs (bénéficiaires, grève, page de dons, engagement « ni candidat ni parti »). Surtout, une fiche d'organisation qui porte une clé `p` **vérifie** cette clé (`VerifiedOrganisations`) : réutiliser ce format pour les caisses mélangerait deux règles de confiance, et une caisse risquerait d'apparaître dans l'annuaire ou de rendre « vérifiée » la clé de son gestionnaire. Avec un type à part, rien ne change pour l'annuaire, l'agenda ni les appels.

**Qui la gère** : le gestionnaire est désigné par l'adresse de sa fiche dans l'annuaire (`a`), retrouvée sur l'appareil parmi les fiches de confiance (à défaut de l'adresse exacte, par son identifiant `d`, par exemple après une rotation de la clé éditoriale). L'écran dit en mots l'un des trois états : « organisation vérifiée par PPF », « vérification retirée par PPF », ou « n'est pas dans l'annuaire de PPF » (nom seul, `ppf-manager`).

### Mission de bénévolat (`ppf-type` = `mission`)

| Étiquette | Obligatoire | Contenu |
|---|---|---|
| `d`, `title`, `summary`, `published_at`, `ppf-type` | oui | comme ci-dessus, `ppf-type` = `mission` |
| `ppf-skill` | oui, une ou plusieurs | `juriste`, `traduction`, `developpement`, `graphisme`, `verification`, `moderation`, `accueil`, `autre` ; une valeur inconnue est lue `autre` |
| `ppf-territory` | oui | territoire, `France` pour une mission à distance |
| `ppf-remote` | l'un des deux | `oui` : la mission se fait à distance (même valeur que les appels « Chercher des bénévoles ») |
| `location` | l'un des deux | lieu en clair, jamais l'adresse d'une personne |
| `ppf-commitment` | non | temps demandé, en clair (« Deux heures par semaine ») |
| `ppf-people` | non | nombre de personnes recherchées, entier positif |
| `ppf-deadline` | non | date limite, secondes depuis 1970 |
| `ppf-mission-status` | non | `ouverte` (défaut, absente), `pourvue`, `close` ; une valeur inconnue est lue `close` |
| `ppf-origin` | non | comme ci-dessus |

`content` : description de la mission en Markdown simple.

## 4 quaterdecies. Collectifs d'« Agir » (M24, étape 1, D-087)

Un collectif **est** un salon (NIP-29, section 5 et `docs/integration/salons-roles.md`) dont la description (type 39000, signée par son fondateur) porte un marqueur et quelques étiquettes en plus. Tout le reste vient du salon : identifiant `d`, `name`, `about`, `ppf-territory`, `ppf-charter` = `1.0`, refus des doublons et garde-fous de la création (D-028, D-132), rôles et modération (D-131), fil de messages (le salon général du collectif), annuaire `GET /api/v1/groups`. Règles communes à l'application et au serveur : `shared/core/.../core/agir/collectives/Collective.kt` (`CollectiveFormat`) ; détail et raisons : `docs/integration/agir-collectifs.md`.

| Étiquette | Obligatoire | Contenu |
|---|---|---|
| `ppf-collective` | oui | `1` : marqueur et version du format ; une seule |
| `ppf-scope` | oui | portée : `national`, `regional`, `departemental`, `local`, `quartier` ou `etablissement` ; une seule |
| `ppf-collective-type` | oui | `collectif`, `club`, `comite`, `assemblee`, `reseau` ou `autre` ; une seule ; une valeur inconnue est lue `autre` |
| `t` | non, 5 au plus | un thème : minuscules, espaces intérieurs réduits à un seul, sans `#` en tête, 1 à 40 caractères, jamais deux fois le même |
| `l` | non | langue, code ISO 639-1 de deux lettres minuscules ; absente, `fr` |
| `ppf-territory-code` | non | code du référentiel des territoires (section 4 nonies), écrit exactement comme le référentiel l'écrit (`com:69123`, `dep:2A`) ; seulement quand le fondateur a choisi un territoire proposé, jamais deviné ; sert à « près de chez moi », calculé sur l'appareil |
| `ppf-internal-charter` | non | charte interne du collectif, publique, 3000 caractères au plus ; une seule, jamais vide |
| `ppf-visibility` | non | `public` (absente, de même) ; seule valeur acceptée à l'étape 1. Réservées pour plus tard, refusées aujourd'hui : `prive`, `secret` (salons chiffrés de bout en bout) |
| `ppf-join` | non | `open` (absente, de même) ; seule valeur acceptée à l'étape 1. Réservées pour plus tard, refusées aujourd'hui : `request`, `invitation` (liste des membres, point d'attention n° 26) |

**Fondateur** : l'auteur de la description, premier administrateur (D-131), publiquement relié au collectif. Seul lui republie la description (`409 group_taken` pour une autre clé, `403 not_allowed` s'il a rendu son rôle d'administrateur). **Ne changent jamais** une fois le collectif créé : `ppf-collective`, `ppf-scope`, `ppf-territory-code`, `ppf-territory`, `ppf-charter`, `ppf-visibility`, `ppf-join` (`409 collective_immutable`). Un salon ordinaire ne devient pas un collectif par une nouvelle version, ni un collectif un salon ordinaire (la reprise d'un salon existant viendra avec `docs/integration/salons-reprise.md`). Les autres administrateurs changent le nom et la présentation par `edit-metadata` (9002), comme pour tout salon.

**Création** : réservée à un compte de personne (pas un compte de collectif, D-133), non déclaré compromis pour cet événement (S-146) et **validé en personne** (D-112 : niveau `verifie`, ou `elu` pour un élu certifié, rencontré lui aussi) ; sinon `403 collective_needs_verified` (ou `403 account_compromised`). Sans le stockage des urnes sur le serveur, aucun collectif n'est créé. Aucune limite au nombre de collectifs par personne (les garde-fous de D-132 sur la création de salons s'appliquent).

**Codes d'erreur** (`400`) : `collective_bad_marker`, `collective_bad_scope`, `collective_bad_type`, `collective_too_many_themes`, `collective_bad_theme`, `collective_bad_language`, `collective_bad_territory_code`, `collective_bad_internal_charter`, `collective_charter_too_long`, `collective_visibility_unsupported`, `collective_join_unsupported`.

**Au nom d'un collectif** : une mobilisation (31923) ou un appel (30023, `ppf-type` = `appel`) peut porter `["ppf-collective", "<identifiant du salon>"]` (une seule, identifiant de salon valide, sinon `400 missing_field` avec le message `ppf-collective`). Le serveur l'accepte seulement de son fondateur ou d'une clé qui détient `admin` ou `moderator` dans le salon au moment où il le reçoit (`403 collective_role_required`) ; une étiquette qui ne désigne aucun collectif répond `404 collective_not_found`. Les règles habituelles d'« Agir » s'appliquent ensuite (relecture, contenus retenus). Un auteur qui a perdu son rôle peut encore annuler ou clore ce qu'il a publié. Les événements et appels publics rejoignent l'agenda, la carte et le mur communs. Ceux réservés aux membres attendent les salons chiffrés.

**Sur l'appareil seulement** : rejoindre un collectif, c'est rejoindre son salon (table locale `group_membership`, rien n'est publié, le serveur ne connaît aucun membre) ; le nombre de membres n'est donc pas affiché. La recherche, les filtres et « près de chez moi » (commune choisie dans « Mes élus », puis les territoires qui la contiennent) ne quittent jamais l'appareil.

## 4 quindecies. Minuteur « Sans nouvelles de moi » d'« Agir » (AG-55, D-088)

Messages privés entre le compte de la personne qui arme un minuteur et chacun des destinataires qu'elle a choisis. Ils ne voyagent jamais en clair : chaque message est une **rumeur** (NIP-59) de type **8593**, scellée (type 13) par le compte de la personne pour **un** destinataire, puis emballée (type 1059) par une clé jetable, exactement comme un message privé (section 4 ter). Le serveur ne reçoit que l'enveloppe : il ne voit ni le type 8593, ni l'auteur, ni l'échéance, ni le contenu, et rien ne change pour lui. Détail et raisons : `docs/integration/agir-minuteur.md`. Le type 8593 est privé (il ne voyage que chiffré) ; aucun NIP connu ne l'utilise en novembre 2026, à vérifier dans la liste des NIP avant la phase 3 (Nostr), comme les types 8590 à 8592 des témoignages.

Étiquettes communes à toutes les rumeurs du minuteur :

| Étiquette | Contenu |
|---|---|
| `p` | la clé du destinataire de cette rumeur, seule : un destinataire ne sait jamais qui d'autre est prévenu |
| `ppf-type` | `minuteur` |
| `ppf-action` | `depot`, `annulation` ou `report` |
| `ppf-timer` | identifiant du minuteur : 32 octets aléatoires en hexadécimal minuscule (64 caractères), tirés à l'armement |

`created_at` est la vraie date du message (celle de l'enveloppe et du sceau est aléatoire). L'auteur est vérifié par le sceau (section 4 ter).

**Dépôt** (`ppf-action` = `depot`), une rumeur par destinataire à l'armement :

| Étiquette | Obligatoire | Contenu |
|---|---|---|
| `ppf-deadline` | oui | échéance, secondes depuis 1970 ; plus tard que `created_at`, de 48 heures au plus (sinon la rumeur est ignorée) |
| `ppf-hash` | oui | `h` = SHA-256 du secret aléatoire de 32 octets gardé par l'appareil de la personne, hexadécimal minuscule |
| `location` | non | le lieu prévu, **écrit par la personne** (200 caractères au plus) ; jamais une position lue sur l'appareil |

`content` : le texte de l'alerte préparé par la personne, texte brut, 1 000 caractères au plus, non vide.

**Annulation** (`ppf-action` = `annulation`) : `["ppf-secret","<s>"]`, le secret courant en hexadécimal. Acceptée seulement si SHA-256(`s`) est le `h` courant du même minuteur (même `ppf-timer`, même auteur). `content` vide.

**Report** (`ppf-action` = `report`) : `["ppf-secret","<s>"]` (secret courant), `["ppf-deadline","<nouvelle échéance>"]`, `["ppf-hash","<h'>"]` (empreinte du nouveau secret, gardé par l'appareil de la personne). Accepté seulement si SHA-256(`s`) est le `h` courant ; `h'` devient alors le `h` courant. `content` vide.

**Lecture chez le destinataire** : les enveloppes arrivent dans n'importe quel ordre (leurs dates sont aléatoires). L'appareil garde tout ce qui arrive pour un minuteur (auteur, `ppf-timer`) et suit la chaîne : partant du `h` du dépôt, une révélation compte si son secret donne le `h` courant ; un report change l'échéance et `h` ; une annulation clôt la chaîne. Sans annulation valide, l'alerte s'affiche à l'échéance, sans réseau. Un dépôt en double est ignoré ; un dépôt dont l'échéance est passée depuis plus de 7 jours n'est pas une alerte ; un minuteur est oublié 7 jours après son échéance ou son annulation (plus longtemps que la fenêtre où ses enveloppes peuvent être relues) ; 50 minuteurs au plus par appareil, 50 révélations au plus par minuteur.

**Sur l'appareil de la personne** (préférence privée sur Android, fichier `minuteur.json` du dossier privé sur ordinateur ; aucune table, aucune migration) : document JSON `TimerDeviceData` (version 1) : le compte propriétaire, le minuteur armé (identifiant, échéances réelle et affichée, destinataires, texte, lieu, `h`, secret courant caché, sel et nombre d'itérations du code « je vais bien », empreinte lente du code de détresse, essais faux), les envois en attente (sceaux déjà chiffrés, réemballés à chaque essai) et les minuteurs reçus. Le secret courant n'y est jamais en clair : il est caché par un XOR avec 32 octets tirés par HKDF-SHA-256 (sel : un nonce aléatoire de 16 octets ; info : `ppf-minuteur-secret-v1`) de la clé que donne le code « je vais bien » (PBKDF2-HMAC-SHA-256, sel aléatoire de 16 octets, 600 000 itérations, puis poivre HMAC de l'Android Keystore quand il existe). Vérifier un code, c'est ouvrir cette boîte et comparer SHA-256 du résultat avec `h`.

## 4 sexdecies. Code QR des affiches d'« Agir » (AG-61, étape 1, décision à numéroter)

Le code QR d'une affiche ou d'un tract fabriqué sur l'appareil porte soit l'événement signé lui-même, soit l'adresse stable du contenu. Règles communes : `shared/core/.../core/agir/poster/PosterQr.kt` et `AgirLinks.kt` ; détail et raisons : `docs/integration/agir-affiche-qr.md`. Rien dans le code ne concerne la personne qui a fait ou imprimé l'affiche.

**Forme « événement »** (le cas normal) :

```
PPF:EVENT:1:<Base45 du gzip du JSON de l'événement signé>
```

| Partie | Contenu |
|---|---|
| `PPF:EVENT:1:` | marqueur et version du format, en capitales (mode alphanumérique des codes QR) ; une autre version prendra un autre chiffre |
| charge | Base45 (RFC 9285) des octets gzip (RFC 1952) du JSON exact de l'événement signé (section 2), en UTF-8, tel que `SignedEvent.toJson()` l'écrit ; tous les caractères appartiennent à l'alphabet Base45 (`0-9`, `A-Z`, espace, `$%*+-./:`) |

- **Taille** : 1 451 caractères au plus, préfixe compris : capacité d'un code de version 25 au niveau de correction M en mode alphanumérique (ISO/IEC 18004). Un événement plus long prend la forme « adresse ».
- **Lecture** : Base45 décodé (longueur de reste 1 refusée, valeur trop grande refusée, caractère hors alphabet refusé), gzip décompressé (64 Ko au plus), JSON lu, puis identifiant et signature vérifiés (`SignedEvent.verify()`). Un événement dont l'identifiant ou la signature ne correspond pas est **refusé** ; un code illisible n'est jamais lu comme un événement. Un événement valide est exactement celui que son auteur a signé ; l'application dit qui l'a signé (équipe de PPF, organisation vérifiée, ou compte inconnu) avant de l'ajouter à l'agenda.
- **Types acceptés à l'étape 1** : mobilisation de l'agenda (31923), ajoutée à l'agenda de l'appareil ; appel (30023, `ppf-type` = `appel`), lu sur place. Tout autre événement valide est montré comme « ni un événement de l'agenda ni un appel ».

**Forme « adresse »** (événement trop long) :

| Contenu | Adresse |
|---|---|
| Mobilisation (31923) | `https://politisation-populaire-francaise.org/agir/agenda/<clé de l'auteur>/<identifiant d>` |
| Appel (30023, `ppf-type` = `appel`) | `https://politisation-populaire-francaise.org/agir/appels/<clé de l'auteur>/<identifiant d>` |

Clé en hexadécimal minuscule (64 caractères) ; identifiant écrit tel quel s'il ne contient que des caractères non réservés (RFC 3986), sinon codé en pourcentage comme les adresses de « Voir ». **Jamais de paramètre ni de fragment.** À la lecture, seules ces adresses exactes sont suivies : `https`, l'un des six domaines de PPF (`www.` admis), ni nom d'utilisateur, ni port, ni paramètre, ni fragment, ni autre chemin. Les pages du site à ces adresses sont à écrire (question 1 de la note) ; l'application ouvre la mobilisation qu'elle connaît, après la synchronisation habituelle de tout l'agenda si besoin.

## 4 septdecies. Suites d'une mobilisation d'« Agir » (AG-62, décision à numéroter)

> Numéro pris le 9 novembre 2026 ; l'agent d'AG-61 (affiche avec code QR) ajoute peut-être une section au même moment : la session qui fusionne garde l'ordre d'entrée dans `main` et renumérote la seconde. Conception, règles et questions : `docs/integration/agir-et-apres.md`. **Pas encore compilé ni signé** (`suites.json` n'existe pas encore).

Une suite (« Et après ? ») dit ce qui a suivi une mobilisation passée de l'agenda : réponse d'un élu, annonce, recul, texte déposé, décision de justice. C'est un contenu éditorial NIP-23 (type `30023`, `ppf-type` = `suite`) signé par une clé éditoriale : étiquettes communes de la section 4 bis (`summary` obligatoire), puis, dans l'ordre de l'en-tête. Lecture : `shared/core/.../core/agir/followups/FollowUp.kt` ; schéma du moteur éditorial : `FollowUpSchema.kt`.

| Étiquette | Obligatoire | Contenu |
|---|---|---|
| `a` de rôle `mobilisation` | Oui, 1 à 20 | `["a", "31923:<clé>:<d>", "", "mobilisation"]` : adresse complète de la mobilisation suivie (section 4 sexies), quel que soit son auteur |
| `ppf-suite-kind` | Oui | `reponse-elu`, `annonce`, `recul`, `texte-depose`, `decision-justice` ou `autre` |
| `ppf-date` | Oui | Date de la suite, `AAAA-MM-JJ` (comme un fait de « Voir ») |
| `ppf-fact-status` | Oui | `etabli`, `allegue` ou `enquete` : le vocabulaire des faits de « Voir » (section 4 quinquies) |
| `ppf-source` | Oui, une ou plus | type de source de « Voir », nom, adresse `https://` **obligatoire**, date facultative |
| `a` de rôle `personne` | Non, 20 au plus ; obligatoire pour `reponse-elu` | `30023:<clé>:<d>` d'une personne publique de « Voir » : le droit de réponse s'applique |
| `a` de rôle `revendication` | Non, 20 au plus | `30023:<clé>:<d>` d'une revendication (section 4 quater) |
| `a` de rôle `appel` | Non, 20 au plus | `30023:<clé>:<d>` d'un appel (section 4 sexies) |
| `a` de rôle `chronologie` | Non, 20 au plus | `30023:<clé>:<d>` d'un fait de la chronologie de « Voir » (VO-06) |
| `ppf-correction` | Non | date, résumé public, nature (`correction` ou `mise-a-jour`), comme la section 4 bis |

Les liens portent l'adresse complète, et non un identifiant sous la clé de l'espace, parce que leurs cibles sont signées par d'autres clés (l'auteur d'une mobilisation, d'une revendication ou d'un appel ; la clé de « Voir »). Le même lien n'est donné qu'une fois. `content` : texte simple, 4 000 caractères au plus.

**Lecture sur l'appareil** : une suite sans type connu, sans date, sans statut connu, sans mobilisation de type 31923 ou sans source qui ait son adresse est ignorée ; une source sans adresse est écartée ; seules les suites d'une clé éditoriale de confiance sont montrées. Pour une même adresse, la version la plus récente l'emporte. Les suites d'une mobilisation sont cherchées sur l'appareil, par l'étiquette `a` de son adresse, jamais demandées au serveur pour une mobilisation donnée ; quand elles viendront du serveur, elles seront tirées par type, toutes. Un droit de réponse de « Voir » (`ppf-type` = `reponse`) dont la cible est une suite s'affiche sous elle (le schéma de `reponse` n'accepte pas encore cette cible : question 3 de la note).

**Paquet intégré** : `suites.json`, écrit par `tools/content-signer` à partir de `content/suites` (format dans `content/README.md`), absent tant que l'outil n'a pas été lancé ; l'application le tolère.

## 4 octodecies. Actes des candidats par mesure (`ppf-actes/1`, D-246)

Un fichier JSON (UTF-8) par élection : les mesures sur lesquelles on compare les candidats, et, pour chaque couple (candidat, mesure), la liste de ses **actes** datés et sourcés (programme, vote au Parlement, discours, interview). Lu par `ActsCatalog.parse` (`shared/core/.../core/elections/actes/CandidateActs.kt`). Le fichier fictif du dépôt, marqué [EXEMPLE], n'est lu que par les tests (`shared/ui/src/jvmTest/resources/composeResources/org.politisationpopulairefrancaise.ui.resources/files/actes/actes.json`, D-279) : l'application n'en livre aucun. Les données sur des personnes réelles restent hors du dépôt (`C:\Users\clair\.ppf\donnees\decider-reel\actes.json`) et arrivent par le paquet du serveur (D-277) ou dans la seule version de démonstration.

```json
{
  "format": "ppf-actes/1",
  "election": "presidentielle-2027",
  "origine": "ia",
  "themes": [ { "id": "democratie", "titre": "Démocratie" } ],
  "mesures": [ { "id": "referendum-citoyen", "theme": "democratie", "titre": "Un référendum déclenché par les citoyens" } ],
  "actes": [
    {
      "id": "nom-prenom-referendum-vote-2025-03-03",
      "candidat": "nom-prenom",
      "mesure": "referendum-citoyen",
      "type": "vote",
      "titre": "Vote à l’Assemblée",
      "date": "2025-03-03",
      "description": "Proposition de loi constitutionnelle, scrutin n° 412.",
      "position": "contre",
      "reference": "scrutin n° 412",
      "source": { "titre": "Assemblée nationale, analyse du scrutin n° 412", "url": "https://www.assemblee-nationale.fr/…", "consulte": "2026-12-16" }
    },
    {
      "id": "nom-prenom-referendum-interview-2026-11-12",
      "candidat": "nom-prenom",
      "mesure": "referendum-citoyen",
      "type": "interview",
      "date": "2026-11-12",
      "citation": "J’ai toujours défendu le référendum citoyen.",
      "position": "pour",
      "contredit": "nom-prenom-referendum-vote-2025-03-03",
      "source": { "titre": "Nom du média, émission", "url": "https://…", "consulte": "2026-12-16" }
    }
  ]
}
```

| Champ | Obligatoire | Valeurs et règles |
|---|---|---|
| `format` | oui | `ppf-actes/1` ; tout autre fichier est ignoré en entier |
| `election` | non | identifiant de l'élection du comparateur |
| `origine` | oui | `exemple` (tout est fictif : l'écran affiche [EXEMPLE]) ou `ia` (vrais faits sourcés, « Rédigé par l'IA ») |
| `themes[].id`, `titre` | oui | un onglet de texte par thème, dans l'ordre du fichier |
| `mesures[].id`, `theme`, `titre` | oui | `theme` doit exister ; ordre du fichier = ordre d'affichage |
| `actes[].id` | oui | unique dans le fichier, stable (sert à `contredit`) |
| `actes[].candidat` | oui | identifiant de la fiche du candidat (dernière partie de son adresse, par exemple `alex-modele`) |
| `actes[].mesure` | oui | identifiant d'une mesure du fichier |
| `actes[].type` | oui | `programme`, `vote`, `discours`, `interview`, `autre` |
| `actes[].titre` | non | nom court de l'acte quand le type ne suffit pas (« Programme 2027 », « Vote à l'Assemblée », « Vote au Sénat ») |
| `actes[].date` | oui | `AAAA`, `AAAA-MM` ou `AAAA-MM-JJ`, aussi précise que la source, jamais complétée |
| `actes[].citation` | l'un des deux | les mots exacts de la personne, 300 caractères au plus, sans guillemets (l'écran les ajoute) |
| `actes[].description` | l'un des deux | description neutre de l'acte (intitulé du texte voté, numéro du scrutin), sans adjectif |
| `actes[].position` | oui | `pour`, `contre`, `abstention` : ce que l'acte dit de la mesure |
| `actes[].reference` | non | où chercher dans la source (« p. 12 », « scrutin n° 412 ») |
| `actes[].contredit` | non | `id` d'un acte **antérieur du même candidat sur la même mesure** que cet acte contredit ; posé par la rédaction, sources des deux actes à l'appui, jamais déduit par l'application |
| `actes[].source.titre`, `url` | oui | source primaire ou officielle, adresse `https://` ; un acte sans source n'est pas affiché |
| `actes[].source.consulte` | recommandé | date de consultation `AAAA-MM-JJ` |

Ce que l'application en tire, et rien d'autre (méthode M17, cahier des charges 9.2) :
- le mot affiché par candidat et par mesure : « Pour » (tous les actes qui prennent parti sont pour), « Contre », « S'est contredit » (des actes pour et des actes contre, ou un acte marqué `contredit`), « Aucune position trouvée » (aucun acte, ou seulement des abstentions) ;
- le signalement « Contredit son vote du 3 mars 2025 » sur l'acte qui porte `contredit`, rédigé à partir du type et de la date de l'acte contredit ;
- aucun score, aucune note, aucun classement ; candidats par ordre alphabétique ; jamais le mot « mensonge » ;
- un acte mal formé (sans source, sans date, sans position, citation trop longue, mesure inconnue) est écarté, pas affiché à moitié.

### Deux rubriques facultatives : le suivi de la Constitution et le programme en dix points

Le même fichier peut porter, pour la fiche de chaque candidat :

```json
  "constitution": [
    { "candidat": "nom-prenom", "contacte": "2026-12-03", "relances": ["2026-12-10"], "signe": null, "refuse": null }
  ],
  "programmes": [
    {
      "candidat": "nom-prenom",
      "source": { "titre": "Programme officiel 2027", "url": "https://…", "consulte": "2026-12-16" },
      "points": [ { "titre": "Titre court du point", "detail": "Une phrase, reprise du programme." } ]
    }
  ]
```

| Champ | Obligatoire | Valeurs et règles |
|---|---|---|
| `constitution[].candidat` | oui | identifiant de la fiche du candidat |
| `constitution[].contacte` | non | jour du premier envoi de la Constitution Citoyenne et Démocratique, `AAAA-MM-JJ` |
| `constitution[].relances` | non | jours des relances, `AAAA-MM-JJ` |
| `constitution[].signe`, `refuse` | non | jour de la signature ou du refus, quand la réponse n'est pas encore publiée comme contenu signé (`engagement`) |
| `programmes[].candidat` | oui | identifiant de la fiche du candidat |
| `programmes[].source` | oui, ici ou sur chaque point | d'où viennent les points (adresse `https://`) ; un point sans source n'est pas affiché |
| `programmes[].points[].titre` | oui | titre court ; dix points au moins, dans l'ordre du programme |
| `programmes[].points[].detail` | non | une phrase |

Le bloc en haut de la fiche affiche l'un de ces quatre états, avec les mêmes mots pour tous : « A signé le… » (ou « A signé en partie », avec le nombre de mesures), « A refusé de signer le… », « N'a pas signé » (premier contact, relances, « Sans réponse à ce jour »), « Pas encore de contact ». La réponse publiée comme contenu signé (section 4, `engagement`) passe avant ces dates ; sans elle et sans date, la fiche dit « Pas encore de contact ». Aucune date n'est déduite.

## 4 novodecies. Paquet des fiches de Décider (`ppf-decider-paquet/1`, D-277)

Servi sans compte par `GET /api/v1/decider/donnees` quand le serveur détient de vraies données
(`PPF_DECIDER_DATA_DIR`, `docs/integration/site-donnees-candidats.md`) ; `404 decider_data_absent` sinon.
`ETag: "<sha256 du corps>"`, `If-None-Match` répond `304`, corps compressé en gzip pour un client qui l'accepte,
`Cache-Control: public, no-cache`, `X-Robots-Tag: noindex, nofollow`.

```json
{
  "format": "ppf-decider-paquet/1",
  "fichiers": {
    "index.json":               { "schema": "ppf-decider-reel/1", "…": "…" },
    "actes.json":               { "format": "ppf-actes/1", "…": "…" },
    "mesures.json":             { "…": "…" },
    "personnes/<slug>.json":    { "schema": "ppf-decider-reel/1", "…": "…" },
    "partis/<slug>.json":       { "schema": "ppf-decider-reel/1", "…": "…" }
  }
}
```

- Chaque fichier est le document JSON du dossier, tel quel, sous son nom relatif. Seuls entrent l'index, les actes,
  les mesures et les fiches que l'index nomme et que le serveur a pu lire ; un nom qui sort du dossier (`..`, chemin
  absolu, barre oblique inverse) n'entre jamais.
- L'application lit le paquet avec le même lecteur que le site (`DeciderData.parse`, `shared/core/.../decider/reel`) :
  un paquet dont l'index ou les actes sont illisibles est ignoré entier, une fiche illisible est écartée seule, et un
  paquet du jeu fictif (`"origine": "exemple"` dans les actes) n'est jamais montré comme de vraies données.
- Les fiches ne sont pas signées par la plateforme (D-277, limite) : leur intégrité repose sur HTTPS et sur notre serveur.

### Champs facultatifs des fiches (`ppf-decider-reel/1`, D-278)

Tous facultatifs, lus par le lecteur commun (`DeciderSheetDetails.kt`) pour le site et l'application. Un champ absent
n'affiche rien (jamais de case vide). Chaque ligne d'une liste exige ses champs marqués « requis » et une source
ouvrable : `source` (un objet) ou `sources` (liste, la première lisible est gardée), de la forme
`{ editeur, titre, url, consulte_le, page }`. Une ligne incomplète est écartée seule. Dates : `AAAA`, `AAAA-MM` ou
`AAAA-MM-JJ`. Montants : entiers en euros, jamais négatifs.

Fiche de personne (`personnes/<slug>.json`) :

```
fonction            texte : la fonction principale aujourd'hui, en une ligne (« Député de la Somme »)
site_officiel       adresse web
parcours[]          { fonction (requis), type: mandat | gouvernement | parti | profession | autre, lieu,
                      debut, fin, en_cours (booléen ; « en cours » seulement s'il est vrai, jamais déduit), source }
declarations_hatvp[] { type (requis): interets | interets-et-activites | patrimoine | patrimoine-fin-de-mandat,
                      titre, mandat, deposee_le, publiee_le, source (la page de la HATVP) }
comptes_campagne[]  { election (requis), annee, depenses_euros, remboursement_euros,
                      decision: approuve | approuve-apres-reformation | rejete | en-cours, source }
justice[].domaine   probite | violences | vss | diffamation | autre
justice[].faits     ce qui est reproché, en mots neutres, jamais plus que la source
resultats_elections[] { election (requis, « Élection présidentielle de 2022 »), date (requis, jour du tour), tour,
                      territoire, voix (entier), pourcentage (part des suffrages exprimés telle que publiée,
                      « 23,15 », chiffres et virgule seulement), issue (mots du fichier : « élue », « liste : 3 sièges »),
                      source (Conseil constitutionnel, ministère de l'Intérieur) }
sondages[]          { institut (requis), commanditaire, terrain_debut, terrain_fin (requis), echantillon (entier : personnes interrogées, inscrites sur les listes quand la notice les distingue),
                      notice (numéro à la Commission des sondages), source (la notice) } ; d'après la notice
                      seulement, sans aucun chiffre du sondage, ni moyenne ni classement (extension de D-278)
sondages_note       texte : ce que couvre la liste (par exemple « sondages où la notice cite la personne »)
revue_de_presse[]   { titre (requis), media (requis), date, url (requis, l'article lui-même) } ; jamais le texte de
                      l'article
```

Fiche de parti (`partis/<slug>.json`) :

```
sigle, fonde_le, presentation (texte neutre et court), site_officiel
dirigeants[]        { nom (requis), slug (si la personne a une fiche), fonction (requis), depuis, jusqu_a
                      (absent = en fonction aujourd'hui), source }
instances[]         { nom (requis), role, source }
elus[]              { mandat (requis, « Députés »), nombre (requis, entier), au (date), groupe, source }
finances[]          { annee (requis), aide_publique_euros, recettes_euros, depenses_euros, dons_euros,
                      cotisations_euros (au moins un montant), source (CNCCFP) }
personnes[].fonction rôle dans le parti (« Présidente », « Porte-parole »)
```

### Mesures des programmes : toutes les mesures, par thème commun (`ppf-decider-reel/1`, 18 décembre 2026)

Pour comparer les programmes mesure par mesure entre deux candidats ou plus, deux champs facultatifs s'ajoutent. Un fichier qui ne les porte pas se lit comme avant ; le programme « en dix points » (`programme.points`) reste tel quel.

Dans `mesures.json`, la liste des thèmes et sous-thèmes communs à tous les candidats, dans un ordre fixe et neutre (21 thèmes, chacun avec un sous-thème `autres`) :

```json
"themes_programme": [
  {"id": "institutions", "titre": "Institutions et démocratie",
   "sous_themes": [{"id": "referendum-participation", "titre": "Référendum et participation des citoyens"}, {"id": "autres", "titre": "Autres mesures"}]}
]
```

Dans la fiche d'une personne, `programme.mesures` :

```json
"mesures": [
  {"id": "nom-prenom-3f9a1c0b2d", "theme": "institutions", "sous_theme": "referendum-participation",
   "texte": "Nous créerons un référendum d'initiative citoyenne.",
   "chiffrage": {"montant": "montant donné par le candidat", "detail": "facultatif", "source": {"titre": "…", "url": "https://…"}},
   "source": {"editeur": "site du candidat", "titre": "Programme 2027", "url": "https://…", "page": "12", "publie_le": null, "consulte_le": "2026-12-18"}}
],
"sources_programme": [{"editeur": "…", "titre": "…", "url": "https://…", "consulte_le": "2026-12-18"}],
"mesures_integrees_le": "2026-12-18",
"mesures_note": "…"
```

| Champ | Obligatoire | Valeurs et règles |
|---|---|---|
| `themes_programme[].id`, `sous_themes[].id` | oui | lettres minuscules, chiffres et tirets ; un thème sans sous-thème est écarté |
| `themes_programme[].titre`, `sous_themes[].titre` | oui | libellé affiché |
| `mesures[].id` | oui | identifiant stable (slug de la personne et empreinte de l'adresse de la source et du passage cité) : relancer l'intégration ne crée jamais de doublon |
| `mesures[].theme`, `sous_theme` | oui | un couple présent dans `themes_programme`, sinon la mesure est écartée |
| `mesures[].texte` | oui | **les mots exacts du programme, cités mot pour mot** (consigne de la propriétaire du 18 décembre 2026 : « tu as interdicton de reformuler les programmes des candidats ») : ni résumé, ni reformulation, ni préfixe ajouté, ni fusion de plusieurs phrases ; la phrase ou l'élément de liste entier qui porte la mesure, ou, quand une phrase énumère plusieurs mesures, le membre de phrase de chacune ; 800 caractères au plus. Seuls les espaces, les coupures de fin de ligne et la forme des apostrophes peuvent différer du document. Les règles d'écriture de PPF (tiret cadratin, mot « mensonge ») ne s'appliquent pas à ces mots, qui sont ceux du candidat |
| `mesures[].citation` | non (ancien) | lu pour les anciens paquets, plus affiché ni écrit : le texte est désormais la citation |
| `mesures[].chiffrage` | non | seulement quand le candidat donne lui-même un coût ou un montant ; `montant` obligatoire |
| `mesures[].source` | oui | adresse web et titre (ou éditeur) ; `page` pour un document paginé ; une mesure sans source est écartée |

Contrôle hors dépôt : `programme.py integrate` ne garde que le passage du document téléchargé lui-même (jamais la rédaction du brouillon) et refuse une mesure introuvable mot pour mot ; `programme.py check` et `check_reader.py` refusent toute mesure dont le texte n'est pas présent mot pour mot dans son document source (aux espaces et césures près).

Ce que l'application et le site en tirent (`ProgrammeComparator`, `shared/core`) : les candidats choisis dans l'ordre de l'index (alphabétique), les thèmes dans l'ordre du fichier ; pour chaque thème et chaque candidat, ses mesures sous-thème par sous-thème, « Non précisé dans le programme » quand son programme intégré ne dit rien sur ce thème, « Programme pas encore intégré » quand aucune de ses mesures n'est encore dans les données (rien n'en est déduit) ; un filtre par thème et une recherche sans tenir compte des majuscules ni des accents (texte, chiffrage, sous-thème). Le texte s'affiche entre guillemets ; la mention dit que le texte est cité du programme et que seul le classement par thème et sous-thème est fait par l'IA (la mention « Rédigé par l'IA » ne porte plus sur le texte). Aucune note, aucun score, aucun classement. Site : `/decider/comparer/programmes?c=<slug>&c=<slug>&t=<thème>&q=<mots>`, lisible sans JavaScript.

## 5. API du serveur (version 1)

Toutes les réponses sont en JSON. Aucune information sur l'expéditeur n'est journalisée.

| Requête | Rôle | Réponses |
|---|---|---|
| `POST /api/v1/events`, corps : un événement signé (section 2), 64 Ko au plus, 1000 étiquettes au plus | Publier un contenu. La signature est vérifiée avant toute chose ; sauf les cas décrits dans les lignes suivantes (revendications, salons, espace Agir), les contenus éditoriaux (type 30023) et les descriptions de salon (types 39000 à 39005, avec exactement un identifiant `d`) ne sont acceptés que des clés de l'équipe éditoriale ; les enveloppes chiffrées (type 1059) sont acceptées de toute clé, nomment exactement un destinataire (`p`) et sont stockées sans être ouvertes ; un message de salon (type 9) porte exactement une étiquette `h` et n'est accepté que si le salon existe et est ouvert ; les listes de membres (39002), les drapeaux `private` et `hidden` et, parmi les événements d'adhésion ou de modération (9000 à 9022), tous sauf 9000, 9001, 9002 et 9005 (ligne « partie rôles et modération ») sont refusés. Limitation de débit par clé publique (60 par minute) et globale (600 par minute), jamais par adresse IP. | `201` `{"id":"…","status":"stored"}` ; `200` avec `"duplicate"` (déjà connu) ou `"superseded"` (une version plus récente existe) ; `400` `{"error":"invalid_signature"\|"malformed_event"\|"ephemeral_kind"\|"bad_recipient"\|"missing_group"\|"multiple_groups"\|"too_many_tags"\|"unsupported_kind"\|"unsupported_group_flag", "message":"…"}` ; `403` `not_allowed`, `group_closed` ou `members_list_refused` ; `404` `group_not_found` ; `409` `group_taken` ; `413` trop volumineux ; `429` `rate_limited` avec un en-tête `Retry-After` |
| `POST /api/v1/events`, revendication d'un compte citoyen | Une revendication (type 30023, `ppf-type` = `revendication`) signée par une clé hors de l'équipe éditoriale n'est pas publiée : elle attend la relecture d'une personne. Sa forme doit être exactement celle du formulaire (étiquettes `d`, `title`, `summary`, `published_at`, `ppf-type`, `ppf-origin`, `ppf-status`, `ppf-territory`, `t` ; chacune avec un nom et une valeur ; une seule de chaque sauf `t`, de un à trois thèmes connus et distincts ; `d` en lettres, chiffres et tirets ; aucun caractère de contrôle ; statut `nouvelle`), et elle doit respecter les règles du formulaire. Une nouvelle version (même clé, même `d`) remplace celle qui attend. | `202 {"id":"…","status":"pending_review"}` (aussi pour un renvoi du même événement en attente) ; `200 {"status":"duplicate"}` (déjà publié) ; `200 {"status":"superseded"}` (une version plus récente attend ou est publiée) ; `400 malformed_demand` (forme) ; `400 status_not_allowed` (statut autre que `nouvelle`) ; `400 draft_rules` (règles du formulaire ; le message nomme seulement les règles et les champs, par exemple `too_short (title)`, `personal_data (why)`, `personal_data (identifier)`, jamais ce qui a été trouvé) ; `409 rejected` (cette version a été refusée par l'équipe : en envoyer une corrigée) ; `429 too_many_pending` (10 en attente pour cette clé), `429 queue_full` (1000 en attente sur le serveur), tous deux avec `Retry-After: 3600` ; `429 daily_limit` (5 envois par 24 heures pour cette clé) avec `Retry-After` en secondes |
| `POST /api/v1/events` (partie salons) | Une description de salon (type 39000) est acceptée de toute clé (D-028) si elle porte exactement un `d` (1 à 64 caractères parmi `a-z`, `0-9`, `.`, `_`, `~`, `-`), un `name` contenant au moins une lettre ou un chiffre, un `ppf-territory` de même, `ppf-charter` = `1.0` (première valeur de chaque étiquette), aucun drapeau `private` ni `hidden`, au plus 8 Kio sérialisée, nom et territoire de 100 caractères au plus ; `about` et `picture` sont facultatifs. Un identifiant appartient à la première clé qui l'a décrit ; une nouvelle version par la même clé remplace la description. Un salon ne peut pas porter le même nom qu'un autre sur le même territoire (comparaison sans accents, majuscules ni ponctuation). Les compagnons (39001, 39003, 39004, 39005) ne sont acceptés que des clés éditoriales, pour un salon qu'elles gèrent. Les listes de membres (39002) sont refusées. Un événement envoyé à un salon porte exactement une étiquette `h` désignant un salon existant et ouvert ; un message de salon (type 9) doit en porter une, et il est refusé d'un compte exclu du salon. Une nouvelle version de la description n'est acceptée que de son créateur tant qu'il est administrateur, et jamais avec un autre territoire (D-131). **Garde-fous à la création d'un nouveau salon (D-132)** : au plus 3 salons par clé en 24 heures (créations en attente comprises) ; un nom proche d'un salon du même territoire ou d'un territoire parent (aujourd'hui : « France ») est refusé avec la liste des salons proches, sauf si la description porte `["ppf-similar","confirmed"]` et `["ppf-difference","<en quoi il est différent, 1 à 500 caractères, public>"]` ; un nom proche de celui d'une organisation vérifiée (fiches d'« Agir ») ou d'un salon d'un autre territoire qui compte au moins 200 messages est mis en attente de relecture par l'équipe (file `groups.creations`), sauf pour les clés éditoriales et les clés de l'organisation elle-même ; une clé connue du serveur depuis moins de 7 jours (premier événement reçu) ne peut pas créer un salon au nom d'une organisation vérifiée. Noms « proches » : comparés sans accents ni majuscules ni ponctuation, sans les mots du territoire ni les mots vides (« collectif », « de », « du », « salon », « [EXEMPLE] »…), mêmes mots dans un autre ordre, ou une lettre de différence (5 à 11 lettres), deux au-delà ; pour une organisation, contenir tous ses mots suffit. | `201 stored` ; `202 {"id":"…","status":"held"}` (mis en attente de l'équipe) ; `400` `bad_group_id` \| `unsupported_group_flag` \| `missing_name` \| `missing_territory` \| `missing_charter` \| `description_too_long` \| `missing_group` \| `multiple_groups` \| `unsupported_kind` \| `bad_difference` (confirmation sans différence, ou différence trop longue) \| `territory_fixed` ; `403` `not_allowed` (compagnon publié par une autre clé, nouvelle version d'un créateur qui n'est plus administrateur) \| `members_list_refused` \| `group_closed` \| `banned` (message d'un compte exclu) \| `account_too_recent` \| `organisation_name` (renommage vers le nom d'une organisation vérifiée) ; `404` `group_not_found` ; `409` `{"error":"group_exists","message":"…","existing":"<identifiant du salon à rejoindre>"}` ; `409` `{"error":"group_similar","message":"…","similar":[{"id":"…","name":"…","territory":"…"}]}` (10 au plus) ; `409` `{"error":"group_taken","message":"…"}` (identifiant déjà décrit par une autre clé) ; `429` `too_many_groups` (sans `Retry-After` : réessayer le lendemain) |
| `POST /api/v1/events` (partie rôles et modération, D-131) | Événements NIP-29 acceptés, chacun avec exactement une étiquette `h` désignant un salon existant : **9000** `put-user` (`["p","<clé>"]` ou `["p","<clé>","admin"\|"moderator"]`) nomme un administrateur ou un modérateur, ou, sans rôle, retire le rôle et réadmet un compte exclu ; **9001** `remove-user` (`["p","<clé>"]`, contenu = motif obligatoire de 1 à 1000 caractères) exclut un compte, qui perd son rôle ; **9002** `edit-metadata` (`name` et/ou `about`, aucune autre étiquette) change le nom et la présentation ; **9005** `delete-event` (`["e","<identifiant>"]`, contenu = motif obligatoire) retire un message (type 9) du salon. Qui peut : le créateur (auteur de la description 39000) est le premier administrateur ; un administrateur fait tout ; un modérateur exclut et réadmet un compte sans rôle et retire les messages ; l'auteur retire son propre message ; le dernier administrateur ne peut ni retirer son rôle ni s'exclure. Le serveur applique ces événements un par un et par salon, dans l'ordre où il les reçoit. Les événements acceptés sont publics : `GET /api/v1/events?kind=9000&kind=9001&kind=9002&kind=9005&tag=h:<id>` est le journal de modération du salon. Un message retiré n'est plus servi ; le 9005 reste, avec son motif. Toujours refusés : 9003, 9004, 9006 à 9020 (dont 9007, 9008 suppression du salon et 9009 invitations), 9021, 9022, 39002. | `201 stored` ; `400` `missing_group` \| `multiple_groups` \| `bad_target` \| `bad_role` \| `reason_required` \| `edit_not_allowed` \| `missing_name` \| `description_too_long` \| `not_a_message` ; `403` `not_allowed` \| `organisation_name` ; `404` `group_not_found` \| `event_not_found` ; `409` `last_admin` \| `group_exists` (renommage vers le nom d'un autre salon du territoire) |
| `POST /api/v1/events` (partie Agir) | Mobilisation (type 31923, NIP-52), appel (type 30023, `ppf-type` = `appel`) et fiche d'organisation (type 30023, `ppf-type` = `organisation`) doivent avoir la forme de la section 4 sexies, quelle que soit la clé (équipe comprise). Une clé éditoriale ou une **organisation vérifiée** (clé nommée en `p` d'une fiche d'organisation signée par une clé éditoriale) publie mobilisations et appels directement, dès sa vérification ; une autre clé les voit mis en attente de relecture. Un appel à témoins (`temoins`) ou à bloquer (`bloquer`, D-199) est toujours mis en attente ; un appel à collecter des fonds (`collecte`) n'est accepté que d'une organisation vérifiée ou d'une clé éditoriale ; une fiche d'organisation, que d'une clé éditoriale (refusée avant toute lecture de sa forme). Une nouvelle version (même clé, même `d`) remplace celle qui attend. Un contenu approuvé est publié tel qu'il a été signé. Quel que soit le compte, l'auteur peut annuler sa mobilisation (seule différence avec la version publiée : `ppf-event-status` = `annule`) ou clore son appel (seules différences : `ppf-call-status` = `clos` et `ppf-report`, sauf pour un appel à témoins où seul le statut peut changer) sans relecture ; une version de l'auteur encore en attente est alors retirée de la file (motif « Annulé par son auteur avant la relecture »). Une mobilisation en attente dont la date est passée est refusée automatiquement (motif « La date de l'événement est passée avant la relecture. »). Aucune limite sur le nombre de contenus en attente : seule la limitation de débit par minute s'applique. Un contenu mis en attente qui vise un salon (`h`) doit viser un salon existant et ouvert. Une réponse publique à une mobilisation (type 31925, section 4 sexies) est publiée directement, quelle que soit la clé, si sa forme est bonne : elle ne porte aucun texte que l'application affiche. | `201 stored` (publié, y compris une annulation ou une clôture) ; `202 {"id":"…","status":"pending_review"}` (mis en attente, aussi pour un renvoi du même événement en attente) ; `200 {"id":"…","status":"withdrawn"}` (l'annulation ou la clôture ne portait que sur une version en attente, jamais publiée : celle-ci est retirée de la file et rien n'est publié) ; `200 duplicate` (déjà publié) ; `200 superseded` (une version plus récente attend ou est publiée) ; `400` `missing_title` \| `missing_start` \| `bad_end` \| `missing_location` \| `bad_event_type` \| `bad_call_type` \| `missing_territory` \| `missing_charter` \| `missing_field` \| `too_long` \| `personal_data` (appel portant une coordonnée personnelle ; le message nomme le champ, jamais ce qui a été trouvé) \| `malformed_event` (caractère de contrôle) ; pour `missing_field` et `too_long`, le message est exactement le nom de l'étiquette en cause (`ppf-object`, `location\|r`, `content`…), qu'elle soit absente ou illisible ; `403 not_allowed` (collecte hors organisation vérifiée et équipe éditoriale, fiche d'organisation hors équipe éditoriale) ; `404 group_not_found` ; `409 rejected` (cette version a été refusée : en envoyer une corrigée) ; `429 rate_limited` (limitation de débit générale, avec `Retry-After`) |
| `GET /api/v1/held?id=<hex>&id=<hex>` | Où en sont les contenus de l'espace Agir mis en attente par leur auteur : de 1 à 20 identifiants d'événements (64 caractères hexadécimaux minuscules). Réponse dans l'ordre demandé, doublons retirés : `[{"id":"…","status":"pending","received_at":1793966400,"decided_at":null,"reason":null}]` (format `HeldState` du cœur). `status` : `pending`, `approved` ou `rejected` ; dates en secondes ; `reason` : motif d'un refus (par l'équipe, ou l'un des deux motifs fixes : date passée, retrait par l'auteur). Une mobilisation en attente dont la date est passée est refusée au moment de cette lecture. Un identifiant inconnu (jamais mis en attente, ou effacé 30 jours après la décision) est absent. Jamais la clé ni le contenu ; `Cache-Control: no-store` ; pas d'authentification (tant qu'un contenu attend, seul son auteur connaît son identifiant). | `200` liste ; `400 bad_parameter` |
| `GET /api/v1/agenda?from=<s>&to=<s>&territory=<texte>&type=<type>&organizer=<hex>&limit=100` | Les mobilisations publiées qui **chevauchent** la période (début au plus tard `to` ; fin, ou début s'il n'y a pas de fin, au plus tôt `from`), triées par début puis identifiant : tableau d'événements signés. Par défaut, de maintenant moins 12 heures à maintenant plus 90 jours. `from` ≤ `to`, entiers positifs ; `territory` comparé en entier une fois normalisé comme pour les salons (accents, majuscules et ponctuation ignorés ; une valeur sans lettre ni chiffre ne filtre pas ; 200 caractères au plus) ; `type` (parmi les types de mobilisation) et `organizer` (clé hexadécimale : l'auteur, ou une clé nommée organisatrice par `["p","<clé>","","organizer"]`) répétables comme alternatives, 20 valeurs au plus ; `limit` de 1 à 500. Les autres paramètres au plus une fois. Les mobilisations annulées restent listées, avec leur statut. Sert au site et aux abonnements de calendrier : l'application, elle, synchronise par `GET /api/v1/events?kind=31923` et filtre sur l'appareil. | `200` tableau ; `400 bad_parameter` |
| `GET /api/v1/agenda.ics` (mêmes paramètres) | La même sélection en iCalendar (section 4 sexies), `text/calendar; charset=utf-8`, `Content-Disposition: inline; filename="agenda-ppf.ics"`, `X-WR-CALNAME:PPF : agenda des mobilisations` ; `STATUS:CANCELLED` pour une mobilisation annulée. Un logiciel d'agenda peut s'abonner à cette adresse. | `200` ; `400 bad_parameter` |
| `GET /api/v1/revendications/proposals?id=<hex>&id=<hex>` | Où en sont les propositions de l'auteur : de 1 à 20 identifiants d'événements (64 caractères hexadécimaux minuscules, `id` répété). Réponse : liste au format `ProposalState` du cœur, dans l'ordre demandé, `[{"id":"…","status":"pending","received_at":1793966400,"decided_at":null,"reason":null,"report":{…}}]`. `status` : `pending`, `approved` ou `rejected` ; dates en secondes depuis 1970 ; `reason` : motif de l'équipe pour un refus ; `report` : le `ProposalReport` des vérifications automatiques (`null` tant qu'elles n'ont pas tourné). Le rapport ne nomme jamais une revendication non publiée et montre les revendications publiées telles qu'elles se lisent aujourd'hui. Une proposition approuvée ne sert plus de rapport (son identifiant est devenu public). Une revendication publiée sans proposition (supprimée 30 jours après l'approbation, ou publiée directement par l'équipe) répond `approved`, `received_at` étant sa date d'arrivée dans la table des événements, les autres champs à `null`. Un identifiant inconnu est simplement absent. Jamais le contenu de l'événement ni la clé de son auteur ; en-tête `Cache-Control: no-store`. Pas d'authentification : tant qu'une proposition attend, seul son auteur connaît l'identifiant de son événement. | `200` liste ; `400 bad_parameter` (aucun identifiant, plus de 20, ou mal formé) ; `503 database_unavailable` |
| `GET /api/v1/events?kind=1&kind=30023&author=<hex>&identifier=<d>&tag=<nom>:<valeur>&since=<s>&until=<s>&limit=50` | Lister les événements, du plus récent au plus ancien ; tous les paramètres sont facultatifs et répétables sauf `since`, `until`, `limit` (1 à 500). `tag` filtre par étiquette (20 filtres au plus, `identifier` compris, qui équivaut à `tag=d:…`) : le premier deux-points sépare le nom de la valeur, qui peut elle-même en contenir ; plusieurs `tag` du même nom : l'un ou l'autre ; de noms différents : tous ; nom de 1 à 64 caractères, valeur de 1024 octets au plus. Exemples : boîte de réception `kind=1059&tag=p:<hex>`, messages d'un salon `kind=9&tag=h:<id>` | `200` tableau d'événements ; `400` `bad_parameter` |
| `GET /api/v1/events/<id>` | Un événement par son identifiant | `200` l'événement ; `404` `not_found` |
| `POST /api/v1/events` (partie clé de secours, S-146, D-134) | Un engagement (type `1776`) ou un avis de compromission (type `1777`) de la section 4 undecies. Le serveur vérifie la forme et la signature, puis, pour un avis, qu'il est signé par la clé de secours du premier engagement du compte, qu'il nomme cet engagement, que `ppf-compromised-since` est dans ses bornes et que l'avis n'est pas daté de plus de 10 minutes dans le futur. Après un avis accepté : **tout** nouvel événement de la clé compromise est refusé, quel que soit son type ; ses inscriptions aux réveils de sa boîte (M31) sont effacées et refusées ensuite ; ses rôles dans les salons sont retirés (le salon et son journal restent). | `201 stored` ; `200 duplicate` ; `400` `invalid_commitment` \| `invalid_notice` \| `unsupported_tag` (étiquette `h`) ; `403 account_compromised` (tout événement d'une clé déclarée compromise, et `POST /api/v1/push/subscriptions` de la portée `mailbox`) ; `409` `recovery_already_set` \| `already_compromised` \| `successor_taken` |
| `GET /api/v1/accounts/<clé>/status` | Où en est la clé de secours d'un compte (clé hexadécimale minuscule) : `{"compromised":true,"since":1793966400,"successor":"…"\|null,"notice":{…avis 1777 signé…}\|null,"commitment":"<identifiant du premier engagement>"\|null}` ; pour un compte non compromis, `compromised` vaut `false` et `since`, `successor`, `notice` `null` ; `commitment` `null` signale un compte sans clé de secours (« Votre compte n'a pas encore de clé de secours »). `Cache-Control: no-store`. Pour les clés de ses contacts, l'appareil lit plutôt les avis par petits lots mélangés (`GET /api/v1/events?kind=1777&tag=p:<clé>&tag=p:<clé>…`), pour que le serveur n'apprenne pas sa liste. | `200` ; `400 bad_parameter` |
| `GET /api/v1/groups?q=<texte>&territory=<texte>&limit=100` | Les salons connus du serveur (NIP-29), triés par nom (sans accents ni majuscules) puis identifiant : `[{"id":"…","name":"…","about":"…","picture":null,"territory":"Lyon","charter":"1.0","public":true,"open":true,"event":{…événement 39000 signé…}}]`. Tous les paramètres sont facultatifs, chacun au plus une fois. `q` : garde les salons dont le nom, le territoire ou la description contient le texte ; `territory` : garde les salons de ce territoire, comparé en entier ; les deux sont comparés une fois normalisés (accents, majuscules et ponctuation ignorés ; une valeur vide ou sans lettre ni chiffre ne filtre pas), 200 caractères au plus. `limit` : de 1 à 500, 100 par défaut. `territory` vaut l'étiquette `ppf-territory` telle qu'écrite par le créateur ; `charter` la version de la charte acceptée (`null` pour une description antérieure à D-028). `public` : lisible par tous (toujours vrai dans cette version) ; `open` : tout compte peut y écrire. Aucune liste de membres n'existe ni n'est servie. | `200` tableau ; `400` `bad_parameter` (`limit` hors de 1 à 500 ou non entier, paramètre répété, texte trop long) |
| `GET /api/v1/groups/<id>` | Un salon par son identifiant (1 à 64 caractères parmi `a-z`, `0-9`, `.`, `_`, `~`, `-`) ; `name` et `about` sont ceux en vigueur après les modifications de ses administrateurs, dont la dernière est servie dans `edit` (événement 9002 signé, `null` sinon ; aussi dans la liste) | `200` le salon ; `400` `bad_parameter` ; `404` `group_not_found` |
| `GET /api/v1/groups/<id>/roles` | Les rôles en vigueur d'un salon (D-131) : `{"group":"…","roles":[{"pubkey":"…","role":"admin"\|"moderator","granted_by":"…","granted_at":<s>}],"banned":<nombre de comptes exclus>}`. Aucune liste de membres. | `200` ; `400` `bad_parameter` ; `404` `group_not_found` |
| `GET /api/v1/group-creations?id=<identifiant>&id=…` | Où en sont les créations de salon mises en attente (D-132), pour leur auteur : `[{"id":"…","status":"pending"\|"approved"\|"rejected","received_at":<s>,"decided_at":<s>\|null,"reason":"…"\|null}]` (forme de `GET /api/v1/held`) ; un identifiant inconnu est absent (effacé 30 jours après la décision). 20 identifiants au plus. | `200` ; `400` `bad_parameter` |
| `GET /api/v1/elus` | L'index de l'annuaire des élus (section 4 octies) : source, date d'import, un paquet par département avec son empreinte, sa taille et ses codes postaux. Sans compte ; `ETag` entre guillemets, `If-None-Match`, gzip | `200` ; `304` ; `503 elus_unavailable` avec `Retry-After: 60` tant qu'aucun import n'a réussi |
| `GET /api/v1/elus/{code}` | Le paquet d'un département, d'une collectivité d'outre-mer ou `FR` (section 4 octies). Aucune commune ni aucun code postal n'est jamais envoyé par l'appareil | `200` ; `304` ; `404 unknown_package` ; `503 elus_unavailable` |
| `GET /api/v1/archives/<sha256>` | Où en est la preuve d'horodatage d'une empreinte SHA-256 (archivage horodaté, D-111) : `{"digest":"<64 hex>","state":"verified","ots":"<base64>","bitcoin":{"height":923456,"blockHash":"<64 hex>","time":1793966400},"rfc3161":{"token":"<base64>","time":1793963000,"tsaCertSha256":"<64 hex>"}}`. `state` : `queued` (dans la file du prochain lot, pas encore de preuve), `pending` (lot horodaté par au moins deux calendriers, en attente de Bitcoin), `anchored` (attestation Bitcoin reçue, pas encore vérifiée), `verified` (en-tête du bloc vérifié auprès de deux explorateurs indépendants) ; `ots` : la preuve au format `.ots` standard, en base64, `null` tant que l'empreinte est dans la file ; `bitcoin` : `null` sauf pour `verified` (hauteur, hachage du bloc tel que l'écrivent les explorateurs, heure du bloc lue dans son en-tête, en secondes depuis 1970, exacte à une ou deux heures près comme toute heure de bloc) ; `rfc3161` : `null` tant qu'aucun jeton n'a été reçu et vérifié, sinon le jeton RFC 3161 (`TimeStampToken` DER, en base64) de la **racine du lot**, qui est un message du chemin de la preuve `.ots`, l'heure qu'il atteste (secondes) et l'empreinte SHA-256 du certificat de l'autorité qui l'a signé. Empreinte en hexadécimal, majuscules acceptées ; `Cache-Control: public, no-cache` ; sans compte. | `200` ; `400 bad_parameter` (pas 64 caractères hexadécimaux) ; `404 not_found` (empreinte inconnue) |
| `GET /api/v1/archives/<sha256>.ots` | La preuve elle-même, en `application/octet-stream` avec `Content-Disposition: attachment; filename=<sha256>.ots` : fichier `.ots` standard, lisible par le client officiel (`ots verify`, `ots info`) comme par `OtsFile.read` du cœur. Le jeton RFC 3161 se vérifie à part, par exemple `openssl ts -verify -token_in -in jeton.der -digest <racine en hex> -CAfile cacert.pem -untrusted tsa.crt` avec les certificats publiés par FreeTSA. | `200` ; `400 bad_parameter` ; `404 not_found` (empreinte inconnue ou encore dans la file) |
| `GET /api/v1/territoires` | Le niveau national du référentiel des territoires (section 4 nonies) : régions, départements, collectivités, outre-mer avec population et inscrits, et l'index des paquets. Sans compte ; `ETag`, `If-None-Match`, gzip | `200` ; `304` ; `503 territoires_unavailable` avec `Retry-After: 60` tant qu'aucun import n'a réussi |
| `GET /api/v1/territoires/{code}` | Le paquet d'un département ou d'une collectivité d'outre-mer, ou `communes` (index des noms). Aucune commune, aucun code postal, aucune recherche n'est envoyé par l'appareil | `200` ; `304` ; `404 unknown_package` ; `503 territoires_unavailable` |
| `GET /api/v1/transparence/requisitions` | Transparence du registre légal (D-077) : le nombre de réquisitions judiciaires auxquelles PPF a répondu, par mois (temps universel, `YYYY-MM`, les mois sans réquisition sont absents), jamais une référence, une clé, un contenu ni une date plus fine. Corps : `{"format":1,"months":[{"month":"2026-11","answered":1}],"total":1}` | `200` ; `503 database_unavailable` sans base |
| `POST /api/v1/cases`, corps : `{"number","type","subtype"/"category"/"motif","decision_at"?,"access_hash","case_pubkey","envelope"}`, 128 Kio au plus | Ouvrir un dossier (section 4 duodecies) : l'enveloppe d'ouverture pour la boîte de l'équipe, avec sa preuve de travail ; `decision_at` (secondes) pour une contestation de modération seulement. Plafond de 30 créations par minute pour tout le serveur, sans aucune clé liée à la personne | `201` `{"number","status","deadline_at","deadline_kind"}` (échéance omise quand il n'y en a pas) ; `200` pour la même création envoyée de nouveau ; `409` `number_taken` (tirer un autre numéro) ou `envelope_taken` ; `422` `bad_number`, `bad_nature`, `bad_access_hash`, `bad_case_pubkey`, `decision_required`, `bad_decision`, `decision_out_of_time`, `bad_envelope`, `wrong_recipient`, `too_large`, `bad_date`, `not_enough_work`, `invalid_signature` ; `400` `malformed` ; `413` ; `429` `rate_limited` ; `503` `contact_not_open` sans clé de boîte |
| `GET /api/v1/cases/{number}?after=<id>`, avec `Authorization: Bearer <jeton d'accès>` | Où en est le dossier, et les réponses de l'équipe (enveloppes `out`) après l'enveloppe `after`, 20 au plus par réponse ; `Cache-Control: no-store` | `200` `{"number","status","deadline_at","deadline_kind","extended","envelopes":[…],"more"}` ; `404` `not_found` pour un numéro inconnu **comme** pour un jeton faux (même réponse, même comparaison en temps constant) ; `429` `locked` (avec `Retry-After`) pendant 15 minutes après 5 essais faux pour un même numéro, qu'il existe ou non |
| `POST /api/v1/cases/{number}/messages`, avec le jeton, corps : `{"envelope"}` | Un message de suivi de la personne pour la boîte (dossier non clos, sans preuve de travail) ; un dossier `answered` ou `awaiting_you` repasse `in_progress`. Plafond de 120 messages par minute pour tout le serveur | `201` `{"id","status"}` ; `200` pour une enveloppe déjà reçue ; `409` `case_closed` ou `envelope_taken` ; `422` pour l'enveloppe ; `404`, `429` comme ci-dessus |
| `GET /api/v1/export` | Catalogue de l'export ouvert (section 5 bis) : licence, clés de l'équipe éditoriale, jeux de données et leurs fichiers avec empreinte, taille et nombre de lignes. Sans compte ; `ETag`, `If-None-Match` | `200` ; `304` |
| `GET /api/v1/export/<fichier>` et `GET /api/v1/export/schemas/<jeu>-<version>.schema.json` | Un fichier de l'export : `contenus.json` (événements signés), `<jeu>.json`, `<jeu>.csv` (téléchargé sous le nom `ppf-<jeu>.csv`), schéma JSON d'un jeu | `200` ; `304` ; `404 unknown_file` |
| `GET /health` | État du serveur | `200` `{"status":"ok","service":"ppf-server","version":"0.1.0","environment":"…"}` |

Quand la base de données n'est pas configurée, toute adresse sous `/api/v1/` répond `503` `{"error":"database_unavailable"}`.

Les événements remplaçables et adressables (section 3) ne sont conservés qu'en une version : la plus récente, et à date égale celle dont l'identifiant est le plus petit. L'application et le serveur appliquent la même règle.

**Messagerie et salons (D-027, D-028).** Les messages privés transitent sous forme d'enveloppes NIP-59 (type 1059) adressées par une étiquette `p` ; le serveur ne les ouvre jamais, ne tient aucune liste de conversations ni de contacts, garde au plus `PPF_WRAP_MAX_PER_RECIPIENT` enveloppes par destinataire (5000 par défaut, les plus récentes) et les supprime après la durée choisie par le destinataire (réglage de la boîte, section 4 ter), entre 90 et 365 jours par défaut, comptée depuis leur réception, date qu'il connaît seul (`received_at`, car `created_at` est volontairement brouillé par NIP-59). Les salons suivent NIP-29 : description adressable de type 39000 (`d` = identifiant, étiquettes `name`, `about`, `picture`, `ppf-territory`, `ppf-charter`, drapeaux `closed` et `restricted`), messages de type 9 portant l'étiquette `h`. Tout compte peut créer un salon ; un nom ne sert qu'une fois par territoire.

**Revendications citoyennes (relecture avant publication).** Une revendication proposée par un citoyen attend dans une file la décision d'une personne de l'équipe ; elle n'est publiée (copiée dans la table des événements, telle que son auteur l'a signée) qu'après approbation. Le serveur vérifie de nouveau, à la réception, la forme de l'événement et les règles du formulaire, puis lance en arrière-plan les vérifications automatiques (doublons parmi les revendications publiées et en attente, modèle d'IA s'il est configuré), dont le rapport sert à l'équipe et à l'auteur. Ces vérifications ne bloquent ni ne publient jamais rien : seules les règles déterministes du formulaire peuvent refuser un envoi.

**Espace Agir (relecture avant publication, D-043).** Les mobilisations et appels des comptes qui ne sont ni de l'équipe éditoriale ni des organisations vérifiées attendent dans une file (`held_content`) la décision d'une personne de l'équipe, comme les revendications ; les appels à témoins y passent toujours. Un contenu approuvé est copié dans la table des événements tel que son auteur l'a signé, puis servi par `GET /api/v1/events` comme tout contenu. L'auteur peut toujours annuler sa mobilisation ou clore son appel sans relecture. Une mobilisation dont la date passe avant la relecture est refusée automatiquement. La file n'a pas de plafond (seule la limitation de débit par minute de l'API s'applique) et ne garde rien de la requête ; un contenu décidé en est effacé 30 jours après la décision. L'appareil synchronise l'agenda par `GET /api/v1/events?kind=31923`, les appels par `kind=30023&tag=ppf-type:appel` et l'annuaire par `kind=30023&tag=ppf-type:organisation`, et calcule lui-même les filtres, dont « près de chez moi » ; `GET /api/v1/agenda` sert au site et aux abonnements de calendrier.

**Page `/agenda` du site** (hors API) : `GET /agenda?territory=<texte>&type=<type>` rend en HTML, sans script, les mobilisations de la période par défaut (200 au plus), avec les dates en français dans le fuseau de l'événement (Paris par défaut), le statut « Annulé » ou « Reporté » en tête du titre, les liens extérieurs `http(s)` seulement (marqués `rel="noopener noreferrer nofollow external"`) et un lien d'abonnement au flux iCal de la même sélection. Le filtre passe par un formulaire envoyé en GET, seul moyen de filtrer sans script : le territoire choisi apparaît donc dans l'adresse de la page (le serveur ne journalise aucune requête). Un type inconnu est ignoré ; la page répond toujours.

Variables d'environnement du serveur pour le relais :

| Variable | Rôle | Défaut |
|---|---|---|
| `PPF_WRAP_RETENTION_DAYS` | Durée minimale et par défaut de conservation des enveloppes chiffrées (type 1059), depuis leur réception ; un utilisateur peut l'allonger pour sa boîte, jamais la raccourcir | 90 |
| `PPF_WRAP_RETENTION_MAX_DAYS` | Durée la plus longue qu'un utilisateur peut demander pour sa boîte ; une valeur inférieure au minimum est relevée au minimum | 365 |
| `PPF_WRAP_CLEANUP_INTERVAL_MINUTES` | Fréquence de la suppression des enveloppes expirées (0 désactive la tâche, pour les tests) | 60 |
| `PPF_WRAP_MAX_PER_RECIPIENT` | Nombre d'enveloppes gardées par destinataire (les plus récentes) : protection contre l'inondation, non limite d'usage | 5000 |
| `PPF_POST_RATE_PER_MINUTE` | Publications autorisées par minute et par clé publique sur `POST /api/v1/events` | 60 |
| `PPF_POST_GLOBAL_RATE_PER_MINUTE` | Publications autorisées par minute pour tout le serveur, toutes clés confondues | 600 |

Variables d'environnement du serveur pour les revendications proposées et le connecteur d'IA :

| Variable | Rôle | Défaut |
|---|---|---|
| `PPF_PROPOSALS_MAX_PENDING_PER_KEY` | Propositions en attente au même moment pour une clé (une nouvelle version ne compte pas deux fois) | 10 |
| `PPF_PROPOSALS_PER_KEY_PER_DAY` | Envois de propositions (nouvelles versions comprises) par clé et par 24 heures | 5 |
| `PPF_PROPOSALS_MAX_PENDING` | Propositions en attente sur tout le serveur | 1000 |
| `PPF_PROPOSALS_RETENTION_DAYS` | Conservation d'une proposition décidée, après la décision | 30 |
| `PPF_PROPOSALS_CLEANUP_INTERVAL_MINUTES` | Fréquence de la suppression des propositions décidées expirées et de la relance des vérifications manquantes (0 désactive la tâche, pour les tests) | 60 |
| `PPF_AI_BASE_URL` | Adresse de l'API du modèle d'IA, la partie avant `/chat/completions` (par exemple `https://ia.example/v1`) ; https obligatoire, sauf `http://localhost` ou `http://127.0.0.1` pour un modèle sur la même machine ; ni nom d'utilisateur, ni mot de passe, ni paramètre dans l'adresse. Sans elle, pas d'IA | aucune (IA éteinte) |
| `PPF_AI_MODEL` | Nom du modèle chez le service (obligatoire avec `PPF_AI_BASE_URL`) | aucun |
| `PPF_AI_API_KEY_FILE` | Chemin d'un fichier qui contient seulement la clé d'API, si le service en demande une (forme des secrets Docker de `infra/`). La clé n'est jamais la valeur d'une variable : `PPF_AI_API_KEY` est refusée au démarrage | aucune |
| `PPF_AI_JSON_MODE` | `true` pour demander une réponse en JSON strict (`response_format`), que tous les serveurs ne comprennent pas | `false` |
| `PPF_AI_TIMEOUT_SECONDS` | Attente maximale d'une réponse du modèle (1 à 600) | 30 |
| `PPF_AI_MAX_REVIEWS_PER_DAY` | Relectures par l'IA par 24 heures pour tout le serveur (plafond de coût) | 200 |

Une configuration d'IA invalide (adresse http vers un autre hôte, modèle manquant, fichier de clé illisible, `PPF_AI_API_KEY` définie) arrête le serveur au démarrage avec un message qui ne cite jamais l'adresse ni la clé. Les autres valeurs invalides reprennent leur valeur par défaut.

Variables d'environnement du serveur pour l'espace Agir :

| Variable | Rôle | Défaut |
|---|---|---|
| `PPF_HELD_RETENTION_DAYS` | Conservation d'un contenu décidé dans la file de relecture, après la décision | 30 |
| `PPF_HELD_CLEANUP_INTERVAL_MINUTES` | Fréquence du ménage de la file : refus des mobilisations dont la date est passée, effacement des contenus décidés expirés (0 désactive la tâche, pour les tests) | 60 |

Les valeurs invalides reprennent leur valeur par défaut. `PPF_EDITOR_KEYS` sert aussi à reconnaître les fiches d'organisation qui vérifient une clé. Aucune variable ne limite le nombre de contenus en attente (décision de la propriétaire du 7 novembre 2026) ; la limitation de débit de `POST /api/v1/events` reste réglée par `PPF_POST_RATE_PER_MINUTE` et `PPF_POST_GLOBAL_RATE_PER_MINUTE`.

Variables d'environnement du serveur pour les dossiers de contact et les réclamations (M30) :

| Variable | Rôle | Défaut |
|---|---|---|
| `PPF_CONTACT_INBOX_KEY` | Clé publique (hexadécimal ou npub) de la boîte de l'équipe, celle intégrée à l'application pour cet environnement ; sa clé secrète n'est jamais sur un serveur. Vide : les routes `/api/v1/cases` répondent `503 contact_not_open`, sauf en développement où sert la boîte d'exemple (sa clé secrète est publique) ; la boîte d'exemple est refusée en production | vide |
| `PPF_CASE_POW_BITS` | Preuve de travail NIP-13 demandée pour ouvrir un dossier (0 à 32 bits), réglage privé | 16 |
| `PPF_CASE_GOAL_CONTACT_DAYS`, `PPF_CASE_GOAL_BUG_DAYS`, `PPF_CASE_GOAL_SUGGESTION_DAYS`, `PPF_CASE_GOAL_REPORT_DAYS`, `PPF_CASE_GOAL_MODERATION_DAYS`, `PPF_CASE_GOAL_FUNDS_DAYS`, `PPF_CASE_GOAL_TEAM_MEMBER_DAYS`, `PPF_CASE_GOAL_OTHER_DAYS`, `PPF_CASE_GOAL_VERIFICATION_DAYS` | Objectifs internes, en jours (1 à 365 ; 0 pour aucun) ; les délais légaux ne se règlent pas. Le dernier est celui des demandes de vérification (CO-18, D-143) | 15, aucun, aucun, aucun, 15, 30, 30, 30, 15 |
| `PPF_CONTACT_RETENTION_INTERVAL_MINUTES` | Fréquence des durées de conservation (clôture après 60 jours sans nouvelle de la personne, effacement, anonymisation, archives juridiques) ; 0 désactive la tâche, pour les tests | 1440 |

Variables d'environnement du serveur pour l'archivage horodaté (D-111, `docs/integration/archivage-horodate.md`, section 7 ; hôtes contactés : `docs/integration/archivage-egress.md`) :

| Variable | Rôle | Défaut |
|---|---|---|
| `PPF_ARCHIVE_ENABLED` | `true` ou `false` : le serveur contacte-t-il les services d'horodatage ? Éteint, il ne contacte personne, met quand même les empreintes dans la file et sert les preuves déjà gardées | allumé avec `PPF_ENVIRONMENT=production`, éteint ailleurs |
| `PPF_ARCHIVE_AGGREGATORS` | Adresses de base des agrégateurs OpenTimestamps, séparées par des virgules ; deux au moins, car un lot ne compte qu'avec deux réponses | les quatre du client officiel : `https://a.pool.opentimestamps.org`, `https://b.pool.opentimestamps.org`, `https://a.pool.eternitywall.com`, `https://ots.btc.catallaxy.com` |
| `PPF_ARCHIVE_CALENDARS` | Calendriers que le serveur peut interroger pour compléter une preuve : noms d'hôtes ou motifs `*.domaine`, séparés par des virgules | `*.calendar.opentimestamps.org`, `*.calendar.eternitywall.com`, `*.calendar.catallaxy.com` |
| `PPF_ARCHIVE_EXPLORERS` | Exactement deux explorateurs Esplora, sur deux hôtes différents | `https://mempool.space/api`, `https://blockstream.info/api` |
| `PPF_ARCHIVE_TSA_URL` | Autorité d'horodatage RFC 3161 ; `off` pour s'en passer (OpenTimestamps seul) | `https://freetsa.org/tsr` |
| `PPF_ARCHIVE_BATCH_MINUTES` | Minutes entre deux lots (de 5 à 1440) | 60 |
| `PPF_ARCHIVE_UPGRADE_MINUTES` | Minutes entre deux tours de mise à niveau et de vérification des preuves, avec les jetons RFC 3161 manquants (de 5 à 1440) | 60 |
| `PPF_ARCHIVE_TIMEOUT_SECONDS` | Attente maximale d'une réponse, par requête (de 1 à 120) | 30 |
| `https.proxyHost`, `https.proxyPort` (propriétés de la JVM) ou `HTTPS_PROXY` (ou `https_proxy`) | Mandataire HTTP par lequel passent les requêtes de l'archivage (tunnel `CONNECT`, le TLS reste de bout en bout), `http://hôte:port` ; pas d'authentification ; lu seulement quand l'archivage est allumé ; `NO_PROXY` n'est pas lu | aucun |

Adresses : `https`, ou `http` vers `localhost` ou `127.0.0.1` seulement (faux service sur la même machine) ; ni nom d'utilisateur, ni mot de passe, ni paramètre, ni fragment. Une adresse ou un mandataire invalide arrête le serveur au démarrage avec un message qui ne cite jamais la valeur ; les nombres invalides reprennent leur valeur par défaut. Les adresses de calendrier lues dans les preuves ne sont suivies que si elles sont exactement `https://<hôte>` avec un hôte de `PPF_ARCHIVE_CALENDARS`.

### Sur le serveur : migration Flyway `V14__archives.sql`

| Table | Rôle |
|---|---|
| `archive_proof` | Une ligne par empreinte horodatée : `digest` (32 octets, clé), `state` (`queued`, `pending`, `anchored`, `verified`), `requested_on` (jour UTC de la demande, une date), `batch_root` (racine du lot), `ots` (preuve `.ots`, 256 Kio au plus), `bitcoin_height`, `block_hash`, `block_time` (seulement pour `verified`), `rfc3161_token`, `tsa_time`, `tsa_cert_sha256` (ensemble ou pas du tout, les mêmes pour tout un lot). Jamais effacée par l'application ; aucune donnée personnelle |

## 5 bis. Export ouvert (M34, S-48, D-101)

Conception : `docs/integration/export-ouvert.md`. Tout se lit sans compte ; rien n'est journalisé ; chaque réponse porte `ETag: "<sha256 du corps>"` et `Cache-Control: public, no-cache`.

**Catalogue** (`GET /api/v1/export`, format 1) :

```json
{"format":1,"updated_at":1794000000,"publisher":"Politisation Populaire Française",
 "license":{"status":"a-decider","text":"…","url":null},
 "editorial_keys":["<hex>"],
 "datasets":[{"id":"voir-mesures","title":"Chiffres de l’observatoire","description":"…","space":"voir","version":1,
   "schema":"/api/v1/export/schemas/voir-mesures-1.schema.json",
   "files":[{"format":"json","url":"/api/v1/export/voir-mesures.json","sha256":"…","bytes":1234,"rows":12},
            {"format":"csv","url":"/api/v1/export/voir-mesures.csv","sha256":"…","bytes":987,"rows":12}]}]}
```

- `updated_at` : le `created_at` du contenu exporté le plus récent (null si rien n'est publié) ; les mêmes contenus donnent les mêmes octets, donc le même `ETag`.
- `license.status` : `choisie` depuis le 8 novembre 2026 (D-103), avec `text` (les deux licences et ce qui reste aux auteurs) et `url` (`/donnees#licence`) ; `a-decider` avant ce choix. Chaque jeu porte en plus sa licence : `license` = `{"id":"CC-BY-4.0",…}` pour `contenus` (sauf les types dont le texte reste à son auteur : droits de réponse, réponses des candidats, revendications, témoignages), `{"id":"etalab-2.0",…}` pour les tableaux (identifiants SPDX, nom, adresse du texte officiel).
- Le jeu `contenus` (fichier `contenus.json`, sans schéma) est un tableau JSON des événements signés (section 2) : la dernière version de chaque adresse (même règle qu'à la section 5), types 30023 et 31923, **signés par les seules clés de l'équipe éditoriale** (`editorial_keys`), triés par type, clé puis identifiant `d`. Les contenus des comptes citoyens ne sont jamais rassemblés dans un fichier.
- Les autres jeux sont des tableaux dérivés de ces événements : en JSON, un tableau d'objets, une propriété par colonne, `null` pour une cellule vide ; en CSV (RFC 4180), UTF-8 sans marque d'ordre, virgule, fin de ligne CRLF, première ligne des noms de colonnes, nombres avec un point et sans exposant (un montant garde ses centimes : `4210345.60`), et une apostrophe devant un texte qui commence par `=`, `+`, `-`, `@`, une tabulation ou un retour chariot (protection contre l'injection de formules ; le JSON garde la valeur exacte).
- **Schéma** de chaque jeu : JSON Schema 2020-12, `<jeu>-<version>.schema.json`. Une colonne ajoutée à la fin garde la version ; toute autre modification crée la version suivante, l'ancienne restant servie six mois.
- Chaque ligne nomme le contenu d'où elle vient (`content`, adresse stable `kind:pubkey:d`), sa version (`version`, identifiant de l'événement, à retrouver dans `contenus.json` pour vérifier la signature) et sa source.

**Jeux de « Voir », version 1** (`server/.../voir/VoirDatasets.kt`) :

| Jeu | Une ligne par | Colonnes |
|---|---|---|
| `voir-mesures` | valeur d'un indicateur, source par source | `content`, `indicator_title`, `unit`, `measure_id`, `date`, `value`, `part`, `part_label`, `occasion`, `place`, `reliability`, `declarative` (`oui` ou `non`), `source_kind`, `source_name`, `source_url`, `source_date`, `version` |
| `voir-partis-aides` | année d'aide publique d'un parti | `content`, `party_name`, `year`, `amount_eur`, `decree`, `source_url`, `version` |
| `voir-partis-sieges` | nombre de sièges d'un parti dans une assemblée, source par source | `content`, `party_name`, `chamber`, `seats`, `date`, `source_kind`, `source_name`, `source_url`, `version` |

Aucun tableau des personnes, des affaires ni des peines avant la relecture de l'avocat (RGPD, article 10) : ces contenus restent dans `contenus.json`, comme dans l'API. Les autres pôles ajoutent leurs jeux par l'interface `OpenDataset` (`server/.../export/OpenDataset.kt`), chacun dans son fichier.

**Page du site** : `/donnees`, lisible sans JavaScript, liée en bas de chaque page.
