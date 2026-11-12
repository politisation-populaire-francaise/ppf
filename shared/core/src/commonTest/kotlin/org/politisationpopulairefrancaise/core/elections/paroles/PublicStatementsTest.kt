package org.politisationpopulairefrancaise.core.elections.paroles

import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirTags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The public statements and the changes of position (`docs/integration/elections-criteres.md`, family « Paroles et
 * actes »): the exact words with their day and their source, two statements side by side, and nothing that judges.
 */
class PublicStatementsTest {
    private val keys = IdentityKeys.generate()
    private val author = keys.publicKey.hex

    private fun address(slug: String) = ContentAddress(Article.KIND, author, slug)

    private fun block(slug: String, type: ArticleType, tags: List<List<String>>, updatedAt: Long = 1_794_000_000): Article {
        val unsigned = Article.build(keys.publicKey, slug, "[EXEMPLE] $slug", null, emptyList(), type, ContentOrigin.HUMAN, 1_793_000_000, updatedAt, "\n", extraTags = tags)
        return Article.from(SignedEvent(unsigned.idHex(), unsigned.pubkey, unsigned.createdAt, unsigned.kind, unsigned.tags, unsigned.content, "0".repeat(128)))!!
    }

    private fun link(slug: String, role: String) = listOf(VoirTags.LINK, address(slug).toString(), "", role)
    private fun person(slug: String) = link(slug, VoirTags.ROLE_PERSON)
    private fun theme(id: String) = listOf(DeciderTags.THEME, id)
    private fun source(page: String) = listOf(VoirTags.SOURCE, "declaration", "[EXEMPLE] Source de la déclaration", "https://example.org/exemple/$page", "2026-11-12")

    private fun statement(
        slug: String,
        personSlug: String = "alex-modele",
        quote: String = "[EXEMPLE] Je ne toucherai pas à l’âge de départ à la retraite.",
        day: String = "2024-03-12",
        themes: List<String> = listOf("retraites"),
        more: List<List<String>> = emptyList(),
        updatedAt: Long = 1_794_000_000,
    ) = block(
        slug, ArticleType.DECLARATION,
        listOf(person(personSlug), listOf(StatementTags.QUOTE, quote), listOf(StatementTags.SAID, day)) + themes.map(::theme) + listOf(source(slug)) + more,
        updatedAt,
    )

    private fun change(slug: String = "changement", personSlug: String = "alex-modele", earlier: String = "avant", later: String = "apres", themes: List<String> = listOf("retraites")) = block(
        slug, ArticleType.CHANGEMENT_POSITION,
        listOf(person(personSlug), listOf(StatementTags.SUBJECT, "[EXEMPLE] Âge de départ à la retraite"), link(earlier, StatementTags.ROLE_EARLIER), link(later, StatementTags.ROLE_LATER)) + themes.map(::theme),
    )

    private val before = statement("avant")
    private val after = statement("apres", quote = "[EXEMPLE] Il faudra repousser d’un an l’âge de départ à la retraite.", day = "2026-09-30")

    @Test
    fun aStatementIsReadWithItsExactWordsItsDayItsThemesAndItsSource() {
        val read = assertNotNull(PublicStatement.from(statement("avant", themes = listOf("retraites", "travail"), more = listOf(listOf(StatementTags.CONTEXT, "[EXEMPLE] Entretien au Journal d’exemple")))))
        assertEquals(address("alex-modele"), read.person)
        assertEquals("[EXEMPLE] Je ne toucherai pas à l’âge de départ à la retraite.", read.quote)
        assertEquals(CivilDate(2024, 3, 12), read.saidOn)
        assertEquals("[EXEMPLE] Entretien au Journal d’exemple", read.context)
        assertEquals(listOf("retraites", "travail"), read.themes)
        assertTrue(read.hasTheme("travail") && !read.hasTheme("sante"))
        assertEquals("https://example.org/exemple/avant", read.sources.single().url)
        assertTrue(read.isExample)
        assertNull(assertNotNull(PublicStatement.from(before)).context)
    }

    @Test
    fun aStatementThatCannotBeCheckedOrIsNotShortIsNotReadAtAll() {
        fun bare(tags: List<List<String>>, type: ArticleType = ArticleType.DECLARATION) = block("declaration", type, tags)
        val quote = listOf(StatementTags.QUOTE, "[EXEMPLE] Une phrase.")
        val day = listOf(StatementTags.SAID, "2026-10-05")
        assertNotNull(PublicStatement.from(bare(listOf(person("alex-modele"), quote, day, theme("sante"), source("page")))))
        // No person, two persons, no words, no day, an impossible day.
        assertNull(PublicStatement.from(bare(listOf(quote, day, theme("sante"), source("page")))))
        assertNull(PublicStatement.from(bare(listOf(person("alex-modele"), person("camille-exemple"), quote, day, theme("sante"), source("page")))))
        assertNull(PublicStatement.from(bare(listOf(person("alex-modele"), day, theme("sante"), source("page")))))
        assertNull(PublicStatement.from(bare(listOf(person("alex-modele"), quote, theme("sante"), source("page")))))
        assertNull(PublicStatement.from(bare(listOf(person("alex-modele"), quote, listOf(StatementTags.SAID, "2026-02-30"), theme("sante"), source("page")))))
        // No theme, a theme twice, a theme that is not an identifier.
        assertNull(PublicStatement.from(bare(listOf(person("alex-modele"), quote, day, source("page")))))
        assertNull(PublicStatement.from(bare(listOf(person("alex-modele"), quote, day, theme("sante"), theme("sante"), source("page")))))
        assertNull(PublicStatement.from(bare(listOf(person("alex-modele"), quote, day, theme("Santé publique"), source("page")))))
        // No source, a source without its address.
        assertNull(PublicStatement.from(bare(listOf(person("alex-modele"), quote, day, theme("sante")))))
        assertNull(PublicStatement.from(bare(listOf(person("alex-modele"), quote, day, theme("sante"), listOf(VoirTags.SOURCE, "declaration", "Sans adresse", "", "2026-11-12")))))
        // A quotation longer than the limit; exactly the limit is read.
        val long = "a".repeat(PublicStatement.MAX_QUOTE_LENGTH)
        assertNotNull(PublicStatement.from(bare(listOf(person("alex-modele"), listOf(StatementTags.QUOTE, long), day, theme("sante"), source("page")))))
        assertNull(PublicStatement.from(bare(listOf(person("alex-modele"), listOf(StatementTags.QUOTE, long + "a"), day, theme("sante"), source("page")))))
        // Another type of content.
        assertNull(PublicStatement.from(bare(listOf(person("alex-modele"), quote, day, theme("sante"), source("page")), type = ArticleType.CHANGEMENT_POSITION)))
        assertTrue(StatementTags.isThemeId("pouvoir-d-achat") && !StatementTags.isThemeId("") && !StatementTags.isThemeId("Retraites"))
    }

    @Test
    fun aChangeOfPositionIsTwoStatementsOfTheSamePersonSideBySideTheEarlierFirst() {
        val catalog = StatementCatalog.from(listOf(after, change(), before, statement("autre", personSlug = "camille-exemple", quote = "[EXEMPLE] Chaque ville moyenne doit garder une maternité.", day = "2026-10-05", themes = listOf("sante"))))
        val pair = catalog.changesOf(address("alex-modele")).single()
        assertEquals("[EXEMPLE] Âge de départ à la retraite", pair.subject)
        assertEquals(CivilDate(2024, 3, 12) to CivilDate(2026, 9, 30), pair.earlier.saidOn to pair.later.saidOn)
        assertTrue(pair.earlier.quote.contains("Je ne toucherai pas") && pair.later.quote.contains("repousser"))
        assertEquals(address("alex-modele"), pair.person)
        // The lists: the most recent first, by person and by theme; nothing is counted nor qualified.
        assertEquals(listOf("2026-10-05", "2026-09-30", "2024-03-12"), catalog.statements.map { it.saidOn.toIso() })
        assertEquals(listOf("2026-09-30", "2024-03-12"), catalog.statementsOf(address("alex-modele")).map { it.saidOn.toIso() })
        assertEquals(1, catalog.statementsOf(address("camille-exemple"), theme = "sante").size)
        assertTrue(catalog.statementsOf(address("camille-exemple"), theme = "retraites").isEmpty())
        assertEquals(1, catalog.changesOf(address("alex-modele"), theme = "retraites").size)
        assertTrue(catalog.changesOf(address("alex-modele"), theme = "sante").isEmpty())
        assertTrue(catalog.changesOf(address("camille-exemple")).isEmpty())
        assertEquals(listOf(ArticleType.DECLARATION, ArticleType.CHANGEMENT_POSITION), StatementCatalog.TYPES)
        assertTrue(StatementCatalog.EMPTY.isEmpty)
    }

    @Test
    fun aChangeWhoseStatementsAreMissingOutOfOrderOrOfSomeoneElseIsNotShown() {
        // The block itself: no subject, no theme, one statement only, twice the same statement, two persons.
        fun bare(tags: List<List<String>>) = PositionChange.from(block("changement", ArticleType.CHANGEMENT_POSITION, tags))
        val subject = listOf(StatementTags.SUBJECT, "[EXEMPLE] Sujet")
        val first = link("avant", StatementTags.ROLE_EARLIER)
        val second = link("apres", StatementTags.ROLE_LATER)
        assertNotNull(bare(listOf(person("alex-modele"), subject, theme("retraites"), first, second)))
        assertNull(bare(listOf(person("alex-modele"), theme("retraites"), first, second)))
        assertNull(bare(listOf(person("alex-modele"), subject, first, second)))
        assertNull(bare(listOf(person("alex-modele"), subject, theme("retraites"), first)))
        assertNull(bare(listOf(person("alex-modele"), subject, theme("retraites"), first, link("avant", StatementTags.ROLE_LATER))))
        assertNull(bare(listOf(person("alex-modele"), person("camille-exemple"), subject, theme("retraites"), first, second)))
        assertNull(bare(listOf(subject, theme("retraites"), first, second)))
        assertNull(PositionChange.from(block("changement", ArticleType.DECLARATION, listOf(person("alex-modele"), subject, theme("retraites"), first, second))))
        // In the catalog: a statement that is not on the device, the later one first, the same day, another person.
        assertTrue(StatementCatalog.from(listOf(change(), before)).changes.isEmpty())
        assertTrue(StatementCatalog.from(listOf(change(earlier = "apres", later = "avant"), before, after)).changes.isEmpty())
        assertTrue(StatementCatalog.from(listOf(change(), before, statement("apres", day = "2024-03-12"))).changes.isEmpty())
        assertTrue(StatementCatalog.from(listOf(change(personSlug = "camille-exemple"), before, after)).changes.isEmpty())
        assertTrue(StatementCatalog.from(listOf(change(), before, statement("apres", personSlug = "camille-exemple", day = "2026-09-30"))).changes.isEmpty())
        // The latest version of a statement counts.
        val corrected = statement("apres", quote = "[EXEMPLE] Phrase corrigée.", day = "2026-09-30", updatedAt = 1_794_500_000)
        assertEquals("[EXEMPLE] Phrase corrigée.", StatementCatalog.from(listOf(change(), before, after, corrected)).changes.single().later.quote)
    }

    @Test
    fun theExampleBuiltInCodeGivesOneChangeAndThreeStatements() {
        val catalog = ExampleStatements.catalog(author)
        assertEquals(3, catalog.statements.size)
        assertTrue(catalog.statements.all { it.isExample && it.quote.length <= PublicStatement.MAX_QUOTE_LENGTH && it.sources.all { source -> source.url != null } })
        val pair = catalog.changes.single()
        assertEquals(ExampleStatements.CHANGE_SUBJECT, pair.subject)
        assertEquals(address("alex-modele"), pair.person)
        assertTrue(pair.earlier.saidOn < pair.later.saidOn)
        assertEquals(listOf("sante", "services-publics"), catalog.statementsOf(address("camille-exemple")).single().themes)
    }
}
