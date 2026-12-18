package org.politisationpopulairefrancaise.web.decider.candidats

import org.politisationpopulairefrancaise.core.decider.reel.*
import kotlinx.html.HTML
import kotlinx.html.html
import kotlinx.html.stream.createHTML
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The comparator of the programmes on the site, from the bundled fictional set (every measure marked [EXEMPLE]). */
class ProgrammePagesTest {
    private val data = DeciderData.bundled()

    private fun render(block: HTML.() -> Unit): String = createHTML().html(block = block)

    private fun page(slugs: List<String>, theme: String? = null, query: String = ""): String {
        val comparison = ProgrammeComparator.compare(data, data.selection(slugs), theme, query)
        return render { programmesDocument(data, comparison, theme) }
    }

    private fun checkPage(html: String) {
        assertTrue(html.contains("<meta name=\"robots\" content=\"noindex, nofollow\">"))
        assertFalse(html.contains("<script", ignoreCase = true), "readable without script")
        assertFalse(html.contains("style=\""), "no inline style")
        assertFalse(html.contains("—"), "no em dash")
        listOf("mensonge", "score", "classement des").forEach { assertFalse(html.lowercase().contains(it), it) }
    }

    @Test
    fun theProgrammesAreSideBySideThemeByThemeInAlphabeticalOrder() {
        val html = page(listOf("dominique-fictif", "alex-modele", "camille-exemple", "sacha-temoin"))
        checkPage(html)
        assertTrue(html.contains("cité mot pour mot du programme"))
        assertTrue(html.contains("Seul le classement par thème et sous-thème est fait par l’IA"))
        assertFalse(html.contains("reprise fidèlement"))
        assertFalse(html.contains("Rédigé par l’IA"), "the text of the measures is quoted, not written")
        // Columns in the order of the index, whatever the order asked.
        val head = html.substringAfter("id=\"theme-institutions\"").substringBefore("</thead>")
        val order = listOf("camille-exemple", "dominique-fictif", "alex-modele", "sacha-temoin").map { head.indexOf("/decider/candidats/$it\"") }
        assertTrue(order.all { it > 0 } && order == order.sorted(), order.toString())
        // Silence is said, a programme not integrated is not read as silence.
        assertTrue(head.contains("Non précisé dans le programme"))
        assertTrue(head.contains("Programme pas encore intégré"))
        // Each measure: its text, the exact words, its costing when given, its source with the page.
        assertTrue(html.contains("[EXEMPLE] Ouvrir 10 000 lits à l’hôpital public."))
        assertTrue(html.contains("Chiffrage donné par le candidat : [EXEMPLE] 2 milliards d’euros par an"))
        assertTrue(html.contains("href=\"https://example.org/exemple/alex-modele-programme\""))
        assertTrue(html.contains(", page 9"))
        // Themes nobody speaks of are not shown; the filter lists them all.
        assertFalse(html.contains("id=\"theme-europe\""))
        assertTrue(html.contains("t=europe"))
        assertTrue(html.contains("class=\"table-scroll\""))
    }

    @Test
    fun theFilterAndTheSearchWorkWithoutScript() {
        val one = page(listOf("alex-modele", "camille-exemple"), theme = "sante")
        assertEquals(1, Regex("<section class=\"programme-theme\"").findAll(one).count())
        assertTrue(one.contains("aria-current=\"page\">Santé"))
        val found = page(listOf("alex-modele", "camille-exemple"), query = "REFERENDUM")
        assertTrue(found.contains("[EXEMPLE] Créer un référendum d’initiative citoyenne."))
        assertTrue(found.contains("[EXEMPLE] Organiser un référendum chaque année."))
        assertFalse(found.contains("[EXEMPLE] Élire les députés à la proportionnelle."))
        assertTrue(found.contains("name=\"q\""))
        assertTrue(found.contains("value=\"REFERENDUM\""))
        val none = page(listOf("alex-modele", "camille-exemple"), query = "introuvable")
        assertTrue(none.contains("Aucune mesure ne contient « introuvable »."))
    }

    @Test
    fun aSheetWithMeasuresShowsThemInsteadOfTheOldPoints() {
        val html = render { candidateDocument(data, data.person("alex-modele")!!) }
        assertTrue(html.contains("4 mesures citées mot pour mot"))
        assertTrue(html.contains("href=\"/decider/comparer/programmes?c=alex-modele\""))
        assertFalse(html.contains("Son programme en"))
        assertFalse(html.contains("programme-points"))
        // One candidate alone: all of their programme, theme by theme.
        val one = page(listOf("alex-modele"))
        assertTrue(one.contains("[EXEMPLE] Ouvrir 10 000 lits à l’hôpital public."))
    }

    @Test
    fun theLinksKeepTheCandidatesAndTheSearch() {
        assertEquals("/decider/comparer/programmes?c=a&c=b&t=sante&q=h%C3%B4pital+public", ProgrammeLinks.of(listOf("a", "b"), "sante", "hôpital public"))
    }

    @Test
    fun thePickerOffersTheProgrammesAndAsksForTwoCandidates() {
        val html = render { pickerDocument(data, needTwo = true) }
        assertTrue(html.contains("formaction=\"/decider/comparer/programmes\""))
        assertTrue(html.contains("Comparer mesure par mesure"))
        assertTrue(html.contains("Cochez au moins deux candidats"))
    }
}
