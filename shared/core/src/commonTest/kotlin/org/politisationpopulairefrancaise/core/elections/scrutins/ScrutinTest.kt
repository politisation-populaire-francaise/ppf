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

    private val today = CivilDate(2026, 11, 12)

    private fun candidate(slug: String) = listOf(VoirTags.LINK, address(slug).toString(), "", DeciderTags.ROLE_CANDIDATE)

    private fun sheet(electionId: String, title: String, vararg candidates: String, slug: String = "comparateur-$electionId") = block(
        slug, ArticleType.COMPARATEUR, title,
        listOf(DeciderTags.ELECTION, electionId, "Élection $electionId", ""),
        listOf(DeciderTags.THEME, "sante"),
        *candidates.map(::candidate).toTypedArray(),
    )

    private fun candidacy(
        electionId: String,
        slug: String,
        declaredOn: String = "2026-10-01",
        status: String = "declaree",
        label: String = if (electionId == "election-exemple") "[EXEMPLE] Élection d’exemple" else "Élection $electionId",
        more: List<List<String>> = emptyList(),
    ) = block(
        "candidature-$electionId-$slug", ArticleType.CANDIDATURE, "[EXEMPLE] Candidature de $slug",
        listOf(ScrutinTags.KIND, "presidentielle"),
        listOf(DeciderTags.ELECTION, electionId, label, ""),
        candidate(slug),
        listOf(CandidacyTags.STATUS, status),
        listOf(CandidacyTags.DECLARED, declaredOn, "[EXEMPLE] Déclaration publique", "https://example.org/exemple/declaration-$slug"),
        *more.toTypedArray(),
    )

    private fun person(slug: String, name: String, vararg tags: List<String>) = block(slug, ArticleType.PERSONNE, name, *tags)

    private val voir = VoirCatalog.from(
        listOf(person("zoe", "[EXEMPLE] Zoé Durand"), person("alex", "[EXEMPLE] Alex Modèle"), person("emile", "[EXEMPLE] Émile Bernard"), person("camille", "[EXEMPLE] Camille Été")),
    )

    private fun presidentialPage(): Scrutin? = Scrutin.from(
        page("presidentielle", listOf(ScrutinTags.CALENDAR, "presidentielle-2027"), status = "annoncee", next = listOf(ScrutinTags.NEXT_VOTE, "18 avril 2027", "2027-04-18")),
    )

    @Test
    fun everyDeclaredCandidateIsListedInAlphabeticalOrderWithTheirCandidacyAndASearchNeverReordersThem() {
        val candidacies = CandidacyCatalog.from(
            listOf(
                candidacy("election-exemple", "zoe", declaredOn = "2026-10-20"),
                candidacy("election-exemple", "alex"),
                candidacy("election-exemple", "inconnu"),
                candidacy("election-exemple", "emile"),
                candidacy("election-exemple", "camille"),
            ),
        )
        val candidates = assertNotNull(ScrutinCandidates.of(ElectionKind.PRESIDENTIELLE, null, candidacies, DeciderCatalog.EMPTY, voir, today))
        assertTrue(candidates.isExample)
        assertEquals("election-exemple", candidates.electionId)
        assertTrue(!candidates.officialList && candidates.withdrawn.isEmpty())
        // Accents and the [EXEMPLE] mark do not change the order; a sheet missing on the device keeps its line.
        assertEquals(
            listOf("[EXEMPLE] Alex Modèle", "[EXEMPLE] Camille Été", "[EXEMPLE] Émile Bernard", "inconnu", "[EXEMPLE] Zoé Durand"),
            candidates.all.map { it.name },
        )
        assertEquals(address("alex"), candidates.all.first().sheet)
        assertTrue(candidates.all.first().isExample)
        // Each one carries the day and the source of the declaration.
        assertEquals(PartialDate(2026, 10, 20), candidates.all.last().candidacy?.declared?.date)
        assertEquals("https://example.org/exemple/declaration-zoe", candidates.all.last().candidacy?.declared?.url)
        assertEquals(candidates.all, candidates.matching("  "))
        // The [EXEMPLE] mark is not searched: « e » finds « Été » and « Émile », not every fictional name.
        assertEquals(listOf("[EXEMPLE] Camille Été", "[EXEMPLE] Émile Bernard"), candidates.matching("e").map { it.name })
        assertEquals(listOf("[EXEMPLE] Émile Bernard"), candidates.matching("emile").map { it.name })
        assertEquals(listOf("[EXEMPLE] Zoé Durand"), candidates.matching("DURAND zo").map { it.name })
        assertTrue(candidates.matching("personne").isEmpty())
    }

    @Test
    fun fortyDeclaredCandidatesAreAllListedInOrderAndFoundByASearch() {
        val slugs = (1..40).map { n -> "candidat-${n.toString().padStart(2, '0')}" }
        val catalog = VoirCatalog.from(slugs.map { slug -> person(slug, "[EXEMPLE] Personne $slug") })
        val candidacies = CandidacyCatalog.from(slugs.reversed().map { candidacy("presidentielle-2027", it) })
        val candidates = assertNotNull(ScrutinCandidates.of(ElectionKind.PRESIDENTIELLE, presidentialPage(), candidacies, DeciderCatalog.EMPTY, catalog, today))
        assertEquals(40, candidates.all.size)
        assertEquals(slugs, candidates.all.map { it.sheet.identifier })
        assertEquals(listOf("candidat-07"), candidates.matching("candidat 07").map { it.sheet.identifier })
        // A sheet that names no party has no party line and no link.
        assertNull(candidates.all.first().party)
        assertNull(candidates.all.first().partySheet)
    }

    @Test
    fun theListFollowsTheOfficialListOncePublishedAndSaysTheWithdrawnCandidaciesApart() {
        val official = listOf(CandidacyTags.OFFICIAL, "2027-03-26", "https://example.org/exemple/liste-officielle")
        val withdrawal = listOf(CandidacyTags.WITHDRAWN, "2027-01-10", "[EXEMPLE] Annonce publique", "https://example.org/exemple/retrait-emile")
        val candidacies = CandidacyCatalog.from(
            listOf(
                candidacy("presidentielle-2027", "alex", status = "officielle", more = listOf(official)),
                candidacy("presidentielle-2027", "camille"),
                candidacy("presidentielle-2027", "emile", status = "retiree", more = listOf(withdrawal)),
                candidacy("presidentielle-2027", "zoe", declaredOn = "2027-02-01"),
            ),
        )
        fun on(day: CivilDate) = assertNotNull(ScrutinCandidates.of(ElectionKind.PRESIDENTIELLE, presidentialPage(), candidacies, DeciderCatalog.EMPTY, voir, day))
        // Before the withdrawal and before a later declaration: the declared candidates of that day only.
        val december = on(CivilDate(2026, 12, 1))
        assertEquals(listOf("alex", "camille"), december.all.map { it.sheet.identifier })
        assertTrue(december.withdrawn.isEmpty() && !december.officialList)
        // After them: the withdrawn candidacy is said apart, the new one is listed.
        val february = on(CivilDate(2027, 2, 15))
        assertEquals(listOf("alex", "camille", "zoe"), february.all.map { it.sheet.identifier })
        assertEquals(listOf("emile"), february.withdrawn.map { it.sheet.identifier })
        assertEquals(CivilDate(2027, 1, 10), february.withdrawn.single().candidacy?.currentDay)
        // Once the official list is published, the rubric follows it.
        val april = on(CivilDate(2027, 4, 1))
        assertTrue(april.officialList)
        assertEquals(listOf("alex"), april.all.map { it.sheet.identifier })
        assertTrue(!april.isExample)
    }

    @Test
    fun theDemonstrationStandsForThePresidentialElectionOnlyAndNeverBesideRealCandidacies() {
        val example = sheet("election-exemple", "[EXEMPLE] Comparateur", "alex")
        val real = sheet("presidentielle-2027", "Comparateur de 2027", "camille", "zoe")
        // The comparator sheet of the election named by the page lists its candidates when no candidacy is published.
        val both = DeciderCatalog.from(listOf(example, real))
        val fromSheet = assertNotNull(ScrutinCandidates.of(ElectionKind.PRESIDENTIELLE, presidentialPage(), CandidacyCatalog.EMPTY, both, voir, today))
        assertEquals("presidentielle-2027", fromSheet.electionId)
        assertEquals(listOf("camille", "zoe"), fromSheet.all.map { it.sheet.identifier })
        assertNull(fromSheet.all.first().candidacy)
        assertTrue(!fromSheet.isExample)
        // Real candidacies come before everything else, and the demonstration is not mixed with them.
        val realCandidacies = CandidacyCatalog.from(listOf(candidacy("presidentielle-2027", "emile", label = "Élection présidentielle de 2027"), candidacy("election-exemple", "alex")))
        assertEquals(listOf("emile"), ScrutinCandidates.of(ElectionKind.PRESIDENTIELLE, presidentialPage(), realCandidacies, both, voir, today)?.all?.map { it.sheet.identifier })
        // Without anything real, the demonstration stands for the presidential election, and for no other ballot.
        val onlyExample = DeciderCatalog.from(listOf(example))
        val demonstration = assertNotNull(ScrutinCandidates.of(ElectionKind.PRESIDENTIELLE, presidentialPage(), CandidacyCatalog.EMPTY, onlyExample, voir, today))
        assertEquals("election-exemple", demonstration.electionId)
        assertTrue(demonstration.isExample)
        assertNull(ScrutinCandidates.of(ElectionKind.LEGISLATIVES, Scrutin.from(page("legislatives")), CandidacyCatalog.EMPTY, onlyExample, voir, today))
        assertNull(ScrutinCandidates.of(ElectionKind.EUROPEENNES, null, realCandidacies, onlyExample, voir, today))
        // A real sheet of another election never stands for a ballot.
        assertNull(ScrutinCandidates.of(ElectionKind.PRESIDENTIELLE, null, CandidacyCatalog.EMPTY, DeciderCatalog.from(listOf(real)), voir, today))
        assertNull(ScrutinCandidates.of(ElectionKind.PRESIDENTIELLE, null, CandidacyCatalog.EMPTY, DeciderCatalog.EMPTY, voir, today))
    }

    @Test
    fun aCandidacyWithoutItsDeclarationItsSourceOrItsStepsInOrderIsNotReadAtAll() {
        val read = assertNotNull(Candidacy.from(candidacy("presidentielle-2027", "alex")))
        assertEquals(CandidacyStatus.DECLARED, read.status)
        assertEquals(address("alex"), read.candidate)
        assertEquals(CandidacyDeclaration(PartialDate(2026, 10, 1), null, "[EXEMPLE] Déclaration publique", "https://example.org/exemple/declaration-alex"), read.declared)
        assertEquals(CivilDate(2026, 10, 1), read.currentDay)
        assertTrue(!read.isExample)
        val official = listOf(CandidacyTags.OFFICIAL, "2027-03-26", "https://example.org/exemple/liste-officielle")
        val withdrawal = listOf(CandidacyTags.WITHDRAWN, "2027-01-10", "[EXEMPLE] Annonce publique", "https://example.org/exemple/retrait")
        assertEquals(CivilDate(2027, 3, 26), Candidacy.from(candidacy("presidentielle-2027", "alex", status = "officielle", more = listOf(official)))?.currentDay)
        // Official without the official list, withdrawn without its withdrawal, a withdrawal on a candidacy still declared.
        assertNull(Candidacy.from(candidacy("presidentielle-2027", "alex", status = "officielle")))
        assertNull(Candidacy.from(candidacy("presidentielle-2027", "alex", status = "retiree")))
        assertNull(Candidacy.from(candidacy("presidentielle-2027", "alex", more = listOf(withdrawal))))
        // Steps before the declaration, an unknown status, an address that is not https.
        assertNull(Candidacy.from(candidacy("presidentielle-2027", "alex", declaredOn = "2027-04-01", status = "officielle", more = listOf(official))))
        assertNull(Candidacy.from(candidacy("presidentielle-2027", "alex", declaredOn = "2027-02-01", status = "retiree", more = listOf(withdrawal))))
        assertNull(Candidacy.from(candidacy("presidentielle-2027", "alex", status = "probable")))
        assertNull(Candidacy.from(candidacy("presidentielle-2027", "alex", status = "officielle", more = listOf(listOf(CandidacyTags.OFFICIAL, "2027-03-26", "http://example.org/liste")))))
        // No declaration, a declaration without its source or its page, two persons, no person, another type.
        fun bare(tags: List<List<String>>, type: ArticleType = ArticleType.CANDIDATURE) = block(
            "candidature", type, "[EXEMPLE] Candidature",
            listOf(ScrutinTags.KIND, "presidentielle"), listOf(DeciderTags.ELECTION, "presidentielle-2027", "[EXEMPLE] Élection", ""), listOf(CandidacyTags.STATUS, "declaree"), *tags.toTypedArray(),
        )
        val declared = listOf(CandidacyTags.DECLARED, "2026-10-01", "[EXEMPLE] Déclaration publique", "https://example.org/exemple/declaration")
        assertNotNull(Candidacy.from(bare(listOf(candidate("alex"), declared))))
        assertNull(Candidacy.from(bare(listOf(candidate("alex")))))
        assertNull(Candidacy.from(bare(listOf(candidate("alex"), listOf(CandidacyTags.DECLARED, "2026-10-01", "", "https://example.org/exemple/declaration")))))
        assertNull(Candidacy.from(bare(listOf(candidate("alex"), listOf(CandidacyTags.DECLARED, "2026-10-01", "[EXEMPLE] Déclaration publique", "")))))
        assertNull(Candidacy.from(bare(listOf(candidate("alex"), candidate("camille"), declared))))
        assertNull(Candidacy.from(bare(listOf(declared))))
        assertNull(Candidacy.from(bare(listOf(candidate("alex"), declared), type = ArticleType.SCRUTIN)))
        // For one person and one election, the candidacy updated last counts.
        val later = block(
            "candidature-bis", ArticleType.CANDIDATURE, "[EXEMPLE] Candidature",
            listOf(ScrutinTags.KIND, "presidentielle"), listOf(DeciderTags.ELECTION, "presidentielle-2027", "[EXEMPLE] Élection", ""), candidate("alex"),
            listOf(CandidacyTags.STATUS, "retiree"), declared, withdrawal,
            updatedAt = 1_794_500_000,
        )
        val catalog = CandidacyCatalog.from(listOf(candidacy("presidentielle-2027", "alex"), later))
        assertEquals(1, catalog.all.size)
        assertEquals(CandidacyStatus.WITHDRAWN, catalog.of("presidentielle-2027", address("alex"))?.status)
        assertEquals(1, catalog.of(address("alex")).size)
        assertEquals(listOf(ArticleType.CANDIDATURE), CandidacyCatalog.TYPES)
    }

    @Test
    fun aDeclarationKeepsTheDateAsTheSourceGivesItOrTheDayItIsKnownSince() {
        fun declaredOn(date: String, vararg more: List<String>) = Candidacy.from(
            block(
                "candidature", ArticleType.CANDIDATURE, "[EXEMPLE] Candidature",
                listOf(ScrutinTags.KIND, "presidentielle"), listOf(DeciderTags.ELECTION, "presidentielle-2027", "[EXEMPLE] Élection", ""), candidate("alex"),
                listOf(CandidacyTags.STATUS, "declaree"),
                listOf(CandidacyTags.DECLARED, date, "[EXEMPLE] Déclaration publique", "https://example.org/exemple/declaration"),
                *more,
            ),
        )
        // A year, a month or a day, never completed; the first day it may be is used to list the candidacy.
        val year = assertNotNull(declaredOn("2026"))
        assertEquals(PartialDate(2026), year.declared.date)
        assertNull(year.declared.date?.exactDay)
        assertEquals(CivilDate(2026, 1, 1), year.declared.publicSince)
        val month = assertNotNull(declaredOn("2026-06"))
        assertEquals("juin 2026", month.declared.date?.toFrench())
        assertEquals(CivilDate(2026, 6, 1), month.declared.publicSince)
        assertEquals("1er juin 2026", assertNotNull(declaredOn("2026-06-01")).declared.date?.toFrench())
        // No date found: the day of the oldest dated source, said as such; neither, or an unreadable date: not read.
        val knownSince = assertNotNull(declaredOn("", listOf(CandidacyTags.KNOWN_SINCE, "2026-09-14")))
        assertNull(knownSince.declared.date)
        assertEquals(CivilDate(2026, 9, 14), knownSince.declared.knownSince)
        assertEquals(CivilDate(2026, 9, 14), knownSince.currentDay)
        assertNull(declaredOn(""))
        assertNull(declaredOn("juin 2026"))
        assertNull(declaredOn("2026-13"))
        assertNull(declaredOn("", listOf(CandidacyTags.KNOWN_SINCE, "2026-09")))
        // The optional lines: the label, a short exact quotation, the last confirmation, the campaign site kept but never shown.
        val full = assertNotNull(
            declaredOn(
                "2026-06-01",
                listOf(CandidacyTags.LABEL, "[EXEMPLE] Mouvement d’exemple"),
                listOf(CandidacyTags.QUOTE, "[EXEMPLE] Je serai candidate."),
                listOf(CandidacyTags.CONFIRMED, "2026-11-10", "https://example.org/exemple/confirmation"),
                listOf(CandidacyTags.CAMPAIGN_SITE, "https://example.org/exemple/campagne"),
            ),
        )
        assertEquals("[EXEMPLE] Mouvement d’exemple", full.label)
        assertEquals("[EXEMPLE] Je serai candidate.", full.quote)
        assertEquals(CandidacyStep(CivilDate(2026, 11, 10), null, "https://example.org/exemple/confirmation"), full.lastConfirmed)
        assertEquals("https://example.org/exemple/campagne", full.campaignSite)
        assertNull(declaredOn("2026-06-01", listOf(CandidacyTags.QUOTE, "a".repeat(Candidacy.MAX_QUOTE_LENGTH + 1))))
        assertNull(declaredOn("2026-06-01", listOf(CandidacyTags.CONFIRMED, "2026-11-10", "http://example.org/confirmation")))
        assertNull(declaredOn("2026-06-01", listOf(CandidacyTags.CAMPAIGN_SITE, "example.org/campagne")))
        // The candidacy is listed from the first day it may be: a declaration of June 2026 is not listed on 31 May.
        val catalog = CandidacyCatalog.of(listOf(month))
        assertTrue(catalog.listed("presidentielle-2027", CivilDate(2026, 5, 31)).isEmpty())
        assertEquals(1, catalog.listed("presidentielle-2027", CivilDate(2026, 6, 1)).size)
    }
}
