package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.CandidateVotes
import org.politisationpopulairefrancaise.core.decider.CellStatus
import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.decider.Pacte
import org.politisationpopulairefrancaise.core.decider.PacteMeasure
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.elections.argent.ExampleMoney
import org.politisationpopulairefrancaise.core.elections.justice.AccusationFollowUp
import org.politisationpopulairefrancaise.core.elections.justice.AccusationNature
import org.politisationpopulairefrancaise.core.elections.justice.AccusationOutcome
import org.politisationpopulairefrancaise.core.elections.justice.AccusationSource
import org.politisationpopulairefrancaise.core.elections.justice.JusticeDomain
import org.politisationpopulairefrancaise.core.elections.justice.JusticeTags
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusation
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusationCatalog
import org.politisationpopulairefrancaise.core.elections.paroles.PositionChange
import org.politisationpopulairefrancaise.core.elections.paroles.PublicStatement
import org.politisationpopulairefrancaise.core.elections.paroles.StatementCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionKind
import org.politisationpopulairefrancaise.core.elections.scrutins.ExamplePolls
import org.politisationpopulairefrancaise.core.elections.scrutins.ExampleElectionResults
import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollHypothesis
import org.politisationpopulairefrancaise.core.elections.scrutins.PollScore
import org.politisationpopulairefrancaise.core.elections.scrutins.PollShare
import org.politisationpopulairefrancaise.core.elections.scrutins.PublishedPoll
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.FactStatus
import org.politisationpopulairefrancaise.core.voir.ProcedureStage
import org.politisationpopulairefrancaise.core.voir.PromiseStatus
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.SourceKind
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags
import org.politisationpopulairefrancaise.core.voir.VotePosition
import org.politisationpopulairefrancaise.core.voir.parlement.Ballot
import org.politisationpopulairefrancaise.core.voir.parlement.BallotsPackage
import org.politisationpopulairefrancaise.core.voir.parlement.Chamber
import org.politisationpopulairefrancaise.core.voir.parlement.Counts
import org.politisationpopulairefrancaise.core.voir.parlement.HistoryBallot
import org.politisationpopulairefrancaise.core.voir.parlement.HistoryPackage
import org.politisationpopulairefrancaise.core.voir.parlement.Member
import org.politisationpopulairefrancaise.core.voir.parlement.MembersPackage
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentCatalog
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentFormat
import org.politisationpopulairefrancaise.core.voir.parlement.PartyBasis
import org.politisationpopulairefrancaise.core.voir.parlement.PartyDistribution
import org.politisationpopulairefrancaise.core.voir.parlement.PartyRef
import org.politisationpopulairefrancaise.core.voir.parlement.Positions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The rules of the comparator of « Élections » (docs/integration/elections.md, sections 1 and 3): two candidates
 * at least, alphabetical order, no preselection, the same criteria for everyone, an empty cell said empty with its
 * reason, « Seulement les différences » for the official figures only, never a total on words and acts nor on
 * justice, always the four positions of a vote, nothing computed in the place of a person or a party, and the
 * freeze of the eve and of the day of the vote. Every person here is fictional.
 */
class ElectionsComparatorTest {
    private val keys = IdentityKeys.generate()
    private val author = keys.publicKey.hex
    private val before = 1_793_000_000L

    private fun address(slug: String) = ContentAddress.parse("30023:$author:$slug")

    private fun block(slug: String, type: ArticleType, title: String, vararg tags: List<String>, publishedAt: Long = before, updatedAt: Long = before): Article {
        val unsigned = Article.build(keys.publicKey, slug, title, null, emptyList(), type, ContentOrigin.HUMAN, publishedAt, updatedAt, "Corps.", extraTags = tags.toList())
        val event = SignedEvent(unsigned.idHex(), unsigned.pubkey, unsigned.createdAt, unsigned.kind, unsigned.tags, unsigned.content, "0".repeat(128))
        return Article.from(event)!!
    }

    private fun candidate(slug: String) = listOf(VoirTags.LINK, address(slug).toString(), "", DeciderTags.ROLE_CANDIDATE)
    private fun aboutPerson(slug: String) = listOf(VoirTags.LINK, address(slug).toString(), "", VoirTags.ROLE_PERSON)
    private fun ofParty(slug: String) = listOf(VoirTags.LINK, address(slug).toString(), "", VoirTags.ROLE_PARTY)

    private val electionTag = listOf(DeciderTags.ELECTION, "election-exemple", "[EXEMPLE] Élection présidentielle d’exemple", "")
    private val slugs = listOf("zoe", "dominique", "camille", "alex")

    private val sheetArticle = block(
        "comparateur", ArticleType.COMPARATEUR, "[EXEMPLE] Comparateur",
        electionTag,
        listOf(DeciderTags.THEME, "democratie"), listOf(DeciderTags.THEME, "sante"), listOf(DeciderTags.THEME, "environnement"),
        *slugs.map(::candidate).toTypedArray(),
        listOf(DeciderTags.ROUND, "1", "2027-04-18", "2027-04-17", "20:00"),
        listOf(DeciderTags.PARTY, "alex", "an:PO1", "2012-06-01", ""),
        listOf(DeciderTags.PARTY, "camille", "an:PO2", "2012-06-01", ""),
    )

    private val persons = listOf(
        block("alex", ArticleType.PERSONNE, "[EXEMPLE] Alex Modèle", listOf(VoirTags.ROLE, "senateur"), ofParty("parti-a")),
        block("camille", ArticleType.PERSONNE, "[EXEMPLE] Camille Exemple", listOf(VoirTags.ROLE, "depute"), listOf(ParliamentFormat.TAG_OFFICIAL_ID, "an:PA900001"), ofParty("parti-a")),
        block("dominique", ArticleType.PERSONNE, "[EXEMPLE] Dominique Fictif", listOf(VoirTags.ROLE, "ministre")),
        block("zoe", ArticleType.PERSONNE, "[EXEMPLE] Zoé Témoin", listOf(VoirTags.ROLE, "eurodepute")),
    )

    private val party = block(
        "parti-a", ArticleType.PARTI, "[EXEMPLE] Parti d’exemple A",
        listOf(VoirTags.FINANCING, "association-de-financement", "Agrément n° 0000-A (exemple)", "2009-07-02", "texte-officiel", "Journal officiel (exemple)", "https://example.org/exemple/jo"),
        listOf(VoirTags.PUBLIC_FUNDING, "2026", "4 210 345,60", "Décret (exemple)", "https://example.org/exemple/decret"),
        listOf(VoirTags.SEATS, "assemblee", "120", "2026-10-01", "parlement", "Assemblée nationale (exemple)", "https://example.org/exemple/an"),
    )

    private fun fact(slug: String, kind: String, date: String, vararg tags: List<String>, status: String = "etabli", publishedAt: Long = before, updatedAt: Long = before) = block(
        slug, ArticleType.FAIT, "[EXEMPLE] $slug",
        listOf(VoirTags.FACT, kind), listOf(VoirTags.DATE, date), listOf(VoirTags.FACT_STATUS, status), *tags,
        publishedAt = publishedAt, updatedAt = updatedAt,
    )

    private val facts = listOf(
        fact("promesse-alex", "promesse", "2025-03-01", listOf(VoirTags.PROMISE, "tenue"), aboutPerson("alex")),
        fact("promesse-alex-ancienne", "promesse", "2015-05-01", listOf(VoirTags.PROMISE, "abandonnee"), aboutPerson("alex")),
        fact("affaire-dominique", "affaire", "2026-06-03", listOf(VoirTags.PROCEDURE, "enquete"), listOf(JusticeTags.DOMAIN, "violences"), aboutPerson("dominique"), status = "enquete"),
        fact("affaire-alex-relaxe", "affaire", "2025-12-10", listOf(VoirTags.PROCEDURE, "relaxe"), aboutPerson("alex")),
        fact("affaire-parti-a", "affaire", "2026-04-14", listOf(VoirTags.PROCEDURE, "enquete"), ofParty("parti-a"), status = "enquete"),
        fact("declaration-zoe", "declaration-contredite", "2026-09-30", listOf(VoirTags.QUOTE, "[EXEMPLE] Une phrase."), aboutPerson("zoe")),
        fact("discours-vote-alex", "discours-vote", "2026-03-02", listOf(VoirTags.VOTE, "contre"), listOf(VoirTags.QUOTE, "[EXEMPLE] Une autre phrase."), aboutPerson("alex")),
        fact("vote-alex", "vote", "2026-03-15", listOf(VoirTags.VOTE, "contre"), aboutPerson("alex")),
    )

    private fun position(slug: String, who: String, theme: String) = block(
        slug, ArticleType.POSITION, "[EXEMPLE] Une position résumée.", electionTag, candidate(who), listOf(DeciderTags.THEME, theme),
        listOf(DeciderTags.QUOTE, "[EXEMPLE] Une phrase du programme.", "https://example.org/exemple/programme", "2026-10-20"),
    )

    private val measures = listOf(PacteMeasure("ric", "Référendum d’initiative citoyenne", "Engagement.", null), PacteMeasure("vote-blanc", "Vote blanc", "Engagement.", null))
    private val fingerprint = Pacte.fingerprintOf(Election("election-exemple", "[EXEMPLE] Élection présidentielle d’exemple", null), measures)

    private val pacteArticle = block(
        "pacte", ArticleType.PACTE, "[EXEMPLE] Constitution Citoyenne et Démocratique",
        electionTag, listOf(DeciderTags.PACTE_STATUS, "envoye"), listOf(DeciderTags.SENT, "2026-10-15"), listOf(DeciderTags.DEADLINE, "2026-11-30"),
        *measures.map { listOf(DeciderTags.MEASURE, it.id, it.title, it.commitment) }.toTypedArray(),
        candidate("alex"), candidate("camille"), candidate("dominique"),
    )

    private val engagement = block(
        "reponse-alex", ArticleType.ENGAGEMENT, "[EXEMPLE] Réponse d’Alex Modèle",
        listOf(VoirTags.LINK, address("pacte").toString(), "", DeciderTags.ROLE_PACTE), candidate("alex"),
        listOf(DeciderTags.PACTE_TEXT, fingerprint), listOf(DeciderTags.RECEIVED, "2026-11-05"),
        listOf(DeciderTags.ANSWER, "ric", "signe"), listOf(DeciderTags.ANSWER, "vote-blanc", "refuse", "[EXEMPLE] Un commentaire."),
    )

    private val voir = VoirCatalog.from(persons + party + facts)
    private val decider = DeciderCatalog.from(listOf(sheetArticle, pacteArticle, engagement, position("p1", "alex", "sante"), position("p2", "camille", "sante")))
    private val sheet: ComparatorSheet = assertNotNull(decider.currentComparator())

    private fun ballot(number: Int, date: String, positions: Positions) = Ballot(
        id = "an:17:$number", number = number, date = date, title = "[EXEMPLE] scrutin n° $number",
        counts = Counts(inFavour = 1, against = 1, abstention = 0), positions = positions, url = "https://example.org/exemple/scrutin-$number",
    )

    private val parliament = ParliamentCatalog(
        MembersPackage(
            example = true,
            members = listOf(Member("an:PA900001", "[EXEMPLE] Camille Exemple", Chamber.AN, null, "6901", null, "2024-07-18", "https://example.org/exemple/depute", interestsUrl = "https://example.org/exemple/hatvp")),
            groups = emptyList(),
        ),
        listOf(
            BallotsPackage(
                example = true, chamber = Chamber.AN, month = "2026-10",
                ballots = listOf(
                    ballot(1, "2026-10-06", Positions(inFavour = listOf("an:PA900001"))),
                    ballot(2, "2026-10-07", Positions(against = listOf("an:PA900001"))),
                    ballot(3, "2026-10-08", Positions(notVoting = listOf("an:PA900001"))),
                ),
            ),
            BallotsPackage(example = true, chamber = Chamber.AN, month = "2025-01", ballots = listOf(ballot(4, "2025-01-10", Positions(against = listOf("an:PA900001"))))),
        ),
    )

    private val history = HistoryPackage(
        example = true, chamber = Chamber.AN, period = 17,
        parties = listOf(PartyRef("an:PO1", "[EXEMPLE] Parti des Collines", "PCO", PartyBasis.PARTY)),
        ballots = listOf(
            HistoryBallot(id = "an:17:1", date = "2026-10-06", title = "[EXEMPLE] scrutin n° 1", counts = Counts(inFavour = 1, against = 1, abstention = 0), parties = listOf(PartyDistribution("an:PO1", PartyBasis.PARTY, 10, 2, 1, 0, 13))),
        ),
    )

    private val today = CivilDate(2026, 11, 12)
    private val noon = ParisTime.toEpochSeconds(today, 12, 0)

    private fun sources(
        now: Long = noon,
        results: ElectionResultsSource = ElectionResultsSource.NONE,
        withHistory: Boolean = true,
        voirCatalog: VoirCatalog = voir,
        pollCatalog: PollCatalog? = null,
    ) = ComparisonSources(
        sheet = sheet, decider = decider, voir = voirCatalog, nowSeconds = now, results = results, parliament = parliament,
        partyVotes = if (withHistory) slugs.associate { address(it) to CandidateVotes.of(sheet, address(it), listOf(history)) } else null,
        polls = pollCatalog?.let { CatalogPublishedPolls(it, sheet.election.id, now, sheet.rounds) } ?: PublishedPollsSource.NONE,
    )

    private fun everything(s: ComparisonSources, vararg who: String = slugs.toTypedArray(), period: ComparisonPeriod = ComparisonPeriod.ALL) =
        ComparisonSelection(who.map(::address).toSet(), s.tree.all.map { it.id }.toSet(), period)

    private fun Comparison.cell(criterion: String, who: String): ComparisonCell =
        families.flatMap { it.rows }.first { it.criterion.id == criterion }.cell(address(who))!!

    @Test
    fun theTreeGoesFromTheWidestToTheMostPrecise() {
        val tree = sources().tree
        assertEquals(
            listOf(CriterionFamily.PROGRAMME, CriterionFamily.RESULTS, CriterionFamily.PARLIAMENT_VOTES, CriterionFamily.WORDS_AND_ACTS, CriterionFamily.JUSTICE, CriterionFamily.MONEY, CriterionFamily.PARTY, CriterionFamily.CAREER, CriterionFamily.PACTE,
                CriterionFamily.CANDIDACY, CriterionFamily.POPULARITY,
            ),
            tree.families.map { it.family },
        )
        assertEquals(listOf(CriteriaTree.POLLS_FIRST_ROUND, CriteriaTree.POLLS_SECOND_ROUND, CriteriaTree.POLLS_OTHER, CriteriaTree.POLLS_POPULARITY), tree.node(CriterionFamily.POPULARITY)!!.criteria.map { it.id })
        val programme = assertNotNull(tree.node(CriterionFamily.PROGRAMME))
        // Every theme of the catalog, by domain, whatever the order of the sheet; the themes of the sheet are among them.
        assertEquals(ProgrammeCatalog.DEFAULT.themes.size, programme.criteria.size)
        assertEquals("programme:pouvoir-d-achat", programme.criteria.first().id)
        assertTrue(programme.criteria.map { it.id }.containsAll(listOf("programme:sante", "programme:environnement", "programme:democratie")))
        assertEquals(programme.criteria.map { it.domain!!.ordinal }.sorted(), programme.criteria.map { it.domain!!.ordinal })
        assertEquals(ProgrammeDomain.entries - ProgrammeDomain.OTHER, programme.domains)
        // A theme is made more precise by its sub-themes; ticking the family never ticks them.
        val health = programme.precisionsOf("programme:sante")
        assertEquals("programme:sante:hopital-public-et-urgences", health.first().id)
        assertEquals("Hôpital public et urgences", health.first().label)
        assertTrue(health.all { it.parent == "programme:sante" } && health.none { it.id in programme.ids })
        assertEquals(tree.all.size, tree.all.map { it.id }.distinct().size, "every identifier is unique")
        // A theme of a sheet the catalog does not know is listed under « Autres thèmes », never dropped.
        val small = CriteriaTree.of(sheet, null, ProgrammeCatalog(ProgrammeCatalog.DEFAULT.themes.filter { it.id != "sante" }))
        assertEquals(ProgrammeDomain.OTHER, small.criterion("programme:sante")?.domain)
        assertNull(small.node(CriterionFamily.PACTE), "no pact sent: no line at all")
        assertEquals(listOf("constitution:ric", "constitution:vote-blanc"), tree.node(CriterionFamily.PACTE)!!.criteria.map { it.id })
        assertEquals(
            listOf(CriteriaTree.OWN_VOTES, CriteriaTree.OWN_VOTES_AGAINST, CriteriaTree.PARTICIPATION, CriteriaTree.PRESENCE, CriteriaTree.ACTIVITY, CriteriaTree.PARTY_VOTES),
            tree.node(CriterionFamily.PARLIAMENT_VOTES)!!.criteria.map { it.id },
        )
        assertEquals(ProgrammeDomain.OTHER, ProgrammeDomain.of("chasse"))
    }

    @Test
    fun nothingIsTickedInAdvanceAndTwoCandidatesAtLeastAreNeeded() {
        val s = sources()
        val empty = ComparisonSelection.EMPTY
        assertTrue(empty.candidates.isEmpty() && empty.criteria.isEmpty())
        assertEquals(ComparisonPeriod.ALL, empty.period, "the period hides nothing until the person narrows it")
        val one = empty.toggle(address("alex")).toggleFamily(s.tree.node(CriterionFamily.PROGRAMME)!!)
        assertFalse(one.hasEnoughCandidates)
        assertFalse(one.canCompare)
        assertNull(ComparisonAssembler.assemble(s, one))
        val two = one.toggle(address("zoe"))
        assertTrue(two.canCompare)
        assertNotNull(ComparisonAssembler.assemble(s, two))
        assertFalse(two.copy(criteria = emptySet()).canCompare)
        // « Tout sélectionner », then again: nobody.
        val all = empty.toggleAllCandidates(s.candidates.map { it.address })
        assertEquals(4, all.candidates.size)
        assertTrue(all.toggleAllCandidates(s.candidates.map { it.address }).candidates.isEmpty())
    }

    @Test
    fun tickingAFamilyTicksEveryCriterionOfItAndOneCanBePrecise() {
        val node = sources().tree.node(CriterionFamily.JUSTICE)!!
        val all = ComparisonSelection.EMPTY.toggleFamily(node)
        assertEquals(CheckState.ALL, all.stateOf(node))
        val some = all.toggleCriterion(CriteriaTree.ACQUITTALS)
        assertEquals(CheckState.SOME, some.stateOf(node))
        assertEquals(CheckState.ALL, some.toggleFamily(node).stateOf(node), "ticking a family partly ticked completes it")
        assertEquals(CheckState.NONE, all.toggleFamily(node).stateOf(node))
        assertEquals(listOf(CriterionFamily.JUSTICE), some.familiesIn(sources().tree))
        // A precision is ticked on its own, and its family then counts among those compared.
        val precise = ComparisonSelection.EMPTY.toggleCriterion(CriteriaTree.stageId(ProcedureStage.INDICTMENT))
        assertEquals(CheckState.NONE, precise.stateOf(node))
        assertEquals(listOf(CriterionFamily.JUSTICE), precise.familiesIn(sources().tree))
    }

    @Test
    fun theCandidatesAreInAlphabeticalOrderWithTheSameCriteriaInTheSameOrder() {
        val s = sources()
        assertEquals(listOf("alex", "camille", "dominique", "zoe"), s.candidates.map { it.address.identifier })
        // Whatever the order of the ticks.
        val comparison = assertNotNull(ComparisonAssembler.assemble(s, everything(s, "zoe", "alex", "dominique")))
        assertEquals(listOf("alex", "dominique", "zoe"), comparison.candidates.map { it.address.identifier })
        val rows = comparison.families.flatMap { it.rows }
        assertEquals(s.tree.all.map { it.id }, rows.map { it.criterion.id })
        rows.forEach { row -> assertEquals(listOf("alex", "dominique", "zoe"), row.cells.map { it.candidate.identifier }, row.criterion.id) }
    }

    @Test
    fun anEmptyCellSaysWhyAndIsNeverFilledIn() {
        val s = sources(withHistory = false)
        val c = assertNotNull(ComparisonAssembler.assemble(s, everything(s)))
        val programme = c.cell("programme:sante", "zoe")
        assertEquals(EmptyReason.NOTHING_PUBLISHED, programme.empty)
        assertEquals(today, programme.asOf, "« rien de publié au … »")
        assertFalse(c.cell("programme:sante", "alex").isEmpty)
        assertEquals(EmptyReason.NO_PARLIAMENT_MANDATE, c.cell(CriteriaTree.OWN_VOTES, "dominique").empty)
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.OWN_VOTES, "zoe").empty)
        assertEquals(EmptyReason.HISTORY_NOT_ON_DEVICE, c.cell(CriteriaTree.PARTY_VOTES, "alex").empty)
        assertEquals(EmptyReason.NO_PARTY_IN_HISTORY, c.cell(CriteriaTree.PARTY_VOTES, "zoe").empty)
        assertEquals(EmptyReason.NO_PARTY, c.cell(CriteriaTree.PARTY_FINANCING, "zoe").empty)
        assertEquals(EmptyReason.NOT_SENT, c.cell("constitution:ric", "zoe").empty)
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.RESULT_FIRST_ROUND, "alex").empty)
        // No content of this kind for anyone: the same words for all, nothing deduced.
        // The changes of position now come from the ballots block: an empty catalog says « Rien de publié au … », for everyone.
        slugs.forEach { assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.POSITION_CHANGES, it).empty) }
        assertFailsWith<IllegalArgumentException> { ComparisonCell(address("alex"), s.tree.criterion(CriteriaTree.PROMISES)!!) }
    }

    @Test
    fun theFourPositionsOfAVoteAlwaysComeTogether() {
        val s = sources()
        val c = assertNotNull(ComparisonAssembler.assemble(s, everything(s)))
        val votes = c.cell(CriteriaTree.OWN_VOTES, "camille")
        assertEquals(VoteCounts(inFavour = 1, against = 2, abstention = 0, notVoting = 1), votes.counts)
        assertEquals(4, votes.lines.size)
        // « Scrutins où il ou elle a voté contre » lists these ballots and keeps the four numbers.
        val against = c.cell(CriteriaTree.OWN_VOTES_AGAINST, "camille")
        assertEquals(votes.counts, against.counts)
        assertEquals(listOf(VotePosition.AGAINST, VotePosition.AGAINST), against.lines.map { (it.mark as LineMark.Vote).position })
        // The other positions, the assemblies and the official categories of ballots are precisions of « Ses votes ».
        val inFavour = c.cell(CriteriaTree.OWN_VOTES_FOR, "camille")
        assertEquals(votes.counts, inFavour.counts)
        assertEquals(listOf(VotePosition.FOR), inFavour.lines.map { (it.mark as LineMark.Vote).position })
        assertEquals(votes.counts, c.cell(CriteriaTree.chamberVotesId("an"), "camille").counts)
        assertEquals(EmptyReason.NO_MANDATE_IN_CHAMBER, c.cell(CriteriaTree.chamberVotesId("senat"), "camille").empty)
        assertEquals(EmptyReason.NO_MANDATE_IN_CHAMBER, c.cell(CriteriaTree.chamberVotesId("an"), "alex").empty, "a senator")
        assertEquals(EmptyReason.NO_PARLIAMENT_MANDATE, c.cell(CriteriaTree.chamberVotesId("an"), "dominique").empty)
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.kindVotesId("SPS"), "camille").empty, "no solemn ballot among these")
        // Participation (D-065): the rate with the two raw numbers it comes from; it sorts nobody.
        val participation = (c.cell(CriteriaTree.PARTICIPATION, "camille").lines.single().mark as LineMark.ParticipationRate).participation
        val rate = participation.figures
        assertEquals(3 to 4, rate.voted to rate.total, "a non-voter did not vote, and is not counted absent either")
        assertEquals(75, rate.percent)
        // Everything in detail: those where the person did not vote, and what the source records of them.
        assertEquals(1 to 25, participation.notVoted to participation.notVotedPercent)
        assertEquals(1, participation.notVoting)
        assertEquals(0, participation.withoutVote)
        assertEquals(0, participation.delegated)
        assertEquals(Chamber.AN, participation.chamber)
        assertEquals(EmptyReason.NO_PARLIAMENT_MANDATE, c.cell(CriteriaTree.PARTICIPATION, "dominique").empty)
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.PARTICIPATION, "zoe").empty)
        // Presence and delegations: only over the solemn ballots, and there is none here.
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.PRESENCE, "camille").empty)
        // The period is the same for everyone and narrows what is dated.
        val year = assertNotNull(ComparisonAssembler.assemble(s, everything(s, period = ComparisonPeriod.ONE_YEAR)))
        assertEquals(VoteCounts(1, 1, 0, 1), year.cell(CriteriaTree.OWN_VOTES, "camille").counts)
        // Votes noted one by one by « Voir » are listed, never added up: they are not the whole list.
        val noted = c.cell(CriteriaTree.OWN_VOTES, "alex")
        assertNull(noted.counts)
        assertEquals(1, noted.lines.size)
    }

    @Test
    fun theVotesOfThePartyStayApartAndNothingIsComputedInItsPlace() {
        val s = sources()
        val c = assertNotNull(ComparisonAssembler.assemble(s, everything(s)))
        val cell = c.cell(CriteriaTree.PARTY_VOTES, "alex")
        assertEquals(Attribution.PARTY, cell.attribution)
        assertNull(cell.counts, "no total across ballots, no position of the party")
        val mark = cell.lines.single().mark as LineMark.PartyBallot
        assertEquals(VoteCounts(10, 2, 1, 0), mark.counts)
        assertEquals("[EXEMPLE] Parti des Collines", mark.party)
        // A figure computed from the four numbers, shown beside them: the most numerous position, or none at a tie.
        assertEquals(VotePosition.FOR, mark.counts.mostNumerous)
        assertNull(VoteCounts(2, 2, 1, 0).mostNumerous, "tied: « partagés »")
        assertNull(VoteCounts.ZERO.mostNumerous)
        assertEquals(VotePosition.NOT_VOTING, VoteCounts(1, 0, 0, 3).mostNumerous)
        // Alex has no mandate link: the votes of the party never become « ses votes ».
        assertTrue(c.cell(CriteriaTree.OWN_VOTES, "alex").lines.none { it.mark is LineMark.PartyBallot })
        assertEquals(Attribution.PARTY, c.cell(CriteriaTree.PARTY_SEATS, "alex").attribution)
        assertEquals(LineMark.PublicAid(2026, 421_034_560), c.cell(CriteriaTree.PARTY_PUBLIC_AID, "camille").lines.single().mark)
        // What the sheet of the party says of the party, and what is prepared without data yet.
        val current = c.cell(CriteriaTree.PARTY_CURRENT, "alex")
        assertEquals(Attribution.PARTY, current.attribution)
        assertTrue(current.lines.single().mark is LineMark.PartyIdentity)
        assertEquals(listOf("[EXEMPLE] affaire-parti-a"), c.cell(CriteriaTree.PARTY_CASES, "alex").lines.map { it.text })
        slugs.forEach { assertEquals(EmptyReason.NOT_COLLECTED_YET, c.cell(CriteriaTree.PARTY_HISTORY, it).empty) }
        slugs.forEach { assertEquals(EmptyReason.NOT_COLLECTED_YET, c.cell("programme:sante:hopital-public-et-urgences", it).empty) }
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.CURRENT_MANDATES, "alex").empty)
    }

    @Test
    fun onlyTheDifferencesExistsForTheOfficialFiguresOnly() {
        fun result(share: Int) = CandidateResult("presidentielle-exemple", "[EXEMPLE] Présidentielle d’exemple", 1, CivilDate(2022, 4, 10), 1_000L * share, share, emptyList())
        val same = InMemoryElectionResults(
            mapOf(
                ResultSlot.PRESIDENTIAL_FIRST_ROUND to mapOf(address("alex") to listOf(result(2_785)), address("camille") to listOf(result(2_785))),
                ResultSlot.PRESIDENTIAL_SECOND_ROUND to mapOf(address("alex") to listOf(result(5_100))),
            ),
        )
        val s = sources(results = same)
        val c = assertNotNull(ComparisonAssembler.assemble(s, everything(s, "alex", "camille")))
        val results = assertNotNull(c.family(CriterionFamily.RESULTS))
        assertEquals(3, results.rows(onlyDifferences = false).size)
        // The first round is the same figure for both; the second differs (one did not run); the others are both empty.
        assertEquals(listOf(CriteriaTree.RESULT_SECOND_ROUND), results.rows(onlyDifferences = true).map { it.criterion.id })
        assertEquals(EmptyReason.DID_NOT_RUN, c.cell(CriteriaTree.RESULT_SECOND_ROUND, "camille").empty)
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.RESULT_OTHER, "alex").empty)
        // Elsewhere the switch changes nothing, and no cell offers anything to compare.
        listOf(CriterionFamily.PROGRAMME, CriterionFamily.WORDS_AND_ACTS, CriterionFamily.JUSTICE, CriterionFamily.PARTY, CriterionFamily.CAREER, CriterionFamily.PACTE, CriterionFamily.POPULARITY).forEach { family ->
            val f = assertNotNull(c.family(family))
            assertFalse(family.officialFigures)
            assertEquals(f.rows.size, f.rows(onlyDifferences = true).size, family.id)
            assertTrue(f.rows.flatMap { it.cells }.all { it.comparable == null }, family.id)
        }
        // The votes of the parties, ballot by ballot, compare no figure: the line is never hidden.
        val votes = assertNotNull(c.family(CriterionFamily.PARLIAMENT_VOTES))
        assertTrue(CriteriaTree.PARTY_VOTES in votes.rows(onlyDifferences = true).map { it.criterion.id })
    }

    @Test
    fun wordsAndActsAndJusticeAreNeverCounted() {
        val s = sources()
        val c = assertNotNull(ComparisonAssembler.assemble(s, everything(s)))
        // Justice is counted since the owner's decision (section 10.6); words and acts and the polls never are.
        assertFalse(CriterionFamily.JUSTICE.neverCounted)
        listOf(CriterionFamily.WORDS_AND_ACTS, CriterionFamily.POPULARITY).forEach { family ->
            assertTrue(family.neverCounted)
            c.family(family)!!.rows.flatMap { it.cells }.forEach { cell ->
                assertNull(cell.counts)
                assertEquals(0, cell.moreLines)
            }
        }
        val promises = c.cell(CriteriaTree.PROMISES, "alex")
        assertEquals(listOf(PromiseStatus.KEPT, PromiseStatus.ABANDONED), promises.lines.map { (it.mark as LineMark.Promise).status }, "newest first, each with its own status")
        assertTrue(promises.lines.all { it.status == FactStatus.ESTABLISHED && it.content != null })
        assertEquals(listOf("[EXEMPLE] promesse-alex"), c.cell(CriteriaTree.promisesId(PromiseStatus.KEPT), "alex").lines.map { it.text })
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.promisesId(PromiseStatus.CONTRARY), "alex").empty)
        // The model itself refuses a total on these families.
        assertFailsWith<IllegalArgumentException> {
            ComparisonCell(address("alex"), s.tree.criterion(CriteriaTree.PROMISES)!!, lines = promises.lines, counts = VoteCounts(1, 0, 0, 0))
        }
        // A statement set against a vote: both side by side, no verdict (the mark is the vote, nothing else).
        val wordsAndVotes = c.cell(CriteriaTree.WORDS_AND_VOTES, "alex").lines.single()
        assertEquals(LineMark.Vote(VotePosition.AGAINST), wordsAndVotes.mark)
        assertNotNull(wordsAndVotes.quote)
    }

    @Test
    fun aProcedureAlwaysComesWithItsStageAndNeverFromSomeoneElse() {
        val s = sources()
        val c = assertNotNull(ComparisonAssembler.assemble(s, everything(s)))
        val ongoing = c.cell(CriteriaTree.ONGOING_PROCEDURES, "dominique").lines.single()
        assertEquals(ProcedureStage.INVESTIGATION, (ongoing.mark as LineMark.Procedure).stage)
        assertEquals(FactStatus.UNDER_INVESTIGATION, ongoing.status)
        assertTrue(ongoing.presumedInnocent)
        // The numbers of each criterion, counted from its lines, the same way for everyone.
        assertEquals(JusticeCounts(0, 1, 0, 0), c.cell(CriteriaTree.ONGOING_PROCEDURES, "dominique").justice)
        assertEquals(JusticeCounts(0, 0, 0, 1), c.cell(CriteriaTree.ACQUITTALS, "alex").justice)
        // Without the domains and the accusations of the ballots block, said once for everyone.
        slugs.forEach { assertEquals(EmptyReason.NOT_COLLECTED_YET, c.cell(CriteriaTree.VIOLENCE, it).empty) }
        slugs.forEach { assertEquals(EmptyReason.NOT_COLLECTED_YET, c.cell(CriteriaTree.PUBLIC_ACCUSATIONS, it).empty) }
        // The same procedure under the exact words of its stage, and nowhere else.
        assertEquals(1, c.cell(CriteriaTree.stageId(ProcedureStage.INVESTIGATION), "dominique").lines.size)
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.stageId(ProcedureStage.INDICTMENT), "dominique").empty)
        assertEquals(1, c.cell(CriteriaTree.stageId(ProcedureStage.ACQUITTAL), "alex").lines.size)
        // An acquittal has its own line, at the same place for everyone; it is not an ongoing procedure.
        assertEquals(ProcedureStage.ACQUITTAL, (c.cell(CriteriaTree.ACQUITTALS, "alex").lines.single().mark as LineMark.Procedure).stage)
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.ONGOING_PROCEDURES, "alex").empty)
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.FINAL_CONVICTIONS, "dominique").empty)
        // The case of the party is never on the line of its members (no guilt by association).
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.ONGOING_PROCEDURES, "camille").empty)
        assertEquals(LineMark.OfficialLink, c.cell(CriteriaTree.INTERESTS, "camille").lines.single().mark)
    }

    @Test
    fun violenceComesFirstAndEveryCaseAndAccusationIsCountedTheSameWay() {
        val node = assertNotNull(sources().tree.node(CriterionFamily.JUSTICE))
        assertEquals(CriteriaTree.VIOLENCE, node.criteria.first().id, "put forward first")
        assertEquals(listOf(CriteriaTree.domainId(JusticeDomain.VIOLENCE), CriteriaTree.domainId(JusticeDomain.SEXUAL_VIOLENCE)), node.precisionsOf(CriteriaTree.VIOLENCE).map { it.id })
        val accusation = PublicAccusation(
            article = null, person = address("dominique"), domain = JusticeDomain.SEXUAL_VIOLENCE, nature = AccusationNature.PRESS_INVESTIGATION,
            date = PartialDate(2026, 5), accuser = "[EXEMPLE] une enquête du Journal d’exemple", accuserCount = 3,
            source = AccusationSource("[EXEMPLE] Journal d’exemple", CivilDate(2026, 5, 20), "[EXEMPLE] Titre exact", "https://example.org/exemple/enquete"),
            quote = "[EXEMPLE] Une citation courte.", response = null, followUp = AccusationFollowUp(AccusationOutcome.NONE_KNOWN, null, null), case = null,
        )
        val justice = CatalogJustice(PublicAccusationCatalog.of(listOf(accusation)))
        val s = ComparisonSources(sheet = sheet, decider = decider, voir = voir, nowSeconds = noon, parliament = parliament, justice = justice)
        val c = assertNotNull(ComparisonAssembler.assemble(s, everything(s)))
        val violence = c.cell(CriteriaTree.VIOLENCE, "dominique")
        assertEquals(JusticeCounts(convictions = 0, ongoing = 1, accusations = 1, endedWithoutConviction = 0), violence.justice)
        // Most recent first: the procedure (June) before the accusation (May, its last day); the accusation is always « allégué ».
        assertTrue(violence.lines.first().mark is LineMark.Procedure)
        val alleged = violence.lines.last()
        assertEquals(FactStatus.ALLEGED, alleged.status)
        assertTrue(alleged.presumedInnocent)
        assertNull(alleged.date, "a month only: no day is completed")
        assertEquals("[EXEMPLE] Journal d’exemple", alleged.sources.single().name, "the medium on screen, the title kept in the data")
        assertEquals(1, c.cell(CriteriaTree.domainId(JusticeDomain.SEXUAL_VIOLENCE), "dominique").lines.size)
        assertEquals(JusticeCounts(0, 0, 1, 0), c.cell(CriteriaTree.PUBLIC_ACCUSATIONS, "dominique").justice)
        // A case that says no domain is counted under « Autres infractions », as the ballots block counts it.
        assertEquals(JusticeCounts(0, 0, 0, 1), c.cell(CriteriaTree.OTHER_OFFENCES, "alex").justice)
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.VIOLENCE, "alex").empty)
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.PUBLIC_ACCUSATIONS, "alex").empty)
        // Never sorted by these numbers: the candidates stay in alphabetical order.
        assertEquals(listOf("alex", "camille", "dominique", "zoe"), c.candidates.map { it.address.identifier })
    }

    @Test
    fun theStatementsAndTheChangesOfPositionOfTheBallotsBlockAreListed() {
        fun said(slug: String, who: String, on: CivilDate) = address(slug) to PublicStatement(
            article = null, person = address(who), quote = "[EXEMPLE] Une phrase dite le ${on.toIso()}.", saidOn = on, context = "[EXEMPLE] Entretien",
            themes = listOf("retraites"), sources = listOf(Source(SourceKind.STATEMENT, "[EXEMPLE] Radio d’exemple", "https://example.org/exemple/$slug", on)),
        )
        val statements = mapOf(said("d1", "alex", CivilDate(2024, 3, 12)), said("d2", "alex", CivilDate(2026, 9, 30)), said("d3", "camille", CivilDate(2026, 10, 5)))
        val change = PositionChange(article = null, person = address("alex"), subject = "[EXEMPLE] Âge de départ", themes = listOf("retraites"), earlier = address("d1"), later = address("d2"))
        val catalog = StatementCatalog.of(statements.values.toList(), listOf(change)) { st -> statements.entries.first { it.value == st }.key }
        val s = ComparisonSources(sheet = sheet, decider = decider, voir = voir, nowSeconds = noon, statements = catalog)
        val c = assertNotNull(ComparisonAssembler.assemble(s, everything(s)))
        val saidCell = c.cell(CriteriaTree.PUBLIC_STATEMENTS, "alex")
        assertEquals(2, saidCell.lines.size)
        assertTrue(saidCell.lines.all { it.quote != null && it.date != null })
        val changeLine = c.cell(CriteriaTree.POSITION_CHANGES, "alex").lines.single()
        assertEquals("[EXEMPLE] Âge de départ", changeLine.text)
        val pair = (changeLine.mark as LineMark.PositionChange).pair
        assertTrue(pair.earlier.saidOn < pair.later.saidOn)
        assertNull(changeLine.status, "two statements side by side, no verdict")
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.POSITION_CHANGES, "zoe").empty)
    }

    @Test
    fun moneyAndInterestsAreCopiedAsPublishedWithinTheLimitsOfTheLaw() {
        val tree = sources().tree
        val money = assertNotNull(tree.node(CriterionFamily.MONEY))
        assertEquals(CriteriaTree.MANDATE_ALLOWANCE, money.criteria.first().id)
        // The lines of « Transparence », « Argent public » and « Comptes de campagne » left « Justice et probité ».
        assertTrue(listOf(CriteriaTree.INTERESTS, CriteriaTree.ASSETS, CriteriaTree.LOBBYING, CriteriaTree.PUBLIC_MONEY, CriteriaTree.CAMPAIGN_ACCOUNTS).all { it in money.ids })
        assertTrue(tree.node(CriterionFamily.JUSTICE)!!.ids.none { it.startsWith("argent:") })
        // Shares and recusals side by side.
        val ids = money.criteria.map { it.id }
        assertEquals(ids.indexOf(CriteriaTree.SHAREHOLDINGS) + 1, ids.indexOf(CriteriaTree.RECUSALS))
        fun entry(text: String, cents: Long?, state: EntryState, url: String? = "https://www.hatvp.fr/exemple", place: String? = null) =
            PublishedEntry(text = text, value = cents?.let { "[EXEMPLE] $it" }, amountCents = cents, state = state, date = CivilDate(2026, 1, 1), place = place, url = url)
        val pending = InMemoryPendingFormats(
            mapOf(
                (address("camille") to CriteriaTree.MANDATE_ALLOWANCE) to listOf(entry("[EXEMPLE] Indemnité nette", 595_334, EntryState.OFFICIAL_SCALE)),
                (address("alex") to CriteriaTree.MANDATE_ALLOWANCE) to listOf(entry("[EXEMPLE] Indemnité nette", 595_334, EntryState.OFFICIAL_SCALE)),
                // A figure of assets that does not come from the HATVP, and one seen at a prefecture: never shown.
                (address("camille") to CriteriaTree.ASSETS) to listOf(entry("[EXEMPLE] Patrimoine", 10_000_000, EntryState.DECLARED_AMOUNT, url = "https://example.org/exemple")),
                (address("alex") to CriteriaTree.ASSETS) to listOf(entry("[EXEMPLE] Patrimoine", 10_000_000, EntryState.AT_PREFECTURE, url = null, place = "[EXEMPLE] Exempleville")),
                (address("dominique") to CriteriaTree.ASSETS) to listOf(entry("[EXEMPLE] Patrimoine", 20_000_000, EntryState.NOT_CHECKED_BY_HATVP)),
                (address("zoe") to CriteriaTree.SHAREHOLDINGS) to listOf(entry("[EXEMPLE] Néant", null, EntryState.NOTHING_DECLARED)),
            ),
            published = setOf(CriteriaTree.MANDATE_ALLOWANCE, CriteriaTree.ASSETS, CriteriaTree.SHAREHOLDINGS),
        )
        val s = ComparisonSources(sheet = sheet, decider = decider, voir = voir, nowSeconds = noon, parliament = parliament, pending = pending)
        val c = assertNotNull(ComparisonAssembler.assemble(s, everything(s)))
        fun entryOf(criterion: String, who: String) = (c.cell(criterion, who).lines.single().mark as LineMark.Entry).entry
        assertEquals(EntryState.NOT_PUBLIC, entryOf(CriteriaTree.ASSETS, "camille").state)
        assertNull(entryOf(CriteriaTree.ASSETS, "camille").amountCents)
        assertEquals(EntryState.AT_PREFECTURE, entryOf(CriteriaTree.ASSETS, "alex").state)
        assertNull(entryOf(CriteriaTree.ASSETS, "alex").value)
        assertEquals(20_000_000L, entryOf(CriteriaTree.ASSETS, "dominique").amountCents, "published online by the HATVP: shown")
        // « Néant déclaré » is a line like any other, never an empty cell.
        assertEquals(EntryState.NOTHING_DECLARED, entryOf(CriteriaTree.SHAREHOLDINGS, "zoe").state)
        assertEquals(EmptyReason.NOTHING_PUBLISHED, c.cell(CriteriaTree.SHAREHOLDINGS, "alex").empty)
        // Not published yet, for anyone.
        slugs.forEach { assertEquals(EmptyReason.NOT_COLLECTED_YET, c.cell(CriteriaTree.GIFTS, it).empty) }
        // The professional activity of a spouse is not a criterion (owner's answer « Non »).
        assertTrue(CriteriaTree.of(sheet, null).all.none { "conjoint" in it.id })
        // The fixed mention concerns the members of the Government only.
        assertEquals(LineMark.ManagementMandate, c.cell(CriteriaTree.MANAGEMENT_MANDATE, "dominique").lines.single().mark)
        assertEquals(EmptyReason.ONLY_MINISTERS, c.cell(CriteriaTree.MANAGEMENT_MANDATE, "alex").empty)
        // « Seulement les différences » on the official amounts: the same allowance for two candidates is not a difference.
        val two = assertNotNull(ComparisonAssembler.assemble(s, everything(s, "alex", "camille")))
        val shown = two.family(CriterionFamily.MONEY)!!.rows(onlyDifferences = true).map { it.criterion.id }
        assertFalse(CriteriaTree.MANDATE_ALLOWANCE in shown)
        assertTrue(CriteriaTree.SHAREHOLDINGS in shown, "a line without an official figure is never hidden")
        // The activity in Parliament concerns the persons who sit there.
        assertEquals(EmptyReason.NO_PARLIAMENT_MANDATE, c.cell(CriteriaTree.ACTIVITY, "dominique").empty)
        assertEquals(EmptyReason.NOT_COLLECTED_YET, c.cell(CriteriaTree.ACTIVITY, "camille").empty)
        assertTrue(CriteriaTree.SANCTIONS in tree.node(CriterionFamily.JUSTICE)!!.ids)
        assertTrue(CriteriaTree.CAMPAIGN_TEAM in tree.node(CriterionFamily.CANDIDACY)!!.ids)
        assertTrue(listOf(CriteriaTree.EXTRA_PARLIAMENTARY, CriteriaTree.FRIENDSHIP_GROUPS).all { it in tree.node(CriterionFamily.CAREER)!!.ids })
    }

    @Test
    fun theMoneyModelsOfTheBallotsBlockAreReadAsPublished() {
        fun who(slug: String) = ContentAddress.parse("30023:$author:$slug")
        val people = VoirCatalog.from(
            listOf(
                block("camille-exemple", ArticleType.PERSONNE, "[EXEMPLE] Camille Exemple", listOf(VoirTags.ROLE, "depute")),
                block("dominique-fictif", ArticleType.PERSONNE, "[EXEMPLE] Dominique Fictif", listOf(VoirTags.ROLE, "ministre")),
                block("sacha-temoin", ArticleType.PERSONNE, "[EXEMPLE] Sacha Témoin", listOf(VoirTags.ROLE, "eurodepute")),
            ),
        )
        val money = MoneyFormats(ExampleMoney.catalog(author), people)
        val allowance = assertNotNull(money.entriesOf(who("camille-exemple"), CriteriaTree.MANDATE_ALLOWANCE)).entries
        assertEquals(2, allowance.size, "gross and net, two lines")
        assertTrue(allowance.all { it.state == EntryState.OFFICIAL_SCALE && it.origin is EntryOrigin.Allowance })
        val means = assertNotNull(money.entriesOf(who("camille-exemple"), CriteriaTree.MANDATE_MEANS)).entries
        assertTrue(means.isNotEmpty() && means.all { (it.origin as EntryOrigin.Allowance).item.kind.notASalary }, "« ce n'est pas un salaire »")
        val incomes = assertNotNull(money.entriesOf(who("camille-exemple"), CriteriaTree.DECLARED_INCOME)).entries
        assertEquals(listOf(2023, 2023, 2022), incomes.map { it.year }, "most recent year first")
        assertTrue(incomes.all { it.state == EntryState.DECLARED_AMOUNT && it.origin is EntryOrigin.Income })
        assertEquals(1, assertNotNull(money.entriesOf(who("camille-exemple"), CriteriaTree.SHAREHOLDINGS)).entries.size)
        val recusals = assertNotNull(money.entriesOf(who("camille-exemple"), CriteriaTree.RECUSALS))
        assertEquals(1, recusals.entries.size)
        assertEquals(CivilDate(2026, 11, 12), recusals.readOn)
        // A register read with no line: « Rien de déclaré au … » its day; a register never read for the person: nothing to say.
        val opinions = assertNotNull(money.entriesOf(who("dominique-fictif"), CriteriaTree.HATVP_OPINIONS))
        assertTrue(opinions.entries.isEmpty())
        assertEquals(CivilDate(2026, 11, 12), opinions.readOn)
        assertNull(assertNotNull(money.entriesOf(who("camille-exemple"), CriteriaTree.HATVP_OPINIONS)).readOn)
        // Assets: the example page is not on the site of the HATVP, so the second lock hides its figures.
        val assets = assertNotNull(money.entriesOf(who("sacha-temoin"), CriteriaTree.ASSETS)).entries.map(AssetsRule::apply)
        assertTrue(assets.isNotEmpty() && assets.all { it.state == EntryState.NOT_PUBLIC && it.amountCents == null })
        // A member of Parliament without a published declaration: « Consultable en préfecture », never a figure.
        assertEquals(EntryState.AT_PREFECTURE, assertNotNull(money.entriesOf(who("camille-exemple"), CriteriaTree.ASSETS)).entries.single().state)
        // A format the ballots block has not written yet: nothing, for anyone.
        assertNull(money.entriesOf(who("camille-exemple"), CriteriaTree.SANCTIONS))
        // In a cell, a register read without a line says so with its day.
        val read = object : PendingFormatsSource {
            override fun entriesOf(candidate: ContentAddress, criterion: String): PendingResult? =
                if (criterion == CriteriaTree.GIFTS) PendingResult(emptyList(), readOn = CivilDate(2026, 11, 10)) else null
        }
        val s = ComparisonSources(sheet = sheet, decider = decider, voir = voir, nowSeconds = noon, pending = read)
        val gifts = assertNotNull(ComparisonAssembler.assemble(s, everything(s))).cell(CriteriaTree.GIFTS, "alex")
        assertEquals(EmptyReason.NOTHING_DECLARED, gifts.empty)
        assertEquals(CivilDate(2026, 11, 10), gifts.asOf)
    }

    @Test
    fun theCurveFollowsTheSeriesOfTheBallotsBlock() {
        val catalog = PollCatalog.of(ExamplePolls.polls(author))
        val trend = CatalogPollTrend(catalog, ExamplePolls.ELECTION_ID, ParisTime.toEpochSeconds(CivilDate(2026, 11, 12), 12, 0), ExamplePolls.ROUNDS)
        val alex = assertNotNull(trend.trendOf(ExampleElectionResults.sheet("alex-modele", author), null))
        assertTrue(alex.polls.isNotEmpty(), "every published first-round figure is a point")
        assertTrue(alex.polls.zipWithNext().all { (a, b) -> a.date <= b.date })
        val eve = CatalogPollTrend(catalog, ExamplePolls.ELECTION_ID, ParisTime.toEpochSeconds(CivilDate(2027, 3, 6), 12, 0), ExamplePolls.ROUNDS)
        assertTrue(eve.masked)
        assertNull(eve.trendOf(ExampleElectionResults.sheet("alex-modele", author), null))
    }

    @Test
    fun theConstitutionIsAnsweredMeasureByMeasure() {
        val s = sources()
        val c = assertNotNull(ComparisonAssembler.assemble(s, everything(s)))
        assertEquals(LineMark.Answer(CellStatus.SIGNED), c.cell("constitution:ric", "alex").lines.single().mark)
        val refused = c.cell("constitution:vote-blanc", "alex").lines.single()
        assertEquals(LineMark.Answer(CellStatus.REFUSED), refused.mark)
        assertEquals("[EXEMPLE] Un commentaire.", refused.detail)
        assertEquals(LineMark.Answer(CellStatus.AWAITING), c.cell("constitution:ric", "camille").lines.single().mark, "before the deadline: en attente")
    }

    @Test
    fun theFreezeHoldsBackWhatIsNewButNeverACorrection() {
        val eve = ParisTime.toEpochSeconds(CivilDate(2027, 4, 17), 10, 0)
        val duringFreeze = ParisTime.toEpochSeconds(CivilDate(2027, 4, 16), 9, 0)
        val extra = listOf(
            fact("promesse-nouvelle", "promesse", "2027-04-16", listOf(VoirTags.PROMISE, "contraire"), aboutPerson("zoe"), publishedAt = duringFreeze, updatedAt = duringFreeze),
            // Published long before, corrected during the freeze: the correction is never held back.
            fact("promesse-corrigee", "promesse", "2026-01-10", listOf(VoirTags.PROMISE, "en-cours"), listOf(VoirTags.CORRECTION, "2027-04-16", "Date corrigée (exemple)."), aboutPerson("zoe"), updatedAt = duringFreeze),
        )
        val catalog = VoirCatalog.from(persons + party + facts + extra)
        val frozen = sources(now = eve, voirCatalog = catalog)
        assertNotNull(frozen.frozenRound)
        val during = assertNotNull(ComparisonAssembler.assemble(frozen, everything(frozen)))
        assertNotNull(during.frozenRound)
        assertEquals(listOf("[EXEMPLE] promesse-corrigee"), during.cell(CriteriaTree.PROMISES, "zoe").lines.map { it.text })
        // Once the polling stations are closed, everything published is shown again.
        val after = sources(now = ParisTime.toEpochSeconds(CivilDate(2027, 4, 18), 20, 0), voirCatalog = catalog)
        assertNull(after.frozenRound)
        val then = assertNotNull(ComparisonAssembler.assemble(after, everything(after)))
        assertEquals(2, then.cell(CriteriaTree.PROMISES, "zoe").lines.size)
        // Never a result of the round before its last polling station closes.
        val early = InMemoryElectionResults(
            mapOf(ResultSlot.OTHER_ELECTIONS to mapOf(address("zoe") to listOf(CandidateResult("election-exemple", "[EXEMPLE] Élection d’exemple", 1, CivilDate(2027, 4, 18), 10, 100, emptyList())))),
        )
        val onTheDay = sources(now = ParisTime.toEpochSeconds(CivilDate(2027, 4, 18), 19, 0), results = early)
        assertTrue(ComparisonAssembler.assemble(onTheDay, everything(onTheDay))!!.cell(CriteriaTree.RESULT_OTHER, "zoe").isEmpty)
        val closed = sources(now = ParisTime.toEpochSeconds(CivilDate(2027, 4, 18), 20, 0), results = early)
        assertFalse(ComparisonAssembler.assemble(closed, everything(closed))!!.cell(CriteriaTree.RESULT_OTHER, "zoe").isEmpty)
    }

    @Test
    fun theResultsOfTheBallotsBlockAreReadRoundByRoundAndNeverEarly() {
        fun who(slug: String) = ExampleElectionResults.sheet(slug, author)
        val results = CatalogElectionResults(ExampleElectionResults.catalog(author), noon)
        assertTrue(results.published(ResultSlot.PRESIDENTIAL_FIRST_ROUND) && results.published(ResultSlot.PRESIDENTIAL_SECOND_ROUND))
        assertFalse(results.published(ResultSlot.OTHER_ELECTIONS), "the last presidential election is not repeated among the others")
        val first = results.resultsOf(who("alex-modele"), ResultSlot.PRESIDENTIAL_FIRST_ROUND).single()
        assertEquals(187_200L, first.votes)
        assertEquals(2_600, first.shareOfExpressed, "187 200 of 720 000 valid votes")
        assertEquals(1, first.round)
        assertTrue(first.sources.isNotEmpty())
        // Published, and the person was not in the second round: said as such, never a zero.
        assertEquals(emptyList(), results.resultsOf(who("alex-modele"), ResultSlot.PRESIDENTIAL_SECOND_ROUND))
        assertEquals(5_200, results.resultsOf(who("camille-exemple"), ResultSlot.PRESIDENTIAL_SECOND_ROUND).single().shareOfExpressed)
        // The evening of the second round, before 20 h: that round does not exist yet.
        val early = CatalogElectionResults(ExampleElectionResults.catalog(author), ParisTime.toEpochSeconds(CivilDate(2022, 3, 20), 19, 59))
        assertTrue(early.published(ResultSlot.PRESIDENTIAL_FIRST_ROUND))
        assertFalse(early.published(ResultSlot.PRESIDENTIAL_SECOND_ROUND))
        assertEquals(emptyList(), early.resultsOf(who("camille-exemple"), ResultSlot.PRESIDENTIAL_SECOND_ROUND))
        assertFalse(CatalogElectionResults(ExampleElectionResults.catalog(author), ParisTime.toEpochSeconds(CivilDate(2022, 3, 6), 19, 59)).published(ResultSlot.PRESIDENTIAL_FIRST_ROUND))
    }

    @Test
    fun thePublishedPollsAreListedOneByOneNeverAveragedAndHiddenAroundTheVote() {
        fun poll(letter: String, published: CivilDate, electionId: String = "election-exemple", hypotheses: List<PollHypothesis>) = PublishedPoll(
            article = null, kind = ElectionKind.PRESIDENTIELLE, election = Election(electionId, "[EXEMPLE] Élection d’exemple", null),
            institute = "[EXEMPLE] Institut $letter", sponsor = "[EXEMPLE] Journal d’exemple",
            fieldworkFrom = CivilDate(published.year, published.month, published.day - 2), fieldworkTo = CivilDate(published.year, published.month, published.day - 1),
            sampleSize = 1_000, sampleDescription = null, method = "[EXEMPLE] en ligne", marginsMention = "[EXEMPLE] 1,4 à 3,1 points",
            noticeUrl = "https://example.org/exemple/notice-$letter", publishedOn = published, publishedBy = "[EXEMPLE] Journal d’exemple", publicationUrl = null,
            hypotheses = hypotheses, sources = emptyList(),
        )
        fun score(who: String, tenths: Int) = PollScore(address(who), null, PollShare(tenths))
        val catalog = PollCatalog.of(
            listOf(
                poll("a", CivilDate(2026, 10, 15), hypotheses = listOf(PollHypothesis("h1", 1, "[EXEMPLE] Premier tour", listOf(score("alex", 245), score("camille", 270))), PollHypothesis("h2", 2, "[EXEMPLE] Second tour", listOf(score("camille", 510), score("dominique", 490))))),
                poll("b", CivilDate(2026, 11, 5), hypotheses = listOf(PollHypothesis("h1", 1, "[EXEMPLE] Premier tour", listOf(score("alex", 250))))),
                poll("c", CivilDate(2024, 5, 20), hypotheses = listOf(PollHypothesis("h1", 1, "[EXEMPLE] Premier tour", listOf(score("alex", 90))), PollHypothesis("hx", null, "[EXEMPLE] Sans tour précisé", listOf(score("alex", 300))))),
                poll("d", CivilDate(2026, 11, 6), electionId = "autre-election", hypotheses = listOf(PollHypothesis("h1", 1, "[EXEMPLE] Autre élection", listOf(score("alex", 990))))),
            ),
        )
        fun tenths(cell: ComparisonCell) = cell.lines.map { (it.mark as LineMark.Poll).score.score.share.tenths }
        val s = sources(pollCatalog = catalog)
        assertTrue(CriterionFamily.POPULARITY.neverCounted && !CriterionFamily.POPULARITY.officialFigures)
        val c = assertNotNull(ComparisonAssembler.assemble(s, everything(s)))
        val first = c.cell(CriteriaTree.POLLS_FIRST_ROUND, "alex")
        // Each poll on its own line, the most recently published first, as published; never the polls of another election.
        assertEquals(listOf(250, 245, 90), tenths(first))
        assertNull(first.counts, "the polls themselves are never added up")
        // The average is the one of the ballots block, apart: with two institutes in thirty days it is not computed.
        assertTrue(first.average !is PollAverage.Computed)
        assertNull(c.cell(CriteriaTree.POLLS_SECOND_ROUND, "dominique").average, "only the first round is averaged")
        assertNull(first.comparable, "no « only the differences » on polls")
        assertEquals("https://example.org/exemple/notice-b", first.lines.first().url)
        assertEquals(listOf(490), tenths(c.cell(CriteriaTree.POLLS_SECOND_ROUND, "dominique")))
        // A hypothesis without a round is listed too, never dropped.
        assertEquals(listOf(300), tenths(c.cell(CriteriaTree.POLLS_OTHER, "alex")))
        val none = c.cell(CriteriaTree.POLLS_SECOND_ROUND, "alex")
        assertEquals(EmptyReason.NO_POLL, none.empty)
        assertEquals(today, none.asOf)
        assertEquals(EmptyReason.NO_POLL, c.cell(CriteriaTree.POLLS_FIRST_ROUND, "zoe").empty)
        // The period narrows by the last day of the fieldwork.
        val year = assertNotNull(ComparisonAssembler.assemble(s, everything(s, period = ComparisonPeriod.ONE_YEAR)))
        assertEquals(listOf(250, 245), tenths(year.cell(CriteriaTree.POLLS_FIRST_ROUND, "alex")))
        // The day before and the day of the vote, until midnight: nothing is shown, for anyone.
        listOf(ParisTime.toEpochSeconds(CivilDate(2027, 4, 17), 10, 0), ParisTime.toEpochSeconds(CivilDate(2027, 4, 18), 21, 0)).forEach { moment ->
            val silent = sources(now = moment, pollCatalog = catalog)
            val masked = assertNotNull(ComparisonAssembler.assemble(silent, everything(silent)))
            slugs.forEach { assertEquals(EmptyReason.MASKED_BEFORE_VOTE, masked.cell(CriteriaTree.POLLS_FIRST_ROUND, it).empty) }
            assertEquals(EmptyReason.MASKED_BEFORE_VOTE, masked.cell(CriteriaTree.POLLS_OTHER, "alex").empty)
        }
        val after = sources(now = ParisTime.toEpochSeconds(CivilDate(2027, 4, 19), 0, 30), pollCatalog = catalog)
        assertFalse(ComparisonAssembler.assemble(after, everything(after))!!.cell(CriteriaTree.POLLS_FIRST_ROUND, "alex").isEmpty)
    }

    @Test
    fun theComparatorOpensOnTheNextBallot() {
        assertEquals(sheet, ComparisonScrutins.default(listOf(sheet), today))
        assertEquals(CivilDate(2027, 4, 17), ComparisonScrutins.firstDay(sheet))
        assertEquals(sheet, ComparisonScrutins.default(listOf(sheet), CivilDate(2030, 1, 1)), "none to come: the most recent")
        assertNull(ComparisonScrutins.default(emptyList(), today))
        assertEquals(CivilDate(2025, 11, 12), ComparisonPeriod.ONE_YEAR.since(today))
        assertEquals(CivilDate(2023, 2, 28), ComparisonPeriod.ONE_YEAR.since(CivilDate(2024, 2, 29)))
        assertNull(ComparisonPeriod.ALL.since(today))
    }
}
