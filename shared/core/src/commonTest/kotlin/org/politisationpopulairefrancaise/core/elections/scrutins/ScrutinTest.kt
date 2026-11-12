package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The pages of the ballots and the candidates they list (`docs/integration/elections.md`, section 4). */
class ScrutinTest {
    private val keys = IdentityKeys.generate()

    private fun block(slug: String, type: ArticleType, title: String, vararg tags: List<String>, updatedAt: Long = 1_794_000_000): Article {
        val unsigned = Article.build(keys.publicKey, slug, title, "Résumé.", emptyList(), type, ContentOrigin.AI_ASSISTED, 1_793_000_000, updatedAt, "## Détail\n\nCorps.", extraTags = tags.toList())
        return Article.from(SignedEvent(unsigned.idHex(), unsigned.pubkey, unsigned.createdAt, unsigned.kind, unsigned.tags, unsigned.content, "0".repeat(128)))!!
    }

    private fun address(slug: String) = ContentAddress(Article.KIND, keys.publicKey.hex, slug)

    private val source = listOf(VoirTags.SOURCE, "texte-officiel", "Page officielle", "https://exemple.invalid/source", "2026-11-12")

    private fun page(
        kind: String,
        vararg more: List<String>,
        slug: String = "scrutin-$kind",
        status: String = "non-fixee",
        next: List<String>? = listOf(ScrutinTags.NEXT_VOTE, "2029", ""),
        sources: List<List<String>> = listOf(source),
        updatedAt: Long = 1_794_000_000,
    ): Article = block(
        slug, ArticleType.SCRUTIN, "Élections $kind",
        *(
            listOf(
                listOf(ScrutinTags.KIND, kind),
                listOf(ScrutinTags.ELECTS, "Ce qu’on élit"),
                listOf(ScrutinTags.VOTERS, "Qui vote"),
                listOf(ScrutinTags.VOTING_SYSTEM, "Comment on vote"),
                listOf(ScrutinTags.VOTE_STATUS, status),
            ) + listOfNotNull(next) + sources + more.toList()
        ).toTypedArray(),
        updatedAt = updatedAt,
    )

    @Test
    fun thePageOfABallotIsReadWithItsLinesItsDatesAndItsSources() {
        val scrutin = assertNotNull(
            Scrutin.from(
                page(
                    "presidentielle",
                    listOf(ScrutinTags.TERM, "5 ans"),
                    listOf(ScrutinTags.LAST_VOTE, "10 et 24 avril 2022", "2022-04-10"),
                    listOf(ScrutinTags.CALENDAR, "presidentielle-2027"),
                    listOf(ScrutinTags.OFFICIAL_LIST, "2027-03-26", "https://exemple.invalid/loi"),
                    status = "annoncee",
                    next = listOf(ScrutinTags.NEXT_VOTE, "18 avril et 2 mai 2027", "2027-04-18"),
                ),
            ),
        )
        assertEquals(ElectionKind.PRESIDENTIELLE, scrutin.kind)
        assertEquals("Ce qu’on élit", scrutin.elects)
        assertEquals("5 ans", scrutin.term)
        assertEquals(VoteStatus.ANNOUNCED, scrutin.status)
        assertEquals(VoteMoment("18 avril et 2 mai 2027", CivilDate(2027, 4, 18)), scrutin.nextVote)
        assertEquals(CivilDate(2022, 4, 10), scrutin.lastVote?.firstDay)
        assertEquals("presidentielle-2027", scrutin.calendarElection)
        assertEquals(OfficialListDate(CivilDate(2027, 3, 26), "https://exemple.invalid/loi"), scrutin.officialList)
        assertEquals(CivilDate(2026, 11, 12), scrutin.sources.single().date)
        assertTrue(scrutin.body.contains("Corps."))
        assertTrue(scrutin.warnings().isEmpty())
    }

    @Test
    fun aVoteWithoutItsDayIsNotFixedAndAnAnnouncedVoteHasItsDay() {
        // « non fixée » with only a year: read, with no day and no mandate line (referendums).
        val open = assertNotNull(Scrutin.from(page("referendums")))
        assertEquals(VoteStatus.NOT_SET, open.status)
        assertNull(open.nextVote?.firstDay)
        assertNull(open.term)
        assertNull(open.calendarElection)
        assertEquals(listOf("no last vote"), open.warnings())
        // Announced or convened without a day, or « non fixée » with a day: the block is not read.
        assertNull(Scrutin.from(page("legislatives", status = "annoncee")))
        assertNull(Scrutin.from(page("legislatives", status = "convoquee", next = null)))
        assertNull(Scrutin.from(page("legislatives", next = listOf(ScrutinTags.NEXT_VOTE, "18 avril 2027", "2027-04-18"))))
        // A date written but unreadable, a next vote before the last one, an unknown status or ballot.
        assertNull(Scrutin.from(page("legislatives", listOf(ScrutinTags.LAST_VOTE, "Juin 2024", "juin 2024"))))
        assertNull(Scrutin.from(page("legislatives", listOf(ScrutinTags.LAST_VOTE, "2028", "2028-06-01"), status = "annoncee", next = listOf(ScrutinTags.NEXT_VOTE, "2027", "2027-04-18"))))
        assertNull(Scrutin.from(page("legislatives", status = "peut-etre")))
        assertNull(Scrutin.from(page("senatoriales")))
        assertNull(Scrutin.from(page("legislatives", listOf(ScrutinTags.OFFICIAL_LIST, "2027-03-26", "pas une adresse"))))
        // A real page has an official source with its address and the day it was read.
        assertNull(Scrutin.from(page("legislatives", sources = emptyList())))
        assertNull(Scrutin.from(page("legislatives", sources = listOf(listOf(VoirTags.SOURCE, "texte-officiel", "Sans date", "https://exemple.invalid/source", "")))))
        assertNull(Scrutin.from(page("legislatives", sources = listOf(listOf(VoirTags.SOURCE, "texte-officiel", "Sans adresse", "", "2026-11-12")))))
        // Another type of content is not the page of a ballot.
        assertNull(Scrutin.from(block("scrutin-x", ArticleType.ELECTION, "Élection", listOf(ScrutinTags.KIND, "legislatives"))))
    }

    @Test
    fun theCatalogFollowsTheOrderOfTheMenuWithOnePagePerBallot() {
        val catalog = ScrutinCatalog.from(
            listOf(
                page("referendums"),
                page("municipales"),
                page("presidentielle", status = "annoncee", next = listOf(ScrutinTags.NEXT_VOTE, "18 avril 2027", "2027-04-18")),
                page("legislatives", updatedAt = 1_793_500_000),
                // A newer version of the same page, and another page for the same ballot updated later still.
                page("legislatives", listOf(ScrutinTags.TERM, "5 ans"), updatedAt = 1_794_000_000),
                page("legislatives", listOf(ScrutinTags.TERM, "cinq ans"), slug = "scrutin-legislatives-bis", updatedAt = 1_794_500_000),
            ),
        )
        assertEquals(
            listOf(ElectionKind.PRESIDENTIELLE, ElectionKind.LEGISLATIVES, ElectionKind.MUNICIPALES, ElectionKind.REFERENDUMS),
            catalog.all.map { it.kind },
        )
        assertEquals("cinq ans", catalog.of(ElectionKind.LEGISLATIVES)?.term)
        assertNull(catalog.of(ElectionKind.EUROPEENNES))
        assertEquals(listOf(ArticleType.SCRUTIN), ScrutinCatalog.TYPES)
        assertTrue(ScrutinCatalog.EMPTY.isEmpty)
    }

    // The candidates of a ballot.

    private fun candidate(slug: String) = listOf(VoirTags.LINK, address(slug).toString(), "", DeciderTags.ROLE_CANDIDATE)

    private fun sheet(electionId: String, title: String, vararg candidates: String, slug: String = "comparateur-$electionId") = block(
        slug, ArticleType.COMPARATEUR, title,
        listOf(DeciderTags.ELECTION, electionId, "Élection $electionId", ""),
        listOf(DeciderTags.THEME, "sante"),
        *candidates.map(::candidate).toTypedArray(),
    )

    private fun person(slug: String, name: String) = block(slug, ArticleType.PERSONNE, name)

    private val voir = VoirCatalog.from(
        listOf(person("zoe", "[EXEMPLE] Zoé Durand"), person("alex", "[EXEMPLE] Alex Modèle"), person("emile", "[EXEMPLE] Émile Bernard"), person("camille", "[EXEMPLE] Camille Été")),
    )

    @Test
    fun theCandidatesAreAllListedInAlphabeticalOrderAndASearchNeverReordersThem() {
        val decider = DeciderCatalog.from(listOf(sheet("election-exemple", "[EXEMPLE] Comparateur", "zoe", "alex", "inconnu", "emile", "camille")))
        val candidates = assertNotNull(ScrutinCandidates.of(ElectionKind.PRESIDENTIELLE, null, decider, voir))
        assertTrue(candidates.isExample)
        // Accents and the [EXEMPLE] mark do not change the order; a sheet missing on the device keeps its line.
        assertEquals(
            listOf("[EXEMPLE] Alex Modèle", "[EXEMPLE] Camille Été", "[EXEMPLE] Émile Bernard", "inconnu", "[EXEMPLE] Zoé Durand"),
            candidates.all.map { it.name },
        )
        assertEquals(address("alex"), candidates.all.first().sheet)
        assertTrue(candidates.all.first().isExample)
        assertEquals(candidates.all, candidates.matching("  "))
        // The [EXEMPLE] mark is not searched: « e » finds « Été » and « Émile », not every fictional name.
        assertEquals(listOf("[EXEMPLE] Camille Été", "[EXEMPLE] Émile Bernard"), candidates.matching("e").map { it.name })
        assertEquals(listOf("[EXEMPLE] Émile Bernard"), candidates.matching("emile").map { it.name })
        assertEquals(listOf("[EXEMPLE] Zoé Durand"), candidates.matching("DURAND zo").map { it.name })
        assertTrue(candidates.matching("personne").isEmpty())
    }

    @Test
    fun theSheetOfABallotIsTheOneOfItsElectionAndTheExampleStandsForThePresidentialElectionOnly() {
        val example = sheet("election-exemple", "[EXEMPLE] Comparateur", "alex")
        val real = sheet("presidentielle-2027", "Comparateur de 2027", "camille", "zoe")
        val scrutin = Scrutin.from(
            page("presidentielle", listOf(ScrutinTags.CALENDAR, "presidentielle-2027"), status = "annoncee", next = listOf(ScrutinTags.NEXT_VOTE, "18 avril 2027", "2027-04-18")),
        )
        // The sheet of the election named by the page comes first.
        val both = DeciderCatalog.from(listOf(example, real))
        assertEquals("presidentielle-2027", ScrutinCandidates.sheetFor(ElectionKind.PRESIDENTIELLE, scrutin, both)?.election?.id)
        assertEquals(2, ScrutinCandidates.of(ElectionKind.PRESIDENTIELLE, scrutin, both, voir)?.all?.size)
        // Without it, the demonstration sheet stands for the presidential election, and for no other ballot.
        val onlyExample = DeciderCatalog.from(listOf(example))
        assertEquals("election-exemple", ScrutinCandidates.sheetFor(ElectionKind.PRESIDENTIELLE, scrutin, onlyExample)?.election?.id)
        assertNull(ScrutinCandidates.sheetFor(ElectionKind.LEGISLATIVES, Scrutin.from(page("legislatives")), onlyExample))
        assertNull(ScrutinCandidates.of(ElectionKind.EUROPEENNES, null, onlyExample, voir))
        // A real sheet of another election never stands for a ballot.
        assertNull(ScrutinCandidates.sheetFor(ElectionKind.PRESIDENTIELLE, null, DeciderCatalog.from(listOf(real))))
        assertNull(ScrutinCandidates.of(ElectionKind.PRESIDENTIELLE, null, DeciderCatalog.EMPTY, voir))
    }
}
