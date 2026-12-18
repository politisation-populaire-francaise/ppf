package org.politisationpopulairefrancaise.web

import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.agir.poster.AgirLinks
import org.politisationpopulairefrancaise.core.comprendre.ComprendreLinks
import org.politisationpopulairefrancaise.core.voir.VoirLinks

/** A line of the full menu: its label and its page; without page, it is announced as coming (« Bientôt »). */
data class NavLink(val label: String, val href: String?)

/** A view of a rubric: a plain text tab at the top of its pages. Without page, it is announced as coming. */
data class NavView(val id: String, val label: String, val href: String?)

/** A group of lines of the full menu under one view of a rubric (the view in bold, its pages indented). */
data class NavGroup(val label: String, val href: String?, val links: List<NavLink> = emptyList())

/**
 * One rubric of the site, the same as in the application (D-242): its label, its icon (an id of
 * `/static/icons.svg`, the Lucide icon of the application, D-243), its home page, the spaces of the site it
 * covers, its views (the text tabs) and every line of the full menu.
 */
data class NavRubric(
    val id: String,
    val label: String,
    val icon: String,
    val href: String,
    val spaces: Set<Space>,
    val views: List<NavView>,
    val groups: List<NavGroup>,
) {
    /** How many lines the full menu shows for this rubric. */
    val lineCount: Int get() = groups.sumOf { 1 + it.links.size }
}

/**
 * The navigation of the site, the same as the one of the application (decision of the owner, 15 December 2026,
 * D-242 and D-244): four rubrics and the map, with the same words in the same order (S'informer, Agir, Carte,
 * Décider, Ensemble), each with its views as text tabs; « Élections » first in the full menu, « Mon espace »
 * last. Nothing is removed (D-210): every page of the site has a line in the full menu. A function that only
 * exists in the application leads to the page of its space, which says so.
 */
object SiteNavigation {
    const val HELP_PATH: String = "/aide"

    /** The page of the full menu, for those who do not use the unfolding one of the top bar. */
    const val MENU_PATH: String = "/menu"

    const val ELECTIONS_PATH: String = "/decider/elections"
    const val COMPARE_PATH: String = "/decider/comparer"
    const val PETITIONS_PATH: String = "/decider/petitions"
    const val MY_SPACE_PATH: String = "/mon-espace"

    private val icons: Map<Space, String> = mapOf(
        Space.EN_DIRECT to "radio",
        Space.FIL to "users-round",
        Space.CARTE to "map-pin",
        Space.AGIR to "megaphone",
        Space.APPELS to "megaphone",
        Space.VOIR to "radio",
        Space.COMPRENDRE to "book-open",
        Space.DECIDER to "landmark",
        Space.REVENDICATIONS to "scroll-text",
        Space.MESSAGES to "message-square",
        Space.MON_ESPACE to "circle-user-round",
        Space.ELECTIONS to "vote",
    )

    fun iconOf(space: Space): String = icons.getValue(space)

    private fun fiche(list: String): String = "${ComprendreLinks.HOME}/$list"

    val rubrics: List<NavRubric> = listOf(
        NavRubric(
            "s-informer", "S’informer", "radio", "/${Space.EN_DIRECT.id}", setOf(Space.EN_DIRECT, Space.COMPRENDRE, Space.VOIR),
            views = listOf(
                NavView("en-direct", "En direct", "/${Space.EN_DIRECT.id}"),
                NavView("comprendre", "Comprendre", ComprendreLinks.HOME),
                NavView("pouvoir", "Le pouvoir", VoirLinks.HOME),
                NavView("mouvement", "Le mouvement", VoirLinks.CHRONOLOGY),
                NavView("libertes", "Libertés", VoirLinks.LIBERTIES),
            ),
            groups = listOf(
                NavGroup("En direct", "/${Space.EN_DIRECT.id}"),
                NavGroup("Le mouvement", VoirLinks.CHRONOLOGY, listOf(
                    NavLink("Chronologie", VoirLinks.CHRONOLOGY),
                    NavLink("Chiffres clés", "${VoirLinks.HOME}#mouvement"),
                    NavLink("Nos victoires", "/victoires"),
                )),
                NavGroup("Le pouvoir", VoirLinks.HOME, listOf(
                    NavLink("Partis politiques", "${VoirLinks.HOME}/partis"),
                    NavLink("Responsables publics", "${VoirLinks.HOME}/personnes"),
                    NavLink("Textes en discussion", "${VoirLinks.HOME}#pouvoir"),
                    NavLink("Cette semaine au Parlement", "/${Space.EN_DIRECT.id}?vue=politique"),
                    NavLink("Lire les étiquettes", VoirLinks.METHOD),
                    NavLink("Corrections de « Voir »", VoirLinks.CORRECTIONS),
                )),
                NavGroup("Libertés", VoirLinks.LIBERTIES),
                NavGroup("Comprendre", ComprendreLinks.HOME, listOf(
                    NavLink("Le cap du mouvement", fiche(ComprendreLinks.CAP)),
                    NavLink("Comprendre en 5 minutes", fiche(ComprendreLinks.PARCOURS)),
                    NavLink("Qui décide ?", fiche(ComprendreLinks.QUI_DECIDE)),
                    NavLink("Connaître ses droits", fiche(ComprendreLinks.FICHES)),
                    NavLink("Le vrai du faux", fiche(ComprendreLinks.DECRYPTAGES)),
                    NavLink("Histoire des luttes", fiche(ComprendreLinks.HISTOIRE)),
                    NavLink("Glossaire", fiche(ComprendreLinks.GLOSSAIRE)),
                    NavLink("Lire hors ligne", "${ComprendreLinks.HOME}/hors-ligne"),
                    NavLink("Journal des corrections", "/corrections"),
                )),
                NavGroup("Vérifier une info reçue", "/verifier"),
                NavGroup("Rechercher", SEARCH_PATH),
                NavGroup("Transparence de PPF", "/transparence", listOf(
                    NavLink("Tableau de bord", "/tableau-de-bord"),
                    NavLink("Espace presse", "/presse"),
                    NavLink("Données ouvertes", "/donnees"),
                )),
            ),
        ),
        NavRubric(
            "agir", "Agir", "megaphone", "/agir", setOf(Space.AGIR, Space.APPELS),
            views = listOf(
                NavView("pour-moi", "Pour moi", "/agir"),
                NavView("appels", "Appels", AgirLinks.CALLS),
                NavView("agenda", "Agenda", "/agenda"),
                NavView("kits", "Kits", "/agir/kits"),
            ),
            groups = listOf(
                NavGroup("Pour moi", "/agir"),
                NavGroup("Appels", AgirLinks.CALLS),
                NavGroup("Agenda", "/agenda"),
                NavGroup("Kits", "/agir/kits", listOf(
                    NavLink("Simulateur du gréviste", "/agir"),
                )),
                NavGroup("Témoigner", TestimonyPaths.TESTIFY, listOf(
                    NavLink("Témoigner", TestimonyPaths.TESTIFY),
                    NavLink("Appels à témoins", TestimonyPaths.CALLS_FOR_WITNESSES),
                    NavLink("Témoignages publiés", TestimonyPaths.PUBLISHED),
                    NavLink("Mes témoignages", "${TestimonyPaths.TESTIFY}#${TestimonyPaths.FOLLOW_UP_ANCHOR}"),
                )),
                NavGroup("Se protéger", HELP_PATH, listOf(
                    NavLink("Mode manifestation", "/agir#mode-manifestation"),
                    NavLink("Caméra protégée", HELP_PATH),
                    NavLink("Harcèlement en ligne", "$HELP_PATH#parler"),
                )),
                NavGroup("S’organiser", "/agir#collectifs", listOf(
                    NavLink("Associations et syndicats", "/organisations"),
                    NavLink("Solidarité et caisses de grève", "/agir/solidarite"),
                    NavLink("Fédérer mon entourage", "/agir"),
                )),
            ),
        ),
        NavRubric(
            "carte", "Carte", "map-pin", "/${Space.CARTE.id}", setOf(Space.CARTE),
            views = emptyList(),
            groups = listOf(NavGroup("Carte", "/${Space.CARTE.id}")),
        ),
        NavRubric(
            "decider", "Décider", "landmark", "/decider", setOf(Space.DECIDER, Space.REVENDICATIONS, Space.ELECTIONS),
            views = listOf(
                NavView("a-la-une", "À la une", "/decider"),
                NavView("revendications", "Revendications", "/revendications"),
                NavView("elections", "Élections", ELECTIONS_PATH),
                NavView("petitions", "Pétitions", PETITIONS_PATH),
            ),
            groups = listOf(
                NavGroup("À la une", "/decider"),
                NavGroup("Revendications", "/revendications", listOf(
                    NavLink("Délibérations citoyennes", "/decider#deliberation"),
                )),
                NavGroup("Élections", ELECTIONS_PATH, listOf(
                    NavLink("Comparer les candidats", COMPARE_PATH),
                    NavLink("Constitution Citoyenne et Démocratique", "/decider#pacte"),
                    NavLink("Les scrutins", "/elections"),
                    NavLink("Prochaines élections", "/decider#calendrier"),
                    NavLink("S’engager en politique", "/agir/s-engager"),
                )),
                NavGroup("Pétitions", PETITIONS_PATH, listOf(
                    NavLink("Consultations publiques", "/decider#consultations"),
                    NavLink("Interpeller mes élus", "/decider#courriers"),
                )),
            ),
        ),
        NavRubric(
            "ensemble", "Ensemble", "users-round", "/${Space.FIL.id}", setOf(Space.FIL, Space.MESSAGES),
            views = listOf(
                NavView("fil", "Fil", "/${Space.FIL.id}"),
                NavView("videos", "Vidéos", VIDEOS_PATH),
                NavView("messages", "Messages", "/${Space.MESSAGES.id}"),
                NavView("collectifs", "Collectifs", "/agir/collectifs"),
            ),
            groups = listOf(
                NavGroup("Fil", "/${Space.FIL.id}"),
                NavGroup("Vidéos", VIDEOS_PATH),
                NavGroup("Messages", "/${Space.MESSAGES.id}"),
                NavGroup("Collectifs", "/agir/collectifs"),
            ),
        ),
    )

    /** The rubric of a page: the one of its space, unless its address belongs to a view of another one. */
    fun rubricOf(space: Space?, path: String?): NavRubric? {
        if (path != null) rubrics.firstOrNull { rubric -> rubric.views.any { it.href == path } }?.let { return it }
        return space?.let { s -> rubrics.firstOrNull { s in it.spaces } }
    }

    /** The view to mark in the tabs: the one of the address when it is one, else the first view of the space. */
    fun viewOf(rubric: NavRubric, space: Space?, path: String?): NavView? {
        rubric.views.firstOrNull { it.href != null && it.href == path }?.let { return it }
        val id = when (space) {
            Space.EN_DIRECT -> "en-direct"
            Space.COMPRENDRE -> "comprendre"
            Space.VOIR -> "pouvoir"
            Space.AGIR -> "pour-moi"
            Space.APPELS -> "appels"
            Space.DECIDER -> "a-la-une"
            Space.REVENDICATIONS -> "revendications"
            Space.ELECTIONS -> "elections"
            Space.FIL -> "fil"
            Space.MESSAGES -> "messages"
            else -> null
        }
        // A page deeper than a view (a fiche, a call) marks no tab when its address is given and is not a view.
        return if (path != null && path != "/${space?.id}") null else rubric.views.firstOrNull { it.id == id }
    }
}
