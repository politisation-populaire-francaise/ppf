package org.politisationpopulairefrancaise.core.social

import kotlinx.coroutines.test.runTest
import org.politisationpopulairefrancaise.core.identity.AccountType
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.EventKinds
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import org.politisationpopulairefrancaise.core.signing.sign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SocialProfileTest {
    private val alice = LocalEventSigner(IdentityKeys.generate())

    @Test
    fun theNewestProfileOfEachAccountCountsAndAnEmptyOneTakesItBack() = runTest {
        val first = alice.sign(kind = EventKinds.METADATA, content = SocialProfile.content("[EXEMPLE] Camille", "Syndiquée"), createdAt = 100)
        val second = alice.sign(kind = EventKinds.METADATA, content = SocialProfile.content(" Cam ", ""), createdAt = 200)
        assertEquals(SocialProfile("Cam", ""), SocialProfile.latest(listOf(first, second))[alice.publicKey.hex])
        // Only the two fields are written, empty ones left out.
        assertEquals("""{"name":"Cam"}""", second.content)
        val removed = alice.sign(kind = EventKinds.METADATA, content = SocialProfile.content("", ""), createdAt = 300)
        assertEquals("{}", removed.content)
        assertTrue(SocialProfile.latest(listOf(first, second, removed)).getValue(alice.publicKey.hex).isEmpty)
    }

    @Test
    fun aProfileIsBoundedAndKeepsTheTypeOfACollectiveAccount() = runTest {
        val long = alice.sign(kind = EventKinds.METADATA, content = """{"display_name":"${"a".repeat(80)}","about":"x\u0007y"}""", tags = listOf(AccountType.COLLECTIVE.tag(), listOf("other", "1")))
        val profile = SocialProfile.parse(long)!!
        assertEquals(SocialProfile.MAX_NAME_LENGTH, profile.name.length)
        assertEquals("xy", profile.about)
        assertEquals(listOf(AccountType.COLLECTIVE.tag()), SocialProfile.tags(long))
        assertFalse(SocialProfile.fits("a".repeat(51), ""))
        assertNull(SocialProfile.parse(alice.sign(kind = EventKinds.METADATA, content = "pas du JSON")))
        assertNull(SocialProfile.parse(alice.sign(kind = EventKinds.TEXT_NOTE, content = "{}")))
    }
}
