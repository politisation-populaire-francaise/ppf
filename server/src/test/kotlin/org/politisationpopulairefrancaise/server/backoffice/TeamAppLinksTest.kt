package org.politisationpopulairefrancaise.server.backoffice

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import org.politisationpopulairefrancaise.core.urne.Nip98
import org.politisationpopulairefrancaise.server.TestDatabase
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** « Mon application » (D-258): the link between a team account and the application of the member. */
class TeamAppLinksTest {
    private val clock = MutableClock(java.time.Instant.now())
    private val links = TeamAppLinks(TestDatabase.dataSource)
    private val keys = IdentityKeys.fromHex("22".repeat(32))
    private val origin = "https://equipe.example.org"

    @BeforeTest
    fun emptyTables() = BackOfficeTestData.reset()

    private fun ApplicationTestBuilder.start() = application {
        install(ContentNegotiation) { json() }
        routing { teamAppLinkApi(links, origin, publicUrl = null, clock = clock) }
    }

    private suspend fun ApplicationTestBuilder.ask(keys: IdentityKeys? = this@TeamAppLinksTest.keys) = client.get(TEAM_LINK_PATH) {
        if (keys != null) {
            header(HttpHeaders.Authorization, Nip98.authorization(LocalEventSigner(keys), "http://localhost$TEAM_LINK_PATH", "GET", null, clock.instant().epochSecond))
        }
    }

    @Test
    fun onlyTheLinkedApplicationOfAnActiveMemberLearnsTheAddress() = testApplication {
        start()
        val bo = BackOfficeTestData.backOffice(clock)
        val member = BackOfficeTestData.member(bo, "Camille", listOf(TeamRole.MODERATOR))
        assertEquals(HttpStatusCode.Unauthorized, ask(keys = null).status)
        assertEquals(HttpStatusCode.NotFound, ask().status)

        assertEquals(TeamAppLinks.SetOutcome.Done, links.set(member.account.id, keys.publicKey.hex, clock.instant()))
        val answer = ask()
        assertEquals(HttpStatusCode.OK, answer.status)
        assertTrue(origin in answer.bodyAsText())
        // Another account of the application learns nothing.
        assertEquals(HttpStatusCode.NotFound, ask(IdentityKeys.fromHex("33".repeat(32))).status)

        // An emergency cut closes the answer at once; removing the link too.
        bo.emergencyCut(BackOfficeTestData.auth(bo, member), member.account.id, null)
        assertEquals(HttpStatusCode.NotFound, ask().status)
    }

    @Test
    fun aKeyBelongsToOneAccountAndALinkCanBeReplacedOrRemoved() {
        val bo = BackOfficeTestData.backOffice(clock)
        val first = BackOfficeTestData.member(bo, "Camille", listOf(TeamRole.MODERATOR))
        val second = BackOfficeTestData.member(bo, "Sacha", listOf(TeamRole.EDITOR))
        val key = keys.publicKey.hex
        val other = "ab".repeat(32)
        assertEquals(TeamAppLinks.SetOutcome.Done, links.set(first.account.id, key, clock.instant()))
        assertEquals(TeamAppLinks.SetOutcome.Taken, links.set(second.account.id, key, clock.instant()))
        assertEquals(TeamAppLinks.SetOutcome.Done, links.set(first.account.id, other, clock.instant()))
        assertEquals(other, links.of(first.account.id)?.appPubkey)
        assertFalse(links.isLinkedToActiveMember(key))
        assertTrue(links.remove(first.account.id))
        assertNull(links.of(first.account.id))
        assertFalse(links.isLinkedToActiveMember(other))
    }

    @Test
    fun theFormAcceptsAnNpubOrHexadecimalAndNothingElse() {
        val hex = keys.publicKey.hex
        assertEquals(hex, TeamAppLinkSection.parseKey(" ${keys.publicKey.npub} "))
        assertEquals(hex, TeamAppLinkSection.parseKey(hex.uppercase()))
        listOf(null, "", "npub1nimportequoi", "nsec1abc", hex.dropLast(1), "x".repeat(64)).forEach { assertNull(TeamAppLinkSection.parseKey(it), it) }
    }

    @Test
    fun everyMemberMayOpenTheirOwnPageEvenWithASingleKey() {
        val actor = TeamActor.of(java.util.UUID.randomUUID(), "Camille", setOf(TeamRole.MODERATOR), credentialCount = 1)
        assertTrue(actor.has(Permissions.ACCOUNT_SELF))
        assertFalse(actor.has(Permissions.REPORTS_DECIDE))
    }
}
