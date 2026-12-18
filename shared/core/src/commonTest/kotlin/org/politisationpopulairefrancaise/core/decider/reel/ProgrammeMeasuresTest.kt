package org.politisationpopulairefrancaise.core.decider.reel

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Every measure of a programme and the comparison theme by theme, read from invented files marked [EXEMPLE]. */
class ProgrammeMeasuresTest {
    private fun source(slug: String, page: String? = null) =
        """{"titre": "[EXEMPLE] Programme $slug", "url": "https://example.org/exemple/$slug"${page?.let { ", \"page\": \"$it\"" } ?: ""}}"""

    private val themes = """{"schema": "ppf-decider-reel/1", "mesures": [], "themes_programme": [
      {"id": "institutions", "titre": "[EXEMPLE] Institutions", "sous_themes": [{"id": "referendum", "titre": "[EXEMPLE] Référendum"}, {"id": "autres", "titre": "Autres mesures"}]},
      {"id": "sante", "titre": "[EXEMPLE] Santé", "sous_themes": [{"id": "hopital", "titre": "[EXEMPLE] Hôpital"}]},
      {"id": "logement", "titre": "[EXEMPLE] Logement", "sous_themes": [{"id": "loyers", "titre": "[EXEMPLE] Loyers"}]},
      {"id": "sans-sous-theme", "titre": "[EXEMPLE] Refusé", "sous_themes": []}
    ]}"""

    private fun person(slug: String, measures: String) = """{"schema": "ppf-decider-reel/1", "slug": "$slug", "nom": "[EXEMPLE] $slug",
      "candidature": {"statut": "candidat-declare"}, "programme": {"statut": "publie", "points": [], "mesures": [$measures]}}"""

    private fun data(vararg persons: Pair<String, String>, measuresFile: String? = themes): DeciderData {
        val files = mutableMapOf(
            "index.json" to """{"schema": "ppf-decider-reel/1", "personnes": [${persons.joinToString { """{"fichier": "personnes/${it.first}.json"}""" }}], "partis": []}""",
            "actes.json" to DeciderDataFixtures.ACTS,
        )
        measuresFile?.let { files["mesures.json"] = it }
        persons.forEach { (slug, measures) -> files["personnes/$slug.json"] = person(slug, measures) }
        return DeciderData.parse { files[it] }
    }

    private val lou = "lou-essai" to """
      {"id": "lou-1", "theme": "institutions", "sous_theme": "referendum", "texte": "[EXEMPLE] Créer un référendum d’initiative citoyenne.", "citation": "[EXEMPLE] référendum", "source": ${source("lou", "12")}},
      {"id": "lou-2", "theme": "sante", "sous_theme": "hopital", "texte": "[EXEMPLE] Ouvrir des lits à l’hôpital.",
       "chiffrage": {"montant": "[EXEMPLE] 2 milliards d’euros par an", "source": ${source("lou-chiffrage")}}, "source": ${source("lou")}},
      {"id": "lou-3", "theme": "sante", "sous_theme": "hopital", "texte": "[EXEMPLE] Sans source."},
      {"id": "lou-4", "theme": "inconnu", "sous_theme": "hopital", "texte": "[EXEMPLE] Thème inconnu.", "source": ${source("lou")}},
      {"id": "lou-5", "theme": "sante", "sous_theme": "loyers", "texte": "[EXEMPLE] Sous-thème d’un autre thème.", "source": ${source("lou")}},
      {"id": "lou-1", "theme": "sante", "sous_theme": "hopital", "texte": "[EXEMPLE] Doublon.", "source": ${source("lou")}},
      {"id": "lou-6", "theme": "sante", "sous_theme": "hopital", "texte": "[EXEMPLE] Adresse refusée.", "source": {"titre": "x", "url": "javascript:alert(1)"}}"""

    private val noa = "noa-maquette" to """
      {"id": "noa-1", "theme": "institutions", "sous_theme": "autres", "texte": "[EXEMPLE] Réduire le nombre de parlementaires.", "source": ${source("noa")}},
      {"id": "noa-2", "theme": "institutions", "sous_theme": "referendum", "texte": "[EXEMPLE] Un référendum par an.", "source": ${source("noa")}}"""

    private val sam = "sam-vide" to ""

    @Test
    fun onlyWellFormedMeasuresWithASourceAndAKnownThemeAreRead() {
        val sheet = data(lou).persons.single()
        assertEquals(listOf("lou-1", "lou-2"), sheet.programme.measures.map { it.id })
        assertEquals(5, sheet.programme.refusedMeasures)
        val first = sheet.programme.measures.first()
        assertEquals("12", first.source.page)
        assertEquals("[EXEMPLE] référendum", first.quote)
        val costing = sheet.programme.measures[1].costing
        assertEquals("[EXEMPLE] 2 milliards d’euros par an", costing?.amount)
        assertEquals("https://example.org/exemple/lou-chiffrage", costing?.source?.url)
    }

    @Test
    fun aThemeWithoutSubthemeIsLeftOutAndNoFileOfThemesMeansNoMeasure() {
        val withThemes = data(lou)
        assertEquals(listOf("institutions", "sante", "logement"), withThemes.programmeThemes.themes.map { it.id })
        val without = data(lou, measuresFile = null)
        assertTrue(without.persons.single().programme.measures.isEmpty())
        assertEquals(7, without.persons.single().programme.refusedMeasures)
    }

    @Test
    fun theComparisonFollowsTheOrderOfTheIndexAndOfTheThemes() {
        val data = data(lou, noa, sam)
        val comparison = ProgrammeComparator.compare(data, listOf(data.person("noa-maquette")!!, data.person("lou-essai")!!, data.person("sam-vide")!!))
        assertEquals(listOf("lou-essai", "noa-maquette", "sam-vide"), comparison.persons.map { it.slug })
        // Logement: nobody speaks of it, it is not shown unless asked.
        assertEquals(listOf("institutions", "sante"), comparison.blocks.map { it.theme.id })
        val institutions = comparison.blocks.first()
        assertEquals(listOf(ProgrammeCellState.MEASURES, ProgrammeCellState.MEASURES, ProgrammeCellState.NOT_INTEGRATED), institutions.states)
        assertEquals(listOf("referendum", "autres"), institutions.rows.map { it.subtheme.id })
        assertEquals(listOf(listOf("lou-1"), listOf("noa-2"), emptyList()), institutions.rows.first().cells.map { c -> c.map { it.id } })
        val sante = comparison.blocks[1]
        assertEquals(listOf(ProgrammeCellState.MEASURES, ProgrammeCellState.UNSPECIFIED, ProgrammeCellState.NOT_INTEGRATED), sante.states)
        assertEquals(listOf(1, 0, 0), sante.counts)
        assertEquals(4, comparison.shownCount)
    }

    @Test
    fun aThemeAskedIsShownEvenWhenNobodySpeaksOfIt() {
        val data = data(lou, noa)
        val comparison = ProgrammeComparator.compare(data, data.persons, theme = "logement")
        val block = comparison.blocks.single()
        assertEquals("logement", block.theme.id)
        assertEquals(listOf(ProgrammeCellState.UNSPECIFIED, ProgrammeCellState.UNSPECIFIED), block.states)
        assertTrue(block.rows.isEmpty())
    }

    @Test
    fun theSearchIgnoresCaseAndAccentsAndKeepsEveryWord() {
        val data = data(lou, noa)
        val comparison = ProgrammeComparator.compare(data, data.persons, query = "REFERENDUM citoyenne")
        assertEquals(listOf("institutions"), comparison.blocks.map { it.theme.id })
        val block = comparison.blocks.single()
        assertEquals(listOf(ProgrammeCellState.MEASURES, ProgrammeCellState.NO_MATCH), block.states)
        assertEquals(listOf("lou-1"), block.measuresOf(0).map { it.id })
        // The costing is searched too.
        assertEquals(listOf("lou-2"), ProgrammeComparator.compare(data, data.persons, query = "milliards").blocks.single().measuresOf(0).map { it.id })
        assertEquals(0, ProgrammeComparator.compare(data, data.persons, query = "introuvable").shownCount)
        assertEquals("l oeuvre a ete", ProgrammeComparator.searchKey("L’Œuvre  a été"))
    }

    @Test
    fun nothingIntegratedIsSaidAsSuch() {
        val data = data(sam)
        assertTrue(ProgrammeComparator.compare(data, data.persons).nothingIntegrated)
        assertNull(data.programmeThemes.theme("absent"))
    }
}
