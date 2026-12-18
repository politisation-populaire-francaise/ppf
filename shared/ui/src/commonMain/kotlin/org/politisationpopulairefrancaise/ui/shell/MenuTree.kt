package org.politisationpopulairefrancaise.ui.shell

import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.voir.VoirAxis
import org.politisationpopulairefrancaise.ui.agir.AgirDeepLink
import org.politisationpopulairefrancaise.ui.agir.AgirRoute
import org.politisationpopulairefrancaise.ui.content.ComprendreSection
import org.politisationpopulairefrancaise.ui.decider.DeciderDestination
import org.politisationpopulairefrancaise.ui.decider.DeciderSection
import org.politisationpopulairefrancaise.ui.elections.ElectionsDestination
import org.politisationpopulairefrancaise.ui.elections.ElectionsScrutins
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.messages.MessagesView
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.voir.VoirDestination
import org.politisationpopulairefrancaise.ui.voir.parlement.ParliamentPage

/**
 * Where a tab of a rubric, a line of the full menu or a link inside a page leads: a space, or a
 * precise page inside one (D-244: each line opens its real page, never a generic home). The shell
 * knows how to open each of them ([LocalMenuTargetHandler]).
 */
sealed interface MenuTarget {
    /** A space: where it was left when coming from elsewhere, its home when already inside it. */
    data class OpenSpace(val space: Space) : MenuTarget

    /** A rubric of "Agir". */
    data class Agir(val route: AgirRoute) : MenuTarget

    /** A page that opens over a rubric of "Agir" (protected camera, timer, a tab of the solidarity rubric). */
    data class AgirLink(val link: AgirDeepLink) : MenuTarget

    /** The form to propose an event, over the agenda of "Agir". */
    data object ProposeMobilization : MenuTarget

    /** « Scanner une affiche » (AG-61), over the agenda of the map. */
    data object ScanPoster : MenuTarget
    data class VoirAxisHome(val axis: VoirAxis) : MenuTarget
    data class Voir(val destination: VoirDestination) : MenuTarget

    /** The parliamentary open data of "Voir": its list (null), or one of its pages. */
    data class Parliament(val page: ParliamentPage?) : MenuTarget
    data class Comprendre(val section: ComprendreSection) : MenuTarget

    /** The home of "Décider" (null), or the home brought to one of its sections. */
    data class Decider(val section: DeciderSection?) : MenuTarget

    /** A page of "Décider" that needs no content to be chosen first (rules of the petitions, closed petitions, documents). */
    data class DeciderPage(val destination: DeciderDestination) : MenuTarget

    /** The Constitution Citoyenne et Démocratique: the current pact, on its page. */
    data object DeciderPacte : MenuTarget

    /** The comparator of the next election, on its page. */
    data object DeciderComparator : MenuTarget

    /** A page of « Élections », the view of « Décider »: the comparator (its home), a ballot or a candidate. */
    data class Elections(val destination: ElectionsDestination) : MenuTarget
    data class Revendications(val viewId: String) : MenuTarget
    data object ProposeRevendication : MenuTarget
    data class Messages(val view: MessagesView) : MenuTarget
    data object HelpSheet : MenuTarget
    data object HarassmentKit : MenuTarget

    /** Not built yet: shown with « Bientôt », does nothing (D-210: announced, never hidden). */
    /** « Vidéos », the video feed of « Ensemble » (D-247): a view of the space of the feed. */
    data object Videos : MenuTarget
    data object Soon : MenuTarget
}

/**
 * A line of the full menu: its label and where it leads.
 *
 * @param approximate the feature has no page of its own yet: the line opens the closest real page
 *   (the one that holds it). Listed here so that the rubric sessions can give it its own target.
 */
data class MenuEntry(val id: String, val label: StringResource, val target: MenuTarget, val approximate: Boolean = false) {
    /** The space the line leads to, to mark it current; null for what opens over the screen. */
    val space: Space?
        get() = when (target) {
            is MenuTarget.OpenSpace -> target.space
            is MenuTarget.Agir, is MenuTarget.AgirLink, MenuTarget.ProposeMobilization -> Space.AGIR
            MenuTarget.ScanPoster -> Space.CARTE
            is MenuTarget.VoirAxisHome, is MenuTarget.Voir, is MenuTarget.Parliament -> Space.VOIR
            is MenuTarget.Comprendre -> Space.COMPRENDRE
            is MenuTarget.Decider, is MenuTarget.DeciderPage, MenuTarget.DeciderPacte, MenuTarget.DeciderComparator -> Space.DECIDER
            is MenuTarget.Elections -> Space.ELECTIONS
            is MenuTarget.Revendications, MenuTarget.ProposeRevendication -> Space.REVENDICATIONS
            is MenuTarget.Messages -> Space.MESSAGES
            MenuTarget.Videos -> Space.FIL
            MenuTarget.HelpSheet, MenuTarget.HarassmentKit, MenuTarget.Soon -> null
        }
}

/** A part of the full menu: a single line, or a rubric that unfolds its lines. */
sealed interface MenuItem {
    val id: String

    data class Line(val entry: MenuEntry, val icon: ImageVector) : MenuItem {
        override val id: String get() = entry.id
    }

    data class Group(val rubric: Rubric, val entries: List<MenuEntry>) : MenuItem {
        override val id: String get() = rubric.id
    }
}

private fun e(id: String, label: StringResource, target: MenuTarget, approximate: Boolean = false) = MenuEntry(id, label, target, approximate)

/** The line of the menu that stands for a view of a rubric: the same word, the same target. */
/** The page of a ballot of « Élections », under its stable identifier. */
private fun scrutin(id: String, label: StringResource) = MenuEntry("elections-$id", label, MenuTarget.Elections(ElectionsDestination.Scrutin(id)))

private fun view(rubric: Rubric, id: String, entryId: String = id): MenuEntry = rubric.view(id).let { MenuEntry(entryId, it.label, it.target) }

/**
 * The full menu (D-244): the rubrics of D-242 with every feature of the application, each line on
 * its real page; « Élections » first (D-242), « Mon espace » last. « Administration » comes after
 * it for the members of the team only (drawn by the shell, D-258).
 */
object FullMenu {
    val items: List<MenuItem> = listOf(
        MenuItem.Line(view(Rubric.DECIDER, "elections", entryId = "elections-une"), Lucide.Vote),
        MenuItem.Group(
            Rubric.INFORMER,
            listOf(
                view(Rubric.INFORMER, "en-direct"),
                view(Rubric.INFORMER, "mouvement"),
                e("chronologie", Res.string.menu_chronologie, MenuTarget.Voir(VoirDestination.Chronology)),
                e("chiffres", Res.string.menu_chiffres, MenuTarget.Voir(VoirDestination.KeyFigures(VoirAxis.MOUVEMENT))),
                e("monde", Res.string.menu_monde, MenuTarget.Voir(VoirDestination.World)),
                e("victoires", Res.string.menu_victoires, MenuTarget.Voir(VoirDestination.Victories)),
                view(Rubric.INFORMER, "pouvoir"),
                e("partis", Res.string.menu_partis, MenuTarget.Voir(VoirDestination.Parties)),
                e("responsables", Res.string.menu_responsables, MenuTarget.Voir(VoirDestination.People)),
                e("textes", Res.string.menu_textes, MenuTarget.Voir(VoirDestination.Bills)),
                e("parlement", Res.string.menu_parlement, MenuTarget.Parliament(null)),
                e("parlement-semaine", Res.string.menu_parlement_semaine, MenuTarget.Parliament(ParliamentPage.Week)),
                e("mes-elus-ont-vote", Res.string.menu_mes_elus_ont_vote, MenuTarget.Parliament(ParliamentPage.MyVotes)),
                e("presence", Res.string.menu_presence, MenuTarget.Parliament(ParliamentPage.Presence)),
                e("parrainages", Res.string.menu_parrainages, MenuTarget.Parliament(ParliamentPage.Sponsorships)),
                e("applicometre", Res.string.menu_applicometre, MenuTarget.Parliament(ParliamentPage.Application)),
                view(Rubric.INFORMER, "libertes"),
                // The dossiers have no list of their own: they are shown on the home of « Libertés ».
                e("dossiers", Res.string.menu_dossiers, MenuTarget.VoirAxisHome(VoirAxis.LIBERTES), approximate = true),
                view(Rubric.INFORMER, "comprendre"),
                e("cap", Res.string.menu_cap, MenuTarget.Comprendre(ComprendreSection.CAP)),
                e("cinq-minutes", Res.string.menu_cinq_minutes, MenuTarget.Comprendre(ComprendreSection.COURSES)),
                e("qui-decide", Res.string.menu_qui_decide, MenuTarget.Comprendre(ComprendreSection.WHO)),
                e("mes-elus", Res.string.menu_mes_elus, MenuTarget.Comprendre(ComprendreSection.ELUS)),
                e("droits", Res.string.menu_droits, MenuTarget.Comprendre(ComprendreSection.RIGHTS)),
                e("vrai-faux", Res.string.menu_vrai_faux, MenuTarget.Comprendre(ComprendreSection.CHECKS)),
                e("histoire", Res.string.menu_histoire, MenuTarget.Comprendre(ComprendreSection.HISTORY)),
                e("glossaire", Res.string.menu_glossaire, MenuTarget.Comprendre(ComprendreSection.GLOSSARY)),
                e("verifier", Res.string.menu_verifier, MenuTarget.Voir(VoirDestination.Verify)),
                e("transparence", Res.string.menu_transparence, MenuTarget.Voir(VoirDestination.Transparency)),
                e("presse", Res.string.menu_presse, MenuTarget.Voir(VoirDestination.Press)),
                e("corrections", Res.string.menu_corrections, MenuTarget.Voir(VoirDestination.Corrections)),
            ),
        ),
        MenuItem.Group(
            Rubric.AGIR,
            listOf(
                view(Rubric.AGIR, "pour-moi"),
                view(Rubric.AGIR, "appels"),
                view(Rubric.AGIR, "agenda"),
                e("proposer-evenement", Res.string.menu_proposer_evenement, MenuTarget.ProposeMobilization),
                e("kits", Res.string.menu_kits, MenuTarget.Agir(AgirRoute.KITS)),
                e("simulateur", Res.string.menu_simulateur, MenuTarget.Agir(AgirRoute.STRIKE_SIMULATOR)),
                e("solidarite", Res.string.menu_solidarite, MenuTarget.AgirLink(AgirDeepLink.FUNDS)),
                e("entraide", Res.string.menu_entraide, MenuTarget.AgirLink(AgirDeepLink.MISSIONS)),
                e("federer", Res.string.menu_federer, MenuTarget.Agir(AgirRoute.FEDERER)),
                e("proches", Res.string.menu_proches, MenuTarget.Agir(AgirRoute.PROCHES)),
                e("temoigner", Res.string.menu_envoyer_temoignage, MenuTarget.Agir(AgirRoute.TESTIFY)),
                e("temoignages-publies", Res.string.temoignages_publies_menu, MenuTarget.Agir(AgirRoute.TESTIMONIES)),
                // The wall of calls filtered on the calls for witnesses.
                e("appels-temoins", Res.string.menu_appels_temoins, MenuTarget.AgirLink(AgirDeepLink.WITNESS_CALLS)),
                // « Mes témoignages » lives in « Témoigner », beside its form.
                e("mes-temoignages", Res.string.menu_mes_temoignages, MenuTarget.AgirLink(AgirDeepLink.MY_TESTIMONIES)),
                e("camera", Res.string.menu_camera, MenuTarget.AgirLink(AgirDeepLink.CAMERA)),
                e("harcelement", Res.string.menu_harcelement, MenuTarget.HarassmentKit),
                e("manifestation", Res.string.menu_manifestation, MenuTarget.Agir(AgirRoute.MANIFESTATION)),
                e("minuteur", Res.string.menu_minuteur, MenuTarget.AgirLink(AgirDeepLink.TIMER)),
                // « Préparer son téléphone » is a block of the protest mode, not a page.
                e("preparer-telephone", Res.string.menu_preparer_telephone, MenuTarget.Agir(AgirRoute.MANIFESTATION), approximate = true),
                e("scanner", Res.string.menu_scanner, MenuTarget.ScanPoster),
            ),
        ),
        MenuItem.Line(MenuEntry("carte", Rubric.CARTE.title, Rubric.CARTE.home), Rubric.CARTE.icon),
        MenuItem.Group(
            Rubric.DECIDER,
            listOf(
                view(Rubric.DECIDER, "a-la-une"),
                view(Rubric.DECIDER, "revendications"),
                e("proposer", Res.string.menu_proposer, MenuTarget.ProposeRevendication),
                e("mes-revendications", Res.string.menu_mes_revendications, MenuTarget.Revendications("mes-revendications")),
                e("constitution", Res.string.menu_constitution, MenuTarget.DeciderPacte),
                e("deliberation", Res.string.menu_deliberation, MenuTarget.Decider(DeciderSection.DELIBERATION)),
                // « Élections » (merged from `feature/elections`): its comparator, then one page per ballot, in the owner's order.
                e("comparer", Res.string.menu_comparer, MenuTarget.Elections(ElectionsDestination.Comparator)),
                scrutin(ElectionsScrutins.PRESIDENTIELLE, Res.string.menu_elections_presidentielle),
                scrutin(ElectionsScrutins.LEGISLATIVES, Res.string.menu_elections_legislatives),
                scrutin(ElectionsScrutins.EUROPEENNES, Res.string.menu_elections_europeennes),
                scrutin(ElectionsScrutins.REGIONALES, Res.string.menu_elections_regionales),
                scrutin(ElectionsScrutins.DEPARTEMENTALES, Res.string.menu_elections_departementales),
                scrutin(ElectionsScrutins.MUNICIPALES, Res.string.menu_elections_municipales),
                scrutin(ElectionsScrutins.OUTRE_MER_ETRANGER, Res.string.menu_elections_outre_mer_etranger),
                scrutin(ElectionsScrutins.REFERENDUMS, Res.string.menu_elections_referendums),
                // The electoral calendar and the comparison sheets of the home of "Décider" stay reachable (D-210).
                e("elections", Res.string.menu_calendrier_electoral, MenuTarget.Decider(DeciderSection.ELECTIONS)),
                e("fiches-comparaison", Res.string.menu_fiches_comparaison, MenuTarget.DeciderComparator),
                e("petitions", Res.string.menu_petitions, MenuTarget.Decider(DeciderSection.PETITIONS)),
                e("seuils", Res.string.menu_seuils, MenuTarget.DeciderPage(DeciderDestination.Thresholds())),
                e("petitions-closes", Res.string.menu_petitions_closes, MenuTarget.DeciderPage(DeciderDestination.ClosedPetitions)),
                e("petitions-locales", Res.string.menu_petitions_locales, MenuTarget.Decider(DeciderSection.LOCAL_PETITIONS)),
                e("consultations", Res.string.menu_consultations, MenuTarget.Decider(DeciderSection.CONSULTATIONS)),
                e("interpeller", Res.string.menu_interpeller, MenuTarget.Decider(DeciderSection.LETTERS)),
                e("documents", Res.string.menu_documents, MenuTarget.DeciderPage(DeciderDestination.Documents)),
                e("s-engager", Res.string.menu_s_engager, MenuTarget.Agir(AgirRoute.ENGAGER)),
            ),
        ),
        MenuItem.Group(
            Rubric.ENSEMBLE,
            listOf(
                view(Rubric.ENSEMBLE, "fil"),
                view(Rubric.ENSEMBLE, "videos"),
                e("messages", Res.string.menu_messages, MenuTarget.Messages(MessagesView.PRIVATE)),
                e("flux", Res.string.menu_flux, MenuTarget.Messages(MessagesView.FLOWS)),
                view(Rubric.ENSEMBLE, "collectifs"),
                e("salons", Res.string.menu_salons, MenuTarget.Agir(AgirRoute.ROOMS)),
                e("organisations", Res.string.menu_organisations, MenuTarget.Agir(AgirRoute.ORGANISATIONS)),
                e("se-reunir", Res.string.menu_se_reunir, MenuTarget.Agir(AgirRoute.GATHER)),
            ),
        ),
        MenuItem.Line(MenuEntry("mon-espace", Res.string.menu_my_space, MenuTarget.OpenSpace(Space.MON_ESPACE)), Lucide.CircleUserRound),
    )

    val groups: List<MenuItem.Group> = items.filterIsInstance<MenuItem.Group>()

    /** Every line of the menu, in the order of the page. */
    val entries: List<MenuEntry> = items.flatMap { item ->
        when (item) {
            is MenuItem.Line -> listOf(item.entry)
            is MenuItem.Group -> item.entries
        }
    }

    /** The rubric whose lines hold the given one. */
    fun groupOf(entry: MenuEntry): MenuItem.Group? = groups.firstOrNull { entry in it.entries }

    /**
     * The line to mark for a screen: the one of its tab, else the one that opens its space, else the
     * first one leading to its space; the lines of its own rubric come first.
     */
    fun entryFor(place: ShellPlace): MenuEntry? {
        val tab = Rubric.viewOf(place)?.target
        val rubric = Rubric.of(place)
        val pool = groups.firstOrNull { it.rubric == rubric }?.entries.orEmpty() + entries
        return pool.firstOrNull { tab != null && it.target == tab }
            ?: pool.firstOrNull { it.target == MenuTarget.OpenSpace(place.space) }
            ?: pool.firstOrNull { it.space == place.space }
    }
}
