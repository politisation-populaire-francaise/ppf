package org.politisationpopulairefrancaise.core.decider.reel

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The package of the sheets of Décider on the device (D-277): download, reading offline, the fictional fallback. */
class DeciderDataSyncTest {

    @Test
    fun thePackageReadsWithTheRulesOfTheSite() {
        val data = assertNotNull(DeciderDataPackage.decode(DeciderDataFixtures.PACKAGE))
        assertEquals(listOf("lou-essai", "noa-maquette"), data.persons.map { it.slug })
        assertEquals("parti-essai", data.parties.single().slug)
        assertEquals(2, data.acts.acts.size)
        assertTrue(data.refused.isEmpty(), data.refused.toString())
    }

    @Test
    fun whatIsNotAPackageOfRealDataIsNeverShown() {
        assertNull(DeciderDataPackage.decode("{}"))
        assertNull(DeciderDataPackage.decode("not json"))
        assertNull(DeciderDataPackage.decode("""{"format":"ppf-decider-paquet/1","fichiers":{}}"""))
        // The fictional set of the site is not real data: the application keeps its own examples.
        val example = DeciderDataFixtures.files().map { (name, text) -> name to if (name == "actes.json") text.replace("\"origine\": \"ia\"", "\"origine\": \"exemple\"") else text }
        assertNull(DeciderDataPackage.decode(DeciderDataPackage.encode(example)))
    }

    @Test
    fun aNameOutsideTheDirectoryNeverEntersAPackage() {
        assertTrue(DeciderDataPackage.isSafeName("personnes/lou-essai.json"))
        listOf("../secret.json", "/etc/passwd.json", "personnes/../../x.json", "C:\\x.json", "README.md", "a//b.json").forEach {
            assertTrue(!DeciderDataPackage.isSafeName(it), it)
        }
        val files = assertNotNull(DeciderDataPackage.files(DeciderDataPackage.encode(listOf("../x.json" to "{}", "index.json" to "{}"))))
        assertEquals(setOf("index.json"), files.keys)
    }

    @Test
    fun theSheetsOfTheServerAreKeptAndReadOfflineAfterwards() = runTest {
        val storage = InMemoryDeciderDataStorage()
        val sync = DeciderDataSync(storage) { 1_800_000_000L }
        val server = FakeDeciderServer(DeciderDataFixtures.PACKAGE)
        assertNull(sync.onDevice(), "nothing before the first download")
        assertEquals(2, assertNotNull(sync.refresh(server)).data.persons.size)
        // Without network, the copy of the device is shown as it is.
        server.online = false
        assertEquals(2, assertNotNull(sync.refresh(server)).data.persons.size)
        assertEquals(2, assertNotNull(sync.refresh(null)).data.persons.size)
        // Back online: the sha256 held is sent, the package is not downloaded again.
        server.online = true
        assertEquals(2, assertNotNull(sync.refresh(server)).data.persons.size)
        assertEquals(assertNotNull(storage.stored()).sha256, server.etags.last())
    }

    @Test
    fun withoutRealDataOnTheServerTheExamplesComeBack() = runTest {
        val storage = InMemoryDeciderDataStorage()
        val sync = DeciderDataSync(storage) { 0L }
        val server = FakeDeciderServer(null)
        assertNull(sync.refresh(server))
        server.packageText = DeciderDataFixtures.PACKAGE
        assertNotNull(sync.refresh(server))
        // The server withdraws its data: the copy goes too.
        server.packageText = null
        assertNull(sync.refresh(server))
        assertNull(storage.stored())
    }

    @Test
    fun aBrokenAnswerNeverReplacesTheCopy() = runTest {
        val storage = InMemoryDeciderDataStorage()
        val sync = DeciderDataSync(storage) { 0L }
        val server = FakeDeciderServer(DeciderDataFixtures.PACKAGE)
        sync.refresh(server)
        server.packageText = "{ broken"
        assertEquals(2, assertNotNull(sync.refresh(server)).data.persons.size)
    }
}
