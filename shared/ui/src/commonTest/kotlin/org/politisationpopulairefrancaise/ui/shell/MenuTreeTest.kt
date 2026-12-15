package org.politisationpopulairefrancaise.ui.shell

import org.politisationpopulairefrancaise.ui.elections.ElectionsDestination
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.voir.VoirAxis
import org.politisationpopulairefrancaise.ui.agir.AgirDeepLink
import org.politisationpopulairefrancaise.ui.agir.AgirRoute
import org.politisationpopulairefrancaise.ui.decider.DeciderDestination
import org.politisationpopulairefrancaise.ui.decider.DeciderSection
import org.politisationpopulairefrancaise.ui.messages.MessagesView
import org.politisationpopulairefrancaise.ui.voir.VoirDestination
import org.politisationpopulairefrancaise.ui.voir.parlement.ParliamentPage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The rubrics and the full menu as data (D-242, D-244): the five rubrics and their views, a place
 * for every screen, and a real page behind every line of the menu.
 */
class MenuTreeTest {

    private fun target(id: String): MenuTarget = FullMenu.entries.single { it.id == id }.target

    @Test
    fun theFiveRubricsAndTheirViewsFollowTheDecisionOfTheOwner() {
        assertEquals(listOf("s-informer", "agir", "carte", "decider", "ensemble"), Rubric.entries.map { it.id })
        assertEquals(listOf("en-direct", "comprendre", "pouvoir", "mouvement", "libertes"), Rubric.INFORMER.views.map { it.id })
        assertEquals(listOf("pour-moi", "appels", "agenda", "kits"), Rubric.AGIR.views.map { it.id })
        assertTrue(Rubric.CARTE.views.isEmpty())
        assertEquals(listOf("a-la-une", "revendications", "elections", "petitions"), Rubric.DECIDER.views.map { it.id })
        assertEquals(listOf("fil", "videos", "messages", "collectifs"), Rubric.ENSEMBLE.views.map { it.id })
        // The application arrives on « S'informer », « En direct »; the video feed is announced, not built.
        assertEquals(MenuTarget.OpenSpace(Space.default), Rubric.landing.home)
        // « Vidéos » opens its screen, which says « Bientôt » itself: no view is announced without a screen any more.
        assertEquals(emptyList(), Rubric.entries.flatMap { it.views }.filter { it.isSoon }.map { it.id })
        assertEquals("videos", Rubric.viewOf(ShellPlace(Space.FIL, videos = true))?.id)
        assertEquals("fil", Rubric.viewOf(ShellPlace(Space.FIL))?.id)
        assertEquals(MenuTarget.OpenSpace(Space.CARTE), Rubric.CARTE.home)
    }

    @Test
    fun everyScreenHasItsRubricAndAtMostOneTab() {
        val places = Space.entries.flatMap { space ->
            when (space) {
                Space.AGIR -> AgirRoute.entries.map { ShellPlace(space, agirRoute = it) }
                Space.VOIR -> VoirAxis.entries.map { ShellPlace(space, voirAxis = it) }
                Space.DECIDER -> (DeciderTopic.entries + null).map { ShellPlace(space, deciderTopic = it) }
                else -> listOf(ShellPlace(space))
            }
        }
        for (place in places) {
            val rubric = Rubric.of(place)
            if (place.space == Space.MON_ESPACE) assertNull(rubric, "Mon espace is outside the rubrics") else assertNotNull(rubric, "$place has a rubric")
            val showing = Rubric.entries.flatMap { r -> r.views.filter { it.shows(place) }.map { r to it } }
            assertTrue(showing.size <= 1, "$place: one tab at most, got ${showing.map { it.second.id }}")
            showing.singleOrNull()?.let { (owner, _) -> assertEquals(rubric, owner, "$place: the tab belongs to the rubric of the screen") }
        }
        // The screens that moved to another rubric than their space.
        assertEquals(Rubric.ENSEMBLE, Rubric.of(ShellPlace(Space.AGIR, agirRoute = AgirRoute.COLLECTIVES)))
        assertEquals(Rubric.ENSEMBLE, Rubric.of(ShellPlace(Space.AGIR, agirRoute = AgirRoute.ROOMS)))
        assertEquals(Rubric.DECIDER, Rubric.of(ShellPlace(Space.AGIR, agirRoute = AgirRoute.ENGAGER)))
        assertEquals(Rubric.AGIR, Rubric.of(ShellPlace(Space.APPELS)))
        assertEquals("appels", Rubric.viewOf(ShellPlace(Space.AGIR, agirRoute = AgirRoute.CALLS))?.id)
        assertEquals("pour-moi", Rubric.viewOf(ShellPlace(Space.AGIR, agirRoute = AgirRoute.TESTIFY))?.id)
        assertEquals("elections", Rubric.viewOf(ShellPlace(Space.DECIDER, deciderTopic = DeciderTopic.ELECTIONS))?.id)
        // Every space is the home of a view, the map and « Mon espace » apart: the bars reach them directly.
        val homes = Rubric.entries.flatMap { it.views }.mapNotNull { it.space }
        assertEquals(homes.size, homes.toSet().size, "a space is the home of one view")
        assertEquals(Space.entries.toSet() - Space.CARTE - Space.MON_ESPACE, homes.toSet())
    }

    @Test
    fun theMenuFollowsTheRubricsWithElectionsFirstAndMonEspaceLast() {
        assertEquals(listOf("elections-une", "s-informer", "agir", "carte", "decider", "ensemble", "mon-espace"), FullMenu.items.map { it.id })
        assertEquals(Rubric.DECIDER.view("elections").target, target("elections-une"))
        assertEquals(MenuTarget.OpenSpace(Space.MON_ESPACE), target("mon-espace"))
        val ids = FullMenu.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "the identifiers of the lines are unique")
        // Every view of a rubric is a line of its rubric in the menu.
        for (group in FullMenu.groups) for (view in group.rubric.views) {
            assertTrue(group.entries.any { it.target == view.target || (view.space != null && it.space == view.space) }, "${group.rubric.id}: the view ${view.id} is in the menu")
        }
    }

    @Test
    fun everyLineOpensItsOwnPage() {
        // No line leads to a generic home in place of its page: inside a rubric, two lines never share a target,
        // unless the feature has no page of its own yet and says so.
        for (group in FullMenu.groups) {
            val precise = group.entries.filterNot { it.approximate || it.target == MenuTarget.Soon }
            val shared = precise.groupBy { it.target }.filterValues { it.size > 1 }
            assertTrue(shared.isEmpty(), "${group.rubric.id}: lines with the same target: ${shared.values.map { lines -> lines.map { it.id } }}")
            for (entry in group.entries.filter { it.approximate }) {
                assertTrue(precise.any { it.target == entry.target }, "${entry.id}: an approximate line opens the page that holds it")
            }
        }
        // Across the rubrics too, apart from « Élections », kept as the first line of the menu.
        val precise = FullMenu.entries.filterNot { it.approximate || it.target == MenuTarget.Soon || it.id == "elections-une" }
        assertEquals(precise.size, precise.map { it.target }.toSet().size, "a page has one line")
        // The AIDE sheet is not a page of the menu: it has its button in the top bar.
        assertFalse(FullMenu.entries.any { it.target == MenuTarget.HelpSheet })
        // What is announced but not built, and what still opens the page that holds it: known, and no more.
        assertEquals(setOf("appels-temoins", "mes-temoignages"), FullMenu.entries.filter { it.target == MenuTarget.Soon }.map { it.id }.toSet())
        assertEquals(setOf("dossiers", "preparer-telephone"), FullMenu.entries.filter { it.approximate }.map { it.id }.toSet())
    }

    @Test
    fun theLinesThatWereMistargetedOpenTheirRealPage() {
        assertEquals(MenuTarget.AgirLink(AgirDeepLink.CAMERA), target("camera"))
        assertEquals(MenuTarget.Decider(DeciderSection.ELECTIONS), target("elections"))
        assertEquals(MenuTarget.Elections(ElectionsDestination.Comparator), target("comparer"))
        assertEquals(MenuTarget.DeciderComparator, target("fiches-comparaison"))
        assertEquals(MenuTarget.Decider(DeciderSection.LETTERS), target("interpeller"))
        assertEquals(MenuTarget.Decider(DeciderSection.LOCAL_PETITIONS), target("petitions-locales"))
        assertEquals(MenuTarget.Decider(DeciderSection.CONSULTATIONS), target("consultations"))
        assertEquals(MenuTarget.Decider(DeciderSection.PETITIONS), target("petitions"))
        assertEquals(MenuTarget.Messages(MessagesView.PRIVATE), target("messages"))
        assertEquals(MenuTarget.Voir(VoirDestination.Parties), target("partis"))
    }

    @Test
    fun theFeaturesThatHadNoEntryHaveOne() {
        val expected = mapOf(
            "parlement" to MenuTarget.Parliament(null),
            "parlement-semaine" to MenuTarget.Parliament(ParliamentPage.Week),
            "mes-elus-ont-vote" to MenuTarget.Parliament(ParliamentPage.MyVotes),
            "presence" to MenuTarget.Parliament(ParliamentPage.Presence),
            "parrainages" to MenuTarget.Parliament(ParliamentPage.Sponsorships),
            "applicometre" to MenuTarget.Parliament(ParliamentPage.Application),
            "deliberation" to MenuTarget.Decider(DeciderSection.DELIBERATION),
            "seuils" to MenuTarget.DeciderPage(DeciderDestination.Thresholds()),
            "petitions-closes" to MenuTarget.DeciderPage(DeciderDestination.ClosedPetitions),
            "salons" to MenuTarget.Agir(AgirRoute.ROOMS),
            "entraide" to MenuTarget.AgirLink(AgirDeepLink.MISSIONS),
            "minuteur" to MenuTarget.AgirLink(AgirDeepLink.TIMER),
            "scanner" to MenuTarget.ScanPoster,
            "victoires" to MenuTarget.Voir(VoirDestination.Victories),
            "monde" to MenuTarget.Voir(VoirDestination.World),
            "chronologie" to MenuTarget.Voir(VoirDestination.Chronology),
            "chiffres" to MenuTarget.Voir(VoirDestination.KeyFigures(VoirAxis.MOUVEMENT)),
            "presse" to MenuTarget.Voir(VoirDestination.Press),
            "corrections" to MenuTarget.Voir(VoirDestination.Corrections),
        )
        for ((id, wanted) in expected) assertEquals(wanted, target(id), id)
        // Every rubric of "Agir" is reached by a line, its home included.
        val routes = FullMenu.entries.mapNotNull { entry ->
            when (val t = entry.target) {
                is MenuTarget.Agir -> t.route
                is MenuTarget.AgirLink -> t.link.route
                MenuTarget.OpenSpace(Space.AGIR) -> AgirRoute.HOME
                MenuTarget.OpenSpace(Space.APPELS) -> AgirRoute.CALLS
                else -> null
            }
        }.toSet()
        assertEquals(AgirRoute.entries.toSet(), routes)
    }

    @Test
    fun theLineOfTheCurrentScreenIsTheOneOfItsRubric() {
        assertEquals("en-direct", FullMenu.entryFor(ShellPlace(Space.EN_DIRECT))?.id)
        assertEquals("carte", FullMenu.entryFor(ShellPlace(Space.CARTE))?.id)
        assertEquals("mon-espace", FullMenu.entryFor(ShellPlace(Space.MON_ESPACE))?.id)
        // « Élections » is the space of the elections since the merge of its branch: its first line of the menu is the one marked.
        assertEquals("elections-une", FullMenu.entryFor(ShellPlace(Space.ELECTIONS))?.id)
        assertEquals("elections-une", FullMenu.entryFor(ShellPlace(Space.DECIDER, deciderTopic = DeciderTopic.ELECTIONS))?.id)
        assertEquals("collectifs", FullMenu.entryFor(ShellPlace(Space.AGIR, agirRoute = AgirRoute.COLLECTIVES))?.id)
        assertEquals("messages", FullMenu.entryFor(ShellPlace(Space.MESSAGES))?.id)
    }
}
