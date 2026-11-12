package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.decider.Position
import org.politisationpopulairefrancaise.core.decider.Quote
import org.politisationpopulairefrancaise.core.decider.CandidateRequest
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.elections.scrutins.ExampleElectionResults
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.FactKind
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.SourceKind
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The sheet of a candidate is assembled from « Voir » and « Décider » without inventing anything. Every person here is fictitious. */
class CandidateProfileTest {

    private val keys = IdentityKeys.generate()
    private val author = keys.publicKey.hex
    private val today = CivilDate(2026, 11, 12)

    private fun address(slug: String) = ContentAddress.parse("30023:$author:$slug")

    private fun block(slug: String, type: ArticleType, title: String, vararg tags: List<String>, summary: String? = null): Article {
        val unsigned = Article.build(keys.publicKey, slug, title, summary, emptyList(), type, ContentOrigin.HUMAN, 1_793_000_000, 1_794_000_000, "Corps.", extraTags = tags.toList())
        val event = SignedEvent(unsigned.idHex(), unsigned.pubkey, unsigned.createdAt, unsigned.kind, unsigned.tags, unsigned.content, "0".repeat(128))
        return Article.from(event)!!
    }

    private fun link(slug: String, role: String) = listOf(VoirTags.LINK, "30023:$author:$slug", "", role)

    private fun fact(slug: String, kind: FactKind, date: String, person: String, vararg tags: List<String>) = block(
        slug, ArticleType.FAIT, "[EXEMPLE] Fait $slug",
        listOf(VoirTags.FACT, kind.tagValue), listOf(VoirTags.DATE, date), listOf(VoirTags.FACT_STATUS, "etabli"),
        link(person, VoirTags.ROLE_PERSON), *tags,
    )

    private val party = block(
        "parti-exemple", ArticleType.PARTI, "[EXEMPLE] Parti d'exemple",
        listOf(VoirTags.FINANCING, "association-de-financement", "Agrément (exemple)", "2009-07-02", "texte-officiel", "JO (exemple)", "https://example.org/jo"),
    )

    /** A senator with a party, two mandates and facts of several kinds. */
    private val alex = block(
        "alex", ArticleType.PERSONNE, "[EXEMPLE] Alex Modèle", summary = "Sénateur du département d'exemple",
        tags = arrayOf(
            listOf(VoirTags.ROLE, "senateur"),
            link("parti-exemple", VoirTags.ROLE_PARTY),
            listOf(VoirTags.MANDATE, "Sénateur", "Département d'exemple", "2023-10-01", ""),
            listOf(VoirTags.MANDATE, "Maire", "Exempleville", "2014-03-30", "2023-10-01"),
            listOf(VoirTags.MANDATE, "Conseiller", "", "", ""),
            listOf(VoirTags.SOURCE, "rapport", "HATVP (exemple)", "https://www.hatvp.fr/exemple", "2026-01-10"),
        ),
    )

    /** Someone with a sheet and nothing else: no party, no mandate, no fact. */
    private val sacha = block("sacha", ArticleType.PERSONNE, "[EXEMPLE] Sacha Témoin", listOf(VoirTags.ROLE, "autre"))

    private val facts = listOf(
        fact("vote-2026", FactKind.VOTE, "2026-04-10", "alex", listOf(VoirTags.VOTE, "contre")),
        fact("parole-2026", FactKind.STATEMENT_VS_VOTE, "2026-03-02", "alex", listOf(VoirTags.VOTE, "contre"), listOf(VoirTags.QUOTE, "Ma priorité.")),
        fact("affaire-2024", FactKind.CASE, "2024-06-01", "alex", listOf(VoirTags.PROCEDURE, "relaxe")),
        fact("promesse-2019", FactKind.PROMISE, "2019-05-05", "alex", listOf(VoirTags.PROMISE, "tenue")),
        fact("interets-2023", FactKind.INTERESTS, "2023-10-01", "alex"),
    )

    private val voir = VoirCatalog.from(listOf(party, alex, sacha) + facts)

    private val election = Election("election-exemple", "[EXEMPLE] Élection d'exemple", CivilDate(2027, 3, 7))

    private fun decider(quoteDate: CivilDate = CivilDate(2026, 1, 15)): DeciderCatalog {
        val sheet = ComparatorSheet(
            article = block("comparateur", ArticleType.COMPARATEUR, "[EXEMPLE] Comparateur"),
            election = election,
            candidates = listOf(address("alex")),
            themes = listOf("sante", "logement"),
            sources = emptyList(),
            corrections = emptyList(),
            requests = listOf(CandidateRequest("alex", CivilDate(2026, 10, 1), CivilDate(2026, 10, 3))),
            additionDelayDays = 7,
        )
        val position = Position(
            article = block("position-sante", ArticleType.POSITION, "[EXEMPLE] Résumé santé"),
            electionId = election.id,
            candidate = address("alex"),
            theme = "sante",
            summary = "[EXEMPLE] Résumé santé",
            quote = Quote("Des soins pour tous.", "https://example.org/programme", quoteDate),
        )
        return DeciderCatalog(emptyList(), emptyList(), emptyList(), comparators = listOf(sheet), positions = listOf(position))
    }

    private val presidential = ResultElection("presidentielle-exemple", "[EXEMPLE] Élection présidentielle d'exemple", presidential = true, firstRound = CivilDate(2022, 4, 10))
    private val local = ResultElection("municipales-exemple", "[EXEMPLE] Élections municipales d'exemple", presidential = false, firstRound = CivilDate(2020, 3, 15))

    private fun source(vararg results: Pair<String, CandidateRoundResult>, last: ResultElection? = presidential) = object : CandidateResultsSource {
        override fun lastPresidential(): ResultElection? = last
        override fun resultsOf(candidate: ContentAddress): List<CandidateRoundResult> = results.filter { address(it.first) == candidate }.map { it.second }
    }

    private fun round(election: ResultElection, round: Int, date: CivilDate, percent: Double) =
        CandidateRoundResult(election, round, date, percent, votes = 1_000, source = Source(SourceKind.OFFICIAL_TEXT, "Résultats (exemple)", "https://example.org/resultats", date))

    private fun profile(slug: String, decider: DeciderCatalog = decider(), results: CandidateResultsSource = CandidateResultsSource.None) =
        assertNotNull(CandidateProfile.build(address(slug), voir, decider, results, today))

    @Test
    fun aPersonWithoutASheetHasNoProfile() {
        assertNull(CandidateProfile.build(address("inconnu"), voir, decider(), CandidateResultsSource.None, today))
    }

    @Test
    fun theTimelineMergesMandatesFactsAndResultsTheLatestFirst() {
        val results = source("alex" to round(presidential, 1, CivilDate(2022, 4, 10), 12.5), "alex" to round(presidential, 2, CivilDate(2022, 4, 24), 48.0))
        val timeline = profile("alex", results = results).timeline
        val dates = timeline.entries.map { it.date }
        assertEquals(dates.sortedDescending(), dates, "the latest first")
        assertEquals(
            listOf(
                "fait-vote-2026", "fait-parole-2026", "fait-affaire-2024",
                // The same day: the mandates first (by title: the end of « Maire », the start of « Sénateur »), then the other families.
                "mandat-2-fin", "mandat-0-debut", "fait-interets-2023",
                "resultat-presidentielle-exemple-2", "resultat-presidentielle-exemple-1",
                "fait-promesse-2019", "mandat-2-debut",
            ),
            timeline.entries.map { it.key },
        )
        assertEquals(listOf("Conseiller"), timeline.undated.map { it.title }, "a mandate without a date is listed apart, never given a guessed date")
    }

    @Test
    fun everyFactHasItsFamilyAndTheFiltersAreTheSameForEveryone() {
        val timeline = profile("alex").timeline
        fun categoryOf(key: String) = timeline.entries.first { it.key == key }.category
        assertEquals(TimelineCategory.VOTE, categoryOf("fait-vote-2026"))
        assertEquals(TimelineCategory.STATEMENT, categoryOf("fait-parole-2026"))
        assertEquals(TimelineCategory.STATEMENT, categoryOf("fait-promesse-2019"))
        assertEquals(TimelineCategory.JUSTICE, categoryOf("fait-affaire-2024"))
        assertEquals(TimelineCategory.OTHER, categoryOf("fait-interets-2023"))
        assertEquals(listOf("fait-affaire-2024"), timeline.filtered(TimelineCategory.JUSTICE).map { it.key })
        assertEquals(timeline.entries, timeline.filtered(null))
        assertEquals(listOf("mandats", "elections", "votes", "declarations", "justice", "parti"), TimelineCategory.filters.map { it.id })
        assertEquals(3, timeline.latest(CandidateProfile.DASHBOARD_TIMELINE).size)
    }

    @Test
    fun aFilledSheetShowsWhatIsPublished() {
        val p = profile("alex")
        assertEquals("[EXEMPLE] Parti d'exemple", p.party.valueOrNull?.name)
        assertEquals("Sénateur", p.currentMandate?.title)
        assertEquals(Candidacy(election, CandidacyStatus.DECLARED, CivilDate(2026, 10, 1)), p.candidacy)
        assertEquals("fait-vote-2026", "fait-" + p.lastVote.valueOrNull?.address?.identifier)
        assertEquals("Ma priorité.", p.lastWords.valueOrNull?.text, "the latest words quoted, here from a sourced fact")
        assertEquals(listOf("affaire-2024"), p.cases.map { it.address.identifier })
        assertEquals("https://www.hatvp.fr/exemple", p.interestsDeclaration?.url)
        val programme = assertNotNull(p.programme.valueOrNull)
        assertEquals(listOf("sante", "logement"), programme.themes.map { it.theme }, "every theme of the sheet, in its order")
        assertNotNull(programme.themes[0].position)
        assertNull(programme.themes[1].position, "a theme without a published position stays empty")
        assertEquals(listOf("parole-2026"), p.factsOf(WordsFamily.WORDS_AND_VOTES).map { it.address.identifier })
    }

    @Test
    fun theLatestWordsMayComeFromAPositionOfTheComparator() {
        val p = profile("alex", decider = decider(quoteDate = CivilDate(2026, 9, 1)))
        val words = assertNotNull(p.lastWords.valueOrNull)
        assertEquals("Des soins pour tous.", words.text)
        assertNotNull(words.position)
        assertNull(words.fact)
    }

    @Test
    fun anEmptyPartSaysWhyAndNothingIsInvented() {
        val p = profile("sacha")
        assertEquals(EmptyReason.NO_PARTY, p.party.reasonOrNull)
        assertEquals(EmptyReason.NO_PARLIAMENTARY_MANDATE, p.lastVote.reasonOrNull)
        assertEquals(EmptyReason.NO_PARLIAMENTARY_MANDATE, p.emptyReason(WordsFamily.VOTES))
        assertEquals(EmptyReason.NOTHING_PUBLISHED, p.emptyReason(WordsFamily.PROMISES))
        assertEquals(EmptyReason.NOTHING_PUBLISHED, p.lastWords.reasonOrNull)
        assertEquals(EmptyReason.NOT_IN_A_COMPARATOR, p.programme.reasonOrNull)
        assertEquals(EmptyReason.CONSTITUTION_NOT_SENT, p.constitution.reasonOrNull)
        assertEquals(ResultsSummary.NotPublished, p.results)
        assertNull(p.candidacy)
        assertNull(p.currentMandate)
        assertNull(p.partySince)
        assertNull(p.interestsDeclaration)
        assertTrue(p.facts.isEmpty() && p.cases.isEmpty() && p.elections.isEmpty())
        assertTrue(p.timeline.entries.isEmpty() && p.timeline.undated.isEmpty())
        // A senator without a published vote is not said to have no mandate.
        val senator = CandidateProfile.build(address("alex"), VoirCatalog.from(listOf(alex)), DeciderCatalog.EMPTY, CandidateResultsSource.None, today)!!
        assertEquals(EmptyReason.NOTHING_PUBLISHED, senator.lastVote.reasonOrNull)
        assertNull(senator.partySince, "the date of membership is not in « Voir »: it stays unknown")
    }

    @Test
    fun theResultsWidgetShowsTheLastPresidentialElectionOrSaysTheyDidNotStand() {
        val stood = source("alex" to round(presidential, 1, CivilDate(2022, 4, 10), 27.849), "alex" to round(local, 1, CivilDate(2020, 3, 15), 51.2))
        val there = assertIs<ResultsSummary.LastPresidential>(profile("alex", results = stood).results)
        assertEquals(27.849, there.rounds.first?.percentOfCast)
        assertNull(there.rounds.second, "no second round for this candidacy: said so, not filled in")
        assertEquals(listOf("presidentielle-exemple", "municipales-exemple"), profile("alex", results = stood).elections.map { it.election.id })

        val elsewhere = source("alex" to round(local, 1, CivilDate(2020, 3, 15), 51.2))
        val absent = assertIs<ResultsSummary.NotACandidate>(profile("alex", results = elsewhere).results)
        assertEquals("presidentielle-exemple", absent.presidential.id)
        assertEquals("municipales-exemple", absent.lastOwn?.election?.id, "failing the presidential election, their own last election")

        val never = assertIs<ResultsSummary.NotACandidate>(profile("sacha", results = stood).results)
        assertNull(never.lastOwn)
        assertEquals(ResultsSummary.NotPublished, profile("alex", results = source(last = null)).results)
    }

    @Test
    fun theResultsOfTheBallotsAreReadOnlyOnceThePollingStationsAreClosed() {
        val catalog = ExampleElectionResults.catalog()
        val after = ScrutinResultsSource(catalog, epochSeconds = 1_794_000_000)
        assertEquals(ExampleElectionResults.ELECTION_ID, after.lastPresidential()?.id)
        // [EXEMPLE] Alex Modèle: 187 200 of 720 000 valid votes at the first round, not in the second.
        val alexRounds = after.resultsOf(ExampleElectionResults.sheet("alex-modele"))
        assertEquals(listOf(1), alexRounds.map { it.round })
        assertEquals("26,00 %", ResultFormat.percent(alexRounds.single().percentOfCast))
        assertEquals(187_200L, alexRounds.single().votes)
        assertNotNull(alexRounds.single().source?.url, "every figure keeps its official source")
        val summary = assertIs<ResultsSummary.LastPresidential>(ResultsSummary.of(ExampleElectionResults.sheet("alex-modele"), after))
        assertNull(summary.rounds.second)
        // [EXEMPLE] Camille Exemple reached the second round.
        assertEquals(listOf("28,00 %", "52,00 %"), after.resultsOf(ExampleElectionResults.sheet("camille-exemple")).map { ResultFormat.percent(it.percentOfCast) })
        // Someone who did not stand: said so, with the election named.
        assertIs<ResultsSummary.NotACandidate>(ResultsSummary.of(address("alex"), after))
        // Before the last polling stations close, nothing is read at all.
        val before = ScrutinResultsSource(catalog, epochSeconds = 1_600_000_000)
        assertNull(before.lastPresidential())
        assertTrue(before.resultsOf(ExampleElectionResults.sheet("alex-modele")).isEmpty())
        assertEquals(ResultsSummary.NotPublished, ResultsSummary.of(ExampleElectionResults.sheet("alex-modele"), before))
    }

    @Test
    fun theDashboardIsTheSameForEveryone() {
        val widgets = CandidateWidget.dashboard
        assertEquals(listOf("identite", "resultats", "parti", "prises-de-position", "historique", "programme", "justice-et-probite", "transparence-et-engagements"), widgets.map { it.id })
        assertTrue(widgets.size <= CandidateWidget.MAX)
        assertTrue(widgets.none { it.id.contains("popularite") }, "no popularity widget while its form is not decided")
        assertEquals(listOf("tableau-de-bord", "programme", "votes-et-paroles", "historique"), CandidateTab.entries.map { it.id })
    }

    @Test
    fun officialSharesAreWrittenWithTwoDecimals() {
        assertEquals("27,85 %", ResultFormat.percent(27.849))
        assertEquals("5,00 %", ResultFormat.percent(5.0))
        assertEquals("0,07 %", ResultFormat.percent(0.07))
        assertEquals("100,00 %", ResultFormat.percent(99.999))
    }
}
