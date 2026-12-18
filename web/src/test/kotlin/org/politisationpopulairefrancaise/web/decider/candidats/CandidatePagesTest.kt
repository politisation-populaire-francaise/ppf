package org.politisationpopulairefrancaise.web.decider.candidats

import org.politisationpopulairefrancaise.core.decider.reel.*
import kotlinx.html.HTML
import kotlinx.html.html
import kotlinx.html.stream.createHTML
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The pages of the candidates and of the comparator, rendered from the bundled fictional set. */
class CandidatePagesTest {
    private val data = DeciderData.bundled()
    private val declared = listOf("sacha-temoin", "alex-modele", "camille-exemple", "dominique-fictif")

    private fun render(block: HTML.() -> Unit): String = createHTML().html(block = block)

    /** What every page about named persons owes: the visible line, noindex, no script, the vocabulary of M17. */
    private fun checkPage(html: String) {
        assertTrue(html.contains("<meta name=\"robots\" content=\"noindex, nofollow\">"))
        val notice = html.substring(html.indexOf("<p class=\"ai-notice\">")).substringBefore("</p>")
        assertTrue(notice.contains("[EXEMPLE]"), notice)
        assertTrue(notice.contains("Rédigé par l’IA, en cours de relecture"), notice)
        assertTrue(notice.contains("Données du "), notice)
        assertTrue(notice.contains("<a href=\"/signaler\">Signaler une erreur</a>"), notice)
        assertFalse(html.contains("<script", ignoreCase = true), "readable without script")
        assertFalse(html.contains("style=\""), "no inline style")
        assertFalse(Regex(" on[a-z]+=\"").containsMatchIn(html), "no event handler")
        assertFalse(html.contains("—"), "no em dash")
        val words = html.lowercase()
        listOf("mensonge", "menteur", "a menti", "score", "note sur", "points sur").forEach { assertFalse(words.contains(it), it) }
        // The sources are the only addresses of other sites, and they are plain links.
        assertFalse(Regex("""<(img|link|iframe|form)[^>]*(src|href|action)="https?://""").containsMatchIn(html))
    }

    private fun card(html: String, slug: String): String {
        val start = html.indexOf("href=\"/decider/candidats/$slug\"")
        assertTrue(start >= 0, slug)
        return html.substring(start).substringBefore("</article>")
    }

    @Test
    fun theComparatorShowsOneMeasureWithOneCardPerCandidateInAlphabeticalOrder() {
        val measure = assertNotNull(data.acts.measure("referendum-citoyen"))
        val html = render { compareDocument(data, data.selection(declared), measure) }
        checkPage(html)
        assertTrue(html.contains("Mesure 1 sur 7"))
        assertEquals(4, Regex("<article class=\"object-card\">").findAll(html).count())
        // The order of the index (family names), whatever the order asked.
        val positions = listOf("camille-exemple", "dominique-fictif", "alex-modele", "sacha-temoin").map { html.indexOf("href=\"/decider/candidats/$it\"") }
        assertTrue(positions.all { it > 0 } && positions == positions.sorted(), positions.toString())
        // The verdict in words.
        assertTrue(card(html, "alex-modele").contains("<p class=\"verdict-word\">Pour</p>"))
        assertTrue(card(html, "sacha-temoin").contains("<p class=\"verdict-word\">Contre</p>"))
        assertTrue(card(html, "camille-exemple").contains("<p class=\"verdict-word verdict-contradicted\">S’est contredit</p>"))
        assertTrue(card(html, "camille-exemple").contains("3 actes pour, 2 contre"))
        val nothing = card(html, "dominique-fictif")
        assertTrue(nothing.contains("Aucune position trouvée"))
        assertTrue(nothing.contains("Proposer une source"))
        // Each act: its date, its kind, its position, its source; the contradictions flagged.
        val camille = card(html, "camille-exemple")
        assertTrue(camille.contains("<p class=\"contradiction\">Contredit "), camille)
        assertTrue(camille.contains("<time datetime=\"2026-11-12\">"), camille)
        assertTrue(camille.contains("href=\"https://example.org/exemple/"), camille)
        assertTrue(camille.contains("(site extérieur"), camille)
        assertTrue(camille.contains("href=\"/decider/candidats/camille-exemple/actes/referendum-citoyen\""), camille)
        // One measure at a time: the next one is a link, the others a table of words.
        assertTrue(html.contains("href=\"/decider/comparer?c=camille-exemple&amp;c=dominique-fictif&amp;c=alex-modele&amp;c=sacha-temoin&amp;m=vote-blanc\""))
        assertTrue(html.contains("<caption>Ce que disent les actes de chaque candidat, en un mot</caption>"))
    }

    @Test
    fun withoutCandidatesTheComparatorAsksWhoToCompare() {
        val html = render { pickerDocument(data) }
        checkPage(html)
        assertTrue(html.contains("<form"))
        assertTrue(html.contains("method=\"get\""))
        assertEquals(4, Regex("<input type=\"checkbox\" name=\"c\"").findAll(html).count(), "the declared candidates only")
        assertFalse(html.contains("value=\"morgan-specimen\""))
        assertEquals(2, Regex("<button").findAll(html).count(), "the two comparisons, nothing else")
        assertTrue(html.contains(">Comparer les programmes</button>"))
        assertTrue(html.contains(">Comparer mesure par mesure</button>"))
    }

    @Test
    fun everyActOfACandidateOnAMeasureWithItsFilter() {
        val person = assertNotNull(data.person("camille-exemple"))
        val measure = assertNotNull(data.acts.measure("referendum-citoyen"))
        val all = render { actsDocument(data, person, measure) }
        checkPage(all)
        assertTrue(all.contains("S’est contredit"))
        fun counted(html: String): Int = Regex("<p class=\"act-meta\">").findAll(html.substringBefore("Autres actes relevés")).count()
        assertEquals(5, counted(all))
        assertTrue(all.contains(">5 actes qui prennent position</h2>"))
        assertTrue(all.contains("href=\"/decider/candidats/camille-exemple/actes/referendum-citoyen?type=votes\""))
        val votes = render { actsDocument(data, person, measure, ActFilter.fromId("votes")) }
        assertEquals(1, counted(votes))
    }

    @Test
    fun theSheetOfACandidateStartsWithTheConstitutionAndCoversEverySection() {
        val person = assertNotNull(data.person("camille-exemple"))
        val html = render { candidateDocument(data, person) }
        checkPage(html)
        val titles = listOf("Constitution Citoyenne et Démocratique", "Son programme", "Ses votes au Parlement", "Paroles et actes", "Justice", "Argent et intérêts", "Son parti")
        val positions = titles.map { html.indexOf("<h2>$it") }
        assertTrue(positions.all { it > 0 } && positions == positions.sorted(), "$titles: $positions")
        assertTrue(html.contains("A signé le "))
        // Camille has the measures of the programme, quoted word for word: they take the place of the old points.
        assertTrue(html.contains("3 mesures citées mot pour mot"))
        assertFalse(html.contains("<ol class=\"programme-points\">"))
        assertTrue(html.contains("href=\"/decider/partis/parti-fictif-b\""))
        // Justice: the status of the procedure and the presumption of innocence, whenever a case is not final.
        data.persons.filter { p -> p.justice.any { !it.final } }.forEach { p ->
            val sheet = render { candidateDocument(data, p) }
            assertTrue(sheet.contains("Présomption d’innocence."), p.slug)
        }
        // The other statuses of the constitution, in words.
        assertTrue(render { candidateDocument(data, assertNotNull(data.person("dominique-fictif"))) }.contains("A refusé de signer le "))
        assertTrue(render { candidateDocument(data, assertNotNull(data.person("alex-modele"))) }.contains("N’a pas signé"))
        assertTrue(render { candidateDocument(data, assertNotNull(data.person("morgan-specimen"))) }.contains("Pas encore de contact"))
    }

    @Test
    fun theElectionsViewListsEveryPersonAndThePartyPageItsMembers() {
        val elections = render { electionsDocument(data) }
        checkPage(elections)
        data.persons.forEach { assertTrue(elections.contains("href=\"/decider/candidats/${it.slug}\""), it.slug) }
        assertTrue(elections.contains("href=\"/decider/comparer\""))
        assertTrue(elections.contains("<a href=\"/decider/elections\" aria-current=\"page\">Élections</a>"))
        val party = render { partyDocument(data, assertNotNull(data.party("parti-fictif-a"))) }
        checkPage(party)
        assertTrue(party.contains("href=\"/decider/candidats/alex-modele\""))
        assertTrue(party.contains("href=\"/decider/candidats/sacha-temoin\""))
    }

    @Test
    fun aContradictionIsWrittenFromTheKindAndTheDateOnly() {
        val record = data.acts.record("camille-exemple", assertNotNull(data.acts.measure("referendum-citoyen")))
        val lines = record.acts.mapNotNull { record.contradicted(it) }.map(::contradictionLine)
        assertTrue(lines.isNotEmpty())
        assertTrue(lines.all { it.startsWith("Contredit son ") }, lines.toString())
    }

    /**
     * A check of the deployment: when PPF_DECIDER_DATA_DIR is set for the tests, the directory is read and every
     * page is rendered from it. Counts only are printed, never a name. Skipped when the variable is not set.
     */
    @Test
    fun theDirectoryOfTheVariableIsAcceptedWhenItIsSet() {
        val directory = System.getenv(DeciderData.DIRECTORY_VARIABLE)?.takeIf { it.isNotBlank() } ?: return
        val real = DeciderData.load(java.nio.file.Path.of(directory))
        val uncounted = real.persons.sumOf { person -> real.acts.measures.sumOf { real.uncountedActs(person, it).size } }
        println(
            "${DeciderData.DIRECTORY_VARIABLE}: ${real.persons.size} persons, ${real.parties.size} parties, ${real.acts.measures.size} measures, " +
                "${real.acts.acts.size} acts counted, ${real.acts.refusedActs} acts refused, $uncounted acts shown without position, " +
                "${real.persons.sumOf { it.acts.size }} acts on the sheets, ${real.persons.sumOf { it.justice.size }} cases, " +
                "${real.persons.count { real.programmePoints(it).size >= Programme.MIN_POINTS }} programmes of ten points or more, " +
                "${real.refused.size} files refused ${real.refused.map { it.reason }}, comparable ${real.comparable.size}, example ${real.isExample}",
        )
        assertTrue(real.persons.isNotEmpty())
        val pages = buildList {
            add(render { electionsDocument(real) })
            add(render { pickerDocument(real) })
            real.acts.measures.forEach { measure -> add(render { compareDocument(real, real.comparable.ifEmpty { real.persons }, measure) }) }
            real.persons.forEach { person ->
                add(render { candidateDocument(real, person) })
                real.acts.measures.forEach { measure -> add(render { actsDocument(real, person, measure) }) }
            }
            real.parties.forEach { party -> add(render { partyDocument(real, party) }) }
        }
        pages.forEach { html ->
            assertTrue(html.contains("<meta name=\"robots\" content=\"noindex, nofollow\">"))
            assertTrue(html.contains("Rédigé par l’IA, en cours de relecture"))
            assertFalse(html.lowercase().contains("mensonge"))
            assertFalse(html.contains("<script", ignoreCase = true))
        }
    }
}
