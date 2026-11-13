package org.politisationpopulairefrancaise.server.moderation

import org.politisationpopulairefrancaise.core.contact.ReportReason

/** The French texts of the moderation pages of the back-office (queues `reports` and `appeals`, section `moderation`). */
object ModerationTexts {
    const val REPORTS_TITLE: String = "Signalements"
    const val APPEALS_TITLE: String = "Recours"
    const val SECTION_TITLE: String = "Signaler un contenu"

    // Queue `reports` -----------------------------------------------------------------------------------
    const val ITEM_GONE: String = "Ce signalement n’existe pas ou plus."
    const val CONTENT_UNTITLED: String = "Contenu signalé"
    const val CONTENT_MISSING: String =
        "Ce contenu n’est pas (ou plus) sur ce serveur : il a pu être supprimé ou remplacé par son auteur. La décision reste enregistrée et s’appliquera s’il revient."
    const val AUTOMATED_SHORT: String = "outil automatisé"
    const val AI_RED: String =
        "Outil automatisé, alerte rouge : ce contenu est masqué provisoirement, en attendant votre décision. L’outil ne décide rien : « Maintenir » le rend visible aussitôt."
    const val AI_RED_NOT_MASKED: String =
        "Outil automatisé, alerte rouge : le contenu n’a pas été masqué, parce que l’équipe avait déjà décidé de le maintenir. La décision vous revient."
    const val AI_ORANGE: String = "Outil automatisé, alerte orange : le contenu reste visible. La décision vous revient."
    const val DECIDED_KEEP: String = "Décision prise : contenu maintenu."
    const val DECIDED_HIDE: String = "Décision prise : contenu masqué."
    const val DECIDED_REMOVE: String = "Décision prise : contenu retiré."
    const val OVERTURNED: String = "Décision annulée après un recours : le contenu a été rétabli."

    const val FACT_ADDRESS: String = "Adresse du contenu"
    const val FACT_REPORTS: String = "Signalements"
    const val FACT_REASONS: String = "Motifs signalés"
    const val FACT_FIRST: String = "Premier signalement"
    const val FACT_LAST: String = "Dernier signalement"
    const val FACT_DEADLINE: String = "Échéance (objectif de l’équipe)"
    const val FACT_LEVEL: String = "Importance"
    const val FACT_VISIBILITY: String = "Visibilité actuelle"
    const val FACT_AUTHOR: String = "Auteur (clé publique pseudonyme)"
    const val FACT_PUBLISHED: String = "Publié le"
    const val FACT_KIND: String = "Type technique"
    const val FACT_LINKS: String = "Liens cités (non cliquables)"
    const val FACT_DECISION: String = "Décision"
    const val FACT_MOTIVE: String = "Motif de la charte"
    const val FACT_DECIDED_AT: String = "Décidé le"
    const val FACT_PHAROS: String = "Transmission à PHAROS"
    const val TEAM_NOTES: String = "Notes des membres de l’équipe qui ont signalé"
    const val CONTENT_HEADING: String = "Contenu public"
    const val MORE_LINK: String = "Historique et transmission à PHAROS"
    const val DECISION_HINT: String =
        "Maintenir laisse le contenu en ligne. Masquer ou retirer le fait disparaître de l’application et du site ; il reste conservé pour le recours et la preuve. " +
            "La décision clôt les signalements des citoyens sur ce contenu. Le texte libre entre au journal de l’équipe : n’y mettez aucune donnée personnelle."

    const val VISIBLE: String = "Visible"
    const val WITHHELD_PROVISIONAL: String = "Masqué provisoirement (alerte rouge)"
    const val WITHHELD_HIDDEN: String = "Masqué"
    const val WITHHELD_REMOVED: String = "Retiré"

    const val ACTION_KEEP: String = "Maintenir le contenu"
    const val ACTION_HIDE: String = "Masquer le contenu"
    const val ACTION_REMOVE: String = "Retirer le contenu"
    const val MOTIVE_CHOICE: String = "Motif (charte de contenu)"

    fun reportsCount(user: Int, team: Int, ai: Int): String {
        val parts = buildList {
            if (user > 0) add("$user par des citoyens")
            if (team > 0) add("$team par l’équipe")
            if (ai > 0) add("$ai par un outil automatisé")
        }
        val total = user + team + ai
        return if (parts.isEmpty()) "aucun signalement ouvert" else "$total (${parts.joinToString(", ")})"
    }

    fun reason(code: String): String = when (ReportReason.fromWire(code)) {
        ReportReason.ILLEGAL -> "Contenu illicite ou appel à la violence"
        ReportReason.HATE -> "Haine, harcèlement, menaces"
        ReportReason.PERSONAL_DATA -> "Données personnelles d’autrui"
        ReportReason.DECEPTION -> "Fausse information, arnaque, usurpation"
        ReportReason.SPAM -> "Spam, doublon"
        ReportReason.OTHER, null -> "Autre"
    }

    fun decision(decision: ModerationDecision): String = when (decision) {
        ModerationDecision.KEEP -> "Maintenu"
        ModerationDecision.HIDE -> "Masqué"
        ModerationDecision.REMOVE -> "Retiré"
    }

    // Alerts of the dashboard ----------------------------------------------------------------------------
    const val ALERT_NEW: String = "Nouveau contenu signalé, à examiner"
    const val ALERT_RED: String = "Alerte rouge d’un outil automatisé : décision humaine attendue"

    // Queue `appeals` -------------------------------------------------------------------------------------
    const val APPEAL_GONE: String = "Ce recours n’existe pas ou est déjà examiné."
    const val APPEAL_TITLE_PREFIX: String = "Recours"
    const val APPEAL_UNLINKED: String = "décision contestée à désigner"
    const val APPEAL_ENCRYPTED: String =
        "Le texte du recours est chiffré pour la boîte de l’équipe : il se lit dans le client de l’équipe, pas ici. Désignez d’abord la décision contestée, " +
            "puis confirmez-la ou annulez-la. La réponse à la personne et la clôture du dossier se font dans « Échanges »."
    const val APPEAL_RULE: String = "Un recours n’est jamais examiné par la personne qui a pris la décision contestée."
    const val FACT_CASE: String = "Numéro du dossier"
    const val FACT_CONTESTED: String = "Décision contestée"
    const val NOT_LINKED: String = "Pas encore désignée"
    const val ACTION_LINK: String = "Désigner la décision contestée"
    const val ACTION_UPHOLD: String = "Confirmer la décision"
    const val ACTION_OVERTURN: String = "Annuler la décision et rétablir le contenu"
    const val LINK_CHOICE: String = "Décision contestée"
    const val OWN_DECISION: String = "Vous avez pris cette décision : un autre membre de l’équipe doit examiner ce recours."
    const val LINK_FIRST: String = "Désignez d’abord la décision contestée."
    const val UNKNOWN_DECISION: String = "Cette décision n’existe pas ou a déjà été annulée."

    // Section `moderation` --------------------------------------------------------------------------------
    const val FORM_HEADING: String = "Signaler un contenu à la modération"
    const val FORM_HINT: String =
        "Le contenu entre dans la file « Signalements », où il sera décidé comme les autres. Signaler ne masque rien."
    const val FIELD_ADDRESS: String = "Adresse ou identifiant du contenu"
    const val FIELD_ADDRESS_HINT: String =
        "L’identifiant du contenu (64 caractères hexadécimaux) ou son adresse stable, de la forme « type:clé de l’auteur:identifiant »."
    const val FIELD_REASON: String = "Motif"
    const val FIELD_NOTE: String = "Note pour l’équipe (facultative, 500 caractères au plus, sans donnée personnelle)"
    const val SUBMIT_REPORT: String = "Signaler"
    const val RECENT_HEADING: String = "Décisions récentes"
    const val RECENT_EMPTY: String = "Aucune décision pour l’instant."
    const val COLUMN_CONTENT: String = "Contenu"
    const val COLUMN_DECISION: String = "Décision"
    const val COLUMN_DATE: String = "Date"
    const val COLUMN_PHAROS: String = "PHAROS"
    const val OPEN_IN_QUEUE: String = "Ouvrir dans la file des signalements"
    const val PHAROS_HEADING: String = "Transmission à PHAROS"
    const val PHAROS_HINT: String =
        "Le signalement à PHAROS se fait sur le site officiel, par vous. Enregistrez ici seulement sa date et le numéro de dossier reçu."
    const val PHAROS_DATE: String = "Date de la transmission"
    const val PHAROS_REFERENCE: String = "Numéro de dossier"
    const val PHAROS_SUBMIT: String = "Enregistrer la transmission"
    const val PHAROS_NONE: String = "Aucune transmission enregistrée."
    const val YES: String = "Oui"
    const val NO: String = "Non"

    val NOTICES: Map<String, String> = mapOf(
        "reported" to "Contenu signalé : il est dans la file « Signalements ».",
        "pharos" to "Transmission à PHAROS enregistrée.",
    )

    val ERRORS: Map<String, String> = mapOf(
        "bad_address" to "Cette adresse n’est pas celle d’un contenu publié sur ce serveur.",
        "encrypted" to "Un échange chiffré ne se signale pas ici : seul son destinataire peut le signaler.",
        "already_withheld" to "Ce contenu est déjà masqué ou retiré par une décision de l’équipe. Seul un recours, examiné par un autre membre, peut revenir dessus.",
        "bad_reason" to "Choisissez un motif.",
        "bad_pharos" to "Donnez la date de la transmission (pas dans le futur) et le numéro de dossier (lettres, chiffres, espaces, points, tirets, 60 caractères au plus).",
        "forbidden" to "Vous n’avez pas la permission d’enregistrer une transmission à PHAROS.",
    )
}
