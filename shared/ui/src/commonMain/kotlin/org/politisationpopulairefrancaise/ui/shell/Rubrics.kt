package org.politisationpopulairefrancaise.ui.shell

import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.voir.VoirAxis
import org.politisationpopulairefrancaise.ui.agir.AgirRoute
import org.politisationpopulairefrancaise.ui.decider.DeciderDestination
import org.politisationpopulairefrancaise.ui.decider.DeciderSection
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.rubric_agir
import org.politisationpopulairefrancaise.ui.resources.rubric_carte
import org.politisationpopulairefrancaise.ui.resources.rubric_decider
import org.politisationpopulairefrancaise.ui.resources.rubric_ensemble
import org.politisationpopulairefrancaise.ui.resources.rubric_informer
import org.politisationpopulairefrancaise.ui.resources.view_a_la_une
import org.politisationpopulairefrancaise.ui.resources.view_agenda
import org.politisationpopulairefrancaise.ui.resources.view_appels
import org.politisationpopulairefrancaise.ui.resources.view_collectifs
import org.politisationpopulairefrancaise.ui.resources.view_comprendre
import org.politisationpopulairefrancaise.ui.resources.view_elections
import org.politisationpopulairefrancaise.ui.resources.view_en_direct
import org.politisationpopulairefrancaise.ui.resources.view_fil
import org.politisationpopulairefrancaise.ui.resources.view_kits
import org.politisationpopulairefrancaise.ui.resources.view_libertes
import org.politisationpopulairefrancaise.ui.resources.view_messages
import org.politisationpopulairefrancaise.ui.resources.view_mouvement
import org.politisationpopulairefrancaise.ui.resources.view_petitions
import org.politisationpopulairefrancaise.ui.resources.view_pour_moi
import org.politisationpopulairefrancaise.ui.resources.view_pouvoir
import org.politisationpopulairefrancaise.ui.resources.view_revendications
import org.politisationpopulairefrancaise.ui.resources.view_videos

/**
 * What the two tabs « Élections » and « Pétitions » of "Décider" stand for on its screen: the home
 * brought to their section, or one of their pages open above it.
 */
enum class DeciderTopic {
    ELECTIONS,
    PETITIONS;

    companion object {
        /** The topic of an open page of "Décider"; null for the others (the Constitution, a letter, a document…). */
        fun of(destination: DeciderDestination?): DeciderTopic? = when (destination) {
            is DeciderDestination.Election, is DeciderDestination.Comparator, is DeciderDestination.PastVotes -> ELECTIONS
            is DeciderDestination.Petition, is DeciderDestination.LocalPetition, is DeciderDestination.Thresholds, DeciderDestination.ClosedPetitions -> PETITIONS
            else -> null
        }

        /** The topic of a section of the home of "Décider". */
        fun of(section: DeciderSection?): DeciderTopic? = when (section) {
            DeciderSection.ELECTIONS, DeciderSection.COMPARATOR -> ELECTIONS
            DeciderSection.PETITIONS, DeciderSection.LOCAL_PETITIONS -> PETITIONS
            else -> null
        }
    }
}

/**
 * What is on screen, as far as the navigation needs to know it to mark the current rubric and tab,
 * however the screen was opened (bottom bar, tab, full menu, a link inside a page, a notification).
 */
data class ShellPlace(
    val space: Space,
    /** The rubric of "Agir" shown; read only while [space] is [Space.AGIR]. */
    val agirRoute: AgirRoute = AgirRoute.HOME,
    /** The axis of "Voir" shown; read only while [space] is [Space.VOIR]. */
    val voirAxis: VoirAxis = VoirAxis.MOUVEMENT,
    /** Read only while [space] is [Space.DECIDER]. */
    val deciderTopic: DeciderTopic? = null,
    /** True while the space of the feed shows its videos; read only while [space] is [Space.FIL]. */
    val videos: Boolean = false,
)

/**
 * One view of a rubric: a text tab under the top bar (D-242, D-245).
 *
 * To retarget a view (as « Élections » was when the space of `feature/elections` was
 * merged), change its [target] and its [shows] in [Rubric.views]: nothing else knows where it leads.
 *
 * @param id stable inside its rubric; with the rubric's it makes the test tag of the tab
 * @param target what choosing the tab opens: any [MenuTarget], so a view can lead to a space or to a
 *   precise page inside one; [MenuTarget.Soon] announces a view that is not built (« Bientôt »)
 * @param space the space whose home this view is, when it is one: the tab then keeps the historical
 *   test tag of that space ([ShellTags.navItem])
 * @param shows whether the screen described by a [ShellPlace] is this view; at most one view of the
 *   whole application says yes for a given place
 */
class RubricView(
    val id: String,
    val label: StringResource,
    val target: MenuTarget,
    val space: Space? = null,
    val shows: (ShellPlace) -> Boolean = { false },
) {
    val isSoon: Boolean get() = target == MenuTarget.Soon
}

/**
 * The four rubrics and the map (decision of the owner, 15 December 2026, D-242): the same five
 * entries, in the same order and with the same words, in the bottom bar of phones, the rail of
 * tablets, the side bar of computers and the full menu. The [Space]s and their stable identifiers
 * do not change: a rubric gathers screens that already exist.
 */
enum class Rubric(val id: String, val title: StringResource, val icon: ImageVector) {
    INFORMER("s-informer", Res.string.rubric_informer, Lucide.Radio),
    AGIR("agir", Res.string.rubric_agir, Lucide.MegaphoneShout),
    CARTE("carte", Res.string.rubric_carte, Lucide.MapPin),
    DECIDER("decider", Res.string.rubric_decider, Lucide.Landmark),
    ENSEMBLE("ensemble", Res.string.rubric_ensemble, Lucide.UsersRound);

    /** The views of the rubric, in the order of its tabs; empty for the map, which has one screen. */
    val views: List<RubricView> get() = rubricViews.getValue(this)

    /** What the entry of the rubric opens at first: its first view, or its only screen. */
    val home: MenuTarget get() = views.firstOrNull()?.target ?: MenuTarget.OpenSpace(Space.CARTE)

    fun view(id: String): RubricView = views.first { it.id == id }

    companion object {
        /** Where the application arrives and where the system's back leads: « S'informer », « En direct ». */
        val landing: Rubric = INFORMER

        /**
         * The rubric of a screen, however it was opened; null for the screens outside the rubrics
         * (« Mon espace », reached from the avatar).
         */
        fun of(place: ShellPlace): Rubric? = when (place.space) {
            Space.EN_DIRECT, Space.COMPRENDRE, Space.VOIR -> INFORMER
            Space.AGIR -> when (place.agirRoute) {
                in ensembleRoutes -> ENSEMBLE
                AgirRoute.ENGAGER -> DECIDER
                else -> AGIR
            }
            Space.APPELS -> AGIR
            Space.CARTE -> CARTE
            Space.DECIDER, Space.REVENDICATIONS, Space.ELECTIONS -> DECIDER
            Space.FIL, Space.MESSAGES -> ENSEMBLE
            Space.MON_ESPACE -> null
        }

        /** The tab to mark for a screen; null when the screen belongs to no view of its rubric. */
        fun viewOf(place: ShellPlace): RubricView? = of(place)?.views?.firstOrNull { it.shows(place) }
    }
}

/** The rubrics of "Agir" that belong to « Ensemble » (collectifs, rooms, organisations, « Se réunir »). */
private val ensembleRoutes = setOf(AgirRoute.COLLECTIVES, AgirRoute.ROOMS, AgirRoute.ORGANISATIONS, AgirRoute.GATHER)

/** The rubrics of "Agir" that have their own tab; the other ones are marked « Pour moi », their way back. */
private val agirTabRoutes = setOf(AgirRoute.CALLS, AgirRoute.AGENDA, AgirRoute.KITS)

private fun voirAxisView(id: String, label: StringResource, axis: VoirAxis, space: Space? = null) =
    RubricView(id, label, MenuTarget.VoirAxisHome(axis), space) { it.space == Space.VOIR && it.voirAxis == axis }

private val rubricViews: Map<Rubric, List<RubricView>> = mapOf(
    Rubric.INFORMER to listOf(
        RubricView("en-direct", Res.string.view_en_direct, MenuTarget.OpenSpace(Space.EN_DIRECT), Space.EN_DIRECT) { it.space == Space.EN_DIRECT },
        RubricView("comprendre", Res.string.view_comprendre, MenuTarget.OpenSpace(Space.COMPRENDRE), Space.COMPRENDRE) { it.space == Space.COMPRENDRE },
        voirAxisView("pouvoir", Res.string.view_pouvoir, VoirAxis.POUVOIR),
        // The axis "Voir" opens on by default: its tab keeps the tag of the space.
        voirAxisView("mouvement", Res.string.view_mouvement, VoirAxis.MOUVEMENT, Space.VOIR),
        voirAxisView("libertes", Res.string.view_libertes, VoirAxis.LIBERTES),
    ),
    Rubric.AGIR to listOf(
        RubricView("pour-moi", Res.string.view_pour_moi, MenuTarget.OpenSpace(Space.AGIR), Space.AGIR) {
            it.space == Space.AGIR && it.agirRoute !in agirTabRoutes && it.agirRoute !in ensembleRoutes && it.agirRoute != AgirRoute.ENGAGER
        },
        RubricView("appels", Res.string.view_appels, MenuTarget.OpenSpace(Space.APPELS), Space.APPELS) {
            it.space == Space.APPELS || (it.space == Space.AGIR && it.agirRoute == AgirRoute.CALLS)
        },
        RubricView("agenda", Res.string.view_agenda, MenuTarget.Agir(AgirRoute.AGENDA)) { it.space == Space.AGIR && it.agirRoute == AgirRoute.AGENDA },
        RubricView("kits", Res.string.view_kits, MenuTarget.Agir(AgirRoute.KITS)) { it.space == Space.AGIR && it.agirRoute == AgirRoute.KITS },
    ),
    Rubric.CARTE to emptyList(),
    Rubric.DECIDER to listOf(
        RubricView("a-la-une", Res.string.view_a_la_une, MenuTarget.OpenSpace(Space.DECIDER), Space.DECIDER) { it.space == Space.DECIDER && it.deciderTopic == null },
        RubricView("revendications", Res.string.view_revendications, MenuTarget.OpenSpace(Space.REVENDICATIONS), Space.REVENDICATIONS) { it.space == Space.REVENDICATIONS },
        // The space « Élections » of `feature/elections`: its comparator, its ballots and its candidates (D-242).
        RubricView("elections", Res.string.view_elections, MenuTarget.OpenSpace(Space.ELECTIONS), Space.ELECTIONS) { it.space == Space.ELECTIONS || (it.space == Space.DECIDER && it.deciderTopic == DeciderTopic.ELECTIONS) },
        RubricView("petitions", Res.string.view_petitions, MenuTarget.Decider(DeciderSection.PETITIONS)) { it.space == Space.DECIDER && it.deciderTopic == DeciderTopic.PETITIONS },
    ),
    Rubric.ENSEMBLE to listOf(
        RubricView("fil", Res.string.view_fil, MenuTarget.OpenSpace(Space.FIL), Space.FIL) { it.space == Space.FIL && !it.videos },
        // The video feed (D-247): its screen says « Bientôt » itself while playback waits for the storage and the moderation of media.
        RubricView("videos", Res.string.view_videos, MenuTarget.Videos) { it.space == Space.FIL && it.videos },
        RubricView("messages", Res.string.view_messages, MenuTarget.OpenSpace(Space.MESSAGES), Space.MESSAGES) { it.space == Space.MESSAGES },
        RubricView("collectifs", Res.string.view_collectifs, MenuTarget.Agir(AgirRoute.COLLECTIVES)) { it.space == Space.AGIR && it.agirRoute == AgirRoute.COLLECTIVES },
    ),
)
