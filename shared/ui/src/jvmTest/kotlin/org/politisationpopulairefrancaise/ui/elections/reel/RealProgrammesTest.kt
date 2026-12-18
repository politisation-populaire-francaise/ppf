package org.politisationpopulairefrancaise.ui.elections.reel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.decider.reel.DeciderDataPackage
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/**
 * The comparator of the programmes, from an invented package (three candidates marked [EXEMPLE], nothing copied
 * from the real files): columns on a computer and a tablet, tabs on a phone, the filter by theme, the search,
 * « Non précisé dans le programme », a programme not integrated yet, several dozens of measures in one theme.
 * PNG files are written only when `PPF_SCREENSHOTS_DIR` is set.
 */
@OptIn(ExperimentalTestApi::class)
class RealProgrammesTest {
    private val directory: File? = System.getenv("PPF_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() }?.let(::File)

    private fun source(slug: String) = """{"editeur": "[EXEMPLE] site-$slug.example", "titre": "[EXEMPLE] Programme de $slug", "url": "https://example.org/exemple/$slug", "consulte_le": "2026-12-18"}"""

    private val themes = """{"schema": "ppf-decider-reel/1", "mesures": [], "themes_programme": [
      {"id": "institutions", "titre": "Institutions et démocratie", "sous_themes": [{"id": "referendum-participation", "titre": "Référendum et participation des citoyens"}, {"id": "elections", "titre": "Élections et mode de scrutin"}, {"id": "autres", "titre": "Autres mesures"}]},
      {"id": "sante", "titre": "Santé", "sous_themes": [{"id": "hopital", "titre": "Hôpital"}, {"id": "acces-soins", "titre": "Accès aux soins et médecine de ville"}]},
      {"id": "logement", "titre": "Logement", "sous_themes": [{"id": "loyers-acces", "titre": "Loyers et accès au logement"}]}
    ]}"""

    private fun measure(slug: String, n: Int, theme: String, sub: String, text: String, costing: String? = null) =
        """{"id": "$slug-$n", "theme": "$theme", "sous_theme": "$sub", "texte": "$text", "citation": "[EXEMPLE] mots exacts du programme $n",
          ${costing?.let { "\"chiffrage\": {\"montant\": \"$it\"}," } ?: ""} "source": ${source(slug).dropLast(1)}, "page": "${n + 2}"}}"""

    private fun person(slug: String, name: String, measures: List<String>) = """{
      "schema": "ppf-decider-reel/1", "slug": "$slug", "nom": "$name", "consulte_le": "2026-12-18",
      "candidature": {"statut": "candidat-declare", "declaree_le": "2026-05-02", "sources": [${source("$slug-annonce")}]},
      "programme": {"statut": "publie", "points": [], "mesures": [${measures.joinToString()}]},
      "justice": []
    }"""

    private val lou = (1..30).map { measure("lou-essai", it, "sante", if (it % 2 == 0) "hopital" else "acces-soins", "[EXEMPLE] Mesure de santé numéro $it de Lou, reprise fidèlement du programme.") } +
        listOf(measure("lou-essai", 31, "institutions", "referendum-participation", "[EXEMPLE] Créer un référendum d’initiative citoyenne.", "[EXEMPLE] 50 millions d’euros par an"))
    private val noa = listOf(
        measure("noa-maquette", 1, "institutions", "elections", "[EXEMPLE] Élire les députés à la proportionnelle."),
        measure("noa-maquette", 2, "institutions", "referendum-participation", "[EXEMPLE] Un référendum chaque année sur une question choisie par les citoyens."),
        measure("noa-maquette", 3, "logement", "loyers-acces", "[EXEMPLE] Encadrer les loyers dans les grandes villes."),
    )

    private val packageText = DeciderDataPackage.encode(
        listOf(
            "index.json" to """{"schema": "ppf-decider-reel/1", "consulte_le": "2026-12-18", "personnes": [
              {"slug": "lou-essai", "fichier": "personnes/lou-essai.json"}, {"slug": "noa-maquette", "fichier": "personnes/noa-maquette.json"},
              {"slug": "sam-attente", "fichier": "personnes/sam-attente.json"}], "partis": []}""",
            "actes.json" to """{"format": "ppf-actes/1", "election": "presidentielle-2027", "origine": "ia",
              "themes": [{"id": "democratie", "titre": "[EXEMPLE] Démocratie"}],
              "mesures": [{"id": "mesure-essai", "theme": "democratie", "titre": "[EXEMPLE] Mesure d’essai"}], "actes": []}""",
            "mesures.json" to themes,
            "personnes/lou-essai.json" to person("lou-essai", "[EXEMPLE] Lou Essai", lou),
            "personnes/noa-maquette.json" to person("noa-maquette", "[EXEMPLE] Noa Maquette", noa),
            "personnes/sam-attente.json" to person("sam-attente", "[EXEMPLE] Sam Attente", emptyList()),
        ),
    )

    private fun sheets() = RealDeciderSheets.of(requireNotNull(DeciderDataPackage.read(packageText)))

    private fun comparing(vararg slugs: String) = RealDeciderState().apply {
        tab = RealDeciderState.COMPARE_TAB
        chosen += slugs
        programmes = true
        comparing = true
    }

    private fun ComposeUiTest.show(state: RealDeciderState, width: Int, height: Int, dark: Boolean = false) {
        val sheets = sheets()
        setContent {
            Box(Modifier.requiredSize(width.dp, height.dp)) {
                PpfTheme(darkTheme = dark) { RealDeciderScreen(sheets, state, onOpenExamples = null) }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.save(name: String) {
        val dir = directory ?: return
        dir.mkdirs()
        ImageIO.write(onAllNodes(isRoot()).onLast().captureToImage().toAwtImage(), "png", File(dir, "$name.png"))
    }

    @Test
    fun twoCandidatesAtLeastAreNeededToCompareTheProgrammes() = runComposeUiTest {
        val state = RealDeciderState().apply { tab = RealDeciderState.COMPARE_TAB }
        show(state, 420, 800)
        onNodeWithTag(ProgrammeTags.GO).assertIsNotEnabled()
        onNodeWithTag(RealTags.choose("lou-essai")).performClick()
        onNodeWithTag(ProgrammeTags.GO).assertIsNotEnabled()
        onNodeWithTag(RealTags.choose("noa-maquette")).performClick()
        onNodeWithTag(ProgrammeTags.GO).assertIsEnabled().performClick()
        waitForIdle()
        onNodeWithTag(ProgrammeTags.RESULT).assertExists()
        // The positions on the measures compared stay one touch away, and back.
        onNodeWithTag(ProgrammeTags.TO_POSITIONS).performClick()
        waitForIdle()
        onNodeWithTag(ProgrammeTags.TO_PROGRAMMES).performClick()
        waitForIdle()
        onNodeWithTag(ProgrammeTags.RESULT).assertExists()
    }

    @Test
    fun onAPhoneEachCandidateHasATabAndSilenceIsSaid() = runComposeUiTest {
        val state = comparing("lou-essai", "noa-maquette", "sam-attente")
        show(state, 400, 820)
        save("comparateur-programmes-telephone")
        onNodeWithTag(ProgrammeTags.candidate(0)).assertExists()
        // Lou says nothing on housing; Noa speaks of it.
        onNodeWithTag(ProgrammeTags.LIST).performScrollToNode(hasTestTag(ProgrammeTags.state("logement", "lou-essai")))
        onAllNodesWithText("Non précisé dans le programme").fetchSemanticsNodes().let { check(it.isNotEmpty()) }
        onNodeWithTag(ProgrammeTags.LIST).performScrollToNode(hasTestTag(ProgrammeTags.candidate(2)))
        onNodeWithTag(ProgrammeTags.candidate(2)).performClick()
        waitForIdle()
        onAllNodesWithText("Programme pas encore intégré", substring = true).fetchSemanticsNodes().let { check(it.isNotEmpty()) }
        onAllNodesWithText("mensonge", substring = true, ignoreCase = true).assertCountEquals(0)
    }

    @Test
    fun theFilterAndTheSearchNarrowTheMeasures() = runComposeUiTest {
        val state = comparing("lou-essai", "noa-maquette")
        show(state, 1280, 860)
        onNodeWithTag(ProgrammeTags.theme("logement")).performClick()
        waitForIdle()
        onAllNodesWithTag(ProgrammeTags.block("logement")).assertCountEquals(1)
        onAllNodesWithTag(ProgrammeTags.block("sante")).assertCountEquals(0)
        onNodeWithTag(ProgrammeTags.measure("noa-maquette-3")).assertExists()
        onNodeWithTag(ProgrammeTags.ALL_THEMES).performClick()
        onNodeWithTag(ProgrammeTags.SEARCH).performTextInput("REFERENDUM")
        waitForIdle()
        onNodeWithTag(ProgrammeTags.measure("lou-essai-31")).assertExists()
        onNodeWithTag(ProgrammeTags.measure("noa-maquette-2")).assertExists()
        onAllNodesWithTag(ProgrammeTags.measure("noa-maquette-1")).assertCountEquals(0)
        onAllNodesWithText("Chiffrage donné par le candidat", substring = true).fetchSemanticsNodes().let { check(it.isNotEmpty()) }
    }

    @Test
    fun screens() {
        listOf(
            Triple("comparateur-programmes-tablette", 820, 1100),
            Triple("comparateur-programmes-ordinateur", 1440, 900),
        ).forEach { (name, w, h) ->
            runComposeUiTest {
                show(comparing("lou-essai", "noa-maquette", "sam-attente"), w, h)
                onNodeWithTag(ProgrammeTags.RESULT).assertExists()
                save(name)
                // Dozens of measures in one theme stay readable: the theme of health, scrolled to.
                onNodeWithTag(ProgrammeTags.LIST).performScrollToNode(hasTestTag(ProgrammeTags.block("sante")))
                waitForIdle()
                save("$name-sante")
            }
        }
        runComposeUiTest {
            show(comparing("lou-essai", "noa-maquette", "sam-attente"), 400, 820, dark = true)
            save("comparateur-programmes-telephone-sombre")
        }
        // Many candidates on a tablet: the columns scroll sideways together.
        runComposeUiTest {
            show(comparing("lou-essai", "noa-maquette", "sam-attente"), 700, 1000)
            save("comparateur-programmes-tablette-portrait")
        }
    }
}
