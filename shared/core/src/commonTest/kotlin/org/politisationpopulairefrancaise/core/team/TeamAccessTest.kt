package org.politisationpopulairefrancaise.core.team

import kotlinx.coroutines.test.runTest
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TeamAccessTest {
    private val signer = LocalEventSigner(IdentityKeys.fromHex("11".repeat(32)))
    private val backOffice = "https://equipe.example.org"

    @Test
    fun theAccessIsOffAndNothingIsAskedUntilTheMemberTurnsItOn() = runTest {
        var asked = 0
        val access = TeamAccess({ asked++; TeamLinkAnswer.Linked(backOffice) })
        assertNull(access.url.value)
        access.refresh(signer)
        assertEquals(0, asked)
        assertNull(access.url.value)
    }

    @Test
    fun activatingKeepsTheAddressOnlyWhenTheServerConfirms() = runTest {
        val store = TeamAccessStore.inMemory()
        var answer: TeamLinkAnswer = TeamLinkAnswer.NotLinked
        val access = TeamAccess({ answer }, store)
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
        val access = TeamAccess({ answer }, store)
        access.refresh(signer)
        assertEquals(backOffice, access.url.value)
        answer = TeamLinkAnswer.NotLinked
        access.refresh(signer)
        assertNull(access.url.value)
        assertNull(store.read())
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
        listOf("http://equipe.example.org", "javascript:alert(1)", "https://a.example/path", "https://user@a.example", "intent://x", "https://a.example?x=1", "").forEach {
            assertNull(TeamAccess.acceptableUrl(it), it)
        }
        assertNull(TeamAccess(null, TeamAccessStore.inMemory("file:///etc")).url.value)
    }
}
