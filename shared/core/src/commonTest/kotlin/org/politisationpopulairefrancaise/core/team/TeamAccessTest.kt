package org.politisationpopulairefrancaise.core.team

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.EventSigner
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TeamAccessTest {
    private val signer = LocalEventSigner(IdentityKeys.fromHex("11".repeat(32)))
    private val backOffice = "https://equipe.example.org"

    private fun remote(link: (String) -> TeamLinkAnswer = { TeamLinkAnswer.NotLinked }, check: suspend () -> TeamLinkAnswer) = object : TeamAccessRemote {
        override suspend fun check(signer: EventSigner): TeamLinkAnswer = check()

        override suspend fun link(signer: EventSigner, code: String): TeamLinkAnswer = link(code)
    }

    @Test
    fun theAccessIsOffAndNothingIsAskedUntilTheMemberTurnsItOn() = runTest {
        var asked = 0
        val access = TeamAccess(remote { asked++; TeamLinkAnswer.Linked(backOffice) })
        assertNull(access.url.value)
        access.refresh(signer)
        assertEquals(0, asked)
        assertNull(access.url.value)
    }

    @Test
    fun activatingKeepsTheAddressOnlyWhenTheServerConfirms() = runTest {
        val store = TeamAccessStore.inMemory()
        var answer: TeamLinkAnswer = TeamLinkAnswer.NotLinked
        val access = TeamAccess(remote { answer }, store)
        assertEquals(TeamLinkAnswer.NotLinked, access.activate(signer))
        assertNull(store.read())
        answer = TeamLinkAnswer.Linked(backOffice)
        access.activate(signer)
        assertEquals(backOffice, access.url.value)
        assertEquals(backOffice, TeamAccess(null, store).url.value)
    }

    @Test
    fun aRemovedLinkTurnsTheAccessOffAtTheNextLaunchButNoNetworkChangesNothing() = runTest {
        val store = TeamAccessStore.inMemory(backOffice)
        var answer: TeamLinkAnswer = TeamLinkAnswer.Unreachable
        val access = TeamAccess(remote { answer }, store)
        access.refresh(signer)
        assertEquals(backOffice, access.url.value)
        answer = TeamLinkAnswer.NotLinked
        access.refresh(signer)
        assertNull(access.url.value)
        assertNull(store.read())
    }

    @Test
    fun aCodeLinksTheApplicationAndAWrongOneChangesNothing() = runTest {
        val access = TeamAccess(remote(link = { if (it == "ABCD-2345") TeamLinkAnswer.Linked(backOffice) else TeamLinkAnswer.NotLinked }) { TeamLinkAnswer.NotLinked })
        assertEquals(TeamLinkAnswer.NotLinked, access.activate(signer, "XXXX-XXXX"))
        assertNull(access.url.value)
        access.activate(signer, " ABCD-2345 ")
        assertEquals(backOffice, access.url.value)
    }

    @Test
    fun aSlowAnswerNeverUndoesTurningTheAccessOff() = runTest {
        val gate = CompletableDeferred<Unit>()
        val access = TeamAccess(remote { gate.await(); TeamLinkAnswer.Linked(backOffice) }, TeamAccessStore.inMemory(backOffice))
        val refreshing = launch { access.refresh(signer) }
        testScheduler.runCurrent()
        access.deactivate()
        gate.complete(Unit)
        refreshing.join()
        assertNull(access.url.value)
    }

    @Test
    fun theQuickEraseForgetsTheAccess() = runTest {
        val store = TeamAccessStore.inMemory(backOffice)
        val access = TeamAccess(null, store)
        access.eraseFromDevice()
        assertNull(access.url.value)
        assertNull(store.read())
    }

    @Test
    fun onlyAPlainHttpsAddressIsAccepted() {
        assertEquals(backOffice, TeamAccess.acceptableUrl("$backOffice/"))
        assertEquals("http://localhost:8081", TeamAccess.acceptableUrl("http://localhost:8081"))
        assertEquals("http://127.0.0.1:8081", TeamAccess.acceptableUrl("http://127.0.0.1:8081"))
        listOf(
            "http://equipe.example.org", "javascript:alert(1)", "https://a.example/path", "https://user@a.example", "intent://x", "https://a.example?x=1", "",
            "http://localhost.evil.example", "http://localhostevil.example", "http://localhost:8081.evil.example", "https://", "https://a.example:port", "https://A.example", "https://a\\b.example",
        ).forEach {
            assertNull(TeamAccess.acceptableUrl(it), it)
        }
        assertNull(TeamAccess(null, TeamAccessStore.inMemory("file:///etc")).url.value)
    }
}
