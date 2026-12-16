package org.politisationpopulairefrancaise.ui.elections.reel

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.db.PpfDatabase
import org.politisationpopulairefrancaise.core.decider.reel.DeciderDataPackage
import org.politisationpopulairefrancaise.core.elus.ElusDigest
import org.politisationpopulairefrancaise.core.identity.InMemoryIdentityStore
import org.politisationpopulairefrancaise.core.local.JvmDatabase
import org.politisationpopulairefrancaise.core.publication.ElusDownload
import org.politisationpopulairefrancaise.core.publication.FetchResult
import org.politisationpopulairefrancaise.core.publication.PublicationResult
import org.politisationpopulairefrancaise.core.publication.RemoteEvents
import org.politisationpopulairefrancaise.core.publication.RemoteFilter
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.elections.ElectionsScreen
import org.politisationpopulairefrancaise.ui.elections.ElectionsState
import org.politisationpopulairefrancaise.ui.elections.actes.ActsTags
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes

/**
 * The real sheets of Décider in the application (D-277), from a fake server holding an invented package (every
 * person and party marked [EXEMPLE], nothing copied from the real files): shown when the server has them, the
 * [EXEMPLE] comparator kept without them, still shown offline once downloaded.
 */
@OptIn(ExperimentalTestApi::class)
class RealDeciderScreenTest {

    private class Server(var packageText: String?) : RemoteEvents {
        var online = true

        override suspend fun publish(event: SignedEvent): PublicationResult = PublicationResult.Accepted(event.id)

        override suspend fun fetch(filter: RemoteFilter): FetchResult = FetchResult.Events(emptyList())

        override suspend fun fetchDeciderData(etag: String?): ElusDownload {
            if (!online) return ElusDownload.Unavailable()
            val bytes = packageText?.encodeToByteArray() ?: return ElusDownload.UnknownPackage
            return if (etag == ElusDigest.sha256Hex(bytes)) ElusDownload.NotModified else ElusDownload.Body(bytes)
        }
    }

    private fun source(slug: String) = """{"titre": "[EXEMPLE] Source", "url": "https://example.org/exemple/$slug", "consulte_le": "2026-12-16"}"""

    private fun person(slug: String, name: String, party: String?) = """{
      "schema": "ppf-decider-reel/1", "slug": "$slug", "nom": "$name", "consulte_le": "2026-12-16",
      "candidature": {"statut": "candidat-declare", "declaree_le": "2026-05-02", "sources": [${source(slug)}]},
      ${if (party != null) "\"parti\": {\"slug\": \"$party\", \"nom\": \"[EXEMPLE] Parti d’essai\"}," else ""}
      "programme": {"statut": "publie", "points": [{"resume": "[EXEMPLE] Un point de programme", "source": ${source("$slug-programme")}}]},
      "justice": []
    }"""

    private val packageText: String = DeciderDataPackage.encode(
        listOf(
            "index.json" to """{"schema": "ppf-decider-reel/1", "consulte_le": "2026-12-16",
              "personnes": [{"slug": "lou-essai", "fichier": "personnes/lou-essai.json"}, {"slug": "noa-maquette", "fichier": "personnes/noa-maquette.json"}],
              "partis": [{"slug": "parti-essai", "fichier": "partis/parti-essai.json"}]}""",
            "actes.json" to """{"format": "ppf-actes/1", "election": "presidentielle-2027", "origine": "ia",
              "themes": [{"id": "democratie", "titre": "[EXEMPLE] Démocratie"}],
              "mesures": [{"id": "mesure-essai", "theme": "democratie", "titre": "[EXEMPLE] Mesure d’essai"}],
              "actes": [
                {"id": "lou-1", "candidat": "lou-essai", "mesure": "mesure-essai", "type": "programme", "date": "2026-03", "position": "pour",
                 "description": "[EXEMPLE] Inscrit la mesure dans son programme.", "source": {"titre": "[EXEMPLE] Programme", "url": "https://example.org/exemple/lou"}},
                {"id": "noa-1", "candidat": "noa-maquette", "mesure": "mesure-essai", "type": "vote", "date": "2025-11-04", "position": "contre",
                 "description": "[EXEMPLE] Vote contre la mesure.", "source": {"titre": "[EXEMPLE] Scrutin", "url": "https://example.org/exemple/noa"}}
              ]}""",
            "personnes/lou-essai.json" to person("lou-essai", "[EXEMPLE] Lou Essai", "parti-essai"),
            "personnes/noa-maquette.json" to person("noa-maquette", "[EXEMPLE] Noa Maquette", null),
            "partis/parti-essai.json" to """{"schema": "ppf-decider-reel/1", "slug": "parti-essai", "nom": "[EXEMPLE] Parti d’essai",
              "personnes": [{"slug": "lou-essai", "nom": "[EXEMPLE] Lou Essai", "statut": "candidat-declare"}], "sources": [${source("parti")}]}""",
        ),
    )

    private fun realTest(block: suspend ComposeUiTest.() -> Unit) = runComposeUiTest(EmptyCoroutineContext, EmptyCoroutineContext, 3.minutes, block)

    private fun dependencies(database: PpfDatabase, server: RemoteEvents?) =
        AppDependencies(identityStore = InMemoryIdentityStore(), remote = server, database = database)

    private fun ComposeUiTest.show(dependencies: AppDependencies, state: ElectionsState = ElectionsState()) {
        setContent {
            Box(Modifier.requiredSize(420.dp, 800.dp)) {
                ElectionsScreen(dependencies, state, WindowClass.of(420f, 800f))
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.waitFor(tag: String) {
        waitUntil(timeoutMillis = 15_000) { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun theRealSheetsOfTheServerAreShownAndCompared() = realTest {
        show(dependencies(JvmDatabase.inMemory(), Server(packageText)))
        waitFor(RealTags.SCREEN)
        onNodeWithTag(RealTags.MENTION).assertExists()
        onAllNodesWithText("Rédigé par l’IA", substring = true).fetchSemanticsNodes().let { check(it.isNotEmpty()) }
        // The sheet of a person: candidacy, party, acts by measure, then all the acts of one measure.
        onNodeWithTag(RealTags.person("lou-essai")).performClick()
        waitFor(RealTags.PERSON)
        onNodeWithTag(RealTags.party("parti-essai")).assertExists()
        // The sections are folded: their line says what they hold, one touch unfolds them.
        onNodeWithTag(RealSheetTags.sectionToggle("mesures")).performScrollTo().performClick()
        onNodeWithTag(RealTags.measure("mesure-essai")).performScrollTo().performClick()
        waitFor(ActsTags.PAGE)
        onNodeWithTag(ActsTags.act("lou-1")).assertExists()
        // The comparison, measure by measure, of the candidates ticked.
        show(dependencies(JvmDatabase.inMemory(), Server(packageText)))
        waitFor(RealTags.SCREEN)
        onNodeWithTag(RealTags.tab(2)).performClick()
        waitFor(RealTags.choose("noa-maquette"))
        onNodeWithTag(RealTags.choose("lou-essai")).performClick()
        onNodeWithTag(RealTags.choose("noa-maquette")).performClick()
        onNodeWithTag(RealTags.COMPARE_GO).performClick()
        waitFor(ActsTags.card("noa-maquette"))
        onNodeWithTag(ActsTags.verdict("lou-essai")).assertExists()
        // No score, no ranking, and never the word.
        onAllNodesWithText("mensonge", substring = true, ignoreCase = true).assertCountEquals(0)
    }

    private fun ComposeUiTest.sheet(width: Int, content: @androidx.compose.runtime.Composable () -> Unit) {
        setContent {
            Box(Modifier.requiredSize(width.dp, 760.dp)) {
                androidx.compose.foundation.layout.Column(Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) { content() }
            }
        }
        waitForIdle()
    }

    @Test
    fun theSheetOfAPersonShowsItsOptionalPartsOnlyWhenGiven() = realTest {
        val sheets = RealSheetsFixture.sheets()
        val lou = sheets.data.person("lou-essai")!!
        sheet(420) { RealPersonSheet(sheets.data, sheets.acts, lou, RealSheetActions()) }
        // The essential at the top: the function, the party, the candidacy.
        onAllNodesWithText("[EXEMPLE] Députée de la circonscription d’essai").assertCountEquals(1)
        onNodeWithTag(RealTags.party("parti-essai")).assertExists()
        listOf("programme", "mesures", "parcours", "justice", "argent", "sources").forEach { onNodeWithTag(RealSheetTags.section(it)).assertExists() }
        // Folded: the facts are not shown, the line of the section says what it holds.
        onAllNodesWithText("[EXEMPLE] Conseillère municipale", substring = true).assertCountEquals(0)
        onAllNodesWithText("2 étapes, dont 1 en cours").assertCountEquals(1)
        onNodeWithTag(RealSheetTags.sectionToggle("parcours")).performScrollTo().performClick()
        onAllNodesWithText("[EXEMPLE] Conseillère municipale", substring = true).assertCountEquals(1)
        // A line without a source is never shown; the sources come together, numbered, at the end of the section.
        onAllNodesWithText("[EXEMPLE] Sans source", substring = true).assertCountEquals(0)
        onAllNodesWithText("Sources (2)").assertCountEquals(1)
        onNodeWithTag(RealSheetTags.sectionToggle("justice")).performScrollTo().performClick()
        onAllNodesWithText("Présomption d’innocence", substring = true).assertCountEquals(1)
        onNodeWithTag(RealSheetTags.sectionToggle("argent")).performScrollTo().performClick()
        onAllNodesWithText("Dépenses : 41\u202F250\u00A0€").assertCountEquals(1)
        onAllNodesWithText("mensonge", substring = true, ignoreCase = true).assertCountEquals(0)
        // A person without the optional parts: no empty box, but justice says that nothing was found.
        val noa = sheets.data.person("noa-maquette")!!
        sheet(420) { RealPersonSheet(sheets.data, sheets.acts, noa, RealSheetActions()) }
        onAllNodesWithTag(RealSheetTags.section("parcours")).assertCountEquals(0)
        onAllNodesWithTag(RealSheetTags.section("argent")).assertCountEquals(0)
        onAllNodesWithText("Aucune procédure relevée").assertCountEquals(1)
        onAllNodesWithText("non renseigné", substring = true, ignoreCase = true).assertCountEquals(0)
    }

    @Test
    fun theSheetOfAPartyShowsItsLeadersAndUsesTwoColumnsOnWideWindowsOnly() = realTest {
        val sheets = RealSheetsFixture.sheets()
        val party = sheets.data.party("parti-essai")!!
        sheet(420) { RealPartySheet(sheets.data, party, RealSheetActions()) }
        onAllNodesWithText("Direction : [EXEMPLE] Lou Essai (présidente)").assertCountEquals(1)
        // The leaders are unfolded first; the person with a sheet is a link, the former leader is listed apart.
        onAllNodesWithText("[EXEMPLE] Ancien Dirigeant").assertCountEquals(1)
        onAllNodesWithTag(RealSheetTags.TWO_COLUMNS).assertCountEquals(0)
        onAllNodesWithText("12 députés").assertCountEquals(1)
        // A year of accounts without any amount is left out.
        onNodeWithTag(RealSheetTags.sectionToggle("finances")).performScrollTo().performClick()
        onAllNodesWithText("Exercice 2023").assertCountEquals(0)
        sheet(1280) { RealPartySheet(sheets.data, party, RealSheetActions()) }
        onAllNodesWithTag(RealSheetTags.TWO_COLUMNS).assertCountEquals(1)
        // A party without details: its name, its sources, nothing empty.
        val bare = sheets.data.party("parti-nu")!!
        sheet(420) { RealPartySheet(sheets.data, bare, RealSheetActions()) }
        listOf("direction", "elus", "finances", "instances", "membres").forEach { onAllNodesWithTag(RealSheetTags.section(it)).assertCountEquals(0) }
    }

    @Test
    fun withoutRealDataTheExamplesStay() = realTest {
        show(dependencies(JvmDatabase.inMemory(), Server(null)))
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        onAllNodesWithTag(RealTags.SCREEN).assertCountEquals(0)
    }

    @Test
    fun withoutServerTheExamplesStay() = realTest {
        show(dependencies(JvmDatabase.inMemory(), null))
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        onAllNodesWithTag(RealTags.SCREEN).assertCountEquals(0)
    }

    @Test
    fun theSheetsStayOfflineOnceReadAndTheExamplesRemainOneLinkAway() = realTest {
        val database = JvmDatabase.inMemory()
        val server = Server(packageText)
        show(dependencies(database, server))
        waitFor(RealTags.SCREEN)
        // Later, without network: the copy of the device is shown.
        server.online = false
        val state = ElectionsState()
        show(dependencies(database, server), state)
        waitFor(RealTags.SCREEN)
        onNodeWithTag(RealTags.person("noa-maquette")).assertExists()
        // The demonstration [EXEMPLE] is one link away, and one link brings the real sheets back.
        onNodeWithTag(RealTags.EXAMPLES).performClick()
        waitFor(RealTags.BACK_TO_REAL)
        onNodeWithTag(RealTags.BACK_TO_REAL).performClick()
        waitFor(RealTags.SCREEN)
    }
}
