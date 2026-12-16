package org.politisationpopulairefrancaise.web.decider.candidats

import org.politisationpopulairefrancaise.core.decider.reel.*
import java.nio.file.Files
import java.nio.file.Path
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The loader of the data of the candidates: the bundled example, an external directory, what it refuses. */
class CandidateDataTest {

    private val bundledFiles = listOf(
        "index.json", "actes.json", "mesures.json",
        "personnes/alex-modele.json", "personnes/camille-exemple.json", "personnes/dominique-fictif.json",
        "personnes/sacha-temoin.json", "personnes/morgan-specimen.json",
        "partis/parti-fictif-a.json", "partis/parti-fictif-b.json",
    )

    private fun resource(name: String): String =
        assertNotNull(javaClass.classLoader.getResourceAsStream("decider-exemple/$name"), name).use { it.readBytes().toString(Charsets.UTF_8) }

    /** A copy of the bundled example in a temporary directory, [changes] applied (null removes the file). */
    private fun directory(changes: Map<String, String?> = emptyMap()): Path {
        val root = Files.createTempDirectory("ppf-decider-test")
        (bundledFiles.associateWith { resource(it) } + changes).forEach { (name, text) ->
            if (text != null) {
                val file = root.resolve(name)
                Files.createDirectories(file.parent)
                Files.writeString(file, text)
            }
        }
        return root
    }

    @Test
    fun theBundledSetIsFictionalAndComplete() {
        val data = DeciderData.bundled()
        assertTrue(data.isExample)
        assertTrue(data.refused.isEmpty(), data.refused.toString())
        // The order of the index: alphabetical by family name, never a ranking.
        assertEquals(listOf("camille-exemple", "dominique-fictif", "alex-modele", "morgan-specimen", "sacha-temoin"), data.persons.map { it.slug })
        assertEquals(2, data.parties.size)
        assertEquals(7, data.acts.measures.size)
        assertEquals(0, data.acts.refusedActs)
        assertNotNull(data.dataDate)
        // Nothing of the example names a real person or a real source.
        assertTrue(data.persons.all { it.candidacy.label.orEmpty().startsWith("[EXEMPLE]") })
        // Only the declared candidates are offered to the comparator.
        assertEquals(4, data.comparable.size)
        // The programme has at least ten points for a declared candidate of the example.
        assertTrue(data.programmePoints(assertNotNull(data.person("camille-exemple"))).size >= Programme.MIN_POINTS)
    }

    @Test
    fun theVerdictIsAWordDrawnFromTheActsNeverAScore() {
        val data = DeciderData.bundled()
        val referendum = assertNotNull(data.acts.measure("referendum-citoyen"))
        assertEquals(MeasureVerdict.FOR, data.acts.record("alex-modele", referendum).verdict)
        assertEquals("Constant · 4 actes depuis 2022", data.acts.record("alex-modele", referendum).summary)
        val camille = data.acts.record("camille-exemple", referendum)
        assertEquals(MeasureVerdict.CONTRADICTED, camille.verdict)
        assertEquals("3 actes pour, 2 contre", camille.summary)
        assertEquals(MeasureVerdict.AGAINST, data.acts.record("sacha-temoin", referendum).verdict)
        val none = data.acts.record("dominique-fictif", referendum)
        assertEquals(MeasureVerdict.NONE, none.verdict)
        assertEquals("Rien trouvé à ce jour", none.summary)
        // An abstention alone takes no side.
        assertEquals(MeasureVerdict.NONE, data.acts.record("dominique-fictif", assertNotNull(data.acts.measure("vote-blanc"))).verdict)
        // The most recent act first.
        assertEquals(camille.acts.map { it.date }.sortedDescending(), camille.acts.map { it.date })
    }

    @Test
    fun theStatusOfTheConstitutionFollowsTheContacts() {
        val data = DeciderData.bundled()
        fun status(slug: String) = data.constitutionStatus(assertNotNull(data.person(slug)))
        assertTrue(status("camille-exemple") is ConstitutionStatus.Signed)
        assertTrue(status("dominique-fictif") is ConstitutionStatus.Refused)
        assertTrue(status("alex-modele") is ConstitutionStatus.NoAnswer)
        assertTrue(status("morgan-specimen") is ConstitutionStatus.NotContacted)
    }

    @Test
    fun anExternalDirectoryIsReadLikeTheBundledSet() {
        val data = DeciderData.load(directory())
        assertEquals(DeciderData.bundled().persons.map { it.slug }, data.persons.map { it.slug })
        assertTrue(data.refused.isEmpty())
        // The variable gives the directory; without it, no sheet at all, never the fictional set (D-279).
        val root = directory()
        assertEquals(5, DeciderData.fromEnvironment { if (it == DeciderData.DIRECTORY_VARIABLE) root.toString() else null }.persons.size)
        for (empty in listOf(DeciderData.fromEnvironment { null }, DeciderData.fromEnvironment { " " })) {
            assertTrue(empty.persons.isEmpty() && empty.parties.isEmpty() && !empty.isExample)
        }
    }

    @Test
    fun aDirectoryWithoutAReadableIndexOrActsIsRefusedWhole() {
        assertFailsWith<DeciderDataException> { DeciderData.load(Path.of("no-such-directory-ppf")) }
        assertFailsWith<DeciderDataException> { DeciderData.load(directory(mapOf("index.json" to null))) }
        assertFailsWith<DeciderDataException> { DeciderData.load(directory(mapOf("index.json" to "{ not json"))) }
        assertFailsWith<DeciderDataException> { DeciderData.load(directory(mapOf("index.json" to "{\"schema\":\"autre/1\"}"))) }
        assertFailsWith<DeciderDataException> { DeciderData.load(directory(mapOf("actes.json" to "[]"))) }
        assertFailsWith<DeciderDataException> { DeciderData.load(directory(mapOf("actes.json" to "{\"format\":\"ppf-actes/2\"}"))) }
    }

    @Test
    fun aMalformedSheetIsRefusedAloneAndListed() {
        val data = DeciderData.load(
            directory(
                mapOf(
                    "personnes/alex-modele.json" to "{ broken",
                    "personnes/sacha-temoin.json" to "{\"schema\":\"ppf-decider-reel/1\",\"nom\":\"Sans slug\"}",
                    "partis/parti-fictif-a.json" to null,
                ),
            ),
        )
        assertEquals(listOf("camille-exemple", "dominique-fictif", "morgan-specimen"), data.persons.map { it.slug })
        assertEquals(setOf("personnes/alex-modele.json", "personnes/sacha-temoin.json", "partis/parti-fictif-a.json"), data.refused.map { it.file }.toSet())
        assertNull(data.person("alex-modele"))
    }

    @Test
    fun aFileNamedOutsideTheDirectoryIsNeverOpened() {
        val outside = Files.createTempFile("ppf-decider-outside", ".json")
        Files.writeString(outside, resource("personnes/alex-modele.json"))
        val index = resource("index.json").replace("personnes/alex-modele.json", "../${outside.fileName}")
        val data = DeciderData.load(directory(mapOf("index.json" to index)))
        assertNull(data.person("alex-modele"))
        assertTrue(data.refused.any { it.file.startsWith("../") })
    }

    @Test
    fun aMalformedActIsDroppedAndCounted() {
        val broken = resource("actes.json").replaceFirst("\"position\": \"pour\"", "\"position\": \"enthousiaste\"")
        val catalog = assertNotNull(ActsCatalog.parse(broken))
        assertEquals(1, catalog.refusedActs)
        assertNull(ActsCatalog.parse("{\"format\":\"autre\"}"))
        assertNull(ActsCatalog.parse("pas du json"))
    }

    @Test
    fun aPartialDateIsKeptAsItIsWritten() {
        assertEquals("2027", ActDate.parse("2027")?.toFrench())
        assertEquals("avril 2022", ActDate.parse("2022-04")?.toFrench())
        assertEquals("3 mars 2025", ActDate.parse("2025-03-03")?.toFrench())
        assertNull(ActDate.parse("2025-13-01"))
        assertNull(ActDate.parse("hier"))
        assertNull(ActDate.parse(null))
    }

    /** The fictional set as if it were real data (`origine` other than `exemple`): every name stays an [EXEMPLE]. */
    private fun realLike(changes: Map<String, String?> = emptyMap()): Path =
        directory(mapOf("actes.json" to resource("actes.json").replaceFirst("\"origine\": \"exemple\"", "\"origine\": \"ia\"")) + changes)

    @Test
    fun thePackageForTheApplicationHoldsTheAcceptedFilesOnly() {
        val root = realLike(mapOf("personnes/alex-modele.json" to "{ broken", "README.md" to "not served"))
        Files.writeString(root.resolve("actes-hors-format.json"), "{\"secret\": true}")
        val data = DeciderData.load(root)
        val text = assertNotNull(DeciderData.packageOf(root, data))
        val files = assertNotNull(DeciderDataPackage.files(text))
        assertTrue("personnes/alex-modele.json" !in files, "a refused sheet is never served")
        assertTrue("actes-hors-format.json" !in files && "README.md" !in files)
        assertTrue(files.keys.containsAll(listOf("index.json", "actes.json", "mesures.json", "partis/parti-fictif-a.json")))
        // The application reads the package with the very rules of the site.
        val decoded = assertNotNull(DeciderDataPackage.decode(text))
        assertEquals(data.persons.map { it.slug }, decoded.persons.map { it.slug })
        assertEquals(data.parties.map { it.slug }, decoded.parties.map { it.slug })
        assertEquals(data.acts.acts.size, decoded.acts.acts.size)
        assertEquals(text, DeciderData.packageOf(root, DeciderData.load(root)), "the same files give the same bytes")
    }

    @Test
    fun theFictionalSetIsNeverPackaged() {
        val root = directory()
        assertNull(DeciderData.packageOf(root, DeciderData.load(root)))
    }
}
