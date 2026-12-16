package org.politisationpopulairefrancaise.tools.content

import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * D-264 (« tous les candidats déclarés publiquement jusqu'à la liste officielle »): before the official list, a
 * candidate of a comparator needs a published candidacy of status « déclarée » to the same election, or a request (the
 * former rule). Runs on a copy of content/, its examples laid over it, in a temporary directory, with a fresh key: needs no secret.
 */
class ComparatorEntryTest {
    private val root = Path.of("").toAbsolutePath()
    private val keys = IdentityKeys.generate()

    /** content/ copied, with the comparator of the example election stripped of its requests and of its delay. */
    private fun contentWithoutRequests(): Path {
        val base = Files.createTempDirectory("ppf-comparateur")
        val content = base.resolve("content")
        // The fictional candidates and their comparator are examples of the tests (content/tests/exemples).
        val source = contentWithExamples(root.resolve("content"))!!
        Files.walk(source).use { paths ->
            paths.forEach { path ->
                val target = content.resolve(source.relativize(path).toString())
                if (Files.isDirectory(path)) Files.createDirectories(target) else Files.copy(path, target)
            }
        }
        val sheet = content.resolve("decider/comparateur/comparateur-election-exemple.md")
        sheet.writeText(sheet.readText().lines().filterNot { it.startsWith("request:") || it.startsWith("addition-delay:") }.joinToString("\n"))
        return content
    }

    private fun sign(content: Path) {
        val voir = prepareBundles(content, keys.publicKey).single { it.file == VOIR_BUNDLE }.events
        signDecider(content, content.parent.resolve("out"), keys, voir)
    }

    @Test
    fun aPublishedDeclaredCandidacyLetsACandidateInWithoutARequest() {
        val content = contentWithoutRequests()
        sign(content)
        assertTrue(Files.exists(content.parent.resolve("out/decider.json")))
    }

    @Test
    fun withoutACandidacyNorARequestTheSheetIsRefused() {
        val content = contentWithoutRequests()
        Files.delete(content.resolve("decider/elections/candidature-exemple-camille-exemple.md"))
        val error = assertFailsWith<IllegalStateException> { sign(content) }
        assertContains(error.message.orEmpty(), "no published declared candidacy and no request for camille-exemple before the official list")
    }
}
