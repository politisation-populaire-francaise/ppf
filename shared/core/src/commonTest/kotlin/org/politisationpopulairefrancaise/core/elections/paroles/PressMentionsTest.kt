package org.politisationpopulairefrancaise.core.elections.paroles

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

/** The press mentions of the block « Dans la presse » (section 10.5): identified, dated, quoted, attributed, nothing added. */
class PressMentionsTest {
    private val keys = IdentityKeys.generate()
    private val author = keys.publicKey.hex

    private fun address(slug: String) = ContentAddress(Article.KIND, author, slug)

    private fun mention(tags: List<List<String>>, slug: String = "mention", type: ArticleType = ArticleType.MENTION_PRESSE): Article {
        val unsigned = Article.build(keys.publicKey, slug, "[EXEMPLE] Mention", null, emptyList(), type, ContentOrigin.HUMAN, 1_793_000_000, 1_794_000_000, "\n", extraTags = tags)
        return Article.from(SignedEvent(unsigned.idHex(), unsigned.pubkey, unsigned.createdAt, unsigned.kind, unsigned.tags, unsigned.content, "0".repeat(128)))!!
    }

    private val person = listOf(VoirTags.LINK, address("camille-exemple").toString(), "", VoirTags.ROLE_PERSON)
    private val criterion = listOf(PressMentionTags.CRITERION, PressMentionTags.CRITERION_PARTICIPATION)
    private fun article(day: String = "2026-10-03", url: String = "https://example.org/exemple/article") =
        listOf(PressMentionTags.ARTICLE, "[EXEMPLE] Journal d’exemple", day, "[EXEMPLE] Les députés d’Exempleville et les votes de l’automne", url)
    private val quote = listOf(PressMentionTags.QUOTE, "[EXEMPLE] La députée a pris part à la plupart des scrutins publics de la session.")
    private val full = listOf(person, criterion, article(), quote)

    @Test
    fun aMentionIsReadWithItsMediumItsDayItsTitleItsPageAndItsExactWords() {
        val read = assertNotNull(PressMention.from(mention(full + listOf(listOf(PressMentionTags.AUTHOR, "[EXEMPLE] Rédaction")))))
        assertEquals(address("camille-exemple"), read.person)
        assertEquals("votes:participation", read.criterion)
        assertEquals("[EXEMPLE] Journal d’exemple", read.medium)
        assertEquals(CivilDate(2026, 10, 3), read.publishedOn)
        assertTrue(read.title.contains("votes de l’automne"))
        assertEquals("https://example.org/exemple/article", read.url)
        assertTrue(read.quote.contains("plupart des scrutins"))
        assertEquals("[EXEMPLE] Rédaction", read.author)
        assertTrue(read.isExample)
        assertNull(assertNotNull(PressMention.from(mention(full))).author)
        // The fictional mentions built in code give the same values as the signed format.
        assertEquals(read.copy(article = null, author = "[EXEMPLE] Rédaction du Journal d’exemple", url = "https://example.org/exemple/article-participation-camille"), ExamplePressMentions.mentions(author).first())
    }

    @Test
    fun aMentionThatCannotBeCheckedIsNotReadAtAll() {
        // No person, two persons, no criterion, a criterion that is not an identifier.
        assertNull(PressMention.from(mention(listOf(criterion, article(), quote))))
        assertNull(PressMention.from(mention(full + listOf(listOf(VoirTags.LINK, address("alex-modele").toString(), "", VoirTags.ROLE_PERSON)))))
        assertNull(PressMention.from(mention(listOf(person, article(), quote))))
        assertNull(PressMention.from(mention(listOf(person, listOf(PressMentionTags.CRITERION, "Participation aux votes"), article(), quote))))
        // No article, an impossible day, no title, a page that is not https.
        assertNull(PressMention.from(mention(listOf(person, criterion, quote))))
        assertNull(PressMention.from(mention(listOf(person, criterion, article(day = "2026-10"), quote))))
        assertNull(PressMention.from(mention(listOf(person, criterion, listOf(PressMentionTags.ARTICLE, "[EXEMPLE] Journal", "2026-10-03", "", "https://example.org/exemple/a"), quote))))
        assertNull(PressMention.from(mention(listOf(person, criterion, article(url = "http://example.org/exemple/article"), quote))))
        // No quotation, a quotation longer than the limit; exactly the limit is read.
        assertNull(PressMention.from(mention(listOf(person, criterion, article()))))
        assertNull(PressMention.from(mention(listOf(person, criterion, article(), listOf(PressMentionTags.QUOTE, "a".repeat(PressMention.MAX_QUOTE_LENGTH + 1))))))
        assertNotNull(PressMention.from(mention(listOf(person, criterion, article(), listOf(PressMentionTags.QUOTE, "a".repeat(PressMention.MAX_QUOTE_LENGTH))))))
        // Another type of content.
        assertNull(PressMention.from(mention(full, type = ArticleType.DECLARATION)))
    }

    @Test
    fun theMentionsOfAPersonOnACriterionAreListedTheMostRecentFirst() {
        val older = mention(listOf(person, criterion, article(day = "2025-03-01", url = "https://example.org/exemple/ancien"), quote), slug = "ancienne")
        val other = mention(listOf(person, listOf(PressMentionTags.CRITERION, "justice"), article(url = "https://example.org/exemple/autre"), quote), slug = "autre")
        val catalog = PressMentionCatalog.from(listOf(older, mention(full), other))
        assertEquals(listOf("2026-10-03", "2025-03-01"), catalog.of(address("camille-exemple"), PressMentionTags.CRITERION_PARTICIPATION).map { it.publishedOn.toIso() })
        assertEquals(3, catalog.of(address("camille-exemple")).size)
        assertTrue(catalog.of(address("alex-modele"), PressMentionTags.CRITERION_PARTICIPATION).isEmpty())
        assertEquals(listOf(ArticleType.MENTION_PRESSE), PressMentionCatalog.TYPES)
        assertEquals(2, ExamplePressMentions.catalog(author).all.size)
        assertTrue(PressMentionTags.isCriterionId("votes:participation") && !PressMentionTags.isCriterionId("Votes"))
    }
}
