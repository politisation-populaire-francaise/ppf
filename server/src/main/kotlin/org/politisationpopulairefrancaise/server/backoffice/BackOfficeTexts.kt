package org.politisationpopulairefrancaise.server.backoffice

/**
 * Every French text of the back-office, kept together (the web module has no resource mechanism; one
 * object of constants, as the contract allows). No em dash, typographic apostrophes.
 */
object BackOfficeTexts {
    const val SITE_NAME: String = "Espace de l’équipe PPF"
    const val RELYING_PARTY_NAME: String = "Équipe PPF"
    const val SKIP_LINK: String = "Aller au contenu"
    const val NAV_LABEL: String = "Navigation de l’équipe"
    const val NAV_DASHBOARD: String = "Tableau de bord"
    const val NAV_APPROVALS: String = "Validations à deux"
    const val NAV_TEAM: String = "Équipe"
    const val NAV_JOURNAL: String = "Journal"
    const val NAV_SESSIONS: String = "Séances"
    const val NAV_KEYS: String = "Mes clés"
    const val NAV_REQUISITIONS: String = "Réquisitions"
    const val NAV_PLATFORM_KEYS: String = "Clés de la plateforme"
    const val SIGN_OUT: String = "Se déconnecter"
    const val FOOTER_PRIVACY: String = "Aucun traceur, aucune ressource extérieure, aucune adresse IP enregistrée."
    const val FOOTER_JOURNAL: String = "Chaque action est inscrite dans le journal de l’équipe, que personne ne peut modifier."

    const val ACTOR_SYSTEM: String = "système"
    const val ACTOR_UNKNOWN: String = "inconnu"
    const val DEFAULT_KEY_NAME: String = "Clé principale"
    const val DEFAULT_BACKUP_KEY_NAME: String = "Clé de secours"
    const val QUEUE_ACTION_FAILED: String = "L’action n’a pas pu être faite. Rien n’a changé ; réessayez plus tard."
    const val REASON_ORGANISATION_UNVERIFIED: String = "L’organisation qui a désigné ce validateur n’est plus vérifiée."
    const val REASON_PERMANENT_HINT: String = "Le motif est conservé sans limite dans le journal de l’équipe : n’y écrivez rien de personnel."
    const val WIREGUARD_REMINDER: String = "Pensez aussi à faire retirer du serveur le profil WireGuard des appareils de ce membre."
    const val ALERT_JOURNAL_BROKEN: String = "Le journal de l’équipe a été modifié ou raccourci en dehors de l’application : à examiner tout de suite."
    const val ALERT_SIGNER_JOURNAL_BROKEN: String = "Journal du service de signature : la copie a trouvé une rupture de la chaîne d’empreintes. Copie arrêtée : examinez-la, puis marquez l’alerte traitée."
    const val ALERT_ORGANISATIONS_SHRANK: String = "Organisations vérifiées : liste vide ou réduite de plus de moitié. Aucun validateur suspendu, leurs séances sont refusées. Vérifiez l’annuaire, puis marquez l’alerte traitée."

    // Layout (D-255): side navigation by groups, header, breadcrumb
    const val MARK: String = "PPF"
    const val NAV_MENU: String = "Menu"
    const val NAV_GROUP_MODERATION: String = "Modération et files"
    const val NAV_GROUP_EDITORIAL: String = "Rédaction"
    const val NAV_GROUP_TEAM: String = "Équipe"
    const val NAV_GROUP_SECURITY: String = "Sécurité et journal"
    const val NAV_GROUP_ACCOUNT: String = "Mon compte"
    const val NAV_ROLES: String = "Rôles et permissions"
    const val NAV_PENDING: String = "en attente"
    const val CRUMBS_LABEL: String = "Fil d’Ariane"
    const val HEADER_NO_ROLE: String = "Aucun rôle"
    const val HEADER_MORE_ROLES: String = "et"
    const val HEADER_MORE_ROLES_END: String = "autre(s)"

    // Dashboard blocks (D-256)
    const val DASHBOARD_LEAD: String = "Voici ce qui attend l’équipe, du plus urgent au moins urgent."
    const val STAT_PENDING: String = "En attente"
    const val STAT_PENDING_HINT: String = "dans les files que vous voyez"
    const val STAT_OVERDUE: String = "En retard"
    const val STAT_OVERDUE_HINT: String = "échéance dépassée"
    const val STAT_NEAR: String = "Échéance proche"
    const val STAT_NEAR_HINT: String = "à traiter très vite"
    const val STAT_APPROVALS: String = "Validations à deux"
    const val STAT_APPROVALS_HINT: String = "attendent votre accord"
    const val STAT_REPORTS: String = "Signalements ouverts"
    const val STAT_REPORTS_HINT: String = "contenus signalés à examiner"
    const val STAT_REPORTS_UNPLUGGED: String = "file pas encore branchée"
    const val QUEUES_SHARE: String = "Répartition par file"
    const val RECENT_TITLE: String = "Activité récente de l’équipe"
    const val RECENT_EMPTY: String = "Le journal est encore vide."
    const val RECENT_ALL: String = "Ouvrir le journal"
    const val TEAM_STATE_TITLE: String = "État de l’équipe"
    const val TEAM_STATE_ACTIVE: String = "Membres actifs"
    const val TEAM_STATE_SUSPENDED: String = "Comptes coupés"
    const val TEAM_STATE_INVITATIONS: String = "Invitations en cours"
    const val TEAM_STATE_NO_BACKUP: String = "Comptes sans clé de secours"
    const val TEAM_STATE_EXPIRING: String = "Accès temporaires qui expirent sous 7 jours"
    const val TEAM_STATE_NONE: String = "aucun"
    const val TEAM_STATE_OPEN: String = "Voir l’équipe"
    const val SHORTCUTS_TITLE: String = "Raccourcis"
    const val SHORTCUT_INVITE: String = "Inviter un membre"
    const val SHORTCUT_ROLES: String = "Voir les rôles et permissions"
    const val SHORTCUT_KEYS: String = "Gérer mes clés d’accès"

    // Team pages (D-257)
    const val TEAM_LEAD: String = "Les membres de l’équipe, leurs rôles et l’état de leur accès. Un membre est un pseudonyme : jamais un nom, jamais une adresse e-mail."
    const val TEAM_KEYS: String = "Clés"
    const val TEAM_ONE_KEY: String = "pas de clé de secours"
    const val TEAM_LAST_USE: String = "Dernier usage d’une clé"
    const val TEAM_NEVER: String = "jamais"
    const val TEAM_FILTER_TITLE: String = "Filtrer les membres"
    const val TEAM_FILTER_ROLE: String = "Rôle"
    const val TEAM_FILTER_STATUS: String = "État"
    const val TEAM_FILTER_ALL_ROLES: String = "Tous les rôles"
    const val TEAM_FILTER_ALL_STATUS: String = "Tous les états"
    const val TEAM_FILTER_BUTTON: String = "Filtrer"
    const val TEAM_FILTER_RESET: String = "Tout afficher"
    const val TEAM_EMPTY: String = "Aucun membre ne correspond à ces filtres."
    const val TEAM_SHOWN: String = "membre(s) affiché(s) sur"
    const val INVITE_PAGE_TITLE: String = "Inviter un membre"
    const val INVITE_LEAD: String = "Une invitation crée un lien à usage unique, valable 48 heures. La personne l’ouvre à travers le tunnel de l’équipe, enregistre sa clé d’accès, puis une clé de secours."
    const val INVITE_WHO: String = "Qui invitez-vous ?"
    const val INVITE_PSEUDONYM_HINT: String = "De 2 à 40 caractères. Ce pseudonyme apparaîtra dans le journal de l’équipe."
    const val INVITE_ROLES_HINT: String = "Cochez un ou plusieurs rôles, ou aucun pour décider plus tard. Chaque rôle proposé attendra l’accord d’une deuxième personne."
    const val INVITE_OPTIONS: String = "Options"
    const val INVITE_END_HINT: String = "Laissez vide pour un accès sans date de fin. À l’échéance, le serveur retire les rôles tout seul."
    const val INVITE_CANCEL: String = "Annuler"
    const val INVITE_ISSUED_LEAD: String = "L’invitation est créée pour"
    const val INVITE_ISSUED_WARNING: String = "Ce lien ne sera plus jamais affiché. Copiez-le maintenant."
    const val INVITE_ISSUED_NEXT: String = "Et ensuite ?"
    const val INVITE_ISSUED_STEP_1: String = "Copiez le lien et transmettez-le à la personne par un canal sûr, avec son profil WireGuard."
    const val INVITE_ISSUED_STEP_2: String = "Elle l’ouvre dans les 48 heures et enregistre sa clé d’accès, puis une clé de secours."
    const val INVITE_ISSUED_STEP_3: String = "Une deuxième personne valide les rôles proposés dans « Validations à deux »."
    const val INVITE_ISSUED_ROLES: String = "Rôles proposés"
    const val INVITE_ISSUED_EXPIRES: String = "Le lien expire le"
    const val INVITE_ANOTHER: String = "Inviter une autre personne"
    const val INVITE_BACK: String = "Revenir à l’équipe"
    const val MEMBER_SELF: String = "C’est votre compte."
    const val MEMBER_ACTIVE_ROLES: String = "Rôles en cours"
    const val MEMBER_NO_ACTIVE_ROLE: String = "Aucun rôle en cours."
    const val MEMBER_HISTORY: String = "Historique des rôles"
    const val MEMBER_GRANT_STATE: String = "État"
    const val MEMBER_GRANT_END: String = "Fin"
    const val MEMBER_GRANT_NO_END: String = "sans date de fin"
    const val MEMBER_KEYS_NONE: String = "Aucune clé enregistrée."
    const val MEMBER_DANGER_ZONE: String = "Actions sensibles"
    const val MEMBER_DANGER_LEAD: String = "Deux gestes différents : la coupure d’urgence suspend tout de suite et peut être annulée ; le retrait est définitif."
    const val ROLES_TITLE: String = "Rôles et permissions"
    const val ROLES_LEAD: String = "Chaque rôle ne donne que ce qu’il faut. Un membre peut avoir plusieurs rôles ; ses permissions s’additionnent. Tant qu’un compte n’a qu’une seule clé d’accès, ses permissions attendent la clé de secours."
    const val ROLES_CARDS_TITLE: String = "Les rôles, du plus simple au plus étendu"
    const val ROLES_MATRIX_TITLE: String = "Qui peut faire quoi"
    const val ROLES_MATRIX_HINT: String = "Une ligne par permission, une colonne par rôle. Sur un petit écran, faites défiler le tableau vers la droite."
    const val ROLES_PERMISSION: String = "Permission"
    const val ROLES_YES: String = "oui"
    const val ROLES_NO: String = "non"
    const val ROLES_COUNT: String = "permission(s)"
    const val ROLES_DETAILS: String = "Voir ce que ce rôle permet"
    const val ROLES_YOURS: String = "votre rôle"
    const val ROLES_GRANTED_BY_ADMINS: String = "Attribué par un administrateur, avec l’accord d’une deuxième personne."
    const val ROLES_GRANTED_BY_SUPER: String = "Attribué par un super-administrateur, avec l’accord d’un deuxième super-administrateur."

    private val roleDescriptions: Map<String, String> = mapOf(
        "moderator" to "Relit ce que les citoyens publient et décide des signalements : mobilisations, appels, témoignages, revendications, salons. Ne gère ni l’équipe ni les réglages.",
        "editor" to "Rédige, relit et publie les contenus de « Comprendre » et de « Voir », traite les droits de réponse et les demandes de vérification.",
        "organisation_verifier" to "Vérifie les organisations qui demandent à figurer dans l’annuaire d’« Agir ». Rien d’autre.",
        "validator" to "Bénévole désigné par une organisation vérifiée : ouvre sa propre séance pour valider des comptes en personne. Rien d’autre.",
        "elected_certifier" to "Contrôle le mandat des élus qui demandent un compte certifié, et retire une certification.",
        "admin" to "Gère l’équipe : invitations, rôles, coupures d’urgence, journal, réquisitions judiciaires, clés de la plateforme, réclamations réservées.",
        "super_admin" to "A toutes les permissions, et lui seul nomme ou retire les administrateurs. Il en faut au moins deux, chacun avec une clé de sécurité.",
    )

    /** One plain sentence saying what [role] allows (invitation form, page of the roles). */
    fun roleDescription(role: TeamRole): String = roleDescriptions[role.id].orEmpty()

    const val PERMISSION_GROUP_TEAM: String = "Équipe et sécurité"
    const val PERMISSION_GROUP_MODERATION: String = "Modération"
    const val PERMISSION_GROUP_EDITORIAL: String = "Rédaction"
    const val PERMISSION_GROUP_CONTACT: String = "Échanges et réclamations"
    const val PERMISSION_GROUP_VALIDATION: String = "Validation en personne et élus"

    private val permissionLabels: Map<String, String> = mapOf(
        "team.manage_admins" to "Nommer et retirer les administrateurs et les super-administrateurs",
        "team.invite" to "Inviter une personne dans l’équipe",
        "team.grant" to "Demander un rôle pour un membre et valider ces demandes",
        "team.revoke" to "Retirer un rôle, couper un accès en urgence, retirer un membre",
        "audit.read" to "Lire et exporter le journal de l’équipe",
        "settings.manage" to "Modifier les réglages de la plateforme",
        "legal.requisition" to "Répondre à une réquisition judiciaire (toujours à deux)",
        "platform.keys" to "Préparer les cérémonies des clés de la plateforme",
        "reports.decide" to "Décider des signalements de contenus",
        "appeals.decide" to "Examiner les recours (jamais sur sa propre décision)",
        "pharos.record" to "Enregistrer une transmission à PHAROS",
        "queue.agir.held.decide" to "Relire les mobilisations et les appels d’« Agir »",
        "queue.agir.testimonies.decide" to "Relire les témoignages",
        "queue.agir.organisations.decide" to "Vérifier les organisations de l’annuaire d’« Agir »",
        "queue.revendications.proposals.decide" to "Relire les revendications proposées",
        "queue.groups.creations.decide" to "Décider des créations de salons retenues",
        "queue.groups.orphans.decide" to "Confier les salons restés sans administrateur",
        "queue.decider.deliberation.decide" to "Modérer les propositions et les amendements des délibérations",
        "queue.decider.validation_sessions.decide" to "Examiner les séances de validation au rythme anormal",
        "queue.decider.petitions.decide" to "Approuver les pétitions officielles liées aux revendications",
        "editorial.comprendre.write" to "Rédiger les brouillons de « Comprendre »",
        "editorial.voir.write" to "Rédiger les brouillons de « Voir »",
        "queue.editorial.comprendre.review" to "Relire les contenus de « Comprendre »",
        "queue.editorial.comprendre.publish" to "Publier les contenus de « Comprendre » (à deux)",
        "queue.editorial.voir.review" to "Relire les contenus de « Voir »",
        "queue.editorial.voir.publish" to "Publier les contenus de « Voir » (à deux)",
        "rightofreply.decide" to "Décider des droits de réponse",
        "contact.verification" to "Traiter les demandes de vérification de « Comprendre »",
        "contact.triage" to "Trier la boîte des échanges et des réclamations",
        "contact.data_rights" to "Traiter les demandes sur les données personnelles (RGPD)",
        "contact.legal_hold" to "Demander ou confirmer une archive juridique (à deux)",
        "contact.restricted" to "Lire les réclamations réservées aux administrateurs",
        "validation.session.open" to "Ouvrir sa propre séance de validation en personne",
        "elected.certify" to "Certifier le compte d’un élu",
        "elected.revoke" to "Retirer la certification d’un élu",
    )

    /**
     * French label of a permission; for a queue plugged later, the title its pole gave ([queueTitle]), and
     * the identifier itself as a last resort.
     */
    fun permission(id: String, queueTitle: String? = null): String =
        permissionLabels[id] ?: queueTitle?.let { "Décider dans la file « $it »" } ?: id

    /** The group of a permission in the matrix of the roles. */
    fun permissionGroup(id: String): String = when {
        id.startsWith("editorial.") || id.startsWith("queue.editorial.") || id == "rightofreply.decide" || id == "contact.verification" -> PERMISSION_GROUP_EDITORIAL
        id.startsWith("contact.") -> PERMISSION_GROUP_CONTACT
        id.startsWith("validation.") || id.startsWith("elected.") || id == "queue.decider.validation_sessions.decide" -> PERMISSION_GROUP_VALIDATION
        id.startsWith("queue.") || id.startsWith("reports.") || id.startsWith("appeals.") || id.startsWith("pharos.") -> PERMISSION_GROUP_MODERATION
        else -> PERMISSION_GROUP_TEAM
    }

    val PERMISSION_GROUPS: List<String> =
        listOf(PERMISSION_GROUP_MODERATION, PERMISSION_GROUP_EDITORIAL, PERMISSION_GROUP_CONTACT, PERMISSION_GROUP_VALIDATION, PERMISSION_GROUP_TEAM)

    // Queues and items
    const val QUEUE_LEAD_COUNT: String = "élément(s) en attente"
    const val QUEUE_ITEM: String = "Élément"
    const val QUEUE_OPEN_ITEM: String = "Examiner"
    const val ITEM_CRUMB: String = "Élément à examiner"
    const val ITEM_CONTENT: String = "Contenu à examiner"
    const val NO_DEADLINE: String = "sans échéance"
    const val KEYS_LIST_TITLE: String = "Clés enregistrées"
    const val KEYS_NAME: String = "Nom"
    const val JOURNAL_INTEGRITY: String = "Intégrité du journal"
    const val JOURNAL_FILTER_RESET: String = "Effacer les filtres"
    const val JOURNAL_ACTION_QUEUE: String = "Action sur une file"
    const val JOURNAL_ACTION_SECTION: String = "Action dans une section"
    const val SIGN_IN_PRIVATE: String = "Espace réservé à l’équipe de PPF, sur invitation."
    const val CONFIRM_WHY: String = "Vos choix sont gardés : rien n’est à saisir de nouveau."

    // Roles
    const val ROLE_SUPER_ADMIN: String = "Super-administrateur"
    const val ROLE_ADMIN: String = "Administrateur"
    const val ROLE_MODERATOR: String = "Modérateur"
    const val ROLE_EDITOR: String = "Éditeur"
    const val ROLE_ORGANISATION_VERIFIER: String = "Vérification des organisations"
    const val ROLE_VALIDATOR: String = "Validateur"
    const val ROLE_ELECTED_CERTIFIER: String = "Certification des élus"

    // Ceremonies (messages read by the script from data attributes)
    const val CEREMONY_WORKING: String = "Suivez les indications de votre appareil ou de votre clé de sécurité…"
    const val CEREMONY_FAILED: String = "La clé n’a pas répondu ou l’opération a été annulée. Vous pouvez réessayer."
    const val CEREMONY_UNSUPPORTED: String = "Ce navigateur ne gère pas les clés d’accès. Utilisez un navigateur récent (Firefox, Chrome, Edge ou Safari)."
    const val NOSCRIPT: String = "La connexion par clé d’accès demande JavaScript (un seul petit fichier, hébergé par PPF). Le reste de l’espace de l’équipe fonctionne sans."

    // Sign-in
    const val SIGN_IN_TITLE: String = "Connexion"
    const val SIGN_IN_INTRO: String = "L’espace de l’équipe s’ouvre avec votre clé d’accès (Windows Hello, téléphone, gestionnaire de mots de passe) ou votre clé de sécurité. Il n’y a aucun mot de passe."
    const val SIGN_IN_BUTTON: String = "Se connecter avec ma clé d’accès"
    const val SIGN_IN_HELP: String = "Votre appareil vous demandera votre code, votre empreinte ou votre visage : c’est la double authentification."

    // Invitation
    const val ENROL_TITLE: String = "Rejoindre l’équipe"
    const val ENROL_INTRO: String = "Vous avez été invité à rejoindre l’équipe de PPF sous le pseudonyme suivant :"
    const val ENROL_EXPLAIN: String = "Enregistrez une clé d’accès sur cet appareil ou une clé de sécurité. PPF ne garde que sa partie publique ; aucune adresse e-mail, aucun mot de passe."
    const val ENROL_KEY_NAME: String = "Nom de cette clé (pour la reconnaître)"
    const val ENROL_BUTTON: String = "Enregistrer ma clé d’accès"
    const val ENROL_BACKUP: String = "Ajoutez ensuite une deuxième clé, de secours : elle est demandée avant toute permission de l’équipe."
    const val INVITATION_GONE_TITLE: String = "Invitation expirée ou déjà utilisée"
    const val INVITATION_GONE_TEXT: String = "Ce lien n’est plus valable. Une invitation sert une seule fois et dure 48 heures. Demandez-en une nouvelle à la personne qui vous a invité."

    // Dashboard
    const val DASHBOARD_TITLE: String = "Tableau de bord"
    const val DASHBOARD_HELLO: String = "Bonjour"
    const val BACKUP_KEY_MISSING: String = "Votre compte n’a qu’une seule clé. Ajoutez une clé de secours pour obtenir les permissions de vos rôles."
    const val BACKUP_KEY_LINK: String = "Ajouter une clé de secours"
    const val ALERTS_TITLE: String = "Alertes"
    const val ALERT_DISMISS: String = "Marquer comme traitée"
    const val ALERT_OPEN: String = "Voir"
    const val PRIORITIES_TITLE: String = "À traiter en premier"
    const val PRIORITIES_EMPTY: String = "Rien d’urgent : aucun élément n’approche de son échéance."
    const val QUEUES_TITLE: String = "Files"
    const val QUEUES_EMPTY: String = "Aucune file ne vous concerne pour l’instant."
    const val QUEUE_UNAVAILABLE: String = "indisponible"
    const val APPROVALS_WAITING: String = "Demandes de validation à deux en attente de votre accord"
    const val OVERDUE: String = "Échéance dépassée"
    const val NEAR_DEADLINE: String = "Échéance proche"
    const val DEADLINE: String = "Échéance"
    const val LEVEL: String = "Importance"
    const val RECEIVED: String = "Reçu le"
    const val PENDING_COUNT_ZERO: String = "rien en attente"

    // Queues
    const val QUEUE_EMPTY: String = "Rien n’attend dans cette file."
    const val QUEUE_NEXT: String = "Éléments suivants"
    const val QUEUE_BACK: String = "Retour à la file"
    const val ITEM_ACTIONS: String = "Décision"
    const val ITEM_NO_ACTION: String = "Aucune action possible : cet élément est déjà décidé ou n’existe plus."
    const val REASON_LABEL: String = "Motif"
    const val REASON_REQUIRED_HINT: String = "obligatoire, montré à l’auteur"
    const val REASON_OPTIONAL_HINT: String = "facultatif"
    const val CHOICE_TEXT_HINT: String = "Une clé publique ou un identifiant, inscrit dans le journal."
    const val TWO_PERSON_HINT: String = "Cette action attendra l’accord d’une deuxième personne."
    const val SENSITIVE_HINT: String = "Votre clé vous sera redemandée si la dernière vérification date de plus de 5 minutes."

    // Team
    const val TEAM_TITLE: String = "Équipe"
    const val TEAM_MEMBERS: String = "Membres"
    const val TEAM_PSEUDONYM: String = "Pseudonyme"
    const val TEAM_STATUS: String = "État"
    const val TEAM_ROLES: String = "Rôles"
    const val TEAM_SINCE: String = "Depuis le"
    const val TEAM_NO_ROLE: String = "aucun"
    const val STATUS_ACTIVE: String = "actif"
    const val STATUS_SUSPENDED: String = "coupé"
    const val STATUS_REMOVED: String = "retiré"
    const val INVITE_TITLE: String = "Inviter une personne"
    const val INVITE_PSEUDONYM: String = "Pseudonyme (jamais une adresse e-mail)"
    const val INVITE_ROLES: String = "Rôles proposés"
    const val INVITE_ORGANISATION: String = "Clé publique de l’organisation vérifiée qui désigne le validateur (obligatoire pour le rôle Validateur)"
    const val INVITE_END: String = "Date de fin des rôles (facultatif, pour un accès temporaire)"
    const val INVITE_BUTTON: String = "Créer le lien d’invitation"
    const val INVITE_ISSUED_TITLE: String = "Lien d’invitation"
    const val INVITE_ISSUED_TEXT: String = "Transmettez ce lien à la personne par un canal sûr, avec son profil WireGuard. Il ne sera plus jamais affiché, sert une seule fois et expire dans 48 heures :"
    const val INVITE_LINK_LABEL: String = "Lien à copier"
    const val INVITATIONS_PENDING: String = "Invitations en cours"
    const val INVITATION_WITHDRAW: String = "Retirer l’invitation"
    const val INVITATION_EXPIRES: String = "expire le"
    const val MEMBER_KEYS: String = "Clés enregistrées"
    const val MEMBER_GRANTS: String = "Rôles et historique"
    const val MEMBER_GRANT_ACTIVE: String = "en cours"
    const val MEMBER_GRANT_EXPIRED: String = "échu"
    const val MEMBER_GRANT_REVOKED: String = "retiré"
    const val MEMBER_GRANT_SUSPENDED: String = "suspendu (organisation plus vérifiée)"
    const val MEMBER_GRANT_UNTIL: String = "jusqu’au"
    const val MEMBER_GRANT_ORGANISATION: String = "désigné par l’organisation"
    const val MEMBER_REVOKE_ROLE: String = "Retirer ce rôle"
    const val MEMBER_REQUEST_ROLE: String = "Demander un rôle"
    const val MEMBER_ROLE: String = "Rôle"
    const val MEMBER_REQUEST_BUTTON: String = "Envoyer la demande"
    const val MEMBER_CUT_TITLE: String = "Coupure d’urgence"
    const val MEMBER_CUT_TEXT: String = "Suspend en un geste toutes les sessions, tous les rôles et toutes les clés de ce compte. À utiliser si un appareil ou une clé est perdu ou volé. C’est réversible : un deuxième super-administrateur peut réintégrer le compte."
    const val MEMBER_CUT_BUTTON: String = "Couper l’accès maintenant"
    const val MEMBER_REMOVE_TITLE: String = "Retirer de l’équipe"
    const val MEMBER_REMOVE_TEXT: String = "Retire définitivement la personne de l’équipe ; ses clés sont effacées et sa trace reste dans le journal. Pour un administrateur ou un super-administrateur, la demande attend l’accord d’un deuxième super-administrateur."
    const val MEMBER_SUSPENDED: String = "Ce compte est coupé : ses rôles et ses clés sont conservés mais inutilisables. Supprimez ci-dessous une clé perdue ou volée avant toute réintégration."
    const val MEMBER_KEY_DELETE: String = "Supprimer cette clé"
    const val MEMBER_REINSTATE_TITLE: String = "Réintégrer"
    const val MEMBER_REINSTATE_TEXT: String = "Rend au compte ses rôles et ses clés restantes. La demande attend l’accord d’un deuxième super-administrateur."
    const val MEMBER_REINSTATE_BUTTON: String = "Demander la réintégration"
    const val MEMBER_REMOVE_BUTTON: String = "Retirer ce membre"

    // Approvals
    const val APPROVALS_TITLE: String = "Validations à deux"
    const val APPROVALS_INTRO: String = "Certaines actions attendent l’accord d’une deuxième personne qui a la même permission. La personne qui demande ne peut pas valider sa propre demande. Une demande expire après 7 jours."
    const val APPROVALS_EMPTY: String = "Aucune demande en attente."
    const val APPROVAL_REQUESTED_BY: String = "Demandé par"
    const val APPROVAL_ON: String = "le"
    const val APPROVAL_EXPIRES: String = "expire le"
    const val APPROVAL_APPROVE: String = "Valider"
    const val APPROVAL_REFUSE: String = "Refuser"
    const val APPROVAL_CANCEL: String = "Annuler ma demande"
    const val APPROVAL_YOURS: String = "Votre demande : une autre personne doit la valider."
    const val APPROVAL_GRANT: String = "Attribuer le rôle"
    const val APPROVAL_REVOKE: String = "Retirer le rôle"
    const val APPROVAL_QUEUE: String = "Action sur une file"
    const val APPROVAL_REMOVE: String = "Retirer définitivement de l’équipe"
    const val APPROVAL_REINSTATE: String = "Réintégrer dans l’équipe"
    const val APPROVAL_TO: String = "à"
    const val APPROVAL_REQUISITION: String = "Réquisition judiciaire : recherche dans le registre légal"

    // Judicial requisitions (legal register, D-077)
    const val REQUISITIONS_TITLE: String = "Réquisitions judiciaires"
    const val REQUISITIONS_INTRO: String = "Le registre légal ne s’ouvre que sur une réquisition judiciaire écrite (officier de police judiciaire, procureur de la République, juge d’instruction, ou juge saisi par une victime). Vérifiez d’abord qui l’envoie et sur quelle base légale."
    const val REQUISITIONS_CONTENT: String = "Le registre ne contient que des données pseudonymes, gardées un an : la clé publique et les pseudonymes successifs de chaque compte, et pour chaque création, modification ou suppression d’un contenu public, son identifiant, sa nature, ses dates et la clé de son auteur. PPF ne collecte aucune adresse IP, aucun e-mail, aucun numéro de téléphone, et ne garde jamais le texte d’un contenu supprimé."
    const val REQUISITIONS_READY: String = "Réponses à télécharger"
    const val REQUISITIONS_READY_TEXT: String = "Une réponse se télécharge une seule fois, en JSON, par la personne qui a fait la demande ou par celle qui l’a validée, dans les 7 jours qui suivent l’accord. Le téléchargement est inscrit dans le journal de l’équipe avec la référence et le nombre de lignes, jamais les lignes elles-mêmes."
    const val REQUISITIONS_READY_NONE: String = "Aucune réponse à télécharger."
    const val REQUISITION_DOWNLOAD: String = "Télécharger la réponse (une seule fois)"
    const val REQUISITIONS_FORM_TITLE: String = "Nouvelle réquisition"
    const val REQUISITION_REFERENCE: String = "Référence de la réquisition (autorité, numéro, date)"
    const val REQUISITION_REFERENCE_HINT: String = "Obligatoire. La référence est conservée sans limite dans le journal de l’équipe : n’y écrivez rien d’autre."
    const val REQUISITION_KEY: String = "Clé publique visée (npub ou 64 caractères hexadécimaux)"
    const val REQUISITION_EVENT: String = "Identifiant d’un contenu visé (64 caractères hexadécimaux)"
    const val REQUISITION_SEARCH_HINT: String = "Indiquez une clé, un contenu, ou les deux (les deux ensemble restreignent la recherche). La recherche n’entre jamais dans le journal."
    const val REQUISITION_FROM: String = "Reçu à partir du (AAAA-MM-JJ)"
    const val REQUISITION_UNTIL: String = "Jusqu’au (AAAA-MM-JJ, inclus)"
    const val REQUISITION_TWO_PERSON: String = "La recherche attendra l’accord d’une deuxième personne qui a la même permission. Votre clé vous sera redemandée si la dernière vérification date de plus de 5 minutes."
    const val REQUISITION_SUBMIT: String = "Demander l’accord d’une deuxième personne"
    const val REQUISITIONS_HISTORY: String = "Réquisitions des 30 derniers jours"
    const val REQUISITIONS_NONE: String = "Aucune réquisition ces 30 derniers jours."
    const val REQUISITION_REFERENCE_SHORT: String = "Référence"
    const val REQUISITION_SEARCH: String = "Recherche"
    const val REQUISITION_STATE: String = "État"
    const val REQUISITION_KEY_SHORT: String = "clé"
    const val REQUISITION_EVENT_SHORT: String = "contenu"
    const val REQUISITION_PERIOD_FROM: String = "reçus du"
    const val REQUISITION_PERIOD_UNTIL: String = "au"
    const val REQUISITION_SEARCH_GONE: String = "effacée après la réponse ou le délai"
    const val REQUISITION_APPROVED_BY: String = "validée par"
    const val REQUISITION_ANSWERED_ROWS: String = "lignes d’opérations et lignes de pseudonymes"
    const val REQUISITION_FILE_NOTE: String = "Registre pseudonyme de PPF (niveau 1), tenu en application de l’article 6, V, A de la LCEN, du décret n° 2021-1362 (articles 3, 5, 6 et 7) et de l’injonction du décret n° 2026-920. Il contient, pour les seuls contenus publics, l’identifiant de l’événement, la nature de l’opération (create, replace, delete), la date de réception par le serveur (UTC, à la seconde), la date indiquée dans l’événement, son type, la clé publique de l’auteur et le type de protocole ; pour une modification ou une suppression, l’identifiant, la date et la clé de la version retirée, jamais son contenu ; pour chaque compte, la clé et les pseudonymes successifs (name, display_name) avec la date de chaque changement. Durée : un an. PPF ne collecte aucune adresse IP ni aucun port, aucun e-mail, aucun numéro de téléphone (article 8 du décret)."

    private val requisitionStates: Map<RequisitionState, String> = mapOf(
        RequisitionState.WAITING to "en attente de l’accord d’une deuxième personne",
        RequisitionState.READY to "validée, réponse à télécharger",
        RequisitionState.ANSWERED to "réponse téléchargée",
        RequisitionState.LAPSED to "validée, mais pas téléchargée dans les 7 jours : à demander de nouveau",
        RequisitionState.REFUSED to "refusée",
        RequisitionState.EXPIRED to "expirée sans accord",
        RequisitionState.CANCELLED to "annulée",
        RequisitionState.FAILED to "impossible",
    )

    fun requisitionState(state: RequisitionState): String = requisitionStates.getValue(state)

    // Journal
    const val JOURNAL_TITLE: String = "Journal de l’équipe"
    const val JOURNAL_INTRO: String = "Une ligne par action. Chaque ligne porte l’empreinte de la précédente : une ligne retirée ou modifiée se voit."
    const val JOURNAL_CHAIN_OK: String = "Chaîne d’empreintes intacte"
    const val JOURNAL_CHAIN_BROKEN: String = "Chaîne d’empreintes rompue à la ligne"
    const val JOURNAL_LINES: String = "lignes"
    const val JOURNAL_TRUNCATED: String = "Fin du journal disparue : la dernière ligne est la"
    const val JOURNAL_TRUNCATED_EXPECTED: String = "alors que ce serveur a vu la ligne"
    const val JOURNAL_HEAD: String = "Dernière ligne, à noter ou à faire horodater pour prouver plus tard que rien n’a été retiré à la fin du journal : n°"
    const val JOURNAL_HEAD_HASH: String = "empreinte"
    const val JOURNAL_FILTERS: String = "Filtrer le journal"
    const val JOURNAL_FROM: String = "Du (AAAA-MM-JJ)"
    const val JOURNAL_UNTIL: String = "Au (AAAA-MM-JJ, inclus)"
    const val JOURNAL_ACCOUNT: String = "Identifiant du compte"
    const val JOURNAL_ACTION: String = "Action (par exemple team ou queue.agir.held)"
    const val JOURNAL_OBJECT: String = "Objet visé (identifiant)"
    const val JOURNAL_FILTER_BUTTON: String = "Filtrer"
    const val JOURNAL_EXPORT: String = "Exporter cette sélection en JSON"
    const val JOURNAL_EMPTY: String = "Aucune ligne pour ces filtres."
    const val JOURNAL_NUMBER: String = "N°"
    const val JOURNAL_DATE: String = "Date"
    const val JOURNAL_WHO: String = "Qui"
    const val JOURNAL_WHAT: String = "Action"
    const val JOURNAL_TARGET: String = "Objet"
    const val JOURNAL_REASON: String = "Motif"
    const val JOURNAL_DETAILS: String = "Détails"
    const val JOURNAL_OLDER: String = "Lignes plus anciennes"

    // Keys
    const val KEYS_TITLE: String = "Mes clés d’accès"
    const val KEYS_INTRO: String = "Gardez au moins deux clés (une principale, une de secours), sur deux appareils différents."
    const val KEYS_CREATED: String = "ajoutée le"
    const val KEYS_USED: String = "dernier usage le"
    const val KEYS_NEVER_USED: String = "jamais utilisée"
    const val KEYS_DELETE: String = "Supprimer cette clé"
    const val KEYS_ADD_TITLE: String = "Ajouter une clé"
    const val KEYS_ADD_NAME: String = "Nom de la nouvelle clé"
    const val KEYS_ADD_BUTTON: String = "Enregistrer une nouvelle clé"
    const val KEYS_FINGERPRINT: String = "empreinte"
    const val KEYS_FINGERPRINT_HINT: String = "L’empreinte de chaque clé (quatre groupes de quatre caractères) sera montrée sur le téléphone de la propriétaire avant qu’elle signe la liste de l’équipe : comparez-la avec elle le jour de la cérémonie. Si une empreinte ne correspond à aucune de vos clés, dites-le aussitôt."
    const val KEYS_FINGERPRINT_UNKNOWN: String = "empreinte illisible"
    const val KEYS_SELF_CUT_TITLE: String = "Appareil ou clé perdu ?"
    const val KEYS_SELF_CUT_TEXT: String = "Coupez tout de suite l’accès de votre compte : sessions, rôles et clés. Un administrateur devra ensuite vous inviter de nouveau."
    const val KEYS_SELF_CUT_BUTTON: String = "Couper l’accès de mon compte"


    // Keys of the platform (D-141)
    const val PLATFORM_TITLE: String = "Clés de la plateforme"
    const val PLATFORM_INTRO: String = "Les contenus de la plateforme sont signés par des clés de travail, une par usage, gardées par le service de signature. La clé racine, sur le téléphone de la propriétaire, certifie ces clés, les révoque et signe la liste de l’équipe. Cette page prépare ce que la racine doit signer ; rien n’est signé ici."
    const val PLATFORM_SIGNER_OFF: String = "Le service de signature n’est pas configuré sur ce serveur (PPF_SIGNER_URL)."
    const val PLATFORM_SIGNER_UNAVAILABLE: String = "Le service de signature ne répond pas pour l’instant. Réessayez plus tard."
    const val PLATFORM_NO_ROOT: String = "La clé publique de la racine n’est pas configurée (PPF_SIGNER_ROOT_PUBKEY, sur le serveur et dans le service) : aucune cérémonie n’est possible."
    const val PLATFORM_WARNINGS: String = "Points d’attention"
    const val PLATFORM_KEYS_TITLE: String = "Clés de travail"
    const val PLATFORM_USE: String = "Usage"
    const val PLATFORM_KEY: String = "Clé publique"
    const val PLATFORM_STATE: String = "État"
    const val PLATFORM_VALIDITY: String = "Validité"
    const val PLATFORM_LAST_SIGNED: String = "Dernière signature"
    const val PLATFORM_NEVER: String = "jamais"
    const val PLATFORM_FROM: String = "du"
    const val PLATFORM_UNTIL: String = "au"
    const val PLATFORM_REVOKED_FROM: String = "révoquée à partir du"
    const val PLATFORM_IN_USE: String = "en usage"
    const val PLATFORM_NO_KEYS: String = "Le service n’a encore aucune clé de travail."
    const val PLATFORM_TEAM_LIST: String = "Liste de l’équipe"
    const val PLATFORM_TEAM_LIST_NONE: String = "Le service ne détient encore aucune liste de l’équipe."
    const val PLATFORM_TEAM_LIST_HELD: String = "Liste signée par la racine le"
    const val PLATFORM_TEAM_LIST_END: String = "valable jusqu’au"
    const val PLATFORM_TEAM_LIST_NO_END: String = "sans fin de validité lisible : aucune approbation possible"
    const val PLATFORM_TEAM_LIST_MEMBERS: String = "membres"
    const val PLATFORM_CEREMONY_TITLE: String = "Préparer la cérémonie de la racine"
    const val PLATFORM_CEREMONY_TEXT: String = "En une seule fois : le certificat de chaque clé à certifier (valable 90 jours à partir de maintenant), la révocation de clôture de chaque clé échue ou remplacée (tout ce qu’elle a signé reste valable, rien de ce qu’elle signerait ensuite), et une nouvelle liste de l’équipe valable 90 jours. La propriétaire scanne ensuite le code QR avec son téléphone, y lit tout en clair et signe."
    const val PLATFORM_CEREMONY_PREVIEW: String = "Ce qui serait demandé maintenant"
    const val PLATFORM_CEREMONY_CERTIFICATES: String = "certificat(s)"
    const val PLATFORM_CEREMONY_REVOCATIONS: String = "révocation(s) de clôture"
    const val PLATFORM_CEREMONY_MEMBERS: String = "membre(s) dans la liste de l’équipe"
    const val PLATFORM_CEREMONY_BUTTON: String = "Préparer la cérémonie"
    const val PLATFORM_EXCLUDED: String = "Comptes actifs laissés hors de la liste de l’équipe"
    const val PLATFORM_EXCLUDED_NONE: String = "Aucun compte actif n’est laissé hors de la liste."
    const val PLATFORM_REVOKE_TITLE: String = "Révoquer une clé (compromission)"
    const val PLATFORM_REVOKE_TEXT: String = "Si une clé de travail a pu être copiée ou volée, préparez sa révocation. Une révocation est définitive : la clé ne pourra plus jamais être utilisée, et ce qu’elle a signé à partir de la date d’effet ne sera plus reconnu. Le service crée aussitôt une nouvelle clé, à certifier à la prochaine cérémonie."
    const val PLATFORM_REVOKE_KEY: String = "Clé à révoquer"
    const val PLATFORM_REVOKE_DATE: String = "Date d’effet, heure de Paris (maintenant par défaut ; elle peut être dans le passé, jamais dans le futur)"
    const val PLATFORM_REVOKE_REASON: String = "Motif (obligatoire, gardé dans le journal de l’équipe, jamais dans la révocation)"
    const val PLATFORM_REVOKE_BUTTON: String = "Préparer la révocation définitive"
    const val PLATFORM_REVOKE_NONE: String = "Aucune clé certifiée à révoquer."
    const val PLATFORM_PREPARED: String = "Demandes préparées en attente du téléphone"
    const val PLATFORM_PREPARED_NONE: String = "Aucune demande en attente."
    const val PLATFORM_PREPARED_BY: String = "préparée par"
    const val PLATFORM_EXPIRES: String = "expire le"
    const val PLATFORM_COPY_TITLE: String = "Copie du journal du service de signature"
    const val PLATFORM_COPY_NONE: String = "Aucune ligne copiée pour l’instant (copie toutes les 10 minutes)."
    const val PLATFORM_COPY_AT: String = "Dernière ligne copiée : n°"
    const val PLATFORM_COPY_BROKEN: String = "Copie arrêtée : rupture de la chaîne d’empreintes du journal du service. Examinez-la avec le Directeur technique, puis marquez l’alerte traitée sur le tableau de bord : la copie reprendra."
    const val PLATFORM_COPY_RESUMED: String = "Copie reprise après une rupture, à partir de la ligne n°"
    const val PLATFORM_KIND_CEREMONY: String = "Cérémonie de la racine"
    const val PLATFORM_KIND_REVOCATION: String = "Révocation après compromission"

    // A request for the root
    const val REQUEST_TITLE: String = "Demande pour la racine"
    const val REQUEST_INTRO: String = "La propriétaire scanne ce code QR avec l’application PPF de son téléphone (espace « Administration de la plateforme »). Le téléphone télécharge la demande auprès du service de signature, vérifie son empreinte, montre tout en clair, puis envoie lui-même les événements signés au service."
    const val REQUEST_QR_LABEL: String = "Code QR de la demande pour la racine"
    const val REQUEST_TEXT: String = "Texte du code QR"
    const val REQUEST_HASH: String = "Empreinte de la demande, à comparer avec celle du téléphone"
    const val REQUEST_EXPIRES: String = "Le service garde la demande jusqu’au"
    const val REQUEST_EXPIRES_AFTER: String = " ; après, ou si le service redémarre, préparez-en une nouvelle."
    const val REQUEST_RELOAD: String = "Rechargez cette page pour voir ce que le service a reçu."
    const val REQUEST_CONTENT: String = "Ce qui est demandé à la racine, en clair"
    const val REQUEST_CERTIFICATE: String = "Certificat d’une clé de travail"
    const val REQUEST_REVOCATION: String = "Révocation définitive d’une clé de travail"
    const val REQUEST_REVOKED_FROM: String = "à partir du"
    const val REQUEST_TEAM: String = "Liste de l’équipe"
    const val REQUEST_TEAM_UNTIL: String = "valable jusqu’au"
    const val REQUEST_MEMBER_SINCE: String = "accords comptés depuis le"
    const val REQUEST_MEMBER_NOSTR: String = "clé Nostr"
    const val REQUEST_MEMBER_NO_NOSTR: String = "aucune clé Nostr reliée"
    const val REQUEST_MEMBER_USES: String = "peut approuver"
    const val REQUEST_MEMBER_KEYS: String = "clés d’accès"
    const val REQUEST_STATE_RECEIVED: String = "reçu par le service"
    const val REQUEST_STATE_WAITING: String = "en attente de la signature sur le téléphone"
    const val REQUEST_STATE_UNKNOWN: String = "état inconnu (le service ne répond pas)"
    const val REQUEST_UNKNOWN_EVENT: String = "Événement illisible"
    const val REQUEST_BACK: String = "Revenir aux clés de la plateforme"
    const val REQUEST_GONE_TITLE: String = "Demande inconnue ou expirée"
    const val REQUEST_GONE_TEXT: String = "Cette demande n’est plus gardée (24 heures au plus, ou le serveur a redémarré). Préparez-en une nouvelle."
    const val REQUEST_REFUSED_TITLE: String = "Demande refusée par le service de signature"
    const val REQUEST_REFUSED_TEXT: String = "Le service de signature a refusé la demande, rien n’a été déposé. Code donné par le service :"

    private val signingUses: Map<String, String> = mapOf(
        "editorial.comprendre" to "Contenus de « Comprendre »",
        "editorial.voir" to "Briques de « Voir »",
        "revendications.status" to "Statuts des revendications",
        "agir.organisations" to "Organisations vérifiées d’« Agir »",
        "decider.pacte" to "Constitution Citoyenne et Démocratique et contenus de « Décider »",
        "archives.timestamps" to "Preuves d’horodatage des archives (automatique)",
        "opendata.index" to "Index des données ouvertes (automatique)",
        "decider.urn_closure" to "Clôtures des urnes (automatique)",
    )

    /** French label of a use of the signing service. */
    fun signingUse(id: String): String = signingUses[id] ?: id

    private val keyStates: Map<String, String> = mapOf(
        "awaiting_certification" to "à certifier",
        "scheduled" to "certifiée, pas encore commencée",
        "active" to "active",
        "expired" to "échue",
        "revoked" to "révoquée",
    )

    /** French label of the state of a working key. */
    fun keyState(id: String): String = keyStates[id] ?: id

    /** French label of why an account is left out of the team list. */
    fun exclusion(reason: Exclusion): String = when (reason) {
        Exclusion.NO_PASSKEY -> "aucune clé d’accès"
        Exclusion.NO_USE -> "aucun usage à approuver (rôle sans permission de publication, ou une seule clé d’accès)"
        Exclusion.SHARED_PASSKEY -> "une clé d’accès a la même clé publique que celle d’un autre compte"
    }

    const val WARNING_NO_TEAM_LIST: String = "Le service ne détient aucune liste de l’équipe : aucune approbation n’est possible. Préparez la cérémonie."
    const val WARNING_TEAM_LIST_EXPIRED: String = "La liste de l’équipe est échue ou sans fin lisible : plus aucune approbation n’est possible. Préparez la cérémonie tout de suite."
    const val WARNING_TEAM_LIST_ENDS: String = "La liste de l’équipe prend fin dans moins de 15 jours, le"
    const val WARNING_KEY_ENDS: String = "prend fin dans moins de 15 jours, le"
    const val WARNING_KEY_ENDS_PREFIX: String = "La clé en usage pour"
    const val WARNING_AWAITING: String = "clé(s) attendent leur certificat : préparez la cérémonie."
    const val WARNING_NO_CURRENT_KEY: String = "Aucune clé en usage, rien ne peut être signé pour :"

    // Validation sessions
    const val SESSIONS_TITLE: String = "Séances de validation"
    const val SESSIONS_INTRO: String = "Une séance permet à votre application de valider des comptes en personne. Elle ne garde qu’un compteur, jamais le lieu, l’événement ni les personnes validées."
    const val SESSIONS_OPEN_TITLE: String = "Ouvrir une séance"
    const val SESSIONS_KEY: String = "Clé publique de séance créée par votre application (npub ou 64 caractères hexadécimaux)"
    const val SESSIONS_MAX: String = "Nombre maximal de validations (40 au plus)"
    const val SESSIONS_HOURS: String = "Durée en heures (12 au plus)"
    const val SESSIONS_OPEN_BUTTON: String = "Ouvrir la séance"
    const val SESSIONS_CURRENT: String = "Votre séance en cours"
    const val SESSIONS_WEEK: String = "Semaine"
    const val SESSIONS_COUNT: String = "Validations"
    const val SESSIONS_UNTIL: String = "jusqu’au"
    const val SESSIONS_CLOSE: String = "Fermer ma séance"
    const val SESSIONS_ALL: String = "Séances ouvertes"
    const val SESSIONS_REVOKE: String = "Révoquer cette séance"
    const val SESSIONS_NONE: String = "Aucune séance ouverte."

    // Confirmation
    const val CONFIRM_TITLE: String = "Confirmez avec votre clé"
    const val CONFIRM_TEXT: String = "Cette action est sensible : votre clé d’accès vous est redemandée, car la dernière vérification date de plus de 5 minutes."
    const val CONFIRM_BUTTON: String = "Confirmer avec ma clé et continuer"
    const val CONFIRM_CANCEL: String = "Annuler et revenir au tableau de bord"

    // Generic pages
    const val FORBIDDEN_TITLE: String = "Accès refusé"
    const val NOT_FOUND_TITLE: String = "Page introuvable"
    const val NOT_FOUND_TEXT: String = "Cette page n’existe pas ou plus."
    const val FORM_EXPIRED_TITLE: String = "Formulaire expiré"
    const val FORM_EXPIRED_TEXT: String = "Ce formulaire n’est plus valable (jeton anti-falsification absent ou ancien). Rechargez la page et recommencez."
    const val BACK_HOME: String = "Revenir au tableau de bord"

    // Queue agir.held
    const val AGIR_HELD_TITLE: String = "Agir : mobilisations et appels en relecture"
    const val AGIR_HELD_GONE: String = "Ce contenu n’est plus dans la file (décidé depuis plus de 30 jours, ou inconnu)."
    const val AGIR_UNTITLED: String = "Sans titre"
    const val AGIR_BLOCKADE_ALWAYS_REVIEWED: String =
        "Appel à bloquer : toujours relu (D-199). Refusez-le s’il comporte violence, dégradation ou mise en danger, s’il gêne les secours ou l’accès aux soins, s’il vise une personne nommée, ou s’il conseille un moyen d’échapper aux poursuites."
    const val AGIR_WITNESSES_ALWAYS_REVIEWED: String = "Appel à témoins : il est toujours relu par l’équipe, quel que soit son auteur, même une organisation vérifiée."
    const val AGIR_ALREADY_APPROVED: String = "Déjà approuvé et publié."
    const val AGIR_ALREADY_REJECTED: String = "Déjà refusé."
    const val AGIR_KIND: String = "Nature"
    const val AGIR_START: String = "Début"
    const val AGIR_END: String = "Fin"
    const val AGIR_LOCATION: String = "Lieu"
    const val AGIR_TERRITORY: String = "Territoire"
    const val AGIR_LINKS: String = "Liens (à vérifier avant de les ouvrir)"
    const val AGIR_AUTHOR: String = "Clé publique de l’auteur (pseudonyme)"
    const val AGIR_APPROVE: String = "Approuver et publier"
    const val AGIR_REJECT: String = "Refuser"
    const val AGIR_MOBILIZATION: String = "Mobilisation"
    const val AGIR_CALL: String = "Appel"
    const val AGIR_OTHER: String = "Autre contenu"

    private val callTypes: Map<String, String> = mapOf(
        "se-reunir" to "se réunir",
        "debattre" to "débattre",
        "s-organiser" to "s’organiser",
        "manifester" to "manifester",
        "soutenir" to "soutenir",
        "petition" to "pétition",
        "interpeller" to "interpeller",
        "boycotter" to "boycotter",
        "collecte" to "collecte",
        "benevoles" to "bénévoles",
        "information" to "information",
        "temoins" to "appel à témoins",
        "autre" to "autre",
    )

    fun callType(value: String): String = callTypes[value] ?: value

    /** Confirmations after an action (the codes are given in the address after a redirect). */
    private val notices: Map<String, String> = mapOf(
        "done" to "C’est fait.",
        "requested" to "Demande enregistrée : elle attend l’accord d’une deuxième personne.",
        "approved" to "Demande validée.",
        "refused" to "Demande refusée.",
        "cancelled" to "Demande annulée.",
        "failed" to "Demande validée, mais l’action n’était plus possible (compte retiré, élément déjà décidé…).",
        "key_added" to "Clé ajoutée.",
        "key_deleted" to "Clé supprimée.",
        "welcome" to "Bienvenue dans l’équipe. Ajoutez maintenant une clé de secours.",
        "cut" to "L’accès du compte est coupé : sessions, rôles et clés sont suspendus. Pensez aussi à faire retirer du serveur le profil WireGuard des appareils de ce membre.",
        "self_cut" to "L’accès de votre compte est coupé. Demandez qu’on retire aussi du serveur le profil WireGuard de l’appareil perdu.",
        "removed" to "Le membre est retiré de l’équipe. Pensez aussi à faire retirer du serveur le profil WireGuard de ses appareils.",
        "withdrawn" to "Invitation retirée.",
        "session_opened" to "Séance ouverte.",
        "session_closed" to "Séance fermée.",
        "dismissed" to "Alerte marquée comme traitée.",
        "signed_out" to "Vous êtes déconnecté.",
        "ceremony_prepared" to "Demande déposée dans le service de signature : la propriétaire peut scanner le code QR.",
        "revocation_prepared" to "Révocation déposée dans le service de signature : la propriétaire peut scanner le code QR.",
    )

    fun notice(code: String?): String? = code?.let(notices::get)

    /** The French message of a refusal code of the base. */
    fun error(code: String): String = errors[code] ?: "L’action a été refusée."

    fun hasError(code: String?): Boolean = code != null && code in errors

    private val errors: Map<String, String> = mapOf(
        "forbidden" to "Vous n’avez pas la permission de faire cela.",
        "forbidden_role" to "Vous n’avez pas la permission de proposer l’un de ces rôles.",
        "not_found" to "Introuvable : l’élément n’existe pas ou plus.",
        "confirmation_required" to "Confirmez d’abord avec votre clé (dernière vérification de plus de 5 minutes).",
        "bad_pseudonym" to "Le pseudonyme doit faire de 2 à 40 caractères : lettres, chiffres, espaces, tirets, points ou apostrophes ; jamais une adresse e-mail.",
        "pseudonym_taken" to "Ce pseudonyme est déjà utilisé par un membre de l’équipe.",
        "bootstrap_closed" to "Il existe déjà deux super-administrateurs (ou des invitations en cours pour eux).",
        "invitation_gone" to "Cette invitation n’est plus valable.",
        "ceremony_gone" to "L’opération a pris trop de temps ou a déjà servi. Recommencez.",
        "busy" to "Trop de connexions sont en cours. Réessayez dans quelques minutes.",
        "bad_encoding" to "La réponse de la clé est illisible. Recommencez.",
        "too_large" to "La réponse de la clé est trop grande.",
        "too_large_form" to "Le formulaire envoyé est trop long. Raccourcissez le texte, puis enregistrez de nouveau.",
        "registration_refused" to "La clé n’a pas pu être enregistrée (vérification de la personne exigée : code, empreinte ou visage).",
        "assertion_refused" to "La clé n’a pas été reconnue. Recommencez.",
        "credential_mismatch" to "La réponse ne correspond pas à la clé. Recommencez.",
        "unknown_key" to "Cette clé n’est enregistrée pour aucun membre de l’équipe.",
        "account_closed" to "Ce compte n’a plus accès à l’espace de l’équipe.",
        "key_known" to "Cette clé est déjà enregistrée.",
        "too_many_keys" to "Vous avez déjà 10 clés : supprimez-en une d’abord.",
        "last_key" to "C’est votre dernière clé : ajoutez-en une autre avant de la supprimer.",
        "end_in_past" to "La date de fin doit être dans le futur.",
        "organisation_required" to "Le rôle Validateur demande la clé publique de l’organisation vérifiée qui désigne la personne.",
        "organisation_not_expected" to "Seul le rôle Validateur est désigné par une organisation.",
        "organisation_not_verified" to "Cette organisation n’est pas (ou plus) vérifiée dans l’annuaire d’« Agir ».",
        "already_granted" to "Ce membre a déjà ce rôle.",
        "already_requested" to "Une demande identique attend déjà une validation.",
        "approval_gone" to "Cette demande n’est plus en attente (décidée, annulée ou expirée).",
        "own_request" to "Vous ne pouvez pas valider votre propre demande.",
        "own_grant" to "Vous ne pouvez pas valider une demande qui vous concerne.",
        "unknown_action" to "Action inconnue.",
        "already_closed" to "Ce compte est déjà coupé ou retiré.",
        "own_target" to "Vous ne pouvez pas décider d’une demande qui vous concerne.",
        "not_suspended" to "Ce compte n’est pas coupé.",
        "ambiguous" to "Plusieurs comptes portent ce pseudonyme.",
        "bootstrap_invitation" to "Une invitation de premier super-administrateur ne se retire que sur le serveur.",
        "action_unavailable" to "Cette action n’est plus possible sur cet élément.",
        "queue_unavailable" to "Cette file ne répond pas pour l’instant. Réessayez plus tard.",
        "reason_required" to "Un motif est obligatoire.",
        "choice_required" to "Choisissez ou saisissez une valeur valable pour cette action.",
        "bad_session_key" to "La clé de séance doit être une clé publique Nostr (npub ou 64 caractères hexadécimaux).",
        "bad_ceiling" to "Le nombre maximal de validations doit être entre 1 et 40.",
        "bad_duration" to "La durée doit être entre 1 et 12 heures.",
        "session_already_open" to "Vous avez déjà une séance ouverte : fermez-la d’abord.",
        "session_key_used" to "Cette clé de séance a déjà servi : votre application doit en créer une nouvelle.",
        "bad_date" to "Une date n’est pas au format AAAA-MM-JJ.",
        "bad_form" to "Le formulaire est incomplet.",
        "reference_required" to "La référence de la réquisition (autorité, numéro, date) est obligatoire.",
        "search_required" to "Indiquez la clé publique ou l’identifiant du contenu visés par la réquisition.",
        "bad_key" to "La clé publique doit être un npub ou 64 caractères hexadécimaux.",
        "bad_event_id" to "L’identifiant d’un contenu fait 64 caractères hexadécimaux.",
        "period_required" to "La période (début et fin) est obligatoire.",
        "bad_period" to "La fin de la période doit venir après son début.",
        "requisition_not_approved" to "Cette réquisition n’a pas (ou pas encore) l’accord d’une deuxième personne.",
        "requisition_answered" to "La réponse à cette réquisition a déjà été téléchargée : elle ne se télécharge qu’une fois.",
        "requisition_lapsed" to "Le délai de 7 jours pour télécharger la réponse est dépassé : faites une nouvelle demande.",
        "signer_off" to "Le service de signature n’est pas configuré sur ce serveur.",
        "signer_unavailable" to "Le service de signature ne répond pas pour l’instant. Réessayez plus tard.",
        "no_root" to "La clé publique de la racine n’est pas configurée : aucune demande pour la racine n’est possible.",
        "nothing_to_sign" to "Rien à demander à la racine : aucune clé à certifier ni à clore, et aucun compte à mettre dans la liste de l’équipe.",
        "revocation_in_future" to "La date d’effet d’une révocation ne peut pas être dans le futur.",
        "unknown_platform_key" to "Cette clé de travail n’est pas connue du service de signature.",
        "key_not_certified" to "Cette clé n’a jamais été certifiée : rien ne lui fait confiance, il n’y a rien à révoquer.",
        "requisition_unavailable" to "Cette réquisition n’a plus de recherche à faire : faites une nouvelle demande.",
    )

    /** French label of a role. */
    fun role(role: TeamRole): String = role.label

    /** French label of an action of the journal, when known (the identifier is shown otherwise). */
    fun action(id: String): String? = actions[id]

    private val actions: Map<String, String> = mapOf(
        "auth.login" to "Connexion",
        "auth.login_failed" to "Échec de connexion",
        "auth.logout" to "Déconnexion",
        "auth.confirmed" to "Clé vérifiée de nouveau",
        "auth.confirmation_failed" to "Échec de la nouvelle vérification",
        "auth.enrolment_failed" to "Échec d’enregistrement d’une clé",
        "team.bootstrap_invitation" to "Invitation d’un premier super-administrateur",
        "team.invitation_created" to "Invitation créée",
        "team.invitation_withdrawn" to "Invitation retirée",
        "team.invitation_accepted" to "Invitation acceptée",
        "team.key_added" to "Clé ajoutée",
        "team.key_deleted" to "Clé supprimée",
        "team.role_granted" to "Rôle attribué",
        "team.role_revoked" to "Rôle retiré",
        "team.role_expired" to "Rôle échu",
        "team.validator_suspended" to "Validateur suspendu",
        "team.emergency_cut" to "Coupure d’urgence",
        "team.member_removed" to "Membre retiré",
        "team.member_reinstated" to "Membre réintégré",
        "auth.anonymous_failures" to "Échecs sans compte connu (nombres par période de 10 minutes)",
        "approval.requested" to "Demande de validation à deux",
        "approval.approved" to "Demande validée",
        "approval.refused" to "Demande refusée",
        "approval.cancelled" to "Demande annulée",
        "approval.expired" to "Demande expirée",
        "approval.failed" to "Demande impossible à exécuter",
        "audit.exported" to "Export du journal",
        "alert.posted" to "Alerte déposée",
        "alert.dismissed" to "Alerte traitée",
        "validation.session_opened" to "Séance de validation ouverte",
        "validation.session_closed" to "Séance de validation fermée",
        "validation.session_revoked" to "Séance de validation révoquée",
        "platform.ceremony_prepared" to "Cérémonie de la racine préparée",
        "platform.revocation_prepared" to "Révocation d’une clé de travail préparée",
        "platform.ceremony_refused" to "Cérémonie de la racine refusée par le service",
        "platform.revocation_refused" to "Révocation refusée par le service",
        "signer.journal_break" to "Rupture de la chaîne du journal du service de signature",
        "signer.journal_resumed" to "Reprise de la copie du journal du service de signature",
        "legal.requisition_answered" to "Réponse à une réquisition judiciaire (référence et nombres de lignes)",
    )
}
