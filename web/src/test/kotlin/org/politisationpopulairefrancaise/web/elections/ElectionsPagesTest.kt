package org.politisationpopulairefrancaise.web.elections

import kotlinx.html.html
import kotlinx.html.stream.createHTML
import org.politisationpopulairefrancaise.web.SiteNavigation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ElectionsPagesTest {

    @Test
    fun theHomeListsTheBallotsInTheOrderOfTheMenu() {
        val html = createHTML().html { electionsHomeDocument() }
        val main = html.substring(html.indexOf("<main id=\"contenu\">"), html.indexOf("</main>"))
        val links = ElectionsLinks.scrutins.map { "<a href=\"/elections/${it.id}\">${it.label}</a>" }
        val positions = links.map { main.indexOf(it) }
        assertTrue(positions.all { it >= 0 }, "every ballot has its link: $positions")
        assertEquals(positions.sorted(), positions, "in the order of the menu")
        assertEquals(
            listOf("presidentielle", "legislatives", "europeennes", "regionales", "departementales", "municipales", "outre-mer-etranger", "referendums"),
            ElectionsLinks.scrutins.map { it.id },
        )
        // What is already published stays one link away: the comparator by theme and the calendar of "Décider",
        // each link naming the rubric it leads to.
        assertTrue(main.contains("<a href=\"/decider#comparateur\">Le comparateur par thème, dans Se politiser</a>"))
        assertTrue(main.contains("<a href=\"/decider#calendrier\">Le calendrier électoral, dans Se politiser</a>"))
        // The blocks are the tinted cards of the rubric (decision 10.2: not « blanc sur blanc »).
        assertEquals(2, Regex("<section class=\"info-card\"").findAll(main).count())
        // Readable without script; no address carries a choice of candidates or of criteria.
        assertFalse(html.contains("<script"))
        assertFalse(html.contains("<form"))
        assertFalse(Regex("""href="/elections[^"]*\?""").containsMatchIn(html))
        assertFalse(html.contains("[EXEMPLE]"))
    }

    @Test
    fun theMenuMarksThePageOnScreenAndThePresidentialElectionStandsOut() {
        val home = createHTML().html { electionsHomeDocument() }
        assertTrue(home.contains("<a href=\"/elections\" aria-current=\"page\">Comparateur</a>"))
        assertTrue(home.contains("<a href=\"/elections/presidentielle\" class=\"nav-accent\">Élections présidentielles</a>"))
        assertTrue(home.contains("<a href=\"/elections/legislatives\">Élections législatives</a>"))

        val scrutin = ElectionsLinks.scrutins.first { it.id == "municipales" }
        val page = createHTML().html { electionsScrutinDocument(scrutin) }
        assertTrue(page.contains("<h1>Élections municipales</h1>"))
        // A real breadcrumb: a landmark for screen readers, the page on screen named last.
        assertTrue(Regex("<nav class=\"breadcrumb\"[^>]*aria-label=\"Fil d’Ariane\"").containsMatchIn(page))
        assertTrue(Regex("<span aria-current=\"page\">\\s*Élections municipales\\s*</span>").containsMatchIn(page))
        assertTrue(page.contains("<a href=\"/elections/municipales\" aria-current=\"page\">Élections municipales</a>"))
        assertTrue(page.contains("<a href=\"/elections\">Comparateur</a>"), "the comparator is not marked on the page of a ballot")
        assertEquals(1, Regex("<details class=\"nav-group\" open").findAll(page).count())
        assertFalse(page.contains("<script"))
    }

    @Test
    fun theRubricOfTheSiteMirrorsTheOneOfTheApplication() {
        val rubric = SiteNavigation.rubrics.first { it.id == "elections" }
        assertEquals(
            listOf(
                "Comparateur", "Élections présidentielles", "Élections législatives", "Élections européennes", "Élections régionales",
                "Élections départementales", "Élections municipales", "Outre-mer et Français de l’étranger", "Référendums",
            ),
            rubric.children.map { it.label },
        )
        assertEquals("/elections", rubric.href)
        assertTrue(rubric.startsWithHome)
        // « Prochaines élections » and « Comparer les candidats » left « Se politiser »: no duplicate.
        val politiser = SiteNavigation.rubrics.first { it.id == "se-politiser" }
        assertEquals(listOf("S’engager en politique", "Interpeller mes élus", "Demander un document administratif"), politiser.children.map { it.label })
    }
}
