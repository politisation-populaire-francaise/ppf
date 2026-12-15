package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.CandidateParty
import org.politisationpopulairefrancaise.core.decider.CandidateRequest
import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.decider.PartyBallot
import org.politisationpopulairefrancaise.core.decider.Position
import org.politisationpopulairefrancaise.core.decider.Quote
import org.politisationpopulairefrancaise.core.decider.ThemeWords
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.elections.scrutins.ExampleElectionResults
import org.politisationpopulairefrancaise.core.elections.argent.ActivityKind
import org.politisationpopulairefrancaise.core.elections.argent.ExampleMoney
import org.politisationpopulairefrancaise.core.elections.argent.RegisterKind
import org.politisationpopulairefrancaise.core.elections.justice.AccusationFollowUp
import org.politisationpopulairefrancaise.core.elections.justice.AccusationNature
import org.politisationpopulairefrancaise.core.elections.justice.AccusationOutcome
import org.politisationpopulairefrancaise.core.elections.justice.AccusationResponse
import org.politisationpopulairefrancaise.core.elections.justice.AccusationSource
import org.politisationpopulairefrancaise.core.elections.justice.JusticeCount
import org.politisationpopulairefrancaise.core.elections.justice.JusticeDomain
import org.politisationpopulairefrancaise.core.elections.justice.JusticeSection
import org.politisationpopulairefrancaise.core.elections.justice.JusticeTags
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusation
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusationCatalog
import org.politisationpopulairefrancaise.core.elections.paroles.ExampleStatements
import org.politisationpopulairefrancaise.core.elections.scrutins.AverageOfPollsMethod
import org.politisationpopulairefrancaise.core.elections.scrutins.ExamplePolls
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollShare
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.FactKind
import org.politisationpopulairefrancaise.core.voir.Mandate
import org.politisationpopulairefrancaise.core.voir.ProcedureStage
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.SourceKind
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags
import org.politisationpopulairefrancaise.core.voir.parlement.Chamber
import org.politisationpopulairefrancaise.core.voir.parlement.Counts
import org.politisationpopulairefrancaise.core.voir.parlement.HistoryBallot
import org.politisationpopulairefrancaise.core.voir.parlement.PartyBasis
import org.politisationpopulairefrancaise.core.voir.parlement.PartyDistribution
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.politisationpopulairefrancaise.core.voir.parlement.Position as BallotPosition

/** The sheet of a candidate is assembled from « Voir » and « Décider » without inventing anything. Every person here is fictitious. */
class CandidateProfileTest {

    private val keys = IdentityKeys.generate()
    private val author = keys.publicKey.hex
    private val today = CivilDate(2026, 11, 12)

    private fun address(slug: String) = ContentAddress.parse("30023:$author:$slug")

    private fun block(slug: String, type: ArticleType, title: String, vararg tags: List<String>, summary: String? = null, topics: List<String> = emptyList()): Article {
        val unsigned = Article.build(keys.publicKey, slug, title, summary, topics, type, ContentOrigin.HUMAN, 1_793_000_000, 1_794_000_000, "Corps.", extraTags = tags.toList())
        val event = SignedEvent(unsigned.idHex(), unsigned.pubkey, unsigned.createdAt, unsigned.kind, unsigned.tags, unsigned.content, "0".repeat(128))
        return Article.from(event)!!
    }

    private fun link(slug: String, role: String) = listOf(VoirTags.LINK, "30023:$author:$slug", "", role)

    private fun fact(slug: String, kind: FactKind, date: String, person: String, vararg tags: List<String>, topics: List<String> = emptyList()) = block(
        slug, ArticleType.FAIT, "[EXEMPLE] Fait $slug",
        listOf(VoirTags.FACT, kind.tagValue), listOf(VoirTags.DATE, date), listOf(VoirTags.FACT_STATUS, "etabli"),
        link(person, VoirTags.ROLE_PERSON), *tags,
        topics = topics,
    )

    private val financing = listOf(VoirTags.FINANCING, "association-de-financement", "Agrément (exemple)", "2009-07-02", "texte-officiel", "JO (exemple)", "https://example.org/jo")
    private val party = block("parti-exemple", ArticleType.PARTI, "[EXEMPLE] Parti d'exemple", financing)
    private val oldParty = block("ancien-parti", ArticleType.PARTI, "[EXEMPLE] Ancien parti", financing)

    /** A senator with a party, two dated mandates, one undated, and facts of several kinds. */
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

    /** Someone who changed party: the memberships are written on the sheet, with their dates and one source. */
    private val camille = block(
        "camille", ArticleType.PERSONNE, "[EXEMPLE] Camille Exemple",
        listOf(VoirTags.ROLE, "depute"),
        link("parti-exemple", VoirTags.ROLE_PARTY),
        listOf(CandidateSheetTags.PARTY_MEMBERSHIP, "parti-exemple", "", "2019-06-01", "", "declaration", "Communiqué (exemple)", "https://example.org/adhesion"),
        listOf(CandidateSheetTags.PARTY_MEMBERSHIP, "ancien-parti", "", "2010-01-15", "2019-05-31"),
        listOf(CandidateSheetTags.PARTY_MEMBERSHIP, "", "[EXEMPLE] Mouvement sans fiche", "2005-09-01", "2009-12-31"),
        listOf(CandidateSheetTags.PARTY_MEMBERSHIP, "ancien-parti", "", "2012-01-01", "2011-01-01"),
        listOf(CandidateSheetTags.PARTY_MEMBERSHIP, "parti-inconnu", "", "2001-01-01", "2002-01-01"),
    )

    private val facts = listOf(
        fact("vote-2026", FactKind.VOTE, "2026-04-10", "alex", listOf(VoirTags.VOTE, "contre"), topics = listOf("retraites")),
        fact("parole-2026", FactKind.STATEMENT_VS_VOTE, "2026-03-02", "alex", listOf(VoirTags.VOTE, "contre"), listOf(VoirTags.QUOTE, "Ma priorité.")),
        fact("affaire-2024", FactKind.CASE, "2024-06-01", "alex", listOf(VoirTags.PROCEDURE, "relaxe")),
        fact("promesse-2019", FactKind.PROMISE, "2019-05-05", "alex", listOf(VoirTags.PROMISE, "tenue"), topics = listOf("hôpital")),
        fact("interets-2023", FactKind.INTERESTS, "2023-10-01", "alex"),
    )

    private val voir = VoirCatalog.from(listOf(party, oldParty, alex, sacha, camille) + facts)

    private val election = Election("election-exemple", "[EXEMPLE] Élection d'exemple", CivilDate(2027, 3, 7))

    private fun decider(quoteDate: CivilDate = CivilDate(2026, 1, 15)): DeciderCatalog {
        val sheet = ComparatorSheet(
            article = block("comparateur", ArticleType.COMPARATEUR, "[EXEMPLE] Comparateur"),
            election = election,
            candidates = listOf(address("alex")),
            themes = listOf("sante", "logement"),
            sources = emptyList(),
            corrections = emptyList(),
            rounds = listOf(ElectionRound(1, CivilDate(2027, 3, 7), CivilDate(2027, 3, 7), 20, 0)),
            requests = listOf(CandidateRequest("alex", CivilDate(2026, 10, 1), CivilDate(2026, 10, 3))),
            additionDelayDays = 7,
            themeWords = listOf(ThemeWords("sante", listOf("santé", "hôpital"))),
            parties = listOf(
                CandidateParty("alex", "senat-grp:EXC", CivilDate(2023, 10, 1), null),
                CandidateParty("alex", "an:PO1", CivilDate(2012, 6, 1), CivilDate(2017, 6, 1)),
            ),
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

    // ---------------------------------------------------------------------------------------------
    // The timeline

    @Test
    fun theTimelineMergesEverythingTheLatestFirst() {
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
        assertEquals(3, timeline.latest(CandidateProfile.DASHBOARD_TIMELINE).size)
    }

    @Test
    fun everyPointHasItsFamilyItsKindAndWhatTheFiltersNeed() {
        val timeline = profile("alex").timeline
        fun entry(key: String) = timeline.entries.first { it.key == key }
        assertEquals(TimelineCategory.VOTE to TimelineSubtype.VOTE_AGAINST, entry("fait-vote-2026").let { it.category to it.subtype })
        assertEquals(TimelineCategory.STATEMENT to TimelineSubtype.WORDS_AND_VOTE, entry("fait-parole-2026").let { it.category to it.subtype })
        assertEquals(TimelineCategory.STATEMENT to TimelineSubtype.PROMISE_KEPT, entry("fait-promesse-2019").let { it.category to it.subtype })
        assertEquals(TimelineCategory.JUSTICE to TimelineSubtype.ACQUITTAL, entry("fait-affaire-2024").let { it.category to it.subtype })
        assertEquals(TimelineCategory.INTERESTS to TimelineSubtype.INTERESTS_DECLARED, entry("fait-interets-2023").let { it.category to it.subtype })
        // A candidacy known only from the sheet of a comparator has no day of declaration (D-264): it is not on the timeline.
        assertTrue(timeline.entries.none { it.subtype == TimelineSubtype.CANDIDACY })
        assertEquals(TimelineSubtype.MANDATE_ENDED, entry("mandat-2-fin").subtype)
        // The assembly of a vote is the one where the person sat that day; a mandate has the assembly of its title.
        assertEquals(TimelineAssembly.SENATE, entry("fait-vote-2026").assembly)
        assertEquals(TimelineAssembly.SENATE, entry("mandat-0-debut").assembly)
        assertEquals(TimelineAssembly.COMMUNE, entry("mandat-2-debut").assembly)
        assertNull(entry("fait-affaire-2024").assembly, "never guessed for a fact that is not a vote")
        // The themes come from the topics of the fact, with the synonyms of the themes of the demands.
        assertEquals(listOf("travail"), entry("fait-vote-2026").themes)
        assertEquals(listOf("sante"), entry("fait-promesse-2019").themes)
        assertEquals(
            listOf("mandats", "elections", "votes", "declarations", "justice", "parti", "interets-et-argent-public", "engagements", "autres-faits"),
            TimelineCategory.filters.map { it.id },
            "the same chips for every candidate",
        )
        assertTrue(TimelineSubtype.entries.all { subtype -> subtype in subtype.category.subtypes })
        assertEquals(11, TimelineCategory.JUSTICE.subtypes.size, "every stage of a procedure, acquittals included, the disciplinary sanctions of Parliament (contract, section 10.7) and the decisions of the judge of the election")
    }

    @Test
    fun theFiltersOnlyNarrowWhatIsRead() {
        val timeline = profile("alex").timeline
        fun keys(selection: TimelineSelection) = timeline.filtered(selection, today).map { it.key }
        assertEquals(timeline.entries.map { it.key }, keys(TimelineSelection()))
        assertEquals(listOf("fait-affaire-2024"), keys(TimelineSelection(category = TimelineCategory.JUSTICE)))
        assertEquals(listOf("fait-affaire-2024"), keys(TimelineSelection(category = TimelineCategory.JUSTICE, subtype = TimelineSubtype.ACQUITTAL)))
        assertTrue(keys(TimelineSelection(category = TimelineCategory.JUSTICE, subtype = TimelineSubtype.FINAL_CONVICTION)).isEmpty())
        assertEquals(listOf("fait-vote-2026", "fait-parole-2026"), keys(TimelineSelection(period = Lookback.ONE_YEAR)))
        assertEquals(listOf("fait-vote-2026", "fait-parole-2026", "mandat-0-debut"), keys(TimelineSelection(assembly = TimelineAssembly.SENATE)))
        assertEquals(listOf("fait-promesse-2019"), keys(TimelineSelection(theme = "sante")))
        assertTrue(keys(TimelineSelection(category = TimelineCategory.PARTY)).isEmpty(), "a party without dates gives no point: nothing is invented")
        // Changing the family drops the kind chosen in the previous one.
        val selection = TimelineSelection(category = TimelineCategory.JUSTICE, subtype = TimelineSubtype.ACQUITTAL, period = Lookback.TEN_YEARS)
        assertEquals(2, selection.refinements)
        assertEquals(TimelineSelection(category = TimelineCategory.VOTE, period = Lookback.TEN_YEARS), selection.with(TimelineCategory.VOTE))
        assertEquals(selection, selection.with(TimelineCategory.JUSTICE))
    }

    @Test
    fun theAssemblyOfAMandateFollowsThePublishedRuleOfWords() {
        fun of(title: String) = TimelineAssembly.of(Mandate(title, null, null, null))
        assertEquals(TimelineAssembly.NATIONAL_ASSEMBLY, of("Députée de la 3e circonscription"))
        assertEquals(TimelineAssembly.EUROPEAN_PARLIAMENT, of("Député européen"))
        assertEquals(TimelineAssembly.SENATE, of("Sénatrice"))
        assertEquals(TimelineAssembly.GOVERNMENT, of("Ministre de l'Europe et des affaires étrangères"))
        assertEquals(TimelineAssembly.GOVERNMENT, of("Secrétaire d’État chargé du logement"))
        assertEquals(TimelineAssembly.PRESIDENCY, of("Président de la République"))
        assertEquals(TimelineAssembly.REGION, of("Présidente du conseil régional"))
        assertEquals(TimelineAssembly.DEPARTMENT, of("Conseiller départemental"))
        assertEquals(TimelineAssembly.INTERCOMMUNALITY, of("Vice-président de la métropole"))
        assertEquals(TimelineAssembly.COMMUNE, of("Adjointe au maire"))
        assertNull(of("Conseiller"), "no word, no assembly")
    }

    // ---------------------------------------------------------------------------------------------
    // The parties

    @Test
    fun thePartiesOfACareerAreReadFromTheSheetTheLatestFirst() {
        val history = profile("camille").parties
        assertEquals(
            listOf("[EXEMPLE] Parti d'exemple", "[EXEMPLE] Ancien parti", "[EXEMPLE] Mouvement sans fiche"),
            history.memberships.map { it.name },
            "the current party first, then the latest; a line with dates upside down or an unknown party is left out",
        )
        val current = assertNotNull(history.current)
        assertEquals(address("parti-exemple"), current.party)
        assertEquals(PartialDate(2019, 6, 1), current.from)
        assertEquals("https://example.org/adhesion", current.source?.url)
        assertEquals(listOf(address("ancien-parti"), null), history.previous.map { it.party }, "a party without a sheet keeps its name and has no link")
        assertEquals(PartialDate(2019, 6, 1), profile("camille").partySince)
        assertTrue(history.previous[0].covers(CivilDate(2015, 1, 1)) && !history.previous[0].covers(CivilDate(2020, 1, 1)))
        // Each dated entry and departure is a point of the timeline.
        assertEquals(
            listOf("parti-0-adhesion", "parti-1-depart", "parti-1-adhesion", "parti-2-depart", "parti-2-adhesion"),
            profile("camille").timeline.filtered(TimelineCategory.PARTY).map { it.key },
        )
    }

    @Test
    fun aDateIsKeptAsPreciseAsItsSourceAndAMovementHasNoLink() {
        val sheet = block(
            "morgan", ArticleType.PERSONNE, "[EXEMPLE] Morgan Essai",
            listOf(VoirTags.ROLE, "elu-local"),
            listOf(CandidateSheetTags.PARTY_MEMBERSHIP, "parti-exemple", "", "2016", "", "", "", "", "parti", "an:PO99"),
            listOf(CandidateSheetTags.PARTY_MEMBERSHIP, "", "[EXEMPLE] Mouvement d'exemple", "2012-03", "2015", "declaration", "Communiqué (exemple)", "https://example.org/mouvement", "mouvement"),
            listOf(CandidateSheetTags.PARTY_MEMBERSHIP, "ancien-parti", "", "2010", "2011", "", "", "", "mouvement"),
            listOf(CandidateSheetTags.PARTY_MEMBERSHIP, "ancien-parti", "", "2009", "", "", "", "", "inconnu"),
            listOf(VoirTags.MANDATE, "Maire", "Exempleville", "2008", "2014"),
            listOf(VoirTags.MANDATE, "Conseillère municipale", "Exempleville", "2001-03", "2008-03-16", "https://example.org/mandat"),
            listOf(CandidateCareer.FUNCTION, "Présidente de l'association des maires (exemple)", "[EXEMPLE] Association", "2010", "2013", "rapport", "Rapport (exemple)", "https://example.org/association"),
        )
        val catalog = VoirCatalog.from(listOf(party, oldParty, sheet))
        val p = assertNotNull(CandidateProfile.build(address("morgan"), catalog, DeciderCatalog.EMPTY, CandidateResultsSource.None, today))
        // A year alone stays a year; nothing is completed.
        assertEquals(PartialDate(2016), p.parties.current?.from)
        assertEquals(DatePrecision.YEAR, p.parties.current?.from?.precision)
        assertEquals("2016", p.parties.current?.from?.toFrench())
        assertEquals("an:PO99", p.parties.current?.organ)
        assertEquals("[EXEMPLE] Parti d'exemple", p.parties.ofOrgan("an:PO99")?.name, "the organ of the assemblies is tied to the membership")
        // A movement is named in plain text, with its source, never as a link, even when the line names a sheet.
        val movements = p.parties.previous
        assertEquals(listOf("[EXEMPLE] Mouvement d'exemple", "[EXEMPLE] Ancien parti"), movements.map { it.name }, "an unknown nature is not read")
        assertTrue(movements.all { it.kind == MembershipKind.MOVEMENT && it.party == null })
        assertEquals("mars 2012", movements[0].from?.toFrench())
        assertTrue(movements[0].covers(CivilDate(2015, 12, 31)) && !movements[0].covers(CivilDate(2016, 1, 1)), "a year alone covers its whole year")
        // The mandates keep their partial dates and their source; an ended one is never taken as current.
        assertEquals(listOf("Maire", "Conseillère municipale"), p.mandates.map { it.mandate.title })
        assertTrue(p.mandates.none { it.current })
        assertNull(p.currentMandate)
        assertEquals(PartialDate(2008), p.mandates[0].from)
        assertEquals(CivilDate(2014, 12, 31), p.mandates[0].mandate.end, "for the order only: the last day the year may mean")
        assertEquals("https://example.org/mandat", p.mandates[1].sourceUrl)
        // The function has its own line, apart from the mandates, and its own points on the timeline.
        assertEquals(listOf("Présidente de l'association des maires (exemple)"), p.functions.map { it.title })
        val points = p.timeline.filtered(TimelineSelection(category = TimelineCategory.MANDATE), today)
        assertEquals(
            listOf("mandat-0-fin", "fonction-0-fin", "fonction-0-debut", "mandat-1-fin", "mandat-0-debut", "mandat-1-debut"),
            points.map { it.key },
        )
        assertEquals(DatePrecision.YEAR, points.first { it.key == "mandat-0-debut" }.precision)
        assertEquals(DatePrecision.MONTH, points.first { it.key == "mandat-1-debut" }.precision)
        assertEquals(TimelineSubtype.FUNCTION_BEGAN, points.first { it.key == "fonction-0-debut" }.subtype)
        // The partial dates are read and written back the same way.
        assertEquals(PartialDate(2019, 6), PartialDate.parse("2019-06"))
        assertNull(PartialDate.parse("2019-13"))
        assertNull(PartialDate.parse("19"))
        assertEquals(CivilDate(2024, 2, 29), PartialDate(2024, 2).latest)
    }

    @Test
    fun withoutWrittenMembershipsOnlyThePartyOfTheSheetIsKnown() {
        val history = profile("alex").parties
        assertEquals(listOf(address("parti-exemple")), history.memberships.map { it.party })
        assertNull(history.current?.from, "the date of membership is not known: it is said so, never guessed")
        assertNull(profile("alex").partySince)
        assertTrue(profile("sacha").parties.isEmpty)
    }

    // ---------------------------------------------------------------------------------------------
    // The sheet

    @Test
    fun aFilledSheetShowsWhatIsPublished() {
        val p = profile("alex")
        assertEquals("[EXEMPLE] Parti d'exemple", p.party.valueOrNull?.name)
        assertEquals("Sénateur", p.currentMandate?.title)
        // No day without a published declaration: the old request of D-117 no longer dates a candidacy (D-264).
        assertEquals(Candidacy(election, CandidacyStatus.DECLARED, null), p.candidacy)
        assertEquals("vote-2026", p.lastVote.valueOrNull?.address?.identifier)
        assertEquals("Ma priorité.", p.lastWords.valueOrNull?.text, "the latest words quoted, here from a sourced fact")
        assertEquals(listOf("affaire-2024"), p.cases.map { it.address.identifier })
        assertEquals("https://www.hatvp.fr/exemple", p.interestsDeclaration?.url)
        val programme = assertNotNull(p.programme.valueOrNull)
        assertEquals(listOf("sante", "logement"), programme.themes.map { it.theme }, "every theme of the sheet, in its order")
        assertNotNull(programme.themes[0].position)
        assertNull(programme.themes[1].position, "a theme without a published position stays empty")
        assertEquals(listOf("parole-2026"), p.speech.wordsAndVotes.map { it.address.identifier })
        assertEquals(listOf("promesse-2019"), p.speech.promises.map { it.address.identifier })
        assertTrue(p.speech.changes.isEmpty() && p.speech.byTheme.isEmpty(), "no statement and no change of position without their source")
        // A case without a domain goes to « Autres infractions » and says that its domain is not given.
        val other = p.justice.of(JusticeSection.OTHER)
        assertEquals(listOf("affaire-2024"), other.endedWithoutConviction.map { it.fact.address.identifier })
        assertNull(other.endedWithoutConviction.single().domain, "the domain is not given: said so, never guessed")
        assertEquals(JusticeCount(endedWithoutConviction = 1), other.counts)
        assertTrue(p.justice.of(JusticeSection.VIOLENCE_AND_SEXUAL_VIOLENCE).counts.isEmpty)
        assertEquals(1, p.justice.summary.unclassifiedCases)
        assertNull(p.memberId, "no official identifier on this sheet")
        assertNull(p.photo)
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
        assertFalse(p.holdsParliamentaryMandate)
        assertEquals(EmptyReason.NOTHING_PUBLISHED, p.lastWords.reasonOrNull)
        assertEquals(EmptyReason.NOT_IN_A_COMPARATOR, p.programme.reasonOrNull)
        assertEquals(EmptyReason.CONSTITUTION_NOT_SENT, p.constitution.reasonOrNull)
        assertEquals(ResultsSummary.NotPublished, p.results)
        assertEquals(PopularitySummary.NotPublished, p.popularity)
        assertNull(p.candidacy)
        assertNull(p.sheet)
        assertNull(p.currentMandate)
        assertNull(p.partySince)
        assertNull(p.interestsDeclaration)
        assertTrue(p.facts.isEmpty() && p.cases.isEmpty() && p.elections.isEmpty())
        assertTrue(p.timeline.entries.isEmpty() && p.timeline.undated.isEmpty())
        // A senator without a published vote is not said to have no mandate.
        val senator = CandidateProfile.build(address("alex"), VoirCatalog.from(listOf(alex)), DeciderCatalog.EMPTY, CandidateResultsSource.None, today)!!
        assertEquals(EmptyReason.NOTHING_PUBLISHED, senator.lastVote.reasonOrNull)
        assertTrue(senator.holdsParliamentaryMandate)
    }

    @Test
    fun theDashboardIsTheSameForEveryone() {
        val widgets = CandidateWidget.dashboard
        assertEquals(
            listOf("identite", "resultats", "popularite", "parti", "prises-de-position", "historique", "programme", "justice-et-probite", "argent-et-interets", "transparence-et-engagements"),
            widgets.map { it.id },
        )
        assertTrue(widgets.size <= CandidateWidget.MAX)
        assertEquals(
            listOf("tableau-de-bord", "programme", "votes-publics", "discours", "affaires-judiciaires", "argent-interets", "parti", "historique"),
            CandidateTab.entries.map { it.id },
            "the order the owner fixed on 12 November 2026",
        )
        // The words and justice open their tabs; popularity opens its page of detail; the identity opens nothing.
        assertEquals(CandidateTab.SPEECH, CandidateWidget.POSITIONS.tab)
        assertEquals(CandidateTab.JUSTICE, CandidateWidget.JUSTICE.tab)
        assertEquals(CandidateDetail.POPULARITY, CandidateWidget.POPULARITY.detail)
        assertEquals(CandidateTab.PARTY, CandidateWidget.PARTY.tab)
        assertEquals(CandidateTab.MONEY, CandidateWidget.MONEY.tab)
        assertTrue(widgets.all { it == CandidateWidget.IDENTITY || (it.tab != null) != (it.detail != null) })
    }

    // ---------------------------------------------------------------------------------------------
    // The results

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
    fun officialSharesAreWrittenWithTwoDecimals() {
        assertEquals("27,85 %", ResultFormat.percent(27.849))
        assertEquals("5,00 %", ResultFormat.percent(5.0))
        assertEquals("0,07 %", ResultFormat.percent(0.07))
        assertEquals("100,00 %", ResultFormat.percent(99.999))
    }

    // ---------------------------------------------------------------------------------------------
    // The polls, read through the catalog of the ballots lot only

    private val pollCatalog = ExamplePolls.catalog()
    private val alexSheet = ExampleElectionResults.sheet("alex-modele")
    private val camilleSheet = ExampleElectionResults.sheet("camille-exemple")

    private fun at(day: CivilDate, hour: Int) = ParisTime.toEpochSeconds(day, hour, 0)

    @Test
    fun thePollsAreListedOneByOneTheLatestFirstAndNeverCombined() {
        val now = at(today, 12)
        val shown = assertIs<PopularitySummary.Polls>(PopularitySummary.of(alexSheet, pollCatalog, now, ExamplePolls.ROUNDS))
        assertEquals(listOf(250, 245), shown.all.map { it.score.share.tenths }, "each published figure as it is, the most recently published poll first")
        assertEquals(listOf(CivilDate(2026, 11, 5), CivilDate(2026, 10, 15)), shown.all.map { it.poll.publishedOn })
        assertEquals(1, shown.latest(1).size)
        assertTrue(shown.averages.isEmpty(), "two institutes only: no average")
        // Two hypotheses of the same poll stay two lines.
        val camille = assertIs<PopularitySummary.Polls>(PopularitySummary.of(camilleSheet, pollCatalog, now, ExamplePolls.ROUNDS))
        assertEquals(listOf(260, 270, 510), camille.all.map { it.score.share.tenths })
        assertEquals(listOf("h1", "h1", "h2"), camille.all.map { it.hypothesis.id })
        // Someone no poll tested, and a day before any poll was published.
        assertEquals(PopularitySummary.NotPublished, PopularitySummary.of(address("alex"), pollCatalog, now, ExamplePolls.ROUNDS))
        assertEquals(PopularitySummary.NotPublished, PopularitySummary.of(alexSheet, pollCatalog, at(CivilDate(2026, 10, 14), 12), ExamplePolls.ROUNDS))
    }

    @Test
    fun theAverageIsComputedByTheMethodOfTheBallotsLotAndStaysApart() {
        // Two institutes only: too few for an average, and the sheet says how many are needed.
        val two = assertIs<PopularitySummary.Polls>(PopularitySummary.of(alexSheet, pollCatalog, at(today, 12), ExamplePolls.ROUNDS))
        assertTrue(two.averages.isEmpty())
        assertEquals(AverageOfPollsMethod.MIN_POLLS, two.notEnough?.required)
        // A third institute asking the same question: the average exists, with the published figures it comes from.
        val third = ExamplePolls.polls()[1].copy(
            institute = "[EXEMPLE] Institut d’exemple C",
            fieldworkFrom = CivilDate(2026, 11, 6),
            fieldworkTo = CivilDate(2026, 11, 7),
            publishedOn = CivilDate(2026, 11, 8),
            noticeUrl = "https://example.org/exemple/notice-sondage-c",
        )
        val three = PollCatalog.of(ExamplePolls.polls() + third)
        val shown = assertIs<PopularitySummary.Polls>(PopularitySummary.of(alexSheet, three, at(today, 12), ExamplePolls.ROUNDS))
        assertEquals(3, shown.all.size, "the polls are still listed one by one")
        val mine = shown.averages.single()
        assertEquals(248, mine.line.mean.tenths, "(250 + 250 + 245) / 3, rounded to the tenth: 24,8 %")
        assertEquals(listOf(250, 250, 245), mine.line.values.map { it.tenths })
        assertEquals(3, mine.average.instituteCount)
        assertNull(shown.notEnough)
        // Hidden with the polls on the two silent days.
        assertEquals(PopularitySummary.Frozen, PopularitySummary.of(alexSheet, three, at(CivilDate(2027, 3, 7), 12), ExamplePolls.ROUNDS))
    }

    @Test
    fun theCurveIsTheSeriesOfTheBallotsLotReadForOnePerson() {
        val camille = assertIs<PopularitySummary.Polls>(PopularitySummary.of(camilleSheet, pollCatalog, at(today, 12), ExamplePolls.ROUNDS))
        // Only the first-round figures of this person are points, at the last day of their fieldwork.
        assertEquals(listOf(CivilDate(2026, 10, 13), CivilDate(2026, 11, 4)), camille.trend.points.map { it.day })
        assertTrue(camille.trend.points.all { it.hypothesis.round == 1 && it.concerns(camilleSheet) })
        assertTrue(camille.trend.average.isEmpty(), "two institutes only: no line of the average")
        assertTrue(camille.trend.barometers.isEmpty())
        // A third institute: the line of the average appears from the day it can be computed.
        val third = ExamplePolls.polls()[1].copy(
            institute = "[EXEMPLE] Institut d’exemple C",
            fieldworkFrom = CivilDate(2026, 11, 6),
            fieldworkTo = CivilDate(2026, 11, 7),
            publishedOn = CivilDate(2026, 11, 8),
            noticeUrl = "https://example.org/exemple/notice-sondage-c",
        )
        val three = assertIs<PopularitySummary.Polls>(PopularitySummary.of(alexSheet, PollCatalog.of(ExamplePolls.polls() + third), at(today, 12), ExamplePolls.ROUNDS))
        assertTrue(three.trend.average.isNotEmpty())
        assertTrue(three.trend.average.all { it.day >= CivilDate(2026, 11, 8) && it.instituteCount >= AverageOfPollsMethod.MIN_POLLS })
    }

    @Test
    fun noPollIsShownOnTheEveAndTheDayOfABallot() {
        fun popularityAt(day: CivilDate, hour: Int) = PopularitySummary.of(alexSheet, pollCatalog, at(day, hour), ExamplePolls.ROUNDS)
        assertIs<PopularitySummary.Polls>(popularityAt(CivilDate(2027, 3, 5), 23))
        assertEquals(PopularitySummary.Frozen, popularityAt(CivilDate(2027, 3, 6), 0), "from the eve of the ballot at midnight")
        assertEquals(PopularitySummary.Frozen, popularityAt(CivilDate(2027, 3, 7), 23), "until the end of the voting day")
        assertIs<PopularitySummary.Polls>(popularityAt(CivilDate(2027, 3, 8), 0))
        assertEquals(PopularitySummary.Frozen, popularityAt(CivilDate(2027, 3, 19), 12), "the eve of the second round overseas")
        // The sheet reads the rounds known on the device: here those of the comparator of the test.
        val frozen = CandidateProfile.build(address("alex"), voir, decider(), CandidateResultsSource.None, today, pollCatalog, epochSeconds = at(CivilDate(2027, 3, 7), 12))!!
        assertEquals(PopularitySummary.Frozen, frozen.popularity)
        assertEquals(PopularitySummary.NotPublished, profile("alex").popularity, "the fictitious person of this test is tested by no poll")
    }

    // ---------------------------------------------------------------------------------------------
    // « Discours » and « Affaires judiciaires »

    private fun parsed(article: Article) = assertNotNull(org.politisationpopulairefrancaise.core.voir.Fact.from(article))

    @Test
    fun theSpeechPutsTheContradictionsFirstAndGroupsThePositionsByTheme() {
        val contradicted = parsed(fact("contredite", FactKind.CONTRADICTED_STATEMENT, "2025-02-02", "alex", listOf(VoirTags.QUOTE, "Jamais.")))
        val wordsAndVote = parsed(fact("parole", FactKind.STATEMENT_VS_VOTE, "2026-03-02", "alex", listOf(VoirTags.VOTE, "contre"), listOf(VoirTags.QUOTE, "Ma priorité.")))
        val promise = parsed(fact("promesse", FactKind.PROMISE, "2019-05-05", "alex", listOf(VoirTags.PROMISE, "abandonnee")))
        val official = parsed(fact("declaration", FactKind.OFFICIAL_STATEMENT, "2025-05-05", "alex", listOf(VoirTags.QUOTE, "Nous construirons."), topics = listOf("loyers")))
        val vote = parsed(fact("vote", FactKind.VOTE, "2026-04-10", "alex", listOf(VoirTags.VOTE, "pour")))
        val statements = ExampleStatements.catalog()
        val speech = CandidateSpeech.build(
            listOf(vote, wordsAndVote, official, contradicted, promise),
            statements.statementsOf(alexSheet),
            statements.changesOf(alexSheet),
        )
        assertEquals(listOf(SpeechBlock.CONTRADICTIONS, SpeechBlock.COMMITMENTS, SpeechBlock.POSITIONS), SpeechBlock.entries.toList(), "the contradictions come first")
        assertFalse(speech.hasNoContradiction)
        assertEquals(listOf("contredite"), speech.contradicted.map { it.address.identifier })
        assertEquals(listOf("parole"), speech.wordsAndVotes.map { it.address.identifier })
        // The change of position of the ballots lot, with its two statements in their order.
        val change = speech.changes.single()
        assertEquals(ExampleStatements.CHANGE_SUBJECT, change.subject)
        assertTrue(change.earlier.saidOn < change.later.saidOn)
        assertEquals(listOf("promesse"), speech.promises.map { it.address.identifier })
        // The positions by theme: the themes of the demands in their order, then the other themes, then none.
        assertEquals(listOf("logement", "retraites"), speech.byTheme.map { it.theme }, "« retraites » is not a theme of the demands: it comes after them")
        assertEquals(listOf(CivilDate(2026, 9, 30), CivilDate(2024, 3, 12)), speech.byTheme[1].statements.map { it.date }, "the latest first inside a theme")
        assertEquals("Nous construirons.", speech.byTheme[0].statements.single().text, "an official statement of Voir joins its theme, with its words")
        assertTrue(CandidateSpeech.build(listOf(vote, promise), emptyList(), emptyList()).hasNoContradiction, "an empty first block says so")
        // A change of position is also a point of the timeline, at the day of the later statement, with its themes.
        val timeline = CandidateTimeline.build(emptyList(), emptyList(), emptyList(), changes = speech.changes)
        assertEquals(listOf(CivilDate(2026, 9, 30)), timeline.entries.map { it.date })
        assertTrue(timeline.entries.all { it.category == TimelineCategory.STATEMENT && it.subtype == TimelineSubtype.POSITION_CHANGE })
        assertEquals(listOf("retraites"), timeline.entries.single().themes)
    }

    @Test
    fun theCasesAreSortedByDomainTheViolencesFirstAndEveryOneCounts() {
        assertEquals(JusticeSection.VIOLENCE_AND_SEXUAL_VIOLENCE, JusticeSection.ORDER.first(), "the violences come first")
        assertEquals(JusticeSection.VIOLENCE_AND_SEXUAL_VIOLENCE, JusticeSection.of(JusticeDomain.SEXUAL_VIOLENCE))
        val ongoing = listOf(ProcedureStage.INVESTIGATION, ProcedureStage.INDICTMENT, ProcedureStage.TRIAL, ProcedureStage.FIRST_INSTANCE_CONVICTION, ProcedureStage.APPEAL)
        assertTrue(ongoing.all { CaseOutcome.of(it) == CaseOutcome.ONGOING }, "a conviction that is not final is still a procedure in course")
        assertEquals(CaseOutcome.FINAL_CONVICTION, CaseOutcome.of(ProcedureStage.FINAL_CONVICTION))
        assertTrue(listOf(ProcedureStage.ACQUITTAL, ProcedureStage.DISMISSAL, ProcedureStage.NO_FURTHER_ACTION).all { CaseOutcome.of(it) == CaseOutcome.ENDED_WITHOUT_CONVICTION })

        val domain = JusticeTags.DOMAIN
        val cases = listOf(
            fact("vss", FactKind.CASE, "2025-01-01", "alex", listOf(VoirTags.PROCEDURE, "condamnation-definitive"), listOf(domain, "violences-sexistes-sexuelles"), listOf(VoirTags.SENTENCE, "[EXEMPLE] Un an avec sursis")),
            fact("coups", FactKind.CASE, "2024-01-01", "alex", listOf(VoirTags.PROCEDURE, "mise-en-examen"), listOf(domain, "violences")),
            fact("marche", FactKind.CASE, "2023-01-01", "alex", listOf(VoirTags.PROCEDURE, "relaxe"), listOf(domain, "probite")),
        ).map(::parsed)
        val accusation = PublicAccusation(
            article = null,
            person = address("alex"),
            domain = JusticeDomain.SEXUAL_VIOLENCE,
            nature = AccusationNature.PRESS_INVESTIGATION,
            date = PartialDate(2026, 2),
            accuser = "[EXEMPLE] trois anciennes collaboratrices, selon le Journal d’exemple",
            accuserCount = 3,
            source = AccusationSource("[EXEMPLE] Journal d’exemple", CivilDate(2026, 2, 1), "[EXEMPLE] Titre de l’enquête", "https://example.org/exemple/enquete"),
            quote = null,
            response = AccusationResponse(CivilDate(2026, 2, 2), "https://example.org/exemple/reponse", "[EXEMPLE] Je conteste."),
            followUp = AccusationFollowUp(AccusationOutcome.INVESTIGATION, null, "https://example.org/exemple/enquete-ouverte"),
            case = null,
        )
        val board = JusticeBoard.build(cases, listOf(accusation))
        val violence = board.of(JusticeSection.VIOLENCE_AND_SEXUAL_VIOLENCE)
        assertEquals(JusticeCount(finalConvictions = 1, ongoingProcedures = 1, publicAccusations = 1), violence.counts)
        assertEquals("[EXEMPLE] Un an avec sursis", violence.finalConvictions.single().fact.sentence)
        assertEquals(JusticeDomain.SEXUAL_VIOLENCE, violence.finalConvictions.single().domain)
        assertEquals(listOf(accusation), violence.accusations)
        assertEquals(JusticeCount(endedWithoutConviction = 1), board.of(JusticeSection.PROBITY).counts)
        assertTrue(board.of(JusticeSection.DUTIES).counts.isEmpty && board.of(JusticeSection.OTHER).counts.isEmpty)
        assertEquals(4, board.sections.size, "the four sections are there for everyone, even empty")
        assertEquals(JusticeSection.ORDER, board.sections.map { it.section })
        assertFalse(board.isEmpty)
        // Through the profile: the accusations of the catalog of the ballots lot about this person only.
        val p = assertNotNull(CandidateProfile.build(address("alex"), voir, decider(), CandidateResultsSource.None, today, accusations = PublicAccusationCatalog.of(listOf(accusation))))
        assertEquals(1, p.justice.of(JusticeSection.VIOLENCE_AND_SEXUAL_VIOLENCE).counts.publicAccusations)
        assertTrue(assertNotNull(CandidateProfile.build(address("sacha"), voir, decider(), CandidateResultsSource.None, today, accusations = PublicAccusationCatalog.of(listOf(accusation)))).justice.isEmpty)
    }

    // ---------------------------------------------------------------------------------------------
    // The public votes

    @Test
    fun theOwnVotesComeFromTheFactsWhenTheSheetIsNotLinkedToTheOpenData() {
        val own = PublicVotes.own(official = emptyList(), facts = profile("alex").facts)
        assertEquals(listOf("fait-vote-2026"), own.map { it.id }, "only the votes: the other kinds of facts stay out")
        assertEquals(BallotPosition.AGAINST, own.single().position)
        assertNull(own.single().chamber)
        val rules = listOf(ThemeWords("sante", listOf("santé", "hôpital")), ThemeWords("fait", listOf("vote")))
        fun ids(filter: VoteFilter) = PublicVotes.filterOwn(own, filter, rules, today).map { it.id }
        assertEquals(listOf("fait-vote-2026"), ids(VoteFilter()))
        assertEquals(listOf("fait-vote-2026"), ids(VoteFilter(position = BallotPosition.AGAINST, period = Lookback.ONE_YEAR, query = "fait vote")))
        assertTrue(ids(VoteFilter(position = BallotPosition.FOR)).isEmpty())
        assertTrue(ids(VoteFilter(chamber = Chamber.SENAT)).isEmpty(), "a fact does not say its assembly")
        assertTrue(ids(VoteFilter(theme = "sante")).isEmpty())
        assertEquals(listOf("fait-vote-2026"), ids(VoteFilter(theme = "fait")))
        assertTrue(ids(VoteFilter(theme = "logement")).isEmpty(), "a theme without published words holds nothing")
        assertEquals(3, VoteFilter(position = BallotPosition.AGAINST, period = Lookback.ONE_YEAR, theme = "sante", query = "x").count, "the search is not counted as a filter")
    }

    @Test
    fun theParticipationGivesTheVotesAndTheNonVotesInFullDetail() {
        val participation = org.politisationpopulairefrancaise.core.voir.parlement.Participation(voted = 7, total = 10, from = CivilDate(2026, 1, 5), to = CivilDate(2026, 10, 1))
        val detail = MandateParticipation(Chamber.AN, total = 10, voted = 7, delegated = 2, recordedNotVoting = 1, causes = listOf("PSE" to 1), from = participation.from, to = participation.to)
        assertEquals(3, detail.notVoted)
        assertEquals(2, detail.withoutVote, "the non-votes not recorded as such: absent, or present without voting")
        assertEquals(70, detail.percent(detail.voted))
        assertEquals(30, detail.percent(detail.notVoted))
        assertEquals(0, MandateParticipation(null, 0, 0, 0, 0, emptyList(), null, null).percent(0), "nothing to divide: 0, never an error")
        // Built from the participation of Voir and no recorded vote: the same totals.
        val plain = MandateParticipation.of(participation, emptyList())
        assertEquals(10, plain.total)
        assertEquals(7, plain.voted)
        assertEquals(3, plain.withoutVote)
    }

    @Test
    fun moneyAndInterestsComeFromTheCatalogOfTheBallotsLotTheSameSectionsForEveryone() {
        val people = listOf(
            block("camille-exemple", ArticleType.PERSONNE, "[EXEMPLE] Camille Exemple", listOf(VoirTags.ROLE, "depute")),
            block("sacha-temoin", ArticleType.PERSONNE, "[EXEMPLE] Sacha Témoin", listOf(VoirTags.ROLE, "autre")),
            block("dominique-fictif", ArticleType.PERSONNE, "[EXEMPLE] Dominique Fictif", listOf(VoirTags.ROLE, "autre")),
        )
        val catalog = VoirCatalog.from(people)
        val money = ExampleMoney.catalog(author)
        fun of(slug: String) = assertNotNull(CandidateProfile.build(address(slug), catalog, DeciderCatalog.EMPTY, CandidateResultsSource.None, today, money = money))

        val camille = of("camille-exemple")
        assertEquals("depute", camille.money.scale?.mandate, "the official scale of the mandate held today")
        assertEquals(2023, camille.money.latestIncomeYear)
        assertEquals(1, camille.money.interests?.holdings?.size)
        assertEquals(AssetsStatus.AtThePrefecture, camille.money.assets, "a deputy: at the prefecture, never a figure")
        assertNotNull(camille.money.registers[RegisterKind.DEPORTS])
        assertNull(camille.money.registers[RegisterKind.MEETINGS], "a register not read for this person is said so")
        assertEquals(1, camille.money.campaigns.size)
        assertEquals(4, camille.activity.single().count(ActivityKind.BILLS_TABLED)?.count)

        val sacha = of("sacha-temoin")
        assertIs<AssetsStatus.Published>(sacha.money.assets, "a presidential candidate: published, with its totals")
        assertNull(sacha.money.scale, "no mandate, no scale")
        val dominique = of("dominique-fictif")
        assertTrue(assertNotNull(dominique.money.registers[RegisterKind.RECONVERSIONS]).isEmpty, "read, and nothing declared")
        assertEquals(AssetsStatus.None, dominique.money.assets)

        assertEquals(listOf("remunerations", "revenus-declares", "fonctions-et-participations", "patrimoine", "integrite", "campagnes"), MoneySection.entries.map { it.id })
        assertTrue(profile("alex").money.isEmpty, "without a catalog, every section says it is empty")
    }

    @Test
    fun theBodiesAndTheSanctionsEnterTheTimeline() {
        val parliament = object : CandidateParliamentSource {
            override fun bodiesOf(candidate: ContentAddress) = listOf(
                ParliamentaryBody(BodyKind.FRIENDSHIP_GROUP, "[EXEMPLE] Groupe d’amitié", "membre", PartialDate(2023, 11), null, null),
                ParliamentaryBody(BodyKind.EXTRA_PARLIAMENTARY, "[EXEMPLE] Conseil d’exemple", null, PartialDate(2018), PartialDate(2020), null),
            )
            override fun sanctionsOf(candidate: ContentAddress) = listOf(DisciplinarySanction(CivilDate(2025, 3, 3), "Sénat", "[EXEMPLE] Rappel à l’ordre", null, null))
        }
        val p = assertNotNull(CandidateProfile.build(address("alex"), voir, decider(), CandidateResultsSource.None, today, parliament = parliament))
        assertEquals(listOf("[EXEMPLE] Groupe d’amitié", "[EXEMPLE] Conseil d’exemple"), p.bodies.map { it.name }, "the current one first")
        assertEquals(listOf("organisme-0-debut"), p.timeline.filtered(TimelineSelection(category = TimelineCategory.MANDATE, subtype = TimelineSubtype.FRIENDSHIP_GROUP), today).map { it.key })
        assertEquals(listOf("organisme-1-fin", "organisme-1-debut"), p.timeline.filtered(TimelineSelection(category = TimelineCategory.MANDATE, subtype = TimelineSubtype.EXTRA_PARLIAMENTARY), today).map { it.key })
        assertEquals(listOf("sanction-0"), p.timeline.filtered(TimelineSelection(category = TimelineCategory.JUSTICE, subtype = TimelineSubtype.DISCIPLINARY_SANCTION), today).map { it.key })
    }

    @Test
    fun theMostNumerousPositionOfAPartyIsSaidInAWordAndATieIsSaid() {
        fun majority(inFavour: Int, against: Int, abstention: Int, notVoting: Int) =
            PartyMajority.of(PartyDistribution("an:PO1", PartyBasis.PARTY, inFavour, against, abstention, notVoting, members = 40))
        assertEquals(PartyMajority.Of(BallotPosition.FOR), majority(20, 5, 3, 0))
        assertEquals(PartyMajority.Of(BallotPosition.AGAINST), majority(2, 30, 3, 0))
        assertEquals(PartyMajority.Of(BallotPosition.ABSTENTION), majority(2, 3, 9, 1))
        assertEquals(PartyMajority.Of(BallotPosition.NOT_VOTING), majority(0, 0, 0, 4))
        assertEquals(PartyMajority.Split, majority(10, 10, 3, 0), "two positions tie for the first place: « partagés »")
        assertEquals(PartyMajority.NoVote, majority(0, 0, 0, 0))
    }

    private fun ballot(id: String, date: String, title: String, party: String, chamber: Chamber = Chamber.SENAT) = PartyBallot(
        chamber = chamber,
        ballot = HistoryBallot(id = id, date = date, title = title, counts = Counts(inFavour = 100, against = 50, abstention = 5)),
        date = CivilDate.parseIso(date)!!,
        party = null,
        distribution = PartyDistribution(party, PartyBasis.GROUP, inFavour = 10, against = 2, abstention = 1, notVoting = 0, members = 13),
    )

    @Test
    fun theVotesOfThePartyAreBoundedToThePeriodsOfMembership() {
        val sheet = decider().comparators.single()
        val parties = PublicVotes.partiesOf(sheet, address("alex"))
        assertEquals(listOf("senat-grp:EXC"), parties.current.map { it.party })
        assertEquals(listOf("an:PO1"), parties.previous.map { it.party })
        assertTrue(PublicVotes.partiesOf(sheet, address("sacha")).isEmpty)
        assertTrue(PublicVotes.partiesOf(null, address("alex")).isEmpty)
        val ballots = listOf(
            ballot("senat:2026:12", "2026-02-10", "[EXEMPLE] Projet de loi sur l'hôpital", "senat-grp:EXC"),
            ballot("senat:2020:3", "2020-02-10", "[EXEMPLE] Avant son arrivée dans ce groupe", "senat-grp:EXC"),
            ballot("an:14:7", "2015-05-05", "[EXEMPLE] Proposition de loi sur le logement", "an:PO1", Chamber.AN),
            ballot("an:15:9", "2018-05-05", "[EXEMPLE] Après son départ de ce parti", "an:PO1", Chamber.AN),
        )
        fun ids(of: List<CandidateParty>, filter: VoteFilter = VoteFilter()) = PublicVotes.filterParty(ballots, of, filter, sheet.themeWords, today).map { it.ballot.id }
        assertEquals(listOf("senat:2026:12"), ids(parties.current), "the party of today, since the person belongs to it")
        assertEquals(listOf("an:14:7"), ids(parties.previous), "a previous party, during the membership only")
        assertEquals(listOf("senat:2026:12"), ids(parties.current, VoteFilter(theme = "sante", chamber = Chamber.SENAT, period = Lookback.ONE_YEAR)))
        assertTrue(ids(parties.current, VoteFilter(chamber = Chamber.AN)).isEmpty())
        // The position is not a filter of a party: its votes stay four numbers.
        assertEquals(listOf("senat:2026:12"), ids(parties.current, VoteFilter(position = BallotPosition.AGAINST)))
        assertEquals(listOf("senat-grp:EXC", "an:PO1"), parties.all.map { it.party }, "one accordion each: the party of today first, then the previous ones")
        assertEquals(Lookback.entries.map { it.id }, listOf("1-an", "5-ans", "10-ans", "tout"))
        assertTrue(Lookback.FIVE_YEARS.covers(CivilDate(2021, 11, 12), today) && !Lookback.FIVE_YEARS.covers(CivilDate(2021, 11, 11), today))
    }
}
