package org.politisationpopulairefrancaise.server.backoffice

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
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
import java.util.UUID
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** « Mon application » (D-258): the link between a team account and the application of the member. */
class TeamAppLinksTest {
    private val clock = MutableClock(java.time.Instant.now())
    private val links = TeamAppLinks(TestDatabase.dataSource)
    private val codes = TeamAppLinkCodes(clock)
    private val keys = IdentityKeys.fromHex("22".repeat(32))
    private val otherKeys = IdentityKeys.fromHex("33".repeat(32))
    private val origin = "https://equipe.example.org"
    private val linked = mutableListOf<UUID>()

    @BeforeTest
    fun emptyTables() = BackOfficeTestData.reset()

    private fun ApplicationTestBuilder.start(backOfficeOn: Boolean = true) = application {
        install(ContentNegotiation) { json() }
        routing {
            if (backOfficeOn) teamAppLinkApi(links, codes, origin, publicUrl = null, clock = clock, onLinked = { linked += it }) else teamAppLinkApi(null, null, null, null, clock)
        }
    }

    private suspend fun authorization(keys: IdentityKeys, method: String, body: String?): String {
        // Each request of a test has its own second, so that none is taken for a replay of another.
        clock.advance(1.seconds)
        return Nip98.authorization(LocalEventSigner(keys), "http://localhost$TEAM_LINK_PATH", method, body?.encodeToByteArray(), clock.instant().epochSecond)
    }

    private suspend fun ApplicationTestBuilder.ask(keys: IdentityKeys? = this@TeamAppLinksTest.keys): HttpResponse = client.get(TEAM_LINK_PATH) {
        if (keys != null) header(HttpHeaders.Authorization, authorization(keys, "GET", null))
    }

    private suspend fun ApplicationTestBuilder.link(code: String, keys: IdentityKeys = this@TeamAppLinksTest.keys): HttpResponse {
        val body = """{"code":"$code"}"""
        return client.post(TEAM_LINK_PATH) {
            header(HttpHeaders.Authorization, authorization(keys, "POST", body))
            contentType(ContentType.Application.Json)
            setBody(body)
        }
    }

    @Test
    fun aCodeOfTheBackOfficeLinksTheApplicationThatSignsTheRequest() = testApplication {
        start()
        val bo = BackOfficeTestData.backOffice(clock)
        val member = BackOfficeTestData.member(bo, "Camille", listOf(TeamRole.MODERATOR))
        assertEquals(HttpStatusCode.Unauthorized, ask(keys = null).status)
        assertEquals(HttpStatusCode.NotFound, ask().status)
        assertTrue("not_linked" in ask().bodyAsText())

        val code = codes.issue(member.account.id)
        // A wrong code links nothing; the right one, typed in lowercase without its dash, does, once.
        assertEquals(HttpStatusCode.NotFound, link("ZZZZ-ZZZZ").status)
        val answer = link(code.lowercase().replace("-", " "))
        assertEquals(HttpStatusCode.OK, answer.status)
        assertTrue(origin in answer.bodyAsText())
        assertEquals(listOf(member.account.id), linked)
        assertEquals(keys.publicKey.hex, links.of(member.account.id)?.appPubkey)
        assertEquals(HttpStatusCode.NotFound, link(code, otherKeys).status)

        assertEquals(HttpStatusCode.OK, ask().status)
        // Another account of the application learns nothing.
        assertEquals(HttpStatusCode.NotFound, ask(otherKeys).status)

        // An emergency cut closes the answer at once.
        bo.emergencyCut(BackOfficeTestData.auth(bo, member), member.account.id, null)
        assertEquals(HttpStatusCode.NotFound, ask().status)
    }

    @Test
    fun aCodeExpiresIsReplacedByTheNextOneAndLinksNothingForACutAccount() = testApplication {
        start()
        val bo = BackOfficeTestData.backOffice(clock)
        val member = BackOfficeTestData.member(bo, "Camille", listOf(TeamRole.MODERATOR))
        val expired = codes.issue(member.account.id)
        clock.advance(11.minutes)
        assertEquals(HttpStatusCode.NotFound, link(expired).status)

        val first = codes.issue(member.account.id)
        val second = codes.issue(member.account.id)
        assertNotEquals(first, second)
        assertEquals(HttpStatusCode.NotFound, link(first).status)

        bo.emergencyCut(BackOfficeTestData.auth(bo, member), member.account.id, null)
        assertEquals(HttpStatusCode.NotFound, link(second).status)
        assertNull(links.of(member.account.id))
        assertTrue(linked.isEmpty())
    }

    @Test
    fun aKeyMovesWithItsHolderAndALinkCanBeRemoved() {
        val bo = BackOfficeTestData.backOffice(clock)
        val first = BackOfficeTestData.member(bo, "Camille", listOf(TeamRole.MODERATOR))
        val second = BackOfficeTestData.member(bo, "Sacha", listOf(TeamRole.EDITOR))
        val key = keys.publicKey.hex
        assertTrue(links.set(first.account.id, key, clock.instant()))
        assertTrue(links.set(second.account.id, key, clock.instant()))
        assertNull(links.of(first.account.id))
        assertEquals(key, links.of(second.account.id)?.appPubkey)
        assertTrue(links.remove(second.account.id))
        assertFalse(links.isLinkedToActiveMember(key))
    }

    @Test
    fun withoutBackOfficeTheAnswerIsNeverReadAsUnlinked() = testApplication {
        start(backOfficeOn = false)
        assertEquals(HttpStatusCode.ServiceUnavailable, ask().status)
        assertEquals(HttpStatusCode.ServiceUnavailable, link("ABCD-2345").status)
    }

    @Test
    fun aCodeIsReadWhateverItsSpacingAndRefusedWhenItCannotBeOne() {
        assertEquals("ABCD2345", TeamAppLinkCodes.normalize(" abcd-2345 "))
        listOf("", "ABCD-234", "ABCD-23450", "ABCD-2O45", "x".repeat(41)).forEach { assertNull(TeamAppLinkCodes.normalize(it), it) }
        val code = codes.issue(UUID.randomUUID())
        assertEquals(9, code.length)
        assertTrue(code.filter { it != '-' }.all(TeamAppLinkCodes.ALPHABET::contains))
    }

    @Test
    fun everyMemberMayOpenTheirOwnPageEvenWithASingleKey() {
        val actor = TeamActor.of(UUID.randomUUID(), "Camille", setOf(TeamRole.MODERATOR), credentialCount = 1)
        assertTrue(actor.has(Permissions.ACCOUNT_SELF))
        assertFalse(actor.has(Permissions.REPORTS_DECIDE))
    }
}
