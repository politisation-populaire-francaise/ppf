package org.politisationpopulairefrancaise.server

import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import org.politisationpopulairefrancaise.server.agir.AgirFixtures.testAgir
import org.politisationpopulairefrancaise.server.agir.testimonies.TestimonyFixtures
import org.politisationpopulairefrancaise.server.agir.testimonies.TestimonySetup
import org.politisationpopulairefrancaise.server.backoffice.BackOfficeSetup
import org.politisationpopulairefrancaise.server.backoffice.BackOfficeTestData
import org.politisationpopulairefrancaise.server.contact.ContactFixtures
import org.politisationpopulairefrancaise.server.contact.ContactSetup
import org.politisationpopulairefrancaise.server.events.PublicationPolicy
import java.time.Instant
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The whole application starts with the back-office on and every space that registers a queue or a section open
 * (testimonies, contact), as the preproduction does: a section or a queue that the base refuses stops the start.
 */
class BackOfficeBootTest {
    @BeforeTest
    fun emptyTables() = BackOfficeTestData.reset()

    @Test
    fun theApplicationStartsWithTheBackOfficeAndAllItsSections() = testApplication {
        val clock = TestimonyFixtures.MovableClock(Instant.now())
        application {
            module(
                TestDatabase.dataSource, PublicationPolicy(emptySet()), TEST_RELAY, testRevendications(), testAgir(),
                testimonies = TestimonySetup(TestimonyFixtures.config(), clock, TestimonyFixtures.RecordingTimestamping()),
                contact = ContactSetup(ContactFixtures.config(), clock),
                backOffice = BackOfficeSetup(BackOfficeTestData.CONFIG, clock),
            )
        }
        assertEquals(HttpStatusCode.OK, client.get("/health").status)
    }
}
