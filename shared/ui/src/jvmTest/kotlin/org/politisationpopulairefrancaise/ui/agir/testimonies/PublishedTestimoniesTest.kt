package org.politisationpopulairefrancaise.ui.agir.testimonies

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.agir.calls.CallResponseStore
import org.politisationpopulairefrancaise.core.agir.calls.CallType
import org.politisationpopulairefrancaise.core.agir.testimonies.PublicTestimony
import org.politisationpopulairefrancaise.core.agir.testimonies.PublishedTestimony
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.identity.InMemoryIdentityStore
import org.politisationpopulairefrancaise.core.local.JvmDatabase
import org.politisationpopulairefrancaise.core.local.LocalEventStore
import org.politisationpopulairefrancaise.core.publication.InMemoryPublicationPort
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.ui.account.AccountSession
import org.politisationpopulairefrancaise.ui.agir.AgirDeepLink
import org.politisationpopulairefrancaise.ui.agir.AgirFixtures
import org.politisationpopulairefrancaise.ui.agir.AgirHarness
import org.politisationpopulairefrancaise.ui.agir.AgirRoute
import org.politisationpopulairefrancaise.ui.agir.AgirRubrics
import org.politisationpopulairefrancaise.ui.agir.AgirTags
import org.politisationpopulairefrancaise.ui.agir.awaitTag
import org.politisationpopulairefrancaise.ui.agir.calls.CallTags
import org.politisationpopulairefrancaise.ui.agir.calls.CallsLibrary
import org.politisationpopulairefrancaise.ui.agir.calls.CallsScreen
import org.politisationpopulairefrancaise.ui.agir.calls.Examples
import org.politisationpopulairefrancaise.ui.agir.calls.NOW
import org.politisationpopulairefrancaise.ui.agir.count
import org.politisationpopulairefrancaise.ui.agir.showAllTools
import org.politisationpopulairefrancaise.ui.shell.FullMenu
import org.politisationpopulairefrancaise.ui.shell.MenuTarget
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** The address of the bundled [EXEMPLE] call for witnesses, signed by the example editor. */
private val WITNESS_CALL = "30023:${EditorialTrust.EXAMPLE_EDITOR}:${Examples.WITNESSES}"
private const val CALL_TITLE = "[EXEMPLE] Appel à témoins"

/** A published testimony signed by [signer]; every word of it is fictitious. */
private fun testimony(
    signer: LocalEventSigner,
    title: String,
    callAddress: String? = WITNESS_CALL,
    createdAt: Long = NOW - 3_600,
): SignedEvent = runBlocking {
    signer.sign(
        PublishedTestimony.unsigned(
            editor = signer.publicKey,
            title = title,
            text = "[EXEMPLE] Récit fictif d’un contrôle devant la mairie, relu et anonymisé par l’équipe.",
            factDate = "2026-11-05",
            factTime = "14:30",
            place = "[EXEMPLE] Place de la mairie",
            callAddress = callAddress,
            now = createdAt,
        ),
    )
}

private fun slugOf(event: SignedEvent): String = requireNotNull(PublicTestimony.from(event)).slug

private fun serverWith(vararg events: SignedEvent): InMemoryPublicationPort =
    InMemoryPublicationPort().also { server -> runBlocking { events.forEach { server.publish(it) } } }

@OptIn(ExperimentalTestApi::class)
class PublishedTestimoniesTest {
    private val editor = LocalEventSigner(IdentityKeys.generate())
    private val stranger = LocalEventSigner(IdentityKeys.generate())
    private val trust = EditorialTrust(setOf(editor.publicKey.hex))

    private fun ComposeUiTest.showList(
        server: InMemoryPublicationPort,
        width: Int,
        height: Int,
        openedCalls: MutableList<String> = mutableListOf(),
    ) {
        setContent {
            val scope = rememberCoroutineScope()
            val library = remember { PublishedTestimoniesLibrary(LocalEventStore(JvmDatabase.inMemory()), trust, server, scope) }
            PpfTheme {
                Box(Modifier.requiredSize(width.dp, height.dp)) {
                    PublishedTestimoniesScreen(
                        library = library,
                        windowClass = WindowClass.of(width.toFloat(), height.toFloat()),
                        onBack = {},
                        onTestify = {},
                        callTitle = { if (it == WITNESS_CALL) CALL_TITLE else null },
                        onOpenCall = { openedCalls += it },
                    )
                }
            }
        }
    }

    @Test
    fun theListKeepsOnlyTestimoniesSignedByAnEditorialKey() = runComposeUiTest {
        val trusted = testimony(editor, "[EXEMPLE] Contrôle devant la mairie")
        val forged = testimony(stranger, "[EXEMPLE] Témoignage signé par une clé inconnue")
        showList(serverWith(trusted, forged), 360, 760)
        awaitTag(PublishedTestimoniesTags.ITEM + slugOf(trusted))
        assertEquals(0, count(PublishedTestimoniesTags.ITEM + slugOf(forged)))
        onNodeWithTag(PublishedTestimoniesTags.COUNT).assertTextContains("1 témoignage publié")
    }

    @Test
    fun theDetailOpensOnAPhoneAndLeadsToTheCall() = runComposeUiTest {
        val trusted = testimony(editor, "[EXEMPLE] Contrôle devant la mairie")
        val opened = mutableListOf<String>()
        showList(serverWith(trusted), 360, 760, opened)
        awaitTag(PublishedTestimoniesTags.ITEM + slugOf(trusted))
        onNodeWithTag(PublishedTestimoniesTags.ITEM + slugOf(trusted)).performClick()
        awaitTag(PublishedTestimoniesTags.DETAIL)
        onNodeWithTag(PublishedTestimoniesTags.DETAIL_TEXT).assertTextContains("Récit fictif", substring = true)
        onNodeWithTag(PublishedTestimoniesTags.REVIEWED).performScrollTo()
        onNodeWithText("Relu et anonymisé par l’équipe de modération", substring = true).assertExists()
        onNodeWithTag(PublishedTestimoniesTags.SEE_CALL).performScrollTo().performClick()
        waitForIdle()
        assertEquals(listOf(WITNESS_CALL), opened)
        // On a phone the page takes the screen; its way back returns to the list.
        assertEquals(0, count(PublishedTestimoniesTags.COUNT))
        onNodeWithTag(PublishedTestimoniesTags.DETAIL_BACK).performClick()
        awaitTag(PublishedTestimoniesTags.COUNT)
    }

    @Test
    fun onAComputerTheDetailOpensBesideTheList() = runComposeUiTest {
        val trusted = testimony(editor, "[EXEMPLE] Contrôle devant la mairie")
        showList(serverWith(trusted), 1180, 780)
        awaitTag(PublishedTestimoniesTags.ITEM + slugOf(trusted))
        onNodeWithTag(PublishedTestimoniesTags.ITEM + slugOf(trusted)).performClick()
        awaitTag(PublishedTestimoniesTags.DETAIL)
        assertEquals(1, count(PublishedTestimoniesTags.COUNT))
    }

    @Test
    fun withoutAServerTheListIsEmpty() = runComposeUiTest {
        setContent {
            val scope = rememberCoroutineScope()
            val library = remember { PublishedTestimoniesLibrary(LocalEventStore(JvmDatabase.inMemory()), trust, null, scope) }
            PpfTheme {
                Box(Modifier.requiredSize(360.dp, 760.dp)) {
                    PublishedTestimoniesScreen(library, WindowClass.of(360f, 760f), onBack = {}, onTestify = {})
                }
            }
        }
        awaitTag(PublishedTestimoniesTags.EMPTY)
    }

    /** The bundled calls, with the published testimonies plugged in as Agir does. */
    private fun ComposeUiTest.showCallWithTestimonies(server: InMemoryPublicationPort, opened: MutableList<PublicTestimony>): () -> CallsLibrary {
        var calls: CallsLibrary? = null
        setContent {
            val scope = rememberCoroutineScope()
            val library = remember {
                val database = JvmDatabase.inMemory()
                CallsLibrary(LocalEventStore(database) { NOW }, EditorialTrust.bundledExamples(), null, scope, CallResponseStore(database), clock = { NOW })
                    .also { calls = it; it.start() }
            }
            val published = remember { PublishedTestimoniesLibrary(LocalEventStore(JvmDatabase.inMemory()), trust, server, scope) }
            val session = remember { AccountSession(InMemoryIdentityStore(), scope).also { it.start() } }
            val access = remember { PublishedTestimoniesAccess(published) { opened += it } }
            PpfTheme {
                Box(Modifier.requiredSize(1000.dp, 740.dp)) {
                    CompositionLocalProvider(LocalPublishedTestimonies provides access) {
                        ProvideTestify({ _, _ -> }) {
                            CallsScreen(library = library, session = session, windowClass = WindowClass.of(1000f, 740f), onBack = null)
                        }
                    }
                }
            }
        }
        waitUntil(timeoutMillis = 30_000) { calls?.calls?.any { it.slug == Examples.WITNESSES } == true }
        val library = requireNotNull(calls)
        val call = library.calls.first { it.slug == Examples.WITNESSES }
        assertEquals(WITNESS_CALL, call.address.toString())
        library.open(call)
        waitForIdle()
        return { library }
    }

    @Test
    fun theCallForWitnessesListsTheTestimoniesAnsweringIt() = runComposeUiTest {
        val answering = testimony(editor, "[EXEMPLE] Contrôle devant la mairie")
        val elsewhere = testimony(editor, "[EXEMPLE] Témoignage sur un autre appel", callAddress = "30023:${EditorialTrust.EXAMPLE_EDITOR}:autre-appel")
        val forged = testimony(stranger, "[EXEMPLE] Témoignage d’une clé inconnue")
        val opened = mutableListOf<PublicTestimony>()
        showCallWithTestimonies(serverWith(answering, elsewhere, forged), opened)
        awaitTag(PublishedTestimoniesTags.FOR_CALL_ITEM + slugOf(answering))
        assertEquals(0, count(PublishedTestimoniesTags.FOR_CALL_ITEM + slugOf(elsewhere)))
        assertEquals(0, count(PublishedTestimoniesTags.FOR_CALL_ITEM + slugOf(forged)))
        onNodeWithTag(PublishedTestimoniesTags.FOR_CALL).performScrollTo()
        onNodeWithText("Témoignages publiés en réponse (1)", substring = true).assertExists()
        onNodeWithTag(PublishedTestimoniesTags.NEVER_PUBLIC).performScrollTo()
            .assertTextContains("La liste des personnes qui ont témoigné n’est jamais publique.")
        // « Je témoigne » stays.
        onNodeWithTag(CallTags.ANSWER).performScrollTo().assertTextContains("Je témoigne", substring = true)
        onNodeWithTag(PublishedTestimoniesTags.FOR_CALL_ITEM + slugOf(answering)).performScrollTo().performClick()
        waitForIdle()
        assertEquals(listOf(slugOf(answering)), opened.map { it.slug })
    }

    @Test
    fun aCallForWitnessesWithoutTestimonySaysSo() = runComposeUiTest {
        showCallWithTestimonies(serverWith(), mutableListOf())
        awaitTag(PublishedTestimoniesTags.FOR_CALL_EMPTY)
        onNodeWithTag(PublishedTestimoniesTags.FOR_CALL_EMPTY).performScrollTo().assertTextContains("Aucun témoignage publié pour l’instant.")
        onNodeWithTag(PublishedTestimoniesTags.NEVER_PUBLIC).performScrollTo()
    }

    @Test
    fun insideAgirTheRubricOpensTheListAndTemoigner() = runComposeUiTest {
        val trusted = testimony(AgirFixtures.editor, "[EXEMPLE] Contrôle devant la mairie")
        val agir = AgirHarness(AgirFixtures.dependencies(remote = serverWith(trusted)))
        setContent { agir.Content(width = 1000, height = 740) }
        awaitTag(AgirTags.HOME)
        showAllTools()
        onNodeWithTag(AgirTags.RUBRIC + AgirRubrics.TESTIMONIES.id).performScrollTo().performClick()
        awaitTag(PublishedTestimoniesTags.ITEM + slugOf(trusted))
        onNodeWithTag(PublishedTestimoniesTags.TESTIFY).performScrollTo().performClick()
        awaitTag(TestimonyTags.SCREEN)
        // « Mes témoignages » is there, beside the form.
        awaitTag(TestimonyTags.MINE)
        onNodeWithTag(TestimonyTags.BACK).performClick()
        awaitTag(PublishedTestimoniesTags.SCREEN)
        onNodeWithTag(PublishedTestimoniesTags.BACK).performClick()
        awaitTag(AgirTags.HOME)
    }
}

/** The lines of the menu about testimonies open real pages (D-244), no longer « Bientôt ». */
class PublishedTestimoniesMenuTreeTest {
    @Test
    fun theTestimonyLinesOfTheMenuOpenRealPages() {
        val byId = FullMenu.entries.associateBy { it.id }
        for (id in listOf("appels-temoins", "mes-temoignages", "temoignages-publies", "temoigner")) {
            val entry = requireNotNull(byId[id]) { "No line $id" }
            assertNotEquals<MenuTarget>(MenuTarget.Soon, entry.target, id)
            assertTrue(!entry.approximate, id)
        }
        assertEquals(MenuTarget.AgirLink(AgirDeepLink.WITNESS_CALLS), byId.getValue("appels-temoins").target)
        assertEquals(MenuTarget.AgirLink(AgirDeepLink.MY_TESTIMONIES), byId.getValue("mes-temoignages").target)
        assertEquals(MenuTarget.Agir(AgirRoute.TESTIMONIES), byId.getValue("temoignages-publies").target)
        assertEquals(AgirRoute.CALLS, AgirDeepLink.WITNESS_CALLS.route)
        assertTrue(AgirRubrics.TESTIMONIES in AgirRubrics.available)
        // The filter the line asks for exists on the wall of calls.
        assertTrue(CallType.TEMOINS.isWitnesses)
    }
}
